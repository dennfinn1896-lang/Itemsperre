package multikeybinds;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;

/**
 * Zusatztaste für eine bestehende Aktion. Startet unbelegt und wird ganz normal
 * im Steuerungs-Menü belegt und in options.txt gespeichert.
 */
public class ExtraKeyBinding extends KeyMapping {
    public final KeyMapping original;
    public final int index;

    public ExtraKeyBinding(KeyMapping original, int index) {
        super("key.multikeybinds." + original.getName() + "." + index,
                InputConstants.Type.KEYBOARD,
                -1 /* unbelegt */,
                original.getCategory());
        this.original = original;
        this.index = index;
    }
}
