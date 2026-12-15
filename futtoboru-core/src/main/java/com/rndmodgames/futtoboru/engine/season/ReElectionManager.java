package com.rndmodgames.futtoboru.engine.season;

import com.rndmodgames.futtoboru.engine.messages.LetterTokens;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiFunction;
import java.util.function.Function;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.LeagueStandingRow;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.MatchIncome;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.data.ReElection;
import com.rndmodgames.futtoboru.engine.AuthorityManager;
import com.rndmodgames.futtoboru.engine.era.EraRules;
import com.rndmodgames.futtoboru.engine.era.Hazards;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.EraProfile;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * G-08: the re-election vote at the end of a League season (Phase 5).
 *
 * <ol>
 *   <li><b>Open</b> ({@link #open}), when the season completes: if the League's rule ({@link ReElectionRule}, from the
 *       data) covers the season, its bottom clubs must retire and seek re-election; clubs outside the League apply
 *       (each decides from its own record, gates and strength, seeded). The meeting date is set; the next season is
 *       not generated until the vote ({@link #isPending}).</li>
 *   <li><b>Meeting</b> ({@link #holdDueMeetings}): every member club that is not up for re-election votes for as many
 *       candidates as there are places, weighted by each candidate's standing (record, gates, strength, League
 *       membership) and its own seeded preference. The most votes fill the places; ties go to the better standing,
 *       then the lower id. Losers leave the League (no other competition or level exists in the data yet, so they
 *       play friendlies and the cup); the elected clubs join for the next season.</li>
 * </ol>
 * LG-14: when the era says the League is larger next season ({@code league.topDivisionClubs} on the next season's
 * opening day, e.g. 14 from 1891-92), the same vote also fills the new places: places = the new size minus the
 * members who sit on (members minus the retiring clubs). The game's own vote decides who takes them (D17).
 * LG-1892b: when the era also gives the next season a Second Division ({@code league.secondDivisionClubs} &gt; 0), the
 * meeting holds a second ballot for its chairs: the ballot-one losers stand again (failed members first) unless they
 * struck out the form's Second Division clause ({@link ReElection#FIRST_ONLY}); the new First Division votes. With
 * {@code league.cupHolderExempt} the Cup holder in the bottom places is excused and nobody takes its turn. Both params
 * default to none, so a world without them meets as before. LG-1892d builds the Second Division's league from
 * {@link #secondDivisionElected} (hook: {@link #setSecondDivisionFormed}).
 * Real outcomes (1889: all four re-elected) are reference data only (D17): nothing here reads them. All draws are
 * forks of the game's seeded source, so the same seed holds the same vote. AI clubs and the player's club go through
 * the same path; the player's club also gets letters (notice + application, canvass report, result).
 */
public class ReElectionManager {

    public static final String MSG_CALL = "REELECTION_CALL";
    public static final String MSG_NOTICE = "REELECTION_NOTICE";
    public static final String MSG_CANVASS = "REELECTION_CANVASS";
    public static final String MSG_MEETING = "REELECTION_MEETING";
    public static final String MSG_RESULT = "REELECTION_RESULT";
    /** ALL-01d: "Apply to the League?" to the player's club outside it (Apply / Not this year). */
    public static final String MSG_APPLY = "REELECTION_APPLY";
    /** ER66-07: the voting member's letter (back a candidate / leave it to the committee). */
    public static final String MSG_BALLOT = "REELECTION_BALLOT";

    /** ALL-01d: an Alliance club's case before the League: its Alliance table plus this (D30: placeholder). */
    static final double ALLIANCE_BONUS = 0.10;
    /** ALL-01d: no reply to "Apply?": the committee applies when the club's standing reaches this (D30: placeholder). */
    static final double COMMITTEE_APPLY_STANDING = 0.45;
    /** ALL-01d: the four cuts of the five words of a club's chances, on the standing (D30: placeholder). */
    static final double[] CHANCE_CUTS = { 0.35, 0.45, 0.55, 0.70 };
    /** ALL-01d: the secretary's doubt about his own club's case, in attribute points either side (D30: placeholder). */
    static final double CHANCE_SPREAD = 1.0;

    /** Base chance that an eligible club outside the League applies, raised by its standing. */
    static final double APPLY_BASE = 0.10;
    static final double APPLY_PER_STANDING = 0.60;
    /** League members up for re-election start ahead: the members knew them (1889: all four re-elected). */
    static final double MEMBER_BONUS = 0.25;
    /** A voter's own liking for a candidate: standing times a seeded factor in [1 - x, 1 + x]. */
    static final double VOTER_SPREAD = 0.35;

    /** LG-1892b: the Second Division is within a weaker club's reach: added to its standing when it weighs applying (D30). */
    static final double SECOND_REACH = 0.15;
    /** LG-1892b: an AI club this sure of the First may strike out the Second Division clause (D30: placeholder)... */
    static final double FIRST_ONLY_STANDING = 0.80;
    /** ...with this chance (Liverpool's gamble of 1892; D30: placeholder). */
    static final double FIRST_ONLY_CHANCE = 0.15;

    /**
     * LG-1892b: what the era says of the League's next season besides its size: the chairs of a Second Division
     * filled at the same meeting (0: one division, today) and whether the Cup holder is excused re-election.
     */
    public record Divisions(int secondDivisionClubs, boolean cupHolderExempt) {
        public static final Divisions NONE = new Divisions(0, false);
    }

    private final Futtoboru game;
    private Function<League, ReElectionRule> rules = this::ruleFromData;
    /** LG-14: the League's size on a day (the next season's opening), or null when no era rule speaks for it. */
    private BiFunction<League, LocalDate, Integer> sizes = this::sizeFromEra;
    /** LG-1892b: the Second Division and the Cup-holder rule on a day (the next season's opening). */
    private BiFunction<League, LocalDate, Divisions> divisions = this::divisionsFromEra;
    /** LG-1892b: the FA Cup holder at the end of the season starting in a year, or null. */
    private Function<Integer, Long> cupHolder = year -> cupHolderOf(save(), year);
    /** LG-1892b: the hook LG-1892d replaces: called once the meeting has filled the Second Division. */
    private java.util.function.BiConsumer<League, CompetitionEdition> secondDivisionFormed =
            this::formSecondDivision; // LG-1892d

    /** LG-1892f: the First Division places the test matches decide for the season opening on a day (0: none). */
    private BiFunction<League, LocalDate, Integer> testMatchPlaces = (l, d) -> 0;

    /** LG-1892f: wired by the authority to {@link TestMatches#placesFor}: those places hold no re-election. */
    public void setTestMatchPlaces(BiFunction<League, LocalDate, Integer> places) {
        this.testMatchPlaces = places != null ? places : (l, d) -> 0;
    }

    public ReElectionManager(Futtoboru game) {
        this.game = game;
    }

    /** Tests: the rule of a league (default: its competition record in the game data). */
    public void setRules(Function<League, ReElectionRule> rules) {
        this.rules = rules;
    }

    /** Tests: the League's size for the season that opens on a day (default: the era's topDivisionClubs). */
    public void setSizes(BiFunction<League, LocalDate, Integer> sizes) {
        this.sizes = sizes;
    }

    /** Tests: the era's Second Division and Cup-holder rule for the season that opens on a day. */
    public void setDivisions(BiFunction<League, LocalDate, Divisions> divisions) {
        this.divisions = divisions;
    }

    /** Tests: the Cup holder of the season starting in a year (default: the FA Cup edition's champions). */
    public void setCupHolder(Function<Integer, Long> cupHolder) {
        this.cupHolder = cupHolder;
    }

    /** LG-1892d: the default hook: the Second Division becomes a league ({@link SecondDivision#form}). */
    private void formSecondDivision(League league, CompetitionEdition season) {
        SecondDivision.form(game, league, season, save().getGameDate());
    }

    /** LG-1892d: what to do once the meeting has elected the Second Division (default: {@link SecondDivision#form}). */
    public void setSecondDivisionFormed(java.util.function.BiConsumer<League, CompetitionEdition> hook) {
        this.secondDivisionFormed = hook != null ? hook : (l, s) -> {
        };
    }

    /**
     * LG-14: the places put to the vote: the retiring clubs' places plus the new ones when the League grows to
     * {@code size} (null: no rule, the size stays). Never fewer than the retiring places (a smaller League is not
     * modelled: none was before 1915).
     */
    public static int placesToFill(int members, int retiring, Integer size) {
        return retiring + extraPlaces(members, size);
    }

    /** LG-14: the new places when the League grows from {@code members} to {@code size} (0 when it does not). */
    public static int extraPlaces(int members, Integer size) {
        return size == null ? 0 : Math.max(0, size - members);
    }

    private SaveGame save() {
        return game.getCurrentGame();
    }

    // ---------------------------------------------------------------------------------------------------- open

    /**
     * Opens the re-election after a completed season (no-op when the rule does not cover it).
     *
     * @param standings the final table, champion first
     * @return true when a vote is now pending
     */
    public boolean open(League league, CompetitionEdition season, List<Club> standings, LocalDateTime now) {
        if (league == null || season == null || season.getReElection() != null || standings == null || now == null
                || league.isLapsed()) {
            return false;
        }
        if (Pyramids.movesByTable(Pyramids.ofDivision(dataIdOf(league)))) {
            return false; // NAC67-01 (D80): the pyramid's data moves its clubs by the tables (PyramidRollCall), no vote
        }
        // W-10: a club that folded (club-collapse hazard) leaves the League's table; its place opens below
        List<Club> folded = Hazards.takeFolds(save(), league);
        if (!folded.isEmpty()) {
            List<Club> rest = new ArrayList<>(standings);
            rest.removeIf(c -> folded.stream().anyMatch(f -> f.getId().equals(c.getId())));
            standings = rest;
        }
        ReElectionRule rule = rules.apply(league);
        int startYear = season.getStartDate() != null ? season.getStartDate().getYear() : now.getYear() - 1;
        boolean covered = rule != null && rule.appliesTo(startYear);
        int retiring = covered ? Math.min(rule.getPlaces(), standings.size() - 1) : 0;
        // LG-14: the League's size for next season, read on its opening day (the era rule, not the real lists, D17)
        LocalDate nextOpening = AuthorityManager.nextSeasonStart(startYear + 1).toLocalDate();
        // LG-1892f: the test matches decide the First Division's bottom places: no re-election for them (design §4 d)
        Integer tested = testMatchPlaces.apply(league, nextOpening);
        if (tested != null && tested > 0) {
            retiring = 0;
        }
        if (retiring > 0 && noVote.test(league, nextOpening)) {
            retiring = 0; // ER66-07: league.reelection NONE, no vote, the places stay as the table left them
        }
        Integer size = sizes.apply(league, nextOpening);
        int extra = extraPlaces(standings.size(), size);
        // LG-1892b: a Second Division filled at the same meeting, and the Cup holder excused (era, default none)
        Divisions split = divisions.apply(league, nextOpening);
        if (split == null) {
            split = Divisions.NONE;
        }
        if (split.secondDivisionClubs() > 0 && Leagues.byDataId(save(), SecondDivision.dataId()) != null) {
            split = new Divisions(0, split.cupHolderExempt()); // LG-1892d: formed once; later it fills its own chairs
        }
        Long excused = split.cupHolderExempt() && retiring > 0 ? excusedCupHolder(standings, retiring, startYear) : null;
        // ALL-01c: a league with chairs (the Alliance's twelve) also fills the chairs empty now
        int vacant = rule != null && rule.getChairs() != null
                ? Math.max(0, rule.getChairs() - standings.size() - extra) : 0;
        // W-10: a folded place is filled even when the League has no size rule (with one, the growth above covers it)
        int foldedPlaces = size == null && vacant == 0 ? folded.size() : 0;
        int places = Math.max(0, retiring - (excused != null ? 1 : 0)) + extra + vacant + foldedPlaces;
        if (places <= 0) {
            return false;
        }
        int afterDays = rule != null ? rule.getMeetingAfterDays() : 7;
        ReElection vote = new ReElection();
        vote.setPlaces(places);
        if (extra > 0) {
            vote.setExtraPlaces(extra);
            vote.setGrowsTo(size);
        }
        if (split.secondDivisionClubs() > 0) {
            vote.setSecondPlaces(split.secondDivisionClubs());
        }
        vote.setMeeting(meetingDay(rule, now.toLocalDate().plusDays(afterDays)).atStartOfDay());
        for (int i = standings.size() - retiring; i < standings.size(); i++) {
            if (!standings.get(i).getId().equals(excused)) { // 1892: the next club up does not take its place
                vote.getRetiringIds().add(standings.get(i).getId());
            }
        }
        vote.setCupHolderExcusedId(excused);
        Club ownBefore = ownClub();
        List<Club> floor = new ArrayList<>();
        for (Club club : eligibleApplicants(league)) {
            if (ownBefore != null && ownBefore.getId().equals(club.getId())) {
                vote.setOwnClubId(club.getId()); // ALL-01d: the secretary decides, by letter; no dice
                continue;
            }
            double standing = standing(club, league, season, now, false);
            double reach = vote.hasSecondBallot() ? SECOND_REACH : 0.0; // LG-1892b: the same weights as the committee's
            double chance = APPLY_BASE + APPLY_PER_STANDING * Math.min(1.0, standing + reach);
            RandomSource dice = game.random().fork("reelection:apply:" + season.getId() + ":" + club.getId());
            boolean rolled = dice.nextDouble() < chance;
            boolean strikes = vote.hasSecondBallot() && firstOnly(standing, dice);
            if (rolled) {
                vote.getApplicantIds().add(club.getId());
                if (strikes) {
                    vote.setFirstOnly(club.getId(), true); // LG-1892b: the clause struck out
                }
            } else if (vote.hasSecondBallot() && solvent(club)) {
                floor.add(club);
            }
        }
        // LG-1892h + FIX-APPLICANTS: the Alliance resolved to form the Second Division (Mar 1892): when the dice leave
        // fewer candidates than the meeting's places and chairs, solvent clubs that did not roll apply too, best
        // standing first, until there are enough; the rest stay where they are (the Alliance carries on at level 3)
        floorApplicants(vote, floor, league, season, now);
        pinHistory(league, vote, startYear, ownBefore); // ER66-07
        season.setReElection(vote);
        Log.info(Log.ENGINE_AUTHORITY, "ReElectionManager", league.getName() + ": " + retiring + " clubs seek re-election, "
                + extra + " new places, " + vote.getApplicantIds().size() + " applicants, meeting "
                + vote.getMeeting().toLocalDate());

        MessageManager messages = game.getGameEngine().getMessageManager();
        Club own = ownClub();
        // ARG67R-10: the call goes to the player whose league it is, or whose club is in the vote; not to another body's club
        if (Leagues.isNewsFor(save(), league) || (own != null && vote.candidates().contains(own.getId()))) {
            messages.deliverMessage(callMessage(league, season, vote));
        }
        if (own != null && own.getId().equals(vote.getOwnClubId())) {
            messages.deliverMessage(applyMessage(league, season, vote, own, now)); // ALL-01d
        }
        if (own != null && ReElectionBallot.sent(startYear, com.rndmodgames.futtoboru.engine.country.CountryContext.of(league)) && Leagues.lists(league, own)
                && !vote.getRetiringIds().contains(own.getId()) && !vote.candidates().isEmpty()) {
            messages.deliverMessage(ballotMessage(league, season, vote)); // ER66-07: the member's vote
        }
        if (own != null && vote.candidates().contains(own.getId())) {
            boolean member = vote.getRetiringIds().contains(own.getId());
            messages.deliverMessage(noticeMessage(league, season, vote, own, member));
            Message canvass = canvassMessage(league, season, vote, own, now);
            LocalDateTime replyBy = vote.getMeeting().minusDays(1);
            ReplyMarks.mark(canvass, replyBy.isBefore(now) ? now.toLocalDate() : replyBy.toLocalDate()); // RE-01
            LocalDateTime canvassDay = now.plusDays(Math.max(1, afterDays / 2));
            if (canvassDay.isBefore(vote.getMeeting())) {
                canvass.setScheduledDate(canvassDay);
                messages.scheduleMessage(canvass);
            } else {
                messages.deliverMessage(canvass);
            }
        }
        return true;
    }

    /** ER66-07: whether the era holds no vote for this league on a day (default: the era word); tests replace it. */
    private java.util.function.BiPredicate<League, LocalDate> noVote = this::eraHasNoVote;

    /** Tests: whether the league holds no re-election vote on a day. */
    public void setNoVote(java.util.function.BiPredicate<League, LocalDate> noVote) {
        this.noVote = noVote != null ? noVote : this::eraHasNoVote;
    }

    /** ER66-07: true when the era word {@code league.reelection} is NONE for this English League division. */
    private boolean eraHasNoVote(League league, LocalDate day) {
        String id = dataIdOf(league);
        if (id == null || !Leagues.legacyPyramid().equals(Pyramids.ofDivision(id))) {
            return false;
        }
        return com.rndmodgames.futtoboru.engine.era.PostwarRules.reelection(EraRules.at(day, Leagues.legacyTop()))
                == com.rndmodgames.futtoboru.engine.era.PostwarRules.Reelection.NONE;
    }

    /**
     * ER66-07: history wins in the pinned years ({@link ReElectionHistory}): the club that went out is among the
     * retiring (the best placed of them makes room if it finished higher), the club that came in is an applicant when
     * it has a record. Nothing happens when the club that went out is not in this League.
     */
    private void pinHistory(League league, ReElection vote, int startYear, Club own) {
        ReElectionHistory.Swap swap = ReElectionHistory.of(startYear);
        if (swap == null || vote.getRetiringIds().isEmpty()) {
            return;
        }
        Club out = ReElectionHistory.find(save(), swap.outDataId());
        if (out == null || !Leagues.lists(league, out)) {
            return;
        }
        if (!vote.getRetiringIds().contains(out.getId())) {
            vote.getRetiringIds().remove(0);
            vote.getRetiringIds().add(out.getId());
        }
        Club in = ReElectionHistory.find(save(), swap.inDataId());
        Long inId = null;
        if (in != null && !Leagues.lists(league, in) && (own == null || !own.getId().equals(in.getId()))) {
            if (!vote.getApplicantIds().contains(in.getId())) {
                vote.getApplicantIds().add(in.getId());
            }
            inId = in.getId();
        }
        vote.setPinned(out.getId(), inId);
    }

    /** ER66-07: a pinned vote: the club that went out has no friends at the meeting, the one that came in has many. */
    static void pinBias(ReElection vote, List<Long> candidates, double[] standing) {
        int out = vote.getPinnedOutId() != null ? candidates.indexOf(vote.getPinnedOutId()) : -1;
        int in = vote.getPinnedInId() != null ? candidates.indexOf(vote.getPinnedInId()) : -1;
        if (out >= 0) {
            standing[out] = 0.01;
        }
        if (in >= 0) {
            standing[in] += 2.0;
        }
    }

    /** ER66-07: whatever the dice did, a pinned club that went out is not elected and the next best takes its place. */
    static void pinResult(ReElection vote, List<Long> candidates, List<Integer> order) {
        Long out = vote.getPinnedOutId();
        if (out == null || !vote.getElectedIds().remove(out)) {
            return;
        }
        for (int i : order) {
            Long id = candidates.get(i);
            if (vote.getElectedIds().size() >= vote.getPlaces()) {
                break;
            }
            if (!id.equals(out) && !vote.getElectedIds().contains(id)) {
                vote.getElectedIds().add(id);
            }
        }
    }

    /** LG-1892h: a club deeper in debt than this is insolvent and does not apply as of right (D30: placeholder). */
    static final java.math.BigDecimal INSOLVENT_DEBT = new java.math.BigDecimal("200");

    /** LG-1892h: true unless the club owes more than {@link #INSOLVENT_DEBT} (1892: St George's did not apply). */
    static boolean solvent(Club club) {
        return club.getClubBalance() == null || com.rndmodgames.futtoboru.engine.finances.BookMoney.balancePounds(club).compareTo(INSOLVENT_DEBT.negate()) >= 0;
    }

    /**
     * FIX-APPLICANTS: the floor of the meeting that forms the Second Division: while the retiring clubs and the
     * applicants are fewer than the places plus the chairs, the next of {@code floor} (the eligible solvent clubs that
     * did not roll, best standing first, then id) applies.
     */
    private void floorApplicants(ReElection vote, List<Club> floor, League league, CompetitionEdition season,
            LocalDateTime now) {
        int wanted = vote.getPlaces() + (vote.getSecondPlaces() != null ? vote.getSecondPlaces() : 0);
        if (!vote.hasSecondBallot() || floor.isEmpty()
                || vote.getRetiringIds().size() + vote.getApplicantIds().size() >= wanted) {
            return;
        }
        Map<Long, Double> s = new LinkedHashMap<>();
        for (Club c : floor) {
            s.put(c.getId(), standing(c, league, season, now, false));
        }
        floor.sort(Comparator.comparing((Club c) -> -s.get(c.getId())).thenComparing(Club::getId));
        for (Club c : floor) {
            if (vote.getRetiringIds().size() + vote.getApplicantIds().size() >= wanted) {
                break;
            }
            vote.getApplicantIds().add(c.getId());
        }
    }

    /**
     * FIX-APPLICANTS: a club of amateurs does not apply to a league of professionals: one of the data's {@code amateur}
     * wage band (the old boys' clubs and the southern and Sheffield amateurs, who stood against professionalism) with
     * no professional on its books. A club of that band that has turned professional may; a club that engages only
     * amateurs for want of money (FIX-DEBT) is not of that stance and may apply.
     */
    public static boolean amateurClub(Club club, int year) {
        if (club.getDataId() == null || !ContractBand.AMATEUR.equals(ContractBand.forStanding(
                DatabaseLoader.getInstance().getContractBands(year), club.getDataId(), ContractBand.OTHER).getStanding())) {
            return false;
        }
        if (club.getPlayerContracts() != null) {
            for (PlayerContract c : club.getPlayerContracts()) {
                if (c != null && !Boolean.FALSE.equals(c.getIsActive()) && !c.isAmateur()) {
                    return false;
                }
            }
        }
        return true;
    }

    private int bandYear() {
        return save() != null && save().getGameDate() != null ? save().getGameDate().getYear() : 1888;
    }

    /** LG-1892b: an AI applicant strikes out the Second Division clause only when very sure of the First (seeded). */
    static boolean firstOnly(double standing, RandomSource dice) {
        return standing >= FIRST_ONLY_STANDING && dice.nextDouble() < FIRST_ONLY_CHANCE;
    }

    /**
     * FIX-SOAK3: from 1889-90 the League closes before the Cup final (and a drawn final's replay comes later still), so
     * the holder may be unknown when the vote opens. At the meeting (which waits for the Cup, {@link #waitsForCup}) a
     * holder among the retiring clubs is excused as {@link #excusedCupHolder} would have done; nobody takes its turn.
     */
    private void settleCupHolder(League league, CompetitionEdition season, ReElection vote) {
        if (vote.getCupHolderExcusedId() != null || season.getStartDate() == null || vote.getRetiringIds().isEmpty()) {
            return;
        }
        int startYear = season.getStartDate().getYear();
        Divisions split = divisions.apply(league, AuthorityManager.nextSeasonStart(startYear + 1).toLocalDate());
        if (split == null || !split.cupHolderExempt()) {
            return;
        }
        Long holder = cupHolder.apply(startYear);
        if (holder == null || !vote.getRetiringIds().remove(holder)) {
            return;
        }
        vote.setCupHolderExcusedId(holder);
        vote.setPlaces(Math.max(0, vote.getPlaces() - 1));
        Log.info(Log.ENGINE_AUTHORITY, "ReElectionManager", league.getName() + ": the Cup holder is excused at the meeting");
    }

    /** LG-1892b: the Cup holder when it is among the bottom {@code retiring} clubs, else null. */
    private Long excusedCupHolder(List<Club> standings, int retiring, int startYear) {
        Long holder = cupHolder.apply(startYear);
        if (holder == null) {
            return null;
        }
        for (int i = standings.size() - retiring; i < standings.size(); i++) {
            if (holder.equals(standings.get(i).getId())) {
                return holder;
            }
        }
        return null;
    }

    /** LG-1892b: the champions of the FA Cup edition of the season starting in {@code year} (final in spring), or null. */
    public static Long cupHolderOf(SaveGame save, int year) {
        return cupHolderOf(save, null, year);
    }

    /**
     * DC-06w2 (D80): the champions of the league's national cup ({@link #nationalCupOf}) edition of the season starting
     * in {@code year}, or null.
     */
    public static Long cupHolderOf(SaveGame save, League league, int year) {
        String cupId = nationalCupOf(save, league);
        if (save == null || save.getAllCups() == null || cupId == null) {
            return null;
        }
        for (com.rndmodgames.futtoboru.data.Competition cup : save.getAllCups()) {
            if (cup == null || !cupId.equals(cup.getDataId()) || cup.getEditions() == null) {
                continue;
            }
            for (CompetitionEdition e : cup.getEditions()) {
                if (e != null && e.getStartDate() != null && e.getStartDate().getYear() == year) {
                    return e.getChampionsId();
                }
            }
        }
        return null;
    }

    /**
     * LG-1892b: the clubs the meeting after the season starting in {@code year} elected to the Second Division, most
     * votes first (empty when it formed none). LG-1892d reads it to build the Second Division's league.
     */
    public static List<Long> secondDivisionElected(League league, int year) {
        CompetitionEdition season = editionStarting(league, year);
        ReElection vote = season != null ? season.getReElection() : null;
        return vote != null && vote.isHeld() ? new ArrayList<>(vote.getSecondElectedIds()) : new ArrayList<>();
    }

    /**
     * ALL-01c: the meeting day of a league that meets after another ({@link ReElectionRule#getAfterCompetition}): no
     * earlier than the day after that league's pending meeting. The day may move later again at the vote
     * ({@link #waitsForEarlierMeeting}) when the other league has not yet finished its season.
     */
    private LocalDate meetingDay(ReElectionRule rule, LocalDate day) {
        League first = earlierLeague(rule);
        CompetitionEdition pending = pendingSeason(first);
        if (pending != null && pending.getReElection().getMeeting() != null) {
            LocalDate after = pending.getReElection().getMeeting().toLocalDate().plusDays(1);
            return after.isAfter(day) ? after : day;
        }
        return day;
    }

    /** @return the league whose meeting comes first under this rule (not the league itself), or null */
    private League earlierLeague(ReElectionRule rule) {
        if (rule == null || rule.getAfterCompetition() == null) {
            return null;
        }
        return Leagues.byDataId(save(), rule.getAfterCompetition());
    }

    /** @return a league whose pending meeting comes after this league's (the Alliance after the League), or null */
    private League laterLeague(League league) {
        String id = Leagues.declaredIdOf(save(), league);
        for (League l : Leagues.all(save())) {
            if (l == league || pendingSeason(l) == null) {
                continue;
            }
            ReElectionRule r = rules.apply(l);
            if (r != null && r.getAfterCompetition() != null
                    && (r.getAfterCompetition().equals(id) || (id == null && Leagues.isTopOf(save(), league, Leagues.legacyPyramid())
                            && Pyramids.tops(Leagues.legacyPyramid()).contains(r.getAfterCompetition())))) {
                return l;
            }
        }
        return null;
    }

    /** ALL-01c: days a later meeting waits at most for the earlier one (no dead end, INV-01). */
    static final int MAX_WAIT_DAYS = 60;

    /**
     * ALL-01c: the Alliance meets after the League: while the League still plays this season, waits for its vote, or
     * holds it today, the later league's meeting waits (to the day after). Never more than {@link #MAX_WAIT_DAYS}.
     */
    boolean waitsForEarlierMeeting(League league, CompetitionEdition season, LocalDateTime now) {
        League first = earlierLeague(rules.apply(league));
        if (first == null || first == league || season.getStartDate() == null) {
            return false;
        }
        LocalDateTime meeting = season.getReElection().getMeeting();
        if (meeting != null && now.isAfter(meeting.plusDays(MAX_WAIT_DAYS))) {
            return false;
        }
        if (pendingSeason(first) != null) {
            return true;
        }
        CompetitionEdition same = editionStarting(first, season.getStartDate().getYear());
        if (same == null) {
            return false; // the other league played no season this year
        }
        if (same.getFinalStandings().isEmpty()) {
            return true; // still playing
        }
        ReElection v = same.getReElection();
        return v != null && v.getMeeting() != null && !now.toLocalDate().isAfter(v.getMeeting().toLocalDate());
    }

    /**
     * FIX-SOAK3: an English league's annual meeting waits while the same season's FA Cup is undecided (from 1889-90
     * the League closes on 22 Mar and the final is a week later: a drawn final's replay fell after a meeting held
     * seven days after the last League match). Never more than {@link #MAX_WAIT_DAYS} past the meeting day.
     */
    boolean waitsForCup(League league, CompetitionEdition season, LocalDateTime now) {
        LocalDateTime meeting = season.getReElection().getMeeting();
        if (meeting != null && now.isAfter(meeting.plusDays(MAX_WAIT_DAYS))) {
            return false;
        }
        return cupUndecided(save(), league, season);
    }

    /** @return true when the FA Cup edition of the season's start year has started and has no winner yet */
    static boolean cupUndecided(SaveGame save, League league, CompetitionEdition season) {
        if (save == null || save.getAllCups() == null || season == null || season.getStartDate() == null
                || com.rndmodgames.futtoboru.engine.temporal.CalendarRules.hasOwn(league.getCountryDataId())) {
            return false;
        }
        int year = season.getStartDate().getYear();
        String cupId = nationalCupOf(save, league);
        for (com.rndmodgames.futtoboru.data.Competition cup : save.getAllCups()) {
            if (cup == null || cupId == null || !cupId.equals(cup.getDataId()) || cup.getEditions() == null) {
                continue;
            }
            for (CompetitionEdition e : cup.getEditions()) {
                if (e != null && e.getStartDate() != null && e.getStartDate().getYear() == year) {
                    return e.getChampionsId() == null;
                }
            }
        }
        return false;
    }

    /**
     * DC-06w2 (D80): the national cup (competition data id) of the league's pyramid ({@code pyramids.json}
     * {@code nationalCup}), else the legacy pyramid's (a league outside every pyramid, or none given: the FA Cup).
     */
    static String nationalCupOf(SaveGame save, League league) {
        String own = league != null ? Pyramids.nationalCupOf(Leagues.pyramidOf(save, league)) : null;
        return own != null ? own : Pyramids.nationalCupOf(Leagues.legacyPyramid());
    }

    private static CompetitionEdition editionStarting(League league, int year) {
        if (league == null || league.getEditions() == null) {
            return null;
        }
        for (CompetitionEdition e : league.getEditions()) {
            if (e != null && e.getStartDate() != null && e.getStartDate().getYear() == year) {
                return e;
            }
        }
        return null;
    }

    /** ALL-01c: the members a league voted out at its meeting after the season starting in {@code year}. */
    public static List<Long> votedOut(League league, int year) {
        List<Long> out = new ArrayList<>();
        CompetitionEdition season = editionStarting(league, year);
        ReElection vote = season != null ? season.getReElection() : null;
        if (vote != null && vote.isHeld()) {
            for (Long id : vote.getRetiringIds()) {
                if (!vote.getElectedIds().contains(id)) {
                    out.add(id);
                }
            }
        }
        return out;
    }

    /**
     * FIX-PACK98-DIV1 (D31): an applicant that is already a member when the meeting sits is no candidate. The test
     * matches are played between the vote's opening and the meeting (which waits for them): a Second Division club
     * that applied and then went up by test match (Accrington, 1898) was elected again, filled one of the new places
     * and left the First Division one club short of its size.
     */
    static void dropMembers(SaveGame save, League league, ReElection vote) {
        if (save == null || league == null) {
            return;
        }
        vote.getApplicantIds().removeIf(id -> {
            Club c = save.getClubById(id);
            return c != null && Leagues.lists(league, c);
        });
    }

    /**
     * ALL-01c: the vote as it stands on the day of the meeting, after the earlier league's meeting moved clubs: a
     * retiring member that has gone to another league is no longer up for re-election, an applicant now in a league
     * withdraws (from a lower league only: a League applicant may come from the Alliance), the clubs the earlier
     * league voted out apply, and a league with chairs puts every empty chair to the vote.
     */
    void settleCandidates(League league, CompetitionEdition season, ReElection vote) {
        vote.getRetiringIds().removeIf(id -> {
            Club c = save().getClubById(id);
            return c != null && !Leagues.lists(league, c);
        });
        boolean lower = !Leagues.isTopOf(save(), league, Leagues.legacyPyramid());
        if (lower) {
            vote.getApplicantIds().removeIf(id -> {
                Club c = save().getClubById(id);
                return c != null && !Leagues.mayApplyFrom(save(), Leagues.of(save(), c), league); // LG-1892d: by level
            });
        }
        ReElectionRule rule = rules.apply(league);
        League first = earlierLeague(rule);
        if (lower && first != null && first != league && season.getStartDate() != null) {
            for (Long id : votedOut(first, season.getStartDate().getYear())) {
                Club c = save().getClubById(id);
                if (c != null && Leagues.of(save(), c) == null && c.getPlayers() != null && c.getPlayers().size() >= 11
                        && c.getStadium() != null && !vote.candidates().contains(id)) {
                    vote.getApplicantIds().add(id); // a club the League voted out always applies
                }
            }
        }
        settleOwnApplication(league, vote, lower); // ALL-01d
        dropMembers(save(), league, vote); // FIX-PACK98-DIV1
        if (rule != null && rule.getChairs() != null) {
            int sitting = 0;
            for (Club c : league.getLeagueClubs()) {
                if (c != null && !vote.getRetiringIds().contains(c.getId())) {
                    sitting++;
                }
            }
            vote.setPlaces(Math.max(0, rule.getChairs() - sitting));
        }
    }

    /**
     * ALL-01d: the player's club asked by letter: the secretary's answer stands, else the committee's default (said
     * in the letter). Not this year takes the club out (also a League loser's automatic application to the Alliance).
     */
    private void settleOwnApplication(League league, ReElection vote, boolean lower) {
        Long id = vote.getOwnClubId();
        if (id == null || vote.getRetiringIds().contains(id)) {
            return;
        }
        String decision = vote.ownDecision();
        if (ReElection.DECLINE.equals(decision)) {
            vote.getApplicantIds().remove(id);
            vote.setFirstOnly(id, false);
            return;
        }
        boolean firstOnly = ReElection.FIRST_ONLY.equals(decision) && vote.hasSecondBallot();
        Club c = save().getClubById(id);
        if ((ReElection.APPLY.equals(decision) || firstOnly) && c != null && !vote.getApplicantIds().contains(id)
                && mayApply(league, c, lower)) {
            vote.getApplicantIds().add(id);
        }
        if (vote.getApplicantIds().contains(id)) {
            vote.setFirstOnly(id, firstOnly); // LG-1892b: the form's Second Division clause as answered
        }
    }

    /** ALL-01d: a club may stand as an applicant now: not in this league (nor in any for a lower one), an XI, a ground. */
    private boolean mayApply(League league, Club c, boolean lower) {
        if (Leagues.lists(league, c) || (lower && !Leagues.mayApplyFrom(save(), Leagues.of(save(), c), league))) {
            return false;
        }
        return c.getPlayers() != null && c.getPlayers().size() >= 11 && c.getStadium() != null
                && !Hazards.folded(save(), c) && !amateurClub(c, bandYear()); // FIX-APPLICANTS
    }

    /** Clubs outside the League, in its country, with a squad that can field an XI; by id. */
    List<Club> eligibleApplicants(League league) {
        Set<Long> members = new LinkedHashSet<>();
        Long countryId = null;
        for (Club c : league.getLeagueClubs()) {
            if (c != null) {
                members.add(c.getId());
                if (countryId == null && c.getCountry() != null) {
                    countryId = c.getCountry().getId();
                }
            }
        }
        Map<Long, Club> out = new LinkedHashMap<>();
        if (save() == null || save().getAllClubs() == null) {
            return new ArrayList<>();
        }
        boolean lower = !Leagues.isTopOf(save(), league, Leagues.legacyPyramid());
        int year = bandYear();
        for (Club c : save().getAllClubs()) {
            if (c == null || c.getId() == null || members.contains(c.getId()) || out.containsKey(c.getId())) {
                continue;
            }
            if (lower && !Leagues.mayApplyFrom(save(), Leagues.of(save(), c), league)) {
                continue; // ALL-01c: a lower league takes no club of its own level or above (LG-1892d: by level)
            }
            if (countryId != null && (c.getCountry() == null || !countryId.equals(c.getCountry().getId()))) {
                continue;
            }
            if (c.getPlayers() == null || c.getPlayers().size() < 11 || c.getStadium() == null
                    || Hazards.folded(save(), c)) { // W-10: a folded club does not apply
                continue;
            }
            if (amateurClub(c, year)) {
                continue; // FIX-APPLICANTS: amateurs stood against the professional League
            }
            out.put(c.getId(), c);
        }
        List<Club> list = new ArrayList<>(out.values());
        list.sort(Comparator.comparing(Club::getId));
        return list;
    }

    // ------------------------------------------------------------------------------------------------- meeting

    /** @return true while a completed season of this league waits for its annual meeting */
    public boolean isPending(League league) {
        return pendingSeason(league) != null;
    }

    /** G-04: the same, for callers without the manager (the contract rollover waits for the vote) */
    public static boolean hasPendingMeeting(League league) {
        return pendingSeason(league) != null;
    }

    /** GRD-03c: the day the league's next annual meeting is held, or null while no season waits for one */
    public static LocalDateTime pendingMeetingDate(League league) {
        CompetitionEdition e = pendingSeason(league);
        return e != null && e.getReElection().getMeeting() != null ? e.getReElection().getMeeting() : null;
    }

    /**
     * FIX-SECTION-VOTE (D31): true while another league's annual vote may still elect one of {@code league}'s clubs
     * away before the season opening on {@code nextStart}: that league's vote is pending with one of them standing (or
     * free to stand), or its season before that day is still being played and its membership is the game's own vote
     * (not a season pack's roll call). The league's next season (and its fixtures) waits for that vote, as the
     * period's elections came in May and June and the fixtures after (Wycombe Wanderers, elected to the League after
     * the Southern League had drawn its 1898-99 fixtures, left orphan fixtures and a short section behind).
     */
    public boolean voteMayTakeFrom(League league, LocalDateTime nextStart) {
        SaveGame save = save();
        if (save == null || league == null || nextStart == null || league.getLeagueClubs() == null
                || league.getLeagueClubs().isEmpty()) {
            return false;
        }
        DatabaseLoader db = DatabaseLoader.getInstance();
        for (League other : Leagues.all(save)) {
            if (other == null || other == league || other.isLapsed()) {
                continue;
            }
            CompetitionEdition pending = pendingSeason(other);
            boolean open = pending != null;
            if (!open) {
                open = playingBefore(other, nextStart, db)
                        && LeagueRollCall.members(db, other, nextStart.getYear()).isEmpty();
            }
            if (!open) {
                continue;
            }
            Set<Long> standing = new LinkedHashSet<>();
            if (pending != null) {
                standing.addAll(pending.getReElection().candidates());
            }
            for (Club c : eligibleApplicants(other)) {
                standing.add(c.getId());
            }
            for (Club c : league.getLeagueClubs()) {
                if (c != null && standing.contains(c.getId())) {
                    return true;
                }
            }
        }
        return false;
    }

    /** a season of the league (a season of play, not a reference edition) has no final table and opened before the day */
    private static boolean playingBefore(League league, LocalDateTime day, DatabaseLoader db) {
        if (league.getEditions() == null) {
            return false;
        }
        for (CompetitionEdition e : league.getEditions()) {
            if (e != null && e.getFinalStandings().isEmpty() && e.getStartDate() != null
                    && e.getStartDate().isBefore(day) && (db == null || db.isPlayEdition(e))) {
                return true;
            }
        }
        return false;
    }

    private static CompetitionEdition pendingSeason(League league) {
        if (league == null || league.getEditions() == null) {
            return null;
        }
        for (CompetitionEdition e : league.getEditions()) {
            if (e != null && e.getReElection() != null && !e.getReElection().isHeld()) {
                return e;
            }
        }
        return null;
    }

    /**
     * Holds every annual meeting that is due today.
     *
     * @return the leagues whose membership was voted on (their next season can now be generated)
     */
    public List<League> holdDueMeetings(List<League> leagues, LocalDateTime now) {
        List<League> held = new ArrayList<>();
        if (leagues == null || now == null) {
            return held;
        }
        for (League league : new ArrayList<>(leagues)) { // LG-1892d: a meeting may add the Second Division
            CompetitionEdition season = pendingSeason(league);
            if (season != null) {
                sendOwnCanvass(league, season, now); // ALL-01d
            }
            if (season != null && !now.isBefore(season.getReElection().getMeeting())) {
                if (waitsForEarlierMeeting(league, season, now)) {
                    continue; // ALL-01c: the Alliance meets after the League
                }
                if (waitsForCup(league, season, now)) {
                    continue; // FIX-SOAK3: the meeting is held once the season's Cup is decided
                }
                // held after its day (it waited for the earlier league or the Cup): held on the day it met
                if (now.toLocalDate().isAfter(season.getReElection().getMeeting().toLocalDate())) {
                    season.getReElection().setMeeting(now.toLocalDate().atStartOfDay()); // held on the day it met
                }
                hold(league, season, now);
                held.add(league);
            }
        }
        return held;
    }

    /**
     * ALL-01d: once the secretary has applied by letter, the notice and the canvass (RE-01) follow on the next day
     * before the meeting, as for a club whose committee applied.
     */
    private void sendOwnCanvass(League league, CompetitionEdition season, LocalDateTime now) {
        ReElection vote = season.getReElection();
        Club own = ownClub();
        if (own == null || vote.isOwnCanvassSent() || !own.getId().equals(vote.getOwnClubId())
                || !(ReElection.APPLY.equals(vote.getOwnAnswer()) || ReElection.FIRST_ONLY.equals(vote.getOwnAnswer()))
                || !vote.getApplicantIds().contains(own.getId())
                || vote.getMeeting() == null || !now.toLocalDate().isBefore(vote.getMeeting().toLocalDate())) {
            return;
        }
        vote.setOwnCanvassSent(true);
        MessageManager messages = game.getGameEngine().getMessageManager();
        messages.deliverMessage(noticeMessage(league, season, vote, own, false));
        Message canvass = canvassMessage(league, season, vote, own, now);
        ReplyMarks.mark(canvass, vote.getMeeting().minusDays(1).toLocalDate());
        messages.deliverMessage(canvass);
    }

    void hold(League league, CompetitionEdition season, LocalDateTime now) {
        ReElection vote = season.getReElection();
        settleCupHolder(league, season, vote); // FIX-SOAK3
        settleCandidates(league, season, vote); // ALL-01c
        List<Long> candidates = vote.candidates();
        Map<Long, Club> clubs = new LinkedHashMap<>();
        double[] standing = new double[candidates.size()];
        for (int i = 0; i < candidates.size(); i++) {
            Club c = save().getClubById(candidates.get(i));
            clubs.put(candidates.get(i), c);
            standing[i] = c == null ? 0.0
                    : standing(c, league, season, now, vote.getRetiringIds().contains(c.getId()));
        }
        // RE-01: the canvass (the player's by letter, the AI's drawn now) nudges each candidate's standing
        Club ownClub = ownClub();
        ReElectionCanvass.canvassAi(game, vote, season.getId(), ownClub != null ? ownClub.getId() : null, now);
        int campaignYear = season.getStartDate() != null ? season.getStartDate().getYear() + 1 : now.getYear();
        for (int i = 0; i < candidates.size(); i++) {
            standing[i] += ReElectionCanvass.bonus(vote.canvassOf(candidates.get(i)));
            if (vote.hasSecondBallot()) {
                standing[i] += ExpansionCampaign.bonus(save(), candidates.get(i), campaignYear); // ELECT-92
            }
        }
        pinBias(vote, candidates, standing); // ER66-07
        List<Club> voters = new ArrayList<>();
        for (Club c : league.getLeagueClubs()) {
            if (c != null && !vote.getRetiringIds().contains(c.getId())) {
                voters.add(c);
            }
        }
        // ER66-07: the secretary of a voting member club may have backed a candidate: his vote goes there first
        int backed = vote.getOwnBackedId() != null ? candidates.indexOf(vote.getOwnBackedId()) : -1;
        forcedFirst = backed >= 0 && ownClub != null ? Map.of(ownClub.getId(), backed) : null;
        int[] votes;
        try {
            votes = tally(candidates, standing, voters, vote.getPlaces(), season.getId());
        } finally {
            forcedFirst = null;
        }

        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < candidates.size(); i++) {
            order.add(i);
        }
        order.sort((a, b) -> votes[a] != votes[b] ? Integer.compare(votes[b], votes[a])
                : standing[a] != standing[b] ? Double.compare(standing[b], standing[a])
                : Long.compare(candidates.get(a), candidates.get(b)));
        vote.getVotes().clear();
        for (int v : votes) {
            vote.getVotes().add(v);
        }
        vote.getElectedIds().clear();
        for (int k = 0; k < Math.min(vote.getPlaces(), order.size()); k++) {
            vote.getElectedIds().add(candidates.get(order.get(k)));
        }
        pinResult(vote, candidates, order); // ER66-07
        if (vote.hasSecondBallot()) {
            secondBallot(league, season, vote, candidates, standing, clubs); // LG-1892b
        }
        String campaignLine = vote.hasSecondBallot() ? ExpansionCampaign.judge(save(), campaignYear,
                vote.getElectedIds(), vote.getSecondElectedIds()) : ""; // ELECT-92
        vote.setHeld(true);
        AnnualMeeting.hold(game, league, season, now); // AGM-01a: each club's meeting, from the books as they stand

        // membership for the next season: the losers leave, the elected applicants join
        for (Long id : vote.getRetiringIds()) {
            if (!vote.getElectedIds().contains(id)) {
                Club out = clubs.get(id);
                if (out != null) {
                    Leagues.leave(league, out);
                } else {
                    league.getLeagueClubs().removeIf(c -> c != null && id.equals(c.getId()));
                }
                Log.info(Log.ENGINE_AUTHORITY, "ReElectionManager", (out != null ? out.getName() : id)
                        + " not re-elected: leaves " + league.getName());
            }
        }
        for (Long id : vote.getElectedIds()) {
            Club in = clubs.get(id);
            if (in != null && !vote.getRetiringIds().contains(id)) {
                Leagues.join(save(), league, in); // ALL-01a: the one-league rule, it leaves any other league
                // FIX-FULLSEASON (D31): elected after the rollover, it signs the men its League band needs
                int signed = com.rndmodgames.futtoboru.engine.contracts.ContractManager.topUpJoiningClub(save(), in,
                        now.toLocalDate(), game.random().fork("reelection:join:" + season.getId()));
                Log.info(Log.ENGINE_AUTHORITY, "ReElectionManager", in.getName() + " elected to " + league.getName()
                        + (signed > 0 ? "; signed " + signed + " men for its League side" : ""));
            }
        }

        if (vote.hasSecondBallot()) {
            secondDivisionFormed.accept(league, season); // LG-1892d builds the Second Division's league here
        }

        MessageManager messages = game.getGameEngine().getMessageManager();
        messages.deliverMessage(meetingMessage(league, season, vote, clubs, order));
        Club own = ownClub();
        if (own != null && candidates.contains(own.getId())) {
            Message result = resultMessage(league, season, vote, own, now);
            if (!campaignLine.isEmpty()) {
                LetterTokens.append(result, "\n\n" + campaignLine); // ELECT-92
            }
            messages.deliverMessage(result);
        } else if (own != null && !campaignLine.isEmpty()) {
            // ELECT-92: a League secretary who backed candidates hears how they fared
            messages.deliverMessage(message(MessageCategory.AUTHORITY, ExpansionCampaign.MSG_RESULT,
                    MessagePriority.NORMAL, LanguageModLoader.getValue("elect92_result_title"), campaignLine));
        }
    }

    /**
     * ELECT-92: the field of the expansion campaign on {@code today}: null unless the next season's era gives the
     * Football League a Second Division it does not have yet. Voters are the members not likely to retire (the bottom
     * of the table as it stands), the places the new size less those who sit on, the outsiders every club that may
     * apply; each case as {@link #standing} weighs it today (cached for the day).
     */
    public ExpansionCampaign.Field campaignField(LocalDate today) {
        SaveGame s = save();
        League league = s != null ? Leagues.topOf(s, Leagues.legacyPyramid()) : null;
        if (league == null || today == null || league.isLapsed() || Leagues.byDataId(s, SecondDivision.dataId()) != null) {
            return null;
        }
        LocalDate opening = AuthorityManager.nextSeasonStart(today.getYear()).toLocalDate();
        Divisions split = divisions.apply(league, opening);
        if (split == null || split.secondDivisionClubs() <= 0) {
            return null;
        }
        CompetitionEdition season = editionStarting(league, today.getYear() - 1);
        if (season == null) {
            return null;
        }
        List<Club> members = new ArrayList<>();
        for (Club c : league.getLeagueClubs()) {
            if (c != null) {
                members.add(c);
            }
        }
        if (members.size() < 2) {
            return null;
        }
        ReElectionRule rule = rules.apply(league);
        int retiringN = rule != null && rule.appliesTo(today.getYear() - 1)
                ? Math.min(rule.getPlaces(), members.size() - 1) : 0;
        List<Club> table = new ArrayList<>(members);
        table.sort(Comparator.comparing((Club c) -> -(c.getPoints() != null ? c.getPoints() : 0))
                .thenComparing(Club::getId));
        List<Club> retiring = new ArrayList<>(table.subList(table.size() - retiringN, table.size()));
        int voters = members.size() - retiringN;
        int first = placesToFill(members.size(), retiringN, sizes.apply(league, opening));
        Set<Long> memberIds = new LinkedHashSet<>();
        for (Club c : members) {
            memberIds.add(c.getId());
        }
        LocalDateTime now = today.atStartOfDay();
        Map<Long, Double> cache = new LinkedHashMap<>();
        java.util.function.ToDoubleFunction<Club> st = c -> cache.computeIfAbsent(c.getId(),
                id -> standing(c, league, season, now, memberIds.contains(id)));
        return new ExpansionCampaign.Field(voters, first, split.secondDivisionClubs(), eligibleApplicants(league),
                members, retiring, st);
    }

    /**
     * LG-1892b: ballot two, the Second Division. Candidates are the ballot-one losers: the failed members first (they
     * keep their member standing), then the applicants who kept the Second Division clause; a First-only applicant
     * that lost is out of it altogether. Voters are the new First Division (D30: who voted is not sourced). The chairs
     * go to the most votes, as in ballot one; fewer candidates than chairs leave chairs empty (LG-1892d decides).
     */
    private void secondBallot(League league, CompetitionEdition season, ReElection vote, List<Long> candidates,
            double[] standing, Map<Long, Club> clubs) {
        List<Long> second = new ArrayList<>();
        List<Double> secondStanding = new ArrayList<>();
        for (int pass = 0; pass < 2; pass++) {
            for (int i = 0; i < candidates.size(); i++) {
                Long id = candidates.get(i);
                boolean member = vote.getRetiringIds().contains(id);
                if (vote.getElectedIds().contains(id) || member != (pass == 0)
                        || (!member && !vote.alsoSecond(id))) {
                    continue;
                }
                second.add(id);
                secondStanding.add(standing[i]);
            }
        }
        List<Club> voters = new ArrayList<>();
        for (Club c : league.getLeagueClubs()) {
            if (c != null && (!vote.getRetiringIds().contains(c.getId()) || vote.getElectedIds().contains(c.getId()))) {
                voters.add(c);
            }
        }
        for (Long id : vote.getElectedIds()) {
            Club in = clubs.get(id);
            if (in != null && !vote.getRetiringIds().contains(id)) {
                voters.add(in);
            }
        }
        double[] s = new double[second.size()];
        for (int i = 0; i < s.length; i++) {
            s[i] = secondStanding.get(i);
        }
        int[] votes = tally(second, s, voters, vote.getSecondPlaces(), "reelection:vote2:" + season.getId());
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < second.size(); i++) {
            order.add(i);
        }
        order.sort((a, b) -> votes[a] != votes[b] ? Integer.compare(votes[b], votes[a])
                : s[a] != s[b] ? Double.compare(s[b], s[a]) : Long.compare(second.get(a), second.get(b)));
        List<Integer> counted = new ArrayList<>();
        for (int v : votes) {
            counted.add(v);
        }
        List<Long> elected = new ArrayList<>();
        for (int k = 0; k < Math.min(vote.getSecondPlaces(), order.size()); k++) {
            elected.add(second.get(order.get(k)));
        }
        vote.setSecondCandidateIds(second);
        vote.setSecondVotes(counted);
        vote.setSecondElectedIds(elected);
        Log.info(Log.ENGINE_AUTHORITY, "ReElectionManager", league.getName() + ": Second Division ballot, "
                + second.size() + " candidates for " + vote.getSecondPlaces() + " chairs, " + elected.size() + " elected");
    }

    /**
     * The votes: each voter names {@code places} different candidates, drawn one after another with weight
     * (standing x the voter's seeded liking)^2 among those it has not named yet.
     */
    int[] tally(List<Long> candidates, double[] standing, List<Club> voters, int places, Long seasonId) {
        return tally(candidates, standing, voters, places, "reelection:vote:" + seasonId);
    }

    /** ER66-07: the voter id -> candidate index named first (the player's backed club); null when none. */
    private Map<Long, Integer> forcedFirst;

    /** The same, each voter's dice forked from {@code stream} + its id (LG-1892b: ballot two has its own). */
    int[] tally(List<Long> candidates, double[] standing, List<Club> voters, int places, String stream) {
        int[] votes = new int[candidates.size()];
        for (Club voter : voters) {
            RandomSource dice = game.random().fork(stream + ":" + voter.getId());
            double[] weight = new double[candidates.size()];
            for (int i = 0; i < candidates.size(); i++) {
                double liking = 1.0 + VOTER_SPREAD * (2.0 * dice.nextDouble() - 1.0);
                double w = Math.max(0.01, standing[i] * liking);
                weight[i] = w * w;
            }
            int first = 0;
            Integer forced = forcedFirst != null ? forcedFirst.get(voter.getId()) : null;
            if (forced != null && places > 0) { // ER66-07: the secretary's backed club is named first
                votes[forced]++;
                weight[forced] = 0;
                first = 1;
            }
            for (int k = first; k < Math.min(places, candidates.size()); k++) {
                double total = 0;
                for (double w : weight) {
                    total += w;
                }
                double r = dice.nextDouble() * total;
                int pick = -1;
                for (int i = 0; i < weight.length; i++) {
                    if (weight[i] <= 0) {
                        continue;
                    }
                    pick = i;
                    r -= weight[i];
                    if (r < 0) {
                        break;
                    }
                }
                if (pick < 0) {
                    break;
                }
                votes[pick]++;
                weight[pick] = 0;
            }
        }
        return votes;
    }

    // ------------------------------------------------------------------------------------------------ standing

    /**
     * How strong a candidate's case is, about 0..1.3: this season's record (the final table for a member, its
     * played matches for an applicant), gates (average home attendance, else ground size), playing strength (squad
     * attributes), money, and League membership.
     */
    double standing(Club club, League league, CompetitionEdition season, LocalDateTime now, boolean member) {
        return parts(club, league, season, now, member).total();
    }

    /**
     * ALL-01d: the parts of a candidate's case, each 0..1 (record, gates, strength, money), and its bonus: League
     * membership, or a place in another league (the Alliance) when it applies to the Football League.
     *
     * @param otherLeague the league whose table gave the record (null: its own table, or its played matches)
     */
    record Parts(double record, double gates, double strength, double money, double bonus, League otherLeague) {
        double total() {
            return 0.05 + W_RECORD * record + W_GATES * gates + W_STRENGTH * strength + W_MONEY * money + bonus;
        }
    }

    /**
     * FIX-APPLICANTS: the weights of a case (D30: placeholders; they still sum to 0.90). The League chose clubs that
     * drew crowds to a good ground (the gate money it shared); a record run up in friendlies against juniors weighed
     * less (was 0.35 record, 0.25 gates, 0.20 strength).
     */
    static final double W_RECORD = 0.25;
    static final double W_GATES = 0.40;
    static final double W_STRENGTH = 0.15;
    static final double W_MONEY = 0.10;
    /** FIX-APPLICANTS: the gates part: this share the season's average gate, the rest the ground's size (D30). */
    static final double GATE_SHARE = 0.6;
    /** FIX-APPLICANTS: a ground this big counts in full (D30: placeholder; was 20,000 for a club without gates). */
    static final double FULL_GROUND = 15000.0;
    /** The average home gate that counts in full. */
    static final double FULL_GATE = 8000.0;

    Parts parts(Club club, League league, CompetitionEdition season, LocalDateTime now, boolean member) {
        League other = member ? null : otherLeague(club, league);
        double record = member ? tableRecord(club, league, season)
                : other != null ? otherLeagueRecord(club, other, season, now) : matchRecord(club, season, now);
        double gates = gates(club, season);
        double strength = strength(club);
        double money = club.getClubBalance() == null ? 0.0
                : Math.max(0.0, Math.min(1.0, com.rndmodgames.futtoboru.engine.finances.BookMoney.balancePounds(club).doubleValue() / 1000.0));
        double bonus = member ? MEMBER_BONUS : other != null ? ALLIANCE_BONUS : 0.0;
        return new Parts(record, gates, strength, money, bonus, other);
    }

    /** ALL-01d: the other league an applicant to the Football League plays in (the Alliance), or null. */
    private League otherLeague(Club club, League league) {
        SaveGame save = save();
        if (save == null || league == null || !Leagues.isTopOf(save, league, Leagues.legacyPyramid())) {
            return null;
        }
        League other = Leagues.of(save, club);
        return other != null && other != league ? other : null;
    }

    /**
     * ALL-01d: an Alliance club's record: its final Alliance table of the same season, else its table as it stands,
     * else its played matches.
     */
    private static double otherLeagueRecord(Club club, League other, CompetitionEdition season, LocalDateTime now) {
        int year = season.getStartDate() != null ? season.getStartDate().getYear()
                : now != null ? now.getYear() - 1 : -1;
        CompetitionEdition same = editionStarting(other, year);
        Double table = same != null ? tableRecordOrNull(club, other, same) : null;
        if (table != null) {
            return table;
        }
        if (club.getMatchesPlayed() != null && club.getMatchesPlayed() > 0 && club.getPoints() != null) {
            return Math.min(1.0, club.getPoints() / (double) (perWin(other) * club.getMatchesPlayed()));
        }
        return matchRecord(club, season, now);
    }

    private static int perWin(League league) {
        com.rndmodgames.futtoboru.data.CompetitionRules rules =
                com.rndmodgames.futtoboru.engine.era.SandboxScope.rules(league); // LD-13
        return rules.getPointsForWin() != null ? rules.getPointsForWin() : 2;
    }

    private static double tableRecord(Club club, League league, CompetitionEdition season) {
        Double r = tableRecordOrNull(club, league, season);
        return r != null ? r : 0.25;
    }

    private static Double tableRecordOrNull(Club club, League league, CompetitionEdition season) {
        int perWin = perWin(league);
        for (LeagueStandingRow row : season.getFinalStandings()) {
            if (club.getId().equals(row.getClubId()) && row.getPlayed() != null && row.getPlayed() > 0) {
                return Math.min(1.0, (row.getPoints() != null ? row.getPoints() : 0) / (double) (perWin * row.getPlayed()));
            }
        }
        return null;
    }

    /** Wins and half the draws of this season's played matches (friendlies and cup ties too). */
    private static double matchRecord(Club club, CompetitionEdition season, LocalDateTime now) {
        int played = 0;
        double points = 0;
        if (club.getPlayedMatches() != null) {
            for (Match m : club.getPlayedMatches()) {
                if (m == null || !Boolean.TRUE.equals(m.getIsPlayed()) || m.getHomeGoals() == null
                        || m.getAwayGoals() == null || !inSeason(m.getMatchDateTime(), season, now)) {
                    continue;
                }
                boolean home = club.getId().equals(m.getHomeClubId());
                int us = home ? m.getHomeGoals() : m.getAwayGoals();
                int them = home ? m.getAwayGoals() : m.getHomeGoals();
                played++;
                points += us > them ? 1.0 : us == them ? 0.5 : 0.0;
            }
        }
        return played == 0 ? 0.25 : points / played;
    }

    private static boolean inSeason(LocalDateTime date, CompetitionEdition season, LocalDateTime now) {
        if (date == null) {
            return false;
        }
        LocalDateTime from = season.getStartDate() != null ? season.getStartDate().minusMonths(6) : null;
        return (from == null || !date.isBefore(from)) && (now == null || !date.isAfter(now));
    }

    /**
     * FIX-APPLICANTS: {@link #GATE_SHARE} of the average home gate this season against {@link #FULL_GATE}, the rest the
     * ground's size against {@link #FULL_GROUND}; without gates the ground alone, scaled by 0.7 (unknown crowds).
     */
    static double gates(Club club, CompetitionEdition season) {
        long total = 0;
        int n = 0;
        if (club.getMatchIncomes() != null) {
            for (MatchIncome income : club.getMatchIncomes()) {
                if (income != null && income.getAttendance() != null && income.getAttendance() > 0
                        && club.getId().equals(income.getClubId())
                        && inSeason(income.getMatchDate(), season, null)) {
                    total += income.getAttendance();
                    n++;
                }
            }
        }
        Double ground = club.getStadium() != null && club.getStadium().getCapacity() != null
                ? Math.min(1.0, club.getStadium().getCapacity() / FULL_GROUND) : null;
        if (n > 0) {
            double gate = Math.min(1.0, total / (double) n / FULL_GATE);
            return ground == null ? gate : GATE_SHARE * gate + (1.0 - GATE_SHARE) * ground;
        }
        return ground != null ? 0.7 * ground : 0.1;
    }

    /** Average of the main attributes over the squad, on the 3-23 scale, as 0..1. */
    private static double strength(Club club) {
        double sum = 0;
        int n = 0;
        for (Player p : club.getPlayers()) {
            if (p == null) {
                continue;
            }
            Number[] values = { p.getAcceleration(), p.getSpeed(), p.getStamina(), p.getStrength(), p.getPassing(),
                    p.getKicking(), p.getTackling(), p.getPositioning() };
            for (Number v : values) {
                if (v != null) {
                    sum += v.doubleValue();
                    n++;
                }
            }
        }
        return n == 0 ? 0.3 : Math.max(0.0, Math.min(1.0, (sum / n - 3.0) / 20.0));
    }

    // ------------------------------------------------------------------------------------------------- the rule

    /** The rule from the data: the League's competition record, by the league's data id (ALL-01a). */
    private ReElectionRule ruleFromData(League league) {
        String dataId = dataIdOf(league);
        ReElectionRule rule = ReElectionRule.of(DatabaseLoader.getInstance().getGameData(), dataId);
        LocalDate day = save() != null && save().getGameDate() != null ? save().getGameDate().toLocalDate() : null;
        ReElectionRule era = withEraPlaces(rule, dataId, day == null ? null : EraRules.at(day, Leagues.legacyTop()));
        // ASM-17b: a passed format row's relegation places are the places that go to the vote
        com.rndmodgames.futtoboru.engine.era.FormatProposal.Proposal row = day == null || era == null ? null
                : com.rndmodgames.futtoboru.engine.era.FormatProposal.row(save(), dataId, day.getYear());
        return row != null ? era.withPlaces(row.down()) : era;
    }

    /**
     * RULE-DIV: the League's re-election places come from the era: the Second Division's
     * {@code league.secondDivisionReElection} when set (LG-1892d), else {@code league.reElectionBottom} for both
     * divisions; any other league (the Alliance, the Scottish League) keeps its own rule. The rule's season window
     * stays the data's.
     */
    public static ReElectionRule withEraPlaces(ReElectionRule rule, String dataId, EraProfile.Resolved era) {
        if (rule == null || era == null) {
            return rule;
        }
        boolean second = SecondDivision.dataId().equals(dataId);
        if (!second && !Pyramids.tops(Leagues.legacyPyramid()).contains(dataId)) { // C2-05a: the pyramid's top
            return rule;
        }
        Integer places = second && era.has(SecondDivision.REELECTION)
                ? Integer.valueOf(Math.max(0, era.getInt(SecondDivision.REELECTION))) : EraRules.reElectionBottom(era);
        return places != null ? rule.withPlaces(places) : rule;
    }

    /** LG-14: {@code league.topDivisionClubs} for the League's competition on a day, or null (no data id or param). */
    private Integer sizeFromEra(League league, LocalDate day) {
        String dataId = dataIdOf(league);
        if (dataId == null || day == null) {
            return null;
        }
        Integer voted = com.rndmodgames.futtoboru.engine.era.FormatProposal.sizeFor(save(), dataId, day.getYear());
        if (voted != null) {
            return voted; // ASM-17: a format the body voted
        }
        Integer kept = com.rndmodgames.futtoboru.engine.era.HistBlock.keptSize(save(), dataId, day.getYear(),
                y -> dataSize(save(), league, day.withYear(y)));
        if (kept != null) {
            return kept; // ASM-19: a sourced change the player's seat blocked
        }
        return dataSize(save(), league, day);
    }

    /** LG-14 / ASM-19: the size the sourced data gives the League's competition on a day, before any vote; null = none */
    public static Integer dataSize(SaveGame game, League league, LocalDate day) {
        String dataId = Leagues.dataIdOf(game, league);
        if (dataId == null || day == null) {
            return null;
        }
        if (SecondDivision.dataId().equals(dataId)) {
            return secondDivisionSize(EraRules.at(day, Leagues.legacyTop()));
        }
        if (!Leagues.isTopOf(game, league, Leagues.legacyPyramid())) {
            return expandFromPyramid(dataId, day.getYear());
        }
        EraProfile.Resolved era = EraRules.at(day, dataId);
        return era.has(TOP_DIVISION_CLUBS) ? era.getInt(TOP_DIVISION_CLUBS) : null;
    }

    /**
     * C2-09: any other division's size for the season starting in {@code year}: its pyramid's {@code expand}
     * ({@code targetSize}), or null (no rule: its size stays). The meeting's vote fills the new chairs (LG-14).
     */
    static Integer expandFromPyramid(String dataId, int year) {
        String pyramid = Pyramids.ofDivision(dataId);
        Integer level = Pyramids.levelOf(pyramid, dataId);
        return level == null ? null : PyramidSeason.expandTarget(Pyramids.links(pyramid), level, year, null);
    }

    /**
     * CARRY-93: the Second Division's size for the season the era is resolved for: {@code league.secondDivisionClubs}
     * (the League's events: 12 in 1892, 15 from 1893-94, 16 from 1894-95...) while the League has two divisions, else
     * null (no rule: its size stays). Its own meeting then fills the new chairs as the First's does (LG-14).
     */
    public static Integer secondDivisionSize(EraProfile.Resolved era) {
        if (era == null || EraRules.divisions(era) < 2 || !era.has(SECOND_DIVISION_CLUBS)) {
            return null;
        }
        return Math.max(0, era.getInt(SECOND_DIVISION_CLUBS));
    }

    /** The era parameter of the League's size (G-11 data, sourced events such as league-1891-fourteen-clubs). */
    public static final String TOP_DIVISION_CLUBS = "league.topDivisionClubs";
    /** LG-1892b: the Second Division's chairs once {@code league.divisions} is 2 (RULE-DIV; absent: 12). */
    public static final String SECOND_DIVISION_CLUBS = "league.secondDivisionClubs";
    /** LG-1892b: the Cup holder is excused re-election (false until LG-1892a). */
    public static final String CUP_HOLDER_EXEMPT = "league.cupHolderExempt";

    /** LG-1892b: the Football League's Second Division and Cup-holder rule on a day; none when the era says nothing. */
    private Divisions divisionsFromEra(League league, LocalDate day) {
        String dataId = dataIdOf(league);
        if (dataId == null || day == null || !Leagues.isTopOf(save(), league, Leagues.legacyPyramid())) {
            return Divisions.NONE;
        }
        return divisionsOf(EraRules.at(day, dataId));
    }

    /** RULE-DIV: the Second Division's chairs when the era gives no {@code league.secondDivisionClubs} (1892: 12). */
    public static final int DEFAULT_SECOND_DIVISION_CLUBS = 12;

    /**
     * RULE-DIV: the era's word on the next season (resolved on its opening day). A Second Division is filled only once
     * {@code league.divisions} is 2 or more; its chairs are {@code league.secondDivisionClubs}, else
     * {@link #DEFAULT_SECOND_DIVISION_CLUBS}.
     */
    public static Divisions divisionsOf(EraProfile.Resolved era) {
        int second = 0;
        if (EraRules.divisions(era) >= 2) {
            second = era.has(SECOND_DIVISION_CLUBS) ? Math.max(0, era.getInt(SECOND_DIVISION_CLUBS))
                    : DEFAULT_SECOND_DIVISION_CLUBS;
        }
        boolean exempt = era.has(CUP_HOLDER_EXEMPT) && era.getBoolean(CUP_HOLDER_EXEMPT);
        return second == 0 && !exempt ? Divisions.NONE : new Divisions(second, exempt);
    }

    /** The data id of the League's competition ({@link Leagues#dataIdOf}: its own id; by name for an older league). */
    private String dataIdOf(League league) {
        return Leagues.dataIdOf(save(), league);
    }

    // ------------------------------------------------------------------------------------------------ messages

    private Club ownClub() {
        SaveGame save = save();
        return save != null ? save.getCurrentClub() : null;
    }

    private String names(List<Long> ids) {
        List<String> out = new ArrayList<>();
        for (Long id : ids) {
            Club c = save().getClubById(id);
            out.add(c != null ? c.getName() : String.valueOf(id));
        }
        return out.isEmpty() ? LanguageModLoader.getValue("msg_reelection_none") : String.join(", ", out);
    }

    private static String seasonName(League league, CompetitionEdition season) {
        return season.getName() != null ? season.getName() : league.getName();
    }

    private static String day(LocalDateTime date) {
        return MessageManager.formatDay(date.getDayOfMonth(), date.getMonthValue(), date.getYear());
    }

    private static Message message(MessageCategory category, String type, MessagePriority priority, String title,
            String text) {
        Message m = new Message();
        m.setCategory(category);
        m.setMessageType(type);
        m.setPriority(priority);
        m.setTitle(title);
        m.setPlainTextMessage(text);
        m.setIsRead(false);
        m.setIsDeleted(false);
        return m;
    }

    private Message callMessage(League league, CompetitionEdition season, ReElection vote) {
        // ALL-01c: another league's call names its own meeting, and the chairs it has empty
        boolean fl = Leagues.isTopOf(save(), league, Leagues.legacyPyramid());
        int vacant = vote.getPlaces() - vote.getRetiringIds().size() - vote.getExtraPlaces();
        String text = (vote.getRetiringIds().isEmpty() ? ""
                : LanguageModLoader.format(fl ? "msg_reelection_call_text" : "msg_reelection_call_text_own",
                        league.getName(), vote.getRetiringIds().size(), names(vote.getRetiringIds()),
                        day(vote.getMeeting())) + "\n\n")
                + growthLine(vote, day(vote.getMeeting()))
                + (vote.getCupHolderExcusedId() != null ? LanguageModLoader.format("msg_reelection_cup_holder_excused",
                        names(List.of(vote.getCupHolderExcusedId()))) + "\n\n" : "")
                + (vote.hasSecondBallot() ? LanguageModLoader.format("msg_reelection_second_places",
                        vote.getSecondPlaces()) + "\n\n" : "")
                + (vacant > 0 ? LanguageModLoader.format("msg_reelection_vacant", vacant) + "\n\n" : "")
                + LanguageModLoader.format("msg_reelection_applicants", names(vote.getApplicantIds()));
        return message(MessageCategory.AUTHORITY, MSG_CALL, MessagePriority.NORMAL,
                LanguageModLoader.format("msg_reelection_call_title", seasonName(league, season)), text);
    }

    /** LG-14: the line that names the new places ("" when the League keeps its size). */
    private static String growthLine(ReElection vote, String meetingDay) {
        return vote.getExtraPlaces() > 0 && vote.getGrowsTo() != null
                ? LanguageModLoader.format("msg_reelection_extra_places", vote.getGrowsTo(), vote.getExtraPlaces(),
                        meetingDay) + "\n\n"
                : "";
    }

    private Message noticeMessage(League league, CompetitionEdition season, ReElection vote, Club own,
            boolean member) {
        String text = member
                ? LanguageModLoader.format("msg_reelection_notice_member", own.getName(), league.getName(),
                        day(vote.getMeeting()))
                : LanguageModLoader.format("msg_reelection_notice_applicant", own.getName(), league.getName(),
                        day(vote.getMeeting()));
        return message(MessageCategory.AUTHORITY, MSG_NOTICE, MessagePriority.URGENT,
                LanguageModLoader.format("msg_reelection_notice_title", own.getName(), seasonName(league, season)),
                text);
    }

    /** The secretary's canvass: how our standing ranks among the candidates (no dice, no peeking at the vote). */
    private Message canvassMessage(League league, CompetitionEdition season, ReElection vote, Club own,
            LocalDateTime now) {
        List<Long> candidates = vote.candidates();
        double ours = standing(own, league, season, now, vote.getRetiringIds().contains(own.getId()));
        int ahead = 0;
        for (Long id : candidates) {
            Club c = save().getClubById(id);
            if (c != null && !id.equals(own.getId())
                    && standing(c, league, season, now, vote.getRetiringIds().contains(id)) > ours) {
                ahead++;
            }
        }
        String outlook = ahead < vote.getPlaces() - 1 ? "msg_reelection_canvass_good"
                : ahead < vote.getPlaces() + 1 ? "msg_reelection_canvass_close" : "msg_reelection_canvass_poor";
        String text = LanguageModLoader.format("msg_reelection_canvass_intro", candidates.size(), vote.getPlaces())
                + "\n\n" + LanguageModLoader.getValue(outlook);
        return message(MessageCategory.AUTHORITY, MSG_CANVASS, MessagePriority.NORMAL,
                LanguageModLoader.format("msg_reelection_canvass_title", own.getName(), seasonName(league, season)),
                text);
    }

    private Message meetingMessage(League league, CompetitionEdition season, ReElection vote, Map<Long, Club> clubs,
            List<Integer> order) {
        List<Long> candidates = vote.candidates();
        StringBuilder text = new StringBuilder(LanguageModLoader.format("msg_reelection_meeting_text",
                league.getName(), names(vote.getElectedIds()))).append("\n\n");
        if (vote.getExtraPlaces() > 0 && vote.getGrowsTo() != null) {
            text.append(LanguageModLoader.format("msg_reelection_meeting_grows", vote.getGrowsTo(),
                    vote.getExtraPlaces())).append("\n\n");
        }
        text.append(inOutLine(vote)).append("\n\n"); // ER66-07
        for (int i : order) {
            Club c = clubs.get(candidates.get(i));
            text.append(LanguageModLoader.format("msg_reelection_votes_row", c != null ? c.getName() : candidates.get(i),
                    vote.getVotes().get(i))).append("\n");
        }
        if (vote.hasSecondBallot()) { // LG-1892b: the second ballot, printed like the first
            text.append("\n").append(LanguageModLoader.format("msg_reelection_meeting_second", vote.getSecondPlaces(),
                    names(vote.getSecondElectedIds()))).append("\n\n");
            List<Long> second = vote.getSecondCandidateIds();
            List<Integer> rows = new ArrayList<>();
            for (int i = 0; i < second.size(); i++) {
                rows.add(i);
            }
            rows.sort((a, b) -> Integer.compare(vote.getSecondVotes().get(b), vote.getSecondVotes().get(a)));
            for (int i : rows) {
                text.append(LanguageModLoader.format("msg_reelection_votes_row", names(List.of(second.get(i))),
                        vote.getSecondVotes().get(i))).append("\n");
            }
        }
        return message(MessageCategory.AUTHORITY, MSG_MEETING, MessagePriority.NORMAL,
                LanguageModLoader.format("msg_reelection_meeting_title", seasonName(league, season)), text.toString());
    }

    /** ER66-07: who is in and who is out after the vote (members voted out; non-League clubs elected). */
    String inOutLine(ReElection vote) {
        List<Long> out = new ArrayList<>();
        for (Long id : vote.getRetiringIds()) {
            if (!vote.getElectedIds().contains(id)) {
                out.add(id);
            }
        }
        List<Long> in = new ArrayList<>();
        for (Long id : vote.getElectedIds()) {
            if (!vote.getRetiringIds().contains(id)) {
                in.add(id);
            }
        }
        return LanguageModLoader.format("msg_reelection_inout", out.isEmpty() ? LanguageModLoader.getValue(
                "msg_reelection_none") : names(out), in.isEmpty() ? LanguageModLoader.getValue(
                "msg_reelection_none") : names(in));
    }

    /** ER66-07: the letter to a voting member before the meeting: who stands, and the choice to back one club. */
    private Message ballotMessage(League league, CompetitionEdition season, ReElection vote) {
        Message m = message(MessageCategory.AUTHORITY, MSG_BALLOT, MessagePriority.NORMAL,
                LanguageModLoader.format("msg_reelection_ballot_title", seasonName(league, season)),
                LanguageModLoader.format("msg_reelection_ballot_text", league.getName(), vote.getPlaces(),
                        day(vote.getMeeting()), names(vote.getRetiringIds()), names(vote.getApplicantIds())));
        m.setId(save().nextLetterId());
        vote.setOwnBallotLetterId(m.getId());
        LocalDate today = save().getGameDate().toLocalDate();
        LocalDate replyBy = vote.getMeeting().toLocalDate().minusDays(1);
        ReplyMarks.mark(m, replyBy.isBefore(today) ? today : replyBy);
        return m;
    }

    private Message resultMessage(League league, CompetitionEdition season, ReElection vote, Club own,
            LocalDateTime now) {
        boolean member = vote.getRetiringIds().contains(own.getId());
        boolean elected = vote.getElectedIds().contains(own.getId());
        String key = member ? (elected ? "msg_reelection_result_reelected" : "msg_reelection_result_out")
                : (elected ? "msg_reelection_result_elected" : "msg_reelection_result_rejected");
        int i = vote.candidates().indexOf(own.getId());
        String text = LanguageModLoader.format(key, own.getName(), league.getName()) + "\n\n"
                + LanguageModLoader.format("msg_reelection_result_votes", vote.getVotes().get(i))
                + secondResultLine(league, vote, own, elected);
        if (!elected) {
            // WHY-AUDIT: a club turned down is told what weighed with the members
            text += "\n" + whyLine(parts(own, league, season, now, member));
        }
        boolean inSecond = vote.getSecondElectedIds().contains(own.getId());
        League lower = !elected && !inSecond ? laterLeague(league) : null;
        ReElection offer = null;
        if (lower != null && Leagues.of(save(), own) == null) {
            CompetitionEdition lowerSeason = pendingSeason(lower);
            ReElection lowerVote = lowerSeason != null ? lowerSeason.getReElection() : null;
            if (member && lowerVote != null && lowerVote.getOwnClubId() == null && lowerVote.getMeeting() != null) {
                // ALL-01d: a club voted out is offered the Alliance: Seek a place / Not this year (no reply: it seeks)
                offer = lowerVote;
                offer.setOwnClubId(own.getId());
                offer.setOwnDefault(ReElection.APPLY);
                text += "\n\n" + LanguageModLoader.format("msg_reelection_result_out_offer", lower.getName(),
                        day(lowerVote.getMeeting()));
            } else {
                // ALL-01c: a club the League has voted out (or turned down) may still find a place in the Alliance
                text += "\n\n" + LanguageModLoader.format(member ? "msg_reelection_result_out_lower"
                        : "msg_reelection_result_rejected_lower", lower.getName());
            }
        }
        Message m = message(MessageCategory.AUTHORITY, MSG_RESULT, MessagePriority.URGENT,
                LanguageModLoader.format("msg_reelection_result_title", own.getName(), seasonName(league, season)),
                text);
        if (offer != null) {
            m.setId(save().nextLetterId());
            offer.setOwnLetterId(m.getId());
            LocalDate today = save().getGameDate().toLocalDate();
            LocalDate replyBy = offer.getMeeting().toLocalDate().minusDays(1);
            ReplyMarks.mark(m, replyBy.isBefore(today) ? today : replyBy);
        }
        return m;
    }

    /** LG-1892b: what ballot two made of a club the First turned down ("" when there was no ballot two or it got in). */
    private static String secondResultLine(League league, ReElection vote, Club own, boolean elected) {
        if (!vote.hasSecondBallot() || elected) {
            return "";
        }
        Long id = own.getId();
        Integer votes = vote.secondVotesOf(id);
        if (vote.getSecondElectedIds().contains(id)) {
            return "\n\n" + LanguageModLoader.format("msg_reelection_result_second_elected", own.getName(),
                    league.getName(), votes);
        }
        if (votes != null) {
            return "\n\n" + LanguageModLoader.format("msg_reelection_result_second_rejected", own.getName(), votes);
        }
        return vote.getFirstOnlyIds().contains(id)
                ? "\n\n" + LanguageModLoader.format("msg_reelection_result_first_only_out", own.getName()) : "";
    }

    // ------------------------------------------------------------------------------------- ALL-01d: applying

    /**
     * ALL-01d: "Apply to the League?": the meeting, the places, the club's chances in words and stars as its
     * secretary sees them (D46, {@link PerceptionStars#around}), why (its best and weakest part), and what the
     * committee does if no answer comes (applies when the case reaches {@link #COMMITTEE_APPLY_STANDING}).
     */
    private Message applyMessage(League league, CompetitionEdition season, ReElection vote, Club own,
            LocalDateTime now) {
        Parts p = parts(own, league, season, now, false);
        double standing = p.total();
        vote.setOwnDefault(committeeDefault(standing, vote.hasSecondBallot()));
        boolean two = vote.hasSecondBallot();
        String text = (two
                ? LanguageModLoader.format("msg_reelection_apply_text_two", own.getName(), league.getName(),
                        day(vote.getMeeting()), vote.getPlaces(), vote.getSecondPlaces())
                : LanguageModLoader.format("msg_reelection_apply_text", own.getName(), league.getName(),
                        day(vote.getMeeting()), vote.getPlaces()))
                + "\n\n" + LanguageModLoader.format("msg_reelection_apply_chances", chancesText(standing))
                + (two ? "\n" + LanguageModLoader.format("msg_reelection_apply_chances_second",
                        chancesText(standing + SECOND_REACH)) : "")
                + "\n" + whyLine(p)
                + (two ? "\n\n" + LanguageModLoader.getValue("msg_reelection_apply_first_only_why") : "")
                + "\n\n" + LanguageModLoader.getValue(ReElection.APPLY.equals(vote.getOwnDefault())
                        ? (two ? "msg_reelection_apply_default_two" : "msg_reelection_apply_default_apply")
                        : "msg_reelection_apply_default_decline");
        Message m = message(MessageCategory.AUTHORITY, MSG_APPLY, MessagePriority.URGENT,
                LanguageModLoader.format("msg_reelection_apply_title", league.getName(), seasonName(league, season)),
                text);
        m.setId(save().nextLetterId());
        m.setActionData(own.getId());
        vote.setOwnLetterId(m.getId());
        LocalDate replyBy = vote.getMeeting().toLocalDate().minusDays(1);
        ReplyMarks.mark(m, replyBy.isBefore(now.toLocalDate()) ? now.toLocalDate() : replyBy);
        return m;
    }

    /**
     * ALL-01d / LG-1892b: the committee's answer when the secretary gives none: apply when the case reaches
     * {@link #COMMITTEE_APPLY_STANDING}; with a Second Division the case gains {@link #SECOND_REACH} (the same weights
     * the AI clubs apply by) and the application is "First, else Second", never First only.
     */
    static String committeeDefault(double standing, boolean secondBallot) {
        double reach = secondBallot ? SECOND_REACH : 0.0;
        return standing + reach >= COMMITTEE_APPLY_STANDING ? ReElection.APPLY : ReElection.DECLINE;
    }

    /** ALL-01d: the five words of a club's chances, weakest first. */
    private static final String[] CHANCE_KEYS = { "reelection_chance_1", "reelection_chance_2", "reelection_chance_3",
            "reelection_chance_4", "reelection_chance_5" };

    /** ALL-01d: the word for a standing (bands cut by {@link #CHANCE_CUTS}) with its stars (D46). */
    static String chancesText(double standing) {
        int band = PerceptionStars.band(standing, CHANCE_CUTS);
        return PerceptionStars.withText(LanguageModLoader.getValue(CHANCE_KEYS[band - 1]),
                PerceptionStars.around(standing, CHANCE_CUTS, CHANCE_SPREAD));
    }

    /** ALL-01d: "Why: our place in the Football Alliance speaks for us; our gates against us." */
    static String whyLine(Parts p) {
        String[] keys = { p.otherLeague() != null ? "reelection_factor_alliance" : "reelection_factor_record",
                "reelection_factor_gates", "reelection_factor_strength", "reelection_factor_money" };
        double[] values = { p.record(), p.gates(), p.strength(), p.money() };
        int best = 0;
        int worst = 0;
        for (int i = 1; i < values.length; i++) {
            best = values[i] > values[best] ? i : best;
            worst = values[i] < values[worst] ? i : worst;
        }
        String other = p.otherLeague() != null ? p.otherLeague().getName() : "";
        return LanguageModLoader.format("msg_reelection_apply_why", LanguageModLoader.format(keys[best], other),
                LanguageModLoader.format(keys[worst], other));
    }

    /** ALL-01d: the vote whose "Apply?" (or a loser's "Seek a place?") letter this is, or null. */
    public static ReElection voteOfLetter(SaveGame game, Message letter) {
        if (game == null || letter == null || letter.getId() == null) {
            return null;
        }
        for (League league : Leagues.all(game)) {
            if (league == null || league.getEditions() == null) {
                continue;
            }
            for (CompetitionEdition e : league.getEditions()) {
                ReElection vote = e != null ? e.getReElection() : null;
                if (vote != null && letter.getId().equals(vote.getOwnLetterId())) {
                    return vote;
                }
            }
        }
        return null;
    }

    /** ALL-01d: true while the letter still waits for Apply / Not this year (the meeting not yet held). */
    public static boolean canAnswer(SaveGame game, Message letter) {
        ReElection vote = voteOfLetter(game, letter);
        return vote != null && !vote.isHeld() && vote.getOwnAnswer() == null;
    }

    /** ALL-01d: true when the letter needs nothing more (answered, the meeting held, or not such a letter). */
    public static boolean answered(SaveGame game, Message letter) {
        return !canAnswer(game, letter);
    }

    /**
     * ALL-01d: the secretary's answer ({@link ReElection#APPLY} or {@link ReElection#DECLINE}). Apply puts the club
     * among the applicants at once (the notice and canvass follow); the answer is final.
     *
     * @return true when it was recorded
     */
    public static boolean answer(SaveGame game, Message letter, String answer) {
        if (!canAnswer(game, letter) || !(ReElection.APPLY.equals(answer) || ReElection.DECLINE.equals(answer)
                || ReElection.FIRST_ONLY.equals(answer))) {
            return false;
        }
        ReElection vote = voteOfLetter(game, letter);
        if (ReElection.FIRST_ONLY.equals(answer) && !vote.hasSecondBallot()) {
            return false; // LG-1892b: only a meeting with a Second Division has the clause to strike out
        }
        vote.setOwnAnswer(answer);
        Long id = vote.getOwnClubId();
        if (!ReElection.DECLINE.equals(answer)) {
            Club c = game.getClubById(id);
            if (c != null && !vote.candidates().contains(id)) {
                vote.getApplicantIds().add(id);
            }
            vote.setFirstOnly(id, ReElection.FIRST_ONLY.equals(answer));
        } else {
            vote.getApplicantIds().remove(id);
            vote.setFirstOnly(id, false);
        }
        return true;
    }
}
