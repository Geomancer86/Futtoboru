package com.rndmodgames.futtoboru.engine.club;

import java.util.List;
import java.util.function.ToDoubleFunction;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.engine.finances.BookMoney;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * UXP-21: the club card of New career. A club's standing, ground, money and what its board will expect, judged by the
 * game's perception (words with 1-5 stars, D46) against the other clubs the card list offers: never an exact hidden
 * number. A club with a stature set (the committee's reading) is judged by it; the others by their ground and fans.
 * No dice, no country or year in the rules: the clubs are measured against each other.
 */
public final class StartClubWords {

    /** the band cuts of the share (0-100) of the other clubs a club beats (kept for the stature words) */
    static final double[] CUTS = { 20, 40, 60, 80 };
    /**
     * FIX-ARG67R-C: the cuts of a figure against the largest one among the peers: halving steps, so a 100,000 ground
     * is great, 50,000 large, 25,000 fair, 12,000 small and below that modest. A league full of big clubs no longer
     * reads "great" for all of them (the rank among the peers saturated), a figure scale follows the data.
     */
    static final double[] SCALE = { 1.0 / 16, 1.0 / 8, 1.0 / 4, 1.0 / 2 };

    /** the four judgements as bands 1..5 */
    public record Card(int standing, int ground, int money, int expects) {

        /** @return "Standing: Leading (4 stars) · Ground: ... · Money: ..." */
        public String line() {
            return LanguageModLoader.format("uxp21_club_line", word("uxp21_standing_", standing),
                    word("uxp21_ground_", ground), word("uxp21_money_", money));
        }

        /** @return "The board expects: to challenge for the title" */
        public String expectsLine() {
            return LanguageModLoader.format("uxp21_club_expects", expectsWord());
        }

        /** @return what the board will expect, in words */
        public String expectsWord() {
            return plain("uxp21_expect_", expects);
        }
    }

    private StartClubWords() {
    }

    private static String plain(String prefix, int band) {
        return LanguageModLoader.getValue(prefix + band);
    }

    private static String word(String prefix, int band) {
        return PerceptionStars.withText(LanguageModLoader.getValue(prefix + band), PerceptionStars.whole(band));
    }

    /** @return the card of {@code club} among {@code peers} (the clubs the list offers, the club included) */
    public static Card of(Club club, List<Club> peers) {
        int ground = band(club, peers, StartClubWords::capacity);
        int money = band(club, peers, c -> BookMoney.balancePounds(c).doubleValue());
        // the fans' regard is the same tier for most clubs of a start, so it cannot tell them apart: ground and money do
        int standing = club.getStature() != null ? ClubStature.of(club) : (ground + money + 1) / 2;
        if (BookMoney.balancePounds(club).signum() < 0) {
            money = 1; // in the red is the lowest word whatever the others hold
        }
        return new Card(standing, ground, money, Math.max(1, Math.min(5, standing)));
    }

    private static double capacity(Club c) {
        return c.getStadium() != null && c.getStadium().getCapacity() != null ? c.getStadium().getCapacity() : 0;
    }

    /** the band of the club's value against the largest value among the peers (halving steps, {@link #SCALE}) */
    static int band(Club club, List<Club> peers, ToDoubleFunction<Club> value) {
        double top = 0;
        int others = 0;
        for (Club other : peers) {
            if (other != null) {
                top = Math.max(top, value.applyAsDouble(other));
                others += other == club ? 0 : 1;
            }
        }
        double mine = value.applyAsDouble(club);
        if (others == 0 || top <= 0) {
            return 3;
        }
        double share = Math.max(0, mine) / top;
        int band = 1;
        for (double cut : SCALE) {
            if (share >= cut) {
                band++;
            }
        }
        return band;
    }
}
