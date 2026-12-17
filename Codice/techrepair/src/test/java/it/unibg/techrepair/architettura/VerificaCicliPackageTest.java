package it.unibg.techrepair.architettura;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

/**
 * Verifica statica dell'architettura dei package: assenza di dipendenze cicliche,
 * rispetto degli strati (DA-04), assenza di wildcard import e confinamento di System.out/in/err alla CLI (DA-06).
 */
public class VerificaCicliPackageTest {

    private static final String BASE_PACKAGE = "it.unibg.techrepair.";
    private static final Pattern PACKAGE_PATTERN = Pattern.compile("^\\s*package\\s+([a-zA-Z0-9_.]+)\\s*;");
    private static final Pattern IMPORT_PATTERN = Pattern.compile(
            "^\\s*import\\s+(?:static\\s+)?([a-zA-Z0-9_.*]+)\\s*;");
    private static final Pattern SYSTEM_IO_PATTERN = Pattern.compile("\\bSystem\\.(out|in|err)\\b");

    @Test
    public void mainPackagesShouldBeAcyclicAndRespectLayerBoundaries() throws IOException {
        Path srcMain = resolveSrcMainJava();
        Map<String, Set<String>> grafo = new TreeMap<>();

        List<Path> sorgenti = listJavaFiles(srcMain);
        assertTrue(!sorgenti.isEmpty(), "Nessun sorgente Java trovato in " + srcMain);

        for (Path file : sorgenti) {
            List<String> righe = Files.readAllLines(file, StandardCharsets.UTF_8);
            String pkg = extractPackage(righe, file);
            grafo.computeIfAbsent(pkg, k -> new TreeSet<>());

            for (String riga : righe) {
                Matcher m = IMPORT_PATTERN.matcher(riga);
                if (m.find()) {
                    String imported = m.group(1);
                    if (imported.startsWith(BASE_PACKAGE)) {
                        String targetPkg = extractTargetPackage(imported);
                        if (!targetPkg.equals(pkg)) {
                            grafo.get(pkg).add(targetPkg);
                        }
                    }
                }
            }
        }

        // 1. Verifica assenza di cicli (ordinamento topologico / Kahn + ricerca ciclo per diagnostica)
        List<String> ciclo = findCycle(grafo);
        assertTrue(ciclo.isEmpty(), "Rilevato ciclo tra package: " + String.join(" -> ", ciclo));

        // 2. Verifica confini architetturali tra package
        Map<String, Set<String>> dipendenzeAmmesse = new LinkedHashMap<>();
        dipendenzeAmmesse.put("it.unibg.techrepair.saldo", Set.of());
        dipendenzeAmmesse.put("it.unibg.techrepair.dominio", Set.of("it.unibg.techrepair.saldo"));
        dipendenzeAmmesse.put("it.unibg.techrepair.repository", Set.of("it.unibg.techrepair.dominio"));
        dipendenzeAmmesse.put("it.unibg.techrepair.notifica", Set.of("it.unibg.techrepair.dominio"));
        dipendenzeAmmesse.put("it.unibg.techrepair.persistenza", Set.of(
                "it.unibg.techrepair.dominio",
                "it.unibg.techrepair.repository"));
        dipendenzeAmmesse.put("it.unibg.techrepair.servizi", Set.of(
                "it.unibg.techrepair.dominio",
                "it.unibg.techrepair.repository"));
        dipendenzeAmmesse.put("it.unibg.techrepair.cli", Set.of(
                "it.unibg.techrepair.dominio",
                "it.unibg.techrepair.servizi"));
        dipendenzeAmmesse.put("it.unibg.techrepair.app", Set.of(
                "it.unibg.techrepair.cli",
                "it.unibg.techrepair.dominio",
                "it.unibg.techrepair.notifica",
                "it.unibg.techrepair.persistenza",
                "it.unibg.techrepair.repository",
                "it.unibg.techrepair.servizi"));

        for (Map.Entry<String, Set<String>> entry : grafo.entrySet()) {
            String pkg = entry.getKey();
            Set<String> ammesse = dipendenzeAmmesse.get(pkg);
            assertTrue(ammesse != null, "Package non previsto nell'architettura: " + pkg);
            for (String dep : entry.getValue()) {
                assertTrue(ammesse.contains(dep),
                        "Dipendenza non ammessa: " + pkg + " -> " + dep + " (ammesse: " + ammesse + ")");
            }
        }
    }

    @Test
    public void mainSourcesShouldNotUseWildcardImports() throws IOException {
        Path srcMain = resolveSrcMainJava();
        List<String> violazioni = new ArrayList<>();

        for (Path file : listJavaFiles(srcMain)) {
            List<String> righe = Files.readAllLines(file, StandardCharsets.UTF_8);
            for (int i = 0; i < righe.size(); i++) {
                Matcher m = IMPORT_PATTERN.matcher(righe.get(i));
                if (m.find() && m.group(1).endsWith(".*")) {
                    violazioni.add(srcMain.relativize(file) + ":" + (i + 1) + " -> " + righe.get(i).trim());
                }
            }
        }
        assertEquals(List.of(), violazioni, "Trovati wildcard import non consentiti: " + violazioni);
    }

    @Test
    public void systemIoShouldBeRestrictedToCliPackage() throws IOException {
        Path srcMain = resolveSrcMainJava();
        List<String> violazioni = new ArrayList<>();

        for (Path file : listJavaFiles(srcMain)) {
            List<String> righe = Files.readAllLines(file, StandardCharsets.UTF_8);
            String pkg = extractPackage(righe, file);
            if ("it.unibg.techrepair.cli".equals(pkg)) {
                continue;
            }
            for (int i = 0; i < righe.size(); i++) {
                String riga = stripLineComment(righe.get(i));
                if (SYSTEM_IO_PATTERN.matcher(riga).find()) {
                    violazioni.add(srcMain.relativize(file) + ":" + (i + 1) + " -> " + righe.get(i).trim());
                }
            }
        }
        assertEquals(List.of(), violazioni, "Uso di System.out/in/err fuori dal package cli: " + violazioni);
    }

    private static Path resolveSrcMainJava() {
        Path direct = Paths.get("src", "main", "java");
        if (Files.isDirectory(direct)) {
            return direct;
        }
        Path fromRepoRoot = Paths.get("Codice", "techrepair", "src", "main", "java");
        if (Files.isDirectory(fromRepoRoot)) {
            return fromRepoRoot;
        }
        throw new IllegalStateException("Directory src/main/java non trovata da " + Paths.get("").toAbsolutePath());
    }

    private static List<Path> listJavaFiles(Path root) throws IOException {
        try (Stream<Path> stream = Files.walk(root)) {
            return stream.filter(p -> Files.isRegularFile(p) && p.toString().endsWith(".java"))
                    .sorted()
                    .toList();
        }
    }

    private static String extractPackage(List<String> righe, Path file) {
        for (String riga : righe) {
            Matcher m = PACKAGE_PATTERN.matcher(riga);
            if (m.find()) {
                return m.group(1);
            }
        }
        throw new IllegalStateException("Dichiarazione package mancante in " + file);
    }

    private static String extractTargetPackage(String imported) {
        String rest = imported.substring(BASE_PACKAGE.length());
        int dot = rest.indexOf('.');
        if (dot < 0) {
            return BASE_PACKAGE.substring(0, BASE_PACKAGE.length() - 1);
        }
        return BASE_PACKAGE + rest.substring(0, dot);
    }

    private static String stripLineComment(String line) {
        int idx = line.indexOf("//");
        return idx >= 0 ? line.substring(0, idx) : line;
    }

    private static List<String> findCycle(Map<String, Set<String>> grafo) {
        Map<String, Integer> state = new LinkedHashMap<>(); // 0=unvisited, 1=visiting, 2=visited
        Deque<String> stack = new ArrayDeque<>();
        for (String node : grafo.keySet()) {
            if (state.getOrDefault(node, 0) == 0) {
                List<String> cycle = dfs(node, grafo, state, stack);
                if (!cycle.isEmpty()) {
                    return cycle;
                }
            }
        }
        return List.of();
    }

    private static List<String> dfs(
            String current,
            Map<String, Set<String>> grafo,
            Map<String, Integer> state,
            Deque<String> stack) {
        state.put(current, 1);
        stack.push(current);
        for (String next : grafo.getOrDefault(current, Set.of())) {
            int nextState = state.getOrDefault(next, 0);
            if (nextState == 1) {
                List<String> cycle = new ArrayList<>();
                cycle.add(next);
                for (String s : stack) {
                    cycle.add(s);
                    if (s.equals(next)) {
                        break;
                    }
                }
                List<String> ordered = new ArrayList<>();
                for (int i = cycle.size() - 1; i >= 0; i--) {
                    ordered.add(cycle.get(i));
                }
                return ordered;
            }
            if (nextState == 0) {
                List<String> sub = dfs(next, grafo, state, stack);
                if (!sub.isEmpty()) {
                    return sub;
                }
            }
        }
        stack.pop();
        state.put(current, 2);
        return List.of();
    }
}
