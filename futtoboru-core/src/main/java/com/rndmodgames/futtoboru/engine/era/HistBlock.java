package com.rndmodgames.futtoboru.engine.era;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.IntFunction;

import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.era.FormatProposal.Proposal;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.engine.season.ReElectionManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData.Body;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData.Office;
import com.rndmodgames.futtoboru.tables.authority.AuthorityOverview;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * ASM-19 HIST-BLOCK (D89, AUTHORITY_POLITICS 12): in Historical mode a sourced change of a league's size happens on its
 * date, unless the player holds a blocking seat in the body that decides it (its president, or a seat on one of its
 * offices). Then, the day before the body's meeting, the change comes to the bloc vote of ASM-05 (seeded stream
 * {@code pol:<body>:hist:<competition>:<year>}) as a motion whose offer is the sourced shape: a bigger league answers
 * the clubs' need for places and access, as in {@link FormatProposal#offer}. Carried (a tie carries: history stands),
 * it happens as sourced. Thrown out, the league keeps its size ({@link #keptSize}) until the data's next change, which
 * is voted again. Without a seat nothing is asked: history decides, which is also what AI-held bodies do (D31).
 * The electorate in force is used, else the body's first dated one (the AFA's starts 1967-01-01).
 * No row is written to {@link PoliticsState#formats}; the minute lives in {@link PoliticsState#proposals} under
 * {@code block/body/competition/year} (no new save field). It has no numbers of its own (D30).
 */
public final class HistBlock {

    public static final String MSG = "HIST_BLOCK";
    public static final String BLOCKED = "blocked";
    public static final String CARRIED = "carried";
    static final String PREFIX = "block/";

    private HistBlock() {
    }

    static String key(String bodyId, String competition, int year) {
        return PREFIX + bodyId + "/" + competition + "/" + year;
    }

    /** the minute ({@code status|day|for|against|kept|sourced}) of a sourced change, or null */
    public static String minute(SaveGame game, String bodyId, String competition, int year) {
        return PoliticsState.read(game).proposals().get(key(bodyId, competition, year));
    }

    /** true when the player sits where this body decides: its president, or a seat on one of its offices */
    public static boolean blocking(SaveGame game, Body body) {
        if (game == null || body == null || !Committee.active(game)) {
            return false;
        }
        if (Presidency.holds(game, body)) {
            return true;
        }
        for (Office o : body.offices()) {
            if (!o.electorate().isEmpty() && ExecSeat.seated(game, body, o)) {
                return true;
            }
        }
        return false;
    }

    /**
     * The electorate that votes on {@code day}: the one in force, else (the body's first dated electorate starts later,
     * as the AFA's on 1967-01-01) the earliest one it has; null when it has no assembly of blocs.
     */
    public static LivingHistoryData.Electorate electorate(Body body, LocalDate day) {
        LivingHistoryData.Electorate e = BlocVote.assembly(body, day);
        if (e != null) {
            return e;
        }
        LivingHistoryData.Electorate first = null;
        for (Office o : body.offices()) {
            for (LivingHistoryData.Electorate c : o.electorate()) {
                if (c.voters().stream().anyMatch(v -> "bloc".equals(v.kind())) && (first == null
                        || (c.from() != null && (first.from() == null || c.from().isBefore(first.from()))))) {
                    first = c;
                }
            }
        }
        return first;
    }

    /**
     * The size a blocked change leaves a competition in {@code year}, or null: the latest block of the competition from
     * that year or before, while the data's size has not moved again since ({@code dataSize} answers a year).
     */
    public static Integer keptSize(SaveGame game, String competition, int year, IntFunction<Integer> dataSize) {
        if (game == null || competition == null) {
            return null;
        }
        int bestYear = Integer.MIN_VALUE;
        Integer kept = null;
        for (Map.Entry<String, String> e : PoliticsState.read(game).proposals().entrySet()) {
            String k = e.getKey();
            int cut = k.lastIndexOf('/');
            if (!k.startsWith(PREFIX) || cut < 0 || !e.getValue().startsWith(BLOCKED + "|")) {
                continue;
            }
            String head = k.substring(PREFIX.length(), cut); // body/competition
            int bodyCut = head.indexOf('/');
            int y = Integer.parseInt(k.substring(cut + 1));
            if (bodyCut < 0 || !head.substring(bodyCut + 1).equals(competition) || y > year || y <= bestYear) {
                continue;
            }
            bestYear = y;
            kept = Integer.valueOf(e.getValue().split("\\|", -1)[4]);
        }
        if (kept == null) {
            return null;
        }
        for (int y = bestYear + 1; y <= year; y++) {
            Integer a = dataSize.apply(y);
            Integer b = dataSize.apply(y - 1);
            if (a == null ? b != null : !a.equals(b)) {
                return null; // the data moved again: that change has its own vote
            }
        }
        return kept;
    }

    /** the daily step (Historical only): the day before a body's meeting, a sourced size change goes to the vote if the player blocks there */
    public static List<Message> daily(SaveGame game, LocalDate today, RandomSource rng, MessageManager messages) {
        return daily(game, today, rng, messages, Meetings.data());
    }

    public static List<Message> daily(SaveGame game, LocalDate today, RandomSource rng, MessageManager messages,
            LivingHistoryData data) {
        List<Message> sent = new ArrayList<>();
        if (game == null || today == null || rng == null || data == null || game.getCurrentClub() == null
                || FormatProposal.living(game) || !Committee.active(game)) {
            return sent;
        }
        String country = game.getCurrentClub().getCountry() != null ? game.getCurrentClub().getCountry().getDataId() : null;
        LocalDate morrow = today.plusDays(1);
        for (Body body : data.bodies()) {
            if (!body.alive(today) || !body.meets() || !morrow.equals(body.meeting(morrow.getYear()))
                    || !blocking(game, body)
                    || !AuthorityOverview.officesInCountry(data, country, body.id(), today)) {
                continue;
            }
            Message m = vote(game, body, morrow, rng, (lg, d) -> ReElectionManager.dataSize(game, lg, d));
            if (m != null) {
                sent.add(m);
                if (messages != null) {
                    messages.deliverMessage(m);
                }
            }
        }
        return sent;
    }

    /** the vote on the sourced change of the body's top league for the meeting {@code meeting}, or null when none is due */
    static Message vote(SaveGame game, Body body, LocalDate meeting, RandomSource rng,
            java.util.function.BiFunction<League, LocalDate, Integer> sourced) {
        League l = FormatProposal.leagueOf(game, body);
        String comp = l == null ? null : Leagues.dataIdOf(game, l);
        int year = meeting.getYear();
        LivingHistoryData.Electorate e = electorate(body, meeting);
        if (comp == null || e == null || minute(game, body.id(), comp, year) != null) {
            return null;
        }
        Integer after = sourced.apply(l, meeting);
        Integer before = sourced.apply(l, meeting.minusYears(1));
        if (after == null || before == null || after.equals(before)) {
            return null; // no sourced change dated this year (the year before the data begins is no change either)
        }
        int current = l.getLeagueClubs().size();
        Proposal p = new Proposal(body.id(), comp, year, after, 1, 0, 0, 0, null);
        List<BlocVote.Option> options = BlocVote.motion(FormatProposal.describe(p), FormatProposal.offer(p, current));
        BlocVote.Result r = Meetings.electorateVote(game, body.id(), body.country(), e, meeting, options,
                rng.fork("pol:" + body.id() + ":hist:" + comp + ":" + year));
        double yes = r.tally()[0];
        double no = r.tally()[1];
        double line = e.majority() > 0 ? e.majority() : 0.5;
        boolean tie = Math.abs(yes - no) < 1e-9;
        boolean carried = tie || (yes + no > 0 && yes / (yes + no) > line);
        int kept = before != null ? before : current;
        PoliticsState.of(game).proposals().put(key(body.id(), comp, year),
                (carried ? CARRIED : BLOCKED) + "|" + meeting + "|" + FormatProposal.fmtShare(yes) + "|"
                        + FormatProposal.fmtShare(no) + "|" + kept + "|" + after);
        StringBuilder text = new StringBuilder(
                LanguageModLoader.format(carried ? "hist_carried" : "hist_blocked", Bodies.nameOf(body, meeting), after, kept));
        BlocVote.Saved saved = BlocVote.decode(BlocVote.encode(meeting, r, options));
        for (BlocVote.SavedGroup g : saved.groups()) {
            text.append("\n\n").append(BlocVote.whyText(g, saved.winner(), saved.day()));
        }
        Message m = FormatProposal.letter(body.id(), LanguageModLoader.format("hist_title", Bodies.nameOf(body, meeting)), text.toString(),
                key(body.id(), comp, year), meeting.minusDays(1));
        m.setMessageType(MSG);
        return m;
    }
}
