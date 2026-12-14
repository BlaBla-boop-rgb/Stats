package dev.overview;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.item.ItemStack;

/**
 * Alle Infos über einen Spieler, die im Overview-GUI angezeigt werden.
 * Felder, die nicht bekannt sind, werden über die "has..."-Flags markiert.
 */
public final class OverviewData {
	// Welche Bereiche sind bekannt?
	public static final int VITALS = 1;      // Leben, Rüstung
	public static final int FOOD = 1 << 1;   // Hunger, Sättigung, Luft
	public static final int XP = 1 << 2;
	public static final int POSITION = 1 << 3;
	public static final int EFFECTS = 1 << 4;
	public static final int EQUIPMENT = 1 << 5;
	public static final int INVENTORY = 1 << 6;
	public static final int ENDER = 1 << 7;
	public static final int STATS = 1 << 8;
	public static final int FLAGS = 1 << 9;  // fliegt, schleicht, ...

	public int known;
	public boolean fromServer;

	public String name = "?";
	public String uuid = "?";
	public int ping = -1;
	public String gameMode = "?";

	public float health, maxHealth, absorption;
	public int armor;
	public int food;
	public float saturation;
	public int air, maxAir;

	public int xpLevel;
	public float xpProgress;
	public int xpTotal;

	public double x, y, z;
	public float yaw, pitch;
	public String dimension = "?";
	public String biome = "?";

	public boolean flying, sprinting, sneaking, swimming, sleeping, onFire;

	public final List<Effect> effects = new ArrayList<>();
	/** Kopf, Brust, Beine, Füße, Haupthand, Nebenhand. */
	public final List<ItemStack> equipment = new ArrayList<>();
	/** 36 Slots: 0-8 Hotbar, 9-35 Inventar. */
	public final List<ItemStack> inventory = new ArrayList<>();
	public final List<ItemStack> enderChest = new ArrayList<>();

	public long playTime, deaths, mobKills, playerKills, timeSinceDeath, jumps;

	public record Effect(String translationKey, int amplifier, int duration, boolean infinite) {
	}

	public boolean has(int flag) {
		return (this.known & flag) != 0;
	}

	public void write(RegistryFriendlyByteBuf buf) {
		buf.writeVarInt(this.known);
		buf.writeBoolean(this.fromServer);
		buf.writeUtf(this.name);
		buf.writeUtf(this.uuid);
		buf.writeVarInt(this.ping);
		buf.writeUtf(this.gameMode);

		buf.writeFloat(this.health);
		buf.writeFloat(this.maxHealth);
		buf.writeFloat(this.absorption);
		buf.writeVarInt(this.armor);
		buf.writeVarInt(this.food);
		buf.writeFloat(this.saturation);
		buf.writeVarInt(this.air);
		buf.writeVarInt(this.maxAir);

		buf.writeVarInt(this.xpLevel);
		buf.writeFloat(this.xpProgress);
		buf.writeVarInt(this.xpTotal);

		buf.writeDouble(this.x);
		buf.writeDouble(this.y);
		buf.writeDouble(this.z);
		buf.writeFloat(this.yaw);
		buf.writeFloat(this.pitch);
		buf.writeUtf(this.dimension);
		buf.writeUtf(this.biome);

		buf.writeBoolean(this.flying);
		buf.writeBoolean(this.sprinting);
		buf.writeBoolean(this.sneaking);
		buf.writeBoolean(this.swimming);
		buf.writeBoolean(this.sleeping);
		buf.writeBoolean(this.onFire);

		buf.writeVarInt(this.effects.size());

		for (Effect e : this.effects) {
			buf.writeUtf(e.translationKey());
			buf.writeVarInt(e.amplifier());
			buf.writeVarInt(e.duration());
			buf.writeBoolean(e.infinite());
		}

		writeItems(buf, this.equipment);
		writeItems(buf, this.inventory);
		writeItems(buf, this.enderChest);

		buf.writeVarLong(this.playTime);
		buf.writeVarLong(this.deaths);
		buf.writeVarLong(this.mobKills);
		buf.writeVarLong(this.playerKills);
		buf.writeVarLong(this.timeSinceDeath);
		buf.writeVarLong(this.jumps);
	}

	public static OverviewData read(RegistryFriendlyByteBuf buf) {
		OverviewData d = new OverviewData();
		d.known = buf.readVarInt();
		d.fromServer = buf.readBoolean();
		d.name = buf.readUtf();
		d.uuid = buf.readUtf();
		d.ping = buf.readVarInt();
		d.gameMode = buf.readUtf();

		d.health = buf.readFloat();
		d.maxHealth = buf.readFloat();
		d.absorption = buf.readFloat();
		d.armor = buf.readVarInt();
		d.food = buf.readVarInt();
		d.saturation = buf.readFloat();
		d.air = buf.readVarInt();
		d.maxAir = buf.readVarInt();

		d.xpLevel = buf.readVarInt();
		d.xpProgress = buf.readFloat();
		d.xpTotal = buf.readVarInt();

		d.x = buf.readDouble();
		d.y = buf.readDouble();
		d.z = buf.readDouble();
		d.yaw = buf.readFloat();
		d.pitch = buf.readFloat();
		d.dimension = buf.readUtf();
		d.biome = buf.readUtf();

		d.flying = buf.readBoolean();
		d.sprinting = buf.readBoolean();
		d.sneaking = buf.readBoolean();
		d.swimming = buf.readBoolean();
		d.sleeping = buf.readBoolean();
		d.onFire = buf.readBoolean();

		int effectCount = buf.readVarInt();

		for (int i = 0; i < effectCount; i++) {
			d.effects.add(new Effect(buf.readUtf(), buf.readVarInt(), buf.readVarInt(), buf.readBoolean()));
		}

		readItems(buf, d.equipment);
		readItems(buf, d.inventory);
		readItems(buf, d.enderChest);

		d.playTime = buf.readVarLong();
		d.deaths = buf.readVarLong();
		d.mobKills = buf.readVarLong();
		d.playerKills = buf.readVarLong();
		d.timeSinceDeath = buf.readVarLong();
		d.jumps = buf.readVarLong();
		return d;
	}

	private static void writeItems(RegistryFriendlyByteBuf buf, List<ItemStack> items) {
		buf.writeVarInt(items.size());

		for (ItemStack stack : items) {
			ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, stack);
		}
	}

	private static void readItems(RegistryFriendlyByteBuf buf, List<ItemStack> into) {
		int count = buf.readVarInt();

		for (int i = 0; i < count; i++) {
			into.add(ItemStack.OPTIONAL_STREAM_CODEC.decode(buf));
		}
	}
}
