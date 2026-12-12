package de.ahh;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

public class AhMod implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		Config.load();
		net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents.COMMAND.register(Buyer::rememberCommand);

		KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("ahhighlight", "main"));
		// 79 = Taste O
		KeyMapping open = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.ahhighlight.open", 79, category));

		// 85 = Taste U: Clip-Modus (Markierungen und Anzeige aus)
		KeyMapping clip = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.ahhighlight.clip", 85, category));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			Buyer.tick(client);
			while (clip.consumeClick()) Config.toggleClip();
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
