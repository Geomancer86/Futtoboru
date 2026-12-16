package com.rndmodgames.futtoboru.engine.messages;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.era.EraRules;
import com.rndmodgames.futtoboru.engine.officials.MatchOfficials;
import com.rndmodgames.futtoboru.engine.officials.Official;
import com.rndmodgames.futtoboru.engine.officials.OfficialsPool;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * ARG-PLAY-5 (D71 Q7): an Argentine career reads as Buenos Aires in the 1890s. Its papers are The Standard and the
 * Buenos Aires Herald (data: {@code press/papers.json} {@code country}), its AAFL officials come from the British
 * community pool ({@code officials/argentina.json}); England (and every country with no press or pool of its own) is
 * unchanged; nothing in the game switches the language for a country (English by default, Spanish by the setting).
 */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class ArgentinePressAndOfficialsTests {

    private static final String ARGENTINA = "argentina";
    private static final List<String> ENGLISH_PAPERS = List.of("northern-football-gazette", "mill-towns-pioneer",
            "mersey-sporting-herald", "midland-football-argus", "metropolitan-football-review",
            // ENG65-AGENTS: the 1960s papers of the 1965-66 pack (the default load reads every pack; a game of an
            // era prints only its own, see WeeklyPaper.inEra)
            "northern-saturday-sports", "red-rose-football-final", "midland-saturday-football-mail",
            "metropolitan-saturday-final", "western-football-herald",
            "ulster-football-sun");

    static Press press;

    @BeforeAll
    static void load() {
        press = Press.from(GameData.loadDefault());
        // batch 24: WeeklyPaper.pressOf filters by the current game's era (ENG65-AGENTS); a game an earlier test left
        // in EraRules (an 1888 one) dropped the 1960s papers here, so these checks run with no current game
        before = EraRules.currentGame();
        EraRules.useGame(null);
    }

    static SaveGame before;

    @AfterAll
    static void restore() {
        EraRules.useGame(before);
    }

    private static List<String> ids(Press p) {
        List<String> out = new ArrayList<>();
        for (Press.Paper paper : p.all()) {
            out.add(paper.id());
        }
        return out;
    }

    private static Club club(long id, String country) {
        Club c = new Club("Club " + id);
        c.setId(id);
        if (country != null) {
            Country k = new Country();
            k.setDataId(country);
            c.setCountry(k);
        }
        return c;
    }

    private static Match match(Club home, Club away) {
        Match m = new Match();
        m.setHomeClubId(home.getId());
        m.setAwayClubId(away.getId());
        m.setMatchDateTime(LocalDateTime.of(1893, 5, 14, 15, 30));
        return m;
    }

    @Test
    void anArgentineCareerReadsTheStandardAndTheHerald() {
        Press.Paper own = press.forPlace(ARGENTINA, null);
        assertEquals("The Standard", own.name());
        List<String> all = ids(press.forCountry(ARGENTINA));
        assertEquals("the-standard-buenos-aires", all.get(0));
        assertTrue(all.containsAll(List.of("buenos-aires-herald", "el-grafico", "clarin", "la-nacion", "cronica")), "" + all);
        assertEquals("The Buenos Aires Herald", press.byId("buenos-aires-herald").name());
        assertEquals(ARGENTINA, own.country());
        assertEquals(ids(press.forCountry(ARGENTINA)), ids(WeeklyPaper.pressOf(club(1, ARGENTINA), press)));
    }

    @Test
    void englandAndCountriesWithoutAPressOfTheirOwnAreUnchanged() {
        assertEquals(ENGLISH_PAPERS, ids(press.forCountry("england")));
        assertEquals(ENGLISH_PAPERS, ids(press.forCountry("wales"))); // SCO65-02: Scotland has its own press now
        assertEquals(ENGLISH_PAPERS, ids(press.forCountry(null)));
        assertEquals("mill-towns-pioneer", press.forPlace("england", "lancashire").id());
        assertEquals("metropolitan-football-review", press.forPlace("england", "london").id());
        assertEquals("northern-football-gazette", press.forPlace("england", null).id());
        assertEquals("northern-football-gazette", press.forRegion(null).id(), "the old fallback stays first");
        for (Press.Paper p : press.forCountry("england").all()) {
            assertEquals("england", p.country(), p.id()); // DC-03c: England names its country in the data
        }
        assertEquals(ENGLISH_PAPERS, ids(WeeklyPaper.pressOf(club(2, "england"), press)));
        assertEquals(ENGLISH_PAPERS, ids(WeeklyPaper.pressOf(club(3, null), press)));
    }

    @Test
    void aTestPressWithNoCountriesIsItself() {
        Press none = Press.none();
        assertSame(none.forCountry(ARGENTINA).forRegion(null), Press.FALLBACK);
    }

    @Test
    void argentineMatchesHaveBritishCommunityOfficials() {
        OfficialsPool ar = OfficialsPool.forCountry(ARGENTINA);
        OfficialsPool std = OfficialsPool.standard();
        assertTrue(ar.referees().size() >= 10, "referees: " + ar.referees().size());
        assertTrue(ar.umpires().size() >= 6, "umpires: " + ar.umpires().size());
        Set<String> english = new HashSet<>();
        std.referees().forEach(o -> english.add(o.id()));
        std.umpires().forEach(o -> english.add(o.id()));
        Set<String> seen = new HashSet<>();
        for (Official o : ar.referees()) {
            assertFalse(english.contains(o.id()), o.id() + " is not an English League man");
            assertTrue(seen.add(o.id()), "unique " + o.id());
            // ARG67-REF: the real men of 1965+ are printed with no town
            assertTrue(o.id().matches(".*-referee-\\d{4}(-\\d{2})?") || (o.town() != null && !o.town().isBlank()), o.id() + " has a town");
        }
        Set<String> arIds = new HashSet<>(seen);
        ar.umpires().forEach(o -> arIds.add(o.id()));
        // AAFL fixtures, the AI clubs' alike: committee-less clubs take pool umpires from the Buenos Aires pool
        for (int i = 0; i < 12; i++) {
            Club home = club(10 + i, ARGENTINA);
            Club away = club(30 + i, ARGENTINA);
            MatchOfficials.Crew crew = MatchOfficials.of(match(home, away), home, away);
            for (Official o : crew.all()) {
                assertTrue(arIds.contains(o.id()), o.id() + " is from the Argentine pool");
            }
        }
    }

    @Test
    void englishFixturesKeepTheEnglishPool() {
        assertSame(OfficialsPool.standard(), OfficialsPool.forCountry("england"));
        assertSame(OfficialsPool.standard(), OfficialsPool.forCountry(null));
        assertSame(OfficialsPool.standard(), OfficialsPool.forCountry("../officials"));
        assertSame(OfficialsPool.standard(), OfficialsPool.forClub(club(1, "scotland")));
        Club home = club(1, "england");
        Club away = club(2, "england");
        Match m = match(home, away);
        assertEquals(MatchOfficials.of(OfficialsPool.standard(), m, home, away), MatchOfficials.of(m, home, away));
        Club bare = club(3, null);
        assertEquals(MatchOfficials.of(OfficialsPool.standard(), m, bare, away), MatchOfficials.of(m, bare, away));
    }

    /**
     * D71 Q7: English is the default and Spanish comes only from the language setting; no game code switches the
     * language for a country. Only the app's start-up and the Settings screen load a language.
     */
    @Test
    void nothingForcesSpanishForAnArgentineCareer() throws IOException {
        Path root = Paths.get("src/main/java");
        Set<String> allowed = Set.of("Futtoboru.java", "SettingsScreen.java", "PreferencesManager.java");
        List<String> offenders = new ArrayList<>();
        try (Stream<Path> files = Files.walk(root)) {
            for (Path f : (Iterable<Path>) files.filter(p -> p.toString().endsWith(".java"))::iterator) {
                String src = Files.readString(f);
                if ((src.contains("updateLanguage(") || src.contains("LanguageModLoader.setBundle(")
                        || src.contains("saveLocale(")) && !allowed.contains(f.getFileName().toString())) {
                    offenders.add(f.getFileName().toString());
                }
            }
        }
        assertTrue(offenders.isEmpty(), "only Settings switches the language: " + offenders);
    }
}
