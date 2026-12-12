package de.ahc.mixin;

import de.ahc.Recorder;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
public class GuiMixin {
	@Inject(method = "extractRenderState(Lnet/minecraft/client/DeltaTracker;ZZ)V", at = @At("HEAD"))
	private void ahaclips$remember(DeltaTracker tracker, boolean a, boolean b, CallbackInfo ci) {
		Recorder.remember((Gui) (Object) this, tracker, a, b);
	}
}
