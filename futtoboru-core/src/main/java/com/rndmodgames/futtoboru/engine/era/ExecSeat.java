package com.rndmodgames.futtoboru.engine.era;

import static com.rndmodgames.futtoboru.engine.era.Committee.opt;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.engine.committee.ComisionElections;
import com.rndmodgames.futtoboru.engine.era.Committee.Question;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData.Body;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData.Office;
import com.rndmodgames.futtoboru.system.generators.NameGenerator;
import com.rndmodgames.futtoboru.tables.authority.AuthorityOverview;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * ASM-09 (D89, AUTHORITY_POLITICS rung R3, D80, D31): an executive seat on an authority (a league's management
 * committee, an association's executive). Any office of dated data with several seats, a bloc electorate and a term is
 * one; no body, country or year is named here. The player is invited fourteen days before an election, stands (ASM-06's
 * lobby and ASM-07's promises have moved the groups' trust and favours under the body's id), and the weighted bloc vote
 * of ASM-05 ({@link BlocVote}) fills the seats best-voted first. AI office-holders are generated people (the body
 * country's name pool, seeded), never named from life. {@link #mayHoldWith} decides which other posts he may keep (the
 * club presidency, another authority's office) from the office's dated {@code mayHoldWith}, and says why on a refusal.
 * Once seated the body's questions reach him as letters through {@link Seat} (yes, no or abstain, each with its moves).
 * Placeholder numbers (D30); every draw is a fork of the caller's {@link RandomSource}.
 */
public final class ExecSeat {

    /** the bundle prefix of the seat's words (exec_stand, exec_result_elected...) */
    public static final String PREFIX = "exec";
    public static final String MSG_INVITE = "EXEC_INVITE";
    public static final String MSG_RESULT = "EXEC_RESULT";
    public static final String MSG_QUESTION = "EXEC_QUESTION";
    /** the post tokens {@link #mayHoldWith} reads for the club office he holds (the other tokens are office ids) */
    public static final String CLUB_BOARD = "club:board";
    public static final String CLUB_PRESIDENT = "club:president";

    /** Standing that earns the invitation (placeholder, D30) */
    static final int BAR = 45;
    /** challengers beside the sitting members (placeholder, D30) */
    static final int CHALLENGERS = 2;
    static final int LETTER_DAYS = 14;
    static final int REPLY_DAYS = 21;

    /** the body's questions of a season (placeholder moves, D30): safety, spectacle, solvency, fairness, standing */
    public static final List<Question> QUESTIONS = List.of(
            new Question("fixtures", 2, 10, List.of(
                    opt("yes", 0, 3, 1, -3, 1),
                    opt("no", 0, -1, 0, 3, 0),
                    opt("abstain", 0, 0, 0, 0, -1))),
            new Question("tv", 6, 15, List.of(
                    opt("yes", 0, 2, 5, -2, 0),
                    opt("no", 0, 0, -3, 2, 1),
                    opt("abstain", 0, 0, 0, 0, -1))),
            new Question("referees", 9, 20, List.of(
                    opt("yes", 0, 0, -2, 5, 1),
                    opt("no", 0, 0, 1, -3, 0),
                    opt("abstain", 0, 0, 0, 0, -1))),
            new Question("nationalside", 11, 10, List.of(
                    opt("yes", 0, 4, -3, 1, 2),
                    opt("no", 0, -2, 2, 0, -1),
                    opt("abstain", 0, 0, 0, 0, -1))),
            new Question("grants", 4, 18, List.of(
                    opt("yes", 0, 1, -3, 3, 1),
                    opt("no", 0, 0, 2, -2, 0),
                    opt("abstain", 0, 0, 0, 0, -1))));

    private ExecSeat() {
    }

    // ------------------------------------------------------------------------------------------------ the data

    /** the executive office of a body: several seats, a bloc electorate and a term (null when it has none) */
    public static Office officeOf(Body body) {
        if (body == null) {
            return null;
        }
        for (Office o : body.offices()) {
            if (o.seats() > 1 && !o.terms().isEmpty() && !o.electorate().isEmpty()
                    && o.electorate().stream().anyMatch(e -> e.voters().stream().anyMatch(v -> "bloc".equals(v.kind())))) {
                return o;
            }
        }
        return null;
    }

    /** the seat of an office: its questions as letters and the seat held in the delegate book */
    public static Seat seat(Body body, Office office) {
        String key = "exec " + body.id() + " " + office.id() + " ";
        return new Seat(body.id(), office.id(), PREFIX, key, g -> BAR, office.seats(), 0, QUESTIONS);
    }

    /** the seat a letter of this kind belongs to (its sender is the body), or null */
    public static Seat seatOf(LivingHistoryData data, Message letter) {
        if (data == null || !owns(letter) || letter.getSender() == null) {
            return null;
        }
        Body body = data.body(letter.getSender());
        Office o = officeOf(body);
        return o == null ? null : seat(body, o);
    }

    public static boolean owns(Message letter) {
        return letter != null && (MSG_INVITE.equals(letter.getMessageType())
                || MSG_QUESTION.equals(letter.getMessageType()));
    }

    /** true once a letter of this kind needs nothing more (ReplyMarks) */
    public static boolean answered(SaveGame game, Message letter) {
        return answered(game, Meetings.data(), letter);
    }

    static boolean answered(SaveGame game, LivingHistoryData data, Message letter) {
        if (MSG_INVITE.equals(letter.getMessageType())) {
            String[] p = invite(letter);
            return p == null || decided(game, p[0], p[1], p[2]);
        }
        Seat s = seatOf(data, letter);
        return s == null || s.answered(game, letter);
    }

    /** the invite letter's data "bodyId|officeId|electionDay", or null */
    public static String[] invite(Message letter) {
        if (letter == null || !(letter.getActionData() instanceof String s)) {
            return null;
        }
        String[] p = s.split("\\|");
        return p.length == 3 ? p : null;
    }

    // ------------------------------------------------------------------------------------------------ days

    /** the first election day strictly after the start of the term in force (term.from + k x years, k >= 1), on or after {@code today} */
    public static LocalDate nextElection(Office office, LocalDate today) {
        LivingHistoryData.Term t = office.termOn(today);
        if (t == null || t.from() == null || t.years() <= 0) {
            return null;
        }
        LocalDate start = OfficeHolders.termStart(t, today);
        return start.equals(today) && !start.equals(t.from()) ? start : start.plusYears(t.years());
    }

    public static boolean electionDay(Office office, LocalDate day) {
        LivingHistoryData.Term t = office.termOn(day);
        return t != null && t.from() != null && t.years() > 0 && !day.equals(t.from())
                && OfficeHolders.termStart(t, day).equals(day);
    }

    // ------------------------------------------------------------------------------------------------ the seat

    public static boolean seated(SaveGame game, Body body, Office office) {
        return seat(body, office).seated(game);
    }

    static String stateKey(String what, String bodyId, String officeId, String day) {
        return "exec/" + what + "/" + bodyId + "/" + officeId + (day == null ? "" : "/" + day);
    }

    /** he stood or declined this election */
    public static boolean decided(SaveGame game, String bodyId, String officeId, String day) {
        return game.getBlocs().containsKey(stateKey("stand", bodyId, officeId, day))
                || game.getBlocs().containsKey(stateKey("decline", bodyId, officeId, day));
    }

    public static boolean standing(SaveGame game, String bodyId, String officeId, String day) {
        return game.getBlocs().containsKey(stateKey("stand", bodyId, officeId, day));
    }

    public static boolean decline(SaveGame game, String bodyId, String officeId, String day) {
        if (game == null || decided(game, bodyId, officeId, day)) {
            return false;
        }
        game.getBlocs().put(stateKey("decline", bodyId, officeId, day), "yes");
        return true;
    }

    /**
     * The posts he holds beside the club job, as tokens: {@link #CLUB_BOARD} or {@link #CLUB_PRESIDENT} at his club's
     * election, and the id of every authority office he holds elsewhere.
     */
    static List<String> held(SaveGame game, String bodyId, String officeId) {
        return held(game, bodyId, officeId, null);
    }

    /** as {@link #held(SaveGame, String, String)}, leaving out {@code ignore} ("body:office") too; ASM-10 adds his presidencies */
    static List<String> held(SaveGame game, String bodyId, String officeId, String ignore) {
        List<String> out = new ArrayList<>();
        Club club = game.getCurrentClub();
        if (club != null && ComisionElections.votes(game, club)) {
            String h = ClubBoardElection.held(game, club);
            if (ClubBoardElection.BOARD.equals(h) && !CLUB_BOARD.equals(ignore)) {
                out.add(CLUB_BOARD);
            } else if (ClubBoardElection.PRESIDENT.equals(h) && !CLUB_PRESIDENT.equals(ignore)) {
                out.add(CLUB_PRESIDENT);
            }
        }
        for (String o : Committee.offices(game)) {
            String token = o.replace(' ', ':'); // "body:office", the form the data lists
            if (!o.equals(bodyId + " " + officeId) && !token.equals(ignore)) {
                out.add(token);
            }
        }
        for (String p : PoliticsState.read(game).presidencies().keySet()) { // ASM-10: "body/office"
            String token = p.replace('/', ':');
            if (!token.equals(bodyId + ":" + officeId) && !token.equals(ignore) && !out.contains(token)) {
                out.add(token);
            }
        }
        return out;
    }

    private static String postWord(String token) {
        return OfficeHolders.word("exec_post_", token.replace(':', '-'));
    }

    /** true when {@code list} (a dated {@code mayHoldWith}) names the post: "body:office", or an office of the same body */
    private static boolean listed(List<String> list, String ownBody, String token) {
        if (list.contains(token)) {
            return true;
        }
        int i = token.indexOf(':');
        return i > 0 && token.substring(0, i).equals(ownBody) && list.contains(token.substring(i + 1));
    }

    /**
     * The check of AUTHORITY_POLITICS 2 "two offices at once": he may take {@code office} only if every post he holds
     * is listed in its dated {@code mayHoldWith}, or lists this office in its own.
     *
     * @return null when he may, else the why line (the post that bars him)
     */
    public static String mayHoldWith(SaveGame game, LivingHistoryData data, Body body, Office office) {
        return mayHoldWith(game, data, body, office, null);
    }

    /** ASM-10: as {@link #mayHoldWith(SaveGame, LivingHistoryData, Body, Office)}, not counting {@code ignore} ("body:office") */
    static String mayHoldWith(SaveGame game, LivingHistoryData data, Body body, Office office, String ignore) {
        String mine = body.id() + ":" + office.id();
        for (String post : held(game, body.id(), office.id(), ignore)) {
            if (listed(office.mayHoldWith(), body.id(), post)) {
                continue;
            }
            boolean other = false;
            int i = post.indexOf(':');
            Body b = data == null || i <= 0 ? null : data.body(post.substring(0, i));
            if (b != null) {
                for (Office bo : b.offices()) {
                    other |= bo.id().equals(post.substring(i + 1)) && listed(bo.mayHoldWith(), b.id(), mine);
                }
            }
            if (!other) {
                return LanguageModLoader.format("exec_refuse", OfficeHolders.word("exec_post_", office.id()),
                        postWord(post));
            }
        }
        return null;
    }

    /**
     * ASMR-02: the club office (token) the player holds that alone bars him from {@code office}, so that resigning it
     * lets him stand; null when he holds none, or something else bars him too.
     */
    public static String resignableClubPost(SaveGame game, LivingHistoryData data, Body body, Office office) {
        for (String token : new String[] { CLUB_BOARD, CLUB_PRESIDENT }) {
            if (held(game, body.id(), office.id(), null).contains(token)
                    && mayHoldWith(game, data, body, office, token) == null) {
                return token;
            }
        }
        return null;
    }

    /** ASMR-02: why he must resign first, for the button's line: the statute forbids holding both */
    public static String resignWhy(String token, Body body, java.time.LocalDate day) {
        return LanguageModLoader.format("pres_resign_why", postWord(token), Bodies.nameOf(body, day));
    }

    /** the result of {@link #stand}: standing or the why of the refusal */
    public record Stood(boolean ok, String why) {
    }

    /** he puts his name down for the election of {@code day} with a platform on {@code focus} (a need); refusals say why */
    public static Stood stand(SaveGame game, LivingHistoryData data, Body body, Office office, String day,
            String focus) {
        if (game == null || body == null || office == null || !Needs.DIMS.contains(focus)) {
            return new Stood(false, LanguageModLoader.getValue("exec_cannot"));
        }
        if (decided(game, body.id(), office.id(), day) || seated(game, body, office)) {
            return new Stood(false, LanguageModLoader.getValue("exec_already"));
        }
        if (Delegate.standing(game).points() < BAR) {
            return new Stood(false, LanguageModLoader.format("exec_low_standing", BAR));
        }
        String why = mayHoldWith(game, data, body, office);
        if (why != null) {
            return new Stood(false, why);
        }
        game.getBlocs().put(stateKey("stand", body.id(), office.id(), day), focus);
        game.getBlocs().put(stateKey("focus", body.id(), office.id(), null), focus);
        return new Stood(true, null);
    }

    // ------------------------------------------------------------------------------------------------ the vote

    private static Country countryOf(LivingHistoryData data, Body body, LocalDate day) {
        String id = AuthorityOverview.countryOf(data, body, day, c -> DatabaseLoader.getInstance().getCountryByDataId(c));
        return id == null ? null : DatabaseLoader.getInstance().getCountryByDataId(id);
    }

    private static String nameOf(Country country, LocalDate day, RandomSource r) {
        String[] n = NameGenerator.generateName(country, day.getYear() - 50, r);
        return n[0] + " " + n[1];
    }

    /** the sitting AI members, generated once (the body's country names, seeded) */
    public static List<String> members(SaveGame game, LivingHistoryData data, Body body, Office office, LocalDate day,
            RandomSource rng) {
        String key = stateKey("members", body.id(), office.id(), null);
        String saved = game.getBlocs().get(key);
        if (saved == null) {
            Country country = countryOf(data, body, day);
            List<String> names = new ArrayList<>();
            int n = office.seats() - (seated(game, body, office) ? 1 : 0);
            for (int i = 0; i < n; i++) {
                names.add(nameOf(country, day, rng.fork("exec:members:" + body.id() + ":" + office.id() + ":" + i)));
            }
            saved = String.join("|", names);
            game.getBlocs().put(key, saved);
        }
        return saved.isEmpty() ? new ArrayList<>() : new ArrayList<>(List.of(saved.split("\\|")));
    }

    /** the platform he stands on by default: the need the voting groups weighted by size feel most (words in the letter) */
    public static String defaultFocus(SaveGame game, LivingHistoryData data, Body body, Office office, String day) {
        LocalDate d = LocalDate.parse(day);
        LivingHistoryData.Electorate e = office.electorateOn(d);
        if (e == null) {
            return Needs.DIMS.get(0);
        }
        String country = AuthorityOverview.countryOf(data, body, d, c -> DatabaseLoader.getInstance().getCountryByDataId(c));
        Map<String, Double> sum = new java.util.LinkedHashMap<>();
        for (BlocVote.Group g : BlocVote.groups(game, body.id(), country, e, d)) {
            if (g.votes()) {
                g.needs().forEach((k, v) -> sum.merge(k, v * g.weight(), Double::sum));
            }
        }
        String top = sum.isEmpty() ? null : Needs.top(sum);
        return top == null ? Needs.DIMS.get(0) : top;
    }

    private static String focusOf(SaveGame game, Body body, Office office, String day) {
        String f = game.getBlocs().get(stateKey("stand", body.id(), office.id(), day));
        if (f == null) {
            f = game.getBlocs().get(stateKey("focus", body.id(), office.id(), null));
        }
        return f == null ? Needs.DIMS.get(0) : f;
    }

    private static BlocVote.Option playerOption(String focus) {
        Map<String, Double> offer = new java.util.LinkedHashMap<>();
        for (String d : Needs.DIMS) {
            offer.put(d, d.equals(focus) ? ClubBoardElection.FOCUS_OFFER : ClubBoardElection.OTHER_OFFER);
        }
        return new BlocVote.Option("player", LanguageModLoader.getValue("exec_your_list"), offer,
                BlocVote.Backer.CHAIR);
    }

    /** the candidates: the sitting members, the challengers, and the player when he stands or sits */
    static List<BlocVote.Option> options(List<String> sitting, Country country, LocalDate day, RandomSource rng,
            String bodyId, String playerFocus) {
        List<BlocVote.Option> out = new ArrayList<>();
        for (String name : sitting) {
            out.add(new BlocVote.Option(name, name, BlocVote.offerOf(Needs.stance(rng, name, day)),
                    BlocVote.Backer.NEWCOMER));
        }
        for (int i = 0; i < CHALLENGERS; i++) {
            String name = nameOf(country, day, rng.fork("exec:challenger:" + bodyId + ":" + day + ":" + i));
            out.add(new BlocVote.Option(name, name, BlocVote.offerOf(Needs.stance(rng, name, day)),
                    BlocVote.Backer.NEWCOMER));
        }
        if (playerFocus != null) {
            out.add(playerOption(playerFocus));
        }
        return out;
    }

    /** the forecast per group for the next election, no draw (words + stars through {@link BlocVote#forecastText}) */
    public static List<String> forecast(SaveGame game, LivingHistoryData data, Body body, Office office, LocalDate day,
            RandomSource rng) {
        List<String> lines = new ArrayList<>();
        LocalDate election = nextElection(office, day);
        LivingHistoryData.Electorate e = election == null ? null : office.electorateOn(election);
        if (e == null) {
            return lines;
        }
        String country = AuthorityOverview.countryOf(data, body, election,
                c -> DatabaseLoader.getInstance().getCountryByDataId(c));
        List<BlocVote.Option> options = options(members(game, data, body, office, day, rng),
                countryOf(data, body, election), election, rng.fork("exec:forecast"), body.id(),
                focusOf(game, body, office, election.toString()));
        for (BlocVote.Stance s : Meetings.electorateForecast(game, body.id(), country, e, election, options)) {
            lines.add(BlocVote.forecastText(s, options, Lobby.knowledge(game, s.group().id())));
        }
        return lines;
    }

    /**
     * The election of {@code day}: the weighted bloc vote fills the seats best-voted first; the player is a candidate
     * when he stood or sits. Returns the player's result ("elected", "re-elected", "defeated") or null when he took no part.
     */
    public static String elect(SaveGame game, LivingHistoryData data, Body body, Office office, LocalDate day,
            RandomSource rng, MessageManager messages, List<Message> sent) {
        LivingHistoryData.Electorate e = office.electorateOn(day);
        if (game == null || e == null || e.voters().isEmpty()) {
            return null;
        }
        Seat seat = seat(body, office);
        boolean sat = seat.seated(game);
        String dayKey = day.toString();
        boolean stood = standing(game, body.id(), office.id(), dayKey);
        if (stood && !sat && mayHoldWith(game, data, body, office) != null) {
            stood = false; // a post taken since: his name comes off
        }
        boolean involved = sat || stood;
        List<String> sitting = members(game, data, body, office, day, rng);
        Country country = countryOf(data, body, day);
        List<BlocVote.Option> options = options(sitting, country, day, rng, body.id(),
                involved ? focusOf(game, body, office, dayKey) : null);
        String countryId = AuthorityOverview.countryOf(data, body, day,
                c -> DatabaseLoader.getInstance().getCountryByDataId(c));
        BlocVote.Result r = Meetings.electorateVote(game, body.id(), countryId, e, day, options,
                rng.fork("pol:" + body.id() + ":" + office.id() + ":exec:" + day));
        int seats = Math.min(office.seats(), options.size());
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < options.size(); i++) {
            order.add(i);
        }
        order.sort((a, b) -> Double.compare(r.tally()[b], r.tally()[a]) != 0
                ? Double.compare(r.tally()[b], r.tally()[a]) : Integer.compare(a, b));
        List<String> next = new ArrayList<>();
        boolean won = false;
        for (int i = 0; i < seats; i++) {
            BlocVote.Option o = options.get(order.get(i));
            if ("player".equals(o.id())) {
                won = true;
            } else {
                next.add(o.label());
            }
        }
        game.getBlocs().put(stateKey("members", body.id(), office.id(), null), String.join("|", next));
        game.getBlocs().remove(stateKey("stand", body.id(), office.id(), dayKey));
        if (!involved) {
            return null;
        }
        String result;
        if (won) {
            result = sat ? "re-elected" : "elected";
            if (!sat) {
                game.getDelegateBook().put(Committee.officeKey(body.id(), office.id()),
                        String.valueOf(Committee.season(day)));
                Delegate.adjust(game, Committee.ELECTED);
            }
        } else {
            result = "defeated";
            if (sat) {
                seat.drop(game, day.getYear(), "defeated");
            }
        }
        int playerIdx = options.size() - 1;
        BlocVote.Result mine = new BlocVote.Result(r.groups(), r.tally(), playerIdx);
        game.getBlocs().put(stateKey("last", body.id(), office.id(), null), BlocVote.encode(day, mine, options));
        Message letter = resultLetter(body, result, mine, options, day);
        deliver(messages, letter);
        sent.add(letter);
        return result;
    }

    private static Message resultLetter(Body body, String result, BlocVote.Result r, List<BlocVote.Option> options,
            LocalDate day) {
        BlocVote.Saved saved = BlocVote.decode(BlocVote.encode(day, r, options));
        StringBuilder text = new StringBuilder(
                LanguageModLoader.format(PREFIX + "_result_" + result.replace('-', '_'), Bodies.nameOf(body, day)));
        for (BlocVote.SavedGroup g : saved.groups()) {
            text.append("\n\n").append(BlocVote.whyText(g, saved.winner(), saved.day()));
        }
        return letter(MSG_RESULT, body.id(), LanguageModLoader.format("exec_result_title", Bodies.nameOf(body, day)),
                text.toString(), day.toString(), day);
    }

    // ------------------------------------------------------------------------------------------------ the day

    /** the daily hook with the loaded bodies */
    public static List<Message> daily(SaveGame game, LocalDate today, RandomSource rng, MessageManager messages) {
        return daily(game, today, rng, messages, Meetings.data());
    }

    /**
     * Each authority of the player's country with an executive seat: the invitation fourteen days before the election,
     * the election on its day (AI office-holders refilled by the vote, player or not, D31), and the questions on their
     * days while he sits. Returns the letters sent.
     */
    public static List<Message> daily(SaveGame game, LocalDate today, RandomSource rng, MessageManager messages,
            LivingHistoryData data) {
        List<Message> sent = new ArrayList<>();
        if (!Committee.active(game) || today == null || rng == null || data == null || game.getCurrentClub() == null) {
            return sent;
        }
        String playerCountry = game.getCurrentClub().getCountry() != null
                ? game.getCurrentClub().getCountry().getDataId() : null;
        for (Body body : data.bodies()) {
            Office office = body.alive(today) ? officeOf(body) : null;
            if (office == null || !AuthorityOverview.officesInCountry(data, playerCountry, body.id(), today)) {
                continue;
            }
            if (electionDay(office, today)) {
                elect(game, data, body, office, today, rng, messages, sent);
            }
            LocalDate ahead = today.plusDays(LETTER_DAYS);
            if (electionDay(office, ahead) && !seated(game, body, office) && !decided(game, body.id(), office.id(), ahead.toString())
                    && !Presidency.holds(game, body) // ASM-10: the president chairs the executive, he does not stand for it
                    && Delegate.standing(game).points() >= BAR
                    && !game.getBlocs().containsKey(stateKey("invite", body.id(), office.id(), ahead.toString()))) {
                game.getBlocs().put(stateKey("invite", body.id(), office.id(), ahead.toString()), "sent");
                sent.add(inviteLetter(game, data, body, office, ahead, today, rng, messages));
            }
            // ASM-10: the executive meets on the questions' days; the president (player or AI) sets the agenda
            sent.addAll(Presidency.meeting(game, data, body, office, today, rng, messages));
        }
        return sent;
    }

    private static Message inviteLetter(SaveGame game, LivingHistoryData data, Body body, Office office, LocalDate election,
            LocalDate today, RandomSource rng, MessageManager messages) {
        StringBuilder text = new StringBuilder(LanguageModLoader.format("exec_invite_text", Bodies.nameOf(data, body, today),
                GameFormat.mediumDate(election), BAR));
        String why = mayHoldWith(game, data, body, office);
        if (why != null) {
            text.append("\n\n").append(why);
        }
        for (String line : forecast(game, data, body, office, today, rng)) {
            text.append("\n").append(line);
        }
        Message m = letter(MSG_INVITE, body.id(), LanguageModLoader.format("exec_invite_title", Bodies.nameOf(data, body, today)),
                text.toString(), body.id() + "|" + office.id() + "|" + election, today);
        ReplyMarks.mark(m, election.minusDays(1));
        deliver(messages, m);
        return m;
    }

    private static void deliver(MessageManager messages, Message m) {
        if (messages != null) {
            messages.deliverMessage(m);
        }
    }

    private static Message letter(String type, String bodyId, String title, String text, String data, LocalDate today) {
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
