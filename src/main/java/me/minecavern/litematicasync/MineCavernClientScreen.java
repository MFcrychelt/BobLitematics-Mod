package me.minecavern.litematicasync;

import fi.dy.masa.litematica.data.DataManager;
import fi.dy.masa.malilib.gui.GuiBase;
import fi.dy.masa.malilib.gui.button.ButtonGeneric;
import fi.dy.masa.malilib.render.GuiContext;
import fi.dy.masa.malilib.util.LayerMode;
import fi.dy.masa.malilib.util.position.LayerRange;

/**
 * Главное окно Bob Litematics.
 * Центрированный карточный интерфейс с живым статусом схем, быстрыми серверными действиями
 * и инструментами Главного строителя.
 */
public class MineCavernClientScreen extends GuiBase {
    private final ClientSyncHandler syncHandler;

    private int winX, winY, winW, winH;
    private int leftX, rightX, colW;
    private int cardsY;
    private int leftTopH, leftBottomY, leftBottomH;
    private int rightTopH, rightBottomY, rightBottomH;
    private int footerDividerY;

    public MineCavernClientScreen(ClientSyncHandler syncHandler) {
        this.syncHandler = syncHandler;
        this.title = "";
    }

    @Override
    public void initGui() {
        super.initGui();

        this.winW = Math.min(464, Math.max(360, this.getScreenWidth() - 24));
        this.winH = 268;
        this.winX = Math.max(8, (this.getScreenWidth() - this.winW) / 2);
        this.winY = Math.max(4, (this.getScreenHeight() - this.winH) / 2);

        int pad = 12;
        int colGap = 10;
        this.colW = (this.winW - pad * 2 - colGap) / 2;
        this.leftX = this.winX + pad;
        this.rightX = this.leftX + this.colW + colGap;

        int innerPad = 9;
        int btnW = this.colW - innerPad * 2;
        int halfGap = 4;
        int halfW1 = (btnW - halfGap) / 2;
        int halfW2 = btnW - halfGap - halfW1;

        this.cardsY = this.winY + 60;
        this.leftTopH = 74;
        this.leftBottomY = this.cardsY + this.leftTopH + 6;
        this.leftBottomH = 96;
        this.rightTopH = 100;
        this.rightBottomY = this.cardsY + this.rightTopH + 6;
        this.rightBottomH = 70;
        this.footerDividerY = this.leftBottomY + this.leftBottomH + 6;

        // Фон и карточки добавляются ПЕРВЫМИ, чтобы все кнопки и подсказки всегда были поверх них
        this.addWidget(BobUiTheme.backgroundLayer(this::drawBackdrop));

        // ============================================================
        // КАРТОЧКА 1 (СЛЕВА СВЕРХУ): СЕРВЕР И СТРОЙКИ
        // ============================================================
        int y1 = this.cardsY + 30;
        this.addButton(new ButtonGeneric(this.leftX + innerPad, y1, btnW, 19,
                "📋 Все стройки (/bob)",
                "Открывает главное меню строек на сервере:",
                "список проектов, нужные блоки, склад и квесты."), (b, m) -> {
            this.onClose();
            BobUiTheme.runServerCommand("bob");
        });

        int y1b = y1 + 22;
        this.addButton(new ButtonGeneric(this.leftX + innerPad, y1b, halfW1, 18,
                "📁 Мои проекты",
                "Показывает только ваши стройки",
                "и вашу роль в каждой из них (/bob list)."), (b, m) -> {
            this.onClose();
            BobUiTheme.runServerCommand("bob list");
        });

        this.addButton(new ButtonGeneric(this.leftX + innerPad + halfW1 + halfGap, y1b, halfW2, 18,
                "🎁 Награды",
                "Открывает выдачу выигранных предметов",
                "за участие в завершённых стройках (/bob claim)."), (b, m) -> {
            this.onClose();
            BobUiTheme.runServerCommand("bob claim");
        });

        // ============================================================
        // КАРТОЧКА 2 (СЛЕВА СНИЗУ): ВИД НА ВАШЕМ ЭКРАНЕ
        // ============================================================
        int y2 = this.leftBottomY + 30;

        boolean visible = syncHandler.isGloballyVisible();
        int count = syncHandler.getSyncedCount();
        String visLabel = visible
                ? (TXT_GREEN + "● " + TXT_WHITE + "Схемы в мире: ВИДНЫ" + (count > 0 ? " (" + count + ")" : ""))
                : ("§7○ " + TXT_WHITE + "Схемы в мире: СКРЫТЫ");
        this.addButton(new ButtonGeneric(this.leftX + innerPad, y2, btnW, 19, visLabel,
                "Мгновенно включает или скрывает все серверные 3D-схемы",
                "Litematica. Ваши личные схемы не затрагиваются."), (b, m) -> {
            syncHandler.toggleAllPlacements();
            this.initGui();
        });

        int y2b = y2 + 22;
        this.addButton(new ButtonGeneric(this.leftX + innerPad, y2b, halfW1, 18,
                "🧱 Границы зон",
                "Показать или скрыть 3D-стены территорий:",
                "зелёная — зона стройки, жёлтая — склад (/bob borders)."), (b, m) ->
                BobUiTheme.runServerCommand("bob borders"));

        this.addButton(new ButtonGeneric(this.leftX + innerPad + halfW1 + halfGap, y2b, halfW2, 18,
                "📊 HUD зоны",
                "Включить или отключить полосу прогресса",
                "при входе на территорию стройки (/bob hud)."), (b, m) ->
                BobUiTheme.runServerCommand("bob hud"));

        int y2c = y2b + 21;
        this.addButton(new ButtonGeneric(this.leftX + innerPad, y2c, btnW, 18,
                "🔄 Обновить схемы с сервера",
                "Повторно запросит актуальные .litematic схемы",
                "с сервера, если голограмма пропала (/bob sync)."), (b, m) -> {
            BobUiTheme.runServerCommand("bob sync");
            this.onClose();
        });

        // ============================================================
        // КАРТОЧКА 3 (СПРАВА СВЕРХУ): ГЛАВНОМУ СТРОИТЕЛЮ
        // ============================================================
        int y3 = this.cardsY + 30;
        this.addButton(new ButtonGeneric(this.rightX + innerPad, y3, btnW, 20,
                "⬆ Загрузить .litematic  →",
                "Пошаговый мастер отправки вашей личной схемы",
                "в проект на сервере (серверные копии скрыты)."), (b, m) ->
                GuiBase.openGui(new MineCavernPushPickerScreen(syncHandler)));

        int y3b = y3 + 23;
        this.addButton(new ButtonGeneric(this.rightX + innerPad, y3b, btnW, 20,
                "📐 Слои для бригады  →",
                "Быстро переключить этаж в Litematica (±1, ±5)",
                "и синхронизировать этот слой всем участникам."), (b, m) ->
                GuiBase.openGui(new MineCavernLayerSyncScreen(syncHandler)));

        int y3c = y3b + 23;
        this.addButton(new ButtonGeneric(this.rightX + innerPad, y3c, btnW, 20,
                "🎨 Подмена блоков  →",
                "Удобный каталог с поиском: замените обычный блок",
                "в схеме на кастомный блок сервера."), (b, m) ->
                GuiBase.openGui(new MineCavernBlockReplaceScreen(syncHandler)));

        // ============================================================
        // КАРТОЧКА 4 (СПРАВА СНИЗУ): ИНТЕРФЕЙС
        // ============================================================
        ClientLayoutConfig cfg = ClientLayoutConfig.get();
        String chatStatus = cfg.showButtonsInChat
                ? (cfg.foremanButtonsInChat ? "Включены (режим прораба)" : "Включены (компактный вид)")
                : "Скрыты";
        this.addButton(new ButtonGeneric(this.rightX + innerPad, this.rightBottomY + 43, btnW, 20,
                "⚙ Настроить кнопки в чате  →",
                "Передвинуть, скрыть или изменить состав быстрых",
                "кнопок в окне чата. Сейчас: " + chatStatus + "."), (b, m) ->
                GuiBase.openGui(new MineCavernHudEditorScreen(syncHandler)));

        // ============================================================
        // НИЖНЯЯ ПАНЕЛЬ
        // ============================================================
        this.addButton(new ButtonGeneric(this.winX + this.winW - 86, this.footerDividerY + 5, 74, 18,
                "Закрыть",
                "Закрыть окно Bob Litematics (клавиша Esc)."), (b, m) -> this.onClose());
    }

    private void drawBackdrop(GuiContext ctx) {
        boolean visible = syncHandler.isGloballyVisible();
        int count = syncHandler.getSyncedCount();
        String badgeText = visible
                ? ("● Схемы: " + (count > 0 ? count + " акт." : "ВКЛ"))
                : "○ Схемы скрыты";
        int badgeColor = visible ? BobUiTheme.ACCENT_EMERALD : BobUiTheme.ACCENT_SLATE;

        BobUiTheme.drawWindow(ctx, this.font, this.winX, this.winY, this.winW, this.winH,
                BobUiTheme.ACCENT_EMERALD,
                "Bob Litematics",
                "Быстрое управление стройками и 3D-схемами",
                badgeText, badgeColor);

        // Живая строка статуса под шапкой
        LayerRange lr = DataManager.getRenderLayerRange();
        String activePid = ClientLayoutConfig.get().lastProjectId;
        StringBuilder status = new StringBuilder("Слой: ").append(BobUiTheme.describeLayer(lr));
        if (activePid != null && !activePid.isBlank()) {
            String cleanName = syncHandler.getSyncedDisplayName(activePid.trim());
            status.append("   |   Проект: ").append(cleanName);
        }
        BobUiTheme.drawInfoBanner(ctx, this.font, this.winX + 12, this.winY + 39, this.winW - 24, 16,
                BobUiTheme.ACCENT_SKY, status.toString());

        // 4 логические карточки
        BobUiTheme.drawCard(ctx, this.font, this.leftX, this.cardsY, this.colW, this.leftTopH,
                BobUiTheme.ACCENT_EMERALD, "Сервер и стройки", "Проекты, ресурсы и награды");

        BobUiTheme.drawCard(ctx, this.font, this.leftX, this.leftBottomY, this.colW, this.leftBottomH,
                BobUiTheme.ACCENT_SKY, "Вид на вашем экране", "Не затрагивает других игроков");

        BobUiTheme.drawCard(ctx, this.font, this.rightX, this.cardsY, this.colW, this.rightTopH,
                BobUiTheme.ACCENT_AMBER, "Главному строителю", "Схемы, слои и блоки бригады");

        ClientLayoutConfig cfg = ClientLayoutConfig.get();
        String chatSummary = cfg.showButtonsInChat
                ? (cfg.foremanButtonsInChat ? "В чате: все кнопки (прораб)" : "В чате: 3 быстрые кнопки")
                : "Кнопки в окне чата скрыты";
        BobUiTheme.drawCard(ctx, this.font, this.rightX, this.rightBottomY, this.colW, this.rightBottomH,
                BobUiTheme.ACCENT_SLATE, "Интерфейс", "Быстрая панель в окне чата");
        ctx.drawString(this.font, BobUiTheme.truncate(this.font, chatSummary, this.colW - 20),
                this.rightX + 10, this.rightBottomY + 29, BobUiTheme.TEXT_MUTED, false);

        // Футер
        BobUiTheme.drawFooterDivider(ctx, this.winX, this.footerDividerY, this.winW);
        ctx.drawString(this.font, "Наведите на любую кнопку для подсказки, Esc — закрыть",
                this.winX + 12, this.footerDividerY + 10, BobUiTheme.TEXT_MUTED, false);
    }

    public static String localizeLayerMode(LayerMode mode) {
        return BobUiTheme.localizeLayerMode(mode);
    }
}
