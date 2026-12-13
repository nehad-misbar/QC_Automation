package com.erp.runner;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

/** Pass/fail/skip counts per test class from testng-results.xml, and @Test counts from sources. */
public final class Results {

    public static final class Count {
        public int passed, failed, skipped;
        public int total() { return passed + failed + skipped; }
    }

    private Results() {}

    /** testng-results.xml anywhere under {@code dir} (the unzipped artifact). */
    public static Optional<Path> findXml(Path dir) {
        if (!Files.isDirectory(dir)) return Optional.empty();
        try (Stream<Path> s = Files.walk(dir)) {
            return s.filter(p -> p.getFileName().toString().equals("testng-results.xml")).findFirst();
        } catch (IOException e) {
            return Optional.empty();
        }
    }

    /** ExtentReport.html anywhere under {@code dir}. */
    public static Optional<Path> findReport(Path dir) {
        if (!Files.isDirectory(dir)) return Optional.empty();
        try (Stream<Path> s = Files.walk(dir)) {
            return s.filter(p -> p.getFileName().toString().equals("ExtentReport.html")).findFirst();
        } catch (IOException e) {
            return Optional.empty();
        }
    }

    /** Counts per class FQN (configuration methods such as @BeforeMethod are left out). */
    public static Map<String, Count> fromXml(Path file) {
        Map<String, Count> map = new HashMap<>();
        if (file == null || !Files.exists(file)) return map;
        try {
            DocumentBuilderFactory f = DocumentBuilderFactory.newInstance();
            f.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            Document doc = f.newDocumentBuilder().parse(file.toFile());
            NodeList classes = doc.getElementsByTagName("class");
            for (int i = 0; i < classes.getLength(); i++) {
                Element c = (Element) classes.item(i);
                Count count = map.computeIfAbsent(c.getAttribute("name"), k -> new Count());
                NodeList methods = c.getElementsByTagName("test-method");
                for (int j = 0; j < methods.getLength(); j++) {
                    Element m = (Element) methods.item(j);
                    if ("true".equals(m.getAttribute("is-config"))) continue;
                    switch (m.getAttribute("status")) {
                        case "PASS" -> count.passed++;
                        case "FAIL" -> count.failed++;
                        default -> count.skipped++;
                    }
                }
            }
        } catch (Exception ignored) {
            // broken file: no counts
        }
        return map;
    }

    /** Number of @Test methods in a test class's source text. */
    public static int countTests(String source) {
        return (int) source.lines().map(String::trim)
                .filter(l -> l.matches("^@Test\\b.*"))
                .count();
    }

    /** Path of a test class's source in the repository. */
    public static String sourcePath(String testClass) {
        return "src/test/java/" + testClass.replace('.', '/') + ".java";
    }
}
