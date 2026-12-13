package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.autotest.Career1965;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.SigningBrief;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.BriefDesk;
import com.rndmodgames.futtoboru.engine.recruitment.SigningBriefs;
import com.rndmodgames.futtoboru.engine.temporal.FriendlyArranger;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.tables.inbox.BriefLetterActions;
import com.rndmodgames.futtoboru.tables.inbox.InboxScreenTable;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * UXP-13, headless on the real game screen: the letters themselves, in the 1888-89 save and the 1965 England and
 * Argentina careers at 1920x1080, 2560x1440 and 3840x2160 (1280x720 the smoke). The desk's shortlist letter and a
 * friendly's invitation are the two decision kinds a career has at once: each shows its choices as buttons with a
 * consequence line, pressing one acts (the brief takes the man, the match is taken or not) and answers the letter, and
 * the reply shows in the letter. The header says why the letter came and by when; the side column holds the man's
 * card or the match; the next and previous buttons go to the letters that wait.
 */
@Tag("slow")
class InboxLetterActionsLayoutTest extends SaveScreenHarness {

    private static final int[][] WINDOWS = { { 1920, 1080 }, { 2560, 1440 }, { 3840, 2160 }, { 1280, 720 } };

    @AfterEach
    void endCareer() {
        Career1965.finish();
    }

    private InboxScreenTable inbox() {
        return screen.menuManager.getInboxScreenTable();
    }

    /** a brief for any place, as large as the board allows, then the desk's day: its shortlist letter (never null) */
    private Message shortlistLetter(String where) {
        Club club = game.getCurrentClub();
        LocalDate day = game.getGameDate().toLocalDate();
        for (SigningBrief old : SigningBriefs.open(game, club)) {
            SigningBriefs.withdraw(game, old.getId());
        }
        SigningBrief wish = SigningBriefs.draft(game, club, day);
        for (Position p : SigningBriefs.positionsFor(club)) {
            wish.getPositions().add(p.name());
        }
        wish.setRole(SigningBrief.ROLE_SQUAD);
        wish.setMinAge(18);
        wish.setMaxAge(40);
        SigningBriefs.Caps caps = SigningBriefs.caps(game, club);
        wish.setFeeCap(caps.fee() != null ? caps.fee() : 1_000_000L);
        wish.setWageCap(caps.wage() != null ? caps.wage() : 1_000_000L);
        wish.setDeadline(day.plusDays(150).toString());
        wish.setAutoSign(false);
        SigningBriefs.Result r = SigningBriefs.file(game, club, wish, game.getGameDate());
        assertTrue(r.filed(), where + ": " + r.problemKey());
        RandomSource root = Futtoboru.randomOf(application);
        BriefDesk.daily(game, game.getGameDate(), root);
        Message found = null;
        for (Message m : game.getAllMessages()) {
            if (BriefDesk.MSG_SHORTLIST.equals(m.getMessageType()) && !BriefDesk.answered(game, m)) {
                found = m;
            }
        }
        assertNotNull(found, where + ": the desk sent a shortlist letter");
        assertTrue(Boolean.TRUE.equals(found.getNeedsReply()), where + ": it asks for an answer");
        return found;
    }

    /** a club's invitation to a friendly, as the arranger leaves it: a proposed match and the letter that asks */
    private Message invitation(Club from, Club me, int daysOn) {
        Match m = new Match();
        m.setId(game.nextLetterId() + 500_000L);
        m.setHomeClubId(from.getId());
        m.setAwayClubId(me.getId());
        m.setMatchDateTime(game.getGameDate().plusDays(daysOn));
        m.setIsProposed(true);
        from.getProposedMatches().add(m);
        Message l = new Message();
        l.setId(game.nextLetterId());
        l.setCategory(MessageCategory.SYSTEM);
        l.setMessageType(FriendlyArranger.MESSAGE_INVITATION);
        l.setPriority(MessagePriority.NORMAL);
        l.setTitle(from.getName() + " invites you to a friendly");
        l.setPlainTextMessage(from.getName() + " would like a friendly with your club.");
        l.setMessageTime(game.getGameDate());
        l.setActionData(m.getId());
        l.setIsRead(false);
        l.setIsDeleted(false);
        ReplyMarks.mark(l, game.getGameDate().toLocalDate().plusDays(Math.max(2, daysOn - 1)));
        game.getAllMessages().add(l);
        return l;
    }

    private Club other() {
        for (Club c : game.getAllClubs()) {
            if (c != game.getCurrentClub() && c.getPlayers() != null && !c.getPlayers().isEmpty()) {
                return c;
            }
        }
        throw new AssertionError("another club");
    }

    private Actor named(String name, String where) {
        Actor a = find(name);
        assertNotNull(a, where + ": " + name);
        assertTrue(a.isVisible(), where + ": " + name + " shown");
        return a;
    }

    private void careerCases(String who) {
        for (int[] size : WINDOWS) {
            String where = who + " " + size[0] + "x" + size[1];
            application.getSession().navigation().reset();
            openScreen(size[0], size[1]);
            open(GameScreenId.INBOX);
            Club mine = game.getCurrentClub();

            // --- the desk's shortlist, approved inside the letter
            Message list = shortlistLetter(where);
            Message invite = invitation(other(), mine, 20);
            frame();
            inbox().openLetter(list);
            frame();
            named("letter-why", where + " list");
            named("letter-deadline", where + " list");
            assertTrue(((Label) find("letter-deadline")).getText().toString().contains(String.valueOf(
                    com.rndmodgames.localization.GameFormat.mediumDate(list.getReplyBy().toLocalDate()))), where);
            assertNotNull(find("letter-side"), where + ": the side column of facts");
            SigningBrief brief = BriefDesk.briefOf(game, list);
            assertNotNull(brief, where);
            List<Long> men = brief.shortlistIds();
            assertFalse(men.isEmpty(), where);
            assertNotNull(find("letter-side-man-" + men.get(0)), where + ": the first man's card");
            VisTextButton approve = (VisTextButton) named(BriefLetterActions.APPROVE_PREFIX + men.get(0), where);
            named("letter-note-" + BriefLetterActions.APPROVE_PREFIX + men.get(0), where + " consequence");
            named(BriefLetterActions.NONE, where);
            named("letter-note-" + BriefLetterActions.NONE, where + " consequence");
            assertFalse(approve.isDisabled(), where);
            // next and previous letters that wait
            VisTextButton nextAsk = find("inbox-next-unanswered");
            VisTextButton prevAsk = find("inbox-prev-unanswered");
            assertNotNull(nextAsk, where);
            assertNotNull(prevAsk, where);
            assertTrue(!nextAsk.isDisabled() || !prevAsk.isDisabled(), where + ": the other asking letter is one press away");
            assertFits(where + " shortlist letter");
            press(!nextAsk.isDisabled() ? nextAsk : prevAsk);
            frame();
            named("invitation-accept", where + " the other asking letter opened");
            named("letter-note-invitation-accept", where + " consequence");
            named("letter-side-match", where + " the match beside the invitation");
            assertFits(where + " invitation letter");

            // --- the invitation answered inside the letter
            long matchId = ((Number) invite.getActionData()).longValue();
            assertFalse(ReplyMarks.answered(game, invite), where);
            press(find("invitation-accept"));
            frame();
            assertTrue(ReplyMarks.answered(game, invite), where + ": the invitation is answered");
            assertTrue(mine.getProposedMatches().stream().noneMatch(m -> matchId == m.getId())
                    && other().getProposedMatches().stream().noneMatch(m -> matchId == m.getId()), where);
            assertNotNull(find("answered-line"), where + ": the reply shows in the letter");
            assertFits(where + " after the invitation");

            // --- back to the shortlist: approve the first man
            inbox().openLetter(list);
            frame();
            long first = brief.shortlistIds().get(0);
            // a man the club or he refuses is struck off with the reason shown; the next is pressed until one takes
            for (Long id : List.copyOf(brief.shortlistIds())) {
                Actor again = find(BriefLetterActions.APPROVE_PREFIX + id);
                if (again == null) {
                    break;
                }
                press(again);
                frame();
                if (BriefDesk.answered(game, list)) {
                    break;
                }
                assertNotNull(find(BriefLetterActions.PROBLEM), where + ": a refused man says why");
            }
            assertTrue(BriefDesk.answered(game, list), where + ": the brief took a man, the letter is answered");
            assertTrue(brief.getChosen() != null || !brief.isOpen() || !brief.shortlistIds().contains(first), where);
            Label reply = find("answered-line");
            assertNotNull(reply, where + ": the reply shows in the letter");
            assertTrue(reply.getText().toString().contains(LanguageModLoader.format("brief_letter_approve", "").trim()),
                    where + ": " + reply.getText());
            assertNull(find(BriefLetterActions.TABLE_NAME), where + ": no buttons left");
            assertFits(where + " answered");
            noErrors(where);
        }
    }

    @Test
    void england1888() {
        loadTheSave();
        careerCases("1888");
    }

    @Test
    void liverpool1965() {
        Career1965 run = Career1965.start();
        game = run.game;
        NewGameFixture.bind(application, game);
        application.getSession().navigation().reset();
        careerCases("1965 England");
    }

    @Test
    void boca1965() {
        Career1965 run = Career1965.start("1965", "argentina", "boca-juniors", List.of("argentina"), false);
        game = run.game;
        NewGameFixture.bind(application, game);
        application.getSession().navigation().reset();
        careerCases("1965 Argentina");
    }

    /** the header's days-left line and the unanswered neighbours on the data side */
    @Test
    void daysLeftAndNeighbours() {
        loadTheSave();
        LocalDate today = LocalDate.of(1889, 5, 10);
        Message a = new Message();
        a.setReplyBy(LocalDateTime.of(1889, 5, 10, 23, 59));
        Message b = new Message();
        b.setReplyBy(LocalDateTime.of(1889, 5, 11, 23, 59));
        Message c = new Message();
        c.setReplyBy(LocalDateTime.of(1889, 5, 13, 23, 59));
        assertTrue(com.rndmodgames.futtoboru.tables.inbox.InboxData.deadlineLine(a, today)
                .contains(LanguageModLoader.getValue("inbox_deadline_today")));
        assertTrue(com.rndmodgames.futtoboru.tables.inbox.InboxData.deadlineLine(b, today)
                .contains(LanguageModLoader.getValue("inbox_deadline_one")));
        assertTrue(com.rndmodgames.futtoboru.tables.inbox.InboxData.deadlineLine(c, today)
                .contains(LanguageModLoader.format("inbox_deadline_days", 3)));
    }
}
