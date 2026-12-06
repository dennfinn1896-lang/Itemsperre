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
 * Kauft EIN Angebot pro Tastendruck: P ueber dem Angebot -> Angebot anklicken -> Bestaetigung anklicken
 * -> warten bis das Item im Inventar ist -> Preis oben rechts anzeigen.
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

	private static final Pattern NEGATIVE = Pattern.compile(
			".*\\b(nein|no|cancel|abbrechen|abbruch|decline|zurück|zuruck|back|close|schließen)\\b.*");
	private static final Pattern POSITIVE = Pattern.compile(
			".*(bestätig|bestatig|confirm|kaufen|buy|accept|annehmen|\\bja\\b|\\byes\\b|zustimmen|purchase).*");

	private Buyer() {}

	public static boolean isBusy() {
		return state != State.IDLE;
	}

	/** Gibt true zurueck, wenn die Taste verbraucht wurde. */
	public static boolean tryStart(Minecraft mc, AbstractContainerScreen<?> screen, Slot hovered) {
		if (mc.player == null || mc.gameMode == null) return false;
		Slot slot = hovered;
		boolean hoveredOffer = hovered != null && !(hovered.container instanceof Inventory)
				&& !hovered.getItem().isEmpty() && Prices.totalPrice(hovered.getItem()) >= 0;
		boolean pickBest = !hoveredOffer;

		if (pickBest) {
			// Maus nicht auf einem Angebot: das Angebot mit dem meisten Profit waehlen
			Slot best = null;
			double bestProfit = -1;
			boolean anyPriced = false;
			for (Slot s : screen.getMenu().slots) {
				if (s.container instanceof Inventory) continue;
				ItemStack st = s.getItem();
				if (st.isEmpty() || Prices.totalPrice(st) < 0) continue;
				anyPriced = true;
				double p = Prices.profit(st);
				if (p > bestProfit) {
					bestProfit = p;
					best = s;
				}
			}
			if (!anyPriced) return false; // keine Auktionsliste -> P normal weiterverarbeiten
			if (!Config.enabled) {
				Hud.setStatus("Mod ist ausgeschaltet (im Menü auf AN stellen).");
				return true;
			}
			if (best == null) {
				Hud.setStatus("Kein Angebot unter deinem Preis auf dieser Seite.");
				return true;
			}
			slot = best;
		}

		ItemStack stack = slot.getItem();
		double total = Prices.totalPrice(stack);

		if (!Config.enabled) {
			Hud.setStatus("Mod ist ausgeschaltet (im Menü auf AN stellen).");
			return true;
		}
		if (state != State.IDLE) {
			Hud.setStatus("Ein Kauf läuft noch ...");
			return true;
		}
		if (!Prices.isUnderLimit(stack)) {
			Hud.setStatus("Nicht kaufen: Angebot liegt nicht unter deinem Preis.");
			return true;
		}
		if (!hasRoom(mc, stack)) {
			Hud.setStatus("Inventar voll, Kauf abgebrochen.");
			return true;
		}
		int pct = (int) Math.round(Prices.profit(stack) * 100);

		offer = stack.copy();
		offerTotal = total;
		invBefore = countInInventory(mc, offer);
		listingId = screen.getMenu().containerId;
		listingTitle = screen.getTitle().getString();
		click(mc, screen.getMenu(), slot);
		state = State.WAIT_SCREEN;
		ticks = 0;
		Hud.setStatus((pickBest ? "Bestes Angebot: " : "Kaufe ") + offer.getHoverName().getString() + " für $" + Hud.money(total) + " (" + pct + " % unter deinem Preis) ...");
		return true;
	}

	public static void tick(Minecraft mc) {
		if (state == State.IDLE) return;
		LocalPlayer player = mc.player;
		if (player == null || mc.gameMode == null || !Config.enabled) {
			reset();
			return;
		}
		ticks++;

		// Egal in welchem Schritt: ist das Item angekommen, ist der Kauf fertig.
		if (countInInventory(mc, offer) >= invBefore + offer.getCount()) {
			Hud.record(offer, offerTotal);
			Hud.setStatus("Gekauft: " + offer.getHoverName().getString() + " für $" + Hud.money(offerTotal));
			reset();
			return;
		}

		AbstractContainerMenu menu = player.containerMenu;
		switch (state) {
			case WAIT_SCREEN -> {
				boolean newMenu = menu != null && menu.containerId != listingId && menu.containerId != 0;
				boolean titleChanged = mc.gui.screen() instanceof AbstractContainerScreen<?> s
						&& !s.getTitle().getString().equals(listingTitle);
				if (newMenu || titleChanged) {
					state = State.WAIT_BUTTON;
					ticks = 0;
				} else if (ticks > 40) {
					fail("Keine Bestätigung erschienen. Angebot evtl. schon weg.");
				}
			}
			case WAIT_BUTTON -> {
				if (ticks < 3 || menu == null) return;
				Slot confirm = findConfirm(menu);
				if (confirm == null) {
					if (ticks > 30) fail("Bestätigungsknopf nicht erkannt. Slots: " + describe(menu));
					return;
				}
				click(mc, menu, confirm);
				state = State.WAIT_ITEM;
				ticks = 0;
				Hud.setStatus("Bestätigt, warte auf Item ...");
			}
			case WAIT_ITEM -> {
				if (ticks > 60) fail("Bestätigt, aber das Item kam nicht im Inventar an.");
			}
			default -> { }
		}
	}

	private static void fail(String msg) {
		Hud.setStatus(msg);
		reset();
	}

	private static void reset() {
		state = State.IDLE;
		ticks = 0;
		offer = ItemStack.EMPTY;
	}

	private static void click(Minecraft mc, AbstractContainerMenu menu, Slot slot) {
		mc.gameMode.handleContainerInput(menu.containerId, slot.index, 0, ContainerInput.PICKUP, mc.player);
	}

	/** Waehlt den Bestaetigungsknopf: Name (Bestaetigen/Confirm/Kaufen) oder gruenes Glas/Block. */
	private static Slot findConfirm(AbstractContainerMenu menu) {
		Slot best = null;
		int bestScore = 0;
		for (Slot s : menu.slots) {
			if (s.container instanceof Inventory) continue;
			ItemStack st = s.getItem();
			if (st.isEmpty()) continue;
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
