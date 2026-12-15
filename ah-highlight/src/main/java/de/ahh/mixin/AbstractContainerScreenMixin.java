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
		if (slot.container instanceof Inventory) return;
		ItemStack stack = slot.getItem();
		if (stack.isEmpty()) return;
		double profit = Prices.profit(stack);
		if (profit < 0) return;
		int rgb = Prices.rgb(profit);
		if (de.ahh.Overlay.deferred()) {
			// Waehrend der Aufnahme: erst nach dem Clip-Bild zeichnen, daher durchsichtiger (Item bleibt sichtbar)
			final int x = this.leftPos + slot.x, y = this.topPos + slot.y;
			de.ahh.Overlay.add(g, gg -> drawBox(gg, x, y, rgb, 0x60));
			return;
		}
		drawBox(g, slot.x, slot.y, rgb, 0x90);
	}

	private static void drawBox(GuiGraphicsExtractor g, int x, int y, int rgb, int alpha) {
		g.fill(x, y, x + 16, y + 16, (alpha << 24) | rgb);
		int edge = 0xFF000000 | rgb;
		g.fill(x - 1, y - 1, x + 17, y, edge);
		g.fill(x - 1, y + 16, x + 17, y + 17, edge);
		g.fill(x - 1, y, x, y + 16, edge);
		g.fill(x + 16, y, x + 17, y + 16, edge);
	}

	/** Kaufanzeige oben rechts. */
	@Inject(method = "extractRenderState", at = @At("TAIL"))
	private void ahh$hud(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta, CallbackInfo ci) {
		final int sw = Minecraft.getInstance().getWindow().getGuiScaledWidth();
		final int lp = this.leftPos, tp = this.topPos;
		final int menuId = ((AbstractContainerScreen<?>) (Object) this).getMenu().containerId;
		if (de.ahh.Overlay.deferred()) {
			de.ahh.Overlay.add(g, gg -> {
				Hud.render(gg, sw, true);
				de.ahh.Fx.render(gg, lp, tp, mouseX, mouseY, menuId);
			});
		} else {
			Hud.render(g, sw, true);
			de.ahh.Fx.render(g, lp, tp, mouseX, mouseY, menuId);
		}
	}

	/** P ueber einem Angebot: kaufen. P sonst: bestes Angebot (meister Profit) kaufen. */
	@Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
	private void ahh$buy(KeyEvent event, CallbackInfoReturnable<Boolean> cir) {
		if (event.key() != 80) return; // GLFW_KEY_P
		AbstractContainerScreen<?> self = (AbstractContainerScreen<?>) (Object) this;
		if (self instanceof CreativeModeInventoryScreen) return;
		if (self.getFocused() instanceof EditBox) return;
		if (Buyer.tryStart(Minecraft.getInstance(), self, this.hoveredSlot)) {
			cir.setReturnValue(true);
		}
	}
}
