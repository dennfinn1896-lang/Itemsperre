package de.hugosmp.hugodrop;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

public class ProtectScreen extends Screen {
	private static final int ROW_H = 24;
	private static final int GAP = 4;
	private static final int COL_GAP = 8;
	private static final int BTN_W = 60;
	private static final int BTN_H = 18;

	private static final int COL_PANEL = 0xF0121317;
	private static final int COL_PANEL_BORDER = 0xFF2A2B31;
	private static final int COL_ROW = 0xFF1C1D22;
	private static final int COL_OFF_FILL = 0xFF331E22;
	private static final int COL_OFF_BORDER = 0xFF8A5A5E;
	private static final int COL_ON_FILL = 0xFF1E3322;
	private static final int COL_ON_BORDER = 0xFF5A8A5E;

	private record Cell(ProtectGroup group, int x, int y, int bx, int by) {}

	private final List<Cell> cells = new ArrayList<>();
	private int px, py, pw, ph, colW;

	public ProtectScreen() {
		super(Component.translatable("screen.hugodrop.title"));
	}

	@Override
	protected void init() {
		cells.clear();
		ProtectGroup[] groups = ProtectGroup.values();
		int rows = (groups.length + 1) / 2;

		pw = Math.min(this.width - 20, 460);
		ph = 56 + rows * (ROW_H + GAP) + 8;
		px = (this.width - pw) / 2;
		py = Math.max(10, (this.height - ph) / 2);
		colW = (pw - 20 - COL_GAP) / 2;
		int startY = py + 52;

		for (int i = 0; i < groups.length; i++) {
			int x = px + 10 + (i % 2) * (colW + COL_GAP);
			int y = startY + (i / 2) * (ROW_H + GAP);
			int bx = x + colW - BTN_W - 3;
			int by = y + (ROW_H - BTN_H) / 2;
			cells.add(new Cell(groups[i], x, y, bx, by));
		}
	}

	private static void border(GuiGraphicsExtractor g, int x, int y, int w, int h, int color) {
		g.fill(x, y, x + w, y + 1, color);
		g.fill(x, y + h - 1, x + w, y + h, color);
		g.fill(x, y, x + 1, y + h, color);
		g.fill(x + w - 1, y, x + w, y + h, color);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
		super.extractRenderState(g, mouseX, mouseY, delta);

		g.fill(px, py, px + pw, py + ph, COL_PANEL);
		border(g, px, py, pw, ph, COL_PANEL_BORDER);
		g.text(this.font, this.title, px + 10, py + 10, 0xFFFFFFFF);
		g.text(this.font, Component.translatable("screen.hugodrop.subtitle"), px + 10, py + 26, 0xFF8A8D96);

		for (Cell c : cells) {
			g.fill(c.x(), c.y(), c.x() + colW, c.y() + ROW_H, COL_ROW);
			g.text(this.font, c.group().label, c.x() + 8, c.y() + (ROW_H - this.font.lineHeight) / 2 + 1, 0xFFE0E0E0);

			boolean on = ProtectedItems.isActive(c.group());
			boolean hover = mouseX >= c.bx() && mouseX < c.bx() + BTN_W
					&& mouseY >= c.by() && mouseY < c.by() + BTN_H;
			g.fill(c.bx(), c.by(), c.bx() + BTN_W, c.by() + BTN_H, on ? COL_ON_FILL : COL_OFF_FILL);
			border(g, c.bx(), c.by(), BTN_W, BTN_H, hover ? 0xFFFFFFFF : (on ? COL_ON_BORDER : COL_OFF_BORDER));
			g.centeredText(this.font, Component.translatable(on ? "screen.hugodrop.on" : "screen.hugodrop.off"),
					c.bx() + BTN_W / 2, c.by() + (BTN_H - this.font.lineHeight) / 2 + 1, 0xFFFFFFFF);
		}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
		if (event.button() == 0) {
			for (Cell c : cells) {
				if (event.x() >= c.bx() && event.x() < c.bx() + BTN_W
						&& event.y() >= c.by() && event.y() < c.by() + BTN_H) {
					ProtectedItems.toggle(c.group());
					return true;
				}
			}
		}
		return super.mouseClicked(event, doubled);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
