package me.minecavern.litematicasync;

import fi.dy.masa.malilib.gui.widgets.WidgetBase;
import fi.dy.masa.malilib.render.GuiContext;
import fi.dy.masa.malilib.render.RenderUtils;
import fi.dy.masa.malilib.util.LayerMode;
import fi.dy.masa.malilib.util.position.LayerRange;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;

import java.util.function.Consumer;

/**
 * Единая дизайн-система Bob Litematics:
 * спокойная тёмная палитра с мягким контрастом, карточки, статусные бейджи и общие хелперы.
 */
public final class BobUiTheme {
    // Поверхности (спокойный глубокий сланец без резкого чёрного)
    public static final int BG_WINDOW = 0xE8131720;
    public static final int BORDER_WINDOW = 0xFF2D3748;
    public static final int BG_HEADER = 0xF00E121A;
    public static final int BG_CARD = 0xCC1A2130;
    public static final int BORDER_CARD = 0xFF2C384D;
    public static final int BG_BANNER = 0xB8182232;
    public static final int BG_PILL = 0xDD1F2937;
    public static final int DIVIDER = 0xFF263144;

    // Семантические акценты (мягкие, комфортные для глаз, высокий контраст)
    public static final int ACCENT_EMERALD = 0xFF4ADE80;
    public static final int ACCENT_SKY = 0xFF38BDF8;
    public static final int ACCENT_AMBER = 0xFFFBBF24;
    public static final int ACCENT_VIOLET = 0xFFC084FC;
    public static final int ACCENT_SLATE = 0xFF94A3B8;
    public static final int ACCENT_CORAL = 0xFFF87171;

    // Типографика
    public static final int TEXT_PRIMARY = 0xFFF1F5F9;
    public static final int TEXT_SECONDARY = 0xFF94A3B8;
    public static final int TEXT_MUTED = 0xFF64748B;

    private BobUiTheme() {}

    /**
     * Фоновый виджет, который добавляется первым в initGui().
     * Рисуется ДО всех кнопок, текстовых полей и надписей и не перехватывает клики мыши.
     */
    public static WidgetBase backgroundLayer(Consumer<GuiContext> painter) {
        return new WidgetBase(0, 0, 0, 0) {
            @Override
            public void render(GuiContext ctx, int mouseX, int mouseY, boolean selected) {
                painter.accept(ctx);
            }
        };
    }

    /**
     * Рисует центрированное модальное окно с верхней акцентной полосой, заголовком,
     * коротким пояснением и опциональным статус-бейджем справа.
     */
    public static void drawWindow(GuiContext ctx, Font font, int x, int y, int w, int h,
                                  int topAccent, String title, String subtitle,
                                  String rightBadge, int rightBadgeColor) {
        RenderUtils.drawOutlinedBox(ctx, x, y, w, h, BG_WINDOW, BORDER_WINDOW);

        int headerH = (subtitle != null && !subtitle.isEmpty()) ? 36 : 26;
        RenderUtils.drawRect(ctx, x + 1, y + 1, w - 2, headerH, BG_HEADER);
        RenderUtils.drawRect(ctx, x + 1, y + 1, w - 2, 2, topAccent);
        RenderUtils.drawRect(ctx, x + 1, y + headerH, w - 2, 1, DIVIDER);

        int badgeW = 0;
        if (rightBadge != null && !rightBadge.isEmpty()) {
            badgeW = measurePillWidth(font, rightBadge);
            int bx = x + w - badgeW - 10;
            int by = y + (headerH - 16) / 2 + 1;
            drawStatusPill(ctx, font, bx, by, rightBadge, rightBadgeColor);
        }

        int maxTitleW = w - 24 - (badgeW > 0 ? badgeW + 10 : 0);
        String cleanTitle = truncate(font, title, maxTitleW);
        ctx.drawString(font, cleanTitle, x + 12, y + 9, TEXT_PRIMARY, true);

        if (subtitle != null && !subtitle.isEmpty()) {
            String cleanSub = truncate(font, subtitle, maxTitleW);
            ctx.drawString(font, cleanSub, x + 12, y + 21, TEXT_SECONDARY, false);
        }
    }

    /**
     * Рисует сгруппированную карточку с мягкой левой акцентной полосой и заголовком.
     */
    public static void drawCard(GuiContext ctx, Font font, int x, int y, int w, int h,
                                int accentColor, String title, String subtitle) {
        RenderUtils.drawOutlinedBox(ctx, x, y, w, h, BG_CARD, BORDER_CARD);
        RenderUtils.drawRect(ctx, x + 1, y + 1, 2, h - 2, accentColor);

        if (title != null && !title.isEmpty()) {
            String cleanTitle = truncate(font, title, w - 16);
            ctx.drawString(font, cleanTitle, x + 10, y + 7, accentColor, true);
        }
        if (subtitle != null && !subtitle.isEmpty()) {
            String cleanSub = truncate(font, subtitle, w - 16);
            ctx.drawString(font, cleanSub, x + 10, y + 18, TEXT_SECONDARY, false);
        }
    }

    /**
     * Рисует компактную информационную полосу.
     */
    public static void drawInfoBanner(GuiContext ctx, Font font, int x, int y, int w, int h,
                                      int accentColor, String text) {
        RenderUtils.drawOutlinedBox(ctx, x, y, w, h, BG_BANNER, BORDER_CARD);
        RenderUtils.drawRect(ctx, x + 1, y + 1, 2, h - 2, accentColor);
        String clean = truncate(font, text, w - 16);
        int textY = y + Math.max(2, (h - 8) / 2);
        ctx.drawString(font, clean, x + 9, textY, TEXT_PRIMARY, false);
    }

    /**
     * Рисует аккуратный статус-бейдж (pill) с цветным акцентом.
     */
    public static int drawStatusPill(GuiContext ctx, Font font, int x, int y, String text, int accentColor) {
        int w = measurePillWidth(font, text);
        int h = 16;
        int border = (accentColor & 0x00FFFFFF) | 0x99000000;
        RenderUtils.drawOutlinedBox(ctx, x, y, w, h, BG_PILL, border);
        ctx.drawString(font, text, x + 6, y + 4, accentColor, false);
        return w;
    }

    public static int measurePillWidth(Font font, String text) {
        return font.width(text) + 12;
    }

    public static void drawFooterDivider(GuiContext ctx, int x, int y, int w) {
        RenderUtils.drawRect(ctx, x + 10, y, w - 20, 1, DIVIDER);
    }

    public static String truncate(Font font, String text, int maxWidth) {
        if (text == null) return "";
        if (maxWidth <= 12 || font.width(text) <= maxWidth) return text;
        String ellipsis = "…";
        int limit = Math.max(0, maxWidth - font.width(ellipsis));
        int len = text.length();
        while (len > 1 && font.width(text.substring(0, len)) > limit) {
            len--;
        }
        return text.substring(0, len) + ellipsis;
    }

    public static void runServerCommand(String cmdWithoutSlash) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.player.connection != null) {
            mc.player.connection.sendCommand(cmdWithoutSlash);
        }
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

    public static String describeLayer(LayerRange lr) {
        if (lr == null) return "Все слои";
        LayerMode mode = lr.getLayerMode();
        String modeLabel = localizeLayerMode(mode);
        if (mode == LayerMode.ALL) {
            return modeLabel;
        }
        String current = lr.getCurrentLayerString();
        return (current == null || current.isEmpty()) ? modeLabel : (modeLabel + " (" + current + ")");
    }

    public static String formatRotation(Rotation rotation) {
        if (rotation == null) return "0°";
        return switch (rotation) {
            case NONE -> "0°";
            case CLOCKWISE_90 -> "90°";
            case CLOCKWISE_180 -> "180°";
            case COUNTERCLOCKWISE_90 -> "270°";
        };
    }

    public static String formatMirror(Mirror mirror) {
        if (mirror == null || mirror == Mirror.NONE) return "";
        return switch (mirror) {
            case NONE -> "";
            case LEFT_RIGHT -> ", зерк. Л/П";
            case FRONT_BACK -> ", зерк. П/З";
        };
    }
}
