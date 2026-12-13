package com.rndmodgames.futtoboru.tables.club;

import java.util.List;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.engine.committee.CommitteeBodies;
import com.rndmodgames.futtoboru.engine.jobs.StaffOverview;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.widgets.EntityLink;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.UiTooltips;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * UXP-05: the action card at the top of the Club pages: one obvious primary button with a line on why, and a quiet one
 * beside it. Own club: fill a vacant post when there is one, else what the committee or board (the era's word)
 * expects; another club: look at its squad (or, for a man without a club, its posts), then its league.
 */
public final class ClubActions {

    /** the actor name of the primary button (tests find it by name) */
    public static final String PRIMARY = "club-primary";
    /** the actor name of a quiet button beside it */
    public static final String SECONDARY = "club-secondary";
    /** the actor name of the line that says why the primary is the one */
    public static final String WHY = "club-primary-why";

    private ClubActions() {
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

    /** the first vacant post of the club's staff page, or null */
    static StaffOverview.Row vacancy(SaveGame game, Club club) {
        List<StaffOverview.Row> rows = StaffOverview.rows(game, club);
        for (StaffOverview.Row r : rows) {
            if (r.vacant()) {
                return r;
            }
        }
        return null;
    }

    private static VisTable withWhy(VisTable buttons, String why) {
        VisTable card = Cards.card();
        card.setName("club-actions");
        card.add(buttons).left().row();
        WrapLabel line = new WrapLabel(why);
        line.setName(WHY);
        line.setColor(UiTheme.color("text.secondary"));
        card.add(line).left().row();
        return card;
    }

    /** the era's word for the club's committee or board ("the committee", "the board", "the comision directiva") */
    public static String bodyWord(SaveGame game, Club club) {
        String kind = CommitteeBodies.kindOf(game, club);
        return t(WhoDecidesPanel.key("who_body_", CommitteeBodies.BOARD.equals(kind)
                || CommitteeBodies.COMISION_DIRECTIVA.equals(kind) ? kind : CommitteeBodies.MEMBERS_COMMITTEE));
    }

    /** the card of the player's own club */
    public static VisTable own(SaveGame game, Club club, MainMenuManager menu) {
        StaffOverview.Row vacant = vacancy(game, club);
        String body = bodyWord(game, club);
        VisTable buttons = new VisTable(true);
        Runnable staff = () -> menu.setActiveMainScreen(GameScreenId.STAFF);
        Runnable board = () -> menu.setActiveMainScreen(GameScreenId.COMMITTEE);
        String why;
        if (vacant != null) {
            buttons.add(button(LanguageModLoader.format("uxp_club_fill_post", vacant.label()), PRIMARY, true,
                    "tip_uxp_club_fill_post", staff));
            buttons.add(button(LanguageModLoader.format("uxp_club_board_open", body), SECONDARY, false,
                    "tip_uxp_club_board_open", board));
            why = LanguageModLoader.format("uxp_club_why_vacant", vacant.label());
        } else {
            buttons.add(button(LanguageModLoader.format("uxp_club_board_open", body), PRIMARY, true,
                    "tip_uxp_club_board_open", board));
            buttons.add(button(t("uxp_club_staff_open"), SECONDARY, false, "tip_uxp_club_staff_open", staff));
            why = LanguageModLoader.format("uxp_club_why_board", body);
        }
        return withWhy(buttons, why);
    }

    /**
     * the card of another club: {@code toSquad} brings its squad into view (null: it has none to show); {@code toPosts}
     * brings its staff posts into view for a man without a club
     */
    public static VisTable other(SaveGame game, Club club, League league, MainMenuManager menu, Runnable toSquad,
            Runnable toPosts) {
        VisTable buttons = new VisTable(true);
        boolean jobless = game.getOwner() != null && game.getOwner().getCurrentClubId() == null;
        String why;
        com.rndmodgames.futtoboru.data.Match meet = nextAgainst(game, club);
        int watched = watchedMen(game, club);
        boolean squadSecondary = false;
        boolean postsSecondary = false;
        if (jobless && toPosts != null) {
            buttons.add(button(t("uxp_club_posts"), PRIMARY, true, "tip_uxp_club_posts", toPosts));
            why = LanguageModLoader.format("uxp_club_why_jobless", club.getName());
        } else if (meet != null && menu != null) { // UXP-26: they are the next opponent
            boolean home = game.getCurrentClub().getId().equals(meet.getHomeClubId());
            String date = meet.getMatchDateTime() == null ? "-" : GameFormat.mediumDate(meet.getMatchDateTime().toLocalDate());
            buttons.add(button(LanguageModLoader.format(home ? "uxp26_club_meet_home" : "uxp26_club_meet_away",
                    club.getName(), date), PRIMARY, true, "tip_uxp26_club_meet",
                    () -> menu.setActiveMainScreen(GameScreenId.MAIN_SQUAD)));
            why = LanguageModLoader.format("uxp26_club_why_meet", club.getName(), date);
            squadSecondary = toSquad != null;
        } else if (watched > 0 && menu != null) { // UXP-26: men of theirs on your list
            buttons.add(button(LanguageModLoader.format("uxp26_club_watch", watched), PRIMARY, true,
                    "tip_uxp26_club_watch", () -> menu.setActiveMainScreen(GameScreenId.SHORTLIST)));
            why = LanguageModLoader.format("uxp26_club_why_watch", club.getName());
            squadSecondary = toSquad != null;
        } else if (toSquad != null) {
            buttons.add(button(t("uxp_club_squad"), PRIMARY, true, "tip_uxp_club_squad", toSquad));
            why = LanguageModLoader.format("uxp_club_why_squad", club.getName());
        } else {
            buttons.add(button(t("uxp_club_candidates"), PRIMARY, true, "tip_uxp_club_candidates",
                    () -> menu.setActiveMainScreen(GameScreenId.CANDIDATES)));
            why = LanguageModLoader.format("uxp_club_why_no_squad", club.getName());
        }
        if (squadSecondary) {
            buttons.add(button(t("uxp_club_squad"), SECONDARY, false, "tip_uxp_club_squad", toSquad));
        }
        postsSecondary = !jobless && toPosts != null;
        if (postsSecondary) { // UXP-26: staff as a link too
            buttons.add(button(t("uxp26_club_staff"), STAFF, false, "tip_uxp26_club_staff", toPosts));
        }
        if (league != null && menu != null) {
            buttons.add(button(LanguageModLoader.format("uxp_club_league", league.getName()), SECONDARY, false,
                    "tip_uxp_club_league", () -> EntityLink.openLeague(menu, league)));
        }
        VisTable card = withWhy(buttons, why);
        addJudged(card, game, club, league, menu);
        return card;
    }

    /** UXP-26: the name of the staff button, of the judged line and of the chairman's link (tests) */
    public static final String STAFF = "club-staff";
    public static final String WORDS = "club-words";
    public static final String CHAIR = "club-chair";

    /** UXP-26: the player's club's next unplayed match against {@code club}, or null */
    public static com.rndmodgames.futtoboru.data.Match nextAgainst(SaveGame game, Club club) {
        Club own = game.getCurrentClub();
        if (own == null || club == null || club.getId() == null || own.getId() == null || own.getId().equals(club.getId())
                || own.getScheduledMatches() == null) {
            return null;
        }
        com.rndmodgames.futtoboru.data.Match best = null;
        for (com.rndmodgames.futtoboru.data.Match m : own.getScheduledMatches()) {
            if (m == null || Boolean.TRUE.equals(m.getIsPlayed())
                    || m.getMatchDateTime() == null) {
                continue;
            }
            boolean ours = club.getId().equals(m.getHomeClubId()) || club.getId().equals(m.getAwayClubId());
            if (ours && (best == null || m.getMatchDateTime().isBefore(best.getMatchDateTime()))) {
                best = m;
            }
        }
        return best;
    }

    /** UXP-26: how many of the club's men are on the player's list */
    public static int watchedMen(SaveGame game, Club club) {
        int n = 0;
        if (club == null || club.getId() == null || game.getShortlist() == null) {
            return 0;
        }
        for (com.rndmodgames.futtoboru.data.recruitment.ShortlistEntry e : game.getShortlist()) {
            if (e != null && club.getId().equals(e.getClub()) && e.isListed()) {
                n++;
            }
        }
        return n;
    }

    /** UXP-26: standing, ground and money as words with stars (against the club's league) and the man in the chair */
    private static void addJudged(VisTable card, SaveGame game, Club club, League league, MainMenuManager menu) {
        List<Club> peers = league != null && league.getLeagueClubs() != null && league.getLeagueClubs().size() > 1
                ? league.getLeagueClubs() : game.getAllClubs();
        com.rndmodgames.futtoboru.engine.club.StartClubWords.Card words =
                com.rndmodgames.futtoboru.engine.club.StartClubWords.of(club, peers == null ? List.of(club) : peers);
        WrapLabel line = new WrapLabel(words.line());
        line.setName(WORDS);
        card.add(line).left().row();
        com.rndmodgames.futtoboru.data.ClubCommittee committee = club.getCommittee();
        com.rndmodgames.futtoboru.data.CommitteeMember chair = committee == null || committee.getMembers() == null ? null
                : CommitteeBodies.chair(committee.getMembers());
        if (chair != null) {
            String kind = CommitteeBodies.kindOf(game, club);
            VisTable row = new VisTable(true);
            row.add(new WrapLabel(t(CommitteeBodies.roleKey(kind, chair.getRole())) + ":")).left();
            com.badlogic.gdx.scenes.scene2d.ui.Label who = EntityLink.toPerson(menu,
                    com.rndmodgames.futtoboru.engine.committee.CommitteeFolk.personOf(club, chair), chair.getFullName());
            who.setName(CHAIR);
            row.add(who).left();
            card.add(row).left().row();
        }
    }
}
