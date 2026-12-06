package dev.bazaarnotify.logic;

/** One Bazaar order as seen in chat. */
public record Order(Kind kind, int quantity, String item) {
	public enum Kind { BUY, SELL }

	public String describe() {
		return (kind == Kind.BUY ? "Buy order" : "Sell offer") + ": " + quantity + "x " + item;
	}
}
