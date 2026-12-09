package com.rndmodgames.futtoboru.engine.recruitment;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Month;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubStyle;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.data.recruitment.Candidate;
import com.rndmodgames.futtoboru.engine.club.ClubStature;
import com.rndmodgames.futtoboru.engine.finances.BookMoney;
import com.rndmodgames.futtoboru.data.recruitment.ShortlistEntry;
import com.rndmodgames.futtoboru.data.recruitment.TrialDay;
import com.rndmodgames.futtoboru.data.recruitment.TrialMatch;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.contracts.SeasonWindow;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.simulation.InstantMatchEngine;
import com.rndmodgames.futtoboru.engine.simulation.MatchFixture;
import com.rndmodgames.futtoboru.engine.simulation.MatchOutcome;
import com.rndmodgames.futtoboru.engine.simulation.MatchWeather;
import com.rndmodgames.futtoboru.engine.team.ReserveFriendlies;
import com.rndmodgames.futtoboru.engine.team.TeamSelector;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * TS-02a (RECRUITMENT_AND_TRIALS.md §5.4b, R§2.1, R§2.3): the August trial match. Early in the club's season (from its
 * own start, {@link SeasonWindow}) the trainer asks the secretary by letter whether to hold a First XI v Reserves
 * match on a Wednesday evening at our ground; if he holds it he chooses up to {@link #MAX_TRIALISTS} men of his
 * shortlist and the side each plays on. On the day the match is played on the instant result
 * ({@link InstantMatchEngine}, two sides of the one club made as two stand-in clubs of the men on each sheet), the
 * committee, the secretary and the trainer watch it whole: each trialist is seen {@link #MINUTES} minutes with the
 * match attributes in focus ({@link TrialDays#focusOf} {@code MATCH}, three times the practice game), each gets a
 * trainer's mark in words and a trial-day record, and the trainer writes a report with a line per trialist.
 *
 * <p>AI clubs (D31): on their own match day, a club with men on its list holds it at once with the men picked by the
 * same {@link #suggest} (by position, the thinnest line first), all in the Reserves as the sourced form had it.
 *
 * <p>TS-02b hook: {@link TrialMatch#getTrialists()} and the gate fields (zero here). Placeholders (D30): the offer day,
 * the earliest day, Wednesday at six, the notice, the cap of four, the ninety minutes, the goal's bonus to the mark,
 * the per-line targets of {@link #suggest}.
 */
public final class TrialMatches {

    public static final String MSG_OFFER = "RECRUIT_TRIAL_MATCH_OFFER";
    public static final String MSG_REPORT = "RECRUIT_TRIAL_MATCH_REPORT";
    public static final String HOLD = "trialmatch_hold";
    public static final String DECLINE = "trialmatch_decline";
    /** trialists in one match at most (placeholder, D30) */
    public static final int MAX_TRIALISTS = 4;
    /** the offer comes this many days after the season's start (placeholder, D30) */
    public static final int OFFER_DAY = 2;
    /** the match is no earlier than this many days after the season's start (placeholder, D30) */
    public static final int EARLIEST = 14;
    /** the secretary answers and picks until this many days before (placeholder, D30) */
    public static final int NOTICE_DAYS = 1;
    /** Wednesdays tried for a free evening (placeholder, D30) */
    static final int WEEKS = 3;
    /** the evening's kick-off (placeholder, D30; R§2.3 a Wednesday) */
    static final int KICK_OFF_HOUR = 18;
    /** minutes of each trialist the observers see: the whole match (practice game: 30) */
    public static final float MINUTES = 90f;
    /** tenths added to the mark per goal he scored (placeholder, D30) */
    static final int GOAL_TENTHS = 5;
    /** TS-02b: the first season the trial match draws a gate (1888 played it behind no turnstile) */
    public static final String GATE_FLAG = "league.trialGate"; // DC-06r2: dated row in core/era/events.json
    /** TS-02b: the gate at a typical club, in engine pounds, scaled by its stature (placeholder, D30) */
    static final BigDecimal GATE_POUNDS = new BigDecimal("19.00");
    /** TS-02b: the price of a place, sixpence, for the crowd the gate stands for (placeholder, D30) */
    static final BigDecimal TICKET = new BigDecimal("0.025");
    /** TS-02b: the ledger tag of the gate */
    public static final String TAG = "TRIAL_GATE";
    /** fit men of our own the club needs to make two sides with its trialists */
    static final int MIN_MEN = 11;
    /**
     * a squad's men per place of its shape, for the thinnest line first: two sides' worth (a 2-3-5's 2 / 4 / 6 / 10, a
     * 4-2-4's 2 / 8 / 4 / 8; POS-b, placeholder D30)
     */
    private static final int MEN_PER_PLACE = 2;

    private TrialMatches() {
    }

    // ------------------------------------------------------------------------------------------- dates

    /** @return the first day of the season {@code day} counts in (1 August in England) */
    public static LocalDate seasonStart(LocalDate day) {
        return SeasonWindow.startOf(day, Month.AUGUST);
    }

    /** @return the season (its first year) {@code day} counts in */
    public static int seasonOf(LocalDate day) {
        return SeasonWindow.yearOf(day, Month.AUGUST);
    }

    /** @return the day the offer letter comes: {@link #OFFER_DAY} days into the season */
    public static LocalDate offerDay(LocalDate seasonStart) {
        return seasonStart.plusDays(OFFER_DAY);
    }

    /**
     * @return the club's trial match day of the season that starts on {@code seasonStart}: the first Wednesday from
     *         {@link #EARLIEST} days in with no match nor reserve friendly of the club, within {@link #WEEKS}
     *         weeks; null when every one is taken
     */
    public static LocalDate matchDay(Club club, LocalDate seasonStart) {
        LocalDate d = seasonStart.plusDays(EARLIEST);
        while (d.getDayOfWeek() != DayOfWeek.WEDNESDAY) {
            d = d.plusDays(1);
        }
        for (int w = 0; w < WEEKS; w++, d = d.plusDays(7)) {
            if (!busy(club, d)) {
                return d;
            }
        }
        return null;
    }

    /** True when the club has a first-team match (scheduled or proposed) or a reserve friendly that day. */
    static boolean busy(Club club, LocalDate day) {
        for (List<Match> list : java.util.Arrays.asList(club.getScheduledMatches(), club.getProposedMatches())) {
            if (list == null) {
                continue;
            }
            for (Match m : list) {
                if (m != null && m.getMatchDateTime() != null && m.getMatchDateTime().toLocalDate().equals(day)) {
                    return true;
                }
            }
        }
        return ReserveFriendlies.openOn(club, day) != null;
    }

    // ------------------------------------------------------------------------------------------- lookups

    /** @return the club's trial match of {@code season}, or null */
    public static TrialMatch of(SaveGame game, Long club, int season) {
        if (game == null || club == null) {
            return null;
        }
        for (TrialMatch t : game.getTrialMatches()) {
            if (club.equals(t.getClub()) && t.getSeason() == season) {
                return t;
            }
        }
        return null;
    }

    /** @return the trial match an offer letter asks about, or null */
    public static TrialMatch ofLetter(SaveGame game, Message letter) {
        if (game == null || letter == null || !MSG_OFFER.equals(letter.getMessageType()) || letter.getId() == null) {
            return null;
        }
        for (TrialMatch t : game.getTrialMatches()) {
            if (letter.getId().equals(t.getLetter())) {
                return t;
            }
        }
        return null;
    }

    /** The men the club may ask to the trial: its shortlist's men who are not its own, oldest entry first. */
    public static List<Player> candidates(SaveGame game, Club club) {
        List<Player> out = new ArrayList<>();
        for (ShortlistEntry e : Shortlists.listed(game, club)) {
            Player man = Shortlists.man(game, e.getPlayer());
            if (man != null && man.getId() != null && man.getPerson() != null && !owns(club, man)
                    && !(Shortlists.isHuman(game, club) && Perception.isOwn(game, man)) && !out.contains(man)) {
                out.add(man);
            }
        }
        return out;
    }

    private static boolean owns(Club club, Player man) {
        if (club.getPlayers() != null) {
            for (Player q : club.getPlayers()) {
                if (q == man || (q != null && q.getId() != null && q.getId().equals(man.getId()))) {
                    return true;
                }
            }
        }
        return false;
    }

    private static Position.Line lineOf(Player p) {
        return p.getPosition() != null ? p.getPosition().getLine() : Position.Line.FORWARD;
    }

    /**
     * The pick by position, the AI's and the secretary's first suggestion (D31): the lines ordered by how thin the
     * club is in each (its men against two sides of its shape, POS-b), then one man per line in that order, round after round, up
     * to {@link #MAX_TRIALISTS}; all in the Reserves (the sourced form, R§2.3).
     */
    public static List<TrialMatch.Trialist> suggest(SaveGame game, Club club) {
        Map<Position.Line, List<Player>> byLine = new LinkedHashMap<>();
        for (Position.Line l : Position.Line.values()) {
            byLine.put(l, new ArrayList<>());
        }
        for (Player man : candidates(game, club)) {
            byLine.get(lineOf(man)).add(man);
        }
        Map<Position.Line, Integer> own = new EnumMap<>(Position.Line.class);
        for (Player p : TeamSheets.available(club)) {
            own.merge(lineOf(p), 1, Integer::sum);
        }
        TeamShape shape = com.rndmodgames.futtoboru.engine.team.ClubShape.of(game, club); // POS-b: its own shape
        List<Position.Line> lines = new ArrayList<>(List.of(Position.Line.values()));
        lines.sort(Comparator.comparingDouble((Position.Line l) -> own.getOrDefault(l, 0)
                / (double) Math.max(1, MEN_PER_PLACE * shape.count(l))).thenComparing(l -> l));
        List<TrialMatch.Trialist> out = new ArrayList<>();
        for (int round = 0; out.size() < MAX_TRIALISTS; round++) {
            boolean any = false;
            for (Position.Line l : lines) {
                List<Player> men = byLine.get(l);
                if (round < men.size() && out.size() < MAX_TRIALISTS) {
                    out.add(new TrialMatch.Trialist(men.get(round).getId(), TrialMatch.RESERVES));
                    any = true;
                }
            }
            if (!any) {
                break;
            }
        }
        return out;
    }

    // ------------------------------------------------------------------------------------------- the day

    /**
     * Every day: the player's offer on its day, a lapsed offer closed, the trial matches due today played, and the AI
     * clubs' own on their day.
     */
    public static void daily(SaveGame game, LocalDateTime now, RandomSource root) {
        if (game == null || now == null || root == null) {
            return;
        }
        LocalDate today = now.toLocalDate();
        LocalDate start = seasonStart(today);
        if (today.isBefore(offerDay(start)) || today.isAfter(start.plusDays(EARLIEST + 7L * WEEKS + 7))) {
            return; // nothing outside the trial weeks
        }
        int season = seasonOf(today);
        Club mine = game.getCurrentClub();
        if (mine != null && mine.getId() != null && of(game, mine.getId(), season) == null) {
            offer(game, mine, today, start);
        }
        for (TrialMatch t : new ArrayList<>(game.getTrialMatches())) {
            if (t.getDate() == null || t.getSeason() != season) {
                continue;
            }
            LocalDate day = t.getDate().toLocalDate();
            if (t.isOffered() && !today.isBefore(day)) {
                t.setState(TrialMatch.DECLINED); // never answered: the day passed
                t.setReason("trialmatch_reason_unanswered");
                release(game.getClubById(t.getClub()), day);
            } else if (t.isArranged() && today.equals(day)) {
                Club club = game.getClubById(t.getClub());
                if (club != null) {
                    play(game, club, t, root);
                }
            }
        }
        bookAi(game, today, start, season);
        if (today.getDayOfWeek() == DayOfWeek.WEDNESDAY) {
            for (Club club : ContractManager.uniqueClubs(game)) {
                if (club != null && club.getId() != null && !Shortlists.isHuman(game, club)
                        && of(game, club.getId(), season) == null && today.equals(matchDay(club, start))) {
                    aiHold(game, club, today, root);
                }
            }
        }
    }

    /** TS-02b: the club's trial evening is taken for any friendly (the arranger reads {@link Club#hasTrialMatchOn}). */
    static void book(Club club, LocalDateTime at) {
        if (club != null) {
            club.setTrialMatchAt(at);
        }
    }

    /** TS-02b: the evening is free again (declined, lapsed, called off or played). */
    static void release(Club club, LocalDate day) {
        if (club != null && (day == null || club.hasTrialMatchOn(day))) {
            club.setTrialMatchAt(null);
        }
    }

    /**
     * TS-02b (D31): the AI clubs book their evening ahead like the player's, so no friendly of theirs lands on it: from
     * the offer day each club with men on its list holds its first free Wednesday; a stale booking is dropped.
     */
    private static void bookAi(SaveGame game, LocalDate today, LocalDate start, int season) {
        for (Club club : ContractManager.uniqueClubs(game)) {
            if (club == null || club.getId() == null || Shortlists.isHuman(game, club)) {
                continue;
            }
            LocalDateTime at = club.getTrialMatchAt();
            if (at != null && at.toLocalDate().isBefore(today)) {
                club.setTrialMatchAt(null);
                at = null;
            }
            if (at == null && of(game, club.getId(), season) == null) {
                LocalDate day = matchDay(club, start);
                if (day != null && !day.isBefore(today) && !suggest(game, club).isEmpty()) {
                    club.setTrialMatchAt(day.atTime(KICK_OFF_HOUR, 0));
                }
            }
        }
    }

    /**
     * The player's offer: once a season, from its day until the notice before the match day.
     *
     * @return the trial match offered, or null
     */
    static TrialMatch offer(SaveGame game, Club club, LocalDate today, LocalDate start) {
        LocalDate day = matchDay(club, start);
        if (day == null || today.isAfter(day.minusDays(NOTICE_DAYS + 1L))) {
            return null;
        }
        TrialMatch t = new TrialMatch(club.getId(), seasonOf(day), day.atTime(KICK_OFF_HOUR, 0));
        Message m = new Message();
        m.setId(game.nextLetterId());
        m.setCategory(MessageCategory.RECRUITMENT);
        m.setMessageType(MSG_OFFER);
        m.setPriority(MessagePriority.NORMAL);
        m.setTitle(LanguageModLoader.getValue("trialmatch_offer_title"));
        String ground = club.getStadium() != null && club.getStadium().getName() != null ? club.getStadium().getName()
                : club.getName();
        m.setPlainTextMessage(LanguageModLoader.format("trialmatch_offer_body", GameFormat.mediumDate(day), ground,
                MAX_TRIALISTS, candidates(game, club).size()) + "\n\n" + LanguageModLoader.getValue("trialmatch_offer_why"));
        m.setMessageTime(today.atTime(9, 0));
        m.setActionScreen(GameScreenId.SHORTLIST);
        m.setActionData(club.getId());
        m.setIsRead(false);
        m.setIsDeleted(false);
        ReplyMarks.mark(m, day.minusDays(NOTICE_DAYS + 1L));
        t.setLetter(m.getId());
        book(club, t.getDate());
        game.getTrialMatches().add(t);
        game.getAllMessages().add(m);
        return t;
    }

    /** True while the secretary may answer the offer (Hold / Decline). */
    public static boolean canAnswer(SaveGame game, TrialMatch t) {
        return t != null && t.isOffered() && open(game, t);
    }

    /** True while the picks may change: held, and before the notice day's end. */
    public static boolean canPick(SaveGame game, TrialMatch t) {
        return t != null && t.isArranged() && open(game, t);
    }

    private static boolean open(SaveGame game, TrialMatch t) {
        LocalDate today = game != null && game.getGameDate() != null ? game.getGameDate().toLocalDate() : null;
        return today != null && t.getDate() != null
                && !today.isAfter(t.getDate().toLocalDate().minusDays(NOTICE_DAYS));
    }

    /**
     * The secretary holds it: the day is booked and the men suggested by position ({@link #suggest}) stand in the
     * Reserves until he changes them.
     */
    public static boolean hold(SaveGame game, TrialMatch t) {
        if (!canAnswer(game, t)) {
            return false;
        }
        Club club = game.getClubById(t.getClub());
        t.setState(TrialMatch.ARRANGED);
        t.getTrialists().clear();
        if (club != null) {
            t.getTrialists().addAll(suggest(game, club));
        }
        return true;
    }

    /** The secretary declines: no trial match this season. */
    public static boolean decline(SaveGame game, TrialMatch t) {
        if (!canAnswer(game, t)) {
            return false;
        }
        t.setState(TrialMatch.DECLINED);
        release(game.getClubById(t.getClub()), t.getDate().toLocalDate());
        return true;
    }

    /**
     * The secretary puts a man on a side ({@link TrialMatch#FIRST} / {@link TrialMatch#RESERVES}) or takes him out
     * (null).
     *
     * @return false when the picks are closed, or a fifth man is asked
     */
    public static boolean setSide(SaveGame game, TrialMatch t, Long player, String side) {
        if (!canPick(game, t) || player == null) {
            return false;
        }
        TrialMatch.Trialist e = t.trialist(player);
        if (side == null) {
            if (e != null) {
                t.getTrialists().remove(e);
            }
            return true;
        }
        if (e != null) {
            e.setSide(side);
            return true;
        }
        if (t.getTrialists().size() >= MAX_TRIALISTS) {
            return false;
        }
        t.getTrialists().add(new TrialMatch.Trialist(player, side));
        return true;
    }

    /**
     * The AI side (D31): the club holds its trial match today when it has men on its list, picked by position.
     *
     * @return the match played, or null
     */
    static TrialMatch aiHold(SaveGame game, Club club, LocalDate today, RandomSource root) {
        List<TrialMatch.Trialist> picks = suggest(game, club);
        if (picks.isEmpty()) {
            return null;
        }
        TrialMatch t = new TrialMatch(club.getId(), seasonOf(today), today.atTime(KICK_OFF_HOUR, 0));
        t.setState(TrialMatch.ARRANGED);
        t.getTrialists().addAll(picks);
        game.getTrialMatches().add(t);
        play(game, club, t, root);
        return t;
    }

    // ------------------------------------------------------------------------------------------- the match

    /** The two sides of the evening: each sheet and the men on it (ours and the trialists). */
    record Sides(TeamSheet first, TeamSheet reserves, Map<Long, Player> men) {
    }

    /**
     * Plays the trial match now: two sides of the club made from its fit men and the trialists, on the instant result;
     * the watchers see each trialist the whole match; the report, the marks and the letter follow.
     */
    static void play(SaveGame game, Club club, TrialMatch t, RandomSource root) {
        LocalDate day = t.getDate().toLocalDate();
        if (club.getScheduledMatches() != null) {
            for (Match m : club.getScheduledMatches()) {
                if (m != null && m.getMatchDateTime() != null && m.getMatchDateTime().toLocalDate().equals(day)) {
                    callOff(game, club, t, "trialmatch_reason_match");
                    return;
                }
            }
        }
        Map<Long, Player> trialists = new LinkedHashMap<>();
        for (TrialMatch.Trialist e : new ArrayList<>(t.getTrialists())) {
            Player man = Shortlists.man(game, e.getPlayer());
            if (man == null || man.getPerson() == null || owns(club, man)) {
                t.getTrialists().remove(e); // signed elsewhere, or ours now
            } else {
                trialists.put(man.getId(), man);
            }
        }
        if (TeamSheets.available(club).size() < MIN_MEN) {
            callOff(game, club, t, "trialmatch_reason_men");
            return;
        }
        Sides sides = sides(club, t, trialists);
        String key = "trialmatch:" + club.getId() + ":" + day;
        RandomSource rng = root.fork(key);
        MatchWeather weather = MatchWeather.of(root, day, MatchWeather.groundOf(club));
        MatchFixture fixture = new MatchFixture(key, standIn(club, sides.first(), sides.men()),
                standIn(club, sides.reserves(), sides.men()), t.getDate(), weather, true, sides.first(),
                sides.reserves());
        MatchOutcome outcome = new InstantMatchEngine().play(fixture, rng.fork("match"));
        t.setScore(outcome.homeGoals(), outcome.awayGoals());
        t.getObservers().clear();
        t.getObservers().addAll(Perception.present(game, club, true, null));
        for (TrialMatch.Trialist e : t.getTrialists()) {
            Player man = trialists.get(e.getPlayer());
            Long person = man.getPerson().getId();
            List<Long> scorers = e.isFirst() ? outcome.homeScorerIds() : outcome.awayScorerIds();
            int goals = 0;
            for (Long s : scorers) {
                if (s != null && s.equals(person)) {
                    goals++;
                }
            }
            e.setGoals(goals);
            e.setPaperFacts(TrialDays.fullName(man), homeOf(game, man),
                    man.getPosition() != null ? man.getPosition().name() : null);
            e.setMark(Math.min(100, Trials.markOn(man, key + ":" + man.getId(), root) + GOAL_TENTHS * goals));
            for (String o : t.getObservers()) {
                Perception.watch(game, o, man, MINUTES);
                Perception.watchFocus(game, o, man, TrialDays.focusOf(TrialDays.Kind.MATCH, man), MINUTES);
            }
        }
        com.rndmodgames.futtoboru.engine.team.Familiarity.practiceMatch(game, club, MINUTES);
        t.getReport().clear();
        t.getReport().addAll(report(t, trialists, day));
        for (TrialMatch.Trialist e : t.getTrialists()) {
            TrialDay d = new TrialDay(club.getId(), e.getPlayer(), t.getDate(), key);
            d.setKind(TrialDays.Kind.MATCH.name());
            d.getObservers().addAll(t.getObservers());
            d.setMinutes(MINUTES);
            d.getReport().add(t.getReport().get(0));
            d.getReport().add(line(e, trialists.get(e.getPlayer()), day));
            game.getTrialDays().add(d);
        }
        t.setState(TrialMatch.PLAYED);
        release(club, day);
        takeGate(club, t);
        if (Shortlists.isHuman(game, club)) {
            letter(game, club, t);
        }
    }

    /** @return where the man plays now as the lists show it ("Fleetwood"), or null */
    private static String homeOf(SaveGame game, Player man) {
        for (Candidate c : game.getCandidates()) {
            if (c != null && c.getPlayer() != null && man.getId() != null && man.getId().equals(c.getPlayer().getId())) {
                return c.getPlaysFor();
            }
        }
        return null;
    }

    /** @return true when the season's trial match draws a gate (from {@link #GATE_FLAG}) */
    public static boolean hasGate(int season) {
        return com.rndmodgames.futtoboru.engine.era.EraRules.on(java.time.LocalDate.ofYearDay(season, 1), null, GATE_FLAG);
    }

    /**
     * TS-02b: from the 1889 season the evening draws a gate, about {@link #GATE_POUNDS} at a typical club, scaled by
     * the club's stature (the factor of its usual crowd); booked as the club's one-off income in its own money under
     * {@link #TAG}, the crowd being the pounds over sixpence a place. 1888: no gate.
     */
    static void takeGate(Club club, TrialMatch t) {
        t.setCrowd(0);
        t.setGatePounds(BigDecimal.ZERO);
        if (!hasGate(t.getSeason()) || club == null || club.getClubBalance() == null) {
            return;
        }
        BigDecimal pounds = GATE_POUNDS.multiply(BigDecimal.valueOf(ClubStature.gateFactor(club))).setScale(2,
                RoundingMode.HALF_UP);
        t.setGatePounds(pounds);
        t.setCrowd(pounds.divide(TICKET, 0, RoundingMode.HALF_UP).intValue());
        Shortlists.receive(club, pounds, t.getDate(), TAG);
    }

    /** "A crowd of 760 paid ... at the gate." in the club's own money, or null when there was no gate. */
    public static String gateText(Club club, TrialMatch t) {
        if (t == null || t.getGatePounds().signum() <= 0) {
            return null;
        }
        return LanguageModLoader.format("trialmatch_letter_gate", GameFormat.integer(t.getCrowd()),
                BookMoney.text(club, BookMoney.toBooks(club, t.getGatePounds())));
    }

    /**
     * The First XI is the club's standing eleven of fit men; a trialist put in it takes the place of his position
     * (that man goes to the Reserves). The Reserves are the trialists put there in their places, then the best of
     * the men left.
     */
    static Sides sides(Club club, TrialMatch t, Map<Long, Player> trialists) {
        List<Player> own = TeamSheets.available(club);
        Map<Long, Player> men = new LinkedHashMap<>();
        for (Player p : own) {
            men.put(p.getId(), p);
        }
        men.putAll(trialists);
        TeamSheet first = TeamSheets.peek(club);
        for (int s = 0; s < TeamShape.SLOTS; s++) {
            Long id = first.getPlayerId(s);
            if (id != null && !men.containsKey(id)) {
                first.setPlayerId(s, null);
            }
        }
        TeamSelector.fillEmpty(first, own, null);
        List<Long> taken = new ArrayList<>();
        for (TrialMatch.Trialist e : t.getTrialists()) {
            if (e.isFirst() && trialists.containsKey(e.getPlayer())) {
                int slot = slotFor(first, trialists.get(e.getPlayer()), taken);
                first.setPlayerId(slot, e.getPlayer());
                taken.add(e.getPlayer());
            }
        }
        TeamSheet chosen = club.getSecondSheet();
        TeamSheet reserves = new TeamSheet(club.getId(), chosen != null ? chosen.getShape() : first.getShape(),
                chosen != null ? chosen.getStyle() : ClubStyle.COMBINATION);
        for (TrialMatch.Trialist e : t.getTrialists()) {
            if (!e.isFirst() && trialists.containsKey(e.getPlayer())) {
                int slot = slotFor(reserves, trialists.get(e.getPlayer()), taken);
                reserves.setPlayerId(slot, e.getPlayer());
                taken.add(e.getPlayer());
            }
        }
        List<Player> left = new ArrayList<>();
        for (Player p : own) {
            if (!first.isSelected(p.getId())) {
                left.add(p);
            }
        }
        TeamSelector.fillEmpty(reserves, left, null);
        return new Sides(first, reserves, men);
    }

    /** The slot of the sheet for the man: his own position, else his line, else the first not given to a trialist. */
    private static int slotFor(TeamSheet sheet, Player man, List<Long> taken) {
        Position pos = man.getPosition() != null ? man.getPosition() : Position.CENTRE_FORWARD;
        int line = -1;
        int any = -1;
        for (int s = 0; s < TeamShape.SLOTS; s++) {
            Long id = sheet.getPlayerId(s);
            if (id != null && taken.contains(id)) {
                continue;
            }
            Position at = sheet.position(s);
            if (at == pos) {
                return s;
            }
            if (line < 0 && at != null && at.getLine() == pos.getLine()) {
                line = s;
            }
            if (any < 0) {
                any = s;
            }
        }
        return line >= 0 ? line : Math.max(any, 0);
    }

    /** A stand-in club for one side: the club's name, ground and country, the men on the sheet. */
    private static Club standIn(Club club, TeamSheet sheet, Map<Long, Player> men) {
        Club side = new Club();
        side.setId(club.getId());
        side.setName(club.getName());
        side.setStadium(club.getStadium());
        side.setCountry(club.getCountry());
        List<Player> players = new ArrayList<>();
        for (Long id : sheet.selectedIds()) {
            Player p = men.get(id);
            if (p != null) {
                players.add(p);
            }
        }
        side.setPlayers(players);
        return side;
    }

    private static void callOff(SaveGame game, Club club, TrialMatch t, String reason) {
        release(club, t.getDate().toLocalDate());
        t.setState(TrialMatch.CALLED_OFF);
        t.setReason(reason);
        if (Shortlists.isHuman(game, club)) {
            Message m = base(game, LanguageModLoader.getValue("trialmatch_calledoff_title"),
                    LanguageModLoader.format("trialmatch_calledoff_body", LanguageModLoader.getValue(reason)),
                    t.getDate());
            m.setActionData(club.getId());
            game.getAllMessages().add(m);
        }
    }

    // ------------------------------------------------------------------------------------------- the report

    /** The trainer's report: the score and who watched, then one line per trialist. */
    static List<String> report(TrialMatch t, Map<Long, Player> trialists, LocalDate day) {
        List<String> lines = new ArrayList<>();
        lines.add(LanguageModLoader.format("trialmatch_report_head", t.getFirstGoals(), t.getReserveGoals()));
        if (t.getTrialists().isEmpty()) {
            lines.add(LanguageModLoader.getValue("trialmatch_report_none"));
        }
        for (TrialMatch.Trialist e : t.getTrialists()) {
            lines.add(line(e, trialists.get(e.getPlayer()), day));
        }
        return lines;
    }

    /** "Smith, at inside-right for the Reserves, had a good trial and scored 2." */
    static String line(TrialMatch.Trialist e, Player man, LocalDate day) {
        String who = TrialDays.fullName(man);
        Position pos = man.getPosition() != null ? man.getPosition() : Position.CENTRE_FORWARD;
        String at = LanguageModLoader.getValue(pos.labelKey(day));
        String side = LanguageModLoader.getValue(e.isFirst() ? "trialmatch_side_first" : "trialmatch_side_reserves");
        String words = LanguageModLoader.getValue(Trials.wordsKey(e.getMark()));
        return e.getGoals() > 0
                ? LanguageModLoader.format("trialmatch_report_line_goals", who, at, side, words, e.getGoals())
                : LanguageModLoader.format("trialmatch_report_line", who, at, side, words);
    }

    private static void letter(SaveGame game, Club club, TrialMatch t) {
        Message m = base(game, LanguageModLoader.format("trialmatch_letter_title", t.getFirstGoals(),
                t.getReserveGoals()), LanguageModLoader.format("trialmatch_letter_body", String.join(" ",
                        t.getReport()) + gateSentence(club, t)), t.getDate());
        m.setActionScreen(GameScreenId.SHORTLIST);
        m.setActionData(club.getId());
        game.getAllMessages().add(m);
    }

    private static String gateSentence(Club club, TrialMatch t) {
        String g = gateText(club, t);
        return g == null ? "" : " " + g;
    }

    private static Message base(SaveGame game, String title, String body, LocalDateTime when) {
        Message m = new Message();
        m.setId(game.nextLetterId());
        m.setCategory(MessageCategory.RECRUITMENT);
        m.setMessageType(MSG_REPORT);
        m.setPriority(MessagePriority.NORMAL);
        m.setTitle(title);
        m.setPlainTextMessage(body);
        m.setMessageTime(when);
        m.setIsRead(false);
        m.setIsDeleted(false);
        return m;
    }

    /** True when the offer letter's question is settled (ReplyMarks). */
    public static boolean answered(SaveGame game, Message letter) {
        TrialMatch t = ofLetter(game, letter);
        return t == null || !canAnswer(game, t);
    }
}
