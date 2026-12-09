package com.rndmodgames.futtoboru.ui;

import java.util.List;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.data.Provenance;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * FILLER-MARK (D57 Q-H3): a small muted mark beside the name of a made-up man ({@link Provenance#madeUp}), with the
 * reason on hover; a recorded man's name is left as it is. Also the source line of a figure as a tooltip.
 */
public final class FillerMark {

    /** the name of the mark actor (for the headless tests) */
    public static final String NAME = "filler-mark";

    private FillerMark() {
    }

    /** @return true when {@code person} is a made-up man of {@code data} */
    public static boolean shows(GameData data, Person person) {
        return RecordMarks.enabled() && person != null && Provenance.madeUp(data, person.getDataId());
    }

    /** @return the mark with its tooltip */
    public static VisLabel mark() {
        VisLabel mark = new WrapLabel(LanguageModLoader.getValue("filler_mark"));
        mark.setName(NAME);
        mark.setColor(UiTheme.color("text.muted"));
        UiTooltips.tip(mark, "filler_mark_tip");
        return mark;
    }

    /** @return the mark for a made-up man, else an empty label (a fixed cell) */
    public static VisLabel markOrEmpty(GameData data, Person person) {
        return shows(data, person) ? mark() : new WrapLabel("");
    }

    /** @return {@code name} itself for a recorded man; for a made-up one, a row of the name and the mark */
    public static Actor beside(Actor name, GameData data, Person person) {
        if (!shows(data, person)) {
            return name;
        }
        VisTable row = new VisTable();
        row.add(name).left();
        row.add(mark()).padLeft(UiTheme.space("xs")).left();
        return row;
    }

    /** Attaches the source line of a figure ({@link Provenance#line}) to {@code target} as its tooltip. */
    public static <T extends Actor> T source(T target, String confidence, List<String> sources) {
        return UiTooltips.tipText(target, Provenance.line(confidence, sources));
    }
}
