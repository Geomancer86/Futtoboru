package com.rndmodgames.futtoboru.system.newgame;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.TreeMap;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.engine.foreign.ForeignLeagues;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.data.FoundedLeague;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.newgame.LeagueDetail.Place;
import com.rndmodgames.futtoboru.system.newgame.LeagueDetail.Source;
import com.rndmodgames.futtoboru.system.newgame.LeagueDetail.Value;
import com.rndmodgames.futtoboru.engine.random.RandomSource;

/**
 * W65-13 (WORLD_1965 section 6): the tier switch. A country tier the pack names (season {@code countryTiers}, W65-11)
 * decides the country's leagues: Argentina is T1 in the 1965 pack, so they build and run in full and its digest is
 * retired there; a pack without tiers (England 1888) resolves as before.
 */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class TierSwitchTests {

    private static final String PRIMERA = ForeignLeagues.ARGENTINA;
    private static GameData data;
    private static DetailPresets presets;

    @BeforeAll
    static void load() {
        data = GameData.loadDefault();
        presets = DetailPresets.from(data);
    }

    private static Value resolve(Map<String, String> tiers, String league, String country, int level) {
        return LeagueDetail.resolve(presets, DetailPresets.TIERS, Map.of(), "england", tiers,
                new Place(league, country, level), LeagueDetail.baseline(league, country));
    }

    /** the staged 1965 and 1965-66 packs' own tiers */
    private static Map<String, String> staged(String season) throws Exception {
        Path p = Path.of("..", "docs", "data", "staging", "seasons", season, "season.json");
        if (!Files.exists(p)) {
            p = Path.of("docs", "data", "staging", "seasons", season, "season.json");
        }
        JsonValue t = new JsonReader().parse(Files.readString(p)).get("countryTiers");
        Map<String, String> out = new TreeMap<>();
        for (JsonValue x = t.child; x != null; x = x.next) {
            out.put(x.name, x.asString());
        }
        return out;
    }

    @Test
    void argentinaIsFullInThe1965PackAndScoresWithoutATier() throws Exception {
        for (String season : new String[] { "1965", "1965-66" }) {
            Map<String, String> tiers = staged(season);
            assertEquals("T1", tiers.get("argentina"), season);
            for (String league : new String[] { PRIMERA, "argentine-primera-b", "argentine-primera-c" }) {
                Value v = resolve(tiers, league, "argentina", league.equals(PRIMERA) ? 1 : 2);
                assertEquals(Detail.FULL, v.detail(), season + " " + league);
                assertTrue(v.builds(), "T1: the league is built and run in full, no digest");
                assertEquals(Source.TIER, v.source());
            }
        }
        Value today = resolve(Map.of(), PRIMERA, "argentina", 1);
        assertEquals(Detail.SCORES, today.detail(), "a pack without tiers keeps the digest (England 1888 careers)");
        assertFalse(today.builds());
        assertEquals(Source.COUNTRY, today.source());
    }

    @Test
    void aLowerTierRunsAsDesigned() {
        Value t3top = resolve(Map.of("argentina", "T3"), PRIMERA, "argentina", 1);
        assertEquals(Detail.SQUADS, t3top.detail());
        assertFalse(t3top.builds(), "T3 is not built as a played league; the digest/foreign manifest follows it");
        Value t3low = resolve(Map.of("argentina", "T3"), "argentine-primera-b", "argentina", 2);
        assertEquals(Detail.NAMES, t3low.detail());
        Value t2low = resolve(Map.of("argentina", "T2"), "argentine-primera-b", "argentina", 2);
        assertEquals(Detail.SQUADS, t2low.detail());
    }

    @Test
    void thePackStartCountryStillWins() {
        Value v = LeagueDetail.resolve(presets, DetailPresets.TIERS, Map.of(), "argentina", Map.of("argentina", "T3"),
                new Place(PRIMERA, "argentina", 1), LeagueDetail.baseline(PRIMERA, "argentina"));
        assertEquals(Detail.FULL, v.detail());
        assertEquals(Source.START, v.source());
    }

    @Test
    void anEnglish1888StartBuildsTheSameLeaguesAsBefore() {
        data.useStartSeason("1888-89");
        try {
            assertTrue(LeagueDetail.tiers(data).isEmpty(), "no tiers in the 1888 pack");
            for (com.rndmodgames.futtoboru.system.data.DataRecord c : data.all(GameData.COMPETITION)) {
                Integer level = data.competitionLevel(c.id());
                Value now = LeagueDetail.atBuild(data, c.id(), c.ref("country"), level);
                Value before = LeagueDetail.resolve(presets, DetailPresets.TIERS, Map.of(),
                        LeagueDetail.startCountry(data), Map.of(), new Place(c.id(), c.ref("country"),
                                level == null ? 1 : level),
                        LeagueDetail.baseline(c.id(), c.ref("country")));
                assertEquals(before, now, c.id());
            }
            DatabaseLoader.load(data, RandomSource.seeded(1888L));
            StringBuilder sb = new StringBuilder();
            for (FoundedLeague f : DatabaseLoader.getInstance().getFoundedLeagues()) {
                sb.append(f.competitionDataId()).append(';');
            }
            assertEquals(EXPECTED_FOUNDED, sb.toString(), "the leagues an 1888 career founds");
            assertEquals(EXPECTED_CLUBS, DatabaseLoader.getInstance().getClubs().size());
        } finally {
            data.useStartSeason(null);
            DatabaseLoader.resetDatabaseLoaderInstance();
        }
    }

    private static final String EXPECTED_FOUNDED = "scottish-league;football-league-third;football-league-third-north;football-league-third-south;irish-league;southern-league;southern-league-second;";
    private static final int EXPECTED_CLUBS = 65;
}
