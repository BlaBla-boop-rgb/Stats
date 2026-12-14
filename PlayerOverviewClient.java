package dev.overview.client;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import dev.overview.OverviewPayloads;

public final class PlayerOverviewClient implements ClientModInitializer {
	/** Wird im nächsten Tick geöffnet, damit sich der Chat vorher schließen kann. */
	private static String pendingTarget;

	@Override
	public void onInitializeClient() {
		ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> dispatcher.register(
				ClientCommands.literal("overview")
						.executes(ctx -> open(ctx, ctx.getSource().getPlayer().getGameProfile().name()))
						.then(ClientCommands.argument("player", StringArgumentType.word())
								.suggests((ctx, builder) -> SharedSuggestionProvider.suggest(onlineNames(), builder))
								.executes(ctx -> open(ctx, StringArgumentType.getString(ctx, "player"))))));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (pendingTarget != null && client.player != null) {
				client.gui.setScreen(new OverviewScreen(pendingTarget));
				pendingTarget = null;
			}
		});

		ClientPlayNetworking.registerGlobalReceiver(OverviewPayloads.Response.TYPE, (payload, context) -> {
			if (context.client().gui.screen() instanceof OverviewScreen screen) {
				screen.acceptServerResponse(payload);
			}
		});
	}

	private static int open(CommandContext<FabricClientCommandSource> ctx, String name) {
		boolean serverHasMod = ClientPlayNetworking.canSend(OverviewPayloads.Request.TYPE);
		String resolved = resolveName(name);

		if (resolved == null && !serverHasMod) {
			ctx.getSource().sendError(Component.literal("Spieler \"" + name + "\" ist nicht online."));
			return 0;
		}

		pendingTarget = resolved != null ? resolved : name;
		return Command.SINGLE_SUCCESS;
	}

	/** Sucht den Namen (ohne Groß-/Kleinschreibung) in der Tab-Liste. */
	static String resolveName(String name) {
		for (String online : onlineNames()) {
			if (online.equalsIgnoreCase(name)) {
				return online;
			}
		}

		return null;
	}

	static java.util.List<String> onlineNames() {
		java.util.List<String> names = new java.util.ArrayList<>();
		ClientPacketListener connection = Minecraft.getInstance().getConnection();

		if (connection != null) {
			for (PlayerInfo info : connection.getOnlinePlayers()) {
				names.add(info.getProfile().name());
			}
		}

		return names;
	}
}
