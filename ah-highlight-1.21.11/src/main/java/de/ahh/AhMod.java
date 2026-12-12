package de.ahh;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;

public class AhMod implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		Config.load();
		net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents.COMMAND.register(Buyer::rememberCommand);

		// 79 = Taste O
		KeyBinding open = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.ahhighlight.open",
				InputUtil.Type.KEYSYM, 79, KeyBinding.Category.create(Identifier.of("ahhighlight", "main"))));

		// 85 = Taste U: Clip-Modus (Markierungen und Anzeige aus)
		KeyBinding clip = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.ahhighlight.clip",
				InputUtil.Type.KEYSYM, 85, KeyBinding.Category.create(Identifier.of("ahhighlight", "main"))));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			Buyer.tick(client);
			while (clip.wasPressed()) Config.toggleClip();
			while (open.wasPressed()) {
				if (client.player != null && client.currentScreen == null) {
					client.setScreen(new ItemScreen());
				}
			}
		});

		// Kaufanzeige auch im normalen Spiel (ohne offenes Menue)
		HudElementRegistry.addLast(Identifier.of("ahhighlight", "purchases"), (g, tick) -> {
			MinecraftClient mc = MinecraftClient.getInstance();
			if (mc.currentScreen == null) Hud.render(g, mc.getWindow().getScaledWidth(), false);
		});
	}
}
