package com.rndmodgames.futtoboru.engine.season;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.ToDoubleFunction;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.engine.era.Delegate;
import com.rndmodgames.futtoboru.engine.finances.Money;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.CandidateSources;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * ELECT-92: the League expansion campaign of spring 1892. On 23 March 1892 a League meeting at Birmingham resolved in
 * principle to grow the top division and form a Second Division, largely from the Football Alliance; the clubs were
 * elected by ballot at the May annual meeting ({@link ReElectionManager#hold}, LG-1892b's two ballots). Between the
 * two, the clubs outside the League canvassed the members.
 * <ul>
 * <li><b>Opens</b> on {@link #RESOLUTION_DAY} 23 March of a year whose next season's era gives the League a Second
 * Division it does not have yet (the field comes from {@link ReElectionManager#campaignField}), so a mod that moves
 * the split moves the campaign.</li>
 * <li><b>The player outside the League</b> gets the canvass letter: circular letters, visits to the member clubs,
 * a dinner for the committee men, promises of fixtures (each once; money, the secretary's days or his Standing),
 * each with a "why" line and the votes he is likely to have.</li>
 * <li><b>The player inside the League</b> gets the ballot letter: he may back up to {@link #MAX_BACKED} candidates;
 * his word moves their case at the meeting and his Standing follows how they fare.</li>
 * <li><b>AI clubs</b> outside the League canvass by the same menu the same day (D31, seeded); the League's AI members
 * vote at the meeting as every year ({@link ReElectionManager#tally}).</li>
 * </ul>
 * At the meeting every campaign adds {@link #bonus} to the club's case. Historical: the meeting elects the clubs history
 * elected (ReElectionManager's history hook), the campaign is minuted and judged; Living History: the save's own vote
 * decides, so the campaign can change who sits where in 1892-93. State lives in {@link SaveGame#getDelegateBook()}
 * under {@code elect-92 ...} keys. All numbers are placeholders (D30).
 */
public final class ExpansionCampaign {

    public static final String MSG_CANVASS = "ELECT92_CANVASS";
    public static final String MSG_BALLOT = "ELECT92_BALLOT";
    /** The League secretary's note after the meeting: how the clubs he backed fared. */
    public static final String MSG_RESULT = "ELECT92_RESULT";

    public static final String LETTERS = "letters";
    public static final String VISITS = "visits";
    public static final String DINNER = "dinner";
    public static final String PROMISE = "promise";

    /** The day the League resolved in principle on two divisions (sourced: Birmingham, 23 Mar 1892). */
    public static final int RESOLUTION_MONTH = 3;
    public static final int RESOLUTION_DAY = 23;
    /** The letter still goes out until this day (a career that starts after the 23rd, a missed day). */
    static final int LAST_MONTH = 4;
    static final int LAST_DAY = 20;

    /** Costs in pence (D30): a circular 10s, visits round the members £6, a dinner £15. */
    static final int LETTERS_PENCE = 120;
    static final int VISITS_PENCE = 1440;
    static final int DINNER_PENCE = 3600;
    /** The secretary's days away on the visits (said in the letter). */
    static final int VISIT_DAYS = 6;
    /** Promising fixtures and gate guarantees costs Standing with the members (D30). */
    static final int PROMISE_STANDING = 4;

    /** What each act adds to the club's case at the meeting (D30). */
    static final double B_LETTERS = 0.03;
    static final double B_VISITS = 0.08;
    static final double B_DINNER = 0.07;
    static final double B_PROMISE = 0.05;
    /** The most a campaign adds. */
    static final double MAX_BONUS = 0.20;

    /** A League secretary may back this many candidates; each backed case gains {@link #B_BACKED}. */
    public static final int MAX_BACKED = 3;
    static final double B_BACKED = 0.04;
    /** Standing for a backed club elected (either division) / turned down altogether. */
    static final int BACKED_WIN = 3;
    static final int BACKED_LOSS = -2;
    /** Candidates the ballot letter lists. */
    static final int BALLOT_LIST = 8;

    /** An AI club's chance to campaign: base plus its case (D30). */
    static final double AI_BASE = 0.25;
    static final double AI_PER_STANDING = 0.60;

    private static final String K = "elect-92 ";
    private static final String K_YEAR = K + "year";
    private static final String K_ROLE = K + "role";
    private static final String K_ACTS = K + "acts";
    private static final String K_AI = K + "ai";
    private static final String K_BACKED = K + "backed";
    private static final String K_FIELD = K + "field";
    private static final String K_JUDGED = K + "judged";
    private static final String K_BALLOT = K + "ballot";

    public static final String ROLE_CANDIDATE = "candidate";
    public static final String ROLE_MEMBER = "member";

    /**
     * The campaign's field on its day: the League's voters and places, the clubs outside it that may apply, the
     * members likely to retire, and each club's case as {@link ReElectionManager#standing} weighs it.
     */
    public record Field(int voters, int firstPlaces, int secondPlaces, List<Club> outsiders, List<Club> members,
            List<Club> retiring, ToDoubleFunction<Club> standing) {
    }

    /** The votes a candidate is likely to have and where that leaves him. */
    public record Outlook(int votes, int voters, String key) {
        public static final String FIRST = "elect92_outlook_first";
        public static final String SECOND = "elect92_outlook_second";
        public static final String OUTSIDE = "elect92_outlook_outside";
    }

    /** One candidate on the ballot letter: id, name, the likely votes and the why. */
    public record Candidate(long clubId, String name, int votes, String why) {
    }

    private ExpansionCampaign() {
    }

    // ------------------------------------------------------------------------------------------------ the book

    /** @return the campaign's year, or 0 when none has opened in this career */
    public static int year(SaveGame game) {
        String y = game == null ? null : game.getDelegateBook().get(K_YEAR);
        try {
            return y == null ? 0 : Integer.parseInt(y);
        } catch (NumberFormatException ex) {
            return 0;
        }
    }

    /** @return the player's role in the campaign ({@link #ROLE_CANDIDATE}, {@link #ROLE_MEMBER}) or null */
    public static String role(SaveGame game) {
        return game == null ? null : game.getDelegateBook().get(K_ROLE);
    }

    /** @return true once the meeting has judged the campaign (no more acts) */
    public static boolean closed(SaveGame game) {
        return game != null && game.getDelegateBook().containsKey(K_JUDGED);
    }

    /** The acts, in the order the letter offers them. */
    public static List<String> acts() {
        return List.of(LETTERS, VISITS, DINNER, PROMISE);
    }

    public static int costPence(String act) {
        return switch (act) {
            case LETTERS -> LETTERS_PENCE;
            case VISITS -> VISITS_PENCE;
            case DINNER -> DINNER_PENCE;
            default -> 0;
        };
    }

    static double actBonus(String act) {
        return switch (act) {
            case LETTERS -> B_LETTERS;
            case VISITS -> B_VISITS;
            case DINNER -> B_DINNER;
            case PROMISE -> B_PROMISE;
            default -> 0.0;
        };
    }

    /** @return the acts {@code clubId} has taken (the player's or an AI club's) */
    public static List<String> actsOf(SaveGame game, Long clubId) {
        if (game == null || clubId == null) {
            return List.of();
        }
        Club own = game.getCurrentClub();
        if (own != null && clubId.equals(own.getId())) {
            return split(game.getDelegateBook().get(K_ACTS));
        }
        return split(aiActs(game).get(clubId));
    }

    private static List<String> split(String s) {
        List<String> out = new ArrayList<>();
        if (s != null) {
            for (String a : s.split(",")) {
                if (!a.isBlank()) {
                    out.add(a.trim());
                }
            }
        }
        return out;
    }

    private static Map<Long, String> aiActs(SaveGame game) {
        Map<Long, String> out = new LinkedHashMap<>();
        String s = game.getDelegateBook().get(K_AI);
        if (s == null || s.isEmpty()) {
            return out;
        }
        for (String part : s.split("\\|")) {
            String[] f = part.split(":", 2);
            if (f.length == 2) {
                try {
                    out.put(Long.parseLong(f[0]), f[1]);
                } catch (NumberFormatException ex) {
                    // skip an unreadable entry
                }
            }
        }
        return out;
    }

    /** @return the candidates the League secretary backs */
    public static List<Long> backed(SaveGame game) {
        List<Long> out = new ArrayList<>();
        for (String s : split(game == null ? null : game.getDelegateBook().get(K_BACKED))) {
            try {
                out.add(Long.parseLong(s));
            } catch (NumberFormatException ex) {
                // skip
            }
        }
        return out;
    }

    /** @return what the campaign adds to {@code clubId}'s case at the meeting after the season ending in {@code year} */
    public static double bonus(SaveGame game, Long clubId, int year) {
        if (game == null || clubId == null || year(game) != year) {
            return 0.0;
        }
        double b = 0;
        for (String a : actsOf(game, clubId)) {
            b += actBonus(a);
        }
        b = Math.min(MAX_BONUS, b);
        if (ROLE_MEMBER.equals(role(game)) && backed(game).contains(clubId)) {
            b += B_BACKED;
        }
        return b;
    }

    // ------------------------------------------------------------------------------------------------ the acts

    /** @return true when the player's club may take {@code act} now: a candidate, not yet taken, open, can pay */
    public static boolean canTake(SaveGame game, String act) {
        Club own = game != null ? game.getCurrentClub() : null;
        if (own == null || !ROLE_CANDIDATE.equals(role(game)) || closed(game) || !acts().contains(act)
                || actsOf(game, own.getId()).contains(act)) {
            return false;
        }
        int pence = costPence(act);
        return pence == 0 || CandidateSources.canAfford(own, pence);
    }

    /**
     * The player's act: books its cost once (money, or Standing for a promise) and records it.
     *
     * @return true when it was taken
     */
    public static boolean take(SaveGame game, String act, LocalDateTime now) {
        if (!canTake(game, act)) {
            return false;
        }
        Club own = game.getCurrentClub();
        int pence = costPence(act);
        if (pence > 0) {
            Shortlists.book(own, pence, now);
        }
        if (PROMISE.equals(act)) {
            Delegate.adjust(game, -PROMISE_STANDING);
        }
        List<String> taken = new ArrayList<>(actsOf(game, own.getId()));
        taken.add(act);
        game.getDelegateBook().put(K_ACTS, String.join(",", taken));
        return true;
    }

    /** The League secretary backs (or withdraws his word from) a candidate; at most {@link #MAX_BACKED}. */
    public static boolean back(SaveGame game, Long clubId) {
        if (game == null || clubId == null || !ROLE_MEMBER.equals(role(game)) || closed(game)) {
            return false;
        }
        List<Long> b = backed(game);
        if (b.contains(clubId)) {
            b.remove(clubId);
        } else if (b.size() < MAX_BACKED) {
            b.add(clubId);
        } else {
            return false;
        }
        StringBuilder sb = new StringBuilder();
        for (Long id : b) {
            sb.append(sb.length() == 0 ? "" : ",").append(id);
        }
        game.getDelegateBook().put(K_BACKED, sb.toString());
        return true;
    }

    /** @return true once the letter needs nothing more: an act taken, a club backed, or the campaign closed */
    public static boolean answered(SaveGame game) {
        if (game == null || closed(game)) {
            return true;
        }
        return game.getDelegateBook().containsKey(K_ACTS) || game.getDelegateBook().containsKey(K_BACKED);
    }

    // ------------------------------------------------------------------------------------------------ the day

    /** @return true on a day the letter may go out: 23 March to 20 April */
    static boolean window(LocalDate today) {
        LocalDate from = LocalDate.of(today.getYear(), RESOLUTION_MONTH, RESOLUTION_DAY);
        LocalDate to = LocalDate.of(today.getYear(), LAST_MONTH, LAST_DAY);
        return !today.isBefore(from) && !today.isAfter(to);
    }

    /**
     * The daily hook: on the resolution day (or the first day after it in the window) the AI clubs canvass and the
     * player gets his letter. Sandbox has no campaign.
     *
     * @param field the campaign's field, asked only inside the window; null when the League does not split this year
     */
    public static void daily(SaveGame game, LocalDate today, RandomSource root, MessageManager messages,
            java.util.function.Supplier<Field> field) {
        if (game == null || today == null || field == null || WorldOptions.worldMode(game) == WorldMode.SANDBOX
                || year(game) == today.getYear() || !window(today)) {
            return;
        }
        Field f = field.get();
        if (f == null) {
            return;
        }
        open(game, today, root, messages, f);
    }

    /** Opens the campaign today: the AI clubs canvass, the player gets the canvass or the ballot letter. */
    static void open(SaveGame game, LocalDate today, RandomSource root, MessageManager messages, Field f) {
        game.getDelegateBook().put(K_YEAR, String.valueOf(today.getYear()));
        game.getDelegateBook().remove(K_ACTS);
        game.getDelegateBook().remove(K_BACKED);
        game.getDelegateBook().remove(K_JUDGED);
        game.getDelegateBook().remove(K_ROLE);
        game.getDelegateBook().remove(K_BALLOT);
        game.getDelegateBook().put(K_FIELD, f.voters() + ":" + f.firstPlaces() + ":" + f.secondPlaces());
        Club own = game.getCurrentClub();
        canvassAi(game, today, root, f, own != null ? own.getId() : null);
        if (own == null) {
            return;
        }
        if (contains(f.outsiders(), own)) {
            game.getDelegateBook().put(K_ROLE, ROLE_CANDIDATE);
            deliver(messages, canvassLetter(game, today, f, own));
        } else if (contains(f.members(), own)) {
            game.getDelegateBook().put(K_ROLE, ROLE_MEMBER);
            deliver(messages, ballotLetter(game, today, f));
        }
    }

    private static boolean contains(List<Club> clubs, Club c) {
        for (Club x : clubs) {
            if (x != null && x.getId() != null && x.getId().equals(c.getId())) {
                return true;
            }
        }
        return false;
    }

    /**
     * D31: every AI club outside the League weighs a campaign by its case (draw on {@code elect92:<year>:<club>}): the
     * circular always, visits when it can pay and a draw allows, a dinner when its case is good and it can pay, a
     * promise of fixtures when its case is weak. Costs are booked as the player's are.
     */
    static void canvassAi(SaveGame game, LocalDate today, RandomSource root, Field f, Long ownId) {
        StringBuilder sb = new StringBuilder();
        LocalDateTime now = today.atStartOfDay();
        for (Club c : f.outsiders()) {
            if (c == null || c.getId() == null || c.getId().equals(ownId)) {
                continue;
            }
            double s = f.standing().applyAsDouble(c);
            RandomSource dice = root.fork("elect92:" + today.getYear() + ":" + c.getId());
            if (dice.nextDouble() >= AI_BASE + AI_PER_STANDING * Math.min(1.0, s)) {
                continue;
            }
            List<String> acts = new ArrayList<>();
            if (CandidateSources.canAfford(c, LETTERS_PENCE)) {
                Shortlists.book(c, LETTERS_PENCE, now);
                acts.add(LETTERS);
            }
            if (dice.nextDouble() < 0.6 && CandidateSources.canAfford(c, VISITS_PENCE)) {
                Shortlists.book(c, VISITS_PENCE, now);
                acts.add(VISITS);
            }
            if (s >= 0.55 && dice.nextDouble() < 0.5 && CandidateSources.canAfford(c, DINNER_PENCE)) {
                Shortlists.book(c, DINNER_PENCE, now);
                acts.add(DINNER);
            }
            if (s < 0.55 && dice.nextDouble() < 0.5) {
                acts.add(PROMISE);
            }
            if (!acts.isEmpty()) {
                sb.append(sb.length() == 0 ? "" : "|").append(c.getId()).append(':').append(String.join(",", acts));
            }
        }
        game.getDelegateBook().put(K_AI, sb.toString());
    }

    // ------------------------------------------------------------------------------------------------ the outlook

    /**
     * The votes a candidate is likely to have in ballot one: each voter names {@code firstPlaces} clubs, weighted by
     * the square of each case (as the tally draws), among the field: the members likely to retire and the outsiders
     * whose case is near enough to apply. Its place in that order says First, Second or outside.
     */
    public static Outlook outlook(SaveGame game, Field f, Club club) {
        int year = year(game);
        Map<Long, Double> cases = new LinkedHashMap<>();
        for (Club c : f.retiring()) {
            cases.put(c.getId(), f.standing().applyAsDouble(c) + ReElectionManager.MEMBER_BONUS);
        }
        List<Club> outs = new ArrayList<>(f.outsiders());
        outs.sort(Comparator.comparingDouble((Club c) -> -caseOf(game, f, c, year)).thenComparing(Club::getId));
        int keep = f.firstPlaces() + f.secondPlaces() + 2;
        for (Club c : outs) {
            if (cases.size() >= keep + f.retiring().size() && !c.getId().equals(club.getId())) {
                continue;
            }
            cases.put(c.getId(), caseOf(game, f, c, year));
        }
        cases.putIfAbsent(club.getId(), caseOf(game, f, club, year));
        double total = 0;
        for (double v : cases.values()) {
            total += Math.max(0.01, v) * Math.max(0.01, v);
        }
        double mine = Math.max(0.01, cases.get(club.getId()));
        double share = total <= 0 ? 0 : mine * mine / total;
        int votes = (int) Math.round(Math.min(1.0, f.firstPlaces() * share) * f.voters());
        int rank = 1;
        for (Map.Entry<Long, Double> e : cases.entrySet()) {
            if (!e.getKey().equals(club.getId()) && e.getValue() > cases.get(club.getId())) {
                rank++;
            }
        }
        String key = rank <= f.firstPlaces() ? Outlook.FIRST
                : rank <= f.firstPlaces() + f.secondPlaces() ? Outlook.SECOND : Outlook.OUTSIDE;
        return new Outlook(votes, f.voters(), key);
    }

    private static double caseOf(SaveGame game, Field f, Club c, int year) {
        return f.standing().applyAsDouble(c) + bonus(game, c.getId(), year);
    }

    /** The ballot letter's candidates: the outsiders with the best case first (at most {@link #BALLOT_LIST}). */
    public static List<Candidate> candidates(SaveGame game, Field f) {
        int year = year(game);
        List<Club> outs = new ArrayList<>(f.outsiders());
        outs.sort(Comparator.comparingDouble((Club c) -> -caseOf(game, f, c, year)).thenComparing(Club::getId));
        List<Candidate> out = new ArrayList<>();
        for (Club c : outs.subList(0, Math.min(BALLOT_LIST, outs.size()))) {
            List<String> acts = actsOf(game, c.getId());
            String why = acts.isEmpty() ? LanguageModLoader.getValue("elect92_ai_quiet")
                    : LanguageModLoader.format("elect92_ai_canvassed", actWords(acts));
            out.add(new Candidate(c.getId(), c.getName(), outlook(game, f, c).votes(), why));
        }
        return out;
    }

    /** The acts in words ("letters, visits"). */
    static String actWords(List<String> acts) {
        List<String> w = new ArrayList<>();
        for (String a : acts) {
            w.add(LanguageModLoader.getValue(actKey(a, "word")));
        }
        return String.join(", ", w);
    }

    /** The language key of an act's text: {@code part} "" (the button), "done", "why" or "word". */
    public static String actKey(String act, String part) {
        return switch (act + ":" + part) {
            case "letters:" -> "elect92_act_letters";
            case "letters:done" -> "elect92_act_letters_done";
            case "letters:why" -> "elect92_act_letters_why";
            case "letters:word" -> "elect92_act_letters_word";
            case "visits:" -> "elect92_act_visits";
            case "visits:done" -> "elect92_act_visits_done";
            case "visits:why" -> "elect92_act_visits_why";
            case "visits:word" -> "elect92_act_visits_word";
            case "dinner:" -> "elect92_act_dinner";
            case "dinner:done" -> "elect92_act_dinner_done";
            case "dinner:why" -> "elect92_act_dinner_why";
            case "dinner:word" -> "elect92_act_dinner_word";
            case "promise:" -> "elect92_act_promise";
            case "promise:done" -> "elect92_act_promise_done";
            case "promise:why" -> "elect92_act_promise_why";
            default -> "elect92_act_promise_word";
        };
    }

    /** The "why" line of an act: what it costs and why it helps. */
    public static String whyOf(String act) {
        int pence = costPence(act);
        return LanguageModLoader.format(actKey(act, "why"),
                pence > 0 ? Money.format(Shortlists.pounds(pence)) : "", VISIT_DAYS, PROMISE_STANDING);
    }

    /** The outlook line ("about 6 of 10 votes: in reach of the First Division"). */
    public static String outlookLine(SaveGame game, Field f, Club club) {
        Outlook o = outlook(game, f, club);
        return LanguageModLoader.format("elect92_outlook", o.votes(), o.voters(), LanguageModLoader.getValue(o.key()));
    }

    /** The field stored on the letter's day (voters:first:second), for the screen when no live field is at hand. */
    public static int[] storedField(SaveGame game) {
        String s = game == null ? null : game.getDelegateBook().get(K_FIELD);
        if (s == null) {
            return new int[] { 0, 0, 0 };
        }
        String[] p = s.split(":");
        try {
            return new int[] { Integer.parseInt(p[0]), Integer.parseInt(p[1]), Integer.parseInt(p[2]) };
        } catch (RuntimeException ex) {
            return new int[] { 0, 0, 0 };
        }
    }

    // ------------------------------------------------------------------------------------------------ the meeting

    /**
     * After the meeting: the League secretary's Standing follows his backed clubs (elected to either division: up;
     * turned down: down), and the result line for the player's letter. Once per campaign.
     *
     * @return the campaign's line for the result letter ("" when the player had no part)
     */
    public static String judge(SaveGame game, int year, List<Long> firstElected, List<Long> secondElected,
            boolean historical) {
        if (game == null || year(game) != year || closed(game)) {
            return "";
        }
        game.getDelegateBook().put(K_JUDGED, "true");
        String role = role(game);
        String history = historical ? "\n" + LanguageModLoader.getValue("elect92_result_history") : "";
        if (ROLE_MEMBER.equals(role)) {
            int won = 0;
            int lost = 0;
            for (Long id : backed(game)) {
                boolean in = firstElected.contains(id) || secondElected.contains(id);
                Delegate.adjust(game, in ? BACKED_WIN : BACKED_LOSS);
                won += in ? 1 : 0;
                lost += in ? 0 : 1;
            }
            return won + lost == 0 ? "" : LanguageModLoader.format("elect92_result_backed", won, lost) + history;
        }
        if (ROLE_CANDIDATE.equals(role)) {
            Club own = game.getCurrentClub();
            List<String> acts = own == null ? List.of() : actsOf(game, own.getId());
            return (acts.isEmpty() ? LanguageModLoader.getValue("elect92_result_no_canvass")
                    : LanguageModLoader.format("elect92_result_canvass", actWords(acts))) + history;
        }
        return "";
    }

    // ------------------------------------------------------------------------------------------------ the letters

    static Message canvassLetter(SaveGame game, LocalDate today, Field f, Club own) {
        StringBuilder text = new StringBuilder(LanguageModLoader.format("elect92_canvass_body", f.firstPlaces(),
                f.secondPlaces(), f.voters()));
        if (WorldOptions.worldMode(game) == WorldMode.HISTORICAL) {
            text.append("\n\n").append(LanguageModLoader.getValue("elect92_history_note"));
        }
        text.append("\n\n").append(outlookLine(game, f, own));
        for (String act : acts()) {
            text.append("\n- ").append(whyOf(act));
        }
        int rivals = aiActs(game).size();
        text.append("\n\n").append(LanguageModLoader.format("elect92_rivals", rivals));
        LocalDate replyBy = LocalDate.of(today.getYear(), 5, 1);
        text.append("\n\n").append(LanguageModLoader.format("elect92_canvass_ask", GameFormat.mediumDate(replyBy)));
        Message m = base(today, MSG_CANVASS, LanguageModLoader.getValue("elect92_canvass_title"), text.toString());
        ReplyMarks.mark(m, replyBy);
        return m;
    }

    static Message ballotLetter(SaveGame game, LocalDate today, Field f) {
        StringBuilder text = new StringBuilder(LanguageModLoader.format("elect92_ballot_body", f.firstPlaces(),
                f.secondPlaces(), MAX_BACKED));
        if (WorldOptions.worldMode(game) == WorldMode.HISTORICAL) {
            text.append("\n\n").append(LanguageModLoader.getValue("elect92_history_note"));
        }
        for (Candidate c : candidates(game, f)) {
            text.append("\n- ").append(LanguageModLoader.format("elect92_ballot_line", c.name(), c.votes(), f.voters(),
                    c.why()));
        }
        // the screen needs the list later: keep it with the letter
        StringBuilder ids = new StringBuilder();
        for (Candidate c : candidates(game, f)) {
            ids.append(ids.length() == 0 ? "" : "|").append(c.clubId()).append(':').append(c.votes()).append(':')
                    .append(c.name() == null ? "" : c.name().replace('|', '/').replace(':', ' ')).append(':')
                    .append(c.why().replace('|', '/'));
        }
        LocalDate replyBy = LocalDate.of(today.getYear(), 5, 1);
        text.append("\n\n").append(LanguageModLoader.format("elect92_ballot_ask", GameFormat.mediumDate(replyBy)));
        Message m = base(today, MSG_BALLOT, LanguageModLoader.getValue("elect92_ballot_title"), text.toString());
        game.getDelegateBook().put(K_BALLOT, ids.toString());
        ReplyMarks.mark(m, replyBy);
        return m;
    }

    /** The candidates kept on a ballot letter (empty for another letter). */
    public static List<Candidate> candidatesOf(SaveGame game, Message letter) {
        List<Candidate> out = new ArrayList<>();
        String kept = game == null ? null : game.getDelegateBook().get(K_BALLOT);
        if (letter == null || !MSG_BALLOT.equals(letter.getMessageType()) || kept == null || kept.isEmpty()) {
            return out;
        }
        for (String part : kept.split("\\|")) {
            String[] p = part.split(":", 4);
            if (p.length == 4) {
                try {
                    out.add(new Candidate(Long.parseLong(p[0]), p[2], Integer.parseInt(p[1]), p[3]));
                } catch (NumberFormatException ex) {
                    // skip
                }
            }
        }
        return out;
    }

    private static void deliver(MessageManager messages, Message m) {
        if (messages != null) {
            messages.deliverMessage(m);
        }
    }

    private static Message base(LocalDate today, String type, String title, String text) {
        Message m = new Message();
        m.setCategory(MessageCategory.AUTHORITY);
        m.setMessageType(type);
        m.setSender("football-league");
        m.setPriority(MessagePriority.URGENT);
        m.setTitle(title);
        m.setPlainTextMessage(text);
        m.setMessageTime(today.atStartOfDay());
        m.setIsRead(false);
        m.setIsDeleted(false);
        return m;
    }
}
