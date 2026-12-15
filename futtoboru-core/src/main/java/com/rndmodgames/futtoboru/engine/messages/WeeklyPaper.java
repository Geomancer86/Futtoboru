package com.rndmodgames.futtoboru.engine.messages;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

import com.rndmodgames.futtoboru.data.AnnualMeetingRecord;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.CommitteeMover;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.engine.regen.HypeLines;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.engine.foreign.ForeignLeagues;
import com.rndmodgames.futtoboru.engine.season.MeetingReport;
import com.rndmodgames.futtoboru.engine.season.TestMatchReport;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.recruitment.Registration;
import com.rndmodgames.futtoboru.data.recruitment.ScotchApproach;
import com.rndmodgames.futtoboru.engine.committee.Committee;
import com.rndmodgames.futtoboru.engine.finances.Money;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.futtoboru.engine.recruitment.CandidatePools;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.GameOptions;
import com.rndmodgames.futtoboru.tables.player.PlayerDetailData;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.futtoboru.data.recruitment.PoolRegion;
import com.rndmodgames.futtoboru.engine.report.MatchFacts;
import com.rndmodgames.futtoboru.engine.report.MatchRatings;
import com.rndmodgames.futtoboru.engine.report.TacticLedger;
import com.rndmodgames.futtoboru.engine.simulation.LeagueStandingsManager;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.Detail;
import com.rndmodgames.futtoboru.system.newgame.LeagueDetail;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;
import com.rndmodgames.futtoboru.engine.contracts.SeasonWindow;

/**
 * F-09: the period newspaper that reaches the inbox each Monday of the season ("The Northern Football Gazette, Monday 10
 * September 1888"). It prints the past week's results in the player's competitions with their scorers, an extract
 * of the League table (the top four and the player's club), the leading scorers, two to four talking points drawn
 * from the stored match events and ratings, and the titles of the authority news announced that week (the circulars
 * themselves stay in the inbox). All wording comes from the language bundles ({@code paper_*}).
 *
 * <p>NP-04: each paper of {@link Press} writes the same stored facts in its own voice (tone, house phrases, the clubs it
 * favours and needles, how many lines of gossip it prints); the player reads the paper of his club's region, and the
 * other papers' issues of the same week are kept as back numbers (see {@code BackNumbers}). No paper prints a fact
 * that is not stored: only the wording, the number of gossip lines and the house lines differ.
 *
 * <p>The text is plain: a line starting with {@link #HEADING} opens a section, so the inbox can set it as a paper
 * ({@code NewspaperView}) while it still reads as text anywhere else.
 */
public final class WeeklyPaper {

    public static final String MSG_TYPE = "NEWSPAPER";
    /** A line starting with this opens a section of the paper. */
    public static final String HEADING = "## ";
    public static final int MAX_POINTS = 4;
    public static final int MAX_RESULTS = 12;
    public static final int TABLE_TOP = 4;
    /** rows of another league's table in the paper (ALL-01f) */
    static final int OTHER_TOP = 3;
    public static final int TOP_SCORERS = 3;
    /** TAC-10: systems listed in the League's column on the systems of play */
    static final int SYSTEMS_SHOWN = 4;
    /** A win by this many goals is a big win. */
    public static final int BIG_WIN = 4;
    /** SCOT-PRO2: the most Scotch-professor lines a number prints (placeholder, D30) */
    public static final int SCOT_LINES = 2;

    private static final String[] MONTHS = { "january", "february", "march", "april", "may", "june", "july",
            "august", "september", "october", "november", "december" };

    /** The wording that changes with a paper's tone: {@code key_partisan}, {@code key_sensational}; sober keeps the key. */
    static final List<String> TONED = List.of("paper_results", "paper_result_line", "paper_talk", "paper_tp_big_win",
            "paper_tp_derby", "paper_else_result", "paper_house");
    static final List<String> TONES = List.of("partisan", "sensational");

    private final SaveGame game;
    private final LocalDate monday;
    private final Function<String, String> text;
    private final Press.Paper paper;
    /** PRESS-FIN: the press the paper belongs to (to count the numbers the club keeps of it) */
    private final Press press;

    private WeeklyPaper(SaveGame game, LocalDate monday, Function<String, String> text, Press.Paper paper,
            Press press) {
        this.game = game;
        this.monday = monday;
        this.text = text;
        this.paper = paper;
        this.press = press;
    }

    /** @return the paper of the week ending the day before {@code monday}, null when it is not due */
    public static Message build(SaveGame game, LocalDate monday) {
        List<Message> issues = buildAll(game, monday);
        return issues.isEmpty() ? null : issues.get(0);
    }

    /** NP-04: this Monday's number of every paper (the player's own first), from the loaded data's papers. */
    public static List<Message> buildAll(SaveGame game, LocalDate monday) {
        Press press = press();
        return buildAll(game, monday, LanguageModLoader::getValue, press, paperOf(game, press));
    }

    private static Press press() {
        DatabaseLoader db = DatabaseLoader.getInstance();
        return db == null ? Press.none() : db.getPress();
    }

    /** @return the paper of the player's club's place (the pool region of his club), the fallback paper elsewhere */
    public static Press.Paper paperOf(SaveGame game, Press press) {
        return paperOf(game == null ? null : game.getCurrentClub(), press);
    }

    /**
     * ARG-PLAY-5: the paper of a club's place: its country's press ({@link Press#forCountry}), then its pool region;
     * every club alike (the player's and the AI's).
     */
    public static Press.Paper paperOf(Club club, Press press) {
        PoolRegion r = club == null ? null : CandidatePools.regionOf(club);
        String province = club == null || club.getState() == null || club.getState().getName() == null ? null
                : com.rndmodgames.futtoboru.system.data.Provinces.slug(club.getState().getName());
        return press.forCountry(countryOf(club)).during(currentYear()).forRegion(r == null ? null : r.dataId(), province);
    }

    /** ARG-PLAY-5: the papers a club's place reads (its country's press, else the default press) */
    public static Press pressOf(Club club, Press press) {
        return inEra(press.forCountry(countryOf(club)).during(currentYear()));
    }

    /**
     * ENG65-AGENTS: the papers of a press that exist in the current game's era. A paper whose regions are pool regions
     * of the data, none of them built in the game's season (an 1888 paper in 1965, a 1960s paper in 1888), is left out;
     * a paper with no regions, or regions the data does not know (a test press), always stays.
     */
    static Press inEra(Press press) {
        SaveGame game = com.rndmodgames.futtoboru.engine.era.EraRules.currentGame();
        DatabaseLoader db = DatabaseLoader.getInstance();
        if (game == null || db == null || db.getRecruitmentData() == null) {
            return press;
        }
        Map<String, PoolRegion> known = db.getRecruitmentData().getPools();
        java.util.Set<String> built = new java.util.HashSet<>();
        for (PoolRegion r : CandidatePools.regions(game, CandidatePools.seasonOf(game))) {
            built.add(r.dataId());
        }
        List<Press.Paper> keep = new ArrayList<>();
        for (Press.Paper p : press.all()) {
            boolean known65 = false;
            boolean live = p.regions().isEmpty();
            for (String r : p.regions()) {
                known65 |= known.containsKey(r);
                live |= built.contains(r);
            }
            if (live || !known65) {
                keep.add(p);
            }
        }
        return keep.size() == press.all().size() ? press : Press.of(keep);
    }

    /** ARGD-06: the calendar year of the current game's date, null with no game (no paper is dated out) */
    static Integer currentYear() {
        SaveGame game = com.rndmodgames.futtoboru.engine.era.EraRules.currentGame();
        return game == null || game.getGameDate() == null ? null : game.getGameDate().getYear();
    }

    /** @return the data id of the club's country, or null */
    static String countryOf(Club club) {
        return club == null || club.getCountry() == null ? null : club.getCountry().getDataId();
    }

    /**
     * NP-04: this Monday's number of every paper of {@code press}, the player's own paper ({@code own}) first (the one
     * that reaches the inbox); empty when no paper is due. Every issue is built from the same stored week.
     */
    public static List<Message> buildAll(SaveGame game, LocalDate monday, Function<String, String> text, Press press,
            Press.Paper own) {
        List<Message> out = new ArrayList<>();
        if (!due(game, monday)) {
            return out;
        }
        List<Press.Paper> order = new ArrayList<>();
        order.add(own);
        Press local = pressOf(game.getCurrentClub(), press); // ARG-PLAY-5: only the papers of the club's country
        for (Press.Paper p : local.all()) {
            if (!p.id().equals(own.id()) && keptAlongside(local, own, p)) {
                order.add(p);
            }
        }
        for (Press.Paper p : order) {
            Message m = new WeeklyPaper(game, monday, text, p, press).write();
            if (m == null) {
                return new ArrayList<>(); // no week to report: no paper at all
            }
            out.add(m);
        }
        return out;
    }

    /**
     * ARG68-06: a club of a country with a press of its own (not the default press) gets the one paper of its place each
     * Monday (its province's or the national one); the country's other papers print nothing for it. The default press
     * keeps its back numbers (NP-02).
     */
    public static boolean keptAlongside(Press press, Press.Paper own, Press.Paper other) {
        return own == null || press == null || press.isDefault(own) || !press.all().contains(own) || !other.hasCountry();
    }

    private static boolean due(SaveGame game, LocalDate monday) {
        return game != null && monday != null && monday.getDayOfWeek() == DayOfWeek.MONDAY
                && game.getCurrentClub() != null
                && (!ContractCalendar.isCloseSeason(monday) || trialPlayedIn(game, monday.minusDays(7), monday)
                        || worldCupRound(game, monday.minusDays(7), monday)
                        || internationalsIn(game, monday.minusDays(7), monday));
    }

    /** NAT-07: true when an international was played in [from, monday): the summer paper prints it. */
    private static boolean internationalsIn(SaveGame game, LocalDate from, LocalDate monday) {
        return !com.rndmodgames.futtoboru.engine.internationals.NationalRecord.between(game, from, monday).isEmpty()
                || !com.rndmodgames.futtoboru.engine.internationals.NationalManagers.newsBetween(game, from, monday)
                        .isEmpty();
    }

    /** NAT-07 (D88): the week's internationals, score and scorers (from the national record). */
    private void internationals(StringBuilder out, LocalDate from) {
        List<com.rndmodgames.futtoboru.engine.internationals.NationalRecord.Entry> week =
                com.rndmodgames.futtoboru.engine.internationals.NationalRecord.between(game, from, monday);
        if (week.isEmpty()) {
            return;
        }
        out.append('\n');
        section(out, "paper_intl");
        for (com.rndmodgames.futtoboru.engine.internationals.NationalRecord.Entry e : week) {
            String scorers = scorers(e.homeScorers(), e.homeMinutes());
            String away = scorers(e.awayScorers(), e.awayMinutes());
            if (!away.isEmpty()) {
                scorers = scorers.isEmpty() ? away : scorers + "; " + away;
            }
            String homeName = com.rndmodgames.futtoboru.engine.internationals.CallUps.countryName(e.home());
            String awayName = com.rndmodgames.futtoboru.engine.internationals.CallUps.countryName(e.away());
            String line;
            if (com.rndmodgames.futtoboru.engine.internationals.AiWindows.KIND_TOUR.equals(e.competition())) {
                line = t("paper_intl_tour_line", awayName, homeName, e.homeGoals(), e.awayGoals()); // NAT-12
            } else if (com.rndmodgames.futtoboru.engine.internationals.AiWindows.KIND_FRIENDLY.equals(e.competition())) {
                line = t("paper_intl_friendly_line", homeName, e.homeGoals(), awayName, e.awayGoals());
            } else {
                line = t("paper_intl_line", homeName, e.homeGoals(), awayName, e.awayGoals());
            }
            out.append(scorers.isEmpty() ? line : line + " " + t("paper_intl_scorers", scorers)).append('\n');
        }
    }

    /** NAT-13: "X appointed manager of Wales" / "X dismissed as manager of Wales". */
    String managerLine(com.rndmodgames.futtoboru.engine.internationals.NationalManagers.News n) {
        return t("appointed".equals(n.kind()) ? "paper_intl_manager_in" : "paper_intl_manager_out", n.name(),
                com.rndmodgames.futtoboru.engine.internationals.CallUps.countryName(n.country()));
    }

    private static String scorers(List<String> names, List<Integer> minutes) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < names.size(); i++) {
            sb.append(i == 0 ? "" : ", ").append(names.get(i));
            if (minutes != null && i < minutes.size()) {
                sb.append(" ").append(minutes.get(i)).append('\'');
            }
        }
        return sb.toString();
    }

    /** H-14a: true when a round of the 1966 World Cup ended in [from, monday): the summer paper prints it. */
    private static boolean worldCupRound(SaveGame game, LocalDate from, LocalDate monday) {
        return com.rndmodgames.futtoboru.engine.internationals.Tournament.roundEndedIn(game,
                from, monday);
    }

    /** TS-02b: true when a trial match was played in [from, monday): the August paper then prints its lines. */
    private static boolean trialPlayedIn(SaveGame game, LocalDate from, LocalDate monday) {
        for (com.rndmodgames.futtoboru.data.recruitment.TrialMatch t : game.getTrialMatches()) {
            if (t != null && t.isPlayed() && t.getDate() != null && !t.getDate().toLocalDate().isBefore(from)
                    && t.getDate().toLocalDate().isBefore(monday) && !t.getTrialists().isEmpty()) {
                return true;
            }
        }
        return false;
    }

    /**
     * @param text the language: key to template (tests pass one bundle)
     * @return the paper, or null when {@code monday} is not a Monday, is in the close season (May to August), the
     *         player has no club in a League, or no match of his competitions was played that week
     */
    public static Message build(SaveGame game, LocalDate monday, Function<String, String> text) {
        if (!due(game, monday)) {
            return null;
        }
        return new WeeklyPaper(game, monday, text, Press.FALLBACK, Press.none()).write();
    }

    /** Every language key the paper can use (for the bundle tests). */
    public static List<String> keys() {
        List<String> keys = new ArrayList<>(List.of("paper_title", "paper_house", "paper_house_row", "paper_results", "paper_result_line",
                "paper_scorers", "paper_scorer_minute", "paper_own_goal", "paper_table", "paper_table_row",
                "paper_table_gap", "paper_leading", "paper_leading_row", "paper_talk", "paper_tp_disputed_stood",
                "paper_tp_disputed_off", "paper_tp_disputed_stood_lm", "paper_tp_disputed_off_lm", "paper_tp_sent_off", "paper_tp_lace", "paper_tp_heavy", "paper_tp_best",
                "paper_tp_big_win", "paper_tp_derby", "paper_derby", "paper_derby_win", "paper_derby_draw",
                "paper_derby_loss", "paper_derby_named_win", "paper_derby_named_draw", "paper_derby_named_loss", "paper_derby_mood_win", "paper_derby_mood_draw", "paper_derby_mood_loss",
                "paper_gates", "paper_gate_row", "paper_gate_total",
                "paper_committee", "paper_committee_mood", "paper_committee_why", "paper_supporters", "paper_elsewhere", "paper_meetings", "paper_meeting_one",
                "paper_meeting_two", "paper_meeting_nobody", "paper_meeting_excused", "paper_testmatches",
                "paper_test_arranged", "paper_test_result", "paper_test_decided",
                "paper_intl", "paper_intl_line", "paper_intl_scorers", "paper_intl_manager_in", "paper_intl_manager_out",
                "paper_else_signing", "paper_else_tactic_change", "paper_game_combination", "paper_game_longShort",
                "paper_game_longRushes", "paper_game_dribbling", "paper_else_dismissed", "secretary_move_line", "secretary_poach_line", "succession_ai_line", "career06_paper_line", "paper_else_elected", "paper_else_out",
                "paper_else_result", "paper_else_lamp", "paper_authority", "paper_authority_row", "paper_new_clubs", "paper_abroad", "paper_abroad_row",
                "paper_abroad_sim", "paper_abroad_champions", "paper_abroad_cont_row", "paper_abroad_cont_champions",
                "cont_round_preliminary", "cont_round_first", "cont_round_quarter-final", "cont_round_semi-final",
                "cont_round_final", "foreign_argentina_name", "msg_date", "paper_rumour",
                "paper_reliability_1", "paper_reliability_2", "paper_reliability_3", "paper_reliability_4",
                "paper_reliability_5", "stars_text_exact", "stars_text_range", "stars_in_words",
                "scotpro2_paper_signed", "scotpro2_paper_kept", "marron_paper_hint", "marron_paper_verdict_fine",
                "marron_paper_verdict_points", "marron_paper_verdict_ban", "trialmatch_paper_head",
                "trialmatch_paper_line", "trialmatch_paper_line_nohome", "trialmatch_paper_side_first",
                "trialmatch_paper_side_reserves", "trialmatch_paper_goals", "trialmatch_paper_good",
                "trialmatch_paper_fair", "trialmatch_paper_poor"));
        keys.addAll(HypeLines.keys());
        for (String key : TONED) {
            for (String tone : TONES) {
                keys.add(key + "_" + tone);
            }
        }
        for (int d = 1; d <= 7; d++) {
            keys.add("report_weekday_" + d);
        }
        for (String m : MONTHS) {
            keys.add("msg_month_" + m);
        }
        return keys;
    }

    // ---------------------------------------------------------------------------------------------------- the paper

    private Message write() {
        Club own = game.getCurrentClub();
        LocalDate from = monday.minusDays(7);
        List<String> trial = trialLines(from);
        if (ContractCalendar.isCloseSeason(monday)) { // TS-02b: the August trials are the whole of a summer number
            boolean cup = worldCupRound(game, from, monday);
            if (trial.isEmpty() && !cup && !internationalsIn(game, from, monday)) {
                return null;
            }
            StringBuilder summer = new StringBuilder();
            if (!trial.isEmpty()) {
                trialSection(summer, trial);
            }
            internationals(summer, from);
            worldCup(summer, from);
            return issue(summer.toString());
        }
        List<League> leagues = leaguesOf(own);
        if (leagues.isEmpty()) {
            return null;
        }
        List<Match> week = weekMatches(own, leagues, from);
        StringBuilder news = new StringBuilder(); // LG-1892g: the meeting and the test matches, two sections
        meetings(news, from);
        testMatches(news, from);
        internationals(news, from);
        qualifying(news, from);
        routes(news, from);
        if (week.isEmpty() && news.length() == 0 && trial.isEmpty()) {
            return null;
        }
        League league = leagues.get(0);
        List<MatchFacts> facts = new ArrayList<>();
        for (Match m : week) {
            facts.add(MatchFacts.of(game, m));
        }

        StringBuilder out = new StringBuilder();
        if (!facts.isEmpty()) {
            section(out, "paper_results");
        }
        for (int i = 0; i < facts.size() && i < MAX_RESULTS; i++) {
            out.append(resultLine(facts.get(i))).append('\n');
        }
        for (Match m : week) { // GP-04: a substitute who came on for the secretary's club
            for (String line : com.rndmodgames.futtoboru.engine.report.SubstituteWords.paperLines(game, m, own, text)) {
                out.append(line).append('\n');
            }
        }
        house(out, week, facts);
        derbyHeadline(out, own, week, facts);
        table(out, league, own);
        leading(out, league);
        systems(out, league);
        otherLeagues(out, league, from);
        out.append(news);
        trialSection(out, trial);
        talkingPoints(out, week, facts);
        if (prints("gates")) {
            gates(out, week);
        }
        committee(out, own);
        elsewhere(out, own, week, facts, from);
        if (prints("transfers")) {
            transfers(out, from);
        }
        if (prints("authority")) {
            authority(out, from);
        }
        if (prints("abroad")) {
            abroad(out, from);
        }
        worldCup(out, from);
        return issue(out.toString());
    }

    /**
     * ARGREV-11: a paper of a country's own press chooses the optional news sections it runs, by its id (stable, so a
     * number never changes with the week), so four papers of one week no longer print the same page. The default
     * (English) press and the fallback print every section.
     */
    private boolean prints(String section) {
        return prints(paper, section);
    }

    static boolean prints(Press.Paper paper, String section) {
        if (!paper.hasCountry()) {
            return true;
        }
        return Math.floorMod((paper.id() + ":" + section).hashCode(), 2) == 0;
    }

    private Message issue(String body) {
        Message m = new Message();
        m.setCategory(MessageCategory.LEAGUE);
        m.setMessageType(MSG_TYPE);
        m.setPriority(MessagePriority.NORMAL);
        m.setTitle(t("paper_title", paper.name(), dateLine(monday)));
        m.setActionData(paper.id()); // NP-04: the paper this number belongs to (NewspaperView draws it from its tokens)
        m.setPlainTextMessage(LetterTokens.tidy(body));
        m.setMessageTime(monday.atStartOfDay());
        m.setIsRead(false);
        m.setIsDeleted(false);
        m.setIsMandatory(false);
        return m;
    }

    /** TS-02b: the player's club's trial match tells every trialist, the AI clubs' one line each, at most this many */
    public static final int TRIAL_AI_LINES = 2;

    private void trialSection(StringBuilder out, List<String> lines) {
        if (lines.isEmpty()) {
            return;
        }
        out.append('\n');
        section(out, "trialmatch_paper_head");
        for (String line : lines) {
            out.append(line).append('\n');
        }
    }

    /**
     * TS-02b: the trial matches played in the week: a line per trialist of the player's club (the paper names him, his
     * club, the side and how he looked), and for the AI clubs the one man who caught the eye at the first
     * {@link #TRIAL_AI_LINES} clubs (earliest, then lowest club id); never a number, only the paper's words.
     */
    public static List<String> trialLines(SaveGame game, LocalDate monday, Function<String, String> text) {
        return new WeeklyPaper(game, monday, text, Press.FALLBACK, Press.none()).trialLines(monday.minusDays(7));
    }

    List<String> trialLines(LocalDate from) {
        List<com.rndmodgames.futtoboru.data.recruitment.TrialMatch> week = new ArrayList<>();
        for (com.rndmodgames.futtoboru.data.recruitment.TrialMatch t : game.getTrialMatches()) {
            if (t != null && t.isPlayed() && t.getDate() != null && !t.getTrialists().isEmpty()
                    && !t.getDate().toLocalDate().isBefore(from) && t.getDate().toLocalDate().isBefore(monday)
                    && game.getClubById(t.getClub()) != null) {
                week.add(t);
            }
        }
        week.sort(Comparator.comparing(com.rndmodgames.futtoboru.data.recruitment.TrialMatch::getDate)
                .thenComparing(com.rndmodgames.futtoboru.data.recruitment.TrialMatch::getClub));
        List<String> out = new ArrayList<>();
        int ai = 0;
        for (com.rndmodgames.futtoboru.data.recruitment.TrialMatch t : week) {
            Club club = game.getClubById(t.getClub());
            if (isOwn(t.getClub())) {
                for (com.rndmodgames.futtoboru.data.recruitment.TrialMatch.Trialist e : t.getTrialists()) {
                    out.add(trialLine(t, club, e));
                }
            } else if (ai < TRIAL_AI_LINES) {
                com.rndmodgames.futtoboru.data.recruitment.TrialMatch.Trialist best = null;
                for (com.rndmodgames.futtoboru.data.recruitment.TrialMatch.Trialist e : t.getTrialists()) {
                    if (best == null || e.getMark() > best.getMark()) {
                        best = e;
                    }
                }
                out.add(trialLine(t, club, best));
                ai++;
            }
        }
        return out;
    }

    private String trialLine(com.rndmodgames.futtoboru.data.recruitment.TrialMatch t, Club club,
            com.rndmodgames.futtoboru.data.recruitment.TrialMatch.Trialist e) {
        LocalDate day = t.getDate().toLocalDate();
        String ground = club.getStadium() != null && club.getStadium().getName() != null
                ? club.getStadium().getName() : club.getName();
        com.rndmodgames.futtoboru.data.Position pos = e.getPosition() != null
                ? com.rndmodgames.futtoboru.data.Position.valueOf(e.getPosition())
                : com.rndmodgames.futtoboru.data.Position.CENTRE_FORWARD;
        String side = t(e.isFirst() ? "trialmatch_paper_side_first" : "trialmatch_paper_side_reserves");
        String how = e.getGoals() > 0 ? t("trialmatch_paper_goals", e.getGoals())
                : t(e.getMark() >= 70 ? "trialmatch_paper_good" : e.getMark() >= 45 ? "trialmatch_paper_fair"
                        : "trialmatch_paper_poor");
        String name = e.getName() != null ? e.getName() : "?";
        return e.getHome() != null
                ? t("trialmatch_paper_line", ground, t("report_weekday_" + day.getDayOfWeek().getValue()), side,
                        com.rndmodgames.futtoboru.engine.positions.PlaceWords.name(pos, club, day), name, e.getHome(), how)
                : t("trialmatch_paper_line_nohome", ground, t("report_weekday_" + day.getDayOfWeek().getValue()),
                        side, com.rndmodgames.futtoboru.engine.positions.PlaceWords.name(pos, club, day), name, how);
    }

    private List<League> leaguesOf(Club own) {
        List<League> leagues = new ArrayList<>();
        if (own.getId() == null || game.getMainAuthority() == null || game.getMainAuthority().getLeagues() == null) {
            return leagues;
        }
        for (League l : com.rndmodgames.futtoboru.engine.season.Leagues.all(game)) {
            if (l != null && l.getLeagueClubs() != null && l.getLeagueClubs().stream()
                    .anyMatch(c -> c != null && own.getId().equals(c.getId()))) {
                leagues.add(l);
            }
        }
        return leagues;
    }

    /** The League matches of the player's Leagues and the player's own cup matches played in [from, monday). */
    private List<Match> weekMatches(Club own, List<League> leagues, LocalDate from) {
        Map<Long, Match> byId = new LinkedHashMap<>();
        List<Match> out = new ArrayList<>();
        for (League l : leagues) {
            for (Club c : l.getLeagueClubs()) {
                if (c == null || c.getPlayedMatches() == null) {
                    continue;
                }
                for (Match m : c.getPlayedMatches()) {
                    if (m == null || !Boolean.TRUE.equals(m.getIsPlayed()) || m.getMatchType() == null
                            || !inWeek(m, from)) {
                        continue;
                    }
                    boolean mine = own.getId().equals(m.getHomeClubId()) || own.getId().equals(m.getAwayClubId());
                    boolean league = m.getMatchType() == Match.LEAGUE_MATCH;
                    boolean cup = m.getMatchType() == Match.CUP_MATCH && mine;
                    if ((league || cup) && byId.putIfAbsent(m.getId(), m) == null) {
                        out.add(m);
                    }
                }
            }
        }
        out.sort(Comparator.comparing(Match::getMatchDateTime).thenComparing(Match::getId));
        return out;
    }

    private boolean inWeek(Match m, LocalDate from) {
        if (m.getMatchDateTime() == null || m.getId() == null) {
            return false;
        }
        LocalDate d = m.getMatchDateTime().toLocalDate();
        return !d.isBefore(from) && d.isBefore(monday);
    }

    private String resultLine(MatchFacts f) {
        StringBuilder sb = new StringBuilder(
                t("paper_result_line", f.home(), f.homeGoals(), f.away(), f.awayGoals()));
        List<String> names = new ArrayList<>();
        for (MatchFacts.Goal g : f.goals()) {
            String who = g.scorer() == null ? t("paper_own_goal") : g.scorer();
            names.add(g.minute() > 0 ? t("paper_scorer_minute", who, g.minute()) : who);
        }
        if (!names.isEmpty()) {
            sb.append(' ').append(t("paper_scorers", String.join(", ", names)));
        }
        return sb.toString();
    }

    /**
     * TAC-10: the League's column on the systems of play: on the first Monday of the month, which shape and passing
     * game are doing best this season, from every club's tactics ledger (League matches only; a system needs
     * {@link TacticLedger#MIN_SYSTEM} team-matches before it is printed). Nothing is printed when no system qualifies.
     */
    private void systems(StringBuilder out, League league) {
        if (monday.getDayOfMonth() > 7) {
            return;
        }
        List<TacticLedger.SystemLine> lines = TacticLedger.leagueSystems(game, league,
                TacticLedger.seasonOf(monday.minusDays(1)));
        if (lines.isEmpty()) {
            return;
        }
        out.append('\n');
        section(out, "paper_systems", league.getName());
        out.append(t("paper_systems_lead", systemName(lines.get(0)))).append('\n');
        for (int i = 0; i < lines.size() && i < SYSTEMS_SHOWN; i++) {
            TacticLedger.SystemLine s = lines.get(i);
            out.append(t("paper_systems_row", systemName(s), s.matches(), s.won(), s.drawn(), s.lost(),
                    s.goalsFor(), s.goalsAgainst())).append('\n');
        }
    }

    /** "the 2-3-5 with the combination game" */
    private String systemName(TacticLedger.SystemLine s) {
        String key = TacticLedger.passingLabelKey(s.passing());
        return t("paper_system_name", s.shape(), key != null ? t(key) : s.passing());
    }

    /** one printed row of a table */
    private record Line(Long clubId, String name, int played, int points, int goalDifference) {
    }

    /**
     * ARG68-11: the rows of the table the league shows (best first): its stage table (the final table of a decided
     * stage, the current stage once it has games) when the league plays one, else its own division's table. Never a
     * table cleared back to zero after a stage ended.
     */
    List<Line> tableLines(League league) {
        com.rndmodgames.futtoboru.engine.season.StageTables.View stage =
                com.rndmodgames.futtoboru.engine.season.StageTables.of(game, league, monday);
        if (stage != null) {
            List<Line> out = new ArrayList<>();
            for (com.rndmodgames.futtoboru.data.LeagueStandingRow r : stage.rows()) {
                Club c = r.getClubId() != null ? game.getClubById(r.getClubId()) : null;
                if (c != null) {
                    int gf = r.getGoalsFor() != null ? r.getGoalsFor() : 0;
                    int ga = r.getGoalsAgainst() != null ? r.getGoalsAgainst() : 0;
                    out.add(new Line(c.getId(), c.getName(), r.getPlayed() != null ? r.getPlayed() : 0,
                            r.getPoints() != null ? r.getPoints() : 0, gf - ga));
                }
            }
            if (!out.isEmpty() && out.get(0).played() > 0) {
                return out;
            }
        }
        List<Line> out = new ArrayList<>();
        for (Club c : new LeagueStandingsManager().calculateStandings(league)) {
            out.add(new Line(c.getId(), c.getName(), c.getMatchesPlayed(), c.getPoints(), c.getGoalDifference()));
        }
        return out;
    }

    private void table(StringBuilder out, League league, Club own) {
        List<Line> standings = tableLines(league);
        if (standings.isEmpty()) {
            return;
        }
        out.append('\n');
        section(out, "paper_table", league.getName());
        for (int i = 0; i < standings.size() && i < TABLE_TOP; i++) {
            out.append(tableRow(i + 1, standings.get(i))).append('\n');
        }
        int at = -1;
        for (int i = 0; i < standings.size(); i++) {
            if (standings.get(i).clubId() != null && own != null && standings.get(i).clubId().equals(own.getId())) {
                at = i;
            }
        }
        if (at >= TABLE_TOP) {
            if (at > TABLE_TOP) {
                out.append(t("paper_table_gap")).append('\n');
            }
            out.append(tableRow(at + 1, standings.get(at))).append('\n');
        }
    }

    /**
     * LG-1892g: the annual meetings held in the week (ballot one, and ballot two when the Second Division was filled),
     * read from the save's own votes. The May meetings fall in the close season, when no paper is printed: the first
     * paper of September carries them once (a number of the paper already holding the line is not repeated).
     */
    private void meetings(StringBuilder out, LocalDate from) {
        LocalDate since = SeasonWindow.isFirstLeagueMonth(monday) // ARG-PLAY-2
                ? SeasonWindow.lastCloseSeasonStart(monday) : from;
        List<String> lines = new ArrayList<>();
        for (MeetingReport.Meeting m : MeetingReport.held(game)) {
            if (m.held() == null || m.held().isBefore(since) || !m.held().isBefore(monday)) {
                continue;
            }
            String one = t("paper_meeting_one", m.league().getName(), m.one().places(), m.season(),
                    names(m.one().elected()), names(m.one().left()));
            if (alreadyPrinted(one)) {
                continue;
            }
            lines.add(one);
            if (m.two() != null) {
                lines.add(t("paper_meeting_two", m.two().places(), names(m.two().elected()), names(m.two().left())));
            }
            if (m.excused() != null) {
                lines.add(t("paper_meeting_excused", m.excused()));
            }
        }
        if (lines.isEmpty()) {
            return;
        }
        out.append('\n');
        section(out, "paper_meetings");
        for (String line : lines) {
            out.append(line).append('\n');
        }
    }

    /** ARG67-10: the clubs that qualified for, or missed, a competition by their route this week. */
    private void routes(StringBuilder out, LocalDate from) {
        List<String> lines = com.rndmodgames.futtoboru.engine.committee.RouteGoals.weekLines(game, from, monday,
                key -> t(key));
        if (lines.isEmpty()) {
            return;
        }
        out.append('\n');
        section(out, "paper_route");
        for (String line : lines) {
            out.append(line).append('\n');
        }
    }

    /** FA-QUAL65: one line per cup qualifying round decided in the week (played in the background). */
    private void qualifying(StringBuilder out, LocalDate from) {
        List<String> lines = com.rndmodgames.futtoboru.engine.cup.CupQualifyingNews.weekLines(game, from, monday,
                key -> t(key));
        if (lines.isEmpty()) {
            return;
        }
        out.append('\n');
        section(out, "paper_qualifying");
        for (String line : lines) {
            out.append(line).append('\n');
        }
    }

    private String names(List<String> clubs) {
        return clubs.isEmpty() ? t("paper_meeting_nobody") : String.join(", ", clubs);
    }

    private boolean alreadyPrinted(String line) {
        if (game.getAllMessages() == null) {
            return false;
        }
        for (Message m : game.getAllMessages()) {
            if (m != null && MSG_TYPE.equals(m.getMessageType()) && m.getPlainTextMessage() != null
                    && m.getPlainTextMessage().contains(line)) {
                return true;
            }
        }
        return false;
    }

    /**
     * LG-1892g: the test matches between the divisions: the ties once arranged (while none is played), each result of
     * the week with its replays, and who goes up and down once every tie is decided. No table is mixed: the divisions
     * keep their own tables above.
     */
    private void testMatches(StringBuilder out, LocalDate from) {
        TestMatchReport.Series series = TestMatchReport.latest(game);
        if (series == null) {
            return;
        }
        List<String> lines = new ArrayList<>();
        boolean anyPlayed = false;
        LocalDate last = null;
        boolean allDecided = true;
        for (TestMatchReport.Tie tie : series.ties()) {
            allDecided &= tie.meaning() != null;
            for (TestMatchReport.Game g : tie.games()) {
                anyPlayed |= g.played();
                last = last == null || g.day().isAfter(last) ? g.day() : last;
                if (g.played() && !g.day().isBefore(from) && g.day().isBefore(monday)) {
                    lines.add(t("paper_test_result", g.when(), g.score()));
                }
            }
        }
        if (!anyPlayed) {
            for (TestMatchReport.Tie tie : series.ties()) {
                String when = tie.games().isEmpty() ? "" : tie.games().get(0).when();
                lines.add(t("paper_test_arranged", tie.first(), tie.tie().getFirstPlace(),
                        series.firstDivision().getName(), tie.second(), tie.tie().getSecondPlace(),
                        series.secondDivision().getName(), tie.ground(), when));
            }
        }
        if (anyPlayed && allDecided && last != null && !last.isBefore(from) && last.isBefore(monday)) {
            lines.add(t("paper_test_decided"));
            for (TestMatchReport.Tie tie : series.ties()) {
                lines.add(tie.meaning());
            }
        }
        if (lines.isEmpty()) {
            return;
        }
        out.append('\n');
        section(out, "paper_testmatches");
        for (String line : lines) {
            out.append(line).append('\n');
        }
    }

    /** LD-12: what the paper prints of another league, by its detail (LEAGUE_DETAIL 3.6, paper row) */
    enum OtherShare {
        /** Full / Quick: its table's top rows, as before */
        TABLE,
        /** Squads / Scores: the week's result lines only, capped at {@link ForeignLeagues#PAPER_LINES} */
        RESULTS,
        /** Names / Off: nothing runs, nothing printed */
        NONE
    }

    /** LD-12: the paper's share of a league at this detail */
    static OtherShare otherShare(Detail detail) {
        if (detail == null || detail.canBePlayable()) {
            return OtherShare.TABLE;
        }
        return detail.stars() >= Detail.SCORES.stars() ? OtherShare.RESULTS : OtherShare.NONE;
    }

    /**
     * ALL-01f: the top of each other league that played, its own table under its own name (never merged). LD-12: a
     * league below Quick prints only its week's result lines (capped), one at Names or Off nothing.
     */
    private void otherLeagues(StringBuilder out, League own, LocalDate from) {
        for (League other : Leagues.all(game)) {
            if (other == own || other.getName() == null || other.getLeagueClubs() == null) {
                continue;
            }
            OtherShare share = otherShare(LeagueDetail.of(game, other).detail());
            if (share == OtherShare.NONE) {
                continue;
            }
            if (share == OtherShare.RESULTS) {
                otherResults(out, other, from);
                continue;
            }
            List<Line> standings = tableLines(other);
            if (standings.isEmpty() || standings.get(0).played() == 0) {
                continue;
            }
            out.append('\n');
            section(out, "paper_table", other.getName());
            for (int i = 0; i < standings.size() && i < OTHER_TOP; i++) {
                out.append(tableRow(i + 1, standings.get(i))).append('\n');
            }
        }
    }

    /** LD-12: a league below Quick: the week's League results under its name, at most {@link ForeignLeagues#PAPER_LINES} */
    private void otherResults(StringBuilder out, League other, LocalDate from) {
        Map<Long, Match> byId = new LinkedHashMap<>();
        for (Club c : other.getLeagueClubs()) {
            if (c == null || c.getPlayedMatches() == null) {
                continue;
            }
            for (Match m : c.getPlayedMatches()) {
                if (m != null && Boolean.TRUE.equals(m.getIsPlayed()) && m.getMatchType() != null
                        && m.getMatchType() == Match.LEAGUE_MATCH && inWeek(m, from)) {
                    byId.putIfAbsent(m.getId(), m);
                }
            }
        }
        if (byId.isEmpty()) {
            return;
        }
        List<Match> week = new ArrayList<>(byId.values());
        week.sort(Comparator.comparing(Match::getMatchDateTime).thenComparing(Match::getId));
        out.append('\n');
        section(out, "ld12_paper_results", other.getName());
        for (int i = 0; i < week.size() && i < ForeignLeagues.PAPER_LINES; i++) {
            MatchFacts f = MatchFacts.of(game, week.get(i));
            out.append(t("paper_abroad_row", other.getName(), f.home(), f.homeGoals(), f.awayGoals(), f.away()))
                    .append('\n');
        }
    }

    private String tableRow(int position, Line c) {
        return t("paper_table_row", position, c.name(), c.played(), c.points(), c.goalDifference());
    }

    private void leading(StringBuilder out, League league) {
        LocalDate seasonStart = SeasonWindow.startOf(monday, java.time.Month.AUGUST); // ARG-PLAY-2
        Map<Long, Integer> goals = new LinkedHashMap<>();
        Map<Long, Match> seen = new LinkedHashMap<>();
        Map<Long, Club> clubOf = new LinkedHashMap<>();
        Map<Long, String> nameOf = new LinkedHashMap<>();
        for (Club c : league.getLeagueClubs()) {
            if (c == null) {
                continue;
            }
            for (Player p : c.getPlayers()) {
                if (p != null && p.getPerson() != null && p.getPerson().getId() != null) {
                    clubOf.put(p.getPerson().getId(), c);
                    nameOf.put(p.getPerson().getId(), p.getPerson().getLastname() != null
                            ? p.getPerson().getLastname() : p.getPerson().getName());
                }
            }
        }
        for (Club c : league.getLeagueClubs()) {
            if (c == null || c.getPlayedMatches() == null) {
                continue;
            }
            for (Match m : c.getPlayedMatches()) {
                if (m == null || m.getId() == null || m.getMatchType() == null
                        || m.getMatchType() != Match.LEAGUE_MATCH || m.getMatchDateTime() == null
                        || m.getMatchDateTime().toLocalDate().isBefore(seasonStart)
                        || !m.getMatchDateTime().toLocalDate().isBefore(monday)
                        || seen.putIfAbsent(m.getId(), m) != null) {
                    continue;
                }
                for (Long id : m.getHomeScorerIds()) {
                    goals.merge(id, 1, Integer::sum);
                }
                for (Long id : m.getAwayScorerIds()) {
                    goals.merge(id, 1, Integer::sum);
                }
            }
        }
        List<Long> ranked = new ArrayList<>(goals.keySet());
        ranked.removeIf(id -> nameOf.get(id) == null);
        ranked.sort((a, b) -> {
            int c = Integer.compare(goals.get(b), goals.get(a));
            return c != 0 ? c : nameOf.get(a).compareTo(nameOf.get(b));
        });
        if (ranked.isEmpty()) {
            return;
        }
        out.append('\n');
        section(out, "paper_leading");
        for (int i = 0; i < ranked.size() && i < TOP_SCORERS; i++) {
            Long id = ranked.get(i);
            out.append(t("paper_leading_row", nameOf.get(id), clubOf.get(id).getName(), goals.get(id))).append('\n');
        }
    }

    /**
     * RIV-01b: when the player's club played a derby in the week, its result as the paper's headline and a line on how
     * the terraces took it (the mood word of the club's supporters, FAN-01). Nothing when it played none.
     */
    private void derbyHeadline(StringBuilder out, Club own, List<Match> week, List<MatchFacts> facts) {
        for (int i = 0; i < week.size(); i++) {
            Match m = week.get(i);
            if (own.getId() == null || !(own.getId().equals(m.getHomeClubId()) || own.getId().equals(m.getAwayClubId()))
                    || !com.rndmodgames.futtoboru.engine.fans.Derbies.isDerby(game, m)) {
                continue;
            }
            MatchFacts f = facts.get(i);
            boolean home = own.getId().equals(m.getHomeClubId());
            int mine = home ? f.homeGoals() : f.awayGoals();
            int theirs = home ? f.awayGoals() : f.homeGoals();
            String result = mine > theirs ? "win" : mine == theirs ? "draw" : "loss";
            out.append('\n');
            section(out, "paper_derby");
            String rivalry = com.rndmodgames.futtoboru.engine.fans.Derbies.rivalryName(game, m); // ARGD-05
            if (rivalry != null) {
                out.append(t("paper_derby_named_" + result, rivalry)).append('\n');
            }
            out.append(t("paper_derby_" + result, own.getName(), home ? f.away() : f.home(), mine, theirs)).append('\n');
            if (own.getSupporters() != null) {
                out.append(t("paper_derby_mood_" + result,
                        t(com.rndmodgames.futtoboru.engine.fans.Supporters.bandKey(own.getSupporters().getMood()))))
                        .append('\n');
            }
            return;
        }
    }

    // ------------------------------------------------------------------------------------------- talking points

    /** Up to four points from the week's events and ratings, one of each kind, the weightiest kinds first. */
    private void talkingPoints(StringBuilder out, List<Match> week, List<MatchFacts> facts) {
        List<String> sentOff = new ArrayList<>();
        List<String> disputed = new ArrayList<>();
        List<String> lace = new ArrayList<>();
        List<String> heavy = new ArrayList<>();
        String big = null;
        String best = null;
        int bigMargin = BIG_WIN - 1;
        int bestTenths = 0;
        for (int i = 0; i < facts.size(); i++) {
            MatchFacts f = facts.get(i);
            int margin = Math.abs(f.homeGoals() - f.awayGoals());
            if (margin > bigMargin) {
                bigMargin = margin;
                boolean homeWon = f.homeGoals() > f.awayGoals();
                big = t("paper_tp_big_win", homeWon ? f.home() : f.away(), homeWon ? f.away() : f.home(),
                        Math.max(f.homeGoals(), f.awayGoals()), Math.min(f.homeGoals(), f.awayGoals()));
            }
            MatchRatings r = MatchRatings.of(week.get(i));
            if (r != null && r.motm() >= 0 && f.motm() != null && r.tenths(r.motm()) > bestTenths) {
                bestTenths = r.tenths(r.motm());
                best = t("paper_tp_best", f.motm(), r.motm() < TeamShape.SLOTS ? f.home() : f.away(),
                        mark(bestTenths / 10.0));
            }
            if (f.play() == null) {
                continue;
            }
            for (MatchFacts.Incident inc : f.play().incidents()) {
                String club = inc.home() ? f.home() : f.away();
                String other = inc.home() ? f.away() : f.home();
                if (inc.type() == MatchEventType.SENDING_OFF && inc.name() != null) {
                    sentOff.add(t("paper_tp_sent_off", inc.name(), club, inc.minute()));
                } else if (inc.type() == MatchEventType.DISPUTED_GOAL) {
                    // ERA-1891-VIEW: from 1891-92 the referee rules on the field, not the umpires
                    String lm = com.rndmodgames.futtoboru.engine.era.EraRules.refereeOnField(f.date(), f.competitionId(), f.homeCountry())
                            ? "_lm" : "";
                    disputed.add(t((inc.detail() == 1 ? "paper_tp_disputed_stood" : "paper_tp_disputed_off") + lm,
                            club, other, inc.minute()));
                } else if (inc.type() == MatchEventType.LACE_CUT && inc.name() != null) {
                    lace.add(t("paper_tp_lace", inc.name(), club));
                } else if (inc.type() == MatchEventType.HEAVY_BALL) {
                    heavy.add(t("paper_tp_heavy", f.home(), f.away(), inc.detail()));
                }
            }
        }
        List<String> points = new ArrayList<>();
        for (int i = 0; i < week.size(); i++) {
            if (com.rndmodgames.futtoboru.engine.fans.Derbies.isDerby(game, week.get(i))) {
                MatchFacts f = facts.get(i);
                points.add(t("paper_tp_derby", f.home(), f.away(), f.homeGoals(), f.awayGoals()));
                break;
            }
        }
        for (List<String> kind : List.of(sentOff, disputed)) {
            if (!kind.isEmpty()) {
                points.add(kind.get(0));
            }
        }
        if (big != null) {
            points.add(big);
        }
        if (best != null) {
            points.add(best);
        }
        for (List<String> kind : List.of(lace, heavy)) {
            if (!kind.isEmpty()) {
                points.add(kind.get(0));
            }
        }
        if (points.isEmpty()) {
            return;
        }
        out.append('\n');
        section(out, "paper_talk");
        for (int i = 0; i < points.size() && i < MAX_POINTS; i++) {
            out.append(points.get(i)).append('\n');
        }
    }

    // ------------------------------------------------------------------------- gates, committee, another club (NP-01s)

    /** The three biggest League gates of the week and the week's total, from the stored matches. */
    private void gates(StringBuilder out, List<Match> week) {
        List<Match> paid = new ArrayList<>();
        int total = 0;
        java.math.BigDecimal takings = java.math.BigDecimal.ZERO;
        for (Match m : week) {
            if (m.getMatchType() == Match.LEAGUE_MATCH && m.getAttendance() != null && m.getAttendance() > 0) {
                paid.add(m);
                total += m.getAttendance();
                takings = takings.add(m.getMatchRevenue());
            }
        }
        if (paid.isEmpty()) {
            return;
        }
        paid.sort(Comparator.comparing((Match m) -> m.getAttendance()).reversed().thenComparing(Match::getId));
        out.append('\n');
        section(out, "paper_gates");
        for (int i = 0; i < paid.size() && i < 3; i++) {
            Match m = paid.get(i);
            out.append(t("paper_gate_row", clubName(m.getHomeClubId()), clubName(m.getAwayClubId()),
                    GameFormat.integer(m.getAttendance()), Money.format(m.getMatchRevenue()))).append('\n');
        }
        out.append(t("paper_gate_total", paid.size(), GameFormat.integer(total), Money.format(takings))).append('\n');
    }

    /** The player's committee in a period word and its newest mover (WHY-01a); nothing without a committee. */
    private void committee(StringBuilder out, Club own) {
        ClubCommittee c = own.getCommittee();
        if (c == null) {
            return;
        }
        out.append('\n');
        section(out, "paper_committee");
        String mood = t(Committee.confidenceKey(c.getConfidence())).toLowerCase(java.util.Locale.ROOT);
        out.append(t("paper_committee_mood", own.getName(), mood)).append('\n');
        if (!c.getMovers().isEmpty()) {
            CommitteeMover mover = c.getMovers().get(0);
            out.append(t("paper_committee_why", t("committee_mover_" + mover.getCause(), mover.args(moverMatch(own, mover)))))
                    .append('\n');
        }
        if (own.getSupporters() != null) { // FAN-01
            out.append(t("paper_supporters",
                    com.rndmodgames.futtoboru.engine.fans.Supporters.line(own.getSupporters(), 2))).append('\n');
        }
    }

    private String moverMatch(Club own, CommitteeMover mover) {
        if (mover.getMatchId() == null) {
            return "";
        }
        for (Match m : own.getPlayedMatches()) {
            if (m != null && mover.getMatchId().equals(m.getId()) && m.getHomeGoals() != null
                    && m.getAwayGoals() != null) {
                boolean home = own.getId().equals(m.getHomeClubId());
                return t(home ? "committee_why_against" : "committee_why_at",
                        GameFormat.integer(home ? m.getHomeGoals() : m.getAwayGoals()),
                        GameFormat.integer(home ? m.getAwayGoals() : m.getHomeGoals()),
                        clubName(home ? m.getAwayClubId() : m.getHomeClubId()));
            }
        }
        return t("committee_why_a_match");
    }

    /**
     * One line about a club that is not the player's, the first of these that happened in the week: a signing, a
     * meeting's outcome (a secretary not kept, a vote), else the widest League result between two other clubs.
     */
    private void elsewhere(StringBuilder out, Club own, List<Match> week, List<MatchFacts> facts, LocalDate from) {
        // NP-04: a paper with more appetite for gossip prints more of the same stored lines (never an invented one)
        List<String> lines = new ArrayList<>();
        for (String line : new String[] { lampLine(from), signingLine(own, from), meetingLine(own, from),
                approachLine(from), secretaryMoveLine(from), tacticChangeLine(own, from), otherResult(own, week, facts) }) {
            if (line != null && lines.size() < paper.gossipLines()) {
                lines.add(line);
            }
        }
        lines.addAll(scotchLines(from)); // SCOT-PRO2: a Scot lured south by an AI club, or kept by his AI club
        lines.addAll(marronLines(from)); // ARG-PLAY-3: talk of men paid under the table, and the body's verdicts
        lines.addAll(electionLines(from)); // MGR-12: the socios' votes of the week
        lines.addAll(parLines(from)); // PAR-LINE: a rival's wage trim or board ask, with its why
        lines.addAll(hypeLines(from)); // RG-9: "the next X" raised, grown, faded or settled in public talk
        if (lines.isEmpty()) {
            return;
        }
        out.append('\n');
        section(out, "paper_elsewhere");
        for (String line : lines) {
            out.append(line).append('\n');
        }
    }

    /** GAPS-1: the most moves between two other clubs the paper prints in a week (placeholder, D30) */
    public static final int TRANSFER_LINES = 3;

    /**
     * GAPS-1: the week's moves between two AI clubs (a historical anchor, an open bid, an AI offer: each is a
     * registration with its old club), the biggest {@link #TRANSFER_LINES} by fee, then lowest man id, one section.
     * The fee is told in the seller's money; a move with no fee names none. The player's own moves are in letters.
     */
    static List<String> transferLines(SaveGame game, LocalDate monday, Function<String, String> text) {
        return new WeeklyPaper(game, monday, text, Press.FALLBACK, Press.none()).transferLines(monday.minusDays(7));
    }

    private List<String> transferLines(LocalDate from) {
        record Move(Registration r, int fee) {
        }
        List<Move> picked = new ArrayList<>();
        for (Registration r : game.getRegistrations()) {
            if (r == null || r.getFromClub() == null || r.getClub() == null || r.getPlayer() == null
                    || !Registration.APPROVED.equals(r.getStatus()) || !inWeek(r.getApproval(), from)
                    || isOwn(r.getClub()) || isOwn(r.getFromClub()) || game.getClubById(r.getClub()) == null
                    || game.getClubById(r.getFromClub()) == null || playerName(r.getPlayer()) == null) {
                continue;
            }
            int fee = 0;
            for (com.rndmodgames.futtoboru.data.recruitment.Approach a : game.getApproaches()) {
                if (a != null && a.getFeePence() != null && r.getPlayer().equals(a.getPlayer())
                        && r.getClub().equals(a.getClub()) && r.getFromClub().equals(a.getOwnClub())) {
                    fee = Math.max(fee, a.getFeePence());
                }
            }
            picked.add(new Move(r, fee));
        }
        picked.sort(Comparator.comparingInt((Move m) -> -m.fee()).thenComparing(m -> m.r().getPlayer()));
        List<String> out = new ArrayList<>();
        for (int i = 0; i < picked.size() && i < TRANSFER_LINES; i++) {
            Move m = picked.get(i);
            Club to = game.getClubById(m.r().getClub());
            Club sold = game.getClubById(m.r().getFromClub());
            String who = playerName(m.r().getPlayer());
            out.add(m.fee() > 0
                    ? t("gaps1_paper_transfer_fee", who, sold.getName(), to.getName(),
                            com.rndmodgames.futtoboru.engine.recruitment.TransferMoney.sellerText(to, sold, m.fee(),
                                    m.r().getApproval().toLocalDate()))
                    : t("gaps1_paper_transfer", who, sold.getName(), to.getName()));
        }
        return out;
    }

    private void transfers(StringBuilder out, LocalDate from) {
        List<String> lines = transferLines(from);
        if (lines.isEmpty()) {
            return;
        }
        out.append('\n');
        section(out, "gaps1_paper_transfers");
        for (String line : lines) {
            out.append(line).append('\n');
        }
    }

    /**
     * SCOT-PRO2: one line per Scot settled in the week (his answer came on the approach's due day): gone south to an
     * English AI club, or kept by his Scottish AI club's counter-offer; earliest first, then lowest id, at most
     * {@link #SCOT_LINES}. The player's own journeys and his own Scots are told in letters, not here.
     */
    static List<String> scotchLines(SaveGame game, LocalDate monday, Function<String, String> text) {
        return new WeeklyPaper(game, monday, text, Press.FALLBACK, Press.none()).scotchLines(monday.minusDays(7));
    }

    private List<String> scotchLines(LocalDate from) {
        List<ScotchApproach> picked = new ArrayList<>();
        for (ScotchApproach a : game.getScotchApproaches()) {
            if (a == null || a.getDue() == null || !inWeek(a.getDue(), from)) {
                continue;
            }
            boolean aiLured = ScotchApproach.SIGNED.equals(a.getStatus()) && !isOwn(a.getClub());
            boolean aiKept = ScotchApproach.KEPT.equals(a.getStatus()) && !isOwn(a.getScotClub());
            if ((aiLured || aiKept) && game.getClubById(a.getClub()) != null
                    && game.getClubById(a.getScotClub()) != null && playerName(a.getPlayer()) != null) {
                picked.add(a);
            }
        }
        picked.sort(Comparator.comparing(ScotchApproach::getDue)
                .thenComparing(ScotchApproach::getId, Comparator.nullsLast(Comparator.naturalOrder())));
        List<String> out = new ArrayList<>();
        for (int i = 0; i < picked.size() && i < SCOT_LINES; i++) {
            ScotchApproach a = picked.get(i);
            out.add(t(ScotchApproach.SIGNED.equals(a.getStatus()) ? "scotpro2_paper_signed" : "scotpro2_paper_kept",
                    playerName(a.getPlayer()), clubName(a.getScotClub()), clubName(a.getClub())));
        }
        return out;
    }

    /**
     * ARG-PLAY-3 (D71 Q4): "amateurismo marron" in the paper: a hint at a man paid under the table in the week the case
     * was settled (a lure's answer, a keep's payment; drawn with the case, sometimes a false rumour), and the amateur
     * body's verdicts of the week. Any club, the player's too (the paper does not spare him). Earliest first, then
     * lowest id, at most {@link com.rndmodgames.futtoboru.engine.recruitment.AmateurismoMarron#PAPER_LINES}.
     */
    static List<String> marronLines(SaveGame game, LocalDate monday, Function<String, String> text) {
        return new WeeklyPaper(game, monday, text, Press.FALLBACK, Press.none()).marronLines(monday.minusDays(7));
    }

    private List<String> marronLines(LocalDate from) {
        record Line(LocalDateTime when, long id, String text) {
        }
        List<Line> picked = new ArrayList<>();
        for (com.rndmodgames.futtoboru.data.recruitment.UnderTheTable c : game.getUnderTheTable()) {
            if (c != null && c.getId() != null && c.isCoach() && game.getClubById(c.getClub()) != null) {
                // MGR-12: a coach paid under the table: a hint the week he came, the body's verdict
                String body = com.rndmodgames.futtoboru.engine.era.Amateurism.bodyName(game, game.getClubById(c.getClub()));
                if (c.isHinted() && inWeek(c.getMade(), from)) {
                    picked.add(new Line(c.getMade(), c.getId(), t("mgr12_paper_coach_hint", clubName(c.getClub()),
                            body != null ? body : "")));
                }
                if (c.getVerdict() != null && inWeek(c.getInquiry(), from)) {
                    picked.add(new Line(c.getInquiry(), c.getId(), t("mgr12_paper_coach_verdict",
                            body != null ? body : "", clubName(c.getClub()))));
                }
                continue;
            }
            if (c == null || c.getId() == null || playerName(c.getPlayer()) == null
                    || game.getClubById(c.getClub()) == null) {
                continue;
            }
            Club payer = game.getClubById(c.getClub());
            String body = com.rndmodgames.futtoboru.engine.era.Amateurism.bodyName(game, payer);
            LocalDateTime settled = c.isLure() ? c.getDue() : c.getMade();
            if (c.isHinted() && !c.isOpen() && inWeek(settled, from)) {
                picked.add(new Line(settled, c.getId(), t("marron_paper_hint", playerName(c.getPlayer()),
                        clubName(c.getClub()), body != null ? body : "")));
            }
            if (c.getVerdict() != null && inWeek(c.getInquiry(), from)) {
                picked.add(new Line(c.getInquiry(), c.getId(), t("marron_paper_verdict_" + c.getVerdict(),
                        body != null ? body : "", clubName(c.getClub()), playerName(c.getPlayer()))));
            }
        }
        picked.sort(Comparator.comparing(Line::when).thenComparingLong(Line::id));
        List<String> out = new ArrayList<>();
        for (int i = 0; i < picked.size()
                && i < com.rndmodgames.futtoboru.engine.recruitment.AmateurismoMarron.PAPER_LINES; i++) {
            out.add(picked.get(i).text());
        }
        return out;
    }

    /**
     * MGR-12: the week's elections of a comision directiva (any club, the player's too), earliest first, then by club
     * id, at most {@link #ELECTION_LINES}: the paper's line of each.
     */
    static List<String> electionLines(SaveGame game, LocalDate monday, Function<String, String> text) {
        return new WeeklyPaper(game, monday, text, Press.FALLBACK, Press.none()).electionLines(monday.minusDays(7));
    }

    static final int ELECTION_LINES = 2;

    /**
     * RG-9: the public talk of a young man as "the next X" (a paper's, the town's), one line per claim that was raised,
     * grew loud, faded or was settled in the week, at most {@link HypeLines#PAPER_LINES}; the words and stars are the
     * voice's own (never a number). Nothing when the World's press hype is off.
     */
    public static List<String> hypeLines(SaveGame game, LocalDate monday, Function<String, String> text) {
        return new WeeklyPaper(game, monday, text, Press.FALLBACK, Press.none()).hypeLines(monday.minusDays(7));
    }

    private List<String> hypeLines(LocalDate from) {
        List<String> out = new ArrayList<>();
        for (HypeLines.Line l : HypeLines.paperLines(game, from, monday, text, c -> HypeLines.paperName(press, c),
                GameOptions.showStars())) {
            out.add(l.text());
        }
        return out;
    }

    static final int PAR_LINES = 2;

    /** PAR-LINE: the week's wage trims and board asks of rival clubs (stored, estimates only), at most {@link #PAR_LINES} */
    private List<String> parLines(LocalDate from) {
        List<String> out = new ArrayList<>();
        for (com.rndmodgames.futtoboru.data.AiClubEvent e
                : com.rndmodgames.futtoboru.engine.finances.AiClubEvents.week(game, from, monday)) {
            String line = out.size() < PAR_LINES ? com.rndmodgames.futtoboru.engine.finances.AiClubEvents.line(game, e, text) : null;
            if (line != null) {
                out.add(line);
            }
        }
        return out;
    }

    private List<String> electionLines(LocalDate from) {
        record Line(LocalDateTime when, long id, String text) {
        }
        List<Line> picked = new ArrayList<>();
        for (Club c : game.getAllClubs()) {
            com.rndmodgames.futtoboru.data.ComisionElection e = c != null && c.getId() != null
                    && c.getCommittee() != null ? c.getCommittee().getElection() : null;
            if (e == null || !inWeek(e.getDay(), from)) {
                continue;
            }
            String key = e.getDismissed() != null ? "comision_press_dismissed"
                    : e.isNew() ? "comision_press_new" : "comision_press_kept";
            picked.add(new Line(e.getDay(), c.getId(), t(key, c.getName(), e.getPresident(),
                    e.getDismissed() != null ? e.getDismissed() : String.valueOf(e.getShare()))));
        }
        picked.sort(Comparator.comparing(Line::when).thenComparingLong(Line::id));
        List<String> out = new ArrayList<>();
        for (int i = 0; i < picked.size() && i < ELECTION_LINES; i++) {
            out.add(picked.get(i).text());
        }
        return out;
    }

    private boolean isOwn(Long clubId) {
        Club own = game.getCurrentClub();
        return own != null && own.getId() != null && own.getId().equals(clubId);
    }

    /**
     * E-05 S11: "Lamp match at ...", for the first night under the lamps of the season, when it was played in the week
     * (any two clubs: the lamps are news wherever they are lit), from the stored match.
     */
    private String lampLine(LocalDate from) {
        Match first = null;
        for (Club c : game.getAllClubs()) {
            if (c == null || c.getPlayedMatches() == null) {
                continue;
            }
            for (Match m : c.getPlayedMatches()) {
                if (m != null && m.getExhibition() != null && Boolean.TRUE.equals(m.getIsPlayed()) && inWeek(m, from)
                        && (first == null || m.getMatchDateTime().isBefore(first.getMatchDateTime())
                                || (m.getMatchDateTime().equals(first.getMatchDateTime())
                                        && m.getId() < first.getId()))) {
                    first = m;
                }
            }
        }
        if (first == null || !com.rndmodgames.futtoboru.engine.temporal.ExhibitionLetters.firstOfSeason(game, first)) {
            return null;
        }
        String ground = game.getClubById(first.getHomeClubId()) != null
                && game.getClubById(first.getHomeClubId()).getStadium() != null
                && game.getClubById(first.getHomeClubId()).getStadium().getName() != null
                        ? game.getClubById(first.getHomeClubId()).getStadium().getName()
                        : clubName(first.getHomeClubId());
        return t("paper_else_lamp", ground, clubName(first.getHomeClubId()), clubName(first.getAwayClubId()),
                first.getHomeGoals(), first.getAwayGoals());
    }

    /**
     * NP-04: the paper's own lines about the clubs it favours and the ones it needles, from the week's stored results:
     * the first match of a favoured club and the first of a needled club, each in a house phrase of the outcome.
     */
    private void house(StringBuilder out, List<Match> week, List<MatchFacts> facts) {
        List<String> lines = new ArrayList<>();
        boolean favoured = false;
        boolean needled = false;
        Club own = game.getCurrentClub();
        PressRelations.Stance stance = own == null ? PressRelations.Stance.PLAIN
                : PressRelations.stance(own, paper.id(), PressRules.current());
        for (int i = 0; i < week.size() && !(favoured && needled); i++) {
            Match m = week.get(i);
            MatchFacts f = facts.get(i);
            String home = clubData(m.getHomeClubId());
            String away = clubData(m.getAwayClubId());
            // PRESS-01: a paper warm to the player's club favours it, one soured against it needles it
            boolean ownHome = own != null && own.getId() != null && own.getId().equals(m.getHomeClubId());
            boolean ownAway = own != null && own.getId() != null && own.getId().equals(m.getAwayClubId());
            boolean fav = has(paper.favours(), home) || has(paper.favours(), away)
                    || ((ownHome || ownAway) && stance == PressRelations.Stance.SOFT);
            boolean nee = has(paper.needles(), home) || has(paper.needles(), away)
                    || ((ownHome || ownAway) && stance == PressRelations.Stance.SHARP);
            if (!favoured && fav) {
                addLine(lines, houseLine(m, f, has(paper.favours(), home) || ownHome, false));
                favoured = true;
            } else if (!needled && nee) {
                addLine(lines, houseLine(m, f, has(paper.needles(), home) || ownHome, true));
                needled = true;
            }
        }
        if (lines.isEmpty()) {
            return;
        }
        out.append('\n');
        section(out, "paper_house");
        for (String line : lines) {
            out.append(line).append('\n');
        }
    }

    /** One house phrase about the club seen from its side, picked by the paper and the match (the same each time). */
    private String houseLine(Match m, MatchFacts f, boolean asHome, boolean needle) {
        String club = asHome ? f.home() : f.away();
        String other = asHome ? f.away() : f.home();
        int mine = asHome ? f.homeGoals() : f.awayGoals();
        int theirs = asHome ? f.awayGoals() : f.homeGoals();
        List<String> set = mine == theirs ? paper.phrasesDraw()
                : mine > theirs ? (needle ? paper.phrasesNeedleWin() : paper.phrasesWin())
                        : (needle ? paper.phrasesNeedleLoss() : paper.phrasesLoss());
        String phrase = paper.pick(set, Objects.hash(paper.id(), m.getId()));
        if (phrase.isEmpty()) {
            return null; // a paper with no house phrase for this outcome says nothing
        }
        String result = phrase.replace("{0}", club).replace("{1}", String.valueOf(mine)).replace("{2}", other)
                .replace("{3}", String.valueOf(theirs));
        return t("paper_house_row", result);
    }

    private static void addLine(List<String> lines, String line) {
        if (line != null) {
            lines.add(line);
        }
    }

    private static boolean has(List<String> ids, String id) {
        return id != null && ids.contains(id);
    }

    private String clubData(Long clubId) {
        Club c = clubId == null ? null : game.getClubById(clubId);
        return c == null ? null : c.getDataId();
    }

    private boolean inWeek(LocalDateTime when, LocalDate from) {
        return when != null && !when.toLocalDate().isBefore(from) && when.toLocalDate().isBefore(monday);
    }

    /** The earliest signing of the week at another club (lowest player id on a tie). */
    private String signingLine(Club own, LocalDate from) {
        if (game.getRegistrations() == null) {
            return null;
        }
        Registration best = null;
        for (Registration r : game.getRegistrations()) {
            if (r == null || r.getClub() == null || r.getPlayer() == null || r.getClub().equals(own.getId())
                    || !inWeek(r.getSigned(), from) || game.getClubById(r.getClub()) == null
                    || playerName(r.getPlayer()) == null) {
                continue;
            }
            if (best == null || r.getSigned().isBefore(best.getSigned())
                    || r.getSigned().equals(best.getSigned()) && r.getPlayer() < best.getPlayer()) {
                best = r;
            }
        }
        return best == null ? null
                : rumour(t("paper_else_signing", clubName(best.getClub()), playerName(best.getPlayer())));
    }

    private String playerName(Long playerId) {
        for (Club c : game.getAllClubs()) {
            for (Player p : c.getPlayers()) {
                if (p != null && p.getPerson() != null && p.getId() != null && p.getId().equals(playerId)) {
                    Person person = p.getPerson();
                    return person.getLastname() != null ? person.getLastname() : person.getName();
                }
            }
        }
        return null;
    }

    /**
     * JOB-02: the first AI secretary's move of the week between two clubs (earliest, then lowest man id), from the
     * stored move: "Mr Smith leaves Bolton for Everton; Bolton's committee seeks a secretary."
     */
    /**
     * TAC-11: another club that gave up its passing game in the week after a poor run ("Everton are said to have given
     * up the long-and-short game"); the earliest, then the lowest club id.
     */
    private String tacticChangeLine(Club own, LocalDate from) {
        Club pick = null;
        for (Club c : game.getAllClubs()) {
            if (c == null || c.getId() == null || c.getId().equals(own.getId()) || c.getIdentityGivenUp() == null
                    || !inWeek(c.getIdentityChanged(), from)) {
                continue;
            }
            if (pick == null || c.getIdentityChanged().isBefore(pick.getIdentityChanged())
                    || c.getIdentityChanged().equals(pick.getIdentityChanged()) && c.getId() < pick.getId()) {
                pick = c;
            }
        }
        return pick == null ? null
                : t("paper_else_tactic_change", pick.getName(), t("paper_game_" + pick.getIdentityGivenUp()));
    }

    /** CAREER-06: an approach to the player's secretary the paper heard of this week (lowest offer id on a tie) */
    private String approachLine(LocalDate from) {
        Person owner = game.getOwner();
        Club own = game.getCurrentClub();
        com.rndmodgames.futtoboru.data.jobs.JobOffer pick = null;
        for (com.rndmodgames.futtoboru.data.jobs.JobOffer o : game.getPendingOffers()) {
            if (o != null && o.isApproach() && o.isReported() && owner != null && owner.getId() != null
                    && owner.getId().equals(o.getRecipientId()) && inWeek(o.getOfferDate(), from)
                    && (pick == null || o.getId() < pick.getId())) {
                pick = o;
            }
        }
        if (pick == null || own == null) {
            return null;
        }
        Long openingId = pick.getJobOpeningId();
        com.rndmodgames.futtoboru.data.jobs.JobOpening opening = game.getActiveJobOpenings().stream()
                .filter(j -> j != null && j.getId() != null && j.getId().equals(openingId)).findFirst().orElse(null);
        Club offering = opening != null ? game.getClubById(opening.getClubId()) : null;
        return offering == null ? null : t("career06_paper_line",
                owner.getLastname() != null ? owner.getLastname() : owner.getName(), own.getName(), offering.getName());
    }

    private String secretaryMoveLine(LocalDate from) {
        com.rndmodgames.futtoboru.data.jobs.SecretaryMove pick = null;
        for (com.rndmodgames.futtoboru.data.jobs.SecretaryMove m : game.getSecretaryMoves()) {
            if (m != null && m.getPerson() != null && inWeek(m.getDate(), from) && game.getClubById(m.getFromClub()) != null
                    && game.getClubById(m.getToClub()) != null
                    && (pick == null || m.getDate().isBefore(pick.getDate())
                            || m.getDate().equals(pick.getDate()) && m.getPerson() < pick.getPerson())) {
                pick = m;
            }
        }
        if (pick == null) {
            return null;
        }
        String surname = null;
        for (Person p : game.getAllPersons()) {
            if (p != null && pick.getPerson().equals(p.getId())) {
                surname = p.getLastname() != null ? p.getLastname() : p.getName();
            }
        }
        if (surname != null && pick.getSucceeded() != null) {
            // SUCC-10: an AI club names its new top-post man: "X follows Y at Z"
            String of = null;
            for (Person p : game.getAllPersons()) {
                if (p != null && pick.getSucceeded().equals(p.getId())) {
                    of = p.getLastname() != null ? p.getLastname() : p.getName();
                }
            }
            if (of != null && pick.getHeirOf() != null) { // SUCC-15: "Mr X's son follows him"
                return t("succession_ai_heir_line", of, t(pick.getHeirOf()), clubName(pick.getToClub()), surname);
            }
            return of == null ? null : t("succession_ai_line", surname, of, clubName(pick.getToClub()));
        }
        return surname == null ? null
                : t(pick.isApproached() ? "secretary_poach_line" : "secretary_move_line", surname,
                        clubName(pick.getFromClub()), clubName(pick.getToClub()));
    }

    /** The meeting outcome of the week at another club (lowest club id on a tie). */
    private String meetingLine(Club own, LocalDate from) {
        if (game.getAnnualMeetings() == null) {
            return null;
        }
        AnnualMeetingRecord pick = null;
        String key = null;
        for (AnnualMeetingRecord r : game.getAnnualMeetings()) {
            if (r == null || r.getClubId() == null || r.getClubId().equals(own.getId()) || !inWeek(r.getHeld(), from)
                    || game.getClubById(r.getClubId()) == null) {
                continue;
            }
            String k = AnnualMeetingRecord.VOTE_OUT.equals(r.getVote()) ? "paper_else_out"
                    : AnnualMeetingRecord.VOTE_ELECTED.equals(r.getVote()) ? "paper_else_elected"
                            : r.getSecretaryId() != null && !r.isReengaged() ? "paper_else_dismissed" : null;
            if (k != null && (pick == null || r.getClubId() < pick.getClubId())) {
                pick = r;
                key = k;
            }
        }
        if (pick == null) {
            return null;
        }
        String line = t(key, clubName(pick.getClubId()));
        // PRESS-FIN: a vote is on the record; a secretary not kept is hearsay from another club's room
        return "paper_else_dismissed".equals(key) ? rumour(line) : line;
    }

    /**
     * PRESS-FIN (D46): a line the paper only heard, marked "— a rumour" with the reader's own judgement of the paper
     * (its reliability word and stars, as wide as the numbers the club has read of it).
     */
    String rumour(String line) {
        PerceptionStars.Rating judged = PaperReliability.judged(paper,
                PaperReliability.numbersRead(game, press, paper.id()));
        String word = t(PaperReliability.of(paper).wordKey()).toLowerCase(java.util.Locale.ROOT);
        String bare = line.endsWith(".") ? line.substring(0, line.length() - 1) : line;
        String judgement = word;
        if (judged.seen() && GameOptions.showStars()) {
            String stars = judged.exact() ? t("stars_text_exact", PerceptionStars.starsText(judged.lo()))
                    : t("stars_text_range", PerceptionStars.starsText(judged.lo()),
                            PerceptionStars.starsText(judged.hi()));
            judgement = t("stars_in_words", word, stars);
        }
        return t("paper_rumour", bare, judgement);
    }

    /** The widest League result of the week between two other clubs, the first on a tie. */
    private String otherResult(Club own, List<Match> week, List<MatchFacts> facts) {
        MatchFacts pick = null;
        int margin = -1;
        for (int i = 0; i < week.size(); i++) {
            Match m = week.get(i);
            if (m.getMatchType() != Match.LEAGUE_MATCH || own.getId().equals(m.getHomeClubId())
                    || own.getId().equals(m.getAwayClubId())) {
                continue;
            }
            MatchFacts f = facts.get(i);
            int d = Math.abs(f.homeGoals() - f.awayGoals());
            if (d > margin) {
                margin = d;
                pick = f;
            }
        }
        return pick == null ? null
                : t("paper_else_result", pick.home(), pick.away(), pick.homeGoals(), pick.awayGoals());
    }

    private String clubName(Long id) {
        Club c = id != null ? game.getClubById(id) : null;
        return c != null ? c.getName() : "";
    }

    // --------------------------------------------------------------------------------------------- authority news

    /** The titles of the AUTHORITY messages that reached the inbox in the week (the circulars are not repeated). */
    private void authority(StringBuilder out, LocalDate from) {
        if (game.getAllMessages() == null) {
            return;
        }
        List<String> titles = new ArrayList<>();
        List<String> clubs = new ArrayList<>();
        for (Message m : game.getAllMessages()) {
            if (m != null && m.getCategory() == MessageCategory.AUTHORITY && m.getTitle() != null
                    && !Boolean.TRUE.equals(m.getIsDeleted()) && m.getMessageTime() != null) {
                LocalDateTime t = m.getMessageTime();
                if (!t.toLocalDate().isBefore(from) && !t.toLocalDate().isAfter(monday)) {
                    if (isArrival(m)) {
                        clubs.addAll(arrivalLines(m)); // CLUB-ARRIVALS: one line per new club, in its own section
                    } else {
                        titles.add(m.getTitle());
                    }
                }
            }
        }
        if (!titles.isEmpty()) {
            out.append('\n');
            section(out, "paper_authority");
            for (String t : titles) {
                out.append(t("paper_authority_row", t)).append('\n');
            }
        }
        if (!clubs.isEmpty()) {
            out.append('\n');
            section(out, "paper_new_clubs");
            for (String line : clubs) {
                out.append(t("paper_authority_row", line)).append('\n');
            }
        }
    }

    private static boolean isArrival(Message m) {
        return com.rndmodgames.futtoboru.engine.season.ClubArrivals.MSG_ARRIVED.equals(m.getMessageType())
                || com.rndmodgames.futtoboru.engine.season.ClubArrivals.MSG_SINCE.equals(m.getMessageType());
    }

    /** CLUB-ARRIVALS: the club lines of an arrivals letter (its "- " lines). */
    static List<String> arrivalLines(Message m) {
        List<String> out = new ArrayList<>();
        String text = m.getPlainTextMessage();
        if (text != null) {
            for (String line : text.split("\n")) {
                if (line.startsWith("- ")) {
                    out.add(line.substring(2).trim());
                }
            }
        }
        if (out.isEmpty()) {
            out.add(m.getTitle());
        }
        return out;
    }

    // ------------------------------------------------------------------------------------------------ abroad (ARG-AI)

    /**
     * ARG-AI: the week's results of the leagues played abroad in the background (AI only), and their champions when a
     * season ended; W65-06: every running league of the foreign manifest, one cap on the result lines across them.
     */
    private void abroad(StringBuilder out, LocalDate from) {
        List<String> leagues = com.rndmodgames.futtoboru.engine.foreign.ForeignLeagues.running(game);
        long seed = game.getSeed() == null ? 0L : game.getSeed();
        List<String> lines = new ArrayList<>();
        if (!leagues.isEmpty()) {
            // SCO65-02: the club's own continent leads; leagues of other continents stay a short tail (placeholder cap)
            List<String> near = new ArrayList<>();
            List<String> far = new ArrayList<>();
            for (String id : leagues) {
                (sameContinent(game.getCurrentClub(), id) ? near : far).add(id);
            }
            if (!near.isEmpty()) {
                lines.addAll(com.rndmodgames.futtoboru.engine.foreign.ForeignLeagues.weekLines(near, seed, from, monday,
                        key -> t(key)));
            }
            if (!far.isEmpty()) {
                List<String> tail = com.rndmodgames.futtoboru.engine.foreign.ForeignLeagues.weekLines(far, seed, from,
                        monday, key -> t(key));
                int room = near.isEmpty() ? ABROAD_FAR_LINES : Math.min(ABROAD_FAR_LINES, 1);
                lines.addAll(tail.subList(0, Math.min(room, tail.size())));
            }
        }
        // CONT-11: the notable continental results settled abroad in the background
        lines.addAll(com.rndmodgames.futtoboru.engine.cup.ContinentalBackground.weekLines(game, from, monday,
                key -> t(key)));
        if (lines.isEmpty()) {
            return;
        }
        out.append('\n');
        section(out, "paper_abroad");
        for (String line : lines) {
            out.append(line).append('\n');
        }
    }

    /** SCO65-02 (placeholder): the most lines of leagues on another continent than the club's a paper prints */
    public static final int ABROAD_FAR_LINES = 2;

    /** SCO65-02: true when a foreign league lies on the continent of the club's country (no country: true, nothing filtered) */
    static boolean sameContinent(Club club, String league) {
        com.rndmodgames.futtoboru.data.Country own = club == null ? null : club.getCountry();
        if (own == null || own.getContinent() == null || own.getContinent().getDataId() == null) {
            return true;
        }
        com.rndmodgames.futtoboru.data.Country there = com.rndmodgames.futtoboru.system.DatabaseLoader.getInstance()
                .getCountryByDataId(com.rndmodgames.futtoboru.engine.foreign.ForeignLeagues.entry(league).country());
        return there == null || there.getContinent() == null
                || own.getContinent().getDataId().equals(there.getContinent().getDataId());
    }

    /** H-14a: the 1966 World Cup's round news (group tables, quarter-finals, semi-finals, the final). */
    private void worldCup(StringBuilder out, LocalDate from) {
        List<String> lines = new java.util.ArrayList<>();
        for (com.rndmodgames.futtoboru.engine.internationals.Tournament.Result cup :
                com.rndmodgames.futtoboru.engine.internationals.Tournament.all(game)) {
            lines.addAll(com.rndmodgames.futtoboru.engine.internationals.Tournament.weekLines(cup, from, monday,
                id -> {
                    com.rndmodgames.futtoboru.data.Country c = com.rndmodgames.futtoboru.system.DatabaseLoader.getInstance()
                            .getCountryByDataId(id);
                    return c != null && c.getCommonName() != null ? c.getCommonName() : id;
                }, text));
        }
        if (lines.isEmpty()) {
            return;
        }
        out.append('\n');
        section(out, "paper_wc");
        for (String line : lines) {
            out.append(line).append('\n');
        }
    }

    // --------------------------------------------------------------------------------------------------- wording

    private void section(StringBuilder out, String key, Object... args) {
        out.append(HEADING).append(t(key, args)).append('\n');
    }

    /** "Monday 10 September 1888" */
    private String dateLine(LocalDate d) {
        String weekday = t("report_weekday_" + d.getDayOfWeek().getValue());
        String day = t("msg_date", d.getDayOfMonth(), t("msg_month_" + MONTHS[d.getMonthValue() - 1]),
                d.getYear());
        return weekday + " " + day;
    }

    /** D46: a mark as the dial says: its word, with the figure in the figures mode, the stars in words-and-stars. */
    private String mark(double mark) {
        return PerceptionStars.withText(PlayerDetailData.markText(mark, GameOptions.showFigures(), text),
                PlayerDetailData.markStars(mark));
    }

    /** The key in this paper's tone: sober keeps it, the others read {@code key_<tone>}. */
    private String toned(String key) {
        if (TONED.contains(key)) {
            // NAC67-06: a paper with a voice of its own ("<key>_p_<paper id>") prints it, whatever its tone
            String own = key + "_p_" + paper.id().replace('-', '_');
            if (LanguageModLoader.hasValue(own)) {
                return own;
            }
            if (TONES.contains(paper.tone())) {
                return key + "_" + paper.tone();
            }
        }
        return key;
    }

    private String t(String key) {
        return text.apply(toned(key));
    }

    private String t(String key, Object... args) {
        String result = text.apply(toned(key));
        for (int i = 0; i < args.length; i++) {
            result = result.replace("{" + i + "}", String.valueOf(args[i]));
        }
        return result;
    }
}
