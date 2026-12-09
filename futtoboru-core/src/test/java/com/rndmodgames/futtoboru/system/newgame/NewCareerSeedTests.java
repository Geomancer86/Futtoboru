package com.rndmodgames.futtoboru.system.newgame;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * NG-WORLD (DIV-02): the world seed of New Career. A seed reaches {@link SaveGame#getSeed()}, a typed one is a
 * non-default world option, and a career started from a seed (typed after the session drew another) is the same
 * world as one the session drew that seed for.
 */
@Tag("slow")
class NewCareerSeedTests extends BaseTest {

    private static final long SEED = 1888L;

    @AfterAll
    static void finish() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    private static Futtoboru freshApp(long seed) {
        Futtoboru app = new Futtoboru(seed);
        app.prepareNewGame();
        return app;
    }

    private static Country england() {
        return DatabaseLoader.getInstance().getCountryByDataId("england");
    }

    private static NewCareerChoices choices() {
        Person owner = new Person();
        owner.setName("Test");
        owner.setLastname("Secretary");
        owner.setBirthDate(LocalDateTime.of(1850, 7, 14, 0, 0));
        owner.setCountry(england());
        List<Country> selected = new ArrayList<>();
        selected.add(england());
        DatabaseLoader db = DatabaseLoader.getInstance();
        return new NewCareerChoices().season(db.getSeasonByDataId("1888-89")).manager(owner).countries(selected)
                .startingCountry(england()).profession(db.getProfessionByDataId(Profession.MANAGER))
                .club(db.getClubByDataId("preston-north-end"));
    }

    private static List<String> world(SaveGame game) {
        List<String> out = new ArrayList<>();
        for (Club c : game.getAllClubs()) {
            out.add("club " + c.getId() + " " + c.getDataId());
            for (Player p : c.getPlayers()) {
                out.add(p.getId() + ":" + p.getAcceleration() + "/" + p.getDribbling() + "/" + p.getCourage() + "/"
                        + p.getStamina());
            }
        }
        return out;
    }

    @Test
    void aTypedSeedRebuildsTheWorldOfThatSeed() {
        // the session drew 7; the player types 1888 on the World step
        Futtoboru typedApp = freshApp(7L);
        SaveGame typed = new NewCareerBuilder(typedApp).start(choices().seed(SEED).seedTyped(true));
        assertEquals(Long.valueOf(SEED), typed.getSeed(), "the typed seed reaches the save");
        assertNotNull(typed.getCurrentClub());
        assertEquals("preston-north-end", typed.getCurrentClub().getDataId());
        assertTrue(WorldOptions.seedTyped(typed));
        assertEquals(Long.toString(SEED), WorldOptions.nonDefault(typed).get(WorldOptions.SEED));
        List<String> typedWorld = world(typed);

        // a session that drew 1888 itself, the seed untouched
        Futtoboru drawnApp = freshApp(SEED);
        SaveGame drawn = new NewCareerBuilder(drawnApp).start(choices().seed(SEED));
        assertEquals(Long.valueOf(SEED), drawn.getSeed());
        assertFalse(WorldOptions.seedTyped(drawn));
        assertNull(WorldOptions.nonDefault(drawn).get(WorldOptions.SEED), "a drawn seed is the default");

        assertFalse(typedWorld.isEmpty());
        assertEquals(typedWorld, world(drawn), "the same seed and choices make the same world");
    }

    @Test
    void seedTextIsReadAsANumberOrHashed() {
        assertEquals(Long.valueOf(123L), NewCareerChoices.parseSeed("  123 "));
        assertEquals(Long.valueOf(-5L), NewCareerChoices.parseSeed("-5"));
        assertNull(NewCareerChoices.parseSeed("   "));
        assertNull(NewCareerChoices.parseSeed(null));
        Long word = NewCareerChoices.parseSeed("preston");
        assertNotNull(word);
        assertEquals(word, NewCareerChoices.parseSeed("preston"), "a word is the same seed every time");
    }
}
