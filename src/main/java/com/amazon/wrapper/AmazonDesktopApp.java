package com.amazon.wrapper;

import me.friwi.jcefmaven.CefAppBuilder;
import me.friwi.jcefmaven.MavenCefAppHandlerAdapter;
import org.cef.CefApp;

import javax.swing.*;
import java.io.File;
import java.util.Locale;

/**
 * Entry point for Amazon Desktop (Unofficial Chromium wrapper).
 * Builds JCEF (CefApp), opens Swing MainFrame with embedded Chromium, registers clean shutdown.
 * Windows only.
 */
public final class AmazonDesktopApp {

    private static final String REQUIRED_OS = "win";
    private static final String MESSAGE_UNSUPPORTED_OS =
            "This application runs only on Windows 10 (22H2+) or Windows 11. Current OS: ";

    public static void main(String[] args) {
        if (!isWindows()) {
            showErrorAndExit(MESSAGE_UNSUPPORTED_OS + System.getProperty("os.name"));
            return;
        }

        CefApp cefApp = buildCefApp();
        if (cefApp == null) {
            showErrorAndExit("Failed to initialize JCEF.");
            return;
        }

        SwingUtilities.invokeLater(() -> {
            BrowserController controller = new BrowserController(cefApp);
            MainFrame frame = new MainFrame(controller);
            frame.setVisible(true);

            registerShutdown(cefApp, controller, frame);
        });
    }

    private static boolean isWindows() {
        String osName = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        return osName.contains(REQUIRED_OS);
    }

    /**
     * Build CefApp using jcefmaven. Natives are downloaded to jcef-bundle on first run.
     * Windowed mode (no OSR) for normal embedding in Swing.
     */
    private static CefApp buildCefApp() {
        try {
            CefAppBuilder builder = new CefAppBuilder();
            builder.setInstallDir(new File("jcef-bundle"));
            builder.getCefSettings().windowless_rendering_enabled = false;
            setCachePath(builder);
            builder.setAppHandler(new MavenCefAppHandlerAdapter() {});
            return builder.build();
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    /** Set a dedicated cache root so CEF does not use the default. */
    private static void setCachePath(CefAppBuilder builder) {
        try {
            File installDir = new File("jcef-bundle");
            File cacheRoot = new File(installDir, "cef-cache").getAbsoluteFile();
            String path = cacheRoot.getAbsolutePath();
            if (builder.getCefSettings().root_cache_path == null || builder.getCefSettings().root_cache_path.isEmpty()) {
                builder.getCefSettings().root_cache_path = path;
            }
        } catch (Exception ignored) {
        }
    }

    private static void registerShutdown(CefApp cefApp, BrowserController controller, MainFrame frame) {
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            try {
                controller.dispose();
                if (cefApp != null) {
                    cefApp.dispose();
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }));

        frame.addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosed(java.awt.event.WindowEvent e) {
                controller.dispose();
                try {
                    if (cefApp != null) cefApp.dispose();
                } catch (Exception ex) {
                    ex.printStackTrace();
                }
                System.exit(0);
            }
        });
    }

    private static void showErrorAndExit(String message) {
        try {
            JOptionPane.showMessageDialog(null, message, "Error", JOptionPane.ERROR_MESSAGE);
        } catch (Exception ignored) {
            System.err.println(message);
        }
        System.exit(1);
    }
}
