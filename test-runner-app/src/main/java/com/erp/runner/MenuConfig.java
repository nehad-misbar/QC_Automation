package com.erp.runner;

import com.google.gson.Gson;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * The ERP sidebar (module → group → screen) and the TestNG class of each screen.
 * Read from the repository when signed in (so a new screen needs no new exe),
 * otherwise the copy built into the exe.
 */
public class MenuConfig {

    public String _comment;
    public List<Module> modules = new ArrayList<>();

    public static class Module {
        public String label;
        public List<Group> groups = new ArrayList<>();
    }

    public static class Group {
        public String label = "";
        public List<Screen> screens = new ArrayList<>();
    }

    public static class Screen {
        public String label;
        public String testid;
        public String testClass;
        /** Set for a sub-group of the sidebar (e.g. "التحويل المخزني" under "العمليات"). */
        public List<Screen> screens;

        public boolean isGroup() {
            return screens != null;
        }

        public boolean hasTests() {
            return !isGroup() && testClass != null && !testClass.isBlank();
        }
    }

    /** Every screen that has tests, in sidebar order (sub-groups included). */
    public List<String> testClasses() {
        List<String> out = new ArrayList<>();
        for (Module m : modules)
            for (Group g : m.groups)
                collect(g.screens, out);
        return out;
    }

    private static void collect(List<Screen> screens, List<String> out) {
        if (screens == null) return;
        for (Screen s : screens) {
            if (s.isGroup()) collect(s.screens, out);
            else if (s.hasTests() && !out.contains(s.testClass)) out.add(s.testClass);
        }
    }

    private static final Gson GSON = new Gson();

    public static MenuConfig parse(String json) {
        MenuConfig m = GSON.fromJson(json, MenuConfig.class);
        if (m == null || m.modules == null || m.modules.isEmpty()) throw new IllegalArgumentException("empty menu");
        return m;
    }

    public static MenuConfig loadBuiltIn() throws IOException {
        try (Reader r = new InputStreamReader(
                MenuConfig.class.getResourceAsStream("menu.json"), StandardCharsets.UTF_8)) {
            return GSON.fromJson(r, MenuConfig.class);
        }
    }

    /** For the search box: ignores the forms of alef / taa marbuta and extra spaces. */
    static String norm(String s) {
        return s == null ? "" : s.replaceAll("\\s+", " ").trim()
                .replace('أ', 'ا').replace('إ', 'ا').replace('آ', 'ا').replace('ة', 'ه');
    }
}
