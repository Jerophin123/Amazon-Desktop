package com.amazon.wrapper;

import javax.swing.*;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.regex.Pattern;

/**
 * Detects user's region from public IP via a single outbound HTTP request to a geolocation API.
 * Used only to choose the initial Amazon region (e.g. Indian IP → amazon.in). No Amazon traffic
 * is intercepted; this is a separate one-off request from the app.
 */
public final class IpRegionDetector {

    /** ip-api.com returns JSON with countryCode. Free, no key; rate limit 45/min. */
    private static final String GEO_URL = "http://ip-api.com/json/?fields=countryCode";
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(5);
    private static final Pattern COUNTRY_CODE = Pattern.compile("\"countryCode\"\\s*:\\s*\"([A-Za-z]{2})\"");

    /**
     * Runs detection on a background thread. When done (or on timeout/error), sets the region
     * in {@code regionManager} and invokes {@code onDone} on the EDT.
     * On failure or unknown country, region is left as default (e.g. US).
     */
    public static void detectThenSetRegion(RegionManager regionManager, Runnable onDone) {
        new Thread(() -> {
            String countryCode = fetchCountryCode();
            String region = countryCode != null ? RegionManager.getRegionForCountryCode(countryCode) : null;
            SwingUtilities.invokeLater(() -> {
                if (region != null) {
                    regionManager.setCurrentRegion(region);
                }
                onDone.run();
            });
        }, "IpRegionDetector").start();
    }

    /**
     * Fetches ISO country code for the current public IP. Returns null on any failure.
     */
    static String fetchCountryCode() {
        try {
            HttpClient client = HttpClient.newBuilder()
                    .connectTimeout(REQUEST_TIMEOUT)
                    .build();
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(GEO_URL))
                    .timeout(REQUEST_TIMEOUT)
                    .GET()
                    .build();
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) return null;
            String body = response.body();
            if (body == null) return null;
            var matcher = COUNTRY_CODE.matcher(body);
            return matcher.find() ? matcher.group(1).toUpperCase() : null;
        } catch (Exception e) {
            return null;
        }
    }
}
