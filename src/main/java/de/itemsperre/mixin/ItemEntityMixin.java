package de.itemsperre.mixin;

import de.itemsperre.LockedItems;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Verhindert das Aufsammeln. Wirkt in Einzelspieler- und selbst gehosteten LAN-Welten. */
@Mixin(ItemEntity.class)
public class ItemEntityMixin {
	@Inject(method = "playerTouch", at = @At("HEAD"), cancellable = true)
	private void itemsperre$playerTouch(Player player, CallbackInfo ci) {
		var local = Minecraft.getInstance().player;
		// Nur den eigenen Spieler sperren, nicht Mitspieler im LAN
		if (local == null || !local.getUUID().equals(player.getUUID())) return;
		if (LockedItems.isPickupBlocked(((ItemEntity) (Object) this).getItem())) ci.cancel();
	}
}
