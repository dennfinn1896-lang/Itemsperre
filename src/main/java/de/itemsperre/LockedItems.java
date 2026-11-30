package de.itemsperre;

import com.google.gson.Gson;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.concurrent.ConcurrentSkipListSet;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Speichert die gesperrten Item-IDs in config/itemsperre.json. */
public final class LockedItems {
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("itemsperre.json");
	private static final Gson GSON = new Gson();
	private static final Set<String> IDS = new ConcurrentSkipListSet<>();
	private static final Path PICKUP_FILE = FabricLoader.getInstance().getConfigDir().resolve("itemsperre_aufsammeln.json");
	// Wird auch vom Server-Thread gelesen, deshalb threadsicher
	private static final Set<String> PICKUP_IDS = new ConcurrentSkipListSet<>();

	private LockedItems() {
	}

	public static void load() {
		load(FILE, IDS);
		load(PICKUP_FILE, PICKUP_IDS);
	}

	private static void load(Path file, Set<String> target) {
		if (!Files.exists(file)) return;
		try {
			String[] saved = GSON.fromJson(Files.readString(file), String[].class);
			if (saved != null) target.addAll(Set.of(saved));
		} catch (IOException | RuntimeException e) {
			System.err.println("[Item-Sperre] Konnte Liste nicht laden: " + e);
		}
	}

	private static void save(Path file, Set<String> ids) {
		try {
			Files.writeString(file, GSON.toJson(ids));
		} catch (IOException e) {
			System.err.println("[Item-Sperre] Konnte Liste nicht speichern: " + e);
		}
	}

	private static String id(ItemStack stack) {
		return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
	}

	public static boolean isLocked(ItemStack stack) {
		return !stack.isEmpty() && IDS.contains(id(stack));
	}

	public static void toggle(ItemStack stack) {
		String id = id(stack);
		if (!IDS.remove(id)) IDS.add(id);
		save(FILE, IDS);
	}

	public static boolean isPickupBlocked(ItemStack stack) {
		return !stack.isEmpty() && PICKUP_IDS.contains(id(stack));
	}

	public static void togglePickup(ItemStack stack) {
		String id = id(stack);
		if (!PICKUP_IDS.remove(id)) PICKUP_IDS.add(id);
		save(PICKUP_FILE, PICKUP_IDS);
	}

	/** Gibt true zurueck (und zeigt eine Meldung), wenn der Stapel nicht gedroppt werden darf. */
	public static boolean block(ItemStack stack) {
		if (!isLocked(stack)) return false;
		var player = Minecraft.getInstance().player;
		if (player != null) {
			player.sendOverlayMessage(Component.translatable("itemsperre.blocked", stack.getHoverName()));
		}
		return true;
	}
}
