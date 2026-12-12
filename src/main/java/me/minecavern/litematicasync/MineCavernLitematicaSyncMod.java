package me.minecavern.litematicasync;

import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import fi.dy.masa.malilib.gui.GuiBase;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.client.Minecraft;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MineCavernLitematicaSyncMod implements ClientModInitializer {
    public static final Logger LOGGER = LoggerFactory.getLogger("BobLitematicsClient");
    private final ClientSyncHandler syncHandler = new ClientSyncHandler();

    @Override
    public void onInitializeClient() {
        PayloadTypeRegistry.clientboundPlay().register(SyncPayload.TYPE, SyncPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(UploadPayload.TYPE, UploadPayload.CODEC);

        ClientPlayNetworking.registerGlobalReceiver(SyncPayload.TYPE, (payload, context) -> {
            byte[] bytes = payload.rawBytes();
            context.client().execute(() -> syncHandler.handleRawPacket(bytes));
        });

        ClientTickEvents.END_CLIENT_TICK.register(syncHandler::onClientTick);

        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) ->
                client.execute(() -> fi.dy.masa.malilib.util.InfoUtils.showGuiOrInGameMessage(
                        fi.dy.masa.malilib.gui.Message.MessageType.INFO,
                        "Bob Litematics: откройте чат — кнопки «Стройки» и «Меню мода» всегда под рукой!")));

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) ->
                client.execute(syncHandler::clearAllOnDisconnect));

        ChatOverlayButtons.register(syncHandler);
        LitematicaGuiIntegration.register(syncHandler);

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                dispatcher.register(ClientCommands.literal("mclitematica")
                        .executes(ctx -> {
                            openClientScreen();
                            return 1;
                        })
                        .then(ClientCommands.literal("gui").executes(ctx -> {
                            openClientScreen();
                            return 1;
                        }))
                        .then(ClientCommands.literal("synclayer")
                                .then(ClientCommands.argument("projectId", StringArgumentType.word())
                                        .executes(ctx -> {
                                            ClientUploadSender.syncCurrentLayerState(StringArgumentType.getString(ctx, "projectId"));
                                            return 1;
                                        })))
                        .then(ClientCommands.literal("replace").executes(ctx -> {
                            Minecraft.getInstance().execute(() -> GuiBase.openGui(new MineCavernBlockReplaceScreen(syncHandler)));
                            return 1;
                        }))
                        .then(ClientCommands.literal("editor").executes(ctx -> {
                            Minecraft.getInstance().execute(() -> GuiBase.openGui(new MineCavernHudEditorScreen(syncHandler)));
                            return 1;
                        }))
                        .then(ClientCommands.literal("toggle").executes(ctx -> {
                            syncHandler.toggleAllPlacements();
                            return 1;
                        }))
                        .then(ClientCommands.literal("list").executes(ctx -> {
                            syncHandler.printSyncedList();
                            return 1;
                        }))
                        .then(ClientCommands.literal("push")
                                .then(ClientCommands.argument("projectId", StringArgumentType.word())
                                        .executes(ctx -> {
                                            ClientUploadSender.pushSelectedPlacement(StringArgumentType.getString(ctx, "projectId"), true);
                                            return 1;
                                        })
                                        .then(ClientCommands.argument("autoScan", BoolArgumentType.bool())
                                                .executes(ctx -> {
                                                    ClientUploadSender.pushSelectedPlacement(
                                                            StringArgumentType.getString(ctx, "projectId"),
                                                            BoolArgumentType.getBool(ctx, "autoScan"));
                                                    return 1;
                                                }))))));

        LOGGER.info("Bob Litematics Client v18.0.0 инициализирован.");
    }

    private void openClientScreen() {
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> GuiBase.openGui(new MineCavernClientScreen(syncHandler)));
    }
}
