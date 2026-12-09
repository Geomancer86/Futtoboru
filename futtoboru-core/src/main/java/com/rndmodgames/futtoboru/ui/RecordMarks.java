package com.rndmodgames.futtoboru.ui;

import java.util.Collection;
import java.util.function.Predicate;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Stadium;
import com.rndmodgames.futtoboru.engine.grounds.GroundEstimates;
import com.rndmodgames.futtoboru.system.GameOptions;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.data.Provenance;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * QM-01 (D82 Q-7): the quiet record marks. One switch ("Show record marks", on by default) shows or hides all of them:
 * "estimated" beside a figure that rests on a placeholder, "N of M men from the record" on a club's page, "generated
 * (not from the record)" on a made-up man's page, "not confirmed" on a rule the data does not confirm. Every decision
 * is a plain method here; the screens only place the label.
 */
public final class RecordMarks {

    /** names of the mark actors (for the headless tests) */
    public static final String ESTIMATED_NAME = "record-mark-estimated";
    public static final String GENERATED_NAME = "record-mark-generated";
    public static final String NOT_CONFIRMED_NAME = "record-mark-not-confirmed";
    public static final String MEN_NAME = "record-mark-men";

    /** the data's confidence grades that are not a confirmed fact (D30) */
    private static final String UNVERIFIED = "unverified";

    private RecordMarks() {
    }

    /** how many of a club's men have a record of their own: {@code fromRecord} of {@code total} */
    public record Men(int fromRecord, int total) {
    }

    /** @return true when the marks show (the "Show record marks" switch) */
    public static boolean enabled() {
        return GameOptions.recordMarks();
    }

    /** @return the count over {@code persons}: a man is from the record when he has a data id and is not made up */
    public static Men men(Collection<Person> persons, Predicate<Person> madeUp) {
        int from = 0;
        int total = 0;
        for (Person p : persons) {
            if (p == null) {
                continue;
            }
            total++;
            if (p.getDataId() != null && !madeUp.test(p)) {
                from++;
            }
        }
        return new Men(from, total);
    }

    /** @return the count over a club's squad against the game data */
    public static Men men(GameData data, Collection<com.rndmodgames.futtoboru.data.Player> players) {
        java.util.List<Person> persons = new java.util.ArrayList<>();
        for (com.rndmodgames.futtoboru.data.Player p : players) {
            if (p != null && p.getPerson() != null) {
                persons.add(p.getPerson());
            }
        }
        return men(persons, p -> Provenance.madeUp(data, p.getDataId()));
    }

    /** @return "15 of 20 men from the record", or null with the switch off or no men */
    public static String menLine(Men men, boolean enabled) {
        if (!enabled || men == null || men.total() <= 0) {
            return null;
        }
        return LanguageModLoader.format("record_men_line", men.fromRecord(), men.total());
    }

    /** @return true when a mark "generated" shows on this man's page: he is not from the record */
    public static boolean generatedMan(Person person, Predicate<Person> madeUp, boolean enabled) {
        return enabled && person != null && (person.getDataId() == null || madeUp.test(person));
    }

    /** @return true when a rule of this confidence reads "not confirmed" (placeholder or unverified) */
    public static boolean notConfirmed(String confidence, boolean enabled) {
        return enabled && (Provenance.GUESS.equals(confidence) || UNVERIFIED.equals(confidence));
    }

    /** @return true when the ground's capacity rests on a placeholder or estimate (or on no record at all) */
    public static boolean capacityEstimated(GameData data, Stadium ground, boolean enabled) {
        return groundEstimated(data, ground, GroundEstimates.CAPACITY, enabled);
    }

    /** HON-a: @return true when the ground's {@code field} (capacity, value, landValue, annualRent) is a game estimate */
    public static boolean groundEstimated(GameData data, Stadium ground, String field, boolean enabled) {
        if (!enabled || data == null || ground == null || ground.getDataId() == null) {
            return false;
        }
        return GroundEstimates.estimated(data.get(GameData.GROUND, ground.getDataId()), field,
                GroundEstimates.startYear(data));
    }

    /** HON-a: @return true when the ground's record gate in the data is an estimate */
    public static boolean recordGateEstimated(GameData data, Stadium ground, boolean enabled) {
        return enabled && data != null && ground != null && ground.getDataId() != null
                && GroundEstimates.recordGateEstimated(data.get(GameData.GROUND, ground.getDataId()));
    }

    /** HON-a: @return the muted "estimated" label with the reason {@code whyKey} on hover */
    public static VisLabel estimated(String whyKey) {
        return muted("record_estimated", ESTIMATED_NAME, whyKey);
    }

    /** HON-a: @return {@code value} with the {@code mark} beside it (just {@code value} when the mark is null) */
    public static Actor beside(Actor value, VisLabel mark) {
        if (mark == null) {
            return value;
        }
        VisTable row = new VisTable();
        row.add(value).left();
        row.add(mark).padLeft(UiTheme.space("xs")).left();
        return row;
    }

    /** @return the muted "estimated" label */
    public static VisLabel estimated() {
        return muted("record_estimated", ESTIMATED_NAME, "record_estimated_tip");
    }

    /** @return the muted "generated (not from the record)" label */
    public static VisLabel generated() {
        return muted("record_generated", GENERATED_NAME, "record_generated_tip");
    }

    /** @return the muted "not confirmed" label */
    public static VisLabel notConfirmedLabel() {
        return muted("record_not_confirmed", NOT_CONFIRMED_NAME, "record_not_confirmed_tip");
    }

    /** @return the muted "N of M men from the record" label */
    public static VisLabel menLabel(String line) {
        VisLabel l = new WrapLabel(line);
        l.setName(MEN_NAME);
        l.setColor(UiTheme.color("text.muted"));
        UiTooltips.tip(l, "record_men_tip"); // HON-b: from the record versus made up for the game
        return l;
    }

    private static VisLabel muted(String key, String name, String tipKey) {
        VisLabel l = new WrapLabel(LanguageModLoader.getValue(key));
        l.setName(name);
        l.setColor(UiTheme.color("text.muted"));
        UiTooltips.tip(l, tipKey);
        return l;
    }
}
