package com.rndmodgames.futtoboru.engine.jobs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.SecretaryCraft;
import com.rndmodgames.futtoboru.data.jobs.SecretaryMove;
import com.rndmodgames.futtoboru.engine.inbox.WhyLine;
import com.rndmodgames.futtoboru.engine.team.Familiarity;
import com.rndmodgames.futtoboru.engine.team.StyleHabits;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/**
 * CAREER-05: a secretary's familiarity per style grows with use and fades, carries to a new club and speeds the side
 * (the player's and an AI appointment through SecretaryMoves), is draw-free, and an older save loads.
 */
@Tag("slow") // new games: over 2 s cold
class StyleHabitsTests extends JobGameTestBase {

    private static final String KEY = "p.short";

    private Club club(String name) {
        for (Club c : game.getAllClubs()) {
            if (c != null && name.equals(c.getName())) {
                return c;
            }
        }
        throw new AssertionError("no club " + name);
    }

    @Test
    void aStyleGrowsWithUseAndFadesUnused() {
        Club preston = game.getCurrentClub();
        double v1 = 0;
        for (int n = 1; n <= 10; n++) {
            StyleHabits.played(game, preston, Map.of(KEY, 1.0));
            double v = owner.craft().getStyles().get(KEY);
            assertTrue(v > v1, "grows each match");
            v1 = v;
        }
        assertTrue(v1 > 30 && v1 < 60, "half the club's pace: " + v1);
        double before = v1;
        for (int n = 0; n < 40; n++) {
            StyleHabits.played(game, preston, Map.of("s.TWO_TWO_SIX", 0.0001));
        }
        assertEquals(before / 2, owner.craft().getStyles().get(KEY), 0.5, "half after forty matches at another");
    }

    @Test
    void aStyleCarriesToANewClubAndSpeedsTheSide() {
        owner.craft().getStyles().put(KEY, 80.0);
        owner.craft().setTactics(23);
        becomeJobSeeker();
        Club villa = club("Aston Villa");
        double start = Familiarity.value(game, villa, KEY);
        staff.hireStaff(villa, manager, owner);
        double lifted = Familiarity.value(game, villa, KEY);
        assertEquals(80 * StyleHabits.CARRY, lifted, 0.2, "a top man's side starts at 60% of his own");
        assertTrue(lifted > start + 40, "from nothing to the carried value");
        List<String> why = owner.craft().getWhy();
        assertTrue(why.stream().anyMatch(w -> w.startsWith("career05_why_arrive")), "told why");
        assertFalse(WhyLine.text(why.get(why.size() - 1)).isEmpty());

        // a poorer tactician carries less
        Person clerk = new Person();
        clerk.craft().setTactics(3);
        assertEquals(StyleHabits.CARRY * StyleHabits.LEVEL_FLOOR, StyleHabits.carryShare(clerk), 1e-9);
        // a style he knows little of does not carry
        owner.craft().getStyles().clear();
        owner.craft().getStyles().put("d.zone", 5.0);
        assertTrue(StyleHabits.arrive(game, club("Burnley"), owner, null).isEmpty());
    }

    @Test
    void anAiAppointmentCarriesHisStylesToo() {
        List<String> leadingNames = List.of("Aston Villa", "Blackburn Rovers");
        List<String> middlingNames = List.of("Notts County", "Derby County", "Wolverhampton Wanderers", "Burnley");
        for (Club c : new java.util.LinkedHashSet<>(game.getAllClubs())) {
            if (c.getCommittee() != null) {
                c.getCommittee().setStanding(leadingNames.contains(c.getName()) ? "leading"
                        : middlingNames.contains(c.getName()) ? "middling" : "small");
            }
        }
        for (Club c : new java.util.LinkedHashSet<>(game.getAllClubs())) {
            if (c != game.getCurrentClub() && c.getStaffId(manager.getId()) == null) {
                staff.appointCandidate(c, manager, Futtoboru.randomOf(application).fork("seat:" + c.getId()));
            }
        }
        jobs.updateJobOpenings();
        for (Club c : game.getAllClubs()) {
            Person man = staff.getPersonById(c.getStaffId(manager.getId()));
            if (man != null && man != owner) {
                man.craft().getStyles().put(KEY, 90.0);
                man.craft().setTactics(23);
            }
        }
        Club villa = club(leadingNames.get(0));
        staff.leavePost(villa, manager);
        int before = game.getSecretaryMoves().size();
        jobs.updateJobOpenings();
        assertTrue(game.getSecretaryMoves().size() > before, "a secretary moved");
        SecretaryMove move = game.getSecretaryMoves().get(game.getSecretaryMoves().size() - 1);
        Person mover = staff.getPersonById(move.getPerson());
        assertNotNull(mover);
        assertEquals(villa.getId(), move.getToClub());
        assertEquals(90 * StyleHabits.CARRY, Familiarity.value(game, villa, KEY), 0.2, "his side starts at his familiarity");
    }

    @Test
    void theSameInputsGiveTheSameBooksAndAnOlderSaveLoads() {
        SecretaryCraft old = new SecretaryCraft();
        assertFalse(old.hasStyles(), "an older save has no styles");
        assertTrue(old.getStyles().isEmpty());

        Club preston = game.getCurrentClub();
        owner.craft().getStyles().put(KEY, 70.0);
        Club burnley = club("Burnley");
        Club bolton = club("Bolton Wanderers");
        StyleHabits.arrive(game, burnley, owner, preston.getId());
        StyleHabits.arrive(game, bolton, owner, preston.getId());
        assertEquals(Familiarity.value(game, burnley, KEY), Familiarity.value(game, bolton, KEY), 0.0, "no draws");
        assertTrue(Familiarity.value(game, burnley, KEY) > 0);

        String text = SaveCodec.encode(game, "career05", LocalDateTime.of(1888, 10, 1, 12, 0));
        LoadResult back = SaveCodec.decode(text);
        assertTrue(back.isLoaded(), back.getMessage());
        Person loaded = back.getGame().getOwner();
        assertEquals(70.0, loaded.craft().getStyles().get(KEY), 1e-9, "the styles round-trip");
        assertEquals(game.getFamiliarity(), back.getGame().getFamiliarity());
    }
}
