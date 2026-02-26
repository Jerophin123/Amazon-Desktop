package com.amazon.wrapper.win32;

import com.sun.jna.Native;
import com.sun.jna.Pointer;
import com.sun.jna.platform.win32.Advapi32Util;
import com.sun.jna.platform.win32.WinDef;
import com.sun.jna.platform.win32.WinReg;
import com.sun.jna.ptr.IntByReference;
import com.sun.jna.win32.W32APIOptions;

import java.awt.Window;

/**
 * Sets the native Windows (DWM) title bar to dark or light to match system theme.
 * Uses DWMWA_USE_IMMERSIVE_DARK_MODE. No-op on non-Windows or if native calls fail.
 */
public final class WindowsTitleBarTheme {

    private static final int DWMWA_USE_IMMERSIVE_DARK_MODE = 20;
    private static final int SWP_NOMOVE = 0x0002;
    private static final int SWP_NOSIZE = 0x0001;
    private static final int SWP_NOZORDER = 0x0004;
    private static final int SWP_FRAMECHANGED = 0x0020;

    /**
     * Apply system theme to the window's title bar. Call after the window is displayed
     * (e.g. from WindowListener.windowOpened or after setVisible(true)).
     */
    public static void applySystemTheme(Window window) {
        if (!isWindows()) return;
        WinDef.HWND hwnd = getHwnd(window);
        if (hwnd == null) return;
        boolean useDark = isSystemUsingDarkMode();
        setTitleBarDarkMode(hwnd, useDark);
    }

    private static boolean isWindows() {
        String os = System.getProperty("os.name", "");
        return os.toLowerCase().startsWith("windows");
    }

    private static boolean isSystemUsingDarkMode() {
        try {
            if (!Advapi32Util.registryKeyExists(WinReg.HKEY_CURRENT_USER,
                    "Software\\Microsoft\\Windows\\CurrentVersion\\Themes\\Personalize"))
                return false;
            Integer v = Advapi32Util.registryGetIntValue(WinReg.HKEY_CURRENT_USER,
                    "Software\\Microsoft\\Windows\\CurrentVersion\\Themes\\Personalize",
                    "AppsUseLightTheme");
            return v != null && v == 0;
        } catch (Throwable t) {
            return false;
        }
    }

    private static void setTitleBarDarkMode(WinDef.HWND hwnd, boolean useDark) {
        try {
            IntByReference value = new IntByReference(useDark ? 1 : 0);
            int hr = Dwmapi.INSTANCE.DwmSetWindowAttribute(hwnd, DWMWA_USE_IMMERSIVE_DARK_MODE, value.getPointer(), 4);
            if (hr == 0) {
                User32.INSTANCE.SetWindowPos(hwnd, null, 0, 0, 0, 0,
                        SWP_NOMOVE | SWP_NOSIZE | SWP_NOZORDER | SWP_FRAMECHANGED);
            }
        } catch (Throwable t) {
            // ignore
        }
    }

    private static WinDef.HWND getHwnd(Window window) {
        String title = window instanceof javax.swing.JFrame ? ((javax.swing.JFrame) window).getTitle() : "";
        if (title == null) title = "";
        long ourPid = ProcessHandle.current().pid();
        final long pid = ourPid;
        final String searchTitle = title;
        final WinDef.HWND[] found = { null };
        User32.INSTANCE.EnumWindows((hWnd, data) -> {
            IntByReference pidRef = new IntByReference();
            User32.INSTANCE.GetWindowThreadProcessId(hWnd, pidRef);
            if (pidRef.getValue() != pid) return true;
            char[] buf = new char[256];
            User32.INSTANCE.GetWindowText(hWnd, buf, 256);
            String wndTitle = new String(buf).trim();
            if (searchTitle.isEmpty() || wndTitle.equals(searchTitle)) {
                found[0] = hWnd;
                return false;
            }
            return true;
        }, null);
        return found[0];
    }

    interface Dwmapi extends com.sun.jna.Library {
        Dwmapi INSTANCE = Native.load("dwmapi", Dwmapi.class);
        int DwmSetWindowAttribute(WinDef.HWND hwnd, int dwAttribute, Pointer pvAttribute, int cbAttribute);
    }

    interface User32 extends com.sun.jna.Library {
        User32 INSTANCE = Native.load("user32", User32.class, W32APIOptions.UNICODE_OPTIONS);
        boolean EnumWindows(WNDENUMPROC lpEnumFunc, Pointer data);
        int GetWindowThreadProcessId(WinDef.HWND hWnd, IntByReference lpdwProcessId);
        int GetWindowText(WinDef.HWND hWnd, char[] lpString, int nMaxCount);
        boolean SetWindowPos(WinDef.HWND hWnd, WinDef.HWND hWndInsertAfter, int X, int Y, int cx, int cy, int uFlags);

        interface WNDENUMPROC extends com.sun.jna.Callback {
            boolean callback(WinDef.HWND hWnd, Pointer data);
        }
    }
}
