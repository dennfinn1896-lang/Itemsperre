package de.ahh.mixin;

import de.ahh.Recorder;
import net.minecraft.client.gui.render.GuiRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiRenderer.class)
public class GuiRendererMixin {
	@Inject(method = "render()V", at = @At("TAIL"))
	private void ahh$after(CallbackInfo ci) {
		Recorder.afterGui((GuiRenderer) (Object) this);
	}
}
