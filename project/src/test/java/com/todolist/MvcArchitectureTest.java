package com.todolist;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Architectural verification tests proving strict MVC dependency rules:
 * <ul>
 *   <li>Model package imports nothing from {@code view} or {@code controller} and does not print to console.</li>
 *   <li>Controller package depends only on {@code TaskView} interface, not {@code TaskConsoleView},
 *       and does not call {@code System.out}/{@code System.err} directly.</li>
 * </ul>
 */
class MvcArchitectureTest {

    @Test
    void modelPackageHasZeroImportsFromViewOrControllerAndNoConsolePrinting() throws IOException {
        Path modelDir = Path.of("src", "main", "java", "com", "todolist", "model");
        assertTrue(Files.exists(modelDir), "Model source directory must exist");

        List<Path> modelFiles;
        try (Stream<Path> walk = Files.walk(modelDir)) {
            modelFiles = walk.filter(p -> p.toString().endsWith(".java")).toList();
        }
        assertFalse(modelFiles.isEmpty());

        for (Path file : modelFiles) {
            String source = Files.readString(file);
            assertFalse(source.contains("com.todolist.view"),
                    "Model class must not reference View: " + file);
            assertFalse(source.contains("com.todolist.controller"),
                    "Model class must not reference Controller: " + file);
            assertFalse(source.contains("System.out"),
                    "Model class must not print to System.out: " + file);
            assertFalse(source.contains("System.err"),
                    "Model class must not print to System.err: " + file);
        }
    }

    @Test
    void controllerPackageDependsOnViewInterfaceOnlyAndDoesNotPrintDirectly() throws IOException {
        Path controllerDir = Path.of("src", "main", "java", "com", "todolist", "controller");
        assertTrue(Files.exists(controllerDir), "Controller source directory must exist");

        List<Path> controllerFiles;
        try (Stream<Path> walk = Files.walk(controllerDir)) {
            controllerFiles = walk.filter(p -> p.toString().endsWith(".java")).toList();
        }
        assertFalse(controllerFiles.isEmpty());

        for (Path file : controllerFiles) {
            String source = Files.readString(file);
            assertFalse(source.contains("TaskConsoleView"),
                    "Controller must depend on TaskView interface, not TaskConsoleView: " + file);
            assertFalse(source.contains("System.out"),
                    "Controller must not print to System.out: " + file);
            assertFalse(source.contains("System.err"),
                    "Controller must not print to System.err: " + file);
        }
    }
}
