package com.rndmodgames.futtoboru.engine.simulation;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.HurtCall;
import com.rndmodgames.futtoboru.data.IntervalWord;
import com.rndmodgames.futtoboru.data.MatchInjury;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.StandingOrder;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.injuries.HurtMen;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.tactics.CaptainsBooks;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.engine.training.Training;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.engine.training.TrainingRules;

/**
 * MATCH-02: who says which word at the change of ends, pure and without draws (D31: one function for every club).
 * The secretary's side says the word he chose at the interval, or else his captain applies the standing order on the
 * sheet ({@link StandingOrder#resolve}); an AI side's captain (and his own while the sheet is still the selector's) reads the score ({@link #aiWord}): behind, he throws men
 * forward; ahead, he keeps it tight; level, he says nothing (the two meet halfway, so the goals a game stay inside the
 * CAL-00 bands). The rule is a <b>placeholder</b> (D30). MATCH-03: each man hurt in the first half who can stand is
 * kept on, sent to the wing or taken off by the secretary's call, else by the trainer's advice ({@link #callsFor}).
 *
 * <p>TAC-05: a side whose sheet carries a captain's book (any club, D31) has it read here ({@link #bookAt},
 * {@code CaptainsBooks.atInterval}): its word replaces the standing order (an old standing order is a book of one
 * trigger) and the AI captain's reading, its plan or step puts a tactic in force for the second half, and its hurt-man
 * call stands in for the trainer's advice. The secretary's own word at the interval still wins. An empty book changes
 * nothing: the old rule above, bit for bit.
 */
public final class IntervalWords {

    private IntervalWords() {
    }

    /** Every side an AI captain (the calibration sample with AI words on). */
    public static final IntervalHook AI = hook(null, null);

    /**
     * The word an AI captain says at the change.
     *
     * @param goalsFor     his side's goals at half time
     * @param goalsAgainst the other side's
     * @return the word, or null (nothing said: level)
     */
    public static IntervalWord aiWord(int goalsFor, int goalsAgainst) {
        int lead = goalsFor - goalsAgainst;
        if (lead < 0) {
            return IntervalWord.ATTACK;
        }
        return lead > 0 ? IntervalWord.TIGHT : null;
    }

    /**
     * The word one side carries into the second half.
     *
     * @param state        the match at the change of ends
     * @param home         the home side, else the away side
     * @param playerClubId the secretary's club (null: every side is an AI side)
     * @param said         the word the secretary chose at the interval for his side, null to leave it to the standing
     *                     order
     */
    public static IntervalWord wordFor(HalfTime state, boolean home, Long playerClubId, IntervalWord said) {
        return wordFor(state, home, playerClubId, said, bookAt(state, home));
    }

    /** TAC-05: the word with the side's book already read ({@link #bookAt}). */
    static IntervalWord wordFor(HalfTime state, boolean home, Long playerClubId, IntervalWord said,
            CaptainsBooks.AtInterval book) {
        int goalsFor = home ? state.homeGoals() : state.awayGoals();
        int goalsAgainst = home ? state.awayGoals() : state.homeGoals();
        Club club = home ? state.fixture().home() : state.fixture().away();
        boolean mine = playerClubId != null && club != null && playerClubId.equals(club.getId());
        if (mine && said != null) {
            return said;
        }
        if (book.active()) {
            return book.word();
        }
        if (mine && !untouched(home ? state.fixture().homeSheet() : state.fixture().awaySheet())) {
            return null; // no book, no standing order: the captain says nothing
        }
        return aiWord(goalsFor, goalsAgainst);
    }

    /**
     * SHEET-WORD (D31): the way of playing is still the selector's, with no standing order: the captain then reads the
     * score as any AI captain does, so an untouched club plays like its AI self.
     */
    private static boolean untouched(TeamSheet sheet) {
        return sheet != null && sheet.isSelectorTactic()
                && sheet.getStandingOrder() == com.rndmodgames.futtoboru.data.StandingOrder.NONE;
    }

    /**
     * TAC-05: the side's captain's book read at the change of ends ({@code CaptainsBooks.atInterval}) on the side's own
     * book stream; {@code AtInterval.NONE} (no draw) for a side with no book.
     */
    public static CaptainsBooks.AtInterval bookAt(HalfTime state, boolean home) {
        return bookAt(state, home, c -> 0);
    }

    /** CAREER-08: as {@link #bookAt}, the club's secretary's dressing-room shift on the captain's shares by club */
    public static CaptainsBooks.AtInterval bookAt(HalfTime state, boolean home,
            java.util.function.ToDoubleFunction<Club> shift) {
        MatchFixture f = state.fixture();
        TeamSheet sheet = home ? f.homeSheet() : f.awaySheet();
        if (sheet == null || sheet.getCaptainsBook().isEmpty()) {
            return CaptainsBooks.AtInterval.NONE;
        }
        Club club = home ? f.home() : f.away();
        List<MatchInjury> hurt = home ? state.homeHurt() : state.awayHurt();
        // the men gone off by the break: hurt and not standing
        List<MatchInjury> standing = HurtMen.standingAtInterval(hurt);
        Set<Long> off = new HashSet<>();
        for (MatchInjury i : hurt) {
            if (!standing.contains(i)) {
                off.add(i.getPersonId());
            }
        }
        int goalsFor = home ? state.homeGoals() : state.awayGoals();
        int goalsAgainst = home ? state.awayGoals() : state.homeGoals();
        boolean againstWind = state.toss() != null && state.toss().windWith(2) == (home ? -1 : 1);
        Surface surface = f.weather() != null ? f.weather().surface() : null;
        CaptainsBooks.Situation s = new CaptainsBooks.Situation(goalsFor, goalsAgainst, againstWind,
                surface == Surface.MUDDY, surface == Surface.FROZEN, !hurt.isEmpty(),
                !(home ? state.awayScorerIds() : state.homeScorerIds()).isEmpty());
        RandomSource root = state.book() != null ? state.book()
                : RandomSource.seeded(f.matchKey() != null ? f.matchKey().hashCode() : 0).fork("book");
        return CaptainsBooks.atInterval(sheet, club, s, CaptainsBooks.captainOf(sheet, club, off),
                root.fork(home ? "home" : "away"), club == null ? 0 : shift.applyAsDouble(club));
    }

    /**
     * The hook of the game's instant result: both sides' words by {@link #wordFor}.
     *
     * @param playerClubId the secretary's club, null when he has none (all sides AI)
     * @param said         the word he chose at the interval, null for his standing order
     */
    public static IntervalHook hook(Long playerClubId, IntervalWord said) {
        return hook(playerClubId, said, Map.of());
    }

    /**
     * MATCH-03: the hook with the secretary's calls on his hurt men ({@code calls} by person id; a man not named gets
     * the trainer's advice, as every man of an AI side does, {@link #callsFor}).
     */
    public static IntervalHook hook(Long playerClubId, IntervalWord said, Map<Long, HurtCall> calls) {
        return hook(playerClubId, said, calls, c -> 0);
    }

    /** CAREER-08: the hook with each club's secretary's dressing-room shift on its captain's shares */
    public static IntervalHook hook(Long playerClubId, IntervalWord said, Map<Long, HurtCall> calls,
            java.util.function.ToDoubleFunction<Club> shift) {
        return hook(playerClubId, said, calls, null, shift);
    }

    /**
     * SUB-07: the hook with the secretary's tactical substitution for his side ({@code sub}; null: the trainer's plan,
     * as every AI side's, {@code InstantSubstitutes.Plan}).
     */
    public static IntervalHook hook(Long playerClubId, IntervalWord said, Map<Long, HurtCall> calls,
            InstantSubstitutes.Order sub, java.util.function.ToDoubleFunction<Club> shift) {
        return hook(playerClubId, said, calls, sub, shift, List.of());
    }

    /**
     * TAC66-14 (INST-PAR): the hook with the secretary's step orders for his side given at the interval
     * ({@code steps}: catalogue step codes, {@code TacticSteps#code}; empty: none): the second half plays his side's
     * tactic in force (the book's, else the sheet's) with those steps, as the watched match plays a STEP order.
     */
    public static IntervalHook hook(Long playerClubId, IntervalWord said, Map<Long, HurtCall> calls,
            InstantSubstitutes.Order sub, java.util.function.ToDoubleFunction<Club> shift, List<Integer> steps) {
        return state -> {
            CaptainsBooks.AtInterval home = bookAt(state, true, shift);
            CaptainsBooks.AtInterval away = bookAt(state, false, shift);
            return new IntervalDecisions(wordFor(state, true, playerClubId, said, home),
                    wordFor(state, false, playerClubId, said, away),
                    callsFor(state, true, playerClubId, calls, home.hurtCall()),
                    callsFor(state, false, playerClubId, calls, away.hurtCall()),
                    stepped(state, true, playerClubId, home.tactic(), steps),
                    stepped(state, false, playerClubId, away.tactic(), steps),
                    mine(state, true, playerClubId) ? sub : null, mine(state, false, playerClubId) ? sub : null);
        };
    }

    /**
     * TAC66-14: the second half's tactic for one side: the book's ({@code book}, null: unchanged), with the
     * secretary's interval steps on his own side put in force over it (or over the sheet's tactic).
     */
    static com.rndmodgames.futtoboru.data.Tactic stepped(HalfTime state, boolean home, Long playerClubId,
            com.rndmodgames.futtoboru.data.Tactic book, List<Integer> steps) {
        if (steps == null || steps.isEmpty() || !mine(state, home, playerClubId)) {
            return book;
        }
        TeamSheet sheet = home ? state.fixture().homeSheet() : state.fixture().awaySheet();
        com.rndmodgames.futtoboru.data.Tactic base = book != null ? book : sheet != null ? sheet.getTactic() : null;
        com.rndmodgames.futtoboru.data.Tactic out = com.rndmodgames.futtoboru.engine.tactics.TacticSteps.withSteps(
                base, com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue.loadDefault(), steps);
        return out == base ? book : out;
    }

    /** SUB-07: true when the side is the secretary's club. */
    private static boolean mine(HalfTime state, boolean home, Long playerClubId) {
        Club club = home ? state.fixture().home() : state.fixture().away();
        return playerClubId != null && club != null && playerClubId.equals(club.getId());
    }

    /**
     * MATCH-03: what becomes of each of one side's men hurt in the first half who can still stand
     * ({@link HurtMen#standingAtInterval}): the secretary's call for a man of his side when he made one, else the
     * trainer's advice from the man's condition ({@link #trainerCall}); the same function for every club (D31). Empty
     * when nobody is hurt (the second half is then MATCH-02's bit for bit).
     */
    public static Map<Long, HurtCall> callsFor(HalfTime state, boolean home, Long playerClubId,
            Map<Long, HurtCall> said) {
        return callsFor(state, home, playerClubId, said, null);
    }

    /** TAC-05: as {@link #callsFor(HalfTime, boolean, Long, Map)}, the book's call (if any) before the trainer's. */
    static Map<Long, HurtCall> callsFor(HalfTime state, boolean home, Long playerClubId, Map<Long, HurtCall> said,
            HurtCall book) {
        List<MatchInjury> hurt = home ? state.homeHurt() : state.awayHurt();
        List<MatchInjury> standing = HurtMen.standingAtInterval(hurt);
        if (standing.isEmpty()) {
            return Map.of();
        }
        Club club = home ? state.fixture().home() : state.fixture().away();
        boolean mine = playerClubId != null && club != null && playerClubId.equals(club.getId());
        // SUB-04: where the rules allow the substitute for a man, the trainer advises it (every side, D31)
        InstantSubstitutes.AtInterval bench = InstantSubstitutes.atInterval(state.fixture(), home);
        Map<Long, HurtCall> out = new LinkedHashMap<>();
        for (MatchInjury i : standing) {
            boolean offered = bench.offers(i.getPersonId());
            HurtCall call = mine && said != null ? said.get(i.getPersonId()) : null;
            if (call == null) {
                call = book; // TAC-05: the captain's book
            }
            if (call == HurtCall.SUBSTITUTE && !offered) {
                call = null; // SUB-04: the rules or the bench refuse it
            }
            out.put(i.getPersonId(), call != null ? call : trainerCall(club, i.getPersonId(), offered));
        }
        return out;
    }

    /** MATCH-03: the trainer's advice for a man of the club, from his condition ({@link HurtMen#advice}). */
    public static HurtCall trainerCall(Club club, Long personId) {
        return trainerCall(club, personId, false);
    }

    /**
     * SUB-04: the trainer's advice for a man of the club when the rules allow the substitute for him
     * ({@code substitute}): the substitute; else from his condition ({@link HurtMen#advice(double, boolean)}).
     */
    public static HurtCall trainerCall(Club club, Long personId, boolean substitute) {
        Player p = playerOf(club, personId);
        return HurtMen.advice(p != null ? Training.conditionOf(p, TrainingRules.of(DatabaseLoader.getInstance()))
                : HurtMen.ADVICE_KEEP_FROM, substitute);
    }

    /** The club's man with that person id, or null. */
    public static Player playerOf(Club club, Long personId) {
        if (club != null && club.getPlayers() != null && personId != null) {
            for (Player p : club.getPlayers()) {
                if (p != null && p.getPerson() != null && personId.equals(p.getPerson().getId())) {
                    return p;
                }
            }
        }
        return null;
    }

    /**
     * MATCH-02: did the word work, for the captain's full-time line. Keep it tight works when nothing was let in after
     * the change; Go at them when the side won the second half; Steady on when it did not lose it.
     *
     * @return true / false, or null when there is nothing to say (no word, Say nothing)
     */
    public static Boolean worked(IntervalWord word, int secondFor, int secondAgainst) {
        if (word == null) {
            return null;
        }
        return switch (word) {
            case TIGHT -> secondAgainst == 0;
            case ATTACK -> secondFor > secondAgainst;
            case STEADY -> secondFor >= secondAgainst;
            case SILENT -> null;
        };
    }
}
