package de.ahh.mixin;

import de.ahh.Buyer;
import de.ahh.Hud;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenMixin implements de.ahh.HoverAccess {
	@Shadow
	protected abstract SlotWidget getHoveredSlot();

	@Override
	public Slot ahh$hovered() {
		SlotWidget w = this.getHoveredSlot();
		return w == null ? null : w.slot();
	}

	/** Kaufanzeige oben rechts. */
	@Inject(method = "extractRenderState", at = @At("TAIL"))
	private void ahh$hud(GuiGraphicsExtractor g, CallbackInfo ci) {
		Hud.render(g, Minecraft.getInstance().getWindow().getGuiScaledWidth(), true);
	}

	/** P ueber einem Angebot: kaufen. P sonst: bestes Angebot (meister Profit) kaufen. */
	@Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
	private void ahh$buy(KeyEvent event, CallbackInfoReturnable<Boolean> cir) {
		if (event.key() != 19) return; // ab 26.4: USB-HID-Code, P = 19
		AbstractContainerScreen<?> self = (AbstractContainerScreen<?>) (Object) this;
		if (self instanceof CreativeModeInventoryScreen) return;
		if (self.getFocused() instanceof EditBox) return;
		if (Buyer.onP(Minecraft.getInstance(), self, this.ahh$hovered())) {
			cir.setReturnValue(true);
		}
	}
}
