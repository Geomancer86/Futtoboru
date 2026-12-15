package com.rndmodgames.futtoboru.tables.tactics;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.Array;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisSelectBox;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.engine.tactics.MeasuredWhy;
import com.rndmodgames.futtoboru.engine.tactics.OffsideTrapNote;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue.Setting;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue.Step;
import com.rndmodgames.futtoboru.engine.tactics.TacticEra;
import com.rndmodgames.futtoboru.engine.tactics.TacticSheetView;
import com.rndmodgames.futtoboru.engine.tactics.TacticWords;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * TAC66-13 (TACTICS_MODERN.md 3): the instruction groups of the modern tactics sheet. Each setting is one drop-down of
 * its steps, with the stars of how much the step changes the game and, under it, a "why" line: what the step does and
 * what it costs (the catalogue's own text). Steps no engine plays yet ({@code needsEngine}) are not listed unless the
 * tactic holds one; a step the laws of the season do not allow is listed as "not yet" and refused with its reason.
 * The old sheet (notched buttons) is {@code TacticSheetScreenTable}'s own and stays as it was.
 */
public class ModernInstructionsPanel extends VisTable {

    /** Actor names for the headless tests. */
    public static final String PICK = "tac-pick-", WHY = "tac-why-", EFFECT = "tac-effect-", TRAP = "tac-trap";

    /** placeholder (D30): the four cuts of the five effect stars, on the step's summed swing in points of one percent */
    public static final double[] EFFECT_CUTS = { 0.5, 1.5, 3, 5 };

    private final TacticCatalogue catalogue;
    private final Tactic tactic;
    private final int season;
    private final String country;
    private final boolean anachronism;
    private final Consumer<Step> onChoose;
    private final Consumer<String> onRefused;
    /** TAC66-13b: when set, the steps each setting lists (a setting not in it is left out); null: the sheet's own list */
    private final java.util.function.Function<Setting, List<Step>> only;

    /** a step in a drop-down */
    private record Item(Step step, String label) {
        @Override
        public String toString() {
            return label;
        }
    }

    /**
     * @param onChoose  called with the step picked (the sheet puts it on its working copy)
     * @param onRefused called with the era's reason when a not-yet step is picked
     */
    public ModernInstructionsPanel(TacticCatalogue catalogue, Tactic tactic, SaveGame save, int season,
            String country, Consumer<Step> onChoose, Consumer<String> onRefused) {
        this(catalogue, tactic, TacticEra.anachronism(save), season, country, null, onChoose, onRefused);
    }

    /**
     * TAC66-13b: the same drop-downs for the half-time panel: {@code only} gives the steps a setting may be ordered
     * (the in-match offer, {@code TacticSteps#offered}), a setting it gives none for is left out.
     */
    public ModernInstructionsPanel(TacticCatalogue catalogue, Tactic tactic, boolean anachronism, int season,
            String country, java.util.function.Function<Setting, List<Step>> only, Consumer<Step> onChoose,
            Consumer<String> onRefused) {
        super(true);
        this.catalogue = catalogue;
        this.tactic = tactic;
        this.season = season;
        this.country = country;
        this.anachronism = anachronism;
        this.only = only;
        this.onChoose = onChoose;
        this.onRefused = onRefused;
        build();
    }

    /** the step's summed swing of attack, defence and variance, in points of one percent (0: the plain game) */
    public static double swing(Step step) {
        if (step.instant() == null) {
            return 0;
        }
        double sum = Math.abs(step.instant().attack() - 1) + Math.abs(step.instant().defence() - 1)
                + Math.abs(step.instant().variance());
        for (TacticCatalogue.Factors f : step.instant().conditions().values()) {
            sum += (Math.abs(f.attack() - 1) + Math.abs(f.defence() - 1)) / 2;
        }
        return sum * 100;
    }

    /** the effect of a step in whole stars (1: it plays the plain game, 5: it changes it a lot) */
    public static PerceptionStars.Rating effect(Step step) {
        return PerceptionStars.whole(PerceptionStars.band(swing(step), EFFECT_CUTS));
    }

    /** the steps of {@code setting} the sheet lists, {@code held} the one the tactic plays: no needsEngine step unless held */
    public static List<Step> listed(Setting setting, Step held, String country, boolean anachronism) {
        List<Step> out = new ArrayList<>();
        for (Step step : setting.steps()) {
            if (step.needsEngine() && step != held) {
                continue; // no engine plays it yet: hidden
            }
            if (!TacticWords.shown(step, true, country, anachronism, step == held)) {
                continue;
            }
            out.add(step);
        }
        return out;
    }

    private void build() {
        top().left();
        float wrap = UiTheme.size("tactics.label.w") + UiTheme.size("col.wide") + 2 * UiTheme.space("xs") + 100;
        for (TacticCatalogue.Group g : catalogue.groups()) {
            VisTable rows = new VisTable(true);
            for (Setting s : catalogue.settings()) {
                if (!s.group().equals(g.id())) {
                    continue;
                }
                String heldId = tactic.getStep(s.id());
                if (only == null
                        && !TacticWords.shown(s, season, anachronism, heldId != null && !heldId.equals(s.defaultId()))) {
                    continue;
                }
                Step current = TacticSheetView.stepOf(tactic, s, catalogue);
                List<Step> steps = only != null ? only.apply(s) : listed(s, current, country, anachronism);
                if (steps.size() < 2) {
                    continue; // nothing to choose
                }
                row(rows, s, steps, current, wrap);
            }
            if (rows.getChildren().size == 0) {
                continue;
            }
            VisLabel head = new WrapLabel(TacticWords.text(g.labelKey(), true));
            head.setColor(UiTheme.color("text.heading"));
            add(head).left().padTop(UiTheme.space("xs")).row();
            add(rows).left().row();
        }
    }

    private void row(VisTable rows, Setting s, List<Step> steps, Step current, float wrap) {
        Array<Item> items = new Array<>();
        Item selected = null;
        for (Step step : steps) {
            TacticEra.Check era = TacticEra.checkStep(s, step.id(), step, season, country, anachronism);
            String label = TacticWords.text(step.labelKey(), true);
            if (era.anachronism()) {
                label = LanguageModLoader.format("tac_sheet_anachronism_step", label,
                        LanguageModLoader.getValue("tac_anachronism_tag"));
            } else if (!era.allowed() && step != current) {
                label = LanguageModLoader.format("tac_m_not_yet", label);
            }
            Item item = new Item(step, label);
            items.add(item);
            if (step == current) {
                selected = item;
            }
        }
        VisLabel label = WrapLabel.wrapped(TacticWords.text(s.labelKey(), true)); // REV65-01b: wraps, never cut
        rows.add(label).left().top().width(UiTheme.size("tactics.label.w"));
        VisSelectBox<Item> box = new VisSelectBox<>();
        box.setName(PICK + s.id());
        box.setItems(items);
        if (selected != null) {
            box.setSelected(selected);
        }
        box.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                Step picked = box.getSelected().step();
                TacticEra.Check era = TacticEra.checkStep(s, picked.id(), picked, season, country, anachronism);
                if (!era.allowed()) {
                    onRefused.accept(era.reasonText(true)); // TB-06 (D31): the modern sheet names steps in 1965 words
                } else {
                    onChoose.accept(picked);
                }
            }
        });
        rows.add(box).left().top().width(UiTheme.size("col.wide"));
        VisTable stars = new VisTable(true);
        stars.setName(EFFECT + s.id());
        stars.add(PerceptionCard.stars(effect(current))).left();
        rows.add(stars).left().top().row();
        VisLabel why = new WrapLabel(LanguageModLoader.format("tac_m_does_cost", TacticWords.text(current.doesKey(),
                true), TacticWords.text(current.counterKey(), true)) + "\n" // TAC-WHY: the measured line, or "not yet measured"
                + MeasuredWhy.loadDefault().line(s.id(), current.id()));
        why.setName(WHY + s.id());
        why.setWrap(true);
        why.setColor(UiTheme.color("text.secondary"));
        rows.add(why).left().colspan(3).width(wrap).minWidth(WrapLabel.narrowest()).row();
        OffsideTrapNote.Note trap = OffsideTrapNote.of(s, tactic.getShape(), season, country, anachronism);
        if (trap != null) { // TACUI-TRAP: the trap named, with what it wins and risks, or why it is not offered
            VisLabel line = new WrapLabel(OffsideTrapNote.line(trap));
            line.setName(TRAP);
            line.setWrap(true);
            line.setColor(UiTheme.color(trap.offered() ? "text.secondary" : "text.muted"));
            rows.add(line).left().colspan(3).width(wrap).minWidth(WrapLabel.narrowest()).row();
        }
    }
}
