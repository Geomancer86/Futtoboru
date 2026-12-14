package com.rndmodgames.futtoboru.engine.committee;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.rndmodgames.futtoboru.engine.messages.LetterTokens;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.CommitteeMember;
import com.rndmodgames.futtoboru.data.CommitteeMover;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.engine.country.CountryContext;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.LeagueStandingRow;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.MatchIncome;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.system.newgame.Backgrounds;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.data.recruitment.WageRecord;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.jobs.ClubStaffManager;
import com.rndmodgames.futtoboru.engine.career.Honours;
import com.rndmodgames.futtoboru.engine.season.SeasonVerdicts;
import com.rndmodgames.futtoboru.engine.jobs.SecretaryFame;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.finances.BudgetManager;
import com.rndmodgames.futtoboru.engine.simulation.LeagueStandingsManager;
import com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.generators.NameGenerator;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.futtoboru.system.newgame.DifficultyDial;
import com.rndmodgames.localization.LanguageModLoader;


import com.rndmodgames.futtoboru.engine.contracts.SeasonWindow;

/**
 * G-05: every club's committee, every game day (D31: AI clubs the same as the player's).
 *
 * <ul>
 * <li>A club gets its committee on its first game day: a president, a treasurer and two to four committee men,
 * seeded per club ({@code fork("committee:<club>")}).</li>
 * <li>At the start of each season (the calendar's April turn once the League table is final, or the first game
 * day) it sets the season's expectations from
 * the club's size (ground and balance, ranked in its League), last season's place and its balance: finish in the
 * top N, keep the balance in credit (or reduce the debt), a Cup tie for the leading clubs. The player's club gets
 * the letter.</li>
 * <li>Each week the confidence in the secretary(-manager) moves with the week's results, the League place against
 * the target, the gates and the balance (a little seeded mood, {@code fork("committee-week:<club>:<day>")}). When
 * the League season is over (a club outside the League: when the calendar turns) the expectations are judged.</li>
 * <li>Low confidence brings a warning, then a final warning, then dismissal: the secretary leaves the club (an AI
 * club has a new secretary the next day); the player becomes a job seeker.</li>
 * <li>BUG-11: the judged man is the club's secretary ({@link #judgedId}): the player at his own club whatever his
 * post is called, an AI club's secretary.</li>
 * </ul>
 * All thresholds and weights are placeholders (D30): nothing about committee tempers is sourced yet.
 */
public final class CommitteeManager {

    public static final String MSG_EXPECTATIONS = "COMMITTEE_EXPECTATIONS";
    public static final String MSG_PRAISE = "COMMITTEE_PRAISE";
    /** RIV-01b: the letter of a derby week */
    public static final String MSG_DERBY = "COMMITTEE_DERBY";
    public static final String MSG_WARNING = "COMMITTEE_WARNING";
    public static final String MSG_FINAL_WARNING = "COMMITTEE_FINAL_WARNING";
    public static final String MSG_RELIEVED = "COMMITTEE_RELIEVED";
    public static final String MSG_REVIEW = "COMMITTEE_REVIEW";
    public static final String MSG_DISMISSAL = "COMMITTEE_DISMISSAL";

    /** Placeholders (D30). */
    static final int START_CONFIDENCE = 60;
    /** Each week the confidence moves 1/{@link #DRIFT_DIVISOR} of the way back to this. */
    static final int NEUTRAL_CONFIDENCE = 50;
    static final int DRIFT_DIVISOR = 8;
    static final int REVIEW_DAYS = 7;
    static final int WARNING_BELOW = 40;
    static final int FINAL_WARNING_BELOW = 32;
    static final int FINAL_WARNING_AFTER_DAYS = 21;
    static final int DISMISS_BELOW = 25;
    static final int DISMISS_AFTER_DAYS = 14;
    /** DIFF-02: the places of one band of {@code committee.target} (placeholder, D30) */
    static final int BAND_PLACES = 2;
    static final int RELIEVED_AT = 45;
    /** FIX-AIMONEY: what a week with money in hand ({@link #moneyInHand}) adds to the confidence (placeholder, D30) */
    static final int MONEY_IN_HAND_WEIGHT = 1;
    /** FAN-02: what a warm or a cross crowd adds or takes from a week's confidence (placeholder, D30) */
    static final int SUPPORTERS_WEIGHT = 1;
    /**
     * FIX-AGM, DISMISS-1891: a secretary this many days in post or fewer (a little under half a season) is not judged
     * on the season's review nor turned away at the annual meeting: his own weeks already moved the confidence.
     */
    public static final int NEW_MAN_DAYS = 150;
    static final int PRAISE_AT = 80;
    static final int PRAISE_EVERY_DAYS = 56;
    static final int LEAGUE_GAMES_BEFORE_PLACE_COUNTS = 4;
    // ARG-PLAY-2: a League season still running when the calendar turns is waited for until 1 July, and a club
    // outside the League sets its season's expectations on 1 August (SeasonWindow.leagueWaitEnds / preseasonStart)

    static final String[] OCCUPATIONS = { "mill_owner", "publican", "brewer", "solicitor", "schoolmaster", "doctor",
            "merchant", "manufacturer", "clergyman", "shopkeeper", "colliery_agent", "builder" };

    private CommitteeManager() {
    }

    /** One game day for every club (after the day's competitions, before the job market's day). */
    public static void daily(SaveGame game, RandomSource root, ClubStaffManager staff, MessageManager messages) {
        if (game == null || game.getGameDate() == null || game.getAllClubs() == null || root == null) {
            return;
        }
        SecretaryFame.monthly(game); // CAREER-02: out of work, a name slowly fades
        com.rndmodgames.futtoboru.engine.jobs.Succession.monthly(game, root, staff, messages); // CAREER-12: retirements, succession
        Map<Long, List<Club>> tables = new HashMap<>();
        for (Club club : new ArrayList<>(game.getAllClubs())) {
            if (club != null && club.getId() != null
                    && !com.rndmodgames.futtoboru.engine.era.ClubDissolution.dissolved(game, club)) {
                day(game, club, root, staff, messages, tables);
            }
        }
    }

    static void day(SaveGame game, Club club, RandomSource root, ClubStaffManager staff, MessageManager messages,
            Map<Long, List<Club>> tables) {
        LocalDateTime today = game.getGameDate();
        ClubCommittee c = ensure(game, club, root);
        startBand(game, club, c); // SIGN-E2E: a band before the first expectations
        boolean ours = club == game.getCurrentClub();
        int year = footballYear(today);
        League league = leagueOf(game, club);

        Long holder = judgedId(game, club);
        if (!Objects.equals(holder, c.getSecretaryId())) {
            // a new secretary starts afresh
            c.setSecretaryId(holder);
            c.setSecretarySince(holder != null ? today : null);
            // CAREER-07: the player's background is the committee's first impression of him
            // (CAREER-07, D31: the same for an AI club's secretary)
            Person man = null;
            if (holder != null) {
                Person owner = game.getOwner();
                if (owner != null && holder.equals(owner.getId())) {
                    man = owner;
                } else {
                    for (Person p : game.getAllPersons()) {
                        if (holder.equals(p.getId())) {
                            man = p;
                            break;
                        }
                    }
                }
            }
            // CAREER-12: a successful predecessor leaves his successor a little goodwill (once, at his first day);
            // CAREER-11: a man without the club's language starts with a first-season handicap
            c.setConfidence(clamp(START_CONFIDENCE + (man != null ? Backgrounds.of(man).committee() + man.getLegacyTrust()
                    + com.rndmodgames.futtoboru.system.newgame.RpgPicks.committeeStart(man) : 0) // DIFF-04: Patron's friend
                    - (man != null ? com.rndmodgames.futtoboru.engine.career.CareerLanguages.firstSeasonHandicap(club, man) : 0)));
            c.setWarnings(0);
            c.setLastWarning(null);
            int pressStart = com.rndmodgames.futtoboru.system.newgame.RpgPicks.pressStart(man); // DIFF-04: Silver tongue
            if (pressStart != 0) {
                c.press().setBaseline(pressStart);
            }
        }

        // ASM-08 (D31): the player's stand (and every AI club's slates) at the club's election, on its dated day; first,
        // so that the same day's confidence vote below cannot dismiss him before his own vote is held and answered
        com.rndmodgames.futtoboru.engine.era.ClubBoardElection.day(game, club, today, root);

        // MGR-12: a comision directiva's socios vote on its election day (may seat a new comision, dismiss the top post)
        if (ComisionElections.day(game, club, c, today, root, staff)) {
            holder = judgedId(game, club);
        }

        boolean newSeason = c.getSeasonYear() == null || c.getSeasonYear() < year;
        RouteGoals.closeSeason(game, club, c, year, today, ours, messages); // ARG67-10b: no dangling objective
        if (newSeason && c.getSeasonYear() != null && !Objects.equals(c.getReviewedYear(), c.getSeasonYear())) {
            if (leagueSeasonPending(league, c.getSeasonYear()) && today.toLocalDate().isBefore(SeasonWindow.leagueWaitEnds(today.getYear()))) {
                newSeason = false; // the League season runs into April: judge it when its table is final
            } else if (finalsPending(club, today)) {
                newSeason = false; // CUP65-09: a cup tie or final still to play: judge the season after it
            } else {
                review(game, club, c, today, ours, messages);
            }
        }
        if (newSeason && readyForExpectations(league, year, today)) {
            if (c.getSeasonYear() != null) {
                c.setConfidence(50 + (c.getConfidence() - 50) / 2); // a new season tempers the mood
            }
            setExpectations(game, club, c, year, today);
            c.setLastReview(today);
            if (ours && messages != null) {
                // FS-01b: the new game's first letter was the day-one welcome; this one carries the expectations
                messages.deliverMessage(expectationsLetter(game, club, c, today));
            }
        } else if (!newSeason && !Objects.equals(c.getReviewedYear(), c.getSeasonYear())
                && leagueSeasonOver(league, c.getSeasonYear()) && !finalsPending(club, today)) {
            review(game, club, c, today, ours, messages);
        }

        if (c.getLastReview() == null) {
            c.setLastReview(today);
        }
        if (ours && messages != null) {
            derbyLetter(game, club, c, today, messages); // RIV-01b
        }
        RouteGoals.daily(game, club, c, today, ours, messages); // ARG67-10: qualified or missed, once
        if (ChronoUnit.DAYS.between(c.getLastReview(), today) < REVIEW_DAYS) {
            return;
        }
        LocalDateTime from = c.getLastReview();
        c.setLastReview(today);
        com.rndmodgames.futtoboru.engine.fans.Supporters.weekly(game, club, league, from, today, tables); // FAN-01
        if (holder == null) {
            return; // nobody to judge
        }
        List<CommitteeMover> movers = new ArrayList<>();
        int delta = weeklyDelta(club, league, c, from, today, tables, movers,
                m -> com.rndmodgames.futtoboru.engine.fans.Derbies.isDerby(game, m));
        // RET-02g: a man let go against the advice who has done well elsewhere is held against the secretary
        delta -= com.rndmodgames.futtoboru.engine.contracts.RetainedMemory.weekly(game, club, c, today, movers);
        // SUCC-11: the old man on the committee backs (or, disgraced, weighs on) the player's man for his first seasons
        Person judged = game.getOwner();
        if (judged != null && judged.getId() != null && judged.getId().equals(holder)) {
            delta += com.rndmodgames.futtoboru.engine.jobs.SuccessionCare.backingWeekly(judged, today, movers);
        }
        c.addMovers(byWeight(movers)); // WHY-01a: what moved them, kept for the Committee screen
        int mood = root.fork("committee-week:" + key(club) + ":" + today.toLocalDate()).nextInt(3) - 1;
        // a quiet week: the committee drifts back towards an even temper
        int drift = (int) Math.round((NEUTRAL_CONFIDENCE - c.getConfidence()) / (double) DRIFT_DIVISOR);
        c.setConfidence(clamp(c.getConfidence() + delta + mood + drift));
        judge(game, club, c, today, ours, staff, messages);
    }

    /**
     * BUG-11: the man the committee judges, the club's secretary: the player at his own club, whatever his post is
     * called (a new career's secretary; an old save's manager or director); an AI club's secretary (R-09: every club
     * has one). MGR-03b: the club's top post ({@code StaffRoles.topPostOf}), so while the secretary's post is empty
     * an old save's manager (a secretary-manager) is judged.
     *
     * @return his id, or null (nobody to judge: the day after a dismissal)
     */
    public static Long judgedId(SaveGame game, Club club) {
        Person owner = game.getOwner();
        if (owner != null && owner.getId() != null && club == game.getCurrentClub()) {
            return owner.getId();
        }
        Person top = com.rndmodgames.futtoboru.engine.recruitment.StaffRoles.topPostOf(game, club);
        return top != null ? top.getId() : null;
    }

    // ------------------------------------------------------------------------------------------ the committee

    /**
     * FIX-RED2: every club's committee, made at the new game's setup and on loading a save without one, so no vote
     * ever falls on a club with no committee. The same seeded forks as {@link #ensure}: the members are those the
     * club's first day would make. A committee with no members is seated again (FIX-RED3), with a warning.
     */
    public static void ensureAll(SaveGame game, RandomSource root) {
        if (game == null || game.getGameDate() == null || game.getAllClubs() == null || root == null) {
            return;
        }
        for (Club club : game.getAllClubs()) {
            if (club != null) {
                seat(game, club, root, false);
            }
        }
    }

    /**
     * FIX-RED4: the club's committee for a wage vote, made there when the club has none (a club joining mid-career,
     * a test fixture) or seated again when it is empty, with a warning; the root is the game's own (its seed), so the
     * members are those the setup or the first day would make.
     */
    public static ClubCommittee seated(SaveGame game, Club club) {
        RandomSource root = game != null && game.getSeed() != null ? RandomSource.seeded(game.getSeed())
                : DatabaseLoader.getRandom();
        return seat(game, club, root, true);
    }

    /**
     * FIX-RED6: the members {@link #ensure} would seat at the club, from a fresh source on the game's seed: nothing
     * stored, no stream drawn. Empty when there is no game seed (a preview makes no one up).
     */
    static List<CommitteeMember> previewMembers(SaveGame game, Club club) {
        if (game == null || game.getSeed() == null || club == null) {
            return List.of();
        }
        ClubCommittee scratch = new ClubCommittee();
        seatMembers(game, club, scratch, RandomSource.seeded(game.getSeed()));
        return scratch.getMembers();
    }

    /** The club's committee, made ({@link #ensure}) or an empty one seated again (FIX-RED3), with a warning. */
    static ClubCommittee seat(SaveGame game, Club club, RandomSource root, boolean warnMissing) {
        ClubCommittee c = club.getCommittee();
        if (c != null && c.getMembers().isEmpty()) {
            // FIX-RED3: a committee with nobody on it (a damaged or older save) would vote nothing: seated again
            Log.warn(Log.ENGINE_GAME, "CommitteeManager", "the committee of " + club.getName()
                    + " had no members: seated from its seed");
            seatMembers(game, club, c, root);
            return c;
        }
        if (c == null && warnMissing) {
            Log.warn(Log.ENGINE_GAME, "CommitteeManager", "a wage vote at " + club.getName()
                    + " found no committee: made from its seed");
        }
        return ensure(game, club, root);
    }

    /** @return the club's committee, made on its first day (seeded members) */
    public static ClubCommittee ensure(SaveGame game, Club club, RandomSource root) {
        if (club.getCommittee() != null) {
            return club.getCommittee();
        }
        ClubCommittee c = new ClubCommittee();
        c.setKind(CommitteeBodies.defaultKind(game, club)); // MGR-04: the country's body on the day it is seated
        seatMembers(game, club, c, root);
        c.setConfidence(START_CONFIDENCE);
        c.setWarnings(0);
        club.setCommittee(c);
        return c;
    }

    /**
     * SIGN-E2E (D31): every committee still without a wage band gets its start band ({@link #startBand}); the new
     * game calls it once the clubs' books are in their own money (after the pack's books), the day step on each day.
     */
    public static void startBands(SaveGame game) {
        if (game == null || game.getAllClubs() == null) {
            return;
        }
        for (Club club : game.getAllClubs()) {
            if (club != null && club.getCommittee() != null) {
                startBand(game, club, club.getCommittee());
            }
        }
    }

    /**
     * SIGN-E2E (D31): a committee seated before its first expectations (a career opening on 1 April, before the
     * season's League is drawn up) has its wage band from the first day, by the same rule as
     * {@link #setExpectations}: the dated band of its standing today, never below the middle of its contract band.
     * Before it the band stayed unset and read as the 1888 default (40s), so a 1965 board voted down every wage a
     * man of the day asks (£2 a week) until the summer: no signing could be made.
     */
    static void startBand(SaveGame game, Club club, ClubCommittee c) {
        if (c.getWageBandPence() != null || game == null || game.getGameDate() == null
                || DatabaseLoader.getInstance() == null) {
            return;
        }
        LocalDateTime today = game.getGameDate();
        ContractBand contract = ContractManager.bandOf(game, club, footballYear(today));
        if (contract == null || contract.getSeasonWageMax() == null || contract.getSeasonWageMax().signum() <= 0) {
            return; // the club's terms are not drawn up yet (mid-setup): its first day or first vote fills it
        }
        WageRecord band = DatabaseLoader.getInstance().getRecruitmentData() != null
                ? DatabaseLoader.getInstance().getRecruitmentData().band(standingNow(game, club), today.toLocalDate(),
                        club.getCountry() != null ? club.getCountry().getDataId() : null) : null;
        c.setWageBandPence(wageBandPence(club, band, contract));
    }

    /** The club's seeded members (president, treasurer, 2-4 committee men) added to {@code c}. */
    private static void seatMembers(SaveGame game, Club club, ClubCommittee c, RandomSource root) {
        seatFrom(game, club, c, root.fork("committee:" + key(club)));
    }

    /** MGR-12: the same seat drawn from {@code rng} (a new comision directiva's own stream). */
    static void seatFrom(SaveGame game, Club club, ClubCommittee c, RandomSource rng) {
        Country country = club.getCountry();
        int thisYear = game != null && game.getGameDate() != null ? game.getGameDate().getYear()
                : 1888; // a bare club with no game (a forecast): the first season's year
        // FIX-ARGREV-01: the country's own name pool and dated trades; England keeps its flat names and trade list
        java.util.List<String> trades = CommitteeTrades.tradesOf(country != null ? country.getDataId() : null, thisYear);
        int men = 4 + rng.nextInt(3); // president, treasurer, 2-4 committee men
        for (int i = 0; i < men; i++) {
            CommitteeMember m = new CommitteeMember();
            java.util.List<String[]> seated = new java.util.ArrayList<>(); // REV3-13: no two men of a body share a given name
            for (CommitteeMember other : c.getMembers()) {
                seated.add(new String[] { other.getName(), other.getLastname() });
            }
            String[] name = NameGenerator.generateDistinct(country, thisYear - 50, rng, seated);
            m.setName(name[0]);
            m.setLastname(name[1]);
            m.setRole(i == 0 ? CommitteeMember.PRESIDENT : i == 1 ? CommitteeMember.TREASURER : CommitteeMember.MEMBER);
            m.setOccupation(trades.isEmpty() ? OCCUPATIONS[rng.nextInt(OCCUPATIONS.length)]
                    : trades.get(rng.nextInt(trades.size())));
            m.setBirthYear(thisYear - 32 - rng.nextInt(34));
            m.setPatience(round2(rng.nextDouble()));
            m.setGenerosity(round2(rng.nextDouble()));
            c.getMembers().add(m);
        }
    }

    /**
     * The season a day belongs to, as the calendar has it (April turns it): 1888 = the 1888-89 season. This is the
     * season being prepared (editions, expectations); an event's season is {@link #seasonOf(SaveGame, LocalDateTime)}.
     */
    public static int footballYear(LocalDateTime day) {
        return SeasonWindow.yearOf(day, java.time.Month.APRIL); // ARG-PLAY-2: England's April turn; the calendar year
    }

    /**
     * FIX-FYEAR: the season a dated event counts in (an offence, a motion, a dismissal, an honour): up to the rollover
     * (1 May) an April day is the closing season's ({@link SeasonCalendar#playedSeasonOf}), never before the season
     * the game started in (a career opening on 1 April 1888 is in 1888-89 from its first day).
     */
    public static int seasonOf(SaveGame game, LocalDateTime day) {
        int played = SeasonCalendar.playedSeasonOf(day.toLocalDate());
        LocalDateTime start = game != null ? game.getGameStartDate() : null;
        return start != null ? Math.max(played, SeasonCalendar.startYearOf(start.toLocalDate())) : played;
    }

    // ------------------------------------------------------------------------------------------ expectations

    static void setExpectations(SaveGame game, Club club, ClubCommittee c, int year, LocalDateTime today) {
        c.setSeasonYear(year);
        BigDecimal balance = balance(club);
        c.setStartBalance(balance);
        c.setKeepBalancePositive(balance.signum() >= 0);

        League league = leagueOf(game, club);
        // FIX-ARGREV-07b: a division in sections is decided in the club's own zone: its size, rank and place
        com.rndmodgames.futtoboru.engine.season.LeagueSections.Zone zone = com.rndmodgames.futtoboru.engine.season.LeagueSections.zoneOf(league, club, today);
        List<Club> members = zone != null ? zone.view().getLeagueClubs()
                : league != null && league.getLeagueClubs() != null ? league.getLeagueClubs() : List.of();
        if (league == null) {
            c.setTargetPosition(null);
            c.setLeagueSize(null);
            c.setStanding("small");
            c.setCupTiesExpected(0);
        } else {
            int n = members.size();
            int sizeRank = sizeRank(club, members);
            Integer last = lastPosition(league, club, year - 1);
            int base = last != null ? (int) Math.round((sizeRank + last) / 2.0) : sizeRank;
            int asked = target(game, club, league, n, base, sizeRank);
            if (last == null) { // REV3-11: recent champions aim high from day one
                int ago = championAgo(club, year);
                if (ago > 0) {
                    asked = Math.min(asked, Math.min(n, ago == 1 ? CHAMPION_TARGET : CHAMPION_TARGET + 2));
                }
            }
            if (zone == null) {
                asked = Math.min(asked, survivalPlace(game, league, n, year)); // ARG68-12: an aim that names the drop
            }
            c.setTargetPosition(asked);
            c.setLeagueSize(n);
            c.setStanding(standingIn(game, league, club));
            // FIX-ARGREV-07: no cup tie asked in a season with no cup of the club's country (Copa Argentina 1965-68)
            c.setCupTiesExpected(com.rndmodgames.futtoboru.engine.cup.NationalCups.noneOpen(game, club, year) ? 0
                    : AimsRules.cupTies(c.getStanding(), com.rndmodgames.futtoboru.engine.country.CountryContext.of(club), year));
        }
        // ECO-11: the club's country's own bands (in its money) first, else the default country's (data)
        WageRecord band = DatabaseLoader.getInstance().getRecruitmentData() != null
                ? DatabaseLoader.getInstance().getRecruitmentData().band(c.getStanding(), today.toLocalDate(),
                        club.getCountry() != null ? club.getCountry().getDataId() : null) : null;
        c.setWageBandPence(wageBandPence(club, band, ContractManager.bandOf(game, club, year)));
        if (c.getStageAim() != null && c.getStageAim().year < year) {
            c.setStageAim(null); // ARG68-01: last year's stage verdict was given in its own letter; the new season starts clean
        }
        RouteGoals.assign(game, club, c, year); // ARG67-10: the road to a higher competition, from the graph
        Log.info(Log.ENGINE_GAME, "CommitteeManager", club.getName() + " " + Season.label(year) + ": top "
                + c.getTargetPosition() + ", balance " + balance + ", cup " + c.getCupTiesExpected());
    }

    /**
     * The weekly wage (pence) the secretary may agree alone: the R-02 band maximum for the committee's standing, but
     * never below the middle of the club's G-12a contract band (the wage the SigningForm starts at). The bottom third
     * of the League is "small", whose R-02 band (25s in 1888) is the non-League one and below most League men's asks
     * (20-50s): without the floor the committee voted down every ordinary League signing (FIX-07).
     */
    static int wageBandPence(WageRecord band, ContractBand contract) {
        return wageBandPence(null, band, contract);
    }

    /**
     * ECO-11: {@link #wageBandPence(WageRecord, ContractBand)} in the club's own money (its terms are in it): a band of
     * that money is read as it is, a pound band (and the default) turned into it; "pence" are 1/240 of that money.
     */
    static int wageBandPence(Club club, WageRecord band, ContractBand contract) {
        String money = com.rndmodgames.futtoboru.engine.finances.BookMoney.ledgerMoney(club);
        int pence;
        if (band != null && band.weeklyMax() != null && !"gbp".equals(band.getCurrency())) {
            pence = money.equals(band.getCurrency()) ? toPence(band.weeklyMax())
                    : poundPence(club, band.getMaxWeeklyPence() != null ? band.getMaxWeeklyPence() : Committee.DEFAULT_BAND_PENCE);
        } else {
            pence = poundPence(club, band != null && band.getMaxWeeklyPence() != null ? band.getMaxWeeklyPence()
                    : Committee.DEFAULT_BAND_PENCE);
        }
        if (contract != null && contract.getSeasonWageMax().signum() > 0) {
            int mid = (ContractBand.shillings(contract.getSeasonWageMin())
                    + ContractBand.shillings(contract.getSeasonWageMax())) / 2;
            pence = Math.max(pence, mid * 12);
        }
        // FIX-REV3-MONEY (REV3-02): never below the club's own going wage (a squad paid on its real wage bill)
        java.math.BigDecimal going = com.rndmodgames.futtoboru.engine.contracts.StartingTerms.goingWage(club);
        if (going != null && going.signum() > 0) {
            pence = (int) Math.max(pence, Math.min(Integer.MAX_VALUE, going.setScale(0, java.math.RoundingMode.CEILING)
                    .multiply(java.math.BigDecimal.valueOf(240)).longValue())); // a whole unit of its money above
        }
        return pence;
    }

    /** pound pence in the club's money's 1/240 units (the same number for a £ club) */
    private static int poundPence(Club club, int pence) {
        java.math.BigDecimal rate = com.rndmodgames.futtoboru.engine.finances.BookMoney.rate(club);
        return rate == null ? pence : java.math.BigDecimal.valueOf(pence).multiply(rate)
                .setScale(0, java.math.RoundingMode.HALF_UP).intValueExact();
    }

    private static int toPence(java.math.BigDecimal amount) {
        return amount.multiply(java.math.BigDecimal.valueOf(240)).setScale(0, java.math.RoundingMode.HALF_UP)
                .intValueExact();
    }

    /**
     * The committee meets for a season once the club's League season of that year exists (the League is formed,
     * or the next season drawn up after the annual meeting), or, for a club outside the League, on 1 August.
     */
    static boolean readyForExpectations(League league, int year, LocalDateTime today) {
        return edition(league, year) != null
                || !today.toLocalDate().isBefore(SeasonWindow.preseasonStart(year)); // ARG-PLAY-2: 1 August; 1 March 1893
    }

    /**
     * AGM-01b: the League place the committee would ask of the club next season, from its size and the place it just
     * finished in: the rule {@link #setExpectations} uses, read without changing anything (the real expectations are
     * set when the next season is drawn up).
     *
     * @return the target place, or null when the club is in no League
     */
    public static Integer nextTargetPosition(SaveGame game, Club club, Integer place) {
        League league = leagueOf(game, club);
        if (league == null || league.getLeagueClubs() == null || league.getLeagueClubs().isEmpty()) {
            return null;
        }
        com.rndmodgames.futtoboru.engine.season.LeagueSections.Zone zone = com.rndmodgames.futtoboru.engine.season.LeagueSections.zoneOf(league, club, game.getGameDate());
        List<Club> members = zone != null ? zone.view().getLeagueClubs() : league.getLeagueClubs();
        int n = members.size();
        int sizeRank = sizeRank(club, members);
        int base = place != null ? (int) Math.round((sizeRank + place) / 2.0) : sizeRank;
        return target(game, club, league, n, base, sizeRank);
    }

    /**
     * The place asked of a club of {@code league} ({@code n} clubs) whose size and last place give {@code base}: two
     * below it; ALL-01e: in the league below the Football League (the Alliance) a club of the top half by size is
     * asked for the top half, the place it needs to make its case for election to the League (placeholder, D30); a
     * small club is asked what its size allows, as in the League.
     */
    static int target(SaveGame game, Club club, League league, int n, int base, int sizeRank) {
        int target = target(game, league, n, base, sizeRank);
        if (ours(game, club)) {
            // DIFF-02: one band kinder on Easy, sterner on Hard (a band is two places, the committee's own step)
            int bands = (int) Math.round(DifficultyDial.value(game, DifficultyDial.TARGET, 0));
            target = Math.max(1, Math.min(n, target + bands * BAND_PLACES));
        }
        return target;
    }

    /**
     * ARG68-12 (D31): the worst place that keeps a club of a division clear of the places that go down by the table
     * (its pyramid link's automatic relegation), so a small club's aim is stated ("the top 20 of 22") and not "play the
     * season through"; {@code n} when no club goes down by the table that season.
     */
    static int survivalPlace(SaveGame game, League league, int n, int year) {
        String pyramid = league != null ? com.rndmodgames.futtoboru.engine.season.Leagues.pyramidOf(game, league) : null;
        if (pyramid == null) {
            return n;
        }
        int level = com.rndmodgames.futtoboru.engine.season.Leagues.levelOf(game, league);
        com.rndmodgames.futtoboru.engine.season.PyramidSeason.Link link =
                com.rndmodgames.futtoboru.engine.season.PyramidSeason.autoLink(pyramid, level, level + 1, year);
        com.rndmodgames.futtoboru.engine.season.PyramidSeason.Mechanism down = link != null ? link.down("auto") : null;
        int k = down != null && down.count() != null ? down.count() : 0;
        return k > 0 && n - k >= 1 ? n - k : n;
    }

    static int target(SaveGame game, League league, int n, int base, int sizeRank) {
        int target = Math.max(1, Math.min(n, base + 2));
        if (isAllianceLeague(game, league) && sizeRank * 2 <= n) {
            target = Math.min(target, Math.max(1, n / 2));
        }
        return target;
    }

    /** ALL-01e: true for a league below the Football League (the Alliance) */
    static boolean isAllianceLeague(SaveGame game, League league) {
        if (league == null) {
            return false;
        }
        // L6-AUDIT: another country's divisions are no Alliance (a pyramid of their own); only the legacy pyramid and
        // the leagues outside every pyramid are measured against the League
        String pyramid = com.rndmodgames.futtoboru.engine.season.Leagues.pyramidOf(game, league);
        if (pyramid != null && !pyramid.equals(com.rndmodgames.futtoboru.engine.season.Leagues.legacyPyramid())) {
            return false;
        }
        return !com.rndmodgames.futtoboru.engine.season.Leagues.isTopOf(game, league, com.rndmodgames.futtoboru.engine.season.Leagues.legacyPyramid());
    }

    /** @return 1 for the biggest club of {@code members} by {@link #size}, and so on */
    static int sizeRank(Club club, List<Club> members) {
        int sizeRank = 1;
        double size = size(club);
        for (Club other : members) {
            if (other != null && !club.getId().equals(other.getId()) && size(other) > size) {
                sizeRank++;
            }
        }
        return sizeRank;
    }

    /** The top third of a League "leading", the middle third "middling", the rest "small". */
    static String standing(int sizeRank, int leagueSize) {
        return sizeRank * 3 <= leagueSize ? "leading" : sizeRank * 3 <= 2 * leagueSize ? "middling" : "small";
    }

    /**
     * BUG-10: the club's standing ("leading", "middling" or "small"): the one its committee set for the season, else
     * its size in its League today; a club outside the League (or before the League is formed) is "small".
     */
    public static String standingOf(SaveGame game, Club club) {
        if (club == null || club.getId() == null) {
            return "small";
        }
        if (club.getCommittee() != null && club.getCommittee().getStanding() != null) {
            return club.getCommittee().getStanding();
        }
        League league = leagueOf(game, club);
        if (league == null || league.getLeagueClubs() == null || league.getLeagueClubs().isEmpty()) {
            return "small";
        }
        return standingIn(game, league, club);
    }

    /**
     * FIX-STANDING65 (D31): the club's standing by its size among every club of its country's pyramid (all divisions),
     * not only its own division: a Division One club that is small for Division One is still no small club. A league
     * outside every pyramid (the Alliance) ranks among its own members, as before; a pyramid of one division reads
     * the same as that division's own thirds.
     */
    static String standingIn(SaveGame game, League league, Club club) {
        List<Club> members = new java.util.ArrayList<>();
        java.util.Set<Club> seen = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
        String pyramid = com.rndmodgames.futtoboru.engine.season.Leagues.pyramidOf(game, league);
        for (League l : pyramid == null ? List.of(league) : com.rndmodgames.futtoboru.engine.season.Leagues.all(game)) {
            if (l != null && l.getLeagueClubs() != null && (pyramid == null
                    || pyramid.equals(com.rndmodgames.futtoboru.engine.season.Leagues.pyramidOf(game, l)))) {
                for (Club m : l.getLeagueClubs()) {
                    if (m != null && m.getId() != null && seen.add(m)) {
                        members.add(m);
                    }
                }
            }
        }
        if (members.isEmpty()) {
            members = league.getLeagueClubs();
        }
        return standing(sizeRank(club, members), members.size());
    }

    /**
     * WAGE-NOCAP: the club's standing by its size in its League today ("leading", "middling" or "small"), not the one
     * its committee stored (a committee made before the League's season is drawn up stored "small" for every club); the
     * stored one only for a club with no League.
     */
    public static String standingNow(SaveGame game, Club club) {
        League league = club == null || club.getId() == null ? null : leagueOf(game, club);
        if (league == null || league.getLeagueClubs() == null || league.getLeagueClubs().isEmpty()) {
            return standingOf(game, club);
        }
        return standingIn(game, league, club);
    }

    /** The club's size for its expectations: its ground and its balance (placeholder weights, D30). */
    static double size(Club club) {
        int capacity = club.getStadium() != null && club.getStadium().getCapacity() != null
                ? club.getStadium().getCapacity() : 0;
        return capacity + 20.0 * com.rndmodgames.futtoboru.engine.finances.BookMoney.balancePounds(club).doubleValue();
    }

    /** REV3-11: the place asked of last season's champions when no played table is there to read (placeholder, D30) */
    static final int CHAMPION_TARGET = 3;

    /** @return 1 when the sourced history (data) has the club as its country's champion of last season, 2 of the one before, else 0 */
    static int championAgo(Club club, int year) {
        DatabaseLoader db = DatabaseLoader.getInstance();
        if (club == null || club.getDataId() == null || db == null || db.getGameData() == null) {
            return 0;
        }
        String country = com.rndmodgames.futtoboru.engine.country.CountryContext.of(club);
        for (int ago = 1; ago <= 2; ago++) {
            if (com.rndmodgames.futtoboru.history.SeasonHonours.champion(db.getGameData(), club.getDataId(), country,
                    year - ago)) {
                return ago;
            }
        }
        return 0;
    }

    static Integer lastPosition(League league, Club club, int year) {
        CompetitionEdition edition = edition(league, year);
        if (edition == null) {
            return null;
        }
        for (LeagueStandingRow row : edition.getFinalStandings()) {
            if (row != null && club.getId().equals(row.getClubId())) {
                return row.getPosition();
            }
        }
        return null;
    }

    static CompetitionEdition edition(League league, int year) {
        if (league == null || league.getEditions() == null) {
            return null;
        }
        for (CompetitionEdition e : league.getEditions()) {
            if (e != null && e.getStartDate() != null && footballYear(e.getStartDate()) == year) {
                return e;
            }
        }
        return null;
    }

    static boolean leagueSeasonOver(League league, int year) {
        CompetitionEdition e = edition(league, year);
        return e != null && !e.getFinalStandings().isEmpty();
    }

    /** @return true while the club's League season of that year has no final table yet */
    static boolean leagueSeasonPending(League league, int year) {
        CompetitionEdition e = edition(league, year);
        return e != null && e.getFinalStandings().isEmpty();
    }

    // ------------------------------------------------------------------------------------------ the week

    /** Results, the League place, gates and the balance since {@code from} (placeholder weights, D30). */
    static int weeklyDelta(Club club, League league, ClubCommittee c, LocalDateTime from, LocalDateTime to,
            Map<Long, List<Club>> tables) {
        return weeklyDelta(club, league, c, from, to, tables, null);
    }

    /**
     * WHY-01a: the same, adding what moved the committee to {@code movers} (when not null): each result, the place
     * against the target, the big gates and the debt, with its weight. Recording never changes the delta.
     */
    static int weeklyDelta(Club club, League league, ClubCommittee c, LocalDateTime from, LocalDateTime to,
            Map<Long, List<Club>> tables, List<CommitteeMover> movers) {
        return weeklyDelta(club, league, c, from, to, tables, movers, null);
    }

    /**
     * RIV-01b: as above, a match {@code derby} says is against a rival (never a friendly) weighs more: a win lifts the
     * confidence by {@code derby-win-weight} more, a defeat costs {@code derby-defeat-weight} more. AI clubs the same.
     */
    static int weeklyDelta(Club club, League league, ClubCommittee c, LocalDateTime from, LocalDateTime to,
            Map<Long, List<Club>> tables, List<CommitteeMover> movers, java.util.function.Predicate<Match> derby) {
        double up = 0;
        double down = 0;
        for (Match m : club.getPlayedMatches()) {
            if (m == null || m.getMatchDateTime() == null || !m.getMatchDateTime().isAfter(from)
                    || m.getMatchDateTime().isAfter(to) || m.getHomeGoals() == null || m.getAwayGoals() == null) {
                continue;
            }
            boolean home = club.getId().equals(m.getHomeClubId());
            int margin = home ? m.getHomeGoals() - m.getAwayGoals() : m.getAwayGoals() - m.getHomeGoals();
            boolean friendly = m.getMatchType() != null && m.getMatchType() == Match.FRIENDLY_MATCH;
            int weight = friendly ? 1 : 3;
            boolean rival = derby != null && weight > 1 && derby.test(m);
            // FIX-REV88-D (REV88-13): a heavy defeat weighs more only in the League or the Cup; a friendly (a gate, a
            // trial of men, often a weakened side) costs its one point however wide, as a League defeat had cost three
            int heavy = !friendly && margin <= -4 ? 2 : 0;
            if (margin > 0) {
                up += weight;
                mover(movers, to, CommitteeMover.WIN, true, weight, m.getId());
                if (rival) {
                    int extra = derbyRule(CommitteeNight.DERBY_WIN_WEIGHT);
                    up += extra;
                    mover(movers, to, CommitteeMover.DERBY_WIN, true, extra, m.getId());
                }
            } else if (margin < 0) {
                down += weight + heavy;
                mover(movers, to, heavy > 0 ? CommitteeMover.HEAVY_DEFEAT : CommitteeMover.DEFEAT, false,
                        weight + heavy, m.getId());
                if (rival) {
                    int extra = derbyRule(CommitteeNight.DERBY_DEFEAT_WEIGHT);
                    down += extra;
                    mover(movers, to, CommitteeMover.DERBY_DEFEAT, false, extra, m.getId());
                }
            }
        }
        // the League place against the target
        if (c.getTargetPosition() != null && league != null && club.getMatchesPlayed() != null
                && club.getMatchesPlayed() >= LEAGUE_GAMES_BEFORE_PLACE_COUNTS) {
            com.rndmodgames.futtoboru.engine.season.LeagueSections.Zone zone = com.rndmodgames.futtoboru.engine.season.LeagueSections.zoneOf(league, club, to);
            List<Club> table = zone != null ? new LeagueStandingsManager().calculateStandings(zone.view())
                    : tables.computeIfAbsent(league.getId(),
                            id -> new LeagueStandingsManager().calculateStandings(league));
            int place = 0;
            for (int i = 0; i < table.size(); i++) {
                if (club.getId().equals(table.get(i).getId())) {
                    place = i + 1;
                }
            }
            if (place > c.getTargetPosition()) {
                down += Math.min(2, place - c.getTargetPosition());
                mover(movers, to, CommitteeMover.PLACE_BELOW, false, Math.min(2, place - c.getTargetPosition()), null);
            } else if (place > 0) {
                up += 1;
                mover(movers, to, CommitteeMover.PLACE_ON, true, 1, null);
            }
        }
        // home gates against the ground
        int bigGates = 0;
        int capacity = club.getStadium() != null && club.getStadium().getCapacity() != null
                ? club.getStadium().getCapacity() : 0;
        for (MatchIncome income : club.getMatchIncomes()) {
            if (income == null || income.getAttendance() == null || income.getMatchDate() == null || capacity <= 0
                    || !club.getId().equals(income.getClubId()) || !income.getMatchDate().isAfter(from)
                    || income.getMatchDate().isAfter(to)) {
                continue;
            }
            if (income.getAttendance() / (double) capacity >= 0.6) {
                up += 1; // a big gate pleases; a small one is not held against him (grounds were rarely full)
                bigGates++;
            }
        }
        if (bigGates > 0) {
            mover(movers, to, CommitteeMover.BIG_GATE, true, bigGates, null);
        }
        int balance = balanceWeight(club, c, to);
        down += balance;
        int debt = debtWeight(club);
        if (debt > 0) {
            mover(movers, to, CommitteeMover.DEBT, false, debt, null); // BOOK3PRO: whenever the debt level weighs
        } else if (balance > 0) {
            mover(movers, to, CommitteeMover.BROKEN_PROMISE, false, balance, null);
        } else if (moneyInHand(club, c)) {
            up += MONEY_IN_HAND_WEIGHT;
            mover(movers, to, CommitteeMover.MONEY_IN_HAND, true, MONEY_IN_HAND_WEIGHT, null);
        }
        // FAN-02: the crowd's mood (every club has one, D31): a warm one pleases, a cross one weighs
        int mood = com.rndmodgames.futtoboru.engine.fans.Supporters.of(club).getMood();
        if (mood >= com.rndmodgames.futtoboru.engine.fans.Supporters.WARM_FROM) {
            up += SUPPORTERS_WEIGHT;
            mover(movers, to, CommitteeMover.SUPPORTERS_WARM, true, SUPPORTERS_WEIGHT, null);
        } else if (mood < com.rndmodgames.futtoboru.engine.fans.Supporters.CROSS_BELOW) {
            down += SUPPORTERS_WEIGHT;
            mover(movers, to, CommitteeMover.SUPPORTERS_CROSS, false, SUPPORTERS_WEIGHT, null);
        }
        return (int) Math.round(up - down * severity(c));
    }

    private static void mover(List<CommitteeMover> movers, LocalDateTime week, String cause, boolean up, int weight,
            Long matchId) {
        if (movers != null && weight > 0) {
            movers.add(new CommitteeMover(week, cause, up, weight, matchId));
        }
    }

    /** WHY-01a: one judgement's movers, heaviest first (the order found kept among equals). */
    static List<CommitteeMover> byWeight(List<CommitteeMover> movers) {
        List<CommitteeMover> sorted = new ArrayList<>(movers);
        sorted.sort((a, b) -> Integer.compare(b.getWeight(), a.getWeight()));
        return sorted;
    }

    /**
     * The week's cost of the balance, counted once (FIX-AGM): the broken promise to stay in credit (1) or the debt
     * level (BUG-08), whichever is larger. Both read the same overdraft; added together a club in the red zone lost
     * two a week, every week, and AI committees sank below the meeting's bar by the season's end. In the close season
     * (before the League's opening Saturday) a club has no gates and runs into the red as every club did then: only a
     * debt over the bank's limit (level 3) counts.
     */
    /**
     * FIX-APRIL-WINDOW: the League's opening Saturday of the season being played on a day: an April day is still the
     * closing season's (forDate named the next season, so April counted as close season and the committee went easy).
     */
    public static java.time.LocalDate openingOfPlayedSeason(LocalDateTime day) {
        return SeasonCalendar.forSeason(SeasonCalendar.playedSeasonOf(day.toLocalDate()), SeasonCalendar.activeCountry())
                .leagueOpening();
    }

    static int balanceWeight(Club club,ClubCommittee c, LocalDateTime today) {
        int weight = debtWeight(club);
        if (today != null && today.toLocalDate().isBefore(openingOfPlayedSeason(today))) {
            return weight >= 2 ? weight : 0;
        }
        int broken = c.isKeepBalancePositive() && balance(club).signum() < 0 ? 1 : 0;
        return Math.max(broken, weight);
    }

    /**
     * FIX-AIMONEY: a balance in credit and above the season's start pleases the committee as a debt displeases it:
     * before it only bad money news counted, and a club with 2,000 pounds in hand dismissed its secretary for a League
     * place four below its target. Placeholder weight (D30).
     */
    static boolean moneyInHand(Club club, ClubCommittee c) {
        BigDecimal balance = balance(club);
        BigDecimal start = c.getStartBalance() != null ? c.getStartBalance() : BigDecimal.ZERO;
        return balance.signum() > 0 && balance.compareTo(start) > 0;
    }

    /** BUG-08: what the club's debt level costs in a week's confidence (0 to 2), read directly, for every club. */
    static int debtWeight(Club club) {
        int level = BudgetManager.debtLevel(club);
        // GRD-03b: a limited company's committee men are not personally on the hook: one step less
        return com.rndmodgames.futtoboru.engine.grounds.LimitedCompanies.easeDebt(club, level >= 3 ? 2 : level == 2 ? 1 : 0);
    }

    /** Impatient committees take bad news harder: 0.75 (all patient) to 1.25. */
    static double severity(ClubCommittee c) {
        if (c.getMembers().isEmpty()) {
            return 1.0;
        }
        double patience = 0;
        for (CommitteeMember m : c.getMembers()) {
            patience += m.getPatience();
        }
        return 1.25 - 0.5 * patience / c.getMembers().size();
    }

    /** BIG67-07: how far back a warning looks for what is displeasing the committee. */
    static final int WARNING_CAUSES_DAYS = 35;

    /**
     * BIG67-07: the displeasing things of the last weeks, heaviest first, in words ("the defeat, a match, the League place"),
     * or "" when nothing weighed against the secretary lately (then no warning goes out).
     */
    static String warningCauses(ClubCommittee c, LocalDateTime today) {
        Map<String, Integer> weights = new java.util.LinkedHashMap<>();
        Map<String, CommitteeMover> first = new java.util.LinkedHashMap<>();
        for (CommitteeMover m : c.getMovers()) {
            if (m == null || m.isUp() || m.getWeek() == null || m.getWeek().isBefore(today.minusDays(WARNING_CAUSES_DAYS))) {
                continue;
            }
            weights.merge(m.getCause(), m.getWeight(), Integer::sum);
            first.putIfAbsent(m.getCause(), m);
        }
        List<String> causes = new ArrayList<>();
        weights.entrySet().stream().sorted((a, b) -> Integer.compare(b.getValue(), a.getValue())).limit(3).forEach(e -> {
            CommitteeMover m = first.get(e.getKey());
            causes.add(LanguageModLoader.format(com.rndmodgames.futtoboru.tables.club.CommitteeReadout.moverKey(m),
                    m.args(LanguageModLoader.getValue("committee_why_a_match"))));
        });
        return String.join(", ", causes);
    }

    /** Praise, warnings and dismissal after the week's confidence. */
    static void judge(SaveGame game, Club club, ClubCommittee c, LocalDateTime today, boolean ours,
            ClubStaffManager staff, MessageManager messages) {
        int confidence = c.getConfidence();
        int warnings = c.getWarnings();
        long sinceWarning = c.getLastWarning() != null ? ChronoUnit.DAYS.between(c.getLastWarning(), today)
                : Long.MAX_VALUE;
        Person secretary = person(game, c.getSecretaryId());
        String name = secretary != null ? fullName(secretary) : "";

        // DIFF-02: the player's committee reads the level's patience (bar and days); every AI committee the Normal ones
        int dismissBar = ours ? dismissBelow(game) : DISMISS_BELOW;
        int dismissDays = ours ? dismissAfterDays(game) : DISMISS_AFTER_DAYS;
        int delay = ours ? com.rndmodgames.futtoboru.system.newgame.RpgPicks.warningDelay(secretary) : 0; // DIFF-04: Thick skin
        dismissDays += delay;
        if (warnings >= 2 && confidence < dismissBar && sinceWarning >= dismissDays) {
            dismiss(game, club, c, today, ours, staff, secretary, messages);
            return;
        }
        if (warnings == 1 && confidence < FINAL_WARNING_BELOW && sinceWarning >= FINAL_WARNING_AFTER_DAYS + delay) {
            c.setWarnings(2);
            c.setLastWarning(today);
            letterIf(ours, messages, game, club, c, MSG_FINAL_WARNING, today, "msg_committee_final_warning_title", "msg_committee_final_warning_text", name);
            return;
        }
        if (warnings == 0 && confidence < WARNING_BELOW) {
            String because = warningCauses(c, today);
            if (because.isEmpty()) {
                return; // BIG67-07: a mood with nothing recent behind it is no ground for a warning
            }
            c.setWarnings(1);
            c.setLastWarning(today);
            if (ours && messages != null) {
                Message letter = letter(game, club, c, MSG_WARNING, today, "msg_committee_warning_title",
                        "msg_committee_warning_text", name);
                LetterTokens.append(letter, "\n\n" + LanguageModLoader.format("msg_committee_warning_because", because));
                messages.deliverMessage(letter);
            }
            return;
        }
        if (warnings > 0 && confidence >= RELIEVED_AT) {
            c.setWarnings(0);
            c.setLastWarning(null);
            letterIf(ours, messages, game, club, c, MSG_RELIEVED, today, "msg_committee_relieved_title", "msg_committee_relieved_text", name);
            return;
        }
        if (confidence >= PRAISE_AT && (c.getLastPraise() == null
                || ChronoUnit.DAYS.between(c.getLastPraise(), today) >= PRAISE_EVERY_DAYS)) {
            c.setLastPraise(today);
            letterIf(ours, messages, game, club, c, MSG_PRAISE, today, "msg_committee_praise_title", "msg_committee_praise_text", name);
        }
    }

    /**
     * AGM-01a: the annual meeting does not re-engage an AI club's secretary: he leaves like any dismissed man (no
     * letter: it is not the player's club); the club has a secretary of its own again the next day.
     */
    public static void dismissAtMeeting(SaveGame game, Club club, ClubCommittee c, LocalDateTime today,
            ClubStaffManager staff) {
        dismiss(game, club, c, today, false, staff, person(game, c.getSecretaryId()), null);
    }

    /**
     * ER66-08: the player's club is gone (or he would not save it): his tenure ends exactly as a dismissal does (posts
     * vacated, a job seeker, the sacking on his record); no committee letter, the caller sends its own.
     */
    public static void endTenure(SaveGame game, Club club, LocalDateTime today, ClubStaffManager staff) {
        ClubCommittee c = club.getCommittee();
        Person me = game.getOwner();
        if (me != null && c != null && me.getId() != null && me.getId().equals(c.getSecretaryId())) {
            dismiss(game, club, c, today, true, staff, me, null);
            return;
        }
        if (me == null || !club.getId().equals(me.getCurrentClubId())) {
            return;
        }
        // no committee book names him (an early save): the same exit, by his own post
        com.rndmodgames.futtoboru.engine.records.Career.dismissed(game, club);
        if (staff != null) {
            staff.vacatePostsOf(club, me);
        }
        me.setCurrentClubId(null);
    }

    /**
     * The secretary leaves the club: every post he holds there is vacant and he is out of work, a candidate for other
     * clubs (the player a job seeker). An AI club's secretary post is filled again the next day ({@code StaffRoles}); a
     * vacant job-market post (an old save's manager) goes to the job market.
     */
    static void dismiss(SaveGame game, Club club, ClubCommittee c, LocalDateTime today, boolean ours,
            ClubStaffManager staff, Person secretary, MessageManager messages) {
        Message letter = ours && messages != null ? letter(game, club, c, MSG_DISMISSAL, today,
                "msg_committee_dismissal_title", "msg_committee_dismissal_text", secretary != null ? fullName(secretary) : "") : null;
        if (letter != null) {
            letter.setPriority(MessagePriority.URGENT);
        }
        Long id = c.getSecretaryId();
        if (staff != null && secretary != null) {
            staff.vacatePostsOf(club, secretary);
        } else if (id != null) {
            for (Long post : new ArrayList<>(club.getStaff().keySet())) {
                if (id.equals(club.getStaffId(post))) {
                    club.setStaffId(post, null);
                }
            }
        }
        if (ours) {
            com.rndmodgames.futtoboru.engine.records.Career.dismissed(game, club); // AN-02 (before he leaves: the record asks whose club it is)
        }
        if (secretary != null && club.getId().equals(secretary.getCurrentClubId())) {
            secretary.setCurrentClubId(null);
        }
        if (c.getSecretaryId() != null && !c.getDismissedIds().contains(c.getSecretaryId())) {
            c.getDismissedIds().add(c.getSecretaryId());
        }
        SecretaryFame.dismissed(secretary, seasonOf(game, today)); // CAREER-01/02
        Log.info(Log.ENGINE_JOBS, "CommitteeManager", "The committee of " + club.getName() + " dismissed "
                + (secretary != null ? fullName(secretary) : c.getSecretaryId()) + " (confidence "
                + c.getConfidence() + ")");
        c.setSecretaryId(null);
        c.setSecretarySince(null);
        c.setConfidence(START_CONFIDENCE);
        c.setWarnings(0);
        c.setLastWarning(null);
        if (letter != null) {
            messages.deliverMessage(letter);
        }
    }

    // ------------------------------------------------------------------------------------------ the season

    /** The cup ties a club played in a season: {played, won}. Test matches (LG-1892g) are not cup ties. */
    static int[] cupTally(Club club, LocalDateTime from, LocalDateTime today) {
        int played = 0;
        int won = 0;
        for (Match m : club.getPlayedMatches()) {
            if (m == null || m.getMatchType() == null || m.getMatchType() != Match.CUP_MATCH || m.isTestMatch()
                    || m.getMatchDateTime() == null || m.getMatchDateTime().isBefore(from)
                    || m.getMatchDateTime().isAfter(today) || m.getHomeGoals() == null || m.getAwayGoals() == null) {
                continue;
            }
            played++;
            boolean home = club.getId().equals(m.getHomeClubId());
            if (home ? m.getHomeGoals() > m.getAwayGoals() : m.getAwayGoals() > m.getHomeGoals()) {
                won++;
            }
        }
        return new int[] { played, won };
    }

    /** CUP65-09: how far ahead (days) a club's cup tie still holds its season's review back (placeholder, D30) */
    static final int FINALS_WAIT_DAYS = 60;

    /** CUP65-09: true while the club has a cup tie or final still to play within {@value #FINALS_WAIT_DAYS} days */
    static boolean finalsPending(Club club, LocalDateTime today) {
        if (club == null || today == null || club.getScheduledMatches() == null) {
            return false;
        }
        LocalDateTime horizon = today.plusDays(FINALS_WAIT_DAYS);
        for (Match m : club.getScheduledMatches()) {
            if (m != null && m.getMatchType() != null && m.getMatchType() == Match.CUP_MATCH && !m.isTestMatch()
                    && !Boolean.TRUE.equals(m.getIsPlayed()) && m.getMatchDateTime() != null
                    && !m.getMatchDateTime().isBefore(today) && !m.getMatchDateTime().isAfter(horizon)) {
                return true;
            }
        }
        return false;
    }

    /** CUP65-09: +1 a cup won this season, 0 a final reached, from the editions finished since {@code from} */
    static int trophyKind(SaveGame game, Club club, LocalDateTime from) {
        int best = -1;
        if (game == null || club == null || club.getId() == null || game.getAllCups() == null) {
            return best;
        }
        for (com.rndmodgames.futtoboru.data.Competition cup : game.getAllCups()) {
            if (cup == null || cup.getEditions() == null) {
                continue;
            }
            for (CompetitionEdition e : cup.getEditions()) {
                if (e == null || e.getStartDate() == null || e.getStartDate().isBefore(from)) {
                    continue;
                }
                if (club.getId().equals(e.getChampionsId())) {
                    return 1;
                }
                if (club.getId().equals(e.getRunnersUpId())) {
                    best = 0;
                }
            }
        }
        return best;
    }

    /** CUP65-09 (placeholder, D30): the confidence a cup won or a final reached adds to the season's verdict */
    static final int TROPHY_WON_DELTA = 6;
    static final int TROPHY_FINAL_DELTA = 3;

    /** R88-06: the review line of the League aim; an aim as big as the league has no threshold to word */
    static String leagueReviewLine(int place, int zoneSize, int target) {
        if (target >= zoneSize) {
            return LanguageModLoader.format("fix_r88_review_league_any", place, zoneSize);
        }
        return LanguageModLoader.format(place <= target ? "committee_review_league_met" : "committee_review_league_missed",
                place, zoneSize, target);
    }

    /** The season's expectations judged: confidence moves, the player's club gets the review. */
    static void review(SaveGame game, Club club, ClubCommittee c, LocalDateTime today, boolean ours,
            MessageManager messages) {
        int year = c.getSeasonYear();
        c.setReviewedYear(year);
        LocalDateTime from = SeasonWindow.startOfSeason(year, java.time.Month.APRIL).atStartOfDay(); // the season turn (ARG-PLAY-2)
        StringBuilder lines = new StringBuilder();
        StringBuilder extras = new StringBuilder(); // WK-04: what the verdict's own sections do not carry
        java.util.List<com.rndmodgames.futtoboru.data.SeasonVerdict.Aim> aims = new java.util.ArrayList<>();
        int confidenceBefore = c.getConfidence();
        int delta = 0;

        if (c.getTargetPosition() != null) {
            Integer place = lastPosition(leagueOf(game, club), club, year);
            int zoneSize = c.getLeagueSize() != null ? c.getLeagueSize() : (place == null ? 0 : place);
            if (place != null) {
                CompetitionEdition done = edition(leagueOf(game, club), year);
                java.util.List<Long> order = new java.util.ArrayList<>();
                for (LeagueStandingRow row : done.getFinalStandings()) { // REV-NAC67: the place in the club's own zone
                    order.add(row.getClubId());
                }
                int[] inZone = com.rndmodgames.futtoboru.engine.season.LeagueSections.placeInSection(done, order, club.getId());
                if (done.getSections() != null && done.getSections().size() >= 2) {
                    place = inZone[0];
                    zoneSize = inZone[1];
                }
                if (c.getTargetPosition() >= zoneSize) {
                    // R88-06: an aim as big as the league asks only for the season played through: no threshold to meet
                    delta += 3;
                    String line = leagueReviewLine(place, zoneSize, c.getTargetPosition());
                    lines.append(line).append('\n');
                    aims.add(new com.rndmodgames.futtoboru.data.SeasonVerdict.Aim(SeasonVerdicts.AIM_LEAGUE,
                            SeasonVerdicts.leagueStars(place, c.getTargetPosition(), zoneSize), 3, line));
                } else {
                boolean met = place <= c.getTargetPosition();
                int move = met ? 8 : -Math.min(16, 6 + 2 * (place - c.getTargetPosition()));
                delta += move;
                String line = LanguageModLoader.format(met ? "committee_review_league_met" : "committee_review_league_missed",
                        place, zoneSize, c.getTargetPosition());
                lines.append(line).append('\n');
                aims.add(new com.rndmodgames.futtoboru.data.SeasonVerdict.Aim(SeasonVerdicts.AIM_LEAGUE,
                        SeasonVerdicts.leagueStars(place, c.getTargetPosition(), zoneSize), move, line));
                }
            }
        }
        BigDecimal balance = balance(club);
        boolean balanceMet = c.isKeepBalancePositive() ? balance.signum() >= 0
                : balance.compareTo(c.getStartBalance()) >= 0;
        delta += balanceMet ? 3 : -5;
        String balanceLine = LanguageModLoader.format(balanceMet ? "committee_review_balance_met" : "committee_review_balance_missed",
                com.rndmodgames.futtoboru.engine.finances.BookMoney.text(club, balance));
        lines.append(balanceLine).append('\n');
        aims.add(new com.rndmodgames.futtoboru.data.SeasonVerdict.Aim(SeasonVerdicts.AIM_BALANCE,
                SeasonVerdicts.metStars(balanceMet), balanceMet ? 3 : -5, balanceLine));
        if (c.getCupTiesExpected() > 0) {
            int[] tally = cupTally(club, from, today);
            int played = tally[0];
            int won = tally[1];
            if (played > 0) {
                boolean met = won >= c.getCupTiesExpected();
                delta += met ? 3 : -4;
                String cupLine = LanguageModLoader.format(met ? "committee_review_cup_met" : "committee_review_cup_missed",
                        won);
                lines.append(cupLine).append('\n');
                aims.add(new com.rndmodgames.futtoboru.data.SeasonVerdict.Aim(SeasonVerdicts.AIM_CUP,
                        SeasonVerdicts.metStars(met), met ? 3 : -4, cupLine));
            }
        }
        int trophy = trophyKind(game, club, from);
        if (trophy >= 0) { // CUP65-09: a cup won or a final reached shows in the verdict
            delta += trophy == 1 ? TROPHY_WON_DELTA : TROPHY_FINAL_DELTA;
            String trophyLine = LanguageModLoader.getValue(trophy == 1 ? "committee_review_trophy_won"
                    : "committee_review_trophy_final");
            lines.append(trophyLine).append('\n');
            aims.add(new com.rndmodgames.futtoboru.data.SeasonVerdict.Aim(SeasonVerdicts.AIM_TROPHY,
                    SeasonVerdicts.trophyStars(trophy == 1), trophy == 1 ? TROPHY_WON_DELTA : TROPHY_FINAL_DELTA,
                    trophyLine));
        }
        boolean notJudged = newMan(c, today, ours ? newManDays(game) : NEW_MAN_DAYS);
        if (newMan(c, today, ours ? newManDays(game) : NEW_MAN_DAYS)) {
            delta = 0; // FIX-AGM: a man engaged in the season's last weeks is not judged on a season he did not run
        }
        // CAREER-01: the football world's view of the secretary moves with the season (player and AI alike)
        Person judged = person(game, c.getSecretaryId());
        if (judged != null && !newMan(c, today, ours ? newManDays(game) : NEW_MAN_DAYS)) {
            Integer fplace = c.getTargetPosition() != null ? lastPosition(leagueOf(game, club), club, year) : null;
            int cup = 0;
            if (c.getCupTiesExpected() > 0) {
                int[] tally = cupTally(club, from, today);
                cup = tally[0] > 0 ? (tally[1] >= c.getCupTiesExpected() ? 1 : -1) : 0;
            }
            int years = c.getSecretarySince() != null ? (int) ChronoUnit.YEARS.between(c.getSecretarySince(), today) : 0;
            int fame = SecretaryFame.applySeason(judged, year, SecretaryFame.season(fplace, c.getTargetPosition(), cup,
                    balanceMet, years, ("leading".equals(standingOf(game, club)) ? 2 : "middling".equals(standingOf(game, club)) ? 1 : 0)));
            Honours.testimonial(game, club, c, judged, year, ours, today, messages); // CAREER-10
            if (!ours) {
                // CAREER-04a (D31): an AI secretary learns his season's work in the aggregate form
                com.rndmodgames.futtoboru.engine.career.CraftLearning.aiSeason(game, judged, club, today.toLocalDate());
            }
            if (ours && fame != 0) {
                String fameLine = LanguageModLoader.format(fame > 0 ? "committee_review_fame_up" : "committee_review_fame_down");
                lines.append(fameLine).append('\n');
                extras.append(fameLine).append('\n');
            }
        }
        if (c.getRoute() != null && c.getRoute().result != null) {
            String routeLine = RouteGoals.resultText(game, c.getRoute());
            lines.append(routeLine).append('\n'); // ARG67-10
            extras.append(routeLine).append('\n');
        }
        c.setConfidence(clamp(c.getConfidence() + delta));
        // WK-04: the verdict (aims with stars, money, three men, the board's word), kept for every club (D31)
        com.rndmodgames.futtoboru.data.SeasonVerdict verdict = SeasonVerdicts.build(club, c, year, aims,
                SeasonWindow.startOfSeason(year, java.time.Month.AUGUST).atStartOfDay(), today,
                balance, confidenceBefore, c.getConfidence(), notJudged);
        c.setVerdict(verdict);
        Log.info(Log.ENGINE_GAME, "CommitteeManager", club.getName() + " " + Season.label(year) + " judged: "
                + delta + ", confidence " + c.getConfidence() + ", balance " + c.getStartBalance() + " -> " + balance);
        if (ours && messages != null) {
            boolean manager = com.rndmodgames.futtoboru.engine.club.ClubRoles
                    .isManager(com.rndmodgames.futtoboru.engine.club.TopPost.rungToday(game, club));
            String body = manager ? (SeasonVerdicts.letterBody(club, verdict)
                    + (extras.length() > 0 ? "\n\n" + extras.toString().strip() : "")) : lines.toString().strip();
            Message m = letter(game, club, c, MSG_REVIEW, today, "msg_committee_review_title", "msg_committee_review_text", Season.shown(year),
                    body, LanguageModLoader.getValue(Committee.confidenceKey(c.getConfidence())));
            messages.deliverMessage(m);
        }
    }

    /**
     * FIX-AGM: is the secretary new to the post ({@value #NEW_MAN_DAYS} days or fewer)? The season's review does not
     * fall on him: before this, an AI club that dismissed its secretary in March judged the new man on the old man's
     * season at the review and again at the annual meeting, three weeks after engaging him.
     */
    public static boolean newMan(ClubCommittee c, LocalDateTime today) {
        return newMan(c, today, NEW_MAN_DAYS);
    }

    /** DIFF-02: the same with the days of grace of the committee's level ({@link #newManDays}) */
    public static boolean newMan(ClubCommittee c, LocalDateTime today, int days) {
        return c.getSecretarySince() != null && today != null
                && ChronoUnit.DAYS.between(c.getSecretarySince(), today) <= days;
    }

    /** DIFF-02: the days of grace the player's committee gives a new secretary (the level's row; Normal 150) */
    public static int newManDays(SaveGame game) {
        return (int) Math.round(DifficultyDial.value(game, DifficultyDial.NEW_MAN, NEW_MAN_DAYS));
    }

    /** DIFF-02: the days of poor standing the player's committee bears after its final warning (Normal 14) */
    public static int dismissAfterDays(SaveGame game) {
        return (int) Math.round(DifficultyDial.value(game, DifficultyDial.PATIENCE, DISMISS_AFTER_DAYS));
    }

    /** DIFF-02: the confidence the player's committee dismisses him under (the row's bar: 18, 25, 30) */
    public static int dismissBelow(SaveGame game) {
        return (int) Math.round(DifficultyDial.policy(game, DifficultyDial.PATIENCE, DISMISS_BELOW));
    }

    /** DIFF-02: is {@code club} the player's own club (the only one a difficulty level touches)? */
    public static boolean ours(SaveGame game, Club club) {
        return game != null && club != null && club == game.getCurrentClub();
    }

    // ------------------------------------------------------------------------------------------ letters

    /** The expectations, one line each, in the game language. */
    public static List<String> expectationLines(SaveGame game, ClubCommittee c, Club club) {
        return expectationLines(game, c, club, c == null ? null : c.getStartBalance());
    }

    /** QOL2-U3: the same, the balance line naming {@code shownBalance} (the club's live balance on the screen). */
    public static List<String> expectationLines(SaveGame game, ClubCommittee c, Club club, BigDecimal shownBalance) {
        List<String> lines = new ArrayList<>();
        if (c == null || c.getSeasonYear() == null) {
            return lines;
        }
        League league = club != null ? leagueOf(game, club) : null;
        if (c.getTargetPosition() == null) {
            lines.add(LanguageModLoader.getValue(c.getRoute() != null ? "committee_exp_no_league_route" : "committee_exp_no_league")); // ARG68-01
            lines.add(nextCompetitiveLine(game, club)); // ARG68-04: where and when the club's football resumes
        } else if (c.getLeagueSize() != null && c.getTargetPosition() >= c.getLeagueSize()) {
            lines.add(LanguageModLoader.getValue("committee_exp_league_any"));
        } else {
            // BIG67-02: the aim of a division in sections is judged in the club's own zone: say so
            boolean zoned = league != null && club != null && game != null
                    && com.rndmodgames.futtoboru.engine.season.LeagueSections.zoneOf(league, club, game.getGameDate()) != null;
            lines.add(LanguageModLoader.format(zoned ? "committee_exp_league_zone" : "committee_exp_league",
                    c.getTargetPosition(), league != null ? league.getName() : ""));
        }
        lines.add(LanguageModLoader.format(c.isKeepBalancePositive() ? "committee_exp_balance_positive"
                : "committee_exp_balance_debt", com.rndmodgames.futtoboru.engine.finances.BookMoney.text(club, shownBalance)));
        if (c.getCupTiesExpected() > 0) {
            lines.add(LanguageModLoader.getValue("committee_exp_cup"));
        }
        if (isAllianceLeague(game, league) && com.rndmodgames.futtoboru.engine.season.Leagues.pyramidOf(game, league) == null) { // ALL-01e: an Alliance committee wants the League; ENGREV-01: a division of the League's own pyramid does not
            lines.add(LanguageModLoader.getValue("committee_exp_apply_league"));
        }
        lines.addAll(RouteGoals.lines(game, c)); // ARG67-10
        lines.addAll(RouteGoals.storyLines(club, c.getSeasonYear())); // ARG67-24: the year's real route, why the place is this club's
        lines.addAll(RouteGoals.feederLines(game, club, c, c.getSeasonYear())); // FIX-ARGREV-07: the league's road on
        lines.add(LanguageModLoader.format("committee_exp_wage_band",
                com.rndmodgames.futtoboru.engine.finances.BookMoney.text(club, Committee.bandWeekly(club)))); // FIX-WAGEBAND65: club money, not pounds
        if (ours(game, club) && c.getTargetPosition() != null) {
            String why = DifficultyDial.why(game, DifficultyDial.TARGET); // DIFF-02
            if (!why.isEmpty()) {
                lines.add(why);
            }
        }
        return lines;
    }

    /**
     * ARG68-04: for a club with no league, the first competitive match on its calendar (name and day) and a word that
     * friendlies fill the gap before it; with none scheduled yet, the second sentence alone.
     */
    static String nextCompetitiveLine(SaveGame game, Club club) {
        Match next = null;
        String name = null;
        LocalDateTime today = game != null ? game.getGameDate() : null;
        if (club != null && club.getScheduledMatches() != null) {
            for (Match m : club.getScheduledMatches()) {
                if (m == null || m.getMatchDateTime() == null || Boolean.TRUE.equals(m.getIsPlayed()) || m.isTestMatch()
                        || (today != null && m.getMatchDateTime().isBefore(today))
                        || (next != null && !m.getMatchDateTime().isBefore(next.getMatchDateTime()))) {
                    continue;
                }
                String n = com.rndmodgames.futtoboru.engine.messages.MessageManager.competitionNameOf(game, m);
                if (n != null) {
                    next = m;
                    name = n;
                }
            }
        }
        return next == null ? LanguageModLoader.getValue("committee_exp_next_none")
                : LanguageModLoader.format("committee_exp_next_match", name,
                        GameFormat.mediumDate(next.getMatchDateTime()));
    }

    static Message expectationsLetter(SaveGame game, Club club, ClubCommittee c, LocalDateTime today) {
        StringBuilder lines = new StringBuilder();
        for (String line : expectationLines(game, c, club)) {
            lines.append("- ").append(line).append('\n');
        }
        Person secretary = person(game, c.getSecretaryId());
        return letter(game, club, c, MSG_EXPECTATIONS, today, "msg_committee_expectations_title", "msg_committee_expectations_text",
                secretary != null ? fullName(secretary) : "", Season.shown(c.getSeasonYear()),
                lines.toString().strip());
    }

    private static void letterIf(boolean ours, MessageManager messages, SaveGame game, Club club, ClubCommittee c,
            String type, LocalDateTime today, String titleKey, String textKey, String name) {
        if (ours && messages != null) {
            messages.deliverMessage(letter(game, club, c, type, today, titleKey, textKey, name));
        }
    }

    /**
     * A committee letter: title ({0} club, {1} date) and text ({0} club, {1} president,
     * then {@code args} from {2}).
     */
    public static Message letter(SaveGame game, Club club, ClubCommittee c, String type, LocalDateTime today,
            String titleKey, String textKey, Object... args) {
        CommitteeMember president = c.member(CommitteeMember.PRESIDENT);
        Object[] all = new Object[args.length + 2];
        all[0] = LetterTokens.club(club); // LINK-ALL-01: the club in the text is a link
        all[1] = president != null ? president.getFullName() : "";
        System.arraycopy(args, 0, all, 2, args.length);
        Message m = new Message();
        m.setCategory(MessageCategory.JOB);
        m.setMessageType(type);
        m.setPriority(MessageType.isWarning(type) ? MessagePriority.URGENT : MessagePriority.NORMAL);
        m.setTitle(LanguageModLoader.format(titleKey, club.getName(), GameFormat.mediumDate(today.toLocalDate())));
        LetterTokens.set(m, LanguageModLoader.format(textKey, all));
        m.setActionData(club.getId());
        m.setIsRead(false);
        m.setIsDeleted(false);
        return m;
    }

    private static final class MessageType {
        static boolean isWarning(String type) {
            return MSG_WARNING.equals(type) || MSG_FINAL_WARNING.equals(type) || MSG_DISMISSAL.equals(type);
        }
    }

    // ------------------------------------------------------------------------------------------ helpers

    /**
     * @return the League the club plays in: the main authority's League that lists it ({@code Club.currentLeague}
     *         is not set for the start season's clubs), or null
     */
    public static League leagueOf(SaveGame game, Club club) {
        League current = club.getCurrentLeague();
        if (current != null && lists(current, club)) {
            return current;
        }
        if (game == null || game.getMainAuthority() == null || game.getMainAuthority().getLeagues() == null) {
            return null;
        }
        for (League league : com.rndmodgames.futtoboru.engine.season.Leagues.all(game)) {
            if (league != null && lists(league, club)) {
                return league;
            }
        }
        return null;
    }

    private static boolean lists(League league, Club club) {
        if (league.getLeagueClubs() == null) {
            return false;
        }
        for (Club member : league.getLeagueClubs()) {
            if (member != null && club.getId().equals(member.getId())) {
                return true;
            }
        }
        return false;
    }

    static String key(Club club) {
        return club.getDataId() != null ? club.getDataId() : String.valueOf(club.getId());
    }

    static BigDecimal balance(Club club) {
        return club.getClubBalance() != null ? club.getClubBalance() : BigDecimal.ZERO;
    }

    static int clamp(int confidence) {
        return Math.max(0, Math.min(100, confidence));
    }

    private static double round2(double v) {
        return Math.round(v * 100) / 100.0;
    }

    private static int derbyRule(String rule) {
        return (int) Math.round(CommitteeNight.rules().get(rule));
    }

    /**
     * RIV-01b: the letter of a derby week, to the player's secretary: {@code derby-letter-days} before a derby of his
     * club's it says what the town expects and how the terraces feel. Once per derby (it is sent on that one day).
     */
    static void derbyLetter(SaveGame game, Club club, ClubCommittee c, LocalDateTime today, MessageManager messages) {
        if (club.getScheduledMatches() == null || club.getId() == null) {
            return;
        }
        long ahead = derbyRule(CommitteeNight.DERBY_LETTER_DAYS);
        for (Match m : club.getScheduledMatches()) {
            if (m == null || m.getMatchDateTime() == null || Boolean.TRUE.equals(m.getIsPlayed())
                    || ChronoUnit.DAYS.between(today.toLocalDate(), m.getMatchDateTime().toLocalDate()) != ahead
                    || (m.getMatchType() != null && m.getMatchType() == Match.FRIENDLY_MATCH)
                    || !com.rndmodgames.futtoboru.engine.fans.Derbies.isDerby(game, m)) {
                continue;
            }
            boolean home = club.getId().equals(m.getHomeClubId());
            Long rivalId = home ? m.getAwayClubId() : m.getHomeClubId();
            Club rival = rivalId == null ? null : game.getClubById(rivalId);
            if (rival == null) {
                continue;
            }
            Person secretary = person(game, c.getSecretaryId());
            int mood = com.rndmodgames.futtoboru.engine.fans.Supporters.of(club).getMood();
            messages.deliverMessage(letter(game, club, c, MSG_DERBY, today, "msg_committee_derby_title",
                    "msg_committee_derby_text", secretary != null ? fullName(secretary) : "", rival.getName(),
                    GameFormat.mediumDate(m.getMatchDateTime().toLocalDate()),
                    LanguageModLoader.getValue(com.rndmodgames.futtoboru.engine.fans.Supporters.bandKey(mood)),
                    LanguageModLoader.getValue(home ? "msg_derby_at_home" : "msg_derby_away")));
            return;
        }
    }

    public static Person person(SaveGame game, Long id) {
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

    static String fullName(Person p) {
        return ((p.getName() != null ? p.getName() : "") + " " + (p.getLastname() != null ? p.getLastname() : "")).trim();
    }
}
