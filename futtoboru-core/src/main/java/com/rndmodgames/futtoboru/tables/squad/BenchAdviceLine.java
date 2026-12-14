package com.rndmodgames.futtoboru.tables.squad;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.era.PostwarRules.SubstituteReason;
import com.rndmodgames.futtoboru.engine.team.Bench;
import com.rndmodgames.futtoboru.engine.team.BenchAdvice;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * GP-04 (FUT-07 card 20): the trainer's bench advice on the match preview: the man he would name and why, in one line,
 * with Take (the man takes the first bench slot) and Ignore (the line goes). Nothing for a bench the rules do not
 * name or that already holds him.
 */
public final class BenchAdviceLine {

    public static final String TABLE_NAME = "bench-advice";
    public static final String TAKE_NAME = "bench-advice-take";
    public static final String IGNORE_NAME = "bench-advice-ignore";

    private BenchAdviceLine() {
    }

    /** @return the advice line, or null when there is nothing to advise */
    public static VisTable of(Club club, TeamSheet sheet, int size, SubstituteReason reason, float wrap,
            Runnable onChange) {
        if (size <= 0 || club == null || sheet == null) {
            return null;
        }
        BenchAdvice.Advice advice = BenchAdvice.advise(sheet, club, reason);
        Player man = advice == null ? null : TeamSheets.squadById(club).get(advice.playerId());
        if (man == null) {
            return null;
        }
        VisTable table = new VisTable(true);
        table.setName(TABLE_NAME);
        VisLabel line = new WrapLabel(text(advice, TeamSheetEditor.name(man)));
        line.setWrap(true);
        line.setColor(UiTheme.color("text.secondary"));
        table.add(line).left().width(wrap).colspan(2).row();
        if (!sheet.getBench().contains(advice.playerId())) {
            VisTextButton take = new VisTextButton(LanguageModLoader.getValue("bench_advice_take"));
            take.setName(TAKE_NAME);
            take.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    Bench.choose(sheet, club, 0, advice.playerId(), size, reason);
                    if (onChange != null) {
                        onChange.run();
                    }
                }
            });
            VisTextButton ignore = new VisTextButton(LanguageModLoader.getValue("bench_advice_ignore"));
            ignore.setName(IGNORE_NAME);
            ignore.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    table.clear();
                }
            });
            table.add(take).left();
            table.add(ignore).left().row();
        }
        return table;
    }

    /** the trainer's sentence for his advice */
    public static String text(BenchAdvice.Advice advice, String name) {
        String line = advice.line() == null ? "" : LanguageModLoader.getValue(switch (advice.line()) {
            case GOAL -> "bench_line_goal";
            case BACK -> "bench_line_back";
            case HALF -> "bench_line_half";
            case FORWARD -> "bench_line_forward";
        });
        String why = LanguageModLoader.format(advice.why().key(), name, line);
        return LanguageModLoader.format("bench_advice_line", name, why);
    }
}
