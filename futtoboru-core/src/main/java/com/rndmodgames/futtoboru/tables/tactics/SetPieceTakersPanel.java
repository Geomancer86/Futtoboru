package com.rndmodgames.futtoboru.tables.tactics;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.Array;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisSelectBox;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.SetPieceTakers;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.competitions.CompetitionUi;
import com.rndmodgames.futtoboru.tables.main.HomeDashboard;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * TAC66-13 (TACTICS_MODERN.md 2, TAC66-12): the named men of the standing team sheet on the modern tactics sheet: the
 * corner, free-kick, long-throw and penalty takers (one of the eleven, or "-": the best by attribute on the day) and
 * the man told to mark a named man of the next opponent. A change is written at once to the sheet
 * ({@link TeamSheet#setSetPieceTakers}); the marker is written when both the marker and his man are named.
 */
public class SetPieceTakersPanel extends VisTable {

    /** Actor names for the headless tests. */
    public static final String NAME = "tac-takers", CORNER = "tac-taker-corner", FREE_KICK = "tac-taker-freekick",
            LONG_THROW = "tac-taker-longthrow", PENALTY = "tac-taker-penalty", MARKER = "tac-taker-marker",
            TARGET = "tac-taker-target", WHY = "tac-taker-why";

    /** a man (null: nobody named) in a box */
    private record Pick(Long id, String label) {
        @Override
        public String toString() {
            return label;
        }
    }

    private final Supplier<TeamSheet> sheet;
    private Long marker;
    private Long target;

    public SetPieceTakersPanel(Club club, Supplier<TeamSheet> sheet, SaveGame save, LocalDateTime today,
            Runnable onChange) {
        super(true);
        this.sheet = sheet;
        setName(NAME);
        top().left();
        TeamSheet s = sheet.get();
        if (club == null || s == null) {
            return;
        }
        SetPieceTakers named = s.getSetPieceTakers() == null ? new SetPieceTakers() : s.getSetPieceTakers().copy();
        marker = named.getMarkerId();
        target = named.getMarkTargetId();
        Map<Long, Player> squad = TeamSheets.squadById(club);
        VisLabel title = new WrapLabel(LanguageModLoader.getValue("tac_m_takers_title"));
        title.setColor(UiTheme.color("text.heading"));
        add(title).left().colspan(2).row();
        VisLabel why = new WrapLabel(LanguageModLoader.getValue("tac_m_takers_why")); // TACUI-TASK: every group says why
        why.setName(WHY);
        why.setWrap(true);
        why.setColor(UiTheme.color("text.secondary"));
        add(why).left().colspan(2).width(UiTheme.size("col.label") + UiTheme.size("col.wide")).minWidth(WrapLabel.narrowest()).row();
        Array<Pick> ours = new Array<>();
        ours.add(new Pick(null, LanguageModLoader.getValue("tac_m_taker_best")));
        for (Long id : s.selectedIds()) {
            Player p = squad.get(id);
            if (p != null) {
                ours.add(new Pick(id, TeamSheets.nameOf(p)));
            }
        }
        taker("tac_m_taker_corner", CORNER, ours, named.getCornerTakerId(), id -> update(x -> x.setCornerTakerId(id)));
        taker("tac_m_taker_freekick", FREE_KICK, ours, named.getFreeKickTakerId(),
                id -> update(x -> x.setFreeKickTakerId(id)));
        taker("tac_m_taker_longthrow", LONG_THROW, ours, named.getLongThrowTakerId(),
                id -> update(x -> x.setLongThrowTakerId(id)));
        taker("tac_m_taker_penalty", PENALTY, ours, s.getPenaltyTakerId(), id -> s.setPenaltyTakerId(id));

        // the named man-marker: their man first, then ours
        Club opponent = opponent(club, save, today);
        Array<Pick> theirs = new Array<>();
        theirs.add(new Pick(null, LanguageModLoader.getValue("tac_m_taker_nobody")));
        if (opponent != null) {
            for (Player p : opponent.getPlayers()) {
                theirs.add(new Pick(p.getId(), TeamSheets.nameOf(p)));
            }
        }
        Array<Pick> mine = new Array<>();
        mine.add(new Pick(null, LanguageModLoader.getValue("tac_m_taker_nobody")));
        mine.addAll(ours, 1, ours.size - 1);
        if (opponent == null) {
            add(CompetitionUi.dim(LanguageModLoader.getValue("tac_m_marker"))).left();
            add(new WrapLabel(LanguageModLoader.getValue("tac_m_marker_no_opponent"))).left()
                    .width(UiTheme.size("col.wide")).minWidth(WrapLabel.narrowest()).row();
            return;
        }
        taker("tac_m_marker_target", TARGET, theirs, target, id -> {
            target = id;
            commitMarker();
        });
        taker("tac_m_marker", MARKER, mine, marker, id -> {
            marker = id;
            commitMarker();
        });
    }

    private void taker(String labelKey, String name, Array<Pick> items, Long held, Consumer<Long> set) {
        add(CompetitionUi.dim(LanguageModLoader.getValue(labelKey))).left().width(UiTheme.size("col.label"));
        VisSelectBox<Pick> box = new VisSelectBox<>();
        box.setName(name);
        box.setItems(items);
        for (Pick p : items) {
            if (java.util.Objects.equals(p.id(), held)) {
                box.setSelected(p);
            }
        }
        box.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                set.accept(box.getSelected().id());
            }
        });
        add(box).left().width(UiTheme.size("col.wide")).row();
    }

    private void update(Consumer<SetPieceTakers> change) {
        TeamSheet s = sheet.get();
        if (s == null) {
            return;
        }
        SetPieceTakers t = s.getSetPieceTakers() == null ? new SetPieceTakers() : s.getSetPieceTakers().copy();
        change.accept(t);
        s.setSetPieceTakers(t);
    }

    /** the marker is the sheet's once both men are named; clearing either drops it (the other stays picked here) */
    private void commitMarker() {
        update(t -> t.setMarker(marker != null && target != null ? marker : null,
                marker != null && target != null ? target : null));
    }

    private static Club opponent(Club club, SaveGame save, LocalDateTime today) {
        if (save == null) {
            return null;
        }
        Match next = HomeDashboard.nextMatch(club, today);
        if (next == null) {
            return null;
        }
        Long id = club.getId() != null && club.getId().equals(next.getHomeClubId()) ? next.getAwayClubId()
                : next.getHomeClubId();
        return id == null ? null : save.getClubById(id);
    }
}
