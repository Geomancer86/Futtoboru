package com.rndmodgames.futtoboru.tables.player;

import java.util.List;
import java.util.function.Function;

import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.data.HypeClaim;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.messages.Press;
import com.rndmodgames.futtoboru.engine.regen.Hype;
import com.rndmodgames.futtoboru.engine.regen.HypeLines;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * RG-9 (REGENS.md section 5): under the Likeness rows of a man's page, the talk about him that his club can hear: who
 * said it (the voice named), "the next {label}", and the size as a word with its stars by that voice (D46, never a
 * number). Claims of other clubs' staff are not heard; nothing when the World's press hype is off or nobody talks.
 */
public final class HypeCard {

    public static final String LINE = "hype-claim";

    private HypeCard() {
    }

    public static void add(VisTable infoTable, SaveGame save, Player man) {
        if (save == null || man == null || man.getId() == null || !Hype.enabled(save)) {
            return;
        }
        List<HypeClaim> heard = Hype.heardBy(save, save.getCurrentClub());
        Function<String, String> text = LanguageModLoader::getValue;
        DatabaseLoader db = DatabaseLoader.getInstance();
        Press press = db == null ? Press.none() : db.getPress();
        Function<HypeClaim, String> paper = c -> HypeLines.paperName(press, c);
        for (HypeClaim c : Hype.about(save, man.getId())) {
            if (!heard.contains(c) || !HypeClaim.NEXT.equals(c.getKind()) || c.getComparedLabel() == null) {
                continue;
            }
            infoTable.add(Cards.dim(text.apply("hype_page_label"))).left().top().width(UiTheme.size("col.label"));
            VisTable cell = new VisTable();
            WrapLabel line = new WrapLabel(HypeLines.pageLine(c, text, paper));
            line.setName(LINE);
            cell.add(line).left().growX().row();
            PerceptionStars.Rating rating = Hype.stars(c);
            if (rating.seen()) {
                cell.add(PerceptionCard.verdict(text.apply("hype_size_" + HypeLines.band(rating)), rating, null, false))
                        .left().row();
            }
            infoTable.add(cell).left().growX();
            infoTable.row();
        }
    }
}
