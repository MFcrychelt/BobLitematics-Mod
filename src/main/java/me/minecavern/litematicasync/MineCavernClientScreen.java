package me.minecavern.litematicasync;

import fi.dy.masa.malilib.gui.GuiBase;
import fi.dy.masa.malilib.gui.button.ButtonGeneric;
import fi.dy.masa.malilib.util.LayerMode;
import net.minecraft.client.Minecraft;

/**
 * Главное окно Bob Litematics, разделённое на 3 понятные зоны ответственности (всего 7 кнопок):
 *  - ЗОНА 1 (Зелёная): СЕРВЕР — открыть меню строек и свои проекты.
 *  - ЗОНА 2 (Голубая): ОТОБРАЖЕНИЕ — видимость схем и границ только у вас на экране.
 *  - ЗОНА 3 (Золотая): ГЛАВНЫЙ СТРОИТЕЛЬ — отправка .litematic и отдельное окно слоёв для бригады.
 */
public class MineCavernClientScreen extends GuiBase {
    private final ClientSyncHandler syncHandler;

    public MineCavernClientScreen(ClientSyncHandler syncHandler) {
        this.syncHandler = syncHandler;
        this.title = "Bob Litematics — Главное меню";
    }

    @Override
    public void initGui() {
        super.initGui();

        int colW = 195;
        int gap = 22;
        int leftX = 20;
        int rightX = leftX + colW + gap;
        int topY = 30;

        // ============================================================
        // ЗОНА 1 (СЛЕВА СВЕРХУ): СЕРВЕР — проекты, ресурсы, награды
        // ============================================================
        int y1 = topY;
        this.addLabel(leftX, y1, colW, 13, 0xFF55FF55, "■ СЕРВЕР");
        this.addLabel(leftX, y1 + 12, colW, 11, 0xFFAAAAAA, "Стройки, склад и награды");
        y1 += 28;

        this.addButton(new ButtonGeneric(leftX, y1, colW, 20, "📋 Все стройки (/bob)",
                "Открывает главное меню сервера: список строек, поиск, нужные ресурсы, склад и квесты"), (b, m) -> {
            this.onClose();
            runServerCommand("bob");
        });
        y1 += 24;

        this.addButton(new ButtonGeneric(leftX, y1, colW, 20, "📁 Мои проекты (/bob list)",
                "Показывает только те стройки, в которых вы участвуете или являетесь Главным строителем"), (b, m) -> {
            this.onClose();
            runServerCommand("bob list");
        });

        // ============================================================
        // ЗОНА 2 (СЛЕВА СНИЗУ): ОТОБРАЖЕНИЕ — только на вашем экране
        // ============================================================
        int y2 = y1 + 38;
        this.addLabel(leftX, y2, colW, 13, 0xFF55FFFF, "■ ОТОБРАЖЕНИЕ У ВАС");
        this.addLabel(leftX, y2 + 12, colW, 11, 0xFFAAAAAA, "Других игроков не затрагивает");
        y2 += 28;

        boolean visible = syncHandler.isGloballyVisible();
        this.addButton(new ButtonGeneric(leftX, y2, colW, 20,
                visible ? "👁 Схемы в мире: ВИДНЫ" : "👁 Схемы в мире: СКРЫТЫ",
                "Включает или прячет полупрозрачные 3D-постройки Litematica на вашем экране"), (b, m) -> {
            syncHandler.toggleAllPlacements();
            this.initGui();
        });
        y2 += 24;

        this.addButton(new ButtonGeneric(leftX, y2, colW, 20, "🧱 Границы зон (Вкл/Выкл)",
                "Показывает или скрывает цветные стены территорий: зелёная — стройка, жёлтая — склад"), (b, m) ->
                runServerCommand("bob borders"));
        y2 += 24;

        this.addButton(new ButtonGeneric(leftX, y2, colW, 20, "🔄 Скачать схемы заново",
                "Заново загрузит актуальные схемы с сервера, если голограмма пропала"), (b, m) -> {
            runServerCommand("bob sync");
            this.onClose();
        });

        // ============================================================
        // ЗОНА 3 (СПРАВА): ГЛАВНЫЙ СТРОИТЕЛЬ — отправка схем и слоёв
        // ============================================================
        int y3 = topY;
        this.addLabel(rightX, y3, colW, 13, 0xFFFFAA00, "■ ГЛАВНОМУ СТРОИТЕЛЮ");
        this.addLabel(rightX, y3 + 12, colW, 11, 0xFFAAAAAA, "Управление схемами для бригады");
        y3 += 28;

        this.addButton(new ButtonGeneric(rightX, y3, colW, 20, "⬆ Загрузить .litematic →",
                "Открывает пошаговый мастер отправки вашей личной схемы в проект на сервере"), (b, m) ->
                GuiBase.openGui(new MineCavernPushPickerScreen(syncHandler)));
        y3 += 24;

        this.addButton(new ButtonGeneric(rightX, y3, colW, 20, "📐 Слои для бригады →",
                "Открывает окно выбора проекта и синхронизации текущего слоя Litematica всем участникам"), (b, m) ->
                GuiBase.openGui(new MineCavernLayerSyncScreen(syncHandler)));

        // ============================================================
        // ЗОНА 4 (СПРАВА СНИЗУ): НАСТРОЙКА КНОПОК В ЧАТЕ
        // ============================================================
        int y4 = y2 + 24;
        this.addLabel(rightX, y4 - 16, colW, 12, 0xFFAAAAAA, "■ ИНТЕРФЕЙС");
        this.addButton(new ButtonGeneric(rightX, y4, colW, 20, "⚙ Кнопки в окне чата",
                "Передвинуть, скрыть или настроить быстрые кнопки в чате"), (b, m) ->
                GuiBase.openGui(new MineCavernHudEditorScreen(syncHandler)));
    }

    public static String localizeLayerMode(LayerMode mode) {
        if (mode == null) return "Все слои";
        return switch (mode) {
            case ALL -> "Все слои";
            case SINGLE_LAYER -> "1 слой";
            case ALL_BELOW -> "Всё ниже";
            case ALL_ABOVE -> "Всё выше";
            case LAYER_RANGE -> "Диапазон";
        };
    }

    private void runServerCommand(String cmdWithoutSlash) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.player.connection != null) {
            mc.player.connection.sendCommand(cmdWithoutSlash);
        }
    }
}
