package org.wynnvets;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

/** The mod's own sources, for the build tripwires that read them as text. */
final class SourceTree {

    private SourceTree() {}

    /** Every {@code .java} file under {@code root}, sorted. Fails if {@code root} is not there. */
    static List<Path> javaFiles(Path root) throws IOException {
        assertTrue(Files.isDirectory(root), root + " resolves against the project directory");
        try (Stream<Path> walk = Files.walk(root)) {
            return walk.filter(p -> p.toString().endsWith(".java")).sorted().toList();
        }
    }
}
