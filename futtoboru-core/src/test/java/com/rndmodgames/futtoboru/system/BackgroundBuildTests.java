package com.rndmodgames.futtoboru.system;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.ui.LoadingOverlay;

/**
 * LOAD-H1: the splash builds the database on background threads (one step after the other), so a frame never waits on
 * a build step. The seeded build is the same: the same people, clubs, men and attributes as the build run at once on
 * the calling thread, with the same seed (the same {@code random.fork} order).
 */
@Tag("slow")
class BackgroundBuildTests {

    @AfterAll
    static void reset() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @Test
    void aBackgroundBuildEqualsTheRenderThreadBuildAndNoFrameWaitsOnAStep() throws Exception {
        GameData data = GameData.loadDefault();
        DatabaseLoader.load(data, RandomSource.seeded(1888L)); // the build at once, on this thread
        String atOnce = fingerprint();
        String render = Thread.currentThread().getName();

        // the old splash: every build step on the render thread, a frame budget between them
        DatabaseLoader.setRandom(RandomSource.seeded(1888L));
        long renderLongest = longestFrame(DatabaseLoader.loadSteps(false));
        assertEquals(render, DatabaseLoader.builtOnThread());
        assertEquals(atOnce, fingerprint(), "the render-thread steps build what the build at once builds");

        // LOAD-H1: every build step off the render thread
        DatabaseLoader.setRandom(RandomSource.seeded(1888L));
        long backgroundLongest = longestFrame(DatabaseLoader.loadSteps(true));
        assertNotEquals(render, DatabaseLoader.builtOnThread(), "the build ran off the render thread");
        assertFalse(DatabaseLoader.isRebuilding());
        assertEquals(atOnce, fingerprint(), "the background build is the seeded build");
        Log.info(Log.DATA_LOADING, "BackgroundBuildTests", "longest frame: render-thread steps " + renderLongest
                + " ms, background steps " + backgroundLongest + " ms");
        assertTrue(backgroundLongest < 250, "a frame waited " + backgroundLongest + " ms on a build step");
    }

    /** the steps run a frame budget at a time, as the splash does; the longest call in ms */
    private static long longestFrame(LoadProgress steps) throws InterruptedException {
        long longest = 0;
        boolean finished;
        do {
            long start = System.nanoTime();
            finished = steps.runFor(LoadingOverlay.FRAME_BUDGET_NANOS);
            longest = Math.max(longest, (System.nanoTime() - start) / 1_000_000L);
            if (!finished) {
                Thread.sleep(2); // the frame is drawn
            }
        } while (!finished);
        return longest;
    }

    /** every person, club and man of the database with his drawn values */
    static String fingerprint() throws Exception {
        DatabaseLoader db = DatabaseLoader.getInstance();
        StringBuilder sb = new StringBuilder();
        List<Person> persons = new ArrayList<>(db.getPersons());
        persons.sort(Comparator.comparing(Person::getId, Comparator.nullsFirst(Comparator.naturalOrder())));
        for (Person p : persons) {
            sb.append(p.getId()).append('|').append(p.getDataId()).append('|').append(p.getName()).append(' ')
                    .append(p.getLastname()).append('|').append(p.getBirthDate()).append('\n');
        }
        List<Club> clubs = new ArrayList<>(db.getClubs());
        clubs.sort(Comparator.comparing(Club::getId, Comparator.nullsFirst(Comparator.naturalOrder())));
        List<Method> getters = new ArrayList<>();
        for (Method m : Player.class.getMethods()) {
            Class<?> t = m.getReturnType();
            if (m.getParameterCount() == 0 && m.getName().startsWith("get")
                    && (t == Float.class || t == Double.class || t == String.class || t == Integer.class)) {
                getters.add(m);
            }
        }
        getters.sort(Comparator.comparing(Method::getName));
        int men = 0;
        for (Club c : clubs) {
            sb.append(c.getId()).append('|').append(c.getDataId()).append('|').append(c.getName()).append('|')
                    .append(c.getPlayerContracts() == null ? 0 : c.getPlayerContracts().size()).append('\n');
            for (Player pl : c.getPlayers()) {
                men++;
                sb.append("  ").append(pl.getId()).append('|')
                        .append(pl.getPerson() == null ? null : pl.getPerson().getId() + " " + pl.getPerson().getBirthDate())
                        .append('|').append(pl.getPosition());
                for (Method m : getters) {
                    sb.append('|').append(m.invoke(pl));
                }
                sb.append('\n');
            }
        }
        sb.append(db.getSeasons().size()).append(" seasons\n");
        assertTrue(men > 500, "the build made the clubs' men: " + men);
        return sb.toString();
    }
}
