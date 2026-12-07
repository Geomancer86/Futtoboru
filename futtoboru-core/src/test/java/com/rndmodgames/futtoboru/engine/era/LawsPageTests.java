package com.rndmodgames.futtoboru.engine.era;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.engine.era.LawsPage.Change;
import com.rndmodgames.futtoboru.engine.era.LawsPage.Laws;
import com.rndmodgames.futtoboru.ui.LanguageBundleKeysTest;

/**
 * POL-06: the laws page's model, for 1888-89 (the three-player offside, no penalty kicks, no nets, no cards, umpires
 * and a referee off the pitch), 1891-92 (what changes on 1 September), and a 1965 League against a friendly.
 */
class LawsPageTests extends BaseTest {

    private static final String LEAGUE = "football-league";

    private static List<String> changeKeys(Laws laws) {
        return laws.changes().stream().map(c -> c.line().key()).collect(Collectors.toList());
    }

    private static Change change(Laws laws, String key) {
        return laws.changes().stream().filter(c -> c.line().key().equals(key)).findFirst().orElse(null);
    }

    @Test
    void the188889LeagueSeasonHasTheOldLaws() {
        Laws laws = LawsPage.build(LocalDate.of(1888, 10, 18), LEAGUE, "england", true);
        assertTrue(laws.has("season_laws_offside_3"), "the three-player rule");
        assertFalse(laws.has("season_laws_offside_2"));
        assertTrue(laws.has("season_laws_penalty_none"), "no penalty kicks before 1891");
        assertFalse(laws.has("season_laws_penalty_kick"));
        assertTrue(laws.has("season_laws_nets_no"), "no nets until 1891");
        assertTrue(laws.has("season_laws_no_cards"), "no cards");
        assertTrue(laws.has("season_laws_officials_umpires"), "an umpire a side and a referee off the pitch");
        assertTrue(laws.has("season_laws_subs_none"));
        assertTrue(laws.has("season_laws_points"));
        assertEquals(LocalDate.of(1889, 6, 30), laws.seasonEnd());
        // a penalty kick and nets are next season's (September 1891), not a change of this one
        assertFalse(changeKeys(laws).contains("season_laws_penalty_kick"), changeKeys(laws).toString());
        assertFalse(changeKeys(laws).contains("season_laws_nets_yes"));
        assertNotNull(laws.topic("offside"));
        assertEquals(List.of("season_laws_offside_3", "season_laws_offside_own_half_yes",
                "season_laws_offside_throw_yes"),
                laws.topic("offside").stream().map(l -> l.key()).collect(Collectors.toList()));
    }

    @Test
    void the189192SeasonChangesOnTheFirstOfSeptember() {
        LocalDate july = LocalDate.of(1891, 7, 15);
        Laws laws = LawsPage.build(july, LEAGUE, "england", true);
        assertTrue(laws.has("season_laws_penalty_none") || laws.has("season_laws_penalty_debated"));
        assertTrue(laws.has("season_laws_nets_no"));
        Change nets = change(laws, "season_laws_nets_yes");
        assertNotNull(nets, "goal nets are dated: " + changeKeys(laws));
        assertEquals(LocalDate.of(1891, 9, 1), nets.from());
        assertEquals("goals", nets.line().topic());
        Change kick = change(laws, "season_laws_penalty_kick");
        assertNotNull(kick, "the penalty kick is dated: " + changeKeys(laws));
        assertEquals(LocalDate.of(1891, 9, 1), kick.from());
        assertNotNull(change(laws, "season_laws_officials_referee"), "the referee comes on the pitch");
        // once the season is on, the same rules are in force and nothing is left to change
        Laws october = LawsPage.build(LocalDate.of(1891, 10, 10), LEAGUE, "england", true);
        assertTrue(october.has("season_laws_nets_yes"));
        assertTrue(october.has("season_laws_penalty_kick"));
        assertTrue(october.has("season_laws_officials_referee"));
        assertTrue(october.changes().isEmpty(), changeKeys(october).toString());
        assertTrue(october.sameAs(october));
        assertFalse(october.sameAs(laws));
    }

    @Test
    void a1965LeagueHasASubstituteAndAFriendlyReadsTheEraDefault() {
        LocalDate day = LocalDate.of(1965, 10, 2);
        Laws league = LawsPage.build(day, LEAGUE, "england", true);
        assertTrue(league.has("season_laws_subs_injury"), league.topic("substitutes").toString());
        assertEquals(1, league.topic("substitutes").get(0).args().get(0));
        assertTrue(league.has("season_laws_offside_2"), "the two-player rule since 1925");
        assertTrue(league.has("season_laws_no_cards"), "no cards before the 1970s");
        assertTrue(league.has("season_laws_penalty_kick"));
        assertTrue(league.has("season_laws_officials_referee"));
        Laws friendly = LawsPage.build(day, null, "england", false);
        assertFalse(friendly.has("season_laws_subs_injury"), "the League's substitute is a competition rule");
        assertTrue(friendly.has("season_laws_subs_none"), friendly.topic("substitutes").toString());
        assertTrue(friendly.topic("table").isEmpty(), "no points in a friendly");
        assertFalse(league.sameAs(friendly));
    }

    @Test
    void everyLineHasItsWordsInTheBundles() throws Exception {
        for (LocalDate day : List.of(LocalDate.of(1888, 10, 18), LocalDate.of(1891, 7, 15), LocalDate.of(1912, 10, 1),
                LocalDate.of(1930, 10, 1), LocalDate.of(1965, 10, 2), LocalDate.of(1967, 7, 1))) {
            Laws laws = LawsPage.build(day, LEAGUE, "england", true);
            for (var line : laws.inForce()) {
                LanguageBundleKeysTest.assertKeyInAllBundles(line.key());
                LanguageBundleKeysTest.assertKeyInAllBundles(LawsPage.topicKey(line.topic()));
            }
            for (Change c : laws.changes()) {
                LanguageBundleKeysTest.assertKeyInAllBundles(c.line().key());
            }
        }
    }
}
