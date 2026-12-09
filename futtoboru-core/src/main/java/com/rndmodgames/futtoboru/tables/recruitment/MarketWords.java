package com.rndmodgames.futtoboru.tables.recruitment;

import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.engine.recruitment.MarketVerdict;
import com.rndmodgames.futtoboru.system.GameOptions;
import com.rndmodgames.futtoboru.tables.ForeignMoneyCell;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.UiTooltips;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * TRF-18 (D46): one man's market verdict in words and stars, the line the market list ({@link AbroadCard}) and the
 * offer card ({@link SigningForm#approachActions}) share: the eligibility word (hover: the gate's why line), the
 * willingness word with its stars as precise as the club's knowledge of him (hover: what weighs on him; the chance only
 * behind "Show figures"), and the fee in our money (hover: the original in the other club's money and the rate).
 */
public final class MarketWords {

    public static final String NAME = "trf18-market";
    public static final String ELIGIBILITY = "trf18-elig";
    public static final String WILLINGNESS = "trf18-will";
    public static final String STARS = "trf18-stars";
    public static final String FEE = "trf18-fee";

    private MarketWords() {
    }

    /** @return the stars of a willingness as seen by an observer whose doubt is {@code spread} */
    public static PerceptionStars.Rating stars(MarketVerdict.Verdict v, double spread) {
        return PerceptionStars.around(v.willingness(), MarketVerdict.WILLING_CUTS, spread);
    }

    /**
     * @param spread  the observer's doubt ({@link MarketVerdict#spread})
     * @param feeText the fee line in our money, or null for none
     * @param feeTip  its hover (the original), or null
     */
    public static VisTable line(MarketVerdict.Verdict v, double spread, String feeText, String feeTip) {
        return line(v, spread, feeText, feeTip, null);
    }

    /** POL-07: as {@link #line(MarketVerdict.Verdict, double, String, String)} with the fee in their money after it, small */
    public static VisTable line(MarketVerdict.Verdict v, double spread, String feeText, String feeTip,
            String feeTheirs) {
        VisTable t = new VisTable();
        t.setName(NAME);
        float gap = UiTheme.space("sm");
        VisLabel elig = new WrapLabel(v.eligibilityWord());
        elig.setName(ELIGIBILITY);
        elig.setColor(UiTheme.color(v.eligibility().allowed() ? "text.secondary" : "state.negative"));
        String why = v.why() != null ? v.why() : LanguageModLoader.getValue("trf18_elig_home_tip");
        t.add(UiTooltips.tipText(elig, why)).left().padRight(gap);
        VisLabel will = new WrapLabel(LanguageModLoader.format("trf18_will_line", v.willingnessWord()));
        will.setName(WILLINGNESS);
        will.setColor(UiTheme.color("text.secondary"));
        PerceptionStars.Rating rating = stars(v, spread);
        String tip = willTip(v, rating);
        t.add(UiTooltips.tipText(will, tip)).left().padRight(UiTheme.space("xs"));
        StarRating s = new StarRating(rating);
        s.setName(STARS);
        t.add(UiTooltips.tipText(s, tip)).left().padRight(gap);
        if (feeText != null) {
            VisLabel fee = new WrapLabel(feeText);
            fee.setName(FEE);
            fee.setColor(UiTheme.color("text.secondary"));
            if (feeTip != null) {
                UiTooltips.tipText(fee, feeTip);
            }
            t.add(ForeignMoneyCell.of(fee, feeTheirs, UiTheme.size("text.wrap"))).left();
        }
        return t;
    }

    /** @return the willingness hover: what weighs on him, the stars in words, the chance behind "Show figures" */
    static String willTip(MarketVerdict.Verdict v, PerceptionStars.Rating rating) {
        StringBuilder b = new StringBuilder(LanguageModLoader.getValue("trf18_will_tip"));
        if (v.willWhy() != null) {
            b.append('\n').append(v.willWhy());
        }
        String stars = PerceptionStars.text(rating);
        if (!stars.isEmpty()) {
            b.append('\n').append(stars);
        }
        if (GameOptions.showFigures()) {
            b.append('\n').append(LanguageModLoader.format("trf18_will_figure",
                    GameFormat.decimal(v.willingness() * 100, 0)));
        }
        return b.toString();
    }
}
