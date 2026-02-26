package com.amazon.wrapper;

import org.cef.CefApp;
import org.cef.CefClient;
import org.cef.browser.CefBrowser;
import org.cef.callback.CefMenuModel;
import org.cef.handler.CefContextMenuHandlerAdapter;
import org.cef.handler.CefLoadHandler;

import javax.swing.*;
import java.awt.*;

/**
 * Owns CefClient and CefBrowser. Loads Amazon regional URLs, exposes region switching.
 * No JavaScript/CSS injection, no DOM access, no credential handling.
 */
public final class BrowserController {

    private final CefApp cefApp;
    private final CefClient client;
    private final RegionManager regionManager;
    private CefBrowser browser;

    private Runnable onLoadError;

    public BrowserController(CefApp cefApp) {
        this.cefApp = cefApp;
        this.client = cefApp.createClient();
        this.regionManager = new RegionManager();

        // Right-click menu: keep only Back and Forward; remove Print and View page source.
        client.addContextMenuHandler(new CefContextMenuHandlerAdapter() {
            @Override
            public void onBeforeContextMenu(org.cef.browser.CefBrowser browser, org.cef.browser.CefFrame frame,
                    org.cef.callback.CefContextMenuParams params, CefMenuModel model) {
                // CEF menu IDs: 131 = Print, 132 = View page source
                model.remove(131);  // Print
                model.remove(132);  // View page source
            }
        });

        client.addLoadHandler(new CefLoadHandler() {
            @Override
            public void onLoadingStateChange(CefBrowser cefBrowser, boolean isLoading, boolean canGoBack, boolean canGoForward) {
            }

            @Override
            public void onLoadStart(CefBrowser cefBrowser, org.cef.browser.CefFrame frame, org.cef.network.CefRequest.TransitionType transitionType) {
            }

            @Override
            public void onLoadEnd(CefBrowser cefBrowser, org.cef.browser.CefFrame frame, int httpStatusCode) {
                // Hide scrollbars visually; mouse wheel and touch scrolling still work.
                if (frame.isMain()) {
                    String css = "html, body, * { scrollbar-width: none; } "
                            + "html::-webkit-scrollbar, body::-webkit-scrollbar, *::-webkit-scrollbar { width: 0; height: 0; display: none; }";
                    String js = "(function(){ var s = document.createElement('style'); s.textContent = \"" + css.replace("\"", "\\\"") + "\"; (document.head || document.documentElement).appendChild(s); })();";
                    frame.executeJavaScript(js, frame.getURL(), 0);
                }
            }

            @Override
            public void onLoadError(CefBrowser cefBrowser, org.cef.browser.CefFrame frame, CefLoadHandler.ErrorCode errorCode, String errorText, String failedUrl) {
                runOnEdt(() -> {
                    if (onLoadError != null) onLoadError.run();
                });
            }
        });
    }

    /**
     * Create the embedded browser. Call once on the EDT after the main frame is visible.
     */
    public void createBrowserWhenReady() {
        if (browser != null) return;
        String startUrl = regionManager.getCurrentUrl();
        browser = client.createBrowser(startUrl, false, false);
    }

    private static void runOnEdt(Runnable r) {
        if (SwingUtilities.isEventDispatchThread()) {
            r.run();
        } else {
            SwingUtilities.invokeLater(r);
        }
    }

    public Component getBrowserComponent() {
        return browser == null ? null : browser.getUIComponent();
    }

    public void setOnLoadError(Runnable onLoadError) {
        this.onLoadError = onLoadError;
    }

    /**
     * Detects region from current IP (one outbound HTTP request to a geolocation API).
     * When done (or on timeout), sets the matching Amazon region (e.g. Indian IP → India)
     * and runs {@code onDone} on the EDT. On failure, region stays default (e.g. US).
     */
    public void detectRegionFromIpThen(Runnable onDone) {
        IpRegionDetector.detectThenSetRegion(regionManager, onDone);
    }

    /** Load initial URL (current region, e.g. IP-detected or default US). */
    public void loadInitialUrl() {
        if (browser != null) browser.loadURL(regionManager.getCurrentUrl());
    }

    /** Load a URL. Only HTTPS recommended. */
    public void loadUrl(String url) {
        if (browser != null && url != null && (url.startsWith("http://") || url.startsWith("https://"))) {
            browser.loadURL(url);
        }
    }

    /** Switch region and reload. Safe URL change only. */
    public void switchRegion(String region) {
        if (!regionManager.setCurrentRegion(region)) return;
        String url = regionManager.getCurrentUrl();
        if (browser != null) browser.loadURL(url);
    }

    public void reload() {
        if (browser != null) browser.reload();
    }

    public String getCurrentRegion() {
        return regionManager.getCurrentRegion();
    }

    public String getCurrentUrl() {
        return regionManager.getCurrentUrl();
    }

    public void dispose() {
        client.dispose();
    }
}
