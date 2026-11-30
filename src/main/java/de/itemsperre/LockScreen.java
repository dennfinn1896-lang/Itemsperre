package de.itemsperre;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class LockScreen extends Screen {
	private static final int CELL = 20;
	private static final int TOP = 52;

	private final List<ItemStack> visible = new ArrayList<>();
	private String query = "";
	private boolean lockedOnly = false;
	private int scrollRow = 0;
	private int columns;
	private int rows;
	private int left;

	public LockScreen() {
		super(Component.translatable("itemsperre.title"));
	}

	@Override
	protected void init() {
		columns = Math.max(1, Math.min(14, (this.width - 20) / CELL));
		rows = Math.max(1, (this.height - TOP - 34) / CELL);
		left = (this.width - columns * CELL) / 2;

		EditBox search = new EditBox(this.font, this.width / 2 - 100, 24, 200, 20,
				Component.translatable("itemsperre.search"));
		search.setHint(Component.translatable("itemsperre.search"));
		search.setValue(query);
		search.setResponder(text -> {
			query = text;
			scrollRow = 0;
			refresh();
		});
		this.addRenderableWidget(search);
		this.setInitialFocus(search);

		this.addRenderableWidget(Button.builder(filterLabel(), button -> {
			lockedOnly = !lockedOnly;
			button.setMessage(filterLabel());
			scrollRow = 0;
			refresh();
		}).bounds(this.width / 2 - 155, this.height - 28, 150, 20).build());

		this.addRenderableWidget(Button.builder(Component.translatable("itemsperre.done"),
				button -> this.onClose())
				.bounds(this.width / 2 + 5, this.height - 28, 150, 20).build());

		refresh();
	}

	private Component filterLabel() {
		return Component.translatable(lockedOnly ? "itemsperre.locked_only" : "itemsperre.all");
	}

	/** Baut die Item-Liste passend zu Suche und Filter neu auf. */
	private void refresh() {
		visible.clear();
		String needle = query.toLowerCase(Locale.ROOT).trim();
		for (Item item : BuiltInRegistries.ITEM) {
			if (item == Items.AIR) continue;
			ItemStack stack = item.getDefaultInstance();
			if (lockedOnly && !LockedItems.isLocked(stack) && !LockedItems.isPickupBlocked(stack)) continue;
			String name = stack.getHoverName().getString().toLowerCase(Locale.ROOT);
			String id = BuiltInRegistries.ITEM.getKey(item).toString();
			if (needle.isEmpty() || name.contains(needle) || id.contains(needle)) {
				visible.add(stack);
			}
		}
		// Ausgewaehlte Items nach oben (Reihenfolge sonst unveraendert)
		visible.sort(Comparator.comparing((ItemStack stack) -> !isSelected(stack)));
		scrollRow = Math.min(scrollRow, maxScroll());
	}

	private int maxScroll() {
		return Math.max(0, (visible.size() + columns - 1) / columns - rows);
	}

	/** Index des Items unter der Maus, oder -1. */
	private int indexAt(double x, double y) {
		if (x < left || y < TOP || x >= left + columns * CELL || y >= TOP + rows * CELL) return -1;
		int index = ((int) (y - TOP) / CELL + scrollRow) * columns + (int) (x - left) / CELL;
		return index < visible.size() ? index : -1;
	}

	/** Runder Punkt (5x5) mit dunklem Rand. */
	private static void drawDot(GuiGraphicsExtractor graphics, int x, int y, int color) {
		graphics.fill(x + 1, y, x + 4, y + 5, 0xFF000000);
		graphics.fill(x, y + 1, x + 5, y + 4, 0xFF000000);
		graphics.fill(x + 1, y + 1, x + 4, y + 4, color);
	}

	private static boolean isSelected(ItemStack stack) {
		return LockedItems.isLocked(stack) || LockedItems.isPickupBlocked(stack);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		super.extractRenderState(graphics, mouseX, mouseY, delta);
		graphics.centeredText(this.font, this.title, this.width / 2, 9, 0xFFFFFFFF);

		int hovered = indexAt(mouseX, mouseY);
		int first = scrollRow * columns;
		int end = Math.min(visible.size(), first + rows * columns);
		for (int i = first; i < end; i++) {
			ItemStack stack = visible.get(i);
			int x = left + (i - first) % columns * CELL;
			int y = TOP + (i - first) / columns * CELL;
			graphics.fill(x + 1, y + 1, x + CELL - 1, y + CELL - 1, 0x60000000);
			if (i == hovered) graphics.fill(x + 1, y + 1, x + CELL - 1, y + CELL - 1, 0x60FFFFFF);
			graphics.fakeItem(stack, x + 2, y + 2);
			// Punkte ueber dem Item: rot oben links, blau oben rechts
			if (LockedItems.isLocked(stack)) drawDot(graphics, x + 1, y + 1, 0xFFFF3333);
			if (LockedItems.isPickupBlocked(stack)) drawDot(graphics, x + CELL - 6, y + 1, 0xFF3388FF);
		}

		if (hovered >= 0) {
			ItemStack stack = visible.get(hovered);
			Component line = Component.empty().append(stack.getHoverName())
					.append(" | ").append(Component.translatable(
							LockedItems.isLocked(stack) ? "itemsperre.drop_on" : "itemsperre.drop_off"))
					.append(" | ").append(Component.translatable(
							LockedItems.isPickupBlocked(stack) ? "itemsperre.pickup_on" : "itemsperre.pickup_off"));
			graphics.setTooltipForNextFrame(this.font, line, mouseX, mouseY);
		}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		int index = indexAt(event.x(), event.y());
		if (index >= 0 && event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
			LockedItems.toggle(visible.get(index));
			refresh();
			return true;
		}
		if (index >= 0 && event.button() == InputConstants.MOUSE_BUTTON_RIGHT) {
			LockedItems.togglePickup(visible.get(index));
			refresh();
			return true;
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
		scrollRow = Math.max(0, Math.min(maxScroll(), scrollRow - (int) Math.signum(scrollY)));
		return true;
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void onClose() {
		this.minecraft.gui.setScreen(null);
	}
}
