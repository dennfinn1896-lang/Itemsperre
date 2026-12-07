package de.hugosmp.hugodrop.mixin;

import de.hugosmp.hugodrop.ProtectedItems;
import net.minecraft.client.network.ClientPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Blockiert Q / Strg+Q (Droppen des Items in der Hand). */
@Mixin(ClientPlayerEntity.class)
public abstract class ClientPlayerEntityMixin {
    @Inject(method = "dropSelectedItem", at = @At("HEAD"), cancellable = true)
    private void hugodrop$blockDrop(boolean entireStack, CallbackInfoReturnable<Boolean> cir) {
        ClientPlayerEntity self = (ClientPlayerEntity) (Object) this;
        if (ProtectedItems.isProtected(self.getMainHandStack())) {
            cir.setReturnValue(false);
        }
    }
}
