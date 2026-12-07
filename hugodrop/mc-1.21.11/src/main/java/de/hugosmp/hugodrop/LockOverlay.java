package de.hugosmp.hugodrop;

import de.hugosmp.hugodrop.mixin.HandledScreenAccessor;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.screen.slot.Slot;

/** Zeichnet ein kleines rotes Schloss oben rechts in jeden Slot mit geschütztem Item. */
public final class LockOverlay {
    private LockOverlay() {}

    public static void register() {
        ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
            if (screen instanceof HandledScreen<?> handled) {
                ScreenEvents.afterRender(screen).register((s, ctx, mouseX, mouseY, delta) -> draw(handled, ctx));
            }
        });
    }

    private static void draw(HandledScreen<?> screen, DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return;

        HandledScreenAccessor acc = (HandledScreenAccessor) screen;
        int ox = acc.hugodrop$getX();
        int oy = acc.hugodrop$getY();
        PlayerInventory inv = mc.player.getInventory();

        for (Slot slot : screen.getScreenHandler().slots) {
            if (slot.inventory != inv || !slot.isEnabled()) continue;
            if (!ProtectedItems.isProtected(slot.getStack())) continue;
            drawLock(ctx, ox + slot.x + 11, oy + slot.y);
        }
    }

    private static void drawLock(DrawContext ctx, int x, int y) {
        ctx.fill(x - 1, y - 1, x + 6, y + 8, 0xCC000000);      // dunkler Hintergrund
        ctx.fill(x + 1, y, x + 4, y + 1, 0xFFB01818);           // Bügel oben
        ctx.fill(x, y + 1, x + 1, y + 3, 0xFFB01818);           // Bügel links
        ctx.fill(x + 4, y + 1, x + 5, y + 3, 0xFFB01818);       // Bügel rechts
        ctx.fill(x, y + 3, x + 5, y + 7, 0xFFFF3030);           // Körper
        ctx.fill(x + 2, y + 4, x + 3, y + 6, 0xFF500000);       // Schlüsselloch
    }
}
