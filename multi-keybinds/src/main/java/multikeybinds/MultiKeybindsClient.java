package multikeybinds;

import java.util.HashSet;
import java.util.Set;

import multikeybinds.mixin.KeyBindingAccessor;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public class MultiKeybindsClient implements ClientModInitializer {
    /** Wie viele Zusatztasten pro Aktion angelegt werden (zusätzlich zur normalen Taste). */
    public static final int EXTRA_COUNT = 2;

    /** Aktionen, die im letzten Tick über eine Zusatztaste gehalten wurden. */
    private static final Set<KeyBinding> heldByExtra = new HashSet<>();

    @Override
    public void onInitializeClient() {
        ClientTickEvents.START_CLIENT_TICK.register(MultiKeybindsClient::tick);
    }

    private static void tick(MinecraftClient client) {
        if (client.options == null) return;

        Set<KeyBinding> activeNow = new HashSet<>();

        for (KeyBinding kb : client.options.allKeys) {
            if (!(kb instanceof ExtraKeyBinding extra)) continue;
            KeyBinding orig = extra.original;
            KeyBindingAccessor acc = (KeyBindingAccessor) orig;

            // Kurze Taps (kürzer als ein Tick) übertragen
            int presses = 0;
            while (extra.wasPressed()) presses++;
            if (presses > 0) {
                acc.multikeybinds$setTimesPressed(acc.multikeybinds$getTimesPressed() + presses);
            }

            if (extra.isPressed()) activeNow.add(orig);
        }

        // Gedrückt halten übertragen
        for (KeyBinding orig : activeNow) {
            if (!heldByExtra.contains(orig)) orig.setPressed(true);
        }
        // Losgelassen: nur freigeben, wenn die Originaltaste nicht selbst gehalten wird
        for (KeyBinding orig : heldByExtra) {
            if (!activeNow.contains(orig) && !physicallyDown(client, orig)) orig.setPressed(false);
        }

        heldByExtra.clear();
        heldByExtra.addAll(activeNow);
    }

    private static boolean physicallyDown(MinecraftClient client, KeyBinding orig) {
        InputUtil.Key key = ((KeyBindingAccessor) orig).multikeybinds$getBoundKey();
        if (key.getCode() == GLFW.GLFW_KEY_UNKNOWN) return false;
        long window = client.getWindow().getHandle();
        if (key.getCategory() == InputUtil.Type.KEYSYM) {
            return GLFW.glfwGetKey(window, key.getCode()) == GLFW.GLFW_PRESS;
        }
        if (key.getCategory() == InputUtil.Type.MOUSE) {
            return GLFW.glfwGetMouseButton(window, key.getCode()) == GLFW.GLFW_PRESS;
        }
        return false;
    }
}
