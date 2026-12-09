package com.rndmodgames.futtoboru.engine.internationals;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.InjuryKind;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerInjury;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.training.Fatigue;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.NationalData;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * NAT-22 CLUB-LEVERS (D88): the club side of a call-up. A club whose man is called up may ask the national side to
 * spare him ({@link #ask}); the national manager decides from the man's importance to the side and the weight of the
 * fixture ({@link #decide}), unless the body's selection row says clubs must release (then the ask is refused: he
 * goes). The player's club asks from the call-up letter and gets a reply letter; an AI club asks too ({@link #daily})
 * and a player who is a national manager gets the ask as a letter to answer ({@link #answer}). A man hurt with his
 * country sends his club an injury letter and every man back from a match carries fatigue ({@link #afterMatch}).
 * All numbers are placeholder (D30); the body rule is read from the selection row ({@code clubMustRelease}).
 */
public final class ClubLevers {

    public static final String MSG_ASK = "NAT_SPARE_ASK";
    public static final String MSG_REPLY = "NAT_SPARE_REPLY";
    public static final String MSG_INJURY = "NAT_INJURY";
    /** the states of {@link Player#getSpareAsk()} */
    public static final String ASKED = "asked";
    public static final String GRANTED = "granted";
    public static final String REFUSED = "refused";
    public static final String OBLIGED = "obliged";
    /** an AI club's man whose club never asks (the seeded roll said no) */
    static final String NO_ASK = "none";
    /** the actionData of the call-up and ask letters: this + the man's id */
    public static final String ACTION_PREFIX = "natspare:";

    /** placeholder (D30): a side spares a man when weight x his importance stays under this */
    static final double SPARE_LIMIT = 0.45;
    /** placeholder (D30): how much each kind of fixture weighs */
    static final double WEIGHT_FRIENDLY = 0.2;
    static final double WEIGHT_TOUR = 0.1;
    static final double WEIGHT_CHAMPIONSHIP = 0.6;
    static final double WEIGHT_OTHER = 0.9;
    /** placeholder (D30): the chance an AI club asks to spare one of its called-up men, once */
    static final double AI_ASK_CHANCE = 0.25;
    /** placeholder (D30): the chance a man is hurt in an international, and the days out */
    static final double INJURY_CHANCE = 0.04;
    static final int INJURY_MIN_DAYS = 3;
    static final int INJURY_MAX_DAYS = 14;
    /** placeholder (D30): fatigue a man brings home from an international (match and travel) */
    static final double FATIGUE_BUILD = 14;
    /** placeholder (D30): days an ask letter waits for the player national manager */
    static final int REPLY_DAYS = 5;

    private ClubLevers() {
    }

    /** The weight of a fixture of this kind, 0..1. */
    static double weight(String kind) {
        if (AiWindows.KIND_TOUR.equals(kind)) {
            return WEIGHT_TOUR;
        }
        if (AiWindows.KIND_FRIENDLY.equals(kind)) {
            return WEIGHT_FRIENDLY;
        }
        return AwayWindows.KIND_CHAMPIONSHIP.equals(kind) ? WEIGHT_CHAMPIONSHIP : WEIGHT_OTHER;
    }

    /** @return the answer to "spare him": {@link #OBLIGED} when the body binds clubs, else granted or refused */
    static String decide(double importance, double weight, boolean mustRelease) {
        if (mustRelease) {
            return OBLIGED;
        }
        return weight * Math.max(0, importance) <= SPARE_LIMIT ? GRANTED : REFUSED;
    }

    /** @return the man a letter's action data names ({@code natspare:<id>}), or null */
    public static Player playerOf(SaveGame game, Serializable actionData) {
        if (game == null || !(actionData instanceof String s) || !s.startsWith(ACTION_PREFIX)) {
            return null;
        }
        String id = s.substring(ACTION_PREFIX.length());
        for (Club club : ContractManager.uniqueClubs(game)) {
            if (club == null || club.getPlayers() == null) {
                continue;
            }
            for (Player p : club.getPlayers()) {
                if (p != null && p.getId() != null && id.equals(String.valueOf(p.getId()))) {
                    return p;
                }
            }
        }
        return null;
    }

    private static CallUps.Fixture fixtureOf(SaveGame game, LocalDate day, Player p) {
        for (CallUps.Fixture f : CallUps.withAi(game, day, CallUps.current())) {
            if (f.id() != null && f.id().equals(p.getCallUpMatch())) {
                return f;
            }
        }
        return null;
    }

    /** @return true when the club may still ask for this man: called up, match not played, not asked yet */
    public static boolean canAsk(SaveGame game, Player p) {
        return game != null && p != null && p.getCallUpMatch() != null && p.getSpareAsk() == null
                && !NationalRecord.has(game, p.getCallUpMatch());
    }

    /** @return true once the ask is answered (or the man has gone: the match is played) */
    public static boolean answered(SaveGame game, Message m) {
        Player p = playerOf(game, m.getActionData());
        return p == null || !ASKED.equals(p.getSpareAsk());
    }

    /**
     * The player's club asks to spare {@code p}: the national manager (AI) answers at once with a letter.
     *
     * @return the state he is in now ({@link #GRANTED}, {@link #REFUSED}, {@link #OBLIGED}), or null if he cannot be asked
     */
    public static String ask(SaveGame game, Player p, LocalDate day, MessageManager messages) {
        if (!canAsk(game, p)) {
            return null;
        }
        CallUps.Fixture f = fixtureOf(game, day, p);
        if (f == null) {
            return null;
        }
        String state = resolve(p, f);
        if (messages != null) {
            messages.deliverMessage(reply(p, f, state));
        }
        return state;
    }

    /** The decision of the side's (AI) manager, applied to the man. */
    static String resolve(Player p, CallUps.Fixture f) {
        String country = NationalSelection.nationality(p);
        NationalData.Selection row = CallUps.rule(CallUps.national(), country, f.date());
        double importance = NationalSelection.score(p, row == null ? null : row.rules());
        String state = decide(importance, weight(AwayWindows.current().kindOf(f)),
                row != null && row.clubMustRelease());
        apply(p, state);
        return state;
    }

    private static void apply(Player p, String state) {
        if (GRANTED.equals(state)) {
            p.setCallUp(null, null);
            p.setCallUpActive(false);
        }
        p.setSpareAsk(state);
    }

    /**
     * The day's step: an AI club may ask to spare one of its called-up men (seeded, once per man). If the player is the
     * manager of the man's side the ask reaches him as a letter; else the AI manager answers at once, unseen.
     */
    public static void daily(SaveGame game, LocalDateTime today, RandomSource root, MessageManager messages) {
        if (game == null || today == null || root == null) {
            return;
        }
        LocalDate day = today.toLocalDate();
        String mine = NationalJob.country(game);
        for (Club club : ContractManager.uniqueClubs(game)) {
            if (club == null || club.getPlayers() == null || club == game.getCurrentClub()) {
                continue;
            }
            for (Player p : new ArrayList<>(club.getPlayers())) {
                if (p == null || p.getCallUpMatch() == null || p.getSpareAsk() != null || p.isCallUpActive()
                        || NationalRecord.has(game, p.getCallUpMatch())) {
                    continue;
                }
                RandomSource r = root.fork("natspare:" + p.getCallUpMatch() + ":" + p.getId());
                if (r.nextDouble() >= AI_ASK_CHANCE) {
                    p.setSpareAsk(NO_ASK); // this man's club will not ask
                    continue;
                }
                CallUps.Fixture f = fixtureOf(game, day, p);
                if (f == null) {
                    continue;
                }
                if (mine != null && mine.equals(NationalSelection.nationality(p)) && messages != null) {
                    p.setSpareAsk(ASKED);
                    messages.deliverMessage(askLetter(p, club, f, day));
                } else {
                    resolve(p, f);
                }
            }
        }
    }

    /** The player national manager answers an AI club's ask. @return the state the man is in now */
    public static String answer(Player p, boolean spare) {
        if (p == null || !ASKED.equals(p.getSpareAsk())) {
            return p == null ? null : p.getSpareAsk();
        }
        apply(p, spare ? GRANTED : REFUSED);
        return p.getSpareAsk();
    }

    /** NAT-22: men back from an international: a knock may keep one out (letter to the player's club), all carry fatigue. */
    static void afterMatch(SaveGame game, RandomSource root, CallUps.Fixture f, List<Player> home, List<Player> away,
            MessageManager messages) {
        List<Player> all = new ArrayList<>(home);
        all.addAll(away);
        Club mine = game.getCurrentClub();
        for (Player p : all) {
            double fatigue = p.getFatigue() != null ? p.getFatigue() : Fatigue.START;
            p.setFatigue(Math.min(100, fatigue + FATIGUE_BUILD));
            RandomSource r = root.fork("natinj:" + f.id() + ":" + p.getId());
            if (p.getInjury() != null || r.nextDouble() >= INJURY_CHANCE) {
                continue;
            }
            int days = INJURY_MIN_DAYS + r.nextInt(INJURY_MAX_DAYS - INJURY_MIN_DAYS + 1);
            p.setInjury(new PlayerInjury(InjuryKind.KNOCK, f.date().atStartOfDay(), days, null));
            if (messages != null && mine != null && mine.getPlayers() != null && mine.getPlayers().contains(p)) {
                messages.deliverMessage(injuryLetter(p, f, days));
            }
        }
    }

    private static String name(Player p) {
        Person person = p.getPerson();
        if (person == null) {
            return String.valueOf(p.getId());
        }
        return ((person.getName() == null ? "" : person.getName()) + " "
                + (person.getLastname() == null ? "" : person.getLastname())).trim();
    }

    private static Message letter(String type, String title, String text) {
        Message m = new Message();
        m.setCategory(MessageCategory.AUTHORITY);
        m.setMessageType(type);
        m.setPriority(MessagePriority.NORMAL);
        m.setTitle(title);
        m.setPlainTextMessage(text);
        m.setIsRead(false);
        m.setIsDeleted(false);
        return m;
    }

    static Message reply(Player p, CallUps.Fixture f, String state) {
        String country = CallUps.countryName(NationalSelection.nationality(p));
        return letter(MSG_REPLY, LanguageModLoader.format("nat22_reply_title", name(p)),
                LanguageModLoader.format(GRANTED.equals(state) ? "nat22_reply_granted" : OBLIGED.equals(state) ? "nat22_reply_obliged"
                        : "nat22_reply_refused", name(p), country, GameFormat.mediumDate(f.date())));
    }

    static Message askLetter(Player p, Club club, CallUps.Fixture f, LocalDate day) {
        Message m = letter(MSG_ASK, LanguageModLoader.format("nat22_ask_title", club.getName(), name(p)),
                LanguageModLoader.format("nat22_ask_text", club.getName(), name(p), CallUps.countryName(f.home()),
                        CallUps.countryName(f.away()), GameFormat.mediumDate(f.date())));
        m.setActionData(ACTION_PREFIX + p.getId());
        ReplyMarks.mark(m, f.date().minusDays(1).isAfter(day) ? f.date().minusDays(1) : day.plusDays(REPLY_DAYS));
        return m;
    }

    static Message injuryLetter(Player p, CallUps.Fixture f, int days) {
        String country = CallUps.countryName(NationalSelection.nationality(p));
        return letter(MSG_INJURY, LanguageModLoader.format("nat22_injury_title", name(p), country),
                LanguageModLoader.format("nat22_injury_text", name(p), country, GameFormat.mediumDate(f.date()), days));
    }
}
