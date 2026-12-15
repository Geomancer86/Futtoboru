package com.rndmodgames.futtoboru.tables.match.preview;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.ToIntFunction;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubStyle;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.data.matchday.OppositionWatchTrip;
import com.rndmodgames.futtoboru.engine.injuries.Availability;
import com.rndmodgames.futtoboru.engine.matchday.OppositionWatch;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.engine.recruitment.ClubJudges;
import com.rndmodgames.futtoboru.engine.recruitment.Perception;
import com.rndmodgames.futtoboru.engine.report.MatchWhy;
import com.rndmodgames.futtoboru.engine.team.RivalView;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.history.HistoryFacts;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * MD-01b (MATCH_DAY.md 1.4): the hub's step 1, "the other side", for any opponent and any viewing club (D31: an AI
 * secretary reads the same functions). Pure over what the game holds: their expected eleven in its shape with the
 * viewer's view of each man ({@link ClubJudges#quality}: the trainer's eye, else the club's; a man never seen is "no
 * opinion"), shape and style, the last five results in words, the why line of their last match ({@link MatchWhy}
 * codes stored on it), the men to fear (their top scorer this season, the crowd's favourite) and who cannot play. No
 * new draw, no figure that is not in the game: everything is read. No libGDX (unit tested headless); texts are bundle
 * keys with their values ({@link Text}), rendered by {@link #render}.
 */
public final class OppositionData {

    /** The crowd's favourite is named from this fan tier up ("local favourite", {@code fan_tier_2}). */
    public static final int FAVOURITE_TIER = 2;
    /** A run this long or longer is told as a run ("unbeaten in their last four"). */
    public static final int RUN = 3;
    /** OPP-WATCH: prefix of a watcher's role word ({@code perceive_role_trainer}) */
    public static final String ROLE_KEY = "perceive_role_";

    private OppositionData() {
    }

    /** A text: a bundle key and its {0}, {1}... values (a value may be a {@link Text} itself). */
    public record Text(String key, List<Object> args) {
        public static Text of(String key, Object... args) {
            return new Text(key, List.of(args));
        }
    }

    /**
     * One place of their expected eleven, with the viewer's view of the man.
     *
     * @param slot    the place
     * @param player  the man, or null for an empty place
     * @param view    the viewer's range of his quality ({@link Perception#UNSEEN} when never seen)
     * @param stars   that range as stars ({@link PerceptionStars#NONE} when never seen)
     * @param wordKey the quality word ({@code perceive_band_N}) or {@code perceive_no_opinion}
     */
    public record Man(Position slot, Player player, Perception.Range view, PerceptionStars.Rating stars,
            String wordKey) {
    }

    /** The whole card. {@code why} is null when their last match left no why line. */
    public record Card(String clubName, TeamShape shape, ClubStyle style, List<Man> eleven, Text form,
            List<Text> results, Text why, List<Text> toFear, List<Text> out, List<Player> named,
            OppositionSetup.Setup setup) {

        /** @return the hub's one line for step 1: "Preston North End, 2-3-5 (Combination). Unbeaten in their last 4." */
        public Text hubLine() {
            return Text.of("hub_other_side_line", clubName, MatchHub.shapeWord(shape), // TAC65-13
                    Text.of(style != null ? style.labelKey() : ClubStyle.COMBINATION.labelKey()), form);
        }

        /** @return every text of the card, rendered (the test reads them for raw keys) */
        public List<String> lines() {
            List<String> all = new ArrayList<>();
            all.add(render(hubLine()));
            all.add(render(form));
            for (Text t : results) {
                all.add(render(t));
            }
            if (why != null) {
                all.add(render(why));
            }
            for (Text t : toFear) {
                all.add(render(t));
            }
            for (Text t : out) {
                all.add(render(t));
            }
            if (setup != null) { // TAC66AI-01
                all.addAll(setup.texts());
            }
            for (Man m : eleven) {
                all.add(render(Text.of(m.wordKey())));
                all.add(render(Text.of(m.slot().labelKey())));
            }
            return all;
        }
    }

    /**
     * The card.
     *
     * @param judges   the viewing club's judges ({@link ClubJudges#of}), read for each man of the eleven
     * @param match    the match to come (its date gives the season of the goals)
     * @param opponent the other side
     * @param sheet    their expected sheet ({@link TeamSheets#preview}, the one the preview shows); null: none yet
     * @param clubName a club's name by id (the opponents of their last results)
     * @param fanTier  the crowd's tier of a man of theirs ({@code FanMeter.tierOf(p, opponent)})
     */
    public static Card of(ClubJudges judges, Match match, Club opponent, TeamSheet sheet,
            Function<Long, String> clubName, ToIntFunction<Player> fanTier) {
        return of(judges, match, opponent, sheet, clubName, fanTier, true);
    }

    /**
     * OPP-PUBLIC (D31 parity with AI-DOUBT-B): the card as a club that is NOT the opponent reads it. With
     * {@code exact} false only public absences ({@link RivalView#publicAbsence}) are listed and a why line says
     * some may be hidden; {@code exact} is true for a club's own side or a rival a man of ours has watched
     * ({@link RivalView#scouted}).
     */
    public static Card of(ClubJudges judges, Match match, Club opponent, TeamSheet sheet,
            Function<Long, String> clubName, ToIntFunction<Player> fanTier, boolean exact) {
        List<Man> eleven = new ArrayList<>();
        for (MatchPreviewData.Line line : MatchPreviewData.eleven(sheet, opponent)) {
            Perception.Range view = line.player() != null && judges != null ? judges.quality(line.player())
                    : Perception.UNSEEN;
            eleven.add(new Man(line.slot(), line.player(), view, PerceptionStars.of(view),
                    view.seen() ? Perception.bandKey(view) : "perceive_no_opinion"));
        }
        List<Match> last = lastPlayed(opponent, MatchPreviewData.FORM_LENGTH);
        List<Text> results = new ArrayList<>();
        for (int i = last.size() - 1; i >= 0; i--) {
            results.add(result(opponent, last.get(i), clubName));
        }
        String season = match != null && match.getMatchDateTime() != null
                ? MatchPreviewData.seasonOf(match.getMatchDateTime().toLocalDate())
                : null;
        return new Card(opponent.getName(), sheet != null ? sheet.getShape() : null,
                sheet != null ? sheet.getStyle() : null, eleven, form(MatchPreviewData.recentForm(opponent)), results,
                why(opponent, last.isEmpty() ? null : last.get(last.size() - 1), clubName),
                toFear(opponent, season, fanTier), out(opponent, exact), named(opponent, season, fanTier, exact),
                OppositionSetup.of(sheet, opponent,
                        match != null && match.getMatchDateTime() != null ? match.getMatchDateTime().toLocalDate() : null,
                        id -> opponent.getPlayers() == null ? null : opponent.getPlayers().stream()
                                .filter(p -> p != null && id.equals(p.getId())).findFirst().orElse(null)));
    }

    /** POL-25: the men the fear and out lines name (scorer, favourite, the men out), one entry each, for their links. */
    static List<Player> named(Club club, String season, ToIntFunction<Player> fanTier, boolean exact) {
        List<Player> men = new ArrayList<>();
        for (Named n : fearEntries(club, season, fanTier)) {
            if (!men.contains(n.man())) {
                men.add(n.man());
            }
        }
        for (Named n : outEntries(club, exact)) {
            if (!men.contains(n.man())) {
                men.add(n.man());
            }
        }
        return men;
    }

    /** a line of the card and the man it names */
    record Named(Player man, Text text) {
    }

    /** Their last {@code n} played matches with a score, oldest first (as {@link MatchPreviewData#recentForm}). */
    static List<Match> lastPlayed(Club club, int n) {
        List<Match> played = new ArrayList<>();
        if (club == null || club.getId() == null || club.getPlayedMatches() == null) {
            return played;
        }
        for (Match m : club.getPlayedMatches()) {
            if (m != null && m.getHomeGoals() != null && m.getAwayGoals() != null && m.getMatchDateTime() != null
                    && (club.getId().equals(m.getHomeClubId()) || club.getId().equals(m.getAwayClubId()))) {
                played.add(m);
            }
        }
        played.sort(Comparator.comparing(Match::getMatchDateTime));
        return new ArrayList<>(played.subList(Math.max(0, played.size() - n), played.size()));
    }

    /**
     * Their form in words: a run of {@link #RUN} or more told as a run ("unbeaten in their last 4", "without a win in
     * their last 3"), else the record of the last five; "no matches yet" when none.
     *
     * @param form W/D/L oldest first
     */
    public static Text form(List<Character> form) {
        if (form == null || form.isEmpty()) {
            return Text.of("opp_form_none");
        }
        int unbeaten = 0;
        int winless = 0;
        for (int i = form.size() - 1; i >= 0 && form.get(i) != 'L'; i--) {
            unbeaten++;
        }
        for (int i = form.size() - 1; i >= 0 && form.get(i) != 'W'; i--) {
            winless++;
        }
        int won = 0;
        int drawn = 0;
        int lost = 0;
        for (char c : form) {
            if (c == 'W') {
                won++;
            } else if (c == 'D') {
                drawn++;
            } else {
                lost++;
            }
        }
        if (won == form.size() && won >= RUN) {
            return Text.of("opp_form_all_won", GameFormat.integer(won));
        }
        if (unbeaten >= RUN) {
            return Text.of("opp_form_unbeaten", GameFormat.integer(unbeaten));
        }
        if (winless >= RUN) {
            return Text.of("opp_form_winless", GameFormat.integer(winless));
        }
        return Text.of("opp_form_record", GameFormat.integer(won), GameFormat.integer(drawn), GameFormat.integer(lost),
                GameFormat.integer(form.size()));
    }

    /** One result from their side: "Won 3-1 at home to Bolton Wanderers". */
    static Text result(Club club, Match m, Function<Long, String> clubName) {
        boolean home = club.getId().equals(m.getHomeClubId());
        int ours = home ? m.getHomeGoals() : m.getAwayGoals();
        int theirs = home ? m.getAwayGoals() : m.getHomeGoals();
        String outcome = ours > theirs ? "won" : ours == theirs ? "drawn" : "lost";
        return Text.of("opp_result_" + outcome + (home ? "_home" : "_away"), GameFormat.integer(ours),
                GameFormat.integer(theirs), nameOf(clubName, home ? m.getAwayClubId() : m.getHomeClubId()));
    }

    /** The why line of their last match ("Against Everton: they were the stronger side"), or null. */
    static Text why(Club club, Match last, Function<Long, String> clubName) {
        if (last == null) {
            return null;
        }
        boolean home = club.getId().equals(last.getHomeClubId());
        List<String> codes = home ? last.getHomeWhy() : last.getAwayWhy();
        if (codes == null || codes.isEmpty()) {
            return null;
        }
        Map<Long, Player> squad = TeamSheets.squadById(club);
        String line = MatchWhy.line(codes, id -> squad.get(id) != null ? TeamSheets.nameOf(squad.get(id)) : null);
        if (line == null) {
            return null;
        }
        return Text.of("opp_why", nameOf(clubName, home ? last.getAwayClubId() : last.getHomeClubId()), line);
    }

    /**
     * The men to fear: their top scorer this season (League and cup goals stored on their played matches), and the
     * man the crowd loves most when he is a {@link #FAVOURITE_TIER} or more; "nobody stands out" otherwise.
     *
     * @param season the season of the match to come ("1888-89"); null counts every played match
     */
    static List<Text> toFear(Club club, String season, ToIntFunction<Player> fanTier) {
        List<Text> out = new ArrayList<>();
        for (Named n : fearEntries(club, season, fanTier)) {
            out.add(n.text());
        }
        if (out.isEmpty()) {
            out.add(Text.of("opp_fear_none"));
        }
        return out;
    }

    private static List<Named> fearEntries(Club club, String season, ToIntFunction<Player> fanTier) {
        List<Named> out = new ArrayList<>();
        Map<Long, Player> squad = TeamSheets.squadById(club);
        Map<Long, Integer> goals = new LinkedHashMap<>();
        if (club.getPlayedMatches() != null && club.getId() != null) {
            for (Match m : club.getPlayedMatches()) {
                if (m == null || (season != null && (m.getMatchDateTime() == null
                        || !season.equals(MatchPreviewData.seasonOf(m.getMatchDateTime().toLocalDate()))))) {
                    continue;
                }
                List<Long> ids = club.getId().equals(m.getHomeClubId()) ? m.getHomeScorerIds()
                        : club.getId().equals(m.getAwayClubId()) ? m.getAwayScorerIds() : null;
                if (ids == null) {
                    continue;
                }
                for (Long id : ids) {
                    if (id != null && squad.containsKey(id)) {
                        goals.merge(id, 1, Integer::sum);
                    }
                }
            }
        }
        Long top = null;
        for (Map.Entry<Long, Integer> e : goals.entrySet()) {
            if (top == null || e.getValue() > goals.get(top)
                    || (e.getValue().equals(goals.get(top)) && e.getKey() < top)) {
                top = e.getKey();
            }
        }
        if (top != null) {
            int n = goals.get(top);
            String name = TeamSheets.nameOf(squad.get(top));
            out.add(new Named(squad.get(top), n == 1 ? Text.of("opp_fear_scorer_one", name)
                    : Text.of("opp_fear_scorer", name, GameFormat.integer(n))));
        }
        Player favourite = null;
        int best = FAVOURITE_TIER - 1;
        for (Player p : squad.values()) {
            int tier = fanTier != null ? fanTier.applyAsInt(p) : 0;
            if (tier > best || (tier == best && favourite != null && p.getId() < favourite.getId())) {
                if (tier >= FAVOURITE_TIER) {
                    best = tier;
                    favourite = p;
                }
            }
        }
        if (favourite != null) {
            out.add(new Named(favourite, Text.of("opp_fear_favourite", TeamSheets.nameOf(favourite),
                    Text.of(HistoryFacts.tierKey(best)))));
        }
        return out;
    }

    /** Who cannot play and why ("Ross: injured"); "nobody known to be out" otherwise. */
    static List<Text> out(Club club) {
        return out(club, true);
    }

    /** As {@link #out(Club)}; when not {@code exact}, a private absence is left off and a why line says so. */
    static List<Text> out(Club club, boolean exact) {
        List<Text> out = new ArrayList<>();
        for (Named n : outEntries(club, exact)) {
            out.add(n.text());
        }
        if (out.isEmpty()) {
            out.add(Text.of("opp_out_none"));
        }
        if (!exact) {
            out.add(Text.of("opp_out_private"));
        }
        return out;
    }

    private static List<Named> outEntries(Club club, boolean exact) {
        List<Named> out = new ArrayList<>();
        List<Player> men = new ArrayList<>(TeamSheets.squadById(club).values());
        men.sort(Comparator.comparing(Player::getId));
        for (Player p : men) {
            Availability.Reason r = TeamSheets.reasonOut(p);
            if (r != Availability.Reason.AVAILABLE && (exact || RivalView.publicAbsence(p, r))) {
                out.add(new Named(p, Text.of("opp_out_line", TeamSheets.nameOf(p), Text.of(r.labelKey()))));
            }
        }
        return out;
    }

    /**
     * OPP-WATCH (1.4, "our watcher's line"): what the card says of a man sent to watch them: the offer (their match
     * before ours and its fare), nothing to watch, the man on his way, what he saw (the best and the weakest of them
     * by his eye and how sure he is), or a wasted fare.
     *
     * @param plan     {@link OppositionWatch#plan} for our match
     * @param opponent the other side
     * @param clubName a club's name by id
     */
    public static Text watchLine(OppositionWatch.Plan plan, Club opponent, Function<Long, String> clubName) {
        OppositionWatchTrip trip = plan != null ? plan.trip() : null;
        if (trip == null) {
            if (plan == null || plan.target() == null) {
                return Text.of("opp_watch_nothing");
            }
            if (plan.watchers().isEmpty()) {
                return Text.of("opp_watch_nobody");
            }
            return Text.of("opp_watch_offer", against(opponent, plan.target(), clubName), dateOf(plan.target()),
                    GameFormat.money(Shortlists.pounds(plan.fare())));
        }
        Text role = Text.of(ROLE_KEY + trip.getRole());
        String name = trip.getName() != null ? trip.getName() : "?";
        Match watched = OppositionWatch.matchOf(opponent, trip.getWatchedMatch());
        if (!trip.isDone()) {
            return Text.of("opp_watch_pending", role, name, watched != null ? against(opponent, watched, clubName) : "",
                    watched != null ? dateOf(watched) : "", GameFormat.money(Shortlists.pounds(trip.getFarePence())));
        }
        if (!trip.isSeen() || watched == null || watched.getHomeGoals() == null || watched.getAwayGoals() == null) {
            return Text.of("opp_watch_lapsed", role, name);
        }
        Text result = result(opponent, watched, clubName);
        Map<Long, Player> squad = TeamSheets.squadById(opponent);
        if (trip.getBestId() == null) {
            return Text.of("opp_watch_seen_silent", role, name, dateOf(watched), result);
        }
        String best = manName(squad, trip.getBestId());
        Text conf = Text.of(trip.getConfidenceKey() != null ? trip.getConfidenceKey() : "perceive_conf_fair");
        if (trip.getWeakId() == null) {
            return Text.of("opp_watch_seen_one", role, name, dateOf(watched), result, best, conf);
        }
        return Text.of("opp_watch_seen", role, name, dateOf(watched), result, best, manName(squad, trip.getWeakId()),
                conf);
    }

    /**
     * OPP-WATCH: a later fixture a man can be sent ahead for: "Bolton Wanderers, Saturday 22 September: they play away
     * at Everton on Saturday 15 September; fare 2s."
     */
    public static Text optionLine(OppositionWatch.Option o, Function<Long, String> clubName) {
        return Text.of("opp_watch_option", o.opponent() != null ? o.opponent().getName() : "?", dateOf(o.ours()),
                against(o.opponent(), o.target(), clubName), dateOf(o.target()),
                GameFormat.money(Shortlists.pounds(o.fare())));
    }

    /** OPP-WATCH: the hub's pointer: "A man can watch Bolton Wanderers play away at Everton on ..., before we meet them." */
    public static Text hint(OppositionWatch.Option o, Function<Long, String> clubName) {
        return Text.of("opp_watch_hint", o.opponent() != null ? o.opponent().getName() : "?",
                against(o.opponent(), o.target(), clubName), dateOf(o.target()));
    }

    /** "at home to Bolton Wanderers" / "away at Bolton Wanderers", from their side */
    private static Text against(Club club, Match m, Function<Long, String> clubName) {
        boolean home = club != null && club.getId() != null && club.getId().equals(m.getHomeClubId());
        return Text.of(home ? "opp_watch_vs_home" : "opp_watch_vs_away",
                nameOf(clubName, home ? m.getAwayClubId() : m.getHomeClubId()));
    }

    private static String dateOf(Match m) {
        return m.getMatchDateTime() != null ? GameFormat.longDate(m.getMatchDateTime()) : "?";
    }

    private static String manName(Map<Long, Player> squad, Long id) {
        Player p = squad.get(id);
        return p != null ? TeamSheets.nameOf(p) : "?";
    }

    private static String nameOf(Function<Long, String> clubName, Long id) {
        String n = clubName != null && id != null ? clubName.apply(id) : null;
        return n != null ? n : "?";
    }

    /** @return the text in the current language, its values (and texts among them) filled in */
    public static String render(Text t) {
        Object[] args = new Object[t.args().size()];
        for (int i = 0; i < args.length; i++) {
            Object a = t.args().get(i);
            args[i] = a instanceof Text ? render((Text) a) : a;
        }
        return LanguageModLoader.format(t.key(), args);
    }
}
