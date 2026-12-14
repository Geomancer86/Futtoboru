package com.rndmodgames.futtoboru.tables.match.result;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue.Setting;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue.Step;
import com.rndmodgames.futtoboru.engine.tactics.TacticSheetView;
import com.rndmodgames.futtoboru.engine.tactics.TacticSteps;
import com.rndmodgames.futtoboru.tables.tactics.ModernInstructionsPanel;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * TAC66-13b (TACTICS_MODERN.md 6): the step section of the half-time panel of the instant result. The secretary
 * changes modern instruction steps (tempo, transition, closing, backs, lead play...) for the second half with the
 * sheet's drop-downs, their stars and "why" lines ({@link ModernInstructionsPanel}), kept to the steps the era
 * offers in play ({@link TacticSteps#offered}: no step an engine does not play yet). The orders are step codes
 * ({@link #codes}) that reach the engine as {@code giveIntervalOrders}'s steps, the same as the watched match's STEP
 * command. Picking the step the tactic already holds is no order.
 */
public class IntervalStepsPanel extends VisTable {

    /** Name of the section, for the tests. */
    public static final String NAME = "interval-steps";

    private final Map<String, Step> picked = new LinkedHashMap<>();
    private final TacticCatalogue catalogue;
    private final Tactic tactic;

    /** @return null when the era offers no step to order (nothing to show) */
    public static IntervalStepsPanel of(Tactic tactic, int season, String country, boolean anachronism, float wrap) {
        if (tactic == null) {
            return null;
        }
        TacticCatalogue catalogue = TacticCatalogue.loadDefault();
        if (!TacticSteps.modernOrders(season, country)
                || TacticSteps.offeredAtInterval(catalogue, season, country, anachronism).isEmpty()) {
            return null;
        }
        return new IntervalStepsPanel(catalogue, tactic, season, country, anachronism, wrap);
    }

    private IntervalStepsPanel(TacticCatalogue catalogue, Tactic tactic, int season, String country,
            boolean anachronism, float wrap) {
        super(true);
        setName(NAME);
        this.catalogue = catalogue;
        this.tactic = tactic;
        Map<String, List<Step>> offer = new LinkedHashMap<>();
        for (TacticSteps.Offer o : TacticSteps.offeredAtInterval(catalogue, season, country, anachronism)) {
            offer.put(o.setting().id(), o.steps());
        }
        VisLabel head = new WrapLabel(LanguageModLoader.getValue("interval_steps_title"));
        head.setColor(UiTheme.color("text.heading"));
        add(head).left().row();
        VisLabel note = new WrapLabel(LanguageModLoader.getValue("interval_steps_note"));
        note.setColor(UiTheme.color("text.secondary"));
        add(note).left().width(wrap).row();
        add(new ModernInstructionsPanel(catalogue, tactic, anachronism, season, country,
                s -> offer.getOrDefault(s.id(), List.of()), this::choose, reason -> { })).left().row();
    }

    private void choose(Step step) {
        Setting s = catalogue.setting(step.setting());
        Step held = s == null ? null : TacticSheetView.stepOf(tactic, s, catalogue);
        if (held == step) {
            picked.remove(step.setting());
        } else {
            picked.put(step.setting(), step);
        }
    }

    /** The step codes ordered for the second half, in the order they were given (empty: none). */
    public List<Integer> codes() {
        List<Integer> out = new ArrayList<>();
        for (Step st : picked.values()) {
            out.add(TacticSteps.code(st));
        }
        return out;
    }
}
