package de.ahh;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Hauptmenue (Taste O): Item suchen, anklicken, Preis einstellen. */
public class ItemScreen extends Screen {
	private static final int TOP = 116;
	private static final int ROW = 22;

	private record Entry(String id, String name, Item item, ItemStack stack) {}

	private static List<Entry> index;
	private static String lastSearch = "";
	private static int lastScroll = 0;

	private EditBox search;
	private final List<Entry> shown = new ArrayList<>();
	private int scroll;
	private String notice = "";

	public ItemScreen() {
		super(Component.literal("AH Highlight"));
		this.scroll = lastScroll;
	}

	public void showNotice(String s) {
		this.notice = s;
	}

	private static List<Entry> index() {
		if (index == null) {
			List<Entry> list = new ArrayList<>();
			for (Item item : BuiltInRegistries.ITEM) {
				if (item == Items.AIR) continue;
				ItemStack st = new ItemStack(item);
				list.add(new Entry(BuiltInRegistries.ITEM.getKey(item).toString(), st.getHoverName().getString(), item, st));
			}
			index = list;
		}
		return index;
	}

	private static String normalize(String s) {
		return s.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}:]+", " ").trim();
	}

	private static Component toggleLabel() {
		return Component.literal("Mod: " + (Config.enabled ? "AN" : "AUS"));
	}

	@Override
	protected void init() {
		search = new EditBox(this.font, this.width / 2 - 120, 27, 240, 20, Component.literal("Suche"));
		search.setHint(Component.literal("Item suchen..."));
		search.setValue(lastSearch);
		search.setResponder(s -> {
			lastSearch = s;
			scroll = 0;
			filter();
		});
		addRenderableWidget(search);

		addRenderableWidget(Button.builder(toggleLabel(), b -> {
			Config.enabled = !Config.enabled;
			Config.saveSettings();
			b.setMessage(toggleLabel());
		}).bounds(this.width / 2 - 70, 52, 140, 20).build());

		addRenderableWidget(Button.builder(Component.literal("Spezialitems"),
				b -> Minecraft.getInstance().setScreenAndShow(new SpecialItemScreen(this)))
				.bounds(this.width / 2 - 154, 78, 148, 20).build());

		addRenderableWidget(Button.builder(Component.literal("Spezialitem aus Hand hinzufügen"), b -> addFromHand())
				.bounds(this.width / 2 + 6, 78, 190, 20).build());

		setInitialFocus(search);
		filter();
	}

	private void addFromHand() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null) return;
		SpecialItemRule rule = SpecialItems.fromStack(mc.player.getMainHandItem());
		if (rule == null) {
			notice = "Halte ein benanntes Spezialitem in der Haupthand";
			return;
		}
		SpecialItemRule existing = Config.specialItems.get(rule.key());
		mc.setScreenAndShow(new PriceScreen(this, existing != null ? existing : rule));
	}

	private void filter() {
		String q = normalize(search.getValue());
		shown.clear();
		for (Entry e : index()) {
			if (q.isEmpty() || normalize(e.name()).contains(q) || normalize(e.id()).contains(q)) shown.add(e);
		}
		Comparator<Entry> cmp = Comparator.<Entry>comparingInt(e -> Config.limits.containsKey(e.id()) ? 0 : 1)
				.thenComparing(e -> e.name(), String.CASE_INSENSITIVE_ORDER);
		shown.sort(cmp);
		scroll = Math.max(0, Math.min(scroll, maxScroll()));
	}

	private int rows() {
		return Math.max(1, (this.height - TOP - 16) / ROW);
	}

	private int maxScroll() {
		return Math.max(0, shown.size() - rows());
	}

	private int left() {
		return this.width / 2 - 160;
	}

	private int right() {
		return this.width / 2 + 160;
	}

	private Entry at(double mx, double my) {
		if (mx < left() || mx >= right() || my < TOP) return null;
		int r = (int) ((my - TOP) / ROW);
		if (r >= rows()) return null;
		int i = scroll + r;
		return i < shown.size() ? shown.get(i) : null;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
		super.extractRenderState(g, mx, my, delta);
		g.centeredText(this.font, "AH Highlight", this.width / 2, 10, 0xFFFFFFFF);
		g.centeredText(this.font, "Klicke ein Item an, um den Grenzpreis einzustellen", this.width / 2, 103, 0xFFBBBBBB);

		Entry hover = at(mx, my);
		for (int r = 0; r < rows(); r++) {
			int i = scroll + r;
			if (i >= shown.size()) break;
			Entry e = shown.get(i);
			int y = TOP + r * ROW;
			Double limit = Config.limits.get(e.id());
			boolean hov = e == hover;
			g.fill(left(), y, right(), y + ROW - 2, limit != null ? 0x6022AA33 : hov ? 0x50FFFFFF : 0x30000000);
			g.item(e.stack(), left() + 3, y + 2);
			g.text(this.font, this.font.plainSubstrByWidth(e.name(), 170), left() + 26, y + 7, 0xFFFFFFFF);
			String right = limit != null ? "bis " + Hud.money(limit) : hov ? "Preis einstellen" : "";
			if (!right.isEmpty()) {
				g.text(this.font, right, right() - 6 - this.font.width(right), y + 7, limit != null ? 0xFF80FF80 : 0xFFAAAAAA);
			}
		}
		if (shown.isEmpty()) {
			g.centeredText(this.font, "Keine Items gefunden", this.width / 2, TOP + 10, 0xFFCCCCCC);
		}
		if (!notice.isEmpty()) {
			g.centeredText(this.font, notice, this.width / 2, this.height - 12, 0xFFFF8888);
		}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
		if (super.mouseClicked(event, doubled)) return true;
		Entry e = at(event.x(), event.y());
		if (e != null) {
			lastScroll = scroll;
			Minecraft.getInstance().setScreenAndShow(new PriceScreen(this, e.item()));
			return true;
		}
		return false;
	}

	@Override
	public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
		scroll = Math.max(0, Math.min(maxScroll(), scroll - (int) Math.signum(scrollY) * 3));
		lastScroll = scroll;
		return true;
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
