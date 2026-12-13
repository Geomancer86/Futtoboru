package com.rndmodgames.futtoboru.tables.person;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.jobs.JobOffer;
import com.rndmodgames.futtoboru.data.jobs.JobOpening;
import com.rndmodgames.futtoboru.engine.committee.Committee;
import com.rndmodgames.futtoboru.engine.jobs.JobManager;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.player.Cards;
import com.rndmodgames.futtoboru.tables.widgets.EntityLink;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.UiTooltips;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * UXP-16: the action card at the top of Personal details: one obvious primary button with a line on why, and a quiet
 * one beside it. Own page: answer an offer, apply for a post that suits his standing, or read the committee's view of
 * him; another man's page: look at his club, open the staff page, or look for him among the candidates.
 */
public final class PersonActions {

    /** the actor name of the primary button (tests find it by name) */
    public static final String PRIMARY = "pd-primary";
    /** the actor name of a quiet button beside it */
    public static final String SECONDARY = "pd-secondary";
    /** the actor name of the line that says why the primary is the one */
    public static final String WHY = "pd-primary-why";
    /** the actor name of the card */
    public static final String CARD = "pd-actions";

    /** below this confidence the committee's view is the thing to read first (placeholder, D30) */
    static final int WORRIED = 50;

    private PersonActions() {
    }

    private static String t(String key) {
        return LanguageModLoader.getValue(key);
    }

    private static VisTextButton button(String text, String name, boolean primary, String tip, Runnable go) {
        VisTextButton b = primary ? new VisTextButton(text, UiTheme.style("button.primary")) : new VisTextButton(text);
        b.setName(name);
        UiTooltips.tip(b, tip);
        b.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                go.run();
            }
        });
        return b;
    }

    private static VisTable card(VisTable buttons, String why) {
        VisTable card = Cards.card();
        card.setName(CARD);
        card.add(buttons).left().row();
        WrapLabel line = new WrapLabel(why);
        line.setName(WHY);
        line.setColor(UiTheme.color("text.secondary"));
        card.add(line).left().growX().row();
        return card;
    }

    /** the first open post the player's standing reaches, or null */
    static JobOpening suitable(SaveGame save, JobManager jobs) {
        Person me = save.getOwner();
        for (JobOpening o : jobs.getAvailableJobs()) {
            Club club = save.getClubById(o.getClubId());
            if (club != null && !JobManager.lacksStanding(me,
                    JobManager.minStandingFor(save, me, JobManager.minStanding(save, club)))) {
                return o;
            }
        }
        return null;
    }

    /** the card of the player's own page; {@code jobs} null (a bare test world) gives the job board entry */
    public static VisTable own(SaveGame save, Person me, Club club, JobManager jobs, MainMenuManager menu) {
        VisTable buttons = new VisTable(true);
        String why;
        if (club != null) {
            int confidence = club.getCommittee() == null ? -1 : club.getCommittee().getConfidence();
            String body = com.rndmodgames.futtoboru.tables.club.ClubActions.bodyWord(save, club);
            buttons.add(button(LanguageModLoader.format("uxp16_committee", body), PRIMARY, true, "tip_uxp16_committee",
                    () -> menu.setActiveMainScreen(GameScreenId.COMMITTEE)));
            buttons.add(button(t("uxp16_my_club"), SECONDARY, false, "tip_uxp16_my_club",
                    () -> EntityLink.openClub(menu, club)));
            why = confidence >= 0 && confidence < WORRIED
                    ? LanguageModLoader.format("uxp16_why_worried", body, t(Committee.confidenceKey(confidence)))
                    : LanguageModLoader.format("uxp16_why_committee", body);
        } else if (com.rndmodgames.futtoboru.engine.internationals.NationalJob.holds(save)) {
            // NATREV-10: a national manager is in post: his page offers his desk, never a club's job board
            buttons.add(button(t("natrev_desk"), PRIMARY, true, "tip_natrev_desk",
                    () -> menu.setActiveMainScreen(GameScreenId.NATIONAL_DESK)));
            why = t("natrev_why_desk");
        } else {
            JobOffer offer = jobs == null ? null : jobs.getPlayerOffers(me).stream().findFirst().orElse(null);
            JobOpening open = jobs == null || offer != null ? null : suitable(save, jobs);
            Club at = open == null ? null : save.getClubById(open.getClubId());
            JobOpening offerOpening = offer == null || jobs == null ? null : jobs.getJobOpeningById(offer.getJobOpeningId());
            Club offered = offerOpening == null ? null : save.getClubById(offerOpening.getClubId());
            if (offered != null) {
                buttons.add(button(LanguageModLoader.format("uxp16_answer_offer", offered.getName()), PRIMARY, true,
                        "tip_uxp16_answer_offer", () -> menu.setActiveMainScreen(GameScreenId.JOB_OFFER)));
                why = LanguageModLoader.format("uxp16_why_offer", offered.getName());
            } else if (at != null) {
                buttons.add(button(LanguageModLoader.format("uxp16_apply", at.getName()), PRIMARY, true,
                        "tip_uxp16_apply", () -> menu.setActiveMainScreen(GameScreenId.JOB_BOARD)));
                why = LanguageModLoader.format("uxp16_why_apply", at.getName());
            } else {
                buttons.add(button(t("uxp16_board"), PRIMARY, true, "tip_uxp16_board",
                        () -> menu.setActiveMainScreen(GameScreenId.JOB_BOARD)));
                why = t("uxp16_why_board");
            }
            buttons.add(button(t("uxp16_applications"), SECONDARY, false, "tip_uxp16_applications",
                    () -> menu.setActiveMainScreen(GameScreenId.MY_APPLICATIONS)));
        }
        return card(buttons, why);
    }

    /** the card of another man's page: his club if he has one (yours: the staff page), else the candidates */
    public static VisTable other(SaveGame save, Person him, Club his, MainMenuManager menu) {
        VisTable buttons = new VisTable(true);
        String why;
        Club mine = save.getCurrentClub();
        if (his != null && mine != null && his == mine) {
            buttons.add(button(t("uxp16_staff"), PRIMARY, true, "tip_uxp16_staff",
                    () -> menu.setActiveMainScreen(GameScreenId.STAFF)));
            why = t("uxp16_why_staff");
        } else if (his != null) {
            buttons.add(button(LanguageModLoader.format("uxp16_his_club", his.getName()), PRIMARY, true,
                    "tip_uxp16_his_club", () -> EntityLink.openClub(menu, his)));
            why = LanguageModLoader.format("uxp16_why_his_club", his.getName());
        } else {
            buttons.add(button(t("uxp16_candidates"), PRIMARY, true, "tip_uxp16_candidates",
                    () -> menu.setActiveMainScreen(GameScreenId.CANDIDATES)));
            why = t("uxp16_why_candidates");
        }
        return card(buttons, why);
    }
}
