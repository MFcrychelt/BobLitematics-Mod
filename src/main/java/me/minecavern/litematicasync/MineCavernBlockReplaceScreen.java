package me.minecavern.litematicasync;

import fi.dy.masa.malilib.gui.GuiBase;
import fi.dy.masa.malilib.gui.GuiTextFieldGeneric;
import fi.dy.masa.malilib.gui.Message;
import fi.dy.masa.malilib.gui.button.ButtonGeneric;
import fi.dy.masa.malilib.render.GuiContext;
import fi.dy.masa.malilib.util.GuiUtils;
import fi.dy.masa.malilib.util.InfoUtils;
import net.minecraft.client.Minecraft;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Удобный каталог подмены блоков: обычный блок-плейсхолдер → кастомный блок сервера.
 * Поддерживает живой поиск по названию и ID, фильтр по редкости, пакетную очередь замен
 * и сохраняет все введённые поля при переключении вкладок и страниц.
 */
public class MineCavernBlockReplaceScreen extends GuiBase {
    private static final String[][] QUICK_PLACEHOLDERS = {
            {"EMERALD_BLOCK", "Изумруд"},
            {"DIAMOND_BLOCK", "Алмаз"},
            {"GOLD_BLOCK", "Золото"},
            {"IRON_BLOCK", "Железо"},
            {"REDSTONE_BLOCK", "Редстоун"},
            {"LAPIS_BLOCK", "Лазурит"}
    };

    private final ClientSyncHandler syncHandler;
    private GuiTextFieldGeneric projectField;
    private GuiTextFieldGeneric placeholderField;
    private GuiTextFieldGeneric searchField;

    private String currentProjectId;
    private String currentPlaceholder;
    private String searchQuery = "";
    private boolean restoreSearchFocus = false;
    private boolean searchRefreshQueued = false;

    private String category = BlockReplaceCatalog.CATEGORY_ALL;
    private int catalogPage = 0;
    private BlockReplaceCatalog.Entry selected;
    private final Map<String, BlockReplaceCatalog.Entry> pending = new LinkedHashMap<>();

    private int winX, winY, winW, winH;
    private int card1Y, card1H, card2Y, card2H, card3Y, card3H, footerDividerY;
    private int matchedCount = 0;

    public MineCavernBlockReplaceScreen(ClientSyncHandler syncHandler) {
        this.syncHandler = syncHandler;
        String savedProj = ClientLayoutConfig.get().lastProjectId;
        this.currentProjectId = savedProj != null ? savedProj.trim() : "";
        this.currentPlaceholder = savedPlaceholder();
        this.selected = BlockReplaceCatalog.ENTRIES.get(0);
        this.title = "";
    }

    @Override
    public void initGui() {
        syncFieldsToState();
        super.initGui();

        boolean compact = this.getScreenHeight() < 316;
        int gridRows = compact ? 2 : 3;
        int pageSize = gridRows * 3;

        this.winW = Math.min(486, Math.max(380, this.getScreenWidth() - 20));
        int innerW = this.winW - 24;

        this.card1H = 66;
        this.card2H = 74 + gridRows * 20 + 22;
        this.card3H = 44;
        this.winH = 42 + this.card1H + 5 + this.card2H + 5 + this.card3H + 26;
        this.winX = Math.max(6, (this.getScreenWidth() - this.winW) / 2);
        this.winY = Math.max(3, (this.getScreenHeight() - this.winH) / 2);

        this.card1Y = this.winY + 40;
        this.card2Y = this.card1Y + this.card1H + 5;
        this.card3Y = this.card2Y + this.card2H + 5;
        this.footerDividerY = this.card3Y + this.card3H + 4;

        // Фон и карточки рисуются ПЕРВЫМИ, чтобы кнопки и поля были строго поверх
        this.addWidget(BobUiTheme.backgroundLayer(this::drawBackdrop));

        int contentX = this.winX + 12;
        int innerX = contentX + 9;
        int innerCardW = innerW - 18;

        // ============================================================
        // ШАГ 1: ПРОЕКТ (СЛЕВА) + ОБЫЧНЫЙ ПЛЕЙСХОЛДЕР (СПРАВА)
        // ============================================================
        int colGap = 10;
        int leftW = (innerCardW - colGap) / 2 - 14;
        int rightW = innerCardW - colGap - leftW;
        int leftColX = innerX;
        int rightColX = leftColX + leftW + colGap;

        int row1Y = this.card1Y + 22;
        this.projectField = new GuiTextFieldGeneric(leftColX, row1Y, leftW, 17, this.font);
        this.projectField.setValue(this.currentProjectId);
        this.addTextField(this.projectField, null);

        List<String> synced = new ArrayList<>(syncHandler.getSyncedPlacementIds());
        int chipX = leftColX;
        String curPid = this.currentProjectId.trim();
        for (int i = 0; i < Math.min(3, synced.size()); i++) {
            String pid = synced.get(i);
            boolean active = pid.equalsIgnoreCase(curPid);
            int w = Math.max(46, Math.min(leftW, this.getStringWidth(pid) + (active ? 18 : 12)));
            if (chipX + w > leftColX + leftW) break;
            String lbl = (active ? TXT_AQUA + "● " + TXT_WHITE : "") + pid;
            this.addButton(new ButtonGeneric(chipX, row1Y + 21, w, 16, lbl,
                    "Выбрать проект «" + syncHandler.getSyncedDisplayName(pid) + "»"), (b, m) -> {
                this.currentProjectId = pid;
                this.projectField.setValue(pid);
                ClientLayoutConfig.get().lastProjectId = pid;
                ClientLayoutConfig.get().save();
                this.initGui();
            });
            chipX += w + 3;
        }

        this.placeholderField = new GuiTextFieldGeneric(rightColX, row1Y, rightW, 17, this.font);
        this.placeholderField.setValue(this.currentPlaceholder);
        this.addTextField(this.placeholderField, null);

        int qx = rightColX;
        int qCount = QUICK_PLACEHOLDERS.length;
        int qBtnW = (rightW - (qCount - 1) * 2) / qCount;
        String curPh = this.currentPlaceholder.trim().toUpperCase(Locale.ROOT);
        for (int i = 0; i < qCount; i++) {
            String matId = QUICK_PLACEHOLDERS[i][0];
            String shortRu = QUICK_PLACEHOLDERS[i][1];
            boolean active = matId.equals(curPh);
            int bw = (i == qCount - 1) ? (rightColX + rightW - qx) : qBtnW;
            String lbl = (active ? TXT_GOLD : "") + BobUiTheme.truncate(this.font, shortRu, bw - 4);
            this.addButton(new ButtonGeneric(qx, row1Y + 21, bw, 16, lbl,
                    "Подставить обычный блок: " + matId,
                    "Все такие блоки в схеме будут заменены на выбранный кастомный."), (b, m) -> {
                this.currentPlaceholder = matId;
                this.placeholderField.setValue(matId);
                this.initGui();
            });
            qx += bw + 2;
        }

        // ============================================================
        // ШАГ 2: ПОИСК + КАТЕГОРИИ + СЕТКА КАСТОМНЫХ БЛОКОВ
        // ============================================================
        int searchY = this.card2Y + 22;

        int clearW = 20;
        int searchW = innerCardW - clearW - 4;
        this.searchField = new GuiTextFieldGeneric(innerX, searchY, searchW, 17, this.font);
        this.searchField.setValue(this.searchQuery);
        if (this.restoreSearchFocus) {
            this.searchField.setFocusedWrapper(true);
            this.restoreSearchFocus = false;
        }
        this.addTextField(this.searchField, tf -> {
            String next = tf.getValue();
            if (!next.equals(this.searchQuery)) {
                this.searchQuery = next;
                this.catalogPage = 0;
                scheduleSearchRefresh();
            }
            return true;
        });

        this.addButton(new ButtonGeneric(innerX + searchW + 4, searchY - 1, clearW, 19, "✕",
                "Очистить строку поиска"), (b, m) -> {
            if (!this.searchQuery.isEmpty()) {
                this.searchQuery = "";
                this.catalogPage = 0;
                this.restoreSearchFocus = true;
                this.initGui();
            }
        });

        // Вкладки категорий
        int tabY = searchY + 21;
        int tabCount = BlockReplaceCatalog.CATEGORY_KEYS.length;
        int tabGap = 3;
        int tabW = (innerCardW - (tabCount - 1) * tabGap) / tabCount;
        int tx = innerX;
        for (int i = 0; i < tabCount; i++) {
            String key = BlockReplaceCatalog.CATEGORY_KEYS[i];
            String name = BlockReplaceCatalog.CATEGORY_NAMES[i];
            boolean active = key.equals(this.category);
            int bw = (i == tabCount - 1) ? (innerX + innerCardW - tx) : tabW;
            String lbl = (active ? TXT_GOLD + "● " + TXT_WHITE : "") + name;
            this.addButton(new ButtonGeneric(tx, tabY, bw, 17, lbl,
                    "Фильтр каталога: " + name), (b, m) -> {
                this.category = key;
                this.catalogPage = 0;
                List<BlockReplaceCatalog.Entry> nextList = BlockReplaceCatalog.search(this.category, this.searchQuery);
                if (!nextList.isEmpty()) this.selected = nextList.get(0);
                this.initGui();
            });
            tx += bw + tabGap;
        }

        // Сетка блоков
        List<BlockReplaceCatalog.Entry> entries = BlockReplaceCatalog.search(this.category, this.searchQuery);
        this.matchedCount = entries.size();
        int pages = Math.max(1, (entries.size() + pageSize - 1) / pageSize);
        this.catalogPage = Math.max(0, Math.min(this.catalogPage, pages - 1));

        int gridY = tabY + 22;
        int cellGap = 4;
        int cellW = (innerCardW - cellGap * 2) / 3;

        if (entries.isEmpty()) {
            this.addLabel(innerX, gridY + 12, innerCardW, 12, BobUiTheme.ACCENT_CORAL,
                    "По запросу «" + this.searchQuery + "» ничего не найдено.");
            this.addLabel(innerX, gridY + 26, innerCardW, 12, BobUiTheme.TEXT_SECONDARY,
                    "Попробуйте другое слово (например: мрамор, лампа, столб) или вкладку «Все».");
        } else {
            int start = this.catalogPage * pageSize;
            for (int i = 0; i < pageSize; i++) {
                int index = start + i;
                if (index >= entries.size()) break;
                BlockReplaceCatalog.Entry entry = entries.get(index);
                boolean isSel = this.selected != null && this.selected.id().equals(entry.id());
                int bx = innerX + (i % 3) * (cellW + cellGap);
                int by = gridY + (i / 3) * 20;
                int bw = (i % 3 == 2) ? (innerX + innerCardW - bx) : cellW;

                String colorCode = BlockReplaceCatalog.rarityColorCode(entry.category());
                String prefix = isSel ? (TXT_GREEN + "▶ " + colorCode) : colorCode;
                String shortName = BobUiTheme.truncate(this.font, entry.name(), bw - (isSel ? 18 : 10));

                this.addButton(new ButtonGeneric(bx, by, bw, 18, prefix + shortName,
                        colorCode + entry.name() + TXT_RST,
                        "Редкость: " + BlockReplaceCatalog.rarityName(entry.category())
                                + ", ценность: +" + entry.value() + " к прогрессу"), (b, m) -> {
                    this.selected = entry;
                    this.initGui();
                });
            }
        }

        // Пагинация + подпись выбранного блока
        int navY = this.card2Y + this.card2H - 21;
        this.addButton(new ButtonGeneric(innerX, navY, 32, 17, "◀", "Предыдущая страница"), (b, m) -> {
            if (this.catalogPage > 0) {
                this.catalogPage--;
                this.initGui();
            }
        });
        this.addLabel(innerX + 36, navY + 4, 62, 11, BobUiTheme.TEXT_SECONDARY,
                "Стр. " + (this.catalogPage + 1) + "/" + pages);
        this.addButton(new ButtonGeneric(innerX + 96, navY, 32, 17, "▶", "Следующая страница"), (b, m) -> {
            if (this.catalogPage + 1 < pages) {
                this.catalogPage++;
                this.initGui();
            }
        });

        if (this.selected != null) {
            String selInfo = "Выбран: " + this.selected.name() + " (+" + this.selected.value() + ")";
            int infoX = innerX + 136;
            int infoW = innerX + innerCardW - infoX;
            this.addLabel(infoX, navY + 4, infoW, 11, BobUiTheme.ACCENT_AMBER,
                    BobUiTheme.truncate(this.font, selInfo, infoW));
        }

        // ============================================================
        // ШАГ 3: ПАКЕТ ЗАМЕН
        // ============================================================
        int actY = this.card3Y + 21;
        int ax = innerX;
        this.addButton(new ButtonGeneric(ax, actY, 132, 18, "➕ Добавить в пакет",
                "Добавит пару «плейсхолдер → выбранный блок» в пакет,",
                "чтобы отправить сразу несколько замен одной кнопкой."), (b, m) -> addPending());
        ax += 136;

        if (!this.pending.isEmpty()) {
            this.addButton(new ButtonGeneric(ax, actY, 72, 18, "↩ Убрать",
                    "Удалить последнюю добавленную замену из пакета."), (b, m) -> removeLastPending());
            ax += 76;

            this.addButton(new ButtonGeneric(ax, actY, 70, 18, "🗑 Очистить",
                    "Очистить весь пакет замен."), (b, m) -> {
                this.pending.clear();
                this.initGui();
            });
            ax += 74;
        }

        String queueSummary = buildQueueSummary();
        int qSumW = Math.max(40, innerX + innerCardW - ax);
        this.addLabel(ax + 4, actY + 4, qSumW, 11,
                this.pending.isEmpty() ? BobUiTheme.TEXT_MUTED : BobUiTheme.ACCENT_EMERALD,
                BobUiTheme.truncate(this.font, queueSummary, qSumW));

        // ============================================================
        // НИЖНЯЯ ПАНЕЛЬ
        // ============================================================
        int footerY = this.footerDividerY + 4;

        String applyLabel = this.pending.isEmpty()
                ? (TXT_GREEN + "✔ " + TXT_WHITE + "Применить замену")
                : (TXT_GREEN + "✔ " + TXT_WHITE + "Применить пакет (" + this.pending.size() + ")");
        this.addButton(new ButtonGeneric(contentX, footerY, 158, 19, applyLabel,
                this.pending.isEmpty()
                        ? "Сразу отправит текущую пару плейсхолдер → выбранный блок на сервер."
                        : "Отправит на сервер все замены из пакета (" + this.pending.size() + " шт.)."),
                (b, m) -> applyAll());

        this.addButton(new ButtonGeneric(contentX + 163, footerY, 134, 19, "📋 Замены проекта",
                "Выведет в чат список всех уже настроенных",
                "подмен блоков для выбранного проекта."), (b, m) -> {
            String project = this.projectField != null ? this.projectField.getValue().trim() : "";
            if (project.isEmpty()) {
                InfoUtils.showGuiOrInGameMessage(Message.MessageType.ERROR, "Сначала выберите или введите ID проекта.");
                return;
            }
            BobUiTheme.runServerCommand("bob replace list " + project);
            this.onClose();
        });

        this.addButton(new ButtonGeneric(this.winX + this.winW - 102, footerY, 90, 19, "← Назад",
                "Вернуться в главное окно Bob Litematics."), (b, m) ->
                GuiBase.openGui(new MineCavernClientScreen(syncHandler)));
    }

    private void syncFieldsToState() {
        if (this.projectField != null) this.currentProjectId = this.projectField.getValue();
        if (this.placeholderField != null) this.currentPlaceholder = this.placeholderField.getValue();
        if (this.searchField != null) this.searchQuery = this.searchField.getValue();
    }

    private void scheduleSearchRefresh() {
        if (this.searchRefreshQueued) return;
        this.searchRefreshQueued = true;
        Minecraft.getInstance().execute(() -> {
            this.searchRefreshQueued = false;
            if (GuiUtils.getCurrentScreen() == this) {
                this.restoreSearchFocus = true;
                this.initGui();
            }
        });
    }

    private String buildQueueSummary() {
        if (this.pending.isEmpty()) {
            return "Пакет пуст — можно применить сразу";
        }
        StringBuilder sb = new StringBuilder("В пакете (").append(this.pending.size()).append("): ");
        int i = 0;
        for (Map.Entry<String, BlockReplaceCatalog.Entry> e : this.pending.entrySet()) {
            if (i > 0) sb.append(", ");
            sb.append(shortMaterial(e.getKey())).append("→").append(e.getValue().name());
            i++;
            if (i >= 2 && this.pending.size() > 2) {
                sb.append("…");
                break;
            }
        }
        return sb.toString();
    }

    private void removeLastPending() {
        if (this.pending.isEmpty()) return;
        String lastKey = null;
        for (Iterator<String> it = this.pending.keySet().iterator(); it.hasNext(); ) {
            lastKey = it.next();
        }
        if (lastKey != null) {
            this.pending.remove(lastKey);
        }
        this.initGui();
    }

    private void addPending() {
        syncFieldsToState();
        String placeholder = this.currentPlaceholder.trim().toUpperCase(Locale.ROOT);
        if (placeholder.isEmpty()) {
            InfoUtils.showGuiOrInGameMessage(Message.MessageType.ERROR, "Введите обычный блок-плейсхолдер.");
            return;
        }
        if (this.selected == null) {
            InfoUtils.showGuiOrInGameMessage(Message.MessageType.ERROR, "Выберите кастомный блок в каталоге.");
            return;
        }
        this.pending.put(placeholder, this.selected);
        InfoUtils.showGuiOrInGameMessage(Message.MessageType.SUCCESS,
                "Добавлено в пакет: " + placeholder + " → " + this.selected.name());
        this.initGui();
    }

    private void applyAll() {
        syncFieldsToState();
        String project = this.currentProjectId.trim().toLowerCase(Locale.ROOT);
        if (project.isEmpty()) {
            InfoUtils.showGuiOrInGameMessage(Message.MessageType.ERROR, "Сначала выберите или введите ID проекта.");
            return;
        }

        List<Map.Entry<String, BlockReplaceCatalog.Entry>> batch = new ArrayList<>(this.pending.entrySet());
        if (batch.isEmpty()) {
            String placeholder = this.currentPlaceholder.trim().toUpperCase(Locale.ROOT);
            if (placeholder.isEmpty()) {
                InfoUtils.showGuiOrInGameMessage(Message.MessageType.ERROR, "Введите обычный блок-плейсхолдер.");
                return;
            }
            if (this.selected == null) {
                InfoUtils.showGuiOrInGameMessage(Message.MessageType.ERROR, "Выберите кастомный блок в каталоге.");
                return;
            }
            batch.add(Map.entry(placeholder, this.selected));
        }

        ClientLayoutConfig.get().lastProjectId = project;
        if (!this.currentPlaceholder.isBlank()) {
            ClientLayoutConfig.get().lastPlaceholderBlock = this.currentPlaceholder.trim().toUpperCase(Locale.ROOT);
        }
        ClientLayoutConfig.get().save();

        final int pairsPerCommand = 4;
        int sent = 0;
        for (int offset = 0; offset < batch.size(); offset += pairsPerCommand) {
            StringBuilder command = new StringBuilder("bob replace ").append(project);
            int end = Math.min(batch.size(), offset + pairsPerCommand);
            for (int i = offset; i < end; i++) {
                Map.Entry<String, BlockReplaceCatalog.Entry> mapping = batch.get(i);
                command.append(' ').append(mapping.getKey())
                        .append(' ').append(mapping.getValue().id());
            }
            BobUiTheme.runServerCommand(command.toString());
            sent += end - offset;
        }

        InfoUtils.showGuiOrInGameMessage(Message.MessageType.SUCCESS,
                "Отправлено замен: " + sent + " (проект «" + project + "»).");
        this.onClose();
    }

    private void drawBackdrop(GuiContext ctx) {
        String badge = "Найдено: " + this.matchedCount + "/" + BlockReplaceCatalog.ENTRIES.size();
        BobUiTheme.drawWindow(ctx, this.font, this.winX, this.winY, this.winW, this.winH,
                BobUiTheme.ACCENT_VIOLET,
                "Подмена блоков",
                "Замените обычный блок-плейсхолдер из схемы на кастомный блок сервера",
                badge, BobUiTheme.ACCENT_VIOLET);

        int contentX = this.winX + 12;
        int innerW = this.winW - 24;

        BobUiTheme.drawCard(ctx, this.font, contentX, this.card1Y, innerW, this.card1H,
                BobUiTheme.ACCENT_SKY, "1. Проект и блок-плейсхолдер", null);

        BobUiTheme.drawCard(ctx, this.font, contentX, this.card2Y, innerW, this.card2H,
                BobUiTheme.ACCENT_VIOLET, "2. Поиск и выбор кастомного блока", null);

        BobUiTheme.drawCard(ctx, this.font, contentX, this.card3Y, innerW, this.card3H,
                BobUiTheme.ACCENT_EMERALD, "3. Пакет замен (можно собрать несколько и отправить разом)", null);

        BobUiTheme.drawFooterDivider(ctx, this.winX, this.footerDividerY, this.winW);
    }

    private String savedPlaceholder() {
        String value = ClientLayoutConfig.get().lastPlaceholderBlock;
        return value == null || value.isBlank() ? "EMERALD_BLOCK" : value;
    }

    private static String shortMaterial(String material) {
        return material.replace("_BLOCK", "").replace('_', ' ');
    }
}
