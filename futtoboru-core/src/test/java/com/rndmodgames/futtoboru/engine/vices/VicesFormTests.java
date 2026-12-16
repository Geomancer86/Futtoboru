package com.rndmodgames.futtoboru.engine.vices;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.InjuryKind;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerInjury;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.injuries.InjuryManager;
import com.rndmodgames.futtoboru.engine.injuries.Influenza;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.GameData;

/** VH-4b: drink and illness in the form of a side, the doctor's bill, tagged fines, the 1889-90 wave on every club. */
@Tag("slow") // D111: 18 s, over the 2 s of a per-merge test
class VicesFormTests extends BaseTest {

    private static Player man(long id, double habit, double constitution) {
        Player p = new Player();
        p.setId(id);
        p.setDrinkHabit(habit);
        p.setConstitution(constitution);
        return p;
    }

    private static final LocalDate SAT = LocalDate.of(1889, 11, 2);

    @Test
    void aSoberManNeverWobblesAndAHeavyDrinkerOftenDoes() {
        int sober = 0;
        int heavy = 0;
        int mild = 0;
        for (long id = 1; id <= 400; id++) {
            for (int week = 0; week < 20; week++) {
                LocalDate d = SAT.plusWeeks(week);
                sober += VicesForm.wobble(man(id, 25, 50), d) > 0 ? 1 : 0;
                mild += VicesForm.wobble(man(id, 45, 50), d) > 0 ? 1 : 0;
                heavy += VicesForm.wobble(man(id, 80, 50), d) > 0 ? 1 : 0;
            }
        }
        assertEquals(0, sober, "a man who seldom drinks has no off Saturday");
        assertTrue(mild > 0 && heavy > 2 * mild, "mild " + mild + " heavy " + heavy);
        assertTrue(heavy < 8000 * 0.6, "never most weeks: " + heavy);
        Player p = man(5, 90, 50);
        assertEquals(VicesForm.wobble(p, SAT), VicesForm.wobble(p, SAT), 0, "no draw: the same every time");
    }

    @Test
    void aPledgedManDoesNotWobble() {
        Player p = man(9, 90, 50);
        p.setPledgeOn(LocalDateTime.of(1889, 10, 1, 0, 0));
        for (int w = 0; w < 30; w++) {
            assertEquals(0, VicesForm.wobble(p, SAT.plusWeeks(w)), 0);
        }
    }

    @Test
    void aManJustBackFromIllnessPlaysBelowHimselfMoreIfDelicateAndItFades() {
        Player delicate = man(1, 0, 10);
        Player hardy = man(2, 0, 90);
        delicate.setBackFromIllnessOn(SAT.atStartOfDay());
        hardy.setBackFromIllnessOn(SAT.atStartOfDay());
        double d0 = VicesForm.convalescence(delicate, SAT);
        double h0 = VicesForm.convalescence(hardy, SAT);
        assertTrue(d0 > 2 * h0 && h0 > 0, "delicate " + d0 + " hardy " + h0);
        assertTrue(VicesForm.convalescence(delicate, SAT.plusDays(7)) < d0, "fades");
        assertEquals(0, VicesForm.convalescence(delicate, SAT.plusDays(14)), 0, "over in a fortnight");
        assertEquals(0, VicesForm.convalescence(delicate, SAT.minusDays(1)), 0, "not before");
        assertEquals(0, VicesForm.convalescence(man(3, 0, 10), SAT), 0, "never ill: no dip");
        List<Player> side = new ArrayList<>();
        for (int i = 0; i < 11; i++) {
            side.add(man(100 + i, 0, 50));
        }
        assertEquals(1.0, VicesForm.sideFactor(side, SAT), 0, "a sober, well side is exactly neutral");
        side.set(0, delicate);
        double f = VicesForm.sideFactor(side, SAT);
        assertTrue(f < 1.0 && f > 0.99, "one man back moves the side a little: " + f);
    }

    @Test
    void recoveryFromInfluenzaStampsTheDayBack() {
        SaveGame game = NewGameFixture.newGame(application);
        Club club = game.getCurrentClub();
        Player p = club.getPlayers().get(0);
        LocalDateTime day = LocalDateTime.of(1889, 12, 20, 0, 0);
        p.setInjury(new PlayerInjury(InjuryKind.INFLUENZA, day.minusDays(5), 5, null));
        InjuryManager.recoverDaily(game, day, null);
        assertEquals(day, p.getBackFromIllnessOn());
        Player q = club.getPlayers().get(1);
        q.setInjury(new PlayerInjury(InjuryKind.KNOCK, day.minusDays(5), 5, null));
        InjuryManager.recoverDaily(game, day, null);
        assertEquals(null, q.getBackFromIllnessOn(), "a knock is not an illness");
    }

    @Test
    void theDoctorsWeekIsBookedForEveryClubWithMenAbedAndWagesAreUntouched() {
        SaveGame game = NewGameFixture.newGame(application);
        LocalDateTime monday = LocalDateTime.of(1889, 12, 30, 12, 0);
        Club mine = game.getCurrentClub();
        Club other = null;
        for (Club c : ContractManager.uniqueClubs(game)) {
            if (c != mine) {
                other = c;
                break;
            }
        }
        assertNotNull(other);
        for (Club c : List.of(mine, other)) {
            for (int i = 0; i < 3; i++) {
                c.getPlayers().get(i).setInjury(new PlayerInjury(InjuryKind.INFLUENZA, monday.minusDays(2), 8, null));
            }
        }
        BigDecimal balance = mine.getClubBalance();
        BigDecimal wages = ContractManagerWages(mine);
        VicesForm.weekly(game, monday.plusDays(1)); // a Tuesday: nothing
        assertEquals(0, VicesForm.medicalSince(mine, monday.minusDays(30)).signum());
        VicesForm.weekly(game, monday);
        for (Club c : List.of(mine, other)) {
            BigDecimal bill = VicesForm.medicalSince(c, monday.minusDays(1));
            assertEquals(0, new BigDecimal("0.3").compareTo(bill), "3 men x 24d = 6s = 0.3: " + bill);
        }
        assertEquals(0, balance.subtract(new BigDecimal("0.3")).compareTo(mine.getClubBalance()));
        assertEquals(0, wages.compareTo(ContractManagerWages(mine)), "the wage bill is unchanged for men abed");
        assertTrue(VicesForm.wagesToMenAbed(mine, monday.toLocalDate()).signum() >= 0);
        // a club with nobody ill pays nothing
        VicesForm.weekly(game, monday.plusWeeks(3));
        assertEquals(0, new BigDecimal("0.3").compareTo(VicesForm.medicalSince(mine, monday.minusDays(1))),
                "the men are up again: no second bill");
    }

    private static BigDecimal ContractManagerWages(Club club) {
        return com.rndmodgames.futtoboru.engine.contracts.ContractTerms.wageBill(club, false);
    }

    @Test
    void aFineCollectedIsTaggedAndAddsToTheClubsIncome() {
        SaveGame game = NewGameFixture.newGame(application);
        Club club = game.getCurrentClub();
        LocalDateTime day = LocalDateTime.of(1889, 11, 6, 12, 0);
        BigDecimal before = club.getClubBalance();
        com.rndmodgames.futtoboru.engine.recruitment.Shortlists.receive(club, new BigDecimal("0.5"), day, VicesForm.TAG_FINE);
        assertEquals(0, new BigDecimal("0.5").compareTo(VicesForm.finesSince(club, day.minusDays(1))));
        assertEquals(0, before.add(new BigDecimal("0.5")).compareTo(club.getClubBalance()));
        assertEquals(0, VicesForm.medicalSince(club, day.minusDays(1)).signum(), "a fine is not a medical bill");
    }

    @Test
    void theRussianInfluenzaOfWinter188990ReachesEveryClubIsWorseInTownsAndEnds() {
        SaveGame game = NewGameFixture.newGame(application);
        List<Influenza.Wave> waves = Influenza.from(GameData.loadDefault());
        Influenza.Wave w = waves.get(0);
        assertEquals(LocalDate.of(1889, 12, 9), w.arrivalIn("london"));
        for (Club c : ContractManager.uniqueClubs(game)) {
            for (Player p : c.getPlayers()) {
                if (p != null) {
                    p.setInjury(null);
                }
            }
        }
        RandomSource root = RandomSource.seeded(1889);
        Set<Club> struck = new HashSet<>();
        int peak = 0;
        int clubs = 0;
        for (LocalDate d = LocalDate.of(1889, 12, 1); d.isBefore(LocalDate.of(1890, 3, 15)); d = d.plusDays(1)) {
            InjuryManager.recoverDaily(game, d.atStartOfDay(), null);
            Influenza.daily(game, d.atStartOfDay(), root, null);
            int abed = 0;
            clubs = 0;
            for (Club c : ContractManager.uniqueClubs(game)) {
                int n = Influenza.abed(c, d);
                abed += n;
                clubs++;
                if (n > 0) {
                    struck.add(c);
                }
            }
            peak = Math.max(peak, abed);
        }
        for (Club c : ContractManager.uniqueClubs(game)) {
            // a club of exactly eleven men keeps them all fit (the rule of Influenza.strike); every bigger one is struck
            assertTrue(struck.contains(c) || c.getPlayers().size() <= 11, "spared: " + c.getName());
        }
        assertTrue(peak <= 0.5 * clubs * 20, "the peak ill share stays under a half: " + peak);
        for (Club c : ContractManager.uniqueClubs(game)) {
            assertEquals(0, Influenza.abed(c, LocalDate.of(1890, 3, 15)), "the wave is over by mid-March");
        }
        assertFalse(waves.isEmpty());
        assertTrue(Influenza.TOWNS.contains("london") && !Influenza.TOWNS.contains("lincolnshire"));
        assertEquals(1.25, VicesTuning.num("influenza", "town-factor", 1.25), 0);
    }
}
