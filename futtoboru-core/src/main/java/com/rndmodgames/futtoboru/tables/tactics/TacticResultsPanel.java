package com.rndmodgames.futtoboru.tables.tactics;

import java.util.List;

import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.report.ShapeRecords;
import com.rndmodgames.futtoboru.engine.report.StepRecords;
import com.rndmodgames.futtoboru.engine.report.TacticLedger;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * TB-12 (D90): "How it has gone", read-only, under the board: the club's record with the shape in force (GP-05a,
 * {@link ShapeRecords}) and with the passing game the tactic uses this season (TAC-10, {@link TacticLedger}), as
 * played, won, drawn, lost and goals, a word and 1-5 stars (D46), and a why line when the sample is small. The ledger
 * keeps no per-instruction record beyond the passing game, so the other steps are not shown and a line says so.
 */
public class TacticResultsPanel extends VisTable {

    public static final String NAME = "tac-results";
    public static final String SHAPE = "tac-results-shape";
    public static final String PASSING = "tac-results-passing";
    /** TAC66-18: a step's line is named this plus its setting id */
    public static final String STEP_PREFIX = "tac-results-step-";

    private static final String[] WORD_KEYS = { "ledger_word_1", "ledger_word_2", "ledger_word_3", "ledger_word_4",
            "ledger_word_5" };

    public TacticResultsPanel(SaveGame save, Club club, TeamSheet sheet, Tactic tactic, int season) {
        super(true);
        setName(NAME);
        top().left();
        VisLabel title = new WrapLabel(LanguageModLoader.getValue("tacres_title"));
        title.setColor(UiTheme.color("text.heading"));
        add(title).left().growX().row();
        if (club == null || sheet == null || sheet.getShape() == null) {
            return;
        }
        String shape = sheet.getShape().label();
        long[] sr = ShapeRecords.of(save, club).shapes.get(shape);
        line(SHAPE, LanguageModLoader.format("tacres_shape", shape), sr == null ? new long[5] : sr);

        List<TacticLedger.Row> rows = TacticLedger.grouped(TacticLedger.rows(save, club), season);
        String passing = null;
        String hash = tactic == null ? null : TacticLedger.hash(tactic);
        for (TacticLedger.Row r : rows) {
            if (r.hash().equals(hash)) {
                passing = r.passing();
                break;
            }
        }
        if (passing != null) {
            long[] sum = new long[5];
            for (TacticLedger.Row r : rows) {
                if (passing.equals(r.passing())) {
                    long[] t = r.bucket("t");
                    sum[0] += t[TacticLedger.W];
                    sum[1] += t[TacticLedger.D];
                    sum[2] += t[TacticLedger.L];
                    sum[3] += t[TacticLedger.GF];
                    sum[4] += t[TacticLedger.GA];
                }
            }
            String key = TacticLedger.passingLabelKey(passing);
            line(PASSING, LanguageModLoader.format("tacres_passing",
                    key == null ? passing : LanguageModLoader.getValue(key)), sum);
        }
        if (tactic != null) { // TAC66-18: one line per instruction step set
            StepRecords.recordedSteps(tactic).forEach((setting, step) -> {
                String key = StepRecords.labelKey(setting, step);
                String what = LanguageModLoader.format("tacres_step",
                        key == null ? step : LanguageModLoader.getValue(key));
                line(STEP_PREFIX + setting, what, StepRecords.of(save, club, season, setting, step));
            });
        }
        VisLabel note = new WrapLabel(LanguageModLoader.getValue("tacres_note_steps"));
        note.setColor(UiTheme.color("text.muted"));
        add(note).left().growX().row();
    }

    /** one line: what, played-won-drawn-lost and goals, then the word and stars (or why there are none yet) */
    private void line(String name, String what, long[] v) {
        int n = (int) (v[0] + v[1] + v[2]);
        VisLabel head = new WrapLabel(n == 0 ? what + " " + LanguageModLoader.getValue("tacres_none_yet")
                : LanguageModLoader.format("tacres_row", what, n, v[0], v[1], v[2], v[3], v[4]));
        head.setName(name);
        head.setColor(UiTheme.color("text.primary"));
        add(head).left().growX().row();
        if (n == 0) {
            return;
        }
        if (n < TacticLedger.MIN_JUDGED) {
            VisLabel few = new WrapLabel(LanguageModLoader.format("tacres_few", n, TacticLedger.MIN_JUDGED));
            few.setColor(UiTheme.color("text.muted"));
            add(few).left().growX().row();
            return;
        }
        double share = 100.0 * (v[0] + v[1] / 2.0) / n;
        PerceptionStars.Rating rating = PerceptionStars.onScale(share, TacticLedger.STAR_CUTS);
        VisTable verdict = new VisTable();
        verdict.add(new WrapLabel(
                LanguageModLoader.getValue(WORD_KEYS[PerceptionStars.band(share, TacticLedger.STAR_CUTS) - 1])))
                .left().padRight(UiTheme.space("xs"));
        verdict.add(PerceptionCard.stars(rating)).left();
        add(verdict).left().row();
    }
}
