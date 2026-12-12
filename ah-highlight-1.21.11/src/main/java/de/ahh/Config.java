package de.ahh;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.loader.api.FabricLoader;

import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Speichert alles in config/ahhighlight*.json (gleiche Dateien wie die alte Version). */
public final class Config {
	/** Item-ID -> Hoechstpreis pro Stueck. */
	public static Map<String, Double> limits = new LinkedHashMap<>();
	/** Item-ID oder Spezial-Schluessel -> (Verzauberungs-ID -> Mindeststufe). */
	public static Map<String, Map<String, Integer>> requiredEnchantments = new LinkedHashMap<>();
	public static Map<String, SpecialItemRule> specialItems = new LinkedHashMap<>();
	/** Item-ID oder Spezial-Schluessel -> weitere Preisstufen (je mit eigenen Verzauberungen). */
	public static Map<String, List<Tier>> tiers = new LinkedHashMap<>();
	public static List<PurchaseRecord> recentPurchases = new ArrayList<>();
	public static boolean enabled = true;
	/** Auto-Kaufen: P startet/stoppt in der Auktion das automatische Aktualisieren und Kaufen. */
	public static boolean autoBuy = false;
	/** Ticks zwischen zwei Aktualisierungen (20 Ticks = 1 Sekunde). */
	public static int autoDelay = 4;
	/** Nach so vielen automatischen Kaeufen stoppt der Auto-Modus. */
	public static int autoMax = 10;
	/** Auto-Kauf ignoriert Angebote, bei denen der Gewinn (dein Preis minus Angebotspreis) kleiner ist. 0 = aus. */
	public static int autoMinProfit = 0;
	/** Clip-Modus: Markierungen und Kaufanzeige ausblenden (fuer Videos). Kaufen funktioniert weiter. */
	public static boolean clipMode = false;

	public static void toggleClip() {
		clipMode = !clipMode;
		saveSettings();
		if (!clipMode) Hud.setStatus("Clip-Modus aus.");
	}
	/** Angebote, in deren Beschreibung einer dieser Namen steht (Verkaeufer), werden nie markiert oder gekauft. */
	public static List<String> blockedSellers = new ArrayList<>(List.of("yayk"));
	/** Angebote mit genau diesem Gesamtpreis werden nie markiert oder gekauft. */
	public static List<Double> blockedPrices = new ArrayList<>(List.of(1.0, 2.0));

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path DIR = FabricLoader.getInstance().getConfigDir();
	private static final String F_LIMITS = "ahhighlight.json";
	private static final String F_SETTINGS = "ahhighlight-settings.json";
	private static final String F_ENCH = "ahhighlight-enchantments.json";
	private static final String F_SPECIAL = "ahhighlight-special-items.json";
	private static final String F_TIERS = "ahhighlight-tiers.json";
	private static final String F_PURCHASES = "ahhighlight-purchases.json";

	private static final class Settings {
		boolean enabled = true;
		boolean autoBuy = false;
		int autoDelay = 4;
		int autoMax = 10;
		int autoMinProfit = 0;
		boolean clipMode = false;
		List<String> blockedSellers = new ArrayList<>(List.of("yayk"));
		List<Double> blockedPrices = new ArrayList<>(List.of(1.0, 2.0));
	}

	private Config() {}

	@SuppressWarnings("unchecked")
	private static <T> T read(String file, Type type, T fallback) {
		try {
			Path p = DIR.resolve(file);
			if (Files.exists(p)) {
				T v = (T) GSON.fromJson(Files.readString(p), type);
				if (v != null) return v;
			}
		} catch (Exception e) {
			System.err.println("[Aha Highlights] Konnte " + file + " nicht lesen: " + e);
		}
		return fallback;
	}

	private static void write(String file, Object data) {
		try {
			Files.createDirectories(DIR);
			Files.writeString(DIR.resolve(file), GSON.toJson(data));
		} catch (Exception e) {
			System.err.println("[Aha Highlights] Konnte " + file + " nicht speichern: " + e);
		}
	}

	public static void load() {
		limits = read(F_LIMITS, new TypeToken<LinkedHashMap<String, Double>>() {}.getType(), new LinkedHashMap<>());
		requiredEnchantments = read(F_ENCH,
				new TypeToken<LinkedHashMap<String, LinkedHashMap<String, Integer>>>() {}.getType(), new LinkedHashMap<>());
		specialItems = read(F_SPECIAL,
				new TypeToken<LinkedHashMap<String, SpecialItemRule>>() {}.getType(), new LinkedHashMap<>());
		tiers = read(F_TIERS, new TypeToken<LinkedHashMap<String, ArrayList<Tier>>>() {}.getType(), new LinkedHashMap<>());
		recentPurchases = read(F_PURCHASES,
				new TypeToken<ArrayList<PurchaseRecord>>() {}.getType(), new ArrayList<>());
		Settings st = read(F_SETTINGS, Settings.class, new Settings());
		enabled = st.enabled;
		autoBuy = st.autoBuy;
		autoDelay = Math.max(2, st.autoDelay);
		autoMax = Math.max(1, st.autoMax);
		autoMinProfit = Math.max(0, st.autoMinProfit);
		clipMode = st.clipMode;
		blockedSellers = st.blockedSellers != null ? st.blockedSellers : new ArrayList<>();
		blockedPrices = st.blockedPrices != null ? st.blockedPrices : new ArrayList<>();
		loadPresets();
	}

	/** Fest eingebaute Spezialitems aus der JAR (src/main/resources/ahhighlight-presets.json). */
	private static void loadPresets() {
		try (java.io.InputStream in = Config.class.getResourceAsStream("/ahhighlight-presets.json")) {
			if (in == null) return;
			SpecialItemRule[] presets = GSON.fromJson(new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8),
					SpecialItemRule[].class);
			if (presets == null) return;
			for (SpecialItemRule p : presets) {
				if (p == null || p.itemId == null || p.name == null) continue;
				p.builtin = true;
				p.anyModel = p.modelData == null || p.modelData.isBlank() || p.anyModel;
				// Eigene Regel mit gleichem Namen (z. B. aus der Hand hinzugefuegt): Beschreibung der Vorgabe uebernehmen,
				// damit umbenannte Faelschungen nicht mehr durchrutschen. Preis und Item bleiben deine.
				boolean own = false;
				for (SpecialItemRule r : specialItems.values()) {
					if (r != p && SpecialItems.loose(r.name).equals(SpecialItems.loose(p.name))) {
						own = true;
						if (r.lore == null || r.lore.isEmpty()) r.lore = p.lore;
					}
				}
				SpecialItemRule saved = specialItems.get(p.key());
				if (own && saved == null) continue;
				if (saved != null) {
					saved.builtin = true;
					saved.anyModel = p.anyModel;
					saved.lore = p.lore;
				} else {
					p.limit = 0;
					specialItems.put(p.key(), p);
				}
			}
		} catch (Exception e) {
			System.err.println("[Aha Highlights] Presets nicht lesbar: " + e);
		}
	}

	public static void saveLimits() { write(F_LIMITS, limits); }
	public static void saveEnchantments() { write(F_ENCH, requiredEnchantments); }
	public static void saveSpecialItems() { write(F_SPECIAL, specialItems); }
	public static void saveTiers() { write(F_TIERS, tiers); }
	public static void savePurchases() { write(F_PURCHASES, recentPurchases); }

	public static void saveSettings() {
		Settings s = new Settings();
		s.enabled = enabled;
		s.autoBuy = autoBuy;
		s.autoDelay = autoDelay;
		s.autoMax = autoMax;
		s.autoMinProfit = autoMinProfit;
		s.clipMode = clipMode;
		s.blockedSellers = blockedSellers;
		s.blockedPrices = blockedPrices;
		write(F_SETTINGS, s);
	}
}
