package de.ahh;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;

import java.util.Map;

public final class Prices {
	private Prices() {}

	/** Gesamtpreis des Angebots aus der Beschreibung (Lore) oder -1. */
	public static double totalPrice(ItemStack stack) {
		ItemLore lore = stack.get(DataComponents.LORE);
		if (lore == null) return -1;
		for (Component line : lore.lines()) {
			double v = PriceParser.fromLine(line.getString());
			if (v >= 0) return v;
		}
		return -1;
	}

	/** true, wenn das Angebot zu deinen Einstellungen passt und der Stueckpreis nicht ueber dem Limit liegt. */
	public static boolean isUnderLimit(ItemStack stack) {
		if (!Config.enabled || stack.isEmpty() || stack.getCount() <= 0) return false;
		String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
		for (SpecialItemRule rule : Config.specialItems.values()) {
			if (SpecialItems.matches(stack, rule)) {
				return hasRequiredEnchantments(stack, rule.key()) && withinLimit(stack, rule.limit);
			}
		}
		if (SpecialItems.fromStack(stack) != null) return false;
		Double limit = Config.limits.get(id);
		return limit != null && hasRequiredEnchantments(stack, id) && withinLimit(stack, limit);
	}

	private static boolean withinLimit(ItemStack stack, double limit) {
		double total = totalPrice(stack);
		return total >= 0 && total / stack.getCount() <= limit;
	}

	private static boolean hasRequiredEnchantments(ItemStack stack, String key) {
		Map<String, Integer> req = Config.requiredEnchantments.getOrDefault(key, Map.of());
		if (req.isEmpty()) return true;
		ItemEnchantments ench = stack.get(DataComponents.ENCHANTMENTS);
		ItemEnchantments stored = stack.get(DataComponents.STORED_ENCHANTMENTS);
		for (Map.Entry<String, Integer> e : req.entrySet()) {
			if (!has(ench, e.getKey(), e.getValue()) && !has(stored, e.getKey(), e.getValue())) return false;
		}
		return true;
	}

	private static boolean has(ItemEnchantments ench, String id, int level) {
		if (ench == null || ench.isEmpty()) return false;
		for (it.unimi.dsi.fastutil.objects.Object2IntMap.Entry<Holder<Enchantment>> e : ench.entrySet()) {
			String eid = e.getKey().unwrapKey().map(k -> k.identifier().toString()).orElse("");
			if (eid.equals(id) && e.getIntValue() >= level) return true;
		}
		return false;
	}
}
