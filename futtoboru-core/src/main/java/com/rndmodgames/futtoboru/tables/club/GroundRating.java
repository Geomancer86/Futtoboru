package com.rndmodgames.futtoboru.tables.club;

import com.kotcrab.vis.ui.widget.VisLabel;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Stadium;
import com.rndmodgames.futtoboru.engine.grounds.GroundView;
import com.rndmodgames.futtoboru.engine.recruitment.Perception;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.UiTooltips;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * STARS-04 (D46): a ground's capacity, pitch and accommodation as a word and stars (the figure only with "Show
 * figures"), for the cards and facts that used to print the capacity. A value the game does not store reads "not
 * known": no stars, no number.
 */
public final class GroundRating {

    private GroundRating() {
    }

    /** the capacity of {@code ground} as the secretary of {@code observer} knows it; "not known" without one */
    public static VisTable capacity(Stadium ground, Club observer) {
        GroundView.Facts facts = GroundView.factsOf(observer, ground);
        Perception.Range r = GroundView.capacity(facts);
        if (!r.seen()) {
            return unknown();
        }
        VisTable cell = PerceptionCard.verdict(LanguageModLoader.getValue(GroundView.capacityWordKey(r)),
                PerceptionStars.onScale(r, GroundView.CAPACITY_CUTS), GameFormat.integer(facts.capacity()), false);
        return UiTooltips.tipText(cell, LanguageModLoader.format("ground_size_why", facts.visits() >= GroundView.OWN_VISITS
                ? LanguageModLoader.getValue("ground_size_own") : String.valueOf(facts.visits())));
    }

    /** the pitch of {@code ground}: not stored today, so "not known" */
    public static VisTable pitch(Stadium ground, Club observer) {
        return quality("ground_pitch_", GroundView.factsOf(observer, ground), true);
    }

    /** the accommodation of {@code ground}: not stored today, so "not known" */
    public static VisTable accommodation(Stadium ground, Club observer) {
        return quality("ground_accommodation_", GroundView.factsOf(observer, ground), false);
    }

    private static VisTable quality(String prefix, GroundView.Facts facts, boolean pitch) {
        if (facts == null) {
            return unknown();
        }
        Perception.Range r = GroundView.quality(pitch ? facts.pitch() : facts.accommodation(), facts.visits());
        if (!r.seen()) {
            return unknown();
        }
        VisTable cell = PerceptionCard.verdict(LanguageModLoader.getValue(GroundView.qualityWordKey(prefix, r)),
                PerceptionStars.onScale(r, GroundView.QUALITY_CUTS), null, false);
        // WEAR-01: the pitch is the turf: worn by the matches, mended by the groundsmen and the summer
        return pitch ? UiTooltips.tipText(cell, LanguageModLoader.getValue("ground_pitch_why")) : cell;
    }

    /** "not known" in the muted colour, no stars */
    static VisTable unknown() {
        VisTable t = new VisTable();
        VisLabel label = new WrapLabel(LanguageModLoader.getValue("ground_not_known"));
        label.setColor(UiTheme.color("text.muted"));
        t.add(label).left();
        return t;
    }

    /**
     * the capacity as plain text for a line of prose: the word, with its stars in words ("Large (4 stars)") when stars
     * show, the figure alone with "Show figures", "not known" without a capacity
     */
    public static String capacityText(Stadium ground, Club observer) {
        GroundView.Facts facts = GroundView.factsOf(observer, ground);
        Perception.Range r = GroundView.capacity(facts);
        if (!r.seen()) {
            return LanguageModLoader.getValue("ground_not_known");
        }
        if (com.rndmodgames.futtoboru.system.GameOptions.showFigures()) {
            return GameFormat.integer(facts.capacity());
        }
        return PerceptionStars.withText(LanguageModLoader.getValue(GroundView.capacityWordKey(r)),
                PerceptionStars.onScale(r, GroundView.CAPACITY_CUTS));
    }
}
