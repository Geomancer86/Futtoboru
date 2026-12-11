package com.rndmodgames.futtoboru.tables.jobs;

import com.rndmodgames.futtoboru.ui.UiFit;
import com.rndmodgames.futtoboru.ui.UiScroll;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisScrollPane;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.jobs.ApplicationStatus;
import com.rndmodgames.futtoboru.data.jobs.JobApplication;
import com.rndmodgames.futtoboru.data.jobs.JobOpening;
import com.rndmodgames.futtoboru.engine.club.PostAdvert;
import com.rndmodgames.futtoboru.engine.club.RoleTitles;
import com.rndmodgames.futtoboru.engine.committee.CommitteeManager;
import com.rndmodgames.futtoboru.engine.finances.Money;
import com.rndmodgames.futtoboru.engine.jobs.ClubHearsay;
import com.rndmodgames.futtoboru.engine.jobs.JobManager;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.tables.club.Cards;
import com.rndmodgames.futtoboru.tables.jobs.JobBoardData.Column;
import com.rndmodgames.futtoboru.tables.jobs.JobBoardData.Row;
import com.rndmodgames.futtoboru.tables.recruitment.ListControls;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.futtoboru.ui.UiTooltips;
import com.rndmodgames.futtoboru.ui.UiDialogs;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * Job Board Screen Table v1
 *
 * Displays all available job openings with apply functionality.
 *
 * <p>J-01: the openings taking applications (before their deadline, the post still vacant), the salary through
 * {@link Money#format}, the deadline as a date, and for a post the player applied to the state of his
 * application (one per post) instead of Apply.
 *
 * <p>QOL-13: a division column and the wage in words; a click on Club, Division or Salary sorts, a filter row keeps
 * one division and, when ticked, only the posts he can still apply for (the shared {@link ListControls}, the data
 * work {@link JobBoardData}); the choices stay for the session.
 *
 * @author Geomancer86
 */
public class JobBoardScreenTable extends VisTable {

    private static final int COLUMNS = 8;
    /** the narrowest the wage column goes (its words cut with an ellipsis first): a value column shrunk as UiFit does */
    private static float wageMin() {
        return UiTheme.size("col.value") * UiFit.SHRINK;
    }

    /** QOL-13: sort and filter, kept while the screen lives (the session) */
    private final ListControls<Column> controls = new ListControls<>(null, JobBoardData::defaultDescending, false);
    private String division;
    private boolean canApplyOnly;
    private final java.util.Map<Object, List<Club>> peerMap = new java.util.HashMap<>();

    Game game;
    SaveGame currentGame;
    JobManager jobManager;

    VisTable jobsListTable;
    VisScrollPane jobsScrollPane;

    private com.rndmodgames.futtoboru.menu.MainMenuManager menuManager;

    /** UXP-20: the club names are links once the menu is known */
    public void setMenuManager(com.rndmodgames.futtoboru.menu.MainMenuManager menuManager) {
        this.menuManager = menuManager;
    }

    public JobBoardScreenTable(Game parent) {
        super(true);

        this.game = parent;
        this.currentGame = ((Futtoboru)game).getSession().getGame();
        this.jobManager = ((Futtoboru)game).getJobManager();

        // Title
        this.row();
        this.add(Cards.heading(LanguageModLoader.getValue("job_board"), "heading")).colspan(2).left()
                .padLeft(UiTheme.space("sm"));
        this.row();
        this.add(Cards.prose(LanguageModLoader.getValue("jobs_top_post_note"), "text.secondary")).colspan(2)
                .left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).padLeft(UiTheme.space("sm"));
        this.row();
        this.addSeparator();

        // Jobs list
        jobsListTable = new VisTable(true);
        jobsListTable.top();

        jobsScrollPane = UiScroll.vertical(jobsListTable);
        jobsScrollPane.setFadeScrollBars(false);

        this.row();
        this.add(jobsScrollPane).grow().colspan(2);

        updateDynamicComponents();
    }

    public void updateDynamicComponents() {
        if (jobManager == null || currentGame == null) {
            return;
        }

        jobsListTable.clear();

        boolean national = nationalPosts();
        List<JobOpening> jobs = jobManager.getAvailableJobs();
        if (jobs.isEmpty() && national) {
            return;
        }
        if (jobs.isEmpty()) {
            com.rndmodgames.futtoboru.ui.EmptyState.into(jobsListTable, new com.rndmodgames.futtoboru.ui.EmptyState(
                    LanguageModLoader.getValue("jobs_no_openings_title"),
                    LanguageModLoader.getValue("jobs_no_openings_why"), null, null));
            return;
        }

        // QOL-13: the openings as rows of the pure list data
        Person owner = currentGame.getOwner();
        List<Row<JobOpening>> all = new ArrayList<>();
        List<Long> salaries = new ArrayList<>();
        for (JobOpening job : jobs) {
            Club club = currentGame.getClubById(job.getClubId());
            Profession profession = ((Futtoboru) game).getSession().database().getProfessionById(job.getProfessionId());
            if (club == null || profession == null) {
                continue;
            }
            League league = CommitteeManager.leagueOf(currentGame, club);
            String division = league != null && league.getName() != null ? league.getName()
                    : LanguageModLoader.getValue("jobs_no_division");
            int level = league != null ? com.rndmodgames.futtoboru.engine.season.Leagues.effectiveLevelOf(currentGame, league) : Integer.MAX_VALUE;
            long pence = pence(job.getSalary());
            boolean canApply = owner == null || jobManager.getApplicationFor(owner, job) == null;
            all.add(new Row<>(job, club.getName(), division, level, pence, canApply));
            salaries.add(pence);
        }
        List<String> divisions = JobBoardData.divisions(all);
        if (division != null && !divisions.contains(division)) {
            division = null;
        }

        // UXP-27: the post that best suits his standing, one press to apply, with the why
        jobsListTable.row();
        jobsListTable.add(primaryCard(owner)).colspan(COLUMNS).growX().left().padBottom(UiTheme.space("xs"));
        // UXP-27: each club's money and what its board expects, judged among its own country's clubs
        peerMap.clear();
        for (Club c : currentGame.getAllClubs()) {
            if (c != null) {
                peerMap.computeIfAbsent(c.getCountry(), k -> new ArrayList<>()).add(c);
            }
        }

        // QOL-13: the filter row (division, posts I can apply for), remembered for the session
        Runnable refresh = this::updateDynamicComponents;
        VisTable bar = ListControls.bar();
        List<String> names = new ArrayList<>();
        names.add(LanguageModLoader.getValue("jobs_filter_every_division"));
        names.addAll(divisions);
        ListControls.choice(bar, "jobs_filter_division", names,
                division == null ? 0 : divisions.indexOf(division) + 1,
                i -> division = i == 0 ? null : divisions.get(i - 1), refresh);
        ListControls.check(bar, "jobs_filter_can_apply", canApplyOnly, on -> canApplyOnly = on, refresh);
        jobsListTable.row();
        jobsListTable.add(bar).colspan(COLUMNS).left().padBottom(UiTheme.space("xs"));

        // Header: club, division and wage sort
        jobsListTable.row();
        jobsListTable.add(controls.heading("table_club", Column.CLUB, refresh)).width(UiTheme.size("col.wide"));
        jobsListTable.add(controls.heading("jobs_division", Column.DIVISION, refresh)).width(UiTheme.size("col.number"));
        jobsListTable.add(new WrapLabel(LanguageModLoader.getValue("jobs_standing"))).width(UiTheme.size("col.label"));
        jobsListTable.add(new WrapLabel(LanguageModLoader.getValue("jobs_position"))).width(UiTheme.size("col.value"));
        jobsListTable.add(controls.heading("jobs_salary", Column.WAGE, refresh)).width(UiTheme.size("col.wide"))
                .minWidth(wageMin()); // FIX-FITPANE: the wage line cuts first (MGR-11: 2 px over at 960x540, D31)
        jobsListTable.add(new WrapLabel(LanguageModLoader.getValue("jobs_contract"))).width(UiTheme.size("col.value"));
        jobsListTable.add(new WrapLabel(LanguageModLoader.getValue("jobs_deadline"))).width(UiTheme.size("col.number"));
        jobsListTable.add(new WrapLabel(LanguageModLoader.getValue("jobs_action"))).width(UiTheme.size("col.number"));
        jobsListTable.row();
        jobsListTable.addSeparator().colspan(COLUMNS); // V-01: full width, not the first column only

        List<Row<JobOpening>> shown = JobBoardData.apply(all, controls.column(), controls.descending(), division,
                canApplyOnly);
        if (shown.isEmpty()) {
            jobsListTable.row();
            jobsListTable.add(ListControls.noneLine("jobs_filter_none")).colspan(COLUMNS).left()
                    .width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).pad(UiTheme.space("sm"));
            return;
        }
        Club observer = currentGame.getCurrentClub();
        for (Row<JobOpening> r : shown) {
            JobOpening job = r.ref();
            Club club = currentGame.getClubById(job.getClubId());
            Profession profession = ((Futtoboru) game).getSession().database().getProfessionById(job.getProfessionId());

            jobsListTable.row();
            VisLabel clubName = com.rndmodgames.futtoboru.tables.widgets.EntityLink.toClub(menuManager, club, club.getName());
            clubName.setName("job-row");
            jobsListTable.add(clubName).width(UiTheme.size("col.wide"));
            VisLabel divisionName = new WrapLabel(r.division());
            divisionName.setEllipsis(true);
            jobsListTable.add(divisionName).width(UiTheme.size("col.number"));
            // STARS-03 (D46): the club's standing as he hears it, in words and stars
            jobsListTable.add(standing(currentGame, observer, club)).left().width(UiTheme.size("col.label"));
            // MGR-03 (D73): the post by the club's rung today ("Secretary-manager" at Wolves), not a fixed word
            VisLabel post = cut(RoleTitles.postName(currentGame, club, profession));
            post.setName("job-post");
            jobsListTable.add(post).width(UiTheme.size("col.value"));
            // QOL-13: the wage in words against the board, the figure after it
            String word = LanguageModLoader.getValue(JobBoardData.WAGE_KEYS[JobBoardData.wageBand(r.salaryPence(),
                    salaries)]);
            jobsListTable.add(cut(LanguageModLoader.format("jobs_wage_line", word,
                    Money.format(job.getSalary())))).width(UiTheme.size("col.wide")).minWidth(wageMin());
            jobsListTable.add(cut(LanguageModLoader.format("jobs_months", job.getContractLengthMonths()))).width(UiTheme.size("col.value"));
            jobsListTable.add(cut(job.getApplicationDeadline() != null
                    ? JobOfferScreenTable.date(job.getApplicationDeadline())
                    : LanguageModLoader.getValue("not_available"))).width(UiTheme.size("col.number"));

            JobApplication application = owner != null ? jobManager.getApplicationFor(owner, job) : null;
            VisTextButton applyButton;
            if (application != null) {
                // one application per post: its state (a chip) instead of Apply
                jobsListTable.add(StatusChip.of(application.getStatus())).left().width(UiTheme.size("col.number"));
                factsRow(club);
                powersRow(club, profession, owner);
                continue;
            } else {
                applyButton = new VisTextButton(LanguageModLoader.getValue("jobs_apply"));
                com.rndmodgames.futtoboru.ui.UiTooltips.tip(applyButton, "tip_ux_jobs_apply");
                final Long jobId = job.getId();
                // MGR-03: a change listener (a click or a key press), as every other button of the game
                applyButton.addListener(new ChangeListener() {
                    @Override
                    public void changed(ChangeEvent event, Actor actor) {
                        apply(jobId, club, profession);
                    }
                });
            }
            jobsListTable.add(applyButton).width(UiTheme.size("col.number"));
            factsRow(club);
            powersRow(club, profession, owner);
        }
        // FIX-FITPANE: the eight fixed columns ran 41 px past the list's pane at 1280x720 (cut off, not scrolled):
        // they shrink with the panel (the club, division and post cut with an ellipsis), as every other data table
        UiFit.fit(jobsListTable);
    }

    /** UXP-27: under a post, its club's money and what its board expects, in words and stars */
    private void factsRow(Club club) {
        VisLabel facts = Cards.prose(JobsActions.facts(club, peerMap.getOrDefault(club.getCountry(), List.of(club))),
                "text.secondary");
        facts.setName("job-facts");
        jobsListTable.row();
        jobsListTable.add(facts).colspan(COLUMNS).left().growX()
                .minWidth(WrapLabel.narrowest()).padLeft(UiTheme.space("sm"));
    }

    /** UXP-27: the card with the best-suited post as the primary action, or the club browser when none is open to him */
    private VisTable primaryCard(Person owner) {
        JobsActions.BoardPick pick = JobsActions.boardPick(currentGame, jobManager, owner,
                job -> ((Futtoboru) game).getSession().database().getProfessionById(job.getProfessionId()));
        if (pick == null) {
            return JobsActions.card(JobsActions.BOARD_CARD, JobsActions.BOARD_PRIMARY, JobsActions.BOARD_WHY,
                    LanguageModLoader.getValue("uxp27_jb_browse"), "tip_uxp27_jb_browse",
                    LanguageModLoader.getValue("uxp27_jb_why_none"), () -> {
                        if (menuManager != null) {
                            menuManager.openMenuEntry(GameScreenId.CLUB_BROWSER);
                        }
                    });
        }
        String post = RoleTitles.postName(currentGame, pick.club(), pick.profession());
        return JobsActions.card(JobsActions.BOARD_CARD, JobsActions.BOARD_PRIMARY, JobsActions.BOARD_WHY,
                LanguageModLoader.format("uxp27_jb_apply", pick.club().getName(), post), "tip_uxp27_jb_apply",
                LanguageModLoader.format(pick.stepUp() ? "uxp27_jb_why_step" : "uxp27_jb_why_fit",
                        pick.club().getName(), post),
                () -> apply(pick.job().getId(), pick.club(), pick.profession()));
    }

    /** the actor name of a national post's row and its why line (NAT-14b) */
    static final String NAME_NATIONAL = "national-post";
    static final String NAME_NATIONAL_WHY = "national-why";

    /**
     * NAT-14b (D88): the national sides whose post is open, above the clubs' adverts: the side, how it fell vacant,
     * the deadline, the why line when the Association wrote to him, and Apply or Accept.
     *
     * @return true when any was drawn
     */
    private boolean nationalPosts() {
        List<com.rndmodgames.futtoboru.engine.internationals.NationalOffers.Vacancy> open =
                com.rndmodgames.futtoboru.engine.internationals.NationalOffers.vacancies(currentGame);
        Person owner = currentGame.getOwner();
        if (open.isEmpty() || !com.rndmodgames.futtoboru.engine.internationals.NationalOffers.mayTake(currentGame)) {
            return false;
        }
        java.time.LocalDate today = currentGame.getGameDate().toLocalDate();
        jobsListTable.row();
        jobsListTable.add(Cards.heading(LanguageModLoader.getValue("jobs_national_heading"), "subheading"))
                .colspan(COLUMNS).left().padLeft(UiTheme.space("sm"));
        for (com.rndmodgames.futtoboru.engine.internationals.NationalOffers.Vacancy v : open) {
            String name = com.rndmodgames.futtoboru.engine.internationals.CallUps.countryName(v.country());
            VisLabel line = Cards.prose(LanguageModLoader.format("jobs_national_line", name,
                    LanguageModLoader.getValue(v.reasonKey()),
                    JobOfferScreenTable.date(v.deadline().atStartOfDay())), "text.primary");
            line.setName(NAME_NATIONAL);
            jobsListTable.row();
            jobsListTable.add(line).colspan(COLUMNS - 1).left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest())
                    .padLeft(UiTheme.space("sm"));
            if (v.invited()) {
                VisTextButton accept = new VisTextButton(LanguageModLoader.getValue("jobs_national_accept"));
                accept.setName("national-accept");
                final String country = v.country();
                accept.addListener(new ChangeListener() {
                    @Override
                    public void changed(ChangeEvent event, Actor actor) {
                        acceptNational(country, name);
                    }
                });
                jobsListTable.add(accept).width(UiTheme.size("col.number"));
            } else if (v.applied()) {
                jobsListTable.add(new WrapLabel(LanguageModLoader.getValue("jobs_status_pending")))
                        .width(UiTheme.size("col.number"));
            } else {
                VisTextButton apply = new VisTextButton(LanguageModLoader.getValue("jobs_apply"));
                apply.setName("national-apply");
                final String country = v.country();
                apply.addListener(new ChangeListener() {
                    @Override
                    public void changed(ChangeEvent event, Actor actor) {
                        com.rndmodgames.futtoboru.engine.internationals.NationalOffers.apply(currentGame, country,
                                currentGame.getGameDate().toLocalDate());
                        Gdx.app.postRunnable(JobBoardScreenTable.this::updateDynamicComponents);
                    }
                });
                jobsListTable.add(apply).width(UiTheme.size("col.number"));
            }
            String why = v.invited()
                    ? LanguageModLoader.format("jobs_national_invited",
                            com.rndmodgames.futtoboru.engine.internationals.NationalOffers.why(owner, v.country()),
                            LanguageModLoader.getValue(com.rndmodgames.futtoboru.engine.internationals.NationalOffers
                                    .mayHoldBoth(com.rndmodgames.futtoboru.engine.internationals.NationalOffers.loaded(),
                                            com.rndmodgames.futtoboru.engine.internationals.NationalOffers.loadedBodies(),
                                            v.country(), today) ? "jobs_national_keep_club" : "jobs_national_leave_club"))
                    : LanguageModLoader.getValue("jobs_national_weighed");
            VisLabel whyLabel = Cards.prose(why, "text.secondary");
            whyLabel.setName(NAME_NATIONAL_WHY);
            jobsListTable.row();
            jobsListTable.add(whyLabel).colspan(COLUMNS).left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest())
                    .padLeft(UiTheme.space("sm")).padBottom(UiTheme.space("xs"));
        }
        jobsListTable.row();
        jobsListTable.addSeparator().colspan(COLUMNS);
        return true;
    }

    private void acceptNational(String country, String name) {
        boolean taken = com.rndmodgames.futtoboru.engine.internationals.NationalOffers.accept(currentGame,
                com.rndmodgames.futtoboru.engine.internationals.NationalOffers.loaded(),
                com.rndmodgames.futtoboru.engine.internationals.NationalOffers.loadedBodies(), country,
                currentGame.getGameDate().toLocalDate(),
                ((Futtoboru) game).getGameEngine() != null ? ((Futtoboru) game).getGameEngine().getMessageManager()
                        : null);
        showMessage(LanguageModLoader.format("nat_post_letter_title", name), LanguageModLoader
                .format(taken ? "jobs_national_taken"
                        : com.rndmodgames.futtoboru.engine.internationals.NationalOffers.keptOffice(currentGame, country)
                                ? "jobs_national_office_kept" : "jobs_national_office_asked", name)); // ASM-11
        Gdx.app.postRunnable(this::updateDynamicComponents);
    }

    /**
     * MGR-08 (D73): under a top post's advert, the powers it holds in words ("Decides: the side, signings. Proposes:
     * staff.") and, when the player is two rungs short of it, why it is out of his reach.
     */
    private void powersRow(Club club, Profession profession, Person owner) {
        if (!RoleTitles.isTopPost(profession)) {
            return;
        }
        String text = PostAdvert.line(currentGame, club);
        String reach = PostAdvert.reachLine(currentGame, owner, club);
        if (reach != null) {
            text = text + " " + reach;
        }
        jobsListTable.row();
        VisLabel powers = Cards.prose(text, "text.secondary");
        powers.setName("job-powers");
        jobsListTable.add(powers).colspan(COLUMNS).left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest())
                .padLeft(UiTheme.space("sm")).padBottom(UiTheme.space("xs"));
        abroadRow(jobsListTable, currentGame, owner, club, COLUMNS);
    }

    /** the actor name of a post abroad's why line (advert and offer) */
    static final String NAME_ABROAD = "job-abroad";

    /**
     * MGR-11 (D73): under an advert or offer abroad, why: his name as the club hears it (words and stars), the months
     * he needs to settle for its language, or the era rule that closes the post to a foreign man. Nothing at home.
     */
    static void abroadRow(VisTable table, SaveGame game, Person owner, Club club, int colspan) {
        String text = com.rndmodgames.futtoboru.engine.career.AbroadMoves.line(game, owner, club);
        if (text == null) {
            return;
        }
        table.row();
        VisLabel abroad = Cards.prose(text, "text.secondary");
        abroad.setName(NAME_ABROAD);
        table.add(abroad).colspan(colspan).left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest())
                .padLeft(UiTheme.space("sm")).padBottom(UiTheme.space("xs"));
    }

    /** FIX-RED: a cell's text, cut with an ellipsis past its column (the eight columns fit 1280x720 at 1.0x) */
    private static VisLabel cut(String text) {
        VisLabel label = new WrapLabel(text);
        label.setEllipsis(true);
        return label;
    }

    /**
     * STARS-03 (D46): a club's standing by hearsay ({@link ClubHearsay}) as its word and stars, the figure only with
     * "Show figures", the sources on hover (also the club browser's column).
     */
    public static VisTable standing(SaveGame game, Club observer, Club club) {
        ClubHearsay.Facts facts = ClubHearsay.factsOf(game, observer, club);
        com.rndmodgames.futtoboru.engine.recruitment.Perception.Range r = ClubHearsay.of(game, observer, club); // D60 P6: stature behind it
        VisTable cell = PerceptionCard.verdict(LanguageModLoader.getValue(ClubHearsay.wordKey(r)),
                PerceptionStars.onScale(r, ClubHearsay.CUTS),
                r.seen() ? com.rndmodgames.localization.GameFormat.integer(Math.round(r.centre())) : null, false);
        return UiTooltips.tipText(cell, LanguageModLoader.format("club_standing_why",
                facts == null ? 0 : facts.contact()));
    }

    /** QOL-13: a salary in pence (the figure behind its wage word); 0 when unknown. */
    static long pence(BigDecimal salary) {
        return salary == null ? 0 : salary.movePointRight(2).setScale(0, java.math.RoundingMode.HALF_UP).longValue();
    }

    private void apply(Long jobId, Club club, Profession profession) {
        Person owner = currentGame.getOwner();
        JobOpening job = jobManager.getJobOpeningById(jobId);
        JobApplication result = owner != null && job != null ? jobManager.applyForJob(owner, job) : null;
        if (result != null) {
            showMessage(LanguageModLoader.getValue("jobs_application_submitted"),
                    LanguageModLoader.format("jobs_application_submitted_text", club.getName(),
                            RoleTitles.postName(currentGame, club, profession)));
        } else {
            showMessage(LanguageModLoader.getValue("jobs_application_failed"),
                    LanguageModLoader.getValue("jobs_application_failed_text"));
        }
        Gdx.app.postRunnable(this::updateDynamicComponents);
    }

    /** The state of an application as the player reads it (also used by My Applications and Club detail). */
    public static String statusName(ApplicationStatus status) {
        if (status == null) {
            return LanguageModLoader.getValue("unknown");
        }
        switch (status) {
        case PENDING:
            return LanguageModLoader.getValue("jobs_status_pending");
        case REJECTED:
            return LanguageModLoader.getValue("jobs_status_rejected");
        case OFFER_RECEIVED:
            return LanguageModLoader.getValue("jobs_status_offer_received");
        case ACCEPTED:
            return LanguageModLoader.getValue("jobs_status_accepted");
        case DECLINED:
            return LanguageModLoader.getValue("jobs_status_declined");
        case EXPIRED:
            return LanguageModLoader.getValue("jobs_status_expired");
        default:
            return LanguageModLoader.getValue("jobs_status_withdrawn");
        }
    }

    /**
     * Show a message dialog to the user
     */
    void showMessage(String title, String message) {
        Stage stage = this.getStage();
        if (stage != null) {
            UiDialogs.info(stage, title, message);
        }
    }
}
