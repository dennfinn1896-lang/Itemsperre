package de.ahh;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomModelData;

/** Spezialitems = Items mit eigenem Namen oder Custom-Model-Data (z. B. Server-Items). */
public final class SpecialItems {
	private SpecialItems() {}

	public static SpecialItemRule fromStack(ItemStack stack) {
		if (stack == null || stack.isEmpty()) return null;
		String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
		String name = distinctiveName(stack);
		CustomModelData cmd = stack.get(DataComponents.CUSTOM_MODEL_DATA);
		String model = cmd == null ? "" : cmd.toString();
		if (name.isBlank() && model.isBlank()) return null;
		SpecialItemRule rule = new SpecialItemRule(id, name, model, 0);
		java.util.List<String> lore = new java.util.ArrayList<>(loreLines(stack));
		if (!lore.isEmpty()) rule.lore = lore;
		SpecialIcons.capture(rule, stack);
		return rule;
	}

	public static String key(String itemId, String name, String modelData) {
		return itemId + "\u001f" + name + "\u001f" + modelData;
	}

	public static boolean matches(ItemStack stack, SpecialItemRule rule) {
		if (stack == null || stack.isEmpty() || rule == null) return false;
		String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
		if (!"*".equals(rule.itemId) && !id.equals(rule.itemId)) return false;
		String name = distinctiveName(stack);
		if (rule.anyModel) {
			String a = loose(name.isBlank() ? stack.getHoverName().getString() : name);
			if (a.isEmpty() || !a.equals(loose(rule.name))) return false;
		} else {
			CustomModelData cmd = stack.get(DataComponents.CUSTOM_MODEL_DATA);
			String model = cmd == null ? "" : cmd.toString();
			if (!name.equals(rule.name == null ? "" : rule.name)
					|| !model.equals(rule.modelData == null ? "" : rule.modelData)) return false;
		}
		return loreOk(stack, rule);
	}

	/**
	 * Faelschungs-Schutz: Das Original hat eine feste Beschreibung (z. B. "Original: Paper", "Aufsetzbar").
	 * Ein nur umbenanntes Item hat sie nicht. Zeilen mit Spielernamen oder Seriennummern zaehlen nicht ein:
	 * Ziffern sind Platzhalter, und es muessen nur die meisten Zeilen passen, nicht alle.
	 */
	public static boolean loreOk(ItemStack stack, SpecialItemRule rule) {
		if (rule.lore == null || rule.lore.isEmpty()) return true;
		java.util.Set<String> have = new java.util.HashSet<>(loreLines(stack));
		int n = rule.lore.size();
		int need = n <= 3 ? n : (int) Math.ceil(n * 0.6);
		int ok = 0;
		for (String l : rule.lore) if (have.contains(l)) ok++;
		return ok >= need;
	}

	/** Beschreibungszeilen als Vergleichsform: klein, Ziffern -> #, ohne Sonderzeichen. */
	public static java.util.List<String> loreLines(ItemStack stack) {
		java.util.List<String> out = new java.util.ArrayList<>();
		var lore = stack.get(DataComponents.LORE);
		if (lore == null) return out;
		for (var line : lore.lines()) {
			String n = line.getString().toLowerCase(java.util.Locale.ROOT).replaceAll("\\d+", "#").replaceAll("[^\\p{L}#]+", "");
			if (n.startsWith("original")) continue; // "Original: X" fuegt deine Fake-Schutz-Mod hinzu, steht nicht im Item
			if (!n.isEmpty() && !n.equals("#")) out.add(n);
		}
		return out;
	}

	public static Item itemOf(String id) {
		if (id == null || id.equals("*")) return Items.PAPER;
		Item it = BuiltInRegistries.ITEM.getValue(Identifier.parse(id));
		return it == null || it == Items.AIR ? Items.PAPER : it;
	}

	public static String loose(String s) {
		return s == null ? "" : s.toLowerCase(java.util.Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]+", "");
	}

	private static String distinctiveName(ItemStack stack) {
		String n = stack.getHoverName().getString();
		String base = new ItemStack(stack.getItem()).getHoverName().getString();
		return n.equals(base) ? "" : n;
	}
}
