package dev.bazaarnotify;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.network.chat.Component;

final class BznCommand {
	private BznCommand() {}

	static void register(CommandDispatcher<FabricClientCommandSource> dispatcher) {
		dispatcher.register(ClientCommands.literal("bzn")
			.executes(c -> help(c))

			.then(ClientCommands.literal("next")
				.executes(c -> next(c, 1))
				.then(ClientCommands.argument("count", IntegerArgumentType.integer(1, 20))
					.executes(c -> next(c, IntegerArgumentType.getInteger(c, "count")))))

			.then(ClientCommands.literal("add")
				.then(ClientCommands.argument("item", StringArgumentType.greedyString())
					.executes(c -> add(c, StringArgumentType.getString(c, "item")))))

			.then(ClientCommands.literal("remove")
				.then(ClientCommands.argument("item", StringArgumentType.greedyString())
					.executes(c -> remove(c, StringArgumentType.getString(c, "item")))))

			.then(toggle("auto"))
			.then(toggle("all"))

			.then(ClientCommands.literal("list").executes(c -> list(c)))
			.then(ClientCommands.literal("clear").executes(c -> clear(c)))
			.then(ClientCommands.literal("test").executes(c -> test(c)))
			.then(ClientCommands.literal("debug").executes(c -> debug(c))));
	}

	private static LiteralArgumentBuilder<FabricClientCommandSource> toggle(String name) {
		return ClientCommands.literal(name)
			.executes(c -> setToggle(c, name, !current(name)))
			.then(ClientCommands.literal("on").executes(c -> setToggle(c, name, true)))
			.then(ClientCommands.literal("off").executes(c -> setToggle(c, name, false)));
	}

	private static boolean current(String name) {
		return name.equals("auto") ? BazaarNotifyClient.WATCH.isAuto() : BazaarNotifyClient.WATCH.isAll();
	}

	private static int setToggle(CommandContext<FabricClientCommandSource> c, String name, boolean on) {
		if (name.equals("auto")) {
			BazaarNotifyClient.WATCH.setAuto(on);
			say(c, "Auto-watch every order you place: " + (on ? "ON" : "off"));
		} else {
			BazaarNotifyClient.WATCH.setAll(on);
			say(c, "Notify on every fill: " + (on ? "ON" : "off"));
		}
		BazaarNotifyClient.save();
		return 1;
	}

	private static int help(CommandContext<FabricClientCommandSource> c) {
		say(c, "/bzn next [n]  - watch the next n orders you place (one ping each)");
		say(c, "/bzn add <item>  - ping on every fill of that item (partial name ok)");
		say(c, "/bzn remove <item>  - stop watching an item");
		say(c, "/bzn auto [on|off]  - watch every order you place");
		say(c, "/bzn all [on|off]  - ping on every Bazaar fill");
		say(c, "/bzn list | clear | test | debug");
		return 1;
	}

	private static int next(CommandContext<FabricClientCommandSource> c, int n) {
		BazaarNotifyClient.WATCH.armNext(n);
		say(c, "Will watch the next " + BazaarNotifyClient.WATCH.armed() + " order(s) you place.");
		return 1;
	}

	private static int add(CommandContext<FabricClientCommandSource> c, String item) {
		String added = BazaarNotifyClient.WATCH.addItem(item);
		if (added == null) { say(c, "Give an item name."); return 0; }
		BazaarNotifyClient.save();
		say(c, "Watching every fill of items containing \"" + added + "\".");
		return 1;
	}

	private static int remove(CommandContext<FabricClientCommandSource> c, String item) {
		int n = BazaarNotifyClient.WATCH.remove(item);
		BazaarNotifyClient.save();
		say(c, n == 0 ? "Nothing matched \"" + item + "\"." : "Removed " + n + " watch(es).");
		return n == 0 ? 0 : 1;
	}

	private static int list(CommandContext<FabricClientCommandSource> c) {
		for (String s : BazaarNotifyClient.WATCH.describe()) say(c, s);
		return 1;
	}

	private static int clear(CommandContext<FabricClientCommandSource> c) {
		BazaarNotifyClient.WATCH.clear();
		BazaarNotifyClient.save();
		say(c, "Cleared all watches.");
		return 1;
	}

	private static int test(CommandContext<FabricClientCommandSource> c) {
		say(c, "Sending a test notification...");
		Notifier.send("BazaarNotify test", "If you can see this, notifications work.")
			.thenAccept(method -> Chat.info("Test notification result: " + method));
		return 1;
	}

	private static int debug(CommandContext<FabricClientCommandSource> c) {
		BazaarNotifyClient.debug = !BazaarNotifyClient.debug;
		say(c, "Debug " + (BazaarNotifyClient.debug
			? "ON - raw Bazaar chat lines will be printed."
			: "off."));
		return 1;
	}

	private static void say(CommandContext<FabricClientCommandSource> c, String text) {
		c.getSource().sendFeedback(Component.literal(text));
	}
}
