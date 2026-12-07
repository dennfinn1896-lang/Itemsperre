package de.hugosmp.hugodrop.mixin;

import de.hugosmp.hugodrop.ProtectedItems;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.phys.EntityHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Blockiert alles, was geschuetzte Items aus dem eigenen Inventar bewegt:
 * Aufnehmen, Shift-Klick, Q, Hotbar-Tasten (Swap) und Wegwerfen ausserhalb des Fensters.
 */
@Mixin(MultiPlayerGameMode.class)
public abstract class MultiPlayerGameModeMixin {
	@Inject(method = "handleContainerInput", at = @At("HEAD"), cancellable = true)
	private void hugodrop$blockMoves(int containerId, int slotId, int buttonNum, ContainerInput input,
									 Player player, CallbackInfo ci) {
		AbstractContainerMenu menu = player.containerMenu;
		if (menu == null) return;
		Inventory inv = player.getInventory();

		// Klick ausserhalb des Fensters = Cursor-Item wegwerfen
		if (slotId == -999) {
			if (ProtectedItems.isProtected(menu.getCarried())) ci.cancel();
			return;
		}
		if (slotId < 0 || slotId >= menu.slots.size()) return;

		Slot slot = menu.getSlot(slotId);

		// Q auf einem geschuetzten Item (egal in welchem Container)
		if (input == ContainerInput.THROW && ProtectedItems.isProtected(slot.getItem())) {
			ci.cancel();
			return;
		}

		// Alles andere nur blockieren, wenn das Item im eigenen Inventar liegt
		// (so kannst du geschuetzte Items trotzdem aus Kisten nehmen)
		if (slot.container == inv && ProtectedItems.isProtected(slot.getItem())) {
			ci.cancel();
			return;
		}

		// Hotbar-/Offhand-Tausch: auch das Item im Ziel-Hotbarslot pruefen
		if (input == ContainerInput.SWAP) {
			if ((buttonNum >= 0 && buttonNum < 9) || buttonNum == 40) {
				if (ProtectedItems.isProtected(inv.getItem(buttonNum))) ci.cancel();
			}
		}
	}

	/** Armor Stand: geschuetztes Item in der Hand kann nicht daraufgelegt/getauscht werden. */
	@Inject(method = "interactAt", at = @At("HEAD"), cancellable = true)
	private void hugodrop$blockArmorStandAt(Player player, Entity entity, EntityHitResult hit,
											InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
		if (entity instanceof ArmorStand && ProtectedItems.isProtected(player.getItemInHand(hand))) {
			cir.setReturnValue(InteractionResult.FAIL);
		}
	}

	@Inject(method = "interact", at = @At("HEAD"), cancellable = true)
	private void hugodrop$blockArmorStand(Player player, Entity entity, InteractionHand hand,
										  CallbackInfoReturnable<InteractionResult> cir) {
		if (entity instanceof ArmorStand && ProtectedItems.isProtected(player.getItemInHand(hand))) {
			cir.setReturnValue(InteractionResult.FAIL);
		}
	}
}
