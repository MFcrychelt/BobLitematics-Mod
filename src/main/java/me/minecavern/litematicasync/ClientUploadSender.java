package me.minecavern.litematicasync;

import fi.dy.masa.litematica.data.DataManager;
import fi.dy.masa.litematica.schematic.placement.SchematicPlacement;
import fi.dy.masa.malilib.gui.Message;
import fi.dy.masa.malilib.util.InfoUtils;
import fi.dy.masa.malilib.util.position.LayerRange;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Неблокирующая отправка .litematic и слоёв на сервер (чтение файла и упаковка чанков в фоне).
 */
public class ClientUploadSender {
    private static final byte ACTION_UPLOAD_CHUNK = 1;
    private static final byte ACTION_SYNC_LAYER_STATE = 2;
    private static final int MAX_FILE_BYTES = 2 * 1024 * 1024;
    private static final int CHUNK_SIZE = 28_000;
    private static final ExecutorService UPLOAD_WORKER = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "BobLitematics-UploadIO");
        t.setDaemon(true);
        return t;
    });

    public static void pushSelectedPlacement(String projectId, boolean autoScan) {
        SchematicPlacement selected = DataManager.getSchematicPlacementManager().getSelectedSchematicPlacement();
        if (selected == null) {
            InfoUtils.showGuiOrInGameMessage(Message.MessageType.ERROR,
                    "Bob Litematics: выберите схему или откройте мастер «Загрузить .litematic»!");
            return;
        }
        pushPlacement(selected, projectId, autoScan);
    }

    public static void pushPlacement(SchematicPlacement placement, String projectId, boolean autoScan) {
        if (placement == null) return;
        if (placement.getName() != null && (placement.getName().startsWith("[Bob]") || placement.getName().startsWith("[MineCavern]"))) {
            InfoUtils.showGuiOrInGameMessage(Message.MessageType.ERROR,
                    "Нельзя загрузить на сервер схему, полученную от сервера! Выберите свою локальную схему.");
            return;
        }
        Path file = placement.getSchematicFile();
        if (file == null && placement.getSchematic() != null) {
            file = placement.getSchematic().getFile();
        }
        if (file != null && file.toAbsolutePath().toString().replace('\\', '/').toLowerCase().contains("/minecavern_sync/")) {
            InfoUtils.showGuiOrInGameMessage(Message.MessageType.ERROR,
                    "Нельзя загрузить на сервер схему из папки minecavern_sync!");
            return;
        }
        if (file == null || !Files.isRegularFile(file)) {
            InfoUtils.showGuiOrInGameMessage(Message.MessageType.ERROR,
                    "Bob Litematics: не найден исходный .litematic файл для '" + placement.getName() + "'.");
            return;
        }
        if (!ClientPlayNetworking.canSend(UploadPayload.TYPE)) {
            InfoUtils.showGuiOrInGameMessage(Message.MessageType.ERROR,
                    "Bob Litematics: сервер не поддерживает канал загрузки схем.");
            return;
        }

        final Path targetFile = file;
        final String placementName = placement.getName();
        final BlockPos origin = placement.getOrigin();
        final String rotation = placement.getRotation() != null ? placement.getRotation().name() : "NONE";
        final String mirror = placement.getMirror() != null ? placement.getMirror().name() : "NONE";
        final Minecraft mc = Minecraft.getInstance();
        final String worldName = (mc.level != null) ? mc.level.dimension().identifier().getPath() : "world_new";
        final LayerRange lr = DataManager.getRenderLayerRange();
        final String modeStr = lr.getLayerMode().name();
        final String axisStr = lr.getAxis().name();
        final int single = lr.getLayerSingle(), below = lr.getLayerBelow(), above = lr.getLayerAbove();
        final int rMin = lr.getLayerRangeMin(), rMax = lr.getLayerRangeMax();

        UPLOAD_WORKER.execute(() -> {
            try {
                byte[] bytes = Files.readAllBytes(targetFile);
                if (bytes.length > MAX_FILE_BYTES) {
                    mc.execute(() -> InfoUtils.showGuiOrInGameMessage(Message.MessageType.ERROR,
                            "Bob Litematics: файл больше 2 МБ и не может быть загружен на сервер."));
                    return;
                }
                int totalChunks = Math.max(1, (bytes.length + CHUNK_SIZE - 1) / CHUNK_SIZE);
                List<byte[]> packets = new ArrayList<>(totalChunks);
                for (int i = 0; i < totalChunks; i++) {
                    int offset = i * CHUNK_SIZE;
                    int len = Math.min(CHUNK_SIZE, bytes.length - offset);
                    packets.add(encodeUploadChunk(projectId, worldName, origin, rotation, mirror,
                            modeStr, axisStr, single, below, above, rMin, rMax, autoScan, i, totalChunks, bytes, offset, len));
                }
                mc.execute(() -> {
                    if (!ClientPlayNetworking.canSend(UploadPayload.TYPE)) return;
                    for (byte[] pkt : packets) {
                        ClientPlayNetworking.send(new UploadPayload(pkt));
                    }
                    ClientLayoutConfig.get().lastProjectId = projectId;
                    ClientLayoutConfig.get().save();
                    InfoUtils.showGuiOrInGameMessage(Message.MessageType.SUCCESS,
                            "Bob Litematics: схема «" + placementName + "» отправлена в проект '" + projectId + "'!");
                });
            } catch (IOException e) {
                MineCavernLitematicaSyncMod.LOGGER.error("Ошибка отправки схемы", e);
                mc.execute(() -> InfoUtils.showGuiOrInGameMessage(Message.MessageType.ERROR,
                        "Bob Litematics: ошибка чтения файла схемы."));
            }
        });
    }

    public static void syncCurrentLayerState(String projectId) {
        if (projectId == null || projectId.isBlank()) {
            InfoUtils.showGuiOrInGameMessage(Message.MessageType.ERROR, "Bob Litematics: сначала выберите проект.");
            return;
        }
        if (!ClientPlayNetworking.canSend(UploadPayload.TYPE)) {
            InfoUtils.showGuiOrInGameMessage(Message.MessageType.ERROR, "Bob Litematics: нет подключения к серверу.");
            return;
        }
        LayerRange lr = DataManager.getRenderLayerRange();
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream(96);
             DataOutputStream out = new DataOutputStream(baos)) {
            out.writeByte(ACTION_SYNC_LAYER_STATE);
            out.writeUTF(projectId.trim());
            out.writeUTF(lr.getLayerMode().name());
            out.writeUTF(lr.getAxis().name());
            out.writeInt(lr.getLayerSingle());
            out.writeInt(lr.getLayerBelow());
            out.writeInt(lr.getLayerAbove());
            out.writeInt(lr.getLayerRangeMin());
            out.writeInt(lr.getLayerRangeMax());
            ClientPlayNetworking.send(new UploadPayload(baos.toByteArray()));
            InfoUtils.showGuiOrInGameMessage(Message.MessageType.INFO,
                    "Bob Litematics: слой (" + MineCavernClientScreen.localizeLayerMode(lr.getLayerMode())
                            + " = " + lr.getCurrentLayerString() + ") отправлен бригаде!");
        } catch (IOException e) {
            MineCavernLitematicaSyncMod.LOGGER.error("Ошибка синхронизации слоёв", e);
        }
    }

    private static byte[] encodeUploadChunk(String projectId, String worldName, BlockPos origin,
                                            String rotation, String mirror,
                                            String modeStr, String axisStr, int single, int below, int above, int rMin, int rMax,
                                            boolean autoScan, int chunkIndex, int totalChunks,
                                            byte[] src, int offset, int len) throws IOException {
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream(len + 220);
             DataOutputStream out = new DataOutputStream(baos)) {
            out.writeByte(ACTION_UPLOAD_CHUNK);
            out.writeUTF(projectId);
            out.writeUTF(worldName);
            out.writeInt(origin.getX());
            out.writeInt(origin.getY());
            out.writeInt(origin.getZ());
            out.writeUTF(rotation);
            out.writeUTF(mirror);
            out.writeUTF(modeStr);
            out.writeUTF(axisStr);
            out.writeInt(single);
            out.writeInt(below);
            out.writeInt(above);
            out.writeInt(rMin);
            out.writeInt(rMax);
            out.writeBoolean(autoScan);
            out.writeInt(chunkIndex);
            out.writeInt(totalChunks);
            out.writeInt(len);
            out.write(src, offset, len);
            return baos.toByteArray();
        }
    }
}
