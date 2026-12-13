package com.rndmodgames.futtoboru.tables.jobs;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.jobs.ApplicationStatus;
import com.rndmodgames.futtoboru.data.jobs.JobApplication;
import com.rndmodgames.futtoboru.data.jobs.JobOffer;
import com.rndmodgames.futtoboru.data.jobs.JobOpening;
import com.rndmodgames.futtoboru.engine.club.PostAdvert;
import com.rndmodgames.futtoboru.engine.club.RoleTitles;
import com.rndmodgames.futtoboru.engine.club.StartClubWords;
import com.rndmodgames.futtoboru.engine.club.TopPost;
import com.rndmodgames.futtoboru.engine.jobs.ClubHearsay;
import com.rndmodgames.futtoboru.engine.jobs.JobManager;
import com.rndmodgames.futtoboru.engine.recruitment.Perception;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.player.Cards;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.UiTooltips;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * UXP-27: the action card at the top of the Job board, My applications and the Club browser: one primary button with a
 * line on why it is the one. The job board's pick is the post that best suits his standing (the same rung check the
 * board applies: {@link PostAdvert#mayApply}); My applications points at the offer waiting for an answer, else the
 * board; the browser at the club with open posts nearest his standing when he has no club, else the next opponent.
 * The data here is pure reading (no draw, no change); the tables draw it.
 */
public final class JobsActions {

    public static final String BOARD_CARD = "jb-actions";
    public static final String BOARD_PRIMARY = "jb-primary";
    public static final String BOARD_WHY = "jb-primary-why";
    public static final String APPS_CARD = "app-actions";
    public static final String APPS_PRIMARY = "app-primary";
    public static final String APPS_WHY = "app-primary-why";
    public static final String BROWSER_CARD = "cb-actions";
    public static final String BROWSER_PRIMARY = "cb-primary";
    public static final String BROWSER_WHY = "cb-primary-why";

    private JobsActions() {
    }

    /** the card: a primary button and its why line */
    public static VisTable card(String cardName, String primaryName, String whyName, String label, String tipKey,
            String why, Runnable go) {
        VisTextButton primary = new VisTextButton(label, UiTheme.style("button.primary"));
        primary.setName(primaryName);
        UiTooltips.tip(primary, tipKey);
        primary.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                go.run();
            }
        });
        VisTable card = Cards.card();
        card.setName(cardName);
        card.add(primary).left().row();
        WrapLabel line = new WrapLabel(why);
        line.setName(whyName);
        line.setColor(UiTheme.color("text.secondary"));
        line.setWrap(true);
        card.add(line).left().growX().minWidth(WrapLabel.narrowest()).row();
        return card;
    }

    // ---------------------------------------------------------------- job board

    /** the best-suited open post: the job, its club and post, and whether it is a step above his last rung */
    public record BoardPick(JobOpening job, Club club, Profession profession, boolean stepUp) {
    }

    /**
     * The open post that best suits his standing: only posts he has not applied for and whose rung the board lets him
     * take; those at or below his last rung before a step up; then the club whose standing (as he hears it) is nearest
     * his own; the lowest id breaks a tie. Null when no post is open to him.
     */
    public static BoardPick boardPick(SaveGame game, JobManager jobs, Person owner,
            Function<JobOpening, Profession> professionOf) {
        if (game == null || jobs == null || owner == null) {
            return null;
        }
        Club observer = game.getCurrentClub();
        BoardPick best = null;
        double bestGap = 0;
        for (JobOpening job : jobs.getAvailableJobs()) {
            Club club = game.getClubById(job.getClubId());
            Profession profession = professionOf.apply(job);
            if (club == null || profession == null || jobs.getApplicationFor(owner, job) != null) {
                continue;
            }
            String rung = RoleTitles.isTopPost(profession) ? TopPost.rungToday(game, club) : null;
            if (!PostAdvert.mayApply(owner, rung)) {
                continue;
            }
            boolean up = PostAdvert.stepUp(owner, rung) > 0;
            Perception.Range heard = ClubHearsay.of(game, observer, club);
            double gap = (up ? 1000 : 0) + (heard != null && heard.seen() ? Math.abs(heard.centre() - owner.getReputation()) : 50);
            if (best == null || gap < bestGap || (gap == bestGap && job.getId() != null && best.job().getId() != null
                    && job.getId() < best.job().getId())) {
                best = new BoardPick(job, club, profession, up);
                bestGap = gap;
            }
        }
        return best;
    }

    private static final String[] MONEY_KEYS = { "uxp21_money_1", "uxp21_money_2", "uxp21_money_3", "uxp21_money_4",
            "uxp21_money_5" };

    /** "Money: Comfortable (4 stars). The board expects: a place in the top half." (the club among its country's) */
    public static String facts(Club club, List<Club> peers) {
        StartClubWords.Card c = StartClubWords.of(club, peers);
        return LanguageModLoader.format("uxp27_club_facts",
                PerceptionStars.withText(LanguageModLoader.getValue(MONEY_KEYS[c.money() - 1]),
                        PerceptionStars.whole(c.money())),
                c.expectsWord());
    }

    // ------------------------------------------------------------- applications

    /** which thing My applications points at */
    public enum AppKind {
        OFFER, WAITING, CLOSED
    }

    /** the pick: the kind, the application it is about (null when closed) and its club's name */
    public record AppsPick(AppKind kind, JobApplication application, JobOffer offer, Club club, int waiting) {
    }

    /** an offer waiting first, else the board (with the count of applications still unanswered) */
    public static AppsPick appsPick(SaveGame game, JobManager jobs, Person owner) {
        List<JobApplication> apps = jobs.getPlayerApplications(owner);
        int waiting = 0;
        for (JobApplication a : apps) {
            JobOffer offer = a.getStatus() == ApplicationStatus.OFFER_RECEIVED ? offerOf(jobs, owner, a) : null;
            if (offer != null) {
                JobOpening opening = jobs.getJobOpeningById(a.getJobOpeningId());
                Club club = opening == null ? null : game.getClubById(opening.getClubId());
                return new AppsPick(AppKind.OFFER, a, offer, club, 0);
            }
            if (a.getStatus() == ApplicationStatus.PENDING) {
                waiting++;
            }
        }
        return new AppsPick(waiting > 0 ? AppKind.WAITING : AppKind.CLOSED, null, null, null, waiting);
    }

    /** the live offer behind an application, or null */
    public static JobOffer offerOf(JobManager jobs, Person owner, JobApplication application) {
        for (JobOffer o : jobs.getPlayerOffers(owner)) {
            if (o.getJobOpeningId() != null && o.getJobOpeningId().equals(application.getJobOpeningId())) {
                return o;
            }
        }
        return null;
    }

    /** what happens next to one application, with its dates */
    public static String nextStep(JobManager jobs, Person owner, JobApplication a) {
        String sent = a.getApplicationDate() == null ? "-" : GameFormat.mediumDate(a.getApplicationDate().toLocalDate());
        ApplicationStatus s = a.getStatus();
        if (s == null) {
            return sent;
        }
        switch (s) {
        case PENDING:
            return LanguageModLoader.format("uxp27_app_next_pending", sent);
        case OFFER_RECEIVED: {
            JobOffer o = offerOf(jobs, owner, a);
            LocalDateTime until = o == null ? null : o.getExpirationDate();
            return until == null ? LanguageModLoader.format("uxp27_app_next_offer_open", sent)
                    : LanguageModLoader.format("uxp27_app_next_offer", sent, GameFormat.mediumDate(until.toLocalDate()));
        }
        case REJECTED:
            return LanguageModLoader.format("uxp27_app_next_rejected", sent);
        case ACCEPTED:
            return LanguageModLoader.format("uxp27_app_next_accepted", sent);
        case DECLINED:
            return LanguageModLoader.format("uxp27_app_next_declined", sent);
        case EXPIRED:
            return LanguageModLoader.format("uxp27_app_next_expired", sent);
        default:
            return LanguageModLoader.format("uxp27_app_next_withdrawn", sent);
        }
    }

    // ------------------------------------------------------------ club browser

    /** which thing the browser points at */
    public enum BrowserKind {
        OPEN_POST, OPPONENT, BOARD
    }

    public record BrowserPick(BrowserKind kind, Club club, int open, Match match) {
    }

    /**
     * No club: the club with open posts whose standing is nearest his own. With a club: the opponent of its next match;
     * with none fixed, the job board.
     *
     * @param clubs   the clubs the browser lists
     * @param openOf  the open posts of a club
     */
    public static BrowserPick browserPick(SaveGame game, Person owner, List<Club> clubs,
            Function<Club, Integer> openOf) {
        Club mine = game == null ? null : game.getCurrentClub();
        if (mine == null) {
            Club best = null;
            double bestGap = 0;
            int bestOpen = 0;
            for (Club club : clubs) {
                int open = openOf.apply(club);
                if (open <= 0) {
                    continue;
                }
                Perception.Range heard = ClubHearsay.of(game, null, club);
                double gap = heard != null && heard.seen() && owner != null ? Math.abs(heard.centre() - owner.getReputation()) : 50;
                if (best == null || gap < bestGap) {
                    best = club;
                    bestGap = gap;
                    bestOpen = open;
                }
            }
            return best == null ? new BrowserPick(BrowserKind.BOARD, null, 0, null)
                    : new BrowserPick(BrowserKind.OPEN_POST, best, bestOpen, null);
        }
        Match next = nextMatch(game, mine);
        if (next != null) {
            Long other = mine.getId() != null && mine.getId().equals(next.getHomeClubId()) ? next.getAwayClubId()
                    : next.getHomeClubId();
            Club opponent = other == null ? null : game.getClubById(other);
            if (opponent != null) {
                return new BrowserPick(BrowserKind.OPPONENT, opponent, 0, next);
            }
        }
        return new BrowserPick(BrowserKind.BOARD, null, 0, null);
    }

    /** the club's next match from today, or null */
    public static Match nextMatch(SaveGame game, Club club) {
        if (game == null || club == null || club.getScheduledMatches() == null || game.getGameDate() == null) {
            return null;
        }
        LocalDateTime now = game.getGameDate();
        List<Match> ahead = new ArrayList<>();
        for (Match m : club.getScheduledMatches()) {
            if (m != null && m.getMatchDateTime() != null && !m.getMatchDateTime().isBefore(now.toLocalDate().atStartOfDay())) {
                ahead.add(m);
            }
        }
        ahead.sort((a, b) -> a.getMatchDateTime().compareTo(b.getMatchDateTime()));
        return ahead.isEmpty() ? null : ahead.get(0);
    }
}
