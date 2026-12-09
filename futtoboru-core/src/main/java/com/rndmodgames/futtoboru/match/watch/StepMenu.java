package com.rndmodgames.futtoboru.match.watch;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue;
import com.rndmodgames.futtoboru.engine.tactics.TacticSteps;
import com.rndmodgames.futtoboru.engine.tactics.TacticWords;
import com.rndmodgames.futtoboru.match.ecs.ai.StepOrders;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * TAC66-14: the modern book's in-match orders on the watch dock, one row per team instruction setting with the steps
 * the era offers ({@link TacticSteps#offered}), kept to those the engine was given for the side ({@link StepOrders}),
 * so the dock never offers a step the match cannot play. In the modern words. Pure.
 */
final class StepMenu {

    /** One step on a row: its stable code, its words and what it does. */
    record Choice(int code, String label, String does) {
    }

    /** One setting: its id, its words, its default step's code and its steps in catalogue order. */
    record Row(String setting, String label, int defaultCode, List<Choice> choices) {
        Row {
            choices = List.copyOf(choices);
        }

        /** The place of {@code code} on the row, -1 when it is not there. */
        int indexOf(int code) {
            for (int i = 0; i < choices.size(); i++) {
                if (choices.get(i).code() == code) {
                    return i;
                }
            }
            return -1;
        }
    }

    private StepMenu() {
    }

    /** The rows of a match of {@code season} in {@code country}, kept to the steps of {@code table}. */
    static List<Row> rows(int season, String country, boolean anachronism, StepOrders table) {
        TacticCatalogue catalogue = TacticCatalogue.loadDefault();
        List<Row> out = new ArrayList<>();
        if (table == null || table.isEmpty()) {
            return out;
        }
        for (TacticSteps.Offer o : TacticSteps.offered(catalogue, season, country, anachronism)) {
            List<Choice> choices = new ArrayList<>();
            for (TacticCatalogue.Step st : o.steps()) {
                int code = TacticSteps.code(st);
                if (table.get(code) != null) {
                    choices.add(new Choice(code, words(st.labelKey()), words(st.doesKey())));
                }
            }
            if (choices.size() >= 2) {
                TacticCatalogue.Step def = o.setting().defaultStep();
                out.add(new Row(o.setting().id(), words(o.setting().labelKey()),
                        def != null ? TacticSteps.code(def) : -1, choices));
            }
        }
        return out;
    }

    /**
     * The step in force on {@code row}: the one ordered in play ({@code ordered}, by setting id), else the one the
     * sheet's tactic holds, else the setting's default.
     */
    static int inForce(Row row, Map<String, Integer> ordered, Tactic sheetTactic) {
        Integer o = ordered == null ? null : ordered.get(row.setting());
        if (o != null && row.indexOf(o) >= 0) {
            return o;
        }
        String held = sheetTactic == null ? null : sheetTactic.getStep(row.setting());
        if (held != null) {
            int code = TacticSteps.code(row.setting() + ":" + held);
            if (row.indexOf(code) >= 0) {
                return code;
            }
        }
        return row.defaultCode();
    }

    /** "Tempo: Quick", the words of a STEP order in the feed; null for a code no catalogue step has. */
    static String orderLabel(int code) {
        TacticCatalogue catalogue = TacticCatalogue.loadDefault();
        TacticCatalogue.Step st = TacticSteps.stepOf(catalogue, code);
        if (st == null) {
            return null;
        }
        TacticCatalogue.Setting s = catalogue.setting(st.setting());
        return LanguageModLoader.format("watch_order_step", s != null ? words(s.labelKey()) : st.setting(),
                words(st.labelKey()));
    }

    private static String words(String key) {
        return key == null ? "" : TacticWords.text(key, true);
    }
}
