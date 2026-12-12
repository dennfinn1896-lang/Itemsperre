package de.ahh;

import net.minecraft.util.Formatting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.Click;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Hauptmenue (Taste O): Schalter, Item suchen, anklicken, Preis einstellen. */
public class ItemScreen extends Screen {
	private static final int TOP = 176;
	private static final int ROW = 22;
	private static final int[] MAXES = {1, 3, 5, 10, 25, 50, 100};
	private static final int[] PROFITS = {0, 10_000, 20_000, 50_000, 100_000, 500_000, 1_000_000};
	private static final int[] DELAYS = {2, 4, 6, 10, 20, 40, 60, 100};

	private record Entry(String id, String name, Item item, ItemStack stack) {}

	private static List<Entry> index;
	private static String lastSearch = "";
	private static int lastScroll = 0;

	private TextFieldWidget search;
	private final List<Entry> shown = new ArrayList<>();
	private int scroll;
	private String notice = "";

	public ItemScreen() {
		super(Text.literal("Aha Highlights"));
		this.scroll = lastScroll;
	}

	private static List<Entry> index() {
		if (index == null) {
			List<Entry> list = new ArrayList<>();
			for (Item item : Registries.ITEM) {
				if (item == Items.AIR) continue;
				ItemStack st = new ItemStack(item);
				list.add(new Entry(Registries.ITEM.getId(item).toString(), st.getName().getString(), item, st));
			}
			index = list;
		}
		return index;
	}

	private static String normalize(String s) {
		return s.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}:]+", " ").trim();
	}

	private static Text onOff(String label, boolean on) {
		return Text.literal(label + ": " + (on ? "AN" : "AUS")).formatted(on ? Formatting.GREEN : Formatting.RED);
	}

	private static Text maxLabel() {
		return Text.literal("Max. Käufe: " + Config.autoMax);
	}

	private static Text delayLabel() {
		return Text.literal("Tempo: " + String.format(Locale.GERMANY, "%.1f s", Config.autoDelay / 20.0));
	}

	private static Text minLabel() {
		return Text.literal("Min.-Profit: " + (Config.autoMinProfit <= 0 ? "Aus" : "ab " + Hud.shortMoney(Config.autoMinProfit)));
	}

	private static int next(int[] steps, int current) {
		for (int s : steps) if (s > current) return s;
		return steps[0];
	}

	private int left() {
		return this.width / 2 - 150;
	}

	private int right() {
		return this.width / 2 + 150;
	}

	@Override
	protected void init() {
		int cx = this.width / 2;

		addDrawable((g, mx, my, d) -> {
			Ui.panel(g, cx - 170, 6, 340, this.height - 12);
			Ui.header(g, cx - 170, 6, 340, 22);
			g.drawTextWithShadow(this.textRenderer, "Aha Highlights", cx - 162, 13, Ui.ACCENT);
			g.drawTextWithShadow(this.textRenderer, "by Yazibi", cx - 162 + this.textRenderer.getWidth("Aha Highlights") + 6, 13, Ui.MUTED);
			String hint = "Taste O";
			g.drawTextWithShadow(this.textRenderer, hint, cx + 162 - this.textRenderer.getWidth(hint), 13, Ui.MUTED);
		});

		search = new TextFieldWidget(this.textRenderer, left(), 34, 300, 20, Text.literal("Suche"));
		search.setPlaceholder(Text.literal("Item suchen..."));
		search.setText(lastSearch);
		search.setChangedListener(s -> {
			lastSearch = s;
			scroll = 0;
			filter();
		});
		addDrawableChild(search);

		addDrawableChild(ButtonWidget.builder(onOff("Mod", Config.enabled), b -> {
			Config.enabled = !Config.enabled;
			Config.saveSettings();
			b.setMessage(onOff("Mod", Config.enabled));
		}).dimensions(left(), 58, 148, 20).build());

		addDrawableChild(ButtonWidget.builder(onOff("Auto-Kaufen", Config.autoBuy), b -> {
			Config.autoBuy = !Config.autoBuy;
			Config.saveSettings();
			b.setMessage(onOff("Auto-Kaufen", Config.autoBuy));
		}).dimensions(left() + 152, 58, 148, 20).build());

		addDrawableChild(ButtonWidget.builder(maxLabel(), b -> {
			Config.autoMax = next(MAXES, Config.autoMax);
			Config.saveSettings();
			b.setMessage(maxLabel());
		}).dimensions(left(), 82, 148, 20).build());

		addDrawableChild(ButtonWidget.builder(delayLabel(), b -> {
			Config.autoDelay = next(DELAYS, Config.autoDelay);
			Config.saveSettings();
			b.setMessage(delayLabel());
		}).dimensions(left() + 152, 82, 148, 20).build());

		addDrawableChild(ButtonWidget.builder(Text.literal("Spezialitems"),
				b -> MinecraftClient.getInstance().setScreen(new SpecialItemScreen(this)))
				.dimensions(left(), 106, 148, 20).build());

		addDrawableChild(ButtonWidget.builder(Text.literal("Aus Hand hinzufügen"), b -> addFromHand())
				.dimensions(left() + 152, 106, 148, 20).build());

		addDrawableChild(ButtonWidget.builder(minLabel(), b -> {
			Config.autoMinProfit = next(PROFITS, Config.autoMinProfit);
			Config.saveSettings();
			b.setMessage(minLabel());
		}).dimensions(left(), 130, 148, 20).build());

		addDrawableChild(ButtonWidget.builder(onOff("Clip-Modus", Config.clipMode), b -> {
			Config.toggleClip();
			b.setMessage(onOff("Clip-Modus", Config.clipMode));
		}).dimensions(left() + 152, 130, 148, 20).build());

		setInitialFocus(search);
		filter();
	}

	private void addFromHand() {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.player == null) return;
		SpecialItemRule rule = SpecialItems.fromStack(mc.player.getMainHandStack());
		if (rule == null) {
			notice = "Halte ein benanntes Spezialitem in der Haupthand";
			return;
		}
		SpecialItemRule existing = Config.specialItems.get(rule.key());
		mc.setScreen(new PriceScreen(this, existing != null ? existing : rule));
	}

	private void filter() {
		String q = normalize(search.getText());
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

	private Entry at(double mx, double my) {
		if (mx < left() || mx >= right() || my < TOP) return null;
		int r = (int) ((my - TOP) / ROW);
		if (r >= rows()) return null;
		int i = scroll + r;
		return i < shown.size() ? shown.get(i) : null;
	}

	@Override
	public void render(DrawContext g, int mx, int my, float delta) {
		super.render(g, mx, my, delta);

		// Legende der Profit-Farben
		int ly = 158;
		g.drawTextWithShadow(this.textRenderer, "Profit:", left(), ly, Ui.MUTED);
		String[] labels = {"bis 25 %", "ab 25 %", "ab 50 %", "ab 75 %"};
		double[] samples = {0.1, 0.3, 0.6, 0.9};
		int lx = left() + 40;
		for (int i = 0; i < 4; i++) {
			g.fill(lx, ly, lx + 8, ly + 8, 0xFF000000 | Prices.rgb(samples[i]));
			g.drawTextWithShadow(this.textRenderer, labels[i], lx + 11, ly, Ui.TEXT);
			lx += 14 + this.textRenderer.getWidth(labels[i]) + 8;
		}

		Entry hover = at(mx, my);
		for (int r = 0; r < rows(); r++) {
			int i = scroll + r;
			if (i >= shown.size()) break;
			Entry e = shown.get(i);
			int y = TOP + r * ROW;
			Double limit = Config.limits.get(e.id());
			boolean hov = e == hover;
			g.fill(left(), y, right(), y + ROW - 2, hov ? Ui.ROW_HOVER : Ui.ROW);
			g.fill(left(), y, left() + 2, y + ROW - 2, limit != null ? Ui.ACCENT : 0xFF2E3547);
			g.drawItem(e.stack(), left() + 6, y + 2);
			g.drawTextWithShadow(this.textRenderer, this.textRenderer.trimToWidth(e.name(), 170), left() + 28, y + 7, Ui.TEXT);
			int nt = Config.tiers.getOrDefault(e.id(), java.util.List.of()).size();
			String right = limit != null ? "bis " + Hud.money(limit) + (nt > 0 ? " (+" + nt + ")" : "") : hov ? "Preis einstellen" : "";
			if (!right.isEmpty()) {
				g.drawTextWithShadow(this.textRenderer, right, right() - 6 - this.textRenderer.getWidth(right), y + 7, limit != null ? 0xFF7CF2A6 : Ui.MUTED);
			}
		}
		if (shown.isEmpty()) {
			g.drawCenteredTextWithShadow(this.textRenderer, "Keine Items gefunden", this.width / 2, TOP + 10, Ui.MUTED);
		}
		if (!notice.isEmpty()) {
			g.drawCenteredTextWithShadow(this.textRenderer, notice, this.width / 2, this.height - 18, 0xFFFF8888);
		}
	}

	@Override
	public boolean mouseClicked(Click event, boolean doubled) {
		if (super.mouseClicked(event, doubled)) return true;
		Entry e = at(event.x(), event.y());
		if (e != null) {
			lastScroll = scroll;
			MinecraftClient.getInstance().setScreen(new PriceScreen(this, e.item()));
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
	public boolean shouldPause() {
		return false;
	}
}
