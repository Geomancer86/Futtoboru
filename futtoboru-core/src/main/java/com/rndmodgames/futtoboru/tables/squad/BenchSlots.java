package com.rndmodgames.futtoboru.tables.squad;

import java.util.List;
import java.util.Map;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.Array;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisSelectBox;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.era.PostwarRules.SubstituteReason;
import com.rndmodgames.futtoboru.engine.team.Bench;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.UiTooltips;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * SUB-02 (docs/design/ERA_RULES_1946_1966.md 6.4): the bench rows of a team sheet, shared by the Squad screen's team
 * sheet and the Match Preview. Shown only when the era names substitutes ({@code rules.substitutesNamed} > 0 on the
 * match's scoped read); each slot is a select box of the men who may be named ({@link Bench#eligible}: fit, not in
 * the eleven, a keeper only under {@code GOALKEEPER_INJURY}), defaulting to the AI's pick ({@link Bench#pick}).
 */
public final class BenchSlots {

    /** Actor name of bench slot i's box (or label): {@code BOX_NAME + i}. */
    public static final String BOX_NAME = "bench-slot-";
    /** Actor name of the table holding the bench rows. */
    public static final String TABLE_NAME = "bench-slots";

    record Choice(Long id, String label) {
        @Override
        public String toString() {
            return label;
        }
    }

    private BenchSlots() {
    }

    /**
     * The bench rows for {@code sheet}, or null when the era names nobody ({@code size} 0). Editable: the sheet's
     * bench is completed by the default pick first ({@link Bench#name}) and each box changes it, then runs
     * {@code onChange}; read-only: the men named, else the AI's pick as it would be made.
     */
    public static VisTable rows(Club club, TeamSheet sheet, int size, SubstituteReason reason, boolean editable,
            Runnable onChange) {
        return rows(club, sheet, size, reason, editable, onChange, null);
    }

    /** POL-25: as {@link #rows(Club, TeamSheet, int, SubstituteReason, boolean, Runnable)}; a read-only man links to his page through {@code menu} */
    public static VisTable rows(Club club, TeamSheet sheet, int size, SubstituteReason reason, boolean editable,
            Runnable onChange, com.rndmodgames.futtoboru.menu.MainMenuManager menu) {
        if (size <= 0 || club == null || sheet == null) {
            return null;
        }
        VisTable table = new VisTable(true);
        table.setName(TABLE_NAME);
        Map<Long, Player> squad = TeamSheets.squadById(club);
        List<Long> named;
        if (editable) {
            Bench.name(sheet, club, size, reason);
            named = sheet.getBench();
        } else {
            named = sheet.benchCount() > 0 ? sheet.getBench() : Bench.pick(sheet, club, size, reason);
        }
        List<Player> eligible = Bench.eligible(sheet, club, reason);
        for (int i = 0; i < size; i++) {
            Long id = i < named.size() ? named.get(i) : null;
            VisLabel label = new WrapLabel(LanguageModLoader.format("team_sheet_bench", i + 1));
            table.add(UiTooltips.tip(label, reason == SubstituteReason.GOALKEEPER_INJURY
                    ? "tip_team_sheet_bench_keeper" : "tip_team_sheet_bench")).left()
                    .width(UiTheme.size("col.number"));
            Actor slot;
            if (editable && !eligible.isEmpty()) {
                slot = box(club, sheet, i, id, eligible, size, reason, onChange);
            } else {
                Player p = id != null ? squad.get(id) : null;
                slot = p != null ? com.rndmodgames.futtoboru.tables.widgets.PlayerLink.to(menu, p, name(p))
                        : new WrapLabel(LanguageModLoader.getValue("team_sheet_bench_none"));
            }
            slot.setName(BOX_NAME + i);
            table.add(slot).left().width(UiTheme.size("col.wide"));
            table.row();
        }
        return table;
    }

    private static VisSelectBox<Choice> box(Club club, TeamSheet sheet, int index, Long current,
            List<Player> eligible, int size, SubstituteReason reason, Runnable onChange) {
        Array<Choice> items = new Array<>();
        Choice selected = null;
        for (Player p : eligible) {
            Choice c = new Choice(p.getId(), name(p) + position(p, club));
            items.add(c);
            if (p.getId().equals(current)) {
                selected = c;
            }
        }
        VisSelectBox<Choice> box = new VisSelectBox<>();
        box.setItems(items);
        if (selected != null) {
            box.setSelected(selected);
        }
        box.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                Choice c = box.getSelected();
                Bench.choose(sheet, club, index, c != null ? c.id() : null, size, reason);
                if (onChange != null) {
                    onChange.run();
                }
            }
        });
        return box;
    }

    private static String position(Player p, Club club) {
        return p.getPosition() != null
                ? " (" + com.rndmodgames.futtoboru.engine.positions.PlaceWords.abbreviation(p, club) + ")" : ""; // POS-c
    }

    private static String name(Player p) {
        return TeamSheetEditor.name(p);
    }
}
