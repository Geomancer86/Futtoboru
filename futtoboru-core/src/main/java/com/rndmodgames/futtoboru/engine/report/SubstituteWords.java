package com.rndmodgames.futtoboru.engine.report;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Substitution;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.era.PostwarRules;
import com.rndmodgames.futtoboru.engine.team.Bench;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * SUB-06 (D73, docs/design/ERA_RULES_1946_1966.md 6.5): the substitutes in words, read from the stored match (the
 * frozen sheets' benches and {@link Match#getSubstitutions()}), so old matches and the AI clubs' matches read alike.
 * <ul>
 * <li>Line-ups ({@link #lineUp}): a used substitute reads "Peacock for Charlton 43'", a named man who did not come on
 * "Sub: Peacock (12)" (the number from the era's {@code kit.substituteNumber}, left out when it is 0).</li>
 * <li>The report ({@link #reportLines}): "Charlton could not continue after 43 minutes and Peacock came on in his
 * place"; the keeper's case and a change for any reason have their own sentence, and a keeper replaced by an outfield
 * substitute names the man who went in goal (SUB-05d: "Smith went in goal; Jones came on for Rose 43'"); a man whose substitute the
 * foreigners-per-sheet limit refused has one too (FIX-UI65), and so has a tactical order given at the interval and not
 * carried out (FIX-SUBORDER), and so has the manager's order in the watched match the referee would not allow
 * (TAC65-08, a {@code SUB_REFUSED} event of the stored log: {@code SubstitutionSystem.Refusal.key()}).</li>
 * </ul>
 * A match with no bench on either sheet (every match before 1965) has no lines at all, so nothing older changes.
 */
public final class SubstituteWords {

    private SubstituteWords() {
    }

    /** @return true when either sheet named a substitute (the result screen's Substitutes block shows only then) */
    public static boolean hasBench(Match match) {
        return match != null && (!bench(match.getHomeSheet()).isEmpty() || !bench(match.getAwaySheet()).isEmpty());
    }

    /** @return the side's substitutions in the order they were made (never null) */
    public static List<Substitution> made(Match match, Long clubId) {
        List<Substitution> out = new ArrayList<>();
        if (match == null || clubId == null) {
            return out;
        }
        for (Substitution s : match.getSubstitutions()) {
            if (s != null && clubId.equals(s.getClubId())) {
                out.add(s);
            }
        }
        return out;
    }

    /** @return the men the side named on its bench who never came on, in bench order (never null) */
    public static List<Long> unused(Match match, boolean home) {
        List<Long> out = new ArrayList<>();
        if (match == null) {
            return out;
        }
        Long clubId = home ? match.getHomeClubId() : match.getAwayClubId();
        List<Long> on = new ArrayList<>();
        for (Substitution s : made(match, clubId)) {
            on.add(s.getOnId());
        }
        for (Long id : bench(home ? match.getHomeSheet() : match.getAwaySheet())) {
            if (!on.contains(id)) {
                out.add(id);
            }
        }
        return out;
    }

    /**
     * The side's substitutes as the line-up prints them: each change made, in order ("Peacock for Charlton 43'"), then
     * each named man who did not come on ("Sub: Peacock (12)"). Empty when the side named nobody.
     */
    public static List<String> lineUp(SaveGame game, Match match, boolean home, Function<String, String> text) {
        List<String> lines = new ArrayList<>();
        if (match == null) {
            return lines;
        }
        Long clubId = home ? match.getHomeClubId() : match.getAwayClubId();
        Club club = game != null && clubId != null ? game.getClubById(clubId) : null;
        for (Substitution s : made(match, clubId)) {
            // SUB-05d: a keeper replaced by an outfield substitute says who went in goal
            String key = s.getKeeperId() != null ? "match_sub_keeper_gloves"
                    : s.getReason() == Substitution.Reason.KEEPER ? "match_sub_keeper" : "match_sub_on";
            lines.add(fill(text.apply(key), name(club, s.getOnId()), name(club, s.getOffId()), minute(s),
                    name(club, s.getKeeperId())));
        }
        int number = number(match, game);
        for (Long id : unused(match, home)) {
            lines.add(number > 0 ? fill(text.apply("match_sub_unused_number"), name(club, id), String.valueOf(number))
                    : fill(text.apply("match_sub_unused"), name(club, id)));
        }
        return lines;
    }

    /** The report's sentences on the substitutions, both sides, in the order they were made (empty when none). */
    public static List<String> reportLines(SaveGame game, Match match, Function<String, String> text) {
        List<String> lines = new ArrayList<>();
        if (match == null) {
            return lines;
        }
        for (Substitution s : match.getSubstitutions()) {
            if (s == null) {
                continue;
            }
            Club club = game != null && s.getClubId() != null ? game.getClubById(s.getClubId()) : null;
            String key = s.getKeeperId() != null ? "match_sub_report_keeper_gloves" // SUB-05d: who went in goal
                    : s.getReason() == Substitution.Reason.KEEPER ? "match_sub_report_keeper"
                            : s.getReason() == Substitution.Reason.TACTICAL ? "match_sub_report_tactical"
                                    : "match_sub_report_injury";
            lines.add(fill(text.apply(key), name(club, s.getOnId()), name(club, s.getOffId()), minute(s),
                    club != null ? String.valueOf(club.getName()) : "?", name(club, s.getKeeperId())));
        }
        // FIX-UI65: a man whose substitute the foreigners-per-sheet limit refused at the interval (FIX-QUOTA2) stayed on
        for (Long personId : match.getSubsRefused()) {
            Club club = null;
            Player man = null;
            for (Long clubId : new Long[] { match.getHomeClubId(), match.getAwayClubId() }) {
                Club c = game != null && clubId != null ? game.getClubById(clubId) : null;
                Player p = byPerson(c, personId);
                if (p != null && man == null) {
                    club = c;
                    man = p;
                }
            }
            String surname = man != null ? MatchVoices.surname(man) : null;
            lines.add(fill(text.apply("match_sub_report_quota"), surname != null ? surname : "?",
                    club != null ? String.valueOf(club.getName()) : "?"));
        }
        // FIX-SUBORDER: a tactical order given at the interval and not carried out: the substitute had already gone on
        // for a hurt man, or the referee would not allow it
        for (Substitution d : match.getSubOrdersDropped()) {
            if (d == null) {
                continue;
            }
            Club club = game != null && d.getClubId() != null ? game.getClubById(d.getClubId()) : null;
            boolean used = false;
            for (Substitution s : made(match, d.getClubId())) {
                used |= s.getReason() != Substitution.Reason.TACTICAL;
            }
            lines.add(fill(text.apply(used ? "match_sub_report_order_used" : "match_sub_report_order_refused"),
                    name(club, d.getOnId()), name(club, d.getOffId()),
                    club != null ? String.valueOf(club.getName()) : "?"));
        }
        lines.addAll(refusedOrderLines(game, match, text));
        return lines;
    }

    /**
     * GP-04: the paper's line for each substitute who came on for {@code club} in {@code match}, in order ("Smith came
     * on for the injured Byrne after 34 minutes"; a tactical change drops "the injured"). Empty when none.
     */
    public static List<String> paperLines(SaveGame game, Match match, Club club, Function<String, String> text) {
        List<String> lines = new ArrayList<>();
        if (match == null || club == null) {
            return lines;
        }
        for (Substitution s : made(match, club.getId())) {
            String key = s.getReason() == Substitution.Reason.TACTICAL ? "match_paper_sub_tactical"
                    : "match_paper_sub_injury";
            lines.add(fill(text.apply(key), name(club, s.getOnId()), name(club, s.getOffId()), minute(s)));
        }
        return lines;
    }

    /**
     * TAC65-08: one line per manager's substitute order the referee would not allow in the ECS match (its
     * {@code SUB_REFUSED} events), in the order refused; empty for a match without one (every instant result).
     */
    public static List<String> refusedOrderLines(SaveGame game, Match match, Function<String, String> text) {
        List<String> lines = new ArrayList<>();
        com.rndmodgames.futtoboru.match.ecs.events.MatchEventLog log = match == null || match.getEventLog() == null
                ? null : MatchEvents.of(match);
        if (log == null) {
            return lines;
        }
        com.rndmodgames.futtoboru.match.ecs.body.SubstitutionSystem.Refusal[] whys =
                com.rndmodgames.futtoboru.match.ecs.body.SubstitutionSystem.Refusal.values();
        for (int i = 0; i < log.size(); i++) {
            if (log.type(i) != com.rndmodgames.futtoboru.match.ecs.events.MatchEventType.SUB_REFUSED) {
                continue;
            }
            com.rndmodgames.futtoboru.match.ecs.events.MatchEvent e = log.get(i);
            int why = e.data() >> 8;
            if (e.side() == null || why < 0 || why >= whys.length) {
                continue;
            }
            boolean home = e.side() == com.rndmodgames.futtoboru.match.ecs.pitch.Team.HOME;
            Long clubId = home ? match.getHomeClubId() : match.getAwayClubId();
            Club club = game != null && clubId != null ? game.getClubById(clubId) : null;
            List<Long> named = bench(home ? match.getHomeSheet() : match.getAwaySheet());
            int place = e.data() & 0xFF;
            String off = MatchEvents.surname(game, match, e.actor());
            lines.add(fill(text.apply(whys[why].key()), off != null ? off : "?",
                    name(club, place < named.size() ? named.get(place) : null),
                    club != null ? String.valueOf(club.getName()) : "?"));
        }
        return lines;
    }

    /** FIX-UI65: the club's man with this person id, null when he is not on its books. */
    private static Player byPerson(Club club, Long personId) {
        if (club != null && club.getPlayers() != null && personId != null) {
            for (Player p : club.getPlayers()) {
                if (p != null && p.getPerson() != null && personId.equals(p.getPerson().getId())) {
                    return p;
                }
            }
        }
        return null;
    }

    // ------------------------------------------------------------------------------------------------ helpers

    private static List<Long> bench(TeamSheet sheet) {
        return sheet == null ? List.of() : sheet.getBench();
    }

    private static String minute(Substitution s) {
        return String.valueOf(s.getMinute() != null ? s.getMinute() : 0);
    }

    /** the number the substitute wears that day (0: none), from the match's era read */
    private static int number(Match match, SaveGame game) {
        try {
            return PostwarRules.substituteNumber(Bench.rules(match, game));
        } catch (RuntimeException e) {
            return 0; // no era loaded (a bare test): no number
        }
    }

    /** @return the man's surname from the club's books, "?" when he is not found */
    static String name(Club club, Long playerId) {
        if (club != null && club.getPlayers() != null && playerId != null) {
            for (Player p : club.getPlayers()) {
                if (p != null && playerId.equals(p.getId())) {
                    String s = MatchVoices.surname(p);
                    return s != null ? s : "?";
                }
            }
        }
        return "?";
    }

    private static String fill(String template, String... args) {
        String out = template == null ? "" : template;
        for (int i = 0; i < args.length; i++) {
            out = out.replace("{" + i + "}", args[i] == null ? "?" : args[i]);
        }
        return out;
    }
}
