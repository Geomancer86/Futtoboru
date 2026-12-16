package com.rndmodgames.futtoboru.system.generators;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.Map;
import java.util.TreeMap;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * FIX-AGES: the squads of a new 1888-89 game have a spread of ages, and each man's attributes take his own age on the
 * season's start (they used his birth date + 20 years, so every man was generated as a 20-year-old).
 */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class SquadAgesTests {

    private static final long SEED = 1888L;

    @BeforeAll
    static void load() {
        DatabaseLoader.load(GameData.loadDefault(), RandomSource.seeded(SEED));
    }

    @AfterAll
    static void reset() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    private static Season season() {
        Season s = DatabaseLoader.getInstance().getSeasonByDataId("1888-89");
        assertNotNull(s);
        return s;
    }

    @Test
    void theSquadsHaveASpreadOfAges() {
        Season season = season();
        Map<Long, Integer> byAge = new TreeMap<>();
        int men = 0;
        int core = 0;
        for (Club club : season.getClubs()) {
            for (Player p : club.getPlayers()) {
                long age = ChronoUnit.YEARS.between(p.getPerson().getBirthDate(), season.getStartDate());
                byAge.merge(age, 1, Integer::sum);
                men++;
                if (age >= 18 && age <= 32) {
                    core++;
                }
            }
        }
        assertTrue(men > 300, men + " men");
        for (Map.Entry<Long, Integer> e : byAge.entrySet()) {
            assertTrue(e.getValue() <= men / 4, "age " + e.getKey() + ": " + e.getValue() + " of " + men + " " + byAge);
        }
        assertTrue(core >= men * 8 / 10, core + " of " + men + " aged 18-32: " + byAge);
    }

    @Test
    void attributesTakeTheMansAgeOnTheSeasonStart() {
        Season season = season();
        RandomSource root = RandomSource.seeded(SEED);
        PlayerAttributeGenerator generator = new PlayerAttributeGenerator();
        int checked = 0;
        int matchSeasonStart = 0;
        int matchAgeTwenty = 0;
        for (Club club : season.getClubs()) {
            for (Player loaded : club.getPlayers()) {
                Player atStart = regenerate(generator, root, loaded, season.getStartDate());
                Player atTwenty = regenerate(generator, root, loaded, loaded.getPerson().getBirthDate().plusYears(20));
                if (Arrays.equals(attributes(atStart), attributes(atTwenty))) {
                    continue; // same age adjustment either way: says nothing
                }
                checked++;
                if (Arrays.equals(attributes(loaded), attributes(atStart))) {
                    matchSeasonStart++;
                }
                if (Arrays.equals(attributes(loaded), attributes(atTwenty))) {
                    matchAgeTwenty++;
                }
            }
        }
        assertTrue(checked > 50, checked + " men whose age changes their attributes");
        assertTrue(matchSeasonStart > 0, "no generated man took his age on the season start");
        assertEquals(0, matchAgeTwenty, "men still generated as 20-year-olds");
    }

    private static Player regenerate(PlayerAttributeGenerator generator, RandomSource root, Player loaded,
            LocalDateTime date) {
        Player p = new Player();
        p.setPerson(loaded.getPerson());
        generator.generatePlayerAttributes(p, loaded.getPerson(), date,
                root.fork("player:" + loaded.getPerson().getId()).fork("attributes"));
        return p;
    }

    private static Float[] attributes(Player p) {
        return new Float[] { p.getAcceleration(), p.getStrength(), p.getSpeed(), p.getStamina(), p.getPassing(),
                p.getKicking(), p.getTackling(), p.getHeading(), p.getConcentration(), p.getShotStopping() };
    }
}
