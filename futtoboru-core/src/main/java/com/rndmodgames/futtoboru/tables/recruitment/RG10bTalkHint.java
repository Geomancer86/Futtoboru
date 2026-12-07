package com.rndmodgames.futtoboru.tables.recruitment;

import java.util.ArrayList;
import java.util.List;

import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.HypeClaim;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.Perception.Range;
import com.rndmodgames.futtoboru.engine.regen.Hype;
import com.rndmodgames.futtoboru.engine.regen.HypeLines;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * RG-10b (D75, D31): in the Candidates detail pane, the talk the player's club can hear about the man, read through
 * the club's own judges ({@link Hype#reading}, the same call the ranking's interest uses): "Talked of as the next
 * Goodall:" and the size as a word with its stars (D46, never a number). Other clubs' staff talk is not heard; nothing
 * when there is no claim or the World's hype is off.
 */
public final class RG10bTalkHint {

    public static final String LINE = "rg10b-talk";

    private RG10bTalkHint() {
    }

    /** @return the live "next X" claims the club can hear about the man (public, or its own staff's) */
    public static List<HypeClaim> heard(SaveGame save, Club club, Player man) {
        List<HypeClaim> out = new ArrayList<>();
        if (save == null || club == null || man == null || man.getId() == null || save.getHypeClaims() == null
                || !Hype.enabled(save)) {
            return out;
        }
        for (HypeClaim c : Hype.heardBy(save, club)) {
            if (c.live() && man.getId().equals(c.getSubject()) && HypeClaim.NEXT.equals(c.getKind())
                    && c.getComparedLabel() != null) {
                out.add(c);
            }
        }
        return out;
    }

    static void add(VisTable t, SaveGame save, Club club, Player man, RandomSource root, float width) {
        java.util.function.Function<String, String> text = LanguageModLoader::getValue;
        for (HypeClaim c : heard(save, club, man)) {
            Range r = Hype.reading(save, club, c, root);
            PerceptionStars.Rating rating = PerceptionStars.of(r);
            WrapLabel line = new WrapLabel(
                    LanguageModLoader.format("rg10b_talk_line", c.getComparedLabel()));
            line.setName(LINE);
            line.setColor(UiTheme.color("text.secondary"));
            t.add(line).left().width(width).minWidth(WrapLabel.narrowest()).padTop(UiTheme.space("sm")).row();
            if (rating.seen()) {
                t.add(PerceptionCard.verdict(text.apply("hype_size_" + HypeLines.band(rating)), rating,
                        null, false)).left().row();
            }
        }
    }
}
