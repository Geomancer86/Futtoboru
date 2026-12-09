package com.rndmodgames.futtoboru.tables.tactics;

import java.util.function.Consumer;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue.Setting;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue.Step;
import com.rndmodgames.futtoboru.engine.tactics.TacticEra;
import com.rndmodgames.futtoboru.engine.tactics.TacticSheetView;
import com.rndmodgames.futtoboru.engine.tactics.TacticWords;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.competitions.CompetitionUi;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.UiTooltips;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * TB-06 (D90): the instructions strip under the tactics board. The steps of the tactic's dated catalogue as toggle chips,
 * one row per setting under its group; the step played is checked. A step the laws of the season (or the country) do not
 * allow is greyed and a muted line under its row says when it arrives or why not. A click goes to {@code onChoose}, the
 * same path the settings column uses (the screen's working copy, its dirty flag, the gauges), so the strip holds no rule.
 */
public class TacticInstructionsStrip extends VisTable {

    /** Actor names for the headless tests. */
    public static final String NAME = "tactic-strip", CHIP = "tactic-chip-", WHY = "tactic-why-";

    public TacticInstructionsStrip(TacticCatalogue catalogue, Tactic tactic, SaveGame save, int season, String country,
            boolean modern, float maxRow, Consumer<Step> onChoose) {
        setName(NAME);
        top().left();
        boolean anachronism = TacticEra.anachronism(save);
        float gap = UiTheme.space("xs");
        add(CompetitionUi.dim(LanguageModLoader.getValue("tb_strip_title"))).left().row();
        for (TacticCatalogue.Group g : catalogue.groups()) {
            VisTable group = new VisTable();
            boolean any = false;
            for (Setting s : catalogue.settings()) {
                if (!s.group().equals(g.id())) {
                    continue;
                }
                String held = tactic.getStep(s.id());
                if (!TacticWords.shown(s, season, anachronism, held != null && !held.equals(s.defaultId()))) {
                    continue;
                }
                Step current = TacticSheetView.stepOf(tactic, s, catalogue);
                VisLabel label = new WrapLabel(TacticWords.text(s.labelKey(), modern));
                label.setWrap(false);
                label.setColor(UiTheme.color("text.secondary"));
                VisTable row = new VisTable(true);
                row.add(label).left().padRight(gap);
                StringBuilder why = new StringBuilder();
                float width = 0;
                for (Step step : s.steps()) {
                    if (!TacticWords.shown(step, modern, country, anachronism, step == current)) {
                        continue;
                    }
                    TacticEra.Check era = TacticEra.checkStep(s, step.id(), step, season, country, anachronism);
                    String text = TacticWords.text(step.labelKey(), modern);
                    if (era.anachronism()) {
                        text = LanguageModLoader.format("tac_sheet_anachronism_step", text,
                                LanguageModLoader.getValue("tac_anachronism_tag"));
                    }
                    VisTextButton b = new VisTextButton(text, UiTheme.style("button.toggle"));
                    b.setName(CHIP + s.id() + "-" + step.id());
                    b.setChecked(step == current);
                    if (!era.allowed()) {
                        b.setDisabled(true);
                        UiTooltips.tipText(b, era.reasonText(modern));
                        if (why.length() > 0) {
                            why.append(' ');
                        }
                        why.append(TacticWords.text(step.labelKey(), modern)).append(": ").append(era.reasonText(modern));
                    } else {
                        UiTooltips.tipText(b, LanguageModLoader.format("tip_tac_step",
                                TacticWords.text(step.doesKey(), modern), TacticWords.text(step.counterKey(), modern)));
                    }
                    b.addListener(new ChangeListener() {
                        @Override
                        public void changed(ChangeEvent event, Actor actor) {
                            if (!b.isDisabled()) {
                                onChoose.accept(step);
                            }
                        }
                    });
                    float w = b.getPrefWidth();
                    if (width > 0 && width + gap + w > maxRow) {
                        group.add(row).left().row();
                        row = new VisTable(true);
                        width = 0;
                    }
                    row.add(b).left();
                    width += (width > 0 ? gap : 0) + w;
                }
                group.add(row).left().row();
                if (why.length() > 0) {
                    VisLabel line = new WrapLabel(why.toString());
                    line.setName(WHY + s.id());
                    line.setWrap(true);
                    line.setColor(UiTheme.color("text.muted"));
                    group.add(line).left().growX().minWidth(WrapLabel.narrowest()).row();
                }
                any = true;
            }
            if (!any) {
                continue;
            }
            VisLabel head = new WrapLabel(TacticWords.text(g.labelKey(), modern));
            head.setColor(UiTheme.color("text.heading"));
            add(head).left().padTop(UiTheme.space("xxs")).row();
            add(group).left().growX().row();
        }
    }
}
