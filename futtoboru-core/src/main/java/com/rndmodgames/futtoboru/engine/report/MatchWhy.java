package com.rndmodgames.futtoboru.engine.report;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.morale.Spirits;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.engine.team.TeamStrength;
import com.rndmodgames.futtoboru.engine.training.Training;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.engine.training.TrainingRules;

/**
 * PT-C02b: the two or three things that decided a match, per side, read from what the instant result already used
 * (the frozen sheets, {@link TeamStrength}, condition) and stored on the {@link Match} as cause codes
 * ({@code homeWhy}/{@code awayWhy}) when it is recorded, for every match. Pure: no engine change (D40-2).
 * Codes: {@code short:N}, {@code out_of_position:N}, {@code jaded}, {@code stronger}, {@code weaker},
 * {@code regular_missing:<playerId>}, {@code bold_shape}; MOR-03: {@code low_spirits} / {@code good_heart} (the
 * eleven's mean spirits past {@link Spirits#WHY_LOW} / {@link Spirits#WHY_HIGH}). All thresholds are placeholders (D30).
 */
public final class MatchWhy {

    public static final String SHORT = "short";
    public static final String OUT_OF_POSITION = "out_of_position";
    public static final String JADED = "jaded";
    public static final String STRONGER = "stronger";
    public static final String WEAKER = "weaker";
    public static final String REGULAR_MISSING = "regular_missing";
    public static final String BOLD_SHAPE = "bold_shape";
    /** MOR-03: "the men were low" (the eleven's mean spirits under {@code why-low}). */
    public static final String LOW_SPIRITS = "low_spirits";
    /** MOR-03: "the men were in good heart" (the eleven's mean spirits at or over {@code why-high}). */
    public static final String GOOD_HEART = "good_heart";

    /** Causes shown per side. */
    public static final int MAX_CAUSES = 3;
    /** Men out of their places before it counts as a cause (D30: placeholder). */
    public static final int OUT_OF_POSITION_MIN = 2;
    /** Within this share of the stronger side's overall, neither is "the stronger side" (D30: placeholder). */
    public static final double EVEN_MARGIN = 0.03;
    /** A regular: in the eleven in at least this many of the club's last {@link #RECENT} matches (D30: placeholder). */
    public static final int REGULAR_STARTS = 4;
    public static final int RECENT = 5;

    private MatchWhy() {
    }

    /**
     * The facts of one side that the causes are read from; {@code spirits}: -1 low, +1 in good heart, 0 neither
     * ({@link Spirits#why}).
     */
    public record Side(TeamStrength strength, boolean jaded, TeamShape shape, List<Long> regularsMissing,
            int spirits) {

        /** A side whose spirits are no cause. */
        public Side(TeamStrength strength, boolean jaded, TeamShape shape, List<Long> regularsMissing) {
            this(strength, jaded, shape, regularsMissing, 0);
        }
    }

    /** The cause codes of {@code mine} against {@code theirs}, most telling first, at most {@link #MAX_CAUSES}. */
    public static List<String> causes(Side mine, Side theirs) {
        List<String> out = new ArrayList<>();
        TeamStrength ms = mine.strength();
        if (ms != null && ms.men() > 0 && ms.men() < TeamShape.SLOTS) {
            out.add(SHORT + ":" + (TeamShape.SLOTS - ms.men()));
        }
        if (ms != null && ms.outOfPosition() >= OUT_OF_POSITION_MIN) {
            out.add(OUT_OF_POSITION + ":" + ms.outOfPosition());
        }
        if (mine.jaded()) {
            out.add(JADED);
        }
        if (mine.spirits() < 0) {
            out.add(LOW_SPIRITS);
        } else if (mine.spirits() > 0) {
            out.add(GOOD_HEART);
        }
        double m = ms != null ? ms.overall() : 0;
        double t = theirs.strength() != null ? theirs.strength().overall() : 0;
        double top = Math.max(m, t);
        if (top > 0 && Math.abs(m - t) > top * EVEN_MARGIN) {
            out.add(m > t ? STRONGER : WEAKER);
        }
        if (mine.regularsMissing() != null) {
            for (Long id : mine.regularsMissing()) {
                out.add(REGULAR_MISSING + ":" + id);
            }
        }
        if (mine.shape() != null && theirs.shape() != null && boldness(mine.shape()) > boldness(theirs.shape())) {
            out.add(BOLD_SHAPE);
        }
        return out.size() > MAX_CAUSES ? new ArrayList<>(out.subList(0, MAX_CAUSES)) : out;
    }

    /** Stores both sides' causes on a played match from its frozen sheets (before its injuries and condition cost). */
    public static void store(Match match, Club home, Club away) {
        if (match == null || match.getHomeSheet() == null || match.getAwaySheet() == null) {
            return;
        }
        Side h = sideOf(match, home, match.getHomeSheet());
        Side a = sideOf(match, away, match.getAwaySheet());
        match.setHomeWhy(causes(h, a));
        match.setAwayWhy(causes(a, h));
    }

    private static Side sideOf(Match match, Club club, TeamSheet sheet) {
        Map<Long, Player> squad = TeamSheets.squadById(club);
        List<Player> men = new ArrayList<>();
        for (Long id : sheet.selectedIds()) {
            Player p = squad.get(id);
            if (p != null) {
                men.add(p);
            }
        }
        List<Long> missing = new ArrayList<>();
        for (Long id : regulars(club, match)) {
            if (squad.containsKey(id) && !sheet.isSelected(id)) {
                missing.add(id);
            }
        }
        return new Side(TeamStrength.of(sheet, squad), Training.isJaded(men, TrainingRules.of(DatabaseLoader.getInstance())), sheet.getShape(), missing,
                Spirits.why(men));
    }

    /** The men in the club's eleven in {@link #REGULAR_STARTS} or more of its last {@link #RECENT} matches before this one. */
    static List<Long> regulars(Club club, Match match) {
        List<Long> out = new ArrayList<>();
        if (club == null || club.getId() == null || club.getPlayedMatches() == null) {
            return out;
        }
        List<Match> before = new ArrayList<>();
        for (Match m : club.getPlayedMatches()) {
            if (m != null && m != match && (m.getId() == null || !m.getId().equals(match.getId()))
                    && m.getMatchDateTime() != null && sheetOf(m, club) != null) {
                before.add(m);
            }
        }
        if (before.size() < REGULAR_STARTS) {
            return out;
        }
        before.sort(Comparator.comparing(Match::getMatchDateTime));
        Map<Long, Integer> starts = new HashMap<>();
        for (Match m : before.subList(Math.max(0, before.size() - RECENT), before.size())) {
            for (Long id : sheetOf(m, club).selectedIds()) {
                starts.merge(id, 1, Integer::sum);
            }
        }
        starts.forEach((id, n) -> {
            if (n >= REGULAR_STARTS) {
                out.add(id);
            }
        });
        out.sort(Comparator.naturalOrder());
        return out;
    }

    private static TeamSheet sheetOf(Match m, Club club) {
        return club.getId().equals(m.getHomeClubId()) ? m.getHomeSheet()
                : club.getId().equals(m.getAwayClubId()) ? m.getAwaySheet() : null;
    }

    /** How forward-heavy a shape is (the 1888 attacking shapes first). */
    private static int boldness(TeamShape shape) {
        return switch (shape) {
            case ONE_TWO_SEVEN -> 2;
            case TWO_TWO_SIX -> 1;
            default -> 0;
        };
    }

    /**
     * "three men out of their places; a tired eleven; they were the stronger side": the codes in words, or null when
     * there are none. {@code nameOf} gives a player's name from his id (a regular who was missing).
     */
    public static String line(List<String> codes, Function<Long, String> nameOf) {
        if (codes == null || codes.isEmpty()) {
            return null;
        }
        List<String> parts = new ArrayList<>();
        for (String code : codes) {
            String text = text(code, nameOf);
            if (text != null) {
                parts.add(text);
            }
        }
        return parts.isEmpty() ? null : String.join(LanguageModLoader.getValue("match_why_separator"), parts);
    }

    private static String text(String code, Function<Long, String> nameOf) {
        int colon = code.indexOf(':');
        String kind = colon < 0 ? code : code.substring(0, colon);
        String arg = colon < 0 ? null : code.substring(colon + 1);
        switch (kind) {
        case SHORT:
            return parse(arg) == 1 ? LanguageModLoader.getValue("match_why_short_one")
                    : LanguageModLoader.format("match_why_short", GameFormat.integer(parse(arg)));
        case OUT_OF_POSITION:
            return LanguageModLoader.format("match_why_out_of_position", GameFormat.integer(parse(arg)));
        case JADED:
            return LanguageModLoader.getValue("match_why_jaded");
        case LOW_SPIRITS:
            return LanguageModLoader.getValue("match_why_low_spirits");
        case GOOD_HEART:
            return LanguageModLoader.getValue("match_why_good_heart");
        case STRONGER:
            return LanguageModLoader.getValue("match_why_stronger");
        case WEAKER:
            return LanguageModLoader.getValue("match_why_weaker");
        case REGULAR_MISSING:
            String name = nameOf != null ? nameOf.apply(parse(arg)) : null;
            return name != null ? LanguageModLoader.format("match_why_regular_missing", name)
                    : LanguageModLoader.getValue("match_why_regular_missing_unnamed");
        case BOLD_SHAPE:
            return LanguageModLoader.getValue("match_why_bold_shape");
        default:
            return null;
        }
    }

    private static long parse(String arg) {
        try {
            return arg == null ? 0 : Long.parseLong(arg);
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
