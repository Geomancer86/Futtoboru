package com.rndmodgames.futtoboru.tables.squad;

import java.time.DayOfWeek;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.Array;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisSelectBox;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.ReserveResult;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.recruitment.Trials;
import com.rndmodgames.futtoboru.engine.team.MatchFitness;
import com.rndmodgames.futtoboru.engine.team.SecondEleven;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.UiTooltips;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * RES-01: the Second XI section of the player's team sheet. Who picks it (the committee unless the player takes it
 * over, and back), the eleven for next Saturday (a select box per place when the player picks; only men not in the
 * first eleven), the men who need minutes with why and how badly (a word and stars, D46), and the last reserve result.
 */
public class SecondElevenCard extends VisTable {

    /** the words of the need for minutes, 1..5 stars */
    static final String[] NEED_WORDS = { "second_xi_need_level_1", "second_xi_need_level_2", "second_xi_need_level_3",
            "second_xi_need_level_4", "second_xi_need_level_5" };

    private final Club club;
    private final LocalDate saturday;
    private final Runnable onChange;
    private final java.util.function.Function<Long, String> clubNames;
    /** RES-01b: the game the trialists are read from (null: no trialist section) */
    private com.rndmodgames.futtoboru.system.SaveGame game;

    /**
     * @param today     the game day (next Saturday's second eleven is shown); null: no day known
     * @param clubNames a club's name by id (the last result's opponent); may be null
     * @param onChange  run after the player changes the second eleven (rebuilds the sheet)
     */
    public SecondElevenCard(Club club, LocalDate today, java.util.function.Function<Long, String> clubNames,
            Runnable onChange) {
        super(true);
        this.club = club;
        this.clubNames = clubNames;
        this.saturday = today != null ? today.with(TemporalAdjusters.nextOrSame(DayOfWeek.SATURDAY)) : null;
        this.onChange = onChange;
        setName("secondEleven");
        build();
    }

    /** "Needs a game" for a need of 0..100 */
    public static String needWord(double score) {
        return LanguageModLoader.getValue(NEED_WORDS[PerceptionStars.band(score, SecondEleven.NEED_CUTS) - 1]);
    }

    /** D46: the need as exact stars on its words' cuts */
    public static PerceptionStars.Rating needStars(double score) {
        return PerceptionStars.onScale(score, SecondEleven.NEED_CUTS);
    }

    private void build() {
        setBackground("button");
        pad(UiTheme.space("sm"));
        top().left();
        VisLabel heading = new WrapLabel(LanguageModLoader.getValue("second_xi_heading"));
        heading.setFontScale(UiTheme.fontScale("subheading"));
        heading.setColor(UiTheme.color("text.heading"));
        UiTooltips.tip(heading, "tip_second_xi_heading");
        add(heading).left().growX();
        row();
        addSeparator();

        boolean mine = club.getSecondSheet() != null;
        VisTable who = new VisTable(true);
        String byKey = mine ? "second_xi_picked_by_you" : "second_xi_picked_by_committee";
        String toggleKey = mine ? "second_xi_leave_to_committee" : "second_xi_pick_myself";
        who.add(new WrapLabel(LanguageModLoader.getValue(byKey))).left();
        VisTextButton toggle = new VisTextButton(LanguageModLoader.getValue(toggleKey));
        toggle.setName("secondElevenToggle");
        UiTooltips.tip(toggle, mine ? "tip_second_xi_leave_to_committee" : "tip_second_xi_pick_myself");
        toggle.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (club.getSecondSheet() != null) {
                    SecondEleven.leaveToCommittee(club);
                } else {
                    SecondEleven.takeOver(club, saturday);
                }
                if (onChange != null) {
                    onChange.run();
                }
            }
        });
        who.add(toggle).left();
        add(who).left();
        row();

        TeamSheet second = SecondEleven.preview(game, club, saturday);
        Map<Long, Player> squad = TeamSheets.squadById(club);
        // RES-02: the man on trial takes the first empty place of a committee sheet
        Player trialist = game != null ? SecondEleven.trialistOn(game, club, saturday) : null;
        int trialistSlot = -1;
        if (trialist != null && !mine) {
            for (int s = 0; s < TeamShape.SLOTS && trialistSlot < 0; s++) {
                if (second.getPlayerId(s) == null) {
                    trialistSlot = s;
                }
            }
        }
        VisTable places = new VisTable(true);
        places.setName("secondElevenPlaces");
        places.add(new WrapLabel(LanguageModLoader.getValue("team_sheet_place"))).left().width(UiTheme.size("col.long"));
        places.add(new WrapLabel(LanguageModLoader.getValue("team_sheet_man"))).left().width(UiTheme.size("col.wide"));
        places.add(UiTooltips.header("team_sheet_condition", "tip_team_sheet_condition")).left()
                .width(UiTheme.size("col.number"));
        places.add(UiTooltips.header("second_xi_match_fitness", "tip_second_xi_match_fitness")).left()
                .width(UiTheme.size("col.number"));
        places.add(UiTooltips.header("second_xi_why", "tip_second_xi_why")).left().width(UiTheme.size("col.wide"));
        places.add(UiTooltips.header("second_xi_last_mark", "tip_second_xi_last_mark")).left()
                .width(UiTheme.size("col.number"));
        places.row();
        TeamSheet chosen = club.getSecondSheet();
        for (int s = 0; s < TeamShape.SLOTS; s++) {
            Player p = second.getPlayerId(s) != null ? squad.get(second.getPlayerId(s)) : null;
            boolean onTrial = s == trialistSlot;
            places.add(new WrapLabel(LanguageModLoader.getValue(TeamSheetEditor.slotPlaces(second.getShape(), // POS-c
                    com.rndmodgames.futtoboru.engine.country.CountryContext.of(club), saturday).get(s).labelKey(saturday))))
                    .left();
            if (mine) {
                places.add(manBox(s, squad)).left().width(UiTheme.size("col.wide"));
            } else {
                VisLabel man = new WrapLabel(p != null ? TeamSheets.nameOf(p)
                        : onTrial ? TeamSheets.nameOf(trialist) : "-");
                if (p == null && !onTrial) {
                    man.setColor(UiTheme.color("text.muted"));
                }
                places.add(man).left().width(UiTheme.size("col.wide")); // REV65-12: a long name ends in "..." like the box of his own XI
            }
            places.add(TeamSheetEditor.condition(p)).left();
            double sharp = p != null ? MatchFitness.of(p, saturday) : 0;
            places.add(p != null ? ratingCell(LanguageModLoader.getValue(MatchFitness.wordKey(sharp)),
                    MatchFitness.stars(sharp)) : new WrapLabel("")).left();
            String why = p != null ? SecondEleven.whyLine(p, saturday, chosen != null && chosen.isSelected(p.getId()))
                    : onTrial ? SecondEleven.trialistWhy() : "";
            VisLabel whyLabel = new WrapLabel(why);
            whyLabel.setWrap(true);
            whyLabel.setName("secondElevenWhy" + s);
            places.add(whyLabel).left().width(UiTheme.size("col.wide"));
            Integer mark = p != null ? SecondEleven.lastMark(club, p.getId()) : null;
            places.add(mark != null ? ratingCell(LanguageModLoader.getValue(Trials.wordsKey(mark)),
                    Trials.markStars(mark)) : new WrapLabel("-")).left();
            places.row();
        }
        add(places).left();
        row();
        if (second.selectedCount() + (trialistSlot >= 0 ? 1 : 0) < SecondEleven.MIN_MEN) {
            VisLabel few = new WrapLabel(LanguageModLoader.format("second_xi_too_few", SecondEleven.MIN_MEN));
            few.setColor(UiTheme.color("state.warning"));
            few.setWrap(true);
            add(few).left().width(UiTheme.size("col.xwide"));
            row();
        }

        // who needs minutes, and why (D46: a word and stars)
        VisLabel needsHeading = new WrapLabel(LanguageModLoader.getValue("second_xi_needs_heading"));
        needsHeading.setColor(UiTheme.color("text.secondary"));
        add(needsHeading).left().padTop(UiTheme.space("xs"));
        row();
        VisTable needs = new VisTable(true);
        Set<Long> first = new LinkedHashSet<>(TeamSheets.peek(club).selectedIds());
        first.removeAll(second.selectedIds());
        List<SecondEleven.Minutes> list = new ArrayList<>(SecondEleven.whoNeedsMinutes(club, first, saturday));
        list.sort(Comparator.comparingDouble((SecondEleven.Minutes m) -> -m.score())
                .thenComparing(m -> m.player().getId()));
        for (SecondEleven.Minutes m : list) {
            needs.add(new WrapLabel(TeamSheets.nameOf(m.player()))).left().width(UiTheme.size("col.wide"));
            VisLabel reason = new WrapLabel(SecondEleven.whyLine(m.player(), saturday, false));
            reason.setWrap(true);
            needs.add(reason).left().width(UiTheme.size("col.wide"));
            VisTable cell = new VisTable();
            cell.add(new WrapLabel(needWord(m.score()))).left().row();
            cell.add(PerceptionCard.stars(needStars(m.score()))).left();
            needs.add(cell).left();
            needs.add(pickHimButton(m.player())).left();
            needs.row();
        }
        if (list.isEmpty()) {
            VisLabel none = new WrapLabel(LanguageModLoader.getValue("second_xi_needs_none"));
            none.setColor(UiTheme.color("text.muted"));
            needs.add(none).left();
        }
        add(needs).left();
        row();

        addTrialists();

        // RES-03b: the reserve competition the club's second eleven plays, and its place
        com.rndmodgames.futtoboru.engine.team.ReserveCompetitions.Standing standing = game != null && saturday != null
                ? com.rndmodgames.futtoboru.engine.team.ReserveCompetitions.standing(game, club, saturday) : null;
        if (standing != null) {
            VisLabel comp = new WrapLabel(LanguageModLoader.format("second_xi_competition",
                    com.rndmodgames.futtoboru.engine.team.ReserveCompetitions.competitionName(standing.edition()),
                    standing.position(), standing.of(), standing.points(), standing.played()));
            comp.setName("secondElevenCompetition");
            comp.setColor(UiTheme.color("text.secondary"));
            comp.setWrap(true);
            add(comp).left().width(UiTheme.size("col.xwide")).padTop(UiTheme.space("xs"));
            row();
        }

        ReserveResult last = SecondEleven.last(club);
        VisLabel lastLine = new WrapLabel(last != null ? LanguageModLoader.format(
                last.isHome() ? "second_xi_last_home" : "second_xi_last_away",
                GameFormat.mediumDate(last.getDate()), last.getGoalsFor(), last.getGoalsAgainst(),
                opponentName(last)) : LanguageModLoader.getValue("second_xi_no_result"));
        lastLine.setColor(UiTheme.color("text.secondary"));
        add(lastLine).left().padTop(UiTheme.space("xs"));
    }

    /** Playtest bug 7: "Pick him next match" beside a man who wants minutes: into the first eleven at his position */
    private VisTextButton pickHimButton(Player p) {
        VisTextButton pick = new VisTextButton(LanguageModLoader.getValue("second_xi_pick_him"));
        pick.setName("pickHim" + p.getId());
        UiTooltips.tip(pick, "tip_second_xi_pick_him");
        if (com.rndmodgames.futtoboru.engine.team.PickNext.slotFor(TeamSheets.peek(club), p,
                TeamSheets.squadById(club)) < 0) {
            pick.setDisabled(true);
        }
        pick.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (com.rndmodgames.futtoboru.engine.team.PickNext.pick(club, p) >= 0 && onChange != null) {
                    if (com.badlogic.gdx.Gdx.app != null) {
                        com.badlogic.gdx.Gdx.app.postRunnable(onChange);
                    } else {
                        onChange.run();
                    }
                }
            }
        });
        return pick;
    }

    /** D46: a word over its stars */
    private static VisTable ratingCell(String word, PerceptionStars.Rating stars) {
        VisTable cell = new VisTable();
        cell.add(new WrapLabel(word)).left().row();
        cell.add(PerceptionCard.stars(stars)).left();
        return cell;
    }

    /** RES-01b: the card also reads trials from this game */
    public SecondElevenCard withGame(com.rndmodgames.futtoboru.system.SaveGame saved) {
        this.game = saved;
        clearChildren();
        build();
        return this;
    }

    /** RES-01b: the club's trialists: who will play for the reserves, and how it went (a why line, a word and stars) */
    private void addTrialists() {
        if (game == null || club.getId() == null) {
            return;
        }
        List<com.rndmodgames.futtoboru.data.recruitment.Trial> mine = new ArrayList<>();
        for (com.rndmodgames.futtoboru.data.recruitment.Trial t : game.getTrials()) {
            if (club.getId().equals(t.getClub()) && (t.isOpen() || t.getReserveSide() != null)) {
                mine.add(t);
            }
        }
        if (mine.isEmpty()) {
            return;
        }
        VisLabel heading = new WrapLabel(LanguageModLoader.getValue("second_xi_trialists_heading"));
        heading.setColor(UiTheme.color("text.secondary"));
        add(heading).left().padTop(UiTheme.space("xs"));
        row();
        VisTable list = new VisTable(true);
        list.setName("secondElevenTrialists");
        for (com.rndmodgames.futtoboru.data.recruitment.Trial t : mine) {
            Player man = com.rndmodgames.futtoboru.engine.recruitment.Shortlists.man(game, t.getPlayer());
            String who = man != null ? TeamSheets.nameOf(man) : "?";
            list.add(new WrapLabel(who)).left().width(UiTheme.size("col.wide"));
            if (t.isOpen()) {
                VisLabel waits = new WrapLabel(LanguageModLoader.getValue("second_xi_trialist_waits"));
                waits.setWrap(true);
                list.add(waits).left().width(UiTheme.size("col.xwide"));
            } else {
                VisTable cell = new VisTable();
                VisLabel why = new WrapLabel(com.rndmodgames.futtoboru.engine.recruitment.ReserveScouting.whyLine(t));
                why.setWrap(true);
                cell.add(why).left().width(UiTheme.size("col.xwide")).row();
                cell.add(new WrapLabel(LanguageModLoader.getValue(
                        com.rndmodgames.futtoboru.engine.recruitment.Trials.wordsKey(t.getMarkTenths())))).left().row();
                cell.add(PerceptionCard.stars(
                        com.rndmodgames.futtoboru.engine.recruitment.Trials.markStars(t.getMarkTenths()))).left();
                list.add(cell).left();
            }
            list.row();
        }
        add(list).left();
        row();
    }

    private String opponentName(ReserveResult r) {
        if (r.getOpponentName() != null) {
            return r.getOpponentName();
        }
        String name = r.getOpponentId() != null && clubNames != null ? clubNames.apply(r.getOpponentId()) : null;
        return name != null ? name : "";
    }

    /** A select box of the men not in the first eleven (and "-"). */
    private VisSelectBox<TeamSheetEditor.Choice> manBox(int slot, Map<Long, Player> squad) {
        TeamSheet chosen = club.getSecondSheet();
        Set<Long> first = new LinkedHashSet<>(TeamSheets.peek(club).selectedIds());
        List<Player> men = new ArrayList<>();
        for (Player p : TeamSheets.available(club)) {
            if (!first.contains(p.getId()) || chosen.isSelected(p.getId())) {
                men.add(p);
            }
        }
        // playtest bug 7: best for this place first, each with his word and stars there
        com.rndmodgames.futtoboru.data.Position place = chosen.position(slot);
        men.sort(Comparator.comparing((Player p) -> !TeamSheets.isAvailable(p))
                .thenComparing(Comparator.comparingDouble(
                        (Player p) -> -com.rndmodgames.futtoboru.engine.team.TeamRatings.inSlot(p, place)))
                .thenComparing(TeamSheets::nameOf).thenComparing(Player::getId));
        Array<TeamSheetEditor.Choice> items = new Array<>();
        TeamSheetEditor.Choice none = new TeamSheetEditor.Choice(null, "-");
        items.add(none);
        TeamSheetEditor.Choice selected = none;
        for (Player p : men) {
            TeamSheetEditor.Choice c = new TeamSheetEditor.Choice(p.getId(), TeamSheetEditor.slotChoiceLabel(p, place, club));
            items.add(c);
            if (p.getId().equals(chosen.getPlayerId(slot))) {
                selected = c;
            }
        }
        VisSelectBox<TeamSheetEditor.Choice> box = new VisSelectBox<>();
        box.setName("secondEleven" + slot);
        box.setItems(items);
        box.setSelected(selected);
        box.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                Long id = box.getSelected().id;
                int was = id != null ? chosen.slotOf(id) : -1;
                if (was >= 0 && was != slot) {
                    chosen.setPlayerId(was, chosen.getPlayerId(slot)); // a man in another place: the two swap
                }
                chosen.setPlayerId(slot, id);
                // he leaves the first eleven (a man is never on both sheets)
                TeamSheet standing = club.getTeamSheet();
                if (id != null && standing != null && standing.isSelected(id)) {
                    standing.setPlayerId(standing.slotOf(id), null);
                }
                if (onChange != null) {
                    if (com.badlogic.gdx.Gdx.app != null) {
                        com.badlogic.gdx.Gdx.app.postRunnable(onChange);
                    } else {
                        onChange.run();
                    }
                }
            }
        });
        return box;
    }
}
