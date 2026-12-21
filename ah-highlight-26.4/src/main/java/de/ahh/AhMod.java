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
			while (open.consumeClick()) {
				if (client.player != null && client.gui.screen() == null) {
					client.setScreenAndShow(new ItemScreen());
				}
			}
		});

		// Taste P ueber Fabric-Event (Ersatz, falls der Mixin-Hook nicht ausloest)
		net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
			if (!(screen instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?> acs)) return;
			if (screen instanceof net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen) return;
			Hud.chat("Menue erkannt (" + acs.getMenu().slots.size() + " Slots)");
			net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents.allowKeyPress(screen).register((sc, event) -> {
				if (event.key() != 80) Hud.chat("Taste " + event.key());
				if (event.key() != 80) return true;
				if (sc.getFocused() instanceof net.minecraft.client.gui.components.EditBox) return true;
				return !Buyer.onP(client, acs, ((HoverAccess) (Object) acs).ahh$hovered());
			});
		});

		// Kaufanzeige auch im normalen Spiel (ohne offenes Menue)
		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("ahhighlight", "purchases"), g -> {
			Minecraft mc = Minecraft.getInstance();
			if (mc.gui.screen() == null) Hud.render(g, mc.getWindow().getGuiScaledWidth(), false);
		});
	}
}
