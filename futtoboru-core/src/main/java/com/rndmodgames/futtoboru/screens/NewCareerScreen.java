package com.rndmodgames.futtoboru.screens;

import com.rndmodgames.futtoboru.ui.UiStage;
import java.util.ArrayList;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import java.util.List;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Button;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.Align;
import com.kotcrab.vis.ui.widget.VisCheckBox;
import com.kotcrab.vis.ui.widget.VisScrollPane;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.kotcrab.vis.ui.widget.VisTextField;
import com.rndmodgames.components.CountryAndCitySelectBox;
import com.rndmodgames.components.DateOfBirthSelectBox;
import com.rndmodgames.components.FlowGrid;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.engine.season.FoundingRule;
import com.rndmodgames.futtoboru.system.newgame.CombinationClubs;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.newgame.NewCareerBuilder;
import com.rndmodgames.futtoboru.system.newgame.NewCareerBuilder.CountryOption;
import com.rndmodgames.futtoboru.system.newgame.NewCareerBuilder.SavedManager;
import com.rndmodgames.futtoboru.system.newgame.NewCareerBuilder.SeasonOption;
import com.rndmodgames.futtoboru.system.newgame.NewCareerChoices;
import com.rndmodgames.futtoboru.system.newgame.Backgrounds;
import com.rndmodgames.futtoboru.system.newgame.NewManagerForm;
import com.rndmodgames.futtoboru.system.newgame.HonestyShare;
import com.rndmodgames.futtoboru.system.newgame.ResearchDepth;
import com.rndmodgames.futtoboru.tables.recruitment.StarRating;
import com.rndmodgames.futtoboru.system.newgame.Inflation;
import com.rndmodgames.futtoboru.engine.inbox.DeskPreset;
import com.rndmodgames.futtoboru.system.newgame.RealismPreset;
import com.rndmodgames.futtoboru.system.newgame.Difficulty;
import com.rndmodgames.futtoboru.system.newgame.DifficultyMods;
import com.rndmodgames.futtoboru.system.newgame.DifficultyOptions;
import com.rndmodgames.futtoboru.system.newgame.RpgPicks;
import com.rndmodgames.futtoboru.system.newgame.Detail;
import com.rndmodgames.futtoboru.system.newgame.LeagueDetailPlan;
import com.rndmodgames.futtoboru.system.newgame.LeagueDetailWords;
import com.rndmodgames.futtoboru.system.newgame.RegenShare;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;
import com.rndmodgames.futtoboru.system.newgame.StartDate;
import com.rndmodgames.futtoboru.engine.club.StartClubWords;
import com.rndmodgames.futtoboru.system.newgame.StartProgress;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;
import com.rndmodgames.futtoboru.engine.simulation.MatchEngine;
import com.rndmodgames.futtoboru.engine.simulation.MatchEngines;
import com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar;
import com.rndmodgames.futtoboru.ui.LoadingOverlay;
import com.rndmodgames.futtoboru.system.newgame.StartRun;
import com.rndmodgames.futtoboru.ui.UiDialogs;
import com.rndmodgames.futtoboru.ui.UiScale;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.shell.Motion;
import com.rndmodgames.futtoboru.ui.shell.ShellChoice;
import com.rndmodgames.futtoboru.ui.shell.ShellSkin;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * U-20f: the New career wizard (docs/design/FRONTEND_MENUS.md section 3.3), one screen in four steps that replaces the
 * old season, new manager, countries and overview screens.
 *
 * <ul>
 * <li>Top: the "New career" kicker, the step's title and the stepper (1 Season, 2 Manager, 3 World, 4 Your start;
 * a finished step can be clicked).</li>
 * <li>Left: the step. Season: a card per season. Manager: the saved managers and "Create a new manager" with the form
 * inline (saved as before). World: a card per country with what it adds; countries without data are off. Your start:
 * the background as chips with a one-line meaning, the starting country (with more than one), the starting club as a
 * grid of cards (by background and country) or "start unattached".</li>
 * <li>Right: the summary of the career so far.</li>
 * <li>Footer: Main menu, key hints, Back, Next / Start career. Esc is Back (the main menu from the first step), Enter
 * is Next.</li>
 * </ul>
 * Start career hands the choices to {@link NewCareerBuilder} and opens the game screen.
 */
public class NewCareerScreen implements Screen {

    static final int SEASON = 0;
    static final int MANAGER = 1;
    static final int WORLD = 2;
    static final int START = 3;
    static final int STEPS = 4;

    private static final String[] STEP_KEYS = { "season", "manager", "world", "start" };

    private final Futtoboru game;
    private final Stage stage;
    private final NewCareerBuilder builder;
    private final NewCareerChoices choices = new NewCareerChoices();
    private ShellSkin skin;

    private int step = SEASON;
    private boolean leaving = false;

    // what the steps offer
    private final List<SeasonOption> seasons;
    private List<SavedManager> managers;
    private List<CountryOption> countries = new ArrayList<>();
    private SavedManager selectedManager;
    private boolean creatingManager;
    /** CAREER-07: the background pick of the manager form (its ids in order) and the words under it */
    private final com.kotcrab.vis.ui.widget.VisSelectBox<String> backgroundBox = new com.kotcrab.vis.ui.widget.VisSelectBox<>();
    private final List<String> backgroundIds = new ArrayList<>();
    private Label backgroundInfo;
    /** REV65-05: the default of the list offered for the start date */
    private String backgroundDefault = Backgrounds.DEFAULT;
    private boolean unattached;
    /** the furthest step shown: the summary's background and club appear once "Your start" was reached */
    private int reached = SEASON;
    private VisCheckBox unattachedBox;

    // the manager form (kept across rebuilds so typed text stays)
    private final VisTextField firstNameField = new VisTextField();
    private final VisTextField lastNameField = new VisTextField();
    /** PT1-01: day, month and year boxes in the language's order (only real dates, a plausible age) */
    private final DateOfBirthSelectBox birthDate;
    private final CountryAndCitySelectBox placeOfBirth;
    /** the country of birth the form last defaulted to (it follows the career's countries until the player picks) */
    private Country birthDefault;
    private Label formErrors;

    // NG-WORLD (DIV-02): the world seed (kept across rebuilds): the drawn one by default, rolled or typed
    private final VisTextField seedField = new VisTextField();
    // SET-PRESET: the Realism preset dial, its why line and the inflation row it governs (rebuilt with the step)
    private ShellChoice presetChoice;
    private Label presetWhy;
    // W-01: the world setting dial and its why line
    private ShellChoice worldModeChoice;
    private Label worldModeWhy;
    // RG-7: the regen controls
    private ShellChoice regensChoice;
    private ShellChoice regenShareChoice;
    private Label regenWhy;
    /** RG-11: the archive boxes of the World step, by archive id */
    private final java.util.Map<String, VisCheckBox> regenArchiveBoxes = new java.util.LinkedHashMap<>();
    private ShellChoice youthChoice; // RG-19
    private Label youthWhy;
    private ShellChoice hypeChoice; // RG-7b
    private Label hypeWhy;
    /** W-11: the Sandbox rule book panel, filled only while the world setting is Sandbox */
    private VisTable ruleBook;
    // DIFF-01: the difficulty dial, its why line and the live table of modifier rows
    private ShellChoice difficultyChoice;
    private Label difficultyWhy;
    private VisTable difficultyTable;
    // DESK-PRESET: the desk preset dial of the Your start step and its why line
    private Label deskWhy;
    /** START-AUG: the start choice's why line */
    private Label startWhy;
    /** E06-FLIP: the one-line why of the picked match engine mode */
    private Label engineWhy;
    private ShellChoice inflationChoice;
    /** the seed shown without a hand typing it: the one the session drew, then each roll of the dice */
    private long untypedSeed;

    // the widgets of the last build
    private VisTable summary;
    private Label footerError;
    private final List<Button> cards = new ArrayList<>();
    private final List<Object> cardItems = new ArrayList<>();

    public NewCareerScreen(com.badlogic.gdx.Game parent) {
        this(parent, new UiStage(UiScale.newViewport()));
    }

    /** the screen on this stage (the headless layout test gives one with a batch that needs no GL) */
    NewCareerScreen(com.badlogic.gdx.Game parent, Stage stage) {

        this.game = (Futtoboru) parent;
        this.stage = stage;
        this.skin = ShellSkin.acquire();
        this.builder = new NewCareerBuilder(game);
        this.placeOfBirth = new CountryAndCitySelectBox(game.getSession().database().getCountries(), builder::towns);

        seasons = builder.seasons();
        managers = builder.savedManagers();
        if (!seasons.isEmpty()) {
            pickSeason(seasons.get(0).season());
        }
        this.birthDate = new DateOfBirthSelectBox(GameFormat.locale(), careerStartYear());
        // the newest profile (the one just made), as the old season screen picked it
        if (!managers.isEmpty()) {
            selectedManager = managers.get(0);
        }
        creatingManager = managers.isEmpty();
        List<Profession> professions = builder.professions();
        for (Profession p : professions) {
            if (p.is(Profession.SECRETARY)) {
                choices.profession(p);
            }
        }
        if (choices.profession() == null && !professions.isEmpty()) {
            choices.profession(professions.get(0));
        }
        fitClub();

        // NG-WORLD: the seed the main menu's New career drew; typing another replays that world
        untypedSeed = game.getSeed();
        seedField.setText(Long.toString(untypedSeed));
        seedField.setName("seed-field");
        choices.seed(untypedSeed).seedTyped(false);
        seedField.addListener(changed(() -> seedEdited(seedField.getText())));
        // SET-PRESET (D48): a new career starts on Historical, with the rows it sets
        choices.preset(RealismPreset.DEFAULT);
        RealismPreset.DEFAULT.apply();
        // E06-PLUMB: the match engine of the world (the producer's default, or ECS when Settings already plays it)
        choices.ecsEngine(MatchEngine.ECS.equals(WorldOptions.engineOf(WorldOptions.ECS_BY_DEFAULT,
                MatchEngines.selectedId())));

        // Esc = Back, Enter = Next (not while a dialog is open: it has its own keys)
        stage.addListener(new InputListener() {
            @Override
            public boolean keyDown(InputEvent event, int keycode) {
                if (UiDialogs.isOpen()) {
                    return false;
                }
                switch (keycode) {
                case Keys.ESCAPE:
                    back();
                    return true;
                case Keys.ENTER:
                case Keys.NUMPAD_ENTER:
                    next();
                    return true;
                default:
                    return false;
                }
            }
        });

        build();
    }

    // ------------------------------------------------------------------ choices

    /**
     * FIX-LOADING: the tests' frames: polls the held loading view (a season card's rebuild, LOAD-H3) until the world is
     * built and this screen is back
     */
    void finishLoading() {
        long deadline = System.nanoTime() + 600_000_000_000L;
        while (game.pollHeld() && System.nanoTime() < deadline) {
            if (game.isScreenHeld()) {
                try {
                    Thread.sleep(1); // a build step runs on its own thread
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }
        }
    }

    /**
     * FIX-LOADING: {@link #pickSeason} for a click: a season the database is not built for shows "Building the world..."
     * first and rebuilds in steps (a freeze with no feedback before); {@code after} runs once the season is picked.
     */
    private void pickSeasonLoading(Season season, Runnable after) {
        if (!builder.needsRebuild(season)) {
            pickSeason(season);
            after.run();
            return;
        }
        // LOAD-H3: the build off the render thread, this screen held (not drawn, no input) until it is done
        LoadingOverlay.runHeld(game, stage.getBatch(), "load_building_world", builder.useSeasonSteps(season, true), () -> {
            pickSeason(season);
            after.run();
        });
    }

    /** a season: its countries with clubs are all selected (as the old countries screen ticked them) */
    private void pickSeason(Season season) {
        // START-89: a start season the database is not built for builds its world now (its clubs for the next steps)
        Season built = builder.useSeason(season);
        if (built != season) {
            for (int i = 0; i < seasons.size(); i++) {
                SeasonOption o = seasons.get(i);
                if (o.season() == season) {
                    seasons.set(i, new SeasonOption(built, o.name(), o.description(), o.startDate(), o.urlSource(),
                            o.countries(), o.research()));
                }
            }
            Profession p = choices.profession();
            if (p != null && p.getDataId() != null) {
                Profession fresh = game.getSession().database().getProfessionByDataId(p.getDataId());
                choices.profession(fresh != null ? fresh : p);
            }
            choices.club(null);
        }
        season = built;
        choices.season(season);
        // W65-02: born in a state founded by the start day (no West Germany for an 1888 manager)
        placeOfBirth.setCountries(com.rndmodgames.futtoboru.system.data.StatesByDate.bornBy(
                game.getSession().database().getCountries(), NewCareerBuilder.startDay(season)));
        countries = builder.countries(season);
        // FIX-ARG-WORLD: a calendar-year start ticks only its own countries (Argentina 1893 without the British world)
        List<Country> selected = builder.defaultCountries(season, countries);
        choices.countries(selected);
        // PACK-98: the career starts in the season's own country (England for 1898-99), not the first one with clubs
        // in data order (the 1898 Vienna clubs made Austria the default)
        if (season != null && season.getCountries() != null) {
            for (Country own : season.getCountries()) {
                if (own != null && selected.contains(own)) {
                    choices.startingCountry(own);
                    break;
                }
            }
        }
        // SCOT-PLAY-1: a season that names its starting countries (Scotland on the 1890-91 card) starts there
        List<Country> starting = builder.startingCountries(season, selected);
        if (!starting.isEmpty() && !starting.contains(choices.startingCountry())) {
            choices.startingCountry(starting.get(0));
        }
        fitClub();
        // FIX-OWNER-AGE: the birth years follow the season chosen (null while the constructor picks the first)
        if (birthDate != null) {
            birthDate.setCareerStartYear(careerStartYear());
        }
    }

    /** W65-02: the country's name on the start day (Northern Ireland in 1965, Ireland in 1888) */
    private String nameOf(Country country) {
        return country.getNameOn(NewCareerBuilder.startDay(choices.season()));
    }

    /** the club stays when the background and country can still start there, else the first one (or none) */
    private void fitClub() {
        List<Club> clubs = builder.clubsFor(choices);
        if (clubs.isEmpty()) {
            choices.club(null);
        } else if (!unattached && (choices.club() == null || !clubs.contains(choices.club()))) {
            choices.club(clubs.get(0));
        }
    }

    // ------------------------------------------------------------------ building

    /** builds the whole screen for the current step with the current skin */
    private void build() {

        stage.getRoot().clearChildren();
        cards.clear();
        cardItems.clear();
        skin.backdrop(stage);

        VisTable root = new VisTable();
        root.top();
        float marginX = UiTheme.size("newcareer.margin.x");

        // kicker + title on the left, the stepper on the right
        VisTable header = new VisTable();
        VisTable titles = new VisTable();
        titles.defaults().left();
        titles.add(new WrapLabel(text("newcareer_kicker"), skin.smallAccentStyle)).row();
        String titleKey = "newcareer_title_" + STEP_KEYS[step]; // newcareer_title_season ... newcareer_title_start
        titles.add(new WrapLabel(LanguageModLoader.getValue(titleKey), skin.titleStyle)).padTop(UiTheme.space("xxs"));
        header.add(titles).left().bottom().expandX();
        String[] labels = new String[STEPS];
        for (int i = 0; i < STEPS; i++) {
            String stepKey = "newcareer_step_" + STEP_KEYS[i]; // newcareer_step_season ... newcareer_step_start
            labels[i] = LanguageModLoader.getValue(stepKey);
        }
        header.add(skin.stepper(labels, step, this::stepPicked)).right().bottom();
        root.add(header).growX().padTop(UiTheme.size("newcareer.margin.top")).padLeft(marginX).padRight(marginX).row();
        root.add(skin.divider()).growX().height(skin.hairline).padLeft(marginX).padRight(marginX).row();

        // the step on the left, the summary on the right
        VisTable content = new VisTable();
        content.setName("step-" + step); // the UI playthrough waits for the step's build
        content.top().left();
        content.defaults().left();
        buildStep(content);
        VisScrollPane scroll = new VisScrollPane(content);
        scroll.setName("step-scroll"); // the layout test checks the cards stay inside it
        scroll.setStyle(skin.scrollBareStyle);
        scroll.setFadeScrollBars(false);
        scroll.setScrollingDisabled(true, false);
        scroll.setOverscroll(false, false);

        startRouteLine = null;
        if (step == START) {
            startRouteLine = new WrapLabel("", skin.smallDimStyle);
            startRouteLine.setName("start-route-line");
            startRouteLine.setWrap(true);
        }
        summary = new VisTable();
        summary.setName("summary"); // the layout test finds the "Your career" panel
        summary.setBackground(skin.card);
        summary.top().left();
        fillSummary();

        VisTable body = new VisTable();
        // PT1-02: the step takes the width the summary leaves and never asks for more (no sideways scroll)
        // the route line (start step only) sits above the scrolling step, so a scrolled club grid never hides it
        VisTable left = new VisTable();
        left.top().left();
        if (startRouteLine != null) {
            left.add(startRouteLine).growX().minWidth(UiTheme.space("none")).left().padBottom(UiTheme.space("sm")).row();
        }
        left.add(scroll).grow().minHeight(UiTheme.space("none")).prefHeight(UiTheme.space("none"));
        body.add(left).grow().prefWidth(UiTheme.space("none")).top().left().padRight(UiTheme.space("lg"));
        body.add(summary).width(UiTheme.size("newcareer.summary.w")).top();
        // no height of its own: the body takes what the header and footer leave and the step scrolls inside it
        root.add(body).grow().prefHeight(UiTheme.space("none")).padTop(UiTheme.space("lg")).padLeft(marginX)
                .padRight(marginX).row();

        root.add(skin.divider()).growX().height(skin.hairline).padLeft(marginX).padRight(marginX).row();
        root.add(footer()).growX().padLeft(marginX).padRight(marginX).padTop(UiTheme.space("md"))
                .padBottom(UiTheme.space("md"));

        VisScrollPane overflow = UiScale.addOverflowScroll(stage, root);
        overflow.setStyle(skin.scrollBareStyle);

        skin.shell(root);
        skin.fadeIn(content, Motion.FADE_MAX);
        refreshCards();
        stage.setDebugAll(Futtoboru.DEBUG_TABLES);
    }

    private Table footer() {
        VisTable footer = new VisTable();
        TextButton menu = skin.quiet(new VisTextButton(text("newcareer_main_menu")));
        menu.addListener(changed(() -> leave(Futtoboru.MENU_SCREEN)));
        footerError = new WrapLabel("", skin.smallDangerStyle);
        footerError.setEllipsis(true);
        TextButton backButton = new VisTextButton(text("back"));
        backButton.addListener(changed(this::back));
        String nextKey = step == START ? "uxp21_start_career" : "next";
        TextButton nextButton = skin.primary(new VisTextButton(LanguageModLoader.getValue(nextKey)));
        nextButton.addListener(changed(this::next));

        footer.add(menu).left();
        footer.add(footerError).expandX().fillX().minWidth(UiTheme.space("none")).padLeft(UiTheme.space("md"))
                .padRight(UiTheme.space("md"));
        footer.add(new WrapLabel(text("newcareer_keys"), skin.smallDimStyle)).padRight(UiTheme.space("md"));
        footer.add(backButton).padRight(UiTheme.space("sm"));
        footer.add(nextButton);
        return footer;
    }

    private void buildStep(Table content) {
        switch (step) {
        case SEASON:
            buildSeason(content);
            break;
        case MANAGER:
            buildManager(content);
            break;
        case WORLD:
            buildWorld(content);
            break;
        default:
            buildStart(content);
            break;
        }
    }

    private void intro(Table content, String key) {
        Label intro = new WrapLabel(text(key), skin.dimStyle);
        intro.setWrap(true);
        shareWidth(content.add(intro), UiTheme.size("newcareer.content.w")).padBottom(UiTheme.space("md")).row();
    }

    private Label caption(String key) {
        return new WrapLabel(text(key), skin.smallAccentStyle);
    }

    // step 1: a card per calendar year, a row per country start inside it (FIX-SEASON-YEARS)
    private void buildSeason(Table content) {
        intro(content, "newcareer_intro_season");
        // PT1-02: as many columns as the step's width gives, more rows when narrow
        FlowGrid grid = new FlowGrid(UiTheme.size("newcareer.season.w"), UiTheme.size("newcareer.season.h"),
                UiTheme.space("md"));
        grid.setName("card-grid");
        for (NewCareerBuilder.SeasonGroup group : NewCareerBuilder.groupByYear(seasons)) {
            final SeasonOption first = group.options().get(0);
            Button card = card(group, () -> {
                if (!isChosen(group)) {
                    pickSeasonLoading(first.season(), this::refresh); // the card picks its first row (FIX-LOADING: behind the overlay)
                }
            });
            card.top().left();
            card.setName("year:" + group.year());
            VisTable head = new VisTable();
            head.add(new WrapLabel(Integer.toString(group.year()), skin.headingTextStyle)).left().expandX();
            Label selected = new WrapLabel(text("newcareer_selected"), skin.smallAccentStyle);
            selected.setName("selected-mark");
            head.add(selected).right();
            card.add(head).growX().row();
            for (SeasonOption option : group.options()) {
                final SeasonOption row = option;
                Button line = card(option.season(), true, () -> {
                    if (row.season() != choices.season()) {
                        pickSeasonLoading(row.season(), this::refresh); // a new season: its countries again (FIX-LOADING)
                    } else {
                        refresh();
                    }
                });
                line.top().left();
                line.setName("season:" + option.season().getDataId()); // START-1892: tests pick a season by its row
                ownClick(line);
                String where = startCountriesLine(option);
                if (!where.isEmpty()) {
                    Label country = new WrapLabel(where, skin.smallAccentStyle);
                    country.setName("season-country");
                    country.setWrap(true);
                    line.add(country).growX().left().minWidth(WrapLabel.narrowest()).row();
                }
                Label name = new WrapLabel(option.name(), skin.textStyle);
                name.setName("season-name");
                name.setWrap(true);
                line.add(name).growX().left().minWidth(WrapLabel.narrowest()).row();
                String pitch = pitchOf(option.season());
                if (!pitch.isEmpty()) { // UXP-21: what this start is like and what the secretary does there
                    Label pitchLabel = new WrapLabel(pitch, skin.smallTextStyle);
                    pitchLabel.setName("season-pitch");
                    pitchLabel.setWrap(true);
                    line.add(pitchLabel).growX().left().minWidth(WrapLabel.narrowest()).padTop(UiTheme.space("xxs")).row();
                }
                Label sub = new WrapLabel(rowLine(option), skin.smallDimStyle);
                sub.setName("season-row-line");
                sub.setWrap(true); // the League / Starts line wraps inside its card
                line.add(sub).growX().left().minWidth(WrapLabel.narrowest()).row();
                card.add(line).growX().minWidth(UiTheme.space("none")).padTop(UiTheme.space("xs")).row();
            }
            grid.addActor(card);
        }
        content.add(grid).growX().left().row();
        seasonDetails = new VisTable();
        seasonDetails.setName("season-details");
        seasonDetails.top().left();
        content.add(seasonDetails).growX().left().minWidth(WrapLabel.narrowest()).padTop(UiTheme.space("md"));
        fillSeasonDetails();
    }

    /** FIX-SEASON-YEARS: the countries that start on this row (the start countries, else the season's first one) */
    private String startCountriesLine(SeasonOption option) {
        List<String> names = new ArrayList<>();
        List<Country> only = builder.startCountries(option.season());
        if (only.isEmpty() && option.season().getCountries() != null && !option.season().getCountries().isEmpty()) {
            only = List.of(option.season().getCountries().get(0));
        }
        for (Country c : only) {
            names.add(nameOf(c));
        }
        return String.join(", ", names);
    }

    /** UXP-21: the two-line pitch of a start, from the language data by the season's id ("" when none is written) */
    static String pitchOf(Season season) {
        if (season == null || season.getDataId() == null) {
            return "";
        }
        String key = "uxp21_pitch_" + season.getDataId().replaceAll("[^A-Za-z0-9]", "_");
        return LanguageModLoader.hasValue(key) ? LanguageModLoader.getValue(key) : "";
    }

    /** UXP-21: the line under the summary that sums up the pick, the why of "Start the career" */
    String startWhy() {
        if (choices.manager() == null) {
            return text("uxp21_why_manager");
        }
        if (unattached) {
            return text("uxp21_why_unattached");
        }
        if (NewCareerBuilder.hasClub(choices.profession()) && choices.club() == null) {
            return text("uxp21_why_pick");
        }
        if (choices.club() == null) {
            return text("uxp21_why_world");
        }
        StartDate dial = startPicked ? choices.startDate() : builder.defaultStart(choices.season());
        java.time.LocalDateTime day = choices.season() != null && choices.season().getStartDate() != null
                ? dial.target(choices.season().getStartDate(),
                        choices.startingCountry() != null ? choices.startingCountry().getDataId() : null)
                : null;
        com.rndmodgames.futtoboru.engine.club.StartPost.Card post = builder.startPost(choices);
        String role = post != null ? post.title()
                : choices.profession() != null ? backgroundName(choices.profession()) : "";
        StartClubWords.Card words = StartClubWords.of(choices.club(), startPeers.isEmpty()
                ? List.of(choices.club()) : startPeers);
        return LanguageModLoader.format("uxp21_why_start", role, choices.club().getName(),
                day != null ? GameFormat.longDate(day) : "", words.expectsWord());
    }

    /** FIX-SEASON-YEARS: the row's one short line, league shape and start date */
    private String rowLine(SeasonOption option) {
        List<String> parts = new ArrayList<>();
        int[] shape = builder.leagueShape(option.season());
        if (shape[0] > 0) {
            parts.add(LanguageModLoader.format("newcareer_season_league", Integer.toString(shape[0]),
                    Integer.toString(shape[1])));
        }
        if (option.startDate() != null) {
            parts.add(LanguageModLoader.format("newcareer_season_starts", GameFormat.longDate(option.startDate())));
        }
        return String.join(" · ", parts);
    }

    /** FIX-SEASON-YEARS: the picked row's details under the cards, so the year card stays short */
    private void fillSeasonDetails() {
        if (seasonDetails == null) {
            return;
        }
        seasonDetails.clearChildren();
        Season chosen = choices.season();
        SeasonOption option = null;
        for (SeasonOption o : seasons) {
            if (chosen != null && o.season().getDataId() != null && o.season().getDataId().equals(chosen.getDataId())) {
                option = o;
            }
        }
        if (option == null) {
            return;
        }
        Table into = seasonDetails;
        into.add(new WrapLabel(LanguageModLoader.format("newcareer_season_picked", option.name()),
                skin.smallAccentStyle)).growX().left().minWidth(WrapLabel.narrowest()).row();
        String about = description(option);
        if (about != null) {
            Label description = new WrapLabel(about, skin.dimStyle);
            description.setName("season-description");
            description.setWrap(true);
            into.add(description).growX().left().minWidth(WrapLabel.narrowest()).padTop(UiTheme.space("xs")).row();
        }
        // NG-WORLD (DIV-03): how well the season is researched, a word + stars and one "why" line
        if (option.research() != null) {
            ResearchDepth.Counts research = option.research();
            VisTable depth = new VisTable();
            depth.setName("research-depth");
            Label word = new WrapLabel(text(research.wordKey()), skin.smallTextStyle);
            word.setName("research-word");
            depth.add(word).left().padRight(UiTheme.space("sm"));
            if (research.stars() > 0) {
                depth.add(new StarRating(research.rating())).left();
            }
            into.add(depth).left().padTop(UiTheme.space("sm")).row();
            if (research.clubs() > 0) {
                Label why = new WrapLabel(LanguageModLoader.format("research_depth_why",
                        Integer.toString(research.squadsNamed()), Integer.toString(research.clubs()),
                        Integer.toString(research.sourcedPercent()), Integer.toString(research.birthsPercent())),
                        skin.smallDimStyle);
                why.setName("research-why");
                why.setWrap(true);
                into.add(why).growX().left().minWidth(WrapLabel.narrowest()).padTop(UiTheme.space("xxs")).row();
                // FIX-NAMED-COUNT: the top division apart, so the background lower divisions don't hide it
                for (ResearchDepth.Top top : research.tops()) {
                    Label topLine = new WrapLabel(LanguageModLoader.format("research_depth_top", top.name(),
                            Integer.toString(top.squadsNamed()), Integer.toString(top.clubs())),
                            skin.smallDimStyle);
                    topLine.setName("research-top");
                    topLine.setWrap(true);
                    into.add(topLine).growX().left().minWidth(WrapLabel.narrowest()).padTop(UiTheme.space("xxs")).row();
                }
            }
        }
        // HON-c: how much of this world is history, always shown (it informs the pick; the in-game estimate switch does not apply)
        honestyCard(into, HonestyShare.of(game.getSession().database().getGameData(), option.season().getDataId()),
                "honesty-card");
        // START-1892: what the League looks like when the career begins (divisions and clubs, from the data)
        int[] shape = builder.leagueShape(option.season());
        if (shape[0] > 0) {
            Label league = new WrapLabel(LanguageModLoader.format("newcareer_season_league",
                    Integer.toString(shape[0]), Integer.toString(shape[1])), skin.smallTextStyle);
            league.setName("season-league");
            league.setWrap(true);
            into.add(league).growX().left().minWidth(WrapLabel.narrowest()).padTop(UiTheme.space("xxs")).row();
        }
        // START65-13: the laws of the season, from EraRules (nothing for an era without substitutes: 1888)
        Label laws = lawsLine(option);
        if (laws != null) {
            into.add(laws).growX().left().minWidth(WrapLabel.narrowest()).padTop(UiTheme.space("xxs")).row();
        }
        StringBuilder line = new StringBuilder();
        if (option.startDate() != null) {
            line.append(LanguageModLoader.format("newcareer_season_starts", GameFormat.longDate(option.startDate())));
        }
        if (option.urlSource() != null && !option.urlSource().isEmpty()) {
            line.append(line.length() > 0 ? " · " : "")
                    .append(LanguageModLoader.format("newcareer_season_sources", text("newgame_source_wikipedia")));
        }
        into.add(new WrapLabel(line.toString(), skin.smallDimStyle)).growX().left().minWidth(WrapLabel.narrowest())
                .padTop(UiTheme.space("sm")).row();
        carryOnChoice(into, option);
    }

    /** HON-c: a word + stars of how much is history, the shares of men as a second line, the rule as a tooltip */
    private void honestyCard(Table into, HonestyShare.Counts honesty, String name) {
        VisTable card = new VisTable();
        card.setName(name);
        card.defaults().left();
        Label word = new WrapLabel(text(honesty.wordKey()), skin.smallTextStyle);
        word.setName("honesty-word");
        VisTable head = new VisTable();
        head.add(word).left().padRight(UiTheme.space("sm"));
        if (honesty.stars() > 0) {
            head.add(new StarRating(honesty.rating())).left();
        }
        card.add(head).left().row();
        com.rndmodgames.futtoboru.ui.UiTooltips.tip(card, "honesty_why");
        if (honesty.men() > 0) {
            int[] pct = honesty.percents();
            Label line = new WrapLabel(LanguageModLoader.format("honesty_men", Integer.toString(pct[0]),
                    Integer.toString(pct[1]), Integer.toString(pct[2])), skin.smallDimStyle);
            line.setName("honesty-men");
            line.setWrap(true);
            card.add(line).growX().left().minWidth(WrapLabel.narrowest()).padTop(UiTheme.space("xxs")).row();
        }
        into.add(card).growX().left().minWidth(WrapLabel.narrowest()).padTop(UiTheme.space("xs")).row();
    }

    /** FIX-SEASON-YEARS: the season step's details area (null on the other steps) */
    private VisTable seasonDetails;

    // step 2: saved managers on the left, the form on the right
    private void buildManager(Table content) {
        intro(content, "newcareer_intro_manager");
        VisTable row = new VisTable();
        row.top().left();

        VisTable list = new VisTable();
        list.top().left();
        list.defaults().left().growX().padBottom(UiTheme.space("xs"));
        list.add(caption("newcareer_saved_managers")).row();
        if (managers.isEmpty()) {
            list.add(new WrapLabel(text("newcareer_no_saved_managers"), skin.smallDimStyle)).row();
        }
        for (SavedManager saved : managers) {
            Button card = card(saved, () -> {
                selectedManager = saved;
                creatingManager = false;
                choices.manager(saved.person());
                rebuildLater();
            });
            Person person = saved.person();
            Label name = new WrapLabel(fullName(person), skin.textStyle);
            name.setEllipsis(true);
            card.add(name).left().growX().minWidth(UiTheme.space("none")).row();
            Label sub = new WrapLabel(managerLine(person), skin.smallDimStyle);
            sub.setEllipsis(true);
            card.add(sub).left().growX().minWidth(UiTheme.space("none"));
            list.add(card).row();
        }
        Button create = card(Boolean.TRUE, () -> {
            creatingManager = true;
            rebuildLater();
        });
        create.setName("new-manager");
        create.add(new WrapLabel(text("newcareer_new_manager"), skin.accentStyle)).left().growX();
        list.add(create).row();
        float listWidth = UiTheme.size("newcareer.list.w");
        shareWidth(row.add(list), listWidth).minWidth(listWidth / 2).top().padRight(UiTheme.space("lg"));

        if (creatingManager) {
            row.add(managerForm()).top().left().growX().minWidth(UiTheme.space("none"));
        }
        content.add(row).left().growX();
    }

    private Table managerForm() {
        VisTable form = new VisTable();
        form.top().left();
        form.defaults().left().padBottom(UiTheme.space("xs"));
        float fieldWidth = UiTheme.size("newcareer.field.w");

        form.add(new WrapLabel(text("newcareer_first_name"), skin.smallDimStyle)).padRight(UiTheme.space("md"));
        form.add(new WrapLabel(text("last_name"), skin.smallDimStyle)).row();
        // PT1-02: the two columns share the room: at most fieldWidth each, narrower when the window is
        shareWidth(form.add(firstNameField), fieldWidth).padRight(UiTheme.space("md")).padBottom(UiTheme.space("md"));
        shareWidth(form.add(lastNameField), fieldWidth).padBottom(UiTheme.space("md")).row();
        form.add(new WrapLabel(text("newcareer_birth_date"), skin.smallDimStyle)).colspan(2).row();
        birthDate.setCareerStartYear(careerStartYear());
        form.add(birthDate).colspan(2).padBottom(UiTheme.space("md")).row();
        Country home = NewCareerBuilder.birthCountry(choices.countries(), choices.season(),
                game.getSession().database().getCountries());
        if (home != null && home != birthDefault
                && (birthDefault == null || placeOfBirth.getSelectedCountry() == birthDefault)) {
            placeOfBirth.selectCountry(home);
            birthDefault = home;
        }
        form.add(new WrapLabel(text("place_of_birth"), skin.smallDimStyle)).colspan(2).row();
        placeOfBirth.setBoxWidth(fieldWidth);
        form.add(placeOfBirth).colspan(2).minWidth(UiTheme.space("none")).padBottom(UiTheme.space("md")).row();
        addBackgroundPick(form, fieldWidth);

        TextButton create = new VisTextButton(text("create_manager"));
        create.addListener(changed(this::createManager));
        VisTable actions = new VisTable();
        actions.add(create).left().padRight(UiTheme.space("md"));
        Label note = new WrapLabel(text("newcareer_manager_saved_note"), skin.smallDimStyle);
        note.setEllipsis(true);
        actions.add(note).left().growX().minWidth(UiTheme.space("none"));
        form.add(actions).colspan(2).growX().minWidth(UiTheme.space("none")).row();

        formErrors = new WrapLabel("", skin.dangerTextStyle);
        formErrors.setWrap(true);
        form.add(formErrors).colspan(2).growX().minWidth(UiTheme.space("none")).maxWidth(fieldWidth * 2)
                .padTop(UiTheme.space("sm")).row();
        return form;
    }

    /** CAREER-07: the five backgrounds as a pick (default clerk) with the era line and the effects in words and stars */
    private void addBackgroundPick(VisTable form, float fieldWidth) {
        form.add(new WrapLabel(text("career_background"), skin.smallDimStyle)).colspan(2).row();
        String keep = selectedBackgroundId();
        backgroundIds.clear();
        com.badlogic.gdx.utils.Array<String> names = new com.badlogic.gdx.utils.Array<>();
        Country startCountry = NewCareerBuilder.birthCountry(choices.countries(), choices.season(),
                game.getSession().database().getCountries());
        List<Backgrounds.Background> offered = Backgrounds.forStart(
                startCountry != null ? startCountry.getDataId() : null, NewCareerBuilder.startDay(choices.season()));
        backgroundDefault = Backgrounds.defaultOf(offered);
        for (Backgrounds.Background b : offered) {
            backgroundIds.add(b.id());
            names.add(Backgrounds.name(b));
        }
        for (com.badlogic.gdx.scenes.scene2d.EventListener l : backgroundBox.getListeners()) {
            if (l instanceof com.badlogic.gdx.scenes.scene2d.utils.ChangeListener) {
                backgroundBox.removeListener(l);
            }
        }
        backgroundBox.setItems(names);
        int index = backgroundIds.indexOf(keep);
        backgroundBox.setSelectedIndex(Math.max(0, index >= 0 ? index : backgroundIds.indexOf(backgroundDefault)));
        backgroundBox.setName("background-box");
        backgroundInfo = new WrapLabel("", skin.smallDimStyle);
        backgroundInfo.setWrap(true);
        backgroundBox.addListener(changed(this::showBackground));
        showBackground();
        form.add(backgroundBox).colspan(2).left().width(fieldWidth).padBottom(UiTheme.space("xs")).row();
        form.add(backgroundInfo).colspan(2).growX().minWidth(UiTheme.space("none")).maxWidth(fieldWidth * 2)
                .padBottom(UiTheme.space("md")).row();
    }

    private String selectedBackgroundId() {
        int i = backgroundBox.getSelectedIndex();
        return i >= 0 && i < backgroundIds.size() ? backgroundIds.get(i) : backgroundDefault;
    }

    private void showBackground() {
        Backgrounds.Background b = Backgrounds.get(selectedBackgroundId());
        if (b == null || backgroundInfo == null) {
            return;
        }
        backgroundInfo.setText(Backgrounds.description(b) + "\n" + String.join("\n", Backgrounds.effectLines(b)));
    }

    /** the background box (the layout test picks each one) */
    com.kotcrab.vis.ui.widget.VisSelectBox<String> backgroundBox() {
        return backgroundBox;
    }

    /** the words under the background pick */
    Label backgroundInfo() {
        return backgroundInfo;
    }

    /** a cell at most {@code width} wide that shrinks with its table (PT1-02: nothing widens the step) */
    private static <T extends Actor> com.badlogic.gdx.scenes.scene2d.ui.Cell<T> shareWidth(
            com.badlogic.gdx.scenes.scene2d.ui.Cell<T> cell, float width) {
        return cell.prefWidth(width).maxWidth(width).minWidth(UiTheme.space("none")).fillX();
    }

    /** the year the chosen season starts (before one is chosen: the newest start card's year, from the data) */
    private int careerStartYear() {
        Season season = choices.season();
        if (season != null && season.getStartDate() != null) {
            return season.getStartDate().getYear();
        }
        java.time.LocalDateTime newest = null;
        if (seasons != null) {
            for (SeasonOption o : seasons) {
                if (o.startDate() != null && (newest == null || o.startDate().isAfter(newest))) {
                    newest = o.startDate();
                }
            }
        }
        return newest != null ? newest.getYear() : java.time.LocalDate.now().getYear();
    }

    // step 3: a card per country, with what it adds
    private void buildWorld(Table content) {
        intro(content, "newcareer_intro_world");
        FlowGrid grid = new FlowGrid(UiTheme.size("newcareer.country.w"), UiTheme.space("none"), UiTheme.space("sm"));
        grid.setName("card-grid");
        boolean abroadShown = false;
        for (CountryOption option : countries) {
            if (option.background() && !abroadShown) {
                // WORLD-AIONLY: the AI-only background leagues, their own group below the tickable countries
                abroadShown = true;
                content.add(grid).growX().left().row();
                content.add(caption("newcareer_abroad")).left().padTop(UiTheme.space("md"))
                        .padBottom(UiTheme.space("xs")).row();
                grid = new FlowGrid(UiTheme.size("newcareer.country.w"), UiTheme.space("none"), UiTheme.space("sm"));
                grid.setName("abroad-grid");
            }
            Button card = card(option.country(), () -> {
                toggleCountry(option.country());
                refresh();
            });
            card.setName(option.background() ? "abroad-" + option.country().getDataId() : card.getName());
            card.setDisabled(!option.available());
            VisCheckBox tick = new VisCheckBox("");
            tick.setName("tick");
            tick.setTouchable(Touchable.disabled);
            tick.setDisabled(!option.available());
            card.add(tick).padRight(UiTheme.space("md"));
            VisTable words = new VisTable();
            words.defaults().left();
            words.add(new WrapLabel(nameOf(option.country()), skin.textStyle)).row();
            Label adds = new WrapLabel(countryLine(option), skin.smallDimStyle);
            adds.setWrap(true);
            words.add(adds).growX().row();
            if (option.available() && choices.season() != null) {
                honestyCard(words, HonestyShare.of(game.getSession().database().getGameData(),
                        choices.season().getDataId(), option.country().getDataId()), "honesty-" + option.country().getDataId());
            }
            card.add(words).growX().left();
            grid.addActor(card);
        }
        content.add(grid).growX().left().row();
        // SET-PRESET: the Realism preset dial sets the world options below it; a hand change turns it to Custom
        content.add(caption("newgame_preset")).left().padTop(UiTheme.space("md")).padBottom(UiTheme.space("xs")).row();
        RealismPreset[] presets = RealismPreset.values();
        String[] presetLabels = new String[presets.length];
        for (int i = 0; i < presets.length; i++) {
            presetLabels[i] = text(presets[i].labelKey());
        }
        presetChoice = skin.segmented(presetLabels, choices.preset().ordinal(), this::pickPreset);
        presetChoice.setName("preset-dial");
        content.add(presetChoice).left().row();
        presetWhy = new WrapLabel(text(choices.preset().whyKey()), skin.smallDimStyle);
        presetWhy.setName("preset-why");
        presetWhy.setWrap(true);
        shareWidth(content.add(presetWhy), UiTheme.size("newcareer.content.w")).padTop(UiTheme.space("xs")).row();
        buildLeagueDetailRow(content);
        // W-01 (D63): the world setting, fixed for the career; a preset sets it, a hand pick turns the dial to Custom
        content.add(caption("world_mode")).left().padTop(UiTheme.space("md")).padBottom(UiTheme.space("xs")).row();
        WorldMode[] modes3 = WorldMode.values();
        String[] modeLabels = new String[modes3.length];
        for (int i = 0; i < modes3.length; i++) {
            modeLabels[i] = text(modes3[i].labelKey());
        }
        worldModeChoice = skin.segmented(modeLabels, choices.worldMode().ordinal(), this::pickWorldMode);
        worldModeChoice.setName("world-mode-dial");
        content.add(worldModeChoice).left().row();
        worldModeWhy = new WrapLabel(worldModeWhyText(), skin.smallDimStyle);
        worldModeWhy.setName("world-mode-why");
        worldModeWhy.setWrap(true);
        shareWidth(content.add(worldModeWhy), UiTheme.size("newcareer.content.w")).padTop(UiTheme.space("xs")).row();
        ruleBook = new VisTable();
        ruleBook.setName("rule-book");
        ruleBook.top().left();
        content.add(ruleBook).left().row();
        fillRuleBook();
        // DIFF-01 (D67): the difficulty; Normal is the vision, Easy and Hard are named aids and burdens, all in words
        content.add(caption("difficulty")).left().padTop(UiTheme.space("md")).padBottom(UiTheme.space("xs")).row();
        Difficulty[] levels = Difficulty.values();
        String[] levelLabels = new String[levels.length];
        for (int i = 0; i < levels.length; i++) {
            levelLabels[i] = text(levels[i].labelKey());
        }
        difficultyChoice = skin.segmented(levelLabels, choices.difficulty().ordinal(), this::pickDifficulty);
        difficultyChoice.setName("difficulty-dial");
        content.add(difficultyChoice).left().row();
        difficultyWhy = new WrapLabel(difficultyWhyText(), skin.smallDimStyle);
        difficultyWhy.setName("difficulty-why");
        difficultyWhy.setWrap(true);
        shareWidth(content.add(difficultyWhy), UiTheme.size("newcareer.content.w")).padTop(UiTheme.space("xs")).row();
        difficultyTable = new VisTable();
        difficultyTable.setName("difficulty-table");
        fillDifficultyTable();
        shareWidth(content.add(difficultyTable), UiTheme.size("newcareer.content.w")).left().padTop(UiTheme.space("xs"))
                .row();
        // CRAM-INFLATION: money and inflation, a world option fixed at New Game
        content.add(caption("inflation")).left().padTop(UiTheme.space("md")).padBottom(UiTheme.space("xs")).row();
        String[] modes = new String[Inflation.MODES.length];
        for (int i = 0; i < modes.length; i++) {
            modes[i] = text(Inflation.labelKey(Inflation.MODES[i]));
        }
        inflationChoice = skin.segmented(modes, java.util.Arrays.asList(Inflation.MODES).indexOf(Inflation.selectedId()),
                this::pickInflation);
        inflationChoice.setName("inflation-choice");
        content.add(inflationChoice).left().row();
        Label inflationHint = new WrapLabel(text("inflation_hint"), skin.smallDimStyle);
        inflationHint.setWrap(true);
        shareWidth(content.add(inflationHint), UiTheme.size("newcareer.content.w")).padTop(UiTheme.space("xs")).row();
        // E06-PLUMB: the match engine of the world, fixed for the save (the instant result is the fallback)
        // E06-FLIP (D53): the ECS engine is the default; the instant result stays a mode the player can pick
        content.add(caption("newcareer_engine")).left().padTop(UiTheme.space("md")).padBottom(UiTheme.space("xs")).row();
        ShellChoice engineChoice = skin.segmented(new String[] { text("match_engine_classic"), text("match_engine_new") },
                choices.ecsEngine() ? 1 : 0, this::pickEngine);
        engineChoice.setName("engine-choice");
        content.add(engineChoice).left().row();
        engineWhy = new WrapLabel(text(engineWhyKey(choices.ecsEngine())), skin.smallDimStyle);
        engineWhy.setName("engine-why");
        engineWhy.setWrap(true);
        shareWidth(content.add(engineWhy), UiTheme.size("newcareer.content.w")).padTop(UiTheme.space("xs")).row();
        Label engineHint = new WrapLabel(text("newcareer_engine_hint"), skin.smallDimStyle);
        engineHint.setName("engine-hint");
        engineHint.setWrap(true);
        shareWidth(content.add(engineHint), UiTheme.size("newcareer.content.w")).padTop(UiTheme.space("xs")).row();
        // TAC-13: the anachronism option lifts the era gates of the tactic steps (off by default; labelled everywhere)
        content.add(caption("newcareer_anachronism")).left().padTop(UiTheme.space("md")).padBottom(UiTheme.space("xs"))
                .row();
        final VisCheckBox anachronism = new VisCheckBox(text("newcareer_anachronism_on"));
        anachronism.setName("anachronism-choice");
        anachronism.setProgrammaticChangeEvents(false);
        anachronism.setChecked(choices.anachronism());
        anachronism.addListener(changed(() -> pickAnachronism(anachronism.isChecked())));
        content.add(anachronism).left().row();
        Label anachronismHint = new WrapLabel(text("newcareer_anachronism_hint"), skin.smallDimStyle);
        anachronismHint.setName("anachronism-hint");
        anachronismHint.setWrap(true);
        shareWidth(content.add(anachronismHint), UiTheme.size("newcareer.content.w")).padTop(UiTheme.space("xs")).row();
        // RG-7 (REGENS section 7): regens on or off, how many of the newcomers they are, and how far back templates reach
        content.add(caption("regen_title")).left().padTop(UiTheme.space("md")).padBottom(UiTheme.space("xs")).row();
        regensChoice = skin.segmented(new String[] { text("regen_on"), text("regen_off") }, choices.regens() ? 0 : 1,
                index -> pickRegens(index == 0));
        regensChoice.setName("regens-choice");
        content.add(regensChoice).left().row();
        RegenShare[] shares = RegenShare.values();
        String[] shareLabels = new String[shares.length];
        for (int i = 0; i < shares.length; i++) {
            shareLabels[i] = text(shares[i].labelKey());
        }
        content.add(caption("regen_share")).left().padTop(UiTheme.space("sm")).padBottom(UiTheme.space("xs")).row();
        regenShareChoice = skin.segmented(shareLabels, choices.regenShare().ordinal(),
                index -> pickRegenShare(RegenShare.values()[index]));
        regenShareChoice.setName("regen-share-dial");
        content.add(regenShareChoice).left().row();
        regenWhy = new WrapLabel(regenWhyText(), skin.smallDimStyle);
        regenWhy.setName("regen-why");
        regenWhy.setWrap(true);
        shareWidth(content.add(regenWhy), UiTheme.size("newcareer.content.w")).padTop(UiTheme.space("xs")).row();
        // RG-11 (REGENS Q3): the archives of the mod folder, each opt-in for this career (shown only when installed)
        regenArchiveBoxes.clear();
        java.util.List<com.rndmodgames.futtoboru.engine.regen.RegenArchives.Archive> archives =
                com.rndmodgames.futtoboru.engine.regen.RegenArchives.installed();
        if (!archives.isEmpty()) {
            content.add(caption("regen_archives")).left().padTop(UiTheme.space("sm")).padBottom(UiTheme.space("xs"))
                    .row();
            for (com.rndmodgames.futtoboru.engine.regen.RegenArchives.Archive a : archives) {
                final String id = a.id();
                final VisCheckBox box = new VisCheckBox(com.rndmodgames.localization.LanguageModLoader
                        .format("regen_archive_item", a.title(), a.profiles().size()));
                box.setName("regen-archive-" + id);
                box.setProgrammaticChangeEvents(false);
                box.setChecked(choices.regenArchives().contains(id));
                box.setUserObject(a.profiles().isEmpty()); // an archive that loaded no profile stays greyed
                box.setDisabled(!choices.regens() || a.profiles().isEmpty());
                box.addListener(changed(() -> pickRegenArchive(id, box.isChecked())));
                regenArchiveBoxes.put(id, box);
                box.getLabel().setWrap(true); // a long modder's title wraps inside the column
                box.getLabelCell().growX();
                shareWidth(content.add(box), UiTheme.size("newcareer.content.w")).left().row();
            }
            Label archivesHint = new WrapLabel(text("regen_archives_hint"), skin.smallDimStyle);
            archivesHint.setName("regen-archives-hint");
            archivesHint.setWrap(true);
            shareWidth(content.add(archivesHint), UiTheme.size("newcareer.content.w")).padTop(UiTheme.space("xs"))
                    .row();
        }
        // RG-19 (REGENS section 12): the youth dates, placeholder dates by default (Q-P5-5)
        content.add(caption("rg19_youth_title")).left().padTop(UiTheme.space("sm")).padBottom(UiTheme.space("xs")).row();
        youthChoice = skin.segmented(new String[] { text("rg19_youth_placeholder"), text("rg19_youth_sourced") },
                choices.youthSourcedOnly() ? 1 : 0, index -> pickYouthDates(index == 1));
        youthChoice.setName("youth-dates-choice");
        youthChoice.setDisabled(!choices.regens());
        content.add(youthChoice).left().row();
        youthWhy = new WrapLabel(text("rg19_youth_why"), skin.smallDimStyle);
        youthWhy.setName("youth-dates-why");
        youthWhy.setWrap(true);
        shareWidth(content.add(youthWhy), UiTheme.size("newcareer.content.w")).padTop(UiTheme.space("xs")).row();
        // RG-7b (REGENS section 7): press hype, On by default
        content.add(caption("hype_title")).left().padTop(UiTheme.space("sm")).padBottom(UiTheme.space("xs")).row();
        hypeChoice = skin.segmented(new String[] { text("regen_on"), text("regen_off") }, choices.hype() ? 0 : 1,
                index -> pickHype(index == 0));
        hypeChoice.setName("hype-choice");
        content.add(hypeChoice).left().row();
        hypeWhy = new WrapLabel(text("hype_why"), skin.smallDimStyle);
        hypeWhy.setName("hype-why");
        hypeWhy.setWrap(true);
        shareWidth(content.add(hypeWhy), UiTheme.size("newcareer.content.w")).padTop(UiTheme.space("xs")).row();
        // NG-WORLD (DIV-02): the world seed, drawn by default, rolled by the dice or typed to replay a world
        content.add(caption("newcareer_seed")).left().padTop(UiTheme.space("md")).padBottom(UiTheme.space("xs")).row();
        VisTable seedRow = new VisTable();
        seedRow.setName("seed-row");
        shareWidth(seedRow.add(seedField), UiTheme.size("newcareer.seed.w")).padRight(UiTheme.space("sm"));
        TextButton roll = new VisTextButton(text("newcareer_seed_roll"));
        roll.setName("seed-roll");
        roll.addListener(changed(this::rollSeed));
        seedRow.add(roll);
        content.add(seedRow).left().row();
        Label seedHint = new WrapLabel(text("newcareer_seed_hint"), skin.smallDimStyle);
        seedHint.setWrap(true);
        shareWidth(content.add(seedHint), UiTheme.size("newcareer.content.w")).padTop(UiTheme.space("xs")).row();
    }

    /** LD-06: the league detail of the World step (the plan of the chosen countries' levels) */
    private LeagueDetailPlan detailPlan;
    private ShellChoice detailPresetChoice;
    private Label detailPresetWhy;
    private VisTable detailRows;

    /**
     * LD-06 (D73, LEAGUE_DETAIL section 3.3): the league detail of the world: a preset dial (Historical world, Home only,
     * Deep world, Custom) with its why line, then one row per loaded level of each chosen country (a detail picker in
     * words + stars, D46, and a playable toggle where the detail allows it), the World size, the playable clubs and the
     * checks in words. A hand change turns the dial to Custom.
     */
    private void buildLeagueDetailRow(Table content) {
        content.add(caption("league_detail_label")).left().padTop(UiTheme.space("md")).padBottom(UiTheme.space("xs"))
                .row();
        detailPlan = builder.leagueDetailPlan(choices, this::nameOf);
        List<String> ids = detailPlan.presetIds();
        String[] labels = new String[ids.size()];
        for (int i = 0; i < labels.length; i++) {
            labels[i] = LeagueDetailWords.presetWord(ids.get(i));
        }
        detailPresetChoice = skin.segmented(labels, detailPlan.presetIndex(), this::pickLeagueDetailPreset);
        detailPresetChoice.setName("league-detail-dial");
        content.add(detailPresetChoice).left().row();
        detailPresetWhy = new WrapLabel("", skin.smallDimStyle);
        detailPresetWhy.setName("league-detail-why");
        detailPresetWhy.setWrap(true);
        shareWidth(content.add(detailPresetWhy), UiTheme.size("newcareer.content.w")).padTop(UiTheme.space("xs")).row();
        detailRows = new VisTable();
        detailRows.setName("league-detail-row");
        detailRows.top().left();
        shareWidth(content.add(detailRows), UiTheme.size("newcareer.content.w")).left().padTop(UiTheme.space("xs"))
                .row();
        Label hint = new WrapLabel(text("league_detail_hint"), skin.smallDimStyle);
        hint.setName("league-detail-hint");
        hint.setWrap(true);
        shareWidth(content.add(hint), UiTheme.size("newcareer.content.w")).padTop(UiTheme.space("xs")).row();
        fillLeagueDetail();
    }

    /** LD-06: the level rows, totals and checks for the plan as it stands (the dial and why line follow it) */
    private void fillLeagueDetail() {
        if (detailRows == null || detailPlan == null) {
            return;
        }
        detailPresetChoice.select(detailPlan.presetIndex());
        String id = detailPlan.custom() ? LeagueDetailPlan.CUSTOM : choices.leagueDetail();
        detailPresetWhy.setText(LeagueDetailWords.presetWhy(id));
        detailRows.clearChildren();
        detailRows.defaults().left();
        String country = null;
        for (LeagueDetailPlan.Row r : detailPlan.rows()) {
            LeagueDetailPlan.Level l = r.level();
            if (!l.country().equals(country)) {
                country = l.country();
                Label name = new WrapLabel(l.countryName(), skin.textStyle);
                detailRows.add(name).colspan(3).left().padTop(UiTheme.space("xs")).row();
            }
            detailRows.add(levelRow(r)).colspan(3).growX().row();
        }
        if (detailPlan.rows().isEmpty()) {
            detailRows.add(dimLine("league-detail-empty", text("league_detail_no_levels"))).colspan(3).growX().row();
        }
        List<String> roads = builder.regionalRoads(choices); // ARG67-09: how regional leagues' clubs reach the Nacional
        for (int i = 0; i < roads.size(); i++) {
            detailRows.add(dimLine("detail-road-" + i, roads.get(i))).colspan(3).growX().minWidth(UiTheme.space("none"))
                    .row();
        }
        detailRows.add(dimLine("league-detail-size",
                LanguageModLoader.format("league_detail_size_line", detailPlan.worldSizeText()))).colspan(3).growX()
                .padTop(UiTheme.space("xs")).row();
        detailRows.add(dimLine("league-detail-clubs",
                GameFormat.plural("league_detail_playable_clubs", detailPlan.playableClubs()))).colspan(3).growX()
                .row();
        List<String> problems = detailPlan.problemLines();
        for (int i = 0; i < problems.size(); i++) {
            Label check = new WrapLabel(problems.get(i), skin.smallAccentStyle);
            check.setName(i == 0 ? "league-detail-check" : "league-detail-check-" + i);
            check.setWrap(true);
            detailRows.add(check).colspan(3).growX().minWidth(UiTheme.space("none")).row();
        }
    }

    /** LD-06: one level: its divisions, the detail picker, the playable toggle, and the why line under them */
    private VisTable levelRow(LeagueDetailPlan.Row r) {
        LeagueDetailPlan.Level l = r.level();
        String tag = l.country() + "-" + l.level();
        VisTable row = new VisTable();
        row.setName("detail-row-" + tag);
        row.defaults().left();
        Label name = new WrapLabel(LeagueDetailPlan.placeOf(l), skin.smallDimStyle);
        name.setWrap(true);
        row.add(name).growX().minWidth(UiTheme.space("none")).padRight(UiTheme.space("sm"));
        com.kotcrab.vis.ui.widget.VisSelectBox<String> detail = new com.kotcrab.vis.ui.widget.VisSelectBox<>();
        detail.setName("detail-" + tag);
        String[] words = new String[Detail.values().length];
        for (Detail d : Detail.values()) {
            words[d.ordinal()] = LeagueDetailWords.detailWithStars(d);
        }
        detail.setItems(words);
        detail.setSelectedIndex(r.value().detail().ordinal());
        detail.addListener(changed(() -> pickLevelDetail(l.key(), Detail.values()[detail.getSelectedIndex()])));
        row.add(detail).padRight(UiTheme.space("sm"));
        final VisCheckBox playable = new VisCheckBox(text("league_detail_playable"));
        playable.setName("playable-" + tag);
        playable.setProgrammaticChangeEvents(false);
        playable.setChecked(r.value().playable());
        playable.setDisabled(!r.playableAllowed());
        playable.addListener(changed(() -> pickLevelPlayable(l.key(), playable.isChecked())));
        row.add(playable).row();
        String why = text(r.value().detail().whyKey());
        if (!r.value().playable()) {
            why = why + ". " + text(r.playableAllowed() ? "league_detail_ai_why" : "league_detail_below_quick_why");
        }
        Label whyLine = new WrapLabel(why, skin.smallDimStyle);
        whyLine.setName("detail-why-" + tag);
        whyLine.setWrap(true);
        row.add(whyLine).colspan(3).growX().minWidth(UiTheme.space("none")).row();
        return row;
    }

    private Label dimLine(String name, String words) {
        Label line = new WrapLabel(words, skin.smallDimStyle);
        line.setName(name);
        line.setWrap(true);
        return line;
    }

    /** LD-06: a league-detail preset picked on the dial: its rows, no hand changes (Custom keeps the rows) */
    void pickLeagueDetailPreset(int index) {
        List<String> ids = detailPlan.presetIds();
        if (index >= 0 && index < ids.size()) {
            detailPlan.pickPreset(ids.get(index));
        }
        showLeagueDetail();
    }

    /** LD-06: a level's detail picked by hand: the dial turns to Custom */
    void pickLevelDetail(String key, Detail detail) {
        detailPlan.setDetail(key, detail);
        showLeagueDetail();
    }

    /** LD-06: a level's playable toggle set by hand: the dial turns to Custom */
    void pickLevelPlayable(String key, boolean playable) {
        detailPlan.setPlayable(key, playable);
        showLeagueDetail();
    }

    /** LD-06: the league detail as it stands (the plan the test reads) */
    LeagueDetailPlan leagueDetailPlan() {
        return detailPlan;
    }

    private void showLeagueDetail() {
        fillLeagueDetail();
        if (summary != null) {
            fillSummary();
        }
    }

    /** SET-PRESET: a preset picked on the dial sets the rows it governs (Custom keeps them) and shows its why line */
    void pickPreset(int index) {
        RealismPreset preset = RealismPreset.values()[index];
        choices.preset(preset);
        preset.apply();
        if (preset.worldMode() != null) {
            choices.worldMode(preset.worldMode());
            showWorldMode();
        }
        if (inflationChoice != null) {
            inflationChoice.select(java.util.Arrays.asList(Inflation.MODES).indexOf(Inflation.selectedId()));
        }
        showPreset();
    }

    /** W-01: the world setting picked by hand: kept for the career; the preset dial turns to Custom unless a preset sets it */
    void pickWorldMode(int index) {
        WorldMode mode = WorldMode.values()[index];
        choices.worldMode(mode);
        if (choices.preset().worldMode() != mode) {
            choices.preset(RealismPreset.afterHandChange());
        }
        showWorldMode();
        showPreset();
    }

    /** W-01: the why line of the world setting; Living History and Sandbox say their rules arrive as today */
    private String worldModeWhyText() {
        String sub = choices.worldMode().subtitleKey();
        if (choices.worldMode() == WorldMode.SANDBOX) { // UXP-25: the pitch of a sandbox, like the pitch of a start
            return text(sub) + ". " + text("uxp25_pitch_sandbox");
        }
        String why = text(choices.worldMode().whyKey());
        return sub == null ? why : text(sub) + ". " + why;
    }

    /** DIFF-01: the difficulty picked; its why line and the modifier table follow (the preset dial is not touched) */
    void pickDifficulty(int index) {
        choices.difficulty(Difficulty.values()[index]);
        choices.rpgPicks().clear(); // DIFF-04: picks belong to Custom only
        if (difficultyChoice != null) {
            difficultyChoice.select(choices.difficulty().ordinal());
        }
        if (difficultyWhy != null) {
            difficultyWhy.setText(difficultyWhyText());
        }
        fillDifficultyTable();
        if (summary != null) {
            refresh();
        }
    }

    /** DIFF-01: the subtitle ("A kindly committee") and the one-line why of the chosen level */
    private String difficultyWhyText() {
        Difficulty level = choices.difficulty();
        String why = text(level.whyKey());
        String sub = level.subtitleKey();
        return sub == null ? why : text(sub) + ". " + why;
    }

    /** DIFF-01: one row per modifier of the chosen level: what it changes, its value in words, Game aid / Game burden */
    private void fillDifficultyTable() {
        if (difficultyTable == null) {
            return;
        }
        difficultyTable.clearChildren();
        Difficulty level = choices.difficulty();
        float width = UiTheme.size("newcareer.content.w");
        if (level == Difficulty.CUSTOM) {
            fillCustomPanel(width);
            return;
        }
        for (DifficultyMods.Row row : DifficultyMods.rows()) {
            Label name = new WrapLabel(row.name(), skin.textStyle);
            name.setWrap(true);
            Label value = new WrapLabel(DifficultyMods.words(row, level), skin.smallDimStyle);
            value.setWrap(true);
            String tag = row.labelAt(level);
            Label label = new WrapLabel(tag == null ? "" : text(DifficultyMods.labelKey(tag)), skin.smallAccentStyle);
            label.setWrap(true);
            shareWidth(difficultyTable.add(name), width * 0.45f).left().padRight(UiTheme.space("sm"));
            shareWidth(difficultyTable.add(value), width * 0.30f).left().padRight(UiTheme.space("sm"));
            shareWidth(difficultyTable.add(label), width * 0.20f).left().row();
        }
    }

    /**
     * DIFF-03: the Custom rows panel: every row with its name, its description, one choice of its Easy / Normal / Hard
     * value in words and its label, then the summary line ("Custom: easier than Normal in 4 ways").
     */
    private void fillCustomPanel(float width) {
        java.util.Map<String, Double> mods = choices.customMods();
        for (DifficultyMods.Row row : DifficultyMods.rows()) {
            double[] picks = row.picks();
            String[] words = new String[picks.length];
            for (int i = 0; i < picks.length; i++) {
                words[i] = DifficultyMods.words(row, picks[i]);
            }
            int at = row.pickIndex(mods.getOrDefault(row.id(), row.normal()));
            Label name = new WrapLabel(row.name(), skin.textStyle);
            name.setWrap(true);
            Label desc = new WrapLabel(row.description(), skin.smallDimStyle);
            desc.setWrap(true);
            VisTable left = new VisTable();
            left.defaults().left().growX();
            left.add(name).row();
            left.add(desc).row();
            ShellChoice pick = skin.segmented(words, at, index -> pickCustomRow(row.id(), index));
            pick.setName("difficulty-row-" + row.id());
            String tag = at < row.normalIndex() ? "aid" : at > row.normalIndex() ? "burden" : null;
            Label label = new WrapLabel(tag == null ? "" : text(DifficultyMods.labelKey(tag)), skin.smallAccentStyle);
            label.setWrap(true);
            shareWidth(difficultyTable.add(left), width * 0.45f).left().padRight(UiTheme.space("sm"))
                    .padBottom(UiTheme.space("xs"));
            difficultyTable.add(pick).left().padRight(UiTheme.space("sm"));
            shareWidth(difficultyTable.add(label), width * 0.15f).left().row();
        }
        Label sum = new WrapLabel(DifficultyMods.summary(mods), skin.smallAccentStyle);
        sum.setName("difficulty-summary");
        sum.setWrap(true);
        shareWidth(difficultyTable.add(sum), width * 0.9f).colspan(3).left().padTop(UiTheme.space("xs")).row();
        fillPicksPanel(width);
    }

    /**
     * DIFF-04: the RPG picks (Custom only), each with its benefit and its cost in words, labelled "Game aid"; a pick whose
     * system is not built is shown unavailable. A second pick needs a flaw; the picks are fixed once the career starts.
     */
    private void fillPicksPanel(float width) {
        Label head = new WrapLabel(text("rpg_heading"), skin.smallAccentStyle);
        head.setName("rpg-heading");
        head.setWrap(true);
        shareWidth(difficultyTable.add(head), width * 0.9f).colspan(3).left().padTop(UiTheme.space("md")).row();
        Label help = new WrapLabel(text("rpg_help"), skin.smallDimStyle);
        help.setName("rpg-help");
        help.setWrap(true);
        shareWidth(difficultyTable.add(help), width * 0.9f).colspan(3).left().padBottom(UiTheme.space("xs")).row();
        java.util.List<String> picks = choices.rpgPicks();
        for (String id : RpgPicks.ALL) {
            boolean has = picks.stream().anyMatch(e -> RpgPicks.idOf(e).equals(id));
            boolean can = has || RpgPicks.canTake(choices.difficulty(), picks, id, 0);
            VisCheckBox box = new VisCheckBox("");
            box.setName("rpg-pick-" + id);
            box.setChecked(has);
            box.setDisabled(!can);
            box.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    pickRpg(id, box.isChecked());
                }
            });
            String entry = has ? picks.stream().filter(e -> RpgPicks.idOf(e).equals(id)).findFirst().get() : id;
            VisTable left = new VisTable();
            left.defaults().left().growX();
            Label pickName = new WrapLabel(RpgPicks.name(id), skin.textStyle);
            pickName.setWrap(true);
            VisTable nameRow = new VisTable();
            nameRow.add(box).padRight(UiTheme.space("xs"));
            nameRow.add(pickName).growX();
            left.add(nameRow).row();
            if (!RpgPicks.available(id)) {
                Label gone = new WrapLabel(text("rpg_unavailable"), skin.smallDangerStyle);
                gone.setName("rpg-unavailable-" + id);
                gone.setWrap(true);
                left.add(gone).row();
            } else if (!can) {
                Label why = new WrapLabel(text(RpgPicks.isFlaw(id) ? "rpg_why_flaw_taken" : "rpg_why_full"),
                        skin.smallDimStyle);
                why.setWrap(true);
                left.add(why).row();
            }
            VisTable words = new VisTable();
            words.defaults().left().growX();
            Label benefit = new WrapLabel(text("rpg_benefit") + " " + RpgPicks.benefit(entry), skin.smallDimStyle);
            benefit.setWrap(true);
            words.add(benefit).row();
            String cost = RpgPicks.cost(entry);
            if (!cost.isBlank()) {
                Label costLabel = new WrapLabel(text("rpg_cost") + " " + cost, skin.smallDimStyle);
                costLabel.setWrap(true);
                words.add(costLabel).row();
            }
            if (RpgPicks.QUICK_STUDY.equals(id) && has) {
                words.add(skillChoice("rpg-study-up", entry, true)).left().row();
                words.add(skillChoice("rpg-study-down", entry, false)).left().row();
            }
            Label tag = new WrapLabel(text("rpg_game_aid"), skin.smallAccentStyle);
            tag.setWrap(true);
            shareWidth(difficultyTable.add(left), width * 0.35f).left().padRight(UiTheme.space("sm"))
                    .padBottom(UiTheme.space("xs"));
            shareWidth(difficultyTable.add(words), width * 0.45f).left().padRight(UiTheme.space("sm"));
            shareWidth(difficultyTable.add(tag), width * 0.15f).left().row();
        }
    }

    private ShellChoice skillChoice(String name, String entry, boolean up) {
        String[] labels = new String[RpgPicks.STUDY_SKILLS.size()];
        for (int i = 0; i < labels.length; i++) {
            labels[i] = RpgPicks.skillName(RpgPicks.STUDY_SKILLS.get(i));
        }
        String now = up ? RpgPicks.studyUp(entry) : RpgPicks.studyDown(entry);
        ShellChoice choice = skin.segmented(labels, Math.max(0, RpgPicks.STUDY_SKILLS.indexOf(now)), index -> {
            String other = up ? RpgPicks.studyDown(entry) : RpgPicks.studyUp(entry);
            String skill = RpgPicks.STUDY_SKILLS.get(index);
            if (skill.equals(other)) {
                return; // the boosted and the costly skill differ
            }
            String next = up ? RpgPicks.quickStudy(skill, other) : RpgPicks.quickStudy(other, skill);
            choices.rpgPicks().replaceAll(e -> RpgPicks.QUICK_STUDY.equals(RpgPicks.idOf(e)) ? next : e);
            fillDifficultyTable();
        });
        choice.setName(name);
        return choice;
    }

    /** DIFF-04: a pick ticked or unticked at New Career (fixed once the career starts) */
    void pickRpg(String id, boolean on) {
        java.util.List<String> picks = new java.util.ArrayList<>(choices.rpgPicks());
        picks.removeIf(e -> RpgPicks.idOf(e).equals(id));
        if (on && RpgPicks.canTake(choices.difficulty(), picks, id, 0)) {
            picks.add(RpgPicks.QUICK_STUDY.equals(id) ? RpgPicks.quickStudy(RpgPicks.STUDY_SKILLS.get(0),
                    RpgPicks.STUDY_SKILLS.get(2)) : id);
        }
        // a flaw taken away leaves the second pick without its payment: the plain picks fit again
        choices.rpgPicks().clear();
        choices.rpgPicks().addAll(RpgPicks.valid(choices.difficulty(), picks, 0));
        fillDifficultyTable();
        if (summary != null) {
            refresh();
        }
    }

    /** DIFF-03: one Custom row picked (0 = its Easy value); the table and the summary follow */
    void pickCustomRow(String id, int index) {
        DifficultyOptions.pick(choices.customMods(), id, index);
        fillDifficultyTable();
        if (summary != null) {
            refresh();
        }
    }

    /** W-01 (D63 Q2): true when WORLD_DIVERGENCE option B may be picked with the chosen world setting (else greyed) */
    boolean divergenceGuidedAllowed() {
        return WorldOptions.divergenceGuidedAllowed(choices.worldMode());
    }

    /** W-11: the rule book is on the page while the world setting is Sandbox, gone otherwise */
    private void fillRuleBook() {
        if (ruleBook == null) {
            return;
        }
        ruleBook.clear();
        if (choices.worldMode() == WorldMode.SANDBOX) {
            ruleBook.add(caption("sandbox_book")).left().padTop(UiTheme.space("md")).padBottom(UiTheme.space("xs"))
                    .row();
            ruleBook.add(new com.rndmodgames.futtoboru.tables.authority.RuleBookPanel(choices.sandboxPicks(), null,
                    () -> {
                        if (summary != null) {
                            refresh();
                        }
                    })).left().row();
        }
    }

    private void showWorldMode() {
        if (worldModeChoice != null) {
            worldModeChoice.select(choices.worldMode().ordinal());
        }
        if (regenWhy != null) {
            regenWhy.setText(regenWhyText()); // RG-7: the window follows the world setting
        }
        fillRuleBook();
        if (worldModeWhy != null) {
            worldModeWhy.setText(worldModeWhyText());
        }
    }

    /** the bundle key that, when the language has it, words a start season's card ({@code newcareer_season_desc_1893}) */
    static final String SEASON_DESC_KEY = "newcareer_season_desc_";

    /**
     * ARG-PLAY-5: the one line under a season card's name: the language's own line for that start season when it has
     * one (Argentina 1893: the AAFL, its British clubs, amateur), else the season data's description.
     */
    static String description(SeasonOption option) {
        String id = option.season() == null ? null : option.season().getDataId();
        if (id != null) {
            String key = SEASON_DESC_KEY + id;
            String worded = LanguageModLoader.hasValue(key) ? LanguageModLoader.getValue(key) : null; // FIX-FH-ENG: a probe
            if (worded != null && !worded.isEmpty() && !worded.equals(key)) {
                return worded + books(id);
            }
        }
        return option.description();
    }

    /** ARG65-08: a start whose books are kept in its own money says so on its card (the second line, when the language has it) */
    private static String books(String seasonId) {
        String key = SEASON_BOOKS_KEY + seasonId;
        String line = LanguageModLoader.getValue(key);
        return line == null || line.isEmpty() || line.equals(key) ? "" : "\n" + line;
    }

    /** the bundle key of a start season's books line ({@code newcareer_season_books_1965}) */
    static final String SEASON_BOOKS_KEY = "newcareer_season_books_";

    /** START65-13: the "laws of the day" line of a season card, or null when the era lists none. */
    Label lawsLine(SeasonOption option) {
        if (option.startDate() == null) {
            return null;
        }
        // ARG65-09: the laws of the card's own country (Argentina 1965 plays the AFA's rules, not England's)
        String country = com.rndmodgames.futtoboru.engine.country.CountryContext.LEGACY_COUNTRY; // a card of no country
        if (option.season() != null && option.season().getCountries() != null
                && !option.season().getCountries().isEmpty() && option.season().getCountries().get(0) != null) {
            country = option.season().getCountries().get(0).getDataId();
        }
        java.util.List<String> rules = com.rndmodgames.futtoboru.engine.era.SeasonLaws.lines(
                option.startDate().toLocalDate(), country);
        if (rules.isEmpty()) {
            return null;
        }
        Label laws = new WrapLabel(LanguageModLoader.format("newcareer_season_laws", String.join(" ", rules)),
                skin.smallDimStyle);
        laws.setName("season-laws");
        laws.setWrap(true);
        return laws;
    }

    /** START-89: the season cards in order (what the season step shows) */
    List<SeasonOption> seasonOptions() {
        return seasons;
    }

    /** START-89: a season card clicked (its world is built when the database holds another season) */
    void pickSeasonAt(int index) {
        SeasonOption option = seasons.get(index);
        if (option.season() != choices.season()) {
            pickSeason(option.season()); // at once: the tests' hook (the cards show the loading overlay)
        }
    }

    // ------------------------------------------------------------------ CARRY-89b: carry on a career

    /**
     * CARRY-89b: a season that follows another start season offers two starts on its card, "Fresh start" (the season
     * as New Game builds it) and "Carry on my 1888-89 career" (the save picker), and says what a carry-on keeps.
     */
    private void carryOnChoice(Table card, SeasonOption option) {
        SeasonOption from = NewCareerBuilder.carryFrom(seasons, option);
        // SCOT-PLAY-1: a career is carried on in its own country; a card for another country's start offers none
        if (from == null || !builder.startCountries(option.season()).isEmpty()) {
            return;
        }
        final int index = seasons.indexOf(option);
        String fromLabel = Season.label(SeasonCalendar.defaultStartYearOf(from.startDate().toLocalDate()));
        String toLabel = Season.label(SeasonCalendar.defaultStartYearOf(option.startDate().toLocalDate()));
        Label why = new WrapLabel(LanguageModLoader.format("newcareer_carry_why", fromLabel, toLabel),
                skin.smallDimStyle);
        why.setName("carry-why");
        why.setWrap(true);
        card.add(why).growX().left().minWidth(UiTheme.space("none")).padTop(UiTheme.space("sm")).row();
        TextButton fresh = new VisTextButton(text("newcareer_carry_fresh"));
        fresh.setName("carry-fresh");
        fresh.addListener(changed(() -> freshStartAt(index)));
        TextButton carry = skin.primary(new VisTextButton(LanguageModLoader.format("newcareer_carry_on", fromLabel)));
        carry.setName("carry-on");
        carry.addListener(changed(() -> openCarryOn(index)));
        ownClick(fresh);
        ownClick(carry);
        card.add(fresh).growX().padTop(UiTheme.space("xs")).row();
        card.add(carry).growX().padTop(UiTheme.space("xxs"));
    }

    /** a button on a card: its press stays its own (the card under it is not picked as well) */
    private static void ownClick(Actor button) {
        button.addListener(new InputListener() {
            @Override
            public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) {
                event.stop();
                return false;
            }
        });
    }

    /** CARRY-89b: "Fresh start" on a season card: the season picked (its world built), then the next step */
    void freshStartAt(int index) {
        SeasonOption option = seasons.get(index);
        Runnable go = () -> {
            refresh();
            next();
        };
        if (option.season() != choices.season()) {
            pickSeasonLoading(option.season(), go);
        } else {
            go.run();
        }
    }

    /** CARRY-89b: "Carry on my career" on a season card: the save picker for the season before opens */
    void openCarryOn(int index) {
        if (leaving) {
            return;
        }
        leaving = true;
        Gdx.app.postRunnable(() -> game.setScreen(carryOnPicker(index, null)));
    }

    /** CARRY-89b: the save picker for the card at {@code index} (on {@code stage}; null = its own stage) */
    CarryOverSavePicker carryOnPicker(int index, Stage on) {
        SeasonOption option = seasons.get(index);
        SeasonOption from = NewCareerBuilder.carryFrom(seasons, option);
        int fromYear = SeasonCalendar.defaultStartYearOf(from.startDate().toLocalDate());
        return on == null ? new CarryOverSavePicker(game, option.season(), fromYear)
                : new CarryOverSavePicker(game, on, option.season(), fromYear);
    }

    /** POL-18: the preset the dial shows: the picked one, else the one the start rung will really use */
    static DeskPreset shownDesk(NewCareerChoices choices, com.rndmodgames.futtoboru.engine.club.StartPost.Card post) {
        return choices.deskPresetFor(post != null ? post.rung() : null);
    }

    private DeskPreset shownDesk() {
        return shownDesk(choices, builder.startPost(choices));
    }

    /** FIX-DEV7: the presets the dial offers for the start rung (the manager's desk only on the manager rung) */
    List<DeskPreset> offeredDesks() {
        com.rndmodgames.futtoboru.engine.club.StartPost.Card post = builder.startPost(choices);
        return DeskPreset.offered(post != null ? post.rung() : null);
    }

    /** DESK-PRESET: a desk preset picked on the dial, by its place among {@link #offeredDesks()} (its why line follows) */
    void pickDesk(int index) {
        choices.deskPreset(offeredDesks().get(index));
        if (deskWhy != null) {
            deskWhy.setText(text(choices.deskPreset().whyKey()));
        }
    }

    /** START-AUG (D57 Q-G6): the start picked (1 April or August), its why line follows */
    void pickStart(int index) {
        startPicked = true;
        choices.startDate(startOptions().get(index));
        if (startWhy != null) {
            startWhy.setText(startWhyLine(choices.startDate()));
        }
    }

    /** SET-PRESET: the inflation row changed by hand: the dial turns to Custom */
    void pickInflation(int index) {
        Inflation.select(Inflation.MODES[index]);
        choices.preset(RealismPreset.afterHandChange());
        showPreset();
    }

    /** E06-PLUMB: the world's match engine picked (0 = the instant result, 1 = the ECS engine) */
    void pickEngine(int index) {
        choices.ecsEngine(index == 1);
        if (engineWhy != null) {
            engineWhy.setText(text(engineWhyKey(choices.ecsEngine())));
        }
        if (summary != null) {
            refresh();
        }
    }

    /** TAC-13: the anachronism option ticked or cleared (tactic steps outside their era; fixed once the career begins) */
    /** RG-7: regens on or off for the new world; the share dial and the why line follow */
    void pickRegens(boolean on) {
        choices.regens(on);
        showRegens();
    }

    /** RG-7: the regen share picked (a share is kept even while regens are off) */
    void pickRegenShare(RegenShare share) {
        choices.regenShare(share);
        showRegens();
    }

    /** RG-19: only sourced youth dates (true) or placeholder dates too (false, the default) */
    void pickYouthDates(boolean sourcedOnly) {
        choices.youthSourcedOnly(sourcedOnly);
        if (youthChoice != null) {
            youthChoice.select(sourcedOnly ? 1 : 0);
        }
    }

    /** RG-7b: press hype on or off for the new world */
    void pickHype(boolean on) {
        choices.hype(on);
        if (hypeChoice != null) {
            hypeChoice.select(on ? 0 : 1);
        }
        if (hypeWhy != null) {
            if (on) {
                hypeWhy.setText(text("hype_why"));
            } else {
                hypeWhy.setText(text("hype_why_off"));
            }
        }
        if (summary != null) {
            refresh();
        }
    }

    /** RG-11: an archive of the mod folder opted into (or out of) for the new career */
    void pickRegenArchive(String id, boolean on) {
        choices.regenArchive(id, on);
        showRegens();
    }

    private void showRegens() {
        if (regensChoice != null) {
            regensChoice.select(choices.regens() ? 0 : 1);
        }
        java.util.List<String> chosen = choices.regenArchives();
        for (java.util.Map.Entry<String, VisCheckBox> e : regenArchiveBoxes.entrySet()) {
            e.getValue().setChecked(chosen.contains(e.getKey()));
            e.getValue().setDisabled(!choices.regens() || Boolean.TRUE.equals(e.getValue().getUserObject()));
        }
        if (regenShareChoice != null) {
            regenShareChoice.select(choices.regenShare().ordinal());
        }
        if (youthChoice != null) {
            youthChoice.setDisabled(!choices.regens()); // RG-19: greyed while regens are off
        }
        if (regenWhy != null) {
            regenWhy.setText(regenWhyText());
        }
        if (summary != null) {
            refresh();
        }
    }

    /** RG-7: the one-line help, and the template window the world setting gives ("up to 40 years back, same country") */
    private String regenWhyText() {
        if (!choices.regens()) {
            return text("regen_why_off");
        }
        WorldMode mode = choices.worldMode();
        int years = com.rndmodgames.futtoboru.engine.regen.Regens.windowYears(mode);
        String window = years == 0 ? ""
                : " " + com.rndmodgames.localization.LanguageModLoader.format("regen_window_years", years);
        return text("regen_why") + " " + text(mode == WorldMode.SANDBOX ? "regen_window_sandbox"
                : mode == WorldMode.LIVING_HISTORY ? "regen_window_living" : "regen_window_historical") + window;
    }

    void pickAnachronism(boolean on) {
        choices.anachronism(on);
        if (summary != null) {
            refresh();
        }
    }

    /** E06-FLIP: the why line of a match engine mode (the ECS engine or the legacy instant result) */
    static String engineWhyKey(boolean ecs) {
        return ecs ? "newcareer_engine_why_ecs" : "newcareer_engine_why_instant";
    }

    private void showPreset() {
        if (presetChoice != null) {
            presetChoice.select(choices.preset().ordinal());
        }
        if (presetWhy != null) {
            presetWhy.setText(text(choices.preset().whyKey()));
        }
        if (summary != null) {
            refresh();
        }
    }

    /** NG-WORLD: the dice: a fresh seed in the field (not a typed one: no badge) */
    void rollSeed() {
        untypedSeed = com.rndmodgames.futtoboru.engine.random.RandomSource.newSeed();
        seedField.setText(Long.toString(untypedSeed));
        choices.seed(untypedSeed).seedTyped(false);
        if (summary != null) {
            fillSummary();
        }
    }

    /** NG-WORLD: the seed text changed by hand: a seed other than the drawn or rolled one is a typed choice */
    void seedEdited(String text) {
        Long seed = NewCareerChoices.parseSeed(text);
        choices.seed(seed != null ? seed : untypedSeed).seedTyped(seed != null && seed != untypedSeed);
        if (summary != null) {
            fillSummary();
        }
    }

    /** the choices so far (the headless flow test reads the seed) */
    NewCareerChoices choices() {
        return choices;
    }

    /** the seed field (the headless flow test types into it) */
    VisTextField seedField() {
        return seedField;
    }

    private void toggleCountry(Country country) {
        if (choices.countries().contains(country)) {
            choices.countries().remove(country);
        } else {
            choices.countries().add(country);
            // keep the data order (the first selected country is the default start)
            List<Country> ordered = new ArrayList<>();
            for (CountryOption option : countries) {
                if (choices.countries().contains(option.country())) {
                    ordered.add(option.country());
                }
            }
            choices.countries(ordered);
        }
        fitClub();
    }

    // step 4: background, starting country, starting club
    private void buildStart(Table content) {
        content.add(caption("newcareer_background")).padBottom(UiTheme.space("xs")).row();
        // left-aligned rows filled up to the content width, the same gap across and down
        float gap = UiTheme.space("xs");
        float room = UiTheme.size("newcareer.content.w");
        VisTable chips = new VisTable();
        chips.left();
        VisTable line = null;
        float used = 0f;
        List<Profession> professions = builder.professions();
        if (professions.size() == 1) {
            // D36-9a: one role, no choice to make: the player is the club secretary
            // NAC67-10: the role line follows the rung of the chosen club's post (a director tecnico is no secretary)
            com.rndmodgames.futtoboru.engine.club.StartPost.Card post = builder.startPost(choices);
            Label role = new WrapLabel(post != null ? post.title() : backgroundName(professions.get(0)),
                    skin.smallDimStyle);
            role.setName("start-role-name");
            content.add(role).left().padBottom(UiTheme.space("xs")).row();
            Label only = new WrapLabel(post != null && !com.rndmodgames.futtoboru.engine.club.ClubRoles.BASE
                    .equals(post.rung()) ? LanguageModLoader.format("new_game_role_post_only", post.title())
                            : LanguageModLoader.getValue("new_game_role_secretary_only"), skin.smallDimStyle);
            only.setName("start-role-line");
            only.setWrap(true);
            shareWidth(content.add(only), UiTheme.size("newcareer.content.w")).padBottom(UiTheme.space("xs")).row();
            professions = java.util.Collections.emptyList();
        }
        for (int i = 0; i < professions.size(); i++) {
            final Profession profession = professions.get(i);
            TextButton chip = skin.chip(new VisTextButton(backgroundName(profession)));
            chip.setName("profession:" + profession.getDataId());
            chip.setProgrammaticChangeEvents(false);
            chip.setChecked(profession == choices.profession());
            chip.addListener(changed(() -> {
                choices.profession(profession);
                unattached = false;
                fitClub();
                rebuildLater();
            }));
            float width = chip.getPrefWidth();
            if (line == null || used + gap + width > room) {
                line = new VisTable();
                line.left();
                chips.add(line).left().padBottom(gap).row();
                used = 0f;
            }
            line.add(chip).left().padLeft(used > 0f ? gap : 0f);
            used += (used > 0f ? gap : 0f) + width;
        }
        content.add(chips).left().row();
        if (choices.profession() != null) {
            String hintKey = NewCareerBuilder.backgroundKey(choices.profession()) + "_hint";
            Label hint = new WrapLabel(LanguageModLoader.getValue(hintKey), skin.smallDimStyle);
            hint.setWrap(true);
            shareWidth(content.add(hint), UiTheme.size("newcareer.content.w")).padBottom(UiTheme.space("md")).row();
        }

        // DESK-PRESET (D57 Q-G2): who answers which desk from the first day; any desk can be taken back later
        content.add(caption("newcareer_desk")).padBottom(UiTheme.space("xs")).row();
        List<DeskPreset> desks = offeredDesks(); // FIX-DEV7: the manager's desk only on the manager rung
        String[] deskLabels = new String[desks.size()];
        for (int i = 0; i < deskLabels.length; i++) {
            deskLabels[i] = text(desks.get(i).labelKey());
        }
        DeskPreset shown = shownDesk();
        ShellChoice deskChoice = skin.segmented(deskLabels, Math.max(0, desks.indexOf(shown)), this::pickDesk);
        deskChoice.setName("desk-dial");
        content.add(deskChoice).left().row();
        deskWhy = new WrapLabel(text(shown.whyKey()), skin.smallDimStyle);
        deskWhy.setName("desk-why");
        deskWhy.setWrap(true);
        shareWidth(content.add(deskWhy), UiTheme.size("newcareer.content.w")).padTop(UiTheme.space("xs"))
                .padBottom(UiTheme.space("md")).row();

        // START-AUG (D57 Q-G6): start on 1 April (the whole close season) or in August (the committee did it)
        content.add(caption("newcareer_start_when")).padBottom(UiTheme.space("xs")).row();
        List<StartDate> starts = startOptions();
        if (!startPicked) { // POL-14: a season's data may make the opening day the default start
            choices.startDate(builder.defaultStart(choices.season()));
        } else if (!starts.contains(choices.startDate())) {
            choices.startDate(StartDate.DEFAULT);
        }
        String[] startLabels = new String[starts.size()];
        for (int i = 0; i < startLabels.length; i++) {
            startLabels[i] = text(starts.get(i).labelKey());
        }
        ShellChoice startChoice = skin.segmented(startLabels, starts.indexOf(choices.startDate()), this::pickStart);
        startChoice.setName("start-dial");
        content.add(startChoice).left().row();
        startWhy = new WrapLabel(startWhyLine(choices.startDate()), skin.smallDimStyle);
        startWhy.setName("start-why");
        startWhy.setWrap(true);
        shareWidth(content.add(startWhy), UiTheme.size("newcareer.content.w")).padTop(UiTheme.space("xs"))
                .padBottom(UiTheme.space("md")).row();

        // SCOT-PLAY-1: only the season's own starting countries when it names some (Scotland in 1890-91), and why
        List<Country> selected = builder.startingCountries(choices.season(), choices.countries());
        if (!builder.startCountries(choices.season()).isEmpty()) {
            Label onlyWhy = new WrapLabel(LanguageModLoader.format("scotplay_start_country_why",
                    choices.startingCountry() != null ? nameOf(choices.startingCountry()) : ""),
                    skin.smallDimStyle);
            onlyWhy.setName("start-country-why");
            onlyWhy.setWrap(true);
            shareWidth(content.add(onlyWhy), UiTheme.size("newcareer.content.w")).padBottom(UiTheme.space("md")).row();
        }
        if (selected.size() > 1) {
            content.add(caption("newcareer_starting_country")).padBottom(UiTheme.space("xs")).row();
            String[] names = new String[selected.size()];
            for (int i = 0; i < names.length; i++) {
                names[i] = nameOf(selected.get(i));
            }
            int at = Math.max(0, selected.indexOf(choices.startingCountry()));
            java.util.function.IntConsumer pick = i -> {
                choices.startingCountry(selected.get(i));
                fitClub();
                rebuildLater();
            };
            ShellChoice bar = skin.segmented(names, at, pick);
            if (bar.getPrefWidth() <= UiTheme.size("newcareer.content.w")) {
                content.add(bar).left().padBottom(UiTheme.space("md")).row();
            } else {
                // PACK-25: the 1925 world has more countries than one row of segments holds (the bar pushed the
                // club cards out of the step column): a drop-down, as wide as the longest name
                com.kotcrab.vis.ui.widget.VisSelectBox<String> box = new com.kotcrab.vis.ui.widget.VisSelectBox<>();
                box.setName("starting-country-box");
                box.setItems(names);
                box.setSelectedIndex(at);
                box.addListener(changed(() -> pick.accept(box.getSelectedIndex())));
                content.add(box).left().padBottom(UiTheme.space("md")).row();
            }
        }

        buildNationalPost(content);

        content.add(caption("newcareer_starting_club")).padBottom(UiTheme.space("xs")).row();
        List<Club> clubs = builder.clubsFor(choices);
        startPeers = clubs;
        // LD-05 (D73): a level the chosen world makes AI only offers no club; say why where the clubs would be
        List<String> hidden = NewCareerBuilder.hasClub(choices.profession()) ? builder.hiddenWhy(choices) : List.of();
        for (String why : hidden) {
            Label aiOnly = new WrapLabel(why, skin.smallDimStyle);
            aiOnly.setName("start-club-ai-only-why");
            aiOnly.setWrap(true);
            shareWidth(content.add(aiOnly), UiTheme.size("newcareer.content.w")).padBottom(UiTheme.space("xs")).row();
        }
        if (clubs.isEmpty()) {
            if (!hidden.isEmpty()) {
                return;
            }
            Label none = new WrapLabel(text("newcareer_no_club_background"), skin.dimStyle);
            none.setWrap(true);
            shareWidth(content.add(none), UiTheme.size("newcareer.content.w")).row();
            return;
        }

        // J-01: a background with a club may also start without one and apply for posts on the job board
        final VisCheckBox alone = new VisCheckBox(text("newcareer_unattached"));
        alone.setName("unattached");
        alone.setProgrammaticChangeEvents(false);
        alone.setChecked(unattached);
        alone.addListener(changed(() -> {
            unattached = alone.isChecked();
            if (unattached) {
                choices.club(null);
            } else {
                if (!clubAllowedWithPost()) {
                    choices.nationalPost(null); // NAT-24: the body lets no manager hold a club post
                }
                fitClub();
            }
            refresh();
        }));
        unattachedBox = alone;
        content.add(alone).left().padBottom(UiTheme.space("sm")).row();

        FoundingRule rule = FoundingRule.alliance(com.rndmodgames.futtoboru.system.DatabaseLoader.getInstance().getGameData());
        java.time.LocalDate startDay = choices.season() != null && choices.season().getStartDate() != null
                ? choices.season().getStartDate().toLocalDate() : null;
        float badgeSize = UiTheme.size("newcareer.badge");
        // ARG67-09 (D85): clubs of a world with regional leagues are grouped by their league, each with its road
        List<NewCareerBuilder.StartGroup> groups = builder.startGroups(choices, clubs);
        if (groups.isEmpty()) {
            FlowGrid grid = new FlowGrid(UiTheme.size("newcareer.club.w"), UiTheme.space("none"), UiTheme.space("xs"));
            grid.setName("card-grid");
            for (Club club : clubs) {
                grid.addActor(clubCard(club, badgeSize, startDay, rule));
            }
            content.add(grid).growX().left().row();
            return;
        }
        for (NewCareerBuilder.StartGroup group : groups) {
            String tag = group.leagueId() != null ? group.leagueId() : "other";
            Label head = new WrapLabel(group.name(), skin.smallAccentStyle);
            head.setName("start-group:" + tag);
            head.setWrap(true);
            shareWidth(content.add(head), UiTheme.size("newcareer.content.w")).padTop(UiTheme.space("sm"))
                    .padBottom(UiTheme.space("xs")).row();
            String groupLine = group.leagueId() == null ? text("arg67_start_other_why") : group.route();
            if (groupLine != null) {
                Label route = new WrapLabel(groupLine, skin.smallDimStyle);
                route.setName("start-group-route:" + tag);
                route.setWrap(true);
                shareWidth(content.add(route), UiTheme.size("newcareer.content.w")).padBottom(UiTheme.space("xs")).row();
            }
            FlowGrid grid = new FlowGrid(UiTheme.size("newcareer.club.w"), UiTheme.space("none"), UiTheme.space("xs"));
            grid.setName("card-grid:" + tag);
            for (Club club : group.clubs()) {
                grid.addActor(clubCard(club, badgeSize, startDay, rule));
            }
            content.add(grid).growX().left().row();
        }
    }

    /** UXP-21: the clubs the start step offers, the yardstick of each card's standing, ground and money words */
    private List<Club> startPeers = new ArrayList<>();

    /** one club card of the start step (the pick, its badge and name, the Alliance tag where it applies) */
    private Button clubCard(final Club club, float badgeSize, java.time.LocalDate startDay, FoundingRule rule) {
        Button card = card(club, () -> {
            if (!clubAllowedWithPost()) {
                choices.nationalPost(null); // NAT-24: a club and that national post exclude each other
                rebuildLater();
            }
            choices.club(club);
            unattached = false;
            if (unattachedBox != null) {
                unattachedBox.setChecked(false);
            }
            fillSummary();
        });
        card.setName("club:" + club.getDataId());
        Table badge = skin.badge(MenuScreen.initials(club.getName()), skin.smallAccentStyle, badgeSize);
        card.add(badge).size(badgeSize).padRight(UiTheme.space("sm"));
        Label name = new WrapLabel(club.getName(), skin.smallTextStyle);
        name.setWrap(true);
        card.add(name).growX().left().minWidth(UiTheme.space("none"));
        // UXP-21: standing, ground and money as words with stars, and what the board expects (no hidden numbers)
        StartClubWords.Card words = StartClubWords.of(club, startPeers);
        card.row();
        Label judged = new WrapLabel(words.line() + "\n" + words.expectsLine(), skin.smallDimStyle);
        judged.setName("club-words");
        judged.setWrap(true);
        card.add(judged).colspan(2).growX().left().minWidth(UiTheme.space("none")).padTop(UiTheme.space("xs"));
        // FIX-ARG67R-C: whether the club itself is an entrant of the year's printed qualifier, and its region's places
        String entrant = startDay != null ? builder.entrantLine(club, startDay.getYear()) : null;
        if (entrant != null) {
            card.row();
            Label entry = new WrapLabel(entrant, skin.smallDimStyle);
            entry.setName("club-entrant");
            entry.setWrap(true);
            card.add(entry).colspan(2).growX().left().minWidth(UiTheme.space("none")).padTop(UiTheme.space("xs"));
        }
        if (CombinationClubs.isCombinationClub(club.getDataId(), startDay, rule)) {
            // ALL-01f2: a club the Alliance will ask in 1889: tag and why line
            card.row();
            Table why = new Table();
            Label tag = new WrapLabel(text(CombinationClubs.TAG_KEY), skin.smallAccentStyle);
            tag.setName("combination-tag");
            why.add(tag).left().row();
            Label whyLine = new WrapLabel(text(CombinationClubs.WHY_KEY), skin.smallDimStyle);
            whyLine.setName("combination-why");
            whyLine.setWrap(true);
            why.add(whyLine).growX().left().minWidth(UiTheme.space("none"));
            card.add(why).colspan(2).growX().left().padTop(UiTheme.space("xs"));
        }
        return card;
    }

    /** NAT-24: the national sides of the data with their post on the start day (empty when the data has none) */
    java.util.List<com.rndmodgames.futtoboru.engine.internationals.NationalStart.Option> nationalOptions() {
        return com.rndmodgames.futtoboru.engine.internationals.NationalStart.options(
                com.rndmodgames.futtoboru.engine.internationals.NationalOffers.loaded(),
                NewCareerBuilder.startDay(choices.season()));
    }

    /** NAT-24: the chosen national post is dropped when the start date's row no longer offers it */
    private void fitNationalPost() {
        if (choices.nationalPost() != null) {
            boolean open = false;
            for (com.rndmodgames.futtoboru.engine.internationals.NationalStart.Option o : nationalOptions()) {
                open |= o.available() && o.country().equals(choices.nationalPost());
            }
            if (!open) {
                choices.nationalPost(null);
            }
        }
    }

    /** NAT-24: false when the picked national post and a club post exclude each other (the body's dualRole) */
    boolean clubAllowedWithPost() {
        return choices.nationalPost() == null || com.rndmodgames.futtoboru.engine.internationals.NationalStart
                .mayHoldClub(com.rndmodgames.futtoboru.engine.internationals.NationalOffers.loaded(),
                        choices.nationalPost(), NewCareerBuilder.startDay(choices.season()));
    }

    /** NAT-24 (D88 Q-NAT-1 = B): a card per side, the open posts pickable, the others with their why line */
    private void buildNationalPost(Table content) {
        fitNationalPost();
        java.util.List<com.rndmodgames.futtoboru.engine.internationals.NationalStart.Option> options = nationalOptions();
        if (options.isEmpty()) {
            return;
        }
        content.add(caption("newcareer_national_post")).padBottom(UiTheme.space("xs")).row();
        Label hint = new WrapLabel(text("newcareer_national_hint"), skin.smallDimStyle);
        hint.setName("national-hint");
        hint.setWrap(true);
        shareWidth(content.add(hint), UiTheme.size("newcareer.content.w")).padBottom(UiTheme.space("xs")).row();
        FlowGrid grid = new FlowGrid(UiTheme.size("newcareer.club.w"), UiTheme.space("none"), UiTheme.space("xs"));
        grid.setName("national-grid");
        for (com.rndmodgames.futtoboru.engine.internationals.NationalStart.Option o : options) {
            Table body = new Table();
            Label name = new WrapLabel(o.name(), o.available() ? skin.smallTextStyle : skin.smallDimStyle);
            body.add(name).growX().left().minWidth(UiTheme.space("none")).row();
            Label why = new WrapLabel(o.why(), skin.smallDimStyle);
            why.setName("national-why");
            why.setWrap(true);
            body.add(why).growX().left().minWidth(UiTheme.space("none"));
            if (o.available()) {
                Button card = new Button(skin.cardStyle);
                card.setName("national:" + o.country());
                card.setProgrammaticChangeEvents(false);
                card.setChecked(o.country().equals(choices.nationalPost()));
                card.add(body).growX().left().minWidth(UiTheme.space("none"));
                card.addListener(changed(() -> {
                    choices.nationalPost(o.country().equals(choices.nationalPost()) ? null : o.country());
                    if (choices.nationalPost() != null && !clubAllowedWithPost()) {
                        unattached = true; // NAT-24: this post and a club exclude each other: the club pick goes
                        choices.club(null);
                    }
                    rebuildLater();
                }));
                grid.addActor(card);
            } else {
                body.setName("national-off:" + o.country());
                grid.addActor(body);
            }
        }
        if (choices.nationalPost() != null && !clubAllowedWithPost()) {
            Label excl = new WrapLabel(text("nat_start_exclusive"), skin.smallDimStyle);
            excl.setName("national-exclusive-why");
            excl.setWrap(true);
            shareWidth(content.add(excl), UiTheme.size("newcareer.content.w")).padBottom(UiTheme.space("xs")).row();
        }
        content.add(grid).growX().left().padBottom(UiTheme.space("md")).row();
    }

    /** a selectable card: {@code onPick} on a click (the checks follow the choices afterwards) */
    private Button card(Object item, Runnable onPick) {
        return card(item, false, onPick);
    }

    /**
     * A card whose lines wrap: {@code shrinkable} makes its minimum width the cells' own minimums, not its preferred
     * width (libGDX's Button reports the preferred width as its minimum, which pinned a season row wider than its card).
     */
    private Button card(Object item, boolean shrinkable, Runnable onPick) {
        Button card = shrinkable ? new ShrinkableButton(skin.cardStyle) : new Button(skin.cardStyle);
        card.setProgrammaticChangeEvents(false);
        card.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (actor == card) {
                    onPick.run();
                    refreshCards();
                }
            }
        });
        cards.add(card);
        cardItems.add(item);
        return card;
    }

    /** a button whose minimum width is what its cells ask for at the least (their minWidth values), not its preferred width */
    private static final class ShrinkableButton extends Button {
        ShrinkableButton(Button.ButtonStyle style) {
            super(style);
        }

        @Override
        public float getMinWidth() {
            float w = 0f;
            for (com.badlogic.gdx.scenes.scene2d.ui.Cell<?> cell : getCells()) {
                Actor a = cell.getActor();
                if (a == null) {
                    continue;
                }
                float min = cell.getMinWidthValue().get(a);
                w = Math.max(w, min + cell.getPadLeftValue().get(a) + cell.getPadRightValue().get(a));
            }
            return w + getPadLeft() + getPadRight();
        }
    }

    /** every card checked as the choices say (a click toggled the one clicked) */
    private void refreshCards() {
        for (int i = 0; i < cards.size(); i++) {
            Button card = cards.get(i);
            boolean on = isChosen(cardItems.get(i));
            card.setChecked(on);
            Actor mark = card.findActor("selected-mark");
            if (mark != null) {
                mark.setVisible(on);
            }
            Actor tick = card.findActor("tick");
            if (tick instanceof VisCheckBox) {
                ((VisCheckBox) tick).setProgrammaticChangeEvents(false);
                ((VisCheckBox) tick).setChecked(on);
            }
        }
    }

    private boolean isChosen(Object item) {
        if (item instanceof Season) {
            return item == choices.season();
        }
        if (item instanceof NewCareerBuilder.SeasonGroup) {
            for (SeasonOption o : ((NewCareerBuilder.SeasonGroup) item).options()) {
                if (choices.season() != null && o.season().getDataId() != null
                        && o.season().getDataId().equals(choices.season().getDataId())) {
                    return true;
                }
            }
            return false;
        }
        if (item instanceof SavedManager) {
            return !creatingManager && item == selectedManager;
        }
        if (Boolean.TRUE.equals(item)) {
            return creatingManager;
        }
        if (item instanceof Country) {
            return choices.countries().contains(item);
        }
        if (item instanceof Club) {
            return item == choices.club();
        }
        return false;
    }

    // ------------------------------------------------------------------ the summary

    private void fillSummary() {
        summary.clearChildren();
        summary.defaults().left().padBottom(UiTheme.space("xs"));
        summary.add(skin.heading(text("newcareer_summary"))).growX().colspan(2).padBottom(UiTheme.space("md")).row();

        Season season = choices.season();
        summaryRow("newcareer_sum_season", season != null ? season.getName() : null);
        // CRAM-WORLD: a non-default world choice is badged, and is written to the save (WorldOptions)
        if (WorldOptions.nonDefaultSeason(season)) {
            summary.add(new WrapLabel(text("newcareer_sum_badge_season"), skin.smallAccentStyle)).colspan(2).left().row();
        }
        summaryRow("newcareer_sum_start", season != null && season.getStartDate() != null
                ? GameFormat.longDate(season.getStartDate()) : null);
        summaryRow("newcareer_sum_manager", managerName());
        List<String> names = new ArrayList<>();
        for (Country country : choices.countries()) {
            names.add(nameOf(country));
        }
        summaryRow("newcareer_sum_world", names.isEmpty() ? null : String.join(", ", names));
        List<String> competitions = new ArrayList<>();
        for (Competition competition : builder.competitionsOf(choices.countries())) {
            competitions.add(competition.getName());
        }
        summaryRow("newcareer_sum_competitions", competitions.isEmpty() ? null : String.join(" · ", competitions));
        summaryRow("newcareer_sum_clubs", choices.countries().isEmpty() ? null
                : LanguageModLoader.format("newcareer_clubs_players", builder.clubCount(choices.countries()),
                        builder.estimatePlayers(choices.countries())));
        // SET-PRESET: a preset other than Historical is badged
        if (choices.preset().nonDefault()) {
            summaryRow("newgame_preset", text(choices.preset().labelKey()));
            Label badge = new WrapLabel(text("newcareer_sum_badge_preset"), skin.smallAccentStyle);
            badge.setName("preset-badge");
            summary.add(badge).colspan(2).left().row();
        }
        // W-01: a world setting other than Historical is badged
        if (choices.worldMode().nonDefault()) {
            summaryRow("newcareer_sum_worldmode", text(choices.worldMode().labelKey()));
            if (choices.worldMode() == WorldMode.SANDBOX) { // W-11
                int changed = choices.sandboxPicks().changed(
                        com.rndmodgames.futtoboru.engine.era.SandboxRules.rows()).size();
                summaryRow("sandbox_book", changed == 0 ? text("sandbox_sum_none")
                        : LanguageModLoader.format("sandbox_sum_changed", changed));
            }
            Label badge = new WrapLabel(text("newcareer_sum_badge_worldmode"), skin.smallAccentStyle);
            badge.setName("world-mode-badge");
            summary.add(badge).colspan(2).left().row();
        }
        // LD-02: a league detail other than the historical world (or any hand change) is badged
        if (choices.leagueDetailNonDefault()) {
            summaryRow("league_detail_label", LeagueDetailWords.presetWord(choices.leagueDetail()));
            Label badge = new WrapLabel(text("newcareer_sum_badge_league_detail"), skin.smallAccentStyle);
            badge.setName("league-detail-badge");
            summary.add(badge).colspan(2).left().row();
        }
        // DIFF-01: a level other than Normal is badged
        if (choices.difficulty().nonDefault()) {
            summaryRow("difficulty", text(choices.difficulty().labelKey()));
            Label badge = new WrapLabel(text("newcareer_sum_badge_difficulty"), skin.smallAccentStyle);
            badge.setName("difficulty-badge");
            summary.add(badge).colspan(2).left().row();
        }
        if (Inflation.nonDefault(Inflation.selectedId())) {
            summaryRow("inflation", text(Inflation.labelKey(Inflation.selectedId())));
            summary.add(new WrapLabel(text("newcareer_sum_badge_inflation"), skin.smallAccentStyle)).colspan(2).left().row();
        }
        // TODO(post-1.0): badge divergence and institution backing here (WorldOptions)
        // E06-PLUMB: the world's engine, badged when it is not the default one (like the Realism preset)
        String engineId = WorldOptions.engineOf(choices.ecsEngine(), MatchEngines.selectedId());
        if (WorldOptions.nonDefaultEngine(engineId)) {
            summaryRow("newcareer_sum_engine",
                    text(MatchEngine.ECS.equals(engineId) ? "match_engine_new" : "match_engine_classic"));
            Label badge = new WrapLabel(text("newcareer_sum_badge_engine"), skin.smallAccentStyle);
            badge.setName("engine-badge");
            summary.add(badge).colspan(2).left().row();
        }
        // TAC-13: the anachronism option, badged when on
        if (choices.anachronism()) {
            summaryRow("newcareer_sum_anachronism", text("newcareer_anachronism_on"));
            Label badge = new WrapLabel(text("newcareer_sum_badge_anachronism"), skin.smallAccentStyle);
            badge.setName("anachronism-badge");
            summary.add(badge).colspan(2).left().row();
        }
        // NG-WORLD (DIV-02): the world seed; a typed one is a non-default choice
        summaryRow("newcareer_sum_seed", choices.seed() != null ? Long.toString(choices.seed()) : null);
        if (choices.seedTyped()) {
            Label badge = new WrapLabel(text("newcareer_sum_badge_seed"), skin.smallAccentStyle);
            badge.setName("seed-badge");
            summary.add(badge).colspan(2).left().row();
        }
        summary.add(skin.divider()).growX().height(skin.hairline).colspan(2).padTop(UiTheme.space("xs"))
                .padBottom(UiTheme.space("sm")).row();
        boolean started = reached >= START;
        summaryRow("newcareer_sum_background", started && choices.profession() != null
                ? backgroundName(choices.profession()) : null);
        summaryRow("newcareer_sum_club", !started ? null : choices.club() != null ? choices.club().getName()
                : text("newcareer_sum_unattached"));
        if (started && choices.nationalPost() != null) {
            summaryRow("newcareer_sum_national", com.rndmodgames.futtoboru.engine.internationals.CallUps
                    .countryName(choices.nationalPost()));
        }
        // MGR-10 (D73): the post the club's rung on the start day gives him, and its powers in words
        com.rndmodgames.futtoboru.engine.club.StartPost.Card post = started && !unattached
                ? builder.startPost(choices) : null;
        if (post != null) {
            summaryRow("mgr10_sum_post", post.title());
            Label line = new WrapLabel(post.line(), skin.smallDimStyle);
            line.setName("start-post-line");
            line.setWrap(true);
            summary.add(line).colspan(2).growX().minWidth(UiTheme.space("none")).left().row();
        }
        // ARG67-08b (D85): the road line sits under the club picker (the summary panel stays short at 1280x720)
        updateRouteLine(started && !unattached ? builder.routeLine(choices) : null);
        if (started) {
            Label why = new WrapLabel(startWhy(), skin.smallAccentStyle);
            why.setName("uxp21-start-why");
            why.setWrap(true);
            summary.add(why).colspan(2).growX().minWidth(UiTheme.space("none")).left().padTop(UiTheme.space("sm")).row();
        }
        skin.shell(summary);
    }

    /** the interior club's road to the top tournament, shown in the start step under the unattached box */
    private Label startRouteLine;

    private void updateRouteLine(String road) {
        if (startRouteLine != null) {
            startRouteLine.setText(road != null ? road : "");
            startRouteLine.invalidateHierarchy();
        }
    }

    private void summaryRow(String key, String value) {
        summary.add(new WrapLabel(text(key), skin.smallDimStyle)).width(UiTheme.size("newcareer.summary.label.w")).top();
        Label v = new WrapLabel(value != null ? value : "-", skin.smallTextStyle);
        v.setWrap(true);
        v.setAlignment(Align.right);
        summary.add(v).growX().minWidth(UiTheme.space("none")).row();
    }

    private String managerName() {
        if (creatingManager) {
            String typed = (firstNameField.getText() + " " + lastNameField.getText()).trim();
            return typed.isEmpty() ? null : typed;
        }
        return selectedManager != null ? fullName(selectedManager.person()) : null;
    }

    // ------------------------------------------------------------------ steps

    private void stepPicked(int index) {
        if (index < step) {
            showStep(index);
        }
    }

    /** shows a step as it is (no checks): the stepper's finished steps and the screenshot tour */
    public void showStep(int index) {
        if (index < 0 || index >= STEPS || leaving) {
            return;
        }
        step = index;
        reached = Math.max(reached, index);
        rebuildLater();
    }

    /** builds this step now with the new-manager form open (the headless layout test; no posted rebuild) */
    void buildStepNow(int index, boolean newManager) {
        finishLoading();
        step = index;
        reached = Math.max(reached, index);
        creatingManager = newManager;
        build();
    }

    /** the place-of-birth boxes (the layout test picks the longest names) */
    CountryAndCitySelectBox placeOfBirth() {
        return placeOfBirth;
    }

    /** the date-of-birth boxes */
    DateOfBirthSelectBox birthDate() {
        return birthDate;
    }

    /** the stage (the layout test lays it out) */
    Stage stage() {
        return stage;
    }

    /** the current step (0 = season ... 3 = your start) */
    public int step() {
        return step;
    }

    /** Next: the step's choice is checked, then the next step; Start career on the last one */
    void next() {
        if (leaving) {
            return;
        }
        footerError.setText("");
        switch (step) {
        case SEASON:
            if (choices.season() == null) {
                return;
            }
            break;
        case MANAGER:
            if (creatingManager && !createManager()) {
                return;
            }
            if (selectedManager == null) {
                footerError.setText(text("newcareer_manager_required"));
                return;
            }
            choices.manager(selectedManager.person());
            break;
        case WORLD:
            if (choices.countries().isEmpty()) {
                footerError.setText(text("newcareer_world_required"));
                return;
            }
            fitClub();
            break;
        default:
            startCareer();
            return;
        }
        showStep(step + 1);
    }

    /** Back: the step before; the main menu from the first */
    void back() {
        if (starting) {
            startCancelled = true; // FIX-START-HOLIDAY: Back/Esc while the start runs: the career begins on the day reached
            footerError.setText(text("newcareer_start_cancelling"));
            return;
        }
        if (step == SEASON) {
            leave(Futtoboru.MENU_SCREEN);
        } else {
            showStep(step - 1);
        }
    }

    /** Create manager: checked, saved as a profile (as before) and selected; false with the mistakes shown */
    private boolean createManager() {
        NewManagerForm form = new NewManagerForm(firstNameField.getText(), lastNameField.getText(),
                birthDate.getText(), placeOfBirth.getSelectedCountry(), placeOfBirth.getSelectedState(),
                selectedBackgroundId());
        Season season = choices.season();
        List<String> errors = NewCareerBuilder.validateManager(form, season != null ? season.getStartDate() : null);
        if (!errors.isEmpty()) {
            List<String> lines = new ArrayList<>();
            for (String key : errors) {
                lines.add(LanguageModLoader.getValue(key));
            }
            if (formErrors != null) {
                formErrors.setText(String.join("\n", lines));
            }
            return false;
        }
        Person manager = NewCareerBuilder.buildManager(form, season != null ? season.getStartDate() : null);
        SavedManager saved = builder.saveManager(manager);
        managers = builder.savedManagers();
        selectedManager = saved;
        for (SavedManager m : managers) {
            if (saved.file() != null && saved.file().equals(m.file())) {
                selectedManager = m;
            }
        }
        creatingManager = false;
        firstNameField.setText("");
        lastNameField.setText("");
        birthDate.reset();
        backgroundBox.setSelectedIndex(Math.max(0, backgroundIds.indexOf(backgroundDefault)));
        choices.manager(selectedManager.person());
        rebuildLater();
        return true;
    }

    private void startCareer() {
        if (choices.manager() == null) {
            footerError.setText(text("newcareer_manager_required"));
            return;
        }
        if (NewCareerBuilder.hasClub(choices.profession()) && choices.club() == null && !unattached) {
            footerError.setText(text("newcareer_pick_club"));
            return;
        }
        if (!NewCareerBuilder.hasClub(choices.profession()) || unattached) {
            choices.club(null);
        }
        fitNationalPost(); // NAT-24
        if (!startGuard.tryBegin()) {
            return; // FIX-START-REENTRY: a build is running; a second press must not start another
        }
        Log.info(Log.UI_MENU, "NewCareerScreen", "=== START CAREER ===");
        if (!startPicked) {
            choices.startDate(builder.defaultStart(choices.season()));
        }
        if (choices.startDate() == StartDate.OPENING && !builder.opensAtOpening(choices.season())) {
            choices.startDate(StartDate.APRIL); // POL-14: a season picked after the dial was left alone
        }
        startInAugust(); // FIX-LOADING: every start builds off the render thread behind the loading view
    }

    /** FIX-START-REENTRY: one start at a time; released on failure (a success leaves the screen) */
    private final StartGuard startGuard = new StartGuard();

    /** START-AUG: the committee's close season takes some seconds: played off the render thread, the screen says so */
    private boolean starting = false;

    /** POL-14: true once the player touched the start dial (until then the season's own default start holds) */
    private boolean startPicked = false;

    /** POL-14: the starts the dial offers for the picked season, the default first */
    List<StartDate> startOptions() {
        return builder.startOptions(choices.season());
    }

    /**
     * FIX-LOADING: the whole career build (the world's setup, the close season's days, the desk) runs on a worker while the
     * screen is held and the loading view draws the stage in words, a bar and "Days: 31 of 107"; the render thread only
     * polls (the screen change and every GL call stay here). Was: the April start froze the render thread with nothing
     * drawn, the others a footer line the player did not see.
     */
    private void startInAugust() {
        if (starting) {
            return;
        }
        starting = true;
        startCancelled = false;
        String working = workingLine(choices.startDate(),
                choices.club() != null ? choices.club().getName() : null, workingTarget());
        footerError.setText(working);
        StartRun run = new StartRun();
        choices.progress(new StartProgress() {
            @Override
            public void stage(String key) {
                run.stage(key);
            }

            @Override
            public void day(int done, int total, java.time.LocalDate date) {
                run.day(done, total, date);
                String line = progressLine(working, done, total, date);
                Gdx.app.postRunnable(() -> {
                    if (starting && !startCancelled) {
                        footerError.setText(line);
                    }
                });
            }

            @Override
            public boolean cancelled() {
                return startCancelled || run.cancelled();
            }
        });
        if (Gdx.gl == null) { // no window (tests): the same build, run at once
            RuntimeException failed = null;
            try {
                builder.start(choices);
            } catch (RuntimeException e) {
                failed = e;
            }
            run.finish();
            finishStart(failed);
            return;
        }
        final java.util.concurrent.atomic.AtomicReference<RuntimeException> failure = new java.util.concurrent.atomic.AtomicReference<>();
        Thread worker = new Thread(() -> {
            try {
                builder.start(choices);
            } catch (RuntimeException e) {
                failure.set(e);
            } finally {
                run.finish();
            }
        }, "career-start");
        worker.setDaemon(true);
        worker.start();
        String why = choices.club() != null
                ? LanguageModLoader.format("start_loading_why", choices.club().getName())
                : LanguageModLoader.getValue("start_loading_why_world");
        game.holdScreen(new SaveLoadingView("load_building_world", why, run, () -> {
            if (!worker.isAlive()) {
                finishStart(failure.get());
            }
        }, stage.getBatch()).onEscape(() -> {
            startCancelled = true;
            run.cancel();
        }));
    }

    /** FIX-LOADING: the worker is over: back on the render thread, the screen returns and the career opens (or says why not) */
    private void finishStart(RuntimeException failed) {
        if (!starting) {
            return;
        }
        starting = false;
        game.releaseScreen();
        if (failed != null) {
            Log.error(Log.UI_MENU, "NewCareerScreen", "CRITICAL ERROR during game startup!", failed);
            startGuard.finish();
            footerError.setText(text("newcareer_start_failed"));
            return;
        }
        leaving = true;
        game.getSession().navigation().reset();
        game.changeScreen(Futtoboru.GAME_SCREEN);
    }

    /** FIX-START-HOLIDAY: set by Back/Esc while the start runs (read by the worker before each day) */
    private volatile boolean startCancelled = false;

    /** FIX-START-HOLIDAY: the status line with the day count ("... Day 31 of 107: 31 Jan 1965") */
    static String progressLine(String working, int done, int total, java.time.LocalDate date) {
        return working + " " + LanguageModLoader.format("newcareer_start_progress", done, total,
                date != null ? GameFormat.mediumDate(date) : "");
    }

    /** FIX-START-REENTRY: the day the running start takes the club to, from the country's calendar data */
    /** ARG67R-09: the start's why line with the day it runs to, from the season's own start data */
    String startWhyLine(StartDate start) {
        return start.why(choices.season() == null ? null : choices.season().getStartDate(),
                choices.startingCountry() != null ? choices.startingCountry().getDataId() : null);
    }

    private java.time.LocalDate workingTarget() {
        if (choices.season() == null || choices.season().getStartDate() == null) {
            return null;
        }
        java.time.LocalDateTime day = choices.startDate().target(choices.season().getStartDate(),
                choices.startingCountry() != null ? choices.startingCountry().getDataId() : null);
        return day != null ? day.toLocalDate() : null;
    }

    /** FIX-START-REENTRY: the status line while the start runs: what is running, for which club, up to which day */
    static String workingLine(StartDate start, String club, java.time.LocalDate target) {
        String date = target != null ? GameFormat.mediumDate(target) : "";
        String base = start == StartDate.OPENING ? "newcareer_start_run_opening" : "newcareer_start_run_desk";
        if (club == null || club.isEmpty()) {
            return LanguageModLoader.format(base + "_world", date);
        }
        return LanguageModLoader.format(base, club, date);
    }

    private void leave(final int screen) {
        if (leaving) {
            return;
        }
        leaving = true;
        Gdx.app.postRunnable(() -> game.changeScreen(screen));
    }

    /** the cards and the summary follow the choices (no rebuild: typed text and focus stay) */
    private void refresh() {
        refreshCards();
        if (detailRows != null && detailRows.getStage() != null) { // LD-06: a country ticked or not adds or drops its levels
            detailPlan = builder.leagueDetailPlan(choices, this::nameOf);
            fillLeagueDetail();
        }
        if (seasonDetails != null && seasonDetails.getStage() != null) { // FIX-SEASON-YEARS
            fillSeasonDetails();
        }
        fillSummary();
    }

    /** builds again after the current input is handled (the press came from a widget of this build) */
    private void rebuildLater() {
        Gdx.app.postRunnable(() -> {
            if (!leaving && skin != null) {
                build();
            }
        });
    }

    // ------------------------------------------------------------------ helpers

    private String countryLine(CountryOption option) {
        if (option.background()) {
            return text("newcareer_abroad_why");
        }
        if (!option.available()) {
            return text("newcareer_no_data");
        }
        List<String> parts = new ArrayList<>(option.leagues());
        parts.addAll(option.cups());
        parts.add(GameFormat.plural("newcareer_country_clubs", option.clubs()));
        parts.add(LanguageModLoader.format("newcareer_country_players", option.estimatedPlayers()));
        return String.join(" · ", parts);
    }

    private static String fullName(Person person) {
        if (person == null) {
            return "";
        }
        String first = person.getName() != null ? person.getName() : "";
        String last = person.getLastname() != null ? person.getLastname() : "";
        return (first + " " + last).trim();
    }

    private static String managerLine(Person person) {
        List<String> parts = new ArrayList<>();
        if (person.getBirthDate() != null) {
            parts.add(LanguageModLoader.format("newcareer_manager_born", Integer.toString(person.getBirthDate().getYear())));
        }
        List<String> place = new ArrayList<>();
        if (person.getState() != null && person.getState().getName() != null) {
            place.add(person.getState().getName());
        }
        if (person.getCountry() != null && person.getCountry().getCommonName() != null) {
            place.add(person.getCountry().getCommonName());
        }
        if (!place.isEmpty()) {
            parts.add(String.join(", ", place));
        }
        return String.join(" · ", parts);
    }

    /** the background's name in the game language (the data name when the bundles have none) */
    static String backgroundName(Profession profession) {
        String key = NewCareerBuilder.backgroundKey(profession);
        String value = LanguageModLoader.getValue(key);
        return value == null || value.equals(key) ? profession.getName() : value;
    }

    private static ChangeListener changed(final Runnable action) {
        return new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                action.run();
            }
        };
    }

    private static String text(String key) {
        return LanguageModLoader.getValue(key);
    }

    // ------------------------------------------------------------------ Screen

    @Override
    public void show() {
        Gdx.input.setInputProcessor(stage);
    }

    @Override
    public void render(float delta) {
        UiTheme.clearScreen();
        stage.act(delta);
        stage.draw();
    }

    @Override
    public void resize(int width, int height) {
        UiScale.updateStageViewport(stage, width, height);
        // a new UI scale (Auto follows the window) or theme needs fonts and drawables made for it
        if (!ShellSkin.isCurrent(skin)) {
            ShellSkin old = skin;
            skin = ShellSkin.acquire();
            ShellSkin.release(old);
            build();
        }
    }

    @Override
    public void pause() {
        // nothing to pause
    }

    @Override
    public void resume() {
        // nothing to resume
    }

    @Override
    public void hide() {
        Log.info(Log.UI_MENU, "HIDE WAS CALLED ON NEW CAREER SCREEN - DISPOSE");
        dispose();
    }

    @Override
    public void dispose() {
        stage.dispose();
        if (skin != null) {
            ShellSkin.release(skin);
            skin = null;
        }
    }
}
