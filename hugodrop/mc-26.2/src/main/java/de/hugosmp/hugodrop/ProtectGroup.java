package de.hugosmp.hugodrop;

import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.function.Predicate;

/** Schutzgruppen in der Reihenfolge, in der sie im Menue erscheinen (zeilenweise, 2 Spalten). */
public enum ProtectGroup {
	MACE("Mace", s -> s.is(Items.MACE)),
	END_CRYSTAL("End Crystal", s -> s.is(Items.END_CRYSTAL)),
	LEVER("Lever", s -> s.is(Items.LEVER)),
	COBWEB("Cobweb", s -> s.is(Items.COBWEB)),
	BREEZE_ROD("Breeze Rod", s -> s.is(Items.BREEZE_ROD)),
	ELYTRA("Elytra", s -> s.is(Items.ELYTRA)),
	WIND_CHARGE("Wind Charge", s -> s.is(Items.WIND_CHARGE)),
	SWORD("Sword", s -> s.is(ItemTags.SWORDS)),
	AXE("Axe", s -> s.is(ItemTags.AXES)),
	PICKAXE("Pickaxe", s -> s.is(ItemTags.PICKAXES)),
	SHIELD("Shield", s -> s.is(Items.SHIELD)),
	OBSIDIAN("Obsidian", s -> s.is(Items.OBSIDIAN)),
	ARMOR("Armor", s -> s.is(ItemTags.HEAD_ARMOR) || s.is(ItemTags.CHEST_ARMOR)
			|| s.is(ItemTags.LEG_ARMOR) || s.is(ItemTags.FOOT_ARMOR));

	public final String label;
	private final Predicate<ItemStack> matcher;

	ProtectGroup(String label, Predicate<ItemStack> matcher) {
		this.label = label;
		this.matcher = matcher;
	}

	public boolean matches(ItemStack stack) {
		return matcher.test(stack);
	}
}
