package com.rndmodgames.futtoboru.engine.era;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.engine.era.Committee.Question;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData.Body;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData.Office;
import com.rndmodgames.futtoboru.tables.authority.AuthorityOverview;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * ASM-10 (D89, AUTHORITY_POLITICS rung R4, D80, D31): the presidency of an authority. The president's office is the
 * body's single-seat office with dated terms and an electorate; no body, country or year is named here. A man who sits
 * on the body's executive ({@link ExecSeat}) is invited fourteen days before the president's term ends, stands on a
 * platform (a need), and the electorate's weighted bloc vote of {@link OfficeHolders} (ASM-05, with ASM-06's lobby and
 * ASM-07's promises in the groups' trust and favours) decides. Winning, he leaves his executive seat and takes the
 * chair as himself; the sitting president stands again at each term's end.
 * <p>
 * The president's powers, the player's or an AI president's alike (D31): <b>the agenda</b> (each executive meeting, on
 * a question's day, puts one pending question of the season; the player picks it from a letter a week before, an AI
 * president by a seeded draw) and <b>the casting vote</b> (a question the members tie on is decided by the president:
 * the player answers a letter, an AI president casts by a seeded draw made when the question is put). The members'
 * votes are drawn when the question is put, so a seed gives the same history. State lives in {@link PoliticsState}.
 * Placeholder numbers (D30); every draw is a fork of the caller's {@link RandomSource}.
 */
public final class Presidency {

    public static final String PREFIX = "pres";
    public static final String MSG_INVITE = "PRES_INVITE";
    public static final String MSG_RESULT = "PRES_RESULT";
    public static final String MSG_AGENDA = "PRES_AGENDA";
    public static final String MSG_CASTING = "PRES_CASTING";
    public static final String MSG_OUTCOME = "PRES_OUTCOME";
    /** ASM-12: the vision questionnaire's letter, sent once a term to the player-president */
    public static final String MSG_MANDATE = "PRES_MANDATE";
    public static final String MSG_VISION = "PRES_VISION";

    static final int LETTER_DAYS = 14;
    /** the agenda letter comes this many days before a meeting (placeholder, D30) */
    static final int AGENDA_DAYS = 7;
    static final int REPLY_DAYS = 21;
    /** a member's chance to abstain (placeholder, D30); the rest split evenly between yes and no */
    static final double P_ABSTAIN = 0.1;

    static final String YES = "yes";
    static final String NO = "no";
    static final String ABSTAIN = "abstain";
    /** who decided a tie */
    public static final String CAST_PLAYER = "player";
    static final String CAST_AI = "president";
    static final String CAST_NONE = "none";
    /** no tie: the members decided */
    static final String CAST_MAJORITY = "majority";

    private Presidency() {
    }

    // ------------------------------------------------------------------------------------------------ the data

    /** the president's office of a body: one seat, dated terms and an electorate (null when it has none) */
    public static Office officeOf(Body body) {
        if (body == null) {
            return null;
        }
        for (Office o : body.offices()) {
            if (o.seats() == 1 && !o.terms().isEmpty() && !o.electorate().isEmpty()) {
                return o;
            }
        }
        return null;
    }

    static String key(String bodyId, String officeId) {
        return bodyId + "/" + officeId;
    }

    static String motionKey(String bodyId, String execId, int season, String questionId) {
        return bodyId + "/" + execId + "/" + season + "/" + questionId;
    }

    // ------------------------------------------------------------------------------------------------ the chair

    /** true while the player is president of this office */
    public static boolean holds(SaveGame game, String bodyId, String officeId) {
        return PoliticsState.read(game).presidencies().containsKey(key(bodyId, officeId));
    }

    /** true while the player is president of this body */
    public static boolean holds(SaveGame game, Body body) {
        Office o = officeOf(body);
        return o != null && holds(game, body.id(), o.id());
    }

    /** the next presidential election (the end of the holder's term, or the first vote after the holders history names, POL67-02), or null when none is due (D17) */
    public static LocalDate nextElection(SaveGame game, LivingHistoryData data, Body body, Office office,
            LocalDate today, RandomSource rng) {
        OfficeHolders.Holder h = OfficeHolders.holderOf(game, data, body, office, today, rng);
        if (h == null) {
            return null;
        }
        LocalDate day = h.termEnd();
        if (office.holderOn(day) != null) { // POL67-02: named holders follow: the vote after the last of them
            return firstVoteAfterSourced(office, day);
        }
        LivingHistoryData.Term t = office.termOn(day);
        LivingHistoryData.Electorate e = office.electorateOn(day);
        if (t == null || t.years() <= 0 || e == null || e.voters().isEmpty()) {
            return null;
        }
        return day;
    }

    /**
     * POL67-02: the first day after the sourced holders that cover {@code today} (one row after another) on which the
     * members vote, or null when history names no holder that day or no vote follows (no electorate or term then).
     */
    public static LocalDate firstVoteAfterSourced(Office office, LocalDate today) {
        LivingHistoryData.Holder row = office == null || today == null ? null : office.holderOn(today);
        LocalDate day = today;
        for (int i = 0; row != null && i < 64; i++) {
            if (row.until() == null) {
                return null;
            }
            day = row.until();
            row = office.holderOn(day);
        }
        if (day == today) {
            return null;
        }
        LivingHistoryData.Term t = office.termOn(day);
        LivingHistoryData.Electorate e = office.electorateOn(day);
        return t == null || t.years() <= 0 || e == null || e.voters().isEmpty() ? null : day;
    }

    /** null when he may stand for the chair, else the why: he must sit on the body's executive and hold no barred post */
    public static String mayStand(SaveGame game, LivingHistoryData data, Body body, Office office) {
        if (Consequences.barred(game, body.id(), CAST_PLAYER)) { // ASM-23: a court case ended his career in office
            return LanguageModLoader.format("asm23_barred", Bodies.nameOf(data, body, game.getGameDate() == null ? null : game.getGameDate().toLocalDate()));
        }
        Office exec = ExecSeat.officeOf(body);
        if (exec == null || !ExecSeat.seated(game, body, exec)) {
            return LanguageModLoader.format("pres_need_exec", Bodies.nameOf(data, body, game.getGameDate() == null ? null : game.getGameDate().toLocalDate()));
        }
        return ExecSeat.mayHoldWith(game, data, body, office, body.id() + ":" + exec.id());
    }

    static String candidacyKey(String bodyId, String officeId, String day) {
        return bodyId + "/" + officeId + "/" + day;
    }

    public static boolean decided(SaveGame game, String bodyId, String officeId, String day) {
        return PoliticsState.read(game).candidacies().containsKey(candidacyKey(bodyId, officeId, day));
    }

    public static boolean standing(SaveGame game, String bodyId, String officeId, String day) {
        String v = PoliticsState.read(game).candidacies().get(candidacyKey(bodyId, officeId, day));
        return v != null && !PoliticsState.DECLINED.equals(v);
    }

    /** he puts his name down for the presidential election of {@code day} on {@code focus} (a need); refusals say why */
    public static ExecSeat.Stood stand(SaveGame game, LivingHistoryData data, Body body, Office office, String day,
            String focus) {
        if (game == null || body == null || office == null || !Needs.DIMS.contains(focus)) {
            return new ExecSeat.Stood(false, LanguageModLoader.getValue("exec_cannot"));
        }
        if (decided(game, body.id(), office.id(), day) || holds(game, body.id(), office.id())) {
            return new ExecSeat.Stood(false, LanguageModLoader.getValue("exec_already"));
        }
        String why = mayStand(game, data, body, office);
        if (why != null) {
            return new ExecSeat.Stood(false, why);
        }
        PoliticsState.of(game).candidacies().put(candidacyKey(body.id(), office.id(), day), focus);
        return new ExecSeat.Stood(true, null);
    }

    public static boolean decline(SaveGame game, String bodyId, String officeId, String day) {
        if (game == null || decided(game, bodyId, officeId, day)) {
            return false;
        }
        PoliticsState.of(game).candidacies().put(candidacyKey(bodyId, officeId, day), PoliticsState.DECLINED);
        return true;
    }

    /** the platform he stands on: this election's, else his last, else the first need */
    static String focus(SaveGame game, String bodyId, String officeId, LocalDate day) {
        PoliticsState s = PoliticsState.read(game);
        String f = s.candidacies().get(candidacyKey(bodyId, officeId, day.toString()));
        if (f == null || PoliticsState.DECLINED.equals(f)) {
            f = null;
            for (Map.Entry<String, String> e : s.candidacies().entrySet()) {
                if (e.getKey().startsWith(key(bodyId, officeId) + "/") && !PoliticsState.DECLINED.equals(e.getValue())) {
                    f = e.getValue();
                }
            }
        }
        return f == null ? Needs.DIMS.get(0) : f;
    }

    /** the player's option in the presidential vote: his platform as the offer, judged by the groups' trust and favours */
    static BlocVote.Option option(SaveGame game, String bodyId, String officeId, LocalDate day, String name) {
        String focus = focus(game, bodyId, officeId, day);
        Map<String, Double> offer = new LinkedHashMap<>();
        for (String d : Needs.DIMS) {
            offer.put(d, d.equals(focus) ? ClubBoardElection.FOCUS_OFFER : ClubBoardElection.OTHER_OFFER);
        }
        if (holds(game, bodyId, officeId)) { // ASM-14: the sitting president's mandate lifts or lowers his offer
            offer = Mandate.lift(offer, Mandate.factor(game, bodyId, CAST_PLAYER));
        }
        return new BlocVote.Option("player", name, offer, BlocVote.Backer.CHAIR);
    }

    /**
     * Called by {@link OfficeHolders} after a presidential vote the player took part in: the chair is his (he leaves
     * his executive seat, the president chairs it) or he loses it. Returns the result letter (the why per group).
     */
    static Message afterElection(SaveGame game, LivingHistoryData data, Body body, Office office, LocalDate day,
            boolean won, boolean sat, BlocVote.Result mine, List<BlocVote.Option> options) {
        PoliticsState s = PoliticsState.of(game);
        String result;
        if (won) {
            result = sat ? "re_elected" : "elected";
            if (!sat) {
                s.presidencies().put(key(body.id(), office.id()), day.toString());
                Office exec = ExecSeat.officeOf(body);
                if (exec != null && ExecSeat.seated(game, body, exec)) {
                    ExecSeat.seat(body, exec).drop(game, day.getYear(), "president");
                }
                Delegate.adjust(game, Committee.ELECTED);
            }
        } else {
            result = "defeated";
            s.presidencies().remove(key(body.id(), office.id()));
        }
        BlocVote.Saved saved = BlocVote.decode(BlocVote.encode(day, mine, options));
        StringBuilder text = new StringBuilder(LanguageModLoader.format(PREFIX + "_result_" + result, Bodies.nameOf(body, day)));
        for (BlocVote.SavedGroup g : saved.groups()) {
            text.append("\n\n").append(BlocVote.whyText(g, saved.winner(), saved.day()));
        }
        return letter(MSG_RESULT, body.id(), LanguageModLoader.format("pres_result_title", Bodies.nameOf(body, day)),
                text.toString(), day.toString(), day);
    }

    // ------------------------------------------------------------------------------------------------ the meeting

    /** the president of a body on {@code day}: "player", the AI holder's name, or null when the body has no chair */
    static String president(SaveGame game, LivingHistoryData data, Body body, LocalDate day, RandomSource rng) {
        Office pres = officeOf(body);
        if (pres == null) {
            return null;
        }
        if (holds(game, body.id(), pres.id())) {
            return CAST_PLAYER;
        }
        // read, never advanced here: the chair's election runs in its own step of the day (era.offices)
        OfficeHolders.Holder h = OfficeHolders.Holder.decode(game,
                game.getOfficeHolders().get(OfficeHolders.key(body, pres)));
        return h == null ? null : h.name();
    }

    /** the questions of {@code season} not yet put to the executive, in the season's order */
    static List<Question> pending(SaveGame game, String bodyId, String execId, int season) {
        List<Question> out = new ArrayList<>();
        Map<String, String> motions = PoliticsState.read(game).motions();
        for (Question q : ExecSeat.QUESTIONS) {
            if (!motions.containsKey(motionKey(bodyId, execId, season, q.id()))
                    && Blocs.questionOpen(bodyId, q.id(), season + 1)) { // POL88-03: dated questions (the season's spring year)
                out.add(q);
            }
        }
        return out;
    }

    /** the ids of the pending questions of {@code season} (the agenda letter's choices) */
    public static List<String> pendingIds(SaveGame game, String bodyId, String execId, int season) {
        List<String> out = new ArrayList<>();
        for (Question q : pending(game, bodyId, execId, season)) {
            out.add(q.id());
        }
        return out;
    }

    static int slotOn(LocalDate day) {
        for (int i = 0; i < ExecSeat.QUESTIONS.size(); i++) {
            Question q = ExecSeat.QUESTIONS.get(i);
            if (day.getMonthValue() == q.month() && day.getDayOfMonth() == q.day()) {
                return i;
            }
        }
        return -1;
    }

    static String agendaKey(String bodyId, String execId, int season, int slot) {
        return bodyId + "/" + execId + "/" + season + "/" + slot;
    }

    /** the player-president's agenda choice for a meeting: {@code questionId} must still be pending */
    public static boolean pickAgenda(SaveGame game, String bodyId, String execId, int season, int slot,
            String questionId) {
        if (game == null) {
            return false;
        }
        String k = agendaKey(bodyId, execId, season, slot);
        if (PoliticsState.read(game).agenda().containsKey(k)) {
            return false;
        }
        for (Question q : pending(game, bodyId, execId, season)) {
            if (q.id().equals(questionId)) {
                PoliticsState.of(game).agenda().put(k, questionId);
                return true;
            }
        }
        return false;
    }

    public static String agendaChoice(SaveGame game, String bodyId, String execId, int season, int slot) {
        return PoliticsState.read(game).agenda().get(agendaKey(bodyId, execId, season, slot));
    }

    /**
     * The executive meets on a question's day: the president's agenda puts one pending question (the player's pick, an
     * AI president's seeded pick, else the day's own question), the members' votes and an AI president's casting vote
     * are drawn, and a seated player gets the question as a letter. Nothing happens unless the player sits on the
     * executive or holds the chair (an AI-only executive keeps no state). Returns the letters sent.
     */
    public static List<Message> meeting(SaveGame game, LivingHistoryData data, Body body, Office exec, LocalDate today,
            RandomSource rng, MessageManager messages) {
        List<Message> sent = new ArrayList<>();
        int slot = today == null ? -1 : slotOn(today);
        if (game == null || body == null || exec == null || slot < 0 || rng == null) {
            return sent;
        }
        Seat seat = ExecSeat.seat(body, exec);
        boolean member = seat.seated(game);
        boolean chair = holds(game, body) && !Consequences.suspended(game, body.id(), CAST_PLAYER, today); // ASM-23
        if (!member && !chair) {
            return sent;
        }
        int season = Committee.season(today);
        List<Question> pending = pending(game, body.id(), exec.id(), season);
        if (pending.isEmpty()) {
            return sent;
        }
        String president = president(game, data, body, today, rng);
        Question q = null;
        String chosen = agendaChoice(game, body.id(), exec.id(), season, slot);
        for (Question p : pending) {
            q = p.id().equals(chosen) ? p : q;
        }
        if (q == null && president != null && !CAST_PLAYER.equals(president)) { // an AI president sets the agenda too
            q = pending.get(rng.fork("pol:" + body.id() + ":" + exec.id() + ":agenda:" + season + ":" + slot)
                    .nextInt(pending.size()));
        }
        if (q == null) {
            Question own = ExecSeat.QUESTIONS.get(slot);
            q = pending.contains(own) ? own : pending.get(0);
        }
        PoliticsState s = PoliticsState.of(game);
        s.agenda().putIfAbsent(agendaKey(body.id(), exec.id(), season, slot), q.id());
        List<String> votes = new ArrayList<>();
        for (String name : ExecSeat.members(game, data, body, exec, today, rng)) {
            double d = rng.fork("pol:" + body.id() + ":" + exec.id() + ":motion:" + season + ":" + q.id() + ":" + name)
                    .nextDouble();
            votes.add(d < P_ABSTAIN ? ABSTAIN : d < (1 + P_ABSTAIN) / 2 ? YES : NO);
        }
        String aiCast = president == null || CAST_PLAYER.equals(president) ? ""
                : Counsel.follow(game, body.id(), president, q.id(), season, rng,
                        rng.fork("pol:" + body.id() + ":" + exec.id() + ":cast:" + season + ":" + q.id()).nextBoolean())
                                ? YES : NO; // ASM-16: his advisor's advice, by the man's skill
        s.motions().put(motionKey(body.id(), exec.id(), season, q.id()),
                today + "|" + String.join(",", votes) + "|" + aiCast + "|" + slot);
        if (member) {
            Message m = seat.questionLetter(game, today, messages, data, ExecSeat.QUESTIONS.indexOf(q));
            if (m != null) {
                sent.add(m);
            }
        }
        return sent;
    }

    // ------------------------------------------------------------------------------------------------ the vote

    /** the executive's decision: the majority of yes and no, a tie to the casting vote ({@code cast}, or no without one) */
    static String decide(int yes, int no, String cast) {
        if (yes != no) {
            return yes > no ? YES : NO;
        }
        return YES.equals(cast) ? YES : NO;
    }

    /** the outcome of a question as saved ({@code option|yes|no|abstain|caster}), or null */
    public static String[] outcome(SaveGame game, String bodyId, String execId, int season, String questionId) {
        String v = PoliticsState.read(game).outcomes().get(motionKey(bodyId, execId, season, questionId));
        return v == null ? null : v.split("\\|", -1);
    }

    /** the player-president's casting vote on a tied question; the day's step settles it (the outcome letter) */
    public static boolean cast(SaveGame game, LivingHistoryData data, String bodyId, String execId, int season,
            String questionId, String option) {
        String k = motionKey(bodyId, execId, season, questionId);
        PoliticsState s = PoliticsState.read(game);
        if (game == null || !(YES.equals(option) || NO.equals(option)) || !s.motions().containsKey(k)
                || s.outcomes().containsKey(k) || s.casts().containsKey(k)) {
            return false;
        }
        Body body = data == null ? null : data.body(bodyId);
        if (body == null || !holds(game, body)) {
            return false;
        }
        PoliticsState.of(game).casts().put(k, option);
        return true;
    }

    /** the casting letter's data "bodyId|execId|season|questionId", or null */
    public static String[] casting(Message letter) {
        return parts(letter, MSG_CASTING, 4);
    }

    /** the agenda letter's data "bodyId|execId|season|slot", or null */
    public static String[] agenda(Message letter) {
        return parts(letter, MSG_AGENDA, 4);
    }

    /** the vision letter's data "bodyId|officeId", or null */
    public static String[] vision(Message letter) {
        return parts(letter, MSG_VISION, 2);
    }

    /** the invite letter's data "bodyId|officeId|electionDay", or null */
    public static String[] invite(Message letter) {
        return parts(letter, MSG_INVITE, 3);
    }

    private static String[] parts(Message letter, String type, int n) {
        if (letter == null || !type.equals(letter.getMessageType()) || !(letter.getActionData() instanceof String s)) {
            return null;
        }
        String[] p = s.split("\\|");
        return p.length == n ? p : null;
    }

    /**
     * Settles a put question once every vote is in: a seated player's (his answer, or abstain after the reply days),
     * then a tie goes to the president's casting vote (the player's letter, an AI president's drawn cast). The
     * player's casting vote moves the judged values as an answer does. Returns true when settled.
     */
    static boolean settle(SaveGame game, LivingHistoryData data, Body body, String execId, int season,
            String questionId, LocalDate today, MessageManager messages, List<Message> sent) {
        String k = motionKey(body.id(), execId, season, questionId);
        PoliticsState s = PoliticsState.read(game);
        String motion = s.motions().get(k);
        if (motion == null || s.outcomes().containsKey(k)) {
            return false;
        }
        String[] m = motion.split("\\|", -1);
        LocalDate put = LocalDate.parse(m[0]);
        Office exec = null;
        for (Office o : body.offices()) {
            exec = o.id().equals(execId) ? o : exec;
        }
        if (exec == null) {
            return false;
        }
        Seat seat = ExecSeat.seat(body, exec);
        boolean member = seat.asked(game, season, questionId);
        String mine = member ? seat.answer(game, season, questionId) : null;
        boolean late = today != null && !today.isBefore(put.plusDays(REPLY_DAYS));
        if (member && mine == null && !late && seat.seated(game)) {
            return false; // his vote is still to come
        }
        int yes = 0;
        int no = 0;
        int abstain = 0;
        List<String> votes = new ArrayList<>(m[1].isEmpty() ? List.of() : List.of(m[1].split(",")));
        if (member) {
            votes.add(mine == null ? ABSTAIN : mine);
        }
        for (String v : votes) {
            yes += YES.equals(v) ? 1 : 0;
            no += NO.equals(v) ? 1 : 0;
            abstain += ABSTAIN.equals(v) ? 1 : 0;
        }
        String caster = yes == no ? CAST_NONE : CAST_MAJORITY;
        String castVote = null;
        if (yes == no) {
            if (holds(game, body)) {
                castVote = s.casts().get(k);
                if (castVote == null) {
                    String sentKey = "casting/" + k;
                    if (!s.sent().containsKey(sentKey)) {
                        PoliticsState.of(game).sent().put(sentKey, String.valueOf(today));
                        Message letter = castingLetter(body, execId, season, questionId, yes, no, abstain, today);
                        deliver(messages, letter);
                        sent.add(letter);
                        return false;
                    }
                    LocalDate asked = LocalDate.parse(s.sent().get(sentKey));
                    if (today == null || today.isBefore(asked.plusDays(REPLY_DAYS))) {
                        return false;
                    }
                } else {
                    caster = CAST_PLAYER;
                }
            } else if (!m[2].isEmpty()) {
                castVote = m[2];
                caster = CAST_AI;
            }
        }
        String result = decide(yes, no, castVote);
        PoliticsState.of(game).outcomes().put(k, result + "|" + yes + "|" + no + "|" + abstain + "|" + caster);
        if (CAST_PLAYER.equals(caster)) {
            Question q = seat.question(questionId);
            for (Committee.Option o : q.options()) {
                if (o.id().equals(castVote)) {
                    Committee.Index[] idx = Committee.Index.values();
                    for (int i = 0; i < idx.length; i++) {
                        Committee.move(game, idx[i], o.moves()[i]);
                    }
                }
            }
        }
        String chair = president(game, data, body, today == null ? put : today, null);
        if (chair != null) { // ASM-14: the chair's decision is judged against his stated vision (D31: an AI chair too)
            Mandate.Judgement j = Mandate.decide(game, body.id(), chair, season, questionId, questionId + "." + result,
                    today == null ? put : today);
            if (j != null && CAST_PLAYER.equals(chair)) {
                sent.add(Mandate.reaction(body, j, today == null ? put : today, messages));
            }
        }
        if (member || holds(game, body)) {
            Message letter = outcomeLetter(game, data, body, questionId, result, yes, no, abstain, caster,
                    today == null ? put : today);
            deliver(messages, letter);
            sent.add(letter);
        }
        return true;
    }

    // ------------------------------------------------------------------------------------------------ the day

    /** the daily hook with the loaded bodies */
    public static List<Message> daily(SaveGame game, LocalDate today, RandomSource rng, MessageManager messages) {
        return daily(game, today, rng, messages, Meetings.data());
    }

    /**
     * Each authority of the player's country with an executive and a chair: the invitation to stand for the chair
     * fourteen days before its election (to a member of the executive), the agenda letter a week before each meeting
     * while he holds the chair, and the settling of the questions put (casting letters on ties). Returns the letters.
     */
    public static List<Message> daily(SaveGame game, LocalDate today, RandomSource rng, MessageManager messages,
            LivingHistoryData data) {
        List<Message> sent = new ArrayList<>();
        if (!Committee.active(game) || today == null || rng == null || data == null || game.getCurrentClub() == null
                || game.getPolitics() == null && !anyExecSeat(game, data, today)) {
            return sent;
        }
        String playerCountry = game.getCurrentClub().getCountry() != null
                ? game.getCurrentClub().getCountry().getDataId() : null;
        for (Body body : data.bodies()) {
            Office exec = body.alive(today) ? ExecSeat.officeOf(body) : null;
            Office pres = exec == null ? null : officeOf(body);
            if (pres == null || !AuthorityOverview.officesInCountry(data, playerCountry, body.id(), today)) {
                continue;
            }
            boolean chair = holds(game, body.id(), pres.id());
            if (chair || president(game, data, body, today, rng) != null) { // ASM-15: the advisors hire and are paid
                Advisors.daily(game, data, body, chair, today, rng);
                sent.addAll(Exposure.daily(game, data, body, pres, chair, today, rng, messages)); // ASM-22
            }
            if (chair || ExecSeat.seated(game, body, exec)) {
                sent.addAll(ClubAsks.daily(game, data, body, exec, today, rng, messages)); // POL67-04
            }
            if (!chair && ExecSeat.seated(game, body, exec)) {
                LocalDate election = nextElection(game, data, body, pres, today, rng);
                String sentKey = "invite/" + candidacyKey(body.id(), pres.id(), String.valueOf(election));
                if (election != null && today.plusDays(LETTER_DAYS).equals(election)
                        && !decided(game, body.id(), pres.id(), election.toString())
                        && !PoliticsState.read(game).sent().containsKey(sentKey)) {
                    PoliticsState.of(game).sent().put(sentKey, today.toString());
                    sent.add(inviteLetter(game, data, body, pres, election, today, rng, messages));
                }
            }
            if (chair) {
                String took = PoliticsState.read(game).presidencies().get(key(body.id(), pres.id()));
                String visionKey = "vision/" + body.id() + "/" + took;
                if (took != null && !VisionQuiz.questions().isEmpty()
                        && !PoliticsState.read(game).sent().containsKey(visionKey)) {
                    PoliticsState.of(game).sent().put(visionKey, today.toString());
                    VisionQuiz.reset(game, body.id());
                    sent.add(visionLetter(body, pres, today, messages));
                }
                LocalDate meetingDay = today.plusDays(AGENDA_DAYS);
                int slot = slotOn(meetingDay);
                int season = Committee.season(meetingDay);
                String sentKey = "agenda/" + agendaKey(body.id(), exec.id(), season, slot);
                if (slot >= 0 && !pending(game, body.id(), exec.id(), season).isEmpty()
                        && !PoliticsState.read(game).sent().containsKey(sentKey)) {
                    PoliticsState.of(game).sent().put(sentKey, today.toString());
                    sent.add(agendaLetter(game, body, exec, season, slot, meetingDay, today, messages));
                }
            }
            String prefix = body.id() + "/" + exec.id() + "/";
            for (String k : new ArrayList<>(PoliticsState.read(game).motions().keySet())) {
                if (k.startsWith(prefix) && !PoliticsState.read(game).outcomes().containsKey(k)) {
                    String[] p = k.substring(prefix.length()).split("/");
                    settle(game, data, body, exec.id(), Integer.parseInt(p[0]), p[1], today, messages, sent);
                }
            }
        }
        return sent;
    }

    private static boolean anyExecSeat(SaveGame game, LivingHistoryData data, LocalDate today) {
        for (Body body : data.bodies()) {
            Office exec = body.alive(today) ? ExecSeat.officeOf(body) : null;
            if (exec != null && ExecSeat.seated(game, body, exec)) {
                return true;
            }
        }
        return false;
    }

    // ------------------------------------------------------------------------------------------------ letters

    public static boolean owns(Message letter) {
        return letter != null && (MSG_INVITE.equals(letter.getMessageType()) || MSG_VISION.equals(letter.getMessageType()) || MSG_AGENDA.equals(letter.getMessageType())
                || MSG_CASTING.equals(letter.getMessageType()));
    }

    /** true once a letter of this kind needs nothing more (ReplyMarks) */
    public static boolean answered(SaveGame game, Message letter) {
        String[] p = invite(letter);
        if (p != null) {
            return decided(game, p[0], p[1], p[2]);
        }
        String[] a = agenda(letter);
        if (a != null) {
            try {
                int season = Integer.parseInt(a[2]);
                int slot = Integer.parseInt(a[3]);
                return agendaChoice(game, a[0], a[1], season, slot) != null
                        || PoliticsState.read(game).motions().keySet().stream()
                                .anyMatch(k -> k.startsWith(a[0] + "/" + a[1] + "/" + season + "/")
                                        && PoliticsState.read(game).motions().get(k).endsWith("|" + slot));
            } catch (NumberFormatException ex) {
                return true;
            }
        }
        p = vision(letter);
        if (p != null) {
            return VisionQuiz.complete(game, p[0]);
        }
        p = casting(letter);
        if (p != null) {
            String k = String.join("/", p);
            return PoliticsState.read(game).casts().containsKey(k) || PoliticsState.read(game).outcomes().containsKey(k);
        }
        return true;
    }

    private static Message inviteLetter(SaveGame game, LivingHistoryData data, Body body, Office office,
            LocalDate election, LocalDate today, RandomSource rng, MessageManager messages) {
        StringBuilder text = new StringBuilder(LanguageModLoader.format("pres_invite_text", Bodies.nameOf(data, body, today),
                GameFormat.mediumDate(election)));
        String why = mayStand(game, data, body, office);
        if (why != null) {
            text.append("\n\n").append(why);
        }
        OfficeHolders.Forecast f = OfficeHolders.forecast(game, data, body, office, today, rng);
        if (f != null) {
            for (BlocVote.Stance s : f.stances()) {
                text.append("\n").append(BlocVote.forecastText(s, f.options(), Lobby.knowledge(game, s.group().id())));
            }
        }
        Message m = letter(MSG_INVITE, body.id(), LanguageModLoader.format("pres_invite_title", Bodies.nameOf(data, body, today)),
                text.toString(), body.id() + "|" + office.id() + "|" + election, today);
        ReplyMarks.mark(m, election.minusDays(1));
        deliver(messages, m);
        return m;
    }

    private static Message visionLetter(Body body, Office office, LocalDate today, MessageManager messages) {
        Message m = letter(MSG_VISION, body.id(), LanguageModLoader.format("vision_letter_title", Bodies.nameOf(body, today)),
                LanguageModLoader.format("vision_letter_text", Bodies.nameOf(body, today)), body.id() + "|" + office.id(), today);
        ReplyMarks.mark(m, today.plusDays(REPLY_DAYS));
        deliver(messages, m);
        return m;
    }

    private static Message agendaLetter(SaveGame game, Body body, Office exec, int season, int slot,
            LocalDate meetingDay, LocalDate today, MessageManager messages) {
        StringBuilder text = new StringBuilder(LanguageModLoader.format("pres_agenda_text", Bodies.nameOf(body, today),
                GameFormat.mediumDate(meetingDay)));
        for (Question q : pending(game, body.id(), exec.id(), season)) {
            text.append("\n- ").append(LanguageModLoader.getValue(ExecSeat.PREFIX + "_q_" + q.id() + "_title"));
        }
        Message m = letter(MSG_AGENDA, body.id(), LanguageModLoader.format("pres_agenda_title", Bodies.nameOf(body, today)),
                text.toString(), body.id() + "|" + exec.id() + "|" + season + "|" + slot, today);
        ReplyMarks.mark(m, meetingDay.minusDays(1));
        deliver(messages, m);
        return m;
    }

    private static Message castingLetter(Body body, String execId, int season, String questionId, int yes, int no,
            int abstain, LocalDate today) {
        String text = LanguageModLoader.format("pres_casting_text", Bodies.nameOf(body, today),
                LanguageModLoader.getValue(ExecSeat.PREFIX + "_q_" + questionId + "_title"), yes, no, abstain);
        Message m = letter(MSG_CASTING, body.id(), LanguageModLoader.format("pres_casting_title", Bodies.nameOf(body, today)), text,
                body.id() + "|" + execId + "|" + season + "|" + questionId, today);
        ReplyMarks.mark(m, today.plusDays(REPLY_DAYS));
        return m;
    }

    private static Message outcomeLetter(SaveGame game, LivingHistoryData data, Body body, String questionId, String result, int yes, int no, int abstain,
            String caster, LocalDate today) {
        StringBuilder text = new StringBuilder(LanguageModLoader.format(PREFIX + "_outcome_" + result,
                LanguageModLoader.getValue(ExecSeat.PREFIX + "_q_" + questionId + "_title"), yes, no, abstain));
        text.append("\n\n").append(LanguageModLoader.getValue(PREFIX + "_outcome_cast_" + caster));
        String vision = VisionQuiz.line(game, data, body, today);
        if (vision != null) {
            text.append("\n\n").append(vision);
        }
        return letter(MSG_OUTCOME, body.id(), LanguageModLoader.format("pres_outcome_title", Bodies.nameOf(data, body, today)),
                text.toString(), questionId, today);
    }

    private static void deliver(MessageManager messages, Message m) {
        if (messages != null) {
            messages.deliverMessage(m);
        }
    }

    static Message letter(String type, String bodyId, String title, String text, String data, LocalDate today) {
        Message m = new Message();
        m.setCategory(MessageCategory.AUTHORITY);
        m.setMessageType(type);
        m.setSender(bodyId);
        m.setPriority(MessagePriority.NORMAL);
        m.setTitle(title);
        m.setPlainTextMessage(text);
        m.setMessageTime(today.atStartOfDay());
        m.setActionData(data);
        m.setIsRead(false);
        m.setIsDeleted(false);
        return m;
    }
}
