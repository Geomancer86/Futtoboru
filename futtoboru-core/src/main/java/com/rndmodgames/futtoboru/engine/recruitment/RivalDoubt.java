package com.rndmodgames.futtoboru.engine.recruitment;

import java.math.BigDecimal;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.engine.finances.PerceivedMoney;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * AI-DOUBT (D31): an AI club cannot know what the player could not. A decision an AI president or manager takes on a
 * RIVAL's figure reads it here, through the doubt the player's screens show: the money through the very band of
 * {@link PerceivedMoney#band} (the AI takes the band's middle), a strength through the same spread
 * ({@link PerceivedMoney#spread}: narrower in its own league, wider abroad, narrower the better known the rival) on a
 * named fork {@code perceive:strength:<observer>:<rival>:<kind>}, so a read is the same every time for a seed and moves
 * only as the truth does. The club's OWN figures are read exact (never routed here). Spreads are placeholder (D30).
 */
public final class RivalDoubt {

    /** a strength figure's doubt as a share of the money doubt: a squad is easier to see than a bank book (placeholder) */
    static final double STRENGTH_SHARE = 0.4;
    /** the read's centre may sit this far (share of the half-width) from the truth: the band's own skew */
    static final double SKEW = 0.6;

    private RivalDoubt() {
    }

    /** @return the root of the game's draws (the game's seed) */
    public static RandomSource root(SaveGame game) {
        return RandomSource.seeded(game != null && game.getSeed() != null ? game.getSeed() : 0L);
    }

    private static boolean same(Club a, Club b) {
        return a == b || a != null && b != null && a.getId() != null && a.getId().equals(b.getId());
    }

    /** @return the middle of the band the player would see of {@code rival}'s {@code kind} figure; the truth if it is the observer's own */
    public static BigDecimal money(SaveGame game, Club observer, Club rival, String kind, BigDecimal truth) {
        if (truth == null || rival == null || observer == null || same(observer, rival)) {
            return truth;
        }
        PerceivedMoney.Band b = PerceivedMoney.band(game, root(game), observer, rival, kind, truth);
        return b.lo().add(b.hi()).divide(BigDecimal.valueOf(2), 2, java.math.RoundingMode.HALF_UP);
    }

    /** @return the half-width, as a share of the figure, of the observer's doubt about a rival's strength */
    public static double strengthSpread(SaveGame game, Club observer, Club rival) {
        return STRENGTH_SHARE * PerceivedMoney.spread(game, observer, rival);
    }

    /**
     * @param kind which strength ("eleven", "danger:<man id>"), so each has its own offset
     * @return {@code truth} (a strength or ability of {@code rival}'s men) as {@code observer} reads it: within the
     *         spread of the truth, stable per seed; the truth itself for his own club or without a game
     */
    public static double strength(SaveGame game, Club observer, Club rival, String kind, double truth) {
        if (game == null || rival == null || observer == null || same(observer, rival)) {
            return truth;
        }
        RandomSource r = root(game).fork("perceive:strength:" + observer.getId() + ":" + rival.getId() + ":" + kind);
        double u = (r.nextDouble() * 2 - 1) * SKEW;
        return truth - strengthSpread(game, observer, rival) * Math.abs(truth) * u;
    }
}
