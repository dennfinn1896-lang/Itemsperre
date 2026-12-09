package de.ahh;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

/** Preis einstellen: normales Textfeld, Enter speichert. Beispiele: 500k, 25M, 1,5 Mio, 25.000.000 */
public class PriceScreen extends Screen {
	private final Screen parent;
	private final Item item;
	private final ItemStack stack;
	private final SpecialItemRule rule;
	private final String key;
	private TextFieldWidget price;
	private String error = "";

	public PriceScreen(Screen parent, Item item) {
		this(parent, item, null);
	}

	public PriceScreen(Screen parent, SpecialItemRule rule) {
		this(parent, Registries.ITEM.get(Identifier.of(rule.itemId)), rule);
	}

	private PriceScreen(Screen parent, Item item, SpecialItemRule rule) {
		super(Text.literal("AH-Preis"));
		this.parent = parent;
		this.item = item;
		this.stack = new ItemStack(item);
		this.rule = rule;
		this.key = rule != null ? rule.key() : Registries.ITEM.getId(item).toString();
	}

	private double currentLimit() {
		if (rule != null) return rule.limit;
		Double d = Config.limits.get(key);
		return d == null ? 0 : d;
	}

	@Override
	protected void init() {
		int cx = this.width / 2;
		int y0 = this.height / 2 - 28;
		addDrawable((g, mx, my, d) -> {
			Ui.panel(g, cx - 124, y0 - 76, 248, 220);
			Ui.header(g, cx - 124, y0 - 76, 248, 22);
			g.drawTextWithShadow(this.textRenderer, "Preis einstellen", cx - 116, y0 - 69, Ui.ACCENT);
			g.fill(cx - 11, y0 - 53, cx + 11, y0 - 31, Ui.BORDER);
			g.fill(cx - 10, y0 - 52, cx + 10, y0 - 32, 0xFF0C0E14);
		});

		price = new TextFieldWidget(this.textRenderer, cx - 100, y0, 200, 20, Text.literal("Preis"));
		price.setPlaceholder(Text.literal("z. B. 25M oder 500k"));
		price.setMaxLength(24);
		double cur = currentLimit();
		if (cur > 0) price.setText(String.valueOf((long) cur));
		price.setChangedListener(s -> error = "");
		addDrawableChild(price);
		setInitialFocus(price);

		addDrawableChild(ButtonWidget.builder(Text.literal("Speichern"), b -> save())
				.dimensions(cx - 100, y0 + 40, 98, 20).build());
		addDrawableChild(ButtonWidget.builder(Text.literal("Entfernen"), b -> remove())
				.dimensions(cx + 2, y0 + 40, 98, 20).build());
		addDrawableChild(ButtonWidget.builder(Text.literal("Verzauberungen"),
				b -> {
					java.util.Map<String, Integer> m = Config.requiredEnchantments.computeIfAbsent(key, k -> new java.util.LinkedHashMap<>());
					MinecraftClient.getInstance().setScreen(new EnchantmentScreen(this, item, m, () -> {
						if (m.isEmpty()) Config.requiredEnchantments.remove(key);
						Config.saveEnchantments();
					}));
				})
				.dimensions(cx - 100, y0 + 64, 200, 20).build());
		addDrawableChild(ButtonWidget.builder(Text.literal("Weitere Preisstufen"),
				b -> MinecraftClient.getInstance().setScreen(new TierScreen(this, item, key)))
				.dimensions(cx - 100, y0 + 88, 200, 20).build());
		addDrawableChild(ButtonWidget.builder(Text.literal("Zurück"), b -> close())
				.dimensions(cx - 100, y0 + 112, 200, 20).build());
	}

	private void save() {
		double v = PriceParser.parse(price.getValue());
		if (v <= 0) {
			error = "Preis nicht erkannt. Beispiel: 500k oder 25M.";
			return;
		}
		if (rule != null) {
			rule.limit = v;
			Config.specialItems.put(rule.key(), rule);
			Config.saveSpecialItems();
		} else {
			Config.limits.put(key, v);
			Config.saveLimits();
		}
		close();
	}

	private void remove() {
		if (rule != null) {
			if (rule.builtin) {
				rule.limit = 0;
			} else {
				Config.specialItems.remove(rule.key());
			}
			Config.saveSpecialItems();
		} else {
			Config.limits.remove(key);
			Config.saveLimits();
		}
		if (Config.requiredEnchantments.remove(key) != null) Config.saveEnchantments();
		if (Config.tiers.remove(key) != null) Config.saveTiers();
		close();
	}

	@Override
	public boolean keyPressed(KeyInput event) {
		int k = event.key();
		if (k == 257 || k == 335) { // Enter / Num-Enter
			save();
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public void render(DrawContext g, int mx, int my, float delta) {
		super.render(g, mx, my, delta);
		int cx = this.width / 2;
		int y0 = this.height / 2 - 28;
		g.drawItem(stack, cx - 8, y0 - 50);
		g.drawCenteredTextWithShadow(this.textRenderer, rule != null ? rule.label() : stack.getName().getString(), cx, y0 - 27, 0xFFFFFFFF);
		g.drawCenteredTextWithShadow(this.textRenderer, "Angebote bis zu diesem Stückpreis werden markiert", cx, y0 - 16, 0xFF8E97AB);

		if (!error.isEmpty()) {
			g.drawCenteredTextWithShadow(this.textRenderer, error, cx, y0 + 25, 0xFFFF6666);
		} else {
			double v = PriceParser.parse(price.getValue());
			if (!price.getValue().isBlank() && v > 0) {
				g.drawCenteredTextWithShadow(this.textRenderer, "= $" + Hud.money(v) + " pro Stück", cx, y0 + 25, 0xFF80FF80);
			}
		}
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
