package me.minecavern.litematicasync;

import fi.dy.masa.malilib.gui.GuiBase;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ComponentPath;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.navigation.FocusNavigationEvent;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

/**
 * Аккуратная быстрая панель в окне чата без перехвата фокуса и Tab:
 * - Ширина кнопок измеряется по реальному шрифту (текст никогда не обрезается).
 * - Цветной индикатор на кнопке «Схемы» позволяет мгновенно видеть статус боковым зрением.
 */
public class ChatOverlayButtons {

    public static void register(ClientSyncHandler syncHandler) {
        ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
            if (!(screen instanceof ChatScreen)) return;
            ClientLayoutConfig cfg = ClientLayoutConfig.get();
            if (!cfg.showButtonsInChat) return;

            int baseX = Math.max(4, Math.min(scaledWidth - 60, cfg.panelX));
            int curX = baseX;
            int curY = Math.max(4, Math.min(scaledHeight - 24, cfg.panelY));

            curX = addBtn(client, screen, curX, curY, "Стройки",
                    "Открыть главное меню строек, ресурсов и наград (/bob)", cfg, btn -> {
                        client.setScreenAndShow(null);
                        BobUiTheme.runServerCommand("bob");
                    });
            if (!cfg.horizontalLayout) { curX = baseX; curY += 21; }

            String toggleLbl = formatToggleLabel(syncHandler.isGloballyVisible());
            curX = addBtn(client, screen, curX, curY, toggleLbl,
                    "Мгновенно показать или скрыть серверные 3D-схемы Litematica", cfg, btn -> {
                        syncHandler.toggleAllPlacements();
                        btn.setMessage(Component.literal(formatToggleLabel(syncHandler.isGloballyVisible())));
                        refocusChatInput(screen);
                    });
            if (!cfg.horizontalLayout) { curX = baseX; curY += 21; }

            curX = addBtn(client, screen, curX, curY, "Меню мода",
                    "Открыть панель Bob Litematics: вид схем, загрузка, слои и настройки", cfg, btn ->
                            GuiBase.openGui(new MineCavernClientScreen(syncHandler)));
            if (!cfg.horizontalLayout) { curX = baseX; curY += 21; }

            if (cfg.foremanButtonsInChat) {
                curX = addBtn(client, screen, curX, curY, "⬆ Схема",
                        "Открыть мастер отправки вашей локальной .litematic схемы на сервер", cfg, btn ->
                                GuiBase.openGui(new MineCavernPushPickerScreen(syncHandler)));
                if (!cfg.horizontalLayout) { curX = baseX; curY += 21; }

                addBtn(client, screen, curX, curY, "📡 Слой всем",
                        "Показать ваш текущий слой Litematica всей бригаде активного проекта", cfg, btn -> {
                            String pid = ClientLayoutConfig.get().lastProjectId;
                            if ((pid == null || pid.isBlank()) && !syncHandler.getSyncedPlacementIds().isEmpty()) {
                                pid = syncHandler.getSyncedPlacementIds().iterator().next();
                            }
                            if (pid == null || pid.isBlank()) {
                                GuiBase.openGui(new MineCavernLayerSyncScreen(syncHandler));
                                return;
                            }
                            ClientUploadSender.syncCurrentLayerState(pid);
                            refocusChatInput(screen);
                        });
            }

            refocusChatInput(screen);
        });
    }

    private static String formatToggleLabel(boolean visible) {
        return visible ? "§a● §fСхемы" : "§7○ §fСхемы";
    }

    private static int addBtn(Minecraft client, Screen screen, int x, int y, String label, String tooltipText,
                              ClientLayoutConfig cfg, java.util.function.Consumer<Button> action) {
        int w = Math.max(46, client.font.width(label) + 14);
        NonFocusableChatButton btn = new NonFocusableChatButton(x, y, w, 18, Component.literal(label), action::accept);
        if (tooltipText != null && !tooltipText.isEmpty()) {
            btn.setTooltip(Tooltip.create(Component.literal(tooltipText)));
        }
        Screens.getWidgets(screen).add(btn);
        return cfg.horizontalLayout ? (x + w + 3) : x;
    }

    private static void refocusChatInput(Screen screen) {
        for (GuiEventListener child : screen.children()) {
            if (child instanceof EditBox) {
                screen.setFocused(child);
                return;
            }
        }
    }

    private static final class NonFocusableChatButton extends Button {
        NonFocusableChatButton(int x, int y, int width, int height, Component message, OnPress onPress) {
            super(x, y, width, height, message, onPress, DEFAULT_NARRATION);
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
            extractDefaultSprite(graphics);
            extractDefaultLabel(graphics.textRendererForWidget(this, GuiGraphicsExtractor.HoveredTextEffects.NONE));
        }

        @Override
        public void setFocused(boolean focused) {}

        @Override
        public boolean isFocused() { return false; }

        @Override
        public @Nullable ComponentPath nextFocusPath(FocusNavigationEvent event) { return null; }
    }
}
