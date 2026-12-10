package com.rndmodgames.futtoboru.ui;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;

import com.rndmodgames.localization.LanguageModLoader;

/**
 * HELP-CTX-02 guard: every column header on the nine covered screens (Inbox, Squad, Player, Transfers, Club, League
 * table, Fixtures, Finances, Tactics) carries a tooltip: an explicit tip key, or the convention key
 * {@code tip_<label key>}. A header without one must be in {@code tooltip-allowlist.txt}, which may only shrink.
 */
class TooltipCoverageGuardTest extends com.rndmodgames.futtoboru.tables.ScreenHarness {

    /** the allowlist's size when the guard began; lower it as headers get their tip, never raise it */
    private static final int ALLOWLIST_MAX = 0;

    private static final String BASE = "src/main/java/com/rndmodgames/futtoboru/tables/";
    /** the files that build the headers of the covered screens */
    private static final String[] DIRS = { "inbox", "squad", "player", "club/ClubInfoScreenTable.java", "competitions/LeagueDetailScreenTable.java",
            "schedule", "finances", "tactics", "recruitment/TransfersScreenTable.java", "recruitment/AbroadCard.java",
            "recruitment/BoysCard.java", "recruitment/LoansCard.java", "recruitment/BriefsPanel.java",
            "recruitment/CandidatesScreenTable.java", "recruitment/ShortlistScreenTable.java" };
    private static final Pattern HEADER = Pattern.compile(
            "(?:UiTooltips\\.header|[^.\\w]header|\\.heading|[^.\\w]head)\\(\"([a-z0-9_]+)\"(?:\\s*,\\s*(null|\"[a-z0-9_]+\"))?");

    private static int scanned;

    private static Set<String> allowlist() throws IOException {
        Set<String> out = new TreeSet<>();
        try (InputStream in = TooltipCoverageGuardTest.class.getResourceAsStream("/tooltip-allowlist.txt")) {
            assertNotNull(in, "tooltip-allowlist.txt");
            for (String line : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\\R")) {
                String id = line.trim();
                if (!id.isEmpty() && !id.startsWith("#")) {
                    out.add(id);
                }
            }
        }
        return out;
    }

    private static List<Path> sources() throws IOException {
        List<Path> out = new ArrayList<>();
        for (String d : DIRS) {
            Path p = Path.of(BASE + d);
            if (Files.isDirectory(p)) {
                try (var walk = Files.walk(p)) {
                    walk.filter(f -> f.toString().endsWith(".java")).forEach(out::add);
                }
            } else if (Files.exists(p)) {
                out.add(p);
            }
        }
        return out;
    }

    /** the headers of the covered screens that have no tooltip, as {@code File:label_key} */
    private static Set<String> untipped() throws IOException {
        Set<String> out = new TreeSet<>();
        for (Path f : sources()) {
            String text = Files.readString(f, StandardCharsets.UTF_8);
            Matcher m = HEADER.matcher(text);
            while (m.find()) {
                String label = m.group(1);
                if (!LanguageModLoader.hasValue(label)) {
                    continue; // not a label key (a name or an id)
                }
                scanned++;
                String explicit = m.group(2);
                int lineEnd = text.indexOf('\n', m.end());
                String rest = text.substring(m.end(), lineEnd < 0 ? text.length() : lineEnd)
                        + (lineEnd < 0 ? "" : text.substring(lineEnd, Math.min(text.length(), lineEnd + 160)));
                boolean tipped = (explicit != null && !"null".equals(explicit))
                        || LanguageModLoader.hasValue("tip_" + label)
                        || rest.contains("\"tip_") || rest.contains("tipText(");
                if (!tipped) {
                    out.add(f.getFileName() + ":" + label);
                }
            }
        }
        return out;
    }

    @Test
    void everyHeaderHasATooltipOrIsAllowlisted() throws IOException {
        Set<String> allowed = allowlist();
        Set<String> missing = untipped();
        assertTrue(scanned >= 20, "the scan found only " + scanned + " headers: did the patterns or folders change?");
        for (String m : missing) {
            assertTrue(allowed.contains(m), m + " is a column header without a tooltip: give it tip_<label key> "
                    + "(or an explicit tip key); the allowlist may not grow");
        }
        for (String a : allowed) {
            assertTrue(missing.contains(a), a + " has its tooltip now: remove it from tooltip-allowlist.txt");
        }
    }

    @Test
    void theAllowlistOnlyShrinks() throws IOException {
        assertTrue(allowlist().size() <= ALLOWLIST_MAX, "the allowlist grew: " + allowlist().size());
    }

    @Test
    void theLeagueColumnsAllCarryATooltip() {
        for (String[] column : UiTooltips.LEAGUE_COLUMNS) {
            String tip = column[1] != null ? column[1] : UiTooltips.conventionTip(column[0]);
            assertNotNull(tip, column[0] + " has no tooltip");
            assertTrue(LanguageModLoader.hasValue(tip), tip);
        }
    }

    @Test
    void aGreyedButtonSaysWhyAndANormalOneSaysWhatItDoes() {
        com.kotcrab.vis.ui.widget.VisTextButton b = new com.kotcrab.vis.ui.widget.VisTextButton("x");
        b.setDisabled(true);
        UiTooltips.whyOff(b, "tip_help_view_shown", "tip_help_policy_in_force");
        assertTrue(tooltips(b) == 1);
        b.setDisabled(false);
        UiTooltips.whyOff(b, "tip_help_view_shown", "tip_help_policy_in_force");
        assertTrue(tooltips(b) == 1, "retip replaces, never stacks");
        UiTooltips.whyOff(b, "tip_help_view_shown", null);
        assertTrue(tooltips(b) == 0);
    }

    private static int tooltips(com.badlogic.gdx.scenes.scene2d.Actor a) {
        int n = 0;
        for (com.badlogic.gdx.scenes.scene2d.EventListener l : a.getListeners()) {
            if (l.getClass().getName().contains("Tooltip")) {
                n++;
            }
        }
        return n;
    }
}
