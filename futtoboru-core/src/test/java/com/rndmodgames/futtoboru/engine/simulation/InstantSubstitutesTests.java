package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.InjuryKind;
import com.rndmodgames.futtoboru.data.MatchInjury;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.Substitution;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.era.EraTestOverride;
import com.rndmodgames.futtoboru.engine.era.PostwarRules.SubstituteReason;
import com.rndmodgames.futtoboru.engine.injuries.InjuryRules;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;

/**
 * SUB-03 (D73, ERA_RULES_1946_1966 6.2-6.4): the referee's check for each reason (INJURY, KEEPER, TACTICAL), the
 * stream untouched without a substitution, and the instant result playing the substitute for the remaining minutes
 * under a test era override.
 */
class InstantSubstitutesTests {

    private static final InstantSubstitutes.Rule INJURY = new InstantSubstitutes.Rule(SubstituteReason.INJURY, 1);
    private static final InstantSubstitutes.Rule KEEPER =
            new InstantSubstitutes.Rule(SubstituteReason.GOALKEEPER_INJURY, 1);
    private static final InstantSubstitutes.Rule ANY = new InstantSubstitutes.Rule(SubstituteReason.ANY, 1);
    private static final LocalDateTime POSTWAR = LocalDateTime.of(1965, 9, 4, 15, 0);

    @AfterEach
    void restore() {
        EraTestOverride.clear();
    }

    /** Contract-test club 1 (persons 100..113) plus a reserve keeper (person 114, player 5114). */
    private static Club club(long id, long firstPerson) {
        Club c = MatchEngineContractTests.club(id, firstPerson, 13);
        Person person = new Person();
        person.setId(firstPerson + 14);
        Player keeper = new Player();
        keeper.setId(firstPerson + 5000 + 14);
        keeper.setPerson(person);
        keeper.setPosition(Position.GOALKEEPER);
        float r = 12f; // the first keeper's level (13 + 0 % 3 - 1)
        keeper.setSpeed(r);
        keeper.setAcceleration(r);
        keeper.setStamina(r);
        keeper.setStrength(r);
        keeper.setKicking(r);
        keeper.setPassing(r);
        keeper.setDribbling(r);
        keeper.setShotStopping(r);
        c.getPlayers().add(keeper);
        return c;
    }

    /** The best eleven, with every fit reserve named on the bench (the reserve keeper last). */
    private static TeamSheet sheet(Club club, boolean bench) {
        TeamSheet s = MatchEngineContractTests.sheet(club);
        if (bench) {
            List<Long> reserves = new ArrayList<>();
            for (Player p : TeamSheets.available(club)) {
                if (!s.isSelected(p.getId())) {
                    reserves.add(p.getId());
                }
            }
            s.setBench(reserves);
        }
        return s;
    }

    private static Long personAt(Club club, TeamSheet sheet, int slot) {
        return TeamSheets.squadById(club).get(sheet.getPlayerId(slot)).getPerson().getId();
    }

    /** A stream supplier that counts how often it is asked. */
    private static Supplier<RandomSource> counting(AtomicInteger calls) {
        return () -> {
            calls.incrementAndGet();
            return RandomSource.seeded(7).fork("subs:test");
        };
    }

    @Test
    void noRuleOrNoBenchMakesNoSubstitutionAndDrawsNothing() {
        Club club = club(1, 100);
        AtomicInteger calls = new AtomicInteger();
        TeamSheet named = sheet(club, true);
        List<MatchInjury> hurt = List.of(new MatchInjury(personAt(club, named, 3), InjuryKind.CARRIED_OFF, 20, null, 9));
        assertTrue(InstantSubstitutes.decide(InstantSubstitutes.Rule.NONE, named, club, hurt, counting(calls))
                .isEmpty());
        assertTrue(InstantSubstitutes.decide(INJURY, sheet(club, false), club, hurt, counting(calls)).isEmpty());
        assertTrue(InstantSubstitutes.decide(INJURY, named, club, List.of(), counting(calls)).isEmpty(),
                "nobody hurt");
        assertEquals(0, calls.get(), "the stream is never forked without a substitution");
    }

    @Test
    void injuryReplacesAManCarriedOffOrAnEarlyPassengerButNotAKnock() {
        Club club = club(1, 100);
        TeamSheet sheet = sheet(club, true);
        Long back = personAt(club, sheet, 3);
        AtomicInteger calls = new AtomicInteger();
        List<Substitution> made = InstantSubstitutes.decide(INJURY, sheet, club,
                List.of(new MatchInjury(back, InjuryKind.CARRIED_OFF, 30, null, 9)), counting(calls));
        assertEquals(1, made.size());
        Substitution s = made.get(0);
        assertEquals(Substitution.Reason.INJURY, s.getReason());
        assertEquals(sheet.getPlayerId(3), s.getOffId());
        assertTrue(sheet.isOnBench(s.getOnId()), "a man of the bench comes on");
        Player on = TeamSheets.squadById(club).get(s.getOnId());
        assertTrue(on.getPosition() != Position.GOALKEEPER, "an outfield man for an outfield place");
        assertTrue(s.getMinute() >= 30 && s.getMinute() <= 30 + InstantSubstitutes.STOPPAGE_DELAY_MAX,
                "at the next stoppage: " + s.getMinute());
        assertEquals(1, calls.get(), "one fork for the side");

        assertTrue(InstantSubstitutes.decide(INJURY, sheet, club,
                List.of(new MatchInjury(back, InjuryKind.KNOCK, 30, null, 0)), counting(calls)).isEmpty(), "knock");
        assertTrue(InstantSubstitutes.decide(INJURY, sheet, club,
                List.of(new MatchInjury(back, InjuryKind.PASSENGER, InstantSubstitutes.PASSENGER_LATEST, null, 3)),
                counting(calls)).isEmpty(), "a late passenger plays on");
        assertEquals(1, InstantSubstitutes.decide(INJURY, sheet, club,
                List.of(new MatchInjury(back, InjuryKind.PASSENGER, 50, null, 3)), counting(calls)).size());
    }

    @Test
    void atMostMaxSubstitutesComeOn() {
        Club club = club(1, 100);
        TeamSheet sheet = sheet(club, true);
        List<MatchInjury> two = List.of(new MatchInjury(personAt(club, sheet, 3), InjuryKind.CARRIED_OFF, 20, null, 9),
                new MatchInjury(personAt(club, sheet, 8), InjuryKind.CARRIED_OFF, 40, null, 9));
        AtomicInteger calls = new AtomicInteger();
        List<Substitution> one = InstantSubstitutes.decide(INJURY, sheet, club, two, counting(calls));
        assertEquals(1, one.size());
        assertEquals(sheet.getPlayerId(3), one.get(0).getOffId(), "the first man hurt");
        List<Substitution> both = InstantSubstitutes.decide(new InstantSubstitutes.Rule(SubstituteReason.INJURY, 2),
                sheet, club, two, counting(calls));
        assertEquals(2, both.size());
        assertFalse(both.get(0).getOnId().equals(both.get(1).getOnId()), "two different men");
    }

    @Test
    void keeperRuleReplacesOnlyTheKeeperWithTheReserveKeeper() {
        Club club = club(1, 100);
        TeamSheet sheet = sheet(club, true);
        AtomicInteger calls = new AtomicInteger();
        assertTrue(InstantSubstitutes.decide(KEEPER, sheet, club,
                List.of(new MatchInjury(personAt(club, sheet, 3), InjuryKind.CARRIED_OFF, 20, null, 9)),
                counting(calls)).isEmpty(), "an outfield man is not replaced");
        assertEquals(0, calls.get());
        List<Substitution> made = InstantSubstitutes.decide(KEEPER, sheet, club,
                List.of(new MatchInjury(personAt(club, sheet, 0), InjuryKind.CARRIED_OFF, 20, null, 9)),
                counting(calls));
        assertEquals(1, made.size());
        assertEquals(Substitution.Reason.KEEPER, made.get(0).getReason());
        assertEquals(sheet.getPlayerId(0), made.get(0).getOffId());
        assertEquals(Position.GOALKEEPER, TeamSheets.squadById(club).get(made.get(0).getOnId()).getPosition(),
                "the reserve keeper, though named last");
    }

    @Test
    void anyMakesATacticalChangeForTheTiredestManAfterTheHour() {
        Club club = club(1, 100);
        TeamSheet sheet = sheet(club, true);
        Player tired = TeamSheets.squadById(club).get(sheet.getPlayerId(5));
        tired.setCondition(40.0);
        AtomicInteger calls = new AtomicInteger();
        List<Substitution> made = InstantSubstitutes.decide(ANY, sheet, club, List.of(), counting(calls));
        assertEquals(1, made.size());
        Substitution s = made.get(0);
        assertEquals(Substitution.Reason.TACTICAL, s.getReason());
        assertEquals(tired.getId(), s.getOffId());
        assertTrue(s.getMinute() >= InstantSubstitutes.TACTICAL_FROM
                && s.getMinute() < InstantSubstitutes.TACTICAL_FROM + InstantSubstitutes.TACTICAL_SPAN);
        List<Substitution> hurtFirst = InstantSubstitutes.decide(ANY, sheet, club,
                List.of(new MatchInjury(personAt(club, sheet, 3), InjuryKind.CARRIED_OFF, 20, null, 9)),
                counting(calls));
        assertEquals(1, hurtFirst.size());
        assertEquals(Substitution.Reason.INJURY, hurtFirst.get(0).getReason(), "a hurt man comes first");
    }

    @Test
    void theInstantResultPlaysTheSubstituteForTheRemainingMinutes() throws Exception {
        EraTestOverride.load(EraTestOverride.withSubstitutes(1, "GOALKEEPER_INJURY"));
        Club home = club(1, 100);
        Club away = club(2, 200);
        TeamSheet withBench = sheet(home, true);
        TeamSheet noBench = sheet(home, false);
        TeamSheet awaySheet = sheet(away, false);
        InstantMatchEngine engine = new InstantMatchEngine();
        int homeWith = 0;
        int homeWithout = 0;
        int awayWith = 0;
        int awayWithout = 0;
        for (int seed = 0; seed < 200; seed++) {
            List<MatchInjury> keeperOff = List.of(
                    new MatchInjury(personAt(home, noBench, 0), InjuryKind.CARRIED_OFF, 5, null, 14));
            MatchOutcome a = engine.play(new MatchFixture("k" + seed, home, away, POSTWAR, MatchWeather.DRY, false,
                    withBench, awaySheet, keeperOff, List.of(), InjuryRules.DEFAULTS),
                    RandomSource.seeded(seed).fork("match:k" + seed));
            MatchOutcome b = engine.play(new MatchFixture("k" + seed, home, away, POSTWAR, MatchWeather.DRY, false,
                    noBench, awaySheet, keeperOff, List.of(), InjuryRules.DEFAULTS),
                    RandomSource.seeded(seed).fork("match:k" + seed));
            assertEquals(1, a.substitutions().size());
            assertEquals(Substitution.Reason.KEEPER, a.substitutions().get(0).getReason());
            assertEquals(1L, a.substitutions().get(0).getClubId());
            assertTrue(b.substitutions().isEmpty());
            assertTrue(a.homeGoals() >= b.homeGoals() && a.awayGoals() <= b.awayGoals(),
                    "eleven men never do worse than ten on the same draws, seed " + seed);
            homeWith += a.homeGoals();
            homeWithout += b.homeGoals();
            awayWith += a.awayGoals();
            awayWithout += b.awayGoals();
        }
        assertTrue(homeWith > homeWithout && awayWith < awayWithout,
                "the substitute keeper keeps the side whole: " + homeWith + "-" + awayWith + " against "
                        + homeWithout + "-" + awayWithout);
    }

    @Test
    void anOverrideBeforeItsDateOrAnEmptyBenchChangesNothing() throws Exception {
        EraTestOverride.load(EraTestOverride.withSubstitutes(1, "INJURY"));
        Club home = club(1, 100);
        Club away = club(2, 200);
        TeamSheet withBench = sheet(home, true);
        TeamSheet noBench = sheet(home, false);
        TeamSheet awaySheet = sheet(away, false);
        List<MatchInjury> hurt = List.of(
                new MatchInjury(personAt(home, noBench, 4), InjuryKind.CARRIED_OFF, 12, null, 14));
        InstantMatchEngine engine = new InstantMatchEngine();
        LocalDateTime before = LocalDateTime.of(1965, 5, 1, 15, 0);
        for (int seed = 0; seed < 30; seed++) {
            MatchOutcome early = engine.play(new MatchFixture("e" + seed, home, away, before, MatchWeather.DRY, false,
                    withBench, awaySheet, hurt, List.of(), InjuryRules.DEFAULTS),
                    RandomSource.seeded(seed).fork("match:e" + seed));
            MatchOutcome plain = engine.play(new MatchFixture("e" + seed, home, away, before, MatchWeather.DRY, false,
                    noBench, awaySheet, hurt, List.of(), InjuryRules.DEFAULTS),
                    RandomSource.seeded(seed).fork("match:e" + seed));
            assertEquals(plain, early, "before the rule a bench changes nothing");
            MatchOutcome after = engine.play(new MatchFixture("e" + seed, home, away, POSTWAR, MatchWeather.DRY,
                    false, noBench, awaySheet, hurt, List.of(), InjuryRules.DEFAULTS),
                    RandomSource.seeded(seed).fork("match:e" + seed));
            assertTrue(after.substitutions().isEmpty(), "an empty bench under the rule");
        }
    }
}
