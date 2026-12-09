package com.rndmodgames.futtoboru.tables.squad;

import java.util.Map;
import com.rndmodgames.futtoboru.ui.WrapLabel;

import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.team.Cohesion;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.UiTooltips;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * TAC-07: the "Understanding" section of a team sheet: how well the eleven in their places know each other, the side
 * and each line in words and stars (D46), then the neighbours who are new to one another. Read from
 * {@link Cohesion#reading}; shows nothing a match uses yet (TAC-08 brings the effect).
 */
public class UnderstandingCard extends VisTable {

    /** at most this many new pairs are named; the rest are counted */
    static final int NAMED_PAIRS = 4;

    public UnderstandingCard(SaveGame game, Club club, TeamSheet sheet) {
        super(true);
        setName("understanding");
        top().left();
        VisLabel heading = new WrapLabel(LanguageModLoader.getValue("cohesion_heading"));
        heading.setColor(UiTheme.color("text.heading"));
        add(UiTooltips.tip(heading, "tip_cohesion_heading")).left().colspan(2);
        row();
        Cohesion.Reading reading = Cohesion.reading(game, club, sheet);
        line(LanguageModLoader.getValue("cohesion_side"), reading.side(), "cohesionSide");
        for (Cohesion.Line l : Cohesion.Line.values()) {
            Double v = reading.lines().get(l);
            if (v != null) {
                line(LanguageModLoader.getValue(l.key()), v, "cohesion" + l.name());
            }
        }
        if (!reading.newPairs().isEmpty()) {
            Map<Long, Player> squad = TeamSheets.squadById(club);
            VisLabel title = new WrapLabel(LanguageModLoader.getValue("cohesion_new_pairs"));
            title.setColor(UiTheme.color("state.warning"));
            add(title).left().colspan(2).padTop(UiTheme.space("xxs"));
            row();
            int shown = 0;
            for (Cohesion.Pair p : reading.newPairs()) {
                if (shown == NAMED_PAIRS) {
                    break;
                }
                VisLabel pair = new WrapLabel(LanguageModLoader.format("cohesion_pair", name(squad, p.a()),
                        name(squad, p.b())));
                pair.setName("cohesionPair" + shown);
                pair.setColor(UiTheme.color("text.muted"));
                pair.setWrap(true); // REV65-12: two long names wrap instead of pinning the screen wider than its pane
                add(pair).left().colspan(2).growX().minWidth(WrapLabel.narrowest());
                row();
                shown++;
            }
            int more = reading.newPairs().size() - shown;
            if (more > 0) {
                VisLabel rest = new WrapLabel(LanguageModLoader.format("cohesion_more_pairs", more));
                rest.setColor(UiTheme.color("text.muted"));
                add(rest).left().colspan(2);
                row();
            }
        }
    }

    private void line(String label, double value, String name) {
        add(WrapLabel.wrapped(label)).left().width(UiTheme.size("col.long")); // POL-23: wraps, not cut
        VisLabel word = new WrapLabel(LanguageModLoader.getValue(Cohesion.word(value).key()));
        word.setName(name);
        VisTable cell = new VisTable();
        cell.add(UiTooltips.tip(word, "tip_cohesion_word")).left().row();
        cell.add(PerceptionCard.stars(Cohesion.stars(value))).left();
        add(cell).left();
        row();
    }

    private static String name(Map<Long, Player> squad, long id) {
        Player p = squad.get(id);
        return p != null ? TeamSheets.nameOf(p) : "-";
    }
}
