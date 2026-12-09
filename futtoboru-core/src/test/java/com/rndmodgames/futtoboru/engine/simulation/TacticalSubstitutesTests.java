package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.Substitution;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.era.EraRules;
import com.rndmodgames.futtoboru.engine.era.EraTestOverride;
import com.rndmodgames.futtoboru.engine.era.PostwarRules.SubstituteReason;
import com.rndmodgames.futtoboru.engine.injuries.InjuryRules;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.data.EraProfile;

/**
 * SUB-07 (D73, ERA_RULES_1946_1966 6.2 ANY, 6.4 AI use): tactical substitutes from 1967-68 (RP-18). The trainer's plan from
 * the half-time score (behind: a forward after 65'; one up: a defender after 80'; else a tired man after the hour),
 * the secretary's order at the interval accepted only under ANY, nothing before the rule, the foreigners-per-sheet
 * limit kept.
 */
class TacticalSubstitutesTests {

    private static final InstantSubstitutes.Rule ANY = new InstantSubstitutes.Rule(SubstituteReason.ANY, 1);
    private static final InstantSubstitutes.Rule INJURY = new InstantSubstitutes.Rule(SubstituteReason.INJURY, 1);
    private static final LocalDateTime BEFORE_ANY = LocalDateTime.of(1966, 4, 30, 15, 0);
    private static final LocalDateTime FROM_ANY = LocalDateTime.of(1967, 9, 2, 15, 0);
    private static final String LEAGUE = "football-league";

    @AfterEach
    void restore() {
        EraTestOverride.clear();
    }

    private static Club club(long id, long firstPerson) {
        return MatchEngineContractTests.club(id, firstPerson, 13);
    }

    /** The best eleven, every fit reserve on the bench. */
    private static TeamSheet sheet(Club club) {
        TeamSheet s = MatchEngineContractTests.sheet(club);
        s.setBench(reserves(club, s));
        return s;
    }

    private static List<Long> reserves(Club club, TeamSheet eleven) {
        List<Long> out = new ArrayList<>();
        for (Player p : TeamSheets.available(club)) {
            if (!eleven.isSelected(p.getId())) {
                out.add(p.getId());
            }
        }
        return out;
    }

    private static Position.Line lineOf(TeamSheet sheet, Long playerId) {
        for (int s = 0; s < 11; s++) {
            if (playerId.equals(sheet.getPlayerId(s))) {
                return sheet.position(s).getLine();
            }
        }
        return null;
    }

    private static Position.Line benchLine(Club club, Long playerId) {
        Position p = TeamSheets.squadById(club).get(playerId).getPosition();
        return p != null ? p.getLine() : null;
    }

    private static List<Substitution> trainer(TeamSheet sheet, Club club, int lead) {
        return InstantSubstitutes.tactical(ANY, sheet, club, List.of(), List.of(), lead, null,
                InstantSubstitutes.Quota.NONE, () -> RandomSource.seeded(5).fork("tactic-sub:test"));
    }

    @Test
    void behindAfterTheHourTheAiSendsOnAnExtraForward() {
        Club club = club(1, 100);
        TeamSheet sheet = sheet(club);
        boolean forwardOnBench = sheet.getBench().stream()
                .anyMatch(id -> benchLine(club, id) == Position.Line.FORWARD);
        assertTrue(forwardOnBench, "the test squad names a reserve forward");
        List<Substitution> made = trainer(sheet, club, -1);
        assertEquals(1, made.size());
        Substitution s = made.get(0);
        assertEquals(Substitution.Reason.TACTICAL, s.getReason());
        assertTrue(s.getMinute() >= InstantSubstitutes.BEHIND_FROM
                && s.getMinute() < InstantSubstitutes.BEHIND_FROM + InstantSubstitutes.BEHIND_SPAN, "" + s.getMinute());
        assertTrue(s.getMinute() > 60, "after 60'");
        assertEquals(Position.Line.FORWARD, benchLine(club, s.getOnId()), "a forward comes on");
        Position.Line off = lineOf(sheet, s.getOffId());
        assertTrue(off == Position.Line.BACK || off == Position.Line.HALF, "a defender goes off: " + off);
    }

    @Test
    void oneGoalUpTheAiProtectsTheLeadLate() {
        Club club = club(1, 100);
        TeamSheet sheet = sheet(club);
        List<Substitution> made = trainer(sheet, club, 1);
        assertEquals(1, made.size());
        Substitution s = made.get(0);
        assertTrue(s.getMinute() >= InstantSubstitutes.PROTECT_FROM, "" + s.getMinute());
        assertEquals(Position.Line.FORWARD, lineOf(sheet, s.getOffId()), "a forward goes off");
        Position.Line on = benchLine(club, s.getOnId());
        assertTrue(on == Position.Line.BACK || on == Position.Line.HALF, "a defender comes on: " + on);
    }

    @Test
    void levelOrWellAheadOnlyATiredManIsChanged() {
        Club club = club(1, 100);
        TeamSheet sheet = sheet(club);
        assertTrue(trainer(sheet, club, 0).isEmpty(), "nobody tired: the substitute is kept back");
        assertTrue(trainer(sheet, club, 3).isEmpty());
        Player tired = TeamSheets.squadById(club).get(sheet.getPlayerId(7));
        tired.setCondition(40.0);
        List<Substitution> made = trainer(sheet, club, 0);
        assertEquals(1, made.size());
        assertEquals(tired.getId(), made.get(0).getOffId());
        assertTrue(made.get(0).getMinute() >= InstantSubstitutes.TACTICAL_FROM);
    }

    @Test
    void aSideWithItsSubstituteUsedMakesNoTacticalChange() {
        Club club = club(1, 100);
        TeamSheet sheet = sheet(club);
        List<Substitution> used = List.of(new Substitution(club.getId(), 30, sheet.getPlayerId(3),
                sheet.getBench().get(0), Substitution.Reason.INJURY));
        assertSame(used, InstantSubstitutes.tactical(ANY, sheet, club, List.of(), used, -2, null,
                InstantSubstitutes.Quota.NONE, () -> RandomSource.seeded(1)));
    }

    @Test
    void nothingBeforeTheAnyRule() throws Exception {
        Club club = club(1, 100);
        TeamSheet sheet = sheet(club);
        assertSame(List.<Substitution>of(), InstantSubstitutes.tactical(INJURY, sheet, club, List.of(), List.of(), -1,
                null, InstantSubstitutes.Quota.NONE, () -> {
                    throw new AssertionError("no draw before ANY");
                }));
        // the shipped data: the Football League's injury rule in 1965-66, any reason from 1967-68 (RP-18)
        EraTestOverride.load(shipped());
        assertEquals(SubstituteReason.INJURY, InstantSubstitutes.rule(BEFORE_ANY.toLocalDate(), LEAGUE).reason());
        assertEquals(SubstituteReason.ANY, InstantSubstitutes.rule(FROM_ANY.toLocalDate(), LEAGUE).reason());
        assertEquals(SubstituteReason.NONE,
                InstantSubstitutes.rule(LocalDate.of(1964, 9, 5), LEAGUE).reason());
        // 1965-66: with a man tired and nobody hurt, a bench changes no result (draw for draw)
        Club away = club(2, 200);
        TeamSheet awaySheet = MatchEngineContractTests.sheet(away);
        TeamSheet bare = MatchEngineContractTests.sheet(club);
        TeamSheets.squadById(club).get(sheet.getPlayerId(7)).setCondition(40.0);
        InstantMatchEngine engine = new InstantMatchEngine(IntervalWords.AI);
        for (int seed = 0; seed < 20; seed++) {
            MatchOutcome withBench = engine.play(fixture("b" + seed, club, away, BEFORE_ANY, sheet, awaySheet),
                    RandomSource.seeded(seed).fork("match:b" + seed));
            MatchOutcome noBench = engine.play(fixture("b" + seed, club, away, BEFORE_ANY, bare, awaySheet),
                    RandomSource.seeded(seed).fork("match:b" + seed));
            assertEquals(noBench, withBench, "before ANY no tactical change, seed " + seed);
            assertTrue(withBench.substitutions().isEmpty());
        }
        // 1967-68: the tired man is changed by the trainer
        MatchOutcome later = engine.play(fixture("c", club, away, FROM_ANY, sheet, awaySheet),
                RandomSource.seeded(3).fork("match:c"));
        assertTrue(later.substitutions().stream().anyMatch(s -> s.getReason() == Substitution.Reason.TACTICAL),
                "" + later.substitutions());
    }

    @Test
    void thePlayersOrderIsAcceptedOnlyFromTheAnyDate() throws Exception {
        Club club = club(1, 100);
        TeamSheet sheet = sheet(club);
        Long offId = sheet.getPlayerId(4);
        Long onId = sheet.getBench().get(0);
        InstantSubstitutes.Order order = new InstantSubstitutes.Order(offId, onId);
        assertTrue(InstantSubstitutes.tactical(INJURY, sheet, club, List.of(), List.of(), 0, order,
                InstantSubstitutes.Quota.NONE, () -> RandomSource.seeded(1)).isEmpty(), "refused under INJURY");
        List<Substitution> made = InstantSubstitutes.tactical(ANY, sheet, club, List.of(), List.of(), 2, order,
                InstantSubstitutes.Quota.NONE, () -> RandomSource.seeded(1));
        assertEquals(1, made.size());
        assertEquals(offId, made.get(0).getOffId());
        assertEquals(onId, made.get(0).getOnId());
        assertEquals(InstantMatchEngine.HALF, made.get(0).getMinute(), "on at the change of ends");
        assertEquals(Substitution.Reason.TACTICAL, made.get(0).getReason());
        assertTrue(InstantSubstitutes.tactical(ANY, sheet, club, List.of(), List.of(), -1,
                InstantSubstitutes.Order.KEEP, InstantSubstitutes.Quota.NONE, () -> RandomSource.seeded(1)).isEmpty(),
                "keep the eleven: no change even when behind");
        assertTrue(InstantSubstitutes.tactical(ANY, sheet, club, List.of(), List.of(), 0,
                new InstantSubstitutes.Order(offId, sheet.getPlayerId(5)), InstantSubstitutes.Quota.NONE,
                () -> RandomSource.seeded(1)).isEmpty(), "a man of the eleven is not a substitute");

        // through the instant result and the interval seam, on the shipped data
        EraTestOverride.load(shipped());
        Club away = club(2, 200);
        TeamSheet awaySheet = MatchEngineContractTests.sheet(away);
        InstantMatchEngine engine = new InstantMatchEngine(
                state -> new IntervalDecisions(null, null, Map.of(), Map.of(), null, null, order, null));
        MatchOutcome before = engine.play(fixture("o", club, away, BEFORE_ANY, sheet, awaySheet),
                RandomSource.seeded(9).fork("match:o"));
        assertTrue(before.substitutions().isEmpty(), "1965-66: the order is refused " + before.substitutions());
        MatchOutcome after = engine.play(fixture("o", club, away, FROM_ANY, sheet, awaySheet),
                RandomSource.seeded(9).fork("match:o"));
        assertEquals(1, after.substitutions().size(), "" + after.substitutions());
        assertEquals(offId, after.substitutions().get(0).getOffId());
        assertEquals(InstantMatchEngine.HALF, after.substitutions().get(0).getMinute());
    }

    @Test
    void theForeignersLimitStillHolds() {
        Club club = club(1, 100);
        TeamSheet eleven = MatchEngineContractTests.sheet(club);
        Long foreignSub = reserves(club, eleven).get(0);
        TeamSheet sheet = MatchEngineContractTests.sheet(club);
        sheet.setBench(new ArrayList<>(List.of(foreignSub)));
        Set<Long> foreign = new HashSet<>(Set.of(eleven.getPlayerId(1), eleven.getPlayerId(2), foreignSub));
        InstantSubstitutes.Quota two = new InstantSubstitutes.Quota(2, p -> foreign.contains(p.getId()));
        Long homeMan = sheet.getPlayerId(5);
        assertTrue(InstantSubstitutes.tactical(ANY, sheet, club, List.of(), List.of(), 0,
                new InstantSubstitutes.Order(homeMan, foreignSub), two, () -> RandomSource.seeded(1)).isEmpty(),
                "a third foreigner is refused");
        TeamSheets.squadById(club).get(homeMan).setCondition(30.0);
        assertTrue(InstantSubstitutes.tactical(ANY, sheet, club, List.of(), List.of(), -1, null, two,
                () -> RandomSource.seeded(1)).stream().noneMatch(s -> s.getOnId().equals(foreignSub)
                        && !foreign.contains(s.getOffId())), "the trainer keeps the limit too");
        List<Substitution> swap = InstantSubstitutes.tactical(ANY, sheet, club, List.of(), List.of(), 0,
                new InstantSubstitutes.Order(eleven.getPlayerId(1), foreignSub), two, () -> RandomSource.seeded(1));
        assertEquals(1, swap.size(), "a foreigner for a foreigner is allowed");
    }

    @Test
    void theIntervalChoiceIsOpenOnlyUnderAny() {
        Club club = club(1, 100);
        TeamSheet sheet = sheet(club);
        InstantSubstitutes.TacticalAt at = InstantSubstitutes.tacticalAt(ANY, sheet, club, List.of(), -1,
                InstantSubstitutes.Quota.NONE);
        assertTrue(at.open());
        assertEquals(11, at.field().size());
        assertEquals(sheet.getBench(), at.bench());
        assertEquals(InstantSubstitutes.Plan.FORWARD, at.advice().plan());
        assertNotNull(at.advice().offId(), "the trainer names the man");
        assertFalse(InstantSubstitutes.tacticalAt(INJURY, sheet, club, List.of(), -1, InstantSubstitutes.Quota.NONE)
                .open());
        assertSame(InstantSubstitutes.TacticalAt.NONE,
                InstantSubstitutes.tacticalAt(INJURY, sheet, club, List.of(), -1, InstantSubstitutes.Quota.NONE));
    }

    private static MatchFixture fixture(String key, Club home, Club away, LocalDateTime when, TeamSheet homeSheet,
            TeamSheet awaySheet) {
        return new MatchFixture(key, home, away, when, MatchWeather.DRY, false, homeSheet, awaySheet, List.of(),
                List.of(), InjuryRules.DEFAULTS, null, LEAGUE);
    }

    /** The shipped era profile alone (baseline and events), as the game reads it. */
    private static EraProfile shipped() throws IOException {
        return EraProfile.parse(read("gamedata/core/era/baseline.json"),
                List.of(read("gamedata/core/era/events.json")));
    }

    private static String read(String path) throws IOException {
        try (InputStream in = EraRules.class.getClassLoader().getResourceAsStream(path)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
