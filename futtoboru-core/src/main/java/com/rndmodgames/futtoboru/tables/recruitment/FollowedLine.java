package com.rndmodgames.futtoboru.tables.recruitment;

import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.recruitment.Candidate;
import com.rndmodgames.futtoboru.engine.regen.BoyPromotion;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * RG-17: in the Candidates detail pane, the line for a man the player's club followed as a boy: "Followed since 1891"
 * (and, when it wrote to his schoolmaster, that the letter may help). Nothing for any other man.
 */
public final class FollowedLine {

    public static final String LINE = "rg17-followed";
    public static final String LETTER = "rg17-letter";

    private FollowedLine() {
    }

    /** @return the text of the line, or null when the club did not follow him */
    public static String text(Candidate c, Club club) {
        Integer since = BoyPromotion.followedSince(c, club);
        return since == null ? null : LanguageModLoader.format("rg17_followed_since", String.valueOf(since));
    }

    static void add(VisTable t, Candidate c, Club club, float width) {
        String line = text(c, club);
        if (line == null) {
            return;
        }
        WrapLabel l = new WrapLabel(line);
        l.setName(LINE);
        l.setColor(UiTheme.color("text.secondary"));
        t.add(l).left().width(width).minWidth(WrapLabel.narrowest()).padTop(UiTheme.space("xs")).row();
        if (BoyPromotion.bonus(c, club) > 0) {
            WrapLabel w = new WrapLabel(LanguageModLoader.getValue("rg17_letter_helps"));
            w.setName(LETTER);
            w.setColor(UiTheme.color("text.secondary"));
            t.add(w).left().width(width).minWidth(WrapLabel.narrowest()).row();
        }
    }
}
