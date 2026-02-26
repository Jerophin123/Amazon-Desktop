package com.amazon.wrapper;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.image.BufferedImage;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;

/**
 * Swing JFrame with JCEF browser only. No toolbars or region bar; pure embedded content.
 * Initial region is detected from IP (e.g. Indian IP → Amazon India). Title bar follows system theme on Windows (DWM).
 */
public final class MainFrame extends JFrame {

    private static final String TITLE = "Amazon";
    private static final int DEFAULT_WIDTH = 1200;
    private static final int DEFAULT_HEIGHT = 800;

    private final BrowserController controller;
    private final JPanel placeholder;

    public MainFrame(BrowserController controller) {
        this.controller = controller;
        setTitle(TITLE);
        setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        setMinimumSize(new Dimension(400, 300));
        setSize(DEFAULT_WIDTH, DEFAULT_HEIGHT);

        Color edgeColor = new Color(0x1a, 0x1a, 0x1a);
        getContentPane().setBackground(edgeColor);
        getContentPane().setLayout(new BorderLayout(0, 0));
        if (getContentPane() instanceof JComponent) ((JComponent) getContentPane()).setBorder(null);
        getRootPane().setBackground(edgeColor);
        getRootPane().setBorder(null);
        setBackground(edgeColor);
        setAppIcon();

        placeholder = new JPanel();
        placeholder.setBackground(edgeColor);
        placeholder.setLayout(new BorderLayout());
        JLabel loading = new JLabel("Detecting your region…", SwingConstants.CENTER);
        loading.setForeground(Color.GRAY);
        placeholder.add(loading, BorderLayout.CENTER);
        getContentPane().add(placeholder, BorderLayout.CENTER);

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowOpened(WindowEvent e) {
                setAppIcon();
                com.amazon.wrapper.win32.WindowsTitleBarTheme.applySystemTheme(MainFrame.this);
                // Detect region from IP (e.g. Indian IP → amazon.in), then create browser and load
                controller.detectRegionFromIpThen(() -> {
                    controller.createBrowserWhenReady();
                    Component browserComponent = controller.getBrowserComponent();
                    if (browserComponent != null) {
                        getContentPane().removeAll();
                        getContentPane().add(browserComponent, BorderLayout.CENTER);
                        browserComponent.setBackground(edgeColor);
                        revalidate();
                        repaint();
                        controller.loadInitialUrl();
                    }
                });
            }
        });

        controller.setOnLoadError(() -> {
            String msg = "The page could not be loaded. Check your connection.";
            com.amazon.wrapper.platform.SystemNotifications.show(TITLE, msg);
        });
    }

    /** Loads icon from src/main/resources/icons/icon.png and sets it on the frame and taskbar. */
    private void setAppIcon() {
        URL url = getClass().getResource("/icons/icon.png");
        if (url == null) url = Thread.currentThread().getContextClassLoader().getResource("icons/icon.png");
        if (url != null) {
            try {
                BufferedImage img = ImageIO.read(url);
                if (img != null) {
                    int[] sizes = { 16, 32, 48, 64, 128 };
                    List<Image> icons = new ArrayList<>();
                    for (int size : sizes) {
                        if (size <= Math.max(img.getWidth(), img.getHeight()) || img.getWidth() <= 128) {
                            Image scaled = img.getScaledInstance(size, size, Image.SCALE_SMOOTH);
                            icons.add(scaled);
                        }
                    }
                    if (icons.isEmpty()) icons.add(img);
                    setIconImages(icons);
                }
            } catch (Exception ignored) {
            }
        }
        if (getIconImages() == null || getIconImages().isEmpty()) {
            setIconImage(createDefaultIcon());
        }
    }

    private static Image createDefaultIcon() {
        int w = 32, h = 32;
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setColor(new Color(0x23, 0x23, 0x23));
        g.fillRoundRect(0, 0, w, h, 6, 6);
        g.setColor(new Color(0xff, 0x98, 0x00));
        g.fillRoundRect(4, 4, w - 8, h - 8, 4, 4);
        g.dispose();
        return img;
    }
}
