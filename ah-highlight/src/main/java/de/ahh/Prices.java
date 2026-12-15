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

	/** Dein Hoechstpreis pro Stueck fuer dieses Item (Grundpreis oder passende Preisstufe, hoechster gewinnt) oder null. */
	private static Double limitFor(ItemStack stack) {
		if (!Config.enabled || stack.isEmpty() || stack.getCount() <= 0) return null;
		String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
		String key = id;
		double base = 0;
		SpecialItemRule special = null;
		for (SpecialItemRule rule : Config.specialItems.values()) {
			// mehrere Regeln koennen passen (z. B. Vorgabe ohne Preis + eigene): die mit dem hoechsten Preis gilt
			if (!SpecialItems.matches(stack, rule)) continue;
			if (rule.icon == null) SpecialIcons.capture(rule, stack);
			if (special == null || rule.limit > special.limit) special = rule;
		}
		if (special != null) {
			key = special.key();
			base = special.limit;
		} else if (SpecialItems.fromStack(stack) != null) {
			return null;
		} else {
			Double l = Config.limits.get(id);
			base = l == null ? 0 : l;
		}
		double best = 0;
		if (base > 0 && hasRequiredEnchantments(stack, key)) best = base;
		for (Tier t : Config.tiers.getOrDefault(key, java.util.List.of())) {
			if (t.limit > best && satisfies(stack, t.enchants)) best = t.limit;
		}
		return best > 0 ? best : null;
	}

	/** Gewinn in Geld: dein Hoechstpreis fuer die Menge minus Angebotspreis, oder -1. */
	public static double profitAmount(ItemStack stack) {
		Double l = limitFor(stack);
		double t = totalPrice(stack);
		if (l == null || t < 0) return -1;
		return l * stack.getCount() - t;
	}

	private record Cached(int rev, int count, Object lore, double value) {}

	/** Zwischenspeicher pro ItemStack: die Bewertung wird nicht mehr in jedem Bild neu berechnet. */
	private static final java.util.Map<ItemStack, Cached> CACHE = new java.util.WeakHashMap<>();

	/** Profit als Anteil 0..1 (0,9 = Angebot kostet nur 10 % deines Preises) oder -1, wenn nicht guenstig genug. */
	public static double profit(ItemStack stack) {
		if (stack.isEmpty()) return -1;
		Object lore = stack.get(DataComponents.LORE);
		Cached c = CACHE.get(stack);
		int rev = Config.rev;
		if (c != null && c.rev == rev && c.count == stack.getCount() && c.lore == lore) return c.value;
		double v = computeProfit(stack);
		CACHE.put(stack, new Cached(rev, stack.getCount(), lore, v));
		return v;
	}

	private static double computeProfit(ItemStack stack) {
		Double limit = limitFor(stack);
		if (limit == null) return -1;
		double total = totalPrice(stack);
		if (total < 0 || isBlocked(stack, total)) return -1;
		double unit = total / stack.getCount();
		if (unit > limit) return -1;
		return Math.min(1, 1 - unit / limit);
	}

	private static final java.util.regex.Pattern SELLER = java.util.regex.Pattern.compile(
			"(?i)(?:verk(?:ä|ae)ufer|seller|besitzer|owner|von|from)\\s*[:\\-]?\\s*([A-Za-z0-9_]{3,16})");

	/** Verkaeufername aus der Beschreibung (z. B. "Verkaeufer: Name") oder null. */
	public static String seller(ItemStack stack) {
		var lore = stack.get(DataComponents.LORE);
		if (lore == null) return null;
		for (var line : lore.lines()) {
			var m = SELLER.matcher(line.getString());
			if (m.find()) return m.group(1);
		}
		return null;
	}

	/** Bann-Schutz: gesperrter Verkaeufer in der Beschreibung oder gesperrter Gesamtpreis (z. B. genau $1 / $2). */
	public static boolean isBlocked(ItemStack stack, double total) {
		for (double p : Config.blockedPrices) {
			if (Math.abs(total - p) < 0.001) return true;
		}
		if (Config.blockedSellers.isEmpty()) return false;
		var lore = stack.get(DataComponents.LORE);
		if (lore == null) return false;
		for (var line : lore.lines()) {
			String l = line.getString().toLowerCase(java.util.Locale.ROOT);
			for (String seller : Config.blockedSellers) {
				if (!seller.isBlank() && l.contains(seller.toLowerCase(java.util.Locale.ROOT))) return true;
			}
		}
		return false;
	}

	public static boolean isUnderLimit(ItemStack stack) {
		return profit(stack) >= 0;
	}

	/** Reine Farbe (ohne Transparenz) nach Profit. */
	public static int rgb(double profit) {
		if (profit >= 0.75) return 0xFF2D2D;
		if (profit >= 0.50) return 0xFF8A1A;
		if (profit >= 0.25) return 0xFFE02E;
		return 0x2BD66B;
	}

	/** Farbe nach Profit: Gruen = knapp unter deinem Preis, Gelb ab 25 %, Orange ab 50 %, Rot ab 75 %. */
	public static int color(double profit) {
		if (profit >= 0.75) return 0xC0FF2222;
		if (profit >= 0.50) return 0xC0FF8800;
		if (profit >= 0.25) return 0xC0FFE000;
		return 0xC000DD33;
	}

	private static boolean hasRequiredEnchantments(ItemStack stack, String key) {
		return satisfies(stack, Config.requiredEnchantments.getOrDefault(key, Map.of()));
	}

	private static boolean satisfies(ItemStack stack, Map<String, Integer> req) {
		if (req == null || req.isEmpty()) return true;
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
