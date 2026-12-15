package multikeybinds;

import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;

import multikeybinds.mixin.KeyMappingAccessor;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

public class MultiKeybindsClient implements ClientModInitializer {
    /** Wie viele Zusatztasten pro Aktion angelegt werden (zusätzlich zur normalen Taste). */
    public static final int EXTRA_COUNT = 2;

    /** Aktionen, die wir selbst auf "gedrückt" gesetzt haben. */
    private static final Set<KeyMapping> pressedByUs = new HashSet<>();

    @Override
    public void onInitializeClient() {
        ClientTickEvents.START_CLIENT_TICK.register(MultiKeybindsClient::tick);
    }

    private static void tick(Minecraft client) {
        if (client.options == null) return;

        Set<KeyMapping> downNow = new HashSet<>();

        for (KeyMapping km : client.options.keyMappings) {
            if (!(km instanceof ExtraKeyBinding extra)) continue;
            KeyMapping orig = extra.original;
            KeyMappingAccessor acc = (KeyMappingAccessor) orig;

            // Kurze Taps (kürzer als ein Tick) übertragen
            int presses = 0;
            while (extra.consumeClick()) presses++;
            if (presses > 0) {
                acc.multikeybinds$setClickCount(acc.multikeybinds$getClickCount() + presses);
            }

            if (extra.isDown()) downNow.add(orig);
        }

        // Gedrückt halten übertragen
        for (KeyMapping orig : downNow) {
            if (!orig.isDown()) {
                orig.setDown(true);
                pressedByUs.add(orig);
            }
        }

        // Zusatztaste losgelassen: Aktion wieder freigeben
        Iterator<KeyMapping> it = pressedByUs.iterator();
        while (it.hasNext()) {
            KeyMapping orig = it.next();
            if (!downNow.contains(orig)) {
                orig.setDown(false);
                it.remove();
            }
        }
    }
}
