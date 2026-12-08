package de.ahh;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.Click;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.enchantment.Enchantment;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Mindest-Verzauberungen: Klick erhoeht die Stufe, nach der hoechsten Stufe wird sie entfernt. */
public class EnchantmentScreen extends Screen {
	private static final int TOP = 62;
	private static final int ROW = 22;

	private final Screen parent;
	private final Item item;
	private final String key;
	private final Registry<Enchantment> registry;
	private final List<Enchantment> available = new ArrayList<>();
	private int scroll;

	public EnchantmentScreen(Screen parent, Item item, String key) {
		super(Text.literal("Verzauberungen"));
		this.parent = parent;
		this.item = item;
		this.key = key;
		MinecraftClient mc = MinecraftClient.getInstance();
		this.registry = mc.world == null ? null : mc.world.getRegistryManager().getOptional(RegistryKeys.ENCHANTMENT).orElse(null);
		if (registry != null) {
			ItemStack st = new ItemStack(item);
			for (Enchantment e : registry) {
				if (item == Items.ENCHANTED_BOOK || e.isAcceptableItem(st)) available.add(e);
			}
			available.sort(Comparator.comparing(this::name));
		}
	}

	private String id(Enchantment e) {
		Identifier id = registry.getId(e);
		return id == null ? "" : id.toString();
	}

	private String name(Enchantment e) {
		String id = id(e);
		return id.substring(id.indexOf(':') + 1).replace('_', ' ');
	}

	private int level(Enchantment e) {
		return Config.requiredEnchantments.getOrDefault(key, Map.of()).getOrDefault(id(e), 0);
	}

	private void cycle(Enchantment e) {
		int next = level(e) + 1;
		Map<String, Integer> map = Config.requiredEnchantments.computeIfAbsent(key, k -> new LinkedHashMap<>());
		if (next > e.getMaxLevel()) map.remove(id(e));
		else map.put(id(e), next);
		if (map.isEmpty()) Config.requiredEnchantments.remove(key);
		Config.saveEnchantments();
	}

	private int rows() {
		return Math.max(1, (this.height - TOP - 36) / ROW);
	}

	private int left() {
		return this.width / 2 - 150;
	}

	private int right() {
		return this.width / 2 + 150;
	}

	@Override
	protected void init() {
		addDrawable((g, mx, my, d) -> {
			Ui.panel(g, this.width / 2 - 180, 6, 360, this.height - 12);
			Ui.header(g, this.width / 2 - 180, 6, 360, 22);
			g.drawTextWithShadow(this.textRenderer, "Verzauberungen", this.width / 2 - 172, 13, Ui.ACCENT);
		});
		addDrawableChild(ButtonWidget.builder(Text.literal("Zurück"), b -> close())
				.dimensions(this.width / 2 - 60, this.height - 28, 120, 20).build());
	}

	@Override
	public void render(DrawContext g, int mx, int my, float delta) {
		super.render(g, mx, my, delta);
		g.drawCenteredTextWithShadow(this.textRenderer, new ItemStack(item).getName(), this.width / 2, 34, 0xFFFFFFFF);
		g.drawCenteredTextWithShadow(this.textRenderer, "Klick erhöht die Mindeststufe; nach der Höchststufe wird sie entfernt", this.width / 2, 46, 0xFF8E97AB);
		if (available.isEmpty()) {
			g.drawCenteredTextWithShadow(this.textRenderer, "Keine passenden Verzauberungen gefunden", this.width / 2, TOP + 12, 0xFFCCCCCC);
			return;
		}
		for (int r = 0; r < rows(); r++) {
			int i = scroll + r;
			if (i >= available.size()) break;
			Enchantment e = available.get(i);
			int y = TOP + r * ROW;
			int lvl = level(e);
			boolean hov = mx >= left() && mx < right() && my >= y && my < y + ROW - 2;
			g.fill(left(), y, right(), y + ROW - 2, hov ? Ui.ROW_HOVER : Ui.ROW);
			g.fill(left(), y, left() + 2, y + ROW - 2, lvl > 0 ? Ui.ACCENT : Ui.MUTED);
			g.drawTextWithShadow(this.textRenderer, name(e), left() + 6, y + 7, 0xFFFFFFFF);
			String t = lvl > 0 ? "ab Stufe " + lvl : "egal (max " + e.getMaxLevel() + ")";
			g.drawTextWithShadow(this.textRenderer, t, right() - 6 - this.textRenderer.getWidth(t), y + 7, lvl > 0 ? 0xFF80FF80 : 0xFFAAAAAA);
		}
	}

	@Override
	public boolean mouseClicked(Click event, boolean doubled) {
		if (super.mouseClicked(event, doubled)) return true;
		double mx = event.x();
		double my = event.y();
		if (mx < left() || mx >= right() || my < TOP) return false;
		int r = (int) ((my - TOP) / ROW);
		int i = scroll + r;
		if (r >= rows() || i >= available.size()) return false;
		cycle(available.get(i));
		return true;
	}

	@Override
	public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
		int max = Math.max(0, available.size() - rows());
		scroll = Math.max(0, Math.min(max, scroll - (int) Math.signum(scrollY) * 2));
		return true;
	}

	@Override
	public void close() {
		MinecraftClient.getInstance().setScreen(parent);
	}

	@Override
	public boolean shouldPause() {
		return false;
	}
}
