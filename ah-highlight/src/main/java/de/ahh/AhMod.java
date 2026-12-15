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

		ClipConfig.load();
		// 75 = K (Clip speichern), 74 = J (Aufnahme an/aus)
		KeyMapping save = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.ahhighlight.clipsave", 75, category));
		KeyMapping toggle = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.ahhighlight.cliptoggle", 74, category));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			Buyer.tick(client);
			while (save.consumeClick()) Recorder.saveClip();
			while (toggle.consumeClick()) Recorder.toggle();
			Recorder.tick();
			while (open.consumeClick()) {
				if (client.player != null && client.gui.screen() == null) {
					client.setScreenAndShow(new ItemScreen());
				}
			}
		});

		// Kaufanzeige auch im normalen Spiel (ohne offenes Menue)
		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("ahhighlight", "purchases"), (g, tick) -> {
			Minecraft mc = Minecraft.getInstance();
			if (mc.gui.screen() == null) {
				final int sw = mc.getWindow().getGuiScaledWidth();
				if (Overlay.deferred()) Overlay.add(g, gg -> Hud.render(gg, sw, false));
				else Hud.render(g, sw, false);
			}
		});
	}
}
