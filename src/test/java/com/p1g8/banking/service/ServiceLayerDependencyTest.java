package com.p1g8.banking.service;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

//US-45: services may depend only on DAO interfaces, never on database-specific code
class ServiceLayerDependencyTest {

    private static final Path SERVICE_DIR = Path.of("src/main/java/com/p1g8/banking/service");
    private static final List<String> FORBIDDEN_IMPORTS = List.of(
            "import com.p1g8.banking.dao.postgres.",
            "import com.p1g8.banking.dao.mongo.",
            "import com.p1g8.banking.config.",
            "import com.mongodb.",
            "import org.bson.",
            "import java.sql.",
            "import javax.sql.");

    @Test
    void servicesImportNoDatabaseSpecificClasses() throws IOException {
        List<String> violations = new ArrayList<>();
        try (Stream<Path> files = Files.list(SERVICE_DIR)) {
            for (Path file : files.filter(f -> f.toString().endsWith(".java")).toList()) {
                for (String line : Files.readAllLines(file)) {
                    String trimmed = line.trim();
                    if (FORBIDDEN_IMPORTS.stream().anyMatch(trimmed::startsWith)) {
                        violations.add(file.getFileName() + ": " + trimmed);
                    }
                }
            }
        }
        assertTrue(violations.isEmpty(), "Services must use DAO interfaces only: " + violations);
    }
}
