package com.rndmodgames.futtoboru.engine.injuries;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.InjuryKind;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerInjury;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * FLU-01: the influenza waves (data, dated regions), every club struck alike, never below eleven fit, the player's
 * letters with the why line, the influenza fit-again letter, and the same seed giving the same.
 */
@Tag("slow") // D111: 35 s, over the 2 s of a per-merge test
class InfluenzaTests extends BaseTest {

    private static final LocalDate LANCS_1889 = LocalDate.of(1889, 12, 30);

    /** Letters the engine delivers, kept in a list (no game needed). */
    private static final class Letters extends MessageManager {
        final List<Message> got = new ArrayList<>();

        Letters() {
            super(null);
        }

        @Override
        public void deliverMessage(Message message) {
            got.add(message);
        }
    }

    private static List<Influenza.Wave> shipped() {
        GameData data = GameData.loadDefault();
        assertTrue(data.getReport().getErrors().isEmpty(), data.getReport().getErrors().toString());
        return Influenza.from(data);
    }

    private static Influenza.Wave first() {
        return shipped().get(0);
    }

    private static void healAll(SaveGame game) {
        for (Club c : ContractManager.uniqueClubs(game)) {
            for (Player p : c.getPlayers()) {
                if (p != null) {
                    p.setInjury(null);
                }
            }
        }
    }

    /** Runs the days of {@code [from, to)} as the day loop does (recovery, then the influenza). */
    private static List<String> run(SaveGame game, List<Influenza.Wave> waves, LocalDate from, LocalDate to,
            RandomSource root, MessageManager letters) {
        List<String> out = new ArrayList<>();
        for (LocalDate d = from; d.isBefore(to); d = d.plusDays(1)) {
            InjuryManager.recoverDaily(game, d.atStartOfDay(), letters);
            for (Player p : Influenza.daily(game, d.atStartOfDay(), root, letters, waves, Influenza::placeOf)) {
                out.add(d + ":" + p.getId() + ":" + p.getInjury().getDaysOut());
            }
            for (Club c : ContractManager.uniqueClubs(game)) {
                if (c.getPlayers().size() >= Availability.SIDE) {
                    assertTrue(Availability.available(c, d.atStartOfDay()).size() >= Availability.SIDE,
                            c.getName() + " below eleven fit on " + d);
                }
            }
        }
        return out;
    }

    @Test
    void theShippedWavesAreDatedByRegionAndEveryRegionExists() {
        GameData data = GameData.loadDefault();
        List<Influenza.Wave> waves = Influenza.from(data);
        assertEquals(3, waves.size());
        Set<String> regions = new HashSet<>();
        for (DataRecord r : data.all(GameData.POOL_REGION)) {
            regions.add(r.id());
        }
        for (Influenza.Wave w : waves) {
            assertTrue(w.share() > 0 && w.share() <= 0.25, w.id());
            assertTrue(w.minDays() >= 1 && w.minDays() <= w.maxDays(), w.id());
            for (String region : w.arrivals().keySet()) {
                assertTrue(regions.contains(region), w.id() + ": unknown region " + region);
            }
        }
        assertEquals(LocalDate.of(1889, 12, 9), waves.get(0).arrivalIn("london"), "London first, mid-December 1889");
        assertEquals(LANCS_1889, waves.get(0).arrivalIn("lancashire"));
        assertEquals(LocalDate.of(1891, 2, 2), waves.get(1).arrivalIn("lincolnshire"), "the 1891 wave from Hull");
        assertTrue(waves.get(2).arrivalIn("lancashire").getYear() == 1892, "the third wave, winter 1891-92");
    }

    @Test
    void aWaveIsInARegionOnlyInItsWeeks() {
        Influenza.Wave w = first();
        assertFalse(w.inRegion("lancashire", LANCS_1889.minusDays(1)));
        assertTrue(w.inRegion("lancashire", LANCS_1889));
        assertTrue(w.inRegion("lancashire", LANCS_1889.plusWeeks(w.weeks()).minusDays(1)));
        assertFalse(w.inRegion("lancashire", LANCS_1889.plusWeeks(w.weeks())));
        assertFalse(w.inRegion("nowhere", LANCS_1889));
        assertFalse(w.inRegion(null, LANCS_1889));
    }

    @Test
    void noOneFallsIllOutsideAWaveAndOnlyTheReachedRegionIsStruck() {
        SaveGame game = NewGameFixture.newGame(application);
        healAll(game);
        List<Influenza.Wave> waves = shipped();
        RandomSource root = RandomSource.seeded(1889);
        assertTrue(run(game, waves, LocalDate.of(1889, 9, 1), LocalDate.of(1889, 12, 9), root, null).isEmpty(),
                "autumn 1889: no wave anywhere");
        assertTrue(run(game, waves, LocalDate.of(1890, 4, 1), LocalDate.of(1890, 12, 1), root, null).isEmpty(),
                "between the waves");
        // 9 to 22 December 1889 the wave is only in London: every man struck is at a London club
        Map<Long, Club> clubOf = new HashMap<>();
        for (Club c : ContractManager.uniqueClubs(game)) {
            for (Player p : c.getPlayers()) {
                clubOf.put(p.getId(), c);
            }
        }
        List<String> london = run(game, List.of(waves.get(0)), LocalDate.of(1889, 12, 9), LocalDate.of(1889, 12, 23),
                root, null);
        for (String s : london) {
            Club c = clubOf.get(Long.valueOf(s.split(":")[1]));
            assertEquals("london", Influenza.placeOf(c).id(), s);
        }
    }

    @Test
    void everyClubInTheRegionsIsStruckAliketheShareIsBoundedAndElevenStayFit() {
        SaveGame game = NewGameFixture.newGame(application);
        healAll(game);
        Influenza.Wave wave = first();
        run(game, List.of(wave), LocalDate.of(1889, 12, 1), LocalDate.of(1890, 3, 1), RandomSource.seeded(7), null);
        // a second pass that counts who went down per club (recovery clears the records, so count while running)
        healAll(game);
        Map<Club, Integer> struck = new HashMap<>();
        RandomSource root = RandomSource.seeded(8);
        for (LocalDate d = LocalDate.of(1889, 12, 1); d.isBefore(LocalDate.of(1890, 3, 1)); d = d.plusDays(1)) {
            InjuryManager.recoverDaily(game, d.atStartOfDay(), null);
            for (Player p : Influenza.daily(game, d.atStartOfDay(), root, null, List.of(wave), Influenza::placeOf)) {
                assertEquals(InjuryKind.INFLUENZA, p.getInjury().getKindEnum());
                int days = p.getInjury().getDaysOut();
                // VH-3a: the wave's range, scaled by his constitution (x0.7 to x1.3)
                assertTrue(days >= Math.max(1, (int) Math.floor(wave.minDays() * 0.7))
                        && days <= (int) Math.ceil(wave.maxDays() * 1.3), "days abed: " + days);
                assertFalse(Availability.isAvailable(p), "abed: off the sheet");
                for (Club c : ContractManager.uniqueClubs(game)) {
                    if (c.getPlayers().contains(p)) {
                        struck.merge(c, 1, Integer::sum);
                    }
                }
            }
        }
        int men = 0;
        int ill = 0;
        int clubsInRegions = 0;
        for (Club c : ContractManager.uniqueClubs(game)) {
            if (Influenza.placeOf(c) == null || wave.arrivalIn(Influenza.placeOf(c).id()) == null) {
                continue;
            }
            clubsInRegions++;
            men += c.getPlayers().size();
            ill += struck.getOrDefault(c, 0);
        }
        assertTrue(clubsInRegions > 10, "League and other clubs in the regions: " + clubsInRegions);
        assertTrue(struck.getOrDefault(game.getCurrentClub(), 0) > 0 || struck.size() > 10, "struck: " + struck);
        assertTrue(struck.keySet().stream().anyMatch(c -> c != game.getCurrentClub()), "AI clubs are struck too");
        double share = ill / (double) men;
        assertTrue(share > 0.05 && share < 0.3, "share laid low over the wave: " + share);
    }

    @Test
    void thePlayerGetsTheArrivalLetterAndCaseLettersWithTheWhyLineAndAiClubsNone() {
        SaveGame game = NewGameFixture.newGame(application);
        healAll(game);
        Club mine = game.getCurrentClub();
        Influenza.Place place = Influenza.placeOf(mine);
        assertNotNull(place, "the player's club has a region");
        // a wave that lays low every man it may on its first day (the share spread over one week = certain)
        Influenza.Wave sure = new Influenza.Wave("test", "test", Map.of(place.id(), LANCS_1889), 1, 21, 3, 3);
        Letters letters = new Letters();
        List<Player> struck = Influenza.daily(game, LANCS_1889.atStartOfDay(), RandomSource.seeded(1), letters,
                List.of(sure), Influenza::placeOf);
        int mineDown = Influenza.abed(mine, LANCS_1889);
        assertEquals(Math.max(0, mine.getPlayers().size() - Availability.SIDE), mineDown, "down to eleven fit");
        assertTrue(struck.size() > mineDown, "the other clubs of the region go down too");
        assertEquals(1, letters.got.size(), "one letter, the player's club only");
        Message m = letters.got.get(0);
        assertEquals(Influenza.MSG_ARRIVED, m.getMessageType());
        assertTrue(m.getTitle().contains(place.name()), m.getTitle());
        String why = Influenza.why(mine, place, LANCS_1889);
        assertTrue(m.getPlainTextMessage().endsWith(why), m.getPlainTextMessage());
        assertTrue(why.contains(place.name()) && why.contains(String.valueOf(mineDown)), why);
        assertFalse(m.getPlainTextMessage().contains("{"), "every placeholder filled");

        // the next days: no new man can go down (eleven fit), so no case letter; then they are up again
        letters.got.clear();
        Influenza.daily(game, LANCS_1889.plusDays(1).atStartOfDay(), RandomSource.seeded(2), letters, List.of(sure),
                Influenza::placeOf);
        assertTrue(letters.got.isEmpty(), "no letter on a day nobody goes down");
        InjuryManager.recoverDaily(game, LANCS_1889.plusDays(3).atStartOfDay(), letters);
        assertEquals(mineDown, letters.got.size());
        for (Message fit : letters.got) {
            assertEquals(InjuryManager.MSG_FIT_AGAIN, fit.getMessageType());
            assertTrue(fit.getPlainTextMessage().toLowerCase().contains("influenza"), fit.getPlainTextMessage());
        }
        assertEquals(0, Influenza.abed(mine, LANCS_1889.plusDays(3)));

        // a man going down on a later day of the wave: a case letter with the why line
        letters.got.clear();
        Player one = mine.getPlayers().get(0);
        one.setInjury(new PlayerInjury(InjuryKind.INFLUENZA, LANCS_1889.plusDays(4).atStartOfDay(), 5, null));
        Message cases = Influenza.letter(mine, place, List.of(one), LANCS_1889.plusDays(4), false);
        assertEquals(Influenza.MSG_CASES, cases.getMessageType());
        assertTrue(cases.getPlainTextMessage().contains(InjuryManager.nameOf(one)));
        assertTrue(cases.getPlainTextMessage().endsWith(Influenza.why(mine, place, LANCS_1889.plusDays(4))));
    }

    @Test
    void theSameSeedGivesTheSameIllness() {
        SaveGame game = NewGameFixture.newGame(application);
        List<Influenza.Wave> waves = shipped();
        healAll(game);
        List<String> a = run(game, waves, LocalDate.of(1889, 12, 1), LocalDate.of(1890, 3, 1),
                RandomSource.seeded(1890), null);
        healAll(game);
        List<String> b = run(game, waves, LocalDate.of(1889, 12, 1), LocalDate.of(1890, 3, 1),
                RandomSource.seeded(1890), null);
        assertFalse(a.isEmpty());
        assertEquals(a, b);
        healAll(game);
        List<String> c = run(game, waves, LocalDate.of(1889, 12, 1), LocalDate.of(1890, 3, 1),
                RandomSource.seeded(1891), null);
        assertFalse(a.equals(c), "another seed, another winter");
    }

    @Test
    void olderAndUnfitMenGoDownMoreOften() {
        Player young = new Player();
        young.setPerson(new com.rndmodgames.futtoboru.data.Person());
        young.getPerson().setBirthDate(LocalDateTime.of(1869, 1, 1, 0, 0));
        Player old = new Player();
        old.setPerson(new com.rndmodgames.futtoboru.data.Person());
        old.getPerson().setBirthDate(LocalDateTime.of(1855, 1, 1, 0, 0));
        assertTrue(Influenza.ageFactor(old, LANCS_1889) > Influenza.ageFactor(young, LANCS_1889));
        young.setCondition(90.0);
        old.setCondition(30.0);
        assertTrue(Influenza.conditionFactor(old) > 1 && Influenza.conditionFactor(young) < 1);
        Influenza.Wave w = first();
        assertTrue(Influenza.chance(w, old, LANCS_1889) > Influenza.chance(w, young, LANCS_1889));
    }
}
