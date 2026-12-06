package dev.bazaarnotify;

import dev.bazaarnotify.logic.BazaarParser;
import dev.bazaarnotify.logic.Order;
import dev.bazaarnotify.logic.WatchList;
import java.nio.file.Path;
import java.util.Locale;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.loader.api.FabricLoader;

public class BazaarNotifyClient implements ClientModInitializer {
	static final WatchList WATCH = new WatchList();
	static volatile boolean debug = false;
	private static Path configFile;

	@Override
	public void onInitializeClient() {
		configFile = FabricLoader.getInstance().getConfigDir().resolve("bazaarnotify.properties");
		WATCH.load(configFile);

		ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
			if (!overlay) handle(message.getString());
		});
		ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> BznCommand.register(dispatcher));
	}

	static void save() {
		if (configFile != null) WATCH.save(configFile);
	}

	private static void handle(String line) {
		if (debug && line.toLowerCase(Locale.ROOT).contains("bazaar")) {
			Chat.info("raw: " + line);
		}
		BazaarParser.Parsed parsed = BazaarParser.parse(line);
		if (parsed == null) return;
		Order order = parsed.order();

		if (parsed.type() == BazaarParser.Type.SETUP) {
			if (WATCH.onSetup(order)) Chat.info("Watching " + order.describe());
		} else if (WATCH.onFill(order)) {
			String what = order.kind() == Order.Kind.BUY ? "Buy order filled" : "Sell offer filled";
			Notifier.send("Bazaar: " + what, order.quantity() + "x " + order.item());
			Chat.info(what + ": " + order.quantity() + "x " + order.item());
		}
	}
}
