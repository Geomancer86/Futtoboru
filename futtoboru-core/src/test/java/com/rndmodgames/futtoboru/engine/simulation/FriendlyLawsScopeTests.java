package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.engine.era.EraRules;
import com.rndmodgames.futtoboru.engine.era.PostwarRules;
import com.rndmodgames.futtoboru.engine.era.PostwarRules.SubstituteReason;
import com.rndmodgames.futtoboru.system.data.EraProfile;

/**
 * POL-01: a friendly (no competition) reads the era default for the home club's country, never a rule scoped to a
 * competition. On 1 Sep 1965 the Football League allows one substitute for an injured man; a friendly the same day
 * allows none, in the instant result and the ECS engine alike. Argentina's own country rule (1959) still reaches an
 * Argentine home club's friendly.
 */
class FriendlyLawsScopeTests {

    private static final LocalDate DAY = LocalDate.of(1965, 9, 1);
    private static final String LEAGUE = "football-league";

    private static Club clubOf(long id, String country) {
        Club club = MatchEngineContractTests.club(id, id * 100, 12);
        Country c = new Country();
        c.setDataId(country);
        club.setCountry(c);
        return club;
    }

    private static MatchFixture fixture(String country, String competition) {
        Club home = clubOf(1, country);
        Club away = clubOf(2, country);
        return new MatchFixture("pol-01", home, away, DAY.atTime(15, 0),
                new MatchWeather(com.rndmodgames.futtoboru.match.ecs.Surface.DRY, 0.0), false,
                MatchEngineContractTests.fixture(new MatchWeather(com.rndmodgames.futtoboru.match.ecs.Surface.DRY, 0.0))
                        .homeSheet(),
                MatchEngineContractTests.fixture(new MatchWeather(com.rndmodgames.futtoboru.match.ecs.Surface.DRY, 0.0))
                        .awaySheet(),
                List.of(), List.of(), null, null, competition);
    }

    @Test
    void aFriendlyGetsNoSubstituteWhereTheLeagueDoes() {
        assertTrue(InstantSubstitutes.rule(DAY, LEAGUE, "england").allows(), "the League allows one that day");
        InstantSubstitutes.Rule friendly = InstantSubstitutes.rule(DAY, null, "england");
        assertFalse(friendly.allows(), "a friendly takes the era default, not the League rule");
        assertEquals(SubstituteReason.NONE, friendly.reason());
        assertEquals(0, friendly.max());
    }

    @Test
    void theInstantResultReadsTheFixturesScope() {
        assertTrue(InstantSubstitutes.rule(fixture("england", LEAGUE)).allows());
        assertFalse(InstantSubstitutes.rule(fixture("england", null)).allows());
    }

    @Test
    void theEcsEngineReadsTheSameScope() {
        EraProfile.Resolved league = EcsMatchEngineAdapter.scopedEra(DAY, LEAGUE, "england");
        EraProfile.Resolved friendly = EcsMatchEngineAdapter.scopedEra(DAY, null, "england");
        assertEquals(SubstituteReason.INJURY, PostwarRules.substituteReason(league));
        assertEquals(SubstituteReason.NONE, PostwarRules.substituteReason(friendly));
        EraProfile.Resolved shared = EraRules.matchAt(DAY, null, "england");
        assertEquals(PostwarRules.substituteReason(shared), PostwarRules.substituteReason(friendly));
        assertEquals(PostwarRules.maxSubstitutes(shared), PostwarRules.maxSubstitutes(friendly));
    }

    @Test
    void aHomeClubAbroadUsesItsCountrysDefault() {
        LocalDate day = LocalDate.of(1960, 1, 9); // after the AFA's May 1959 injured-keeper rule
        InstantSubstitutes.Rule argentine = InstantSubstitutes.rule(day, null, "argentina");
        assertEquals(SubstituteReason.GOALKEEPER_INJURY, argentine.reason());
        assertTrue(argentine.allows());
        assertFalse(InstantSubstitutes.rule(day, null, "england").allows(), "an English friendly that day has none");
        assertFalse(InstantSubstitutes.rule(day, null, null).allows(), "an unknown country matches no country rule");
        // the fixture's home club decides, the away club does not
        MatchFixture abroad = new MatchFixture("pol-01-abroad", clubOf(1, "argentina"), clubOf(2, "england"),
                LocalDateTime.of(1960, 1, 9, 15, 0), new MatchWeather(com.rndmodgames.futtoboru.match.ecs.Surface.DRY, 0.0),
                false, fixture("england", null).homeSheet(), fixture("england", null).awaySheet());
        assertTrue(InstantSubstitutes.rule(abroad).allows());
        assertEquals(SubstituteReason.GOALKEEPER_INJURY,
                PostwarRules.substituteReason(EcsMatchEngineAdapter.scopedEra(day, null, "argentina")));
    }

    @Test
    void aCompetitionMatchKeepsItsOwnScope() {
        // a League match is read as before: the competition's own country, whatever the home country passed in
        assertEquals(PostwarRules.substituteReason(EraRules.at(DAY, LEAGUE)),
                PostwarRules.substituteReason(EraRules.matchAt(DAY, LEAGUE, "argentina")));
    }
}
