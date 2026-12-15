package com.rndmodgames.futtoboru.engine.era;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData.Body;
import com.rndmodgames.futtoboru.tables.authority.AuthorityOverview;
import com.rndmodgames.localization.LanguageModLoader;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;

/**
 * ASM-17 (D89, AUTHORITY_POLITICS 9): a format proposal put to a body's vote. A {@link Proposal} names a competition
 * (its data id, never a literal here, D80), the season it starts in and the shape: size, sections (zones), the places
 * that go on from a section, promotion and relegation places and an optional entry word (a Nacional-style entry). It is
 * voted by the bloc vote of ASM-05 ({@link Meetings#electorateVote}, the seeded stream
 * {@code pol:<body>:fmt:<competition>:<year>}): what it offers answers the groups' needs (more places and access for a
 * bigger league, a thinner split), so the groups' trust and favours, lobbying and the chair's casting vote (ASM-10:
 * the player-president's, an AI president's own motion) decide it as they decide any motion. A tie goes to the chair.
 * <p>
 * A passed proposal is written as a saved overlay row ({@link PoliticsState#formats}) read from the season it names:
 * {@link #sizeFor} feeds the re-election meeting's size (the clubs the league grows to fill), and {@link #row} gives
 * the stages' numbers for the section play. A failed one is minuted ({@link PoliticsState#proposals}) and changes
 * nothing. AI presidents table one on their body's meeting day when their blocs' need for places is strong (D31; the
 * stated vision of ASM-12 joins when it lands). Every limit and weight is a placeholder (D30).
 */
public final class FormatProposal {

    public static final String MSG_RESULT = "FORMAT_RESULT";
    public static final String MSG_PROPOSES = "FORMAT_PROPOSES";
    public static final String PASSED = "passed";
    public static final String FAILED = "failed";

    /** placeholder limits (D30) */
    public static final int MIN_SIZE = 8;
    public static final int MAX_SIZE = 40;
    public static final int MAX_SECTIONS = 4;
    public static final int MAX_PLACES = 6;
    /** placeholder: the mean need for places (0..1) over the voting groups at which an AI president proposes growth */
    static final double AI_NEED = 0.5;
    /** placeholder: an AI president grows the league by this share (at least 2 clubs) */
    static final double AI_GROWTH = 0.2;
    /** ASMR-06 placeholder (D30): each 0.1 of need above the line adds 2 clubs to the year's growth, from a floor of 2 */
    static final double AI_NEED_STEP = 0.1;
    /** ASMR-06 placeholder (D30): above this size the bodies' purse cannot carry growth unless the need is this high */
    static final int AI_SOFT_CAP = 24;
    static final double AI_NEED_BIG = 0.8;

    /** A proposed format: the shape of a competition from {@code fromYear} on. */
    public record Proposal(String body, String competition, int fromYear, int size, int sections, int qualify, int up,
            int down, String entry) {

        /** the row as saved: {@code size|sections|qualify|up|down|entry} */
        public String encode() {
            return size + "|" + sections + "|" + qualify + "|" + up + "|" + down + "|" + (entry == null ? "" : entry);
        }

        static Proposal decode(String body, String competition, int fromYear, String s) {
            String[] p = s.split("\\|", -1);
            return new Proposal(body, competition, fromYear, Integer.parseInt(p[0]), Integer.parseInt(p[1]),
                    Integer.parseInt(p[2]), Integer.parseInt(p[3]), Integer.parseInt(p[4]),
                    p.length > 5 && !p[5].isEmpty() ? p[5] : null);
        }
    }

    /** The vote's end: passed or not, the why key, the share for and the letter. */
    public record Outcome(boolean passed, String reason, double forShare, Message letter) {
    }

    private FormatProposal() {
    }

    // ------------------------------------------------------------------------------------------------ the rows

    private static String rowKey(String competition, int year) {
        return competition + "/" + year;
    }

    static String minuteKey(Proposal p) {
        return p.body() + "/" + p.competition() + "/" + p.fromYear();
    }

    /** the format row in force for the season starting in {@code year}: the latest passed row from that year or before, else null */
    public static Proposal row(SaveGame game, String competition, int year) {
        if (game == null || competition == null) {
            return null;
        }
        Proposal best = null;
        String prefix = competition + "/";
        for (Map.Entry<String, String> e : PoliticsState.read(game).formats().entrySet()) {
            if (e.getKey().startsWith(prefix)) {
                int from = Integer.parseInt(e.getKey().substring(prefix.length()));
                if (from <= year && (best == null || from > best.fromYear())) {
                    best = Proposal.decode(null, competition, from, e.getValue());
                }
            }
        }
        return best;
    }

    /** the size a passed format gives the competition's season starting in {@code year}, or null (no vote: the data decides) */
    public static Integer sizeFor(SaveGame game, String competition, int year) {
        Proposal p = row(game, competition, year);
        return p == null ? null : p.size();
    }

    /** the minute of a proposal ({@code status|day|for|against|row}), or null */
    public static String minute(SaveGame game, Proposal p) {
        return PoliticsState.read(game).proposals().get(minuteKey(p));
    }

    /** every minute: {@code body/competition/year = status|day|for|against|row} */
    public static Map<String, String> minutes(SaveGame game) {
        return new LinkedHashMap<>(PoliticsState.read(game).proposals());
    }

    // ------------------------------------------------------------------------------------------------ the proposal

    /** null when the proposal may be tabled on {@code day}, else the language key of why not */
    public static String check(SaveGame game, Proposal p, LocalDate day) {
        if (p == null || p.competition() == null || p.body() == null) {
            return "fmt_bad_proposal";
        }
        if (p.size() < MIN_SIZE || p.size() > MAX_SIZE) {
            return "fmt_bad_size";
        }
        if (p.sections() < 1 || p.sections() > MAX_SECTIONS || p.size() % p.sections() != 0) {
            return "fmt_bad_sections";
        }
        if (p.qualify() < 0 || p.up() < 0 || p.down() < 0 || p.up() > MAX_PLACES || p.down() > MAX_PLACES
                || p.qualify() > p.size() / p.sections()) {
            return "fmt_bad_places";
        }
        if (day == null || p.fromYear() <= Committee.season(day)) {
            return "fmt_bad_year";
        }
        if (PoliticsState.read(game).proposals().containsKey(minuteKey(p))) {
            return "fmt_already_put";
        }
        return null;
    }

    /**
     * What the proposal offers per need against a league of {@code current} clubs (placeholder, D30): growth gives places
     * and access and thins the split and the TV money per club; sections thin the split too; places up and down open
     * the pyramid.
     */
    public static Map<String, Double> offer(Proposal p, int current) {
        double growth = current <= 0 ? 0 : clamp((p.size() - current) / (double) current);
        double s = p.sections() - 1;
        Map<String, Double> o = new LinkedHashMap<>();
        o.put("places", clamp(3 * growth + 0.05 * (p.up() + p.down())));
        o.put("access", clamp(2 * growth + 0.05 * p.up() + (p.entry() == null ? 0 : 0.2)));
        o.put("split", clamp(-1.5 * growth - 0.1 * s));
        o.put("tv", clamp(-0.5 * growth - 0.1 * s));
        o.put("safety", clamp(-0.05 * p.down()));
        return o;
    }

    private static double clamp(double v) {
        return Math.max(-1, Math.min(1, v));
    }

    static String describe(Proposal p) {
        String moves = p.up() > 0 && p.down() > 0 ? LanguageModLoader.format("fmt_moves", p.up(), p.down())
                : p.up() > 0 ? LanguageModLoader.format("fmt_moves_up", p.up())
                : p.down() > 0 ? LanguageModLoader.format("fmt_moves_down", p.down()) : "";
        return LanguageModLoader.format("fmt_label2", p.size(), sections(p), moves);
    }

    /** ASMR-04: "one section" / "3 sections" */
    static String sections(Proposal p) {
        return p.sections() == 1 ? LanguageModLoader.format("fmt_sections_one")
                : LanguageModLoader.format("fmt_sections_n", p.sections());
    }

    /** the forecast per group (words + stars, D46): the stance itself, no draw */
    public static List<String> forecast(SaveGame game, Body body, Proposal p, LocalDate day, int current) {
        List<String> out = new ArrayList<>();
        LivingHistoryData.Electorate e = BlocVote.assembly(body, day);
        if (e == null) {
            return out;
        }
        List<BlocVote.Option> options = BlocVote.motion(describe(p), offer(p, current));
        for (BlocVote.Stance s : Meetings.electorateForecast(game, body.id(), body.country(), e, day, options)) {
            out.add(BlocVote.forecastText(s, options, Needs.knowledge(game, s.group().id(), day)));
        }
        return out;
    }

    /**
     * Puts the proposal to the body's vote on {@code day}. The groups vote ({@link Meetings#electorateVote}); the
     * proposal carries on a majority of the votes cast for or against, and a tie goes to the chair ({@code chairCast}:
     * the player-president's casting vote, null for none; an AI chair casts for his own motion). Passed: the row is
     * written from {@code p.fromYear()}. Either way it is minuted, once per body, competition and year.
     */
    public static Outcome table(SaveGame game, Body body, Proposal p, int current, LocalDate day, RandomSource rng,
            Boolean chairCast, boolean aiChair) {
        String bad = check(game, p, day);
        LivingHistoryData.Electorate e = body == null ? null : BlocVote.assembly(body, day);
        if (bad != null || e == null || rng == null) {
            return new Outcome(false, bad != null ? bad : "fmt_no_assembly", 0, null);
        }
        List<BlocVote.Option> options = BlocVote.motion(describe(p), offer(p, current));
        BlocVote.Result r = Meetings.electorateVote(game, body.id(), body.country(), e, day, options,
                rng.fork("pol:" + body.id() + ":fmt:" + p.competition() + ":" + p.fromYear()));
        double yes = r.tally()[0];
        double no = r.tally()[1];
        double line = e.majority() > 0 ? e.majority() : 0.5;
        boolean tie = Math.abs(yes - no) < 1e-9;
        boolean passed;
        String how;
        if (tie) {
            passed = aiChair || Boolean.TRUE.equals(chairCast);
            how = "fmt_how_casting";
        } else {
            double total = yes + no;
            passed = total > 0 && yes / total > line;
            how = "fmt_how_vote";
        }
        PoliticsState s = PoliticsState.of(game);
        if (passed) {
            s.formats().put(rowKey(p.competition(), p.fromYear()), p.encode());
            FormatForecast.record(game, p, current); // ASM-18: set against the season it starts
        }
        s.proposals().put(minuteKey(p), (passed ? PASSED : FAILED) + "|" + day + "|" + fmt(yes) + "|" + fmt(no) + "|"
                + p.encode());
        StringBuilder text = new StringBuilder(LanguageModLoader.format(passed ? "fmt_passed" : "fmt_failed",
                Bodies.nameOf(body, day), describe(p), p.fromYear()));
        text.append(' ').append(LanguageModLoader.getValue(how));
        BlocVote.Saved saved = BlocVote.decode(BlocVote.encode(day, r, options));
        for (BlocVote.SavedGroup g : saved.groups()) {
            text.append("\n\n").append(BlocVote.whyText(g, saved.winner(), saved.day()));
        }
        Message letter = letter(body.id(), LanguageModLoader.format("fmt_result_title", Bodies.nameOf(body, day)), text.toString(),
                minuteKey(p), day);
        return new Outcome(passed, how, yes + no <= 0 ? 0 : yes / (yes + no), letter);
    }

    static String fmtShare(double w) {
        return fmt(w);
    }

    private static String fmt(double w) {
        return w == Math.rint(w) ? String.valueOf((long) w) : String.format(Locale.ROOT, "%.1f", w);
    }

    // ------------------------------------------------------------------------------------------------ the player

    /** the season a format tabled on {@code day} starts in: the next one */
    public static int nextYear(LocalDate day) {
        return Committee.season(day) + 1;
    }

    /** the league a body's format proposal is about (its top one), or null */
    public static League leagueOf(SaveGame game, Body body) {
        List<League> all = body == null ? List.of() : leaguesOf(game, body);
        return all.isEmpty() ? null : all.get(0);
    }

    /** true when the player may table a format at {@code body} on {@code day}: he chairs it, it has an assembly and a league */
    public static boolean mayTable(SaveGame game, Body body, LocalDate day) {
        return game != null && body != null && day != null && Committee.active(game) && Presidency.holds(game, body)
                && BlocVote.assembly(body, day) != null && leagueOf(game, body) != null;
    }

    /** the size the league is voted to be (or is) for the coming season */
    public static int currentSize(SaveGame game, Body body, LocalDate day) {
        League l = leagueOf(game, body);
        if (l == null) {
            return 0;
        }
        Integer voted = sizeFor(game, Leagues.dataIdOf(game, l), nextYear(day));
        return voted != null ? voted : l.getLeagueClubs().size();
    }

    /** the proposal for the body's top league from next season */
    public static Proposal draft(SaveGame game, Body body, LocalDate day, int size, int sections, int up, int down) {
        League l = leagueOf(game, body);
        return new Proposal(body.id(), l == null ? null : Leagues.dataIdOf(game, l), nextYear(day), size, sections, 0,
                up, down, null);
    }

    /** the forecast of a draft per group, words + stars */
    public static List<String> forecastOf(SaveGame game, Body body, LocalDate day, int size, int sections, int up,
            int down) {
        return forecast(game, body, draft(game, body, day, size, sections, up, down), day, currentSize(game, body, day));
    }

    /** ASM-18: what the draft would do to money, gates, travel, competitiveness, meaning and derbies, words + stars with a why each */
    public static List<String> effectsOf(SaveGame game, Body body, LocalDate day, int size, int sections, int up,
            int down) {
        return FormatForecast.lines(draft(game, body, day, size, sections, up, down), currentSize(game, body, day));
    }

    /** the player-president tables a draft: the vote, and on a tie his casting vote is for his own motion */
    public static Outcome tableFor(SaveGame game, Body body, LocalDate day, RandomSource rng, MessageManager messages,
            int size, int sections, int up, int down) {
        if (!mayTable(game, body, day)) {
            return new Outcome(false, "fmt_bad_proposal", 0, null);
        }
        Outcome o = table(game, body, draft(game, body, day, size, sections, up, down), currentSize(game, body, day), day,
                rng, true, false);
        if (o.letter() != null && messages != null) {
            messages.deliverMessage(o.letter());
        }
        return o;
    }

    // ------------------------------------------------------------------------------------------------ the AI

    /** the leagues of a body in the game (its member clubs' prefix of data ids; {@code *}: every league), top level first */
    public static List<League> leaguesOf(SaveGame game, Body body) {
        List<League> out = new ArrayList<>();
        String prefix = body.memberClubs();
        if (prefix == null) {
            return out;
        }
        for (League l : Leagues.all(game)) {
            String id = Leagues.dataIdOf(game, l);
            if (id != null && ("*".equals(prefix) || id.startsWith(prefix))) {
                out.add(l);
            }
        }
        out.sort(Comparator.comparingInt(l -> Leagues.levelOf(game, l)));
        return out;
    }

    /** the format an AI president tables for his body on {@code day}, or null: growth when the blocs want places */
    static Proposal aiProposal(SaveGame game, Body body, LocalDate day) {
        LivingHistoryData.Electorate e = BlocVote.assembly(body, day);
        List<League> leagues = leaguesOf(game, body);
        if (e == null || leagues.isEmpty()) {
            return null;
        }
        String id = Leagues.dataIdOf(game, leagues.get(0));
        int fromYear = Committee.season(day) + 1;
        // REV-ASM: Historical keeps a competition's sourced sizes (they change only through HistBlock, ASM-19); the AI tables where no dated size exists
        if (!living(game) && com.rndmodgames.futtoboru.engine.season.ReElectionManager.dataSize(game, leagues.get(0),
                day.plusYears(1)) != null) {
            return null;
        }
        Integer rowSize = sizeFor(game, id, fromYear);
        int base = rowSize != null ? rowSize : leagues.get(0).getLeagueClubs().size();
        double sum = 0;
        double w = 0;
        for (BlocVote.Group g : BlocVote.groups(game, body.id(), body.country(), e, day)) {
            if (g.votes()) {
                sum += g.weight() * g.needs().getOrDefault("places", 0.0);
                w += g.weight();
            }
        }
        // ASM-20: in Living History the chair's stated vision moves the line he needs to clear and how far he grows
        List<String> vision = living(game) ? chairVision(game, body, day) : List.of();
        double line = AI_NEED + PresidentTraits.needShift(vision);
        if (w <= 0 || sum / w < line || base >= MAX_SIZE || (base >= AI_SOFT_CAP && sum / w < AI_NEED_BIG)) {
            return null;
        }
        double growth = AI_GROWTH * PresidentTraits.growth(vision);
        // ASMR-06: the year's growth follows how much the voting groups need places, not the league's size alone
        int byNeed = 2 + 2 * (int) Math.floor((sum / w - line) / AI_NEED_STEP);
        int size = Math.min(MAX_SIZE, base + Math.min(byNeed, Math.max(2, (int) Math.round(base * growth / 2) * 2)));
        size -= size % 2;
        size = Math.max(size, MIN_SIZE); // ASM-25 (D31): a league under the smallest legal size grows to it, not never
        Proposal p = new Proposal(body.id(), id, fromYear, size, 1, 0, 2, 2, null);
        // ASM-18 (D31): he weighs the same forecast the player reads, and does not table what costs more than it buys
        return FormatForecast.aiAccepts(FormatForecast.of(p, base)) ? p : null;
    }

    static boolean living(SaveGame game) {
        return WorldOptions.worldMode(game) == WorldMode.LIVING_HISTORY;
    }

    /** the stated vision of the AI chair of a body on a day, or empty */
    static List<String> chairVision(SaveGame game, Body body, LocalDate day) {
        String who = Presidency.president(game, Meetings.data(), body, day, null);
        return who == null || Presidency.CAST_PLAYER.equals(who) ? List.of() : VisionQuiz.aiVision(game, body.id(), who);
    }

    /** ASM-20: the paper reports the president's proposal ("the president proposes 24 clubs") with his vision */
    static Message press(SaveGame game, Body body, Proposal p, LocalDate day) {
        List<String> vision = chairVision(game, body, day);
        String text = LanguageModLoader.format("fmt_ai_proposes2", Bodies.nameOf(body, day), p.size(), sections(p));
        if (!vision.isEmpty()) {
            text += " " + LanguageModLoader.format("fmt_ai_vision", VisionQuiz.words(vision));
        }
        Message m = letter(body.id(), LanguageModLoader.format("fmt_ai_title", p.size()), text, minuteKey(p), day);
        m.setMessageType(MSG_PROPOSES);
        return m;
    }

    /** ASM-20: the AI chair canvasses the voting groups for his own proposal (the ASM-06 table, promises into the ASM-07 ledger) */
    static void lobby(SaveGame game, Body body, LocalDate day, RandomSource rng) {
        LivingHistoryData.Electorate e = BlocVote.assembly(body, day);
        if (e == null) {
            return;
        }
        List<String> groups = new ArrayList<>();
        for (BlocVote.Group g : BlocVote.groups(game, body.id(), body.country(), e, day)) {
            if (g.votes()) {
                groups.add(g.id());
            }
        }
        Lobby.seekReelection(game, body.id(), groups, day, rng.fork("fmt-lobby:" + body.id()));
    }

    /** the daily step: an AI-chaired body of the player's country tables a format on its meeting day (seeded) */
    public static List<Message> daily(SaveGame game, LocalDate today, RandomSource rng, MessageManager messages) {
        return daily(game, today, rng, messages, Meetings.data());
    }

    public static List<Message> daily(SaveGame game, LocalDate today, RandomSource rng, MessageManager messages,
            LivingHistoryData data) {
        List<Message> sent = new ArrayList<>();
        if (game == null || !Committee.active(game) || today == null || rng == null || data == null
                || game.getCurrentClub() == null) {
            return sent;
        }
        String country = game.getCurrentClub().getCountry() != null ? game.getCurrentClub().getCountry().getDataId() : null;
        for (Body body : data.bodies()) {
            if (!body.alive(today) || !body.meets() || !today.equals(body.meeting(today.getYear()))
                    || Presidency.officeOf(body) == null || Presidency.holds(game, body)
                    || !AuthorityOverview.officesInCountry(data, country, body.id(), today)) {
                continue;
            }
            Proposal p = aiProposal(game, body, today);
            if (p == null || check(game, p, today) != null) {
                continue;
            }
            League own = Leagues.byDataId(game, p.competition());
            if (living(game)) { // ASM-20: the paper reports it and he lobbies the blocs before the vote
                Message news = press(game, body, p, today);
                sent.add(news);
                if (messages != null) {
                    messages.deliverMessage(news);
                }
                lobby(game, body, today, rng);
            }
            Outcome o = table(game, body, p, own == null ? 0 : own.getLeagueClubs().size(), today, rng, null, true);
            if (o.letter() != null) {
                sent.add(o.letter());
                if (messages != null) {
                    messages.deliverMessage(o.letter());
                }
            }
        }
        return sent;
    }

    static Message letter(String bodyId, String title, String text, String data, LocalDate today) {
        Message m = new Message();
        m.setCategory(MessageCategory.AUTHORITY);
        m.setMessageType(MSG_RESULT);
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
