package com.rndmodgames.futtoboru.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

/**
 * LINK-ALL-02 (producer decision 8, 10 Dec; QOL_SIGNINGS_1210 section 4): a screen must not show a known club, league,
 * cup, person or governing-body name as a plain label; it builds an {@code EntityLink} ({@code EntityLink.toClub} and
 * its siblings) so the name opens its page. The guard reads the screens' sources ({@code tables/**}): a label built in
 * one statement from {@code something.getName()}, {@code getFullName()} or {@code CandidateSources.name(} is an
 * offender, unless the receiver is a profession (no page). The offenders still there are listed per file in
 * {@code link-all-allowlist.txt} (test resources); the list may only shrink: a file over its count fails (a new
 * offender), a file under its count fails too (lower the list with {@code -Dlinkall.write=true}).
 *
 * <p>Scope, honestly: a one-statement scan, so a label built from a name held in a variable first, or a multi-line
 * constructor, escapes it; tokens in letters are covered by the letter builders (LetterTokens) instead.
 */
class EntityNameLinkGuardTest {

    static final Pattern LABEL = Pattern.compile("\\bnew\\s+(?:Wrap|Vis)?Label\\s*\\(");
    static final Pattern NAME = Pattern.compile("(\\w+)(?:\\(\\))?\\.(?:getName|getFullName)\\(\\)|CandidateSources\\.name\\(");
    /** receivers that are not entities with a page */
    static final Pattern EXEMPT = Pattern.compile("[pP]rofession\\w*|position\\w*|[sS]tadium|ground\\w*");

    static int count(List<String> lines) {
        int n = 0;
        for (String line : lines) {
            String code = line.trim();
            if (code.startsWith("//") || code.startsWith("*") || code.startsWith("/*")) {
                continue;
            }
            int comment = code.indexOf("//");
            String statement = comment >= 0 ? code.substring(0, comment) : code;
            java.util.regex.Matcher label = LABEL.matcher(statement);
            if (!label.find()) {
                continue;
            }
            java.util.regex.Matcher name = NAME.matcher(statement.substring(label.end()));
            boolean offender = false;
            while (name.find()) {
                String receiver = name.group(1);
                if (receiver == null || !EXEMPT.matcher(receiver).matches()) {
                    offender = true;
                }
            }
            if (offender) {
                n++;
            }
        }
        return n;
    }

    private static Map<String, Integer> scan() throws IOException {
        Path src = Paths.get("src", "main", "java");
        Map<String, Integer> found = new TreeMap<>();
        try (Stream<Path> files = Files.walk(src)) {
            for (Path file : files.filter(p -> p.toString().endsWith(".java")).sorted().toList()) {
                String rel = src.relativize(file).toString().replace('\\', '/');
                if (!rel.contains("/tables/") || rel.endsWith("/EntityLink.java")) {
                    continue;
                }
                int n = count(Files.readAllLines(file, StandardCharsets.UTF_8));
                if (n > 0) {
                    found.put(rel.substring(rel.indexOf("/tables/") + 1), n);
                }
            }
        }
        return found;
    }

    private static Map<String, Integer> allowed(Path list) throws IOException {
        Map<String, Integer> out = new TreeMap<>();
        if (!Files.exists(list)) {
            return out;
        }
        for (String line : Files.readAllLines(list, StandardCharsets.UTF_8)) {
            String l = line.trim();
            if (l.isEmpty() || l.startsWith("#")) {
                continue;
            }
            int eq = l.lastIndexOf('=');
            out.put(l.substring(0, eq), Integer.parseInt(l.substring(eq + 1)));
        }
        return out;
    }

    @Test
    void noScreenShowsAKnownNameAsAPlainLabelBeyondTheAllowlist() throws IOException {
        if (!Files.isDirectory(Paths.get("src", "main", "java"))) {
            return; // not run from the module directory
        }
        Path list = Paths.get("src", "test", "resources", "link-all-allowlist.txt");
        Map<String, Integer> found = scan();
        if (Boolean.getBoolean("linkall.write")) {
            List<String> out = new ArrayList<>();
            out.add("# LINK-ALL-02: screens that still show a club/league/person name as a plain label (file=count).");
            out.add("# May only shrink: convert the label to EntityLink.toClub/toLeague/toPlayer/toPerson, then lower it.");
            found.forEach((f, n) -> out.add(f + "=" + n));
            Files.write(list, out, StandardCharsets.UTF_8);
            return;
        }
        Map<String, Integer> allow = allowed(list);
        List<String> worse = new ArrayList<>();
        List<String> better = new ArrayList<>();
        for (Map.Entry<String, Integer> e : found.entrySet()) {
            int ok = allow.getOrDefault(e.getKey(), 0);
            if (e.getValue() > ok) {
                worse.add(e.getKey() + " has " + e.getValue() + " plain name label(s), allowed " + ok);
            }
        }
        for (Map.Entry<String, Integer> e : allow.entrySet()) {
            if (found.getOrDefault(e.getKey(), 0) < e.getValue()) {
                better.add(e.getKey() + " is down to " + found.getOrDefault(e.getKey(), 0) + " (list says " + e.getValue() + ")");
            }
        }
        assertTrue(worse.isEmpty(), "a name shown as plain text: build an EntityLink (EntityLink.toClub, toLeague, toPlayer,"
                + " toPerson, toAuthority):\n  " + String.join("\n  ", worse));
        assertTrue(better.isEmpty(), "good: lower the list (-Dlinkall.write=true):\n  " + String.join("\n  ", better));
    }

    @Test
    void theGuardCatchesPlainNamesAndLeavesLinksAndProfessionsAlone() {
        assertEquals(3, count(List.of(
                "t.add(new WrapLabel(club.getName())).left();",
                "VisLabel l = new VisLabel(format(\"k\", league.getName()));",
                "x.add(new WrapLabel(CandidateSources.name(p.getPerson())));")));
        assertEquals(0, count(List.of(
                "t.add(EntityLink.toClub(menu, club, club.getName()));",
                "t.add(new WrapLabel(profession.getName()));",
                "// new WrapLabel(club.getName())",
                "t.add(new WrapLabel(text(\"title\")));")));
    }
}
