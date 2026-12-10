package com.rndmodgames.futtoboru.tables.recruitment;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.engine.recruitment.FairOffer;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.UiTooltips;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * SIGN-UX-02: the two widgets the bid and terms forms share: the "Make a fair offer" button and the likely-acceptance
 * band (a word, 1-5 stars, and the why line under them, D46). The band is {@link FairOffer}'s, so it is what the
 * answer will be.
 */
public final class FairOfferView {

    /** actor names (headless tests) */
    public static final String BUTTON = "fair-offer";
    public static final String ODDS = "fair-odds";
    public static final String WHY = "fair-odds-why";

    private FairOfferView() {
    }

    /** @return the "Make a fair offer" button: it runs {@code apply}, then {@code refresh} */
    public static VisTextButton button(Runnable apply, Runnable refresh) {
        VisTextButton b = new VisTextButton(LanguageModLoader.getValue("signux02_fair_button"));
        b.setName(BUTTON);
        UiTooltips.tip(b, "signux02_fair_tip");
        b.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                apply.run();
                refresh.run();
            }
        });
        return b;
    }

    /** @return the likely answer in words with its stars, and the why line under them */
    public static VisTable odds(FairOffer.Read read) {
        VisTable t = new VisTable(true);
        t.setName(ODDS);
        VisLabel word = new WrapLabel(LanguageModLoader.format("signux02_odds_line",
                LanguageModLoader.getValue(read.odds().wordKey())));
        word.setColor(UiTheme.color(read.odds().halves() >= 6 ? "state.positive" : "state.warning"));
        t.add(word).left();
        t.add(PerceptionCard.stars(new PerceptionStars.Rating(true, read.odds().halves(), read.odds().halves()))).left().row();
        if (read.why() != null) {
            VisLabel why = new WrapLabel(read.why());
            why.setWrap(true);
            why.setName(WHY);
            why.setColor(UiTheme.color("text.secondary"));
            t.add(why).left().colspan(2).width(UiTheme.size("text.wrap.narrow")).minWidth(WrapLabel.narrowest()).row();
        }
        return t;
    }
}
