package com.rndmodgames.futtoboru.tables.player;

import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.data.RatingBasis;
import com.rndmodgames.futtoboru.system.generators.RatingProfile;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * RAT-E8 (D46/D62): the "why" line of a man's rating on his detail page. A man rated from evidence: his counted facts in
 * words ("14 League games, 2 goals, 1 cap", zeros omitted) and the confidence as stars (wider when it is low); a man
 * rated by hand: "Rated by hand from the sources"; a man with no record (the c = 0 prior): "No record found" with the
 * widest stars. Another club's man shows only what the club could read in the papers: the counted facts, never the
 * stars (they would give the rating away) nor how the rating was made (D46 observer rule). No draw, no new number.
 */
public final class RatingBasisLine {

    /** @param text the line; @param stars its confidence, or null when the line carries none */
    public record Line(String text, PerceptionStars.Rating stars) {
    }

    private RatingBasisLine() {
    }

    /** @return the line for a man's basis, or null when there is nothing to say (no basis, or not ours and unrecorded) */
    public static Line of(RatingBasis basis, boolean own) {
        if (basis == null) {
            return null;
        }
        if (basis.kind() == RatingBasis.Kind.HAND) {
            return own ? new Line(LanguageModLoader.getValue("rat_basis_hand"), null) : null;
        }
        if (basis.kind() == RatingBasis.Kind.EVIDENCE && basis.hasFacts()) {
            String text = LanguageModLoader.format("rat_basis_from", facts(basis));
            if (!own || basis.r() == null) {
                return new Line(text, null);
            }
            return new Line(text, RatingProfile.stars(basis.r(), basis.confidence()));
        }
        if (basis.kind() == RatingBasis.Kind.BAND) { // SEEN-M1: made from his club's band: stars as wide as the prior's
            return !own || basis.r() == null ? null
                    : new Line(LanguageModLoader.getValue("rat_basis_band"), RatingProfile.stars(basis.r(), 0.0));
        }
        // the c = 0 prior (or an evidence row with no counted fact): no record found, his club's reserve level
        String text = LanguageModLoader.getValue("rat_basis_prior");
        if (!own) {
            return new Line(text, null);
        }
        return new Line(text, RatingProfile.stars(basis.r() == null ? 0.35 : basis.r(), 0.0));
    }

    /** @return the counted facts in words, zeros omitted: "14 League games, 2 goals, 1 cap, captain" */
    public static String facts(RatingBasis b) {
        List<String> parts = new ArrayList<>();
        count(parts, b.leagueApps(), "rat_ev_league");
        count(parts, b.leagueGoals(), "rat_ev_goal");
        count(parts, b.cupApps(), "rat_ev_cup");
        count(parts, b.caps(), "rat_ev_cap");
        if (b.captain()) {
            parts.add(LanguageModLoader.getValue("rat_ev_captain"));
        }
        return String.join(", ", parts);
    }

    private static void count(List<String> parts, int n, String key) {
        if (n > 0) {
            parts.add(LanguageModLoader.format(n == 1 ? key + "_1" : key + "_n", n));
        }
    }
}
