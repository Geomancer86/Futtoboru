package com.rndmodgames.futtoboru.tables.main;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.FinancialSnapshot;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.data.jobs.ApplicationStatus;
import com.rndmodgames.futtoboru.data.jobs.JobApplication;
import com.rndmodgames.futtoboru.data.jobs.JobOffer;
import com.rndmodgames.futtoboru.data.jobs.OfferStatus;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.ClubJudges;
import com.rndmodgames.futtoboru.engine.schedule.FixtureTags;
import com.rndmodgames.futtoboru.engine.recruitment.Perception;
import com.rndmodgames.futtoboru.engine.simulation.LeagueStandingsManager;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.match.preview.MatchPreviewData;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;

/**
 * What the Home screen shows (U-04c), read from the current game. No UI code, so it is tested headless; the
 * {@link HomeScreenTable} only turns it into labels.
 *
 * <p>Read only: nothing in the game is changed (the standings are sorted on a copy).
 */
public final class HomeDashboard {

    /**
     * The club's next match not yet played, from today on. {@code opponent} is null while not drawn yet.
     * {@code tags} are the SCHED-TAGS marks it carries (Derby, Cup), never null; {@code rivalry} (ARGD-05b) is the
     * derby's own name ("Superclasico"), or null.
     */
    public record Fixture(LocalDateTime date, String opponent, boolean home, int matchType, String competition,
            long daysUntil, List<FixtureTags.Tag> tags, String rivalry) {
    }

    /** The club's last played match. {@code competition} is the league/cup name, or null for a friendly. */
    public record Result(LocalDateTime date, String opponent, boolean home, int goalsFor, int goalsAgainst,
            int matchType, String competition, String scorers, int attendance) {
    }

    /** The club's place in its league table (1 = top). */
    public record LeaguePosition(String league, int position, int clubs, int played, int points) {
    }

    /**
     * HOME-WIDGETS: our club's view of the next opponent's strength (STARS-02), never its true worth: the word for
     * its strength (a bundle key, "perceive_no_opinion" when our judges have seen nothing of it) and its stars, as
     * precise as our view. Computed through the same judges and ranges as the Match Preview.
     */
    public record OpponentView(String wordKey, PerceptionStars.Rating rating) {
    }

    /** HOME-WIDGETS: one row of the home league slice (1 = top; {@code mine} marks the player's club). */
    public record TableRow(int position, String club, int played, int points, boolean mine) {
    }

    /**
     * HOME-WIDGETS: a slice of the league table around the player's club (a few rows either side), with the whole
     * league's size so the screen knows to offer a way to the full table.
     */
    public record LeagueSlice(String league, List<TableRow> rows, int totalClubs) {
        /** @return true when the slice leaves rows out (the full table is worth expanding to) */
        public boolean truncated() {
            return rows.size() < totalClubs;
        }
    }

    /**
     * HOME-WIDGETS: two reading cues beside the balance, from the club's last book period: the direction of the
     * week's net ({@code trendSign} +1/0/-1 with its word key) and how the wage bill sits against income (a word
     * key). {@code periodNet} is the period's income less outgoings, shown only when "Show figures" is on.
     */
    public record BalanceCue(String trendKey, int trendSign, BigDecimal periodNet, String wageKey, BigDecimal wageBill) {
    }

    /** HOME-WIDGETS: rows of the league slice either side of the player's club. */
    public static final int SLICE_RADIUS = 2;

    private final String managerName;
    private final String clubName;
    private final LocalDateTime date;
    private final Fixture nextFixture;
    private final Result lastResult;
    private final int unreadMessages;
    private final int unreadNeedingAction;
    private final LeaguePosition leaguePosition;
    private final LeagueSlice leagueSlice;
    private final BigDecimal balance;
    private final BalanceCue balanceCue;
    private final int pendingApplications;
    private final int pendingOffers;
    /** FIX-ARGREV-19: letters awaiting an answer (the Inbox entry's count) */
    private int toAnswer;

    private HomeDashboard(String managerName, String clubName, LocalDateTime date, Fixture nextFixture,
            Result lastResult, int unreadMessages, int unreadNeedingAction, LeaguePosition leaguePosition,
            LeagueSlice leagueSlice, BigDecimal balance, BalanceCue balanceCue, int pendingApplications,
            int pendingOffers) {
        this.managerName = managerName;
        this.clubName = clubName;
        this.date = date;
        this.nextFixture = nextFixture;
        this.lastResult = lastResult;
        this.unreadMessages = unreadMessages;
        this.unreadNeedingAction = unreadNeedingAction;
        this.leaguePosition = leaguePosition;
        this.leagueSlice = leagueSlice;
        this.balance = balance;
        this.balanceCue = balanceCue;
        this.pendingApplications = pendingApplications;
        this.pendingOffers = pendingOffers;
    }

    /** Reads the dashboard from {@code game} (an empty dashboard for null). */
    public static HomeDashboard of(SaveGame game) {
        if (game == null) {
            return new HomeDashboard(null, null, null, null, null, 0, 0, null, null, null, null, 0, 0);
        }
        Person owner = game.getOwner();
        Club club = game.getCurrentClub();
        LocalDateTime today = game.getGameDate();

        int unread = 0;
        int needingAction = 0;
        for (Message message : game.getAllMessages()) {
            if (message != null && !Boolean.TRUE.equals(message.getIsRead())
                    && !Boolean.TRUE.equals(message.getIsFiled())) { // QOL-14: filed letters are not counted
                unread++;
                if (Boolean.TRUE.equals(message.getIsMandatory())) {
                    needingAction++;
                }
            }
        }

        int applications = 0;
        int offers = 0;
        Long ownerId = owner != null ? owner.getId() : null;
        if (ownerId != null) {
            for (JobApplication application : game.getAllApplications()) {
                if (application != null && ownerId.equals(application.getApplicantId())
                        && application.getStatus() == ApplicationStatus.PENDING) {
                    applications++;
                }
            }
            for (JobOffer offer : game.getPendingOffers()) {
                if (offer != null && ownerId.equals(offer.getRecipientId())
                        && (offer.getStatus() == OfferStatus.PENDING || offer.getStatus() == OfferStatus.NEGOTIATING)) {
                    offers++;
                }
            }
        }

        HomeDashboard built = new HomeDashboard(managerName(owner), club != null ? club.getName() : null, today,
                club != null ? nextFixture(game, club, today) : null,
                club != null ? lastResult(game, club) : null,
                unread, needingAction,
                club != null ? leaguePosition(game, club) : null,
                club != null ? leagueSlice(game, club) : null,
                club != null ? club.getClubBalance() : null,
                club != null ? balanceCue(game, club) : null,
                applications, offers);
        if (today != null) {
            built.toAnswer = com.rndmodgames.futtoboru.tables.inbox.InboxData
                    .toAnswer(game, game.getAllMessages(), today.toLocalDate()).size();
        }
        return built;
    }

    /** @return the letters awaiting an answer today, as the Inbox entry counts them */
    public int getToAnswer() {
        return toAnswer;
    }

    private static String managerName(Person owner) {
        if (owner == null) {
            return null;
        }
        String name = ((owner.getName() != null ? owner.getName() : "") + " "
                + (owner.getLastname() != null ? owner.getLastname() : "")).trim();
        return name.isEmpty() ? null : name;
    }

    public static Fixture nextFixture(SaveGame game, Club club, LocalDateTime today) {
        Match next = nextMatch(club, today);
        if (next == null) {
            return null;
        }
        boolean home = Objects.equals(club.getId(), next.getHomeClubId());
        Club opponent = game.getClubById(home ? next.getAwayClubId() : next.getHomeClubId());
        long days = today == null ? 0
                : ChronoUnit.DAYS.between(today.toLocalDate(), next.getMatchDateTime().toLocalDate());
        return new Fixture(next.getMatchDateTime(), opponent != null ? opponent.getName() : null, home,
                matchType(next), next.isTestMatch() ? com.rndmodgames.localization.LanguageModLoader.getValue("test_match_name") // LG-1892g
                        : competitionName(game, next.getCompetitionId()), days, FixtureTags.of(game, next),
                com.rndmodgames.futtoboru.engine.fans.Derbies.rivalryName(game, next)); // ARGD-05b
    }

    /** The club's next match not yet played, from today on (null when there is none); shared by the fixture widgets. */
    public static Match nextMatch(Club club, LocalDateTime today) {
        Match next = null;
        for (Match match : nonNull(club.getScheduledMatches())) {
            if (match == null || match.getMatchDateTime() == null || Boolean.TRUE.equals(match.getIsPlayed())) {
                continue;
            }
            if (today != null && match.getMatchDateTime().toLocalDate().isBefore(today.toLocalDate())) {
                continue;
            }
            // FIX-CLUBMSG (A-01): a drawn tie of a later round, listed by every entrant, is not our fixture unless we
            // play in it. An undrawn tie (both ids null) may still be our own placeholder, so it is kept.
            if (match.getHomeClubId() != null && match.getAwayClubId() != null
                    && !match.getHomeClubId().equals(club.getId())
                    && !match.getAwayClubId().equals(club.getId())) {
                continue;
            }
            if (next == null || match.getMatchDateTime().isBefore(next.getMatchDateTime())) {
                next = match;
            }
        }
        return next;
    }

    /**
     * HOME-WIDGETS: our club's view of the next opponent's strength, through our own judges (STARS-02, as the Match
     * Preview), or null when there is no next match with a known opponent. Reads the ranges only (no new draw).
     *
     * @param root the root random source (the perception forks derive from it); null gives "no opinion"
     */
    public static OpponentView opponentView(SaveGame game, RandomSource root, Club club, LocalDateTime today) {
        if (game == null || club == null) {
            return null;
        }
        Match next = nextMatch(club, today);
        if (next == null) {
            return null;
        }
        boolean weAreHome = Objects.equals(club.getId(), next.getHomeClubId());
        Club opponent = game.getClubById(weAreHome ? next.getAwayClubId() : next.getHomeClubId());
        if (opponent == null) {
            return null;
        }
        TeamSheet sheet = TeamSheets.preview(next, opponent, !weAreHome, game, root);
        ClubJudges judges = root != null ? ClubJudges.of(game, club, root) : null;
        Perception.Range view = MatchPreviewData.sideView(MatchPreviewData.eleven(sheet, opponent), false,
                p -> judges != null ? judges.quality(p) : Perception.UNSEEN);
        return new OpponentView(MatchPreviewData.sideKey(view), MatchPreviewData.sideStars(view));
    }

    static Result lastResult(SaveGame game, Club club) {
        List<Match> matches = new ArrayList<>(nonNull(club.getPlayedMatches()));
        matches.addAll(nonNull(club.getScheduledMatches()));
        Match last = null;
        for (Match match : matches) {
            if (match == null || !Boolean.TRUE.equals(match.getIsPlayed()) || match.getMatchDateTime() == null
                    || match.getHomeGoals() == null || match.getAwayGoals() == null) {
                continue;
            }
            if (last == null || match.getMatchDateTime().isAfter(last.getMatchDateTime())) {
                last = match;
            }
        }
        if (last == null) {
            return null;
        }
        boolean home = Objects.equals(club.getId(), last.getHomeClubId());
        Club opponent = game.getClubById(home ? last.getAwayClubId() : last.getHomeClubId());
        String competition = last.isTestMatch()
                ? com.rndmodgames.localization.LanguageModLoader.getValue("test_match_name")
                : competitionName(game, last.getCompetitionId());
        return new Result(last.getMatchDateTime(), opponent != null ? opponent.getName() : null, home,
                home ? last.getHomeGoals() : last.getAwayGoals(), home ? last.getAwayGoals() : last.getHomeGoals(),
                matchType(last), competition, scorersOf(club, home ? last.getHomeScorerIds() : last.getAwayScorerIds()),
                last.getAttendance() != null ? last.getAttendance() : 0);
    }

    /** QOL2-U7: our scorers of a match as "Smith 2, Jones", or null when none is known (old saves, a goalless side). */
    static String scorersOf(Club club, List<Long> ids) {
        if (club == null || ids == null || ids.isEmpty()) {
            return null;
        }
        java.util.Map<Long, Player> squad = com.rndmodgames.futtoboru.engine.team.TeamSheets.squadById(club);
        java.util.Map<String, Integer> goals = new java.util.LinkedHashMap<>();
        for (Long id : ids) {
            Player p = id != null ? squad.get(id) : null;
            if (p != null) {
                String last = p.getPerson() != null && p.getPerson().getLastname() != null ? p.getPerson().getLastname()
                        : com.rndmodgames.futtoboru.engine.team.TeamSheets.nameOf(p);
                goals.merge(last, 1, Integer::sum);
            }
        }
        if (goals.isEmpty()) {
            return null;
        }
        StringBuilder out = new StringBuilder();
        goals.forEach((name, n) -> out.append(out.length() > 0 ? ", " : "").append(name).append(n > 1 ? " " + n : ""));
        return out.toString();
    }

    /** The club's place in its league table, or null when it is in none (PT-C01-3: the preview reads it too). */
    public static LeaguePosition leaguePosition(SaveGame game, Club club) {
        League league = resolveLeague(game, club);
        if (league == null) {
            return null;
        }
        // FIX-ARGREV-07b: in a division in sections the place is the one in the club's own zone
        com.rndmodgames.futtoboru.engine.season.LeagueSections.Zone zone = com.rndmodgames.futtoboru.engine.season.LeagueSections.zoneOf(league, club, game.getGameDate());
        List<Club> table = new LeagueStandingsManager().calculateStandings(zone != null ? zone.view() : league);
        int position = 0;
        for (int i = 0; i < table.size(); i++) {
            if (Objects.equals(table.get(i).getId(), club.getId())) {
                position = i + 1;
                break;
            }
        }
        if (position == 0) {
            return null;
        }
        String shown = com.rndmodgames.futtoboru.engine.season.Leagues.shownName(game, league);
        return new LeaguePosition(zone == null ? shown
                : com.rndmodgames.localization.LanguageModLoader.format("league_in_zone", shown, zone.name()), position,
                table.size(), // FIX-ARGREV-07: the split tournament being played (the Metropolitano)
                club.getMatchesPlayed() != null ? club.getMatchesPlayed() : 0,
                club.getPoints() != null ? club.getPoints() : 0);
    }

    /**
     * HOME-WIDGETS: a slice of the club's league table, {@link #SLICE_RADIUS} rows either side of it (fewer at the
     * ends), or null when the club is in no league. The full table's size rides along so the screen can offer a way
     * to expand to it. Read only (the standings are sorted on a copy).
     */
    public static LeagueSlice leagueSlice(SaveGame game, Club club) {
        League league = resolveLeague(game, club);
        if (league == null) {
            return null;
        }
        com.rndmodgames.futtoboru.engine.season.LeagueSections.Zone zone = com.rndmodgames.futtoboru.engine.season.LeagueSections.zoneOf(league, club, game.getGameDate());
        List<Club> table = new LeagueStandingsManager().calculateStandings(zone != null ? zone.view() : league);
        int index = -1;
        for (int i = 0; i < table.size(); i++) {
            if (Objects.equals(table.get(i).getId(), club.getId())) {
                index = i;
                break;
            }
        }
        if (index < 0) {
            return null;
        }
        int from = Math.max(0, index - SLICE_RADIUS);
        int to = Math.min(table.size(), index + SLICE_RADIUS + 1);
        List<TableRow> rows = new ArrayList<>();
        for (int i = from; i < to; i++) {
            Club c = table.get(i);
            rows.add(new TableRow(i + 1, c.getName(), c.getMatchesPlayed() != null ? c.getMatchesPlayed() : 0,
                    c.getPoints() != null ? c.getPoints() : 0, Objects.equals(c.getId(), club.getId())));
        }
        String shownSlice = com.rndmodgames.futtoboru.engine.season.Leagues.shownName(game, league);
        return new LeagueSlice(zone == null ? shownSlice
                : com.rndmodgames.localization.LanguageModLoader.format("league_in_zone", shownSlice, zone.name()), rows,
                table.size());
    }

    /** FIX-HOME-TABLE: the league the Home widget shows (the club's own), so its button can open that table. */
    public static League ownLeague(SaveGame game, Club club) {
        return game == null || club == null ? null : resolveLeague(game, club);
    }

    /** The club's league from its own field, else the main authority's leagues; null when it is in none. */
    private static League resolveLeague(SaveGame game, Club club) {
        League league = club.getCurrentLeague();
        if (league != null && contains(league, club)) {
            return league;
        }
        if (game.getMainAuthority() != null) {
            for (League candidate : com.rndmodgames.futtoboru.engine.season.Leagues.all(game)) {
                if (candidate != null && contains(candidate, club)) {
                    return candidate;
                }
            }
        }
        return null;
    }

    /**
     * HOME-WIDGETS: the two balance cues from the club's last book period (the latest financial snapshot), or null
     * when it has none yet. The week's direction (net income less outgoings) and the wage bill against income, both
     * as words; the net figure for "Show figures". Read only.
     */
    /**
     * FIX-REV3-MONEY (REV3-07): {@link #balanceCue(Club)} with the wage words read as the Finances screen reads them:
     * the season's wages against its receipts in the one window ({@code FinanceWords.seasonStart}), so Home never says
     * "well within income" beside a "Ruinous" bill. The last book period's ratio only while the season has no
     * receipts yet (no opinion on Finances).
     */
    public static BalanceCue balanceCue(SaveGame game, Club club) {
        BalanceCue cue = balanceCue(club);
        if (cue == null || game == null) {
            return cue;
        }
        com.rndmodgames.futtoboru.engine.finances.FinanceWords.WageBill bill = com.rndmodgames.futtoboru.engine.finances.FinanceWords
                .of(club, com.rndmodgames.futtoboru.engine.finances.FinanceWords.seasonStart(game, null)).wageBill();
        if (!bill.known()) {
            return cue;
        }
        return new BalanceCue(cue.trendKey(), cue.trendSign(), cue.periodNet(), wageKeyOf(bill), cue.wageBill());
    }

    /** the Home words of a Finances wage-bill band: Ruinous or above the receipts "over", Heavy "close", else "within" */
    static String wageKeyOf(com.rndmodgames.futtoboru.engine.finances.FinanceWords.WageBill bill) {
        if (bill.share() > 1.0 || bill.band() == 1) {
            return "dashboard_wages_over";
        }
        return bill.band() == 2 ? "dashboard_wages_tight" : "dashboard_wages_within";
    }

    public static BalanceCue balanceCue(Club club) {
        List<FinancialSnapshot> history = nonNull(club.getFinancialHistory());
        if (history.isEmpty()) {
            return null;
        }
        FinancialSnapshot last = history.get(history.size() - 1);
        BigDecimal income = last.getIncome() != null ? last.getIncome() : BigDecimal.ZERO;
        BigDecimal outgoings = last.getExpenditure() != null ? last.getExpenditure() : BigDecimal.ZERO;
        BigDecimal net = income.subtract(outgoings);
        int sign = net.signum();
        String trendKey = sign > 0 ? "dashboard_trend_up" : sign < 0 ? "dashboard_trend_down" : "dashboard_trend_level";
        BigDecimal wages = (last.getPlayerWages() != null ? last.getPlayerWages() : BigDecimal.ZERO)
                .add(last.getStaffWages() != null ? last.getStaffWages() : BigDecimal.ZERO);
        String wageKey;
        if (income.signum() <= 0) {
            wageKey = wages.signum() > 0 ? "dashboard_wages_over" : null;
        } else {
            double ratio = wages.doubleValue() / income.doubleValue();
            wageKey = ratio < 0.6 ? "dashboard_wages_within"
                    : ratio <= 1.0 ? "dashboard_wages_tight" : "dashboard_wages_over";
        }
        return new BalanceCue(trendKey, sign, net, wageKey, wages);
    }

    private static boolean contains(League league, Club club) {
        for (Club member : nonNull(league.getLeagueClubs())) {
            if (member != null && member.getId() != null && member.getId().equals(club.getId())) {
                return true;
            }
        }
        return false;
    }

    /** @return the name of the league or cup with that id, or null */
    public static String competitionName(SaveGame game, Long competitionId) {
        if (competitionId == null) {
            return null;
        }
        List<Competition> competitions = new ArrayList<>(nonNull(game.getAllLeagues()));
        competitions.addAll(nonNull(game.getAllCups()));
        for (Competition competition : competitions) {
            if (competition != null && competitionId.equals(competition.getId())) {
                return competition.getName();
            }
        }
        if (game.getMainAuthority() != null) {
            for (League league : com.rndmodgames.futtoboru.engine.season.Leagues.all(game)) {
                if (league != null && competitionId.equals(league.getId())) {
                    return league.getName();
                }
            }
        }
        return null;
    }

    private static int matchType(Match match) {
        return match.getMatchType() != null ? match.getMatchType() : Match.FRIENDLY_MATCH;
    }

    private static <T> List<T> nonNull(List<T> list) {
        return list != null ? list : List.of();
    }

    /** @return "Name Lastname" of the owner, or null */
    public String getManagerName() {
        return managerName;
    }

    /** @return the owner's club, or null when unemployed */
    public String getClubName() {
        return clubName;
    }

    public boolean hasClub() {
        return clubName != null;
    }

    public LocalDateTime getDate() {
        return date;
    }

    /** @return the next match, or null (no club, or nothing scheduled) */
    public Fixture getNextFixture() {
        return nextFixture;
    }

    /** @return the last played match, or null */
    public Result getLastResult() {
        return lastResult;
    }

    public int getUnreadMessages() {
        return unreadMessages;
    }

    /** @return unread mandatory messages (a draw to make): they block Continue */
    public int getUnreadNeedingAction() {
        return unreadNeedingAction;
    }

    /** @return the club's league place, or null (no club or not in a league) */
    public LeaguePosition getLeaguePosition() {
        return leaguePosition;
    }

    /** @return a slice of the club's league table around it, or null (no club or not in a league) */
    public LeagueSlice getLeagueSlice() {
        return leagueSlice;
    }

    /** @return the club's balance, or null when unemployed */
    public BigDecimal getBalance() {
        return balance;
    }

    /** @return the balance's reading cues (trend, wages vs income), or null (no club or no book period yet) */
    public BalanceCue getBalanceCue() {
        return balanceCue;
    }

    /** @return the owner's job applications still waiting for an answer */
    public int getPendingApplications() {
        return pendingApplications;
    }

    /** @return job offers to the owner still waiting for a reply */
    public int getPendingOffers() {
        return pendingOffers;
    }
}
