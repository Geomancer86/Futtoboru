package com.rndmodgames.futtoboru.tables.recruitment;

import java.util.List;
import com.rndmodgames.futtoboru.ui.WrapLabel;

import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.engine.recruitment.CandidateOpinions;
import com.rndmodgames.futtoboru.tables.recruitment.CandidatesScreenTable.Row;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * QOL-CANDIDATES-HELP: read-only guidance for the Candidates screen. What the screen is, the next step, and the
 * committee's and trainer's pick of the listed men with the trainer's word and stars (D46: the stars are as sure as
 * his own view, {@link PerceptionStars}). It only reads the verdicts the screen already built; it changes nothing.
 */
final class CandidateHelp {

    /** the next step the secretary is on */
    enum Step {
        /** the trainer has seen none of the men */
        NOT_SEEN("candidates_help_none"),
        /** he has seen some, none stands out */
        NO_PICK("candidates_help_nopick"),
        /** a pick stands out and is not yet on the shortlist */
        ADD_PICK("candidates_help_pick"),
        /** the pick is already on the shortlist */
        PICK_LISTED("candidates_help_picklisted");

        final String key;

        Step(String key) {
            this.key = key;
        }
    }

    /** the guidance: the step, our pick (null when none) and the lines to show */
    record Advice(Step step, Row pick, String stepLine, String adviceLine) {
    }

    private CandidateHelp() {
    }

    /** @return the pick of the list: the committee's favoured man, else the best recommended one; null when none */
    static Row pick(List<Row> rows) {
        Row best = null;
        for (Row r : rows) {
            if (r.favoured() && r.v().trainer().seen()) {
                return r;
            }
            if (r.v().recommended() && r.v().trainer().seen()
                    && (best == null || r.v().score() > best.v().score())) {
                best = r;
            }
        }
        return best;
    }

    static Advice advise(List<Row> rows) {
        Row pick = pick(rows);
        boolean anySeen = false;
        for (Row r : rows) {
            anySeen |= r.v().trainer().seen();
        }
        if (pick == null) {
            Step s = anySeen ? Step.NO_PICK : Step.NOT_SEEN;
            return new Advice(s, null, LanguageModLoader.getValue(s.key), "");
        }
        Person who = pick.c().getPlayer().getPerson();
        String name = who.getName() + " " + who.getLastname();
        Step s = pick.entry() != null && pick.entry().isListed() ? Step.PICK_LISTED : Step.ADD_PICK;
        boolean keeper = pick.c().getPlayer().getPosition() == Position.GOALKEEPER;
        String word = CandidateSourcesText.trainerLevel(pick.v().trainer()).toLowerCase(java.util.Locale.ROOT);
        String level = PerceptionStars.withText(word, CandidateSourcesText.levelStars(
                CandidateOpinions.trainerRanges(pick.report()), keeper));
        String advice = LanguageModLoader.format("candidates_advice", name, level)
                + (pick.favoured() ? " " + LanguageModLoader.getValue("opinion_favours") + "." : "");
        return new Advice(s, pick, LanguageModLoader.format(s.key, name), advice);
    }

    /** the help block: what this is, our pick with the trainer's word and stars, and the next step */
    static VisTable panel(List<Row> rows) {
        Advice a = advise(rows);
        VisTable t = new VisTable(true);
        t.add(wrapped(LanguageModLoader.getValue("candidates_help_what"), "text.muted")).left()
                .width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).row();
        if (!a.adviceLine().isEmpty()) {
            t.add(wrapped(a.adviceLine(), "state.positive")).left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).row();
        }
        t.add(wrapped(a.stepLine(), "accent")).left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).row();
        return t;
    }

    /** QOL2-U8: the coach lines only (our pick and the next step), the "what is this" text is behind the "?" */
    static VisTable coach(List<Row> rows) {
        Advice a = advise(rows);
        VisTable t = new VisTable(true);
        if (!a.adviceLine().isEmpty()) {
            t.add(wrapped(a.adviceLine(), "state.positive")).left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).row();
        }
        t.add(wrapped(a.stepLine(), "accent")).left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).row();
        return t;
    }

    private static VisLabel wrapped(String text, String colour) {
        VisLabel l = new WrapLabel(text);
        l.setWrap(true);
        l.setColor(UiTheme.color(colour));
        return l;
    }
}
