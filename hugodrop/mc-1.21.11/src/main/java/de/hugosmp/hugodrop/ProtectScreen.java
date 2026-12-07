package de.hugosmp.hugodrop;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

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
        super(Text.translatable("screen.hugodrop.title"));
    }

    private static void border(DrawContext ctx, int x, int y, int w, int h, int color) {
        ctx.fill(x, y, x + w, y + 1, color);
        ctx.fill(x, y + h - 1, x + w, y + h, color);
        ctx.fill(x, y, x + 1, y + h, color);
        ctx.fill(x + w - 1, y, x + w, y + h, color);
    }

    @Override
    protected void init() {
        cells.clear();
        ProtectGroup[] groups = ProtectGroup.values();
        int rows = (groups.length + 1) / 2;

        pw = Math.min(width - 20, 460);
        ph = 56 + rows * (ROW_H + GAP) + 8;
        px = (width - pw) / 2;
        py = Math.max(10, (height - ph) / 2);
        colW = (pw - 20 - COL_GAP) / 2;
        int startY = py + 52;

        for (int i = 0; i < groups.length; i++) {
            final ProtectGroup g = groups[i];
            int x = px + 10 + (i % 2) * (colW + COL_GAP);
            int y = startY + (i / 2) * (ROW_H + GAP);
            int bx = x + colW - BTN_W - 3;
            int by = y + (ROW_H - BTN_H) / 2;
            cells.add(new Cell(g, x, y, bx, by));
            // Der Button liefert nur Klick/Fokus-Logik; sein Aussehen wird in render() überzeichnet.
            addDrawableChild(ButtonWidget.builder(Text.empty(), b -> ProtectedItems.toggle(g))
                    .dimensions(bx, by, BTN_W, BTN_H).build());
        }
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.renderBackground(ctx, mouseX, mouseY, delta);

        ctx.fill(px, py, px + pw, py + ph, COL_PANEL);
        border(ctx, px, py, pw, ph, COL_PANEL_BORDER);

        ctx.drawTextWithShadow(textRenderer, title, px + 10, py + 10, 0xFFFFFFFF);
        ctx.drawTextWithShadow(textRenderer, Text.translatable("screen.hugodrop.subtitle"),
                px + 10, py + 26, 0xFF8A8D96);

        for (Cell c : cells) {
            ctx.fill(c.x(), c.y(), c.x() + colW, c.y() + ROW_H, COL_ROW);
            ctx.drawTextWithShadow(textRenderer, Text.literal(c.group().label),
                    c.x() + 8, c.y() + (ROW_H - textRenderer.fontHeight) / 2 + 1, 0xFFE0E0E0);
        }
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);

        for (Cell c : cells) {
            boolean on = ProtectedItems.isActive(c.group());
            boolean hover = mouseX >= c.bx() && mouseX < c.bx() + BTN_W
                    && mouseY >= c.by() && mouseY < c.by() + BTN_H;

            ctx.fill(c.bx(), c.by(), c.bx() + BTN_W, c.by() + BTN_H, on ? COL_ON_FILL : COL_OFF_FILL);
            border(ctx, c.bx(), c.by(), BTN_W, BTN_H,
                    hover ? 0xFFFFFFFF : (on ? COL_ON_BORDER : COL_OFF_BORDER));
            ctx.drawCenteredTextWithShadow(textRenderer,
                    Text.translatable(on ? "screen.hugodrop.on" : "screen.hugodrop.off"),
                    c.bx() + BTN_W / 2, c.by() + (BTN_H - textRenderer.fontHeight) / 2 + 1, 0xFFFFFFFF);
        }
    }
}
