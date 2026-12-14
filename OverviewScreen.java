package dev.overview.client;

import java.util.List;
import java.util.Locale;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import dev.overview.OverviewData;
import dev.overview.OverviewPayloads;
import dev.overview.PlayerOverview;

/**
 * Das Overlay, das bei /overview <Spieler> aufgeht.
 */
public final class OverviewScreen extends Screen {
	private static final int W = 340;
	private static final int H = 236;

	private static final int COL_PANEL = 0xE0101018;
	private static final int COL_BORDER = 0xFF7A5CFF;
	private static final int COL_HEADER = 0xFF1E1A33;
	private static final int COL_SLOT = 0xFF2A2A38;
	private static final int COL_SLOT_EDGE = 0xFF45455A;
	private static final int COL_TEXT = 0xFFFFFFFF;
	private static final int COL_LABEL = 0xFFA0A0B8;
	private static final int COL_GOOD = 0xFF6BE675;
	private static final int COL_WARN = 0xFFFFC857;
	private static final int COL_BAD = 0xFFFF5C5C;

	private static final String[] TAB_NAMES = {"Übersicht", "Inventar", "Enderkiste", "Effekte & Stats"};
	private static final String[] EQUIP_NAMES = {"Helm", "Brust", "Hose", "Schuhe", "Haupthand", "Nebenhand"};

	private final String target;
	private OverviewData data;
	private String note = "Lade Daten...";
	private boolean useServer;
	private int tab;
	private int ticks;
	private final Button[] tabButtons = new Button[TAB_NAMES.length];

	private int left;
	private int top;

	public OverviewScreen(String target) {
		super(Component.literal("Overview: " + target));
		this.target = target;
	}

	@Override
	protected void init() {
		this.left = (this.width - W) / 2;
		this.top = (this.height - H) / 2;

		int bx = this.left + 6;

		for (int i = 0; i < TAB_NAMES.length; i++) {
			final int index = i;
			int bw = this.font.width(TAB_NAMES[i]) + 14;
			this.tabButtons[i] = this.addRenderableWidget(Button.builder(Component.literal(TAB_NAMES[i]), b -> this.selectTab(index))
					.pos(bx, this.top + 30)
					.size(bw, 16)
					.build());
			bx += bw + 3;
		}

		this.addRenderableWidget(Button.builder(Component.literal("X"), b -> this.onClose())
				.pos(this.left + W - 20, this.top + 5)
				.size(15, 15)
				.build());

		this.selectTab(this.tab);

		if (this.data == null) {
			this.useServer = ClientPlayNetworking.canSend(OverviewPayloads.Request.TYPE);
			this.refresh();
		}
	}

	private void selectTab(int index) {
		this.tab = index;

		for (int i = 0; i < this.tabButtons.length; i++) {
			if (this.tabButtons[i] != null) {
				this.tabButtons[i].active = i != index;
			}
		}
	}

	@Override
	public void tick() {
		super.tick();

		// Jede Sekunde live aktualisieren.
		if (++this.ticks % 20 == 0) {
			this.refresh();
		}
	}

	private void refresh() {
		if (this.useServer) {
			ClientPlayNetworking.send(new OverviewPayloads.Request(this.target));
		} else {
			this.data = ClientCollector.collect(this.target);

			if (this.note.startsWith("Lade")) {
				this.note = "Server hat die Mod nicht – nur Client-Daten";
			}
		}
	}

	void acceptServerResponse(OverviewPayloads.Response response) {
		if (!response.targetName().equalsIgnoreCase(this.target)) {
			return;
		}

		switch (response.status()) {
			case OverviewPayloads.Response.OK -> {
				this.data = response.data();
				this.note = "Live-Daten vom Server";
			}
			case OverviewPayloads.Response.DENIED -> {
				this.useServer = false;
				this.note = "Keine Rechte für Server-Daten (OP nötig) – nur Client-Daten";
				this.data = ClientCollector.collect(this.target);
			}
			default -> {
				this.useServer = false;
				this.note = "Spieler ist nicht online";
				this.data = ClientCollector.collect(this.target);
			}
		}
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		// Leicht abdunkeln, Spiel bleibt sichtbar (Overlay-Look).
		graphics.fill(0, 0, this.width, this.height, 0x60000000);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		int l = this.left;
		int t = this.top;

		// Panel + Rahmen
		graphics.fill(l - 1, t - 1, l + W + 1, t + H + 1, COL_BORDER);
		graphics.fill(l, t, l + W, t + H, COL_PANEL);
		graphics.fill(l, t, l + W, t + 26, COL_HEADER);

		OverviewData d = this.data;
		String title = d != null ? d.name : this.target;
		graphics.text(this.font, title, l + 8, t + 5, COL_TEXT, true);

		if (d != null) {
			String sub = d.gameMode + "  ·  Ping " + (d.ping >= 0 ? d.ping + " ms" : "?");
			graphics.text(this.font, sub, l + 8, t + 15, COL_LABEL, false);
			String uuid = shortUuid(d.uuid);
			graphics.text(this.font, uuid, l + W - 26 - this.font.width(uuid), t + 9, COL_LABEL, false);
		}

		// Fußzeile mit Quelle
		int noteColor = d != null && d.fromServer ? COL_GOOD : COL_WARN;
		graphics.text(this.font, this.note, l + 8, t + H - 12, noteColor, false);

		super.extractRenderState(graphics, mouseX, mouseY, delta);

		if (d == null) {
			return;
		}

		int cy = t + 52;

		switch (this.tab) {
			case 0 -> this.drawOverview(graphics, d, l + 10, cy, mouseX, mouseY);
			case 1 -> this.drawInventory(graphics, d, l + 10, cy, mouseX, mouseY);
			case 2 -> this.drawEnderChest(graphics, d, l + 10, cy, mouseX, mouseY);
			default -> this.drawEffectsAndStats(graphics, d, l + 10, cy);
		}
	}

	// ---------------------------------------------------------------- Tabs

	private void drawOverview(GuiGraphicsExtractor g, OverviewData d, int x, int y, int mx, int my) {
		int barW = 140;

		// Linke Spalte: Werte
		if (d.has(OverviewData.VITALS)) {
			String hp = fmt(d.health) + " / " + fmt(d.maxHealth) + (d.absorption > 0 ? "  +" + fmt(d.absorption) : "");
			this.bar(g, x, y, barW, "Leben", hp, d.health / Math.max(1f, d.maxHealth), 0xFFE0383E);
			this.bar(g, x, y + 22, barW, "Rüstung", String.valueOf(d.armor), d.armor / 20f, 0xFF9DB4C8);
		} else {
			this.unknown(g, x, y, "Leben / Rüstung");
		}

		if (d.has(OverviewData.FOOD)) {
			this.bar(g, x, y + 44, barW, "Hunger", d.food + " / 20  (Sätt. " + fmt(d.saturation) + ")", d.food / 20f, 0xFFC8863A);
			this.bar(g, x, y + 66, barW, "Luft", d.air + " / " + d.maxAir, d.air / (float) Math.max(1, d.maxAir), 0xFF4FA8E8);
		} else {
			this.unknown(g, x, y + 44, "Hunger / Luft");
		}

		if (d.has(OverviewData.XP)) {
			this.bar(g, x, y + 88, barW, "Level " + d.xpLevel, d.xpTotal + " XP gesamt", d.xpProgress, 0xFF7FE05A);
		} else {
			this.unknown(g, x, y + 88, "Erfahrung");
		}

		// Rechte Spalte: Position & Status
		int rx = x + barW + 20;

		if (d.has(OverviewData.POSITION)) {
			this.line(g, rx, y, "Position", String.format(Locale.ROOT, "%.1f / %.1f / %.1f", d.x, d.y, d.z));
			this.line(g, rx, y + 20, "Dimension", strip(d.dimension));
			this.line(g, rx, y + 40, "Biom", strip(d.biome));
			this.line(g, rx, y + 60, "Blickrichtung", facing(d.yaw) + String.format(Locale.ROOT, "  (%.0f° / %.0f°)", wrap(d.yaw), d.pitch));
		} else {
			this.unknown(g, rx, y, "Position (Spieler zu weit weg)");
		}

		if (d.has(OverviewData.FLAGS)) {
			StringBuilder sb = new StringBuilder();
			flag(sb, d.flying, "Fliegt");
			flag(sb, d.sprinting, "Sprintet");
			flag(sb, d.sneaking, "Schleicht");
			flag(sb, d.swimming, "Schwimmt");
			flag(sb, d.sleeping, "Schläft");
			flag(sb, d.onFire, "Brennt");
			this.line(g, rx, y + 80, "Status", sb.isEmpty() ? "–" : sb.toString());
		}

		// Ausrüstung unten
		int ey = y + 116;
		g.text(this.font, "Ausrüstung", x, ey, COL_LABEL, false);

		if (d.has(OverviewData.EQUIPMENT) && d.equipment.size() >= 6) {
			for (int i = 0; i < 6; i++) {
				int sx = x + i * 22 + (i >= 4 ? 10 : 0);
				this.slot(g, d.equipment.get(i), sx, ey + 11, mx, my, EQUIP_NAMES[i]);
			}
		} else {
			this.unknown(g, x, ey + 14, "Ausrüstung");
		}
	}

	private void drawInventory(GuiGraphicsExtractor g, OverviewData d, int x, int y, int mx, int my) {
		if (!d.has(OverviewData.INVENTORY) || d.inventory.size() < 36) {
			this.unknown(g, x, y, "Inventar (braucht Mod auf dem Server + OP)");
			return;
		}

		// Rüstung + Nebenhand links
		if (d.equipment.size() >= 6) {
			for (int i = 0; i < 4; i++) {
				this.slot(g, d.equipment.get(i), x, y + i * 20, mx, my, EQUIP_NAMES[i]);
			}

			this.slot(g, d.equipment.get(5), x, y + 88, mx, my, EQUIP_NAMES[5]);
		}

		int gx = x + 30;

		// Hauptinventar (Slots 9-35)
		for (int row = 0; row < 3; row++) {
			for (int col = 0; col < 9; col++) {
				this.slot(g, d.inventory.get(9 + row * 9 + col), gx + col * 20, y + row * 20, mx, my, null);
			}
		}

		// Hotbar (Slots 0-8)
		g.text(this.font, "Hotbar", gx, y + 64, COL_LABEL, false);

		for (int col = 0; col < 9; col++) {
			this.slot(g, d.inventory.get(col), gx + col * 20, y + 75, mx, my, null);
		}

		int filled = 0;

		for (ItemStack s : d.inventory) {
			if (!s.isEmpty()) {
				filled++;
			}
		}

		g.text(this.font, filled + " / 36 Slots belegt", gx + 186, y, COL_LABEL, false);
	}

	private void drawEnderChest(GuiGraphicsExtractor g, OverviewData d, int x, int y, int mx, int my) {
		if (!d.has(OverviewData.ENDER)) {
			this.unknown(g, x, y, "Enderkiste (braucht Mod auf dem Server + OP)");
			return;
		}

		int gx = x + 30;

		for (int i = 0; i < d.enderChest.size(); i++) {
			this.slot(g, d.enderChest.get(i), gx + (i % 9) * 20, y + (i / 9) * 20, mx, my, null);
		}
	}

	private void drawEffectsAndStats(GuiGraphicsExtractor g, OverviewData d, int x, int y) {
		g.text(this.font, "Effekte", x, y, COL_LABEL, false);

		if (!d.has(OverviewData.EFFECTS)) {
			this.unknown(g, x, y + 12, "Effekte");
		} else if (d.effects.isEmpty()) {
			g.text(this.font, "Keine aktiven Effekte", x, y + 12, COL_TEXT, false);
		} else {
			int ey = y + 12;

			for (OverviewData.Effect e : d.effects) {
				if (ey > y + 140) {
					break;
				}

				String name = Component.translatable(e.translationKey()).getString() + " " + roman(e.amplifier() + 1);
				String time = e.infinite() ? "∞" : PlayerOverview.formatTicks(e.duration());
				g.text(this.font, name, x, ey, COL_TEXT, false);
				g.text(this.font, time, x + 140 - this.font.width(time), ey, COL_LABEL, false);
				ey += 11;
			}
		}

		int sx = x + 165;
		g.text(this.font, "Statistiken", sx, y, COL_LABEL, false);

		if (!d.has(OverviewData.STATS)) {
			this.unknown(g, sx, y + 12, "Statistiken");
			return;
		}

		this.line(g, sx, y + 12, "Spielzeit", PlayerOverview.formatTicks(d.playTime));
		this.line(g, sx, y + 32, "Tode", String.valueOf(d.deaths));
		this.line(g, sx, y + 52, "Mob-Kills", String.valueOf(d.mobKills));
		this.line(g, sx, y + 72, "Spieler-Kills", String.valueOf(d.playerKills));
		this.line(g, sx, y + 92, "Seit letztem Tod", PlayerOverview.formatTicks(d.timeSinceDeath));
		this.line(g, sx, y + 112, "Sprünge", String.valueOf(d.jumps));
	}

	// ---------------------------------------------------------------- Helfer

	private void bar(GuiGraphicsExtractor g, int x, int y, int w, String label, String value, float fraction, int color) {
		g.text(this.font, label, x, y, COL_LABEL, false);
		g.text(this.font, value, x + w - this.font.width(value), y, COL_TEXT, false);
		int by = y + 10;
		g.fill(x, by, x + w, by + 6, 0xFF2A2A38);
		int fw = (int) (w * Math.max(0f, Math.min(1f, fraction)));
		g.fill(x, by, x + fw, by + 6, color);
	}

	private void line(GuiGraphicsExtractor g, int x, int y, String label, String value) {
		g.text(this.font, label, x, y, COL_LABEL, false);
		g.text(this.font, value, x, y + 9, COL_TEXT, false);
	}

	private void unknown(GuiGraphicsExtractor g, int x, int y, String what) {
		g.text(this.font, what + ": unbekannt", x, y, COL_BAD, false);
	}

	private void slot(GuiGraphicsExtractor g, ItemStack stack, int x, int y, int mx, int my, String emptyLabel) {
		g.fill(x - 1, y - 1, x + 17, y + 17, COL_SLOT_EDGE);
		g.fill(x, y, x + 16, y + 16, COL_SLOT);

		boolean hovered = mx >= x - 1 && mx < x + 17 && my >= y - 1 && my < y + 17;

		if (!stack.isEmpty()) {
			g.item(stack, x, y);
			g.itemDecorations(this.font, stack, x, y);
		}

		if (hovered) {
			g.fill(x, y, x + 16, y + 16, 0x50FFFFFF);

			if (!stack.isEmpty()) {
				Component tip = stack.getCount() > 1
						? Component.literal(stack.getCount() + "x ").append(stack.getHoverName())
						: stack.getHoverName();
				g.setTooltipForNextFrame(this.font, tip, mx, my);
			} else if (emptyLabel != null) {
				g.setTooltipForNextFrame(this.font, Component.literal(emptyLabel + ": leer"), mx, my);
			}
		}
	}

	private static void flag(StringBuilder sb, boolean value, String name) {
		if (value) {
			if (!sb.isEmpty()) {
				sb.append(", ");
			}

			sb.append(name);
		}
	}

	private static String fmt(float value) {
		return value == Math.floor(value) ? String.valueOf((int) value) : String.format(Locale.ROOT, "%.1f", value);
	}

	private static String strip(String id) {
		return id.startsWith("minecraft:") ? id.substring("minecraft:".length()) : id;
	}

	private static String shortUuid(String uuid) {
		return uuid.length() > 13 ? uuid.substring(0, 13) + "…" : uuid;
	}

	private static float wrap(float yaw) {
		float y = yaw % 360f;

		if (y >= 180f) {
			y -= 360f;
		}

		if (y < -180f) {
			y += 360f;
		}

		return y;
	}

	private static String facing(float yaw) {
		List<String> dirs = List.of("Süden", "Südwesten", "Westen", "Nordwesten", "Norden", "Nordosten", "Osten", "Südosten");
		int index = Math.floorMod(Math.round(yaw / 45f), 8);
		return dirs.get(index);
	}

	private static String roman(int n) {
		return switch (n) {
			case 1 -> "I";
			case 2 -> "II";
			case 3 -> "III";
			case 4 -> "IV";
			case 5 -> "V";
			case 6 -> "VI";
			case 7 -> "VII";
			case 8 -> "VIII";
			case 9 -> "IX";
			case 10 -> "X";
			default -> String.valueOf(n);
		};
	}
}
