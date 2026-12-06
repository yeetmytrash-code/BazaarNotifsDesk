package dev.bazaarnotify;

import java.awt.GraphicsEnvironment;
import java.awt.Image;
import java.awt.SystemTray;
import java.awt.TrayIcon;
import java.awt.image.BufferedImage;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/** Sends operating-system notifications. Pure JDK, no Minecraft classes. */
public final class Notifier {
	private static final ExecutorService EXEC = Executors.newSingleThreadExecutor(r -> {
		Thread t = new Thread(r, "BazaarNotify-notifier");
		t.setDaemon(true);
		return t;
	});

	private Notifier() {}

	/** Sends a notification off-thread. The future completes with the method that worked, or "none". */
	public static CompletableFuture<String> send(String title, String body) {
		return CompletableFuture.supplyAsync(() -> sendNow(title, body), EXEC);
	}

	private static String sendNow(String title, String body) {
		String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
		try {
			if (os.contains("win")) {
				if (windowsToast(title, body)) return "Windows toast";
			} else if (os.contains("mac")) {
				if (run(List.of("osascript", "-e",
					"display notification \"" + appleEscape(body) + "\" with title \"" + appleEscape(title) + "\""))) {
					return "macOS notification";
				}
			} else if (run(List.of("notify-send", title, body))) {
				return "notify-send";
			}
		} catch (Throwable ignored) {
			// fall through to the next method
		}
		try {
			if (trayBalloon(title, body)) return "system tray balloon";
		} catch (Throwable ignored) {
			// nothing else to try
		}
		return "none";
	}

	// ---- Windows toast via Windows PowerShell (present on every Windows 10/11 install) ----
	private static boolean windowsToast(String title, String body) throws Exception {
		String script = String.join("\n",
			"$ErrorActionPreference = 'Stop'",
			"[Windows.UI.Notifications.ToastNotificationManager, Windows.UI.Notifications, ContentType = WindowsRuntime] | Out-Null",
			"[Windows.Data.Xml.Dom.XmlDocument, Windows.Data.Xml.Dom.XmlDocument, ContentType = WindowsRuntime] | Out-Null",
			"$xml = New-Object Windows.Data.Xml.Dom.XmlDocument",
			"$xml.LoadXml('<toast><visual><binding template=\"ToastGeneric\"><text>" + psQuote(xmlEscape(title))
				+ "</text><text>" + psQuote(xmlEscape(body)) + "</text></binding></visual></toast>')",
			"$toast = [Windows.UI.Notifications.ToastNotification]::new($xml)",
			"$appId = '{1AC14E77-02E7-4E5D-B744-2EB1AE5198B7}\\WindowsPowerShell\\v1.0\\powershell.exe'",
			"[Windows.UI.Notifications.ToastNotificationManager]::CreateToastNotifier($appId).Show($toast)");
		String encoded = Base64.getEncoder().encodeToString(script.getBytes(StandardCharsets.UTF_16LE));
		return run(List.of("powershell.exe", "-NoProfile", "-NonInteractive", "-ExecutionPolicy", "Bypass",
			"-EncodedCommand", encoded));
	}

	// ---- Fallback: Java tray balloon ----
	private static boolean trayBalloon(String title, String body) throws Exception {
		if (GraphicsEnvironment.isHeadless() || !SystemTray.isSupported()) return false;
		BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		for (int x = 0; x < 16; x++) for (int y = 0; y < 16; y++) img.setRGB(x, y, 0xFFE0A030);
		TrayIcon icon = new TrayIcon((Image) img, "BazaarNotify");
		icon.setImageAutoSize(true);
		SystemTray tray = SystemTray.getSystemTray();
		tray.add(icon);
		icon.displayMessage(title, body, TrayIcon.MessageType.INFO);
		Thread cleanup = new Thread(() -> {
			try { Thread.sleep(10_000); } catch (InterruptedException ignored) { }
			tray.remove(icon);
		}, "BazaarNotify-tray-cleanup");
		cleanup.setDaemon(true);
		cleanup.start();
		return true;
	}

	private static boolean run(List<String> cmd) throws Exception {
		Process p = new ProcessBuilder(cmd)
			.redirectErrorStream(true)
			.redirectOutput(ProcessBuilder.Redirect.DISCARD)
			.start();
		if (!p.waitFor(20, TimeUnit.SECONDS)) {
			p.destroyForcibly();
			return false;
		}
		return p.exitValue() == 0;
	}

	private static String xmlEscape(String s) {
		return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
			.replace("\"", "&quot;").replace("'", "&apos;");
	}

	/** Escapes for use inside a single-quoted PowerShell string. */
	private static String psQuote(String s) {
		return s.replace("'", "''");
	}

	private static String appleEscape(String s) {
		return s.replace("\\", "\\\\").replace("\"", "\\\"");
	}
}
