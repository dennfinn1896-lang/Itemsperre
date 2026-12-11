package de.ahh;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.registry.Registries;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.screen.slot.Slot;
import net.minecraft.item.ItemStack;

import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Kauft Angebote: P ueber einem Angebot kauft genau dieses, P sonst das mit dem meisten Profit.
 * Mit "Auto-Kaufen" (Menue, Taste O) startet/stoppt P in der Auktion eine Schleife:
 * Liste aktualisieren, bestes Angebot unter deinem Preis kaufen, bestaetigen, wiederholen.
 */
public final class Buyer {
	private enum State { IDLE, WAIT_SCREEN, WAIT_BUTTON, WAIT_ITEM }

	private static State state = State.IDLE;
	private static int ticks;
	private static int listingId;
	private static String listingTitle = "";
	private static ItemStack offer = ItemStack.EMPTY;
	private static double offerTotal;
	private static int invBefore;
	private static boolean offerAuto;
	private static ItemStack lateOffer = ItemStack.EMPTY;
	private static int lateBase;
	private static double lateTotal;
	private static int lateTicks;
	private static boolean lateAuto;

	private static boolean autoRunning;
	private static int autoBought;
	private static int sinceRefresh;
	private static int autoWait;
	private static boolean needRefresh;
	private static int lastSlotId = -1;
	private static int stateAtRefresh;
	private static boolean waitingRefresh;
	private static int refreshWait;
	private static int offerSlotId;
	private static int noRefresh;
	private static int reopenTries;
	private static int reopenCooldown;
	private static String lastCommand;
	private static String autoCommand;

	private static final Pattern NEGATIVE = Pattern.compile(
			".*\\b(nein|no|cancel|abbrechen|abbruch|decline|zurück|zuruck|back|close|schließen)\\b.*");
	private static final Pattern POSITIVE = Pattern.compile(
			".*(bestätig|bestatig|confirm|kaufen|buy|accept|annehmen|\\bja\\b|\\byes\\b|zustimmen|purchase).*");
	private static final Pattern REFRESH = Pattern.compile(
			".*(aktualisier|refresh|reload|neu laden|neuladen|update).*");

	private Buyer() {}

	public static boolean autoActive() {
		return autoRunning;
	}

	public static int autoBought() {
		return autoBought;
	}

	// ---------------------------------------------------------------- Taste P

	/** Gibt true zurueck, wenn die Taste verbraucht wurde. */
	public static boolean tryStart(MinecraftClient mc, HandledScreen<?> screen, Slot hovered) {
		if (mc.player == null || mc.interactionManager == null) return false;
		ScreenHandler menu = screen.getScreenHandler();

		// Auto-Modus: P schaltet die Schleife um (nur in einer Liste mit Preisen)
		if (Config.autoBuy && hasOffers(menu)) {
			if (autoRunning) {
				stopAuto("Auto-Kauf gestoppt.");
			} else if (!Config.enabled) {
				Hud.setStatus("Mod ist ausgeschaltet (im Menü auf AN stellen).");
			} else {
				autoRunning = true;
				autoBought = 0;
				sinceRefresh = Config.autoDelay;
				autoWait = 0;
				needRefresh = false;
				waitingRefresh = false;
				noRefresh = 0;
				reopenTries = 0;
				reopenCooldown = 0;
				autoCommand = lastCommand;
				Hud.setStatus("Auto-Kauf gestartet. P = Stop." + (autoCommand != null ? " (Neuöffnen: /" + autoCommand + ")" : ""));
			}
			return true;
		}

		Slot slot = hovered;
		boolean hoveredOffer = hovered != null && !(hovered.inventory instanceof PlayerInventory)
				&& !hovered.getStack().isEmpty() && Prices.totalPrice(hovered.getStack()) >= 0;
		boolean pickBest = !hoveredOffer;

		if (pickBest) {
			if (!hasOffers(menu)) return false; // keine Auktionsliste -> P normal weiterverarbeiten
			if (!Config.enabled) {
				Hud.setStatus("Mod ist ausgeschaltet (im Menü auf AN stellen).");
				return true;
			}
			slot = bestOffer(menu);
			if (slot == null) {
				Hud.setStatus("Kein Angebot unter deinem Preis auf dieser Seite.");
				return true;
			}
		}
		begin(mc, screen, slot, pickBest, false);
		return true;
	}

	// ---------------------------------------------------------------- Kauf starten

	/** Startet einen Kauf. Gibt false zurueck, wenn er nicht gestartet wurde (Meldung steht oben rechts). */
	private static boolean begin(MinecraftClient mc, HandledScreen<?> screen, Slot slot, boolean best, boolean auto) {
		ItemStack stack = slot.getStack();
		double total = Prices.totalPrice(stack);

		if (!Config.enabled) {
			Hud.setStatus("Mod ist ausgeschaltet (im Menü auf AN stellen).");
			return false;
		}
		if (state != State.IDLE) {
			Hud.setStatus("Ein Kauf läuft noch ...");
			return false;
		}
		if (total < 0 || !Prices.isUnderLimit(stack)) {
			Hud.setStatus("Nicht kaufen: Angebot liegt nicht unter deinem Preis.");
			return false;
		}
		if (!hasRoom(mc, stack)) {
			Hud.setStatus("Inventar voll, Kauf abgebrochen.");
			if (auto) stopAuto("Auto-Kauf beendet: Inventar voll.");
			return false;
		}
		int pct = (int) Math.round(Prices.profit(stack) * 100);

		offer = stack.copy();
		offerTotal = total;
		offerAuto = auto;
		invBefore = countInPlayerInventory(mc, offer);
		listingId = screen.getScreenHandler().syncId;
		listingTitle = screen.getTitle().getString();
		offerSlotId = slot.id;
		click(mc, screen.getScreenHandler(), slot);
		state = State.WAIT_SCREEN;
		ticks = 0;
		Hud.setStatus((best ? "Bestes Angebot: " : "Kaufe ") + offer.getName().getString() + " für $"
				+ Hud.money(total) + " (" + pct + " % unter deinem Preis) ...");
		return true;
	}

	// ---------------------------------------------------------------- Tick

	public static void tick(MinecraftClient mc) {
		if (state == State.IDLE) {
			checkLate(mc);
			if (autoRunning) autoStep(mc);
			return;
		}
		ClientPlayerEntity player = mc.player;
		if (player == null || mc.interactionManager == null || !Config.enabled) {
			reset();
			if (autoRunning) stopAuto(null);
			return;
		}
		ticks++;

		// Egal in welchem Schritt: ist das Item angekommen, ist der Kauf fertig.
		if (countInPlayerInventory(mc, offer) >= invBefore + offer.getCount()) {
			Hud.record(offer, offerTotal);
			Hud.setStatus("Gekauft: " + offer.getName().getString() + " für $" + Hud.money(offerTotal));
			boolean wasAuto = offerAuto;
			reset();
			if (wasAuto && autoRunning) {
				autoBought++;
				sinceRefresh = 0;
				needRefresh = true;
				if (autoBought >= Config.autoMax) stopAuto("Auto-Kauf beendet: " + autoBought + " Käufe (Limit).");
			}
			return;
		}

		ScreenHandler menu = player.currentScreenHandler;
		if (menu != null && !menu.getCursorStack().isEmpty() && lastSlotId >= 0 && lastSlotId < menu.slots.size()) {
			// Es wurde ein Item statt eines Knopfs aufgenommen: zurueckLegen und stoppen
			click(mc, menu, menu.slots.get(lastSlotId));
			lastSlotId = -1;
			fail("Falschen Slot erwischt (Item aufgenommen), zurückgelegt. Slots: " + describe(menu), true);
			return;
		}
		switch (state) {
			case WAIT_SCREEN -> {
				boolean newMenu = menu != null && menu.syncId != listingId && menu.syncId != 0;
				boolean titleChanged = mc.currentScreen instanceof HandledScreen<?> s
						&& !s.getTitle().getString().equals(listingTitle);
				if (newMenu || titleChanged) {
					state = State.WAIT_BUTTON;
					ticks = 0;
				} else if (ticks >= 2 && offerGone(menu)) {
					fail("Angebot nicht mehr da, mache weiter.", false);
				} else if (ticks > 15) {
					fail("Keine Bestätigung erschienen. Angebot evtl. schon weg.", false);
				}
			}
			case WAIT_BUTTON -> {
				if (ticks < 2 || menu == null) return;
				if (!(mc.currentScreen instanceof HandledScreen<?>)) {
					fail("Menü wurde geschlossen, mache weiter.", false);
					return;
				}
				if (backOnList(mc)) {
					fail("Angebot war schon weg, mache weiter.", false);
					return;
				}
				Slot confirm = findConfirm(menu);
				if (confirm == null) {
					if (ticks > 30) fail("Bestätigungsknopf nicht erkannt. Slots: " + describe(menu), true);
					return;
				}
				click(mc, menu, confirm);
				state = State.WAIT_ITEM;
				ticks = 0;
				Hud.setStatus("Bestätigt, warte auf Item ...");
			}
			case WAIT_ITEM -> {
				if (ticks >= 3 && backOnList(mc)) {
					fail("Angebot wurde von jemand anderem gekauft, mache weiter.", false);
				} else if (ticks > 60) {
					fail("Das Item kam nicht an (evtl. von jemand anderem gekauft), mache weiter.", false);
				}
			}
			default -> { }
		}
	}

	// ---------------------------------------------------------------- Auto-Schleife

	private static void autoStep(MinecraftClient mc) {
		if (mc.player == null) {
			stopAuto(null);
			return;
		}
		if (!(mc.currentScreen instanceof HandledScreen<?> screen)) {
			if (mc.currentScreen != null) return; // z. B. Chat offen: warten
			reopenAuction(mc);
			return;
		}
		ScreenHandler menu = screen.getScreenHandler();
		Slot refresh = findRefresh(menu);
		boolean offers = hasOffers(menu);
		if (!offers && refresh == null) { // Liste laedt noch
			if (++autoWait > 100) stopAuto("Auto-Kauf beendet: keine Angebote und kein Aktualisieren-Knopf gefunden. Slots: " + describe(menu));
			return;
		}
		autoWait = 0;
		reopenTries = 0;
		reopenCooldown = 0;

		if (waitingRefresh) { // Antwort des Servers abwarten, statt blind weiter zu klicken
			refreshWait++;
			sinceRefresh++;
			if (menu.getRevision() != stateAtRefresh || refreshWait >= Math.max(8, Config.autoDelay)) waitingRefresh = false;
			else return;
		}

		if (needRefresh && refresh != null) { // nach einem verlorenen Angebot erst neu laden
			needRefresh = false;
			click(mc, menu, refresh);
			markRefresh(menu);
			sinceRefresh = 0;
			return;
		}
		needRefresh = false;

		Slot best = offers ? bestOffer(menu) : null;
		if (best != null) {
			begin(mc, screen, best, true, true);
			return;
		}

		sinceRefresh++;
		if (sinceRefresh >= Math.max(2, Config.autoDelay)) {
			if (refresh == null) {
				if (++noRefresh > 60) stopAuto("Aktualisieren-Knopf nicht erkannt. Slots: " + describe(menu));
				return;
			}
			noRefresh = 0;
			click(mc, menu, refresh);
			markRefresh(menu);
			sinceRefresh = 0;
		}
	}

	/** Menue wurde geschlossen (z. B. weil ein anderer das Angebot gekauft hat): Auktion neu oeffnen. */
	private static void reopenAuction(MinecraftClient mc) {
		if (autoCommand == null || reopenTries >= 5) {
			stopAuto("Auto-Kauf beendet: Menü geschlossen" + (autoCommand == null ? "." : " (Neuöffnen mit /" + autoCommand + " klappt nicht)."));
			return;
		}
		if (reopenCooldown > 0) {
			reopenCooldown--;
			return;
		}
		String cmd = autoCommand;
		reopenTries++;
		reopenCooldown = 30;
		Hud.setStatus("Menü zu, öffne neu mit /" + cmd + " (" + reopenTries + "/5) ...");
		mc.player.networkHandler.sendChatCommand(cmd);
	}

	/** Merkt sich den zuletzt getippten Befehl (z. B. /ah), um die Auktion nach einem Schliessen neu zu oeffnen. */
	public static void rememberCommand(String command) {
		lastCommand = command;
	}

	private static void markRefresh(ScreenHandler menu) {
		stateAtRefresh = menu.getRevision();
		waitingRefresh = true;
		refreshWait = 0;
	}

	private static boolean offerGone(ScreenHandler menu) {
		if (menu == null || menu.syncId != listingId || offerSlotId >= menu.slots.size()) return false;
		return !same(menu.slots.get(offerSlotId).getStack(), offer);
	}

	private static void stopAuto(String msg) {
		autoRunning = false;
		if (msg != null) Hud.setStatus(msg);
	}

	private static boolean backOnList(MinecraftClient mc) {
		return mc.currentScreen instanceof HandledScreen<?> s && s.getTitle().getString().equals(listingTitle)
				&& s.getScreenHandler().syncId == listingId;
	}

	/** Item kam nach dem Timeout doch noch an: trotzdem als Kauf verbuchen. */
	private static void checkLate(MinecraftClient mc) {
		if (lateTicks <= 0) return;
		lateTicks--;
		if (lateOffer.isEmpty()) return;
		if (countInPlayerInventory(mc, lateOffer) >= lateBase + lateOffer.getCount()) {
			Hud.record(lateOffer, lateTotal);
			Hud.setStatus("Gekauft: " + lateOffer.getName().getString() + " für $" + Hud.money(lateTotal));
			lateTicks = 0;
			lateOffer = ItemStack.EMPTY;
			if (lateAuto && autoRunning) {
				autoBought++;
				if (autoBought >= Config.autoMax) stopAuto("Auto-Kauf beendet: " + autoBought + " Käufe (Limit).");
			}
		}
	}

	private static void fail(String msg, boolean fatal) {
		if (state == State.WAIT_ITEM && !offer.isEmpty()) { // Bestaetigt, Item evtl. nur verspaetet
			lateOffer = offer;
			lateBase = invBefore;
			lateTotal = offerTotal;
			lateAuto = offerAuto;
			lateTicks = 200;
		}
		Hud.setStatus(msg);
		reset();
		if (autoRunning && !fatal) needRefresh = true;
		if (fatal && autoRunning) stopAuto(msg);
	}

	private static void reset() {
		state = State.IDLE;
		ticks = 0;
		offer = ItemStack.EMPTY;
		offerAuto = false;
	}

	// ---------------------------------------------------------------- Helfer

	private static void click(MinecraftClient mc, ScreenHandler menu, Slot slot) {
		lastSlotId = slot.id;
		mc.interactionManager.clickSlot(menu.syncId, slot.id, 0, SlotActionType.PICKUP, mc.player);
	}

	private static boolean hasOffers(ScreenHandler menu) {
		for (Slot s : menu.slots) {
			if (s.inventory instanceof PlayerInventory) continue;
			ItemStack st = s.getStack();
			if (!st.isEmpty() && Prices.totalPrice(st) >= 0) return true;
		}
		return false;
	}

	/** Angebot mit dem meisten Profit (bei Gleichstand das weiter oben) oder null. */
	private static Slot bestOffer(ScreenHandler menu) {
		Slot best = null;
		double bestProfit = -1;
		for (Slot s : menu.slots) {
			if (s.inventory instanceof PlayerInventory) continue;
			ItemStack st = s.getStack();
			if (st.isEmpty() || Prices.totalPrice(st) < 0) continue;
			double p = Prices.profit(st);
			if (Config.autoMinProfit > 0 && Prices.profitAmount(st) < Config.autoMinProfit) continue;
			if (p > bestProfit) {
				bestProfit = p;
				best = s;
			}
		}
		return best;
	}

	private static Slot findRefresh(ScreenHandler menu) {
		for (Slot s : menu.slots) {
			if (s.inventory instanceof PlayerInventory) continue;
			ItemStack st = s.getStack();
			if (st.isEmpty()) continue;
			if (REFRESH.matcher(st.getName().getString().toLowerCase(Locale.ROOT)).matches()) return s;
		}
		return null;
	}

	/** Waehlt den Bestaetigungsknopf: Name (Bestaetigen/Confirm/Kaufen) oder gruenes Glas/Block. */
	private static Slot findConfirm(ScreenHandler menu) {
		Slot best = null;
		int bestScore = 0;
		for (Slot s : menu.slots) {
			if (s.inventory instanceof PlayerInventory) continue;
			ItemStack st = s.getStack();
			if (st.isEmpty()) continue;
			if (same(st, offer)) continue; // das angebotene Item selbst ist kein Knopf
			int sc = score(st);
			if (sc >= 50 && sc > bestScore) {
				bestScore = sc;
				best = s;
			}
		}
		return best;
	}

	private static int score(ItemStack st) {
		String n = st.getName().getString().toLowerCase(Locale.ROOT);
		int sc = 0;
		if (NEGATIVE.matcher(n).matches()) sc -= 200;
		if (POSITIVE.matcher(n).matches()) sc += 100;
		String path = Registries.ITEM.getId(st.getItem()).getPath();
		if (path.startsWith("lime_") || path.startsWith("green_") || path.startsWith("emerald")) sc += 50;
		if (path.startsWith("red_") || path.equals("barrier")) sc -= 50;
		return sc;
	}

	private static String describe(ScreenHandler menu) {
		StringBuilder sb = new StringBuilder();
		for (Slot s : menu.slots) {
			if (s.inventory instanceof PlayerInventory || s.getStack().isEmpty()) continue;
			if (sb.length() > 0) sb.append("; ");
			sb.append(s.id).append("=").append(s.getStack().getName().getString());
			if (sb.length() > 150) break;
		}
		return sb.toString();
	}

	private static boolean same(ItemStack a, ItemStack b) {
		if (a.isEmpty() || b.isEmpty()) return false;
		return ItemStack.areItemsEqual(a, b)
				&& a.getName().getString().equals(b.getName().getString())
				&& Objects.equals(a.get(DataComponentTypes.CUSTOM_MODEL_DATA), b.get(DataComponentTypes.CUSTOM_MODEL_DATA))
				&& Objects.equals(a.get(DataComponentTypes.ENCHANTMENTS), b.get(DataComponentTypes.ENCHANTMENTS))
				&& Objects.equals(a.get(DataComponentTypes.STORED_ENCHANTMENTS), b.get(DataComponentTypes.STORED_ENCHANTMENTS));
	}

	private static int countInPlayerInventory(MinecraftClient mc, ItemStack target) {
		if (mc.player == null || target.isEmpty()) return 0;
		PlayerInventory inv = mc.player.getInventory();
		int total = 0;
		for (int i = 0; i < inv.size(); i++) {
			ItemStack s = inv.getStack(i);
			if (same(s, target)) total += s.getCount();
		}
		return total;
	}

	private static boolean hasRoom(MinecraftClient mc, ItemStack target) {
		if (mc.player == null) return false;
		PlayerInventory inv = mc.player.getInventory();
		int need = target.getCount();
		for (int i = 0; i < 36 && i < inv.size(); i++) {
			ItemStack s = inv.getStack(i);
			if (s.isEmpty()) return true;
			if (same(s, target)) {
				need -= Math.max(0, s.getMaxCount() - s.getCount());
				if (need <= 0) return true;
			}
		}
		return false;
	}
}
