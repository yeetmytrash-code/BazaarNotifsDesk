package dev.bazaarnotify.logic;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.Set;

/** Decides which fills deserve a notification. */
public final class WatchList {
	private boolean notifyAll;
	private boolean auto;
	private int armed;
	private final Set<String> items = new LinkedHashSet<>();
	private final List<Order> tracked = new ArrayList<>();

	/** Called when you place an order. Returns true if the order is now being watched. */
	public synchronized boolean onSetup(Order o) {
		boolean track = auto || armed > 0;
		if (armed > 0) armed--;
		if (track) tracked.add(o);
		return track;
	}

	/** Called when an order fills. Returns true if you should be notified. */
	public synchronized boolean onFill(Order o) {
		boolean wasTracked = false;
		Iterator<Order> it = tracked.iterator();
		while (it.hasNext()) {
			Order t = it.next();
			if (t.kind() == o.kind() && t.quantity() == o.quantity() && t.item().equalsIgnoreCase(o.item())) {
				it.remove();
				wasTracked = true;
				break;
			}
		}
		if (wasTracked || notifyAll) return true;
		String name = o.item().toLowerCase(Locale.ROOT);
		for (String f : items) if (name.contains(f)) return true;
		return false;
	}

	public synchronized void armNext(int n) { armed = Math.max(0, armed + n); }
	public synchronized int armed() { return armed; }
	public synchronized void setAuto(boolean v) { auto = v; }
	public synchronized boolean isAuto() { return auto; }
	public synchronized void setAll(boolean v) { notifyAll = v; }
	public synchronized boolean isAll() { return notifyAll; }

	public synchronized String addItem(String text) {
		String n = normalize(text);
		if (n.isEmpty()) return null;
		items.add(n);
		return n;
	}

	/** Removes item filters and tracked orders matching the text. Returns how many were removed. */
	public synchronized int remove(String text) {
		String n = normalize(text);
		if (n.isEmpty()) return 0;
		int removed = 0;
		for (Iterator<String> it = items.iterator(); it.hasNext(); ) {
			String f = it.next();
			if (f.equals(n) || f.contains(n)) { it.remove(); removed++; }
		}
		for (Iterator<Order> it = tracked.iterator(); it.hasNext(); ) {
			if (it.next().item().toLowerCase(Locale.ROOT).contains(n)) { it.remove(); removed++; }
		}
		return removed;
	}

	public synchronized void clear() {
		items.clear();
		tracked.clear();
		armed = 0;
		auto = false;
		notifyAll = false;
	}

	public synchronized List<String> describe() {
		List<String> out = new ArrayList<>();
		out.add("Notify on every fill: " + (notifyAll ? "ON" : "off"));
		out.add("Auto-watch new orders: " + (auto ? "ON" : "off"));
		out.add("Next orders to watch: " + armed);
		out.add("Item filters: " + (items.isEmpty() ? "(none)" : String.join(", ", items)));
		if (tracked.isEmpty()) {
			out.add("Watched orders: (none)");
		} else {
			out.add("Watched orders:");
			for (Order o : tracked) out.add("  " + o.describe());
		}
		return out;
	}

	public synchronized void save(Path file) {
		Properties p = new Properties();
		p.setProperty("all", Boolean.toString(notifyAll));
		p.setProperty("auto", Boolean.toString(auto));
		p.setProperty("items", String.join("|", items));
		try (OutputStream os = Files.newOutputStream(file)) {
			p.store(os, "BazaarNotify settings");
		} catch (IOException ignored) {
			// not worth crashing the game over
		}
	}

	public synchronized void load(Path file) {
		if (!Files.exists(file)) return;
		Properties p = new Properties();
		try (InputStream is = Files.newInputStream(file)) {
			p.load(is);
		} catch (IOException e) {
			return;
		}
		notifyAll = Boolean.parseBoolean(p.getProperty("all", "false"));
		auto = Boolean.parseBoolean(p.getProperty("auto", "false"));
		items.clear();
		for (String s : p.getProperty("items", "").split("\\|")) {
			String n = normalize(s);
			if (!n.isEmpty()) items.add(n);
		}
	}

	private static String normalize(String s) {
		return s == null ? "" : s.strip().toLowerCase(Locale.ROOT);
	}
}
