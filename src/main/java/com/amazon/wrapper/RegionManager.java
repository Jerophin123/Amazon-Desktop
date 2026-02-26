package com.amazon.wrapper;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Maps region identifiers to official Amazon website URLs and ISO country codes to regions.
 * Used for region switching and IP-based region detection (safe URL reload only).
 */
public final class RegionManager {

    // Region codes (display / internal)
    public static final String REGION_US = "US";
    public static final String REGION_UK = "UK";
    public static final String REGION_DE = "DE";
    public static final String REGION_FR = "FR";
    public static final String REGION_IT = "IT";
    public static final String REGION_ES = "ES";
    public static final String REGION_NL = "NL";
    public static final String REGION_PL = "PL";
    public static final String REGION_BE = "BE";
    public static final String REGION_SE = "SE";
    public static final String REGION_TR = "TR";
    public static final String REGION_IN = "IN";
    public static final String REGION_JP = "JP";
    public static final String REGION_CA = "CA";
    public static final String REGION_AU = "AU";
    public static final String REGION_MX = "MX";
    public static final String REGION_BR = "BR";
    public static final String REGION_AE = "AE";
    public static final String REGION_SA = "SA";
    public static final String REGION_SG = "SG";
    public static final String REGION_EG = "EG";

    private static final Map<String, String> REGION_URLS;
    /** ISO 3166-1 alpha-2 country code → region code. Used when IP matches a country. */
    private static final Map<String, String> COUNTRY_TO_REGION;

    static {
        Map<String, String> urls = new LinkedHashMap<>();
        urls.put(REGION_US, "https://www.amazon.com");
        urls.put(REGION_UK, "https://www.amazon.co.uk");
        urls.put(REGION_DE, "https://www.amazon.de");
        urls.put(REGION_FR, "https://www.amazon.fr");
        urls.put(REGION_IT, "https://www.amazon.it");
        urls.put(REGION_ES, "https://www.amazon.es");
        urls.put(REGION_NL, "https://www.amazon.nl");
        urls.put(REGION_PL, "https://www.amazon.pl");
        urls.put(REGION_BE, "https://www.amazon.com.be");
        urls.put(REGION_SE, "https://www.amazon.se");
        urls.put(REGION_TR, "https://www.amazon.com.tr");
        urls.put(REGION_IN, "https://www.amazon.in");
        urls.put(REGION_JP, "https://www.amazon.co.jp");
        urls.put(REGION_CA, "https://www.amazon.ca");
        urls.put(REGION_AU, "https://www.amazon.com.au");
        urls.put(REGION_MX, "https://www.amazon.com.mx");
        urls.put(REGION_BR, "https://www.amazon.com.br");
        urls.put(REGION_AE, "https://www.amazon.ae");
        urls.put(REGION_SA, "https://www.amazon.sa");
        urls.put(REGION_SG, "https://www.amazon.sg");
        urls.put(REGION_EG, "https://www.amazon.eg");
        REGION_URLS = Collections.unmodifiableMap(urls);

        // Country code (ISO 3166-1 alpha-2) → region code. If IP matches e.g. India → IN (amazon.in).
        Map<String, String> c2r = new LinkedHashMap<>();
        c2r.put("US", REGION_US);
        c2r.put("GB", REGION_UK);
        c2r.put("DE", REGION_DE);
        c2r.put("FR", REGION_FR);
        c2r.put("IT", REGION_IT);
        c2r.put("ES", REGION_ES);
        c2r.put("NL", REGION_NL);
        c2r.put("PL", REGION_PL);
        c2r.put("BE", REGION_BE);
        c2r.put("SE", REGION_SE);
        c2r.put("TR", REGION_TR);
        c2r.put("IN", REGION_IN);
        c2r.put("JP", REGION_JP);
        c2r.put("CA", REGION_CA);
        c2r.put("AU", REGION_AU);
        c2r.put("MX", REGION_MX);
        c2r.put("BR", REGION_BR);
        c2r.put("AE", REGION_AE);
        c2r.put("SA", REGION_SA);
        c2r.put("SG", REGION_SG);
        c2r.put("EG", REGION_EG);
        // Extra European / other countries that typically use a nearby Amazon site
        c2r.put("AT", REGION_DE);
        c2r.put("CH", REGION_DE);
        c2r.put("IE", REGION_UK);
        c2r.put("PT", REGION_ES);
        c2r.put("GR", REGION_IT);
        c2r.put("RO", REGION_DE);
        c2r.put("CZ", REGION_DE);
        c2r.put("HU", REGION_DE);
        c2r.put("SK", REGION_DE);
        c2r.put("DK", REGION_DE);
        c2r.put("NO", REGION_DE);
        c2r.put("FI", REGION_DE);
        c2r.put("LU", REGION_DE);
        c2r.put("HK", REGION_SG);
        c2r.put("MY", REGION_SG);
        c2r.put("TH", REGION_SG);
        c2r.put("PH", REGION_SG);
        c2r.put("ID", REGION_SG);
        c2r.put("NZ", REGION_AU);
        c2r.put("ZA", REGION_UK);
        c2r.put("NG", REGION_UK);
        c2r.put("KE", REGION_UK);
        c2r.put("QA", REGION_AE);
        c2r.put("KW", REGION_AE);
        c2r.put("BH", REGION_AE);
        c2r.put("OM", REGION_AE);
        c2r.put("JO", REGION_AE);
        c2r.put("IL", REGION_DE);
        c2r.put("CL", REGION_BR);
        c2r.put("CO", REGION_MX);
        c2r.put("AR", REGION_BR);
        c2r.put("PE", REGION_MX);
        COUNTRY_TO_REGION = Collections.unmodifiableMap(c2r);
    }

    private String currentRegion;

    public RegionManager() {
        this.currentRegion = REGION_US;
    }

    /**
     * Returns the Amazon region code that best matches the given ISO country code (from IP geolocation).
     * For example: "IN" → REGION_IN (amazon.in), "GB" → REGION_UK (amazon.co.uk).
     *
     * @param countryCode ISO 3166-1 alpha-2 (e.g. "IN", "US", "GB")
     * @return region code, or null if no mapping (caller should use default, e.g. US)
     */
    public static String getRegionForCountryCode(String countryCode) {
        if (countryCode == null || countryCode.length() != 2) return null;
        String upper = countryCode.toUpperCase();
        return COUNTRY_TO_REGION.get(upper);
    }

    public String getUrlForRegion(String region) {
        return REGION_URLS.get(region);
    }

    public String getCurrentUrl() {
        return REGION_URLS.get(currentRegion);
    }

    public String getCurrentRegion() {
        return currentRegion;
    }

    public boolean setCurrentRegion(String region) {
        if (!REGION_URLS.containsKey(region)) {
            return false;
        }
        this.currentRegion = region;
        return true;
    }

    /**
     * Set current region from IP-derived country code. If mapping exists (e.g. IN → India),
     * sets that region and returns true; otherwise leaves region unchanged and returns false.
     */
    public boolean setRegionFromCountryCode(String countryCode) {
        String region = getRegionForCountryCode(countryCode);
        if (region == null) return false;
        this.currentRegion = region;
        return true;
    }

    public static String[] getSupportedRegions() {
        return REGION_URLS.keySet().toArray(new String[0]);
    }
}
