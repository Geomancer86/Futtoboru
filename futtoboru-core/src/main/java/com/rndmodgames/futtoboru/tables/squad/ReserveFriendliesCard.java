package com.rndmodgames.futtoboru.tables.squad;

import java.time.LocalDate;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import java.util.List;
import java.util.Map;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.Array;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisSelectBox;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.ReserveFriendly;
import com.rndmodgames.futtoboru.data.ReserveResult;
import com.rndmodgames.futtoboru.engine.recruitment.Trials;
import com.rndmodgames.futtoboru.engine.team.MatchFitness;
import com.rndmodgames.futtoboru.engine.team.ReserveFriendlies;
import com.rndmodgames.futtoboru.engine.team.SecondEleven;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.UiTooltips;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * XI2-FR (D28 A): friendlies for the second eleven, under the Second XI card of the team sheet. The secretary sees the
 * friendlies already arranged (and cancels one), arranges a new one (a free day, a club's second eleven or a local
 * works or junior side, at home or away; a refusal says why) and reads how the reserves looked in the last friendly:
 * each man's mark in words and stars (D46) with how his match fitness stands now, so he can judge whom to promote.
 */
public class ReserveFriendliesCard extends VisTable {

    private final SaveGame game;
    private final Club club;
    private final LocalDate today;
    /** the line under the form: the last refusal or "Arranged" */
    private String note;

    private VisSelectBox<Item> dayBox;
    private VisSelectBox<Item> opponentBox;
    private VisSelectBox<Item> groundBox;

    /** A select-box row: what it stands for and what it says. */
    static final class Item {
        final Object value;
        final String label;

        Item(Object value, String label) {
            this.value = value;
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    public ReserveFriendliesCard(SaveGame game, Club club) {
        super(true);
        this.game = game;
        this.club = club;
        this.today = game.getGameDate().toLocalDate();
        setName("reserveFriendlies");
        build(null);
    }

    private String opponentName(Long id, String name) {
        if (name != null) {
            return name;
        }
        Club other = id != null ? game.getClubById(id) : null;
        return other != null && other.getName() != null ? LanguageModLoader.format("reserve_side_name", other.getName())
                : "";
    }

    private void build(Item keepDay) {
        clearChildren();
        setBackground("button");
        pad(UiTheme.space("sm"));
        top().left();
        VisLabel heading = new WrapLabel(LanguageModLoader.getValue("reserve_friendly_heading"));
        heading.setFontScale(UiTheme.fontScale("subheading"));
        heading.setColor(UiTheme.color("text.heading"));
        UiTooltips.tip(heading, "tip_reserve_friendly_heading");
        add(heading).left().growX();
        row();
        addSeparator();

        // what is arranged, and what was called off
        VisTable arranged = new VisTable(true);
        arranged.setName("reserveFriendliesList");
        List<ReserveFriendly> mine = club.getReserveFriendlies();
        boolean any = false;
        for (ReserveFriendly f : mine) {
            if (f == null || f.getDate() == null || f.getDate().toLocalDate().isBefore(today.minusDays(7))
                    || ReserveFriendly.PLAYED.equals(f.getState())) {
                continue;
            }
            any = true;
            String line = LanguageModLoader.format(f.isHome() ? "reserve_friendly_row_home" : "reserve_friendly_row_away",
                    GameFormat.weekdayDate(f.getDate()), opponentName(f.getOpponentId(), f.getOpponentName()));
            VisLabel label = new WrapLabel(line);
            label.setWrap(true);
            arranged.add(label).left().width(UiTheme.size("col.xwide"));
            if (f.isOpen()) {
                VisTextButton cancel = new VisTextButton(LanguageModLoader.getValue("reserve_friendly_cancel"));
                cancel.setName("reserveFriendlyCancel");
                cancel.addListener(new ChangeListener() {
                    @Override
                    public void changed(ChangeEvent event, Actor actor) {
                        ReserveFriendlies.cancel(game, club, f);
                        note = null;
                        build(null);
                    }
                });
                arranged.add(cancel).left();
            } else {
                VisLabel off = new WrapLabel(LanguageModLoader.format("reserve_friendly_called_off",
                        f.getReason() != null ? LanguageModLoader.getValue(f.getReason()) : ""));
                off.setWrap(true);
                off.setColor(UiTheme.color("text.muted"));
                arranged.add(off).left().width(UiTheme.size("col.xwide"));
            }
            arranged.row();
        }
        if (!any) {
            VisLabel none = new WrapLabel(LanguageModLoader.getValue("reserve_friendly_none"));
            none.setColor(UiTheme.color("text.muted"));
            arranged.add(none).left();
        }
        add(arranged).left();
        row();

        addForm(keepDay);
        addLooked();
    }

    private void addForm(Item keepDay) {
        com.rndmodgames.futtoboru.ui.WrapRow form = new com.rndmodgames.futtoboru.ui.WrapRow(UiTheme.space("xs"), UiTheme.space("xxs")); // REV65-12: wraps at 960x540
        form.setName("reserveFriendliesForm");
        List<LocalDate> days = ReserveFriendlies.freeDays(game, club, today);
        if (days.isEmpty()) {
            VisLabel none = new WrapLabel(LanguageModLoader.getValue("reserve_friendly_no_free_day"));
            none.setColor(UiTheme.color("text.muted"));
            none.setWrap(true);
            add(none).left().width(UiTheme.size("col.xwide")).padTop(UiTheme.space("xs"));
            row();
            return;
        }
        Array<Item> dayItems = new Array<>();
        Item selectedDay = null;
        for (LocalDate d : days) {
            Item it = new Item(d, GameFormat.weekdayDate(d));
            dayItems.add(it);
            if (keepDay != null && keepDay.value.equals(d)) {
                selectedDay = it;
            }
        }
        dayBox = new VisSelectBox<>();
        dayBox.setName("reserveFriendlyDay");
        dayBox.setItems(dayItems);
        if (selectedDay != null) {
            dayBox.setSelected(selectedDay);
        }
        dayBox.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                fillOpponents();
            }
        });
        opponentBox = new VisSelectBox<>();
        opponentBox.setName("reserveFriendlyOpponent");
        groundBox = new VisSelectBox<>();
        groundBox.setName("reserveFriendlyGround");
        Array<Item> grounds = new Array<>();
        grounds.add(new Item(Boolean.TRUE, LanguageModLoader.getValue("reserve_friendly_ground_home")));
        grounds.add(new Item(Boolean.FALSE, LanguageModLoader.getValue("reserve_friendly_ground_away")));
        groundBox.setItems(grounds);
        fillOpponents();

        form.addActor(new WrapLabel(LanguageModLoader.getValue("reserve_friendly_day")));
        form.addActor(dayBox);
        form.addActor(new WrapLabel(LanguageModLoader.getValue("reserve_friendly_against")));
        form.addActor(opponentBox);
        form.addActor(new WrapLabel(LanguageModLoader.getValue("reserve_friendly_ground")));
        form.addActor(groundBox);
        VisTextButton arrange = new VisTextButton(LanguageModLoader.getValue("reserve_friendly_arrange"));
        arrange.setName("reserveFriendlyArrange");
        UiTooltips.tip(arrange, "tip_reserve_friendly_arrange");
        arrange.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                arrangeSelected();
            }
        });
        form.addActor(arrange);
        add(form).left().padTop(UiTheme.space("xs"));
        row();
        if (note != null) {
            VisLabel n = new WrapLabel(note);
            n.setName("reserveFriendlyNote");
            n.setWrap(true);
            n.setColor(UiTheme.color("text.secondary"));
            add(n).left().width(UiTheme.size("col.xwide"));
            row();
        }
    }

    /** The opponents that would take the selected day: a local side first, then the clubs by name. */
    private void fillOpponents() {
        Item day = dayBox.getSelected();
        Array<Item> items = new Array<>();
        items.add(new Item(null, LanguageModLoader.getValue("reserve_friendly_local_side")));
        if (day != null) {
            for (Club c : ReserveFriendlies.willingOpponents(game, club, (LocalDate) day.value, today)) {
                items.add(new Item(c, LanguageModLoader.format("reserve_side_name", c.getName())));
            }
        }
        opponentBox.setItems(items);
    }

    private void arrangeSelected() {
        Item day = dayBox.getSelected();
        Item opp = opponentBox.getSelected();
        if (day == null || opp == null) {
            return;
        }
        Club other = (Club) opp.value;
        boolean home = Boolean.TRUE.equals(groundBox.getSelected().value);
        ReserveFriendlies.Reason why = ReserveFriendlies.arrange(game, club, other,
                (int) ((LocalDate) day.value).toEpochDay(), home, (LocalDate) day.value, today);
        note = why == ReserveFriendlies.Reason.NONE
                ? LanguageModLoader.format("reserve_friendly_arranged", day.label, opp.label)
                : LanguageModLoader.format("reserve_friendly_refused", LanguageModLoader.getValue(why.key()));
        build(why == ReserveFriendlies.Reason.NONE ? null : day);
    }

    /** How the reserves looked in the last friendly: a mark per man in words and stars (D46), and his match fitness. */
    private void addLooked() {
        ReserveResult last = null;
        for (ReserveResult r : club.getReserveResults()) {
            if (r != null && r.isFriendly()) {
                last = r;
            }
        }
        if (last == null || last.getMarks() == null) {
            return;
        }
        LocalDate day = last.getDate().toLocalDate();
        VisLabel heading = new WrapLabel(LanguageModLoader.format("reserve_friendly_looked_heading",
                GameFormat.mediumDate(last.getDate()), last.getGoalsFor(), last.getGoalsAgainst(),
                opponentName(last.getOpponentId(), last.getOpponentName())));
        heading.setColor(UiTheme.color("text.secondary"));
        heading.setWrap(true);
        add(heading).left().width(UiTheme.size("col.xwide")).padTop(UiTheme.space("xs"));
        row();
        VisTable looked = new VisTable(true);
        looked.setName("reserveFriendliesLooked");
        Map<Long, Player> squad = TeamSheets.squadById(club);
        for (int i = 0; i < last.getPlayerIds().size() && i < last.getMarks().size(); i++) {
            Player p = squad.get(last.getPlayerIds().get(i));
            Integer mark = last.getMarks().get(i);
            if (p == null || mark == null) {
                continue;
            }
            looked.add(new WrapLabel(TeamSheets.nameOf(p))).left().width(UiTheme.size("col.wide"));
            VisTable cell = new VisTable();
            cell.add(new WrapLabel(LanguageModLoader.getValue(Trials.wordsKey(mark)))).left().row();
            cell.add(PerceptionCard.stars(Trials.markStars(mark))).left();
            looked.add(cell).left();
            VisLabel why = new WrapLabel(LanguageModLoader.format("reserve_friendly_looked_why",
                    LanguageModLoader.getValue(MatchFitness.wordKey(MatchFitness.of(p, today))),
                    SecondEleven.whyLine(p, day, false)));
            why.setWrap(true);
            looked.add(why).left().width(UiTheme.size("col.xwide"));
            looked.row();
        }
        add(looked).left();
        row();
    }
}
