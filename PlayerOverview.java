package dev.overview;

import java.util.Locale;

import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionLevel;
import net.minecraft.stats.Stats;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

public final class PlayerOverview implements ModInitializer {
	public static final String MOD_ID = "playeroverview";

	/** Berechtigung, um andere Spieler komplett einzusehen (Standard: OP Level 2). */
	public static final Identifier VIEW_OTHERS = Identifier.fromNamespaceAndPath(MOD_ID, "view_others");

	public static final EquipmentSlot[] EQUIPMENT_ORDER = {
			EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET,
			EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND
	};

	@Override
	public void onInitialize() {
		PayloadTypeRegistry.serverboundPlay().register(OverviewPayloads.Request.TYPE, OverviewPayloads.Request.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(OverviewPayloads.Response.TYPE, OverviewPayloads.Response.CODEC);

		ServerPlayNetworking.registerGlobalReceiver(OverviewPayloads.Request.TYPE, (payload, context) -> {
			ServerPlayer viewer = context.player();
			String name = payload.targetName();
			ServerPlayer target = context.server().getPlayerList().getPlayerByName(name);

			if (target == null) {
				context.responseSender().sendPacket(new OverviewPayloads.Response(OverviewPayloads.Response.NOT_FOUND, name, null));
				return;
			}

			boolean self = target == viewer;

			if (!self && !viewer.checkPermission(VIEW_OTHERS, PermissionLevel.GAMEMASTERS)) {
				context.responseSender().sendPacket(new OverviewPayloads.Response(OverviewPayloads.Response.DENIED, name, null));
				return;
			}

			context.responseSender().sendPacket(new OverviewPayloads.Response(OverviewPayloads.Response.OK, name, collect(target)));
		});
	}

	/** Sammelt auf dem Server alle Infos über einen Spieler. */
	public static OverviewData collect(ServerPlayer p) {
		OverviewData d = new OverviewData();
		d.fromServer = true;
		d.known = OverviewData.VITALS | OverviewData.FOOD | OverviewData.XP | OverviewData.POSITION
				| OverviewData.EFFECTS | OverviewData.EQUIPMENT | OverviewData.INVENTORY | OverviewData.ENDER
				| OverviewData.STATS | OverviewData.FLAGS;

		d.name = p.getGameProfile().name();
		d.uuid = p.getUUID().toString();
		d.ping = p.connection.latency();
		d.gameMode = gameModeName(p.isSpectator(), p.isCreative(), !p.getAbilities().mayBuild);

		d.health = p.getHealth();
		d.maxHealth = p.getMaxHealth();
		d.absorption = p.getAbsorptionAmount();
		d.armor = p.getArmorValue();
		d.food = p.getFoodData().getFoodLevel();
		d.saturation = p.getFoodData().getSaturationLevel();
		d.air = p.getAirSupply();
		d.maxAir = p.getMaxAirSupply();

		d.xpLevel = p.experienceLevel;
		d.xpProgress = p.experienceProgress;
		d.xpTotal = p.totalExperience;

		d.x = p.getX();
		d.y = p.getY();
		d.z = p.getZ();
		d.yaw = p.getYRot();
		d.pitch = p.getXRot();
		d.dimension = p.level().dimension().identifier().toString();
		d.biome = p.level().getBiome(p.blockPosition()).unwrapKey()
				.map(key -> key.identifier().toString())
				.orElse("?");

		d.flying = p.getAbilities().flying;
		d.sprinting = p.isSprinting();
		d.sneaking = p.isShiftKeyDown();
		d.swimming = p.isSwimming();
		d.sleeping = p.isSleeping();
		d.onFire = p.isOnFire();

		for (MobEffectInstance effect : p.getActiveEffects()) {
			d.effects.add(new OverviewData.Effect(
					effect.getEffect().value().getDescriptionId(),
					effect.getAmplifier(),
					effect.getDuration(),
					effect.isInfiniteDuration()));
		}

		for (EquipmentSlot slot : EQUIPMENT_ORDER) {
			d.equipment.add(p.getItemBySlot(slot).copy());
		}

		var inv = p.getInventory();

		for (int i = 0; i < 36; i++) {
			d.inventory.add(inv.getItem(i).copy());
		}

		var ender = p.getEnderChestInventory();

		for (int i = 0; i < ender.getContainerSize(); i++) {
			d.enderChest.add(ender.getItem(i).copy());
		}

		d.playTime = p.getStats().getValue(Stats.CUSTOM.get(Stats.PLAY_TIME));
		d.deaths = p.getStats().getValue(Stats.CUSTOM.get(Stats.DEATHS));
		d.mobKills = p.getStats().getValue(Stats.CUSTOM.get(Stats.MOB_KILLS));
		d.playerKills = p.getStats().getValue(Stats.CUSTOM.get(Stats.PLAYER_KILLS));
		d.timeSinceDeath = p.getStats().getValue(Stats.CUSTOM.get(Stats.TIME_SINCE_DEATH));
		d.jumps = p.getStats().getValue(Stats.CUSTOM.get(Stats.JUMP));
		return d;
	}

	public static String gameModeName(boolean spectator, boolean creative, boolean adventure) {
		if (spectator) {
			return "Zuschauer";
		}

		if (creative) {
			return "Kreativ";
		}

		return adventure ? "Abenteuer" : "Überleben";
	}

	public static String formatTicks(long ticks) {
		long seconds = ticks / 20;
		long h = seconds / 3600;
		long m = (seconds % 3600) / 60;
		long s = seconds % 60;

		if (h > 0) {
			return String.format(Locale.ROOT, "%dh %02dmin", h, m);
		}

		return String.format(Locale.ROOT, "%dmin %02ds", m, s);
	}
}
