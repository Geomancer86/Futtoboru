package com.rndmodgames.futtoboru.engine.regen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.HypeClaim;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.StaffJudgement;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.Observers;
import com.rndmodgames.futtoboru.engine.recruitment.Perception;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * FIX-B14-STALL (D31): the Monday hype step ({@code regen.hype}) let every rival club's staff weigh every other club's
 * young men, and each weighing sorted the whole club list again and scanned every claim: a 1965 world (some hundreds of
 * clubs) spent over a minute a Monday on it, and NewGame1965HeadlessTest ran past an hour. In miniature: a world of 400
 * clubs talks through four Mondays inside three seconds (about ten before the fix), and the week's claim index keeps
 * exactly the caps of {@link Hype#roomFor}.
 */
class HypeWeekTests extends BaseTest {

    private static final LocalDate MONDAY = LocalDate.of(1889, 9, 2);
    private static final int CLUBS = 400;

    /** CLUBS clubs, each with one watched young man (shaped like the star) and one committee man */
    private static SaveGame bigWorld() {
        SaveGame g = HypeTests.world(false);
        List<Club> clubs = new ArrayList<>();
        for (long i = 1; i <= CLUBS; i++) {
            Club c = HypeTests.club(i, 1000 + i, 12);
            clubs.add(c);
        }
        g.setAllClubs(clubs);
        for (Club c : clubs) {
            for (Observers.Observer o : Observers.committee(c)) {
                Perception.watch(g, o.key(), c.getPlayers().get(0), 900f);
            }
        }
        return g;
    }

    @Test
    void aWorldOfFourHundredClubsTalksThroughFourMondaysInSeconds() {
        SaveGame g = bigWorld();
        assertTimeoutPreemptively(Duration.ofSeconds(3), () -> HypeTests.mondays(g, 4, 1965L),
                "four Mondays of hype for " + CLUBS + " clubs");
        assertFalse(g.getHypeClaims().isEmpty(), "the talk still happens");
    }

    @Test
    void theSameSeedGivesTheSameClaimsInABigWorld() {
        SaveGame a = bigWorld();
        SaveGame b = bigWorld();
        HypeTests.mondays(a, 2, 7L);
        HypeTests.mondays(b, 2, 7L);
        assertEquals(a.getHypeClaims(), b.getHypeClaims());
    }

    @Test
    void theWeeksIndexKeepsTheCapsOfRoomFor() {
        SaveGame g = HypeTests.world(false);
        int season = ContractCalendar.seasonOf(MONDAY);
        RandomSource rng = RandomSource.seeded(3L);
        List<Player> men = new ArrayList<>();
        for (long id = 1; id <= 6; id++) {
            men.add(HypeTests.youngMan(500 + id, 1871, 0.75));
        }
        String[] kinds = { HypeClaim.BY_OWN, HypeClaim.BY_RIVAL, HypeClaim.BY_PRESS, HypeClaim.BY_TALK };
        List<Hype.Voice> voices = new ArrayList<>();
        for (int i = 0; i < 12; i++) {
            String kind = kinds[i % kinds.length];
            String key = HypeClaim.BY_PRESS.equals(kind) ? "paper:c" + (i % 2) : "v" + i;
            voices.add(new Hype.Voice(new Observers.Observer(key, Observers.COMMITTEE, key,
                    new StaffJudgement(10, 10, 10, 10, null, List.of())), kind, (long) (i % 3), 0.0));
        }
        for (int n = 0; n < 40; n++) {
            Hype.Voice v = voices.get(rng.nextInt(voices.size()));
            Player p = men.get(rng.nextInt(men.size()));
            HypeClaim c = new HypeClaim();
            c.setSubject(p.getId());
            c.setBy(v.key());
            c.setByKind(v.kind());
            c.setClubId(HypeClaim.BY_PRESS.equals(v.kind()) ? null : v.clubId());
            c.setSeason(rng.nextInt(3) == 0 ? season - 1 : season);
            c.setDate(MONDAY);
            if (rng.nextInt(3) == 0) {
                c.setFadedOn(MONDAY);
            }
            g.getHypeClaims().add(c);
            Hype.Week week = new Hype.Week(g, g.getAllClubs(), season);
            for (Hype.Voice w : voices) {
                for (Player q : men) {
                    assertEquals(Hype.roomFor(g, w, q, season), week.roomFor(w, q),
                            "voice " + w.key() + " (" + w.kind() + ") on " + q.getId() + " after " + (n + 1));
                }
            }
        }
    }
}
