package dev.bazaarnotify;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** The only place that prints to the in-game chat outside of commands. */
final class Chat {
	private Chat() {}

	static void info(String text) {
		try {
			Minecraft mc = Minecraft.getInstance();
			mc.execute(() -> {
				if (mc.player != null) {
					mc.player.sendSystemMessage(Component.literal("[BazaarNotify] " + text));
				}
			});
		} catch (Throwable ignored) {
			// chat output is a convenience; never crash the game for it
		}
	}
}
