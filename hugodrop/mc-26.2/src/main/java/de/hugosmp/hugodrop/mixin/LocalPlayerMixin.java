package de.hugosmp.hugodrop.mixin;

import de.hugosmp.hugodrop.ProtectedItems;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Blockiert Q / Strg+Q (Droppen des Items in der Hand). */
@Mixin(LocalPlayer.class)
public abstract class LocalPlayerMixin {
	@Inject(method = "drop", at = @At("HEAD"), cancellable = true)
	private void hugodrop$blockDrop(boolean all, CallbackInfoReturnable<Boolean> cir) {
		LocalPlayer self = (LocalPlayer) (Object) this;
		if (ProtectedItems.isProtected(self.getMainHandItem())) {
			cir.setReturnValue(false);
		}
	}
}
