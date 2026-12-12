package me.minecavern.litematicasync;

import fi.dy.masa.litematica.data.DataManager;
import fi.dy.masa.litematica.schematic.placement.SchematicPlacement;
import fi.dy.masa.malilib.gui.GuiBase;
import fi.dy.masa.malilib.gui.GuiTextFieldGeneric;
import fi.dy.masa.malilib.gui.Message;
import fi.dy.masa.malilib.gui.button.ButtonGeneric;
import fi.dy.masa.malilib.render.GuiContext;
import fi.dy.masa.malilib.util.InfoUtils;
import fi.dy.masa.malilib.util.position.LayerRange;
import net.minecraft.core.BlockPos;

import java.util.ArrayList;
import java.util.List;

/**
 * Пошаговый мастер отправки личной .litematic схемы на сервер.
 * Серверные копии скрыты автоматически; выбранная в Litematica схема поднимается наверх списка.
 */
public class MineCavernPushPickerScreen extends GuiBase {
    private final ClientSyncHandler syncHandler;
    private final SchematicPlacement preselectedPlacement;

    private GuiTextFieldGeneric projectIdField;
    private String currentProjectId;
    private boolean autoScan = true;
    private int page = 0;

    private int winX, winY, winW, winH;
    private int card1Y, card1H, card2Y, card2H, footerDividerY;
    private int totalLocalCount = 0;

    public MineCavernPushPickerScreen(ClientSyncHandler syncHandler) {
        this(syncHandler, null);
    }

    public MineCavernPushPickerScreen(ClientSyncHandler syncHandler, SchematicPlacement preselectedPlacement) {
        this.syncHandler = syncHandler;
        this.preselectedPlacement = preselectedPlacement;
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

        boolean compact = this.getScreenHeight() < 310;
        int pageSize = compact ? 4 : 5;

        this.winW = Math.min(468, Math.max(360, this.getScreenWidth() - 24));
        int innerW = this.winW - 24;

        List<String> synced = new ArrayList<>(syncHandler.getSyncedPlacementIds());
        boolean hasChips = !synced.isEmpty();

        this.card1H = hasChips ? 72 : 50;
        this.card2H = 34 + pageSize * 21 + (compact ? 18 : 22);
        this.winH = 60 + this.card1H + 6 + this.card2H + 28;
        this.winX = Math.max(8, (this.getScreenWidth() - this.winW) / 2);
        this.winY = Math.max(4, (this.getScreenHeight() - this.winH) / 2);

        this.card1Y = this.winY + 60;
        this.card2Y = this.card1Y + this.card1H + 6;
        this.footerDividerY = this.card2Y + this.card2H + 5;

        // Фон и карточки рисуются ПЕРВЫМИ, чтобы кнопки и поля были строго поверх
        this.addWidget(BobUiTheme.backgroundLayer(this::drawBackdrop));

        int contentX = this.winX + 12;
        int innerX = contentX + 9;
        int innerCardW = innerW - 18;

        // ============================================================
        // ШАГ 1: ПРОЕКТ И ПАРАМЕТРЫ
        // ============================================================
        int fieldY = this.card1Y + 28;

        int toggleW = 178;
        int fieldW = Math.max(120, innerCardW - toggleW - 6);
        this.projectIdField = new GuiTextFieldGeneric(innerX, fieldY, fieldW, 18, this.font);
        this.projectIdField.setValue(this.currentProjectId);
        this.addTextField(this.projectIdField, null);

        String scanLabel = autoScan
                ? (TXT_GREEN + "● " + TXT_WHITE + "Авто-список блоков: ВКЛ")
                : ("§7○ " + TXT_WHITE + "Авто-список блоков: ВЫКЛ");
        this.addButton(new ButtonGeneric(innerX + fieldW + 6, fieldY - 1, toggleW, 20, scanLabel,
                "ВКЛ — сервер сам посчитает все нужные блоки",
                "из схемы и обновит список требований проекта.",
                "ВЫКЛ — обновится только 3D-голограмма."), (btn, mb) -> {
            this.currentProjectId = this.projectIdField.getValue();
            this.autoScan = !this.autoScan;
            this.initGui();
        });

        if (hasChips) {
            int chipY = fieldY + 23;
            int bx = innerX;
            int maxRight = innerX + innerCardW;
            String curTrim = this.currentProjectId.trim();
            for (int i = 0; i < Math.min(synced.size(), 6); i++) {
                String pid = synced.get(i);
                boolean active = pid.equalsIgnoreCase(curTrim);
                String lbl = (active ? TXT_AQUA + "● " + TXT_WHITE : "") + pid;
                int w = Math.max(54, this.getStringWidth(pid) + (active ? 22 : 14));
                if (bx + w > maxRight) break;
                String display = syncHandler.getSyncedDisplayName(pid);
                this.addButton(new ButtonGeneric(bx, chipY, w, 17, lbl,
                        "Подставить проект «" + display + "» (ID: " + pid + ")"), (btn, mb) -> {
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
        // ШАГ 2: ВЫБОР ВАШЕЙ ЛОКАЛЬНОЙ СХЕМЫ
        // ============================================================
        List<SchematicPlacement> localOnly = collectLocalPlacements();
        this.totalLocalCount = localOnly.size();

        int rowY = this.card2Y + 30;
        if (localOnly.isEmpty()) {
            this.addLabel(innerX, rowY + 6, innerCardW, 12, BobUiTheme.ACCENT_CORAL,
                    "В мире пока нет ваших личных схем Litematica.");
            this.addLabel(innerX, rowY + 21, innerCardW, 12, BobUiTheme.TEXT_SECONDARY,
                    "Нажмите M → Загрузить схему → разместите её в нужном месте,");
            this.addLabel(innerX, rowY + 33, innerCardW, 12, BobUiTheme.TEXT_SECONDARY,
                    "а затем вернитесь сюда. Серверные копии скрыты специально.");
        } else {
            int totalPages = Math.max(1, (localOnly.size() + pageSize - 1) / pageSize);
            this.page = Math.max(0, Math.min(this.page, totalPages - 1));
            SchematicPlacement activeInLitematica = DataManager.getSchematicPlacementManager().getSelectedSchematicPlacement();

            int start = this.page * pageSize;
            int end = Math.min(localOnly.size(), start + pageSize);
            for (int i = start; i < end; i++) {
                SchematicPlacement sp = localOnly.get(i);
                boolean isSelected = sp == activeInLitematica;
                BlockPos o = sp.getOrigin();
                String rot = BobUiTheme.formatRotation(sp.getRotation());
                String mir = BobUiTheme.formatMirror(sp.getMirror());
                String coords = "(" + o.getX() + ", " + o.getY() + ", " + o.getZ() + ", " + rot + mir + ")";

                String prefix = isSelected ? (TXT_GOLD + "★ " + TXT_WHITE) : "⬆ ";
                int coordsW = this.getStringWidth("  " + coords);
                int maxNameW = Math.max(70, innerCardW - coordsW - 26);
                String shortName = BobUiTheme.truncate(this.font, sp.getName(), maxNameW);
                String label = prefix + shortName + "  §7" + coords;

                this.addButton(new ButtonGeneric(innerX, rowY, innerCardW, 19, label,
                        "Отправить «" + sp.getName() + "» на сервер.",
                        "Координаты: " + o.getX() + ", " + o.getY() + ", " + o.getZ() + " | Поворот: " + rot + mir,
                        "Гл. строитель применяет сразу; обычный игрок отправляет на проверку."), (btn, mb) -> {
                    String pid = this.projectIdField.getValue().trim();
                    if (pid.isEmpty()) {
                        InfoUtils.showGuiOrInGameMessage(Message.MessageType.ERROR,
                                "Сначала введите или выберите ID проекта в Шаге 1.");
                        return;
                    }
                    ClientLayoutConfig.get().lastProjectId = pid;
                    ClientLayoutConfig.get().save();
                    ClientUploadSender.pushPlacement(sp, pid, autoScan);
                    this.onClose();
                });
                rowY += 21;
            }

            if (totalPages > 1) {
                int navY = this.card2Y + this.card2H - 22;
                this.addButton(new ButtonGeneric(innerX, navY, 38, 17, "◀", "Предыдущая страница"), (b, m) -> {
                    if (this.page > 0) {
                        this.page--;
                        this.initGui();
                    }
                });
                this.addLabel(innerX + 44, navY + 4, 80, 11, BobUiTheme.TEXT_SECONDARY,
                        "Стр. " + (this.page + 1) + " из " + totalPages);
                this.addButton(new ButtonGeneric(innerX + 120, navY, 38, 17, "▶", "Следующая страница"), (b, m) -> {
                    if (this.page + 1 < totalPages) {
                        this.page++;
                        this.initGui();
                    }
                });
            }
        }

        // ============================================================
        // НИЖНЯЯ ПАНЕЛЬ
        // ============================================================
        int footerY = this.footerDividerY + 5;
        this.addButton(new ButtonGeneric(contentX, footerY, 124, 18, "← В главное меню",
                "Вернуться в главное окно Bob Litematics."), (b, m) ->
                GuiBase.openGui(new MineCavernClientScreen(syncHandler)));

        this.addButton(new ButtonGeneric(this.winX + this.winW - 86, footerY, 74, 18, "Закрыть",
                "Закрыть мастер отправки (Esc)."), (b, m) -> this.onClose());
    }

    private List<SchematicPlacement> collectLocalPlacements() {
        List<SchematicPlacement> localOnly = new ArrayList<>();
        if (this.preselectedPlacement != null && !syncHandler.isServerSyncedPlacement(this.preselectedPlacement)) {
            localOnly.add(this.preselectedPlacement);
            return localOnly;
        }
        SchematicPlacement selected = DataManager.getSchematicPlacementManager().getSelectedSchematicPlacement();
        for (SchematicPlacement sp : DataManager.getSchematicPlacementManager().getAllSchematicsPlacements()) {
            if (!syncHandler.isServerSyncedPlacement(sp)) {
                if (sp == selected) {
                    localOnly.add(0, sp);
                } else {
                    localOnly.add(sp);
                }
            }
        }
        return localOnly;
    }

    private void drawBackdrop(GuiContext ctx) {
        String headerTitle = this.preselectedPlacement != null
                ? "Отправка «" + this.preselectedPlacement.getName() + "»"
                : "Загрузка .litematic на сервер";
        String badge = this.totalLocalCount > 0
                ? ("Найдено: " + this.totalLocalCount)
                : "Нет схем";
        int badgeColor = this.totalLocalCount > 0 ? BobUiTheme.ACCENT_AMBER : BobUiTheme.ACCENT_CORAL;

        BobUiTheme.drawWindow(ctx, this.font, this.winX, this.winY, this.winW, this.winH,
                BobUiTheme.ACCENT_AMBER,
                headerTitle,
                "Координаты, поворот и текущий слой передадутся автоматически",
                badge, badgeColor);

        LayerRange lr = DataManager.getRenderLayerRange();
        BobUiTheme.drawInfoBanner(ctx, this.font, this.winX + 12, this.winY + 39, this.winW - 24, 16,
                BobUiTheme.ACCENT_SKY,
                "Вместе со схемой передастся слой: " + BobUiTheme.describeLayer(lr));

        int contentX = this.winX + 12;
        int innerW = this.winW - 24;

        BobUiTheme.drawCard(ctx, this.font, contentX, this.card1Y, innerW, this.card1H,
                BobUiTheme.ACCENT_SKY, "Шаг 1: Проект и параметры",
                "Введите ID проекта или нажмите на кнопку ниже");

        String step2Sub = this.preselectedPlacement != null
                ? "Нажмите на схему ниже, чтобы отправить её на сервер"
                : "★ — текущая в Litematica (серверные копии скрыты)";
        BobUiTheme.drawCard(ctx, this.font, contentX, this.card2Y, innerW, this.card2H,
                BobUiTheme.ACCENT_AMBER, "Шаг 2: Выберите вашу схему", step2Sub);

        BobUiTheme.drawFooterDivider(ctx, this.winX, this.footerDividerY, this.winW);
    }
}
