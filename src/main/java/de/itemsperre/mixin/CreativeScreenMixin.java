package de.itemsperre.mixin;

import de.itemsperre.LockedItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Das Kreativ-Inventar wirft Items auf einem eigenen Weg weg. */
@Mixin(CreativeModeInventoryScreen.class)
public class CreativeScreenMixin {
	@Inject(method = "slotClicked", at = @At("HEAD"), cancellable = true)
	private void itemsperre$slotClicked(Slot slot, int slotId, int button, ContainerInput input, CallbackInfo ci) {
		var player = Minecraft.getInstance().player;
		if (player == null) return;
		if (input == ContainerInput.THROW && slot != null) {
			if (LockedItems.block(slot.getItem())) ci.cancel();
		} else if (slot == null && slotId == -999 && input == ContainerInput.PICKUP) {
			// containerMenu ist hier das Kreativ-Menue und haelt den Stapel am Mauszeiger
			if (LockedItems.block(player.containerMenu.getCarried())) ci.cancel();
		}
	}
}
