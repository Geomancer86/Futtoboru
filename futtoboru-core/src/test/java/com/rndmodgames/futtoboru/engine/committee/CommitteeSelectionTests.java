package com.rndmodgames.futtoboru.engine.committee;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.CommitteeChange;
import com.rndmodgames.futtoboru.data.CommitteeMember;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.StaffJudgement;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.club.ClubRoles;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.team.TeamRatings;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;

/**
 * MGR-06 (MANAGER_CAREER §3.1): where the committee holds selection it may put a favourite in the eleven with a why
 * line; the secretary may stand firm on one man (the committee gives way, its confidence falls by a seeded cost);
 * where the top post holds selection nothing changes; an AI club goes through the same code.
 */
@Tag("slow")
class CommitteeSelectionTests extends BaseTest {

    private static final LocalDateTime DAY = LocalDateTime.of(1888, 11, 3, 15, 0);

    private SaveGame game;
    private Club club;
    private TeamSheet sheet;
    private Map<String, Double> sure;
    private Player outsider;
    private Player localMan;
    private int outsiderSlot;

    @BeforeEach
    void setUp() {
        application.setSeed(1888L);
        game = NewGameFixture.newGame(application);
        club = game.getCurrentClub();
        biasedCommittee(club, 10);
        sheet = TeamSheets.bestSuggestion(club);
        // one named man (not the captain) is a Scot; one fit man off the sheet is English: a local man
        Country england = DatabaseLoader.getInstance().getCountryByDataId("england");
        Country scotland = DatabaseLoader.getInstance().getCountryByDataId("scotland");
        club.setCountry(england);
        // the place (not the captain's) where the best man off the sheet comes closest to the named man
        Map<Long, Player> squad = TeamSheets.squadById(club);
        outsiderSlot = -1;
        double closest = Double.MAX_VALUE;
        for (int s = 1; s < TeamShape.SLOTS; s++) {
            Long id = sheet.getPlayerId(s);
            if (id == null || id.equals(sheet.getCaptainId())) {
                continue;
            }
            int slot = s;
            double rival = TeamSheets.available(club).stream().filter(p -> !sheet.isSelected(p.getId()))
                    .mapToDouble(p -> TeamRatings.inSlot(p, sheet.position(slot))).max().orElse(0);
            double gap = Math.abs(TeamRatings.inSlot(squad.get(id), sheet.position(s)) - rival);
            if (gap < closest) {
                closest = gap;
                outsiderSlot = s;
            }
        }
        assertTrue(closest < 1.0, "a close rival for some place: " + closest);
        for (int s = 0; s < TeamShape.SLOTS; s++) {
            Player p = squad.get(sheet.getPlayerId(s));
            if (p != null) {
                p.getPerson().setCountry(s == outsiderSlot ? scotland : england);
            }
        }
        outsider = squad.get(sheet.getPlayerId(outsiderSlot));
        for (Player p : TeamSheets.available(club)) {
            if (!sheet.isSelected(p.getId())) {
                p.getPerson().setCountry(scotland);
            }
        }
        localMan = TeamSheets.available(club).stream().filter(p -> !sheet.isSelected(p.getId()))
                .max(Comparator.comparingDouble(p -> TeamRatings.inSlot(p, sheet.position(outsiderSlot))))
                .orElseThrow();
        localMan.getPerson().setCountry(england);
        sure = CommitteeSelection.defaults();
        sure.putAll(CommitteeNight.defaults());
        sure.put(CommitteeSelection.FAVOUR_RATE_BASE, 1.0);
        sure.put(CommitteeSelection.FAVOUR_RATE_MAX, 1.0);
        sure.put(CommitteeSelection.FAVOUR_WEIGHT, 100.0); // the committee would play its local man at any price
    }

    /** a committee of five men who all like a local lad, at this confidence, the secretary long in his post */
    static void biasedCommittee(Club club, int confidence) {
        ClubCommittee committee = new ClubCommittee();
        committee.setConfidence(confidence);
        committee.setSecretarySince(DAY.minusDays(90));
        for (int i = 0; i < 5; i++) {
            CommitteeMember m = new CommitteeMember();
            m.setJudgement(new StaffJudgement(10, 10, 10, 10, StaffJudgement.BIAS_LOCAL, List.of()));
            committee.getMembers().add(m);
        }
        club.setCommittee(committee);
    }

    private CommitteeChange favour(Map<String, Double> rules, CommitteeChange night) {
        return CommitteeSelection.favourChange(rules, club, sheet, DAY, RandomSource.seeded(1L), "m1", night,
                Set.of());
    }

    private Match match(long id) {
        Match m = new Match();
        m.setId(id);
        m.setHomeClubId(club.getId());
        m.setAwayClubId(-1L);
        m.setMatchDateTime(DAY);
        return m;
    }

    @Test
    void theCommitteePutsInItsLocalManWithAWhyLine() {
        CommitteeChange change = favour(sure, null);
        assertNotNull(change);
        assertEquals(outsiderSlot, change.getSlot());
        assertEquals(outsider.getId(), change.getOutPlayerId());
        assertEquals(localMan.getId(), change.getInPlayerId());
        assertEquals("favour_local", change.getReason());
        assertTrue(CommitteeSelection.isFavour(change));
        String why = TeamSheets.committeeNightLine(change, club, sheet);
        assertTrue(why.contains(TeamSheets.nameOf(localMan)) && why.contains(TeamSheets.nameOf(outsider))
                && why.contains("local man"), why);
        assertFalse(why.contains("committee_night"), why);
    }

    @Test
    void atMostTwoPlacesChangeAndNeverTheCaptainsOrTheSamePlace() {
        Map<String, Double> rules = new HashMap<>(sure);
        rules.put(CommitteeNight.RATE_BASE, 1.0);
        rules.put(CommitteeNight.RATE_MAX, 1.0);
        rules.put(CommitteeNight.MIN_GAIN, 0.0);
        CommitteeChange night = CommitteeNight.evaluate(rules, club, sheet, DAY, RandomSource.seeded(1L), "m1");
        CommitteeChange fav = favour(rules, night);
        TeamSheet before = sheet.copy();
        CommitteeNight.apply(sheet, night);
        CommitteeNight.apply(sheet, fav);
        int differing = 0;
        for (int s = 0; s < TeamShape.SLOTS; s++) {
            differing += Objects.equals(before.getPlayerId(s), sheet.getPlayerId(s)) ? 0 : 1;
        }
        assertTrue(differing <= 2, "two places at most: " + differing);
        if (night != null && fav != null) {
            assertNotEquals(night.getSlot(), fav.getSlot());
            assertNotEquals(night.getInPlayerId(), fav.getInPlayerId());
        }
        assertEquals(before.getCaptainId(), sheet.getCaptainId());
    }

    @Test
    void noFavouriteWhenConfidentOrWithoutABiasOrInANewPost() {
        club.getCommittee().setConfidence(30); // at the favour threshold
        assertNull(favour(sure, null));
        club.getCommittee().setConfidence(10);
        club.getCommittee().setSecretarySince(DAY.minusDays(10));
        assertNull(favour(sure, null));
        club.getCommittee().setSecretarySince(DAY.minusDays(90));
        club.getCommittee().getMembers().forEach(m -> m.setJudgement(null));
        assertNull(favour(sure, null), "no committee man with a judgement: no shared bias");
    }

    @Test
    void theSameSeedGivesTheSameFavourite() {
        Map<String, Double> rules = CommitteeSelection.defaults();
        rules.putAll(CommitteeNight.defaults());
        for (long seed = 0; seed < 30; seed++) {
            CommitteeChange a = CommitteeSelection.favourChange(rules, club, sheet, DAY, RandomSource.seeded(seed),
                    "m1", null, Set.of());
            CommitteeChange b = CommitteeSelection.favourChange(rules, club, sheet, DAY, RandomSource.seeded(seed),
                    "m1", null, Set.of());
            assertEquals(a == null, b == null);
            if (a != null) {
                assertEquals(a.getInPlayerId(), b.getInPlayerId());
            }
        }
    }

    @Test
    void standingFirmKeepsTheManAndCostsASeededConfidence() {
        club.getCommittee().setConfidence(25);
        Match m = match(901L);
        int cost = CommitteeSelection.standFirm(sure, m, club, outsider.getId(), DAY, RandomSource.seeded(5L));
        assertTrue(cost >= 3 && cost <= 6, "cost " + cost);
        assertEquals(cost, CommitteeSelection.standFirmCost(sure, club.getId(), "901", RandomSource.seeded(5L)),
                "the same seed, the same cost");
        assertEquals(25 - cost, club.getCommittee().getConfidence());
        assertEquals(outsider.getId(), CommitteeSelection.stoodFirm(m, true));
        assertEquals("stood_firm", club.getCommittee().getMovers().get(0).getCause(), "the Committee screen says why");
        assertEquals(0, CommitteeSelection.standFirm(sure, m, club, localMan.getId(), DAY, RandomSource.seeded(5L)),
                "once per match");
        assertEquals(25 - cost, club.getCommittee().getConfidence());
    }

    @Test
    void aFavouriteOnTheManHeStoodFirmOnIsDroppedAtKickOff() {
        club.setTeamSheet(sheet);
        club.getCommittee().setConfidence(0);
        RandomSource root = application.random();
        // find a match on which the committee, as the shipped rules have it, puts in its favourite
        Match found = null;
        CommitteeChange fav = null;
        for (long id = 1000; id < 1200 && found == null; id++) {
            Match m = match(id);
            CommitteeChange[] c = TeamSheets.committeeChangesFor(m, club, true, game, root);
            if (c[1] != null) {
                found = m;
                fav = c[1];
            }
        }
        assertNotNull(found, "an uneasy committee puts a favourite in on some match");
        CommitteeSelection.standFirm(CommitteeSelection.rules(), found, club, fav.getOutPlayerId(), DAY, root);
        CommitteeChange[] after = TeamSheets.committeeChangesFor(found, club, true, game, root);
        assertTrue(after[1] == null || !after[1].getOutPlayerId().equals(fav.getOutPlayerId()), "he keeps his man");
        TeamSheet played = TeamSheets.kickOff(found, club, true, game, root);
        assertTrue(played.isSelected(fav.getOutPlayerId()), "the man he stood firm on plays");
    }

    @Test
    void whereTheTopPostHoldsSelectionTheCommitteeChangesNothing() {
        club.setTeamSheet(sheet);
        club.getCommittee().setConfidence(0);
        RandomSource root = application.random();
        int changedUnderCommittee = 0;
        for (long id = 1000; id < 1100; id++) {
            CommitteeChange[] c = TeamSheets.committeeChangesFor(match(id), club, true, game, root);
            changedUnderCommittee += c[0] != null || c[1] != null ? 1 : 0;
        }
        assertTrue(changedUnderCommittee > 0, "the committee club's sheet is changed on some match");
        // Sandbox: the club at the manager's rung, where the top post holds selection
        WorldOptions.recordWorldMode(game, WorldMode.SANDBOX);
        game.getWorld().put(ClubRoles.SANDBOX_RUNG_KEY + club.getDataId(), "manager");
        assertFalse(CommitteeSelection.committeeSelects(game, club, DAY.toLocalDate()));
        for (long id = 1000; id < 1100; id++) {
            CommitteeChange[] c = TeamSheets.committeeChangesFor(match(id), club, true, game, root);
            assertNull(c[0], "no better-man change at " + id);
            assertNull(c[1], "no favourite at " + id);
        }
        TeamSheet standing = TeamSheets.standing(club).copy();
        TeamSheet played = TeamSheets.kickOff(match(1001L), club, true, game, root);
        for (int s = 0; s < TeamShape.SLOTS; s++) {
            assertEquals(standing.getPlayerId(s), played.getPlayerId(s), "place " + s);
        }
    }

    @Test
    void anAiClubGoesThroughTheSameCodeAndItsSecretaryMayStandFirm() {
        Club ai = game.getAllClubs().stream().filter(c -> c != club && c.getPlayers() != null
                && c.getPlayers().size() >= 14).findFirst().orElseThrow();
        biasedCommittee(ai, 0);
        assertTrue(CommitteeSelection.committeeSelects(game, ai, DAY.toLocalDate()));
        // the AI secretary stands firm on a favourite who is the weaker man, if he can afford it
        TeamSheet aiSheet = TeamSheets.bestSuggestion(ai);
        Map<Long, Player> squad = TeamSheets.squadById(ai);
        int slot = 1;
        Player named = squad.get(aiSheet.getPlayerId(slot));
        Player weaker = TeamSheets.available(ai).stream().filter(p -> !aiSheet.isSelected(p.getId()))
                .min(Comparator.comparingDouble(p -> TeamRatings.inSlot(p, aiSheet.position(slot)))).orElseThrow();
        assertNotNull(named);
        CommitteeChange fav = new CommitteeChange(slot, named.getId(), weaker.getId(), "favour_local");
        ai.getCommittee().setConfidence(28);
        assertTrue(CommitteeSelection.aiStandsFirm(sure, ai, aiSheet, fav, 5));
        ai.getCommittee().setConfidence(22);
        assertFalse(CommitteeSelection.aiStandsFirm(sure, ai, aiSheet, fav, 5), "he cannot afford it");
        CommitteeChange better = new CommitteeChange(slot, weaker.getId(), named.getId(), "favour_local");
        ai.getCommittee().setConfidence(28);
        assertFalse(CommitteeSelection.aiStandsFirm(sure, ai, aiSheet, better, 5), "not over a better man");
    }
}
