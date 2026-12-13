package com.erp.runner;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import java.util.prefs.Preferences;

/**
 * Settings: defaults from app.properties (inside the exe), overridden per user on this
 * computer (Java Preferences = the Windows registry under HKEY_CURRENT_USER).
 * The GitHub sign-in token is kept here too, on this computer only.
 */
public final class AppSettings {

    private static final Preferences PREFS = Preferences.userRoot().node("com/erp/primex-test-runner");
    private static final Properties DEFAULTS = new Properties();

    static {
        try (Reader r = new InputStreamReader(
                AppSettings.class.getResourceAsStream("app.properties"), StandardCharsets.UTF_8)) {
            DEFAULTS.load(r);
        } catch (Exception e) {
            throw new IllegalStateException("app.properties is missing", e);
        }
    }

    private AppSettings() {}

    public static String get(String key) {
        String v = PREFS.get(key, null);
        return v != null ? v : DEFAULTS.getProperty(key, "").trim();
    }

    public static void set(String key, String value) {
        if (value == null || value.isBlank() || value.trim().equals(DEFAULTS.getProperty(key, "").trim())) {
            PREFS.remove(key);
        } else {
            PREFS.put(key, value.trim());
        }
    }

    public static String owner() { return get("github.owner"); }
    public static String repo() { return get("github.repo"); }
    public static String branch() { return get("github.branch"); }
    public static String workflow() { return get("github.workflow"); }
    public static String clientId() { return get("github.clientId"); }
    public static String menuPath() { return get("menu.path"); }

    public static String token() { return PREFS.get("auth.token", null); }
    public static void setToken(String token) {
        if (token == null) PREFS.remove("auth.token"); else PREFS.put("auth.token", token);
    }

    /** %LOCALAPPDATA%\PrimexTestRunner (downloaded reports). */
    public static Path dataDir() {
        String local = System.getenv("LOCALAPPDATA");
        Path dir = local != null ? Path.of(local, "PrimexTestRunner")
                : Path.of(System.getProperty("user.home"), ".primex-test-runner");
        try { Files.createDirectories(dir); } catch (Exception ignored) { }
        return dir;
    }
}
