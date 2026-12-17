package de.ahh;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

public class AhMod implements ClientModInitializer {
	private static boolean pWas;

	@Override
	public void onInitializeClient() {
		Config.load();
		net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents.COMMAND.register(Buyer::rememberCommand);

		KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("ahhighlight", "main"));
		// 79 = Taste O
		KeyMapping open = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.ahhighlight.open", 79, category));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			Buyer.tick(client);
			// Ersatz fuer die Taste P, falls der Mixin-Hook in dieser Version nicht ausloest
			net.minecraft.client.gui.screens.Screen scr = client.gui.screen();
			boolean down = scr instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?>
					&& !(scr instanceof net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen)
					&& !(scr.getFocused() instanceof net.minecraft.client.gui.components.EditBox)
					&& org.lwjgl.glfw.GLFW.glfwGetKey(client.getWindow().handle(), 80) == 1;
			if (down && !pWas && !Buyer.pHandled) {
				var acs = (net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?>) scr;
				Buyer.onP(client, acs, ((HoverAccess) (Object) acs).ahh$hovered());
			}
			if (!down) Buyer.pHandled = false;
			pWas = down;
			while (open.consumeClick()) {
				if (client.player != null && client.gui.screen() == null) {
					client.setScreenAndShow(new ItemScreen());
				}
			}
		});

		// Kaufanzeige auch im normalen Spiel (ohne offenes Menue)
		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("ahhighlight", "purchases"), (g, tick) -> {
			Minecraft mc = Minecraft.getInstance();
			if (mc.gui.screen() == null) Hud.render(g, mc.getWindow().getGuiScaledWidth(), false);
		});
	}
}
