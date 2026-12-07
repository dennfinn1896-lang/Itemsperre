package de.hugosmp.hugodrop;

import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.ItemTags;

import java.util.function.Predicate;

/** Schutzgruppen in der Reihenfolge, in der sie im Menü erscheinen (zeilenweise, 2 Spalten). */
public enum ProtectGroup {
    MACE("Mace", s -> s.isOf(Items.MACE)),
    END_CRYSTAL("End Crystal", s -> s.isOf(Items.END_CRYSTAL)),
    LEVER("Lever", s -> s.isOf(Items.LEVER)),
    COBWEB("Cobweb", s -> s.isOf(Items.COBWEB)),
    BREEZE_ROD("Breeze Rod", s -> s.isOf(Items.BREEZE_ROD)),
    ELYTRA("Elytra", s -> s.isOf(Items.ELYTRA)),
    WIND_CHARGE("Wind Charge", s -> s.isOf(Items.WIND_CHARGE)),
    SWORD("Sword", s -> s.isIn(ItemTags.SWORDS)),
    AXE("Axe", s -> s.isIn(ItemTags.AXES)),
    PICKAXE("Pickaxe", s -> s.isIn(ItemTags.PICKAXES)),
    SHIELD("Shield", s -> s.isOf(Items.SHIELD)),
    OBSIDIAN("Obsidian", s -> s.isOf(Items.OBSIDIAN)),
    ARMOR("Armor", s -> s.isIn(ItemTags.HEAD_ARMOR) || s.isIn(ItemTags.CHEST_ARMOR)
            || s.isIn(ItemTags.LEG_ARMOR) || s.isIn(ItemTags.FOOT_ARMOR));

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
