package com.rndmodgames.futtoboru.tables.tactics;

import java.util.List;

import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue;
import com.rndmodgames.futtoboru.engine.tactics.TacticSheetView;
import com.rndmodgames.futtoboru.engine.team.Cohesion;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.competitions.CompetitionUi;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.futtoboru.tables.squad.FamiliarityLine;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.UiTooltips;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * TB-05 (D90): the tactics board's gauges, in one bar right above the pitch so they change under the player's eyes as
 * men are dragged: familiarity (TAC-06), Fit and Complexity (TAC-04), the eleven's understanding (TAC-07, the side's
 * {@link Cohesion#reading}), each a word and 1-5 stars (D46), then the captain's comment (TAC-04's plain rules). The
 * screen rebuilds the bar after every board move, so it holds no state and no rule: every number is read from the
 * models above. It keeps the actor names the tactic sheet's side column had, so the sheet's tests still find them.
 */
public class TacticGaugesBar extends VisTable {

    /** Actor names for the headless tests (the first four are the tactic sheet's names). */
    public static final String NAME = "tac-gauges", UNDERSTANDING = "tac-understanding";

    public TacticGaugesBar(SaveGame save, Club club, TeamSheet sheet, Tactic tactic, TacticCatalogue catalogue) {
        super(true);
        setName(NAME);
        top().left();
        setBackground(CompetitionUi.card());
        pad(UiTheme.space("xs"));

        VisTable gauges = new VisTable(true);
        if (save != null) {
            FamiliarityLine fam = new FamiliarityLine(save, club, tactic);
            fam.setName(TacticSheetScreenTable.FAMILIARITY);
            gauges.add(fam).left().top().padRight(UiTheme.space("sm"));
        } else {
            gauges.add(gauge("tac_sheet_familiarity", "tip_tac_sheet_familiarity",
                    LanguageModLoader.getValue("tac_sheet_no_value"), null, TacticSheetScreenTable.FAMILIARITY)).left()
                    .top().padRight(UiTheme.space("sm"));
        }
        TacticSheetView.Rated fit = TacticSheetView.fit(club, sheet, tactic, catalogue);
        gauges.add(gauge("tac_sheet_fit", "tip_tac_sheet_fit", LanguageModLoader.getValue(fit.wordKey()), fit.stars(),
                TacticSheetScreenTable.FIT)).left().top().padRight(UiTheme.space("sm"));
        TacticSheetView.Rated cx = TacticSheetView.complexityRating(tactic, catalogue);
        gauges.add(gauge("tac_sheet_complexity", "tip_tac_sheet_complexity",
                LanguageModLoader.format(cx.wordKey(), (int) cx.value()), cx.stars(), TacticSheetScreenTable.COMPLEXITY))
                .left().top().padRight(UiTheme.space("sm"));
        if (save != null && sheet != null) {
            double side = Cohesion.reading(save, club, sheet).side();
            gauges.add(gauge("cohesion_heading", "tip_cohesion_heading",
                    LanguageModLoader.getValue(Cohesion.word(side).key()), Cohesion.stars(side), UNDERSTANDING)).left()
                    .top();
        }
        add(gauges).left().row();

        StringBuilder says = new StringBuilder();
        List<TacticSheetView.Line> lines = TacticSheetView.captainSays(save, club, sheet, tactic, catalogue);
        for (TacticSheetView.Line l : lines) {
            if (says.length() > 0) {
                says.append(' ');
            }
            says.append(LanguageModLoader.format(l.key(), l.args().toArray()));
        }
        VisTable captain = new VisTable(true);
        captain.add(CompetitionUi.dim(LanguageModLoader.getValue("tac_sheet_captain_says"))).left().top();
        VisLabel words = new WrapLabel(says.toString());
        words.setName(TacticSheetScreenTable.CAPTAIN);
        words.setWrap(true);
        words.setColor(UiTheme.color("text.secondary"));
        captain.add(words).left().growX().minWidth(WrapLabel.narrowest());
        add(captain).left().growX().padTop(UiTheme.space("xxs")).row();
    }

    /** one gauge: its name (with the hover help) over the word and the stars */
    private static VisTable gauge(String labelKey, String tipKey, String word, PerceptionStars.Rating stars,
            String name) {
        VisTable g = new VisTable();
        g.add(UiTooltips.tip(CompetitionUi.dim(LanguageModLoader.getValue(labelKey)), tipKey)).left().row();
        VisLabel value = new WrapLabel(word);
        value.setName(name);
        g.add(value).left().row();
        if (stars != null && stars.seen()) {
            g.add(PerceptionCard.stars(stars)).left().row();
        }
        return g;
    }
}
