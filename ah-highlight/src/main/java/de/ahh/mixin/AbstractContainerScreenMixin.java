package de.ahh.mixin;

import de.ahh.Buyer;
import de.ahh.Hud;
import de.ahh.Prices;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenMixin {
	@Shadow
	protected int leftPos;

	@Shadow
	protected int topPos;

	@Shadow
	protected Slot hoveredSlot;

	/** Farbiger Hintergrund fuer Angebote unter deinem Preis (je mehr Profit, desto roter). */
	@Inject(method = "extractSlot", at = @At("HEAD"))
	private void ahh$highlight(GuiGraphicsExtractor g, Slot slot, int mouseX, int mouseY, CallbackInfo ci) {
		if (de.ahh.Config.clipMode || slot.container instanceof Inventory) return;
		ItemStack stack = slot.getItem();
		if (stack.isEmpty()) return;
		double profit = Prices.profit(stack);
		if (profit < 0) return;
		int rgb = Prices.rgb(profit);
		g.fill(slot.x, slot.y, slot.x + 16, slot.y + 16, 0x90000000 | rgb);
		int edge = 0xFF000000 | rgb;
		g.fill(slot.x - 1, slot.y - 1, slot.x + 17, slot.y, edge);
		g.fill(slot.x - 1, slot.y + 16, slot.x + 17, slot.y + 17, edge);
		g.fill(slot.x - 1, slot.y, slot.x, slot.y + 16, edge);
		g.fill(slot.x + 16, slot.y, slot.x + 17, slot.y + 16, edge);
	}

	/** Kaufanzeige oben rechts. */
	@Inject(method = "extractRenderState", at = @At("TAIL"))
	private void ahh$hud(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta, CallbackInfo ci) {
		Hud.render(g, Minecraft.getInstance().getWindow().getGuiScaledWidth(), true);
		de.ahh.Fx.render(g, this.leftPos, this.topPos, mouseX, mouseY, ((AbstractContainerScreen<?>) (Object) this).getMenu().containerId);
	}

	/** P ueber einem Angebot: kaufen. P sonst: bestes Angebot (meister Profit) kaufen. */
	@Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
	private void ahh$buy(KeyEvent event, CallbackInfoReturnable<Boolean> cir) {
		if (event.key() == 85 && !(((AbstractContainerScreen<?>) (Object) this).getFocused() instanceof EditBox)) { // U = Clip-Modus
			de.ahh.Config.toggleClip();
			cir.setReturnValue(true);
			return;
		}
		if (event.key() != 80) return; // GLFW_KEY_P
		AbstractContainerScreen<?> self = (AbstractContainerScreen<?>) (Object) this;
		if (self instanceof CreativeModeInventoryScreen) return;
		if (self.getFocused() instanceof EditBox) return;
		if (Buyer.tryStart(Minecraft.getInstance(), self, this.hoveredSlot)) {
			cir.setReturnValue(true);
		}
	}
}
