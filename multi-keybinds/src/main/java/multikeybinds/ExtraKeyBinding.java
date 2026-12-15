package multikeybinds;

import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

/**
 * Zusatztaste für eine bestehende Aktion. Startet unbelegt und wird ganz normal
 * im Steuerungs-Menü belegt und in options.txt gespeichert.
 */
public class ExtraKeyBinding extends KeyBinding {
    public final KeyBinding original;
    public final int index;

    public ExtraKeyBinding(KeyBinding original, int index) {
        super("key.multikeybinds." + original.getId() + "." + index,
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_UNKNOWN,
                original.getCategory());
        this.original = original;
        this.index = index;
    }
}
