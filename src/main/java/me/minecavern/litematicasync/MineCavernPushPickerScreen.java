package me.minecavern.litematicasync;

import fi.dy.masa.litematica.data.DataManager;
import fi.dy.masa.litematica.schematic.placement.SchematicPlacement;
import fi.dy.masa.malilib.gui.GuiBase;
import fi.dy.masa.malilib.gui.GuiTextFieldGeneric;
import fi.dy.masa.malilib.gui.Message;
import fi.dy.masa.malilib.gui.button.ButtonGeneric;
import fi.dy.masa.malilib.util.InfoUtils;
import fi.dy.masa.malilib.util.position.LayerRange;
import net.minecraft.core.BlockPos;

import java.util.ArrayList;
import java.util.List;

/**
 * Пошаговый мастер отправки личной .litematic схемы на сервер.
 * Серверные копии ([MineCavern] / minecavern_sync) автоматически скрыты, чтобы их нельзя было перезалить по ошибке.
 */
public class MineCavernPushPickerScreen extends GuiBase {
    private final ClientSyncHandler syncHandler;
    private GuiTextFieldGeneric projectIdField;
    private final SchematicPlacement preselectedPlacement;
    private boolean autoScan = true;

    public MineCavernPushPickerScreen(ClientSyncHandler syncHandler) {
        this(syncHandler, null);
    }

    public MineCavernPushPickerScreen(ClientSyncHandler syncHandler, SchematicPlacement preselectedPlacement) {
        this.syncHandler = syncHandler;
        this.preselectedPlacement = preselectedPlacement;
        this.title = preselectedPlacement != null
                ? "Отправка схемы «" + preselectedPlacement.getName() + "» на сервер"
                : "Отправка вашей .litematic схемы на сервер";
    }

    @Override
    public void initGui() {
        super.initGui();

        int x = 18;
        int y = 28;
        LayerRange lr = DataManager.getRenderLayerRange();

        this.addLabel(x, y, 440, 13, 0xFF55FFFF,
                "Вместе со схемой отправится текущий слой: "
                        + MineCavernClientScreen.localizeLayerMode(lr.getLayerMode())
                        + " (" + lr.getCurrentLayerString() + ")");
        y += 20;

        this.addLabel(x, y, 360, 13, 0xFFFFFFFF, "Шаг 1. В какой проект на сервере отправить схему? (введите или выберите ID)");
        y += 15;
        this.projectIdField = new GuiTextFieldGeneric(x, y, 186, 18, this.font);
        this.projectIdField.setValue(ClientLayoutConfig.get().lastProjectId != null ? ClientLayoutConfig.get().lastProjectId : "");
        this.addTextField(this.projectIdField, null);

        this.addButton(new ButtonGeneric(x + 194, y - 1, 186, 20,
                autoScan ? "Авто-список блоков: ДА" : "Авто-список блоков: НЕТ",
                "Если ДА — сервер сам посчитает все нужные блоки из схемы и добавит их в требования проекта. Если НЕТ — обновится только 3D-голограмма."),
                (btn, mb) -> {
                    autoScan = !autoScan;
                    this.initGui();
                });
        y += 24;

        List<String> synced = new ArrayList<>(syncHandler.getSyncedPlacementIds());
        if (!synced.isEmpty()) {
            int bx = x;
            for (int i = 0; i < Math.min(synced.size(), 5); i++) {
                String pid = synced.get(i);
                int w = Math.max(60, this.getStringWidth(pid) + 14);
                this.addButton(new ButtonGeneric(bx, y, w, 18, pid,
                        "Подставить ID проекта «" + pid + "» в поле выше"), (btn, mb) -> {
                    this.projectIdField.setValue(pid);
                    ClientLayoutConfig.get().lastProjectId = pid;
                    ClientLayoutConfig.get().save();
                });
                bx += w + 4;
            }
            y += 24;
        }

        this.addLabel(x, y, 440, 13, 0xFFFFD700, "Шаг 2. Нажмите на ВАШУ схему, размещённую в мире, чтобы отправить её:");
        y += 17;

        List<SchematicPlacement> localOnly = new ArrayList<>();
        if (this.preselectedPlacement != null && !syncHandler.isServerSyncedPlacement(this.preselectedPlacement)) {
            localOnly.add(this.preselectedPlacement);
        } else {
            for (SchematicPlacement sp : DataManager.getSchematicPlacementManager().getAllSchematicsPlacements()) {
                if (!syncHandler.isServerSyncedPlacement(sp)) localOnly.add(sp);
            }
        }

        if (localOnly.isEmpty()) {
            this.addLabel(x, y, 440, 13, 0xFFFF5555, "Нет ваших личных схем в мире (копии с сервера автоматически скрыты).");
            this.addLabel(x, y + 16, 440, 13, 0xFFAAAAAA, "Откройте Litematica (клавиша M) → Загрузить схему → разместите её в мире.");
        } else {
            int shown = 0;
            for (SchematicPlacement sp : localOnly) {
                if (shown >= 7) break;
                BlockPos o = sp.getOrigin();
                String rot = switch (sp.getRotation()) {
                    case NONE -> "0°";
                    case CLOCKWISE_90 -> "90°";
                    case CLOCKWISE_180 -> "180°";
                    case COUNTERCLOCKWISE_90 -> "270°";
                };
                String label = "⬆ " + sp.getName() + "  (" + o.getX() + ", " + o.getY() + ", " + o.getZ() + " | поворот " + rot + ")";
                String hover = "Отправить «" + sp.getName() + "» на сервер. Главный строитель/Помощник применяет схему сразу; обычный игрок отправляет её на проверку.";
                this.addButton(new ButtonGeneric(x, y, 380, 20, label, hover), (btn, mb) -> {
                    String pid = this.projectIdField.getValue().trim();
                    if (pid.isEmpty()) {
                        InfoUtils.showGuiOrInGameMessage(Message.MessageType.ERROR, "Сначала введите или выберите ID проекта в Шаге 1!");
                        return;
                    }
                    ClientLayoutConfig.get().lastProjectId = pid;
                    ClientLayoutConfig.get().save();
                    ClientUploadSender.pushPlacement(sp, pid, autoScan);
                    this.onClose();
                });
                y += 23;
                shown++;
            }
        }

        this.addButton(new ButtonGeneric(x, Math.max(y + 8, this.getScreenHeight() - 30), 120, 20, "← Назад в панель",
                "Вернуться в главное окно Bob Litematics"), (b, m) ->
                GuiBase.openGui(new MineCavernClientScreen(syncHandler)));
    }
}
