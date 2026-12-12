package de.ahc.mixin;

import de.ahc.Recorder;
import net.minecraft.client.gui.render.GuiRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiRenderer.class)
public class GuiRendererMixin {
	@Inject(method = "render()V", at = @At("HEAD"))
	private void ahaclips$before(CallbackInfo ci) {
		Recorder.beforeGui((GuiRenderer) (Object) this);
	}
}
