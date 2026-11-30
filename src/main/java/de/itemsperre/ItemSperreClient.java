package de.itemsperre;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

public class ItemSperreClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		LockedItems.load();

		KeyMapping.Category category = KeyMapping.Category.register(
				Identifier.fromNamespaceAndPath("itemsperre", "main"));
		KeyMapping openMenu = KeyMappingHelper.registerKeyMapping(new KeyMapping(
				"key.itemsperre.menu", InputConstants.Type.KEYBOARD, InputConstants.KEY_J, category));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (openMenu.consumeClick()) {
				if (client.player != null && client.gui.screen() == null) {
					client.gui.setScreen(new LockScreen());
				}
			}
		});
	}
}
