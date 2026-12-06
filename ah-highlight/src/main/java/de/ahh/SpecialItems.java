package de.ahh;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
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
		return new SpecialItemRule(id, name, model, 0);
	}

	public static String key(String itemId, String name, String modelData) {
		return itemId + "\u001f" + name + "\u001f" + modelData;
	}

	public static boolean matches(ItemStack stack, SpecialItemRule rule) {
		if (stack == null || stack.isEmpty() || rule == null) return false;
		String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
		if (!id.equals(rule.itemId)) return false;
		String name = distinctiveName(stack);
		if (rule.anyModel) {
			String a = loose(name.isBlank() ? stack.getHoverName().getString() : name);
			return !a.isEmpty() && a.equals(loose(rule.name));
		}
		CustomModelData cmd = stack.get(DataComponents.CUSTOM_MODEL_DATA);
		String model = cmd == null ? "" : cmd.toString();
		return name.equals(rule.name == null ? "" : rule.name)
				&& model.equals(rule.modelData == null ? "" : rule.modelData);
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
