package com.rndmodgames.futtoboru.tables.squad;

import java.util.ArrayList;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import java.util.Comparator;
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
import com.rndmodgames.futtoboru.data.ClubStyle;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.SelectionMode;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.injuries.Availability;
import com.rndmodgames.futtoboru.engine.morale.SpiritsWords;
import com.rndmodgames.futtoboru.engine.team.ConditionWords;
import com.rndmodgames.futtoboru.engine.team.SecondEleven;
import com.rndmodgames.futtoboru.engine.team.TeamRatings;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.engine.training.Training;
import com.rndmodgames.futtoboru.system.GameOptions;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.futtoboru.ui.UiDialogs;
import com.rndmodgames.futtoboru.ui.UiFit;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.UiTooltips;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * G-01: one club's team sheet, editable (the player's club: Squad screen tab and Match Preview) or read-only (any
 * other club, or a sheet as played). Shape, style and captain at the top, an Auto-pick button, then one row per
 * place: the place, the man in it (a select box when editable: picking a man who is in another place swaps the two),
 * and his own position (abbreviated, with a tooltip; orange when he plays out of position). Warnings under the rows:
 * empty places, playing short, men out of position, no captain.
 */
public class TeamSheetEditor extends VisTable {

    /** A man (or "nobody") in a select box. */
    static final class Choice {
        final Long id;
        final String label;

        Choice(Long id, String label) {
            this.id = id;
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    /** POS-c: the name prefix of a slot's place label ({@code teamSheetSlotPlace0}), for the tests */
    public static final String SLOT_PLACE = "teamSheetSlotPlace";

    private Club club;
    private TeamSheet sheet;
    private boolean editable;
    private Runnable onChange;
    /** QOL-PLAYERLINK: when set, the names on a read-only sheet and in the reserves open the player's detail page */
    private com.rndmodgames.futtoboru.menu.MainMenuManager menu;

    public void setMenuManager(com.rndmodgames.futtoboru.menu.MainMenuManager menu) {
        this.menu = menu;
    }

    /** MATCH-05: the day whose laws the sheet is shown under (the penalty-kick picker from the 1891 laws); null: 1888 */
    private java.time.LocalDate lawsDate;

    /** MATCH-05: the game day, so the sheet shows the penalty-kick picker only when the laws have the kick. */
    public void setLawsDate(java.time.LocalDate lawsDate) {
        this.lawsDate = lawsDate;
    }

    /** MATCH-05: true when the sheet shows the penalty-kick row (tests). */
    boolean showsPenaltyTaker() {
        return com.rndmodgames.futtoboru.engine.simulation.PenaltyKicks.inForce(lawsDate, null);
    }

    /** CONT-12: the line saying the next match's competition allows no substitute (tests). */
    public static final String BENCH_RULE_NAME = "team-sheet-bench-rule";

    /** SUB-02: the match whose era read sizes the bench (the club's next match); null: the game day's read */
    private com.rndmodgames.futtoboru.data.Match benchMatch;

    /** SUB-02: the match whose rules decide whether the sheet names substitutes (the club's next match). */
    public void setBenchMatch(com.rndmodgames.futtoboru.data.Match benchMatch) {
        this.benchMatch = benchMatch;
    }

    /** TRF-06: the men of the club barred from {@link #benchMatch} by its competition's transfer deadline. */
    java.util.Set<Long> barred() {
        return game != null && benchMatch != null && club != null
                ? com.rndmodgames.futtoboru.engine.recruitment.TransferDeadline.barredIds(game, club, benchMatch)
                : java.util.Collections.emptySet();
    }

    /** TRF-12: the why line of the last man the foreign rules refused for a place (shown once, then cleared). */
    private String foreignRefusal;

    /** TRF-12: the men of the club a residency rule keeps out of {@link #benchMatch}. */
    java.util.Set<Long> foreignBarred() {
        return game != null && benchMatch != null && club != null
                ? com.rndmodgames.futtoboru.engine.recruitment.ForeignSheet.barredIds(game, club, benchMatch)
                : java.util.Collections.emptySet();
    }

    /** TRF-12: the why line of a man the foreign rules keep out of the next match. */
    private String foreignLine(Player p) {
        return com.rndmodgames.futtoboru.engine.recruitment.ForeignSheet.whyLine(p, club, game, benchMatch);
    }

    /**
     * TRF-12: the editor's own check: puts {@code id} in place {@code slot}, unless the foreign rules refuse him
     * (residency, the sheet's limit of foreigners), when the place is left as it was and the why line is kept.
     *
     * @return true when the place was set
     */
    boolean pick(int slot, Long id) {
        Player p = id != null ? TeamSheets.squadById(club).get(id) : null;
        String why = game != null && benchMatch != null && p != null
                ? com.rndmodgames.futtoboru.engine.recruitment.ForeignSheet.refusal(sheet, club, game, benchMatch, slot,
                        p)
                : null;
        foreignRefusal = why;
        if (why != null) {
            return false;
        }
        sheet.setPlayerId(slot, id);
        return true;
    }

    /** TRF-12: the why line of the last refused pick, or null (tests). */
    String foreignRefusal() {
        return foreignRefusal;
    }

    /** TRF-06: the why line of a man barred from the next match by the transfer deadline. */
    private String barredLine(Player p) {
        return com.rndmodgames.futtoboru.engine.recruitment.TransferDeadline.whyLine(p,
                com.rndmodgames.futtoboru.engine.recruitment.TransferDeadline.deadlineOf(benchMatch, game));
    }

    /** SUB-02: men named on the bench under the rules of the day (0: no bench rows, every era before 1965). */
    int benchSize() {
        return com.rndmodgames.futtoboru.engine.team.Bench.size(benchMatch, game);
    }

    /** RES-01: a club's name by id (the second eleven's last opponent); null: names not shown */
    private java.util.function.Function<Long, String> clubNames;

    public void setClubNames(java.util.function.Function<Long, String> clubNames) {
        this.clubNames = clubNames;
    }

    /** RES-01b: the game whose trials the Second XI section shows; null: no trialist lines */
    private com.rndmodgames.futtoboru.system.SaveGame game;

    public void setGame(com.rndmodgames.futtoboru.system.SaveGame game) {
        this.game = game;
    }

    private com.rndmodgames.futtoboru.engine.random.RandomSource random;

    /** TB-09: the dice stream of the game, for the board's next-opponent overlay (null: the overlay says so) */
    public void setRandom(com.rndmodgames.futtoboru.engine.random.RandomSource random) {
        this.random = random;
        this.boardEdit = null;
    }

    /** FILLER-MARK: the game data whose made-up men get a mark; null: no marks */
    private com.rndmodgames.futtoboru.system.data.GameData gameData;

    public void setGameData(com.rndmodgames.futtoboru.system.data.GameData gameData) {
        this.gameData = gameData;
    }

    public TeamSheetEditor() {
        super(true);
    }

    /**
     * Shows {@code sheet} of {@code club}. Editing changes {@code sheet} itself (pass the club's standing sheet).
     *
     * @param onChange run after every edit (may be null)
     */
    public void show(Club club, TeamSheet sheet, boolean editable, Runnable onChange) {
        this.club = club;
        this.sheet = sheet;
        this.editable = editable;
        this.onChange = onChange;
        this.foreignRefusal = null;
        rebuild();
    }

    /** After an edit: rebuilt on the next frame, so the select box that fired is not torn down in its own event. */
    private void changed() {
        Runnable refresh = () -> {
            SecondEleven.dropFirstTeamMen(club); // RES-01: a man put in the first eleven leaves the second
            if (editable) { // TAC-04: the shape and style boxes edit the tactic in force
                com.rndmodgames.futtoboru.engine.tactics.TacticLibrary.followSheet(club, sheet,
                        game != null ? game.getGameDate() : null);
            }
            rebuild();
            if (onChange != null) {
                onChange.run();
            }
        };
        if (com.badlogic.gdx.Gdx.app != null) {
            com.badlogic.gdx.Gdx.app.postRunnable(refresh);
        } else {
            refresh.run();
        }
    }

    /** FIX-SHEET-AUTO: the actor name of the "picked by" line (tests) */
    public static final String PICKED_BY_NAME = "team-sheet-picked-by";

    /**
     * FIX-SHEET-AUTO: who picks the eleven ("Picked by your trainer for each match: change it if you wish") and the one
     * button that keeps the eleven as the player's, or hands it back to the club's selector.
     */
    private VisTable pickedByLine() {
        java.time.LocalDate day = benchMatch != null && benchMatch.getMatchDateTime() != null
                ? benchMatch.getMatchDateTime().toLocalDate()
                : game != null && game.getGameDate() != null ? game.getGameDate().toLocalDate() : null;
        TeamSheets.PickedBy by = TeamSheets.pickedBy(club, game, day);
        boolean committee = com.rndmodgames.futtoboru.engine.committee.CommitteeSelection.committeeSelects(game, club,
                day);
        VisTable line = new VisTable(true);
        line.setName(PICKED_BY_NAME);
        VisLabel text = new WrapLabel(LanguageModLoader.getValue(by == TeamSheets.PickedBy.PLAYER ? "team_sheet_picked_you"
                : by == TeamSheets.PickedBy.COMMITTEE ? "team_sheet_picked_committee" : "team_sheet_picked_trainer"));
        text.setWrap(true);
        text.setColor(UiTheme.color("text.secondary"));
        line.add(text).left().width(UiTheme.size("text.wrap.narrow")).minWidth(WrapLabel.narrowest()).row();
        VisTextButton toggle = new VisTextButton(LanguageModLoader.getValue(by != TeamSheets.PickedBy.PLAYER
                ? "team_sheet_keep_eleven"
                : committee ? "team_sheet_hand_back_committee" : "team_sheet_hand_back_trainer"));
        UiTooltips.tip(toggle, by != TeamSheets.PickedBy.PLAYER ? "tip_team_sheet_keep_eleven" : "tip_team_sheet_hand_back");
        toggle.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (TeamSheets.pickedBy(club, game, day) == TeamSheets.PickedBy.PLAYER) {
                    TeamSheets.autoPick(club, game, benchMatch);
                    sheet = TeamSheets.standing(club);
                } else {
                    sheet.markPickedByHand();
                }
                TeamSheetEditor.this.changed();
            }
        });
        line.add(toggle).left();
        return line;
    }

    /** TB-10: the actor name of the board on the team sheet (tests) */
    public static final String BOARD_NAME = "team-sheet-board";
    private com.rndmodgames.futtoboru.ui.TacticBoardPanel boardPanel;
    private com.rndmodgames.futtoboru.tables.tactics.TacticBoardEdit boardEdit;

    /** TB-10: the shared board (TB-01..05) over the sheet; its undo outlives a rebuild, like on the tactics screen */
    private void addBoard() {
        if (boardEdit == null || !boardEdit.isFor(club, game)) {
            boardEdit = new com.rndmodgames.futtoboru.tables.tactics.TacticBoardEdit(club, () -> sheet,
                    () -> sheet.getTactic(), game, TeamSheets.isManaged(club, game)).withRandom(random);
        }
        com.rndmodgames.futtoboru.ui.TacticBoardPanel old = boardPanel;
        boolean hadFocus = boardHadFocus;
        boardPanel = new com.rndmodgames.futtoboru.ui.TacticBoardPanel(boardEdit, this::changed);
        if (old != null) {
            boardPanel.adopt(old);
        }
        VisTable wrap = new VisTable();
        wrap.setName(BOARD_NAME);
        wrap.add(boardPanel).left();
        VisTable into = stack != null ? stack : this;
        into.add(wrap).left().colspan(2).padBottom(UiTheme.space("sm")).row();
        if (hadFocus && getStage() != null) {
            getStage().setKeyboardFocus(boardPanel);
        }
    }

    /** RES-03b: where the board and the cards go while the wide layout holds them in one column beside the opponent */
    private VisTable stack;

    /** RES-03b: the next opponent beside the pitch (from 1600 design px): shape and style, form, the men to fear and out */
    private VisTable opponentCard() {
        if (!com.rndmodgames.futtoboru.ui.UiScale.isWide() || !editable || benchMatch == null || game == null
                || random == null || club == null) {
            return null;
        }
        boolean home = club.getId() != null && club.getId().equals(benchMatch.getHomeClubId());
        Long otherId = home ? benchMatch.getAwayClubId() : benchMatch.getHomeClubId();
        Club other = otherId != null ? game.getClubById(otherId) : null;
        if (other == null) {
            return null;
        }
        TeamSheet theirs = TeamSheets.preview(benchMatch, other, !home, game, random);
        com.rndmodgames.futtoboru.tables.match.preview.OppositionData.Card c =
                com.rndmodgames.futtoboru.tables.match.preview.OppositionData.of(
                        com.rndmodgames.futtoboru.engine.recruitment.ClubJudges.of(game, club, random), benchMatch, other,
                        theirs, id -> {
                            Club x = game.getClubById(id);
                            return x != null ? x.getName() : null;
                        }, p -> com.rndmodgames.futtoboru.engine.fans.FanMeter.tierOf(p, other),
                        com.rndmodgames.futtoboru.engine.team.RivalView.scouted(game, club, other,
                                benchMatch.getMatchDateTime()));
        VisTable card = com.rndmodgames.futtoboru.tables.club.Cards.card();
        card.setName(OPPONENT_NAME);
        card.add(com.rndmodgames.futtoboru.tables.club.Cards.heading(
                LanguageModLoader.format("opp_title", c.clubName()), "subheading")).left().row();
        float w = UiTheme.size("text.wrap.narrow");
        if (c.shape() != null) {
            card.add(com.rndmodgames.futtoboru.tables.club.Cards.prose(LanguageModLoader.format("opp_shape_style",
                    com.rndmodgames.futtoboru.tables.match.preview.MatchHub.shapeWord(c.shape()),
                    LanguageModLoader.getValue(c.style().labelKey())), "text.primary")).left().width(w)
                    .minWidth(WrapLabel.narrowest()).row();
        }
        oppSection(card, "opp_form", w, c.form(), c.results());
        oppSection(card, "opp_fear", w, null, c.toFear());
        oppSection(card, "opp_out", w, null, c.out());
        return card;
    }

    /** the actor name of the opponent card (tests) */
    public static final String OPPONENT_NAME = "team-sheet-opponent";
    /** RES-04b: the actor name of our own side's card (from a 2000 px stage, beside the opponent's) */
    public static final String OURS_NAME = "team-sheet-ours";

    /** RES-04b: our side as the committee's sheet reads today (shape and style, form, results, men out) */
    private VisTable oursCard() {
        if (com.rndmodgames.futtoboru.ui.UiScale.logicalWidth() < 2000 || !editable || benchMatch == null || game == null
                || random == null || club == null || sheet == null) {
            return null;
        }
        com.rndmodgames.futtoboru.tables.match.preview.OppositionData.Card c =
                com.rndmodgames.futtoboru.tables.match.preview.OppositionData.of(
                        com.rndmodgames.futtoboru.engine.recruitment.ClubJudges.of(game, club, random), benchMatch, club,
                        sheet, id -> {
                            Club x = game.getClubById(id);
                            return x != null ? x.getName() : null;
                        }, p -> com.rndmodgames.futtoboru.engine.fans.FanMeter.tierOf(p, club));
        VisTable card = com.rndmodgames.futtoboru.tables.club.Cards.card();
        card.setName(OURS_NAME);
        card.add(com.rndmodgames.futtoboru.tables.club.Cards.heading(
                LanguageModLoader.format("team_sheet_ours_title", c.clubName()), "subheading")).left().row();
        float w = UiTheme.size("text.wrap.narrow");
        if (c.shape() != null) {
            card.add(com.rndmodgames.futtoboru.tables.club.Cards.prose(LanguageModLoader.format("team_sheet_ours_shape",
                    com.rndmodgames.futtoboru.tables.match.preview.MatchHub.shapeWord(c.shape()),
                    LanguageModLoader.getValue(c.style().labelKey())), "text.primary")).left().width(w)
                    .minWidth(WrapLabel.narrowest()).row();
        }
        oppSection(card, "opp_form", w, c.form(), c.results());
        oppSection(card, "opp_out", w, null, c.out());
        return card;
    }

    private static void oppSection(VisTable card, String headKey, float w,
            com.rndmodgames.futtoboru.tables.match.preview.OppositionData.Text first,
            List<com.rndmodgames.futtoboru.tables.match.preview.OppositionData.Text> more) {
        VisLabel head = new WrapLabel(LanguageModLoader.getValue(headKey));
        head.setColor(UiTheme.color("text.heading"));
        card.add(head).left().padTop(UiTheme.space("sm")).row();
        if (first != null) {
            card.add(com.rndmodgames.futtoboru.tables.club.Cards.prose(
                    com.rndmodgames.futtoboru.tables.match.preview.OppositionData.render(first), "text.primary"))
                    .left().width(w).minWidth(WrapLabel.narrowest()).row();
        }
        for (com.rndmodgames.futtoboru.tables.match.preview.OppositionData.Text t : more) {
            card.add(com.rndmodgames.futtoboru.tables.club.Cards.prose(
                    com.rndmodgames.futtoboru.tables.match.preview.OppositionData.render(t), "text.secondary"))
                    .left().width(w).minWidth(WrapLabel.narrowest()).row();
        }
    }

    private void rebuild() {
        build();
        UiFit.fit(this); // QOL2-U2: the columns shrink to the viewport (the tactics card was cut on the right)
    }

    /** TB-10: the board held the keyboard before this rebuild (read before clearChildren takes it off the stage) */
    private boolean boardHadFocus;

    private void build() {
        boardHadFocus = boardPanel != null && getStage() != null && getStage().getKeyboardFocus() == boardPanel;
        clearChildren();
        top().left();
        if (club == null || sheet == null) {
            add(new WrapLabel(LanguageModLoader.getValue("no_registered_players_at_club"))).left();
            return;
        }
        Map<Long, Player> squad = TeamSheets.squadById(club);
        addPrimary(); // UXP-22
        VisTable opponent = opponentCard(); // RES-03b
        stack = opponent != null ? new VisTable(true) : null;
        if (stack != null) {
            stack.top().left();
        }
        VisTable into = null;

        // U-20: two columns of cards: the eleven and then the reserves (the squad men not on the sheet) on the left;
        // shape, style and captain with the warnings on the right
        VisTable tactics = card("team_sheet_tactics_heading");
        VisTable head = new VisTable(true);
        head.add(UiTooltips.tip(new WrapLabel(LanguageModLoader.getValue("team_sheet_shape")),
                sheet.getShape().tipKey())).left().width(UiTheme.size("col.number"));
        head.add(editable ? shapeBox() : UiTooltips.tip(new WrapLabel(sheet.getShape().label()),
                sheet.getShape().tipKey())).left().width(UiTheme.size("col.wide"));
        head.row();
        head.add(UiTooltips.tip(new WrapLabel(LanguageModLoader.getValue("team_sheet_style")),
                sheet.getStyle().tipKey())).left().width(UiTheme.size("col.number"));
        head.add(editable ? styleBox() : UiTooltips.tip(new WrapLabel(LanguageModLoader.getValue(
                sheet.getStyle().labelKey())), sheet.getStyle().tipKey())).left().width(UiTheme.size("col.wide"));
        head.row();
        head.add(new WrapLabel(LanguageModLoader.getValue("team_sheet_captain"))).left().width(UiTheme.size("col.number"));
        Player captain = sheet.getCaptainId() != null ? squad.get(sheet.getCaptainId()) : null;
        head.add(editable ? captainBox(squad) : new WrapLabel(captain != null ? name(captain) : "-")).left()
                .width(UiTheme.size("col.wide"));
        head.row();
        // MATCH-05: the penalty man, only under laws that have the kick
        if (showsPenaltyTaker()) {
            head.add(UiTooltips.tip(new WrapLabel(LanguageModLoader.getValue("team_sheet_penalty_taker")),
                    "tip_team_sheet_penalty_taker")).left().width(UiTheme.size("col.number"));
            Player taker = com.rndmodgames.futtoboru.engine.simulation.PenaltyKicks.taker(sheet, squad);
            head.add(editable ? penaltyBox(squad) : new WrapLabel(taker != null ? name(taker) : "-")).left()
                    .width(UiTheme.size("col.wide"));
            head.row();
        }
        // SUB-02: the bench, only when the rules of the day name substitutes (none before 1965)
        VisTable bench = BenchSlots.rows(club, sheet, benchSize(),
                com.rndmodgames.futtoboru.engine.team.Bench.reason(benchMatch, game), editable, this::changed);
        if (bench != null) {
            head.add(bench).left().colspan(2);
            head.row();
        } else {
            // CONT-12: the next match's competition allows no substitute by its own rules: say so where the bench is
            String why = com.rndmodgames.futtoboru.engine.team.Bench.competitionWhy(benchMatch, game);
            if (why != null && benchMatch != null) {
                VisLabel line = new WrapLabel(why);
                line.setName(BENCH_RULE_NAME);
                line.setWrap(true);
                line.setColor(UiTheme.color("text.secondary"));
                head.add(line).left().growX().colspan(2);
                head.row();
            }
        }
        // XI-ROTATE: how the committee fills the eleven (the man he moves in afterwards stays); editable club only
        if (editable) {
            head.add(UiTooltips.tip(new WrapLabel(LanguageModLoader.getValue("team_sheet_fill_by")),
                    "tip_team_sheet_fill_by")).left().width(UiTheme.size("col.number"));
            head.add(modeBox()).left().width(UiTheme.size("col.wide"));
            head.row();
        }
        tactics.add(head).left();
        tactics.row();
        if (editable) {
            tactics.add(tacticLine()).left().padTop(UiTheme.space("xs"));
            tactics.row();
        }
        if (editable) {
            VisTextButton auto = new VisTextButton(LanguageModLoader.getValue("team_sheet_auto_pick"));
            UiTooltips.tip(auto, "tip_team_sheet_auto_pick");
            auto.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    TeamSheets.autoPick(club, game, benchMatch);
                    sheet = TeamSheets.standing(club);
                    TeamSheetEditor.this.changed();
                }
            });
            // SHEET-01: the committee's search and a one-press repeat, each shown before it is accepted
            VisTextButton best = new VisTextButton(LanguageModLoader.getValue("team_sheet_best"));
            UiTooltips.tip(best, "tip_team_sheet_best");
            best.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    askBest();
                }
            });
            VisTextButton same = new VisTextButton(LanguageModLoader.getValue("team_sheet_same_eleven"));
            UiTooltips.tip(same, "tip_team_sheet_same_eleven");
            same.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    askSameEleven();
                }
            });
            // TEST-01: one under the other (in a row they pushed the right column past a 1280x720 window)
            VisTable helpers = new VisTable(true);
            helpers.add(auto).left().growX().row();
            helpers.add(best).left().growX().row();
            helpers.add(same).left().growX();
            tactics.add(helpers).left().padTop(UiTheme.space("xs"));
            tactics.row();
            if (club.getTeamSheet() == sheet) {
                tactics.add(pickedByLine()).left().padTop(UiTheme.space("xs"));
                tactics.row();
            }
        }

        // warnings, under the controls they are about
        TeamSheets.Check check = TeamSheets.check(sheet, club, game, benchMatch);
        VisTable warnings = new VisTable(true);
        // BUG-02: a man on the sheet who cannot play is named first, with why
        for (TeamSheets.Unavailable u : check.unavailable()) {
            // TRF-06: a man signed after the deadline gets the rule's own why line
            warning(warnings, u.reason() == Availability.Reason.DEADLINE ? barredLine(u.player())
                    : u.reason() == Availability.Reason.FOREIGN ? foreignLine(u.player()) // TRF-12
                    : unavailableLine(u.player(), u.reason()), "state.critical");
        }
        if (foreignRefusal != null) { // TRF-12: the man the rules refused for a place, with why
            warning(warnings, foreignRefusal, "state.critical");
        }
        if (check.playsShort()) {
            warning(warnings, LanguageModLoader.format("team_sheet_short", check.fitMen()), "state.critical");
        } else if (check.hasEmptyPlaces()) {
            warning(warnings, LanguageModLoader.format("team_sheet_empty_places", check.filled()), "state.warning");
        }
        if (!check.outOfPosition().isEmpty()) {
            warning(warnings, LanguageModLoader.format("team_sheet_out_of_position_count",
                    check.outOfPosition().size()), "state.warning");
        }
        if (editable && check.noCaptain()) {
            warning(warnings, LanguageModLoader.getValue("team_sheet_no_captain"), "state.warning");
        }
        if (warnings.hasChildren()) {
            tactics.add(warnings).left().padTop(UiTheme.space("xs"));
            tactics.row();
        }
        if (editable) { // UXP-22: every man who cannot play, on the sheet or not, with his reason
            tactics.add(outList(squad)).left().padTop(UiTheme.space("xs"));
            tactics.row();
        }
        // TAC-06: how well the club knows the tactic in force (words and stars, each layer on hover; no effect yet)
        if (game != null) {
            tactics.add(new FamiliarityLine(game, club, sheet.getTactic())).left().padTop(UiTheme.space("xs"));
            tactics.row();
        }
        // TAC-07: how well these men know each other in these places (words and stars; no effect on results yet)
        if (game != null) {
            tactics.add(new UnderstandingCard(game, club, sheet)).left().padTop(UiTheme.space("xs"));
            tactics.row();
            // TAC-10: the record of each system the club has played
            VisTextButton ledger = new VisTextButton(LanguageModLoader.getValue("ledger_open"));
            ledger.setName("ledgerOpen");
            UiTooltips.tip(ledger, "tip_ledger_open");
            ledger.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    openLedger();
                }
            });
            tactics.add(ledger).left().padTop(UiTheme.space("xs"));
            tactics.row();
        }

        // the places
        VisTable eleven = card("team_sheet_selected_heading");
        VisTable places = new VisTable(true);
        places.add(new WrapLabel(LanguageModLoader.getValue("team_sheet_place"))).left().width(UiTheme.size("col.long"));
        places.add(new WrapLabel(LanguageModLoader.getValue("team_sheet_man"))).left().width(UiTheme.size("col.wide"));
        places.add(UiTooltips.header("team_sheet_pos", "tip_team_sheet_pos")).left().width(UiTheme.size("col.short"));
        places.add(UiTooltips.header("team_sheet_condition", "tip_team_sheet_condition")).left()
                .width(UiTheme.size("col.number"));
        places.add(UiTooltips.header("team_sheet_spirits", "tip_team_sheet_spirits")).left()
                .width(UiTheme.size("col.value"));
        places.add(UiTooltips.header("team_sheet_captain_mark", "tip_team_sheet_captain_mark")).left()
                .width(UiTheme.size("col.short"));
        places.row();
        // POS-c: the shape's places in the day's words for the club's country (CB, RB... in a modern era)
        java.util.List<com.rndmodgames.futtoboru.engine.positions.Place> slotPlaces = slotPlaces(sheet.getShape(),
                countryOfClub(), lawsDay());
        for (int s = 0; s < TeamShape.SLOTS; s++) {
            Position slot = sheet.position(s);
            Player p = sheet.getPlayerId(s) != null ? squad.get(sheet.getPlayerId(s)) : null;
            VisLabel slotLabel = new WrapLabel(LanguageModLoader.getValue(slotPlaces.get(s).labelKey(lawsDay())));
            slotLabel.setName(SLOT_PLACE + s);
            places.add(slotLabel).left(); // TAC65-04

            if (editable) {
                places.add(manBox(s, squad)).left().width(UiTheme.size("col.wide"));
            } else {
                VisLabel man = p != null ? com.rndmodgames.futtoboru.tables.widgets.PlayerLink.to(menu, p, name(p))
                        : new WrapLabel("-");
                if (p == null) {
                    man.setColor(UiTheme.color("text.muted"));
                }
                places.add(man).left();
            }
            places.add(ownPosition(p, slot)).left();
            places.add(condition(p)).left();
            places.add(spirits(p)).left();
            boolean isCaptain = p != null && p.getId().equals(sheet.getCaptainId());
            places.add(isCaptain ? UiTooltips.tip(new WrapLabel(LanguageModLoader.getValue("team_sheet_captain_mark")),
                    "tip_team_sheet_captain_mark") : new WrapLabel("")).left();
            places.add(barredMark(p)).left();
            if (p != null && com.rndmodgames.futtoboru.ui.FillerMark.shows(gameData, p.getPerson())) { // FILLER-MARK
                places.add(com.rndmodgames.futtoboru.ui.FillerMark.mark()).left();
            }
            places.row();
        }
        eleven.add(places).left();

        // the reserves: every squad man not on the sheet, by position then name
        VisTable reserves = card("team_sheet_reserves_heading");
        java.util.Set<Long> picked = new java.util.HashSet<>();
        for (int s = 0; s < TeamShape.SLOTS; s++) {
            if (sheet.getPlayerId(s) != null) {
                picked.add(sheet.getPlayerId(s));
            }
        }
        List<Player> rest = new ArrayList<>();
        for (Player p : squad.values()) {
            if (!picked.contains(p.getId())) {
                rest.add(p);
            }
        }
        rest.sort(Comparator.comparing((Player p) -> p.getPosition() == null ? Integer.MAX_VALUE
                : p.getPosition().displayOrder()).thenComparing(TeamSheetEditor::name).thenComparing(Player::getId));
        VisTable restRows = new VisTable(true);
        for (Player p : rest) {
            restRows.add(com.rndmodgames.futtoboru.ui.FillerMark.beside( // FILLER-MARK
                    com.rndmodgames.futtoboru.tables.widgets.PlayerLink.to(menu, p, name(p)), gameData, p.getPerson()))
                    .left().width(UiTheme.size("col.wide"));
            restRows.add(ownPosition(p, null)).left().width(UiTheme.size("col.short"));
            restRows.add(condition(p)).left().minWidth(UiTheme.size("col.number"));
            restRows.add(spirits(p)).left().minWidth(UiTheme.size("col.value"));
            restRows.row();
        }
        if (rest.isEmpty()) {
            VisLabel none = new WrapLabel("-");
            none.setColor(UiTheme.color("text.muted"));
            restRows.add(none).left();
        }
        reserves.add(restRows).left();

        // TEST-01: the eleven with the reserves under it on the left, shape, style and captain on the right (the
        // reserves beside the tactics ran 160 px past a 1280x720 window)
        VisTable main = new VisTable(true);
        main.add(eleven).growX().top().left();
        main.row();
        main.add(reserves).growX().top().left().padTop(UiTheme.space("sm"));
        // TB-10: the graphical board on top of the sheet (drag the men; the rows below follow every move)
        if (editable) {
            addBoard();
        }
        // FIX-FITPANE: the tactics move under the eleven when the panel is too narrow for both (960x540)
        into = stack != null ? stack : this;
        into.add(new com.rndmodgames.futtoboru.ui.SideBySide(main, tactics, UiTheme.space("sm"), 0, false)).top().left()
                .colspan(2);
        // RES-01: the second eleven of the player's club, picked by the committee unless he takes it over. Its table
        // is ~850 px wide, so it sits under both columns (beside the tactics it pushed them past a 1280x720 window)
        if (editable) {
            into.row();
            into.add(new SecondElevenCard(club, lawsDate, clubNames, () -> {
                sheet = TeamSheets.standing(club);
                rebuild();
                if (onChange != null) {
                    onChange.run();
                }
            }).withGame(game)).colspan(2).top().left().padTop(UiTheme.space("sm"));
            // XI2-FR: friendlies for the second eleven (arrange, cancel, how the reserves looked)
            if (game != null && game.getGameDate() != null) {
                into.row();
                into.add(new ReserveFriendliesCard(game, club)).colspan(2).top().left().padTop(UiTheme.space("sm"));
            }
        }
        if (stack != null) { // RES-03b: the pitch and the cards in one column, the next opponent beside them
            VisTable ours = oursCard(); // RES-04b: at 1440p our side's card stands beside the opponent's
            Actor beside = opponent;
            if (ours != null) {
                VisTable both = new VisTable(true);
                both.top().left();
                both.add(opponent).top().left();
                both.add(ours).top().left();
                beside = both;
            }
            add(new com.rndmodgames.futtoboru.ui.SideBySide(stack, beside, UiTheme.space("md"), 0, false)).top().left()
                    .colspan(2);
        }
    }

    /** UXP-22: actor names of the primary action, its why line, the opponent link and the list of men out (tests) */
    public static final String PRIMARY_NAME = "team-sheet-primary";
    public static final String PRIMARY_WHY_NAME = "team-sheet-primary-why";
    public static final String OPPONENT_LINK_NAME = "team-sheet-opponent-link";
    public static final String OUT_LIST_NAME = "team-sheet-out";

    /** UXP-22: the club's next match, the one the sheet is for (null: none fixed) */
    Club nextOpponent() {
        if (benchMatch == null || club == null || game == null) {
            return null;
        }
        boolean home = club.getId() != null && club.getId().equals(benchMatch.getHomeClubId());
        Long otherId = home ? benchMatch.getAwayClubId() : benchMatch.getHomeClubId();
        return otherId != null ? game.getClubById(otherId) : null;
    }

    /**
     * UXP-22: "Name the eleven for Everton (away), Sat 7 Sep", the committee's best eleven offered with Accept / Cancel,
     * the opponent as a link and a why line saying what the sheet lacks today. Shown for the player's own club.
     */
    private void addPrimary() {
        if (!editable || club == null || sheet == null) {
            return;
        }
        VisTable bar = new VisTable(true);
        bar.setName(PRIMARY_NAME + "-bar");
        Club other = nextOpponent();
        String why;
        if (benchMatch == null || other == null) {
            why = LanguageModLoader.getValue("uxp22_sheet_why_no_match");
        } else {
            boolean home = club.getId().equals(benchMatch.getHomeClubId());
            String date = benchMatch.getMatchDateTime() != null ? GameFormat.mediumDate(benchMatch.getMatchDateTime().toLocalDate()) : "-";
            VisTextButton primary = new VisTextButton(LanguageModLoader.format(
                    home ? "uxp22_sheet_primary_home" : "uxp22_sheet_primary_away", other.getName(), date),
                    com.rndmodgames.futtoboru.tables.competitions.CompetitionUi.PRIMARY);
            primary.setName(PRIMARY_NAME);
            UiTooltips.tip(primary, "tip_uxp22_sheet_primary");
            primary.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    askBest();
                }
            });
            bar.add(primary).left();
            VisLabel link = com.rndmodgames.futtoboru.tables.widgets.EntityLink.toClub(menu, other, other.getName());
            link.setName(OPPONENT_LINK_NAME);
            bar.add(link).left().padLeft(UiTheme.space("sm"));
            TeamSheets.Check check = TeamSheets.check(sheet, club, game, benchMatch);
            if (check.playsShort()) {
                why = LanguageModLoader.format("uxp22_sheet_why_short", check.fitMen());
            } else if (!check.unavailable().isEmpty()) {
                why = LanguageModLoader.format("uxp22_sheet_why_out", check.unavailable().size());
            } else if (check.hasEmptyPlaces()) {
                why = LanguageModLoader.format("uxp22_sheet_why_empty", TeamShape.SLOTS - check.filled());
            } else {
                why = LanguageModLoader.getValue("uxp22_sheet_why_ready");
            }
        }
        if (bar.hasChildren()) {
            add(bar).left().colspan(2).row();
        }
        VisLabel line = new WrapLabel(why);
        line.setName(PRIMARY_WHY_NAME);
        line.setWrap(true);
        line.setColor(UiTheme.color("text.secondary"));
        add(line).left().colspan(2).width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest())
                .padBottom(UiTheme.space("sm")).row();
    }

    /** UXP-22: the date a man is out until, by his reason, or null */
    static java.time.LocalDateTime outUntil(Player p, Availability.Reason reason) {
        switch (reason) {
            case UNREGISTERED:
                return p.getRegistrationDue();
            case SUSPENDED:
                return p.getSuspendedUntil();
            case FA_SUSPENDED:
                return p.getFaBanUntil();
            case AWAY:
                return p.getAwayUntil();
            case INJURED:
                return p.getInjury() != null ? p.getInjury().getUntil() : null;
            default:
                return null;
        }
    }

    /** UXP-22: the reason a man cannot play the next match as a line ("Awaiting registration, until 31 Aug") */
    private String outReason(Player p, Availability.Reason reason) {
        if (reason == Availability.Reason.AVAILABLE) {
            return barred().contains(p.getId()) ? barredLine(p) : foreignLine(p);
        }
        String word = LanguageModLoader.getValue(reason.labelKey());
        java.time.LocalDateTime until = outUntil(p, reason);
        return until != null ? LanguageModLoader.format("uxp22_sheet_out_until", word, GameFormat.mediumDate(until.toLocalDate()))
                : word;
    }

    /** UXP-22: each man of the squad who cannot play (unfit, suspended, unregistered, away, barred), each with why */
    private VisTable outList(Map<Long, Player> squad) {
        VisTable card = card("uxp22_sheet_out_heading");
        card.setName(OUT_LIST_NAME);
        VisTable rows = new VisTable(true);
        java.util.Set<Long> barred = barred();
        java.util.Set<Long> foreign = foreignBarred();
        int n = 0;
        for (Player p : squad.values()) {
            Availability.Reason reason = TeamSheets.reasonOut(p);
            boolean deadline = reason == Availability.Reason.AVAILABLE && barred.contains(p.getId());
            boolean abroad = reason == Availability.Reason.AVAILABLE && !deadline && foreign.contains(p.getId());
            if (reason == Availability.Reason.AVAILABLE && !deadline && !abroad) {
                continue;
            }
            rows.add(com.rndmodgames.futtoboru.tables.widgets.PlayerLink.to(menu, p, name(p))).left()
                    .width(UiTheme.size("col.wide"));
            VisLabel why = new WrapLabel(outReason(p, reason));
            why.setWrap(true);
            why.setColor(UiTheme.color("state.critical"));
            rows.add(why).left().width(UiTheme.size("col.xwide")).row();
            n++;
        }
        if (n == 0) {
            VisLabel none = new WrapLabel(LanguageModLoader.getValue("uxp22_sheet_out_none"));
            none.setColor(UiTheme.color("text.secondary"));
            rows.add(none).left();
        }
        card.add(rows).left();
        return card;
    }

    /** SHEET-01: "Best shape and style": what it would change, then Accept / Cancel. */
    private void askBest() {
        TeamSheet suggestion = TeamSheets.bestSuggestion(club, game, benchMatch);
        TeamSheets.Change change = TeamSheets.change(sheet, suggestion, club);
        if (change.none()) {
            info(LanguageModLoader.getValue("team_sheet_best_title"), LanguageModLoader.getValue("team_sheet_best_none"));
            return;
        }
        ask(LanguageModLoader.getValue("team_sheet_best_title"), describe(change), suggestion);
    }

    /** SHEET-01: "Same eleven as last match": the men it skips and why, then Accept / Cancel. */
    private void askSameEleven() {
        TeamSheets.SameEleven same = TeamSheets.sameEleven(club);
        if (same.sheet() == null) {
            info(LanguageModLoader.getValue("team_sheet_same_eleven"),
                    LanguageModLoader.getValue("team_sheet_same_eleven_none"));
            return;
        }
        ask(LanguageModLoader.getValue("team_sheet_same_eleven"), describe(same), same.sheet());
    }

    private void ask(String title, String text, TeamSheet proposal) {
        if (getStage() == null) {
            return;
        }
        UiDialogs.confirm(getStage(), title, text,
                new String[] { LanguageModLoader.getValue("team_sheet_accept"), LanguageModLoader.getValue("cancel") },
                new Boolean[] { Boolean.TRUE, Boolean.FALSE }, Boolean.FALSE, yes -> {
                    if (Boolean.TRUE.equals(yes)) {
                        sheet = TeamSheets.accept(club, proposal);
                        changed();
                    }
                });
    }

    /** TAC-10: the club's tactics ledger in a window of its own. */
    private void openLedger() {
        if (getStage() == null || game == null) {
            return;
        }
        com.kotcrab.vis.ui.widget.VisDialog dialog = new com.kotcrab.vis.ui.widget.VisDialog(
                LanguageModLoader.getValue("ledger_heading"));
        dialog.setModal(true);
        float width = Math.min(960, getStage().getWidth() - 40);
        float height = Math.min(620, getStage().getHeight() - 120);
        dialog.getContentTable().add(com.rndmodgames.futtoboru.ui.UiScroll.vertical(new TacticLedgerView(game, club)))
                .width(width).height(height);
        dialog.button(LanguageModLoader.getValue("ledger_close"));
        UiDialogs.show(getStage(), dialog);
    }

    private void info(String title, String text) {
        if (getStage() != null) {
            UiDialogs.info(getStage(), title, text);
        }
    }

    /** SHEET-01: "Shape: 2-3-5 to 2-2-6", style, "In: A, B", "Out: C, D", "2 men change places", one per line. */
    static String describe(TeamSheets.Change c) {
        List<String> lines = new ArrayList<>();
        if (c.shapeChanges()) {
            lines.add(LanguageModLoader.format("team_sheet_best_shape", c.shapeFrom().label(), c.shapeTo().label()));
        }
        if (c.styleChanges()) {
            lines.add(LanguageModLoader.format("team_sheet_best_style",
                    LanguageModLoader.getValue(c.styleFrom().labelKey()),
                    LanguageModLoader.getValue(c.styleTo().labelKey())));
        }
        if (!c.in().isEmpty()) {
            lines.add(LanguageModLoader.format("team_sheet_best_in", names(c.in())));
        }
        if (!c.out().isEmpty()) {
            lines.add(LanguageModLoader.format("team_sheet_best_out", names(c.out())));
        }
        if (c.moved() > 0) {
            lines.add(LanguageModLoader.format("team_sheet_best_moved", c.moved()));
        }
        return String.join("\n", lines);
    }

    /** SHEET-01: "The eleven of 12 Jan 1889." then one line per man left out, with why. */
    static String describe(TeamSheets.SameEleven same) {
        List<String> lines = new ArrayList<>();
        lines.add(LanguageModLoader.format("team_sheet_same_eleven_text",
                GameFormat.mediumDate(same.matchDay().toLocalDate())));
        int gone = 0;
        for (TeamSheets.Unavailable u : same.skipped()) {
            if (u.player() == null) {
                gone++;
            } else {
                lines.add(LanguageModLoader.format("team_sheet_same_eleven_skipped", name(u.player()),
                        LanguageModLoader.getValue(u.reason().labelKey())));
            }
        }
        if (gone > 0) {
            lines.add(LanguageModLoader.format("team_sheet_same_eleven_left", gone));
        }
        return String.join("\n", lines);
    }

    private static String names(List<Player> men) {
        List<String> out = new ArrayList<>();
        for (Player p : men) {
            out.add(name(p));
        }
        return String.join(", ", out);
    }

    /** a card: the old dark box (the in-game dress rims it), a heading and a hairline */
    private static VisTable card(String headingKey) {
        VisTable card = new VisTable(true);
        card.setBackground("button");
        card.pad(UiTheme.space("sm"));
        card.top().left();
        VisLabel heading = new WrapLabel(LanguageModLoader.getValue(headingKey));
        heading.setFontScale(UiTheme.fontScale("subheading"));
        heading.setColor(UiTheme.color("text.heading"));
        card.add(heading).left().growX();
        card.row();
        card.addSeparator();
        return card;
    }

    private static void warning(VisTable table, String text, String colour) {
        VisLabel label = new WrapLabel(text);
        label.setColor(UiTheme.color(colour));
        label.setWrap(true);
        table.add(label).left().width(UiTheme.size("col.xwide"));
        table.row();
    }

    /** BUG-02: "Tom Smith cannot play (Injured): ..." */
    static String unavailableLine(Player p, Availability.Reason reason) {
        return LanguageModLoader.format("team_sheet_unavailable", name(p),
                LanguageModLoader.getValue(reason.labelKey()));
    }

    /** TRF-06: {@link #unavailableMark}, also for a man the transfer deadline bars from the next match. */
    private Actor barredMark(Player p) {
        if (p != null && TeamSheets.isAvailable(p) && barred().contains(p.getId())) {
            VisLabel mark = new WrapLabel(LanguageModLoader.getValue("team_sheet_unavailable_mark"));
            mark.setName("trf06-barred-mark");
            mark.setColor(UiTheme.color("state.critical"));
            UiTooltips.tipText(mark, barredLine(p));
            return mark;
        }
        if (p != null && TeamSheets.isAvailable(p) && foreignBarred().contains(p.getId())) { // TRF-12
            VisLabel mark = new WrapLabel(LanguageModLoader.getValue("team_sheet_unavailable_mark"));
            mark.setName("trf12-foreign-mark");
            mark.setColor(UiTheme.color("state.critical"));
            UiTooltips.tipText(mark, foreignLine(p));
            return mark;
        }
        return unavailableMark(p);
    }

    /** BUG-02: a red "Out" (with why in the tooltip) for a man on the sheet who cannot play, else nothing. */
    private static Actor unavailableMark(Player p) {
        if (p == null || TeamSheets.isAvailable(p)) {
            return new WrapLabel("");
        }
        VisLabel mark = new WrapLabel(LanguageModLoader.getValue("team_sheet_unavailable_mark"));
        mark.setColor(UiTheme.color("state.critical"));
        UiTooltips.tipText(mark, unavailableLine(p, TeamSheets.reasonOut(p)));
        return mark;
    }

    /** POS-c: the place of each slot of {@code shape} on {@code day} in {@code country} (the old words before). */
    public static java.util.List<com.rndmodgames.futtoboru.engine.positions.Place> slotPlaces(TeamShape shape,
            String country, java.time.LocalDate day) {
        return com.rndmodgames.futtoboru.engine.positions.PlaceWords.slots(shape.slots(), country, day);
    }

    private String countryOfClub() {
        return com.rndmodgames.futtoboru.engine.country.CountryContext.of(club);
    }

    /**
     * His own place (POS-c: the day's, for the club's country), abbreviated with a tooltip; orange (and saying so)
     * when it is not the slot's.
     */
    private Actor ownPosition(Player p, Position slot) {
        if (p == null || p.getPosition() == null) {
            return new WrapLabel("");
        }
        java.time.LocalDate day = lawsDay();
        VisLabel label = new WrapLabel(com.rndmodgames.futtoboru.engine.positions.PlaceWords.abbreviation(p, club, day));
        String own = com.rndmodgames.futtoboru.engine.positions.PlaceWords.name(p, club, day);
        if (slot != null && TeamRatings.outOfPosition(p, slot)) {
            label.setColor(UiTheme.color("state.warning"));
            UiTooltips.tipText(label, LanguageModLoader.format("team_sheet_out_of_position", own));
        } else {
            UiTooltips.tipText(label, own);
        }
        return label;
    }

    /**
     * PT-C02c: his condition in a word (the figure beside it when "Show figures" is on); tired orange, jaded red.
     * STARS-02 (D46): its stars beside the word, exact (the trainer sees his own men every day).
     */
    static Actor condition(Player p) {
        if (p == null) {
            return new WrapLabel("");
        }
        VisLabel label = new WrapLabel(conditionText(p, GameOptions.showFigures()));
        ConditionWords.Word word = ConditionWords.of(p);
        if (word == ConditionWords.Word.TIRED) {
            label.setColor(UiTheme.color("state.warning"));
        } else if (word == ConditionWords.Word.JADED) {
            label.setColor(UiTheme.color("state.critical"));
        }
        UiTooltips.tip(label, "tip_team_sheet_condition");
        return withStars(label, conditionStars(ConditionWords.conditionOf(p)));
    }

    /** STARS-02: a condition 0..100 as exact stars on its words' cuts ({@link ConditionWords#STAR_CUTS}) */
    public static PerceptionStars.Rating conditionStars(double condition) {
        return PerceptionStars.onScale(condition, ConditionWords.STAR_CUTS);
    }

    /**
     * MOR-01b: his spirits in a word (the figure beside it when "Show figures" is on); out of sorts orange, sulking red.
     * STARS-02 (D46): its stars beside the word, exact (the trainer's eye on his own men).
     */
    static Actor spirits(Player p) {
        if (p == null) {
            return new WrapLabel("");
        }
        double s = com.rndmodgames.futtoboru.engine.morale.Spirits.of(p);
        String key = SpiritsWords.key(s);
        String word = LanguageModLoader.getValue(key);
        VisLabel label = new WrapLabel(GameOptions.showFigures() ? word + " " + Math.round(s) : word);
        if (key.equals("spirits_out_of_sorts")) {
            label.setColor(UiTheme.color("state.warning"));
        } else if (key.equals("spirits_sulking")) {
            label.setColor(UiTheme.color("state.critical"));
        }
        UiTooltips.tip(label, "tip_team_sheet_spirits");
        return withStars(label, spiritsStars(s));
    }

    /** STARS-02: spirits 0..100 as exact stars on its words' cuts ({@link SpiritsWords#STAR_CUTS}) */
    public static PerceptionStars.Rating spiritsStars(double spirits) {
        return PerceptionStars.onScale(spirits, SpiritsWords.STAR_CUTS);
    }

    /**
     * STARS-02: a word with its stars under it (the stars' words on hover): stacked, so the sheet's rows keep their
     * width
     */
    private static VisTable withStars(VisLabel word, PerceptionStars.Rating rating) {
        VisTable cell = new VisTable();
        cell.add(word).left().row();
        cell.add(PerceptionCard.stars(rating)).left();
        return cell;
    }

    /** "Tired", or "Tired 62" with figures on */
    static String conditionText(Player p, boolean figures) {
        double c = ConditionWords.conditionOf(p);
        String word = LanguageModLoader.getValue(ConditionWords.of(c).key());
        return figures ? word + " " + ConditionWords.figure(c) : word;
    }

    /** {@code position_abbr_centre_forward} */
    public static String abbreviationKey(Position p) {
        return "position_abbr_" + p.name().toLowerCase(java.util.Locale.ROOT);
    }

    static String name(Player p) {
        if (p.getPerson() == null) {
            return String.valueOf(p.getId());
        }
        String first = p.getPerson().getName() == null ? "" : p.getPerson().getName();
        String last = p.getPerson().getLastname() == null ? "" : p.getPerson().getLastname();
        return (first + " " + last).trim();
    }

    /**
     * XI-ROTATE: the mode that fills the eleven. Choosing one fills a legal eleven at once (still hand-editable); the
     * box keeps the sheet's current mode selected so he sees how it last filled.
     */
    private VisSelectBox<SelectionMode> modeBox() {
        VisSelectBox<SelectionMode> box = new VisSelectBox<SelectionMode>() {
            @Override
            protected String toString(SelectionMode mode) {
                return LanguageModLoader.getValue(mode.labelKey());
            }
        };
        box.setName("selectionMode");
        box.setItems(SelectionMode.values());
        box.setSelected(sheet.getSelectionMode());
        UiTooltips.tip(box, sheet.getSelectionMode().tipKey());
        box.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                TeamSheets.applyMode(club, box.getSelected(), game, benchMatch);
                sheet = TeamSheets.standing(club);
                TeamSheetEditor.this.changed();
            }
        });
        return box;
    }

    /** Name of the button that opens the tactic sheet (TAC-04), for the headless tests. */
    public static final String TACTIC_SHEET_BUTTON = "team-sheet-tactic-sheet";

    /** TAC-04: the tactic in force by name, and the button to the tactic sheet (its settings, library and files). */
    private VisTable tacticLine() {
        VisTable line = new VisTable(true);
        com.rndmodgames.futtoboru.data.Tactic active = com.rndmodgames.futtoboru.engine.tactics.TacticLibrary
                .reconcile(club, sheet, game != null ? game.getGameDate() : null);
        String name = active.getName() != null ? active.getName() : LanguageModLoader.getValue("tac_default_name");
        line.add(new WrapLabel(LanguageModLoader.getValue("team_sheet_tactic"))).left()
                .width(UiTheme.size("col.number"));
        VisTextButton open = new VisTextButton(name);
        open.setName(TACTIC_SHEET_BUTTON);
        UiTooltips.tip(open, "tip_team_sheet_tactic");
        open.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (menu != null) {
                    menu.setActiveMainScreen(com.rndmodgames.futtoboru.menu.GameScreenId.TACTICS);
                }
            }
        });
        line.add(open).left().width(UiTheme.size("col.wide"));
        return line;
    }

    /** The day whose laws and words the sheet shows: the laws date given, else the game's date (null: none). */
    private java.time.LocalDate lawsDay() {
        return lawsDate != null ? lawsDate : game != null && game.getGameDate() != null
                ? game.getGameDate().toLocalDate() : null;
    }

    private VisSelectBox<TeamShape> shapeBox() {
        VisSelectBox<TeamShape> box = new VisSelectBox<TeamShape>() {
            @Override
            protected String toString(TeamShape shape) {
                return shape.label();
            }
        };
        // ERA-25: only the shapes the laws of the day allow (the W-M from 1926-27), and the sheet's own
        java.time.LocalDate shapeDay = lawsDay();
        box.setItems(com.rndmodgames.futtoboru.engine.tactics.TacticEra.shapesOffered(
                shapeDay != null ? com.rndmodgames.futtoboru.engine.tactics.TacticContext.seasonOf(shapeDay.atStartOfDay())
                        : 1888,
                com.rndmodgames.futtoboru.engine.tactics.TacticEra.countryOf(game, sheet.getClubId()),
                com.rndmodgames.futtoboru.engine.tactics.TacticEra.anachronism(game), sheet.getShape()));
        box.setSelected(sheet.getShape());
        UiTooltips.tip(box, sheet.getShape().tipKey());
        box.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                sheet.reshape(box.getSelected());
                TeamSheetEditor.this.changed();
            }
        });
        return box;
    }

    private VisSelectBox<ClubStyle> styleBox() {
        VisSelectBox<ClubStyle> box = new VisSelectBox<ClubStyle>() {
            @Override
            protected String toString(ClubStyle style) {
                return LanguageModLoader.getValue(style.labelKey());
            }
        };
        box.setItems(ClubStyle.values());
        box.setSelected(sheet.getStyle());
        UiTooltips.tip(box, sheet.getStyle().tipKey());
        box.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                sheet.setStyle(box.getSelected());
                TeamSheetEditor.this.changed();
            }
        });
        return box;
    }

    private VisSelectBox<Choice> captainBox(Map<Long, Player> squad) {
        Array<Choice> items = new Array<>();
        Choice none = new Choice(null, "-");
        items.add(none);
        Choice selected = none;
        for (Long id : sheet.selectedIds()) {
            Player p = squad.get(id);
            if (p != null) {
                Choice c = new Choice(id, name(p));
                items.add(c);
                if (id.equals(sheet.getCaptainId())) {
                    selected = c;
                }
            }
        }
        VisSelectBox<Choice> box = new VisSelectBox<>();
        box.setItems(items);
        box.setSelected(selected);
        box.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                sheet.setCaptainId(box.getSelected().id);
                TeamSheetEditor.this.changed();
            }
        });
        return box;
    }

    /** MATCH-05: the penalty man: one of the eleven, or "-" for the best from the spot on the day. */
    private VisSelectBox<Choice> penaltyBox(Map<Long, Player> squad) {
        Array<Choice> items = new Array<>();
        Choice none = new Choice(null, LanguageModLoader.getValue("team_sheet_penalty_best"));
        items.add(none);
        Choice selected = none;
        for (Long id : sheet.selectedIds()) {
            Player p = squad.get(id);
            if (p != null) {
                Choice c = new Choice(id, name(p));
                items.add(c);
                if (id.equals(sheet.getPenaltyTakerId())) {
                    selected = c;
                }
            }
        }
        VisSelectBox<Choice> box = new VisSelectBox<>();
        box.setName("penaltyTaker");
        box.setItems(items);
        box.setSelected(selected);
        box.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                sheet.setPenaltyTakerId(box.getSelected().id);
                TeamSheetEditor.this.changed();
            }
        });
        return box;
    }

    /** the attribute scale's four cuts between the five words ({@code perceive_band_1..5}) */
    private static final double[] FIT_CUTS = { 7, 11, 15, 19 };
    private static final String[] FIT_WORDS = { "perceive_band_1", "perceive_band_2", "perceive_band_3",
            "perceive_band_4", "perceive_band_5" };

    /** Playtest bug 7: how well a man suits a place, as a rating (exact stars: the club's own man) */
    static PerceptionStars.Rating slotStars(Player p, Position place) {
        return PerceptionStars.exact((float) TeamRatings.inSlot(p, place));
    }

    /** Playtest bug 7: "Tom Smith (CF) - good (4 stars)" for the place; "- Injured" last for a man who cannot play */
    static String slotChoiceLabel(Player p, Position place) {
        return slotChoiceLabel(p, place, null);
    }

    /** POS-c: {@link #slotChoiceLabel(Player, Position)} with his place read for {@code club}'s country today. */
    static String slotChoiceLabel(Player p, Position place, Club club) {
        String pos = p.getPosition() != null
                ? " (" + com.rndmodgames.futtoboru.engine.positions.PlaceWords.abbreviation(p, club) + ")" : "";
        if (!TeamSheets.isAvailable(p)) {
            return name(p) + pos + " - " + LanguageModLoader.getValue(TeamSheets.reasonOut(p).labelKey());
        }
        String word = LanguageModLoader.getValue(
                FIT_WORDS[PerceptionStars.band(TeamRatings.inSlot(p, place), FIT_CUTS) - 1]);
        return name(p) + pos + " - " + PerceptionStars.withText(word, slotStars(p, place));
    }

    /** Every squad man, best for the place first, then by name; "-" for an empty place. */
    private VisSelectBox<Choice> manBox(int slot, Map<Long, Player> squad) {
        List<Player> men = new ArrayList<>(TeamSheets.available(club));
        java.util.Set<Long> barred = barred();
        men.removeIf(p -> barred.contains(p.getId())); // TRF-06: the sheet refuses a man signed after the deadline
        java.util.Set<Long> foreign = foreignBarred();
        men.removeIf(p -> foreign.contains(p.getId())); // TRF-12: and a foreigner whose residence has not run
        // BUG-02: the man in this place stays listed (and shown) even when he cannot play, so he is never hidden
        Player current = sheet.getPlayerId(slot) != null ? squad.get(sheet.getPlayerId(slot)) : null;
        if (current != null && !men.contains(current)) {
            men.add(current);
        }
        // playtest bug 7: best for THIS place first (men who cannot play last), each with his word and stars here
        Position place = sheet.position(slot);
        men.sort(Comparator.comparing((Player p) -> !TeamSheets.isAvailable(p))
                .thenComparing(Comparator.comparingDouble((Player p) -> -TeamRatings.inSlot(p, place)))
                .thenComparing(TeamSheetEditor::name).thenComparing(Player::getId));
        Array<Choice> items = new Array<>();
        Choice none = new Choice(null, "-");
        items.add(none);
        Choice selected = none;
        for (Player p : men) {
            Choice c = new Choice(p.getId(), slotChoiceLabel(p, place, club));
            items.add(c);
            if (p.getId().equals(sheet.getPlayerId(slot))) {
                selected = c;
            }
        }
        VisSelectBox<Choice> box = new VisSelectBox<>();
        box.setItems(items);
        box.setSelected(selected);
        box.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                pick(slot, box.getSelected().id); // TRF-12: a refused man leaves the place as it was, with why
                TeamSheetEditor.this.changed();
            }
        });
        return box;
    }
}
