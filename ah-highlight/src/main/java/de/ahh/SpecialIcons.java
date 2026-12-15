package de.ahh;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.RegistryOps;
import net.minecraft.world.item.ItemStack;

/**
 * Merkt sich das echte Aussehen (Modell aus dem Resource Pack) von Spezialitems, damit das Menue
 * dasselbe Icon zeigt wie dein Inventar. Wird automatisch aufgenommen, sobald ein passendes Item auftaucht.
 */
public final class SpecialIcons {
	private SpecialIcons() {}

	private static final java.util.Map<SpecialItemRule, ItemStack> CACHE = new java.util.WeakHashMap<>();

	/** Icon einmalig speichern (nur wenn die Regel noch keins hat). */
	public static void capture(SpecialItemRule rule, ItemStack stack) {
		if (rule == null || rule.icon != null || stack == null || stack.isEmpty()) return;
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null) return;
		try {
			ItemStack copy = stack.copyWithCount(1);
			copy.remove(DataComponents.LORE);
			var ops = RegistryOps.create(JsonOps.INSTANCE, mc.level.registryAccess());
			JsonElement json = ItemStack.CODEC.encodeStart(ops, copy).result().orElse(null);
			if (json == null) return;
			rule.icon = json.toString();
			CACHE.remove(rule);
			Config.saveSpecialItems();
		} catch (Throwable t) {
			rule.icon = "";
		}
	}

	/** Item fuers Menue: das gespeicherte Original-Icon oder das normale Minecraft-Item. */
	public static ItemStack stackFor(SpecialItemRule rule) {
		ItemStack c = CACHE.get(rule);
		if (c != null) return c;
		ItemStack result = new ItemStack(SpecialItems.itemOf(rule.itemId));
		Minecraft mc = Minecraft.getInstance();
		if (rule.icon != null && !rule.icon.isEmpty() && mc.level != null) {
			try {
				var ops = RegistryOps.create(JsonOps.INSTANCE, mc.level.registryAccess());
				ItemStack s = ItemStack.CODEC.parse(ops, JsonParser.parseString(rule.icon)).result().orElse(null);
				if (s != null && !s.isEmpty()) result = s;
			} catch (Throwable ignored) { }
		}
		CACHE.put(rule, result);
		return result;
	}
}
