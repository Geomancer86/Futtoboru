package com.rndmodgames.futtoboru.tables.player;

import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.Perception;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;

/**
 * FIX-PERC-NAV (D46): the one door a man's marks (a season's average, a match mark, the last ratings) pass through
 * before the player page shows them. A man of the player's own club is known (the mark as it is); any other man's
 * marks are what the club's observers make of them: moved by a fixed, seeded error that grows with the doubt of the
 * club's view of him ({@link PlayerDetailData#markSpread}), so word, figure and stars never give the true value away.
 * No draw per call: the same man and mark always read alike.
 */
public final class PerceivedMarks {

    /** one attribute point of doubt, in marks: a word band is 4 attribute points wide and 1 mark wide here */
    private static final double MARKS_PER_POINT = (PlayerDetailData.GOOD_FROM - PlayerDetailData.FAIR_FROM) / 4.0;

    private final double spread;
    private final RandomSource root;
    private final Long playerId;

    private PerceivedMarks(double spread, RandomSource root, Long playerId) {
        this.spread = spread;
        this.root = root;
        this.playerId = playerId;
    }

    /** @return marks known to the letter (his own club's man) */
    public static PerceivedMarks known() {
        return new PerceivedMarks(0, null, null);
    }

    /** @return the view the club has of {@code man}: known for his own men, else through his observers */
    public static PerceivedMarks of(SaveGame save, Player man, RandomSource root) {
        if (man == null || save == null || Perception.isOwn(save, man)) {
            return known();
        }
        double spread = PlayerDetailData.markSpread(Perception.report(save, man, root));
        return new PerceivedMarks(spread, root, man.getId());
    }

    /** @return the view for a given doubt (attribute points either side); 0 is known */
    public static PerceivedMarks withSpread(double spread, RandomSource root, Long playerId) {
        return new PerceivedMarks(spread, root, playerId);
    }

    /** @return the doubt of this view, in attribute points either side (0 when known) */
    public double spread() {
        return spread;
    }

    /** @return true when the marks are known exactly */
    public boolean isKnown() {
        return spread <= 0;
    }

    /** @return the mark as the club's observers make of it (0 or less stays 0: not rated) */
    public double perceive(double mark) {
        if (mark <= 0 || isKnown() || root == null) {
            return mark;
        }
        RandomSource r = root.fork("perceive:mark:" + playerId + ":" + Math.round(mark * 10));
        double bell = (r.nextDouble() + r.nextDouble() + r.nextDouble() - 1.5) / 1.5; // -1..1
        return Math.max(1.0, Math.min(10.0, mark + bell * spread * MARKS_PER_POINT));
    }

    /** @return each mark perceived (the order kept) */
    public List<Double> perceive(List<Double> marks) {
        List<Double> out = new ArrayList<>(marks.size());
        for (double m : marks) {
            out.add(perceive(m));
        }
        return out;
    }

    /** @return the stars of an already perceived mark, as sure as the view ({@link PerceptionStars#around}) */
    public PerceptionStars.Rating stars(double perceivedMark) {
        return PlayerDetailData.careerStars(perceivedMark, spread);
    }
}
