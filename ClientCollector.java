package dev.overview.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;

import dev.overview.OverviewData;
import dev.overview.PlayerOverview;

/**
 * Sammelt alles, was der Client selbst über einen Spieler weiß.
 * Wird benutzt, wenn der Server die Mod nicht hat oder keine Rechte gibt.
 */
final class ClientCollector {
	private ClientCollector() {
	}

	static OverviewData collect(String name) {
		Minecraft mc = Minecraft.getInstance();
		OverviewData d = new OverviewData();
		d.name = name;
		d.fromServer = false;

		ClientPacketListener connection = mc.getConnection();
		PlayerInfo info = connection != null ? connection.getPlayerInfo(name) : null;

		if (info != null) {
			d.uuid = info.getProfile().id().toString();
			d.ping = info.getLatency();
			GameType type = info.getGameMode();
			d.gameMode = PlayerOverview.gameModeName(
					type == GameType.SPECTATOR, type == GameType.CREATIVE, type == GameType.ADVENTURE);
		}

		if (mc.level == null) {
			return d;
		}

		Player p = info != null ? mc.level.getPlayerByUUID(info.getProfile().id()) : null;

		if (p == null && mc.player != null && mc.player.getGameProfile().name().equalsIgnoreCase(name)) {
			p = mc.player;
		}

		if (p == null) {
			// Spieler ist zu weit weg: nur Tab-Listen-Infos bekannt.
			return d;
		}

		d.uuid = p.getUUID().toString();
		d.known |= OverviewData.VITALS | OverviewData.POSITION | OverviewData.EQUIPMENT | OverviewData.FLAGS;

		d.health = p.getHealth();
		d.maxHealth = p.getMaxHealth();
		d.absorption = p.getAbsorptionAmount();
		d.armor = p.getArmorValue();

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

		for (EquipmentSlot slot : PlayerOverview.EQUIPMENT_ORDER) {
			d.equipment.add(p.getItemBySlot(slot).copy());
		}

		if (p == mc.player) {
			// Über sich selbst weiß der Client (fast) alles.
			d.known |= OverviewData.FOOD | OverviewData.XP | OverviewData.EFFECTS | OverviewData.INVENTORY;
			d.food = p.getFoodData().getFoodLevel();
			d.saturation = p.getFoodData().getSaturationLevel();
			d.air = p.getAirSupply();
			d.maxAir = p.getMaxAirSupply();
			d.xpLevel = p.experienceLevel;
			d.xpProgress = p.experienceProgress;
			d.xpTotal = p.totalExperience;

			for (MobEffectInstance effect : p.getActiveEffects()) {
				d.effects.add(new OverviewData.Effect(
						effect.getEffect().value().getDescriptionId(),
						effect.getAmplifier(),
						effect.getDuration(),
						effect.isInfiniteDuration()));
			}

			var inv = p.getInventory();

			for (int i = 0; i < 36; i++) {
				d.inventory.add(inv.getItem(i).copy());
			}
		}

		return d;
	}
}
