package multikeybinds.mixin;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import multikeybinds.ExtraKeyBinding;
import multikeybinds.MultiKeybindsClient;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.KeyBinding;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameOptions.class)
public abstract class GameOptionsMixin {
    @Shadow @Final @Mutable public KeyBinding[] allKeys;

    /**
     * Hängt für jede vorhandene Taste Zusatztasten an allKeys an, bevor options.txt geladen wird.
     * Dadurch erscheinen sie automatisch im Steuerungs-Menü und werden gespeichert.
     */
    @Inject(method = "<init>", at = @At("TAIL"))
    private void multikeybinds$addExtras(MinecraftClient client, File optionsFile, CallbackInfo ci) {
        List<KeyBinding> all = new ArrayList<>(Arrays.asList(this.allKeys));
        for (KeyBinding orig : this.allKeys) {
            if (orig instanceof ExtraKeyBinding) continue;
            for (int i = 1; i <= MultiKeybindsClient.EXTRA_COUNT; i++) {
                all.add(new ExtraKeyBinding(orig, i));
            }
        }
        this.allKeys = all.toArray(new KeyBinding[0]);
    }
}
