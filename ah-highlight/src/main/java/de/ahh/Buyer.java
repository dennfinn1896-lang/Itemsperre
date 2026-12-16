package de.ahh;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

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
	public static boolean tryStart(Minecraft mc, AbstractContainerScreen<?> screen, Slot hovered) {
		if (mc.player == null || mc.gameMode == null) return false;
		AbstractContainerMenu menu = screen.getMenu();
		Debug.log("P: titel='" + screen.getTitle().getString() + "' container=" + menu.containerId + " mod=" + Config.enabled + " autoKaufen=" + Config.autoBuy
				+ " angebote=" + hasOffers(menu) + " aktualisieren=" + (findRefresh(menu) != null) + " slots=[" + describe(menu) + "]");

		// Auto-Modus: P schaltet die Schleife um (nur in einer Liste mit Preisen)
		if (Config.autoBuy && (hasOffers(menu) || findRefresh(menu) != null)) {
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
				Debug.log("AUTO START befehl=" + autoCommand + " delay=" + Config.autoDelay + " max=" + Config.autoMax + " minProfit=" + Config.autoMinProfit);
				Hud.setStatus("Auto-Kauf gestartet. P = Stop." + (autoCommand != null ? " (Neuöffnen: /" + autoCommand + ")" : ""));
			}
			return true;
		}

		Slot slot = hovered;
		boolean hoveredOffer = hovered != null && !(hovered.container instanceof Inventory)
				&& !hovered.getItem().isEmpty() && Prices.totalPrice(hovered.getItem()) >= 0;
		boolean pickBest = !hoveredOffer;

		if (pickBest) {
			if (!hasOffers(menu)) {
				Hud.setStatus(Config.autoBuy ? "P: keine Auktionsliste und kein Aktualisieren-Knopf erkannt." : "P: keine Angebote erkannt (Auto-Kaufen im Menü O ist AUS).");
				return false;
			}
			if (false) return false; // keine Auktionsliste -> P normal weiterverarbeiten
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
	private static boolean begin(Minecraft mc, AbstractContainerScreen<?> screen, Slot slot, boolean best, boolean auto) {
		ItemStack stack = slot.getItem();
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

		Debug.log("KAUF-KLICK slot=" + slot.index + " item='" + stack.getHoverName().getString() + "' material=" + BuiltInRegistries.ITEM.getKey(stack.getItem()) + " preis=" + total + " auto=" + auto);
		offer = stack.copy();
		offerTotal = total;
		offerAuto = auto;
		invBefore = countInInventory(mc, offer);
		listingId = screen.getMenu().containerId;
		listingTitle = screen.getTitle().getString();
		offerSlotId = slot.index;
		click(mc, screen.getMenu(), slot);
		state = State.WAIT_SCREEN;
		ticks = 0;
		Hud.setStatus((best ? "Bestes Angebot: " : "Kaufe ") + offer.getHoverName().getString() + " für $"
				+ Hud.money(total) + " (" + pct + " % unter deinem Preis) ...");
		return true;
	}

	// ---------------------------------------------------------------- Tick

	public static void tick(Minecraft mc) {
		if (state == State.IDLE) {
			checkLate(mc);
			if (autoRunning) autoStep(mc);
			return;
		}
		LocalPlayer player = mc.player;
		if (player == null || mc.gameMode == null || !Config.enabled) {
			reset();
			if (autoRunning) stopAuto(null);
			return;
		}
		ticks++;

		// Egal in welchem Schritt: ist das Item angekommen, ist der Kauf fertig.
		if (countInInventory(mc, offer) >= invBefore + offer.getCount()) {
			Hud.record(offer, offerTotal);
			Hud.setStatus("Gekauft: " + offer.getHoverName().getString() + " für $" + Hud.money(offerTotal));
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

		AbstractContainerMenu menu = player.containerMenu;
		switch (state) {
			case WAIT_SCREEN -> {
				boolean newMenu = menu != null && menu.containerId != listingId && menu.containerId != 0;
				boolean titleChanged = mc.gui.screen() instanceof AbstractContainerScreen<?> s
						&& !s.getTitle().getString().equals(listingTitle);
				if (newMenu || titleChanged) {
					Debug.log("NEUES MENUE nach " + ticks + " Ticks: id=" + (menu == null ? -1 : menu.containerId) + " titel='" + (mc.gui.screen() instanceof AbstractContainerScreen<?> s2 ? s2.getTitle().getString() : "?") + "' slots=[" + (menu == null ? "" : describe(menu)) + "]");
					state = State.WAIT_BUTTON;
					ticks = 0;
				} else if (ticks >= 2 && offerGone(menu)) {
					fail("Angebot nicht mehr da, mache weiter.", false);
				} else if (ticks > 15) {
					fail("Keine Bestätigung erschienen. Angebot evtl. schon weg.", false);
				}
			}
			case WAIT_BUTTON -> {
				if (ticks < 5 || menu == null) return;
				if (!(mc.gui.screen() instanceof AbstractContainerScreen<?>)) {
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
				Debug.log("BESTAETIGEN slot=" + confirm.index + " item='" + confirm.getItem().getHoverName().getString() + "' material=" + BuiltInRegistries.ITEM.getKey(confirm.getItem().getItem()) + " score=" + score(confirm.getItem()));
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

	private static void autoStep(Minecraft mc) {
		if (mc.player == null) {
			stopAuto(null);
			return;
		}
		if (!(mc.gui.screen() instanceof AbstractContainerScreen<?> screen)) {
			if (mc.gui.screen() != null) return; // z. B. Chat offen: warten
			reopenAuction(mc);
			return;
		}
		AbstractContainerMenu menu = screen.getMenu();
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
			if (menu.getStateId() != stateAtRefresh || refreshWait >= Math.max(8, Config.autoDelay)) waitingRefresh = false;
			else return;
		}

		if (needRefresh && refresh != null) {
			Debug.log("AKTUALISIEREN (nach Kauf/Verlust)"); // nach einem verlorenen Angebot erst neu laden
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
			Debug.log("AKTUALISIEREN slot=" + refresh.index);
			click(mc, menu, refresh);
			markRefresh(menu);
			sinceRefresh = 0;
		}
	}

	/** Menue wurde geschlossen (z. B. weil ein anderer das Angebot gekauft hat): Auktion neu oeffnen. */
	private static void reopenAuction(Minecraft mc) {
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
		Debug.log("MENUE ZU -> /" + cmd + " (" + reopenTries + "/5)");
		Hud.setStatus("Menü zu, öffne neu mit /" + cmd + " (" + reopenTries + "/5) ...");
		mc.player.connection.sendCommand(cmd);
	}

	/** Merkt sich den zuletzt getippten Befehl (z. B. /ah), um die Auktion nach einem Schliessen neu zu oeffnen. */
	public static void rememberCommand(String command) {
		lastCommand = command;
	}

	private static void markRefresh(AbstractContainerMenu menu) {
		stateAtRefresh = menu.getStateId();
		waitingRefresh = true;
		refreshWait = 0;
	}

	private static boolean offerGone(AbstractContainerMenu menu) {
		if (menu == null || menu.containerId != listingId || offerSlotId >= menu.slots.size()) return false;
		return !same(menu.slots.get(offerSlotId).getItem(), offer);
	}

	private static void stopAuto(String msg) {
		Debug.log("AUTO STOP: " + msg);
		autoRunning = false;
		if (msg != null) Hud.setStatus(msg);
	}

	private static boolean backOnList(Minecraft mc) {
		return mc.gui.screen() instanceof AbstractContainerScreen<?> s && s.getTitle().getString().equals(listingTitle)
				&& s.getMenu().containerId == listingId;
	}

	/** Item kam nach dem Timeout doch noch an: trotzdem als Kauf verbuchen. */
	private static void checkLate(Minecraft mc) {
		if (lateTicks <= 0) return;
		lateTicks--;
		if (lateOffer.isEmpty()) return;
		if (countInInventory(mc, lateOffer) >= lateBase + lateOffer.getCount()) {
			Hud.record(lateOffer, lateTotal);
			Hud.setStatus("Gekauft: " + lateOffer.getHoverName().getString() + " für $" + Hud.money(lateTotal));
			lateTicks = 0;
			lateOffer = ItemStack.EMPTY;
			if (lateAuto && autoRunning) {
				autoBought++;
				if (autoBought >= Config.autoMax) stopAuto("Auto-Kauf beendet: " + autoBought + " Käufe (Limit).");
			}
		}
	}

	private static void fail(String msg, boolean fatal) {
		Debug.log("FEHLER(" + (fatal ? "fatal" : "weiter") + ") in " + state + " nach " + ticks + " Ticks: " + msg);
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

	private static void click(Minecraft mc, AbstractContainerMenu menu, Slot slot) {
		Debug.log("  klick container=" + menu.containerId + " slot=" + slot.index + " state=" + menu.getStateId() + " '" + slot.getItem().getHoverName().getString() + "'");
		Fx.clicked(slot, menu.containerId);
		mc.gameMode.handleContainerInput(menu.containerId, slot.index, 0, ContainerInput.PICKUP, mc.player);
	}

	private static boolean hasOffers(AbstractContainerMenu menu) {
		for (Slot s : menu.slots) {
			if (s.container instanceof Inventory) continue;
			ItemStack st = s.getItem();
			if (!st.isEmpty() && Prices.totalPrice(st) >= 0) return true;
		}
		return false;
	}

	/** Angebot mit dem meisten Profit (bei Gleichstand das weiter oben) oder null. */
	private static Slot bestOffer(AbstractContainerMenu menu) {
		Slot best = null;
		double bestProfit = -1;
		for (Slot s : menu.slots) {
			if (s.container instanceof Inventory) continue;
			ItemStack st = s.getItem();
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

	private static Slot findRefresh(AbstractContainerMenu menu) {
		for (Slot s : menu.slots) {
			if (s.container instanceof Inventory) continue;
			ItemStack st = s.getItem();
			if (st.isEmpty()) continue;
			if (REFRESH.matcher(st.getHoverName().getString().toLowerCase(Locale.ROOT)).matches()) return s;
		}
		return null;
	}

	/** Waehlt den Bestaetigungsknopf: Name (Bestaetigen/Confirm/Kaufen) oder gruenes Glas/Block. */
	private static Slot findConfirm(AbstractContainerMenu menu) {
		Slot best = null;
		int bestScore = 0;
		for (Slot s : menu.slots) {
			if (s.container instanceof Inventory) continue;
			ItemStack st = s.getItem();
			if (st.isEmpty()) continue;
			if (same(st, offer)) continue; // das gekaufte Item selbst ist nie der Bestaetigungsknopf
			int sc = score(st);
			if (sc > bestScore) {
				bestScore = sc;
				best = s;
			}
		}
		return best;
	}

	private static int score(ItemStack st) {
		String n = st.getHoverName().getString().toLowerCase(Locale.ROOT);
		int sc = 0;
		if (NEGATIVE.matcher(n).matches()) sc -= 200;
		if (POSITIVE.matcher(n).matches()) sc += 100;
		String path = BuiltInRegistries.ITEM.getKey(st.getItem()).getPath();
		if (path.startsWith("lime_") || path.startsWith("green_") || path.startsWith("emerald")) sc += 50;
		if (path.startsWith("red_") || path.equals("barrier")) sc -= 50;
		return sc;
	}

	private static String describe(AbstractContainerMenu menu) {
		StringBuilder sb = new StringBuilder();
		for (Slot s : menu.slots) {
			if (s.container instanceof Inventory || s.getItem().isEmpty()) continue;
			if (sb.length() > 0) sb.append("; ");
			sb.append(s.index).append("=").append(s.getItem().getHoverName().getString());
			if (sb.length() > 150) break;
		}
		return sb.toString();
	}

	private static boolean same(ItemStack a, ItemStack b) {
		if (a.isEmpty() || b.isEmpty()) return false;
		return ItemStack.isSameItem(a, b)
				&& a.getHoverName().getString().equals(b.getHoverName().getString())
				&& Objects.equals(a.get(DataComponents.CUSTOM_MODEL_DATA), b.get(DataComponents.CUSTOM_MODEL_DATA))
				&& Objects.equals(a.get(DataComponents.ENCHANTMENTS), b.get(DataComponents.ENCHANTMENTS))
				&& Objects.equals(a.get(DataComponents.STORED_ENCHANTMENTS), b.get(DataComponents.STORED_ENCHANTMENTS));
	}

	private static int countInInventory(Minecraft mc, ItemStack target) {
		if (mc.player == null || target.isEmpty()) return 0;
		Inventory inv = mc.player.getInventory();
		int total = 0;
		for (int i = 0; i < inv.getContainerSize(); i++) {
			ItemStack s = inv.getItem(i);
			if (same(s, target)) total += s.getCount();
		}
		return total;
	}

	private static boolean hasRoom(Minecraft mc, ItemStack target) {
		if (mc.player == null) return false;
		Inventory inv = mc.player.getInventory();
		int need = target.getCount();
		for (int i = 0; i < 36 && i < inv.getContainerSize(); i++) {
			ItemStack s = inv.getItem(i);
			if (s.isEmpty()) return true;
			if (same(s, target)) {
				need -= Math.max(0, s.getMaxStackSize() - s.getCount());
				if (need <= 0) return true;
			}
		}
		return false;
	}
}
