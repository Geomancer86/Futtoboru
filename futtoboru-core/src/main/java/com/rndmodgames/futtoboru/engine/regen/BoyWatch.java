package com.rndmodgames.futtoboru.engine.regen;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.rndmodgames.futtoboru.data.Boy;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.recruitment.PoolRegion;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.CandidatePools;
import com.rndmodgames.futtoboru.engine.recruitment.Observers;
import com.rndmodgames.futtoboru.engine.recruitment.Perception;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * RG-16 (REGENS.md section 12, P5 youth): the player's side of the boys: who is worth watching, how the club's judge
 * rates his promise, and the three things the secretary may do about a boy (keep an eye on him, write to his
 * schoolmaster, leave him). Only the club's own status and list change ({@link Boy#getStatus}, {@code followedBy});
 * the AI clubs' lists are RG-15's. Nothing here costs money (Q-P5-3). Placeholder numbers (D30).
 */
public final class BoyWatch {

    /** the chance added to "he picks us at 17" by a letter to his schoolmaster: placeholder (D30), RG-17 reads it */
    public static final double BONUS_MIN = 0.05;
    public static final double BONUS_SPAN = 0.10;
    /** what the judge saw of a boy at school or in a school match (placeholder, D30) */
    static final double MINUTES = Perception.MATCH_MINUTES;
    /** the most boys listed */
    public static final int MAX_LIST = 30;

    /** Why the list is empty, or {@link #LISTED}. */
    public enum State {
        /** regens are off in this world: there are no boys */
        OFF,
        /** the club's region keeps no boys yet in this year (the era gate) */
        NOT_YET,
        /** the region is open but nobody is noted yet */
        NONE,
        /** there are boys to list */
        LISTED
    }

    private BoyWatch() {
    }

    /** @return the club's home pool region, or null */
    static PoolRegion regionOf(Club club) {
        return club == null ? null : CandidatePools.homeRegionOf(club);
    }

    /** @return why the tab is empty, or {@link State#LISTED} when {@link #visible} has boys */
    public static State state(SaveGame game, Club club, int year) {
        if (Regens.Door.of(game) == null) {
            return State.OFF;
        }
        if (!visible(game, club).isEmpty()) {
            return State.LISTED;
        }
        return YouthIntake.openIn(game, regionOf(club), year) ? State.NONE : State.NOT_YET;
    }

    /** @return the boys of the club's country (its scouting reach), and any boy we follow; by id */
    public static List<Boy> visible(SaveGame game, Club club) {
        List<Boy> out = new ArrayList<>();
        if (game == null || club == null || Regens.Door.of(game) == null) {
            return out;
        }
        PoolRegion home = regionOf(club);
        for (Boy b : game.getBoys()) {
            boolean ours = !Boy.NONE.equals(b.getStatus()) && b.getFollowedBy().contains(club.getId());
            boolean near = home != null && home.country() != null && home.country().equals(b.getHomeCountry());
            if ((ours || near) && b.getPlayer() != null) {
                out.add(b);
            }
        }
        out.sort(Comparator.comparing(Boy::getId));
        return out;
    }

    /**
     * @return the club's judge (the secretary, the first of its observers): his range for the boy's promise on the
     *         attribute scale, as wide as his doubt and fixed per boy; unseen when the club has no judge
     */
    public static Perception.Range promise(SaveGame game, Club club, Boy boy, RandomSource root) {
        if (boy == null || boy.getPlayer() == null || root == null || boy.getPlayer().getCeiling() == null) {
            return Perception.UNSEEN;
        }
        List<Observers.Observer> judges = Observers.of(game, club, root);
        if (judges.isEmpty()) {
            return Perception.UNSEEN;
        }
        Observers.Observer judge = judges.get(0);
        Player p = boy.getPlayer();
        boolean keeper = Perception.isKeeper(p);
        double sigma = Perception.sigma(Hype.skill(judge.judgement(), keeper), Perception.Group.TECHNICAL, keeper,
                MINUTES) * Hype.CEILING_DOUBT;
        float truth = (float) (Hype.KEY_BASE + Hype.KEY_SPAN * p.getCeiling());
        return Perception.range(truth, sigma, Hype.error(root, "boy:" + judge.key(), p.getId()), 0);
    }

    /** @return the club's boys list order: best promise first (by the judge's centre), then id; at most {@link #MAX_LIST} */
    public static List<Boy> ranked(SaveGame game, Club club, RandomSource root) {
        List<Boy> list = visible(game, club);
        list.sort(Comparator.comparingDouble((Boy b) -> -promise(game, club, b, root).centre())
                .thenComparing(Boy::getId));
        return list.size() > MAX_LIST ? new ArrayList<>(list.subList(0, MAX_LIST)) : list;
    }

    /** Keep an eye on him: noted, the club on his followers. @return true when anything changed */
    public static boolean keepAnEye(Club club, Boy boy) {
        if (club == null || boy == null || !Boy.NONE.equals(boy.getStatus())) {
            return false; // already noted or written to: nothing to add (a letter is not undone)
        }
        boy.setStatus(Boy.NOTED);
        follow(club, boy);
        return true;
    }

    /**
     * Write to his schoolmaster: written, the club on his followers, and the small seeded bonus stored once (the same
     * for the same game seed and boy). Free. @return true when anything changed
     */
    public static boolean writeToSchoolmaster(Club club, Boy boy, RandomSource root) {
        if (club == null || boy == null || root == null || Boy.WRITTEN.equals(boy.getStatus())) {
            return false;
        }
        boy.setStatus(Boy.WRITTEN);
        follow(club, boy);
        RandomSource r = root.fork("schoolmaster:" + boy.getId() + ":" + club.getId());
        boy.setSchoolmasterBonus(BONUS_MIN + BONUS_SPAN * r.nextDouble());
        return true;
    }

    /** Leave him: no status, the club off his followers, the bonus gone. @return true when anything changed */
    public static boolean leave(Club club, Boy boy) {
        if (club == null || boy == null) {
            return false;
        }
        boolean changed = !Boy.NONE.equals(boy.getStatus()) || boy.getFollowedBy().contains(club.getId())
                || boy.getSchoolmasterBonus() != 0;
        boy.setStatus(Boy.NONE);
        boy.getFollowedBy().remove(club.getId());
        boy.setSchoolmasterBonus(0);
        return changed;
    }

    private static void follow(Club club, Boy boy) {
        if (!boy.getFollowedBy().contains(club.getId())) {
            boy.getFollowedBy().add(club.getId());
        }
    }
}
