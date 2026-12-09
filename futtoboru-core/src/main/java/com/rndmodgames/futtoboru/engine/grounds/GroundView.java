package com.rndmodgames.futtoboru.engine.grounds;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Stadium;
import com.rndmodgames.futtoboru.engine.recruitment.Perception;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;

/**
 * STARS-04 (D46): a ground as the secretary knows it, in words and stars, from what the game stores and nothing else:
 * <ul>
 * <li>crowd capacity, from the ground's stored capacity ({@link #CAPACITY_CUTS}, words {@code ground_size_1..5});</li>
 * <li>pitch: the turf's condition ({@link Turf#quality}, WEAR-01), worn by play and mended over the summer;</li>
 * <li>accommodation: the game stores no value, so {@link Facts} holds none and it reads "not known" (no stars, no
 * number); a ground record that carries one later is read by {@link #quality}.</li>
 * </ul>
 * The capacity in the paper is a rough figure: each visit to the ground (a match his club played there) narrows the
 * spread; his own ground he knows exactly. {@link #capacity} is pure; {@link #factsOf} reads the stadium and the played
 * matches only. Cuts and widths are placeholders (D30).
 */
public final class GroundView {

    /** capacity in people: the four cuts between the five words */
    public static final double[] CAPACITY_CUTS = { 4000, 8000, 12000, 18000 };
    /** the four cuts between the five quality words (pitch, accommodation) on 0-100 */
    public static final double[] QUALITY_CUTS = { 20, 40, 60, 80 };

    /** the capacity above which a ground is rated no larger */
    static final double CAPACITY_TOP = 30000;
    /** the paper's capacity is this far out (people, half width) before he has been there */
    static final double HEARSAY_HALF_WIDTH = 3500;
    /** each visit narrows it: half width / (1 + VISIT_NARROWS * visits) */
    static final double VISIT_NARROWS = 1.0;
    /** a ground he knows as his own: exact */
    public static final int OWN_VISITS = 99;
    /** a half width this small or less is as good as exact */
    static final double MIN_HALF_WIDTH = 250;

    private GroundView() {
    }

    /**
     * What he knows of a ground; a null field is not known.
     *
     * @param capacity      its stored capacity (people)
     * @param pitch         its pitch, 0-100: the turf's condition (WEAR-01)
     * @param accommodation its stands and shelter, 0-100: not stored today, null
     * @param visits        matches his club has played there
     */
    public record Facts(Integer capacity, Integer pitch, Integer accommodation, int visits) {
    }

    /** @return the capacity (people) as a range; unseen when none is known */
    public static Perception.Range capacity(Facts f) {
        if (f == null || f.capacity() == null || f.capacity() <= 0) {
            return Perception.UNSEEN;
        }
        double c = Math.min(CAPACITY_TOP, f.capacity());
        double half = HEARSAY_HALF_WIDTH / (1 + VISIT_NARROWS * Math.max(0, f.visits()));
        if (half <= MIN_HALF_WIDTH) {
            half = 0;
        }
        return Perception.seen((float) Math.max(0, c - half), (float) Math.min(CAPACITY_TOP, c + half), (float) c);
    }

    /** @return a stored 0-100 quality (pitch, accommodation) as a range, unseen when not stored; narrows with visits */
    public static Perception.Range quality(Integer value, int visits) {
        if (value == null) {
            return Perception.UNSEEN;
        }
        double half = 20 / (1 + VISIT_NARROWS * Math.max(0, visits));
        return Perception.seen((float) Math.max(0, value - half), (float) Math.min(100, value + half), value);
    }

    /** @return the bundle key of a capacity's word ({@code ground_size_1} small .. {@code _5} vast) */
    public static String capacityWordKey(Perception.Range r) {
        return r == null || !r.seen() ? "ground_not_known"
                : "ground_size_" + PerceptionStars.band(r.centre(), CAPACITY_CUTS);
    }

    /** @return the bundle key of a pitch's or accommodation's word ({@code prefix + 1..5}); "not known" when unseen */
    public static String qualityWordKey(String prefix, Perception.Range r) {
        return r == null || !r.seen() ? "ground_not_known" : prefix + PerceptionStars.band(r.centre(), QUALITY_CUTS);
    }

    /** @return what the secretary of {@code observer} knows of {@code ground} (observer null: never been there) */
    public static Facts factsOf(Club observer, Stadium ground) {
        if (ground == null) {
            return null;
        }
        return new Facts(ground.getCapacity(), Turf.quality(ground), null, visits(observer, ground)); // WEAR-01: the turf
    }

    /** matches of the observer's club played at the ground: his own ground he knows fully */
    static int visits(Club observer, Stadium ground) {
        if (observer == null || ground == null) {
            return 0;
        }
        Stadium own = observer.getStadium();
        if (own != null && (own == ground || (own.getDataId() != null && own.getDataId().equals(ground.getDataId())))) {
            return OWN_VISITS;
        }
        if (observer.getPlayedMatches() == null || ground.getClubOwnerId() == null) {
            return 0;
        }
        int n = 0;
        for (Match m : observer.getPlayedMatches()) {
            if (m != null && Boolean.TRUE.equals(m.getIsPlayed()) && ground.getClubOwnerId().equals(m.getHomeClubId())) {
                n++;
            }
        }
        return n;
    }
}
