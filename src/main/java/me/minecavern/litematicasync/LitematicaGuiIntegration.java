package me.minecavern.litematicasync;

import fi.dy.masa.litematica.gui.GuiMainMenu;
import fi.dy.masa.litematica.gui.GuiPlacementConfiguration;
import fi.dy.masa.litematica.gui.GuiRenderLayer;
import fi.dy.masa.litematica.gui.GuiSchematicPlacementsList;
import fi.dy.masa.malilib.gui.GuiBase;
import fi.dy.masa.malilib.gui.Message;
import fi.dy.masa.malilib.gui.button.ButtonGeneric;
import fi.dy.masa.malilib.util.InfoUtils;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.Minecraft;

/**
 * Прямая нативная интеграция Bob Litematics в 4 привычных экрана Litematica (без хрупких Mixin!):
 * 1. GuiMainMenu (M) — «Bob: Панель мода» и «Меню строек (/bob)».
 * 2. GuiSchematicPlacementsList (Размещения) — «⬆ Загрузить свою на сервер» и «👁 Серверные: ВКЛ/ВЫКЛ».
 * 3. GuiPlacementConfiguration (Настройка размещения) — «⬆ Отправить ЭТУ схему на сервер» (только для личных схем).
 * 4. GuiRenderLayer (Слои рендера) — «📡 Показать этот слой всем (<проект>)».
 */
public class LitematicaGuiIntegration {

    public static void register(ClientSyncHandler syncHandler) {
        ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
            // 1. Главное меню Litematica (клавиша M)
            if (screen instanceof GuiMainMenu menu) {
                int y = scaledHeight - 26;
                menu.addButton(new ButtonGeneric(scaledWidth - 264, y, 134, 20, "Bob: Панель мода",
                        "Открыть клиентскую панель Bob Litematics: показ схем, загрузка .litematic и слои"), (btn, mb) ->
                        GuiBase.openGui(new MineCavernClientScreen(syncHandler)));

                menu.addButton(new ButtonGeneric(scaledWidth - 126, y, 114, 20, "Меню строек (/bob)",
                        "Сразу открыть серверное меню строек, ресурсов, склада и наград"), (btn, mb) -> {
                    client.setScreenAndShow(null);
                    runServerCmd("bob");
                });
                return;
            }

            // 2. Список размещений схем (M -> Schematic Placements)
            if (screen instanceof GuiSchematicPlacementsList listGui) {
                listGui.addButton(new ButtonGeneric(scaledWidth - 172, 6, 162, 18, "⬆ Загрузить свою на сервер",
                        "Выбрать вашу локальную схему из этого списка и отправить её в проект на сервере"), (btn, mb) ->
                        GuiBase.openGui(new MineCavernPushPickerScreen(syncHandler)));

                String vis = syncHandler.isGloballyVisible() ? "👁 Серверные: ВКЛ" : "👁 Серверные: ВЫКЛ";
                listGui.addButton(new ButtonGeneric(scaledWidth - 294, 6, 118, 18, vis,
                        "Скрыть или показать все схемы, полученные с сервера (ваши личные схемы не затрагиваются)"), (btn, mb) -> {
                    syncHandler.toggleAllPlacements();
                    listGui.initGui();
                });
                return;
            }

            // 3. Экран настройки конкретного размещения (поворот, зеркало, координаты)
            if (screen instanceof GuiPlacementConfiguration cfgGui) {
                if (cfgGui.placement != null && !syncHandler.isServerSyncedPlacement(cfgGui.placement)) {
                    cfgGui.addButton(new ButtonGeneric(scaledWidth - 216, 6, 206, 18, "⬆ Отправить ЭТУ схему на сервер",
                            "Загрузить именно это размещение (с текущими координатами, поворотом и слоем) в проект на сервере"), (btn, mb) ->
                            GuiBase.openGui(new MineCavernPushPickerScreen(syncHandler, cfgGui.placement)));
                }
                return;
            }

            // 4. Экран настройки слоёв рендера (M+C -> Render Layers)
            if (screen instanceof GuiRenderLayer layerGui) {
                String activePid = resolveActiveProjectId(syncHandler);
                String label = activePid.isEmpty()
                        ? "📡 Показать этот слой всем (выбрать проект)"
                        : "📡 Показать этот слой всем (" + activePid + ")";
                layerGui.addButton(new ButtonGeneric(10, scaledHeight - 28, 256, 20, label,
                        "Отправит выбранный здесь режим и номер слоя на сервер — у всех участников проекта сразу включится этот слой"), (btn, mb) -> {
                    String pid = resolveActiveProjectId(syncHandler);
                    if (pid.isEmpty()) {
                        InfoUtils.showGuiOrInGameMessage(Message.MessageType.INFO, "Сначала выберите ID проекта на вкладке «Гл. строителю»!");
                        GuiBase.openGui(new MineCavernClientScreen(syncHandler));
                        return;
                    }
                    ClientUploadSender.syncCurrentLayerState(pid);
                });
            }
        });
    }

    private static String resolveActiveProjectId(ClientSyncHandler syncHandler) {
        String pid = ClientLayoutConfig.get().lastProjectId;
        if (pid != null && !pid.isBlank()) return pid.trim();
        if (!syncHandler.getSyncedPlacementIds().isEmpty()) {
            return syncHandler.getSyncedPlacementIds().iterator().next();
        }
        return "";
    }

    private static void runServerCmd(String cmdWithoutSlash) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.player.connection != null) {
            mc.player.connection.sendCommand(cmdWithoutSlash);
        }
    }
}
