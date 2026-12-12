package me.minecavern.litematicasync;

import fi.dy.masa.malilib.gui.GuiBase;
import fi.dy.masa.malilib.gui.Message;
import fi.dy.masa.malilib.gui.button.ButtonGeneric;
import fi.dy.masa.malilib.render.GuiContext;
import fi.dy.masa.malilib.render.RenderUtils;
import fi.dy.masa.malilib.util.InfoUtils;
import net.minecraft.client.input.MouseButtonEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * Визуальный редактор позиции и состава быстрых кнопок Bob Litematics в окне чата.
 * Показывает живой контур панели прямо на экране и компактный док настроек внизу.
 */
public class MineCavernHudEditorScreen extends GuiBase {
    private final ClientSyncHandler syncHandler;
    private final ClientLayoutConfig cfg = ClientLayoutConfig.get();
    private int step = 10;

    private int dockX, dockY, dockW, dockH;
    private int previewX, previewY, previewW, previewH;

    public MineCavernHudEditorScreen(ClientSyncHandler syncHandler) {
        this.syncHandler = syncHandler;
        this.title = "";
    }

    @Override
    public void initGui() {
        super.initGui();

        // Компактный тёмный док управления внизу по центру
        this.dockW = Math.min(424, Math.max(360, this.getScreenWidth() - 24));
        this.dockH = 132;
        this.dockX = Math.max(8, (this.getScreenWidth() - this.dockW) / 2);
        this.dockY = Math.max(60, this.getScreenHeight() - this.dockH - 10);

        this.previewX = clampX(cfg.panelX);
        this.previewY = clampY(cfg.panelY);
        this.previewW = 0;
        this.previewH = 0;

        // Фон дока и контур предпросмотра рисуются ПЕРВЫМИ, чтобы все кнопки были поверх
        this.addWidget(BobUiTheme.backgroundLayer(this::drawBackdrop));

        // Живой предпросмотр реальных кнопок панели на текущих (panelX, panelY)
        if (cfg.showButtonsInChat) {
            List<String> previewLabels = new ArrayList<>(List.of(
                    "Стройки",
                    TXT_GREEN + "● " + TXT_WHITE + "Схемы",
                    "Меню мода"
            ));
            if (cfg.foremanButtonsInChat) {
                previewLabels.addAll(List.of("⬆ Схема", "📡 Слой всем"));
            }

            int px = this.previewX;
            int py = this.previewY;
            int maxRight = px;
            int maxBottom = py;
            for (String label : previewLabels) {
                int w = Math.max(46, this.getStringWidth(label) + 14);
                this.addButton(new ButtonGeneric(px, py, w, 18, label,
                        "Предпросмотр кнопки в окне чата.",
                        "Кликните в любое свободное место экрана, чтобы перенести всю панель."), (btn, mb) ->
                        InfoUtils.showGuiOrInGameMessage(Message.MessageType.INFO,
                                "Кликните в свободное место экрана, чтобы перенести панель."));
                maxRight = Math.max(maxRight, px + w);
                maxBottom = Math.max(maxBottom, py + 18);
                if (cfg.horizontalLayout) px += w + 3;
                else py += 21;
            }
            this.previewW = maxRight - this.previewX;
            this.previewH = maxBottom - this.previewY;
        }

        int ix = this.dockX + 12;
        int iw = this.dockW - 24;
        int cy = this.dockY + 39;

        // Строка 1: Точный сдвиг и шаг + ориентация
        this.addButton(new ButtonGeneric(ix, cy, 42, 19, "←", "Сдвинуть влево на " + step + " px"), (b, m) -> move(-step, 0));
        this.addButton(new ButtonGeneric(ix + 45, cy, 42, 19, "→", "Сдвинуть вправо на " + step + " px"), (b, m) -> move(step, 0));
        this.addButton(new ButtonGeneric(ix + 90, cy, 42, 19, "↑", "Сдвинуть вверх на " + step + " px"), (b, m) -> move(0, -step));
        this.addButton(new ButtonGeneric(ix + 135, cy, 42, 19, "↓", "Сдвинуть вниз на " + step + " px"), (b, m) -> move(0, step));
        this.addButton(new ButtonGeneric(ix + 181, cy, 78, 19, "Шаг: " + step + "px",
                "Переключить шаг точного сдвига: 5px / 10px / 25px."), (b, m) -> {
            step = (step == 5) ? 10 : (step == 10 ? 25 : 5);
            this.initGui();
        });
        int layoutW = ix + iw - (ix + 263);
        this.addButton(new ButtonGeneric(ix + 263, cy, layoutW, 19,
                cfg.horizontalLayout ? "Вид: В строку" : "Вид: В столбец",
                "Выстроить кнопки в одну горизонтальную строку",
                "или вертикальный столбец."), (b, m) -> {
            cfg.horizontalLayout = !cfg.horizontalLayout;
            this.initGui();
        });
        cy += 23;

        // Строка 2: Быстрые пресеты позиции
        int presetGap = 4;
        int presetW = (iw - presetGap * 2) / 3;
        this.addButton(new ButtonGeneric(ix, cy, presetW, 19, "↖ Верх-лево",
                "Поставить панель в левый верхний угол экрана."), (b, m) -> setPos(8, 8));
        this.addButton(new ButtonGeneric(ix + presetW + presetGap, cy, presetW, 19, "↗ Верх-право",
                "Поставить панель в правый верхний угол экрана."), (b, m) -> {
            int estW = this.previewW > 0 ? this.previewW : 240;
            setPos(Math.max(8, this.getScreenWidth() - estW - 10), 8);
        });
        int thirdW = iw - (presetW + presetGap) * 2;
        this.addButton(new ButtonGeneric(ix + (presetW + presetGap) * 2, cy, thirdW, 19, "↙ Над чатом",
                "Поставить панель прямо над строкой ввода чата."),
                (b, m) -> setPos(8, Math.max(8, this.getScreenHeight() - 42)));
        cy += 23;

        // Строка 3: Вкл/Выкл панели и режим прораба
        int halfGap = 6;
        int halfW1 = (iw - halfGap) / 2;
        int halfW2 = iw - halfGap - halfW1;
        String chatLbl = cfg.showButtonsInChat
                ? (TXT_GREEN + "● " + TXT_WHITE + "Кнопки в чате: ВКЛ")
                : ("§7○ " + TXT_WHITE + "Кнопки в чате: СКРЫТЫ");
        this.addButton(new ButtonGeneric(ix, cy, halfW1, 19, chatLbl,
                "Полностью показать или скрыть быструю панель",
                "в окне чата Minecraft."), (b, m) -> {
            cfg.showButtonsInChat = !cfg.showButtonsInChat;
            this.initGui();
        });

        String foremanLbl = cfg.foremanButtonsInChat
                ? (TXT_GOLD + "● " + TXT_WHITE + "Кнопки прораба: ВКЛ")
                : ("§7○ " + TXT_WHITE + "Кнопки прораба: ВЫКЛ");
        this.addButton(new ButtonGeneric(ix + halfW1 + halfGap, cy, halfW2, 19, foremanLbl,
                "Добавит в чат 2 быстрые кнопки для Главного строителя:",
                "«⬆ Схема» и «📡 Слой всем»."), (b, m) -> {
            cfg.foremanButtonsInChat = !cfg.foremanButtonsInChat;
            this.initGui();
        });
        cy += 24;

        // Строка 4: Сброс и Сохранение
        this.addButton(new ButtonGeneric(ix, cy, 116, 19, "↺ Сбросить",
                "Вернуть стандартное расположение и настройки."), (b, m) -> {
            cfg.resetDefaults();
            this.initGui();
        });

        int saveW = iw - 122;
        this.addButton(new ButtonGeneric(ix + 122, cy, saveW, 19,
                TXT_GREEN + "✔ " + TXT_WHITE + "Сохранить и вернуться в меню",
                "Сохранит положение кнопок и вернёт в главное окно."), (b, m) -> {
            cfg.save();
            InfoUtils.showGuiOrInGameMessage(Message.MessageType.SUCCESS, "Настройки кнопок чата сохранены.");
            GuiBase.openGui(new MineCavernClientScreen(syncHandler));
        });
    }

    private void drawBackdrop(GuiContext ctx) {
        if (cfg.showButtonsInChat && this.previewW > 0 && this.previewH > 0) {
            RenderUtils.drawOutlinedBox(ctx,
                    this.previewX - 3, this.previewY - 3,
                    this.previewW + 6, this.previewH + 6,
                    0x4410B981, BobUiTheme.ACCENT_EMERALD);
            String posTag = "X: " + cfg.panelX + "  Y: " + cfg.panelY;
            int tagY = (this.previewY > 18) ? (this.previewY - 14) : (this.previewY + this.previewH + 6);
            ctx.drawString(this.font, posTag, this.previewX, tagY, BobUiTheme.ACCENT_EMERALD, true);
        }

        String coordsBadge = "X=" + cfg.panelX + "  Y=" + cfg.panelY;
        BobUiTheme.drawWindow(ctx, this.font, this.dockX, this.dockY, this.dockW, this.dockH,
                BobUiTheme.ACCENT_EMERALD,
                "Настройка кнопок в чате",
                "Кликните в любое свободное место экрана, чтобы перенести панель",
                coordsBadge, BobUiTheme.ACCENT_SKY);
    }

    @Override
    public boolean onMouseClicked(MouseButtonEvent click, boolean doubleClick) {
        if (super.onMouseClicked(click, doubleClick)) {
            return true;
        }
        int mx = (int) click.x();
        int my = (int) click.y();
        if (mx >= this.dockX && mx <= this.dockX + this.dockW && my >= this.dockY && my <= this.dockY + this.dockH) {
            return true;
        }
        setPos(mx, my);
        return true;
    }

    private void move(int dx, int dy) {
        setPos(cfg.panelX + dx, cfg.panelY + dy);
    }

    private void setPos(int x, int y) {
        cfg.panelX = clampX(x);
        cfg.panelY = clampY(y);
        this.initGui();
    }

    private int clampX(int x) {
        return Math.max(4, Math.min(Math.max(4, this.getScreenWidth() - 60), x));
    }

    private int clampY(int y) {
        return Math.max(4, Math.min(Math.max(4, this.getScreenHeight() - 24), y));
    }
}
