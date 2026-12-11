package com.rndmodgames.futtoboru.tables.recruitment;

import com.rndmodgames.futtoboru.ui.UiFit;
import com.rndmodgames.futtoboru.ui.UiScroll;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Array;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisScrollPane;
import com.kotcrab.vis.ui.widget.VisSelectBox;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.recruitment.CandidateListData;
import com.rndmodgames.futtoboru.engine.recruitment.CandidateOpinions;
import com.rndmodgames.futtoboru.engine.recruitment.Signings;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.recruitment.Candidate;
import com.rndmodgames.futtoboru.data.recruitment.PoolRegion;
import com.rndmodgames.futtoboru.data.recruitment.ShortlistEntry;
import com.rndmodgames.futtoboru.engine.recruitment.CandidatePools;
import com.rndmodgames.futtoboru.engine.recruitment.Perception;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.RecruitmentData;
import com.rndmodgames.futtoboru.tables.player.Cards;
import com.rndmodgames.futtoboru.engine.recruitment.BidTalks;
import com.rndmodgames.futtoboru.tables.widgets.PlayerLink;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * R-03: the candidate pools, read-only (name, age, origin, position, where he plays). Opens on the club's own region;
 * the region box shows the others (the Scottish pools are where the imports come from). R-04: the club's view of each
 * man (period words, or ranges behind the toggle); a click on a man opens his card (club view, each observer).
 * R-05: Add puts a man on the club's shortlist; the Shortlist button opens it. Signing is R-07.
 */
public class CandidatesScreenTable extends VisTable {

    /** FIX-ARG-WORLD: the line shown when the club's country keeps no pool of its own (headless tests find it) */
    public static final String NO_HOME_POOL_NAME = "candidates-no-home-pool";

    private final Futtoboru game;
    private Club currentClub;
    /** the region shown, kept while the screen is reopened */
    private String regionId;
    private final VisTable rows = new VisTable(true);
    /** R-04: the man whose card is open (by player id), or null */
    private Long selected;
    /** PT-C04b: the man shown beside ours (by player id), or null */
    private Long comparing;
    /** PT-C04: the list opens with our pick first; the button flips to the pool's own order. PT-C04s: any column */
    private final ListControls<CandidateListData.Column> controls =
            ListControls.forCandidates(CandidateListData.Column.PICK);

    public CandidatesScreenTable(Game parent) {
        super(true);
        this.game = (Futtoboru) parent;
    }

    public void setCurrentClub(Club club) {
        if (club != currentClub) {
            regionId = null;
        }
        this.currentClub = club;
    }

    /** Show this pool region (as the region box would); SCOT-PRO2: the Scotch professors' letter opens on Scotland */
    public void showRegion(String id) {
        this.regionId = id;
    }

    /** QOL2-U8: the width of the detail panel at the right, and of each list column (all fixed, so UiFit may shrink them) */
    static final float PANEL_W = 300f;
    /** marker, name, age, position, trainer, committee, tipped by, action */
    // QOL2 after-tour: the trainer column holds a word plus five stars (~165 px); at 120 the stars ran over the committee
    /** FIX-UXWALK: the name of a row's trainer cell (his word and stars) */
    static final String TRAINER_CELL = "cand-trainer";
    private static final float[] COL_W = { 36f, 126f, 30f, 46f, 166f, 88f, 72f, 66f };
    /** RES-03b: from 1600 design px the list adds the club and where he comes from, and a wider name (the cells of the
     *  columns after the position move two to the right) */
    private static final float[] COL_W_WIDE = { 36f, 150f, 30f, 46f, 180f, 270f, 166f, 92f, 76f, 72f, 66f };
    /** RES-04c: from 2000 design px (1440p) the list also has the stands-out column, after the asks */
    private static final float[] COL_W_WIDER = { 36f, 150f, 30f, 46f, 180f, 270f, 166f, 92f, 76f, 180f, 72f, 66f };
    private boolean wideList;
    private boolean standCol;

    /** QOL2-U8: the "?" help block is open */
    private boolean helpOpen;
    /** QOL2-U8: the full report of the man in the panel is open */
    private boolean reportOpen;
    /** SIGN-FIX-01: the man whose bid form is open in the detail panel, or null */
    private Long bidOpen;

    public void updateDynamicComponents() {
        this.clear();
        SaveGame save = game.getSession().getGame();
        RecruitmentData data = game.getSession().database().getRecruitmentData();
        if (currentClub == null || save == null || data == null || data.getPools().isEmpty()) {
            this.add(new WrapLabel(text("finances_no_club"))).pad(UiTheme.space("lg"));
            return;
        }
        // TRF-07: once the club's league allows loans (1966-67 on) the screen has a Loans tab; RG-16: with regens on,
        // a "Boys worth watching" tab. Candidates is always the first.
        LocalDate onDay = save.getGameDate() != null ? save.getGameDate().toLocalDate() : null;
        boolean loansOn = onDay != null
                && com.rndmodgames.futtoboru.engine.recruitment.Loans.cap(save, currentClub, onDay) > 0;
        boolean boysOn = com.rndmodgames.futtoboru.engine.regen.Regens.Door.of(save) != null;
        if (!loansOn) {
            loansTab = false;
        }
        if (!boysOn) {
            boysTab = false;
        }
        if (loansOn || boysOn) {
            this.add(tabs(loansOn, boysOn)).left().padBottom(UiTheme.space("sm")).row();
            if (boysTab) {
                this.add(BoysCard.card(save, currentClub, Futtoboru.randomOf(game), this::updateDynamicComponents))
                        .grow().left().top().row();
                this.align(Align.top);
                return;
            }
            if (loansTab) {
                VisLabel heading = new WrapLabel(LanguageModLoader.format("trf07_title", currentClub.getName()));
                heading.setFontScale(UiTheme.fontScale("heading"));
                this.add(heading).left().row();
                this.add(LoansCard.card(save, currentClub, Futtoboru.randomOf(game), this::updateDynamicComponents))
                        .grow().left().top().row();
                this.align(Align.top);
                return;
            }
        }
        // BUG-07a: the screen only reads; the posts and pools are set up when the career is built (JobManager)
        // ARG-POOL: the regions this career builds (the Argentine ones only with Argentina)
        List<PoolRegion> built = CandidatePools.regions(save);
        List<PoolRegion> regions = built.isEmpty() ? new ArrayList<>(data.getPools().values()) : built;
        // FIX-ARG-WORLD: the club's own region, else one of its country's
        PoolRegion home = CandidatePools.homeRegionOf(currentClub);
        if (regionId == null || !data.getPools().containsKey(regionId)) {
            regionId = home != null ? home.dataId() : regions.get(0).dataId();
        }
        PoolRegion region = data.getPools().get(regionId);

        VisLabel title = new WrapLabel(LanguageModLoader.format("candidates_title", region.name()));
        title.setFontScale(UiTheme.fontScale("heading"));
        this.add(title).left().row();
        if (home == null && currentClub.getCountry() != null && currentClub.getCountry().getCommonName() != null) {
            // FIX-ARG-WORLD: say why the screen shows another country's pools (no pool for his own yet)
            VisLabel none = new WrapLabel(LanguageModLoader.format("candidates_no_home_pool",
                    currentClub.getCountry().getCommonName()));
            none.setName(NO_HOME_POOL_NAME);
            none.setColor(UiTheme.color("state.warning"));
            this.add(none).left().row();
        }

        // QOL2-U8: one line of intro and a "?" that opens the rest
        VisTable intro = new VisTable(true);
        VisLabel line = new WrapLabel(text("u8_intro"));
        line.setColor(UiTheme.color("text.muted"));
        intro.add(line).left();
        VisTextButton help = new VisTextButton(text("u8_help_toggle"));
        help.setName("u8-help");
        com.rndmodgames.futtoboru.ui.UiTooltips.tip(help, "u8_help_tip");
        help.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                helpOpen = !helpOpen;
                updateDynamicComponents();
            }
        });
        intro.add(help).left();
        this.add(intro).left().row();
        if (helpOpen) {
            for (String key : new String[] { "candidates_hint", "candidates_pick_hint", "candidates_help_what" }) {
                VisLabel more = new WrapLabel(text(key));
                more.setWrap(true);
                more.setColor(UiTheme.color("text.muted"));
                this.add(more).left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).row();
            }
        }
        // the next step: our pick and what to do (filled once the rows are built)
        VisTable coach = new VisTable(true);
        this.add(coach).left().padBottom(UiTheme.space("sm")).row();

        VisTable top = new VisTable(true);
        top.add(new WrapLabel(text("candidates_region"))).left();
        VisSelectBox<String> box = new VisSelectBox<>();
        Array<String> names = new Array<>();
        for (PoolRegion r : regions) {
            names.add(r.name());
        }
        box.setItems(names);
        box.setSelected(region.name());
        box.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                int i = box.getSelectedIndex();
                if (i >= 0 && i < regions.size() && !regions.get(i).dataId().equals(regionId)) {
                    regionId = regions.get(i).dataId();
                    updateDynamicComponents();
                }
            }
        });
        top.add(box).left();
        List<Candidate> men = CandidatePools.inRegion(save, regionId);
        VisLabel count = new WrapLabel(GameFormat.plural("candidates_count", men.size()));
        count.setColor(UiTheme.color("text.secondary"));
        top.add(count).left();
        VisTable actions = new VisTable(true); // FIX-FITPANE: the second half of the row, under the first when narrow
        actions.add(PerceptionCard.toggle(game.getSession(), this::updateDynamicComponents)).left();
        // R-05: the club's shortlist
        VisTextButton shortlist = new VisTextButton(LanguageModLoader.format("candidates_shortlist",
                Shortlists.listed(save, currentClub).size()));
        shortlist.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                openShortlist();
            }
        });
        actions.add(shortlist).left().padLeft(UiTheme.space("lg"));
        VisTextButton order = new VisTextButton(controls.column() == null ? text("candidates_sort_pool")
                : controls.column() == CandidateListData.Column.PICK ? text("candidates_sort_rec")
                        : text("candidates_sort_by"));
        order.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                controls.setColumn(controls.column() == CandidateListData.Column.PICK ? null
                        : CandidateListData.Column.PICK);
                updateDynamicComponents();
            }
        });
        actions.add(order).left().padLeft(UiTheme.space("lg"));
        this.add(new com.rndmodgames.futtoboru.ui.SideBySide(top, actions, UiTheme.space("lg"), 0, false)).left().row();
        VisTable filters = controls.filterBar(this::updateDynamicComponents, placeDay(save), // POS-c
                com.rndmodgames.futtoboru.engine.country.CountryContext.of(currentClub));
        // TRF-11: the Abroad filter swaps the pool for the men of clubs in other countries we may approach
        ListControls.check(filters, ABROAD_KEY, abroad, on -> abroad = on, this::updateDynamicComponents);
        if (abroad) { // POL-08: off by default, kept with the other filters
            ListControls.check(filters, WILLING_ONLY_KEY, willingOnly, on -> willingOnly = on,
                    this::updateDynamicComponents);
        }
        this.add(filters).left().row();
        if (abroad) {
            VisTable card = AbroadCard.card(save, currentClub, save.getGameDate(), Futtoboru.randomOf(game),
                    willingOnly, this::updateDynamicComponents,
                    game.getGameEngine() == null ? null : game.getGameEngine().getMainMenuManager());
            VisScrollPane pane = UiScroll.vertical(card);
            UiFit.open(pane);
            this.add(pane).grow().left().top().row();
            this.align(Align.top);
            return;
        }
        // TRF-06: the calendar strip names the league's transfer deadline (none before its event)
        String deadline = com.rndmodgames.futtoboru.engine.recruitment.TransferDeadline.stripLine(save, currentClub,
                save.getGameDate() != null ? save.getGameDate().toLocalDate() : null);
        if (deadline != null) {
            VisLabel strip = new WrapLabel(deadline);
            strip.setName(DEADLINE_STRIP);
            strip.setWrap(true);
            strip.setColor(UiTheme.color("state.warning"));
            this.add(strip).left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).padBottom(UiTheme.space("sm")).row();
        }
        // ARG-PLAY-3: under a strictly amateur body (the AAFL), money or a clerkship slipped to a man of a rival club
        VisTable marron = MarronCard.card(save, currentClub, save.getGameDate(), Futtoboru.randomOf(game),
                this::updateDynamicComponents);
        if (marron != null) {
            this.add(marron).left().padBottom(UiTheme.space("sm")).row();
        }
        // SCOT-PRO: with a Scottish region, an English club may lure a man of a Scottish club south (before 1893)
        if (com.rndmodgames.futtoboru.engine.country.CountryFacts.isPoachSource(region.country())) { // DC-05b: a poached country
            VisTable scots = ScotchProfessorsCard.card(save, currentClub, save.getGameDate(),
                    Futtoboru.randomOf(game), this::updateDynamicComponents);
            if (scots != null) {
                this.add(scots).left().padBottom(UiTheme.space("sm")).row();
            }
        } else {
            // SCOT-PRO2: elsewhere, a one-line pointer north (English club, before 1893) with a button to Scotland
            String north = null;
            for (PoolRegion r : regions) {
                if (north == null && com.rndmodgames.futtoboru.engine.country.CountryFacts.isPoachSource(r.country())) {
                    north = r.dataId();
                }
            }
            final String to = north;
            VisTable hint = to == null ? null
                    : ScotchProfessorsCard.hint(currentClub, save.getGameDate(), () -> {
                        regionId = to;
                        updateDynamicComponents();
                    });
            if (hint != null) {
                this.add(hint).left().padBottom(UiTheme.space("sm")).row();
            }
        }

        LocalDateTime today = save.getGameDate() != null ? save.getGameDate() : LocalDateTime.now();
        List<Row> shown = buildRows(save, men, today);
        coach.add(CandidateHelp.coach(verdictRows)).left();

        // the man in the panel: the one clicked, else our pick, else the first of the list
        Row open = null;
        for (Row r : shown) {
            if (selected != null && selected.equals(r.c().getPlayer().getId())) {
                open = r;
            }
        }
        if (open == null && !shown.isEmpty()) {
            Row pick = CandidateHelp.pick(shown);
            open = pick != null ? pick : shown.get(0);
        }
        VisTable list = new VisTable(true);
        if (open != null && comparing != null && comparing.equals(open.c().getPlayer().getId())) {
            // PT-C04b: the Compare card of the man in the panel, above the list (it is wider than the panel)
            VisTable cmp = CompareCard.card(game, save, currentClub, open.c().getPlayer(), () -> {
                comparing = null;
                updateDynamicComponents();
            });
            if (cmp != null) {
                list.add(cmp).left().padBottom(UiTheme.space("lg")).row();
            }
        }
        list.add(rows).left().top();
        if (ShortlistSideCard.fits()) { // RES-04b: at 1440p the short list sits beside the candidates
            list.add(ShortlistSideCard.card(game instanceof Futtoboru && ((Futtoboru) game).getGameEngine() != null
                    ? ((Futtoboru) game).getGameEngine().getMainMenuManager() : null, save, currentClub,
                    today.toLocalDate())).left().top().padLeft(UiTheme.space("lg"));
        }
        UiFit.fit(list); // QOL2-U2: the columns shrink to the viewport, never outside it
        VisScrollPane scroll = UiScroll.vertical(list);
        UiFit.open(scroll);
        VisTable body;
        if (open != null) {
            VisTable panel = detail(save, open, today);
            panel.setName("cand-panel");
            VisScrollPane side = UiScroll.vertical(panel);
            UiFit.open(side);
            // FIX-FITPANE: the panel moves under the list when the content panel is too narrow for both (960x540);
            // beside it, list and panel pinned the screen 185 px wider than the panel, which cut it off
            body = new com.rndmodgames.futtoboru.ui.SideBySide(scroll, side, UiTheme.space("xs"), PANEL_W, true);
        } else {
            body = new VisTable(true);
            body.add(scroll).grow().top();
        }
        UiFit.fit(body);
        this.add(body).grow().row();
        scroll.invalidateHierarchy(); // PT-E05: the content was refilled, the pane measures it again
        scroll.layout();
        this.align(Align.top);
    }

    /** TRF-11: the Abroad filter's key (its check box is named "filter-" + this) */
    public static final String ABROAD_KEY = "trf11_filter_abroad";
    /** TRF-11: the Abroad filter is on */
    private boolean abroad;

    /** POL-08: the "willing only" filter's key (its check box is named "filter-" + this) */
    public static final String WILLING_ONLY_KEY = "pol08_filter_willing_only";
    /** POL-08: the Abroad list leaves out the men whose club would not sell */
    private boolean willingOnly;

    /** TRF-11: turn the Abroad filter on or off (as its check box would) */
    public void showAbroad(boolean on) {
        this.abroad = on;
    }

    /** TRF-07: the Loans tab is open (only while the club's league allows loans) */
    private boolean loansTab;

    /** TRF-07: the names of the two tab buttons (tests). */
    public static final String TAB_CANDIDATES = "trf07-tab-candidates";
    public static final String TAB_LOANS = "trf07-tab-loans";

    /** TRF-07: open the Loans tab (true) or the candidate pools (false). */
    public void showLoans(boolean loans) {
        this.loansTab = loans;
        if (loans) {
            this.boysTab = false;
        }
    }

    /** RG-16: the Boys worth watching tab is open (only with regens on) */
    private boolean boysTab;

    public static final String TAB_BOYS = "rg16-tab-boys";

    /** RG-16: open the Boys worth watching tab (true) or the candidate pools (false). */
    public void showBoys(boolean boys) {
        this.boysTab = boys;
        if (boys) {
            this.loansTab = false;
        }
    }

    private VisTable tabs(boolean loans, boolean boys) {
        VisTable bar = new VisTable(true);
        bar.add(tab(TAB_CANDIDATES, "trf07_tab_candidates", false, false)).left();
        if (boys) {
            bar.add(tab(TAB_BOYS, "rg16_tab_boys", false, true)).left();
        }
        if (loans) {
            bar.add(tab(TAB_LOANS, "trf07_tab_loans", true, false)).left();
        }
        return bar;
    }

    private VisTextButton tab(String name, String key, boolean loans, boolean boys) {
        VisTextButton b = new VisTextButton(text(key));
        b.setName(name);
        b.setDisabled(loansTab == loans && boysTab == boys); // the open tab is the one that cannot be pressed
        b.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (!b.isDisabled()) {
                    loansTab = loans;
                    boysTab = boys;
                    updateDynamicComponents();
                }
            }
        });
        return b;
    }

    private void openShortlist() {
        if (game.getGameEngine() != null && game.getGameEngine().getMainMenuManager() != null) {
            game.getGameEngine().getMainMenuManager().setActiveMainScreen(GameScreenId.SHORTLIST);
        }
    }

    /** TRF-06: the name of the calendar strip's transfer-deadline line (tests). */
    public static final String DEADLINE_STRIP = "trf06-strip";

    /** One man of the list with the staff's verdict. */
    record Row(Candidate c, Perception.Report report, CandidateOpinions.Verdict v, ShortlistEntry entry,
            List<CandidateOpinions.Judge> judges, boolean favoured, int asked) {
    }

    /** RES-04c: the first thing the trainer's view picks out of him ("a rare turn of speed"), "-" when he has seen none */
    static String standsOut(Row r) {
        if (!r.v().trainer().seen()) {
            return "-";
        }
        boolean keeper = r.c().getPlayer().getPosition() == Position.GOALKEEPER;
        List<String> keys = Perception.phraseKeys(CandidateOpinions.trainerRanges(r.report()), keeper);
        return keys.isEmpty() || "perceive_not_seen".equals(keys.get(0)) ? "-" : text(keys.get(0));
    }

    /** QOL-CANDIDATES-HELP: the verdicts of the last build, for the help block */
    private List<Row> verdictRows = new ArrayList<>();

    /** QOL2-U8: a label on one line, cut with "..." when the column is narrower than its text */
    private static VisLabel oneLine(String text) {
        VisLabel l = new WrapLabel(text);
        l.setEllipsis(true);
        return l;
    }

    /** POS-c: the id of the place {@code p} would play for {@code club} on {@code day} (null: no position) */
    static String placeId(Player p, Club club, java.time.LocalDate day) {
        com.rndmodgames.futtoboru.engine.positions.Place place = com.rndmodgames.futtoboru.engine.positions.Places.of(p,
                com.rndmodgames.futtoboru.engine.country.CountryContext.of(club), day);
        return place != null ? place.id() : null;
    }

    /** POS-c: the game day the lists read places on (null: none) */
    private static java.time.LocalDate placeDay(SaveGame save) {
        return save != null && save.getGameDate() != null ? save.getGameDate().toLocalDate() : null;
    }

    /** QOL2-U8: a click on a (non-button) cell of a row opens that man in the panel */
    private void clickToOpen(Actor cell, Player p) {
        cell.setTouchable(com.badlogic.gdx.scenes.scene2d.Touchable.enabled);
        cell.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                if (p.getId() != null && !p.getId().equals(selected)) {
                    reportOpen = false;
                    comparing = null;
                }
                selected = p.getId();
                updateDynamicComponents();
            }
        });
    }

    private <T extends Actor> void put(T cell, int col) {
        rows.add(cell).left().top().width(colW()[col]);
    }

    /** the list index of the column that is {@code col} in the narrow list (RES-04c: the wide list also has asks and
     *  stands-out columns after the committee's) */
    private int at(int col) {
        if (!wideList || col < 4) {
            return col;
        }
        return col < 6 ? col + 2 : col + (standCol ? 4 : 3);
    }

    private float[] colW() {
        return standCol ? COL_W_WIDER : wideList ? COL_W_WIDE : COL_W;
    }

    /** @return the men in the order shown; the rows (one line each) are in {@link #rows} */
    private List<Row> buildRows(SaveGame save, List<Candidate> men, LocalDateTime today) {
        // POS-c: each man's place as this club would play him today (its country's set)
        String country = com.rndmodgames.futtoboru.engine.country.CountryContext.of(currentClub);
        java.time.LocalDate day = today != null ? today.toLocalDate() : null;
        rows.clear();
        rows.setName("cand-rows");
        verdictRows = new ArrayList<>();
        wideList = com.rndmodgames.futtoboru.ui.UiScale.isWide();
        standCol = com.rndmodgames.futtoboru.ui.UiScale.logicalWidth() >= 2000;
        String[] headers = { "candidates_col_rec", "candidates_col_name", "candidates_col_age",
                "candidates_col_position", "candidates_col_trainer", "candidates_col_committee",
                "candidates_col_tip", "shortlist_col_action" };
        CandidateListData.Column[] sorts = { CandidateListData.Column.PICK, CandidateListData.Column.NAME,
                CandidateListData.Column.AGE, CandidateListData.Column.POSITION, CandidateListData.Column.TRAINER,
                CandidateListData.Column.COMMITTEE, CandidateListData.Column.TIP, null };
        if (wideList) {
            headers = new String[] { "candidates_col_rec", "candidates_col_name", "candidates_col_age",
                    "candidates_col_position", "table_club", "candidates_col_origin", "candidates_col_trainer",
                    "candidates_col_committee", "candidates_col_asks", "candidates_col_tip", "shortlist_col_action" };
            sorts = new CandidateListData.Column[] { CandidateListData.Column.PICK, CandidateListData.Column.NAME,
                    CandidateListData.Column.AGE, CandidateListData.Column.POSITION, null, null,
                    CandidateListData.Column.TRAINER, CandidateListData.Column.COMMITTEE, null,
                    CandidateListData.Column.TIP, null };
            if (standCol) { // the stands-out column sits after the asks
                java.util.List<String> h = new ArrayList<>(java.util.Arrays.asList(headers));
                h.add(9, "candidates_col_standout");
                headers = h.toArray(new String[0]);
                java.util.List<CandidateListData.Column> sl = new ArrayList<>(java.util.Arrays.asList(sorts));
                sl.add(9, null);
                sorts = sl.toArray(new CandidateListData.Column[0]);
            }
        }
        for (int h = 0; h < headers.length; h++) {
            // U-20: the in-game dress styles the header row (small, dim) and right-aligns the age over its numbers
            // PT-C04s: a click on a heading sorts by it, a second click reverses
            VisLabel head = controls.heading(headers[h], sorts[h], this::updateDynamicComponents);
            head.setEllipsis(true);
            put(head, h);
        }
        rows.row();
        List<Row> list = new ArrayList<>();
        if (men.isEmpty()) {
            rows.add(new WrapLabel(text("candidates_empty"))).colspan(headers.length).left();
            return list;
        }
        List<CandidateListData.Item<Row>> items = new ArrayList<>();
        verdictRows = verdicts(game, currentClub, save, men, today);
        Row pick = CandidateHelp.pick(verdictRows);
        for (Row r : verdictRows) {
            Person who = r.c().getPlayer().getPerson();
            items.add(new CandidateListData.Item<>(r, who.getName() + " " + who.getLastname(),
                    who.getBirthDate() != null ? CandidatePools.age(who, today) : 0, r.c().getPlayer().getPosition(),
                    r.v().trainer().level(), r.v().score(), r.v().committee().wage().ordinal(),
                    r.v().tipped(), r.c().getPlaysFor(), 0, r.favoured(),
                    placeId(r.c().getPlayer(), currentClub, day))); // POS-c
        }
        for (CandidateListData.Item<Row> i : CandidateListData.apply(items, controls.column(),
                controls.descending(), controls.filter())) {
            list.add(i.ref());
        }
        if (list.isEmpty() && controls.filtering()) {
            rows.add(new WrapLabel(text("candidates_filter_none"))).colspan(headers.length).left();
            return list;
        }
        Long open = selected;
        for (Row r : list) {
            Candidate c = r.c();
            Player p = c.getPlayer();
            Person person = p.getPerson();
            CandidateOpinions.Verdict v = r.v();
            // the marker: our pick, or recommended
            VisLabel mark = oneLine(r == pick ? "*" : v.recommended() ? "+" : "");
            mark.setColor(UiTheme.color(r == pick ? "accent" : "state.positive"));
            clickToOpen(mark, p);
            put(mark, 0);
            VisLabel name = oneLine(person.getName() + " " + person.getLastname());
            if (open != null && open.equals(p.getId())) {
                name.setColor(UiTheme.color("accent"));
            }
            name.setName("cand-row");
            clickToOpen(name, p);
            put(name, 1);
            VisLabel age = oneLine(person.getBirthDate() != null ? String.valueOf(CandidatePools.age(person, today)) : "-");
            clickToOpen(age, p);
            put(age, 2);
            VisLabel pos = oneLine(p.getPosition() != null // POS-c: the place he would play for us today
                    ? com.rndmodgames.futtoboru.engine.positions.PlaceWords.abbreviation(p, country, day) : "-");
            com.rndmodgames.futtoboru.ui.UiTooltips.tipText(pos,
                    com.rndmodgames.futtoboru.engine.positions.PlaceWords.name(p, country, day));
            clickToOpen(pos, p);
            put(pos, 3);
            // PT-C04: the trainer's word and its stars (D46: as sure as his own view)
            VisTable trainer = new VisTable();
            trainer.setName(TRAINER_CELL);
            if (v.trainer().seen()) {
                boolean keeper = p.getPosition() == Position.GOALKEEPER;
                VisLabel word = oneLine(CandidateSourcesText.trainerLevel(v.trainer()));
                word.setColor(UiTheme.color("text.primary"));
                // FIX-UXWALK: "A fair player, no more" and five stars is ~215 px, over the column; the word gives way
                // (ends in "...", whole on hover) and the stars never do: UiFit floors the cell at the stars, so they
                // cannot run over the committee column
                com.rndmodgames.futtoboru.ui.UiTooltips.tipText(word, CandidateSourcesText.trainerLevel(v.trainer()));
                trainer.add(word).left().growX().minWidth(com.badlogic.gdx.scenes.scene2d.ui.Value.zero).padRight(UiTheme.space("xs"));
                trainer.add(PerceptionCard.stars(CandidateSourcesText.levelStars(
                        CandidateOpinions.trainerRanges(r.report()), keeper))).left();
            } else {
                VisLabel unseen = oneLine(CandidateSourcesText.trainerLevel(v.trainer()));
                unseen.setColor(UiTheme.color("text.muted"));
                trainer.add(unseen).left().growX();
            }
            clickToOpen(trainer, p);
            if (wideList) { // RES-03b: the club he plays for and where he comes from
                VisLabel club = oneLine(c.getPlaysFor() != null ? c.getPlaysFor() : text("candidates_no_club"));
                club.setColor(UiTheme.color("text.secondary"));
                clickToOpen(club, p);
                put(club, 4);
                // FIX-FONT-LEAK: the origin wraps in its column (at the real fonts the longest needs 342 of 270 px)
                VisLabel from = new WrapLabel(origin(c, person));
                from.setWrap(true);
                from.setColor(UiTheme.color("text.secondary"));
                clickToOpen(from, p);
                put(from, 5);
            }
            put(trainer, at(4));
            // what the committee makes of him, in one word
            VisLabel committee = oneLine(r.favoured() ? text("u8_favoured") : committeeWord(v.committee()));
            committee.setColor(UiTheme.color(v.committee().wage() == CandidateOpinions.Wage.OVER ? "state.warning"
                    : r.favoured() ? "state.positive" : "text.secondary"));
            clickToOpen(committee, p);
            put(committee, at(5));
            if (wideList) { // RES-04c: what he asks (stored in the row when the list was built) and what stands out in him
                VisLabel asks = oneLine(com.rndmodgames.localization.GameFormat.money(
                        com.rndmodgames.futtoboru.data.ContractBand.ofShillings(r.asked())));
                asks.setColor(UiTheme.color(v.committee().wage() == CandidateOpinions.Wage.OVER ? "state.warning"
                        : "text.secondary"));
                com.rndmodgames.futtoboru.ui.UiTooltips.tip(asks, "tip_candidates_col_asks");
                clickToOpen(asks, p);
                put(asks, 8);
                if (standCol) {
                    VisLabel stands = oneLine(standsOut(r));
                    stands.setColor(UiTheme.color("text.secondary"));
                    com.rndmodgames.futtoboru.ui.UiTooltips.tipText(stands, standsOut(r));
                    clickToOpen(stands, p);
                    put(stands, 9);
                }
            }
            // R-05: who tipped him
            ShortlistEntry entry = r.entry();
            boolean tippedBy = v.tipped() && entry != null;
            VisLabel tip = oneLine(tippedBy && entry.getSuggestedRole() != null
                    ? text(PerceptionCard.ROLE_KEY + entry.getSuggestedRole())
                    : tippedBy ? CandidateSourcesText.suggestedBy(entry) : text("candidates_no_tip"));
            if (tippedBy) {
                com.rndmodgames.futtoboru.ui.UiTooltips.tipText(tip, CandidateSourcesText.suggestedBy(entry));
            }
            tip.setColor(UiTheme.color("text.secondary"));
            clickToOpen(tip, p);
            put(tip, at(6));
            // R-05: on the shortlist, or the one primary action, Add
            if (entry != null && entry.isListed()) {
                VisLabel listed = oneLine(text("u8_on_list"));
                listed.setColor(UiTheme.color("text.secondary"));
                clickToOpen(listed, p);
                put(listed, at(7));
            } else {
                VisTextButton add = new VisTextButton(text("candidates_add"));
                com.rndmodgames.futtoboru.ui.UiTooltips.tip(add, "tip_ux_candidates_add");
                add.addListener(new ChangeListener() {
                    @Override
                    public void changed(ChangeEvent event, Actor actor) {
                        Shortlists.add(save, currentClub, p, today);
                        updateDynamicComponents();
                    }
                });
                rows.add(add).left().top().width(colW()[at(7)]);
            }
            rows.row();
        }
        return list;
    }

    /** by {@code CandidateOpinions.Wage} ordinal: AMATEUR, WITHIN, OVER */
    private static final String[] WAGE_WORDS = { "u8_wage_amateur", "u8_wage_within", "u8_wage_over" };

    /** QOL2-U8: the committee's view of his wage in one word (Amateur, Within, Over) */
    static String committeeWord(CandidateOpinions.Favour f) {
        return text(WAGE_WORDS[f.wage().ordinal()]);
    }

    /** QOL2-U8: the right panel: the full views of one man and the secondary actions */
    private VisTable detail(SaveGame save, Row r, LocalDateTime today) {
        Candidate c = r.c();
        Player p = c.getPlayer();
        Person person = p.getPerson();
        CandidateOpinions.Verdict v = r.v();
        float inner = PANEL_W - 2 * UiTheme.space("sm") - 20f;
        VisTable t = Cards.card();
        // who he is
        VisLabel head = PlayerLink.to(game.getGameEngine() == null ? null : game.getGameEngine().getMainMenuManager(),
                p, person.getName() + " " + person.getLastname());
        head.setColor(UiTheme.color("accent"));
        t.add(head).left().width(inner).minWidth(WrapLabel.narrowest()).row();
        String plays = c.getPlaysFor() != null ? c.getPlaysFor() : text("candidates_no_club");
        VisLabel where = new WrapLabel(origin(c, person) + " - " + plays);
        where.setWrap(true);
        where.setColor(UiTheme.color("text.secondary"));
        t.add(where).left().width(inner).minWidth(WrapLabel.narrowest()).row();
        // REC-READ: why he is in the list and the next step
        boolean onList = r.entry() != null && r.entry().isListed();
        RecruitmentSteps.Next next = RecruitmentSteps.next(RecruitmentSteps.state(save, currentClub, p, onList, today));
        VisLabel step = new WrapLabel(RecruitmentSteps.line(
                RecruitmentSteps.whyCandidateKey(v.recommended(), r.favoured(), v.tipped()), next));
        step.setWrap(true);
        step.setName("rec-read-step");
        step.setColor(UiTheme.color("text.secondary"));
        t.add(step).left().width(inner).minWidth(WrapLabel.narrowest()).padTop(UiTheme.space("xs")).row();
        // the trainer
        t.add(panelHead("candidates_col_trainer")).left().padTop(UiTheme.space("sm")).row();
        boolean keeper = p.getPosition() == Position.GOALKEEPER;
        if (v.trainer().seen()) {
            VisTable level = new VisTable();
            level.add(PerceptionCard.strong(CandidateSourcesText.trainerLevel(v.trainer()))).left()
                    .padRight(UiTheme.space("xs"));
            level.add(PerceptionCard.stars(CandidateSourcesText.levelStars(
                    CandidateOpinions.trainerRanges(r.report()), keeper))).left();
            t.add(level).left().row();
            VisLabel detail = Cards.dim(CandidateSourcesText.trainerDetail(v.trainer(), r.report().consensus(), p));
            detail.setWrap(true);
            t.add(detail).left().width(inner).minWidth(WrapLabel.narrowest()).row();
            t.add(PerceptionCard.areas(CandidateOpinions.trainerRanges(r.report()), keeper, false)).left()
                    .padTop(UiTheme.space("xxs")).row();
        } else {
            VisLabel unseen = new WrapLabel(CandidateSourcesText.trainerLevel(v.trainer()));
            unseen.setColor(UiTheme.color("text.muted"));
            t.add(unseen).left().row();
        }
        // the secretary's hearsay: each judge's words, his stars under them
        if (!r.judges().isEmpty()) {
            t.add(panelHead("u8_col_secretary")).left().padTop(UiTheme.space("sm")).row();
        }
        for (CandidateOpinions.Judge j : r.judges()) {
            VisLabel said = new WrapLabel(CandidateSourcesText.judgeLine(j));
            said.setWrap(true);
            t.add(said).left().width(inner).minWidth(WrapLabel.narrowest()).padTop(UiTheme.space("xxs")).row();
            t.add(PerceptionCard.stars(CandidateSourcesText.judgeStars(j))).left().row();
        }
        String doubt = CandidateSourcesText.disagreeLine(r.judges());
        if (!doubt.isEmpty()) {
            VisLabel said = new WrapLabel(doubt);
            said.setWrap(true);
            t.add(said).left().width(inner).minWidth(WrapLabel.narrowest()).row();
        }
        RG10bTalkHint.add(t, save, currentClub, p, game.random(), inner);
        FollowedLine.add(t, c, currentClub, inner); // RG-17
        // the committee
        t.add(panelHead("candidates_col_committee")).left().padTop(UiTheme.space("sm")).row();
        VisLabel committee = new WrapLabel(CandidateSourcesText.committeeLine(v.committee())
                + (r.favoured() ? "\n" + text("opinion_favours") : ""));
        committee.setWrap(true);
        if (v.committee().wage() == CandidateOpinions.Wage.OVER) {
            committee.setColor(UiTheme.color("state.warning"));
        }
        t.add(committee).left().width(inner).minWidth(WrapLabel.narrowest()).row();
        // who tipped him
        if (v.tipped() && r.entry() != null) {
            t.add(panelHead("candidates_col_tip")).left().padTop(UiTheme.space("sm")).row();
            VisLabel tip = new WrapLabel(CandidateSourcesText.suggestedBy(r.entry()));
            tip.setWrap(true);
            t.add(tip).left().width(inner).minWidth(WrapLabel.narrowest()).row();
        }
        // the secondary actions: Report, Offer (once he is listed), Compare, trial
        VisTable actions = new VisTable(true);
        VisTextButton report = new VisTextButton(text("candidates_report"));
        com.rndmodgames.futtoboru.ui.UiTooltips.tip(report, "tip_ux_candidates_report");
        report.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                selected = p.getId();
                reportOpen = !reportOpen;
                updateDynamicComponents();
            }
        });
        actions.add(report).left();
        String whyOffer = Signings.whyNot(save, currentClub, p, today.toLocalDate());
        boolean bidRoute = Signings.bidRoute(whyOffer);
        if (onList || bidRoute) {
            VisTextButton offer = new VisTextButton(text("signing_offer"));
            offer.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    // SIGN-UX-01: one Signing view for every route (a free man, a man at a club, a man abroad), here
                    selected = p.getId();
                    bidOpen = !p.getId().equals(bidOpen) ? p.getId() : null;
                    updateDynamicComponents();
                }
            });
            actions.add(offer).left();
        }
        actions.add(CompareCard.button(() -> {
            selected = p.getId();
            comparing = p.getId().equals(comparing) ? null : p.getId();
            updateDynamicComponents();
        })).left();
        t.add(actions).left().padTop(UiTheme.space("sm")).row();
        String pending = BidTalks.pendingLine(save, currentClub, p); // SIGN-FIX-03
        if (pending != null) {
            VisLabel pl = new WrapLabel(pending);
            pl.setWrap(true);
            pl.setName("pending-answer");
            pl.setColor(UiTheme.color("accent"));
            t.add(pl).left().width(inner).minWidth(WrapLabel.narrowest()).padTop(UiTheme.space("xs")).row();
        }
        if (p.getId().equals(bidOpen) || BidTalks.agreed(save, currentClub, p) != null) {
            VisTable bid = SigningView.view(save, currentClub, p, today, game.random(), this::updateDynamicComponents,
                    game.getGameEngine() == null ? null : game.getGameEngine().getMainMenuManager());
            if (bid != null) {
                t.add(Cards.wrap(bid)).left().width(inner).minWidth(WrapLabel.narrowest())
                        .padTop(UiTheme.space("xs")).row();
            }
        }
        t.add(TrialControl.build(game, save, currentClub, p, today, this::updateDynamicComponents)).left()
                .padTop(UiTheme.space("xs")).row();
        if (reportOpen) {
            t.add(PerceptionCard.card(game.getSession(), person.getName() + " " + person.getLastname(), p,
                    r.report(), this::updateDynamicComponents)).left().padTop(UiTheme.space("sm")).row();
        }
        return t;
    }

    private static VisLabel panelHead(String key) {
        VisLabel l = new WrapLabel(text(key));
        l.setColor(UiTheme.color("text.heading"));
        return l;
    }

    /** PT-C04: the trainer's and committee's view of every man, and the recommended picks. */
    static List<Row> verdicts(Futtoboru game, Club currentClub, SaveGame save, List<Candidate> men,
            LocalDateTime today) {
        int season = CandidatePools.poolSeason(save, today.toLocalDate());
        ContractBand band = ContractManager.bandOf(save, currentClub, season);
        int bandMax = band != null && band.getSeasonWageMax() != null ? ContractBand.shillings(band.getSeasonWageMax())
                : 0;
        PoolRegion own = CandidatePools.regionOf(save, currentClub);
        List<Row> out = new ArrayList<>();
        for (Candidate c : men) {
            Player p = c.getPlayer();
            if (p == null || p.getPerson() == null) {
                continue;
            }
            Perception.Report report = Perception.report(save, p, c, game.random());
            boolean keeper = p.getPosition() == Position.GOALKEEPER;
            CandidateOpinions.Opinion trainer = CandidateOpinions.trainer(report, keeper);
            int wanted = Signings.wantedShillings(save, currentClub, p, today.toLocalDate(), game.random());
            CandidateOpinions.Favour favour = new CandidateOpinions.Favour(CandidateOpinions.wage(wanted, bandMax),
                    own != null && own.dataId().equals(c.getRegion()),
                    CandidateOpinions.reputationBand(p.getPerson().getReputation()));
            ShortlistEntry entry = Shortlists.entry(save, currentClub.getId(), p.getId());
            boolean tipped = entry != null && entry.getSuggestedBy() != null;
            out.add(new Row(c, report, new CandidateOpinions.Verdict(trainer, favour, tipped,
                    CandidateOpinions.score(trainer, favour, tipped,
                            CandidateOpinions.talk(save, currentClub, p, c, game.random())), false), entry,
                    CandidateOpinions.judges(report, keeper), false, wanted));
        }
        double[] scores = new double[out.size()];
        int[] levels = new int[out.size()];
        for (int i = 0; i < out.size(); i++) {
            scores[i] = out.get(i).v().score();
            levels[i] = out.get(i).v().trainer().level();
        }
        for (int i : CandidateOpinions.recommended(scores, levels)) {
            Row r = out.get(i);
            CandidateOpinions.Verdict v = r.v();
            out.set(i, new Row(r.c(), r.report(), new CandidateOpinions.Verdict(v.trainer(), v.committee(),
                    v.tipped(), v.score(), true), r.entry(), r.judges(), false, r.asked()));
        }
        boolean[] eligible = new boolean[out.size()];
        for (int i = 0; i < out.size(); i++) {
            eligible[i] = out.get(i).v().trainer().seen()
                    && out.get(i).v().committee().wage() != CandidateOpinions.Wage.OVER;
        }
        int fav = CandidateOpinions.favoured(scores, eligible);
        if (fav >= 0) {
            Row r = out.get(fav);
            out.set(fav, new Row(r.c(), r.report(), r.v(), r.entry(), r.judges(), true, r.asked()));
        }
        return out;
    }

    /** "Ireland, came over aged 6 (Mill hand)": birth country, arrival, backstory. */
    static String origin(Candidate c, Person person) {
        String country = person.getCountry() != null ? person.getCountry().getCommonName() : "-";
        // QOL2-U8: an age of 0 (or less) is "not known", not "came over aged 0"
        String born = c.getArrivedAge() != null && c.getArrivedAge() > 0
                ? LanguageModLoader.format("candidates_came_over", country, c.getArrivedAge())
                : country;
        if (c.getOrigin() == null) {
            return born;
        }
        return LanguageModLoader.format("candidates_origin_line", born, text(originKey(c.getOrigin())));
    }

    /** @return the bundle key of an origin backstory ({@code gentleman-amateur} -> {@code origin_gentleman_amateur}) */
    public static String originKey(String originId) {
        return "origin_" + originId.replace('-', '_');
    }

    private static String text(String key) {
        return LanguageModLoader.getValue(key);
    }
}
