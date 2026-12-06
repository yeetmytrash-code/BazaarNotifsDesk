import dev.bazaarnotify.logic.*;
import java.nio.file.*;

public class LogicTests {
	static int failures = 0;

	static void check(boolean ok, String name) {
		System.out.println((ok ? "PASS " : "FAIL ") + name);
		if (!ok) failures++;
	}

	public static void main(String[] a) throws Exception {
		var plain = BazaarParser.parse("[Bazaar] Your Buy Order for 1,280x Enchanted Diamond was filled!");
		check(plain != null && plain.type() == BazaarParser.Type.FILL, "fill line parses as FILL");
		check(plain != null && plain.order().quantity() == 1280, "quantity with comma");
		check(plain != null && plain.order().item().equals("Enchanted Diamond"), "item name");
		check(plain != null && plain.order().kind() == Order.Kind.BUY, "buy kind");

		var sell = BazaarParser.parse("[Bazaar] Your Sell Offer for 64x Enchanted Hay Bale was filled!");
		check(sell != null && sell.order().kind() == Order.Kind.SELL, "sell offer fill");

		var setup = BazaarParser.parse("[Bazaar] Buy Order Setup! 64x Enchanted Diamond for 12,345.6 coins.");
		check(setup != null && setup.type() == BazaarParser.Type.SETUP, "setup line parses");
		check(setup != null && setup.order().item().equals("Enchanted Diamond"), "setup item");

		check(BazaarParser.parse("[Bazaar] Claimed 64x Wheat worth 100 coins!") == null, "claim line ignored");
		check(BazaarParser.parse("<Bob> [Bazaar] Your Buy Order for 1x X was filled!") == null, "player chat ignored");
		check(BazaarParser.parse(null) == null, "null safe");

		Order diamond = new Order(Order.Kind.BUY, 64, "Enchanted Diamond");

		WatchList w = new WatchList();
		check(!w.onFill(diamond), "nothing watched -> no notify");

		w.armNext(1);
		check(w.onSetup(diamond), "armed next order is tracked");
		check(!w.onSetup(new Order(Order.Kind.BUY, 5, "Coal")), "second order not tracked");
		check(w.onFill(diamond), "tracked order notifies");
		check(!w.onFill(diamond), "tracked order only notifies once");

		w = new WatchList();
		w.addItem("diam");
		check(w.onFill(diamond), "partial item filter matches");
		check(w.onFill(diamond), "item filter keeps matching");
		check(!w.onFill(new Order(Order.Kind.BUY, 1, "Coal")), "other items ignored");
		check(w.remove("diam") == 1, "remove filter");
		check(!w.onFill(diamond), "removed filter stops matching");

		w = new WatchList();
		w.setAuto(true);
		check(w.onSetup(diamond), "auto tracks every order");
		check(w.onFill(diamond), "auto order notifies");

		w = new WatchList();
		w.setAll(true);
		check(w.onFill(new Order(Order.Kind.SELL, 1, "Anything")), "notify-all");

		w = new WatchList();
		w.addItem("Coal"); w.setAuto(true);
		Path tmp = Files.createTempFile("bzn", ".properties");
		w.save(tmp);
		WatchList w2 = new WatchList();
		w2.load(tmp);
		check(w2.isAuto() && w2.onFill(new Order(Order.Kind.BUY, 1, "Coal")), "save/load round trip");
		w.clear();
		check(!w.isAuto() && !w.onFill(new Order(Order.Kind.BUY, 1, "Coal")), "clear resets everything");

		System.out.println(failures == 0 ? "ALL TESTS PASSED" : failures + " FAILURE(S)");
		System.exit(failures == 0 ? 0 : 1);
	}
}
