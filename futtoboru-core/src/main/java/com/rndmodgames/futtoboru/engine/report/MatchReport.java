package com.rndmodgames.futtoboru.engine.report;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.era.EraRules;
import com.rndmodgames.futtoboru.engine.officials.MatchOfficials;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.simulation.GoalMinutes;
import com.rndmodgames.futtoboru.engine.simulation.MatchToss;
import com.rndmodgames.futtoboru.engine.simulation.MatchWeather;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * The match report stand-in (G-03, D6) until the ECS engine's own events (E-04): a headline and a short paragraph in
 * the style of an 1888 newspaper, plus the goals in minute order with the half-time score.
 *
 * Written on demand from the stored match ({@link MatchFacts}); the text is never saved, so old matches and other
 * clubs' matches get one too. Every sentence is a template from the language files ({@code report_*} keys, see
 * {@link #keys()}); which variant a match gets comes from {@code fork("report:" + match)} of the game seed, so a match
 * always reads the same and a season does not repeat itself. A match without goal minutes (played before G-03) gets a
 * report without minutes or half-time score.
 *
 * Era: no penalty kicks, no cards; each club's umpire appeals and the referee settles; no goal nets before 1891-92,
 * so now and then a goal is disputed (an appeal that the ball went over the bar or outside the post). MATCH-05: from
 * the 1891 laws a match may have penalty kicks; the first is told (scored, saved or put wide), on its own stream.
 */
public final class MatchReport {

    /** A goal as the result screen lists it. {@code minute} 0 = unknown; the score is the score after this goal. */
    public record GoalLine(int minute, boolean home, String scorer, int homeScore, int awayScore) {
    }

    /** Variants per template group: the keys are {@code <group>_1 .. <group>_n}. */
    static final Map<String, Integer> VARIANTS = new LinkedHashMap<>();
    /**
     * ARGMD-04: groups with a {@code <group>_md_<n>} set in the modern voice (a match under the neutral-linesmen era
     * rule), with their counts; they live in the English fragments, so they are not in {@link #keys()}.
     */
    static final Map<String, Integer> MODERN = new LinkedHashMap<>();
    static {
        for (Situation s : Situation.values()) {
            VARIANTS.put("report_headline_" + s.key, 5);
        }
        VARIANTS.put("report_occasion_league", 5);
        VARIANTS.put("report_occasion_cup", 4);
        VARIANTS.put("report_occasion_cup_replay", 3);
        VARIANTS.put("report_occasion_friendly", 4);
        VARIANTS.put("report_crowd", 5);
        VARIANTS.put("report_half_goalless", 4);
        VARIANTS.put("report_half_level", 3);
        VARIANTS.put("report_half_lead", 4);
        VARIANTS.put("report_half_early", 3);
        VARIANTS.put("report_play_goalless", 5);
        VARIANTS.put("report_play_draw", 5);
        VARIANTS.put("report_play_late_equaliser", 3);
        VARIANTS.put("report_play_rout", 5);
        VARIANTS.put("report_play_late_winner", 4);
        VARIANTS.put("report_play_comeback", 4);
        VARIANTS.put("report_play_led", 4);
        VARIANTS.put("report_play_win", 5);
        VARIANTS.put("report_disputed", 3);
        VARIANTS.put("report_scorers_single", 3);
        VARIANTS.put("report_scorers_one", 3);
        VARIANTS.put("report_scorers_both", 3);
        VARIANTS.put("report_close", 4);
        VARIANTS.put("report_close_cup_through", 3);
        VARIANTS.put("report_close_cup_final", 2);
        VARIANTS.put("report_close_cup_replay", 2);
        // E-17: sentences from the ECS events
        VARIANTS.put("report_weather_fine", 3);
        VARIANTS.put("report_weather_rain", 3);
        VARIANTS.put("report_weather_grey", 2);
        VARIANTS.put("report_weather_drizzle", 2);
        VARIANTS.put("report_weather_wet", 3);
        VARIANTS.put("report_weather_muddy", 2);
        VARIANTS.put("report_weather_frozen", 2);
        VARIANTS.put("report_press", 3);
        VARIANTS.put("report_disputed_denied", 2);
        VARIANTS.put("report_injury_off", 3);
        VARIANTS.put("report_injury_passenger", 2);
        VARIANTS.put("report_lace_cut", 2);
        VARIANTS.put("report_sent_off", 2);
        VARIANTS.put("report_heavy_ball", 2);
        VARIANTS.put("report_woodwork_bar", 2); // EV-POST
        VARIANTS.put("report_voice_lean", 2); // B-19: the home umpire's lean decided an appeal
        VARIANTS.put("report_voice_lean_named", 2); // REF-01: the same, the home umpire named ({2})
        VARIANTS.put("report_voice_crowd", 2); // B-19: the crowd's roar did
        // ERA-1891-VIEW: the same counts as the umpire-era groups, so a report's stream does not move with the era
        VARIANTS.put("report_disputed_lm", 3);
        VARIANTS.put("report_disputed_denied_lm", 2);
        VARIANTS.put("report_voice_crowd_lm", 2);
        VARIANTS.put("report_voice_flag_ln", 2); // FIX-LEFTOVERS-1213: the same call, neutral linesmen (1965)
        VARIANTS.put("report_voice_flag_lm", 2); // ENG-LINESMEN: a club linesman's flag decided a call
        VARIANTS.put("report_woodwork_post", 2);
        // ARGMD-04: the modern voice (neutral linesmen, 1965): the same counts as the groups it stands for
        MODERN.put("report_disputed", 3);
        MODERN.put("report_disputed_denied", 2);
        MODERN.put("report_injury_off", 3);
        MODERN.put("report_injury_passenger", 2);
        MODERN.put("report_heavy_ball", 2);
        // FIX-ARGMD-07
        MODERN.put("report_sent_off", 2);
        MODERN.put("report_penalty_scored", 2);
        MODERN.put("report_penalty_saved", 2);
        MODERN.put("report_penalty_missed", 2);
        MODERN.put("report_toss_wind_first", 2);
        MODERN.put("report_toss_wind_later", 2);
        MODERN.put("report_toss_sun", 2);
        MODERN.put("report_toss_slope", 2);
        MODERN.put("report_weather_fine", 3);
        MODERN.put("report_weather_rain", 3);
        MODERN.put("report_weather_grey", 2);
        MODERN.put("report_weather_drizzle", 2);
        MODERN.put("report_weather_wet", 3);
        MODERN.put("report_weather_muddy", 2);
        MODERN.put("report_weather_frozen", 2);
        MODERN.put("report_half_goalless", 4);
        MODERN.put("report_half_level", 3);
        MODERN.put("report_half_lead", 4);
        VARIANTS.put("report_keeper", 3);
        // F-06: the man of the match
        VARIANTS.put("report_motm", 4);
        // MATCH-04: the toss, the ends chosen and whether the wind told
        VARIANTS.put("report_toss_wind_first", 2);
        VARIANTS.put("report_toss_wind_later", 2);
        VARIANTS.put("report_toss_sun", 2);
        VARIANTS.put("report_toss_slope", 2);
        VARIANTS.put("report_wind_told", 2);
        VARIANTS.put("report_wind_little", 2);
        // MATCH-05: a penalty kick (from the 1891 laws)
        VARIANTS.put("report_penalty_scored", 2);
        VARIANTS.put("report_penalty_saved", 2);
        VARIANTS.put("report_penalty_missed", 2);
        // RULE-90: 1890-91, the penalty kick proposed and put off: the cry for it after a foul under the bar
        VARIANTS.put("report_penalty_debate", 3);
    }

    /** E-17: most sentences a report from events may have (one without events has 3 to 6). */
    static final int MAX_SENTENCES_WITH_EVENTS = 9;
    /** E-17: a keeper this busy gets a sentence. */
    static final int BUSY_KEEPER_SAVES = 4;
    /** E-17: a side with this many shots in the opening minutes (and twice the other's) pressed from the kick-off. */
    static final int PRESS_SHOTS = 2;
    /** E-17: wetness from which a dry ground still saw rain ({@code PitchConditions.DRIZZLE}). */
    static final double RAIN_WETNESS = 0.15;

    /** Numbers up to this are written as words ("two goals to one"). */
    static final int MAX_WORD = 12;
    /** A first goal up to this minute is an early goal. */
    static final int EARLY = 15;
    /** ARGMD-05: variants of the rivalry sentence ({@code report_derby_<n>}) */
    static final int DERBY_VARIANTS = 3;
    /** A deciding goal or an equaliser from this minute is a late one. */
    static final int LATE = 75;
    /** Share of matches with a goal (before nets) whose report has a disputed goal. */
    static final double DISPUTED_CHANCE = 0.12;
    /**
     * RULE-90: share of close matches (a draw with goals or a one-goal margin) whose report, while the penalty kick is
     * proposed but not law ({@link EraRules#penaltyKickDebated}), tells of a foul under the bar the kick would have
     * punished. D30 placeholder: no source counts such cries.
     */
    static final double PENALTY_DEBATE_CHANCE = 0.15;

    enum Situation {
        GOALLESS("goalless"), DRAW("draw"), NARROW("narrow"), COMFORTABLE("comfortable"), ROUT("rout");

        final String key;

        Situation(String key) {
            this.key = key;
        }

        static Situation of(int home, int away) {
            int margin = Math.abs(home - away);
            if (home == 0 && away == 0) {
                return GOALLESS;
            }
            if (margin == 0) {
                return DRAW;
            }
            if (margin >= 4 || (Math.max(home, away) >= 5 && margin >= 3)) {
                return ROUT;
            }
            return margin >= 2 ? COMFORTABLE : NARROW;
        }
    }

    private final String headline;
    private final String paragraph;
    private final List<GoalLine> goals;
    private final boolean minutesKnown;
    private final int halfTimeHome;
    private final int halfTimeAway;
    private final int sentences;
    private final boolean disputed;
    /** ARGMD-05: the sentence that sums the play up (the paper's verdict), for the result letter */
    private final String verdict;

    private MatchReport(String headline, String paragraph, List<GoalLine> goals, boolean minutesKnown,
            int halfTimeHome, int halfTimeAway, int sentences, boolean disputed, String verdict) {
        this.verdict = verdict;
        this.sentences = sentences;
        this.disputed = disputed;
        this.headline = headline;
        this.paragraph = paragraph;
        this.goals = goals;
        this.minutesKnown = minutesKnown;
        this.halfTimeHome = halfTimeHome;
        this.halfTimeAway = halfTimeAway;
    }

    /** ARGMD-05: the one sentence of the paper's verdict on the play (capitalised), for the result letter. */
    public String getVerdict() {
        return verdict;
    }

    /** The report of a played match in the game's current language. */
    public static MatchReport of(SaveGame game, Match match) {
        return of(game, match, LanguageModLoader::getValue);
    }

    /** @param text the language: key to template ({@code LanguageModLoader::getValue}, or one bundle in tests) */
    public static MatchReport of(SaveGame game, Match match, Function<String, String> text) {
        MatchReport report = write(MatchFacts.of(game, match), MatchToss.decode(match.getToss()),
                MatchFacts.penalties(game, match), MatchOfficials.of(game, match),
                com.rndmodgames.futtoboru.engine.fans.Derbies.rivalryName(game, match), text);
        // SUB-06: who came on, for whom and when (no draw; nothing for a match without substitutions)
        for (String line : SubstituteWords.reportLines(game, match, text)) {
            report = report.withLine(line);
        }
        // TRAVEL-01: one line when the away side's long journey ran late (no draw: the minutes were rolled at kick-off)
        Integer late = match.getAwayLateMinutes();
        if (late != null && late > 0 && game != null) {
            com.rndmodgames.futtoboru.data.Club away = game.getClubById(match.getAwayClubId());
            String line = text.apply("report_travel_late");
            if (line != null && !line.isBlank() && away != null) {
                return report.withLine(line.replace("{0}", String.valueOf(away.getName())).replace("{1}",
                        String.valueOf(late)));
            }
        }
        return report;
    }

    private MatchReport withLine(String line) {
        return new MatchReport(headline, paragraph + " " + line, goals, minutesKnown, halfTimeHome, halfTimeAway,
                sentences, disputed, verdict);
    }

    public static MatchReport write(MatchFacts facts, Function<String, String> text) {
        return write(facts, null, text);
    }

    /** MATCH-04: with the toss the instant result recorded (null: none, no toss sentence). */
    public static MatchReport write(MatchFacts facts, MatchToss toss, Function<String, String> text) {
        return write(facts, toss, List.of(), text);
    }

    /** MATCH-05: with the match's penalty kicks (empty: none, no penalty sentence). */
    public static MatchReport write(MatchFacts facts, MatchToss toss, List<MatchFacts.Penalty> penalties,
            Function<String, String> text) {
        return write(facts, toss, penalties, null, text);
    }

    /** REF-01: with the match's officials, so the umpires' lean names the man (null: "the home umpire"). */
    public static MatchReport write(MatchFacts facts, MatchToss toss, List<MatchFacts.Penalty> penalties,
            MatchOfficials.Crew crew, Function<String, String> text) {
        return write(facts, toss, penalties, crew, null, text);
    }

    /** ARGMD-05: with the name of the rivalry the two clubs share (null: none), told in the report. */
    public static MatchReport write(MatchFacts facts, MatchToss toss, List<MatchFacts.Penalty> penalties,
            MatchOfficials.Crew crew, String rivalry, Function<String, String> text) {
        return new Writer(facts, toss, penalties, crew, rivalry, text).write();
    }

    /** Every language key a report can use (for the bundle tests). */
    public static List<String> keys() {
        List<String> keys = new ArrayList<>();
        for (Map.Entry<String, Integer> group : VARIANTS.entrySet()) {
            for (int i = 1; i <= group.getValue(); i++) {
                keys.add(group.getKey() + "_" + i);
            }
        }
        for (int d = 1; d <= 7; d++) {
            keys.add("report_weekday_" + d);
        }
        for (int n = 0; n <= MAX_WORD; n++) {
            keys.add("report_num_" + n);
        }
        for (int n = 1; n <= 6; n++) {
            keys.add("report_ordinal_" + n);
        }
        keys.addAll(List.of("report_goals_to", "report_goals_to_one", "report_level", "report_level_one",
                "report_number_group", "report_ground_of", "report_the_league", "report_the_cup",
                "report_last_minute", "report_minute_from_time_one", "report_minutes_from_time", "report_scrimmage",
                "report_scorer_minutes", "report_scorer_count", "report_and", "report_round_final",
                "report_round_semi", "report_round_quarter", "report_round_ordinal", "report_round_number",
                "report_man_of", "report_a_man_of", "report_when_early", "report_when_first", "report_when_second",
                "report_when_late"));
        for (MatchWeather.Wind w : MatchWeather.Wind.values()) {
            keys.add("report_wind_" + w.name().toLowerCase(java.util.Locale.ROOT)); // MATCH-04
        }
        return keys;
    }

    /** A short headline ("A Comfortable Victory for Preston North End"). */
    public String getHeadline() {
        return headline;
    }

    /** The report: 3 to 6 sentences, up to {@link #MAX_SENTENCES_WITH_EVENTS} when the match has events (E-17). */
    public String getParagraph() {
        return paragraph;
    }

    /** The goals in minute order (minutes known) or home goals then away goals (minute 0). */
    public List<GoalLine> getGoals() {
        return goals;
    }

    /** False for a match played before G-03: its goals have no minutes and there is no half-time score. */
    public boolean isMinutesKnown() {
        return minutesKnown;
    }

    /** Home goals at half-time, -1 when not known. */
    public int getHalfTimeHome() {
        return halfTimeHome;
    }

    /** Away goals at half-time, -1 when not known. */
    public int getHalfTimeAway() {
        return halfTimeAway;
    }

    /** Sentences in the paragraph (tests: 3 to 6). */
    int sentenceCount() {
        return sentences;
    }

    /** REV88-11: the report's sky word for a dry-ground match, cut as the preview's forecast is (fair, overcast, drizzle, rain). */
    public static String skyKey(double wetness) {
        if (wetness >= RAIN_WETNESS) {
            return "report_weather_rain";
        }
        if (wetness >= 0.1) {
            return "report_weather_drizzle";
        }
        return wetness >= 0.03 ? "report_weather_grey" : "report_weather_fine";
    }

    /** True when the report tells of a disputed goal (tests). */
    public boolean hasDisputedGoal() {
        return disputed;
    }

    // ------------------------------------------------------------------------------------------------ writing

    private static final class Writer {
        private final MatchFacts f;
        private final Function<String, String> text;
        private final RandomSource random;
        private final MatchToss toss;
        /** MATCH-04: the toss sentence's own stream, so the other sentences read as before */
        private final RandomSource tossRandom;
        /** MATCH-05: the penalty kicks and their sentence's own stream */
        private final List<MatchFacts.Penalty> penalties;
        private final RandomSource penaltyRandom;
        /** RULE-90: the penalty-debate sentence's own stream, so the other sentences read as before */
        private final RandomSource debateRandom;
        /** REF-01: the officials (null: unnamed) */
        private final MatchOfficials.Crew crew;
        /** ERA-1891-VIEW: a referee on the field and two linesmen (from 1891-92), not two deciding umpires */
        private final boolean linesmen;
        /** ARGMD-04: the era's neutral linesmen (1965 on): the report speaks in the modern voice */
        private final boolean modern;
        /** ARGMD-05: the name of the rivalry the two clubs share, null when none */
        private final String rivalry;
        private final RandomSource rivalryRandom;
        private String verdict;

        Writer(MatchFacts facts, MatchToss toss, List<MatchFacts.Penalty> penalties, MatchOfficials.Crew crew,
                String rivalry, Function<String, String> text) {
            this.f = facts;
            this.crew = crew;
            this.rivalry = rivalry == null || rivalry.isBlank() ? null : rivalry;
            this.modern = crew != null ? crew.neutral()
                    : EraRules.officialsNeutral(facts.date(), facts.competitionId(), facts.homeCountry());
            this.rivalryRandom = RandomSource.seeded(facts.seed()).fork("report-rivalry:" + facts.matchKey());
            this.linesmen = crew != null ? crew.linesmen()
                    : EraRules.refereeOnField(facts.date(), facts.competitionId(), facts.homeCountry());
            this.text = text;
            this.random = RandomSource.seeded(facts.seed()).fork("report:" + facts.matchKey());
            this.toss = toss;
            this.tossRandom = RandomSource.seeded(facts.seed()).fork("report-toss:" + facts.matchKey());
            this.penalties = penalties != null ? penalties : List.of();
            this.penaltyRandom = RandomSource.seeded(facts.seed()).fork("report-penalty:" + facts.matchKey());
            this.debateRandom = RandomSource.seeded(facts.seed()).fork("report-penalty-debate:" + facts.matchKey());
        }

        MatchReport write() {
            int h = f.homeGoals();
            int a = f.awayGoals();
            List<GoalLine> lines = new ArrayList<>();
            int hs = 0;
            int as = 0;
            int htH = 0;
            int htA = 0;
            for (MatchFacts.Goal g : f.goals()) {
                if (g.home()) {
                    hs++;
                } else {
                    as++;
                }
                if (g.minute() > 0 && g.minute() <= 45) {
                    if (g.home()) {
                        htH++;
                    } else {
                        htA++;
                    }
                }
                lines.add(new GoalLine(g.minute(), g.home(), g.scorer(), hs, as));
            }
            boolean known = f.minutesKnown();

            Situation s = Situation.of(h, a);
            boolean homeWins = h >= a;
            String winner = homeWins ? f.home() : f.away();
            String loser = homeWins ? f.away() : f.home();
            String headline = format(variant("report_headline_" + s.key), winner, loser, f.home(), f.away());

            List<String> sentences = new ArrayList<>();
            MatchFacts.Play play = f.play();
            sentences.add(occasion());
            if (rivalry != null) { // ARGMD-05: the rivalry's name, on its own stream so the others read as before
                sentences.add(format("report_derby_" + (1 + rivalryRandom.nextInt(DERBY_VARIANTS)), rivalry, f.home(),
                        f.away()));
            }
            if (play != null) {
                sentences.add(weather(play));
            }
            if (known && h + a > 0) {
                sentences.add(half(htH, htA));
            }
            // E-17: the optional sentences from the events, most telling first, as many as the length allows
            List<MatchFacts.Incident> told = new ArrayList<>();
            boolean press = false;
            boolean keeper = false;
            if (play != null) {
                int room = MAX_SENTENCES_WITH_EVENTS - 1 - sentences.size() - 2 - (h + a > 0 ? 1 : 0);
                MatchFacts.Incident dispute = null;
                List<MatchFacts.Incident> others = new ArrayList<>();
                for (MatchFacts.Incident i : play.incidents()) {
                    if (i.type() == MatchEventType.DISPUTED_GOAL) {
                        dispute = dispute == null ? i : dispute;
                    } else if (linesmen && umpiresLean(i)) {
                        continue; // ERA-1891-VIEW: linesmen did not decide, so no umpire's partiality to tell
                    } else {
                        others.add(i);
                    }
                }
                others.sort((x, y) -> Integer.compare(rank(y), rank(x)));
                if (dispute != null && room > 0) {
                    told.add(dispute);
                    room--;
                }
                if (!others.isEmpty() && room > 0) {
                    told.add(others.get(0));
                    room--;
                }
                if (pressing(play) != 0 && room > 0) {
                    press = true;
                    room--;
                }
                if (others.size() > 1 && rank(others.get(1)) >= 2 && room > 0) {
                    told.add(others.get(1));
                    room--;
                }
                if (busyKeeper(play) != 0 && room > 0) {
                    keeper = true;
                }
                told.sort((x, y) -> Integer.compare(x.minute(), y.minute()));
            }
            if (press) {
                boolean home = pressing(play) > 0;
                sentences.add(format(variant("report_press"), team(home), team(!home)));
            }
            verdict = capitalise(play(s, known, winner, loser));
            sentences.add(verdict);
            boolean disputed = false;
            if (play != null) {
                for (MatchFacts.Incident i : told) {
                    disputed |= i.type() == MatchEventType.DISPUTED_GOAL;
                    sentences.add(incident(i));
                }
                if (keeper) {
                    boolean home = busyKeeper(play) > 0;
                    sentences.add(format(variant("report_keeper"), home ? play.homeKeeper() : play.awayKeeper(),
                            team(home), num(home ? play.homeSaves() : play.awaySaves())));
                }
            } else if (h + a > 0 && beforeNets() && random.nextDouble() < DISPUTED_CHANCE) {
                disputed = true;
                String appealing = s == Situation.DRAW ? f.away() : loser;
                String scoring = s == Situation.DRAW ? f.home() : winner;
                sentences.add(format(variant("report_disputed"), appealing, scoring));
            }
            if (h + a > 0) {
                sentences.add(scorers(known));
            }
            if (f.motm() != null) {
                sentences.add(format(variant("report_motm"), f.motm()));
            }
            // MATCH-05: the first penalty kick, before the close, while the report has room for it
            if (!penalties.isEmpty() && sentences.size() < (play != null ? MAX_SENTENCES_WITH_EVENTS : 6)) {
                sentences.add(penaltySentence(penalties.get(0)));
            }
            // RULE-90: while the penalty kick is proposed but not law (1890-91), a close match may end in the cry for it
            if (penalties.isEmpty() && sentences.size() + 1 < (play != null ? MAX_SENTENCES_WITH_EVENTS : 6)) {
                String debate = debateSentence(s, loser);
                if (debate != null) {
                    sentences.add(debate);
                }
            }
            sentences.add(close(s, winner, loser));
            // MATCH-04: who won the toss and why it mattered, second, while the report has room for it
            if (toss != null && sentences.size() < (play != null ? MAX_SENTENCES_WITH_EVENTS : 6)) {
                sentences.add(1, tossSentence(lines, known));
            }

            StringBuilder paragraph = new StringBuilder();
            for (String sentence : sentences) {
                if (paragraph.length() > 0) {
                    paragraph.append(' ');
                }
                paragraph.append(capitalise(sentence));
            }
            return new MatchReport(capitalise(headline), paragraph.toString(), Collections.unmodifiableList(lines),
                    known, known ? htH : -1, known ? htA : -1, sentences.size(), disputed, verdict);
        }

        // ------------------------------------------------------------------------------------- sentences

        /**
         * MATCH-04: the toss: who won it and the end he chose; with the wind, whether it told (goals with it at a man's
         * back against goals into it, when the minutes are known); on mud or frost, what the ground did.
         */
        private String tossSentence(List<GoalLine> goals, boolean known) {
            String winner = toss.homeWon() ? f.home() : f.away();
            String loser = toss.homeWon() ? f.away() : f.home();
            String windWord = t("report_wind_" + toss.wind().name().toLowerCase(java.util.Locale.ROOT));
            StringBuilder out = new StringBuilder(format(tossVariant("report_toss_"
                    + toss.choice().name().toLowerCase(java.util.Locale.ROOT)), winner, loser, windWord));
            if (toss.windMatters() && known && !goals.isEmpty()) {
                int with = 0;
                int against = 0;
                for (GoalLine g : goals) {
                    int side = toss.windWith(g.minute() <= 45 ? 1 : 2);
                    if ((side > 0) == g.home()) {
                        with++;
                    } else {
                        against++;
                    }
                }
                out.append(' ').append(capitalise(format(tossVariant(with > against ? "report_wind_told"
                        : "report_wind_little"), num(with), num(against))));
            }
            return out.toString();
        }

        /**
         * RULE-90: the penalty kick McCrum proposed and the Board put off in June 1890: in a close match of the season
         * that waits for it, the side a goal down (either side in a draw) had a shot stopped under the bar by a foul,
         * and the paper says the proposed kick would have punished it. Null when the era, the score or the draw says no.
         */
        private String debateSentence(Situation s, String loser) {
            if (!EraRules.penaltyKickDebated(f.date()) || (s != Situation.NARROW && s != Situation.DRAW)
                    || debateRandom.nextDouble() >= PENALTY_DEBATE_CHANCE) {
                return null;
            }
            boolean homeWronged = s == Situation.DRAW ? debateRandom.nextBoolean() : f.home().equals(loser);
            String wronged = homeWronged ? f.home() : f.away();
            String other = homeWronged ? f.away() : f.home();
            String group = "report_penalty_debate";
            return format(group + "_" + (1 + debateRandom.nextInt(VARIANTS.get(group))), wronged, other);
        }

        /** MATCH-05: a penalty kick: who was given it, who took it and how it ended. */
        private String penaltySentence(MatchFacts.Penalty p) {
            String side = p.home() ? f.home() : f.away();
            String other = p.home() ? f.away() : f.home();
            String taker = p.taker() != null ? p.taker() : format("report_a_man_of", side);
            String group = "report_penalty_" + p.result().name().toLowerCase(java.util.Locale.ROOT);
            int n = VARIANTS.get(group);
            return format((modern && MODERN.containsKey(group) ? group + "_md" : group) + "_" + (1 + penaltyRandom.nextInt(n)),
                    side, taker, other);
        }

        private String tossVariant(String group) {
            int n = VARIANTS.get(group);
            return (modern && MODERN.containsKey(group) ? group + "_md" : group) + "_" + (1 + tossRandom.nextInt(n));
        }

        private String occasion() {
            String ground = f.ground() != null ? f.ground() : format("report_ground_of", f.home());
            int weekday = f.date() != null ? f.date().getDayOfWeek().getValue() : 6;
            String day = t("report_weekday_" + weekday);
            String crowd = f.attendance() > 0
                    ? " " + format(variant("report_crowd"), number(roundCrowd(f.attendance())))
                    : "";
            if (f.matchType() == Match.LEAGUE_MATCH) {
                String competition = f.competition() != null ? f.competition() : t("report_the_league");
                return format(variant("report_occasion_league"), f.home(), f.away(), competition, ground, day, crowd);
            }
            if (f.matchType() == Match.CUP_MATCH) {
                String competition = f.competition() != null ? f.competition() : t("report_the_cup");
                String group = f.replay() ? "report_occasion_cup_replay" : "report_occasion_cup";
                return format(variant(group), f.home(), f.away(), competition, ground, day, crowd, roundName());
            }
            return format(variant("report_occasion_friendly"), f.home(), f.away(), "", ground, day, crowd);
        }

        private String half(int htH, int htA) {
            if (htH == 0 && htA == 0) {
                return format(variant("report_half_goalless"), f.home(), f.away());
            }
            if (htH == htA) {
                return format(variant("report_half_level"), level(htH), f.home(), f.away());
            }
            boolean homeLeads = htH > htA;
            String leader = homeLeads ? f.home() : f.away();
            String other = homeLeads ? f.away() : f.home();
            String phrase = goalsTo(Math.max(htH, htA), Math.min(htH, htA));
            MatchFacts.Goal first = f.goals().get(0);
            if (first.home() == homeLeads && first.scorer() != null && first.minute() >= 2
                    && first.minute() <= EARLY) {
                return format(variant("report_half_early"), leader, phrase, first.scorer(), num(first.minute()),
                        other);
            }
            return format(variant("report_half_lead"), leader, phrase, other);
        }

        private String play(Situation s, boolean known, String winner, String loser) {
            List<MatchFacts.Goal> goals = f.goals();
            switch (s) {
            case GOALLESS:
                return format(variant("report_play_goalless"), f.home(), f.away());
            case DRAW: {
                MatchFacts.Goal last = goals.get(goals.size() - 1);
                if (known && last.minute() >= LATE && last.scorer() != null) {
                    String equalising = last.home() ? f.home() : f.away();
                    String other = last.home() ? f.away() : f.home();
                    return format(variant("report_play_late_equaliser"), equalising, other, last.scorer(),
                            fromTime(last.minute()));
                }
                return format(variant("report_play_draw"), f.home(), f.away());
            }
            case ROUT:
                return format(variant("report_play_rout"), winner, loser);
            default:
                break;
            }
            if (known) {
                boolean winnerHome = f.homeGoals() > f.awayGoals();
                int diff = 0;
                boolean trailed = false;
                int deciding = -1;
                for (int i = 0; i < goals.size(); i++) {
                    int before = diff;
                    diff += goals.get(i).home() == winnerHome ? 1 : -1;
                    trailed |= diff < 0;
                    if (before == 0 && diff == 1) {
                        deciding = i;
                    }
                }
                MatchFacts.Goal decider = deciding >= 0 ? goals.get(deciding) : null;
                if (s == Situation.NARROW && decider != null && decider.minute() >= LATE && decider.scorer() != null) {
                    return format(variant("report_play_late_winner"), winner, loser, decider.scorer(),
                            fromTime(decider.minute()));
                }
                if (trailed) {
                    return format(variant("report_play_comeback"), winner, loser);
                }
                if (deciding == 0) {
                    return format(variant("report_play_led"), winner, loser);
                }
            }
            return format(variant("report_play_win"), winner, loser);
        }

        private String scorers(boolean known) {
            int h = f.homeGoals();
            int a = f.awayGoals();
            if (h + a == 1) {
                MatchFacts.Goal only = f.goals().get(0);
                return format(variant("report_scorers_single"), side(only.home(), known), team(only.home()));
            }
            if (h > 0 && a > 0) {
                return format(variant("report_scorers_both"), side(true, known), f.home(), side(false, known),
                        f.away());
            }
            boolean home = h > 0;
            return format(variant("report_scorers_one"), side(home, known), team(home));
        }

        private String close(Situation s, String winner, String loser) {
            Object[] args = { f.home(), f.homeGoals(), f.away(), f.awayGoals(), winner, loser };
            if (f.matchType() == Match.CUP_MATCH) {
                if (s != Situation.DRAW && s != Situation.GOALLESS) {
                    return format(variant(f.cupFinal() ? "report_close_cup_final" : "report_close_cup_through"),
                            args);
                }
                if (!f.replay()) {
                    return format(variant("report_close_cup_replay"), args);
                }
            }
            return format(variant("report_close"), args);
        }

        // ------------------------------------------------------------------------------------- E-17 events

        /** The ground and the weather, from the surface and wetness the match was played on. */
        private String weather(MatchFacts.Play play) {
            Surface surface = play.surface() >= 0 && play.surface() < Surface.values().length
                    ? Surface.values()[play.surface()] : Surface.DRY;
            switch (surface) {
                case FROZEN:
                    return format(variant("report_weather_frozen"), f.home(), f.away());
                case MUDDY:
                    return format(variant("report_weather_muddy"), f.home(), f.away());
                case WET:
                    return format(variant("report_weather_wet"), f.home(), f.away());
                default:
                    // FIX-REV88-E (REV88-11): the report reads the sky the preview forecast names (one set of cuts)
                    return format(variant(skyKey(play.wetness())), f.home(), f.away());
            }
        }

        /** 1 when the home side pressed from the kick-off, -1 the away side, 0 neither. */
        private static int pressing(MatchFacts.Play play) {
            int h = play.openingHome();
            int a = play.openingAway();
            if (h >= PRESS_SHOTS && h >= 2 * a) {
                return 1;
            }
            return a >= PRESS_SHOTS && a >= 2 * h ? -1 : 0;
        }

        /** 1 when the home keeper was the busier and busy enough (named), -1 the away keeper, 0 neither. */
        private static int busyKeeper(MatchFacts.Play play) {
            boolean home = play.homeSaves() >= play.awaySaves();
            int saves = home ? play.homeSaves() : play.awaySaves();
            String name = home ? play.homeKeeper() : play.awayKeeper();
            return saves >= BUSY_KEEPER_SAVES && name != null ? (home ? 1 : -1) : 0;
        }

        /** ERA-1891-VIEW: an appeal the home umpire's lean decided (not the crowd's roar, detail 2) */
        static boolean umpiresLean(MatchFacts.Incident i) {
            return (i.type() == MatchEventType.OFFSIDE_APPEAL || i.type() == MatchEventType.FOUL) && i.detail() != 2
                    && i.detail() != 3; // ENG-LINESMEN: 2 the crowd, 3 a linesman's flag (both told from 1891)
        }

        /** How telling an incident is: a sending-off over a man carried off over a lace cut over a passenger. */
        private static int rank(MatchFacts.Incident i) {
            switch (i.type()) {
                case SENDING_OFF:
                    return 5;
                case INJURY:
                    return i.detail() >= 3 ? 4 : 2;
                case LACE_CUT:
                    return 3;
                case WOODWORK: // EV-POST: told when nothing graver happened
                    return 2;
                case OFFSIDE_APPEAL:
                case FOUL: // B-19: a decision the lean decided
                    return 3;
                default:
                    return 1; // the ball grown heavy
            }
        }

        private String incident(MatchFacts.Incident i) {
            String when = when(i.minute());
            switch (i.type()) {
                case DISPUTED_GOAL: {
                    String attackers = team(i.home());
                    String defenders = team(!i.home());
                    String lm = linesmen ? "_lm" : ""; // ERA-1891-VIEW: the referee rules on the field
                    return i.detail() == 1 ? format(variant("report_disputed" + lm), defenders, attackers)
                            : format(variant("report_disputed_denied" + lm), attackers, defenders);
                }
                case SENDING_OFF:
                    return format(variant("report_sent_off"), man(i), when);
                case INJURY:
                    return format(variant(i.detail() >= 3 ? "report_injury_off" : "report_injury_passenger"), man(i),
                            when);
                case LACE_CUT:
                    return format(variant("report_lace_cut"), man(i), when);
                case WOODWORK:
                    return format(variant(i.detail() == MatchEvent.WOODWORK_BAR ? "report_woodwork_bar"
                            : "report_woodwork_post"), man(i), when);
                case OFFSIDE_APPEAL:
                case FOUL: // B-19 (MATCH_VOICES 5.1): only when the lean changed the outcome
                    if (i.detail() == 2) {
                        return format(variant(linesmen ? "report_voice_crowd_lm" : "report_voice_crowd"), f.home(), when);
                    }
                    if (i.detail() == 3) { // ENG-LINESMEN: a club linesman's flag carried the referee
                        return format(variant(crew != null && crew.neutral() ? "report_voice_flag_ln" : "report_voice_flag_lm"),
                                team(i.home()), when);
                    }
                    // REF-01: the home umpire by name (same variant count, so the report's stream is unchanged)
                    return crew == null ? format(variant("report_voice_lean"), f.home(), when)
                            : format(variant("report_voice_lean_named"), f.home(), when, crew.homeUmpire().surname());
                default:
                    return format(variant("report_heavy_ball"), f.home(), f.away());
            }
        }

        /** "Ross of Preston North End", or "a Preston North End man" when his name is not known. */
        private String man(MatchFacts.Incident i) {
            return i.name() != null ? format("report_man_of", i.name(), team(i.home()))
                    : format("report_a_man_of", team(i.home()));
        }

        /** "early in the game", "before the interval", "after the interval", "late in the game" */
        private String when(int minute) {
            if (minute <= EARLY) {
                return t("report_when_early");
            }
            if (minute <= GoalMinutes.HALF) {
                return t("report_when_first");
            }
            return minute >= LATE ? t("report_when_late") : t("report_when_second");
        }

        // ------------------------------------------------------------------------------------- pieces

        /** One side's scorers in order of their first goal: "Ross (12, 55 min.) and Goodall (40 min.)". */
        private String side(boolean home, boolean known) {
            Map<String, List<Integer>> byScorer = new LinkedHashMap<>();
            for (MatchFacts.Goal g : f.goals()) {
                if (g.home() == home) {
                    String name = g.scorer() != null ? g.scorer() : t("report_scrimmage");
                    byScorer.computeIfAbsent(name, k -> new ArrayList<>()).add(g.minute());
                }
            }
            List<String> entries = new ArrayList<>();
            for (Map.Entry<String, List<Integer>> e : byScorer.entrySet()) {
                if (known) {
                    StringBuilder minutes = new StringBuilder();
                    for (Integer m : e.getValue()) {
                        if (minutes.length() > 0) {
                            minutes.append(", ");
                        }
                        minutes.append(m);
                    }
                    entries.add(format("report_scorer_minutes", e.getKey(), minutes));
                } else if (e.getValue().size() > 1) {
                    entries.add(format("report_scorer_count", e.getKey(), e.getValue().size()));
                } else {
                    entries.add(e.getKey());
                }
            }
            return joinAnd(entries);
        }

        private String joinAnd(List<String> items) {
            if (items.size() <= 1) {
                return items.isEmpty() ? "" : items.get(0);
            }
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < items.size() - 1; i++) {
                if (i > 0) {
                    sb.append(", ");
                }
                sb.append(items.get(i));
            }
            return sb.append(' ').append(t("report_and")).append(' ').append(items.get(items.size() - 1)).toString();
        }

        private String team(boolean home) {
            return home ? f.home() : f.away();
        }

        /** "the second round", "the semi-final", ... (with its article: Spanish rounds differ in gender and number) */
        private String roundName() {
            int ties = f.roundTies();
            if (ties == 1) {
                return t("report_round_final");
            }
            if (ties == 2) {
                return t("report_round_semi");
            }
            if (ties == 4) {
                return t("report_round_quarter");
            }
            int round = Math.max(1, f.round());
            if (round <= 6) {
                return format("report_round_ordinal", t("report_ordinal_" + round));
            }
            return format("report_round_number", round);
        }

        /** "two goals to one", "one goal to nil" */
        private String goalsTo(int more, int fewer) {
            return more == 1 ? format("report_goals_to_one", num(fewer)) : format("report_goals_to", num(more),
                    num(fewer));
        }

        /** "one goal each", "two goals each" */
        private String level(int each) {
            return each == 1 ? t("report_level_one") : format("report_level", num(each));
        }

        /** "five minutes from time", "a minute from time", "in the last minute" */
        private String fromTime(int minute) {
            int left = 90 - minute;
            if (left <= 0) {
                return t("report_last_minute");
            }
            return left == 1 ? t("report_minute_from_time_one") : format("report_minutes_from_time", num(left));
        }

        private String num(int n) {
            return n >= 0 && n <= MAX_WORD ? t("report_num_" + n) : String.valueOf(n);
        }

        /** A press estimate: to the hundred below 1,000, else to the 500. */
        private static int roundCrowd(int attendance) {
            if (attendance < 1000) {
                return Math.max(100, (int) Math.round(attendance / 100.0) * 100);
            }
            return (int) Math.round(attendance / 500.0) * 500;
        }

        /** Digits grouped by three with the language's separator ("6,000" / "6.000"). */
        private String number(int n) {
            String digits = String.valueOf(n);
            String sep = t("report_number_group");
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < digits.length(); i++) {
                if (i > 0 && (digits.length() - i) % 3 == 0) {
                    sb.append(sep);
                }
                sb.append(digits.charAt(i));
            }
            return sb.toString();
        }

        private boolean beforeNets() {
            // G-11: goal nets from the era profile (League-wide 1891-92, ERA_TIMELINE.md): no "was it in?" after
            return f.date() == null || !EraRules.goalNets(f.date(), f.competitionId(), f.homeCountry());
        }

        private String variant(String group) {
            if (modern) {
                String base = group.endsWith("_lm") ? group.substring(0, group.length() - 3) : group;
                Integer n = MODERN.get(base);
                if (n != null) {
                    return base + "_md_" + (1 + random.nextInt(n));
                }
            }
            return group + "_" + (1 + random.nextInt(VARIANTS.get(group)));
        }

        private String t(String key) {
            if (modern && "report_scrimmage".equals(key)) { // ARGMD-04
                String md = text.apply("report_scrimmage_md");
                if (md != null && !md.equals("report_scrimmage_md")) {
                    return md;
                }
            }
            String value = text.apply(key);
            return value == null ? key : value;
        }

        private String format(String key, Object... args) {
            String result = t(key);
            for (int i = 0; i < args.length; i++) {
                result = result.replace("{" + i + "}", String.valueOf(args[i]));
            }
            return result;
        }

        private static String capitalise(String s) {
            if (s == null || s.isEmpty() || !Character.isLowerCase(s.charAt(0))) {
                return s;
            }
            return Character.toUpperCase(s.charAt(0)) + s.substring(1);
        }
    }
}
