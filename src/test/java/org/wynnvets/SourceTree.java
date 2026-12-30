package org.wynnvets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/** The mod's own sources, for the build tripwires that read them as text. */
final class SourceTree {

    static final Path CLIENT = Path.of("src/client/java/org/wynnvets");

    /** A mixin's hook into another class. */
    static final Pattern INJECTOR =
            Pattern.compile("@(Inject|Redirect|Modify[A-Za-z]+|Wrap[A-Za-z]+)\\(|@Overwrite\\b");

    /** The registration of a callback that Fabric runs. */
    static final Pattern FABRIC_CALLBACK =
            Pattern.compile(
                    "\\b\\w+(Events|Callback)\\.[A-Z_]+\\s*\\.register\\("
                            + "|HudElementRegistry\\.");

    /** A handler of a Wynntils event. */
    static final Pattern SUBSCRIBER = Pattern.compile("@SubscribeEvent\\b");

    private SourceTree() {}

    /** Every {@code .java} file under {@code root}, sorted. Fails if {@code root} is not there. */
    static List<Path> javaFiles(Path root) throws IOException {
        assertTrue(Files.isDirectory(root), root + " resolves against the project directory");
        try (Stream<Path> walk = Files.walk(root)) {
            return walk.filter(p -> p.toString().endsWith(".java")).sorted().toList();
        }
    }

    /** The code of {@code file}, without its comments. */
    static String code(Path file) throws IOException {
        return Files.readString(file, StandardCharsets.UTF_8)
                .replaceAll("(?s)/\\*.*?\\*/", "")
                .replaceAll("(?m)//.*$", "");
    }

    /**
     * Fails on every file under {@code root} that has a {@code hook} without a {@code wanted}, and
     * on an {@code exempt} name that needs no exemption or is gone.
     *
     * @param perHook whether each hook needs one in its own body, rather than anywhere in the file
     * @param advice what to do about a file that fails
     */
    static void checkHooks(
            Path root,
            Pattern hook,
            Pattern wanted,
            Set<String> exempt,
            boolean perHook,
            String advice)
            throws IOException {
        List<String> missing = new ArrayList<>();
        Set<String> unused = new TreeSet<>(exempt);
        for (Path file : javaFiles(root)) {
            String code = code(file);
            if (hook.matcher(code)
                    .results()
                    .map(match -> perHook ? body(code, match) : code)
                    .allMatch(text -> wanted.matcher(text).find())) continue;
            if (!unused.remove(file.getFileName().toString())) missing.add(file.toString());
        }
        assertEquals(List.of(), missing, advice);
        assertEquals(Set.of(), unused, "exempt but not in need of it, or gone");
    }

    /** What a hook runs: the method under an annotation, or what a registration is handed. */
    private static String body(String code, MatchResult hook) {
        if (!hook.group().startsWith("@")) {
            return block(code, code.indexOf('(', hook.end() - 1), '(', ')');
        }
        int from = hook.end();
        if (code.charAt(from - 1) == '(' || code.charAt(from) == '(') {
            int open = code.indexOf('(', from - 1);
            from = open + block(code, open, '(', ')').length();
        }
        return block(code, code.indexOf('{', from), '{', '}');
    }

    /** The text from the bracket at {@code start} to the one that closes it. */
    private static String block(String code, int start, char open, char close) {
        int depth = 0;
        for (int i = start; i < code.length(); i++) {
            char c = code.charAt(i);
            if (c == open) depth++;
            if (c == close && --depth == 0) return code.substring(start, i + 1);
        }
        throw new AssertionError("no " + close + " for: " + code.substring(start));
    }
}
