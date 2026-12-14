package com.rndmodgames.futtoboru.engine.internationals;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.engine.messages.LetterTokens;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.NationalData;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * NATARG-14 (D31, D88): a friendly the AI windows ({@link AiWindows}) would arrange for the player's own national side is
 * never simply put in the calendar. Where the body arranges friendlies itself ({@code friendlyRule body-arranges}) the
 * player gets a letter saying the Association arranged it; elsewhere the other side's body writes an offer he accepts or
 * declines (the inbox buttons). An accepted match joins {@link SaveGame#getArrangedFriendlies()} and so the Arrange card's
 * list, the desk and the call-ups; a declined or unanswered one never happens. Nothing here names a country (D80).
 */
public final class NationalInvites {

    public static final String MSG_INVITE = "NATIONAL_FRIENDLY_OFFER";
    public static final String MSG_ARRANGED = "NATIONAL_FRIENDLY_ARRANGED";
    /** the actionData of an offer letter: this + the fixture id */
    public static final String ACTION_PREFIX = "natfriendly:";

    public static final String OPEN = "open";
    public static final String ACCEPTED = "accepted";
    public static final String DECLINED = "declined";
    public static final String LAPSED = "lapsed";

    /** One offer: the match proposed and where the player's answer stands. Saved. */
    public static final class Invite implements Serializable {

        private static final long serialVersionUID = 1L;

        private CallUps.Fixture fixture;
        private String state;

        /** For the save codec. */
        public Invite() {
        }

        Invite(CallUps.Fixture fixture, String state) {
            this.fixture = fixture;
            this.state = state;
        }

        public CallUps.Fixture fixture() {
            return fixture;
        }

        /** @return {@link #OPEN}, {@link #ACCEPTED}, {@link #DECLINED} or {@link #LAPSED} */
        public String state() {
            return state;
        }
    }

    private NationalInvites() {
    }

    /** @return the offer for this fixture id, or null */
    public static Invite find(SaveGame game, String id) {
        for (Invite i : game.getFriendlyInvites()) {
            if (i.fixture != null && i.fixture.id().equals(id)) {
                return i;
            }
        }
        return null;
    }

    /** @return the id an offer letter's action data names ({@code natfriendly:<id>}), or null */
    public static String idOf(java.io.Serializable actionData) {
        return actionData instanceof String s && s.startsWith(ACTION_PREFIX) ? s.substring(ACTION_PREFIX.length()) : null;
    }

    /** True when {@code f} is a match of the player's own side. */
    static boolean mine(SaveGame game, CallUps.Fixture f) {
        String mine = NationalJob.country(game);
        return mine != null && (mine.equals(f.home()) || mine.equals(f.away()));
    }

    /**
     * The day: lapses offers whose day has come, then writes (or, where the body arranges, books) the player's side's
     * share of {@code ai}, the fixtures the AI windows would arrange in the coming weeks.
     */
    public static void daily(SaveGame game, LocalDate day, MessageManager messages, List<CallUps.Fixture> ai) {
        if (game == null || day == null) {
            return;
        }
        for (Invite i : game.getFriendlyInvites()) {
            if (OPEN.equals(i.state) && !i.fixture.date().isAfter(day)) {
                i.state = LAPSED;
            }
        }
        for (CallUps.Fixture f : ai) {
            if (!mine(game, f) || f.date().isBefore(day) || find(game, f.id()) != null) {
                continue;
            }
            boolean bodyArranges = bodyArranges(game, f);
            Invite i = new Invite(f, bodyArranges ? ACCEPTED : OPEN);
            game.getFriendlyInvites().add(i);
            if (bodyArranges) {
                game.getArrangedFriendlies().add(f);
            }
            if (messages != null) {
                messages.deliverMessage(letter(game, f, bodyArranges));
            }
        }
    }

    /** True when the player's body arranges friendlies itself on the match day (the dated posts row says so). */
    static boolean bodyArranges(SaveGame game, CallUps.Fixture f) {
        AwayWindows w = AwayWindows.current();
        String mine = NationalJob.country(game);
        NationalData.Window ours = w.national() == null || mine == null ? null : NationalFriendlies.window(w, mine, f.date());
        NationalData.Posts rule = ours == null ? null : w.national().posts(ours.body(), f.date());
        return rule != null && NationalFriendlies.RULE_BODY.equals(rule.friendlyRule());
    }

    /** The player accepts: the match joins his arranged friendlies. @return true when it did */
    public static boolean accept(SaveGame game, String id, LocalDate today) {
        Invite i = find(game, id);
        if (i == null || !OPEN.equals(i.state) || !i.fixture.date().isAfter(today)) {
            return false;
        }
        i.state = ACCEPTED;
        game.getArrangedFriendlies().add(i.fixture);
        return true;
    }

    /** The player declines: the match is not played. @return true when it was open */
    public static boolean decline(SaveGame game, String id) {
        Invite i = find(game, id);
        if (i == null || !OPEN.equals(i.state)) {
            return false;
        }
        i.state = DECLINED;
        return true;
    }

    /** The AI fixtures with the player's side's matches taken out (they reach the calendar through {@link #daily}). */
    static List<CallUps.Fixture> withoutMine(SaveGame game, List<CallUps.Fixture> ai) {
        if (NationalJob.country(game) == null) {
            return ai;
        }
        List<CallUps.Fixture> out = new ArrayList<>();
        for (CallUps.Fixture f : ai) {
            if (!mine(game, f)) {
                out.add(f);
            }
        }
        return out;
    }

    static Message letter(SaveGame game, CallUps.Fixture f, boolean arranged) {
        String mine = NationalJob.country(game);
        String opponent = mine.equals(f.home()) ? f.away() : f.home();
        String kind = LanguageModLoader.getValue(AiWindows.KIND_TOUR.equals(f.competition()) ? "nat_desk_tour" : "nat_desk_friendly");
        String date = GameFormat.mediumDate(f.date());
        Message m = new Message();
        m.setCategory(MessageCategory.AUTHORITY);
        m.setMessageType(arranged ? MSG_ARRANGED : MSG_INVITE);
        m.setPriority(MessagePriority.NORMAL);
        String home = CallUps.countryName(f.home());
        String away = CallUps.countryName(f.away()); // NATARG-18: home v away
        String venue = f.venue() == null ? "" : f.venue();
        if (arranged) {
            m.setTitle(LanguageModLoader.format("nat14i_arranged_title", home, away, date));
            LetterTokens.set(m, LanguageModLoader.format("nat14i_arranged_text", CallUps.linked(opponent), kind,
                    CallUps.linked(f.home()), CallUps.linked(f.away()), date, venue));
        } else {
            m.setTitle(LanguageModLoader.format("nat14i_invite_title", home, away, date));
            LetterTokens.set(m, LanguageModLoader.format("nat14i_invite_text", CallUps.linked(opponent), kind,
                    CallUps.linked(f.home()), CallUps.linked(f.away()), date, venue));
        }
        if (!arranged) {
            m.setActionData(ACTION_PREFIX + f.id());
        }
        m.setIsRead(false);
        m.setIsDeleted(false);
        return m;
    }
}
