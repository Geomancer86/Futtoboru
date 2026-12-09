package com.rndmodgames.futtoboru.engine.morale;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * MD-01d (MATCH_DAY 1.5): a word to the men before kick-off. Four choices, said through {@link #choose} by every
 * secretary (the player's from the hub, the AI's at kick-off by {@link #aiChoice}, D31). The word is kept on the match
 * ({@link Match#getHomeWord()}) and moves the spirits of the eleven on the Monday after it ({@link Spirits#weekly}
 * reads {@link #spiritsDelta}), by the result and by how the men took the last word: the same word again carries
 * less ({@link #STALE}), and steadying them after a word that stung mends it. It never reaches the result (the
 * instant result reads only the sheets; MATCH-02 later). Pure, no draws. Sizes are placeholders (D30).
 */
public final class DressingRoomWord {

    public static final String NOTHING = "nothing";
    public static final String STEADY = "steady";
    public static final String MORE = "more";
    public static final String TOWN = "town";
    /** RIV-01b: the word only a derby offers, "for the town" (spirits only, with a sting on a draw or a defeat). */
    public static final String DERBY = "derby";

    /** The four choices, in the order the card shows them. */
    public static final List<String> KINDS = List.of(NOTHING, STEADY, MORE, TOWN);

    /** RIV-01b: the spirits rules (morale/rules.json) of the derby word: a win, a draw, a defeat (placeholders). */
    static final String DERBY_WIN_RULE = "derby-word-win";
    static final String DERBY_DRAW_RULE = "derby-word-draw";
    static final String DERBY_LOSS_RULE = "derby-word-loss";

    /** Spirits per man of the eleven: [win, draw, loss] by word (placeholders, D30). */
    static final double[] STEADY_EFFECT = { 0.5, 0.5, 1.5 };
    static final double[] MORE_EFFECT = { 3.0, 0.0, -2.0 };
    static final double[] TOWN_EFFECT = { 4.0, -1.5, -4.0 };
    /** Steadying them right after a word that stung (placeholder). */
    static final double MENDS = 1.0;
    /** A lift is divided by (1 + STALE x times in a row the same word was said before). */
    static final double STALE = 1.0;
    /** An AI secretary steadies a squad whose mean spirits are under this (placeholder). */
    static final double AI_LOW_SPIRITS = 45.0;

    private DressingRoomWord() {
    }

    /** @return true when {@code kind} is one of the four */
    public static boolean isKind(String kind) {
        return kind != null && (KINDS.contains(kind) || DERBY.equals(kind));
    }

    /** RIV-01b: the words the card offers: the four, and "for the town" on a derby only. */
    public static List<String> kindsFor(boolean derby) {
        if (!derby) {
            return KINDS;
        }
        List<String> out = new ArrayList<>(KINDS);
        out.add(DERBY);
        return out;
    }

    /**
     * RIV-01b: {@link #choose} for a match of the save: the derby word is kept only when the match is a derby.
     *
     * @return false as {@link #choose}, and when the word is the derby word and the match is no derby
     */
    public static boolean chooseIn(SaveGame game, Match match, Club club, String kind) {
        if (DERBY.equals(kind) && !com.rndmodgames.futtoboru.engine.fans.Derbies.isDerby(game, match)) {
            return false;
        }
        return choose(match, club, kind);
    }

    /**
     * The one function every secretary says his word through: kept on the match for his side.
     *
     * @return false when the club is not a side of the match, the match is played or the kind is unknown
     */
    public static boolean choose(Match match, Club club, String kind) {
        if (match == null || club == null || club.getId() == null || !isKind(kind)
                || Boolean.TRUE.equals(match.getIsPlayed())) {
            return false;
        }
        if (club.getId().equals(match.getHomeClubId())) {
            match.setHomeWord(kind);
        } else if (club.getId().equals(match.getAwayClubId())) {
            match.setAwayWord(kind);
        } else {
            return false;
        }
        return true;
    }

    /** @return the club's word for this match, or null */
    public static String wordOf(Match match, Club club) {
        if (match == null || club == null || club.getId() == null) {
            return null;
        }
        if (club.getId().equals(match.getHomeClubId())) {
            return match.getHomeWord();
        }
        return club.getId().equals(match.getAwayClubId()) ? match.getAwayWord() : null;
    }

    /**
     * The spirits one word gives each man of the eleven.
     *
     * @param mine      the side's goals
     * @param theirs    the other side's goals
     * @param repeats   times in a row the same word was said in the club's matches just before
     * @param lastDelta what the last word gave (negative: it stung), 0 when none
     */
    public static double effect(String kind, int mine, int theirs, int repeats, double lastDelta) {
        double[] row = switch (kind == null ? NOTHING : kind) {
            case STEADY -> STEADY_EFFECT;
            case MORE -> MORE_EFFECT;
            case TOWN -> TOWN_EFFECT;
            case DERBY -> derbyRow();
            default -> null;
        };
        if (row == null) {
            return 0;
        }
        double d = row[mine > theirs ? 0 : mine == theirs ? 1 : 2];
        if (STEADY.equals(kind) && lastDelta < 0) {
            d += MENDS;
        }
        if (d > 0 && repeats > 0) {
            d /= 1.0 + STALE * repeats; // no stacking the same speech every week: a lift wears thin, a sting does not
        }
        return d;
    }

    private static double[] derbyRow() {
        java.util.Map<String, Double> r = Spirits.rules();
        return new double[] { r.get(DERBY_WIN_RULE), r.get(DERBY_DRAW_RULE), r.get(DERBY_LOSS_RULE) };
    }

    /** How a word went down with the men, for the hub and the trainer's note. */
    public record Taken(String kind, int repeats, double delta) {

        /** @return the bundle key of how the men took it */
        public String tookKey() {
            if (kind == null || NOTHING.equals(kind)) {
                return "word_took_result";
            }
            if (delta < 0) {
                return "word_took_hard";
            }
            if (repeats > 0) {
                return "word_took_stale";
            }
            return delta > 0 ? "word_took_well" : "word_took_flat";
        }
    }

    /**
     * What the club's word before this played match gives each man of its eleven (0 for none, or when the match was
     * not played). Walks the club's played matches in date order up to it, so repeats and a word that stung count.
     */
    public static double spiritsDelta(Club club, Match match) {
        Taken t = taken(club, match);
        return t == null ? 0 : t.delta();
    }

    /** @return how the club's word before this played match went down, or null when it is not among its played */
    public static Taken taken(Club club, Match match) {
        String prev = null;
        int repeats = 0;
        double lastDelta = 0;
        for (Match m : played(club)) {
            String kind = wordOf(m, club);
            int rep = kind != null && !NOTHING.equals(kind) && kind.equals(prev) ? repeats + 1 : 0;
            boolean home = club.getId().equals(m.getHomeClubId());
            int mine = goals(home ? m.getHomeGoals() : m.getAwayGoals());
            int theirs = goals(home ? m.getAwayGoals() : m.getHomeGoals());
            double d = effect(kind, mine, theirs, rep, lastDelta);
            if (m == match) {
                return new Taken(kind, rep, d);
            }
            prev = kind;
            repeats = rep;
            lastDelta = kind == null || NOTHING.equals(kind) ? 0 : d;
        }
        return null;
    }

    /** @return how the club's last word (its latest played match) went down, or null before any */
    public static Taken lastTaken(Club club) {
        List<Match> all = played(club);
        return all.isEmpty() ? null : taken(club, all.get(all.size() - 1));
    }

    /** @return times in a row {@code kind} would have been said, after the club's played matches */
    public static int repeatsIfSaid(Club club, String kind) {
        if (kind == null || NOTHING.equals(kind)) {
            return 0;
        }
        Taken last = lastTaken(club);
        return last != null && kind.equals(last.kind()) ? last.repeats() + 1 : 0;
    }

    /**
     * The AI secretary's choice, from the club's state alone (D31, no draws): steady them when the last word stung or
     * spirits are low; at home remind them what the town expects, away ask for more; never the same word twice in a
     * row (then he says nothing, or steadies them).
     */
    public static String aiChoice(Club club, boolean home) {
        Taken last = lastTaken(club);
        String want;
        if (last != null && last.delta() < 0) {
            want = STEADY;
        } else if (meanSpirits(club) < AI_LOW_SPIRITS) {
            want = STEADY;
        } else {
            want = home ? TOWN : MORE;
        }
        if (last != null && want.equals(last.kind())) {
            want = STEADY.equals(want) ? NOTHING : STEADY;
        }
        return want;
    }

    /** At kick-off: each AI side without a word says one, through {@link #choose} (the player's side never). */
    public static void atKickOff(Match match, Club home, Club away, SaveGame game) {
        aiSide(match, home, true, game);
        aiSide(match, away, false, game);
    }

    private static void aiSide(Match match, Club club, boolean home, SaveGame game) {
        if (club == null || TeamSheets.isManaged(club, game)) {
            return;
        }
        if ((home ? match.getHomeWord() : match.getAwayWord()) == null) {
            choose(match, club, aiChoice(club, home));
        }
    }

    static double meanSpirits(Club club) {
        if (club.getPlayers() == null || club.getPlayers().isEmpty()) {
            return Spirits.rules().get(Spirits.LEVEL);
        }
        double sum = 0;
        int n = 0;
        for (Player p : club.getPlayers()) {
            if (p != null) {
                sum += Spirits.of(p);
                n++;
            }
        }
        return n == 0 ? Spirits.rules().get(Spirits.LEVEL) : sum / n;
    }

    private static List<Match> played(Club club) {
        List<Match> out = new ArrayList<>();
        if (club == null || club.getId() == null || club.getPlayedMatches() == null) {
            return out;
        }
        for (Match m : club.getPlayedMatches()) {
            if (m != null && m.getMatchDateTime() != null && Boolean.TRUE.equals(m.getIsPlayed())) {
                out.add(m);
            }
        }
        out.sort(Comparator.comparing(Match::getMatchDateTime));
        return out;
    }

    private static int goals(Integer g) {
        return g == null ? 0 : g;
    }

    /** @return the bundle key of a word's name */
    public static String nameKey(String kind) {
        return "word_name_" + (isKind(kind) ? kind : NOTHING);
    }

    /** @return the bundle key of a word's honest line (what it does, in words) */
    public static String effectKey(String kind) {
        return "word_effect_" + (isKind(kind) ? kind : NOTHING);
    }
}
