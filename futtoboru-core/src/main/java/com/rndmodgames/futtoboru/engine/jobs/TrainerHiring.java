package com.rndmodgames.futtoboru.engine.jobs;

import com.rndmodgames.futtoboru.engine.messages.LetterTokens;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.StaffJudgement;
import com.rndmodgames.futtoboru.data.jobs.TrainerSearch;
import com.rndmodgames.futtoboru.engine.committee.Committee;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.finances.Money;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.CandidateSources;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.engine.recruitment.StaffRoles;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.engine.simulation.LeagueStandingsManager;
import com.rndmodgames.futtoboru.engine.training.Training;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;
import com.rndmodgames.futtoboru.engine.contracts.SeasonWindow;

/**
 * TRN-01 + TRN-02: the committee engages and dismisses the club's trainer. The trainer is a club post the secretary
 * fills, not a career the player can take (D36-9b). One path for every club (D31):
 * <ol>
 * <li>{@link #dismiss}: a week's notice; the man stays until it ends, then he is out of work, on the market.</li>
 * <li>{@link #advertise}: the advert costs {@link #ADVERT_PENCE}; the applicants arrive {@link #APPLICANTS_AFTER_DAYS}
 * days later (men out of work, or men new to the trade), each with his own judgement and his asking wage.</li>
 * <li>{@link #engage}: the committee votes the wage ({@link Committee#approveWage}); the man takes the post when the
 * old one's notice ends. The player reads the applicants in words, by letter and on the Training screen; an AI
 * club's committee takes the best man it will pay for, the day they arrive.</li>
 * </ol>
 * An AI club changes its trainer by the same calls ({@link #daily}); a dismissed man is on the market for any club's
 * advert. TRN-02: an AI club's committee reviews its trainer once a year, the day after the season ends
 * ({@code SeasonWindow.isTurnDay}: 1 May; 1 January on the calendar year): a poor season (the bottom third of its table) or a man it judges weak (one or two stars,
 * {@link #WEAK_STARS}) may cost him the post. Any club's advert may also draw a capable man from a smaller club
 * (a lower wage band): engaged, he gives his own club a week's notice and leaves it for the bigger one, which then
 * changes its trainer by the same path. The player reads a line in the inbox when a rival changes its trainer, and
 * the Training page lists the men out of work with the reason they lost their post. A club that does not fill the post by the deadline has a man appointed for it ({@code StaffRoles.ensure}),
 * so the post is never empty for long and nobody waits on this.
 *
 * <p>Wage (D30): the bands are placeholders, {@value #ASK_MIN_PENCE} to {@code ASK_MIN + ASK_SPAN} pence a week by
 * skill. Sourced for one club: Everton paid their trainer about 79 pounds in 1889-90 (balance sheet and annual
 * meeting, June 1890, press transcription, https://bluecorrespondent.co.uk/1889-90/june1890.html), about 30s 5d a
 * week: an average man asks that at Everton ({@link #EVERTON_PENCE}). Draws: the applicants on
 * {@code fork("trn:applicants:<club>:<day>")}, an AI club's turnover on {@code fork("trn:turnover:<club>:<day>")}.
 */
public final class TrainerHiring {

    public static final String MSG_APPLICANTS = "TRAINER_APPLICANTS";
    /** A week's notice (design card TRN-01). */
    public static final int NOTICE_DAYS = 7;
    /** The advert's cost: 3s (placeholder, D30). */
    public static final int ADVERT_PENCE = 36;
    /**
     * FIX-ARGREV-20: the advert's cost in engine pence on {@code day}: {@link #ADVERT_PENCE} (1888 pounds) carried to the
     * game's price level by the money-and-inflation index, so it is no longer a rounding error beside a later wage.
     */
    public static int advertPence(SaveGame game, java.time.LocalDate day) {
        java.math.BigDecimal level = com.rndmodgames.futtoboru.system.newgame.Inflation.costFactor(game, day);
        return Math.max(ADVERT_PENCE, level.multiply(java.math.BigDecimal.valueOf(ADVERT_PENCE))
                .setScale(0, java.math.RoundingMode.HALF_UP).intValue());
    }

    /** {@link #advertPence(SaveGame, java.time.LocalDate)} on the game's date. */
    public static int advertPence(SaveGame game) {
        return advertPence(game, game != null && game.getGameDate() != null ? game.getGameDate().toLocalDate() : null);
    }

    /** Days from the advert to the applicants' letters (placeholder). */
    static final int APPLICANTS_AFTER_DAYS = 3;
    /** Days from the advert, or from the notice, to the committee giving up (placeholder). */
    static final int SEARCH_DAYS = 21;
    static final int MIN_APPLICANTS = 2;
    static final int APPLICANTS_SPAN = 3;
    /** The share of applicants who are men already out of work (the rest are new to the trade; placeholder). */
    static final double FROM_MARKET = 0.5;
    /** What a trainer asks a week, in pence, at the lowest and the highest skill (placeholder band, D30). */
    static final int ASK_MIN_PENCE = 240;
    static final int ASK_SPAN_PENCE = 360;
    /** Everton's trainer: 79 pounds a year, 365 pence a week (sourced, see the class comment). */
    public static final int EVERTON_PENCE = 365;
    static final String EVERTON = "everton";
    public static final String MSG_RIVAL = "TRAINER_RIVAL_NEWS";
    public static final String MSG_LEFT = "TRAINER_LEFT";
    /** TRN-02: the chance of notice after a poor season, for a weak man, for both (placeholders, D30). */
    // ARG67R-07: a third of the clubs gave notice each turn day (Nacional: 5 in 3 months); about one in eight now (placeholder, D30)
    // ARG68-17: a third of the clubs changed trainer in a year (100 notices a month at the turn); the chances are halved and a
    // club changes its man at most once in TURNOVER_DAYS, whether by notice or by being poached (placeholders, D30)
    static final double POOR_SEASON_CHANCE = 0.08;
    static final double WEAK_CHANCE = 0.04;
    static final double POOR_AND_WEAK_CHANCE = 0.15;
    /** ARG68-17: days a club keeps the man it has before another notice or a poaching (placeholder, D30) */
    public static final int TURNOVER_DAYS = 365;
    /** ARG67R-07: the most rival-trainer letters one week puts in the tray; the rest are named in the week's digest only */
    public static final int RIVAL_LETTERS_PER_WEEK = 2;
    /** TRN-02: a man of this many stars or fewer is weak in his committee's eyes (one or two, "a raw hand"). */
    static final int WEAK_STARS = 2;
    /** TRN-02: the chance an advert draws a capable man from a smaller club (placeholder, D30). */
    static final double POACH_CHANCE = 0.15; // ARG68-17: was 0.35, which chained
    /** TRN-02: the least skill of a man worth drawing from another club (a capable trainer, four stars). */
    static final int POACH_MIN_SKILL = 14;
    /** TRN-02: what he asks over his usual wage to leave his club (placeholder, D30). */
    static final double POACH_PREMIUM = 1.2;
    /** TRN-02: the men out of work the Training page lists. */
    public static final int MARKET_LINES = 6;
    /** Wages are asked in sixpences. */
    private static final int SIXPENCE = 6;

    private TrainerHiring() {
    }

    /** What the committee answered when the secretary engaged a man. */
    public enum Result {
        ENGAGED, VOTED_DOWN, NOT_AVAILABLE, NO_SEARCH
    }

    /** The answer and, when the committee voted, the vote. */
    public record Outcome(Result result, Committee.WageDecision vote) {
    }

    /** @return the club's trainer search that is still open, or null */
    public static TrainerSearch searchOf(SaveGame game, Club club) {
        return searchOf(game, club, Profession.TRAINER);
    }

    /** MGR-09: @return the club's open search for the post (a profession data id), or null */
    public static TrainerSearch searchOf(SaveGame game, Club club, String post) {
        if (game == null || club == null || club.getId() == null || post == null) {
            return null;
        }
        for (TrainerSearch s : game.getTrainerSearches()) {
            if (s != null && s.isOpen() && club.getId().equals(s.getClub()) && post.equals(s.getPost())) {
                return s;
            }
        }
        return null;
    }

    private static Profession trainerPost() {
        return postOf(Profession.TRAINER);
    }

    /** @return the profession of a post (its data id) */
    static Profession postOf(String post) {
        return DatabaseLoader.getInstance().getProfessionByDataId(post);
    }

    /** MGR-09: @return the man in the club's post (the trainer or a coaching staff post), or null */
    public static Person holderOf(SaveGame game, Club club, String post) {
        if (Profession.TRAINER.equals(post)) {
            return StaffRoles.trainerOf(game, club);
        }
        Profession p = game != null && club != null && post != null ? postOf(post) : null;
        Long id = p != null && p.getId() != null ? club.getStaffId(p.getId()) : null;
        return id != null ? personById(game, id) : null;
    }

    /** MGR-09: the wage map's key of a post (the trainer's is the club id alone, as TRN-01 stored it) */
    public static String wageKey(Club club, String post) {
        return Profession.TRAINER.equals(post) ? String.valueOf(club.getId()) : club.getId() + ":" + post;
    }

    /** the stream part of a post: none for the trainer (TRN-01's streams stay as they were) */
    private static String streamPart(String post) {
        return Profession.TRAINER.equals(post) ? "" : post + ":";
    }

    // ---------------------------------------------------------------------------------------------- the three steps

    /** @return true when the committee may give the club's trainer notice now (he is in the post, no search is open) */
    public static boolean canDismiss(SaveGame game, Club club) {
        return canDismiss(game, club, Profession.TRAINER);
    }

    /** MGR-09: as {@link #canDismiss(SaveGame, Club)} for any post */
    public static boolean canDismiss(SaveGame game, Club club, String post) {
        return game != null && club != null && searchOf(game, club, post) == null && holderOf(game, club, post) != null;
    }

    /**
     * The committee gives the trainer a week's notice. He keeps the post until it ends. Opens the club's search.
     *
     * @return the search, or null when there is no trainer to dismiss or a search is already open
     */
    public static TrainerSearch dismiss(SaveGame game, Club club, LocalDateTime today) {
        return dismiss(game, club, today, TrainerSearch.REASON_COMMITTEE);
    }

    /** TRN-02: {@link #dismiss} with the reason the market will give for it. */
    public static TrainerSearch dismiss(SaveGame game, Club club, LocalDateTime today, String reason) {
        return dismiss(game, club, Profession.TRAINER, today, reason);
    }

    /** MGR-09: {@link #dismiss} for any post (the same week's notice, the same search). */
    public static TrainerSearch dismiss(SaveGame game, Club club, String post, LocalDateTime today, String reason) {
        if (!canDismiss(game, club, post) || today == null) {
            return null;
        }
        Person trainer = holderOf(game, club, post);
        TrainerSearch s = new TrainerSearch(club.getId(), today, today.plusDays(NOTICE_DAYS + SEARCH_DAYS));
        s.setPost(post);
        s.setNoticeEnds(today.plusDays(NOTICE_DAYS));
        s.setOutgoing(trainer.getId());
        s.setDismissedId(trainer.getId());
        s.setReason(reason);
        game.getTrainerSearches().add(s);
        Log.info(Log.ENGINE_JOBS, "TrainerHiring", club.getName() + " gives its " + post + " notice (" + reason + ")");
        if (club != game.getCurrentClub() && Profession.TRAINER.equals(post)) {
            news(game, club, today, "trainer_rival_dismissed", LetterTokens.club(club),
                    LetterTokens.person(trainer, fullName(trainer)), reasonText(game, s));
        }
        return s;
    }

    /** @return true when the post can be advertised now: a search without an advert, the club can pay for it */
    public static boolean canAdvertise(SaveGame game, Club club) {
        TrainerSearch s = searchOf(game, club);
        return s != null && s.getAdvertised() == null && CandidateSources.canAfford(club, advertPence(game));
    }

    /** MGR-09: true when the post may be advertised now: a search without an advert, or an empty post, and the means */
    public static boolean canAdvertise(SaveGame game, Club club, String post) {
        TrainerSearch s = searchOf(game, club, post);
        boolean open = s != null ? s.getAdvertised() == null : holderOf(game, club, post) == null;
        return game != null && club != null && open && CandidateSources.canAfford(club, advertPence(game));
    }

    /**
     * Places the advert: its cost is booked now; the applicants arrive {@link #APPLICANTS_AFTER_DAYS} days later.
     * With no search open and the post empty, a search is opened for it.
     *
     * @return false when there is nothing to advertise, it is advertised already or the club cannot pay
     */
    public static boolean advertise(SaveGame game, Club club, LocalDateTime today) {
        return advertise(game, club, Profession.TRAINER, today);
    }

    /** MGR-09: {@link #advertise} for any post (the same cost, the same applicants' delay). */
    public static boolean advertise(SaveGame game, Club club, String post, LocalDateTime today) {
        if (game == null || club == null || today == null || post == null) {
            return false;
        }
        TrainerSearch s = searchOf(game, club, post);
        if (s == null && holderOf(game, club, post) == null) {
            s = new TrainerSearch(club.getId(), today, today.plusDays(SEARCH_DAYS));
            s.setPost(post);
            game.getTrainerSearches().add(s);
        }
        if (s == null || s.getAdvertised() != null || !CandidateSources.canAfford(club, advertPence(game, today.toLocalDate()))) {
            return false;
        }
        Shortlists.book(club, advertPence(game, today.toLocalDate()), today);
        s.setAdvertised(today);
        s.setApplicantsDue(today.plusDays(APPLICANTS_AFTER_DAYS));
        LocalDateTime closes = today.plusDays(SEARCH_DAYS);
        if (s.getCloses() == null || closes.isAfter(s.getCloses())) {
            s.setCloses(closes);
        }
        return true;
    }

    /**
     * STAFF-HIRE (D31): the secretary asks round the district for a post now: the applicants are drawn today, with no
     * advert's cost and no wait (the advert path stays for those who want it). With no search open and the post empty,
     * a search is opened; an advert already placed is answered early. The same applicants, asks and vote as the
     * advert's path ({@link #engage}).
     *
     * @return the post's open search with its applicants in, or null when the post is held, engaged or unknown
     */
    public static TrainerSearch shortlistNow(SaveGame game, Club club, String post, LocalDateTime today,
            RandomSource root) {
        if (game == null || club == null || today == null || post == null || root == null || postOf(post) == null) {
            return null;
        }
        TrainerSearch s = searchOf(game, club, post);
        if (s == null && holderOf(game, club, post) == null) {
            s = new TrainerSearch(club.getId(), today, today.plusDays(SEARCH_DAYS));
            s.setPost(post);
            game.getTrainerSearches().add(s);
        }
        if (s == null || s.getEngaged() != null) {
            return null;
        }
        if (s.getAdvertised() == null) {
            s.setAdvertised(today);
            LocalDateTime closes = today.plusDays(SEARCH_DAYS);
            if (s.getCloses() == null || closes.isAfter(s.getCloses())) {
                s.setCloses(closes);
            }
        }
        if (!s.isApplicantsIn()) {
            s.setApplicantsDue(today);
            drawApplicants(game, club, s, today, root);
        }
        return s;
    }

    /**
     * The secretary asks the committee to engage an applicant at his asking wage: the committee votes it
     * ({@link Committee#approveWage}, no dice). A man the committee would not pay stays voted down.
     */
    public static Outcome engage(SaveGame game, Club club, Long personId, LocalDateTime today) {
        return engage(game, club, Profession.TRAINER, personId, today);
    }

    /** ECO-INT: what an AI club's staff man is paid never exceeds this many of the club's average player wage (placeholder, D30) */
    static final double STAFF_WAGE_PLAYERS = 1.0;

    /**
     * ECO-INT (D31): an AI club of a book money (m$n...) agrees no staff wage above its own players' average: the asks
     * are pounds of the trainer band (Mendoza's Primera B sides paid five staff men m$n 2.2M a year on a squad bill
     * of 2.3M). A club in pounds, the player's club and a club with no paid squad are untouched.
     *
     * @return the agreed engine pence a week
     */
    static int meansCap(SaveGame game, Club club, int askPence) {
        if (game == null || club == null || club == game.getCurrentClub()
                || com.rndmodgames.futtoboru.engine.finances.BookMoney.rate(club) == null) {
            return askPence;
        }
        int paid = 0;
        for (com.rndmodgames.futtoboru.data.PlayerContract c : club.getPlayerContracts()) {
            if (c != null && Boolean.TRUE.equals(c.getIsActive())) {
                paid++;
            }
        }
        BigDecimal bill = com.rndmodgames.futtoboru.engine.contracts.ContractTerms.wageBill(club, false);
        if (paid == 0 || bill.signum() <= 0) {
            return askPence;
        }
        BigDecimal pounds = com.rndmodgames.futtoboru.engine.finances.BookMoney.toPounds(club,
                bill.multiply(BigDecimal.valueOf(STAFF_WAGE_PLAYERS)).divide(BigDecimal.valueOf(paid), 4,
                        java.math.RoundingMode.HALF_UP));
        int cap = Math.max(SIXPENCE, pounds.multiply(BigDecimal.valueOf(240)).intValue() / SIXPENCE * SIXPENCE);
        return Math.min(askPence, cap);
    }

    /** MGR-09: {@link #engage} for any post: the same vote, or the top post alone where he holds {@code staff}. */
    public static Outcome engage(SaveGame game, Club club, String post, Long personId, LocalDateTime today) {
        TrainerSearch s = searchOf(game, club, post);
        if (s == null || !s.isApplicantsIn() || s.getEngaged() != null || personId == null
                || !s.getApplicants().contains(personId)) {
            return new Outcome(Result.NO_SEARCH, null);
        }
        Person man = personById(game, personId);
        boolean poach = personId.equals(s.getPoached()) && poachable(game, s, man);
        if (man == null || (man.getCurrentClubId() != null && !poach) || s.getVoted().contains(personId)) {
            return new Outcome(Result.NOT_AVAILABLE, null);
        }
        int ask = meansCap(game, club, s.getAsks().get(s.getApplicants().indexOf(personId)));
        // FIX-STOKE-2's means cap is the players' professional bill: a trainer is staff (paid as ExpenseCalculator's
        // staff wages are), so the vote is on the committee's band alone, not on the club's means
        // MGR-05: where the top post holds the staff power he engages the man alone, no vote (player and AI alike)
        Committee.WageDecision vote = com.rndmodgames.futtoboru.engine.club.ClubPowers.topPostDecides(game, club,
                com.rndmodgames.futtoboru.engine.club.ClubPowers.STAFF)
                        ? new Committee.WageDecision(true, false, 0, 0, Committee.bandWeekly(club))
                        : Committee.approveStaffWage(game, club, Shortlists.pounds(ask)); // FIX-RED6
        if (!vote.approved()) {
            s.getVoted().add(personId);
            return new Outcome(Result.VOTED_DOWN, vote);
        }
        LocalDateTime starts = s.getOutgoing() != null ? s.getNoticeEnds() : today;
        if (poach) { // TRN-02: he gives his own club a week's notice and comes when it ends
            LocalDateTime free = leaves(game, game.getClubById(s.getPoachedFrom()), man, club, today);
            starts = free.isAfter(starts) ? free : starts;
        }
        s.engage(personId, ask, starts);
        if (Profession.TRAINER.equals(post)) {
            com.rndmodgames.futtoboru.engine.report.AiLedger.hit(club, com.rndmodgames.futtoboru.engine.report.AiLedger.Kind.TRAINER);
        }
        man.setCurrentClubId(club.getId()); // he is taken: no other advert has him
        step(game, club, s, today, null);
        return new Outcome(Result.ENGAGED, vote);
    }

    // --------------------------------------------------------------------------------------------------- the day

    /** One day for every club's search; an AI club's committee may give its trainer notice (TRN-02). */
    public static void daily(SaveGame game, LocalDateTime today, RandomSource root) {
        if (game == null || today == null || root == null || trainerPost() == null) {
            return;
        }
        Club mine = game.getCurrentClub();
        int reviewed = 0;
        for (Club club : ContractManager.uniqueClubs(game)) {
            if (club.getId() == null) {
                continue;
            }
            // MGR-09: the coaching staff posts' searches run on the same day, by the same steps
            for (String post : StaffPosts.POSTS) {
                TrainerSearch ps = searchOf(game, club, post);
                if (ps != null) {
                    step(game, club, ps, today, root);
                } else if (club != mine) {
                    StaffPosts.aiAdvertise(game, club, post, today);
                }
            }
            TrainerSearch s = searchOf(game, club);
            if (s != null) {
                step(game, club, s, today, root);
            } else if (club != mine && reviewed < REVIEWS_PER_DAY && isReviewDue(club, today.toLocalDate())
                    && !changedRecently(game, club, today)
                    && StaffRoles.trainerOf(game, club) != null && CandidateSources.canAfford(club, advertPence(game, today.toLocalDate()))) {
                String reason = review(game, club, today, root);
                if (reason != null) {
                    reviewed++;
                    dismiss(game, club, today, reason);
                    advertise(game, club, today);
                }
            }
        }
    }

    /**
     * ARG68-17: true when the club's trainer post changed hands, or was put to a search that let a man go, within
     * {@link #TURNOVER_DAYS} days before {@code today}: a committee that has just changed its man keeps the next one.
     */
    public static boolean changedRecently(SaveGame game, Club club, LocalDateTime today) {
        if (game == null || club == null || club.getId() == null || today == null) {
            return false;
        }
        for (TrainerSearch t : game.getTrainerSearches()) {
            if (t != null && club.getId().equals(t.getClub()) && (t.getPost() == null || Profession.TRAINER.equals(t.getPost()))
                    && (t.getOutgoing() != null || t.getDismissedId() != null) && t.getOpened() != null
                    && t.getOpened().isAfter(today.minusDays(TURNOVER_DAYS)) && !t.getOpened().isAfter(today)) {
                return true;
            }
        }
        return false;
    }

    /**
     * REV-ARG68-RE: true when an AI committee has a reason to table "give the trainer notice": the club's season is poor
     * or he is judged a weak hand (the same two grounds as the yearly review), and the post did not change within
     * {@link #TURNOVER_DAYS}. Without it every AI committee tabled the motion by a dice roll each month (135 clubs a year).
     */
    public static boolean committeeHasGroundsToSack(SaveGame game, Club club, LocalDateTime today) {
        Person trainer = StaffRoles.trainerOf(game, club);
        return trainer != null && !changedRecently(game, club, today) && (poorSeason(game, club) || judgedWeak(trainer));
    }

    /** CUP65-12: the most notices the AI committees give in one day, whatever the calendar (placeholder, D30) */
    public static final int REVIEWS_PER_DAY = 2;

    /** CUP65-12: days a club whose day was full rolls on to (the review's draw is fixed per club and year, so a later day gives the same verdict) */
    static final int REVIEW_ROLL_DAYS = 7;

    /** CUP65-12: true on the club's review day and the {@value #REVIEW_ROLL_DAYS} - 1 days after it */
    static boolean isReviewDue(Club club, java.time.LocalDate day) {
        for (int k = 0; k < REVIEW_ROLL_DAYS; k++) {
            if (isReviewDay(club, day.minusDays(k))) {
                return true;
            }
        }
        return false;
    }

    /** NAC67-36: the days after the season's turn over which the clubs' committees review their trainers (placeholder, D30) */
    public static final int REVIEW_SPREAD_DAYS = 28;

    /** NAC67-36: the day of the turn window a club's committee reviews its trainer on: fixed by the club, never all on one day */
    static int reviewOffset(Club club) {
        return Math.floorMod(keyOf(club).hashCode(), REVIEW_SPREAD_DAYS);
    }

    /** NAC67-36: true on the club's own day of the {@link #REVIEW_SPREAD_DAYS}-day window that opens at the season's turn */
    static boolean isReviewDay(Club club, java.time.LocalDate day) {
        // CUP65-12: the turn of the club's own country's calendar, never the career's: no review in mid-season
        java.time.LocalDate turn = day.minusDays(reviewOffset(club));
        return com.rndmodgames.futtoboru.engine.contracts.ContractCalendar.nextSeasonStart(club,
                com.rndmodgames.futtoboru.engine.contracts.ContractCalendar.seasonOf(club, turn) - 1).toLocalDate().equals(turn);
    }

    /**
     * TRN-02: an AI club's committee reviews its trainer after the season: a poor season, a man it judges weak, or
     * both, give it a chance to give him notice ({@code fork("trn:review:<club>:<year>")}).
     *
     * @return the reason for notice, or null when the committee keeps him
     */
    static String review(SaveGame game, Club club, LocalDateTime today, RandomSource root) {
        Person trainer = StaffRoles.trainerOf(game, club);
        if (trainer == null) {
            return null;
        }
        boolean poor = poorSeason(game, club);
        boolean weak = judgedWeak(trainer);
        double chance = poor && weak ? POOR_AND_WEAK_CHANCE : poor ? POOR_SEASON_CHANCE : weak ? WEAK_CHANCE : 0;
        if (chance <= 0 || root.fork("trn:review:" + keyOf(club) + ":" + today.getYear()).nextDouble() >= chance) {
            return null;
        }
        return poor ? TrainerSearch.REASON_POOR_SEASON : TrainerSearch.REASON_WEAK;
    }

    /** FIX-ARG68-E: matches a club must have played before its table place is a verdict (after two rounds a third of the league is "bottom") (placeholder, D30) */
    static final int POOR_MIN_MATCHES = 10;

    /** @return true when the club has played {@value #POOR_MIN_MATCHES}+ matches in a league this season and stands in the bottom third of its table */
    static boolean poorSeason(SaveGame game, Club club) {
        com.rndmodgames.futtoboru.data.League league = Leagues.of(game, club);
        if (league == null || club.getMatchesPlayed() == null || club.getMatchesPlayed() < POOR_MIN_MATCHES) {
            return false;
        }
        List<Club> table = new LeagueStandingsManager().calculateStandings(league);
        int size = table.size();
        for (int i = 0; i < size; i++) {
            if (club.getId().equals(table.get(i).getId())) {
                return i + 1 > size - size / 3;
            }
        }
        return false;
    }

    /** @return true when the committee, who see him at work every week, give the man {@link #WEAK_STARS} or fewer */
    static boolean judgedWeak(Person trainer) {
        return PerceptionStars.band(skillOf(trainer), Training.TRAINER_STAR_CUTS) <= WEAK_STARS;
    }

    private static void step(SaveGame game, Club club, TrainerSearch s, LocalDateTime today, RandomSource root) {
        if (root != null && !s.isApplicantsIn() && s.getApplicantsDue() != null && !today.isBefore(s.getApplicantsDue())) {
            drawApplicants(game, club, s, today, root);
            // MGR-07b: where the man appointed over the player holds the staff power, he chooses (as an AI club's)
            if (club == game.getCurrentClub() && !com.rndmodgames.futtoboru.engine.club.ClubPowers.overThePlayer(game,
                    club, com.rndmodgames.futtoboru.engine.club.ClubPowers.STAFF)) {
                letter(game, club, s, today);
            } else {
                aiChoose(game, club, s, today);
            }
        }
        String post = s.getPost();
        boolean trainer = Profession.TRAINER.equals(post);
        Long trainerId = postOf(post).getId();
        if (s.getOutgoing() != null && s.getNoticeEnds() != null && !today.isBefore(s.getNoticeEnds())) {
            Person out = personById(game, s.getOutgoing());
            if (s.getOutgoing().equals(club.getStaffId(trainerId))) {
                club.setStaffId(trainerId, null);
            }
            if (out != null && club.getId().equals(out.getCurrentClubId())) {
                out.setCurrentClubId(null); // a man who left for another club is that club's now
            }
            game.getTrainerWages().remove(wageKey(club, post));
            s.setOutgoing(null);
        }
        if (s.getEngaged() != null && s.getOutgoing() == null && s.getStartsOn() != null
                && !today.isBefore(s.getStartsOn())) {
            Person man = personById(game, s.getEngaged());
            if (man != null) {
                club.setStaffId(trainerId, man.getId());
                man.setCurrentClubId(club.getId());
                game.getTrainerWages().put(wageKey(club, post), s.getEngagedPence());
                s.setStatus(TrainerSearch.FILLED);
                Log.info(Log.ENGINE_JOBS, "TrainerHiring", club.getName() + " engages " + man.getName() + " "
                        + man.getLastname() + " as " + post);
                if (club == game.getCurrentClub() && trainer) {
                    engagedLetter(game, club, man, s, today);
                }
                if (club != game.getCurrentClub() && trainer) {
                    news(game, club, today, "trainer_rival_engaged", LetterTokens.club(club),
                            LetterTokens.person(man, fullName(man)),
                            LanguageModLoader.getValue(skillKey(man)));
                }
                return;
            }
            s.setStatus(TrainerSearch.CLOSED);
            return;
        }
        if (s.getEngaged() == null && s.getCloses() != null && today.isAfter(s.getCloses()) && s.getOutgoing() == null) {
            s.setStatus(TrainerSearch.CLOSED); // StaffRoles.ensure appoints a man to the empty post
        }
    }

    // ------------------------------------------------------------------------------------------------ applicants

    private static void drawApplicants(SaveGame game, Club club, TrainerSearch s, LocalDateTime today,
            RandomSource root) {
        Profession post = postOf(s.getPost());
        String stream = "trn:applicants:" + streamPart(s.getPost()) + keyOf(club) + ":" + today.toLocalDate();
        RandomSource rng = root.fork(stream);
        List<Person> pool = new ArrayList<>();
        Person owner = game.getOwner();
        for (Person p : game.getAllPersons()) {
            if (p != null && p != owner && p.getId() != null && p.getCurrentClubId() == null
                    && p.getPrimaryProfession() != null && post.getId().equals(p.getPrimaryProfession().getId())
                    && !hasDismissed(game, club, p.getId())
                    && sameCountry(club, p) // ARG67R-07: an Argentine club's market is its own country's men
                    && !com.rndmodgames.futtoboru.engine.internationals.NationalStaff.employs(game, p.getId())) { // NAT-16
                pool.add(p);
            }
        }
        pool.sort((a, b) -> Long.compare(a.getId(), b.getId()));
        int n = MIN_APPLICANTS + rng.nextInt(APPLICANTS_SPAN);
        for (int i = 0; i < n; i++) {
            Person man;
            if (!pool.isEmpty() && rng.nextDouble() < FROM_MARKET) {
                man = pool.remove(rng.nextInt(pool.size()));
            } else {
                man = StaffRoles.generate(game, club, post, today, root, stream + ":new:" + i);
            }
            s.getApplicants().add(man.getId());
            s.getAsks().add(askOf(club, man, s.getPost()));
        }
        ensureModestMan(game, club, s, post, today, root, stream);
        // TRN-02: trainers; ARG68-17: a club searching because its man was poached does not poach in turn (no chain)
        Club from = Profession.TRAINER.equals(s.getPost()) && !TrainerSearch.REASON_LEFT.equals(s.getReason())
                ? poachTarget(game, club, s, today) : null;
        if (from != null && root.fork("trn:poach:" + keyOf(club) + ":" + today.toLocalDate()).nextDouble() < POACH_CHANCE) {
            Person man = StaffRoles.trainerOf(game, from);
            s.getApplicants().add(man.getId());
            s.getAsks().add(Math.max(SIXPENCE, (int) Math.round(askOf(club, man) * POACH_PREMIUM / SIXPENCE) * SIXPENCE));
            s.setPoached(man.getId(), from.getId());
        }
        s.setApplicantsIn(true);
    }

    /** ARG67R-07: true when the man is of the club's country (or either is unknown): no English trainer lands in Adrogué */
    private static boolean sameCountry(Club club, Person man) {
        return club.getCountry() == null || man.getCountry() == null
                || java.util.Objects.equals(club.getCountry().getDataId(), man.getCountry().getDataId());
    }

    /** @return true when the wage (engine pence a week) is within the committee's band, the one the secretary may agree alone */
    static boolean withinBand(Club club, int askPence) {
        return com.rndmodgames.futtoboru.engine.finances.BookMoney.toBooks(club, Shortlists.pounds(askPence))
                .compareTo(Committee.bandWeekly(club)) <= 0;
    }

    /** @return the dearest wage (engine pence a week, sixpences) within the club's band; a sixpence at the least */
    static int bandAsk(Club club) {
        BigDecimal pounds = com.rndmodgames.futtoboru.engine.finances.BookMoney.toPounds(club, Committee.bandWeekly(club));
        int pence = pounds.multiply(BigDecimal.valueOf(240)).intValue() / SIXPENCE * SIXPENCE;
        pence = Math.max(SIXPENCE, pence);
        while (pence > SIXPENCE && !withinBand(club, pence)) {
            pence -= SIXPENCE;
        }
        return pence;
    }

    /**
     * STAFF-HIRE-2 (D31): a short list always holds one man the committee accepts without a vote: when no applicant asks
     * within the club's band, an older or local man content with the band is added (his ask is the band, read from the
     * club's own committee and money, no era or country literal). Any club alike: the AI's search is this draw too.
     */
    private static void ensureModestMan(SaveGame game, Club club, TrainerSearch s, Profession post, LocalDateTime today,
            RandomSource root, String stream) {
        for (int ask : s.getAsks()) {
            if (withinBand(club, ask)) {
                return;
            }
        }
        Person man = StaffRoles.generate(game, club, post, today, root, stream + ":modest");
        s.getApplicants().add(man.getId());
        s.getAsks().add(Math.min(askOf(club, man, s.getPost()), bandAsk(club)));
    }

    /**
     * STAFF-HIRE-2: why the committee turned a man down and what it would pay: his ask, the most it pays a week
     * (the band, in the club's money) and a word to look for a cheaper man.
     */
    public static String refusalText(SaveGame game, Club club, String post, Long personId, Outcome out) {
        TrainerSearch s = searchOf(game, club, post);
        int i = s != null && personId != null ? s.getApplicants().indexOf(personId) : -1;
        BigDecimal band = out != null && out.vote() != null && out.vote().bandWeekly() != null ? out.vote().bandWeekly()
                : Committee.bandWeekly(club);
        String ask = i < 0 ? "-" : com.rndmodgames.futtoboru.engine.finances.BookMoney.careerText(
                com.rndmodgames.futtoboru.engine.finances.BookMoney.toBooks(club, Shortlists.pounds(s.getAsks().get(i))));
        return LanguageModLoader.format("staff_hire_refused", ask,
                com.rndmodgames.futtoboru.engine.finances.BookMoney.careerText(band));
    }

    /**
     * TRN-02: the smaller club (a lower wage band, no search of its own) whose capable trainer would answer this
     * club's advert: the best such man (ties by id), or null.
     */
    static Club poachTarget(SaveGame game, Club club, TrainerSearch s) {
        return poachTarget(game, club, s, null);
    }

    static Club poachTarget(SaveGame game, Club club, TrainerSearch s, LocalDateTime today) {
        BigDecimal band = Committee.bandWeekly(club);
        Club best = null;
        int bestSkill = -1;
        long bestId = Long.MAX_VALUE;
        for (Club other : ContractManager.uniqueClubs(game)) {
            if (other == club || other.getId() == null || Committee.bandWeekly(other).compareTo(band) >= 0
                    || searchOf(game, other) != null || changedRecently(game, other, today)) { // ARG68-17
                continue;
            }
            Person man = StaffRoles.trainerOf(game, other);
            if (man == null || man.getId() == null || s.getApplicants().contains(man.getId())
                    || hasDismissed(game, club, man.getId())) {
                continue;
            }
            int skill = skillOf(man);
            if (skill >= POACH_MIN_SKILL && (skill > bestSkill || (skill == bestSkill && man.getId() < bestId))) {
                best = other;
                bestSkill = skill;
                bestId = man.getId();
            }
        }
        return best;
    }

    /** @return true while the drawn man is still his club's trainer and that club has not opened a search itself */
    private static boolean poachable(SaveGame game, TrainerSearch s, Person man) {
        Club from = s.getPoachedFrom() != null ? game.getClubById(s.getPoachedFrom()) : null;
        return man != null && from != null && StaffRoles.trainerOf(game, from) == man && searchOf(game, from) == null;
    }

    /**
     * TRN-02: the man gives his club a week's notice and leaves it for a bigger one; his old club changes its trainer
     * by the same path (an AI club advertises at once, the player reads a letter).
     *
     * @return the day he is free
     */
    private static LocalDateTime leaves(SaveGame game, Club from, Person man, Club to, LocalDateTime today) {
        LocalDateTime free = today.plusDays(NOTICE_DAYS);
        TrainerSearch s = new TrainerSearch(from.getId(), today, today.plusDays(NOTICE_DAYS + SEARCH_DAYS));
        s.setNoticeEnds(free);
        s.setOutgoing(man.getId());
        s.setReason(TrainerSearch.REASON_LEFT);
        s.setLeftFor(to.getId());
        game.getTrainerSearches().add(s);
        Log.info(Log.ENGINE_JOBS, "TrainerHiring", fullName(man) + " leaves " + from.getName() + " for " + to.getName());
        if (from == game.getCurrentClub()) {
            leftLetter(game, from, man, to, today, free);
        } else {
            advertise(game, from, today);
            news(game, from, today, "trainer_rival_left", LetterTokens.club(from),
                    LetterTokens.person(man, fullName(man)), LetterTokens.club(to));
        }
        return free;
    }

    /** A man's skill as a share (0 to 1): his physical skill mostly, his technical a little. */
    static double skillShare(Person man) {
        StaffJudgement j = man.getJudgement();
        double mid = (StaffJudgement.MIN + StaffJudgement.MAX) / 2.0;
        double v = j != null ? (j.getPhysical() * 3 + j.getTechnical()) / 4.0 : mid;
        double f = (v - StaffJudgement.MIN) / (StaffJudgement.MAX - StaffJudgement.MIN);
        return Math.max(0, Math.min(1, f));
    }

    /** What he asks a week, in pence: a placeholder band by skill; at Everton a middling man asks the sourced wage. */
    static int askOf(Club club, Person man) {
        return askOf(club, man, Profession.TRAINER);
    }

    /** NAT-16: what a man asks a week for a post at a body with no club (the same band, no club's wage book) */
    public static int askFor(Person man, String post) {
        return askOf(new Club(), man, post);
    }

    /** MGR-09: what a man asks for a post: the trainer's band by his skill for that post (placeholder, D30) */
    static int askOf(Club club, Person man, String post) {
        if (!Profession.TRAINER.equals(post)) {
            double pence = ASK_MIN_PENCE + StaffPosts.share(man, post) * ASK_SPAN_PENCE;
            return Math.max(SIXPENCE, (int) Math.round(pence / SIXPENCE) * SIXPENCE);
        }
        double f = skillShare(man);
        double pence = EVERTON.equals(club.getDataId()) ? EVERTON_PENCE + (f - 0.5) * ASK_SPAN_PENCE * 0.7
                : ASK_MIN_PENCE + f * ASK_SPAN_PENCE;
        return Math.max(SIXPENCE, (int) Math.round(pence / SIXPENCE) * SIXPENCE);
    }

    /** An AI club's committee: the best applicant it will pay for, the day they arrive (the player's path, no letter). */
    private static void aiChoose(SaveGame game, Club club, TrainerSearch s, LocalDateTime today) {
        List<Person> ranked = new ArrayList<>();
        for (Long id : s.getApplicants()) {
            Person p = personById(game, id);
            if (p != null) {
                ranked.add(p);
            }
        }
        String post = s.getPost();
        ranked.sort((a, b) -> {
            int c = Double.compare(StaffPosts.share(b, post), StaffPosts.share(a, post));
            return c != 0 ? c : Long.compare(a.getId(), b.getId());
        });
        for (Person p : ranked) {
            if (engage(game, club, post, p.getId(), today).result() == Result.ENGAGED) {
                return;
            }
        }
    }

    // ------------------------------------------------------------------------------------------------- the words

    /** @return the bundle key of a man's quality in period words (the trainer scale) */
    public static String skillKey(Person man) {
        return Training.trainerKey(skillOf(man));
    }

    /** @return the skill behind a man's trainer words (his physical judgement; the middle of the scale without one) */
    public static int skillOf(Person man) {
        StaffJudgement j = man != null ? man.getJudgement() : null;
        return j != null ? j.getPhysical() : (StaffJudgement.MIN + StaffJudgement.MAX) / 2;
    }

    /** "Name, 41 years: a capable trainer, who likes a fast man. Asks 30s 5d a week." */
    public static String describe(SaveGame game, Person man, int askPence) {
        return LetterTokens.strip(describeMarked(game, man, askPence));
    }

    /** LINK-ALL-03: the applicant's line with his name marked for the letter */
    public static String describeMarked(SaveGame game, Person man, int askPence) {
        StaffJudgement j = man.getJudgement();
        String bias = LanguageModLoader.getValue(biasKey(j != null ? j.getBias() : null));
        LocalDateTime now = game.getGameDate();
        long age = man.getBirthDate() != null && now != null ? ChronoUnit.YEARS.between(man.getBirthDate(), now) : 0;
        return LanguageModLoader.format("trainer_applicant_line", LetterTokens.person(man,
                ((man.getName() != null ? man.getName() : "") + " "
                        + (man.getLastname() != null ? man.getLastname() : "")).trim()), age,
                LanguageModLoader.getValue(skillKey(man)), bias, Money.format(wage(askPence)));
    }

    /** TRN-02: the reason the search opened, in words ("after a poor season"). */
    public static String reasonText(SaveGame game, TrainerSearch s) {
        if (TrainerSearch.REASON_LEFT.equals(s.getReason())) {
            Club to = s.getLeftFor() != null ? game.getClubById(s.getLeftFor()) : null;
            return LanguageModLoader.format("trainer_reason_left", to != null ? to.getName() : "?");
        }
        switch (s.getReason()) {
        case TrainerSearch.REASON_POOR_SEASON:
            return LanguageModLoader.getValue("trainer_reason_poor_season");
        case TrainerSearch.REASON_WEAK:
            return LanguageModLoader.getValue("trainer_reason_weak");
        default:
            return LanguageModLoader.getValue("trainer_reason_committee");
        }
    }

    /** TRN-02: a man on the market, the club that let him go, when, and why. */
    public record MarketMan(Person man, Club club, LocalDateTime when, String why) {
    }

    /**
     * TRN-02: the trainers out of work whom a club dismissed, the latest first (at most {@code max}), each with the
     * club, the day and the reason: the market any club's advert draws on.
     */
    public static List<MarketMan> market(SaveGame game, int max) {
        List<MarketMan> out = new ArrayList<>();
        if (game == null) {
            return out;
        }
        List<TrainerSearch> all = new ArrayList<>(game.getTrainerSearches());
        java.util.Collections.reverse(all);
        java.util.Set<Long> seen = new java.util.HashSet<>();
        for (TrainerSearch s : all) {
            if (out.size() >= max) {
                break;
            }
            Long id = s != null ? s.getDismissedId() : null;
            if (id == null || !seen.add(id) || id.equals(s.getOutgoing())) {
                continue; // none, listed already, or still serving his notice
            }
            Person man = personById(game, id);
            if (man == null || man.getCurrentClubId() != null) {
                continue;
            }
            out.add(new MarketMan(man, game.getClubById(s.getClub()), s.getOpened(), reasonText(game, s)));
        }
        return out;
    }

    /** TRN-02: the market line: "Name: a capable trainer; let go by Stoke on 1 May 1889, after a poor season." */
    public static String marketLine(MarketMan m) {
        return LanguageModLoader.format("trainer_market_line", fullName(m.man()),
                LanguageModLoader.getValue(skillKey(m.man())), m.club() != null ? m.club().getName() : "?",
                m.when() != null ? GameFormat.mediumDate(m.when().toLocalDate()) : "?", m.why());
    }

    /** TRN-02: the applicant who is another club's trainer, in words, or null for any other man. */
    public static String poachNote(SaveGame game, TrainerSearch s, Long personId) {
        if (personId == null || !personId.equals(s.getPoached())) {
            return null;
        }
        Club from = s.getPoachedFrom() != null ? game.getClubById(s.getPoachedFrom()) : null;
        return LanguageModLoader.format("trainer_poach_note", from != null ? from.getName() : "?");
    }

    public static String fullName(Person man) {
        return ((man.getName() != null ? man.getName() : "") + " " + (man.getLastname() != null ? man.getLastname() : ""))
                .trim();
    }

    private static String biasKey(String bias) {
        if (bias == null) {
            return "trainer_bias_none";
        }
        switch (bias) {
        case StaffJudgement.BIAS_PACE:
            return "trainer_bias_pace";
        case StaffJudgement.BIAS_SIZE:
            return "trainer_bias_size";
        case StaffJudgement.BIAS_LOCAL:
            return "trainer_bias_local";
        case StaffJudgement.BIAS_SCOTS:
            return "trainer_bias_scots";
        case StaffJudgement.BIAS_FLAIR:
            return "trainer_bias_flair";
        default:
            return "trainer_bias_none";
        }
    }

    private static BigDecimal wage(int pence) {
        return Shortlists.pounds(pence);
    }

    // ------------------------------------------------------------------------------------------------- the letter

    /** The applicants arrive by letter; it needs a reply until the post is filled or the committee gives up. */
    private static void letter(SaveGame game, Club club, TrainerSearch s, LocalDateTime now) {
        if (!Profession.TRAINER.equals(s.getPost())) {
            StaffPosts.letter(game, club, s, now); // MGR-09: a coaching post's applicants, a letter of their own
            return;
        }
        StringBuilder lines = new StringBuilder();
        for (int i = 0; i < s.getApplicants().size(); i++) {
            Person p = personById(game, s.getApplicants().get(i));
            if (p != null) {
                lines.append("\n").append(describeMarked(game, p, s.getAsks().get(i)));
                String note = poachNote(game, s, p.getId());
                if (note != null) {
                    lines.append(" ").append(note);
                }
            }
        }
        Message m = new Message();
        m.setId(game.nextLetterId());
        m.setCategory(MessageCategory.RECRUITMENT);
        m.setMessageType(MSG_APPLICANTS);
        m.setPriority(MessagePriority.NORMAL);
        m.setTitle(LanguageModLoader.getValue("trainer_letter_title"));
        LetterTokens.set(m, LanguageModLoader.format("trainer_letter_body", LetterTokens.club(club), lines.toString()));
        m.setMessageTime(now);
        m.setActionData(club.getId());
        m.setActionScreen(GameScreenId.TRAINING);
        m.setIsRead(false);
        m.setIsDeleted(false);
        ReplyMarks.mark(m, s.getCloses() != null ? s.getCloses().toLocalDate() : now.toLocalDate().plusDays(SEARCH_DAYS));
        game.getAllMessages().add(m);
        s.setLetter(m.getId());
    }

    public static final String MSG_ENGAGED = "TRAINER_ENGAGED";

    /**
     * NAC67-38: the player's club has a new trainer: a letter naming him, the club he comes from (his own, or "the
     * market" for a man out of work) and the wage a week the committee agreed.
     */
    static void engagedLetter(SaveGame game, Club club, Person man, TrainerSearch s, LocalDateTime now) {
        Club from = s.getPoachedFrom() != null ? game.getClubById(s.getPoachedFrom()) : null;
        String where = from != null ? LanguageModLoader.format("trainer_engaged_from", LetterTokens.club(from))
                : LanguageModLoader.getValue("trainer_engaged_market");
        String terms = com.rndmodgames.futtoboru.engine.finances.BookMoney.careerText(
                com.rndmodgames.futtoboru.engine.finances.BookMoney.toBooks(club,
                        Shortlists.pounds(s.getEngagedPence())));
        Message m = message(game, MSG_ENGAGED, MessagePriority.NORMAL, now);
        m.setTitle(LanguageModLoader.getValue("trainer_engaged_title"));
        LetterTokens.set(m, LanguageModLoader.format("trainer_engaged_body", LetterTokens.club(club),
                LetterTokens.person(man, fullName(man)), where, terms));
        m.setActionData(club.getId());
        m.setActionScreen(GameScreenId.TRAINING);
        game.getAllMessages().add(m);
    }

    /** TRN-02: the player's trainer leaves for a bigger club: a letter, the post to fill from the Training page. */
    private static void leftLetter(SaveGame game, Club club, Person man, Club to, LocalDateTime now, LocalDateTime free) {
        Message m = message(game, MSG_LEFT, MessagePriority.NORMAL, now);
        m.setTitle(LanguageModLoader.getValue("trainer_left_title"));
        LetterTokens.set(m, LanguageModLoader.format("trainer_left_body", LetterTokens.club(club),
                LetterTokens.person(man, fullName(man)), LetterTokens.club(to),
                GameFormat.mediumDate(free.toLocalDate())));
        m.setActionData(club.getId());
        m.setActionScreen(GameScreenId.TRAINING);
        game.getAllMessages().add(m);
    }

    /**
     * ENGREV-07: a rival's trainer change. Only a club in the player's own league is a letter in the inbox (the cap folds
     * the surplus); every other club's change goes to the week's news digest only, with no letter (FIX-ARGREV-10).
     */
    private static void news(SaveGame game, Club rival, LocalDateTime now, String key, Object... args) {
        if (game.getCurrentClub() == null || !sameCountryClubs(game.getCurrentClub(), rival)) {
            return; // SCO65-04: a rival trainer of another country's league is no news to this career
        }
        Message m = message(game, MSG_RIVAL, MessagePriority.LOW, now);
        // ARGMD-03: a letter counts against the week's cap whether the weekly cap later folds it or not; a digest-only
        // note is never a letter, so it carries its own title and is not counted
        boolean digestOnly = !inPlayersLeague(game, rival)
                || rivalLettersThisWeek(game, m, now.toLocalDate()) >= RIVAL_LETTERS_PER_WEEK;
        if (digestOnly) {
            m.setTitle(LanguageModLoader.getValue("trainer_rival_digest_title"));
        } else {
            m.setTitle(LanguageModLoader.getValue("trainer_rival_title"));
        }
        LetterTokens.set(m, LanguageModLoader.format(key, args)); // LINK-ALL-03: callers mark the names
        m.setActionScreen(GameScreenId.TRAINING);
        game.getAllMessages().add(m);
        if (digestOnly) {
            com.rndmodgames.futtoboru.engine.messages.InboxBudget.digestOnly(game, m, now.toLocalDate());
        }
    }

    /** SCO65-04: true when both clubs are of one country (or either is unknown) */
    static boolean sameCountryClubs(Club a, Club b) {
        if (b != null && b.isPlaceholderEntrant()) {
            return false; // NAC67-30: "Champions of Malta" is no rival of any club
        }
        return a.getCountry() == null || b == null || b.getCountry() == null
                || java.util.Objects.equals(a.getCountry().getDataId(), b.getCountry().getDataId());
    }

    /** ARG67R-07: the rival-trainer letters (not {@code except}) of {@code today}'s week still in the tray */
    private static int rivalLettersThisWeek(SaveGame game, Message except, java.time.LocalDate today) {
        java.time.LocalDate from = com.rndmodgames.futtoboru.engine.messages.InboxBudget.weekStart(today);
        int n = 0;
        for (Message o : game.getAllMessages()) {
            if (o != null && o != except && MSG_RIVAL.equals(o.getMessageType()) && !digestTitle(o)
                    && o.getMessageTime() != null && !o.getMessageTime().toLocalDate().isBefore(from)) {
                n++;
            }
        }
        return n;
    }

    /** ARGMD-03: true for a rival note that went straight to the digest (never a letter, never counted) */
    private static boolean digestTitle(Message o) {
        return o.getFoldedInto() != null && o.getTitle() != null
                && o.getTitle().equals(LanguageModLoader.getValue("trainer_rival_digest_title"));
    }

    /** @return true when the club plays in the same league as the player's club */
    static boolean inPlayersLeague(SaveGame game, Club rival) {
        com.rndmodgames.futtoboru.data.League mine = Leagues.of(game, game.getCurrentClub());
        com.rndmodgames.futtoboru.data.League theirs = rival != null ? Leagues.of(game, rival) : null;
        return mine != null && theirs != null && (mine == theirs
                || (mine.getId() != null && mine.getId().equals(theirs.getId())));
    }

    private static Message message(SaveGame game, String type, MessagePriority priority, LocalDateTime now) {
        Message m = new Message();
        m.setId(game.nextLetterId());
        m.setCategory(MessageCategory.JOB);
        m.setMessageType(type);
        m.setPriority(priority);
        m.setMessageTime(now);
        m.setIsRead(false);
        m.setIsDeleted(false);
        return m;
    }

    /** BUG-01: the applicants' letter is answered once the post is filled or the search is over (or he reads none). */
    public static boolean answered(SaveGame game, Message m) {
        Object club = m.getActionData();
        TrainerSearch s = club instanceof Long ? searchOf(game, game.getClubById((Long) club)) : null;
        return s == null || s.getEngaged() != null || (s.isApplicantsIn() && s.getVoted().size() >= s.getApplicants().size());
    }

    // ----------------------------------------------------------------------------------------------------- helpers

    /** @return true when this club's committee dismissed that man (it does not take him back) */
    static boolean hasDismissed(SaveGame game, Club club, Long personId) {
        for (TrainerSearch s : game.getTrainerSearches()) {
            if (s != null && club.getId().equals(s.getClub()) && personId.equals(s.getDismissedId())) {
                return true;
            }
        }
        return false;
    }

    static String keyOf(Club club) {
        return club.getDataId() != null ? club.getDataId() : "id" + club.getId();
    }

    public static Person personById(SaveGame game, Long id) {
        if (id == null) {
            return null;
        }
        for (Person p : game.getAllPersons()) {
            if (p != null && id.equals(p.getId())) {
                return p;
            }
        }
        return null;
    }
}
