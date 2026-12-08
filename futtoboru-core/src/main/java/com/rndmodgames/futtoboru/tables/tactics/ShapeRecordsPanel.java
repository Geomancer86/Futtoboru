package com.rndmodgames.futtoboru.tables.tactics;

import java.util.Map;

import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.report.ShapeRecords;
import com.rndmodgames.futtoboru.engine.report.ShapeRecords.Record;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.LanguageModLoader;

/** GP-05a: "since you changed" for the shape and book in force, and a small record per shape. */
public class ShapeRecordsPanel extends VisTable {

    public static final String NAME = "tac-shape-records";

    public ShapeRecordsPanel(SaveGame save, Club club, TeamSheet sheet) {
        super(true);
        setName(NAME);
        top().left();
        Record r = ShapeRecords.of(save, club);
        VisLabel title = new WrapLabel(LanguageModLoader.getValue("shaperec_title"));
        title.setColor(UiTheme.color("text.heading"));
        add(title).left().growX().row();
        if (sheet == null || sheet.getShape() == null) {
            return;
        }
        String shape = sheet.getShape().label();
        String book = ShapeRecords.bookKey(sheet);
        // results since the last change count only when the shape / book in force is the one the record follows
        add(since("shaperec_since_shape", shape, shape.equals(r.curShape) ? r.sinceShape : null)).left().growX().row();
        add(since("shaperec_since_book", bookName(r, book), book.equals(r.curBook) ? r.sinceBook : null)).left()
                .growX().row();
        if (r.shapes.isEmpty()) {
            VisLabel none = new WrapLabel(LanguageModLoader.getValue("shaperec_nothing"));
            none.setColor(UiTheme.color("text.muted"));
            add(none).left().growX().row();
            return;
        }
        for (Map.Entry<String, long[]> e : r.shapes.entrySet()) {
            long[] v = e.getValue();
            VisLabel l = new WrapLabel(LanguageModLoader.format("shaperec_row", e.getKey(), v[0], v[1], v[2], v[3],
                    v[4]));
            l.setColor(UiTheme.color("text.secondary"));
            add(l).left().growX().row();
        }
    }

    private static String bookName(Record r, String key) {
        if (ShapeRecords.NO_BOOK.equals(key)) {
            return LanguageModLoader.getValue("shaperec_book_none");
        }
        String label = r.bookLabels.get(key);
        return LanguageModLoader.format("shaperec_book_n", label != null ? label.substring(1) : "?");
    }

    private static VisLabel since(String key, String what, long[] v) {
        VisLabel l;
        if (v == null || Record.played(v) == 0) {
            l = new WrapLabel(LanguageModLoader.getValue("shaperec_none_yet") + " (" + what + ")");
        } else {
            l = new WrapLabel(LanguageModLoader.format(key, what, v[0], v[1], v[2], v[3], v[4]));
        }
        l.setColor(UiTheme.color("text.primary"));
        return l;
    }
}
