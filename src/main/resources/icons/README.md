# Application icon

The app uses **icon.png** in this folder for the window title bar, taskbar, and system tray.

- **Path:** `src/main/resources/icons/icon.png`
- Any size is fine (e.g. 32×32, 64×64, 128×128); the app scales as needed.
- If the file is missing, a simple default icon is used.

**Windows .exe (jpackage):** For `build-exe.ps1` to set the executable icon, add **icon.ico** (or **app.ico**) in this folder. Convert from your icon.png with a tool (e.g. ImageMagick: `magick icon.png icon.ico`) if needed.

**Note:** Do not use Amazon logos or trademarks. Use a neutral icon for this unofficial wrapper.
