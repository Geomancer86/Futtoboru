package com.rndmodgames.futtoboru.engine.cup;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * FA-QUAL65 (D78): the paper's line for each qualifying round of a national cup decided in the week: "The fourth
 * qualifying round sends Wealdstone, ... into the first round proper." A round is decided when each of its ties has a
 * club through (in a later round's tie or the draw pool), the day its last match (a replay too) was played. Only this
 * save's played matches are read (D17). The last qualifying round names every club through; an earlier one names the
 * first {@link #NAMED} and counts the rest.
 */
public final class CupQualifyingNews {

    /** Clubs named for a qualifying round before the last; the rest are counted (placeholder, D30). */
    public static final int NAMED = 6;

    private CupQualifyingNews() {
    }

    /** The lines of the qualifying rounds decided in [from, to), every cup of the save, in round order. */
    public static List<String> weekLines(SaveGame game, LocalDate from, LocalDate to, Function<String, String> text) {
        List<String> out = new ArrayList<>();
        if (game == null || game.getAllCups() == null) {
            return out;
        }
        for (Competition cup : game.getAllCups()) {
            if (cup == null || cup.isContinental() || cup.getEditions() == null) {
                continue;
            }
            for (CompetitionEdition edition : cup.getEditions()) {
                if (edition == null || edition.getId() == null || edition.getStartDate() == null
                        || edition.getQualifyingRounds() <= 0) {
                    continue;
                }
                out.addAll(editionLines(game, edition, from, to, text));
            }
        }
        return out;
    }

    static List<String> editionLines(SaveGame game, CompetitionEdition edition, LocalDate from, LocalDate to,
            Function<String, String> text) {
        List<String> out = new ArrayList<>();
        List<Match> all = TieState.editionMatches(game, edition.getId());
        int q = edition.getQualifyingRounds();
        for (int r = 1; r <= q; r++) {
            List<String> names = through(game, edition, all, r, from, to);
            if (names == null) {
                continue;
            }
            String clubs;
            if (r == q || names.size() <= NAMED) {
                clubs = join(names, text);
            } else {
                clubs = format(text.apply("paper_qual_and_others"), String.join(", ", names.subList(0, NAMED)),
                        names.size() - NAMED);
            }
            String next = r == q ? text.apply("paper_qual_next_proper")
                    : format(text.apply("paper_qual_next"), text.apply("paper_qual_round_" + Math.min(r + 1, 9)));
            out.add(format(text.apply("paper_qual_line"), text.apply("paper_qual_round_" + Math.min(r, 9)), clubs,
                    next));
        }
        return out;
    }

    /** The clubs through from qualifying round {@code r} (tie order), or null when it was not decided in [from, to). */
    static List<String> through(SaveGame game, CompetitionEdition edition, List<Match> all, int r, LocalDate from,
            LocalDate to) {
        List<Match> ties = new ArrayList<>();
        LocalDate decided = null;
        Set<Long> later = new HashSet<>(edition.getDrawPool());
        for (Match m : all) {
            if (m.getRound() == null) {
                continue;
            }
            if (m.getRound() > r) {
                later.add(m.getHomeClubId());
                later.add(m.getAwayClubId());
            } else if (m.getRound() == r) {
                if (!Boolean.TRUE.equals(m.getIsPlayed())) {
                    if (!CupBracketManager.isFollowUp(m)) {
                        ties.add(m);
                    }
                    continue;
                }
                LocalDate d = m.getMatchDateTime() != null ? m.getMatchDateTime().toLocalDate() : null;
                decided = d == null || (decided != null && decided.isAfter(d)) ? decided : d;
                if (!CupBracketManager.isFollowUp(m)) {
                    ties.add(m);
                }
            }
        }
        if (ties.isEmpty() || decided == null || decided.isBefore(from) || !decided.isBefore(to)) {
            return null;
        }
        ties.sort(Comparator.comparing((Match m) -> m.getBracketPosition() != null ? m.getBracketPosition() : 0)
                .thenComparing(Match::getId));
        List<String> names = new ArrayList<>();
        for (Match tie : ties) {
            Long winner = later.contains(tie.getHomeClubId()) ? tie.getHomeClubId()
                    : later.contains(tie.getAwayClubId()) ? tie.getAwayClubId() : null;
            if (winner == null) {
                return null; // a tie still open (a replay to come)
            }
            Club c = game.getClubById(winner);
            names.add(c != null && c.getName() != null ? c.getName() : String.valueOf(winner));
        }
        return names;
    }

    private static String join(List<String> names, Function<String, String> text) {
        if (names.size() <= 1) {
            return String.join("", names);
        }
        return format(text.apply("paper_qual_and"), String.join(", ", names.subList(0, names.size() - 1)),
                names.get(names.size() - 1));
    }

    private static String format(String pattern, Object... args) {
        String out = pattern;
        for (int i = 0; i < args.length; i++) {
            out = out.replace("{" + i + "}", String.valueOf(args[i]));
        }
        return out;
    }
}
