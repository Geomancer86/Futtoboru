package com.rndmodgames.futtoboru.tables.jobs;

import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.ui.WrapLabel;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.kotcrab.vis.ui.widget.VisTextField;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.jobs.JobConstants;
import com.rndmodgames.futtoboru.data.jobs.JobOffer;
import com.rndmodgames.futtoboru.data.jobs.JobOpening;
import com.rndmodgames.futtoboru.data.jobs.OfferStatus;
import com.rndmodgames.futtoboru.engine.finances.Money;
import com.rndmodgames.futtoboru.engine.jobs.JobManager;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.club.Cards;
import com.rndmodgames.futtoboru.ui.UiDialogs;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * Negotiation Screen Table v1
 *
 * Allows players to negotiate job offer terms.
 *
 * <p>J-01: the salary field starts with pounds and pence (it showed the raw BigDecimal "12.495"), the input is read
 * as money ({@link NegotiationInput}) with a message under the fields when it is not, the club's answer is shown,
 * and the rounds left count down.
 *
 * @author Geomancer86
 */
public class NegotiationScreenTable extends VisTable {

    Game game;
    SaveGame currentGame;
    JobManager jobManager;
    MainMenuManager menuManager;
    JobOffer currentOffer;

    VisTextField salaryField;
    VisTextField contractLengthField;
    VisLabel problemLabel;

    public NegotiationScreenTable(Game parent) {
        super(true);

        setName(TABLE_NAME);
        this.game = parent;
        this.currentGame = ((Futtoboru)game).getSession().getGame();
        this.jobManager = ((Futtoboru)game).getJobManager();

        updateDynamicComponents();
    }

    public void setMenuManager(MainMenuManager menuManager) {
        this.menuManager = menuManager;
    }

    public void setCurrentOffer(JobOffer offer) {
        this.currentOffer = offer;
        updateDynamicComponents();
    }

    public void updateDynamicComponents() {
        this.clear();

        if (currentOffer == null) {
            this.top().left();
            this.add(new com.rndmodgames.futtoboru.ui.EmptyState(LanguageModLoader.getValue("jobs_no_offer_selected"),
                    LanguageModLoader.getValue("jobs_no_offer_selected_why"),
                    menuManager == null ? null : LanguageModLoader.getValue("jobs_offers"),
                    () -> menuManager.setActiveMainScreen(GameScreenId.JOB_OFFER))).top().left()
                    .pad(UiTheme.space("sm"));
            return;
        }
        LocalDateTime gameDate = currentGame != null ? currentGame.getGameDate() : null;
        if (currentOffer.getStatus() != OfferStatus.PENDING || currentOffer.isExpired(gameDate)) {
            // answered or lapsed since the screen was opened (a day passed)
            this.row();
            this.add(new WrapLabel(LanguageModLoader.getValue("jobs_offer_closed")));
            this.row();
            this.add(button("back", null, this::backToOffers));
            return;
        }

        JobOpening jobOpening = jobManager != null ? jobManager.getJobOpeningById(currentOffer.getJobOpeningId()) : null;
        Club club = jobOpening != null ? currentGame.getClubById(jobOpening.getClubId()) : null;
        Profession profession = jobOpening != null ? ((Futtoboru) game).getSession().database().getProfessionById(jobOpening.getProfessionId()) : null;

        // U-20 lane D: one card: the title, the offer's terms as aligned rows, the counter-offer fields aligned the same
        // way, the actions bottom-right (Submit the primary action)
        this.top().left();
        VisTable card = Cards.card();
        // QOL2-U6: the title is the breadcrumb's word; the club and the post are the line under it
        card.add(Cards.heading(LanguageModLoader.getValue("jobs_negotiate_offer"), "heading")).colspan(2).left().row();
        String post = club != null && profession != null ? club.getName() + " - "
                + com.rndmodgames.futtoboru.engine.club.RoleTitles.postName(currentGame, club, profession)
                : club != null ? club.getName() : profession != null ? profession.getName() : null;
        if (post != null) {
            card.add(Cards.tinted(post, "text.secondary")).colspan(2).left().padBottom(UiTheme.space("xs")).row();
        }

        if (club != null && menuManager != null) { // UXP-28: the other side of the table is a link
            Cards.fact(card, LanguageModLoader.getValue("uxp28_job_club"),
                    com.rndmodgames.futtoboru.tables.widgets.EntityLink.toClub(menuManager, club, club.getName()));
        }

        // Current offer
        Cards.section(card, LanguageModLoader.getValue("jobs_current_offer"), 2);
        Cards.fact(card, LanguageModLoader.getValue("jobs_salary"),
                LanguageModLoader.format("jobs_per_month", Money.format(currentOffer.getSalary())));
        Cards.fact(card, LanguageModLoader.getValue("jobs_contract"),
                LanguageModLoader.format("jobs_months", currentOffer.getContractLengthMonths()));
        card.add(Cards.tinted(LanguageModLoader.format("jobs_negotiation_round", currentOffer.getNegotiationRound(),
                JobConstants.MAX_NEGOTIATION_ROUNDS), "text.secondary")).colspan(2).left().row();

        VisTable buttonsTable = new VisTable(true);
        buttonsTable.add(button("cancel", null, this::backToOffers));
        if (currentOffer.canNegotiate(gameDate)) {
            // Counter-offer inputs
            Cards.section(card, LanguageModLoader.getValue("jobs_counter_offer"), 2);
            card.add(Cards.tinted(LanguageModLoader.format("jobs_new_salary_in", Money.SYMBOL), "text.secondary")).left()
                    .padRight(UiTheme.space("sm"));
            salaryField = new VisTextField(NegotiationInput.salaryText(currentOffer.getSalary()));
            salaryField.setName(SALARY_NAME);
            card.add(salaryField).left().width(UiTheme.size("col.wide"));
            card.row();
            card.add(Cards.tinted(LanguageModLoader.getValue("jobs_new_contract_length"), "text.secondary")).left()
                    .padRight(UiTheme.space("sm"));
            contractLengthField = new VisTextField(String.valueOf(currentOffer.getContractLengthMonths()));
            card.add(contractLengthField).left().width(UiTheme.size("col.wide"));
            card.row();
            problemLabel = new WrapLabel("", UiTheme.color("state.negative"));
            problemLabel.setWrap(true);
            card.add(problemLabel).colspan(2).left().growX();
            card.row();
            // UXP-28: the two views and the note under the primary, from the rule the button runs
            Cards.section(card, LanguageModLoader.getValue("uxp28_job_views"), 2);
            clubView = new WrapLabel("");
            clubView.setName(CLUB_VIEW_NAME);
            ownView = new WrapLabel("");
            ownView.setName(OWN_VIEW_NAME);
            Cards.fact(card, LanguageModLoader.getValue("uxp28_job_club_view"), clubView);
            Cards.fact(card, LanguageModLoader.getValue("uxp28_job_own_view"), ownView);
            noteLabel = Cards.prose("", "text.primary");
            noteLabel.setName(NOTE_NAME);
            card.add(noteLabel).colspan(2).left().width(UiTheme.size("text.wrap.narrow")).minWidth(WrapLabel.narrowest())
                    .padTop(UiTheme.space("xs")).row();
            this.opening = jobOpening;
            salaryField.setTextFieldListener((f, c) -> refreshViews());
            contractLengthField.setTextFieldListener((f, c) -> refreshViews());
            refreshViews();
            VisTextButton walk = button("uxp28_job_walk", null, this::walkAway);
            walk.setName(WALK_NAME);
            buttonsTable.add(walk);
            VisTextButton primary = button("uxp28_job_offer", UiTheme.style("button.primary"), this::submit);
            primary.setName(PRIMARY_NAME);
            buttonsTable.add(primary);
        } else {
            card.add(Cards.prose(LanguageModLoader.getValue("jobs_no_more_rounds"), "text.secondary")).colspan(2).left()
                    .width(UiTheme.size("text.wrap.narrow")).minWidth(WrapLabel.narrowest()).padTop(UiTheme.space("xs")).row();
        }
        card.add(buttonsTable).colspan(2).right().padTop(UiTheme.space("sm"));

        this.add(card).top().left().width(UiTheme.size("panel.list")).pad(UiTheme.space("sm"));
    }
    /** UXP-28: actor names (tests) */
    public static final String PRIMARY_NAME = "negotiation-primary";
    public static final String NOTE_NAME = "negotiation-note";
    public static final String CLUB_VIEW_NAME = "negotiation-club-view";
    public static final String OWN_VIEW_NAME = "negotiation-own-view";
    public static final String SALARY_NAME = "negotiation-salary";
    public static final String TABLE_NAME = "negotiation-table";
    public static final String WALK_NAME = "negotiation-walk";

    private VisLabel clubView;
    private VisLabel ownView;
    private VisLabel noteLabel;
    private JobOpening opening;

    /** UXP-28: redraws the views and the note from the fields (an unreadable field says so in the note). */
    public void refreshViews() {
        BigDecimal salary = NegotiationInput.parseSalary(salaryField.getText());
        Integer months = NegotiationInput.parseContractMonths(contractLengthField.getText());
        if (salary == null || months == null) {
            clubView.setText("");
            ownView.setText("");
            noteLabel.setText(LanguageModLoader.getValue("uxp28_job_note_unreadable"));
            return;
        }
        BigDecimal advertised = JobManager.advertisedSalary(opening, currentOffer);
        clubView.setText(NegotiationNote.clubView(advertised, salary));
        ownView.setText(NegotiationNote.ownView(advertised, salary));
        noteLabel.setText(NegotiationNote.note(opening, currentOffer, salary, months));
    }

    /** UXP-28: walks away from the post: the offer is declined, as on the offers page. */
    private void walkAway() {
        if (jobManager != null && currentOffer != null) {
            jobManager.rejectOffer(currentOffer);
        }
        backToOffers();
    }

    /** Reads the fields; a counter-offer goes to the club, whose answer is shown on the offers screen. */
    private void submit() {
        if (jobManager == null || currentOffer == null) {
            return;
        }
        BigDecimal salary = NegotiationInput.parseSalary(salaryField.getText());
        Integer months = NegotiationInput.parseContractMonths(contractLengthField.getText());
        if (salary == null) {
            problemLabel.setText(LanguageModLoader.format("jobs_invalid_salary", Money.format(NegotiationInput.MAX_SALARY)));
            return;
        }
        if (months == null) {
            problemLabel.setText(LanguageModLoader.format("jobs_invalid_contract_length",
                    NegotiationInput.MIN_CONTRACT_MONTHS, NegotiationInput.MAX_CONTRACT_MONTHS));
            return;
        }
        Stage stage = getStage();
        JobOffer counter = jobManager.submitCounterOffer(currentOffer, salary, months);
        String terms = LanguageModLoader.format("jobs_terms", Money.format(currentOffer.getSalary()),
                currentOffer.getContractLengthMonths());
        if (counter != null && counter.getStatus() == OfferStatus.ACCEPTED) {
            info(stage, LanguageModLoader.getValue("jobs_counter_accepted_title"),
                    LanguageModLoader.format("jobs_counter_accepted_text", terms));
        } else if (counter != null) {
            info(stage, LanguageModLoader.getValue("jobs_counter_rejected_title"),
                    LanguageModLoader.format("jobs_counter_rejected_text", terms,
                            LanguageModLoader.getValue(jobManager.lastCounterWhy())));
        }
        backToOffers();
    }

    private void backToOffers() {
        if (menuManager != null) {
            menuManager.setActiveMainScreen(GameScreenId.JOB_OFFER);
        }
    }

    private static void info(Stage stage, String title, String text) {
        if (stage != null) {
            UiDialogs.info(stage, title, text);
        }
    }

    /** a button; {@code style} "blue" for the primary action (the walker gives it the theme's primary face) */
    private VisTextButton button(String labelKey, String style, Runnable action) {
        VisTextButton button = style == null ? new VisTextButton(LanguageModLoader.getValue(labelKey))
                : new VisTextButton(LanguageModLoader.getValue(labelKey), style);
        button.addCaptureListener(new InputListener() {
            @Override
            public boolean touchDown(InputEvent event, float x, float y, int pointer, int b) {
                return true;
            }

            @Override
            public void touchUp(InputEvent event, float x, float y, int pointer, int b) {
                if (button.isPressed()) {
                    action.run();
                }
            }
        });
        return button;
    }
}
