package com.rndmodgames.futtoboru.engine.era;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.ToIntFunction;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.engine.club.ClubStature;
import com.rndmodgames.futtoboru.engine.era.Committee.Asked;
import com.rndmodgames.futtoboru.engine.era.Committee.Candidate;
import com.rndmodgames.futtoboru.engine.era.Committee.Index;
import com.rndmodgames.futtoboru.engine.era.Committee.Option;
import com.rndmodgames.futtoboru.engine.era.Committee.Question;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData.Body;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * GB-2/GB-3 (GOVERNING_BODIES 4.1, D64): one elected seat of the governing-body career, shared by the League management
 * committee ({@link Committee#LEAGUE}) and the Football Association council ({@link Council#FA}). A seat is a body, an
 * office, the delegate-book key prefix, the bundle prefix, the Standing that earns the invitation (which may hang on the
 * man's other rungs), the seats, the AI line and the season's questions. The invitation fourteen days before the body's
 * annual meeting, the election there (Standing + club record; AI secretaries stand by club stature, D31), the office
 * cap ({@link Committee#mayTake}, D64-7), the drop of one rung on a defeat or three low seasons (D64-6), and the
 * questions as letters whose answers move the five judged values are the same for every seat. Questions are matters of
 * the body, not dated laws, so they count in every setting; in Historical the seat's votes on dated laws stay
 * ceremonial (D63-1). Sandbox has no seats. No draws.
 */
public final class Seat {

    /** Body id (era/bodies.json), office id, delegate-book key prefix, bundle and message-type prefix. */
    private final String bodyId;
    private final String officeId;
    private final String prefix;
    private final String questionKey;
    /** The Standing that earns the invitation for this man (it may hang on his other rungs). */
    private final ToIntFunction<SaveGame> bar;
    private final int defaultSeats;
    private final double aiLine;
    private final List<Question> questions;

    /**
     * @param prefix      the delegate-book prefix of the election keys and the bundle/message prefix ("committee")
     * @param questionKey the delegate-book prefix of the question and answer keys ("" for GB-2's saved keys)
     */
    Seat(String bodyId, String officeId, String prefix, String questionKey, ToIntFunction<SaveGame> bar,
            int defaultSeats, double aiLine, List<Question> questions) {
        this.bodyId = bodyId;
        this.officeId = officeId;
        this.prefix = prefix;
        this.questionKey = questionKey;
        this.bar = bar;
        this.defaultSeats = defaultSeats;
        this.aiLine = aiLine;
        this.questions = questions;
    }

    public String bodyId() {
        return bodyId;
    }

    public String officeId() {
        return officeId;
    }

    /** The bundle prefix of this seat's letters ("committee", "council"). */
    public String prefix() {
        return prefix;
    }

    public List<Question> questions() {
        return questions;
    }

    public String msgInvite() {
        return prefix.toUpperCase(Locale.ROOT) + "_INVITE";
    }

    public String msgResult() {
        return prefix.toUpperCase(Locale.ROOT) + "_RESULT";
    }

    public String msgQuestion() {
        return prefix.toUpperCase(Locale.ROOT) + "_QUESTION";
    }

    /** The Standing that earns this man the invitation now. */
    public int bar(SaveGame game) {
        return bar.applyAsInt(game);
    }

    /** The bundle key of an answer's label. */
    public String labelKey(String questionId, Option o) {
        return prefix + "_q_" + questionId + "_" + o.id();
    }

    // ------------------------------------------------------------------------------------------------ the seat

    public boolean seated(SaveGame game) {
        return Committee.since(game, bodyId, officeId) != null;
    }

    public Integer since(SaveGame game) {
        return Committee.since(game, bodyId, officeId);
    }

    private void take(SaveGame game, int season) {
        game.getDelegateBook().put(Committee.officeKey(bodyId, officeId), String.valueOf(season));
    }

    /** Drops the seat: one rung down; Standing stays (D64-6). */
    void drop(SaveGame game, int year, String why) {
        game.getDelegateBook().remove(Committee.officeKey(bodyId, officeId));
        game.getDelegateBook().put(prefix + " " + year + " dropped", why);
        game.getDelegateBook().remove(prefix + " low");
    }

    Body body(LivingHistoryData data) {
        return data == null ? null : data.body(bodyId);
    }

    int seats(Body body) {
        for (LivingHistoryData.Office o : body.offices()) {
            if (officeId.equals(o.id()) && o.seats() > 0) {
                return o.seats();
            }
        }
        return defaultSeats;
    }

    // ------------------------------------------------------------------------------------------------ the election

    public boolean standing(SaveGame game, int year) {
        return "yes".equals(game.getDelegateBook().get(prefix + " stand " + year));
    }

    public boolean stand(SaveGame game, int year, boolean yes) {
        if (game == null || game.getDelegateBook().containsKey(prefix + " stand " + year)) {
            return false;
        }
        game.getDelegateBook().put(prefix + " stand " + year, yes ? "yes" : "no");
        return true;
    }

    public boolean answeredInvite(SaveGame game, int year) {
        return game.getDelegateBook().containsKey(prefix + " stand " + year);
    }

    /**
     * The candidates at the meeting of {@code year}, best first: every member club's AI secretary whose club stature
     * reaches the AI line, and the player when he answered yes or sits already (he stands again each year).
     */
    public List<Candidate> candidates(SaveGame game, LivingHistoryData data, int year) {
        List<Candidate> out = new ArrayList<>();
        Body body = body(data);
        if (body == null || !Committee.active(game) || !body.meets()) {
            return out;
        }
        LocalDate meeting = body.meeting(year);
        Map<Long, Stances.ClubState> states = Stances.states(game, meeting);
        Club mine = game.getCurrentClub();
        for (Club c : Meetings.clubsOf(game, body, meeting)) {
            boolean player = mine != null && mine.getId() != null && mine.getId().equals(c.getId());
            double rec = Committee.record(states.get(c.getId()));
            int st;
            if (player) {
                if (!standing(game, year) && !seated(game)) {
                    continue;
                }
                st = Delegate.standing(game).points();
            } else {
                double stature = ClubStature.points(c);
                if (stature < aiLine) {
                    continue;
                }
                st = (int) Math.round(stature);
            }
            double score = Committee.W_STANDING * st / 100.0 + Committee.W_RECORD * rec;
            out.add(new Candidate("club:" + c.getId(), c, player, st, rec, score));
        }
        out.sort(Comparator.comparingDouble(Candidate::score).reversed().thenComparing(Candidate::id));
        return out;
    }

    /**
     * Holds the election at the meeting of {@code year}: the low-values rule first, then the best seats sit.
     *
     * @return the player's result ("elected", "re-elected", "defeated", "dropped") or null when he did not stand
     */
    public String elect(SaveGame game, LivingHistoryData data, int year) {
        Body body = body(data);
        if (body == null || !Committee.active(game) || game.getDelegateBook().containsKey(prefix + " " + year)) {
            return null;
        }
        boolean sat = seated(game);
        if (sat) {
            int low = Committee.allLow(game)
                    ? Integer.parseInt(game.getDelegateBook().getOrDefault(prefix + " low", "0")) + 1
                    : 0;
            if (low >= Committee.LOW_SEASONS) {
                drop(game, year, "low");
                game.getDelegateBook().put(prefix + " " + year + " player", "dropped");
                sat = false;
            } else {
                game.getDelegateBook().put(prefix + " low", String.valueOf(low));
            }
        }
        List<Candidate> cands = candidates(game, data, year);
        int n = Math.min(seats(body), cands.size());
        StringBuilder ids = new StringBuilder();
        boolean playerStood = false;
        boolean playerWon = false;
        for (int i = 0; i < cands.size(); i++) {
            Candidate c = cands.get(i);
            if (i < n) {
                ids.append(ids.length() == 0 ? "" : ",").append(c.club().getId());
            }
            if (c.player()) {
                playerStood = true;
                playerWon = i < n;
            }
        }
        game.getDelegateBook().put(prefix + " " + year, ids.toString());
        if (!playerStood) {
            return game.getDelegateBook().get(prefix + " " + year + " player");
        }
        String result;
        if (playerWon && !Committee.mayTake(game, bodyId) && !sat) {
            result = "defeated"; // the cap: no third office, no second on the same route
        } else if (playerWon) {
            result = sat ? "re-elected" : "elected";
            if (!sat) {
                take(game, year);
                Delegate.adjust(game, Committee.ELECTED);
            }
        } else {
            result = "defeated";
            if (sat) {
                drop(game, year, "defeated");
            }
        }
        game.getDelegateBook().put(prefix + " " + year + " player", result);
        return result;
    }

    public List<Long> members(SaveGame game, int year) {
        List<Long> out = new ArrayList<>();
        String v = game == null ? null : game.getDelegateBook().get(prefix + " " + year);
        if (v == null || v.isEmpty()) {
            return out;
        }
        for (String s : v.split(",")) {
            out.add(Long.valueOf(s.trim()));
        }
        return out;
    }

    public int lastElection(SaveGame game, int year) {
        for (int y = year; y > year - 5; y--) {
            if (game.getDelegateBook().containsKey(prefix + " " + y)) {
                return y;
            }
        }
        return 0;
    }

    // ------------------------------------------------------------------------------------------------ questions

    public Question question(String id) {
        for (Question q : questions) {
            if (q.id().equals(id)) {
                return q;
            }
        }
        return null;
    }

    /** The club a question concerns: one of the other member clubs, the same for a season (no draw). */
    Club subject(SaveGame game, LivingHistoryData data, int season, int qIndex) {
        Body body = body(data);
        if (body == null) {
            return null;
        }
        Club mine = game.getCurrentClub();
        List<Club> clubs = new ArrayList<>();
        for (Club c : Meetings.clubsOf(game, body, com.rndmodgames.futtoboru.engine.contracts.SeasonWindow.leagueMonthsStart(season))) {
            if (mine == null || !c.getId().equals(mine.getId())) {
                clubs.add(c);
            }
        }
        if (clubs.isEmpty()) {
            return null;
        }
        clubs.sort(Comparator.comparing(Club::getId));
        return clubs.get(Math.floorMod(season * 7 + qIndex * 3, clubs.size()));
    }

    public String answer(SaveGame game, int season, String questionId) {
        return game.getDelegateBook().get(questionKey + "answer " + season + " " + questionId);
    }

    /** Answers a question once: the answer's moves land on the judged values at once. */
    public boolean answer(SaveGame game, int season, String questionId, String optionId) {
        Question q = question(questionId);
        if (game == null || q == null || answer(game, season, questionId) != null || !seated(game)) {
            return false;
        }
        for (Option o : q.options()) {
            if (o.id().equals(optionId)) {
                game.getDelegateBook().put(questionKey + "answer " + season + " " + questionId, optionId);
                Index[] idx = Index.values();
                for (int i = 0; i < idx.length; i++) {
                    Committee.move(game, idx[i], o.moves()[i]);
                }
                return true;
            }
        }
        return false;
    }

    /** The question a letter carries (action data "questionId|season|clubId"), or null. */
    public Asked ofLetter(SaveGame game, Message letter) {
        if (game == null || letter == null || !msgQuestion().equals(letter.getMessageType())
                || !(letter.getActionData() instanceof String s)) {
            return null;
        }
        String[] p = s.split("\\|");
        if (p.length < 3 || question(p[0]) == null) {
            return null;
        }
        try {
            Club club = null;
            long id = Long.parseLong(p[2]);
            for (Club c : game.getAllClubs()) {
                if (c != null && c.getId() != null && c.getId() == id) {
                    club = c;
                    break;
                }
            }
            return new Asked(question(p[0]), Integer.parseInt(p[1]), club);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    public Integer inviteYear(Message letter) {
        if (letter == null || !msgInvite().equals(letter.getMessageType())
                || !(letter.getActionData() instanceof String s)) {
            return null;
        }
        try {
            return Integer.valueOf(s);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    /** True when the letter is this seat's invitation or question. */
    public boolean owns(Message letter) {
        return letter != null && (msgInvite().equals(letter.getMessageType())
                || msgQuestion().equals(letter.getMessageType()));
    }

    /** True once a letter of this seat needs nothing more (ReplyMarks). */
    public boolean answered(SaveGame game, Message letter) {
        Integer y = inviteYear(letter);
        if (y != null) {
            return answeredInvite(game, y);
        }
        Asked a = ofLetter(game, letter);
        return a == null || answer(game, a.season(), a.question().id()) != null || !seated(game);
    }

    // ------------------------------------------------------------------------------------------------ the day

    /**
     * The invitation fourteen days before the meeting, the election on the day (with its result letter), and the
     * questions on their days while he sits. Returns the letters sent.
     */
    public List<Message> daily(SaveGame game, LocalDate today, MessageManager messages, LivingHistoryData data) {
        List<Message> sent = new ArrayList<>();
        Body body = body(data);
        if (!Committee.active(game) || today == null || game.getCurrentClub() == null || body == null
                || !body.meets()) {
            return sent;
        }
        LocalDate ahead = today.plusDays(Committee.LETTER_DAYS);
        int year = ahead.getYear();
        if (ahead.equals(body.meeting(year)) && !seated(game) && Committee.mayTake(game, bodyId)
                && Delegate.standing(game).points() >= bar(game) && Delegate.seatClub(game, body, ahead) != null
                && !game.getDelegateBook().containsKey(prefix + " invite " + year)) {
            game.getDelegateBook().put(prefix + " invite " + year, "sent");
            Message m = letter(msgInvite(), LanguageModLoader.format(prefix + "_invite_title", Bodies.nameOf(data, body, today)),
                    LanguageModLoader.format(prefix + "_invite_text", Bodies.nameOf(data, body, today), GameFormat.mediumDate(ahead),
                            bar(game)),
                    String.valueOf(year), today);
            ReplyMarks.mark(m, ahead.minusDays(1));
            deliver(messages, m, sent);
        }
        if (today.equals(body.meeting(today.getYear())) && !today.isBefore(body.from())) {
            String result = elect(game, data, today.getYear());
            if (result != null) {
                deliver(messages, letter(msgResult(), LanguageModLoader.format(prefix + "_result_title", Bodies.nameOf(data, body, today)),
                        LanguageModLoader.format(prefix + "_result_" + result.replace('-', '_'), Bodies.nameOf(data, body, today)),
                        String.valueOf(today.getYear()), today), sent);
            }
        }
        sent.addAll(questionLetters(game, today, messages, data));
        return sent;
    }

    /** ASM-09: the season's questions on their days while he sits (no meeting date needed); returns the letters sent. */
    public List<Message> questionLetters(SaveGame game, LocalDate today, MessageManager messages, LivingHistoryData data) {
        List<Message> sent = new ArrayList<>();
        if (game == null || today == null || !seated(game)) {
            return sent;
        }
        Body body = body(data);
        if (body == null) {
            return sent;
        }
        for (int i = 0; i < questions.size(); i++) {
            Question q = questions.get(i);
            if (today.getMonthValue() == q.month() && today.getDayOfMonth() == q.day()
                    && Blocs.questionOpen(bodyId, q.id(), today.getYear())) {
                Message m = questionLetter(game, today, messages, data, i);
                if (m != null) {
                    sent.add(m);
                }
            }
        }
        return sent;
    }

    /** ASM-10: true once question {@code questionId} of {@code season} went out to the seat */
    public boolean asked(SaveGame game, int season, String questionId) {
        return game != null && game.getDelegateBook().containsKey(questionKey + "question " + season + " " + questionId);
    }

    /**
     * ASM-10: the letter of question {@code index} today (the president's agenda may put it on any meeting day), once a
     * season while he sits; null when it went out already or no club is its subject.
     */
    public Message questionLetter(SaveGame game, LocalDate today, MessageManager messages, LivingHistoryData data,
            int index) {
        if (game == null || today == null || !seated(game) || index < 0 || index >= questions.size()) {
            return null;
        }
        int season = Committee.season(today);
        Question q = questions.get(index);
        if (asked(game, season, q.id()) || !Blocs.questionOpen(bodyId, q.id(), today.getYear())) {
            return null;
        }
        Club club = subject(game, data, season, index);
        if (club == null) {
            return null;
        }
        game.getDelegateBook().put(questionKey + "question " + season + " " + q.id(), "sent");
        String p = prefix + "_q_" + q.id();
        Message m = letter(msgQuestion(), LanguageModLoader.getValue(p + "_title"),
                LanguageModLoader.format(p + "_text", club.getName()) + "\n\n"
                        + LanguageModLoader.getValue(prefix
                                + (Delegate.ceremonial(game) ? "_q_ask_historical" : "_q_ask")),
                q.id() + "|" + season + "|" + club.getId(), today);
        ReplyMarks.mark(m, today.plusDays(Committee.REPLY_DAYS));
        if (messages != null) {
            messages.deliverMessage(m);
        }
        return m;
    }

    private static void deliver(MessageManager messages, Message m, List<Message> sent) {
        if (messages != null) {
            messages.deliverMessage(m);
        }
        sent.add(m);
    }

    private Message letter(String type, String title, String text, String data, LocalDate today) {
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
