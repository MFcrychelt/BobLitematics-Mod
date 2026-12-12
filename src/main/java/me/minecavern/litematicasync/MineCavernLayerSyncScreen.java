package me.minecavern.litematicasync;

import fi.dy.masa.litematica.data.DataManager;
import fi.dy.masa.malilib.gui.GuiBase;
import fi.dy.masa.malilib.gui.GuiTextFieldGeneric;
import fi.dy.masa.malilib.gui.Message;
import fi.dy.masa.malilib.gui.button.ButtonGeneric;
import fi.dy.masa.malilib.render.GuiContext;
import fi.dy.masa.malilib.util.InfoUtils;
import fi.dy.masa.malilib.util.LayerMode;
import fi.dy.masa.malilib.util.position.LayerRange;
import net.minecraft.client.input.KeyEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * Удобное окно управления слоями Litematica для всей бригады.
 * Поддерживает быстрый сдвиг ±1 / ±5, сброс в «Все слои» и стрелки ↑ / ↓ на клавиатуре.
 */
public class MineCavernLayerSyncScreen extends GuiBase {
    private static final int KEY_UP = 265;
    private static final int KEY_DOWN = 264;

    private final ClientSyncHandler syncHandler;
    private GuiTextFieldGeneric projectIdField;
    private String currentProjectId;

    private int winX, winY, winW, winH;
    private int card1Y, card1H, card2Y, card2H, card3Y, card3H, footerDividerY;

    public MineCavernLayerSyncScreen(ClientSyncHandler syncHandler) {
        this.syncHandler = syncHandler;
        String saved = ClientLayoutConfig.get().lastProjectId;
        this.currentProjectId = saved != null ? saved.trim() : "";
        this.title = "";
    }

    @Override
    public void initGui() {
        if (this.projectIdField != null) {
            this.currentProjectId = this.projectIdField.getValue();
        }
        super.initGui();

        List<String> ids = new ArrayList<>(syncHandler.getSyncedPlacementIds());
        boolean hasChips = !ids.isEmpty();

        this.winW = Math.min(452, Math.max(360, this.getScreenWidth() - 24));
        int innerW = this.winW - 24;

        this.card1H = hasChips ? 72 : 50;
        this.card2H = 74;
        this.card3H = 52;
        this.winH = 44 + this.card1H + 6 + this.card2H + 6 + this.card3H + 28;
        this.winX = Math.max(8, (this.getScreenWidth() - this.winW) / 2);
        this.winY = Math.max(4, (this.getScreenHeight() - this.winH) / 2);

        this.card1Y = this.winY + 42;
        this.card2Y = this.card1Y + this.card1H + 6;
        this.card3Y = this.card2Y + this.card2H + 6;
        this.footerDividerY = this.card3Y + this.card3H + 5;

        // Фон и карточки рисуются ПЕРВЫМИ, чтобы кнопки и поля были строго поверх
        this.addWidget(BobUiTheme.backgroundLayer(this::drawBackdrop));

        int contentX = this.winX + 12;
        int innerX = contentX + 9;
        int innerCardW = innerW - 18;

        // ============================================================
        // ШАГ 1: ПРОЕКТ
        // ============================================================
        int fieldY = this.card1Y + 28;
        this.projectIdField = new GuiTextFieldGeneric(innerX, fieldY, Math.min(210, innerCardW), 18, this.font);
        this.projectIdField.setValue(this.currentProjectId);
        this.addTextField(this.projectIdField, null);

        if (hasChips) {
            int chipY = fieldY + 23;
            int bx = innerX;
            int maxRight = innerX + innerCardW;
            String curTrim = this.currentProjectId.trim();
            for (int i = 0; i < Math.min(ids.size(), 6); i++) {
                String pid = ids.get(i);
                boolean active = pid.equalsIgnoreCase(curTrim);
                String lbl = (active ? TXT_AQUA + "● " + TXT_WHITE : "") + pid;
                int w = Math.max(54, this.getStringWidth(pid) + (active ? 22 : 14));
                if (bx + w > maxRight) break;
                String display = syncHandler.getSyncedDisplayName(pid);
                this.addButton(new ButtonGeneric(bx, chipY, w, 17, lbl,
                        "Выбрать проект «" + display + "» (ID: " + pid + ")"), (b, m) -> {
                    this.currentProjectId = pid;
                    this.projectIdField.setValue(pid);
                    ClientLayoutConfig.get().lastProjectId = pid;
                    ClientLayoutConfig.get().save();
                    this.initGui();
                });
                bx += w + 4;
            }
        }

        // ============================================================
        // ШАГ 2: ВЫБОР СЛОЯ (БЫСТРЫЕ КНОПКИ ±5, ±1, РЕЖИМ, СБРОС)
        // ============================================================
        LayerRange lr = DataManager.getRenderLayerRange();
        int controlsY = this.card2Y + 46;

        int cx = innerX;
        this.addButton(new ButtonGeneric(cx, controlsY, 34, 20, "−5",
                "Опустить слой сразу на 5 блоков ниже."), (b, m) -> shiftLayer(-5));
        cx += 37;

        this.addButton(new ButtonGeneric(cx, controlsY, 38, 20, "▼ −1",
                "Опустить слой на 1 блок ниже (или клавиша ↓)."), (b, m) -> shiftLayer(-1));
        cx += 41;

        this.addButton(new ButtonGeneric(cx, controlsY, 38, 20, "▲ +1",
                "Поднять слой на 1 блок выше (или клавиша ↑)."), (b, m) -> shiftLayer(1));
        cx += 41;

        this.addButton(new ButtonGeneric(cx, controlsY, 34, 20, "+5",
                "Поднять слой сразу на 5 блоков выше."), (b, m) -> shiftLayer(5));
        cx += 40;

        int resetW = 72;
        int modeW = Math.max(88, innerX + innerCardW - cx - resetW - 4);
        this.addButton(new ButtonGeneric(cx, controlsY, modeW, 20,
                "Режим: " + BobUiTheme.localizeLayerMode(lr.getLayerMode()),
                "Переключить режим отображения слоёв:",
                "Все слои → 1 слой → Всё ниже → Всё выше → Диапазон."), (b, m) -> {
            lr.setLayerMode((LayerMode) lr.getLayerMode().cycle(true));
            this.initGui();
        });
        cx += modeW + 4;

        this.addButton(new ButtonGeneric(cx, controlsY, resetW, 20, "Все слои",
                "В 1 клик вернуть показ всей постройки целиком."), (b, m) -> {
            lr.setLayerMode(LayerMode.ALL);
            this.initGui();
        });

        // ============================================================
        // ШАГ 3: ОТПРАВКА БРИГАДЕ
        // ============================================================
        this.addButton(new ButtonGeneric(innerX, this.card3Y + 25, innerCardW, 20,
                TXT_GREEN + "📡 " + TXT_WHITE + "Показать этот слой всей бригаде",
                "Сразу включит выбранный выше слой у всех участников проекта.",
                "Удобно, чтобы бригада строила один и тот же этаж синхронно."), (b, m) -> {
            String pid = this.projectIdField != null ? this.projectIdField.getValue().trim() : "";
            if (pid.isEmpty()) {
                InfoUtils.showGuiOrInGameMessage(Message.MessageType.ERROR,
                        "Сначала выберите или введите ID проекта в Шаге 1.");
                return;
            }
            this.currentProjectId = pid;
            ClientLayoutConfig.get().lastProjectId = pid;
            ClientLayoutConfig.get().save();
            ClientUploadSender.syncCurrentLayerState(pid);
        });

        // ============================================================
        // НИЖНЯЯ ПАНЕЛЬ
        // ============================================================
        int footerY = this.footerDividerY + 5;
        this.addButton(new ButtonGeneric(contentX, footerY, 124, 18, "← В главное меню",
                "Вернуться в главное окно Bob Litematics."), (b, m) ->
                GuiBase.openGui(new MineCavernClientScreen(syncHandler)));

        this.addButton(new ButtonGeneric(this.winX + this.winW - 86, footerY, 74, 18, "Закрыть",
                "Закрыть окно слоёв (Esc)."), (b, m) -> this.onClose());
    }

    private void shiftLayer(int delta) {
        LayerRange lr = DataManager.getRenderLayerRange();
        if (lr.getLayerMode() == LayerMode.ALL) {
            lr.setLayerMode(LayerMode.SINGLE_LAYER);
        }
        lr.moveLayer(delta);
        this.initGui();
    }

    @Override
    public boolean onKeyTyped(KeyEvent input) {
        boolean fieldFocused = this.projectIdField != null && this.projectIdField.isFocusedWrapper();
        if (!fieldFocused) {
            if (input.key() == KEY_UP) {
                shiftLayer(1);
                return true;
            }
            if (input.key() == KEY_DOWN) {
                shiftLayer(-1);
                return true;
            }
        }
        return super.onKeyTyped(input);
    }

    private void drawBackdrop(GuiContext ctx) {
        LayerRange lr = DataManager.getRenderLayerRange();
        String layerDesc = BobUiTheme.describeLayer(lr);

        BobUiTheme.drawWindow(ctx, this.font, this.winX, this.winY, this.winW, this.winH,
                BobUiTheme.ACCENT_SKY,
                "Слои для бригады",
                "Переключите этаж у себя и синхронизируйте его всем участникам",
                layerDesc, BobUiTheme.ACCENT_SKY);

        int contentX = this.winX + 12;
        int innerW = this.winW - 24;

        BobUiTheme.drawCard(ctx, this.font, contentX, this.card1Y, innerW, this.card1H,
                BobUiTheme.ACCENT_SKY, "Шаг 1: Проект",
                "Выберите проект, для которого синхронизируется слой");

        BobUiTheme.drawCard(ctx, this.font, contentX, this.card2Y, innerW, this.card2H,
                BobUiTheme.ACCENT_AMBER, "Шаг 2: Настройте нужный слой",
                "Текущий выбор: " + layerDesc);
        ctx.drawString(this.font, "Подсказка: клавиши ↑ и ↓ на клавиатуре тоже двигают слой",
                contentX + 10, this.card2Y + 31, BobUiTheme.TEXT_MUTED, false);

        BobUiTheme.drawCard(ctx, this.font, contentX, this.card3Y, innerW, this.card3H,
                BobUiTheme.ACCENT_EMERALD, "Шаг 3: Применить у всей бригады", null);

        BobUiTheme.drawFooterDivider(ctx, this.winX, this.footerDividerY, this.winW);
    }
}
