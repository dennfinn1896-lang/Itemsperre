package de.ahh.mixin;

import de.ahh.Prices;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SlotWidget.class)
public abstract class SlotWidgetMixin {
	/** Farbiger Hintergrund fuer Angebote unter deinem Preis (je mehr Profit, desto roter). */
	@Inject(method = "extractWidgetRenderState", at = @At("HEAD"))
	private void ahh$highlight(GuiGraphicsExtractor g, CallbackInfo ci) {
		SlotWidget self = (SlotWidget) (Object) this;
		Slot slot = self.slot();
		if (slot.container instanceof Inventory) return;
		ItemStack stack = slot.getItem();
		if (stack.isEmpty()) return;
		double profit = Prices.profit(stack);
		if (profit < 0) return;
		int rgb = Prices.rgb(profit);
		int x = self.getX(), y = self.getY();
		g.fill(x, y, x + 16, y + 16, 0x90000000 | rgb);
		int edge = 0xFF000000 | rgb;
		g.fill(x - 1, y - 1, x + 17, y, edge);
		g.fill(x - 1, y + 16, x + 17, y + 17, edge);
		g.fill(x - 1, y, x, y + 16, edge);
		g.fill(x + 16, y, x + 17, y + 16, edge);
	}
}
