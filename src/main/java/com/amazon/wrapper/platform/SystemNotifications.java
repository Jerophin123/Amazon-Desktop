package com.amazon.wrapper.platform;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.net.URL;
import java.util.Locale;
import javax.imageio.ImageIO;

/**
 * Sends notifications to the Windows system (tray balloon / Action Center).
 * Uses a minimal system tray icon so notifications appear in the system notification area.
 */
public final class SystemNotifications {

    private static final String APP_NAME = "Amazon";
    private static TrayIcon trayIcon;

    /**
     * Show a notification. Uses system tray balloon on Windows so it appears in Action Center.
     * Safe to call from any thread. No in-app dialog.
     */
    public static void show(String title, String body) {
        if (title == null) title = APP_NAME;
        if (body == null) body = "";
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        if (os.startsWith("windows")) {
            showWindows(title, body);
        }
    }

    private static void showWindows(String title, String body) {
        try {
            TrayIcon icon = getOrCreateTrayIcon();
            if (icon != null) {
                icon.displayMessage(title, body, TrayIcon.MessageType.WARNING);
            }
        } catch (Throwable ignored) {
        }
    }

    private static synchronized TrayIcon getOrCreateTrayIcon() {
        if (trayIcon != null) return trayIcon;
        if (!SystemTray.isSupported()) return null;
        try {
            SystemTray tray = SystemTray.getSystemTray();
            Image img = loadTrayIcon();
            if (img == null) img = createTrayImage();
            trayIcon = new TrayIcon(img, APP_NAME);
            trayIcon.setImageAutoSize(true);
            tray.add(trayIcon);
            return trayIcon;
        } catch (Throwable e) {
            return null;
        }
    }

    private static Image loadTrayIcon() {
        try {
            URL url = SystemNotifications.class.getResource("/icons/icon.png");
            if (url == null) url = Thread.currentThread().getContextClassLoader().getResource("icons/icon.png");
            if (url != null) {
                Image img = ImageIO.read(url);
                if (img != null) return img.getScaledInstance(16, 16, Image.SCALE_SMOOTH);
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static Image createTrayImage() {
        int w = 16, h = 16;
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setColor(new Color(0x23, 0x23, 0x23));
        g.fillRect(0, 0, w, h);
        g.setColor(new Color(0xff, 0x98, 0x00));
        g.fillRect(2, 4, 12, 8);
        g.dispose();
        return img;
    }
}
