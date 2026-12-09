package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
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
 * TAC65-10 (START_1965.md, ERA_RULES_1946_1966 6.4 ANY): in the instant result, from the any-reason rule, the AI takes
 * off the man whose name the referee took in the first half (before the trainer's own plan), between 60' and 80'; in
 * 1965-66 (injury only) it never does.
 */
class BookedManSubTests {

    private static final InstantSubstitutes.Rule ANY = new InstantSubstitutes.Rule(SubstituteReason.ANY, 1);
    private static final LocalDateTime SEASON_1965 = LocalDateTime.of(1965, 10, 2, 15, 0);
    private static final LocalDateTime SEASON_1968 = LocalDateTime.of(1968, 10, 5, 15, 0);
    private static final String LEAGUE = "football-league";

    @AfterEach
    void restore() {
        EraTestOverride.clear();
    }

    private static Club club(long id, long firstPerson) {
        return MatchEngineContractTests.club(id, firstPerson, 13);
    }

    private static TeamSheet sheet(Club club) {
        TeamSheet s = MatchEngineContractTests.sheet(club);
        List<Long> bench = new ArrayList<>();
        for (Player p : TeamSheets.available(club)) {
            if (!s.isSelected(p.getId())) {
                bench.add(p.getId());
            }
        }
        s.setBench(bench);
        return s;
    }

    private static Long booked(TeamSheet sheet, Club club, RandomSource rng) {
        return InstantSubstitutes.nameTaken(sheet, TeamSheets.squadById(club), List.of(), List.of(), List.of(), rng);
    }

    @Test
    void theBookedManComesOffBeforeTheTrainersPlan() {
        Club club = club(1, 100);
        TeamSheet sheet = sheet(club);
        int bookedSeen = 0;
        int noneSeen = 0;
        for (int seed = 0; seed < 40; seed++) {
            Long man = booked(sheet, club, RandomSource.seeded(seed).fork("booked:test"));
            List<Substitution> made = InstantSubstitutes.tactical(ANY, sheet, club, List.of(), List.of(), -1, null,
                    InstantSubstitutes.Quota.NONE, () -> RandomSource.seeded(5).fork("tactic-sub:test"),
                    RandomSource.seeded(seed).fork("booked:test"));
            assertEquals(1, made.size(), "seed " + seed);
            Substitution s = made.get(0);
            assertEquals(Substitution.Reason.TACTICAL, s.getReason());
            if (man == null) {
                noneSeen++;
                continue; // nobody booked: the trainer's plan (behind: an extra forward)
            }
            bookedSeen++;
            assertEquals(man, s.getOffId(), "the booked man goes off, seed " + seed);
            assertTrue(s.getMinute() >= InstantSubstitutes.BOOKED_FROM
                    && s.getMinute() < InstantSubstitutes.BOOKED_FROM + InstantSubstitutes.BOOKED_SPAN,
                    "" + s.getMinute());
            assertTrue(sheet.slotOf(man) > 0, "never the keeper");
        }
        assertTrue(bookedSeen > 0 && noneSeen > 0, "booked " + bookedSeen + ", none " + noneSeen);
    }

    @Test
    void withoutABookedStreamTheTrainersPlanIsUnchanged() {
        Club club = club(1, 100);
        TeamSheet sheet = sheet(club);
        // the old reading (no booked stream) is the trainer's plan, as before TAC65-10
        List<Substitution> plan = InstantSubstitutes.tactical(ANY, sheet, club, List.of(), List.of(), -1, null,
                InstantSubstitutes.Quota.NONE, () -> RandomSource.seeded(5).fork("tactic-sub:test"));
        List<Substitution> none = InstantSubstitutes.tactical(ANY, sheet, club, List.of(), List.of(), -1, null,
                InstantSubstitutes.Quota.NONE, () -> RandomSource.seeded(5).fork("tactic-sub:test"), null);
        assertEquals(plan.toString(), none.toString());
    }

    @Test
    void from1967TheAiSubsABookedManAndIn1965Never() throws IOException {
        EraTestOverride.load(shipped());
        assertEquals(SubstituteReason.INJURY,
                InstantSubstitutes.rule(SEASON_1965.toLocalDate(), LEAGUE).reason());
        assertEquals(SubstituteReason.ANY, InstantSubstitutes.rule(SEASON_1968.toLocalDate(), LEAGUE).reason());
        Club club = club(1, 100);
        Club away = club(2, 200);
        TeamSheet sheet = sheet(club);
        TeamSheet awaySheet = MatchEngineContractTests.sheet(away);
        Map<Long, Player> squad = TeamSheets.squadById(club);
        InstantMatchEngine engine = new InstantMatchEngine(IntervalWords.AI);
        int bookedOff = 0;
        for (int seed = 0; seed < 20; seed++) {
            RandomSource rng = RandomSource.seeded(seed).fork("match:k" + seed);
            MatchOutcome early = engine.play(fixture("k" + seed, club, away, SEASON_1965, sheet, awaySheet), rng);
            assertTrue(early.substitutions().stream().noneMatch(s -> s.getReason() == Substitution.Reason.TACTICAL),
                    "1965-66: injury only, seed " + seed + " " + early.substitutions());

            RandomSource later = RandomSource.seeded(seed).fork("match:k" + seed);
            Long man = InstantSubstitutes.nameTaken(sheet, squad, List.of(), List.of(), List.of(),
                    later.fork("booked:home"));
            MatchOutcome o = engine.play(fixture("k" + seed, club, away, SEASON_1968, sheet, awaySheet), later);
            if (man != null && o.substitutions().stream().noneMatch(s -> s.getReason() != Substitution.Reason.TACTICAL)) {
                Substitution s = o.substitutions().stream().filter(x -> club.getId().equals(x.getClubId()))
                        .findFirst().orElse(null);
                assertNotNull(s, "seed " + seed);
                assertEquals(man, s.getOffId(), "the booked man comes off, seed " + seed);
                bookedOff++;
            }
        }
        assertTrue(bookedOff > 0, "some 1968 match sees a booked man taken off");
    }

    private static MatchFixture fixture(String key, Club home, Club away, LocalDateTime when, TeamSheet homeSheet,
            TeamSheet awaySheet) {
        return new MatchFixture(key, home, away, when, MatchWeather.DRY, false, homeSheet, awaySheet, List.of(),
                List.of(), InjuryRules.DEFAULTS, null, LEAGUE);
    }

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
