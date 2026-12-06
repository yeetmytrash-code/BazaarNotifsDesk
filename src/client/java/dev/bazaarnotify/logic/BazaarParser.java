package dev.bazaarnotify.logic;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Turns raw chat lines into Bazaar events. The patterns are deliberately lenient. */
public final class BazaarParser {
	public enum Type { SETUP, FILL }

	public record Parsed(Type type, Order order) {}

	private static final int CI = Pattern.CASE_INSENSITIVE;

	// [Bazaar] Your Buy Order for 64x Enchanted Diamond was filled!
	private static final Pattern FILL = Pattern.compile(
		"^\\[Bazaar\\]\\s+Your\\s+(Buy Order|Sell Offer)\\s+for\\s+([\\d,]+)x\\s+(.+?)\\s+(?:was|has been|have been)\\s+filled\\b.*$", CI);

	// [Bazaar] Buy Order Setup! 64x Enchanted Diamond for 12,345 coins.
	private static final Pattern SETUP = Pattern.compile(
		"^\\[Bazaar\\]\\s+(Buy Order|Sell Offer)\\s+Setup!\\s+([\\d,]+)x\\s+(.+?)\\s+for\\s+[\\d,.]+\\s+coins?\\b.*$", CI);

	private BazaarParser() {}

	/** Removes section-sign colour codes and surrounding whitespace. */
	public static String clean(String raw) {
		if (raw == null) return "";
		return raw.replaceAll("\u00a7.", "").strip();
	}

	public static Parsed parse(String raw) {
		String line = clean(raw);
		Matcher m = FILL.matcher(line);
		if (m.matches()) return build(Type.FILL, m);
		m = SETUP.matcher(line);
		if (m.matches()) return build(Type.SETUP, m);
		return null;
	}

	private static Parsed build(Type type, Matcher m) {
		int qty;
		try {
			qty = Integer.parseInt(m.group(2).replace(",", ""));
		} catch (NumberFormatException e) {
			return null;
		}
		Order.Kind kind = m.group(1).toLowerCase().startsWith("buy") ? Order.Kind.BUY : Order.Kind.SELL;
		return new Parsed(type, new Order(kind, qty, m.group(3).strip()));
	}
}
