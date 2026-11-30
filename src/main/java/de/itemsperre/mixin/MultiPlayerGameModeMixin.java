package de.itemsperre.mixin;

import de.itemsperre.LockedItems;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MultiPlayerGameMode.class)
public class MultiPlayerGameModeMixin {
	/** Wegwerfen mit der Q-Taste (ohne offenes Inventar). */
	@Inject(method = "dropItem", at = @At("HEAD"), cancellable = true)
	private void itemsperre$dropItem(LocalPlayer player, boolean wholeStack, CallbackInfo ci) {
		if (LockedItems.block(player.getInventory().getSelectedItem())) ci.cancel();
	}

	/** Wegwerfen im Inventar: Q auf einem Slot oder Klick neben das Fenster. */
	@Inject(method = "handleContainerInput", at = @At("HEAD"), cancellable = true)
	private void itemsperre$containerInput(int containerId, int slotId, int button, ContainerInput input,
			Player player, CallbackInfo ci) {
		AbstractContainerMenu menu = player.containerMenu;
		if (input == ContainerInput.THROW && slotId >= 0 && slotId < menu.slots.size()) {
			if (LockedItems.block(menu.getSlot(slotId).getItem())) ci.cancel();
		} else if (input == ContainerInput.PICKUP && slotId == -999) {
			if (LockedItems.block(menu.getCarried())) ci.cancel();
		}
	}
}
