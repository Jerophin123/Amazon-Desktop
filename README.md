# Amazon Desktop (Unofficial Wrapper)

**This is a desktop application — not a website.**

The Amazon website is **embedded in a standalone desktop app** here. You run it on your computer like any other application (e.g. Slack or VS Code). You do **not** use it in a web browser; you launch the app and use Amazon’s sites inside the app window.

---

## What this app is

- A **desktop application** that embeds Amazon regional sites (amazon.com, amazon.co.uk, amazon.in, amazon.de, amazon.fr, and many more) using **JCEF (Chromium)**. Same experience as the web, but in a native window.
- **Unofficial** — not made or endorsed by Amazon. Use at your own risk. Not affiliated with Amazon.com, Inc. Use of Amazon’s websites is subject to Amazon’s terms of service and policies.
- **Windows only** (10 22H2+ and 11). No JavaScript/CSS injection, no DOM access, no credential handling.
- **Region from IP:** On startup the app detects your region from your public IP (one outbound HTTP request to a geolocation API). If you’re in India it opens Amazon India (amazon.in); in the UK → amazon.co.uk; etc. You can override via the Region dropdown.

- **Target OS:** Windows 10 (22H2+) and Windows 11  
- **Java:** OpenJDK 17+ (LTS; 21 recommended)  
- **UI:** Swing + JCEF (windowed rendering)  
- **Build:** Apache Maven  
- **Title bar:** Follows system light/dark theme (DWM).

---

## Architecture (High-Level)

```
┌─────────────────────────────────────────────────────────────────┐
│  AmazonDesktopApp (entry point)                                  │
│  - Validates Windows OS → exit if not Windows                    │
│  - Builds CefApp (jcef-bundle, cache path) → EDT launch           │
└───────────────────────────────┬─────────────────────────────────┘
                                │
┌───────────────────────────────▼─────────────────────────────────┐
│  MainFrame (Swing JFrame)                                         │
│  - Placeholder "Detecting your region…" → IP geo → title bar,   │
│    create browser, swap placeholder, load initial URL            │
│  - Region dropdown: all supported Amazon regions (safe reload)   │
└───────────────────────────────┬─────────────────────────────────┘
                                │
┌───────────────────────────────▼─────────────────────────────────┐
│  BrowserController                                                │
│  - CefClient + CefBrowser (createBrowserWhenReady)               │
│  - RegionManager → getCurrentUrl(), switchRegion()                │
│  - loadUrl() / loadInitialUrl(); onLoadError callback            │
└───────────────────────────────┬─────────────────────────────────┘
        │                       │
        ▼                       ▼
┌─────────────────────┐     ┌─────────────────────────────┐
│ RegionManager       │     │ win32/WindowsTitleBarTheme  │
│ IpRegionDetector    │     │ JNA + DWM + registry theme │
│ (IP→country→region)  │     └─────────────────────────────┘
└─────────────────────┘
```

**Lifecycle:** OS check → build CefApp → MainFrame visible → windowOpened: detect region from IP (e.g. IN → amazon.in), apply title bar, create browser, load that region → user can change region via dropdown. On close: controller.dispose(), CefApp.dispose(), System.exit(0).

---

## Project layout

```
D:\Amazon\
├── pom.xml
├── README.md
└── src/main/java/com/amazon/wrapper/
    ├── AmazonDesktopApp.java   # Entry point, CefApp build, shutdown
    ├── MainFrame.java          # Swing frame, placeholder, region bar
    ├── BrowserController.java  # JCEF browser, region switching
    ├── RegionManager.java      # Region → URL mapping, country→region for IP
    ├── IpRegionDetector.java   # One HTTP request to geo API for initial region
    └── win32/
        └── WindowsTitleBarTheme.java   # DWM title bar (system theme)
```

---

## Build Instructions

**Prerequisites:** **OpenJDK 17+** (or 21), Apache Maven 3.6+. If you see `release version X not supported`, install a matching JDK and set `JAVA_HOME`.

```bash
mvn clean package
```

- Compiles and runs tests (if any).
- Produces:
  - `target/amazon-jcef-wrapper-1.0.0-SNAPSHOT.jar` (application JAR).
  - `target/amazon-jcef-wrapper-1.0.0-SNAPSHOT-shaded.jar` (fat JAR, created by shade plugin on `mvn package`).
  - Optional assembly: `mvn assembly:single` → `target/amazon-jcef-wrapper-1.0.0-SNAPSHOT-standalone.jar`

---

## Run Instructions

**Option A – Maven (recommended):** JVM options are preconfigured.

```bash
mvn exec:java
```

**Option B – Fat JAR:** After `mvn clean package`, run the shaded JAR with required JVM options:

```bash
java --add-opens=java.desktop/java.awt.peer=ALL-UNNAMED --add-opens=java.desktop/sun.awt=ALL-UNNAMED --add-opens=java.desktop/sun.lwawt=ALL-UNNAMED -jar target/amazon-jcef-wrapper-1.0.0-SNAPSHOT-shaded.jar
```

On Windows (cmd) use `^` at end of line for line continuation; in PowerShell use `` ` ``.

**First run:** JCEF (jcefmaven) may download native binaries on first start; ensure network access and sufficient disk space.

---

## How JCEF Binaries Are Provided at Runtime

- **Default:** The project uses **jcefmaven** (`me.friwi:jcefmaven`). On first run, it downloads and extracts the required JCEF native libraries for your platform (e.g. Windows x64) into a local directory (e.g. `jcef-bundle`). No manual install is needed.
- **Alternative (external JCEF):** If you build or obtain JCEF binaries yourself, set `builder.setInstallDir(new File("path/to/jcef"))` in `AmazonDesktopApp.buildCefApp()` before `builder.build()`.

---

## System notifications

- Load errors are sent to the **Windows system notification area** (tray balloon / Action Center), not as in-app dialogs, so the window stays clean.
- A minimal tray icon is used only to deliver these notifications.

## Known Limitations

- **Windows only.** Non-Windows OS will show an error and exit.
- **Title bar dark mode** uses `DWMWA_USE_IMMERSIVE_DARK_MODE`; behavior and support may vary on Windows 10 vs Windows 11. If the DWM call fails, the app continues with the default title bar (safe no-op).
- **HWND for title bar** is obtained via User32 EnumWindows + window title (same approach as Vercel Desktop). If the call fails, title bar customization is skipped without crashing.
- **High-DPI:** Behavior should follow system scaling; if issues appear, test with different DPI settings and document any workarounds.
- **No installer:** MVP is a standalone JAR; users run via `java -jar` or `mvn exec:java`.

---

## Testing Checklist

- [ ] **Maven build:** `mvn clean package` succeeds.
- [ ] **Launch on Windows 10/11:** App starts without crash.
- [ ] **Amazon loads:** Default page (Amazon US) loads normally.
- [ ] **Region switching:** US / UK / IN buttons reload the correct Amazon domain (amazon.com, amazon.co.uk, amazon.in).
- [ ] **Title bar:** Customization applies or safely no-ops (no crash).
- [ ] **No injection:** No JavaScript/CSS injection, no DOM access, no User-Agent spoofing (manual/code review).
- [ ] **Disclaimer:** Shown in README and/or UI as required.
- [ ] **Shutdown:** Closing the window does not cause JVM or native crashes; `CefApp.dispose()` is called.
- [ ] **High-DPI:** Quick check on high-DPI display that layout and browser scale reasonably.

---

## Compliance and Security Notes

- **No JavaScript or CSS injection** — not implemented; no code path injects or modifies page content.
- **No DOM access, scraping, automation, or request interception** — not implemented.
- **No User-Agent spoofing** — default Chromium User-Agent is used.
- **No credential interception or storage** — no keylogging, no storage of passwords or tokens.
- **No Amazon branding or logos** — window title is generic (“Amazon (Unofficial Wrapper)”); no use of Amazon trademarks in the app branding.
- **No telemetry, analytics, or background network calls** — only the embedded browser’s normal traffic to the sites the user visits (e.g. Amazon). One optional outbound HTTP request at startup is made to a public geolocation API (ip-api.com) solely to choose the initial Amazon region from your IP; no Amazon traffic is involved.

If a requested feature would violate these constraints or Amazon’s ToS, it is not implemented and the reason is documented.

---

## License and Disclaimer

This project is for educational/development use. Amazon and related marks are trademarks of Amazon.com, Inc. or its affiliates. This application is unofficial and not affiliated with Amazon. Use of Amazon’s sites is subject to Amazon’s terms of service and privacy policy.
