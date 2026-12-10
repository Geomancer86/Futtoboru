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
import com.rndmodgames.futtoboru.engine.team.Familiarity;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.competitions.CompetitionUi;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.futtoboru.tables.squad.FamiliarityLine;
import com.rndmodgames.futtoboru.ui.BoardStyle;
import com.rndmodgames.futtoboru.ui.SlimGauge;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.UiTooltips;
import com.rndmodgames.futtoboru.ui.WrapRow;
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
        setBackground(BoardStyle.card());
        pad(UiTheme.space("g2"));

        float gap = UiTheme.space("g3"); // the gauges wrap onto a second line in a narrow window
        WrapRow gauges = new WrapRow(gap, UiTheme.space("g2"));
        if (save != null) {
            Familiarity.Reading reading = Familiarity.reading(save, club, tactic);
            SlimGauge fam = gauge("familiarity_heading", "tip_familiarity_heading",
                    LanguageModLoader.getValue(Familiarity.word(reading.overall()).key()),
                    Familiarity.stars(reading.overall()), TacticSheetScreenTable.FAMILIARITY);
            fam.setName(TacticSheetScreenTable.FAMILIARITY);
            fam.wordLabel().setName(FamiliarityLine.WORD_NAME);
            UiTooltips.tipText(fam.wordLabel(), FamiliarityLine.layersText(reading));
            gauges.addActor(fam);
        } else {
            gauges.addActor(gauge("tac_sheet_familiarity", "tip_tac_sheet_familiarity",
                    LanguageModLoader.getValue("tac_sheet_no_value"), null, TacticSheetScreenTable.FAMILIARITY));
        }
        TacticSheetView.Rated fit = TacticSheetView.fit(club, sheet, tactic, catalogue);
        gauges.addActor(gauge("tac_sheet_fit", "tip_tac_sheet_fit", LanguageModLoader.getValue(fit.wordKey()),
                fit.stars(), TacticSheetScreenTable.FIT));
        TacticSheetView.Rated cx = TacticSheetView.complexityRating(tactic, catalogue);
        gauges.addActor(gauge("tac_sheet_complexity", "tip_tac_sheet_complexity",
                LanguageModLoader.format(cx.wordKey(), (int) cx.value()), cx.stars(), TacticSheetScreenTable.COMPLEXITY));
        if (save != null && sheet != null) {
            double side = Cohesion.reading(save, club, sheet).side();
            gauges.addActor(gauge("cohesion_heading", "tip_cohesion_heading",
                    LanguageModLoader.getValue(Cohesion.word(side).key()), Cohesion.stars(side), UNDERSTANDING));
        }
        add(gauges).left().growX().row();

        StringBuilder says = new StringBuilder();
        List<TacticSheetView.Line> lines = TacticSheetView.captainSays(save, club, sheet, tactic, catalogue);
        for (TacticSheetView.Line l : lines) {
            if (says.length() > 0) {
                says.append(' ');
            }
            says.append(LanguageModLoader.format(l.key(), l.args().toArray()));
        }
        VisTable captain = new VisTable(true);
        captain.add(BoardStyle.label(LanguageModLoader.getValue("tac_sheet_captain_says"), "board.small", "board.ink.3"))
                .left().top();
        VisLabel words = new WrapLabel(says.toString());
        words.setName(TacticSheetScreenTable.CAPTAIN);
        words.setWrap(true);
        words.setFontScale(UiTheme.fontScale("board.small"));
        words.setColor(UiTheme.color("board.ink.2"));
        captain.add(words).left().growX().minWidth(WrapLabel.narrowest());
        add(captain).left().growX().padTop(UiTheme.space("g1")).row();
    }

    /** one gauge: its name (with the hover help), its word and stars, and a slim bar under them */
    private static SlimGauge gauge(String labelKey, String tipKey, String word, PerceptionStars.Rating stars,
            String name) {
        SlimGauge g = new SlimGauge(LanguageModLoader.getValue(labelKey), word, stars);
        UiTooltips.tip(g.labelLabel(), tipKey);
        g.wordLabel().setName(name);
        return g;
    }
}
