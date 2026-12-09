package com.rndmodgames.futtoboru.tables.finances;

import com.kotcrab.vis.ui.widget.VisLabel;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.engine.finances.FinanceWords;
import com.rndmodgames.futtoboru.system.GameOptions;
import com.rndmodgames.futtoboru.tables.club.Cards;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.futtoboru.tables.recruitment.StarRating;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * FIN-WORDS (D46): the finances head line, "Sound ★★★★☆ the gate covers the wages", then the wage bill the same way.
 * Words always; the stars in words-and-stars (the default); the figures (weeks in hand, share of receipts) only in the
 * figures mode. The club's own books are known exactly (whole stars); another club's are hearsay, so the same
 * judgement shows a star either side of it (placeholder spread, D30). Any screen showing a club's finances uses this
 * with {@link FinanceWords#of}.
 */
public final class FinanceReadout {

    /** placeholder (D30): half stars of doubt either side for another club's books */
    static final int HEARSAY_HALVES = 2;

    private FinanceReadout() {
    }

    /** @return the stars of a band (1..5): exact for his own club, a star of doubt either side for another */
    public static PerceptionStars.Rating stars(int band, boolean own) {
        if (band <= 0) {
            return PerceptionStars.NONE;
        }
        PerceptionStars.Rating exact = PerceptionStars.whole(band);
        if (own) {
            return exact;
        }
        return new PerceptionStars.Rating(true, Math.max(2, exact.lo() - HEARSAY_HALVES),
                Math.min(10, exact.hi() + HEARSAY_HALVES));
    }

    /** the colour of a band's word: red low, plain in the middle, green high */
    static String token(int band) {
        return band <= 0 ? "text.secondary" : band <= 2 ? "state.negative" : band >= 4 ? "state.positive" : "text.primary";
    }

    /** @return the health's figure ("14 weeks of running costs in hand"), null when none applies */
    static String healthFigure(FinanceWords.Health h) {
        if (!GameOptions.showFigures() || h.band() <= 1 && h.weeksInHand() <= 0) {
            return null;
        }
        if (Double.isInfinite(h.weeksInHand())) {
            return LanguageModLoader.getValue("finances_health_figure_none");
        }
        return LanguageModLoader.format("finances_health_figure", GameFormat.integer((long) Math.floor(h.weeksInHand())));
    }

    /** @return the wage bill's figure ("62% of receipts"), null when none applies */
    static String wageFigure(FinanceWords.WageBill w) {
        if (!GameOptions.showFigures() || !w.known()) {
            return null;
        }
        return LanguageModLoader.format("finances_wagebill_figure", GameFormat.integer(Math.round(w.share() * 100)));
    }

    /** the card: one line for the health, one for the wage bill */
    public static VisTable card(FinanceWords.Reading reading, boolean own) {
        VisTable card = Cards.card();
        card.setName("finance-readout");
        FinanceWords.Health h = reading.health();
        line(card, "finances_health_title", h.band(), LanguageModLoader.getValue(h.wordKey()),
                LanguageModLoader.getValue(h.why().key()), healthFigure(h), own, "finance-health");
        FinanceWords.WageBill w = reading.wageBill();
        line(card, "finances_wagebill_title", w.band(), LanguageModLoader.getValue(w.wordKey()),
                LanguageModLoader.getValue(w.whyKey()), wageFigure(w), own, "finance-wagebill");
        return card;
    }

    private static void line(VisTable card, String titleKey, int band, String word, String why, String figure,
            boolean own, String name) {
        card.add(Cards.header(LanguageModLoader.getValue(titleKey))).left().minWidth(UiTheme.size("col.wide"));
        VisLabel w = new WrapLabel(word);
        w.setName(name);
        w.setFontScale(UiTheme.fontScale("subheading"));
        w.setColor(UiTheme.color(token(band)));
        card.add(w).left().padRight(UiTheme.space("sm"));
        card.add(com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard.stars(stars(band, own))).left().padRight(UiTheme.space("sm"));
        String rest = figure == null ? why : LanguageModLoader.format("finances_why_with_figure", why, figure);
        VisLabel reason = Cards.prose(rest, "text.secondary"); // FIX-FITPANE: wraps, so the card narrows with the panel
        reason.setName(name + "-why");
        card.add(reason).left().expandX().fillX();
        card.row();
    }
}
