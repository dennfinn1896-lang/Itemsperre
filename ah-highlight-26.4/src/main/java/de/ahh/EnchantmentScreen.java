package de.ahh;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;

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
	private final Map<String, Integer> map;
	private final Runnable onChange;
	private final Registry<Enchantment> registry;
	private final List<Enchantment> available = new ArrayList<>();
	private int scroll;

	public EnchantmentScreen(Screen parent, Item item, Map<String, Integer> map, Runnable onChange) {
		super(Component.literal("Verzauberungen"));
		this.parent = parent;
		this.item = item;
		this.map = map;
		this.onChange = onChange;
		Minecraft mc = Minecraft.getInstance();
		this.registry = mc.level == null ? null : mc.level.registryAccess().lookup(Registries.ENCHANTMENT).orElse(null);
		if (registry != null) {
			ItemStack st = new ItemStack(item);
			for (Enchantment e : registry) {
				if (item == Items.ENCHANTED_BOOK || e.canEnchant(st)) available.add(e);
			}
			available.sort(Comparator.comparing(this::name));
		}
	}

	private String id(Enchantment e) {
		Identifier id = registry.getKey(e);
		return id == null ? "" : id.toString();
	}

	private String name(Enchantment e) {
		String id = id(e);
		return id.substring(id.indexOf(':') + 1).replace('_', ' ');
	}

	private int level(Enchantment e) {
		return map.getOrDefault(id(e), 0);
	}

	private void cycle(Enchantment e) {
		int next = level(e) + 1;
		if (next > e.getMaxLevel()) map.remove(id(e));
		else map.put(id(e), next);
		onChange.run();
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

	private void addRenderableOnly(net.minecraft.client.gui.components.Renderable r) {
		addRenderableWidget(Ui.layer(r));
	}

	@Override
	protected void init() {
		addRenderableOnly(g -> {
			int mx = g.mouseX(), my = g.mouseY();
			Ui.panel(g, this.width / 2 - 180, 6, 360, this.height - 12);
			Ui.header(g, this.width / 2 - 180, 6, 360, 22);
			g.text(this.font, "Verzauberungen", this.width / 2 - 172, 13, Ui.ACCENT);
		});
		addRenderableWidget(Button.builder(Component.literal("Zurück"), b -> onClose())
				.bounds(this.width / 2 - 60, this.height - 28, 120, 20).build());
			addRenderableOnly(Ui.skinner(this));
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		int mx = g.mouseX(), my = g.mouseY();
		float delta = 0f;
		super.extractRenderState(g);
		g.centeredText(this.font, new ItemStack(item).getHoverName(), this.width / 2, 34, 0xFFFFFFFF);
		g.centeredText(this.font, "Klick erhöht die Mindeststufe; nach der Höchststufe wird sie entfernt", this.width / 2, 46, Ui.MUTED);
		if (available.isEmpty()) {
			g.centeredText(this.font, "Keine passenden Verzauberungen gefunden", this.width / 2, TOP + 12, 0xFFCCCCCC);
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
			g.text(this.font, name(e), left() + 6, y + 7, 0xFFFFFFFF);
			String t = lvl > 0 ? "ab Stufe " + lvl : "egal (max " + e.getMaxLevel() + ")";
			g.text(this.font, t, right() - 6 - this.font.width(t), y + 7, lvl > 0 ? 0xFF9BEF7A : 0xFFAAAAAA);
		}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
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
	public void onClose() {
		Minecraft.getInstance().setScreenAndShow(parent);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
