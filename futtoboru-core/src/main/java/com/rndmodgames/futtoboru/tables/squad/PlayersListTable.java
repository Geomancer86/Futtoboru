package com.rndmodgames.futtoboru.tables.squad;

import java.math.BigDecimal;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.engine.finances.Money;
import com.rndmodgames.futtoboru.engine.injuries.Availability;
import com.rndmodgames.futtoboru.engine.training.Training;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.system.AttributeChangeCalculator;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.tables.person.PersonDisplay;
import com.rndmodgames.futtoboru.tables.recruitment.ListControls;
import com.rndmodgames.futtoboru.tables.squad.PlayersListData.Column;
import com.rndmodgames.futtoboru.tables.squad.PlayersListData.Row;
import com.rndmodgames.futtoboru.ui.UiFit;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.UiTooltips;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;
import com.rndmodgames.futtoboru.engine.training.TrainingRules;

/**
 * The squad list: name, age, country, position, wage, contract, condition (PT-C02c's word), injury, fans, then the
 * attributes with their change. QOL-04: every column sorts (a click on its heading, a second click reverses) and a
 * filter keeps one line (goal, backs, half-backs, forwards); the sort and filter widgets are the shared
 * {@link ListControls} (PT-C04s), the data work {@link PlayersListData}.
 *
 * @author Geomancer86
 */
public class PlayersListTable extends VisTable {

    /** An attribute column: its sort column, heading key, tooltip name and change-calculator name. */
    /** name prefix of a row's compare button (the tests find it by it) */
    public static final String COMPARE_ROW = "squad_compare_";

    private record Attribute(Column column, String key, String tip, String change, Function<Player, Float> value) {
    }

    private static final List<Attribute> ATTRIBUTES = List.of(
            new Attribute(Column.ACCELERATION, "squad_col_acceleration", "acceleration", "Acceleration",
                    Player::getAcceleration),
            new Attribute(Column.SPEED, "squad_col_speed", "speed", "Speed", Player::getSpeed),
            new Attribute(Column.STRENGTH, "squad_col_strength", "strength", "Strength", Player::getStrength),
            new Attribute(Column.STAMINA, "squad_col_stamina", "stamina", "Stamina", Player::getStamina),
            new Attribute(Column.JUMPING, "squad_col_jumping", "jumping", "Jumping", Player::getJumping),
            new Attribute(Column.PASSING, "squad_col_passing", "passing", "Passing", Player::getPassing),
            new Attribute(Column.LONG_SHOTS, "squad_col_long_shots", "longShots", "Long Shots", Player::getLongShots),
            new Attribute(Column.HEADING, "squad_col_heading", "heading", "Heading", Player::getHeading),
            new Attribute(Column.TACKLING, "squad_col_tackling", "tackling", "Tackling", Player::getTackling),
            new Attribute(Column.MARKING, "squad_col_marking", "marking", "Marking", Player::getMarking),
            new Attribute(Column.DETERMINATION, "squad_col_determination", "determination", "Determination",
                    Player::getDetermination),
            new Attribute(Column.POSITIONING, "squad_col_positioning", "positioning", "Positioning",
                    Player::getPositioning),
            new Attribute(Column.TEAMWORK, "squad_col_teamwork", "teamwork", "Teamwork", Player::getTeamwork));

    /** Name, age, country, position, wage, contract, condition, injury, fans, spirits */
    private static final int FIXED_COLUMNS = 10;

    Futtoboru game;

    /** Attribute change calculator for showing tendencies */
    private AttributeChangeCalculator changeCalculator;

    private List<Player> currentPlayers;

    /** QOL-04: sort and filter (kept while the screen is refreshed) */
    private final ListControls<Column> controls = new ListControls<>(null, PlayersListData::defaultDescending,
            false);

    /** UXP-02: the availability choice of the filter (kept while the screen is refreshed) */
    private PlayersListData.Avail avail = PlayersListData.Avail.ALL;
    /** UXP-02: the club whose men are listed (the era's places and "is it ours" come from it) */
    private Club club;
    /** name of the "Show everyone" button of an empty filter, and of the sort line (the tests find them by it) */
    public static final String SHOW_ALL = "squad-show-all";
    public static final String SORT_LINE = "squad-sort-line";
    public static final String EMPTY_LINE = "squad-empty";
    public static final String OPEN_CANDIDATES = "squad-open-candidates";

    public PlayersListTable(Futtoboru parent) {
        super(true);
        this.game = parent;
        if (game != null && game.getSession().getGame() != null) {
            this.changeCalculator = new AttributeChangeCalculator(game.getSession().getGame());
        }
        updateDynamicComponents();
    }

    /**
     * Update the players list display with attributes
     */
    public void updateDynamicComponents() {
        this.clear();
        int columnCount = FIXED_COLUMNS + ATTRIBUTES.size() * 2;
        if (currentPlayers == null || currentPlayers.isEmpty()) {
            emptySquad(columnCount);
            return;
        }
        LocalDateTime today = game.getSession().getGame().getGameDate();

        List<Row<Player>> rows = new ArrayList<>();
        for (Player p : currentPlayers) {
            if (p != null && p.getPerson() != null) {
                rows.add(row(p, today));
            }
        }
        List<Row<Player>> shown = PlayersListData.apply(rows, controls.column(), controls.descending(),
                controls.line(), controls.placeId(), avail);

        // QOL-04: the place filter over the list (UXP-02: the day's places in a modern era, and availability)
        this.row();
        Club listed = club != null ? club : clubOf(currentPlayers.get(0));
        VisTable bar = controls.filterBar(this::updateDynamicComponents, today != null ? today.toLocalDate() : null,
                com.rndmodgames.futtoboru.engine.country.CountryContext.of(listed));
        List<String> availNames = new ArrayList<>();
        for (PlayersListData.Avail a : PlayersListData.Avail.values()) {
            availNames.add(LanguageModLoader.getValue(a.key()));
        }
        ListControls.choice(bar, "squad_filter_avail", availNames, avail.ordinal(),
                i -> avail = PlayersListData.Avail.values()[i], this::updateDynamicComponents);
        this.add(bar).left().colspan(columnCount);
        this.row();
        this.add(sortLine(shown.size(), rows.size())).left().colspan(columnCount);

        // header row: every heading sorts
        Runnable refresh = this::updateDynamicComponents;
        this.row();
        this.add(controls.heading("squad_col_name", Column.NAME, refresh)).left().width(UiTheme.size("table.squad.name"));
        this.add(controls.heading("squad_col_age", Column.AGE, refresh)).width(UiTheme.size("table.squad.age"));
        this.add(controls.heading("squad_col_country", Column.COUNTRY, refresh)).left()
                .width(UiTheme.size("table.squad.country"));
        this.add(controls.heading("squad_col_position", Column.POSITION, refresh)).left().width(UiTheme.size("col.score"));
        this.add(controls.heading("squad_col_wage", Column.WAGE, refresh)).left().width(UiTheme.size("col.value"));
        this.add(controls.heading("squad_col_contract", Column.CONTRACT, refresh)).left().width(UiTheme.size("col.long"));
        this.add(UiTooltips.tip(controls.heading("squad_col_condition", Column.CONDITION, refresh),
                "tip_team_sheet_condition")).left().width(UiTheme.size("col.value"));
        // U-20: injury then fans, the order of the cells in the rows
        this.add(controls.heading("squad_col_injury", Column.INJURY, refresh)).width(UiTheme.size("table.squad.injury"));
        this.add(controls.heading("squad_col_fan", Column.FAN, refresh)).width(UiTheme.size("table.squad.fan")); // G-10
        // FIX-FONT-LEAK: from Spirits on the columns scroll at 1280x720 (at the real fonts they pass the viewport)
        this.add(UiFit.scrolling(UiTooltips.tip(controls.heading("squad_col_spirits", Column.SPIRITS, refresh), // MOR-01b
                "tip_team_sheet_spirits"))).left().width(UiTheme.size("col.value"));
        for (Attribute a : ATTRIBUTES) {
            // U-20: an attribute is two columns, the sortable name over the value and an empty header over the change
            this.add(UiFit.scrolling(UiTooltips.tip(controls.heading(a.key(), a.column(), refresh),
                    "tip_attr_" + a.tip()))).left().minWidth(UiTheme.size("col.short")).padLeft(UiTheme.space("sm"));
            this.add(UiFit.scrolling(new WrapLabel("")));
        }
        this.row();
        this.addSeparator().colspan(columnCount).getActor().setName(UiFit.SCROLLS); // as wide as the whole list

        if (shown.isEmpty()) {
            this.row();
            VisTable none = new VisTable(true);
            VisLabel text = new WrapLabel(LanguageModLoader.getValue("candidates_filter_none"));
            text.setName(EMPTY_LINE);
            text.setColor(UiTheme.color("text.muted"));
            none.add(text).left();
            none.add(showEveryone()).left();
            this.add(none).left().colspan(columnCount);
            return;
        }
        for (Row<Player> r : shown) {
            Player player = r.ref();
            this.row();

            // UXP-02: his name is an EntityLink (right-click or C compares), the same link every screen uses
            com.rndmodgames.futtoboru.menu.MainMenuManager menuManager = game.getGameEngine() == null ? null
                    : game.getGameEngine().getMainMenuManager();
            VisLabel playerDetailLink = menuManager == null ? new WrapLabel(r.name())
                    : com.rndmodgames.futtoboru.tables.widgets.EntityLink.mention(menuManager, game, player, r.name());
            VisTable nameCell = new VisTable();
            nameCell.add(thumbnail(player)).size(UiTheme.size("portrait.thumb.w"), UiTheme.size("portrait.thumb.h"))
                    .padRight(UiTheme.space("xs"));
            // QOL2-U2: the name takes the slack and gives way (ellipsis), so the "vs" button is always the last cell of
            // the name column, at the same place on every row, never over the Age column
            playerDetailLink.setEllipsis(true);
            nameCell.add(playerDetailLink).left().growX().minWidth(com.badlogic.gdx.scenes.scene2d.ui.Value.zero);
            if (com.rndmodgames.futtoboru.ui.FillerMark.shows(gameData(), player.getPerson())) { // FILLER-MARK
                nameCell.add(com.rndmodgames.futtoboru.ui.FillerMark.mark()).padLeft(UiTheme.space("xs"));
            }
            nameCell.add(noteMark(player)).padLeft(UiTheme.space("xs"));
            nameCell.add(cappedBadge(player, today.toLocalDate())).padLeft(UiTheme.space("xs")); // NAT-ARG67b
            nameCell.add(compareButton(player)).padLeft(UiTheme.space("xs")); // CMP-UI-01
            this.add(nameCell).left().width(UiTheme.size("table.squad.name"));

            this.add(new WrapLabel(PersonDisplay.ageText(player.getPerson(), today))).width(UiTheme.size("table.squad.age"));
            this.add(countryCell(player, r.country())).width(UiTheme.size("table.squad.country"));
            this.add(positionCell(player, today)).left();
            this.add(new WrapLabel(wageText(player))).left();
            this.add(new WrapLabel(contractText(player))).left();
            this.add(TeamSheetEditor.condition(player)).left();
            // G-02: injury mark + days out (empty when available)
            this.add(injuryCell(player)).width(UiTheme.size("table.squad.injury"));
            // G-10, STARS-02: fan-love tier (0-5) as the crowd's stars, the tier word on hover
            this.add(fanMarker(r.fan())).left().minWidth(UiTheme.size("table.squad.fan"));
            this.add(UiFit.scrolling(TeamSheetEditor.spirits(player))).left();
            for (Attribute a : ATTRIBUTES) {
                addAttributeCell(player, a.change(), a.value().apply(player));
            }
        }
    }

    /** UXP-02: the club whose men are listed (null = the first man's club) */
    public void setClub(Club club) {
        this.club = club;
    }

    /** UXP-02: his country as a link to its page, plain text without a menu or a country */
    private VisLabel countryCell(Player p, String name) {
        String text = name != null ? name : LanguageModLoader.getValue("not_available");
        com.rndmodgames.futtoboru.menu.MainMenuManager menu = game.getGameEngine() == null ? null
                : game.getGameEngine().getMainMenuManager();
        return com.rndmodgames.futtoboru.tables.widgets.EntityLink.toCountry(menu, p.getPerson().getCountry(), text);
    }

    /** UXP-02: "Show everyone": clears the place and availability filters and draws the list again */
    private com.kotcrab.vis.ui.widget.VisTextButton showEveryone() {
        com.kotcrab.vis.ui.widget.VisTextButton b = new com.kotcrab.vis.ui.widget.VisTextButton(
                LanguageModLoader.getValue("uxp_squad_show_all"));
        b.setName(SHOW_ALL);
        b.addListener(new com.badlogic.gdx.scenes.scene2d.utils.ChangeListener() {
            @Override
            public void changed(ChangeEvent event, com.badlogic.gdx.scenes.scene2d.Actor actor) {
                controls.clearFilters();
                avail = PlayersListData.Avail.ALL;
                updateDynamicComponents();
            }
        });
        return b;
    }

    /** UXP-02: an empty squad says what to do: our own club is pointed at Candidates, another club's just says so */
    private void emptySquad(int columnCount) {
        this.row();
        com.rndmodgames.futtoboru.system.SaveGame save = game.getSession().getGame();
        boolean ours = club != null && save != null
                && com.rndmodgames.futtoboru.engine.team.TeamSheets.isManaged(club, save);
        VisTable box = new VisTable(true);
        VisLabel text = new WrapLabel(LanguageModLoader.getValue(ours ? "uxp_squad_empty" : "no_registered_players_at_club"));
        text.setName(EMPTY_LINE);
        box.add(text).left().growX().minWidth(com.badlogic.gdx.scenes.scene2d.ui.Value.zero);
        if (ours) {
            com.kotcrab.vis.ui.widget.VisTextButton go = new com.kotcrab.vis.ui.widget.VisTextButton(
                    LanguageModLoader.getValue("uxp_squad_open_candidates"), UiTheme.style("button.primary"));
            go.setName(OPEN_CANDIDATES);
            go.addListener(new com.badlogic.gdx.scenes.scene2d.utils.ChangeListener() {
                @Override
                public void changed(ChangeEvent event, com.badlogic.gdx.scenes.scene2d.Actor actor) {
                    com.rndmodgames.futtoboru.menu.MainMenuManager menu = game.getGameEngine() == null ? null
                            : game.getGameEngine().getMainMenuManager();
                    if (menu != null) {
                        menu.setActiveMainScreen(GameScreenId.CANDIDATES);
                    }
                }
            });
            box.row();
            box.add(go).left();
        }
        this.add(box).left().colspan(columnCount);
    }

    /** the heading key of a column (what the sort line names) */
    static String headingKey(Column c) {
        return switch (c) {
            case NAME -> "squad_col_name";
            case AGE -> "squad_col_age";
            case COUNTRY -> "squad_col_country";
            case POSITION -> "squad_col_position";
            case WAGE -> "squad_col_wage";
            case CONTRACT -> "squad_col_contract";
            case CONDITION -> "squad_col_condition";
            case INJURY -> "squad_col_injury";
            case FAN -> "squad_col_fan";
            case SPIRITS -> "squad_col_spirits";
            default -> ATTRIBUTES.stream().filter(a -> a.column() == c).map(Attribute::key).findFirst()
                    .orElse("squad_col_name");
        };
    }

    /** UXP-02: what the list is sorted by and how many of the men show ("Sorted by Wage, highest first. 12 of 22 men.") */
    private VisLabel sortLine(int shown, int total) {
        Column c = controls.column();
        String count = LanguageModLoader.format("uxp_squad_showing", shown, total);
        String text;
        if (c == null) {
            text = LanguageModLoader.getValue("uxp_squad_sort_hint") + " " + count;
        } else {
            boolean alpha = c == Column.NAME || c == Column.COUNTRY;
            String way = LanguageModLoader.getValue(alpha ? (controls.descending() ? "uxp_squad_sort_za" : "uxp_squad_sort_az")
                    : (controls.descending() ? "uxp_squad_sort_high" : "uxp_squad_sort_low"));
            text = LanguageModLoader.format("uxp_squad_sorted", LanguageModLoader.getValue(headingKey(c)), way) + " "
                    + count;
        }
        VisLabel line = new WrapLabel(text);
        line.setName(SORT_LINE);
        line.setColor(UiTheme.color("text.secondary"));
        return line;
    }

    /** CMP-UI-01: the small "vs" on a row opens "compare with..." for that man */
    private com.kotcrab.vis.ui.widget.VisTextButton compareButton(Player man) {
        com.kotcrab.vis.ui.widget.VisTextButton b = new com.kotcrab.vis.ui.widget.VisTextButton(
                LanguageModLoader.getValue("compare_row_button"));
        b.setName(COMPARE_ROW + man.getId());
        UiTooltips.tipText(b, LanguageModLoader.getValue("compare_row_tip"));
        b.addListener(new com.badlogic.gdx.scenes.scene2d.utils.ChangeListener() {
            @Override
            public void changed(ChangeEvent event, com.badlogic.gdx.scenes.scene2d.Actor actor) {
                com.rndmodgames.futtoboru.menu.MainMenuManager menu = game.getGameEngine().getMainMenuManager();
                com.rndmodgames.futtoboru.tables.recruitment.CompareDialog.open(b.getStage(), game, man,
                        menu != null ? menu.lastViewedBesides(man) : null);
            }
        });
        return b;
    }

    /** FILLER-MARK: the game data the world was built from (null in a bare test world) */
    private com.rndmodgames.futtoboru.system.data.GameData gameData() {
        return game.getSession().database() == null ? null : game.getSession().database().getGameData();
    }

    /** NAT-ARG67b: a small badge with the sourced caps a man has by the game date (empty for any other man). */
    static VisLabel cappedBadge(Player p, java.time.LocalDate day) {
        String text = com.rndmodgames.futtoboru.engine.internationals.NationalCapped.badge(p, day);
        VisLabel mark = new WrapLabel(text);
        mark.setName("capped-badge");
        mark.setColor(UiTheme.color("text.muted"));
        return mark;
    }

    /** QOL-12: a small "note" mark on a man the secretary has written about; the note is its tooltip. */
    private VisLabel noteMark(Player p) {
        String note = game.getSession().getGame().getPlayerNote(p.getId());
        if (note.isEmpty()) {
            return new WrapLabel("");
        }
        VisLabel mark = new WrapLabel(LanguageModLoader.getValue("player_note_mark"));
        mark.setColor(UiTheme.color("text.muted"));
        UiTooltips.tipText(mark, note);
        return mark;
    }

    /** QOL-04: one man as a row of the pure list data. */
    private Row<Player> row(Player p, LocalDateTime today) {
        Club club = clubOf(p);
        PlayerContract k = club != null ? club.getContractForPlayer(p.getId()) : null;
        int weekly = 0;
        long end = Long.MAX_VALUE;
        if (k != null && !k.isAmateur()) {
            BigDecimal w = k.getWeeklyWage();
            weekly = w != null ? w.multiply(BigDecimal.valueOf(240)).intValue() : 0;
            end = k.getEndDate() != null ? k.getEndDate().toLocalDate().toEpochDay() : Long.MAX_VALUE;
        }
        Map<Column, Float> attributes = PlayersListData.attributes();
        for (Attribute a : ATTRIBUTES) {
            Float v = a.value().apply(p);
            if (v != null) {
                attributes.put(a.column(), v);
            }
        }
        String country = p.getPerson().getCountry() != null ? p.getPerson().getCountry().getCommonName() : null;
        int fan = com.rndmodgames.futtoboru.engine.fans.FanMeter.tierOf(p, club); // G-10: the runtime meter
        Availability.Status status = Availability.of(p, today);
        com.rndmodgames.futtoboru.engine.positions.Place place = com.rndmodgames.futtoboru.engine.positions.Places.of(p,
                club, today != null ? today.toLocalDate() : null);
        return new Row<>(p, name(p), (int) PersonDisplay.age(p.getPerson(), today), country, p.getPosition(), weekly,
                end, Training.conditionOf(p, TrainingRules.of(game.getSession().database())), status.getDaysLeft(), fan,
                attributes, com.rndmodgames.futtoboru.engine.morale.Spirits.of(p), status.getReason(),
                place == null ? null : place.id());
    }

    private Club clubOf(Player p) {
        Long id = p.getPerson() != null ? p.getPerson().getCurrentClubId() : null;
        return id == null || game.getSession().getGame() == null ? null : game.getSession().getGame().getClubById(id);
    }

    private static String name(Player p) {
        String first = p.getPerson().getName() == null ? "" : p.getPerson().getName();
        String last = p.getPerson().getLastname() == null ? "" : p.getPerson().getLastname();
        return (first + " " + last).trim();
    }

    /** QOL-04: his place abbreviated, the full name in the tooltip; POS-a: the day's place for his club's country. */
    private VisLabel positionCell(Player p, LocalDateTime today) {
        com.rndmodgames.futtoboru.engine.positions.Place place = com.rndmodgames.futtoboru.engine.positions.Places.of(p,
                clubOf(p), today != null ? today.toLocalDate() : null);
        if (place == null) {
            return new WrapLabel("");
        }
        VisLabel label = new WrapLabel(LanguageModLoader.getValue(place.abbreviationKey()));
        UiTooltips.tipText(label, LanguageModLoader.getValue(place.labelKey(today != null ? today.toLocalDate() : null)));
        return label;
    }

    /** QOL-04: "£1 15s" a week, or "Amateur" (expenses only); empty without an engagement. */
    private String wageText(Player p) {
        Club club = clubOf(p);
        PlayerContract k = club != null ? club.getContractForPlayer(p.getId()) : null;
        if (k == null) {
            return "";
        }
        if (k.isAmateur()) {
            return LanguageModLoader.getValue("signing_kind_amateur");
        }
        return k.getWeeklyWage() != null ? com.rndmodgames.futtoboru.engine.contracts.ContractManager.money(k, k.getWeeklyWage()) : "";
    }

    /** QOL-04: the day his engagement ends; empty for an amateur or an engagement without an end. */
    private String contractText(Player p) {
        Club club = clubOf(p);
        PlayerContract k = club != null ? club.getContractForPlayer(p.getId()) : null;
        if (k == null || k.isAmateur() || k.getEndDate() == null) {
            return "";
        }
        return GameFormat.mediumDate(k.getEndDate().toLocalDate());
    }

    /** G-02: "Inj. 12d" in the injury colour while he is out, else nothing. */
    private VisLabel injuryCell(Player player) {
        Availability.Status status = Availability.of(player, game.getSession().getGame().getGameDate());
        if (status.isAvailable()) {
            return new WrapLabel("");
        }
        // R-07: a registration pending counts down; UXP-02: any other reason (away with his country, suspended, gone
        // home...) says its own words, not "Reg. 1d"
        Availability.Reason why = status.getReason();
        String text;
        if (why == Availability.Reason.INJURED) {
            text = LanguageModLoader.format("squad_injury_mark", status.getDaysLeft());
        } else if (why == Availability.Reason.UNREGISTERED) {
            text = LanguageModLoader.format("squad_unregistered_mark", status.getDaysLeft());
        } else {
            text = LanguageModLoader.getValue(why.labelKey());
        }
        VisLabel label = new WrapLabel(text);
        label.setColor(UiTheme.color("state.injured"));
        UiTooltips.tipText(label, LanguageModLoader.getValue(why.labelKey()));
        return label;
    }

    /** F-10: the player's pixel portrait, tiny; an empty image when anything is missing. */
    private com.badlogic.gdx.scenes.scene2d.ui.Image thumbnail(Player player) {
        try {
            Club club = clubOf(player);
            LocalDateTime now = game.getSession().getGame().getGameDate();
            // DESK-ART: the same look as his sprite on the pitch (one look source)
            return com.rndmodgames.futtoboru.ui.gfx.PortraitArt.image(player, club == null ? null : club.getDataId(),
                    now == null ? null : now.toLocalDate(), 1);
        } catch (RuntimeException e) {
            Log.warn(Log.UI_CLUB, "PlayersListTable", "no portrait: " + e);
            return new com.badlogic.gdx.scenes.scene2d.ui.Image();
        }
    }

    /**
     * G-10: the tier of a player at his club. STARS-02 (D46): as the crowd's stars, the tier word on hover ("Crowd
     * idol"), never its number; unknown to the crowd is no stars.
     */
    private static com.badlogic.gdx.scenes.scene2d.Actor fanMarker(int tier) {
        return com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard.starsWithWord(
                LanguageModLoader.getValue(com.rndmodgames.futtoboru.history.HistoryFacts.tierKey(tier)),
                fanStars(tier));
    }

    /** STARS-02: a fan-love tier (0-5) as the crowd's stars: one a tier, none when the crowd does not know him */
    public static com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars.Rating fanStars(int tier) {
        return com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars.whole(tier);
    }

    /**
     * Add an attribute cell with value and change indicator. U-20: two cells, the value in the body font and the
     * change beside it smaller and coloured ("+1.5" up, "-2.0" down, nothing when it did not move).
     */
    private void addAttributeCell(Player player, String attributeName, Float value) {
        boolean figures = com.rndmodgames.futtoboru.system.GameOptions.showFigures();
        String changeText = "";
        if (changeCalculator != null && value != null) {
            AttributeChangeCalculator.AttributeChangeResult result =
                    changeCalculator.calculateAttributeChange(player, attributeName);
            if (result != null && !result.getDisplayText().isEmpty()
                    && !result.getDisplayText().equals("No historical data")) {
                changeText = result.getDisplayText();
            }
        }
        // STARS-01 (D46): our own men are fully known (R-04): exact stars, the band word on hover; the figure beside
        // them only with "Show figures" on
        com.badlogic.gdx.scenes.scene2d.Actor shown;
        if (value == null) {
            shown = new WrapLabel(LanguageModLoader.getValue("not_available"));
        } else {
            VisTable cell = new VisTable();
            cell.add(com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard.starsWithWord(
                    LanguageModLoader.getValue(com.rndmodgames.futtoboru.engine.recruitment.Perception.bandKey(
                            com.rndmodgames.futtoboru.engine.recruitment.Perception.exact(value))),
                    com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars.exact(value)));
            if (figures) {
                cell.add(new WrapLabel(GameFormat.decimal(value, 1))).padLeft(UiTheme.space("xxs"));
            }
            shown = cell;
        }
        this.add(UiFit.scrolling(shown)).left().minWidth(UiTheme.size("col.short")).padLeft(UiTheme.space("sm"));
        this.add(UiFit.scrolling(com.rndmodgames.futtoboru.tables.player.Cards.changeLabel(
                com.rndmodgames.futtoboru.tables.player.Cards.changeShown(changeText, figures)))).left();
    }

    public List<Player> getCurrentPlayers() {
        return currentPlayers;
    }

    /** The men to list; the sort and filter stay as the player set them. */
    public void setCurrentPlayers(List<Player> currentPlayers) {
        this.currentPlayers = currentPlayers;
    }
}
