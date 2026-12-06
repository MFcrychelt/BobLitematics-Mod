package me.minecavern.litematicasync;

import fi.dy.masa.malilib.gui.GuiBase;
import fi.dy.masa.malilib.gui.Message;
import fi.dy.masa.malilib.gui.button.ButtonGeneric;
import fi.dy.masa.malilib.util.InfoUtils;
import net.minecraft.client.input.MouseButtonEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * Редактор позиции и состава быстрых кнопок Bob Litematics в окне чата.
 */
public class MineCavernHudEditorScreen extends GuiBase {
    private final ClientSyncHandler syncHandler;
    private final ClientLayoutConfig cfg = ClientLayoutConfig.get();
    private int step = 10;

    public MineCavernHudEditorScreen(ClientSyncHandler syncHandler) {
        this.syncHandler = syncHandler;
        this.title = "Bob Litematics — Настройка кнопок в чате";
    }

    @Override
    public void initGui() {
        super.initGui();

        // Живой предпросмотр реальных кнопок панели на текущих (panelX, panelY)
        if (cfg.showButtonsInChat) {
            List<String> previewLabels = new ArrayList<>(List.of("Стройки", "Схемы: ВКЛ", "Меню мода"));
            if (cfg.foremanButtonsInChat) {
                previewLabels.addAll(List.of("⬆ Схема", "📡 Слой всем"));
            }

            int px = clampX(cfg.panelX);
            int py = clampY(cfg.panelY);
            for (String label : previewLabels) {
                int w = Math.max(22, this.getStringWidth(label) + 12);
                this.addButton(new ButtonGeneric(px, py, w, 18, label,
                        "Предпросмотр кнопки в чате. Кликните в любое свободное место экрана, чтобы перенести всю панель туда!"), (btn, mb) ->
                        InfoUtils.showGuiOrInGameMessage(Message.MessageType.INFO, "Кликните в свободное место экрана, чтобы перенести панель!"));
                if (cfg.horizontalLayout) px += w + 3;
                else py += 21;
            }
        }

        // Панель управления редактором внизу по центру
        int cx = Math.max(12, this.getScreenWidth() / 2 - 195);
        int cy = Math.max(80, this.getScreenHeight() - 108);

        this.addLabel(cx, cy, 390, 14, 0xFFFFFF55,
                "Кликните в любое свободное место экрана, чтобы перенести панель | X=" + cfg.panelX + " Y=" + cfg.panelY);
        cy += 18;

        this.addButton(new ButtonGeneric(cx, cy, 46, 20, "← -" + step, "Сдвинуть панель влево"), (b, m) -> move(-step, 0));
        this.addButton(new ButtonGeneric(cx + 50, cy, 46, 20, "→ +" + step, "Сдвинуть панель вправо"), (b, m) -> move(step, 0));
        this.addButton(new ButtonGeneric(cx + 100, cy, 46, 20, "↑ -" + step, "Сдвинуть панель вверх"), (b, m) -> move(0, -step));
        this.addButton(new ButtonGeneric(cx + 150, cy, 46, 20, "↓ +" + step, "Сдвинуть панель вниз"), (b, m) -> move(0, step));
        this.addButton(new ButtonGeneric(cx + 200, cy, 72, 20, "Шаг: " + step + "px",
                "Переключить шаг точного сдвига: 5px / 10px / 25px"), (b, m) -> {
            step = (step == 5) ? 10 : (step == 10 ? 25 : 5);
            this.initGui();
        });
        this.addButton(new ButtonGeneric(cx + 276, cy, 114, 20, cfg.horizontalLayout ? "Вид: В строку" : "Вид: В столбец",
                "Расположить кнопки в одну горизонтальную строку или вертикальный столбец"), (b, m) -> {
            cfg.horizontalLayout = !cfg.horizontalLayout;
            this.initGui();
        });
        cy += 24;

        this.addButton(new ButtonGeneric(cx, cy, 94, 20, "Верх-лево", "Быстро поставить в левый верхний угол"), (b, m) -> setPos(8, 8));
        this.addButton(new ButtonGeneric(cx + 98, cy, 94, 20, "Верх-право", "Быстро поставить в правый верхний угол"),
                (b, m) -> setPos(Math.max(8, this.getScreenWidth() - 320), 8));
        this.addButton(new ButtonGeneric(cx + 196, cy, 94, 20, "Над чатом", "Поставить прямо над строкой ввода чата"),
                (b, m) -> setPos(8, Math.max(8, this.getScreenHeight() - 42)));
        this.addButton(new ButtonGeneric(cx + 294, cy, 96, 20, cfg.showButtonsInChat ? "В чате: ВКЛ" : "В чате: ВЫКЛ",
                "Полностью включить или скрыть панель кнопок в окне чата"), (b, m) -> {
            cfg.showButtonsInChat = !cfg.showButtonsInChat;
            this.initGui();
        });
        cy += 24;

        this.addButton(new ButtonGeneric(cx, cy, 110, 20, "Сбросить", "Вернуть стандартную позицию и настройки"), (b, m) -> {
            cfg.resetDefaults();
            this.initGui();
        });
        this.addButton(new ButtonGeneric(cx + 114, cy, 126, 20, "✔ Сохранить и назад",
                "Сохранить расположение кнопок и вернуться в панель мода"), (b, m) -> {
            cfg.save();
            InfoUtils.showGuiOrInGameMessage(Message.MessageType.SUCCESS, "Настройки кнопок чата сохранены!");
            GuiBase.openGui(new MineCavernClientScreen(syncHandler));
        });
        this.addButton(new ButtonGeneric(cx + 244, cy, 146, 20,
                cfg.foremanButtonsInChat ? "Кнопки прораба: ВКЛ" : "Кнопки прораба: ВЫКЛ",
                "Показать в чате доп. кнопки для Главного строителя: загрузка схемы, Слой-/Слой+ и синхронизация слоя"), (b, m) -> {
            cfg.foremanButtonsInChat = !cfg.foremanButtonsInChat;
            this.initGui();
        });
    }

    @Override
    public boolean onMouseClicked(MouseButtonEvent click, boolean doubleClick) {
        if (super.onMouseClicked(click, doubleClick)) {
            return true;
        }
        setPos((int) click.x(), (int) click.y());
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
