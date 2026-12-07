package de.hugosmp.hugodrop;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

public class HugoDropClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ProtectedItems.load();

		KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("hugodrop", "main"));
		// 75 = Taste K
		KeyMapping open = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.hugodrop.open", 75, category));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (open.consumeClick()) {
				if (client.player != null && client.gui.screen() == null) {
					client.setScreenAndShow(new ProtectScreen());
				}
			}
		});
	}
}
