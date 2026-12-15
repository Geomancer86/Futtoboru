package com.rndmodgames.futtoboru.engine.contracts;

import com.rndmodgames.futtoboru.menu.GameScreenId;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.ContractType;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.engine.country.CountryContext;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.injuries.Availability;
import com.rndmodgames.futtoboru.engine.career.CraftEffects;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.ClubJudges;
import com.rndmodgames.futtoboru.engine.regen.Regens;
import com.rndmodgames.futtoboru.engine.team.ClubShape;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.generators.NameGenerator;
import com.rndmodgames.futtoboru.system.generators.PlayerAttributeGenerator;
import com.rndmodgames.futtoboru.system.generators.PlayerProfessionAssigner;
import com.rndmodgames.futtoboru.system.generators.PositionAssigner;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * G-04: engagements through the season, for every club (D31: AI clubs get the same system).
 *
 * <ul>
 * <li><b>16 April</b> ({@link ContractCalendar#retainedListOpens}): the manager's club gets a letter and the retained
 * list opens (Squad, or the letter). He marks each man retained, with the terms offered for next season, or not
 * retained; terms sent are answered the next day by a seeded draw ({@link ContractTerms#acceptChance}).</li>
 * <li><b>1 May</b>, the rollover: every club's engagements of the season that ended are settled. The manager's marks
 * count for his club (undecided men are decided by the committee; terms not yet answered are answered now); every
 * other club decides through the same advice ({@link AiRetainedList}, RET-02g: its trainer or its committee by the
 * committee's confidence). A man who accepts
 * gets a new one-season engagement; the others become free agents (before 1893-94 a man not re-engaged may join any
 * club). Then every club short of men (fewer than its band's minimum, or no side of its shape) signs free agents, best first and
 * by the line it lacks, or a local man when the pool has none, so every club can field eleven.</li>
 * </ul>
 * Everything is keyed by season, club and player in the random forks, so the same seed gives the same outcome.
 */
public class ContractManager {

    public static final String MESSAGE_RETAINED_LIST = "RETAINED_LIST";
    public static final String MESSAGE_REPLIES = "RETAINED_REPLIES";
    public static final String MESSAGE_CLOSE_SEASON = "CLOSE_SEASON";
    /** TRF-05: the tribunal's decision on a listed man's fee */
    public static final String MESSAGE_TRIBUNAL = "TRIBUNAL";
    /** D60 P6: the letter when the player's club rises or falls a word of stature */
    public static final String MESSAGE_STATURE = "CLUB_STATURE";
    /** BUG-12: the letter proposing the men the committee would sign on 1 May (needs a reply) */
    public static final String MESSAGE_SIGNING_PROPOSAL = "SIGNING_PROPOSAL";
    /** BUG-12: the letter saying the committee signed the proposed men unanswered */
    public static final String MESSAGE_SIGNING_DONE = "SIGNING_DONE";
    /** BUG-12: days the player has to answer the proposal (D30: placeholder) */
    public static final int PROPOSAL_REPLY_DAYS = 3;

    /** A committee lets a man outside its best eleven go this often on a whim (placeholder, D30 A3) */
    static final double COMMITTEE_WHIM = 0.1;
    /** A committee does not retain men this old outside its best eleven (placeholder) */
    static final int COMMITTEE_VETERAN_AGE = 34;
    /** The 1 May rollover waits this long at most for a League's re-election vote (a guard) */
    static final int MAX_VOTE_WAIT_DAYS = 60;
    /** Local men a club may sign in one rollover when the pool is dry (a guard, never reached in play) */
    static final int MAX_SIGNINGS = 40;

    private final Futtoboru app;
    private final MessageManager messages;

    public ContractManager(Futtoboru app, MessageManager messages) {
        this.app = app;
        this.messages = messages;
    }

    private SaveGame game() {
        return app != null ? app.getCurrentGame() : null;
    }

    private RandomSource random() {
        return Futtoboru.randomOf(app);
    }

    // ------------------------------------------------------------------------------------------------- the day

    /** Called once a day after the date moved on: opens the retained list, answers terms, rolls the season over. */
    public void afterDay(LocalDateTime now) {
        SaveGame g = game();
        if (g == null || now == null) {
            return;
        }
        int running = runningSeason(g);
        LocalDate today = now.toLocalDate();
        com.rndmodgames.futtoboru.data.SigningProposal pending = g.getProposedSignings();
        if (pending != null && pending.getReplyBy() != null && today.isAfter(pending.getReplyBy().toLocalDate())) {
            answerProposal(null, true); // BUG-12: no answer, the committee signs them
        }
        otherCalendars(g, now); // FIX-CAL-COUNTRY: clubs of a country on another calendar roll over on their own
        tribunals(g, today); // TRF-05: appeals against a listed man's fee are heard, every club alike
        if (today.isAfter(ContractCalendar.seasonEnd(running).toLocalDate())) {
            // G-08: a League whose annual meeting is still to come decides its clubs first (the band of a club
            // elected or voted out follows the vote); never later than MAX_VOTE_WAIT_DAYS after 1 May
            if (votePending(g) && !today.isAfter(ContractCalendar.nextSeasonStart(running).toLocalDate()
                    .plusDays(MAX_VOTE_WAIT_DAYS - 1))) {
                return;
            }
            rollover(running, now);
            return;
        }
        if (!today.isBefore(ContractCalendar.retainedListOpens(running))
                && ContractCalendar.onCareerCalendar(g.getCurrentClub())
                && !Integer.valueOf(running).equals(g.getRetainedListSeason())) {
            g.setRetainedListSeason(running);
            openRetainedList(running);
        }
        answerOffers(today);
        MidSeasonRelease.aiDaily(g, running, now); // SQD-01 (D31): AI clubs deep in debt let a man go
        AiWageTrim.daily(g, running, today); // FIX-ARGM-07 (D31): and AI clubs in debt over their means cut the bill
        com.rndmodgames.futtoboru.engine.finances.AiDebtRelief.daily(g, today); // FIX-ARGM-08 (D31): their members' appeal
    }

    /** TRF-05: the tribunal's decisions due today; the player's club gets a letter for each of its men */
    private void tribunals(SaveGame g, LocalDate today) {
        Club mine = g.getCurrentClub();
        for (Eastham.Hearing h : Eastham.hear(g, random(), today)) {
            if (mine == null || h.player() == null || mine.getId() == null || !mine.getId().equals(h.club().getId())) {
                continue;
            }
            String man = name(h.player());
            String why = LanguageModLoader.getValue(h.fixedPence() < h.askedPence() ? "trf05_tribunal_why_lower"
                    : h.fixedPence() > h.askedPence() ? "trf05_tribunal_why_higher" : "trf05_tribunal_why_same");
            letter(mine, MESSAGE_TRIBUNAL, LanguageModLoader.format("trf05_tribunal_title", man),
                    LanguageModLoader.format("trf05_tribunal_body", man,
                            com.rndmodgames.futtoboru.engine.recruitment.Signings.money(h.askedPence()),
                            com.rndmodgames.futtoboru.engine.recruitment.Signings.money(h.fixedPence()), why),
                    false);
        }
    }

    /**
     * The season of the engagements running now: saved in the game; the first time, the earliest season of any
     * club's engagements (1888 in a new game), else the season of the game date.
     */
    public int runningSeason(SaveGame g) {
        if (g.getContractsSeason() != null) {
            return g.getContractsSeason();
        }
        Integer earliest = null;
        for (Club club : uniqueClubs(g)) {
            if (!ContractCalendar.onCareerCalendar(club)) {
                continue; // FIX-CAL-COUNTRY: another calendar's seasons are not the career's
            }
            for (PlayerContract c : club.getPlayerContracts()) {
                if (c != null && c.getSeason() != null && (earliest == null || c.getSeason() < earliest)) {
                    earliest = c.getSeason();
                }
            }
        }
        int season = earliest != null ? earliest
                : g.getGameDate() != null ? seasonOfDate(g, g.getGameDate()) : 1888;
        g.setContractsSeason(season);
        return season;
    }

    /**
     * FIX-CAL-COUNTRY: the season of a club's engagements running now: the career's ({@link #runningSeason}) for a
     * club on the career's calendar; for a club of a country on another (an Irish club in an Argentine career) the
     * earliest season of its engagements, else its country's season of the game date.
     */
    public int runningSeason(SaveGame g, Club club) {
        if (club == null || ContractCalendar.onCareerCalendar(club)) {
            return runningSeason(g);
        }
        Integer earliest = earliestSeason(club);
        if (earliest != null) {
            return earliest;
        }
        return g.getGameDate() != null ? ContractCalendar.seasonOf(club, g.getGameDate().toLocalDate())
                : runningSeason(g);
    }

    /** FIX-CAL-COUNTRY: the season of the engagements of the manager's club running now */
    private int managerSeason(SaveGame g) {
        return runningSeason(g, g.getCurrentClub());
    }

    /** FIX-CAL-COUNTRY: the earliest season of a club's engagements, null without one */
    private static Integer earliestSeason(Club club) {
        Integer earliest = null;
        for (PlayerContract c : club.getPlayerContracts()) {
            if (c != null && c.getSeason() != null && (earliest == null || c.getSeason() < earliest)) {
                earliest = c.getSeason();
            }
        }
        return earliest;
    }

    /**
     * FIX-CAL-COUNTRY: the clubs of a country whose engagements run on another calendar than the career's settle
     * them the day after their own season end (30 April for an Irish club in an Argentine career), the manager's
     * club's retained list opening on its own day; grouped by country and season, in club order.
     */
    private void otherCalendars(SaveGame g, LocalDateTime now) {
        LocalDate today = now.toLocalDate();
        java.util.Map<String, java.util.Map<Integer, List<Club>>> due = new java.util.TreeMap<>();
        for (Club club : uniqueClubs(g)) {
            if (ContractCalendar.onCareerCalendar(club)) {
                continue;
            }
            Integer season = earliestSeason(club);
            if (season != null && today.isAfter(ContractCalendar.seasonEnd(club, season).toLocalDate())) {
                due.computeIfAbsent(String.valueOf(ContractCalendar.countryOf(club)), k -> new java.util.TreeMap<>())
                        .computeIfAbsent(season, k -> new ArrayList<>()).add(club);
            }
        }
        for (java.util.Map<Integer, List<Club>> bySeason : due.values()) {
            for (java.util.Map.Entry<Integer, List<Club>> e : bySeason.entrySet()) {
                settleOwnCalendar(g, e.getValue(), e.getKey(), now);
            }
        }
        Club mine = g.getCurrentClub();
        if (mine != null && !ContractCalendar.onCareerCalendar(mine)) {
            int season = runningSeason(g, mine);
            if (!today.isBefore(ContractCalendar.retainedListOpens(mine, season))
                    && !today.isAfter(ContractCalendar.seasonEnd(mine, season).toLocalDate())
                    && !Integer.valueOf(season).equals(g.getRetainedListSeason())) {
                g.setRetainedListSeason(season);
                openRetainedList(season);
            }
        }
    }

    /**
     * The season of a date's engagements: the season being played (FIX-APRIL-CONTRACTS: a 20 April signing counts in
     * the season that runs to 30 April, not the next); never before the season the career opened in (a 1 April 1888
     * start is 1888); on the calendar year its year (ARG-PLAY-1)
     */
    static int seasonOfDate(SaveGame g, LocalDateTime date) {
        if (ContractCalendar.isCalendarYear()) {
            return ContractCalendar.seasonOf(date.toLocalDate());
        }
        int played = SeasonCalendar.playedSeasonOf(date.toLocalDate());
        LocalDateTime start = g != null ? g.getGameStartDate() : null;
        int opened = start != null ? SeasonCalendar.startYearOf(start.toLocalDate())
                : SeasonCalendar.startYearOf(date.toLocalDate()); // a save without its start date: the date's own season
        return Math.max(played, opened);
    }

    /** @return true from the day the retained list opens to the season end (the manager may change it) */
    public boolean isRetainedListOpen() {
        SaveGame g = game();
        if (g == null || g.getGameDate() == null) {
            return false;
        }
        Club club = g.getCurrentClub();
        int running = runningSeason(g, club);
        LocalDate today = g.getGameDate().toLocalDate();
        return !today.isBefore(ContractCalendar.retainedListOpens(club, running))
                && !today.isAfter(ContractCalendar.seasonEnd(club, running).toLocalDate());
    }

    /** RET-02a: the list's state today (closed, open, settled); closed without a game */
    public RetainedListState retainedListState() {
        SaveGame g = game();
        if (g == null || g.getGameDate() == null) {
            return RetainedListState.CLOSED;
        }
        return RetainedListState.of(g.getCurrentClub(), managerSeason(g), g.getGameDate().toLocalDate());
    }

    /**
     * RET-02e (RETAINED_LIST.md 3.3): the settled summary of the club's list, from 1 May until the next list opens:
     * after the rollover the record it kept (the close-season letter's lines); between 30 April and a rollover that
     * waits on a vote, the list as it stands (answers given, men let go, men the committee still settles).
     *
     * @return the summary, or null while the list is open or nothing was settled for this club
     */
    public com.rndmodgames.futtoboru.data.RetainedSettlement settledSummary(Club club) {
        SaveGame g = game();
        if (club == null || g == null || g.getGameDate() == null) {
            return null;
        }
        int running = runningSeason(g, club);
        RetainedListState state = retainedListState();
        if (state == RetainedListState.SETTLED) {
            com.rndmodgames.futtoboru.data.RetainedSettlement live =
                    new com.rndmodgames.futtoboru.data.RetainedSettlement(club.getId(), running + 1);
            for (PlayerContract c : endingContracts(club)) {
                String name = name(playerOf(club, c));
                if (c.getAnswer() == PlayerContract.Answer.ACCEPTED) {
                    live.getStayed().add(replyLine(name, c));
                } else if (c.getRetain() == PlayerContract.Retain.NOT_RETAINED
                        || c.getAnswer() == PlayerContract.Answer.DECLINED) {
                    live.getLeft().add(settledLine(name, c, false));
                } else {
                    live.getPending().add(LanguageModLoader.format("retained_settled_pending", name));
                }
            }
            return live;
        }
        com.rndmodgames.futtoboru.data.RetainedSettlement kept = g.getRetainedSettlement();
        if (state == RetainedListState.CLOSED && kept != null && kept.getSeason() == running
                && club.getId() != null && club.getId().equals(kept.getClub())) {
            return kept;
        }
        return null;
    }

    // ------------------------------------------------------------------------------------------- the manager

    /** The engagements of the club's men that end this season, by player id. */
    public List<PlayerContract> endingContracts(Club club) {
        List<PlayerContract> out = new ArrayList<>();
        SaveGame g = game();
        if (club == null || g == null) {
            return out;
        }
        int running = runningSeason(g, club);
        for (PlayerContract c : club.getPlayerContracts()) {
            if (c != null && Integer.valueOf(running).equals(c.getSeason()) && c.endsWith(running)) { // TRF-04
                out.add(c);
            }
        }
        out.sort(Comparator.comparing(PlayerContract::getPlayerId, Comparator.nullsLast(Comparator.naturalOrder())));
        return out;
    }

    /** Marks him retained; the terms start as his current ones (or the last offer) until changed. */
    public void retain(PlayerContract c) {
        if (c == null || c.getAnswer() == PlayerContract.Answer.ACCEPTED) {
            return;
        }
        c.setRetain(PlayerContract.Retain.RETAINED);
        c.setTransferListed(false); // TRF-05: retained on terms, off the list
        if (c.getOfferedWage() == null) {
            c.setOfferedWage(c.getWeeklyWage());
            c.setOfferedSummerWage(c.getSummerWage());
        }
        SaveGame g = game(); // the retained list is the manager's club's
        capOffer(c, g != null ? WageCap.forClub(g, g.getCurrentClub(), managerSeason(g) + 1) : null);
        noWorse(g, g != null ? g.getCurrentClub() : null, c);
    }

    /**
     * RULE-WAGE: the terms drafted for a League man cut to the maximum wage of the season they are for (a man paid
     * above it keeps his wage to the end of his engagement; his renewal cannot pass it). Null cap: unchanged.
     */
    static void capOffer(PlayerContract c, BigDecimal cap) {
        if (c == null || cap == null) {
            return;
        }
        c.setOfferedWage(WageCap.clamp(c.getOfferedWage(), cap));
        c.setOfferedSummerWage(WageCap.clamp(c.getOfferedSummerWage(), cap));
    }

    /** Marks him not retained (he leaves at the rollover). */
    public void release(PlayerContract c) {
        if (c == null || c.getAnswer() == PlayerContract.Answer.ACCEPTED) {
            return;
        }
        c.setRetain(PlayerContract.Retain.NOT_RETAINED);
        c.setTransferListed(false); // TRF-05
        c.setOfferSentDate(null);
        c.setAnswer(null);
    }

    /**
     * TRF-05: true when the list of {@code club}'s men ending this season is settled under the post-Eastham rule
     * (terms no worse, the transfer list, the appeal).
     */
    public boolean eastham(Club club) {
        SaveGame g = game();
        return g != null && club != null && Eastham.atRollover(g, club, runningSeason(g, club));
    }

    /**
     * TRF-05 "Put on the transfer list": under the post-Eastham rule only; he stays on his present terms until sold
     * and may appeal against the fee. Nothing while the terms are with him or once he accepted.
     *
     * @return true when he is listed
     */
    public boolean list(Club club, PlayerContract c) {
        SaveGame g = game();
        if (c == null || g == null || !eastham(club) || isSentAndWaiting(c)) {
            return false;
        }
        return Eastham.list(club, c, g.getGameDate().toLocalDate());
    }

    /** TRF-05: under the post-Eastham rule the terms offered are lifted to his present ones where below them */
    private void noWorse(SaveGame g, Club club, PlayerContract c) {
        if (g != null && club != null && Eastham.atRollover(g, club, runningSeason(g, club))) {
            Eastham.floor(c);
        }
    }

    /** Raises or lowers the wage offered by whole shillings (never below nothing); a declined offer can be sent again. */
    public void changeOfferedWage(Club club, PlayerContract c, int shillings) {
        if (c == null || c.getRetain() != PlayerContract.Retain.RETAINED || c.isAmateur()
                || c.getAnswer() == PlayerContract.Answer.ACCEPTED || isSentAndWaiting(c)) {
            return;
        }
        int s = Math.max(0, ContractBand.shillings(c.getOfferedWage()) + shillings);
        // RULE-WAGE: never past the League's maximum wage for next season (the screen says why)
        s = WageCap.clampShillings(s, WageCap.forClub(game(), club, runningSeason(game(), club) + 1));
        c.setOfferedWage(ContractBand.ofShillings(s));
        if (c.getOfferedSummerWage() != null && c.getOfferedSummerWage().signum() > 0) {
            c.setOfferedSummerWage(ContractTerms.summerFor(c.getOfferedWage(), bandOf(club, runningSeason(game(), club) + 1)));
        }
        noWorse(game(), club, c); // TRF-05: never below his present terms after Eastham (the panel says why)
        c.setAnswer(null); // a changed offer is a draft again: sent again, it is a new offer
        c.setOfferSentDate(null);
    }

    /**
     * TRF-04: lengthens or shortens the engagement offered by whole seasons, inside the era's longest term (one season
     * before the multi-season era: nothing changes). A changed offer is a draft again.
     */
    public void changeOfferedSeasons(Club club, PlayerContract c, int seasons) {
        if (c == null || c.getRetain() != PlayerContract.Retain.RETAINED || c.isAmateur()
                || c.getAnswer() == PlayerContract.Answer.ACCEPTED || isSentAndWaiting(c)) {
            return;
        }
        SaveGame g = game();
        LocalDate day = g != null && g.getGameDate() != null ? g.getGameDate().toLocalDate() : null;
        int max = EngagementTerm.maxSeasons(club, day);
        if (max <= 1) {
            return;
        }
        int now = EngagementTerm.offered(c, club, playerOf(club, c), day);
        int next = Math.max(1, Math.min(max, now + seasons));
        if (next == now && c.getOfferedSeasons() != null) {
            return;
        }
        c.setOfferedSeasons(next);
        c.setAnswer(null);
        c.setOfferSentDate(null);
    }

    /** Offers summer pay (the band's share of the wage offered) or none. */
    public void setOfferedSummerPay(Club club, PlayerContract c, boolean on) {
        if (c == null || c.getRetain() != PlayerContract.Retain.RETAINED || c.isAmateur()
                || c.getAnswer() == PlayerContract.Answer.ACCEPTED || isSentAndWaiting(c)) {
            return;
        }
        c.setOfferedSummerWage(on ? ContractTerms.summerFor(c.getOfferedWage(), bandOf(club, runningSeason(game(), club) + 1))
                : BigDecimal.ZERO);
        noWorse(game(), club, c); // TRF-05
        c.setAnswer(null);
        c.setOfferSentDate(null);
    }

    /**
     * What he asks for next season at this club: the one ask the draft, the answer and the list's word all read
     * (means band of the club, then {@link StartingTerms#askNear}).
     */
    public BigDecimal askingFor(Club club, Player p) {
        SaveGame g = game();
        if (g == null || g.getGameDate() == null || p == null) {
            return BigDecimal.ZERO;
        }
        int next = runningSeason(g, club) + 1;
        LocalDate day = g.getGameDate().toLocalDate();
        return StartingTerms.askNear(club, p, StartingTerms.meansBand(g, club, bandOf(club, next), next, day), day);
    }

    /**
     * RET-02d "Offer what he asks": retained at his asking wage for next season and the summer pay he has now (what
     * his answer weighs the offer against, so he wants nothing more), as a draft. An amateur is asked to stay on
     * expenses. Nothing changes once he accepted or while the terms are with him.
     *
     * @return true when the draft changed
     */
    public boolean offerAsking(Club club, PlayerContract c) {
        SaveGame g = game();
        if (c == null || g == null || c.getAnswer() == PlayerContract.Answer.ACCEPTED || isSentAndWaiting(c)) {
            return false;
        }
        c.setRetain(PlayerContract.Retain.RETAINED);
        c.setTransferListed(false); // TRF-05
        if (c.isAmateur()) {
            c.setOfferedWage(c.getWeeklyWage());
            c.setOfferedSummerWage(c.getSummerWage());
        } else {
            Player p = playerOf(club, c);
            ContractBand band = bandOf(club, runningSeason(g, club) + 1);
            if (g.getGameDate() != null) {
                band = StartingTerms.meansBand(g, club, band, runningSeason(g, club) + 1, g.getGameDate().toLocalDate()); // ARG68-09
            }
            BigDecimal asking = p != null && g.getGameDate() != null
                    ? StartingTerms.askNear(club, p, band, g.getGameDate().toLocalDate()) : c.getWeeklyWage();
            c.setOfferedWage(asking);
            c.setOfferedSummerWage(c.getSummerWage());
            capOffer(c, WageCap.forClub(g, club, runningSeason(g, club) + 1));
            noWorse(g, club, c); // TRF-05: what he asks may be below what he has
        }
        c.setAnswer(null);
        c.setOfferSentDate(null);
        return true;
    }

    /**
     * RET-02d "Withdraw": the drafted terms are torn up and he is undecided again (the committee decides him on 1 May
     * if nothing more is done). Not once he accepted or while the terms are with him.
     */
    public boolean withdraw(PlayerContract c) {
        if (c == null || c.getAnswer() == PlayerContract.Answer.ACCEPTED || isSentAndWaiting(c)) {
            return false;
        }
        c.setRetain(null);
        c.setTransferListed(false); // TRF-05
        c.setOfferedWage(null);
        c.setOfferedSummerWage(null);
        c.setAnswer(null);
        c.setOfferSentDate(null);
        c.setRefusalReason(null);
        c.setRefusalShillings(null);
        c.setRefusalClub(null);
        return true;
    }

    /**
     * RET-02d "Meet his terms": a man who declined for money gets the shillings a week he said he wants more added
     * to the wage offered, as a new draft. Nothing for a man who named no sum (terms elsewhere) or did not decline.
     *
     * @return the shillings added (0: nothing changed)
     */
    public int meetHisTerms(Club club, PlayerContract c) {
        SaveGame g = game();
        if (c == null || g == null || c.getAnswer() != PlayerContract.Answer.DECLINED || c.isAmateur()
                || c.getRetain() != PlayerContract.Retain.RETAINED) {
            return 0;
        }
        Player p = playerOf(club, c);
        if (p == null || g.getGameDate() == null) {
            return 0;
        }
        BigDecimal asking = StartingTerms.askNear(club, p, StartingTerms.meansBand(g, club, bandOf(club,
                runningSeason(g, club) + 1), runningSeason(g, club) + 1, g.getGameDate().toLocalDate()),
                g.getGameDate().toLocalDate());
        int more = ContractTerms.wantsMore(c, c.getOfferedWage(), c.getOfferedSummerWage(), asking);
        if (more <= 0) {
            return 0;
        }
        BigDecimal cap = WageCap.forClub(g, club, runningSeason(g, club) + 1);
        int before = ContractBand.shillings(c.getOfferedWage());
        more = WageCap.clampShillings(before + more, cap) - before; // RULE-WAGE: no more than the maximum wage
        if (more <= 0) {
            return 0;
        }
        c.setOfferedWage(ContractBand.ofShillings(before + more));
        c.setAnswer(null);
        c.setOfferSentDate(null);
        c.setRefusalReason(null);
        c.setRefusalShillings(null);
        c.setRefusalClub(null);
        return more;
    }

    /**
     * RET-02c: "Follow the trainer" / "Follow the committee" on the open list: every undecided man of the club gets
     * that voice's choice as a draft (nothing is sent). Nothing changes outside 16-30 April.
     *
     * @param trainer true = the trainer's advice, false = the committee's (its 1 May decision)
     * @return the men it retained and let go
     */
    public FollowAdvice.Result followAdvice(Club club, boolean trainer) {
        SaveGame g = game();
        if (club == null || g == null || !isRetainedListOpen()) {
            return new FollowAdvice.Result(List.of(), List.of());
        }
        int season = runningSeason(g, club);
        LocalDate day = g.getGameDate().toLocalDate();
        if (!trainer) {
            return FollowAdvice.applyCommittee(CommitteeView.of(g, random(), club, endingOf(club, season), season, day));
        }
        return FollowAdvice.apply(RetainedAdvice.forClub(g, random(), club, season, day), true,
                bandOf(club, season + 1), day);
    }

    /** @return true when the terms are with the man and he has not answered yet */
    public static boolean isSentAndWaiting(PlayerContract c) {
        return c.getOfferSentDate() != null && c.getAnswer() == null;
    }

    /**
     * Sends the terms of every retained man who has none to answer (a man who declined gets new terms only once they
     * are changed); they answer the next day.
     */
    public int sendTerms(Club club) {
        SaveGame g = game();
        if (club == null || g == null || !isRetainedListOpen()) {
            return 0;
        }
        int sent = 0;
        for (PlayerContract c : endingContracts(club)) {
            if (c.getRetain() == PlayerContract.Retain.RETAINED && c.getAnswer() == null && !isSentAndWaiting(c)
                    && !c.isTransferListed()) { // TRF-05: a listed man stays on his terms, nothing to send
                c.setOfferSentDate(g.getGameDate());
                c.setAnswer(null);
                c.setOffers(c.getOffers() + 1);
                sent++;
            }
        }
        return sent;
    }

    /** The manager's club: terms sent before today are answered, in one letter. */
    void answerOffers(LocalDate today) {
        SaveGame g = game();
        Club club = g.getCurrentClub();
        if (club == null) {
            return;
        }
        int running = runningSeason(g, club);
        List<String> lines = new ArrayList<>();
        for (PlayerContract c : endingContracts(club)) {
            if (c.getRetain() == PlayerContract.Retain.RETAINED && isSentAndWaiting(c)
                    && c.getOfferSentDate().toLocalDate().isBefore(today)) {
                Player p = playerOf(club, c);
                answer(club, p, c, running, today);
                // CAREER-04a: talks answered teach the secretary negotiating (the terms were his choice)
                com.rndmodgames.futtoboru.engine.career.CraftLearning.talks(g, p, c.getOffers(), today);
                lines.add(replyLine(p, c));
            }
        }
        if (!lines.isEmpty()) {
            letter(club, MESSAGE_REPLIES, LanguageModLoader.format("contracts_replies_title", formatDate(today)),
                    LanguageModLoader.format("contracts_replies_body", String.join("\n", lines)), false);
        }
    }

    /**
     * His seeded answer to the terms offered. Each man has one fixed draw per season (his reluctance), so the same
     * terms always get the same answer and only better terms can turn a "no" into a "yes": sending again, or a
     * reload, never re-rolls him.
     */
    private void answer(Club club, Player p, PlayerContract c, int season, LocalDate today) {
        ContractBand band = StartingTerms.meansBand(game(), club, bandOf(club, season + 1), season + 1, today);
        BigDecimal asking = StartingTerms.askNear(club, p, band, today);
        // RET-02f: the one function the terms panel's word reads too (how he was treated moves it)
        ContractTerms.Odds odds = ContractTerms.odds(game(), club, p, c, asking, today);
        RandomSource rng = random().fork("contracts:answer:" + season + ":" + c.getPlayerId());
        // CAREER-04b: the player's own secretary's hand at terms, said once on his page
        if (game() != null && club == game().getCurrentClub() && odds.terms().containsKey(ContractTerms.TERM_HAND)) {
            CraftEffects.say(game().getOwner(), CraftEffects.handWhy(odds.terms().get(ContractTerms.TERM_HAND)));
        }
        c.setAnswer(ContractTerms.accepts(odds.chance(), rng) ? PlayerContract.Answer.ACCEPTED
                : PlayerContract.Answer.DECLINED);
        // RET-01 / RET-02f: why he said no (the largest term against him), for the row and the letter
        c.setRefusalReason(c.getAnswer() == PlayerContract.Answer.DECLINED ? refusalCause(c, odds, band) : null);
        c.setRefusalClub(ContractTerms.REFUSED_ELSEWHERE.equals(c.getRefusalReason()) ? odds.courtedBy() : null);
        // RET-02e: the sum he named, kept so the row says what the letter said on any later day
        int more = ContractTerms.REFUSED_WAGE.equals(c.getRefusalReason())
                ? ContractTerms.wantsMore(c, c.getOfferedWage(), c.getOfferedSummerWage(), asking) : 0;
        c.setRefusalShillings(more > 0 ? more : null);
    }

    /**
     * RET-02f: the reason a refusal gives: a professional who declines a second time with the wage offered at the
     * band's ceiling will not stay on any terms the club can pay; otherwise the largest term against him.
     */
    static String refusalCause(PlayerContract c, ContractTerms.Odds odds, ContractBand band) {
        if (!c.isAmateur() && c.getOffers() >= 2 && band != null) {
            int ceiling = ContractBand.shillings(band.getSeasonWageMax());
            if (ceiling > 0 && ContractBand.shillings(RetainedTerms.offeredWage(c)) >= ceiling) {
                return ContractTerms.REFUSED_WILL_NOT_STAY;
            }
        }
        return odds.cause();
    }

    // ------------------------------------------------------------------------------------------- the rollover

    /** What the manager's club did at a rollover, for its letter. */
    private static final class Summary {
        final List<String> stayed = new ArrayList<>();
        final List<String> left = new ArrayList<>();
        final List<String> signed = new ArrayList<>();
        /** RET-02g: the men other clubs let go, with the club's name (for "Not retained elsewhere") */
        final List<AiRetainedList.Choice> elsewhere = new ArrayList<>();
        final java.util.Map<AiRetainedList.Choice, String> elsewhereClub = new IdentityHashMap<>();
    }

    /** RET-02g: the notable men other clubs let go named in the close-season letter (placeholder, D30) */
    static final int NOTABLE_ELSEWHERE = 5;

    /**
     * Settles every club's engagements of {@code season} and starts {@code season + 1}'s (see the class comment).
     * Clubs go in id order, their men in player id order.
     */
    public void rollover(int season, LocalDateTime now) {
        SaveGame g = game();
        if (g == null) {
            return;
        }
        com.rndmodgames.futtoboru.engine.season.AnnualMeeting.settleUndecided(app, now); // AGM-01c: silence settles it
        int next = season + 1;
        LocalDateTime start = ContractCalendar.nextSeasonStart(season);
        LocalDate day = now != null ? now.toLocalDate() : start.toLocalDate();
        Club mine = g.getCurrentClub();
        Summary summary = new Summary();
        // AGE-01: a year older, every club alike; the men who retire never reach the settlement below
        List<String> retired = new ArrayList<>();
        for (com.rndmodgames.futtoboru.engine.season.Ageing.Retirement r
                : com.rndmodgames.futtoboru.engine.season.Ageing.run(g, season, day)) {
            if (mine != null && r.club() != null && mine.getId() != null && mine.getId().equals(r.club().getId())) {
                retired.add(name(r.player()) + " (" + r.age() + ")");
            }
        }
        // D60 P6: every club's stature moves once, by the season that ended (before its money starts again)
        List<com.rndmodgames.futtoboru.engine.club.ClubStature.Change> statureChanges =
                com.rndmodgames.futtoboru.engine.club.ClubStature.rollover(g, DatabaseLoader.getInstance().getGameData(), season);
        // CAL-GATE88-B: and every club's own League crowd, by the same season (no cliff at the season's turn)
        com.rndmodgames.futtoboru.engine.finances.CarriedCrowd.rollover(g, season, statureChanges);
        for (com.rndmodgames.futtoboru.engine.club.ClubStature.Change c : statureChanges) {
            if (mine != null && c.crossed() && mine.getId() != null && mine.getId().equals(c.club().getId())) {
                boolean rose = c.after() > c.before();
                String word = LanguageModLoader.getValue(
                        com.rndmodgames.futtoboru.engine.club.ClubStature.wordKey(c.bandAfter()));
                letter(mine, MESSAGE_STATURE, LanguageModLoader.format(
                        rose ? "stature_rise_title" : "stature_fall_title", mine.getName(), word),
                        LanguageModLoader.format(rose ? "stature_rise_body" : "stature_fall_body", mine.getName(),
                                word, ContractCalendar.seasonName(season)),
                        false);
            }
        }
        // ASM-03 (D89): the clubs fall into their blocs again on the new season's start (the stature just moved)
        com.rndmodgames.futtoboru.engine.era.Blocs.refreshAll(g, day);
        com.rndmodgames.futtoboru.engine.era.Needs.refreshAll(g, day);
        // clubs without engagements are not run by contracts (hand-built test clubs): left alone
        List<Club> settled = new ArrayList<>();
        // a club does not sign back a man it let go this rollover
        java.util.Map<Player, Club> releasedBy = new IdentityHashMap<>();
        List<Club> clubs = new ArrayList<>();
        for (Club club : uniqueClubs(g)) {
            if (ContractCalendar.onCareerCalendar(club)) { // FIX-CAL-COUNTRY: the others roll over on their own day
                clubs.add(club);
            }
        }
        int[] counts = settleClubs(g, clubs, season, now, day, mine, summary, settled, releasedBy);

        int signed = fillSquads(g, toFill(clubs, settled), next, start, day, mine, summary, releasedBy);
        standingSheets(settled);
        g.setContractsSeason(next);
        // GATE-02: the season tickets priced at the annual meeting are sold now, the money booked into the new season
        com.rndmodgames.futtoboru.engine.finances.SeasonTickets.bookAll(g, season, now != null ? now : start,
                DatabaseLoader.getInstance().getGameData(), messages);
        Log.info(Log.ENGINE_GAME, "ContractManager", "Rollover to " + ContractCalendar.seasonName(next) + ": " + counts[0]
                + " re-engaged, " + counts[1] + " left their clubs, " + signed + " signed, " + g.getFreeAgents().size()
                + " free agents");
        settledLetters(g, mine, settled, summary, next, day, retired);
    }

    /**
     * FIX-CAL-COUNTRY: the rollover of clubs whose country's engagements run on another calendar than the career's
     * (an Irish club's 30 April in an Argentine career): their men settled and their squads filled as at the career's
     * rollover, on their own season's dates. The world's yearly business (ageing, stature, season tickets) stays with
     * the career's rollover.
     */
    void settleOwnCalendar(SaveGame g, List<Club> clubs, int season, LocalDateTime now) {
        if (g == null || clubs.isEmpty()) {
            return;
        }
        Club first = clubs.get(0);
        int next = season + 1;
        LocalDateTime start = ContractCalendar.nextSeasonStart(first, season);
        LocalDate day = now != null ? now.toLocalDate() : start.toLocalDate();
        Club mine = g.getCurrentClub();
        Summary summary = new Summary();
        List<Club> settled = new ArrayList<>();
        java.util.Map<Player, Club> releasedBy = new IdentityHashMap<>();
        int[] counts = settleClubs(g, clubs, season, now, day, mine, summary, settled, releasedBy);
        int signed = fillSquads(g, toFill(clubs, settled), next, start, day, mine, summary, releasedBy);
        standingSheets(settled);
        Log.info(Log.ENGINE_GAME, "ContractManager", "Rollover of " + ContractCalendar.countryOf(first) + " clubs to "
                + ContractCalendar.seasonName(first, next) + ": " + counts[0] + " re-engaged, " + counts[1]
                + " left their clubs, " + signed + " signed");
        settledLetters(g, mine, settled, summary, next, day, List.of());
    }

    /**
     * FIX-FULLSEASON (D31): the clubs the rollover fills: those it settled, then (in game order) every other club with
     * engagements, whose men were all engaged for the coming season already (a club that entered at the 1 April
     * handover, CLUB-ARRIVALS: Darwen, engaged by the band of a non-league club, then voted into the League on 28
     * April, kept its twelve men under the League's minimum of sixteen). Hand-built clubs without engagements are
     * left alone, as before.
     */
    static List<Club> toFill(List<Club> clubs, List<Club> settled) {
        List<Club> out = new ArrayList<>(settled);
        Set<Club> in = Collections.newSetFromMap(new IdentityHashMap<>());
        in.addAll(settled);
        for (Club club : clubs) {
            if (!in.contains(club) && club.getPlayerContracts() != null && !club.getPlayerContracts().isEmpty()) {
                out.add(club);
                in.add(club);
            }
        }
        return out;
    }

    /** G-01: a standing team sheet keeps no man who left (his place, and the captaincy if his, are emptied) */
    private static void standingSheets(List<Club> settled) {
        for (Club club : settled) {
            if (club.getTeamSheet() != null) {
                TeamSheets.standing(club);
            }
        }
    }

    /**
     * Settles the clubs' engagements of {@code season} (the retained list decided, the men renewed or let go), in
     * the given order; a club with none ending is left alone.
     *
     * @return the men re-engaged and the men who left
     */
    private int[] settleClubs(SaveGame g, List<Club> clubs, int season, LocalDateTime now, LocalDate day, Club mine,
            Summary summary, List<Club> settled, java.util.Map<Player, Club> releasedBy) {
        int next = season + 1;
        int stayed = 0;
        int left = 0;
        for (Club club : clubs) {
            boolean managed = mine != null && mine.getId() != null && mine.getId().equals(club.getId());
            List<PlayerContract> ending = endingOf(club, season);
            // TRF-04: a man with seasons left stays on his terms into the next season (every club alike, D31)
            stayed += carryOn(club, season);
            if (ending.isEmpty()) {
                continue;
            }
            LocalDateTime start = ContractCalendar.nextSeasonStart(club, season);
            settled.add(club);
            // MGR-07b: the man appointed over the player holds the list: he settles it as an AI club's top post does
            boolean overHim = managed && com.rndmodgames.futtoboru.engine.club.ClubPowers.overThePlayer(g, club,
                    com.rndmodgames.futtoboru.engine.club.ClubPowers.RETAINED_LIST);
            if (!managed || overHim) {
                for (PlayerContract c : ending) {
                    c.clearRetainedList(); // a manager who left the club (or holds no list): his marks no longer count
                }
            }
            // MGR-05: where the top post holds the retained list, the committee does not settle it: his list stands
            boolean ownList = managed && !overHim && com.rndmodgames.futtoboru.engine.club.ClubPowers.topPostDecides(g,
                    club, com.rndmodgames.futtoboru.engine.club.ClubPowers.RETAINED_LIST);
            // RET-02e: the men the secretary left undecided are the committee's to settle (named so in the summary)
            Set<PlayerContract> byCommittee = Collections.newSetFromMap(new IdentityHashMap<>());
            for (PlayerContract c : ending) {
                if (c.getRetain() == null && !ownList && !overHim) {
                    byCommittee.add(c);
                }
            }
            // RET-02g: the advice on the list as the secretary left it, for the committee's memory (no draws)
            List<RetainedAdvice.Advice> advice = null;
            if (managed && ownList) {
                // MGR-05: no committee vote; the men he left undecided follow his own trainer's advice
                advice = RetainedAdvice.forClub(g, random(), club, season, day);
                FollowAdvice.apply(advice, true, bandOf(club, next), day);
            } else if (managed && !overHim) {
                advice = RetainedAdvice.forClub(g, random(), club, season, day);
                committeeDecides(club, ending, season, day);
            } else {
                // RET-02g: an AI club decides through the same advice (trainer or committee by confidence); MGR-07b:
                // so does the man appointed over the player (his own club's men are not "elsewhere" in his letter)
                AiRetainedList.Decision decision = AiRetainedList.decide(g, random(), club, ending, season, day);
                for (AiRetainedList.Choice choice : overHim ? List.<AiRetainedList.Choice>of() : decision.letGo()) {
                    summary.elsewhere.add(choice);
                    summary.elsewhereClub.put(choice, club.getName());
                }
            }
            // TRF-05: after Eastham the same rule binds every club (D31): terms no worse, an AI club lists young men
            boolean eastham = Eastham.atRollover(g, club, season);
            if (eastham) {
                if (!managed || overHim) {
                    Eastham.aiLists(club, ending, day);
                }
                for (PlayerContract c : ending) {
                    if (c.getRetain() == PlayerContract.Retain.RETAINED && !c.isTransferListed()) {
                        Eastham.floor(c);
                    }
                }
            }

            ContractBand band = bandOf(club, next);
            ContractBand askBand = StartingTerms.meansBand(g, club, band, next, day); // ARG68-09
            for (PlayerContract c : ending) {
                Player p = playerOf(club, c);
                if (p == null) {
                    club.getPlayerContracts().remove(c);
                    continue;
                }
                boolean listed = eastham && c.isTransferListed() && !c.isAmateur();
                if (c.getRetain() == PlayerContract.Retain.RETAINED && c.getAnswer() == null && !listed) {
                    if (c.getOfferSentDate() == null) {
                        c.setOffers(c.getOffers() + 1);
                    }
                    answer(club, p, c, season, day);
                }
                // ARGD-07: under a statute (Ley 20.160) an engagement not registered by its day leaves him libre
                boolean libre = !listed && Libre.libre(club, c, season, day);
                boolean held = (heldByRetain(g, club, c, season) && !libre) || listed; // TRF-05: a listed man is held
                dressingRoom(g, club, p, c, askBand, day, byCommittee.contains(c));
                if (c.getRetain() == PlayerContract.Retain.RETAINED && !libre
                        && (c.getAnswer() == PlayerContract.Answer.ACCEPTED || held)) {
                    PlayerContract renewed = renew(c, band, next, start, ContractCalendar.seasonEnd(club, next));
                    // TRF-04: renewed for the seasons offered (the era's term for an AI club's man, D31)
                    EngagementTerm.apply(renewed, EngagementTerm.offered(c, club, p, start.toLocalDate()));
                    club.getPlayerContracts().set(club.getPlayerContracts().indexOf(c), renewed);
                    stayed++;
                    boolean appeals = listed && Eastham.afterListedRenewal(renewed, c, season, start, random());
                    // ARGD-07: a man held by the registered offer may go to a rival paying the statute's compensation
                    boolean statute = held && !listed && c.getAnswer() == PlayerContract.Answer.DECLINED
                            && Libre.afterHeldRenewal(club, renewed, start.toLocalDate());
                    if (managed && statute) {
                        summary.stayed.add(LanguageModLoader.format("argd07_held_compensation_line", name(p),
                                com.rndmodgames.futtoboru.engine.recruitment.Signings
                                        .money(renewed.getTribunalFeePence())));
                    } else if (managed && listed) { // TRF-05: the close-season letter says he is listed, and his appeal
                        summary.stayed.add(LanguageModLoader.format(appeals ? "trf05_listed_appeal_line"
                                : "trf05_listed_line", name(p), com.rndmodgames.futtoboru.engine.recruitment.Signings
                                        .money(renewed.getListedFeePence()),
                                appeals ? formatDate(renewed.getAppealHearing().toLocalDate()) : ""));
                    } else if (managed) {
                        summary.stayed.add(held ? LanguageModLoader.format("fee_held_line", name(p))
                                : settledLine(name(p), c, byCommittee.contains(c)));
                    }
                } else {
                    leave(g, club, p, c);
                    releasedBy.put(p, club);
                    left++;
                    if (managed) {
                        summary.left.add(settledLine(name(p), c, byCommittee.contains(c)));
                    }
                }
            }
            if (advice != null) {
                // RET-02g: a decision against the advice that turned out badly is remembered
                RetainedMemory.atRollover(club.getCommittee(), advice, byCommittee, now != null ? now : start,
                        ContractCalendar.retainedListOpens(club, next).atStartOfDay());
            }
            // the season's money starts again from nothing (the Finances screen's "this season")
            club.setSeasonIncome(BigDecimal.ZERO);
            club.setSeasonExpenditure(BigDecimal.ZERO);
            club.setSeasonPrizeIncome(BigDecimal.ZERO);
        }
        return new int[] {stayed, left};
    }

    /** The manager's letters of a rollover: the signing proposal and, when his club settled, the close season's. */
    private void settledLetters(SaveGame g, Club mine, List<Club> settled, Summary summary, int next, LocalDate day,
            List<String> retired) {
        com.rndmodgames.futtoboru.data.SigningProposal proposal = g.getProposedSignings();
        if (mine != null && proposal != null && proposal.getReplyBy() == null) {
            proposal.setReplyBy(day.plusDays(PROPOSAL_REPLY_DAYS).atTime(23, 59, 59)); // BUG-12
            letter(mine, MESSAGE_SIGNING_PROPOSAL, LanguageModLoader.format("contracts_proposal_title",
                    ContractCalendar.seasonName(mine, next)), LanguageModLoader.format("contracts_proposal_body",
                    formatDate(proposal.getReplyBy().toLocalDate()), lines(proposal.getLines(), ""))
                    + "\n\n" + shortOfMenLine(g, mine, proposal.getSeason()), // MEANS-01: why it may sign them
                    GameScreenId.SIGNING_PROPOSAL, proposal.getReplyBy().toLocalDate());
        }
        if (mine != null && containsSame(settled, mine)) {
            // RET-02e: the settled summary of the retained list shows the same lines as the letter until next April
            com.rndmodgames.futtoboru.data.RetainedSettlement record =
                    new com.rndmodgames.futtoboru.data.RetainedSettlement(mine.getId(), next);
            record.getStayed().addAll(summary.stayed);
            record.getLeft().addAll(summary.left);
            g.setRetainedSettlement(record);
            String none = LanguageModLoader.getValue("contracts_summary_none");
            letter(mine, MESSAGE_CLOSE_SEASON,
                    LanguageModLoader.format("contracts_close_season_title", ContractCalendar.seasonName(mine, next)),
                    LanguageModLoader.format("contracts_close_season_body", ContractCalendar.seasonName(mine, next),
                            lines(summary.stayed, none), lines(summary.left, none), lines(summary.signed, none),
                            lines(notRetainedElsewhere(g, mine, summary), none), lines(retired, none)),
                    true);
        }
    }

    /**
     * CAREER-08: how the secretary dealt with this man at the list, in his men's eyes (the same for an AI club's
     * secretary, D31): a man the committee settled is never held against him.
     */
    private static void dressingRoom(SaveGame g, Club club, Player p, PlayerContract c, ContractBand band,
            LocalDate day, boolean byCommittee) {
        if (byCommittee || c.getRetain() == null) {
            return;
        }
        boolean retained = c.getRetain() == PlayerContract.Retain.RETAINED;
        BigDecimal asking = StartingTerms.askNear(club, p, band, day);
        boolean fair = asking.signum() <= 0 || (c.getOfferedWage() != null && c.getOfferedWage().compareTo(asking) >= 0);
        boolean regular = false;
        if (!retained) {
            RetainedAdvice.TrainerFacts f = RetainedAdvice.trainerFacts(club, p, day);
            regular = f.clubMatches() >= com.rndmodgames.futtoboru.engine.career.DressingRoom.REGULAR_MIN_MATCHES
                    && f.picked() >= f.clubMatches() * com.rndmodgames.futtoboru.engine.career.DressingRoom.REGULAR_SHARE;
        }
        com.rndmodgames.futtoboru.engine.career.DressingRoom.retained(com.rndmodgames.futtoboru.engine.recruitment.StaffRoles.topPostOf(g, club), retained, fair,
                c.getAnswer() == PlayerContract.Answer.ACCEPTED, regular, day);
    }

    /**
     * RET-02g: the close-season letter's "Not retained elsewhere": the men other clubs let go that the player's club
     * rates best among those still free (its judges' estimates, SCT-03; ties by id), at most {@link #NOTABLE_ELSEWHERE}, each with the
     * reason the voice his club followed gave.
     */
    private List<String> notRetainedElsewhere(SaveGame g, Club mine, Summary summary) {
        List<AiRetainedList.Choice> men = new ArrayList<>();
        for (AiRetainedList.Choice c : summary.elsewhere) {
            if (containsSame(g.getFreeAgents(), c.advice().player())) {
                men.add(c); // still free once the clubs have signed theirs
            }
        }
        ClubJudges judges = ClubJudges.of(g, mine, random());
        men.sort(Comparator.comparingDouble((AiRetainedList.Choice c) -> -judges.clubAbility(c.advice().player()))
                .thenComparing(c -> idOf(c.advice().player()), Comparator.nullsLast(Comparator.naturalOrder())));
        List<String> out = new ArrayList<>();
        for (AiRetainedList.Choice c : men.subList(0, Math.min(NOTABLE_ELSEWHERE, men.size()))) {
            Player p = c.advice().player();
            out.add(AdviceWords.elsewhere(name(p),
                    p.getPosition() != null ? LanguageModLoader.getValue(p.getPosition().labelKey()) : "",
                    summary.elsewhereClub.get(c), c));
        }
        return out;
    }

    /**
     * TRF-04: the club's engagements of {@code season} with seasons left move on to the next season on their terms.
     *
     * @return how many
     */
    static int carryOn(Club club, int season) {
        int n = 0;
        LocalDateTime start = null;
        LocalDateTime end = null;
        for (PlayerContract c : club.getPlayerContracts()) {
            if (EngagementTerm.runsOn(c, season)) {
                if (start == null) {
                    start = ContractCalendar.nextSeasonStart(club, season);
                    end = ContractCalendar.seasonEnd(club, season + 1);
                }
                EngagementTerm.carryOn(c, season + 1, start, end);
                n++;
            }
        }
        return n;
    }

    /**
     * The club's engagements that end with {@code season} (those of that season, or undated ones ending before the
     * next season starts), in player id order: the men the retained list and the 1 May rollover are about. TRF-04: a
     * multi-season engagement with seasons left is not ending.
     */
    public static List<PlayerContract> endingOf(Club club, int season) {
        List<PlayerContract> ending = new ArrayList<>();
        if (club == null) {
            return ending;
        }
        LocalDateTime start = ContractCalendar.nextSeasonStart(club, season);
        for (PlayerContract c : club.getPlayerContracts()) {
            if (c != null && ((Integer.valueOf(season).equals(c.getSeason()) && c.endsWith(season)) // TRF-04
                    || (c.getSeason() == null && c.getEndDate() != null && c.getEndDate().isBefore(start)))) {
                ending.add(c);
            }
        }
        ending.sort(Comparator.comparing(PlayerContract::getPlayerId, Comparator.nullsLast(Comparator.naturalOrder())));
        return ending;
    }

    /**
     * A committee's retained list for the men the secretary has not decided (the player's club): {@link CommitteeView}
     * (RET-02b), the same view the committee's advice on the retained list shows, applied to the undecided men.
     */
    void committeeDecides(Club club, List<PlayerContract> ending, int season, LocalDate day) {
        CommitteeView view = CommitteeView.of(game(), random(), club, ending, season, day);
        for (CommitteeView.Choice choice : view.choices()) {
            if (!choice.undecided()) {
                continue; // the manager decided him
            }
            PlayerContract c = choice.contract();
            if (!choice.keep()) {
                c.setRetain(PlayerContract.Retain.NOT_RETAINED);
                continue;
            }
            c.setRetain(PlayerContract.Retain.RETAINED);
            c.setOfferedWage(choice.wage());
            c.setOfferedSummerWage(choice.summer());
        }
    }

    /**
     * FIX-LINDEBT2 (D31): a professional retained with no wage offered was kept on expenses only (the committee's
     * books carried no wage, {@link StartingTerms#booksBare}): his renewal is an amateur engagement. A wage cut never
     * offers less than the least wage, so no other offer is nothing.
     */
    static boolean keptOnExpenses(PlayerContract old) {
        return old != null && !old.isAmateur() && old.getRetain() == PlayerContract.Retain.RETAINED
                && old.getOfferedWage() != null && old.getOfferedWage().signum() == 0;
    }

    /** The accepted terms as a new one-season engagement (same man, club and type). */
    PlayerContract renew(PlayerContract old, ContractBand band, int season, LocalDateTime start) {
        return renew(old, band, season, start, ContractCalendar.seasonEnd(season));
    }

    /** FIX-CAL-COUNTRY: the same, ending on the club's country's season end */
    PlayerContract renew(PlayerContract old, ContractBand band, int season, LocalDateTime start, LocalDateTime end) {
        PlayerContract c = new PlayerContract();
        c.setId(game().getIdAllocator().nextId());
        c.setPlayerId(old.getPlayerId());
        c.setClubId(old.getClubId());
        c.setContractType(old.getContractType());
        c.setSeason(season);
        c.setStartDate(start);
        c.setEndDate(end);
        c.setContractLengthMonths(12);
        if (keptOnExpenses(old)) {
            c.setContractType(ContractType.AMATEUR); // FIX-LINDEBT2: kept on expenses only, an amateur now
        }
        if (c.isAmateur()) {
            c.setWeeklyWage(BigDecimal.ZERO);
            c.setSummerWage(BigDecimal.ZERO);
            c.setWeeklyExpenses(band.getAmateurExpenses());
        } else {
            // RULE-WAGE: a League club's renewal is cut to the maximum wage of the new season (every club, D31)
            BigDecimal cap = WageCap.forStanding(band != null ? band.getStanding() : null, season);
            c.setWeeklyWage(WageCap.clamp(old.getOfferedWage() != null ? old.getOfferedWage() : old.getWeeklyWage(), cap));
            c.setSummerWage(WageCap.clamp(old.getOfferedSummerWage() != null ? old.getOfferedSummerWage() : BigDecimal.ZERO,
                    cap));
        }
        c.setIsActive(true);
        return c;
    }

    /**
     * RULE-FEE (retain and transfer, from the rollover of May 1894): a League club's professional it retained who
     * refused its terms is held, not freed: he cannot join another League club without its consent to a fee, so he
     * signs the terms offered (placeholder, D30: ACT-01 sources no detail; leaving League football is not modelled).
     * Every club alike (D31). Never before 1893-94.
     */
    public static boolean heldByRetain(SaveGame g, Club club, PlayerContract c, int season) {
        return c.getRetain() == PlayerContract.Retain.RETAINED && c.getAnswer() == PlayerContract.Answer.DECLINED
                && !c.isAmateur() && retainsAtRollover(g, club, season);
    }

    /** RULE-FEE: true when {@code club} holds the men it retains at the rollover closing {@code season} (a League club, from 1893-94) */
    public static boolean retainsAtRollover(SaveGame g, Club club, int season) {
        return com.rndmodgames.futtoboru.engine.recruitment.TransferFees.holdsAtRollover(g, club, season) && g != null
                && club != null && ContractBand.LEAGUE.equals(leagueStanding(g, club, season + 1, true));
    }

    /** ARG-PLAY-3 (D71 Q4): true when the club's body is strictly amateur at the rollover closing {@code season} */
    static boolean amateurRollover(SaveGame g, Club club, int season) {
        return com.rndmodgames.futtoboru.engine.era.Amateurism.strict(g, club,
                ContractCalendar.seasonEnd(club, season).toLocalDate().plusDays(1));
    }

    /** He leaves the club: off its squad and its books, into the free-agent pool. */
    public static void leave(SaveGame g, Club club, Player p, PlayerContract c) {
        removeSame(club.getPlayers(), p);
        club.getPlayerContracts().remove(c);
        com.rndmodgames.futtoboru.engine.recruitment.Registrations.cancelPending(g, club, p); // none waits on a man gone
        if (p.getPerson() != null && club.getId() != null && club.getId().equals(p.getPerson().getCurrentClubId())) {
            p.getPerson().setCurrentClubId(null);
        }
        if (p.getPerson() != null) {
            p.getPerson().setPreviousClubId(club.getId()); // R-05: the May "not retained" lists name his late club
        }
        if (!containsSame(g.getFreeAgents(), p)) {
            g.getFreeAgents().add(p);
        }
    }

    /**
     * Every club short of men signs them: while it has fewer than its band's minimum or cannot field its shape, the
     * best free agent of the line it lacks (any line when it only lacks numbers), else a local man.
     *
     * @return how many men were signed
     */
    int fillSquads(SaveGame g, List<Club> clubs, int season, LocalDateTime start, LocalDate day, Club mine,
            Summary summary, java.util.Map<Player, Club> releasedBy) {
        int signed = 0;
        Club proposing = null;
        Regens.Door door = Regens.Door.of(g); // RG-6: the local men may be regens, every club alike
        for (Club club : clubs) {
            if (mine != null && mine.getId() != null && mine.getId().equals(club.getId())) {
                proposing = club; // BUG-12: the player's club is asked, after the others have signed theirs
                continue;
            }
            ContractBand band = bandOf(club, season);
            int locals = 0;
            ClubJudges judges = ClubJudges.of(g, club, random());
            for (int guard = 0; guard < MAX_SIGNINGS && needsMen(g, club, band); guard++) {
                Position.Line line = shortLine(g, club);
                Player p = bestFreeAgent(g, line, club, releasedBy, judges, day);
                if (p != null) {
                    removeSame(g.getFreeAgents(), p);
                } else {
                    p = localMan(g, club, season, locals++, day, door, line);
                }
                sign(g, club, p, band, season, start, random());
                signed++;
            }
        }
        if (proposing != null) {
            propose(g, proposing, season, start, day, releasedBy);
        }
        return signed;
    }

    /**
     * FOUND-DIV3: a club that joins a league founded during the game without men in the data (a founder of a later
     * pack) signs them by the rule every club short of men follows at the rollover ({@link #fillSquads}): while it
     * has fewer than its band's minimum or cannot field its shape, the best free agent of the line it lacks, else a
     * local man, engaged for {@code season}. The player's club alike (it has no men to propose from). Seeded by
     * season, club and man.
     *
     * @return how many men were signed
     */
    public static int fillFoundingClub(SaveGame g, Club club, int season, LocalDate day, RandomSource root) {
        if (g == null || club == null || root == null) {
            return 0;
        }
        return fill(g, club, season, day, root, bandOf(g, club, season).getMinimumSquad()).size();
    }

    /**
     * FIX-SCOTREG (D31): a club left under eleven registered men, or without a side it can field in its shape, between
     * rollovers (a man lured away, retired, refused his registration, moved by the record) engages local men at once,
     * up to eleven, by the picks of {@link #fillFoundingClub}: the best free agent of the line it lacks, else a local
     * man answering its notice, on the club's terms (amateurs when its books are bare, FIX-LINDEBT2). The small Scottish
     * clubs lost men to England all through the ban and still fielded sides, recruiting in the town. Every club alike,
     * the player's too (the committee's signing, told in a letter by the caller). Not while the rollover is due (its
     * engagements ended and the new season's not begun: the rollover fills the squad by the band), and not a hand-built
     * club without engagements. Seeded by club and day.
     *
     * @return the men signed, none when the club has its eleven
     */
    public static List<Player> keepEleven(SaveGame g, Club club, LocalDate day, RandomSource root) {
        if (g == null || club == null || club.getId() == null || day == null || root == null
                || club.getPlayers() == null || club.getPlayerContracts() == null
                || club.getPlayerContracts().isEmpty() || hasEleven(g, club)) {
            return List.of();
        }
        com.rndmodgames.futtoboru.data.SigningProposal pending = g.getProposedSignings();
        if (pending != null && club.getId().equals(pending.getClub())) {
            return List.of(); // BUG-12: the committee's own proposal of men waits for the secretary's answer
        }
        int season = ContractCalendar.onCareerCalendar(club) && g.getContractsSeason() != null
                ? g.getContractsSeason() : ContractCalendar.seasonOf(club, day);
        if (day.isAfter(ContractCalendar.seasonEnd(club, season).toLocalDate())) {
            return List.of(); // the rollover is due: it fills the squad by the new season's band
        }
        return fill(g, club, season, day, root.fork("contracts:eleven:" + club.getId() + ":" + day),
                MidSeasonRelease.MIN_MEN);
    }

    /** FIX-SCOTREG: eleven registered men or more, and its shape the club can field from them (POS-b) */
    static boolean hasEleven(SaveGame g, Club club) {
        return club.getPlayers().size() >= MidSeasonRelease.MIN_MEN && ClubShape.canField(g, club);
    }

    /** The men a club signs while it has fewer than {@code minimum} or cannot field its shape (free agents, else locals) */
    private static List<Player> fill(SaveGame g, Club club, int season, LocalDate day, RandomSource root, int minimum) {
        ContractBand band = bandOf(g, club, season);
        LocalDateTime start = foundingStart(club, season, day);
        java.util.Map<Player, Club> none = new IdentityHashMap<>();
        ClubJudges judges = ClubJudges.of(g, club, root);
        List<Player> signed = new ArrayList<>();
        int locals = 0;
        Regens.Door door = null; // RG-6: made at the first local man (a club of free agents only never looks)
        boolean tookFree = false;
        for (int guard = 0; guard < MAX_SIGNINGS && (club.getPlayers().size() < minimum
                || !ClubShape.canField(g, club)); guard++) {
            Position.Line line = shortLine(g, club);
            Player p = bestFreeAgent(g, line, club, none, judges, day);
            if (p != null) {
                removeSame(g.getFreeAgents(), p);
                tookFree = true;
            } else {
                if (locals == 0) {
                    door = Regens.Door.of(g);
                }
                p = localMan(g, club, season, locals++, day, root, door, line);
            }
            sign(g, club, p, band, season, start, root);
            // FIX-LINDEBT3 (D31): engaged, he leaves every club's shortlist at once: keepEleven signs after the day's
            // prune, and a listed free agent stayed listed while in a squad until the next morning
            Long signedId = idOf(p);
            if (signedId != null && g.getShortlist() != null) {
                g.getShortlist().removeIf(e -> signedId.equals(e.getPlayer()));
            }
            signed.add(p);
        }
        if (tookFree) {
            // FIX-SHORTLIST-ELEVEN (D31): keepEleven runs after the day's shortlist prune; a free agent it engages
            // must leave every club's list now (a not-retained man listed today stayed listed while in a squad)
            com.rndmodgames.futtoboru.engine.recruitment.Shortlists.prune(g);
        }
        return signed;
    }

    /**
     * FIX-FULLSEASON (D31): a club that joins a league in the close season after the 1 May rollover (a founder of
     * the Football Alliance, a club voted in after the rollover stopped waiting for the vote) kept the squad of the
     * band it had then (a non-league club's twelve men); it now signs the men its new band needs by the rule every
     * short club follows ({@link #fillFoundingClub}), the player's club alike. A club that joins before the rollover
     * (at the vote it waits for) is filled by the rollover by its new band, so nothing is signed here. Seeded under
     * {@code contracts:join} (the rollover's own local men keep their streams).
     *
     * @return how many men were signed
     */
    public static int topUpJoiningClub(SaveGame g, Club club, LocalDate day, RandomSource root) {
        if (g == null || club == null || club.getId() == null || day == null || root == null
                || g.getContractsSeason() == null || club.getPlayerContracts() == null
                || club.getPlayerContracts().isEmpty() || !ContractCalendar.onCareerCalendar(club)) {
            return 0; // a hand-built club without engagements, or a club on another calendar (its own rollover)
        }
        int season = g.getContractsSeason();
        if (!day.isBefore(SeasonWindow.leagueMonthsStart(season))) {
            return 0; // the season's football has begun: its next rollover fills the squad by the new band
        }
        return fillFoundingClub(g, club, season, day, root.fork("contracts:join"));
    }

    /** The first day of a founding club's engagements for {@code season}: 1 May, or {@code day} when it is earlier. */
    private static LocalDateTime foundingStart(Club club, int season, LocalDate day) {
        LocalDateTime start = ContractCalendar.nextSeasonStart(club, season - 1);
        if (day != null && day.atStartOfDay().isBefore(start)) {
            // CARRY-90: founded before its first season (the Irish League, 14 March 1890) its men are in the squad from
            // today, so their engagement runs from today to the end of that season, as the founders the data lists
            // (DatabaseLoader.loadLaterClubs) - not from 1 May, which left them in the squad with no engagement
            start = day.atStartOfDay();
        }
        return start;
    }

    /**
     * CLUB-ARRIVALS: a club that enters a running career (a later pack's club, on its founding day) engages the men
     * its pack lists, each on his asking terms by the club's band (as any club signs), then signs the rest it needs
     * by {@link #fillFoundingClub} (free agents, else generated local men). Seeded by season, club and man.
     *
     * @return how many men were engaged in all
     */
    public static int engageArrivingClub(SaveGame g, Club club, List<Player> men, int season, LocalDate day,
            RandomSource root) {
        if (g == null || club == null || root == null) {
            return 0;
        }
        int engaged = 0;
        if (men != null && !men.isEmpty()) {
            ContractBand band = bandOf(g, club, season);
            LocalDateTime start = foundingStart(club, season, day);
            for (Player p : men) {
                sign(g, club, p, band, season, start, root);
                engaged++;
            }
        }
        return engaged + fillFoundingClub(g, club, season, day, root);
    }

    /**
     * BUG-12: the men the committee would sign for the player's club, picked as it picks for any club but not signed:
     * they stay in the free-agent pool, held by {@link SaveGame#getProposedSignings()} until the player answers.
     */
    private void propose(SaveGame g, Club club, int season, LocalDateTime start, LocalDate day,
            java.util.Map<Player, Club> releasedBy) {
        ContractBand band = bandOf(club, season);
        List<Player> men = new ArrayList<>();
        List<String> lines = new ArrayList<>();
        int locals = 0;
        ClubJudges judges = ClubJudges.of(g, club, random());
        Regens.Door door = Regens.Door.of(g); // RG-6: the player's club's local men may be regens as the others' (D31)
        for (int guard = 0; guard < MAX_SIGNINGS && needsMenToTarget(g, club, band); guard++) {
            Position.Line line = shortLine(g, club);
            Player p = bestFreeAgent(g, line, club, releasedBy, judges, day);
            if (p != null) {
                removeSame(g.getFreeAgents(), p);
            } else {
                p = localMan(g, club, season, locals++, day, door, line);
            }
            sign(g, club, p, band, season, start, random()); // tried on, so the next man fills what is still missing
            men.add(p);
            lines.add(LanguageModLoader.format("contracts_summary_signed", name(p),
                    p.getPosition() != null ? LanguageModLoader.getValue(p.getPosition().labelKey()) : "",
                    terms(club.getContractForPlayer(idOf(p)))));
        }
        if (men.isEmpty()) {
            return;
        }
        com.rndmodgames.futtoboru.data.SigningProposal proposal = new com.rndmodgames.futtoboru.data.SigningProposal();
        proposal.setClub(club.getId());
        proposal.setSeason(season);
        for (Player p : men) {
            club.getPlayerContracts().remove(club.getContractForPlayer(idOf(p)));
            removeSame(club.getPlayers(), p);
            if (p.getPerson() != null) {
                p.getPerson().setCurrentClubId(null);
            }
            if (!containsSame(g.getFreeAgents(), p)) {
                g.getFreeAgents().add(p);
            }
            proposal.getPlayers().add(idOf(p));
        }
        proposal.getLines().addAll(lines);
        g.setProposedSignings(proposal);
    }

    /**
     * BUG-12: answers the committee's proposal: signs every proposed man not in {@code struck} (null: none struck) who
     * is still a free agent. {@code byCommittee}: the player did not answer in time, so a letter says who was signed.
     *
     * @return how many men were signed
     */
    public int answerProposal(java.util.Collection<Long> struck, boolean byCommittee) {
        SaveGame g = game();
        List<String> done = signProposed(g, struck, random());
        Club club = g != null ? g.getCurrentClub() : null;
        if (byCommittee && club != null && !done.isEmpty()) {
            letter(club, MESSAGE_SIGNING_DONE, LanguageModLoader.getValue("contracts_proposal_lapsed_title"),
                    LanguageModLoader.format("contracts_proposal_lapsed_body", lines(done, "")), false);
        }
        return done.size();
    }

    /**
     * DELEG-EXT: the signing core of {@link #answerProposal}, static so a delegate's chooser can engage the committee's
     * proposed men off the one path (D31). Signs every proposed man not in {@code struck} (null: none) who is still a
     * free agent, clears the proposal, and returns the line of each man signed (for the follow-up letter, if any). No
     * new draw: {@link #sign} forks {@code root} by season, club and man.
     *
     * @return one summary line per man actually signed (empty when none)
     */
    public static List<String> signProposed(SaveGame g, java.util.Collection<Long> struck, RandomSource root) {
        com.rndmodgames.futtoboru.data.SigningProposal proposal = g != null ? g.getProposedSignings() : null;
        List<String> done = new ArrayList<>();
        if (proposal == null) {
            return done;
        }
        g.setProposedSignings(null);
        Club club = g.getCurrentClub();
        if (club == null || club.getId() == null || !club.getId().equals(proposal.getClub())) {
            return done; // he left the club: the men stay in the pool
        }
        ContractBand band = bandOf(g, club, proposal.getSeason());
        LocalDateTime start = ContractCalendar.nextSeasonStart(club, proposal.getSeason() - 1);
        for (int i = 0; i < proposal.getPlayers().size(); i++) {
            Long id = proposal.getPlayers().get(i);
            if (struck != null && struck.contains(id)) {
                continue;
            }
            Player p = null;
            for (Player f : g.getFreeAgents()) {
                if (f != null && id.equals(idOf(f))) {
                    p = f;
                    break;
                }
            }
            if (p == null) {
                continue; // another club engaged him meanwhile
            }
            LocalDate today = g.getGameDate() != null ? g.getGameDate().toLocalDate() : start.toLocalDate();
            if (com.rndmodgames.futtoboru.engine.recruitment.Registrations.heldByRegistration(g, p, club, today)) {
                continue; // FIX-REG-GAP (D31): registered elsewhere since the proposal, he moves only with consent
            }
            removeSame(g.getFreeAgents(), p);
            sign(g, club, p, band, proposal.getSeason(), start, root);
            done.add(i < proposal.getLines().size() ? proposal.getLines().get(i) : name(p));
        }
        return done;
    }

    /**
     * DELEG-EXT: the men of a club's pending signing proposal the club can afford within its means and the era wage cap
     * (the band's season maximum), cheapest-first; the rest are returned as the set to strike. Deterministic: it reads
     * means, the running wage bill and each man's asking wage, no draw. Used by the contract delegate's chooser so the
     * committee answers a {@code SIGNING_PROPOSAL} by rule (D31).
     *
     * @return the player ids to strike (not sign); empty when the whole proposal fits
     */
    public static java.util.Set<Long> unaffordable(SaveGame g, Club club,
            com.rndmodgames.futtoboru.data.SigningProposal proposal, LocalDate day) {
        java.util.Set<Long> struck = new java.util.LinkedHashSet<>();
        if (g == null || club == null || proposal == null || proposal.getPlayers().isEmpty()) {
            return struck;
        }
        ContractBand band = bandOf(g, club, proposal.getSeason());
        BigDecimal cap = band != null ? band.getSeasonWageMax() : null;
        BigDecimal means = StartingTerms.engagingMeans(g, club, proposal.getSeason(), day);
        BigDecimal room = means != null ? means.subtract(ContractTerms.wageBill(club, false)) : null;
        // weigh the men cheapest-first (stable by id on a tie) so the club keeps as many as it can afford
        List<Player> men = new ArrayList<>();
        java.util.Map<Long, BigDecimal> wage = new java.util.HashMap<>();
        for (Long id : proposal.getPlayers()) {
            Player p = freeAgentById(g, id);
            if (p == null) {
                continue;
            }
            BigDecimal w = ContractTerms.askingWage(p, band, day);
            if (cap != null && w != null && w.compareTo(cap) > 0) {
                w = cap; // within the era wage cap: never offered above the band's season maximum
            }
            men.add(p);
            wage.put(id, w != null ? w : BigDecimal.ZERO);
        }
        men.sort(java.util.Comparator.comparing((Player p) -> wage.get(idOf(p)))
                .thenComparing(ContractManager::idOf));
        // MEANS-01 rule 1: a club short of men signs the cheapest up to its band's minimum whatever its means, the
        // wages carried on the overdraft facility
        int letShort = WageRelief.menShort(g, club, band);
        for (Player p : men) {
            BigDecimal w = wage.get(idOf(p));
            if (letShort > 0) {
                letShort--;
                if (room != null) {
                    room = room.subtract(w);
                }
                continue;
            }
            if (room == null) {
                continue; // an amateur club with no means engages them all as amateurs (sign handles the terms)
            }
            if (ContractBand.shillings(room) < ContractBand.shillings(w)) {
                struck.add(idOf(p)); // the club cannot carry his wage this season
            } else {
                room = room.subtract(w);
            }
        }
        return struck;
    }

    private static Player freeAgentById(SaveGame g, Long id) {
        if (id == null || g.getFreeAgents() == null) {
            return null;
        }
        for (Player f : g.getFreeAgents()) {
            if (f != null && id.equals(idOf(f))) {
                return f;
            }
        }
        return null;
    }

    /**
     * MEANS-01: the why line of a short club's proposal: "Short of men: the committee lets you sign up to N, the wages
     * carried on the bank's overdraft."
     */
    public static String shortOfMenLine(SaveGame g, Club club, int season) {
        return LanguageModLoader.format("means_short_of_men",
                com.rndmodgames.localization.GameFormat.integer(bandOf(g, club, season).getMinimumSquad()));
    }

    /** JUJ-03: men the committee tops a squad up to beyond the band's minimum (as the AI clubs' own target; placeholder, D30) */
    public static final int FILL_OVER_MINIMUM = 2;

    /**
     * JUJ-03 (D31): the player's committee fills to what the AI clubs aim at (the minimum squad plus
     * {@link #FILL_OVER_MINIMUM}, at most the band's squad size), so an ignored retained list does not leave the
     * squad at the bare minimum.
     */
    static boolean needsMenToTarget(SaveGame g, Club club, ContractBand band) {
        int target = Math.max(band.getMinimumSquad(), Math.min(band.getSquadSize(),
                band.getMinimumSquad() + FILL_OVER_MINIMUM));
        return club.getPlayers().size() < target || !ClubShape.canField(g, club);
    }

    static boolean needsMen(SaveGame g, Club club, ContractBand band) {
        return club.getPlayers().size() < band.getMinimumSquad() || !ClubShape.canField(g, club);
    }

    /**
     * POS-b (D31): the first line of the club's shape (its sheet's, else the era's: {@link ClubShape}) its squad cannot
     * fill (goal, backs, halves, forwards), or null; a 2-3-5 needs 1 / 2 / 3 / 5, a 4-2-4 1 / 4 / 2 / 4
     */
    static Position.Line shortLine(SaveGame g, Club club) {
        return ClubShape.shortLine(ClubShape.of(g, club), club.getPlayers());
    }

    /**
     * The best free agent (by the club's judges' estimate of his ability, SCT-03; then id) of {@code line}, or of any
     * line when null; null when there is none
     */
    private static Player bestFreeAgent(SaveGame g, Position.Line line, Club club,
            java.util.Map<Player, Club> releasedBy, ClubJudges judges, LocalDate day) {
        Player best = null;
        for (Player p : g.getFreeAgents()) {
            if (p == null || p.getPerson() == null || releasedBy.get(p) == club || (line != null
                    && (p.getPosition() == null || p.getPosition().getLine() != line))) {
                continue;
            }
            if (com.rndmodgames.futtoboru.engine.recruitment.Registrations.heldByRegistration(g, p, club, day)) {
                continue; // FIX-REG-GAP (D31): registered with another club this season, he moves only with consent
            }
            // G-02: a fit man before one still out injured, then the best, then the lowest id
            boolean fit = Availability.isAvailable(p);
            boolean bestFit = best != null && Availability.isAvailable(best);
            if (best == null || (fit && !bestFit) || (fit == bestFit
                    && (judges.ability(p) > judges.ability(best)
                    || (judges.ability(p) == judges.ability(best) && idOf(p) < idOf(best))))) {
                best = p;
            }
        }
        return best;
    }

    /** A local man answering the club's advertisement: generated, 18-29, of the club's country, no position yet */
    private Player localMan(SaveGame g, Club club, int season, int n, LocalDate day, Regens.Door door,
            Position.Line need) {
        return localMan(g, club, season, n, day, random(), door, need);
    }

    /** RG-1b: the middle age of a local man (18-29), whose birth decade picks his names */
    private static final int LOCAL_MID_AGE = 24;
    /** the youngest local man and the span of his ages (18-29) */
    private static final int LOCAL_MIN_AGE = 18;
    private static final int LOCAL_AGE_SPAN = 12;

    /**
     * The same local man from the game's root random source (FOUND-DIV3: static, for a founding club). RG-6 (D75,
     * REGENS.md §4): with a regen door, a local man may be a regen (18-19, after a template of the club's country, one
     * fitting the line the club lacks likelier); every regen draw is on his {@code "regen"} fork, so a man who is not
     * one is drawn exactly as before. Every club alike, the player's too (D31).
     */
    static Player localMan(SaveGame g, Club club, int season, int n, LocalDate day, RandomSource root,
            Regens.Door door, Position.Line need) {
        RandomSource rng = root.fork("contracts:local:" + season + ":" + club.getId() + ":" + n);
        Country country = club.getCountry();
        if (country == null) {
            country = DatabaseLoader.getInstance().getCountryByDataId(CountryContext.economyDefault());
        }
        Regens.Pick regen = door == null || country == null ? null
                : door.roll(country.getDataId(), null, need == null ? null : pos -> Regens.onLine(pos, need), season,
                        LOCAL_MIN_AGE, LOCAL_MIN_AGE + LOCAL_AGE_SPAN - 1, rng);
        Person person = new Person();
        person.setId(g.getIdAllocator().nextId());
        // RG-1b: the club country's pool for a man of 18-29 (birth decade from the middle of the range; a regen's own)
        int nameAge = regen != null ? regen.age() : LOCAL_MID_AGE;
        String[] names = NameGenerator.generateName(country, day.getYear() - nameAge, rng.fork("name"));
        for (int i = 0; regen != null && i < Regens.NAME_REDRAWS && Regens.sameName(names[0], names[1],
                regen.template()); i++) {
            names = NameGenerator.generateName(country, day.getYear() - nameAge, regen.fork().fork("name:" + i));
        }
        person.setName(names[0]);
        person.setLastname(names[1]);
        person.setCountry(country);
        person.setCurrentCountry(country);
        int years = LOCAL_MIN_AGE + rng.nextInt(LOCAL_AGE_SPAN);
        int days = rng.nextInt(365);
        person.setBirthDate(day.minusYears(regen != null ? regen.age() : years).minusDays(days).atStartOfDay());
        Player player = new Player();
        player.setId(person.getId());
        player.setPerson(person);
        new PlayerAttributeGenerator().generatePlayerAttributes(player, person, day.atStartOfDay(),
                rng.fork("attributes"));
        if (regen != null) {
            Regens.become(player, regen, season, day.getYear()); // the template's shape, position, ceiling, label
        }
        return player;
    }

    /**
     * RG-17: an AI club engages a boy who turned 17 on the same path as any engagement (same band, same terms).
     *
     * @return false when its squad is already full (nothing changes)
     */
    public static boolean engageBoy(SaveGame g, Club club, Player p, int season, LocalDateTime start,
            RandomSource root) {
        ContractBand band = bandOf(g, club, season);
        if (band == null || club.getPlayers().size() >= band.getSquadSize()) {
            return false;
        }
        sign(g, club, p, band, season, start, root);
        return true;
    }

    /** Signs him for the season on his asking terms (a professional by the band's share, some with summer pay). */
    /**
     * DELEG-EXT: static so a delegate's chooser ({@code engine/inbox/InboxDelegate}) can engage a proposed man off the
     * one path, with the game's own seeded {@code root} (no new draw: the stream is named by season, club and man).
     */
    static void sign(SaveGame g, Club club, Player p, ContractBand band, int season, LocalDateTime start,
            RandomSource root) {
        com.rndmodgames.futtoboru.data.recruitment.Candidate known =
                com.rndmodgames.futtoboru.engine.recruitment.Perception.candidateOf(g, p);
        if (known != null) {
            g.getCandidates().remove(known); // SQD-01: a released man engaged by the committee leaves the pool too
        }
        RandomSource rng = root.fork("contracts:sign:" + season + ":" + club.getId() + ":" + idOf(p));
        boolean professional = band.getProfessionalShare() > 0
                && rng.nextDouble() < StartingTerms.proShareAtClub(club, band.getProfessionalShare());
        // FIX-DEBT (D31): what the ground and last year's books let the club pay; a club with no room left for even
        // the least wage engages him as an amateur (expenses only)
        LocalDate today = g.getGameDate() != null ? g.getGameDate().toLocalDate() : start.toLocalDate();
        // MEANS-01 rule 1: a club short of men engages him as a professional whatever its means, the wage carried on
        // the overdraft facility. FIX-SOAK4 (soak #136, 18 of 35 clubs in debt in 1890): at what is left of its means,
        // never below the least wage, not at his asking up to the band's maximum (Stoke's bill went from 59 to 885
        // pounds a season on an income of 590, Preston's, Derby's and Forest's alike)
        // FIX-LINDEBT2 (D31): not when last year's books carry no wage at all: the men it lacks come as amateurs
        boolean shortRelief = professional && WageRelief.menShort(g, club, band) > 0
                && !StartingTerms.booksBare(club, season, today);
        BigDecimal means = professional ? StartingTerms.engagingMeans(g, club, season, today) : null;
        BigDecimal room = means != null ? means.subtract(ContractTerms.wageBill(club, false)) : null;
        // ECO-11: the least wage in the club's own money
        int least = StartingTerms.minWageShillings(club);
        if (!shortRelief && room != null && ContractBand.shillings(room) < least) {
            professional = false;
        }
        PlayerContract c = new PlayerContract();
        c.setId(g.getIdAllocator().nextId());
        c.setPlayerId(idOf(p));
        c.setClubId(club.getId());
        c.setSeason(season);
        LocalDateTime now = g.getGameDate();
        c.setStartDate(now != null && now.isAfter(start) ? now : start);
        c.setEndDate(ContractCalendar.seasonEnd(club, season));
        c.setContractLengthMonths((int) Math.max(1, ChronoUnit.MONTHS.between(c.getStartDate(), c.getEndDate())));
        if (professional) {
            c.setContractType(ContractType.PROFESSIONAL);
            BigDecimal wage = ContractTerms.askingWage(p, band, start.toLocalDate());
            if (room != null) { // FIX-STOKE-2: what is left of the club's means, never below the least wage
                wage = ContractBand.ofShillings(Math.max(least,
                        Math.min(ContractBand.shillings(wage), ContractBand.shillings(room))));
            }
            if (shortRelief && band.getSeasonWageMax() != null && wage.compareTo(band.getSeasonWageMax()) > 0) {
                wage = band.getSeasonWageMax(); // MEANS-01: never above the band's season maximum
            }
            BigDecimal scaleTop = StartingTerms.payScaleTop(club); // JUJ-04: a new man asks what the club pays its best
            if (scaleTop != null && wage.compareTo(scaleTop) > 0) {
                wage = scaleTop;
            }
            c.setWeeklyWage(wage);
            c.setSummerWage(rng.nextDouble() < band.getSummerPayShare() ? ContractTerms.summerFor(wage, band)
                    : BigDecimal.ZERO);
        } else {
            c.setContractType(ContractType.AMATEUR);
            c.setWeeklyWage(BigDecimal.ZERO);
            c.setSummerWage(BigDecimal.ZERO);
            c.setWeeklyExpenses(band.getAmateurExpenses());
        }
        c.setIsActive(true);
        EngagementTerm.apply(c, club, p, c.getStartDate().toLocalDate()); // TRF-04: the era's term, every club
        // TRF-13: a free foreigner under a residency rule starts his clock on arrival (AI clubs alike, D31)
        com.rndmodgames.futtoboru.engine.recruitment.Residency.arrive(g, p, null, club, c.getStartDate().toLocalDate());
        // TRF-15: a strict amateur turning professional abroad is lost to his national side (AI clubs alike, D31)
        com.rndmodgames.futtoboru.engine.recruitment.StateFootball.turnedPro(p, club, professional,
                c.getStartDate().toLocalDate());
        club.getPlayers().add(p);
        club.addPlayerContract(c);
        com.rndmodgames.futtoboru.engine.injuries.InjuryManager.overOnJoining(p, now != null ? now : c.getStartDate());
        com.rndmodgames.futtoboru.engine.records.Career.manSigned(g, club);
        if (p.getPerson() != null) {
            p.getPerson().setCurrentClubId(club.getId());
        }
        PlayerProfessionAssigner.assignProfession(p, club, c.getContractType(), rng.fork("profession"));
        if (p.getPosition() == null) {
            PositionAssigner.fillMissing(club.getPlayers(), ClubShape.of(g, club)); // the slot the squad is shortest of
        }
    }

    // ------------------------------------------------------------------------------------------------ old saves

    /**
     * An engagement from a save made before G-04 has no season: it gets the season of its start (else of the game
     * date), the end on 30 April of the next year, no summer pay, and an amateur the band's expenses. The generated
     * wage stays.
     *
     * @return how many engagements were derived
     */
    public static int deriveOldContracts(SaveGame g) {
        int derived = 0;
        if (g == null) {
            return 0;
        }
        for (Club club : uniqueClubs(g)) {
            ContractBand band = null;
            for (PlayerContract c : club.getPlayerContracts()) {
                if (c == null || c.getSeason() != null) {
                    continue;
                }
                LocalDateTime from = c.getStartDate() != null ? c.getStartDate() : g.getGameDate();
                int season = from == null ? 1888 : ContractCalendar.onCareerCalendar(club) ? seasonOfDate(g, from)
                        : ContractCalendar.seasonOf(club, from.toLocalDate()); // FIX-CAL-COUNTRY
                c.setSeason(season);
                c.setEndDate(ContractCalendar.seasonEnd(club, season));
                if (c.getStartDate() != null) {
                    c.setContractLengthMonths((int) Math.max(1, ChronoUnit.MONTHS.between(c.getStartDate(), c.getEndDate())));
                }
                if (c.getSummerWage() == null) {
                    c.setSummerWage(BigDecimal.ZERO);
                }
                if (c.isAmateur() && c.getWeeklyExpenses().signum() == 0) {
                    if (band == null) {
                        band = bandOf(g, club, season);
                    }
                    c.setWeeklyExpenses(band.getAmateurExpenses());
                }
                derived++;
            }
        }
        if (derived > 0) {
            Log.info(Log.SYSTEM_INIT, "ContractManager", derived + " engagements of an older save derived (G-04)");
        }
        return derived;
    }

    // ---------------------------------------------------------------------------------------------- helpers

    /** @return true while a League of the main authority waits for its annual meeting (G-08) */
    static boolean votePending(SaveGame g) {
        if (g == null || g.getMainAuthority() == null || g.getMainAuthority().getLeagues() == null) {
            return false;
        }
        for (League league : com.rndmodgames.futtoboru.engine.season.Leagues.all(g)) {
            if (com.rndmodgames.futtoboru.engine.season.ReElectionManager.hasPendingMeeting(league)) {
                return true;
            }
        }
        return false;
    }

    /** The wage band of a club for a season (league clubs: those of the Football League, ALL-01a). */
    public ContractBand bandOf(Club club, int season) {
        return bandOf(game(), club, season);
    }

    public static ContractBand bandOf(SaveGame g, Club club, int season) {
        String standing = afaProfessional(club, season) ? ContractBand.LEAGUE : leagueStanding(g, club, season, false);
        // FIX-PRESEASON-BAND (D31): before the League has its clubs (a fresh career's close season, April to July
        // before the new season is drawn up) a club the club's own league doesn't place is a League club when the
        // data season lists it, never "other"; a club listed nowhere stays "other". AI clubs read the same path.
        if (ContractBand.OTHER.equals(standing) && !hasLeagueClubs(g)) {
            standing = leagueStanding(g, club, season, true);
        }
        ContractBand band = ContractBand.forStanding(DatabaseLoader.getInstance().getContractBands(season),
                club != null ? club.getDataId() : null, standing, bandCountry(g, club));
        // ARG-PLAY-3 (D71 Q4): a strictly amateur body's club pays no one, whatever its data band says
        if (club != null && com.rndmodgames.futtoboru.engine.era.Amateurism.strict(g, club,
                ContractCalendar.nextSeasonStart(club, season - 1).toLocalDate())) {
            return com.rndmodgames.futtoboru.engine.finances.BookMoney.termsBand(club, band.amateurOnly());
        }
        // WAGE-NOCAP: a band the data gives no maximum ("none") reads the top of the club's own wage band instead
        // (before the legal cap below, which stays as it is)
        boolean uncapped = band.isSeasonWageUncapped();
        if (band.isSeasonWageUncapped() || band.isSummerWageUncapped()) {
            band = UncappedWages.resolve(band, com.rndmodgames.futtoboru.engine.committee.CommitteeManager
                    .standingNow(g, club), ContractCalendar.nextSeasonStart(club, season - 1).toLocalDate(), null);
        }
        // RULE-WAGE: a League club's band stops at the League's maximum wage (none before 1901: the same band)
        ContractBand capped = ContractBand.LEAGUE.equals(band.getStanding())
                ? WageCap.capped(band, WageCap.forStanding(standing, season,
                        g != null && g.getGameDate() != null ? g.getGameDate().toLocalDate() : null)) : band;
        // ECO-11 (D73): the club's terms are in its own money (an Argentine club's in pesos m$n), its band with them;
        // a country's own cap in that money (ECO-11: the Bundesliga's) cuts it there
        ContractBand own = com.rndmodgames.futtoboru.engine.finances.BookMoney.termsBand(club, capped);
        if (uncapped) { // ENG65M-01/02: a squad paid on its real wage bill reads the band at its own pay scale
            own = UncappedWages.atClubScale(own, club, g != null && g.getGameDate() != null
                    ? g.getGameDate().toLocalDate() : ContractCalendar.nextSeasonStart(club, season - 1).toLocalDate());
        }
        return WageCap.capped(own, WageCap.forCountryClub(club, ContractCalendar.nextSeasonStart(club, season - 1)
                .toLocalDate()));
    }

    /** FIX-ARG-LONG: the era flag of the AFA's professional league (Liga Argentina de Football, 1931), dated in events.json (DC-04a) */
    public static final String PROFESSIONAL_FLAG = "league.professionalLeague";

    /**
     * FIX-ARG-LONG (D31): true for an Argentine club from the professional era (1931 on): its engagements follow the
     * League band (a squad of sixteen at the least), not England's Alliance band that {@link #leagueStanding} gives
     * every club outside the Football League's top division (an AI Primera club fell to fourteen men over three
     * seasons). Read by country, not by league, so the band is the same before the Argentine leagues are drawn up.
     * The 1891 and 1893 careers (amateur, before 1931) and every other country are unchanged (placeholder, D30).
     */
    static boolean afaProfessional(Club club, int season) {
        return club != null && com.rndmodgames.futtoboru.engine.era.EraRules.on(java.time.LocalDate.ofYearDay(season, 1),
                com.rndmodgames.futtoboru.engine.country.CountryContext.of(club), PROFESSIONAL_FLAG);
    }

    /**
     * WAGE-NOCAP-SCO: the country of the club's league (a Scottish League club: "scotland", Chester Report 1968 para
     * 185, no maximum wage ever), else null. {@link ContractBand#forStanding(List, String, String, String)} reads a
     * band carrying that country only when the season's data gives one (D80: which countries have their own bands is
     * data), else the common band. A club outside every league keeps the band of its standing. AI clubs alike (D31).
     */
    static String bandCountry(SaveGame g, Club club) {
        com.rndmodgames.futtoboru.data.League l = com.rndmodgames.futtoboru.engine.season.Leagues.of(g, club);
        return l != null ? l.getCountryDataId() : null;
    }

    /**
     * ALL-01e: {@link ContractBand#LEAGUE} for a Football League club, {@link ContractBand#ALLIANCE} for a club of
     * the league below it, else {@link ContractBand#OTHER}. Before the League is formed a club is a League club when
     * {@code dataSeason} and the data season lists it ({@link #standingOf}), else not ({@link #bandOf}, as G-12a had it).
     */
    static String leagueStanding(SaveGame g, Club club, int season, boolean dataSeason) {
        if (dataSeason && !hasLeagueClubs(g)) {
            return club != null && DatabaseLoader.getInstance().getSeasonLeagueClubs(season).contains(club.getDataId())
                    ? ContractBand.LEAGUE : ContractBand.OTHER;
        }
        // CARRY-92: a Second Division club (from 1892) is a Football League member: the League's band, money and
        // retain and transfer, not the Alliance's (every club alike, D31)
        if (isLeagueClub(g, club) || com.rndmodgames.futtoboru.engine.season.Leagues.inPyramid(g, club, com.rndmodgames.futtoboru.engine.season.Leagues.legacyPyramid())) {
            return ContractBand.LEAGUE;
        }
        return com.rndmodgames.futtoboru.engine.season.Leagues.otherLeagueOf(g, club, com.rndmodgames.futtoboru.engine.season.Leagues.legacyPyramid()) != null ? ContractBand.ALLIANCE
                : ContractBand.OTHER;
    }

    /**
     * G-12a: the club's standing for a season ({@link ContractBand#LEAGUE}, {@link ContractBand#OTHER},
     * {@link ContractBand#AMATEUR}): a League club once the game's League has its clubs; before that (a new game in
     * the close season) the data season's League clubs.
     */
    public static String standingOf(SaveGame g, Club club, int season) {
        return ContractBand.forStanding(DatabaseLoader.getInstance().getContractBands(season),
                club != null ? club.getDataId() : null, leagueStanding(g, club, season, true)).getStanding();
    }

    /** ALL-01a: true once the Football League (by id, not any league) has its clubs. */
    static boolean hasLeagueClubs(SaveGame g) {
        return com.rndmodgames.futtoboru.engine.season.Leagues.formed(g, com.rndmodgames.futtoboru.engine.season.Leagues.legacyPyramid());
    }

    /** ALL-01a: a League club is a member of the Football League (by id); another league's club is not. */
    public static boolean isLeagueClub(SaveGame g, Club club) {
        if (g == null || club == null || club.getId() == null || g.getMainAuthority() == null) {
            return false;
        }
        return com.rndmodgames.futtoboru.engine.season.Leagues.lists(com.rndmodgames.futtoboru.engine.season.Leagues.topOf(g, com.rndmodgames.futtoboru.engine.season.Leagues.legacyPyramid()), club);
    }

    /** The game's clubs once each (a new game lists some twice, P2-12/P2-13), in id order; an invented continental entrant (ARG68-03) is no employer or source in any market */
    public static List<Club> uniqueClubs(SaveGame g) {
        Set<Club> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        List<Club> out = new ArrayList<>();
        if (g == null || g.getAllClubs() == null) {
            return out;
        }
        for (Club c : g.getAllClubs()) {
            if (c != null && !c.isPlaceholderEntrant() && seen.add(c)
                    && !com.rndmodgames.futtoboru.engine.era.ClubDissolution.dissolved(g, c)) {
                out.add(c); // ER66-08: a dissolved club signs and re-engages no one
            }
        }
        out.sort(Comparator.comparing(Club::getId, Comparator.nullsLast(Comparator.naturalOrder())));
        return out;
    }

    /** The club's player an engagement is for */
    public static Player playerOf(Club club, PlayerContract c) {
        if (club == null || c == null || c.getPlayerId() == null) {
            return null;
        }
        for (Player p : club.getPlayers()) {
            if (p != null && c.getPlayerId().equals(idOf(p))) {
                return p;
            }
        }
        return null;
    }

    /** A player's id (a Player shares its Person's id; an older test object may only have the person's) */
    public static Long idOf(Player p) {
        if (p == null) {
            return null;
        }
        return p.getId() != null ? p.getId() : p.getPerson() != null ? p.getPerson().getId() : null;
    }

    private static PlayerContract contractOf(List<PlayerContract> contracts, Player p) {
        for (PlayerContract c : contracts) {
            if (c.getPlayerId() != null && c.getPlayerId().equals(idOf(p))) {
                return c;
            }
        }
        return null;
    }

    public static <T> void removeSame(List<T> list, T item) {
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i) == item) {
                list.remove(i);
                return;
            }
        }
    }

    public static <T> boolean containsSame(List<T> list, T item) {
        for (T t : list) {
            if (t == item) {
                return true;
            }
        }
        return false;
    }

    /** "45s a week, 20s in summer" style text of an engagement's pay (in its club's money, ECO-11) */
    public static String terms(PlayerContract c) {
        if (c == null) {
            return "";
        }
        if (c.isAmateur()) {
            return LanguageModLoader.format("contracts_terms_amateur", money(c, c.getWeeklyExpenses()));
        }
        if (c.hasSummerPay()) {
            return LanguageModLoader.format("contracts_terms_summer", money(c, c.getWeeklyWage()),
                    money(c, c.getSummerWage()));
        }
        return LanguageModLoader.format("contracts_terms", money(c, c.getWeeklyWage()));
    }

    /** RET-02f: the sentence of each reason with no sum or club in it */
    static final java.util.Map<String, String> REFUSAL_KEYS = java.util.Map.of(
            ContractTerms.REFUSED_SPIRITS, "retained_answer_declined_spirits",
            ContractTerms.REFUSED_PLACE, "retained_answer_declined_place",
            ContractTerms.REFUSED_SUMMER, "retained_answer_declined_summer",
            ContractTerms.REFUSED_WILL_NOT_STAY, "retained_answer_declined_will_not_stay");

    /**
     * RET-02e (RETAINED_LIST.md 5): the sentence of a man's answer to the terms sent, reason first, the one function
     * the replies letter, the retained list's row and the settled summary all use: "Holmes declines: he wants 5s more
     * a week.", "Ross declines though the terms are fair: he has terms from another club.", "Brown accepts: 30s a
     * week, 15s in summer.". Built from what the engagement holds (his answer, the terms offered, the refusal reason
     * and the sum he named, the club whose terms he has), so it reads the same on any day. RET-02f adds his spirits,
     * his place, a summer cut and "he will not stay on any terms we can pay".
     *
     * @return the sentence, or "" while he has not answered
     */
    public static String replyLine(String name, PlayerContract c) {
        if (c == null || c.getAnswer() == null) {
            return "";
        }
        if (c.getAnswer() == PlayerContract.Answer.ACCEPTED) {
            return c.isAmateur() ? LanguageModLoader.format("retained_answer_accepted_amateur", name)
                    : LanguageModLoader.format("retained_answer_accepted", name, offeredTerms(c));
        }
        String reason = c.getRefusalReason();
        if (ContractTerms.REFUSED_WAGE.equals(reason)) {
            Integer more = c.getRefusalShillings();
            return more != null && more > 0
                    ? LanguageModLoader.format("retained_answer_declined_wage", name,
                            money(c, ContractBand.ofShillings(more)))
                    : LanguageModLoader.format("retained_answer_declined_wage_plain", name);
        }
        if (ContractTerms.REFUSED_ELSEWHERE.equals(reason)) {
            if (c.getRefusalClub() != null) { // RET-02f: another club's approach, named
                return LanguageModLoader.format("retained_answer_declined_elsewhere_named", name, c.getRefusalClub());
            }
            return LanguageModLoader.format(c.isAmateur() ? "retained_answer_declined_amateur"
                    : "retained_answer_declined_elsewhere", name);
        }
        String key = reason != null ? REFUSAL_KEYS.get(reason) : null; // RET-02f: spirits, place, summer cut, will not stay
        return LanguageModLoader.format(key != null ? key : "retained_answer_declined", name);
    }

    /** {@link #replyLine(String, PlayerContract)} for a man by his full name */
    public static String replyLine(Player p, PlayerContract c) {
        return replyLine(name(p), c);
    }

    /**
     * RET-02e (RETAINED_LIST.md 3.3): one man's line in the settled summary and the close-season letter: his answer
     * ({@link #replyLine}) when terms went to him (marked when the committee chose the terms), or why he left without
     * terms (not retained by the secretary, or let go by the committee).
     *
     * @param byCommittee true when the secretary left him undecided and the committee settled him
     */
    public static String settledLine(String name, PlayerContract c, boolean byCommittee) {
        if (c == null) {
            return "";
        }
        if (c.getRetain() == PlayerContract.Retain.RETAINED && c.getAnswer() != null) {
            String answer = replyLine(name, c);
            return byCommittee ? LanguageModLoader.format("retained_settled_committee_terms", answer) : answer;
        }
        return LanguageModLoader.format(byCommittee ? "retained_left_committee" : "retained_left_not_retained", name);
    }

    /** The terms offered in words: "30s a week, 15s in summer", "30s a week" or "Expenses only" */
    public static String offeredTerms(PlayerContract c) {
        if (c.isAmateur()) {
            return LanguageModLoader.getValue("contracts_terms_amateur_short");
        }
        BigDecimal wage = c.getOfferedWage() != null ? c.getOfferedWage() : c.getWeeklyWage();
        BigDecimal summer = c.getOfferedSummerWage() != null ? c.getOfferedSummerWage() : c.getSummerWage();
        return summer != null && summer.signum() > 0
                ? LanguageModLoader.format("contracts_terms_summer", money(c, wage), money(c, summer))
                : LanguageModLoader.format("contracts_terms", money(c, wage));
    }

    /** ECO-11: a term of an engagement as money text in its club's own money */
    public static String money(PlayerContract c, BigDecimal amount) {
        return com.rndmodgames.futtoboru.engine.finances.BookMoney.termsText(c != null ? c.getClubId() : null, amount);
    }

    /** RET-02e: the full name the letters and the list use for a man */
    public static String nameOf(Player p) {
        return name(p);
    }

    private static String name(Player p) {
        if (p == null || p.getPerson() == null) {
            return "?";
        }
        Person person = p.getPerson();
        return ((person.getName() != null ? person.getName() : "") + " "
                + (person.getLastname() != null ? person.getLastname() : "")).trim();
    }

    private static String lines(List<String> items, String none) {
        if (items.isEmpty()) {
            return "- " + none;
        }
        StringBuilder sb = new StringBuilder();
        for (String s : items) {
            if (sb.length() > 0) {
                sb.append('\n');
            }
            sb.append("- ").append(s);
        }
        return sb.toString();
    }

    /** The date in words, in the game language (QOL2-U5) */
    public static String formatDate(LocalDate day) {
        return com.rndmodgames.localization.GameFormat.mediumDate(day);
    }

    /** The April letter: the retained list is open. */
    private void openRetainedList(int season) {
        SaveGame g = game();
        Club club = g.getCurrentClub();
        if (club == null || endingContracts(club).isEmpty()) {
            return;
        }
        String next = ContractCalendar.seasonName(club, season + 1);
        String deadline = formatDate(ContractCalendar.seasonEnd(club, season).toLocalDate());
        String body = LanguageModLoader.format("contracts_retained_list_body", deadline, next)
                // CARRY-93: the era's word on this rollover (1 May 1893 is still free: retain and transfer from 1 Sep)
                + (amateurRollover(g, club, season) ? "\n\n" + LanguageModLoader.format(
                        "contracts_retained_list_amateur", com.rndmodgames.futtoboru.engine.era.Amateurism.bodyName(g, club))
                        : !com.rndmodgames.futtoboru.engine.recruitment.TransferFees.holdsAtRollover(season)
                        ? "\n\n" + LanguageModLoader.getValue("contracts_retained_list_free") : "");
        letter(club, MESSAGE_RETAINED_LIST, LanguageModLoader.format("contracts_retained_list_title", next), body, true,
                ContractCalendar.seasonEnd(club, season).toLocalDate());
    }

    private void letter(Club club, String type, String title, String body, boolean linkToList) {
        letter(club, type, title, body, linkToList, null);
    }

    /** @param replyBy BUG-01: the letter needs an answer by this day; null: it asks for none */
    private void letter(Club club, String type, String title, String body, boolean linkToList, LocalDate replyBy) {
        letter(club, type, title, body, linkToList ? GameScreenId.RETAINED_LIST : null, replyBy);
    }

    private void letter(Club club, String type, String title, String body, GameScreenId screen, LocalDate replyBy) {
        if (messages == null) {
            return;
        }
        Message m = new Message();
        m.setCategory(MessageCategory.SYSTEM);
        m.setMessageType(type);
        m.setPriority(MessagePriority.NORMAL);
        m.setTitle(title);
        m.setPlainTextMessage(body);
        m.setActionData(club.getId());
        if (screen != null) {
            m.setActionScreen(screen);
        }
        m.setIsRead(false);
        m.setIsDeleted(false);
        if (replyBy != null) {
            com.rndmodgames.futtoboru.engine.messages.ReplyMarks.mark(m, replyBy);
        }
        messages.deliverMessage(m);
    }
}
