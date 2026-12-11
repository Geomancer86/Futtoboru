package com.rndmodgames.futtoboru.tables.authority;

import java.util.List;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.committee.CommitteeManager;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.club.ClubActions;
import com.rndmodgames.futtoboru.tables.player.Cards;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.UiTooltips;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * UXP-24: the action card at the top of the Authority screen: one primary button with a line on why it is the one,
 * chosen from what the bodies are waiting for (their unread letters, men the FA has not yet approved, the League's
 * meeting where the club may be voted out), else the league's own page; with no club, the job board.
 */
public final class AuthorityActions {

    public static final String PRIMARY = "auth-primary";
    public static final String WHY = "auth-primary-why";
    public static final String CARD = "auth-actions";

    /** which thing comes first */
    public enum Kind {
        LETTERS(GameScreenId.INBOX, "uxp24_auth_letters", "uxp24_auth_why_letters", "tip_uxp24_auth_letters"),
        REGISTRATIONS(GameScreenId.REGISTRATIONS, "uxp24_auth_registrations", "uxp24_auth_why_registrations",
                "tip_uxp24_auth_registrations"),
        MEETING(GameScreenId.COMMITTEE, "uxp24_auth_meeting", "uxp24_auth_why_meeting", "tip_uxp24_auth_meeting"),
        LEAGUE(GameScreenId.COMPETITIONS, "uxp24_auth_league", "uxp24_auth_why_league", "tip_uxp24_auth_league"),
        BOARD(GameScreenId.JOB_BOARD, "uxp24_auth_board", "uxp24_auth_why_board", "tip_uxp24_auth_board");

        private final GameScreenId screen;
        private final String label;
        private final String why;
        private final String tip;

        Kind(GameScreenId screen, String label, String why, String tip) {
            this.screen = screen;
            this.label = label;
            this.why = why;
            this.tip = tip;
        }

        public GameScreenId screen() {
            return screen;
        }

    }

    /** the chosen action and the count it speaks of (letters, men, 0 otherwise) */
    public record Pick(Kind kind, int count) {
    }

    private AuthorityActions() {
    }

    /** what the secretary should do first */
    public static Pick pick(SaveGame save, Club club) {
        if (club == null) {
            return new Pick(Kind.BOARD, 0);
        }
        List<Message> letters = AuthorityOverview.letters(save);
        int unread = AuthorityOverview.unread(letters);
        if (unread > 0) {
            return new Pick(Kind.LETTERS, unread);
        }
        int pending = AuthorityOverview.pendingRegistrations(save, club).size();
        if (pending > 0) {
            return new Pick(Kind.REGISTRATIONS, pending);
        }
        AuthorityOverview.Meeting meeting = AuthorityOverview.meeting(CommitteeManager.leagueOf(save, club), club);
        if (meeting != null && meeting.ourClubRetiring()) {
            return new Pick(Kind.MEETING, 0);
        }
        return new Pick(Kind.LEAGUE, 0);
    }

    /** the card: the primary button, its why line, and the quiet buttons beside it */
    public static VisTable card(SaveGame save, Club club, MainMenuManager menu, VisTable quiet) {
        Pick pick = pick(save, club);
        String body = club == null ? "" : ClubActions.bodyWord(save, club);
        VisTextButton primary = new VisTextButton(LanguageModLoader.format(pick.kind().label,
                pick.count(), body), UiTheme.style("button.primary"));
        primary.setName(PRIMARY);
        UiTooltips.tip(primary, pick.kind().tip);
        primary.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (menu != null) {
                    menu.openMenuEntry(pick.kind().screen());
                }
            }
        });
        VisTable card = Cards.card();
        card.setName(CARD);
        VisTable row = new VisTable(true);
        row.add(primary).left();
        row.add(quiet).left();
        card.add(row).left().row();
        WrapLabel why = new WrapLabel(LanguageModLoader.format(pick.kind().why, pick.count(), body));
        why.setName(WHY);
        why.setColor(UiTheme.color("text.secondary"));
        why.setWrap(true);
        card.add(why).left().growX().minWidth(WrapLabel.narrowest()).row();
        return card;
    }
}
