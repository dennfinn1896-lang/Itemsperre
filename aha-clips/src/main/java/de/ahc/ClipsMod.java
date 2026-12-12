package de.ahc;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

public class ClipsMod implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ClipConfig.load();
		KeyMapping.Category cat = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("ahaclips", "main"));
		// 75 = K, 74 = J
		KeyMapping save = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.ahaclips.save", 75, cat));
		KeyMapping toggle = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.ahaclips.toggle", 74, cat));
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (save.consumeClick()) Recorder.saveClip();
			while (toggle.consumeClick()) Recorder.toggle();
			Recorder.tick();
		});
	}
}
