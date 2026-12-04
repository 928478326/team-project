package architecture;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.spi.ToolProvider;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

/**
 * Automated Clean Architecture &amp; Dependency Rule guardrail test (aligned with CSC207 Week 7/8).
 *
 * <p>Scans every source file under {@code src/main/java} and fails if any import crosses layers
 * outward, skips layers illegally (e.g., {@code interface_adapter -> entity}), or couples two
 * sibling {@code use_case.*} packages together.
 */
class CleanArchitectureDependencyTest {

    private static final Path MAIN_JAVA_ROOT = Paths.get("src", "main", "java");
    private static final Pattern IMPORT_PATTERN =
            Pattern.compile("^\\s*import\\s+(?:static\\s+)?([\\w.]+);\\s*$");

    @Test
    void swingUsesAdapterTypesForInferredMethodResults() throws Exception {
        final String classes = Paths.get(view.CommunityEventsView.class.getProtectionDomain()
                .getCodeSource().getLocation().toURI()).toString();
        final StringWriter report = new StringWriter();
        final PrintWriter writer = new PrintWriter(report);
        final int exit = ToolProvider.findFirst("jdeps").orElseThrow().run(writer, writer,
                "-verbose:class", "-filter:none", "-include", "view[.].*", classes);
        assertTrue(exit == 0, report::toString);
        final String violation = report.toString().lines().filter(line -> {
            return line.matches(".* -> (use_case|entity|data_access|app)[.].*");
        }).findFirst().orElse("");
        assertTrue(violation.isEmpty(), violation);
    }

    @Test
    void testDependencyRuleAcrossAllMainSourceFiles() throws IOException {
        final List<String> violations = new ArrayList<>();
        try (Stream<Path> stream = Files.walk(MAIN_JAVA_ROOT)) {
            stream.filter(path -> path.toString().endsWith(".java"))
                    .forEach(path -> checkFile(path, violations));
        }

        assertTrue(
                violations.isEmpty(),
                "Clean Architecture dependency violations detected:\n - "
                        + String.join("\n - ", violations));
    }

    private void checkFile(Path javaFile, List<String> violations) {
        final String relative = MAIN_JAVA_ROOT.relativize(javaFile).toString().replace('\\', '/');
        final String topLayer = MAIN_JAVA_ROOT.relativize(javaFile).getName(0).toString();
        final String useCasePackage = extractUseCaseSubpackage(relative);
        final boolean isController = relative.endsWith("Controller.java");

        try {
            final List<String> lines = Files.readAllLines(javaFile, StandardCharsets.UTF_8);
            for (String line : lines) {
                final Matcher matcher = IMPORT_PATTERN.matcher(line);
                if (!matcher.matches()) {
                    continue;
                }
                final String imported = matcher.group(1);
                validateImport(relative, topLayer, useCasePackage, isController, imported, violations);
            }
        }
        catch (IOException ex) {
            violations.add(relative + ": unable to read file (" + ex.getMessage() + ")");
        }
    }

    private void validateImport(
            String relativePath,
            String topLayer,
            String useCasePackage,
            boolean isController,
            String imported,
            List<String> violations) {
        switch (topLayer) {
            case "entity":
                rejectPrefixes(
                        relativePath,
                        imported,
                        violations,
                        "use_case.",
                        "interface_adapter.",
                        "view.",
                        "data_access.",
                        "app.",
                        "javax.swing.",
                        "java.awt.",
                        "java.sql.",
                        "okhttp3.",
                        "org.json.");
                break;

            case "use_case":
                rejectPrefixes(
                        relativePath,
                        imported,
                        violations,
                        "interface_adapter.",
                        "view.",
                        "data_access.",
                        "app.",
                        "javax.swing.",
                        "java.awt.",
                        "java.sql.",
                        "okhttp3.",
                        "org.json.");
                if (imported.startsWith("use_case.")
                        && !imported.startsWith("use_case." + useCasePackage + ".")) {
                    violations.add(
                            relativePath
                                    + " illegally imports sibling use case: "
                                    + imported);
                }
                break;

            case "interface_adapter":
                validateAdapterImport(relativePath, imported, isController, violations);
                break;

            case "view":
                rejectPrefixes(
                        relativePath,
                        imported,
                        violations,
                        "entity.",
                        "use_case.",
                        "data_access.",
                        "app.",
                        "java.sql.",
                        "okhttp3.",
                        "org.json.");
                break;

            case "data_access":
                rejectPrefixes(
                        relativePath,
                        imported,
                        violations,
                        "interface_adapter.",
                        "view.",
                        "app.",
                        "javax.swing.",
                        "java.awt.");
                if (imported.startsWith("use_case.") && imported.endsWith("Interactor")) {
                    violations.add(
                            relativePath + " must not depend on concrete Interactor: " + imported);
                }
                break;

            case "app":
                // Composition root may assemble all layers.
                break;

            default:
                violations.add(
                        relativePath + " sits outside recognized Clean Architecture packages.");
                break;
        }
    }

    private void validateAdapterImport(String relativePath, String imported,
            boolean isController, List<String> violations) {
        rejectPrefixes(
                relativePath,
                imported,
                violations,
                "entity.",
                "view.",
                "data_access.",
                "app.",
                "javax.swing.",
                "java.awt.",
                "java.sql.",
                "okhttp3.",
                "org.json.");
        if (imported.startsWith("use_case.")
                && (imported.endsWith("Interactor")
                        || imported.endsWith("DataAccessInterface")
                        || imported.endsWith("Gateway"))) {
            violations.add(
                    relativePath
                            + " must depend only on Use Case boundaries/DTOs, not: "
                            + imported);
        }
        if (isController && imported.startsWith("interface_adapter.")) {
            violations.add(
                    relativePath
                            + " (Controller) should not depend on ViewModel/State: "
                            + imported);
        }
    }

    private void rejectPrefixes(
            String relativePath,
            String imported,
            List<String> violations,
            String... forbiddenPrefixes) {
        for (String prefix : forbiddenPrefixes) {
            if (imported.startsWith(prefix)) {
                violations.add(relativePath + " illegally imports " + imported);
            }
        }
    }

    private String extractUseCaseSubpackage(String relativePath) {
        final String[] parts = relativePath.split("/");
        String subpackage = "";
        if (parts.length >= 3 && "use_case".equals(parts[0])) {
            subpackage = parts[1];
        }
        return subpackage;
    }
}
