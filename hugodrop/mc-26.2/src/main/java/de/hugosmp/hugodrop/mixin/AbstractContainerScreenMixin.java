package de.hugosmp.hugodrop.mixin;

import de.hugosmp.hugodrop.LockOverlay;
import de.hugosmp.hugodrop.ProtectedItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Zeichnet ein kleines rotes Schloss in jeden Slot deines Inventars mit geschuetztem Item. */
@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenMixin {
	@Inject(method = "extractSlot", at = @At("TAIL"))
	private void hugodrop$lock(GuiGraphicsExtractor g, Slot slot, int mouseX, int mouseY, CallbackInfo ci) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || slot.container != mc.player.getInventory()) return;
		if (!ProtectedItems.isProtected(slot.getItem())) return;
		LockOverlay.draw(g, slot.x + 11, slot.y);
	}
}
