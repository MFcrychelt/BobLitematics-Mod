package me.minecavern.litematicasync;

import fi.dy.masa.litematica.data.DataManager;
import fi.dy.masa.malilib.gui.GuiBase;
import fi.dy.masa.malilib.gui.GuiTextFieldGeneric;
import fi.dy.masa.malilib.gui.Message;
import fi.dy.masa.malilib.gui.button.ButtonGeneric;
import fi.dy.masa.malilib.util.InfoUtils;
import fi.dy.masa.malilib.util.LayerMode;
import fi.dy.masa.malilib.util.position.LayerRange;

import java.util.ArrayList;
import java.util.List;

/**
 * Отдельное чистое окно синхронизации слоёв Litematica для Главного строителя.
 * Вынесено из главного меню, чтобы обычные игроки не путались в лишних кнопках.
 */
public class MineCavernLayerSyncScreen extends GuiBase {
    private final ClientSyncHandler syncHandler;
    private GuiTextFieldGeneric projectIdField;

    public MineCavernLayerSyncScreen(ClientSyncHandler syncHandler) {
        this.syncHandler = syncHandler;
        this.title = "Bob Litematics — Слои для бригады";
    }

    @Override
    public void initGui() {
        super.initGui();

        int x = 20;
        int y = 30;
        LayerRange lr = DataManager.getRenderLayerRange();
        String selected = ClientLayoutConfig.get().lastProjectId != null ? ClientLayoutConfig.get().lastProjectId.trim() : "";

        // Шаг 1: Проект
        this.addLabel(x, y, 360, 13, 0xFF55FFFF, "Шаг 1. Для какого проекта меняем слой? (ID проекта):");
        y += 16;
        this.projectIdField = new GuiTextFieldGeneric(x, y, 180, 18, this.font);
        this.projectIdField.setValue(selected);
        this.addTextField(this.projectIdField, null);
        y += 24;

        List<String> ids = new ArrayList<>(syncHandler.getSyncedPlacementIds());
        if (!ids.isEmpty()) {
            int bx = x;
            for (int i = 0; i < Math.min(ids.size(), 5); i++) {
                String pid = ids.get(i);
                String lbl = (pid.equalsIgnoreCase(selected) ? "▶ " : "") + pid;
                int w = Math.max(60, this.getStringWidth(lbl) + 14);
                this.addButton(new ButtonGeneric(bx, y, w, 18, lbl,
                        "Выбрать проект «" + pid + "»"), (b, m) -> {
                    this.projectIdField.setValue(pid);
                    ClientLayoutConfig.get().lastProjectId = pid;
                    ClientLayoutConfig.get().save();
                    this.initGui();
                });
                bx += w + 4;
            }
            y += 26;
        }

        // Шаг 2: Настроить слой у себя
        this.addLabel(x, y, 360, 13, 0xFFFFAA00,
                "Шаг 2. Выберите слой: " + MineCavernClientScreen.localizeLayerMode(lr.getLayerMode())
                        + " (" + lr.getCurrentLayerString() + ")");
        y += 16;

        this.addButton(new ButtonGeneric(x, y, 64, 20, "Слой ▼", "Опустить слой на 1 блок ниже"), (b, m) -> {
            if (lr.getLayerMode() == LayerMode.ALL) lr.setLayerMode(LayerMode.SINGLE_LAYER);
            lr.moveLayer(-1);
            this.initGui();
        });
        this.addButton(new ButtonGeneric(x + 68, y, 64, 20, "Слой ▲", "Поднять слой на 1 блок выше"), (b, m) -> {
            if (lr.getLayerMode() == LayerMode.ALL) lr.setLayerMode(LayerMode.SINGLE_LAYER);
            lr.moveLayer(1);
            this.initGui();
        });
        this.addButton(new ButtonGeneric(x + 136, y, 130, 20, MineCavernClientScreen.localizeLayerMode(lr.getLayerMode()),
                "Переключить режим: Все слои / 1 слой / Всё ниже / Всё выше / Диапазон"), (b, m) -> {
            lr.setLayerMode((LayerMode) lr.getLayerMode().cycle(true));
            this.initGui();
        });
        y += 30;

        // Шаг 3: Отправить всем
        this.addLabel(x, y, 360, 13, 0xFF55FF55, "Шаг 3. Применить у всей бригады:");
        y += 16;
        this.addButton(new ButtonGeneric(x, y, 266, 20, "📡 Показать этот слой всем участникам",
                "Сразу включит выбранный слой у всех игроков, строящих этот проект"), (b, m) -> {
            String pid = this.projectIdField != null ? this.projectIdField.getValue().trim() : "";
            if (pid.isEmpty()) {
                InfoUtils.showGuiOrInGameMessage(Message.MessageType.ERROR, "Сначала выберите проект в Шаге 1!");
                return;
            }
            ClientLayoutConfig.get().lastProjectId = pid;
            ClientLayoutConfig.get().save();
            ClientUploadSender.syncCurrentLayerState(pid);
        });

        this.addButton(new ButtonGeneric(x, Math.max(y + 34, this.getScreenHeight() - 30), 120, 20, "← Назад",
                "Вернуться в главное меню Bob Litematics"), (b, m) ->
                GuiBase.openGui(new MineCavernClientScreen(syncHandler)));
    }
}
