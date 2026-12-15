package com.rndmodgames.futtoboru.engine.tactics;

import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue.Setting;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue.Step;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * TACUI-TRAP: the offside trap named where the backs' step is chosen. For a flat back four the line is the trap's label
 * and a why line (what it wins, what it risks, the era's law); for another shape it is the reason the four-man step-up
 * is not offered, never a silent hide. Reads the catalogue's own gates (the step's {@code backFour} form), no rule here.
 */
public final class OffsideTrapNote {

    /** the setting and the step the note belongs to */
    public static final String SETTING = "backs", STEP = "offsideTrap";

    /** @param offered the shape is a flat back four under the law in force; @param text the line to show */
    public record Note(boolean offered, String label, String text) {
    }

    private OffsideTrapNote() {
    }

    /**
     * @return the note for {@code shape} in {@code season}, or null when the setting is not the backs', the catalogue
     *         has no such step, or the step itself is not open (the step's own era line says why then)
     */
    public static Note of(Setting setting, TeamShape shape, int season, String country, boolean anachronism) {
        if (setting == null || !SETTING.equals(setting.id()) || shape == null) {
            return null;
        }
        Step trap = setting.step(STEP);
        if (trap == null || trap.backFour() == null || !TacticEra.checkStep(setting, STEP, trap, season, country,
                anachronism).allowed()) {
            return null;
        }
        Step four = trap.backFour();
        String label = LanguageModLoader.getValue("tac_trap_label");
        String law = four.fromSeason() != null ? Season.shown(four.fromSeason()) : "";
        if (!TacticEra.checkStep(setting, STEP, four, season, country, anachronism).allowed()) {
            return new Note(false, label, LanguageModLoader.format("tac_trap_no_era", law));
        }
        if (shape.backFour()) {
            return new Note(true, label, LanguageModLoader.format("tac_trap_why_four", law));
        }
        boolean sweeper = shape.slots().contains(Position.SWEEPER);
        String extra = sweeper ? LanguageModLoader.getValue("tac_trap_no_four_sweeper") : ""; // an empty value reads as a missing key
        return new Note(false, label, LanguageModLoader.format("tac_trap_no_four", shape.label(),
                String.valueOf(shape.count(Position.Line.BACK)), extra));
    }

    /** the one line a panel shows: the label then the why, or the reason */
    public static String line(Note n) {
        return n == null ? null : n.offered() ? n.label() + ". " + n.text() : n.text();
    }
}
