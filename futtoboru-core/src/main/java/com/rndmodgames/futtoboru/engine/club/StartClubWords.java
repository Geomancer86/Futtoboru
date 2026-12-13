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

    /** the band cuts of the share (0-100) of the other clubs a club beats */
    static final double[] CUTS = { 20, 40, 60, 80 };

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
        int fans = band(club, peers, ClubStature::fanTier);
        int standing = club.getStature() != null ? ClubStature.of(club) : (ground + fans + 1) / 2;
        int money = band(club, peers, c -> BookMoney.balancePounds(c).doubleValue());
        if (BookMoney.balancePounds(club).signum() < 0) {
            money = 1; // in the red is the lowest word whatever the others hold
        }
        return new Card(standing, ground, money, Math.max(1, Math.min(5, standing)));
    }

    private static double capacity(Club c) {
        return c.getStadium() != null && c.getStadium().getCapacity() != null ? c.getStadium().getCapacity() : 0;
    }

    /** the band of the club's value among the peers: the share of the others it beats (ties count half) */
    static int band(Club club, List<Club> peers, ToDoubleFunction<Club> value) {
        double mine = value.applyAsDouble(club);
        double beaten = 0;
        int others = 0;
        for (Club other : peers) {
            if (other == null || other == club) {
                continue;
            }
            others++;
            double v = value.applyAsDouble(other);
            beaten += mine > v ? 1 : mine == v ? 0.5 : 0;
        }
        return others == 0 ? 3 : PerceptionStars.band(100.0 * beaten / others, CUTS);
    }
}
