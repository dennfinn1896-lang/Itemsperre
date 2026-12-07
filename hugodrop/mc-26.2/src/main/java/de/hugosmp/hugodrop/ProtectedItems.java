package de.hugosmp.hugodrop;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.world.item.ItemStack;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;

/** Verwaltet die aktiven Schutzgruppen und speichert sie in config/hugodrop.json. */
public final class ProtectedItems {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("hugodrop.json");
    private static final Set<ProtectGroup> ACTIVE = EnumSet.noneOf(ProtectGroup.class);

    private ProtectedItems() {}

    public static boolean isActive(ProtectGroup g) {
        return ACTIVE.contains(g);
    }

    public static void toggle(ProtectGroup g) {
        if (!ACTIVE.remove(g)) ACTIVE.add(g);
        save();
    }

    public static boolean isProtected(ItemStack stack) {
        if (stack == null || stack.isEmpty() || ACTIVE.isEmpty()) return false;
        for (ProtectGroup g : ACTIVE) {
            if (g.matches(stack)) return true;
        }
        return false;
    }

    public static void load() {
        try {
            if (!Files.exists(FILE)) return;
            Set<String> names = GSON.fromJson(Files.readString(FILE), new TypeToken<Set<String>>() {}.getType());
            ACTIVE.clear();
            if (names == null) return;
            for (String n : names) {
                try {
                    ACTIVE.add(ProtectGroup.valueOf(n));
                } catch (IllegalArgumentException ignored) {
                    // unbekannter/alter Eintrag
                }
            }
        } catch (Exception e) {
            System.err.println("[hugodrop] Konnte Config nicht laden: " + e);
        }
    }

    public static void save() {
        try {
            Set<String> names = new HashSet<>();
            for (ProtectGroup g : ACTIVE) names.add(g.name());
            Files.writeString(FILE, GSON.toJson(names));
        } catch (IOException e) {
            System.err.println("[hugodrop] Konnte Config nicht speichern: " + e);
        }
    }
}
