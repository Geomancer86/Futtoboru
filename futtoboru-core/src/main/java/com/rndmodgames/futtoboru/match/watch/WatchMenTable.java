package com.rndmodgames.futtoboru.match.watch;

import java.util.ArrayList;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import java.util.List;
import java.util.function.IntFunction;

import com.badlogic.gdx.utils.Align;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.engine.report.PlayerMatchStats;
import com.rndmodgames.futtoboru.engine.report.PlayerMatchStats.Count;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * WATCH-QOL: STAT-01's count of each man so far, for the watch screen's stats panel (half time, the live stats, full
 * time; key M swaps it with the sides' table). Newsprint ink, one block per side; only the men who have done something
 * countable are listed, so the panel stays short. Read from the live event log ({@link PlayerMatchStats#fromEvents}),
 * never stored.
 */
public final class WatchMenTable extends VisTable {

    /** names (tests) */
    public static final String NAME = "watch-men";
    public static final String ROW_NAME = "watch-men-row";
    public static final String NONE_NAME = "watch-men-none";

    /** the columns, in order; balls won and passes only when the log keeps them (MD-02h) */
    private static final Count[] COLUMNS = { Count.SHOTS, Count.ON_TARGET, Count.GOALS, Count.SAVES, Count.FOULS,
            Count.OFFSIDES, Count.TACKLES, Count.PASSES, Count.LONG_BALLS };

    /** UX-D9a: makes a man's name a link once the match is over; null (or a null answer) leaves plain words */
    public interface NameLinks {
        VisLabel name(int ref, String surname);
    }

    public WatchMenTable(PlayerMatchStats men, String homeName, String awayName, IntFunction<String> surnameOf,
            String ink, String soft) {
        this(men, homeName, awayName, surnameOf, ink, soft, null);
    }

    public WatchMenTable(PlayerMatchStats men, String homeName, String awayName, IntFunction<String> surnameOf,
            String ink, String soft, NameLinks links) {
        super(true);
        setName(NAME);
        top().left();
        List<Count> columns = columns(men);
        int span = 1 + columns.size();
        boolean any = false;
        for (boolean home : new boolean[] { true, false }) {
            List<Integer> slots = listed(men, home, columns);
            if (slots.isEmpty()) {
                continue;
            }
            any = true;
            VisLabel club = new WrapLabel(home ? homeName : awayName);
            club.setColor(UiTheme.color(ink));
            club.setEllipsis(true);
            add(club).colspan(span).left().growX().padTop(home ? 0 : UiTheme.space("xs")).row();
            add().width(UiTheme.size("col.long"));
            for (Count c : columns) {
                VisLabel head = new WrapLabel(LanguageModLoader.getValue(columnKey(c)));
                head.setColor(UiTheme.color(soft));
                head.setAlignment(Align.center);
                add(head).width(width(c)).center();
            }
            row();
            for (int slot : slots) {
                int ref = MatchEvent.ref(home ? 0 : 1, slot);
                String surname = surnameOf == null ? null : surnameOf.apply(ref);
                VisLabel name = links == null || surname == null ? null : links.name(ref, surname);
                if (name == null) {
                    name = new WrapLabel(surname != null ? surname : LanguageModLoader.getValue("uxd9a_unknown"));
                    name.setColor(UiTheme.color(ink));
                }
                name.setName(ROW_NAME);
                name.setEllipsis(true);
                add(name).width(UiTheme.size("col.long")).left();
                for (Count c : columns) {
                    VisLabel v = new WrapLabel(cell(men, home, slot, c));
                    v.setAlignment(Align.center);
                    v.setColor(UiTheme.color(men.count(home, slot, c) > 0 ? ink : soft));
                    add(v).width(width(c)).center();
                }
                row();
            }
        }
        if (!any) {
            VisLabel none = new WrapLabel(LanguageModLoader.getValue("watch_men_none"));
            none.setName(NONE_NAME);
            none.setColor(UiTheme.color(soft));
            add(none).colspan(span).left().row();
            return;
        }
        VisLabel legend = new WrapLabel(legend(columns));
        legend.setWrap(true);
        legend.setColor(UiTheme.color(soft));
        add(legend).colspan(span).growX().left().padTop(UiTheme.space("xs")).row();
    }

    /** the columns of this log: balls won and passes only when it keeps them */
    static List<Count> columns(PlayerMatchStats men) {
        List<Count> out = new ArrayList<>();
        for (Count c : COLUMNS) {
            if (men.shown().contains(c)) {
                out.add(c);
            }
        }
        return out;
    }

    /** the slots of one side with any count in {@code columns}, in shirt order */
    static List<Integer> listed(PlayerMatchStats men, boolean home, List<Count> columns) {
        List<Integer> out = new ArrayList<>();
        for (int slot = 0; slot < TeamShape.SLOTS; slot++) {
            for (Count c : columns) {
                if (men.count(home, slot, c) > 0) {
                    out.add(slot);
                    break;
                }
            }
        }
        return out;
    }

    /** the text of a cell: a number, passes as "found/kicked" */
    static String cell(PlayerMatchStats men, boolean home, int slot, Count c) {
        Count found = PlayerMatchStats.foundOf(c); // passes and (PASS-WHY) long balls as "found/kicked"
        if (found != null) {
            return men.count(home, slot, found) + "/" + men.count(home, slot, c);
        }
        return String.valueOf(men.count(home, slot, c));
    }

    private static float width(Count c) {
        return PlayerMatchStats.foundOf(c) != null ? UiTheme.size("col.value") * 0.75f : UiTheme.size("col.short");
    }

    static String columnKey(Count c) {
        return "men_col_" + c.name().toLowerCase(java.util.Locale.ROOT);
    }

    /** "Sh: shots, OT: on target, ..." (the words of the result screen's men table) */
    static String legend(List<Count> columns) {
        List<String> parts = new ArrayList<>();
        for (Count c : columns) {
            String label = c == Count.PASSES ? LanguageModLoader.getValue("men_legend_passes")
                    : c == Count.LONG_BALLS ? LanguageModLoader.getValue("men_legend_long_balls")
                    : LanguageModLoader.getValue(c.labelKey());
            parts.add(LanguageModLoader.format("men_legend_part", LanguageModLoader.getValue(columnKey(c)), label));
        }
        return String.join(", ", parts);
    }
}
