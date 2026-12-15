package multikeybinds.mixin;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import multikeybinds.ExtraKeyBinding;
import multikeybinds.MultiKeybindsClient;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Options;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Options.class)
public abstract class OptionsMixin {
    @Shadow @Final @Mutable public KeyMapping[] keyMappings;

    /**
     * Hängt für jede vorhandene Taste Zusatztasten an, bevor options.txt gelesen wird.
     * So erscheinen sie im Steuerungs-Menü und ihre Belegung wird geladen und gespeichert.
     */
    @Inject(method = "load", at = @At("HEAD"))
    private void multikeybinds$addExtras(CallbackInfo ci) {
        for (KeyMapping km : this.keyMappings) {
            if (km instanceof ExtraKeyBinding) return; // schon angelegt
        }
        List<KeyMapping> all = new ArrayList<>(Arrays.asList(this.keyMappings));
        for (KeyMapping orig : this.keyMappings) {
            for (int i = 1; i <= MultiKeybindsClient.EXTRA_COUNT; i++) {
                all.add(new ExtraKeyBinding(orig, i));
            }
        }
        this.keyMappings = all.toArray(new KeyMapping[0]);
    }
}
