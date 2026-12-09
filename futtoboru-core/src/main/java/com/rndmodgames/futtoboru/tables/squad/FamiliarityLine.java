package com.rndmodgames.futtoboru.tables.squad;

import com.kotcrab.vis.ui.widget.VisLabel;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.engine.team.Familiarity;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.UiTooltips;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * TAC-06: one line, "Familiarity: knows it well" and four stars, how well the club knows a tactic (words and stars, D46), each
 * layer (shape, passing game, defensive system, detail) on hover. Read from {@link Familiarity#reading}; shows nothing
 * a match uses yet (TAC-08 brings the effect). A small reusable widget: the team sheet's tactics card shows it, and
 * the tactic sheet (TAC-04) can put one in its Familiarity slot.
 */
public class FamiliarityLine extends VisTable {

    /** the actor names a test finds: the line and its word */
    public static final String NAME = "familiarity", WORD_NAME = "familiarityWord";

    public FamiliarityLine(SaveGame game, Club club, Tactic tactic) {
        super(true);
        setName(NAME);
        left();
        Familiarity.Reading reading = Familiarity.reading(game, club, tactic);
        VisLabel heading = new WrapLabel(LanguageModLoader.getValue("familiarity_heading"));
        add(UiTooltips.tip(heading, "tip_familiarity_heading")).left().width(UiTheme.size("col.number"));
        VisLabel word = new WrapLabel(LanguageModLoader.getValue(Familiarity.word(reading.overall()).key()));
        word.setName(WORD_NAME);
        VisTable cell = new VisTable();
        cell.add(UiTooltips.tipText(word, layersText(reading))).left().row();
        cell.add(PerceptionCard.stars(Familiarity.stars(reading.overall()))).left();
        add(cell).left();
    }

    /** @return the hover text: each layer's word, one per line, then how it grows */
    public static String layersText(Familiarity.Reading reading) {
        StringBuilder sb = new StringBuilder();
        for (Familiarity.Layer l : Familiarity.Layer.values()) {
            sb.append(LanguageModLoader.format("familiarity_layer_line", LanguageModLoader.getValue(l.key()),
                    LanguageModLoader.getValue(Familiarity.word(reading.of(l)).key()))).append('\n');
        }
        sb.append(LanguageModLoader.getValue("tip_familiarity_word"));
        return sb.toString();
    }
}
