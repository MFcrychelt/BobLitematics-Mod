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

/**
 * Прямая нативная интеграция Bob Litematics в 4 привычных экрана Litematica (без Mixin):
 * 1. GuiMainMenu (M) — «Bob: Панель мода» и «Стройки (/bob)».
 * 2. GuiSchematicPlacementsList — «⬆ Загрузить на сервер» и «●/○ Серверные».
 * 3. GuiPlacementConfiguration — «⬆ Отправить ЭТУ схему на сервер» (только для личных схем).
 * 4. GuiRenderLayer — «📡 Показать слой бригаде (<проект>)».
 */
public class LitematicaGuiIntegration {

    public static void register(ClientSyncHandler syncHandler) {
        ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
            // 1. Главное меню Litematica (клавиша M)
            if (screen instanceof GuiMainMenu menu) {
                int y = scaledHeight - 26;
                menu.addButton(new ButtonGeneric(scaledWidth - 256, y, 130, 20, "Bob: Панель мода",
                        "Открыть панель Bob Litematics:",
                        "видимость схем, загрузка .litematic, слои и подмена блоков."), (btn, mb) ->
                        GuiBase.openGui(new MineCavernClientScreen(syncHandler)));

                menu.addButton(new ButtonGeneric(scaledWidth - 122, y, 112, 20, "📋 Стройки (/bob)",
                        "Сразу открыть серверное меню строек,",
                        "списка ресурсов, склада и наград."), (btn, mb) -> {
                    client.setScreenAndShow(null);
                    BobUiTheme.runServerCommand("bob");
                });
                return;
            }

            // 2. Список размещений схем (M -> Schematic Placements)
            if (screen instanceof GuiSchematicPlacementsList listGui) {
                listGui.addButton(new ButtonGeneric(scaledWidth - 172, 6, 162, 18, "⬆ Загрузить свою на сервер",
                        "Выбрать вашу личную схему из этого списка",
                        "и отправить её в проект на сервере."), (btn, mb) ->
                        GuiBase.openGui(new MineCavernPushPickerScreen(syncHandler)));

                String vis = syncHandler.isGloballyVisible()
                        ? (GuiBase.TXT_GREEN + "● " + GuiBase.TXT_WHITE + "Серверные: ВКЛ")
                        : ("§7○ " + GuiBase.TXT_WHITE + "Серверные: ВЫКЛ");
                listGui.addButton(new ButtonGeneric(scaledWidth - 294, 6, 118, 18, vis,
                        "Скрыть или показать все 3D-схемы с сервера.",
                        "Ваши личные схемы не затрагиваются."), (btn, mb) -> {
                    syncHandler.toggleAllPlacements();
                    listGui.initGui();
                });
                return;
            }

            // 3. Экран настройки конкретного размещения (поворот, зеркало, координаты)
            if (screen instanceof GuiPlacementConfiguration cfgGui) {
                if (cfgGui.placement != null && !syncHandler.isServerSyncedPlacement(cfgGui.placement)) {
                    cfgGui.addButton(new ButtonGeneric(scaledWidth - 216, 6, 206, 18, "⬆ Отправить ЭТУ схему на сервер",
                            "Загрузить именно это размещение (с текущими координатами,",
                            "поворотом, зеркалом и слоем) в проект на сервере."), (btn, mb) ->
                            GuiBase.openGui(new MineCavernPushPickerScreen(syncHandler, cfgGui.placement)));
                }
                return;
            }

            // 4. Экран настройки слоёв рендера (M+C -> Render Layers)
            if (screen instanceof GuiRenderLayer layerGui) {
                String activePid = resolveActiveProjectId(syncHandler);
                String label = activePid.isEmpty()
                        ? "📡 Показать слой бригаде (выбрать проект)"
                        : "📡 Показать слой бригаде (" + activePid + ")";
                layerGui.addButton(new ButtonGeneric(10, scaledHeight - 28, 260, 20, label,
                        "Отправит выбранный здесь режим и номер слоя на сервер —",
                        "у всех участников проекта сразу включится этот слой."), (btn, mb) -> {
                    String pid = resolveActiveProjectId(syncHandler);
                    if (pid.isEmpty()) {
                        InfoUtils.showGuiOrInGameMessage(Message.MessageType.INFO,
                                "Выберите проект для синхронизации слоёв.");
                        GuiBase.openGui(new MineCavernLayerSyncScreen(syncHandler));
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
}
