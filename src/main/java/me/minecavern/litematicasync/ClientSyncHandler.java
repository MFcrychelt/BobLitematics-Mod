package me.minecavern.litematicasync;

import fi.dy.masa.litematica.data.DataManager;
import fi.dy.masa.litematica.schematic.LitematicaSchematic;
import fi.dy.masa.litematica.schematic.placement.SchematicPlacement;
import fi.dy.masa.litematica.schematic.placement.SchematicPlacementManager;
import fi.dy.masa.litematica.util.FileType;
import fi.dy.masa.malilib.gui.Message;
import fi.dy.masa.malilib.util.InfoUtils;
import fi.dy.masa.malilib.util.LayerMode;
import fi.dy.masa.malilib.util.position.LayerRange;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Безопасный неблокирующий обработчик синхронизации Litematica:
 * 1) Вся запись на диск, хеширование SHA-256 и парсинг GZIP/NBT выполняются в фоновом потоке (BobLitematics-IO),
 *    а НЕ на Render Thread — клиент больше не зависает при приёме схем!
 * 2) Дедупликация по SHA-256 + координатам: повторная пересылка той же схемы не перестраивает меши Litematica.
 * 3) Если окно Minecraft свёрнуто (!isWindowActive()), применение тяжёлых 3D-размещений откладывается
 *    и выполняется плавно (по 1 схеме за тик) сразу после разворачивания окна — защита от зависания в свёрнутом виде!
 */
public class ClientSyncHandler {
    private static final byte PACKET_UPSERT_CHUNK = 1;
    private static final byte PACKET_REMOVE = 2;
    private static final byte PACKET_LAYER_STATE = 3;
    private static final byte PACKET_PREVIEW_CHUNK = 4;
    private static final int MAX_SCHEMATIC_BYTES = 4 * 1024 * 1024;
    private static final int MAX_INCOMING_TRANSFERS = 16;
    private static final int MAX_SYNCED_PLACEMENTS = 40;
    private static final int MAX_DEFERRED_PLACEMENTS = 16;
    private long lastLayerPacketMs = 0L;

    private static final ExecutorService IO_WORKER = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "BobLitematics-IO");
        t.setDaemon(true);
        return t;
    });

    private record ReadySchematic(String projectId, ChunkAccumulator acc, LitematicaSchematic schematic, String signature) {}

    private final Map<String, ChunkAccumulator> incoming = new HashMap<>();
    private final Map<String, SchematicPlacement> syncedPlacements = new HashMap<>();
    private final Map<String, String> appliedSignatures = new ConcurrentHashMap<>();
    private final Map<String, ReadySchematic> deferredWhileMinimized = new ConcurrentHashMap<>();
    private boolean globallyVisible = true;
    private int tickCounter = 0;

    /**
     * Вызывается из ClientTickEvents.END_CLIENT_TICK:
     * - раз в 10 тиков чистит зависшие неполные загрузки (>30с)
     * - если окно активно, плавно применяет отложенные схемы по 1 за тик (без фриза!)
     */
    public void onClientTick(Minecraft client) {
        try {
        if (client == null || client.level == null) return;
        tickCounter++;

        if (tickCounter % 100 == 0 && !incoming.isEmpty()) {
            long cutoff = System.currentTimeMillis() - 30_000L;
            incoming.entrySet().removeIf(e -> e.getValue().lastActivityAt < cutoff);
        }

        if (!deferredWhileMinimized.isEmpty() && client.isWindowActive()) {
            Iterator<Map.Entry<String, ReadySchematic>> it = deferredWhileMinimized.entrySet().iterator();
            if (it.hasNext()) {
                ReadySchematic ready = it.next().getValue();
                it.remove();
                applyParsedSchematicOnRenderThread(ready);
            }
        }
        } catch (Throwable t) {
            MineCavernLitematicaSyncMod.LOGGER.error("Ошибка в тике синхронизации", t);
        }
    }

    public void handleRawPacket(byte[] rawBytes) {
        if (rawBytes == null || rawBytes.length == 0) return;
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(rawBytes))) {
            byte packetType = in.readByte();
            if (packetType == PACKET_REMOVE) {
                removePlacement(in.readUTF());
                return;
            }
            if (packetType == PACKET_LAYER_STATE) {
                long now = System.currentTimeMillis();
                if (now - lastLayerPacketMs < 200L) return;
                lastLayerPacketMs = now;
                String projectId = sanitizeId(in.readUTF());
                String displayName = sanitizeDisplay(in.readUTF());
                String mode = in.readUTF();
                String axis = in.readUTF();
                int single = in.readInt(), below = in.readInt(), above = in.readInt(), rMin = in.readInt(), rMax = in.readInt();
                applyLayerRange(mode, axis, single, below, above, rMin, rMax);
                InfoUtils.showGuiOrInGameMessage(Message.MessageType.INFO,
                        "Bob Litematics «" + displayName + "»: слой синхронизирован → "
                                + MineCavernClientScreen.localizeLayerMode(DataManager.getRenderLayerRange().getLayerMode())
                                + " (" + DataManager.getRenderLayerRange().getCurrentLayerString() + ")");
                return;
            }
            boolean isPreview = (packetType == PACKET_PREVIEW_CHUNK);
            if (packetType != PACKET_UPSERT_CHUNK && !isPreview) return;

            String projectId = sanitizeId(in.readUTF());
            if (projectId.isEmpty()) return;
            String displayName = sanitizeDisplay(in.readUTF());
            String fileName = sanitizeDisplay(in.readUTF());
            String worldName = sanitizeDisplay(in.readUTF());
            int ox = clamp(in.readInt(), -30_000_000, 30_000_000);
            int oy = clamp(in.readInt(), -2048, 2048);
            int oz = clamp(in.readInt(), -30_000_000, 30_000_000);
            String rotationStr = in.readUTF();
            String mirrorStr = in.readUTF();
            String layerMode = in.readUTF();
            String layerAxis = in.readUTF();
            int single = in.readInt(), below = in.readInt(), above = in.readInt(), rMin = in.readInt(), rMax = in.readInt();
            int chunkIndex = in.readInt(), totalChunks = in.readInt(), chunkLen = in.readInt();

            // Защита от битых/переполненных пакетов
            if (totalChunks < 1 || totalChunks > 512 || chunkIndex < 0 || chunkIndex >= totalChunks || chunkLen < 0 || chunkLen > 65536) {
                incoming.remove(projectId);
                return;
            }

            byte[] chunkData = new byte[chunkLen];
            in.readFully(chunkData);

            ChunkAccumulator acc = incoming.get(projectId);
            if (acc == null || acc.totalChunks != totalChunks || acc.isPreview != isPreview) {
                if (acc == null && incoming.size() >= MAX_INCOMING_TRANSFERS) return;
                if (!syncedPlacements.containsKey(projectId) && syncedPlacements.size() >= MAX_SYNCED_PLACEMENTS) return;
                acc = new ChunkAccumulator(displayName, fileName, worldName, ox, oy, oz, rotationStr, mirrorStr,
                        layerMode, layerAxis, single, below, above, rMin, rMax, totalChunks, isPreview);
                incoming.put(projectId, acc);
            }
            if (!acc.putChunk(chunkIndex, chunkData)) {
                incoming.remove(projectId);
                return;
            }

            if (acc.isComplete()) {
                incoming.remove(projectId);
                processCompleteSchematicAsync(projectId, acc);
            }
        } catch (Throwable e) {
            MineCavernLitematicaSyncMod.LOGGER.error("Ошибка разбора пакета minecavern:litematica_sync", e);
        }
    }

    private void processCompleteSchematicAsync(String projectId, ChunkAccumulator acc) {
        final Path baseDir = DataManager.getSchematicsBaseDirectory();
        IO_WORKER.execute(() -> {
            try {
                byte[] fullBytes = acc.assemble();
                String hash = sha256Short(fullBytes);
                String sig = hash + "|" + acc.ox + "," + acc.oy + "," + acc.oz + "|" + acc.rotationStr + "|" + acc.mirrorStr + "|" + acc.isPreview;

                // Если точно такая же схема уже установлена — не пересоздаём меши (только обновляем слои)!
                if (sig.equals(appliedSignatures.get(projectId)) && syncedPlacements.containsKey(projectId)) {
                    Minecraft mc = Minecraft.getInstance();
                    mc.execute(() -> applyLayerRange(acc.layerMode, acc.layerAxis, acc.single, acc.below, acc.above, acc.rMin, acc.rMax));
                    return;
                }

                // Защита клиента от вредоносного сервера: принимаем только валидный GZIP (.litematic) <= 4 МБ
                if (fullBytes.length < 18 || fullBytes.length > MAX_SCHEMATIC_BYTES
                        || (fullBytes[0] & 0xFF) != 0x1F || (fullBytes[1] & 0xFF) != 0x8B) {
                    MineCavernLitematicaSyncMod.LOGGER.warn("Отклонён невалидный/не-GZIP файл схемы от сервера для {}", projectId);
                    return;
                }
                Path syncDir = baseDir.resolve("minecavern_sync").toAbsolutePath().normalize();
                Files.createDirectories(syncDir);
                String safeId = sanitizeId(projectId);
                if (safeId.isEmpty()) return;
                String safeFile = safeId + ".litematic";
                Path targetPath = syncDir.resolve(safeFile).normalize();
                if (!targetPath.startsWith(syncDir)) {
                    MineCavernLitematicaSyncMod.LOGGER.warn("Заблокирована попытка Path Traversal от сервера: {}", projectId);
                    return;
                }
                Files.write(targetPath, fullBytes);

                LitematicaSchematic schematic = LitematicaSchematic.createFromFile(syncDir, safeFile, FileType.LITEMATICA_SCHEMATIC);
                if (schematic == null) return;

                ReadySchematic ready = new ReadySchematic(projectId, acc, schematic, sig);
                Minecraft mc = Minecraft.getInstance();
                mc.execute(() -> {
                    if (mc.level == null) return;
                    if (!mc.isWindowActive()) {
                        // Окно свёрнуто — откладываем перестройку 3D-чанков до возврата в игру!
                        if (deferredWhileMinimized.containsKey(projectId) || deferredWhileMinimized.size() < MAX_DEFERRED_PLACEMENTS) deferredWhileMinimized.put(projectId, ready);
                    } else {
                        applyParsedSchematicOnRenderThread(ready);
                    }
                });
            } catch (Exception e) {
                MineCavernLitematicaSyncMod.LOGGER.error("Не удалось обработать схему " + projectId, e);
            }
        });
    }

    private void applyParsedSchematicOnRenderThread(ReadySchematic ready) {
        try {
            String projectId = ready.projectId();
            ChunkAccumulator acc = ready.acc();

            removePlacement(projectId);

            BlockPos origin = new BlockPos(acc.ox, acc.oy, acc.oz);
            SchematicPlacement placement = SchematicPlacement.createFor(
                    ready.schematic(), origin, "[Bob] " + acc.displayName, globallyVisible, globallyVisible);
            placement.setShouldBeSaved(false);
            placement.setRotation(parseRotation(acc.rotationStr), null);
            placement.setMirror(parseMirror(acc.mirrorStr), null);
            if (!acc.isPreview) {
                placement.toggleLocked();
            }

            DataManager.getSchematicPlacementManager().addSchematicPlacement(placement, false);
            syncedPlacements.put(projectId, placement);
            appliedSignatures.put(projectId, ready.signature());

            applyLayerRange(acc.layerMode, acc.layerAxis, acc.single, acc.below, acc.above, acc.rMin, acc.rMax);

            ClientLayoutConfig.get().lastProjectId = projectId;
            ClientLayoutConfig.get().save();

            InfoUtils.showGuiOrInGameMessage(Message.MessageType.SUCCESS, acc.isPreview
                    ? "Bob Litematics: ПРЕДПРОСМОТР «" + acc.displayName + "» загружен (можно двигать!)"
                    : "Bob Litematics: загружена стройка «" + acc.displayName + "»");
        } catch (Exception e) {
            MineCavernLitematicaSyncMod.LOGGER.error("Не удалось применить схему " + ready.projectId(), e);
        }
    }

    private static String sha256Short(byte[] data) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] dig = md.digest(data);
            StringBuilder sb = new StringBuilder(16);
            for (int i = 0; i < 8; i++) sb.append(String.format("%02x", dig[i]));
            return sb.toString();
        } catch (Exception e) {
            return String.valueOf(Arrays.hashCode(data));
        }
    }

    private void applyLayerRange(String modeStr, String axisStr, int single, int below, int above, int rMin, int rMax) {
        LayerRange range = DataManager.getRenderLayerRange();
        try { range.setLayerMode(LayerMode.valueOf(modeStr)); } catch (Exception ignored) {}
        try { range.setAxis(Direction.Axis.valueOf(axisStr)); } catch (Exception ignored) {}
        range.setLayerSingle(single);
        range.setLayerBelow(below);
        range.setLayerAbove(above);
        range.setLayerRangeMin(rMin);
        range.setLayerRangeMax(rMax);
    }

    public void removePlacement(String projectId) {
        deferredWhileMinimized.remove(projectId);
        appliedSignatures.remove(projectId);
        SchematicPlacement existing = syncedPlacements.remove(projectId);
        if (existing != null) {
            DataManager.getSchematicPlacementManager().removeSchematicPlacement(existing);
        }
    }

    public boolean toggleAllPlacements() {
        globallyVisible = !globallyVisible;
        for (SchematicPlacement p : syncedPlacements.values()) {
            p.setEnabled(globallyVisible);
        }
        InfoUtils.showGuiOrInGameMessage(Message.MessageType.INFO,
                "Bob Litematics: серверные схемы " + (globallyVisible ? "показаны." : "скрыты."));
        return globallyVisible;
    }

    public boolean isServerSyncedPlacement(SchematicPlacement placement) {
        if (placement == null) return true;
        if (syncedPlacements.containsValue(placement)) return true;
        String name = placement.getName();
        if (name != null && (name.startsWith("[Bob]") || name.startsWith("[MineCavern]"))) return true;
        Path file = placement.getSchematicFile();
        if (file == null && placement.getSchematic() != null) file = placement.getSchematic().getFile();
        if (file != null) {
            String norm = file.toAbsolutePath().toString().replace('\\', '/').toLowerCase();
            if (norm.contains("/minecavern_sync/")) return true;
        }
        return false;
    }

    public Set<String> getSyncedPlacementIds() {
        return Collections.unmodifiableSet(syncedPlacements.keySet());
    }

    public boolean isGloballyVisible() {
        return globallyVisible;
    }

    public int getSyncedCount() {
        return syncedPlacements.size();
    }

    public String getSyncedDisplayName(String projectId) {
        if (projectId == null) return "";
        SchematicPlacement sp = syncedPlacements.get(projectId);
        if (sp == null || sp.getName() == null) return projectId;
        String name = sp.getName().trim();
        if (name.startsWith("[Bob] ")) name = name.substring(6).trim();
        else if (name.startsWith("[MineCavern] ")) name = name.substring(13).trim();
        return name.isEmpty() ? projectId : name;
    }

    public void printSyncedList() {
        if (syncedPlacements.isEmpty()) {
            InfoUtils.showGuiOrInGameMessage(Message.MessageType.INFO, "Bob Litematics: активных серверных схем нет.");
            return;
        }
        StringBuilder sb = new StringBuilder("Серверные стройки: ");
        for (Map.Entry<String, SchematicPlacement> e : syncedPlacements.entrySet()) {
            BlockPos o = e.getValue().getOrigin();
            sb.append(e.getKey()).append(" (").append(o.getX()).append(", ").append(o.getY()).append(", ").append(o.getZ()).append("); ");
        }
        InfoUtils.showGuiOrInGameMessage(Message.MessageType.INFO, sb.toString());
    }

    public void clearAllOnDisconnect() {
        incoming.clear();
        deferredWhileMinimized.clear();
        appliedSignatures.clear();
        SchematicPlacementManager manager = DataManager.getSchematicPlacementManager();
        for (SchematicPlacement p : syncedPlacements.values()) {
            manager.removeSchematicPlacement(p);
        }
        syncedPlacements.clear();
    }

    private static String sanitizeId(String raw) {
        if (raw == null) return "";
        String clean = raw.replaceAll("[^a-zA-Z0-9_-]", "");
        return clean.length() > 48 ? clean.substring(0, 48) : clean;
    }

    private static String sanitizeDisplay(String raw) {
        if (raw == null) return "";
        String clean = raw.replaceAll("[\r\n\u0000]", "").trim();
        return clean.length() > 64 ? clean.substring(0, 64) : clean;
    }

    private static int clamp(int v, int min, int max) {
        return Math.max(min, Math.min(max, v));
    }

    private Rotation parseRotation(String name) {
        try { return Rotation.valueOf(name); } catch (Exception e) { return Rotation.NONE; }
    }

    private Mirror parseMirror(String name) {
        try { return Mirror.valueOf(name); } catch (Exception e) { return Mirror.NONE; }
    }

    private static class ChunkAccumulator {
        final String displayName, fileName, worldName, rotationStr, mirrorStr, layerMode, layerAxis;
        final int ox, oy, oz, single, below, above, rMin, rMax, totalChunks;
        final boolean isPreview;
        final byte[][] chunks;
        int received = 0;
        long lastActivityAt = System.currentTimeMillis();

        ChunkAccumulator(String displayName, String fileName, String worldName,
                         int ox, int oy, int oz, String rotationStr, String mirrorStr,
                         String layerMode, String layerAxis, int single, int below, int above, int rMin, int rMax,
                         int totalChunks, boolean isPreview) {
            this.isPreview = isPreview;
            this.displayName = displayName; this.fileName = fileName; this.worldName = worldName;
            this.ox = ox; this.oy = oy; this.oz = oz;
            this.rotationStr = rotationStr; this.mirrorStr = mirrorStr;
            this.layerMode = layerMode; this.layerAxis = layerAxis;
            this.single = single; this.below = below; this.above = above; this.rMin = rMin; this.rMax = rMax;
            this.totalChunks = Math.max(1, totalChunks);
            this.chunks = new byte[this.totalChunks][];
        }

        int totalBytes = 0;

        boolean putChunk(int index, byte[] data) {
            if (index < 0 || index >= totalChunks || data == null) return false;
            this.lastActivityAt = System.currentTimeMillis();
            int prevLen = chunks[index] != null ? chunks[index].length : 0;
            if (totalBytes - prevLen + data.length > MAX_SCHEMATIC_BYTES) return false;
            if (chunks[index] == null) received++;
            totalBytes = totalBytes - prevLen + data.length;
            chunks[index] = data;
            return true;
        }
        boolean isComplete() { return received >= totalChunks; }
        byte[] assemble() throws IOException {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            for (byte[] c : chunks) if (c != null) out.write(c);
            return out.toByteArray();
        }
    }
}
