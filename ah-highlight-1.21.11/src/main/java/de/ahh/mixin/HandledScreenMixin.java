package de.ahh.mixin;

import de.ahh.Buyer;
import de.ahh.Hud;
import de.ahh.Prices;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.CreativeInventoryScreen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.input.KeyInput;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(HandledScreen.class)
public abstract class HandledScreenMixin {
	@Shadow
	protected int x;

	@Shadow
	protected int y;

	@Shadow
	protected Slot focusedSlot;

	/** Farbiger Hintergrund fuer Angebote unter deinem Preis (je mehr Profit, desto roter). */
	@Inject(method = "drawSlot", at = @At("HEAD"))
	private void ahh$highlight(DrawContext g, Slot slot, int mouseX, int mouseY, CallbackInfo ci) {
		if (de.ahh.Config.clipMode || slot.inventory instanceof PlayerInventory) return;
		ItemStack stack = slot.getStack();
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
	@Inject(method = "render", at = @At("TAIL"))
	private void ahh$hud(DrawContext g, int mouseX, int mouseY, float delta, CallbackInfo ci) {
		Hud.render(g, MinecraftClient.getInstance().getWindow().getScaledWidth(), true);
		de.ahh.Fx.render(g, this.x, this.y, mouseX, mouseY, ((HandledScreen<?>) (Object) this).getScreenHandler().syncId);
	}

	/** P ueber einem Angebot: kaufen. P sonst: bestes Angebot (meister Profit) kaufen. */
	@Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
	private void ahh$buy(KeyInput event, CallbackInfoReturnable<Boolean> cir) {
		if (event.key() == 85 && !(((HandledScreen<?>) (Object) this).getFocused() instanceof TextFieldWidget)) { // U = Clip-Modus
			de.ahh.Config.toggleClip();
			cir.setReturnValue(true);
			return;
		}
		if (event.key() != 80) return; // GLFW_KEY_P
		HandledScreen<?> self = (HandledScreen<?>) (Object) this;
		if (self instanceof CreativeInventoryScreen) return;
		if (self.getFocused() instanceof TextFieldWidget) return;
		if (Buyer.tryStart(MinecraftClient.getInstance(), self, this.focusedSlot)) {
			cir.setReturnValue(true);
		}
	}
}
