package de.hugosmp.hugodrop.mixin;

import de.hugosmp.hugodrop.ProtectedItems;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.EntityHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Blockiert alles, was geschützte Items aus dem eigenen Inventar bewegt:
 * Aufnehmen, Shift-Klick, Q, Hotbar-Tasten (Swap) und Wegwerfen außerhalb des Fensters.
 */
@Mixin(ClientPlayerInteractionManager.class)
public abstract class ClientPlayerInteractionManagerMixin {
    @Inject(method = "clickSlot", at = @At("HEAD"), cancellable = true)
    private void hugodrop$blockMoves(int syncId, int slotId, int button, SlotActionType actionType,
                                     PlayerEntity player, CallbackInfo ci) {
        ScreenHandler handler = player.currentScreenHandler;
        if (handler == null) return;
        PlayerInventory inv = player.getInventory();

        // Klick außerhalb des Fensters = Cursor-Item wegwerfen
        if (slotId == -999) {
            if (ProtectedItems.isProtected(handler.getCursorStack())) ci.cancel();
            return;
        }
        if (slotId < 0 || slotId >= handler.slots.size()) return;

        Slot slot = handler.getSlot(slotId);

        // Q auf einem geschützten Item (egal in welchem Container)
        if (actionType == SlotActionType.THROW && ProtectedItems.isProtected(slot.getStack())) {
            ci.cancel();
            return;
        }

        // Alles andere nur blockieren, wenn das Item im eigenen Inventar liegt
        // (so kannst du geschützte Items trotzdem aus Kisten nehmen)
        if (slot.inventory == inv && ProtectedItems.isProtected(slot.getStack())) {
            ci.cancel();
            return;
        }

        // Hotbar-/Offhand-Tausch: auch das Item im Ziel-Hotbarslot prüfen
        if (actionType == SlotActionType.SWAP) {
            if ((button >= 0 && button < 9) || button == 40) {
                if (ProtectedItems.isProtected(inv.getStack(button))) ci.cancel();
            }
        }
    }

    /** Armor Stand: geschütztes Item in der Hand kann nicht daraufgelegt/getauscht werden. */
    @Inject(method = "interactEntityAtLocation", at = @At("HEAD"), cancellable = true)
    private void hugodrop$blockArmorStandAt(PlayerEntity player, Entity entity, EntityHitResult hitResult,
                                            Hand hand, CallbackInfoReturnable<ActionResult> cir) {
        if (entity instanceof ArmorStandEntity && ProtectedItems.isProtected(player.getStackInHand(hand))) {
            cir.setReturnValue(ActionResult.FAIL);
        }
    }

    @Inject(method = "interactEntity", at = @At("HEAD"), cancellable = true)
    private void hugodrop$blockArmorStand(PlayerEntity player, Entity entity, Hand hand,
                                          CallbackInfoReturnable<ActionResult> cir) {
        if (entity instanceof ArmorStandEntity && ProtectedItems.isProtected(player.getStackInHand(hand))) {
            cir.setReturnValue(ActionResult.FAIL);
        }
    }
}
