package com.rndmodgames.futtoboru.tables.jobs;

import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.futtoboru.ui.UiScroll;
import com.rndmodgames.futtoboru.menu.GameScreenId;

import java.time.LocalDateTime;
import java.util.List;

import com.badlogic.gdx.Game;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisScrollPane;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.jobs.JobOffer;
import com.rndmodgames.futtoboru.data.jobs.JobOpening;
import com.rndmodgames.futtoboru.engine.finances.Money;
import com.rndmodgames.futtoboru.engine.jobs.CommitteeReaction;
import com.rndmodgames.futtoboru.engine.jobs.JobManager;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.club.Cards;
import com.rndmodgames.futtoboru.ui.UiDialogs;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * Job Offer Screen Table v1
 *
 * Displays job offers with accept/reject/negotiate options.
 *
 * <p>J-01: one row per offer the player can still answer (with its post and the day it lapses), money through
 * {@link Money#format}; accepting switches to the club menu and opens Home.
 *
 * @author Geomancer86
 */
public class JobOfferScreenTable extends VisTable {

    private static final int COLUMNS = 6;
    /** CAREER-03: widget names (headless tests find the answers by them) */
    public static final String NAME_ACCEPT = "offer.accept";
    public static final String NAME_DECLINE = "offer.decline";
    public static final String NAME_TIME = "offer.askTime";
    public static final String NAME_WHY = "offer.why";
    /** CAREER-06: the committee's reaction line, and the button that shows it the letter */
    public static final String NAME_REACTION = "offer.reaction";
    public static final String NAME_SHOW = "offer.showCommittee";
    /** UXP-29: the consequence line under the answers, the board's expectation in words, the flow of cards */
    public static final String NAME_NOTE = "offer.note";
    public static final String NAME_EXPECT = "offer.expect";
    public static final String NAME_FLOW = "offer.flow";
    private static final String[] EXPECT_KEYS = { "uxp29_offer_expect_0", "uxp29_offer_expect_1", "uxp29_offer_expect_2",
            "uxp29_offer_expect_3", "uxp29_offer_expect_4", "uxp29_offer_expect_5" };
    /** ENGREV-18: a day as the game language writes it (day, month, year in en_uk), through the locale formatter */
    static String date(java.time.temporal.TemporalAccessor day) {
        return com.rndmodgames.localization.GameFormat.mediumDate(day);
    }

    Game game;
    SaveGame currentGame;
    JobManager jobManager;
    MainMenuManager menuManager;

    VisTable offersListTable;
    VisScrollPane offersScrollPane;

    public JobOfferScreenTable(Game parent) {
        super(true);

        this.game = parent;
        this.currentGame = ((Futtoboru)game).getSession().getGame();
        this.jobManager = ((Futtoboru)game).getJobManager();

        // Title
        this.row();
        this.add(Cards.heading(LanguageModLoader.getValue("jobs_offers"), "heading")).colspan(COLUMNS).left()
                .padLeft(UiTheme.space("sm"));
        this.row();
        this.addSeparator();

        // Offers list
        offersListTable = new VisTable(true);
        offersListTable.top().left(); // V-01: rows start under the title, not mid-screen

        offersScrollPane = UiScroll.vertical(offersListTable);
        offersScrollPane.setFadeScrollBars(false);

        this.row();
        this.add(offersScrollPane).grow().colspan(COLUMNS);

        updateDynamicComponents();
    }

    public void setMenuManager(MainMenuManager menuManager) {
        this.menuManager = menuManager;
    }

    public void updateDynamicComponents() {
        if (jobManager == null || currentGame == null) {
            return;
        }

        offersListTable.clear();

        List<JobOffer> offers = jobManager.getPlayerOffers(currentGame.getOwner());
        if (offers.isEmpty()) {
            com.rndmodgames.futtoboru.ui.EmptyState.into(offersListTable, new com.rndmodgames.futtoboru.ui.EmptyState(
                    LanguageModLoader.getValue("jobs_no_offers"), LanguageModLoader.getValue("jobs_no_offers_why"),
                    menuManager == null ? null : LanguageModLoader.getValue("job_board"),
                    () -> menuManager.openMenuEntry(GameScreenId.JOB_BOARD)));
            return;
        }

        com.rndmodgames.futtoboru.ui.CardFlow flow = new com.rndmodgames.futtoboru.ui.CardFlow(UiTheme.space("md"));
        flow.setName(NAME_FLOW);
        Club observer = currentGame.getCurrentClub();
        // U-20 lane D: one card per offer: the club and the post, the terms as aligned rows, the answers bottom-right
        // (Accept the primary action)
        LocalDateTime gameDate = currentGame.getGameDate();
        for (JobOffer offer : offers) {
            JobOpening jobOpening = jobManager.getJobOpeningById(offer.getJobOpeningId());
            Club club = jobOpening != null ? currentGame.getClubById(jobOpening.getClubId()) : null;
            Profession profession = jobOpening != null ? ((Futtoboru) game).getSession().database().getProfessionById(jobOpening.getProfessionId()) : null;
            if (club == null || profession == null) {
                continue;
            }

            VisTable card = Cards.card();
            // UXP-29: the club is a link
            card.add(com.rndmodgames.futtoboru.tables.widgets.EntityLink.toClub(menuManager, club, club.getName()))
                    .colspan(2).left().row();
            card.add(Cards.tinted(com.rndmodgames.futtoboru.engine.club.RoleTitles.postName(currentGame, club,
                    profession), "text.secondary")).colspan(2).left()
                    .padBottom(UiTheme.space("xs")).row();
            Cards.fact(card, LanguageModLoader.getValue("jobs_salary"),
                    LanguageModLoader.format("jobs_per_month", Money.format(offer.getSalary())));
            Cards.fact(card, LanguageModLoader.getValue("jobs_contract"),
                    LanguageModLoader.format("jobs_months", offer.getContractLengthMonths()));
            Cards.fact(card, LanguageModLoader.getValue("jobs_offer_answer_by"),
                    offer.getExpirationDate() != null ? date(offer.getExpirationDate())
                            : LanguageModLoader.getValue("not_available"));

            // UXP-29: the club's side in its own card (standing, expectation, why it wrote), beside the terms
            VisTable about = Cards.card();
            about.add(Cards.heading(LanguageModLoader.getValue("uxp29_offer_about"), "heading")).colspan(2).left().row();
            Cards.fact(about, LanguageModLoader.getValue("uxp29_offer_standing"),
                    JobBoardScreenTable.standing(currentGame, observer, club));
            int stars = boardStars(observer, club);
            VisLabel expect = Cards.prose(LanguageModLoader.getValue(EXPECT_KEYS[stars]), "text.primary");
            expect.setName(NAME_EXPECT);
            Cards.fact(about, LanguageModLoader.getValue("uxp29_offer_expects"), expect);
            about.getCells().peek().growX().fill(); // UXP-29b: the sentence wraps at the card's width

            // MGR-11 (D73): a post abroad says why it weighs differently (name by distance, months to settle)
            JobBoardScreenTable.abroadRow(about, currentGame, currentGame.getOwner(), club, 2);
            if (offer.isApproach()) {
                // CAREER-03: the club wrote to him; they say why
                about.add(Cards.prose(LanguageModLoader.getValue("approach_card_note"), "text.secondary")).colspan(2)
                        .left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).padTop(UiTheme.space("xs")).row();
                VisLabel why = Cards.prose(JobManager.approachWhy(offer), "text.primary");
                why.setName(NAME_WHY);
                about.add(why).colspan(2).left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).row();
                // CAREER-06: how his own committee took it, and why (words and stars)
                String reaction = CommitteeReaction.reactionWhy(currentGame, offer);
                if (!reaction.isEmpty()) {
                    VisLabel line = Cards.prose(CommitteeReaction.reactionHeadline(offer)
                            + " " + reaction, "text.primary");
                    line.setName(NAME_REACTION);
                    about.add(line).colspan(2).left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).padTop(UiTheme.space("xs")).row();
                }
            }
            VisTable buttonsTable = new VisTable(true);
            buttonsTable.add(button(offer.isApproach() ? "approach_decline" : "jobs_reject", null, () -> {
                jobManager.rejectOffer(offer);
                updateDynamicComponents();
            }, NAME_DECLINE));
            if (offer.isApproach() && !offer.isTimeAsked()) {
                buttonsTable.add(button("approach_ask_time", null, () -> {
                    jobManager.askForTime(offer);
                    updateDynamicComponents();
                }, NAME_TIME));
            }
            if (offer.isApproach() && !offer.isShown() && currentGame.getCurrentClub() != null) {
                buttonsTable.add(button("career06_show", null, () -> {
                    jobManager.showToCommittee(offer);
                    updateDynamicComponents();
                }, NAME_SHOW));
            }
            if (offer.canNegotiate(gameDate)) {
                buttonsTable.add(button("jobs_negotiate", null, () -> {
                    if (menuManager != null) {
                        menuManager.setCurrentNegotiationOffer(offer);
                        menuManager.setActiveMainScreen(GameScreenId.NEGOTIATION);
                    }
                }));
            }
            buttonsTable.add(button("uxp29_offer_accept", UiTheme.style("button.primary"),
                    () -> accept(offer, club, profession), NAME_ACCEPT));
            // UXP-29b: the answers are a card of their own (the page runs three cards across at 1080p)
            VisTable answer = Cards.card();
            answer.add(Cards.heading(LanguageModLoader.getValue("uxp29b_offer_answer"), "heading")).left().row();
            answer.add(buttonsTable).left().padTop(UiTheme.space("xs")).row();
            // UXP-29: what each answer does
            VisLabel note = Cards.prose(consequence(offer, club, profession, observer), "text.secondary");
            note.setName(NAME_NOTE);
            answer.add(note).left().prefWidth(UiTheme.size("text.wrap.narrow")).minWidth(WrapLabel.narrowest()).growX()
                    .padTop(UiTheme.space("xs")).row();

            flow.with(card);
            flow.with(about);
            flow.with(answer);
        }
        offersListTable.row();
        offersListTable.add(flow).growX().pad(UiTheme.space("sm"));
    }

    /** UXP-29: 1..5 from the club's standing as he hears it (0 when nobody has seen it); placeholder bands (D30) */
    private int boardStars(Club observer, Club club) {
        com.rndmodgames.futtoboru.engine.recruitment.Perception.Range r =
                com.rndmodgames.futtoboru.engine.jobs.ClubHearsay.of(currentGame, observer, club);
        com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars.Rating rating =
                com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars.onScale(r,
                        com.rndmodgames.futtoboru.engine.jobs.ClubHearsay.CUTS);
        return rating.seen() ? Math.max(1, Math.min(5, (rating.lo() + 1) / 2)) : 0;
    }

    /** UXP-29: what accepting does (the post, the terms, the post he leaves) and what negotiating does */
    private String consequence(JobOffer offer, Club club, Profession profession, Club current) {
        String post = com.rndmodgames.futtoboru.engine.club.RoleTitles.postName(currentGame, club, profession);
        String take = current != null && !current.equals(club)
                ? LanguageModLoader.format("uxp29_offer_note_leave", post, club.getName(),
                        Money.format(offer.getSalary()), offer.getContractLengthMonths(), current.getName())
                : LanguageModLoader.format("uxp29_offer_note_take", post, club.getName(),
                        Money.format(offer.getSalary()), offer.getContractLengthMonths());
        return offer.canNegotiate(currentGame.getGameDate())
                ? take + " " + LanguageModLoader.format("uxp29_offer_note_negotiate",
                        com.rndmodgames.futtoboru.data.jobs.JobConstants.MAX_NEGOTIATION_ROUNDS - offer.getNegotiationRound())
                : take;
    }
    /** Takes the post: the club menu replaces the job-seeker menu and Home opens (J-01). */
    private void accept(JobOffer offer, Club club, Profession profession) {
        if (jobManager.acceptOffer(offer)) {
            // the message first: this table leaves the stage when Home opens
            showMessage(LanguageModLoader.getValue("jobs_accepted_title"),
                    LanguageModLoader.format("jobs_accepted_text",
                            com.rndmodgames.futtoboru.engine.club.RoleTitles.postName(currentGame, club, profession),
                            club.getName()));
            if (menuManager != null) {
                menuManager.setDynamicButtonsMenu();
                menuManager.openMenuEntry(GameScreenId.HOME);
            }
        } else {
            showMessage(LanguageModLoader.getValue("jobs_accept_failed_title"),
                    LanguageModLoader.getValue("jobs_accept_failed_text"));
            updateDynamicComponents();
        }
    }

    /** a button; {@code style} "blue" for the primary action (the walker gives it the theme's primary face) */
    private VisTextButton button(String labelKey, String style, Runnable action) {
        return button(labelKey, style, action, null);
    }

    private VisTextButton button(String labelKey, String style, Runnable action, String name) {
        VisTextButton button = style == null ? new VisTextButton(LanguageModLoader.getValue(labelKey))
                : new VisTextButton(LanguageModLoader.getValue(labelKey), style);
        if (name != null) {
            button.setName(name);
        }
        // one answer per click (D46: the change event is what keyboard and headless tests fire)
        button.addListener(new com.badlogic.gdx.scenes.scene2d.utils.ChangeListener() {
            @Override
            public void changed(ChangeEvent event, com.badlogic.gdx.scenes.scene2d.Actor actor) {
                if (jobManager != null) {
                    action.run();
                }
            }
        });
        return button;
    }

    private void showMessage(String title, String text) {
        if (getStage() != null) {
            UiDialogs.info(getStage(), title, text);
        }
    }
}
