package com.rndmodgames.futtoboru.engine.career;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.ManagerFans;
import com.rndmodgames.futtoboru.data.Person;

/** SUCC-08 (D83): the top-post man's standing with a club's fans and how its legacy passes by kind. */
class ManagerStandingTests {

    private static final String COUNTRY = "england";
    private static final int YEAR = 1892;
    private static final Long CLUB = 7L;

    private static Person man(int honours, int wins, int losses, int years) {
        Person p = new Person();
        ManagerFans f = p.managerFansOrCreate(CLUB);
        f.setDerbyWins(wins);
        f.setDerbyLosses(losses);
        ManagerStanding.refresh(p, CLUB, honours, years, COUNTRY, YEAR);
        return p;
    }

    @Test
    void twoTitlesAndWonDerbiesStandHigherThanANewcomer() {
        Person winner = man(2, 4, 1, 8);
        Person newcomer = man(0, 0, 0, 0);
        assertTrue(ManagerStanding.pointsAt(winner, CLUB) > ManagerStanding.pointsAt(newcomer, CLUB));
        assertTrue(ManagerStanding.tierAt(winner, CLUB) > ManagerStanding.tierAt(newcomer, CLUB));
        assertEquals(0, ManagerStanding.tierAt(newcomer, CLUB));
    }

    @Test
    void theStandingPassesIntoTheSuccessorsLegacyByKind() {
        Person old = man(2, 4, 1, 8);
        double pts = ManagerStanding.pointsAt(old, CLUB);
        Inheritance.Rules with = new Inheritance.Rules(COUNTRY, YEAR, "retired", 8, 2, "english", 0, pts, 10);
        Inheritance.Rules without = new Inheritance.Rules(COUNTRY, YEAR, "retired", 8, 2, "english", 0);
        Person oldMan = new Person();
        oldMan.setReputation(50);
        int heir = Inheritance.preview(oldMan, new Person(), Inheritance.HEIR, with).fans()
                - Inheritance.preview(oldMan, new Person(), Inheritance.HEIR, without).fans();
        int protege = Inheritance.preview(oldMan, new Person(), Inheritance.PROTEGE, with).fans()
                - Inheritance.preview(oldMan, new Person(), Inheritance.PROTEGE, without).fans();
        int stranger = Inheritance.preview(oldMan, new Person(), Inheritance.STRANGER, with).fans()
                - Inheritance.preview(oldMan, new Person(), Inheritance.STRANGER, without).fans();
        int exPlayer = Inheritance.preview(oldMan, new Person(), Inheritance.EX_PLAYER, with).fans()
                - Inheritance.preview(oldMan, new Person(), Inheritance.EX_PLAYER, without).fans();
        assertEquals(Math.round(pts * 0.5), heir);
        assertEquals(Math.round(pts * 0.25), protege);
        assertEquals(0, stranger);
        assertEquals(5, exPlayer); // his own playing standing (10) at half
    }

    @Test
    void yearsInPostCountLiveFromTheAppointmentWithNoSuccession() {
        Person p = new Person();
        ManagerStanding.appoint(p, CLUB, YEAR);
        ManagerStanding.live(p, CLUB, COUNTRY, YEAR);
        double start = ManagerStanding.pointsAt(p, CLUB);
        ManagerStanding.live(p, CLUB, COUNTRY, YEAR + 2);
        assertEquals(2, p.managerFansAt(CLUB).getYears());
        assertEquals(start + 2 * SuccessionRules.fanStanding("year", COUNTRY, YEAR), ManagerStanding.pointsAt(p, CLUB), 1e-9);
    }
}
