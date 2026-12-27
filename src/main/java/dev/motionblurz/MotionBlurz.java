package dev.motionblurz;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public class MotionBlurz implements ClientModInitializer {
	public static final String ID = "motionblurz";

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(ID, path);
	}

	@Override
	public void onInitializeClient() {
		Config.load();

		KeyMapping.Category category = KeyMapping.Category.register(id("main"));
		KeyMapping toggle = KeyMappingHelper.registerKeyMapping(new KeyMapping(
				"key.motionblurz.toggle", InputConstants.Type.KEYBOARD, InputConstants.KEY_B, category));
		KeyMapping settings = KeyMappingHelper.registerKeyMapping(new KeyMapping(
				"key.motionblurz.settings", InputConstants.Type.KEYBOARD, InputConstants.UNKNOWN.getValue(), category));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (toggle.consumeClick()) {
				Config.get().enabled = !Config.get().enabled;
				Config.save();
				if (client.player != null) {
					client.player.sendOverlayMessage(Component.translatable(
							Config.get().enabled ? "message.motionblurz.on" : "message.motionblurz.off"));
				}
			}
			while (settings.consumeClick()) {
				client.gui.setScreen(new ConfigScreen(null));
			}
		});
	}
}
