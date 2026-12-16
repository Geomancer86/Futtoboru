package com.rndmodgames.futtoboru.engine.injuries;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.InjuryKind;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerInjury;
import com.rndmodgames.futtoboru.engine.recruitment.MakeupKnown;
import com.rndmodgames.futtoboru.engine.recruitment.Observers;
import com.rndmodgames.futtoboru.engine.recruitment.Perception;
import com.rndmodgames.futtoboru.engine.recruitment.StaffRoles;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/** VH-3a: the hidden constitution: generation, effects on illness and recovery, drift, words gated by exposure, saves. */
@Tag("slow") // D111: 12 s, over the 2 s of a per-merge test
class ConstitutionTests extends BaseTest {

    private static Player man(long id, double c) {
        Player p = new Player();
        p.setId(id);
        p.setConstitution(c);
        return p;
    }

    @Test
    void generationIsDeterministicAndSpreadAroundFifty() {
        int n = 20000;
        double sum = 0;
        int delicate = 0;
        int hardy = 0;
        for (long id = 1; id <= n; id++) {
            double c = Constitution.generate(id);
            assertEquals(c, Constitution.generate(id), 0, "same every run");
            assertTrue(c >= 0 && c <= 100);
            sum += c;
            delicate += Constitution.band(c) == 0 ? 1 : 0;
            hardy += Constitution.band(c) == 4 ? 1 : 0;
        }
        assertEquals(50, sum / n, 1.0);
        assertTrue(delicate > n * 0.03 && delicate < n * 0.15, "a few are delicate: " + delicate);
        assertTrue(hardy > n * 0.03 && hardy < n * 0.15, "a few are hardy: " + hardy);
        Player p = new Player();
        p.setId(77L);
        assertEquals(Constitution.generate(77L), Constitution.of(p), 0);
        assertEquals(Constitution.generate(77L), p.getConstitution(), 0, "kept once read");
    }

    @Test
    void theFactorsAverageOneSoRatesHoldAndDelicateMenFallIllMoreAndHealSlower() {
        int n = 20000;
        double ill = 0;
        double rec = 0;
        double knock = 0;
        for (long id = 1; id <= n; id++) {
            Player p = new Player();
            p.setId(id);
            ill += Constitution.illnessFactor(p);
            rec += Constitution.recoveryFactor(p);
            knock += Constitution.knockFactor(p);
        }
        assertEquals(1.0, ill / n, 0.015, "illness rate near today's");
        assertEquals(1.0, rec / n, 0.01, "days out near today's");
        assertEquals(1.0, knock / n, 0.005, "knock rate near today's");
        Player weak = man(1, 0);
        Player strong = man(2, 100);
        assertTrue(Constitution.illnessFactor(weak) > 3 * Constitution.illnessFactor(strong));
        assertEquals(13, Constitution.scaleDays(weak, 10));
        assertEquals(7, Constitution.scaleDays(strong, 10));
        assertEquals(10, Constitution.scaleDays(man(3, 50), 10));
        assertEquals(1, Constitution.scaleDays(strong, 1), "a day stays a day");
        assertEquals(1, Constitution.scaleDays(strong, 2), "never below one day");
    }

    @Test
    void theChanceOfInfluenzaFollowsTheMan() {
        Influenza.Wave wave = new Influenza.Wave("w", "w", Map.of("london", LocalDate.of(1889, 12, 9)), 6, 0.2, 3, 7);
        LocalDate day = LocalDate.of(1889, 12, 20);
        double weak = Influenza.chance(wave, man(1, 10), day);
        double strong = Influenza.chance(wave, man(1, 90), day);
        assertTrue(weak > 2 * strong, weak + " vs " + strong);
        assertEquals(wave.dailyChance() * Constitution.illnessFactor(man(1, 10)), weak, 1e-9);
    }

    @Test
    void driftGoesDownWithAgeIllnessAndDrinkAndUpUnderALightWeek() {
        LocalDate day = LocalDate.of(1889, 1, 7);
        Player young = man(10, 50);
        young.setDrinkHabit(10.0);
        young.setPerson(new Person());
        young.getPerson().setBirthDate(LocalDateTime.of(1866, 1, 1, 0, 0)); // 23
        assertEquals(0, Constitution.drift(young, day, false), 0);
        assertEquals(Constitution.LIGHT_WEEK, Constitution.drift(young, day, true), 1e-9);
        young.getPerson().setBirthDate(LocalDateTime.of(1858, 1, 1, 0, 0)); // 31
        assertEquals(Constitution.AGE_30, Constitution.drift(young, day, false), 1e-9);
        young.getPerson().setBirthDate(LocalDateTime.of(1850, 1, 1, 0, 0)); // 39
        assertEquals(Constitution.AGE_35, Constitution.drift(young, day, false), 1e-9);
        young.getPerson().setBirthDate(LocalDateTime.of(1866, 1, 1, 0, 0));
        young.setInjury(new PlayerInjury(InjuryKind.INFLUENZA, day.atStartOfDay(), 5, null));
        assertEquals(Constitution.ILL_WEEK, Constitution.drift(young, day, false), 1e-9);
        young.setInjury(new PlayerInjury(InjuryKind.INFLUENZA, day.atStartOfDay(), 20, null));
        assertEquals(Constitution.LONG_ILLNESS, Constitution.drift(young, day, false), 1e-9);
        young.setInjury(null);
        young.setDrinkHabit(80.0);
        assertEquals(Constitution.HEAVY_DRINK, Constitution.drift(young, day, false), 1e-9);
    }

    @Test
    void mondaysMoveTheWholeGameAndOnlyOnMondays() {
        application.setSeed(1888L);
        SaveGame game = NewGameFixture.newGame(application);
        Player p = game.getCurrentClub().getPlayers().get(0);
        p.setConstitution(50.0);
        p.setDrinkHabit(90.0);
        LocalDateTime monday = game.getGameStartDate().plusDays(60);
        while (monday.getDayOfWeek() != java.time.DayOfWeek.MONDAY) {
            monday = monday.plusDays(1);
        }
        Constitution.weekly(game, monday.plusDays(1));
        assertEquals(50.0, p.getConstitution(), 0, "not on a Tuesday");
        Constitution.weekly(game, monday);
        assertTrue(p.getConstitution() < 50.0, "a heavy drinker's drops: " + p.getConstitution());
    }

    @Test
    void aWordOnlyOnceTheJudgesHaveSeenEnough() {
        application.setSeed(1888L);
        SaveGame game = NewGameFixture.newGame(application);
        Club mine = game.getCurrentClub();
        Club other = null;
        for (Club c : game.getAllClubs()) {
            if (c != mine && c.getPlayers() != null && !c.getPlayers().isEmpty()) {
                other = c;
                break;
            }
        }
        assertNotNull(other);
        Player theirs = other.getPlayers().get(0);
        assertFalse(MakeupKnown.known(game, theirs), "never seen");
        Person trainer = StaffRoles.trainerOf(game, mine);
        assertNotNull(trainer);
        Perception.watch(game, Observers.personKey(trainer), theirs, 90f);
        assertFalse(MakeupKnown.known(game, theirs), "one match is not enough");
        Perception.watch(game, Observers.personKey(trainer), theirs, 90f);
        assertTrue(MakeupKnown.known(game, theirs), "two matches are");
        Player ours = mine.getPlayers().get(0);
        assertFalse(MakeupKnown.known(game, ours), "a man of ours who has not played");
        theirs.setConstitution(90.0);
        assertEquals("makeup_const_4", Constitution.wordKey(theirs));
    }

    @Test
    void saveRoundTripKeepsBothTraits() {
        application.setSeed(1888L);
        SaveGame game = NewGameFixture.newGame(application);
        Club club = game.getCurrentClub();
        Player p = club.getPlayers().get(2);
        p.setConstitution(12.5);
        p.setTemperament(88.0);
        String text = SaveCodec.encode(game, "VH-3a", LocalDateTime.of(2000, 1, 1, 0, 0));
        LoadResult loaded = SaveCodec.decode(text);
        assertTrue(loaded.isLoaded(), loaded.toString());
        Player back = null;
        for (Player q : loaded.getGame().getClubById(club.getId()).getPlayers()) {
            if (p.getId().equals(q.getId())) {
                back = q;
            }
        }
        assertNotNull(back);
        assertEquals(12.5, back.getConstitution(), 1e-9);
        assertEquals(88.0, back.getTemperament(), 1e-9);
    }
}
