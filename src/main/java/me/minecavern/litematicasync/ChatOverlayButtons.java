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
 * Минималистичная панель в чате без перехвата фокуса и Tab:
 * - По умолчанию всего 3 запоминающиеся кнопки: «Стройки», «Схемы: ВКЛ», «Меню мода».
 * - При включённом режиме прораба добавляются только 2 кнопки: «⬆ Схема» и «📡 Слой всем».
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

            curX = addBtn(screen, curX, curY, 60, "Стройки",
                    "Открыть серверное меню строек, ресурсов и наград (/bob)", cfg, btn -> {
                        client.setScreenAndShow(null);
                        runServerCmd("bob");
                    });
            if (!cfg.horizontalLayout) { curX = baseX; curY += 21; }

            String toggleLbl = syncHandler.isGloballyVisible() ? "Схемы: ВКЛ" : "Схемы: ВЫКЛ";
            curX = addBtn(screen, curX, curY, 74, toggleLbl,
                    "Скрыть или показать 3D-схемы Litematica на вашем экране", cfg, btn -> {
                        syncHandler.toggleAllPlacements();
                        btn.setMessage(Component.literal(syncHandler.isGloballyVisible() ? "Схемы: ВКЛ" : "Схемы: ВЫКЛ"));
                        refocusChatInput(screen);
                    });
            if (!cfg.horizontalLayout) { curX = baseX; curY += 21; }

            curX = addBtn(screen, curX, curY, 72, "Меню мода",
                    "Открыть окно Bob Litematics (отображение, загрузка схем, слои, настройка кнопок)", cfg, btn ->
                            GuiBase.openGui(new MineCavernClientScreen(syncHandler)));
            if (!cfg.horizontalLayout) { curX = baseX; curY += 21; }

            if (cfg.foremanButtonsInChat) {
                curX = addBtn(screen, curX, curY, 64, "⬆ Схема",
                        "Загрузить вашу локальную .litematic схему в проект на сервере", cfg, btn ->
                                GuiBase.openGui(new MineCavernPushPickerScreen(syncHandler)));
                if (!cfg.horizontalLayout) { curX = baseX; curY += 21; }

                addBtn(screen, curX, curY, 74, "📡 Слой всем",
                        "Показать ваш текущий слой Litematica всей бригаде выбранного проекта", cfg, btn -> {
                            String pid = ClientLayoutConfig.get().lastProjectId;
                            if ((pid == null || pid.isBlank()) && !syncHandler.getSyncedPlacementIds().isEmpty()) {
                                pid = syncHandler.getSyncedPlacementIds().iterator().next();
                            }
                            ClientUploadSender.syncCurrentLayerState(pid);
                            refocusChatInput(screen);
                        });
            }

            refocusChatInput(screen);
        });
    }

    private static int addBtn(Screen screen, int x, int y, int w, String label, String tooltipText,
                              ClientLayoutConfig cfg, java.util.function.Consumer<Button> action) {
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

    private static void runServerCmd(String cmdWithoutSlash) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.player.connection != null) {
            mc.player.connection.sendCommand(cmdWithoutSlash);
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
