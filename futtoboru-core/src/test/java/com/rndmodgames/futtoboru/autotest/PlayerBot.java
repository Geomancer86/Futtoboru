package com.rndmodgames.futtoboru.autotest;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.data.jobs.JobApplication;
import com.rndmodgames.futtoboru.data.jobs.JobOffer;
import com.rndmodgames.futtoboru.data.jobs.JobOpening;
import com.rndmodgames.futtoboru.data.jobs.OfferStatus;
import com.rndmodgames.futtoboru.engine.FuttoboruGameEngine;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.contracts.ContractTerms;
import com.rndmodgames.futtoboru.engine.injuries.InjuryManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.simulation.MatchEngine;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.engine.temporal.FixtureOffers;
import com.rndmodgames.futtoboru.engine.temporal.FriendlyArranger;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.SaveLoadSystem;
import com.rndmodgames.futtoboru.system.newgame.NewCareerBuilder;
import com.rndmodgames.futtoboru.system.newgame.NewCareerChoices;
import com.rndmodgames.futtoboru.system.save.LoadResult;

/**
 * A-01: plays a game as the human does, through the calls the screens make (never a shortcut into the engine's
 * internals), with a simple seeded strategy so a run is the same every time:
 * <ul>
 * <li>New Game: MenuScreen's {@code prepareNewGame}, then the New career screen's Start career
 * ({@link NewCareerBuilder});</li>
 * <li>each day: the inbox (every letter opened, as a click on its title does), the draws (the DRAW button and the
 * draw screen's Continue), the Match Preview with a checked team sheet (G-01 TeamSheetEditor: Auto-pick when a man
 * is out or a place is empty, a captain named, now and then a bench man moved in), Match Result, Continue;</li>
 * <li>a friendly a fortnight when the calendar is empty (U-08 ArrangeFriendlyTable);</li>
 * <li>the Retained List (G-04, RET-02g): follows the trainer or the committee (the screen's bulk presses), sends
 * the terms, meets a refused offer's named sum (or raises it) twice;</li>
 * <li>signings (R-07): from the Shortlist (the longest listed first), one man a week while the squad is short,
 * else one a month, on the form's default terms; asked for more, the bot meets his price up to the third round;
 * refused or voted down, he is removed; a rival's approach to a man in the side is countered once, others let go;</li>
 * <li>injury letters (G-02): the sheet is re-picked; committee (G-05) and re-election (G-08) letters are read;</li>
 * <li>dismissed (J-01): applies for every open secretary's post on the Job Board, accepts the first offer;</li>
 * <li>saves and reloads (SaveGameDialog, LoadGameDialog) on the days it is told to, the manual slot or the
 * autosave; the live game's fingerprint must equal the loaded one.</li>
 * </ul>
 * The bot's own dice are forked from its seed and the day, never from the game, so a reload does not change them.
 */
public final class PlayerBot {

    /** Every choice the bot makes that a player could make differently. */
    public static final class Strategy {
        public String clubDataId = "preston-north-end";
        /** DC-03c: further countries (data ids) ticked beside England */
        public List<String> alsoCountries = List.of();
        /** chance a month that he moves a bench man into the side */
        public double tinkerChance = 0.3;
        /** RET-02g: chance the retained list follows the trainer (else the committee), as the bulk presses do */
        public double followTrainerChance = 0.5;
        /** a friendly when there is no fixture this many days ahead */
        public int friendlyGapDays = 14;
        /** a new offer a week while the squad is under the band's squad size, else one every this many days */
        public int signEveryDays = 30;
        /** offers a man at most this many rounds (meeting his asking wage), then gives him up */
        public int maxOfferRounds = 3;
        /** LP-02 (D57 Q-G2): the desk preset chosen at New Career */
        public com.rndmodgames.futtoboru.engine.inbox.DeskPreset deskPreset =
                com.rndmodgames.futtoboru.engine.inbox.DeskPreset.DEFAULT;
        /**
         * LP-02: the bot pulls the club's levers (gate prices, gatemen, motions and ground works, trainer, second
         * eleven, trial days, watch trips, words, better terms, paid terms, opposition watch, match-day words) now
         * and then, each by its own seeded rule ({@link PlayerBot#levers}).
         */
        public boolean levers = true;
        /** LP-02: chance a lever is pulled when its turn comes (weekly or monthly, by lever) */
        public double leverChance = 0.3;
        /** LP-02: chance, once in the close season, that the committee gives the trainer notice (TRN-01 search) */
        public double trainerNoticeChance = 0.25;
        /** TR-6a: how the bot trains ({@code -Dbot.training=light|balanced|hard}; balanced = the bot's old habit) */
        public TrainingStyle training = TrainingStyle.fromProperty();
    }

    /** TR-6a: the bot's training plan variants, to compare careers (placeholder plans, D30). */
    public enum TrainingStyle {
        /** light sessions, no weeks away */
        LIGHT(List.of("rest", "walking", "walking", "ball-practice", "skipping", "rest"), "light", null,
                List.of("baths", "table", "drink")),
        /** the bot's old plan, a country inn before a cup tie it can afford */
        BALANCED(List.of("rest", "walking", "sprints", "ball-practice", "walking", "rest"), "normal", "country-retreat", List.of()),
        /** the cup week's sprints and ball work on hard, the spa before a cup tie */
        HARD(List.of("walking", "sprints", "ball-practice", "walking", "skipping", "rest"), "hard", "spa", List.of("roads", "ball", "baths", "table"));

        public final List<String> days;
        public final String intensity;
        /** the week away booked before a cup tie, or null */
        public final String week;
        /** the kinds of the trainer's methods the bot follows the advice in (every Monday, within the purse) */
        public final List<String> methods;

        TrainingStyle(List<String> days, String intensity, String week, List<String> methods) {
            this.days = days;
            this.intensity = intensity;
            this.week = week;
            this.methods = methods;
        }

        /** @return the variant of that name (any case); balanced when null or unknown */
        public static TrainingStyle of(String name) {
            if (name != null) {
                for (TrainingStyle v : values()) {
                    if (v.name().equalsIgnoreCase(name.trim())) {
                        return v;
                    }
                }
            }
            return BALANCED;
        }

        public static TrainingStyle fromProperty() {
            return of(System.getProperty("bot.training"));
        }
    }

    /** What the bot did, for the run report. */
    public static final class Actions {
        public int lettersRead;
        public int drawsOpened;
        public int matchesPrepared;
        public int autoPicks;
        public int tinkers;
        public int friendliesProposed;
        public int retained;
        public int released;
        public int termsSent;
        public int offersRaised;
        public int applications;
        public int jobsAccepted;
        public int dismissals;
        public int manualReloads;
        public int autosaveReloads;
        public int injuryLetters;
        public int committeeLetters;
        public int reElectionLetters;
        public int recruitmentLetters;
        public int unemployedDays;
        public int trainingPlans;
        public int weeksAway;
        /** TR-6b: the outcomes of the bot's week-away bookings (BOOKED, LOST, NO_MONEY...) */
        public final java.util.Map<String, Integer> bookTries = new java.util.TreeMap<>();
        public int offersMade;
        public int asksMet;
        public int signed;
        public int refusals;
        public int votedDown;
        public int registrations;
        public int counters;
        public int letGo;
    }

    /** One reload: the fingerprints before and after (equal when the save is the game). */
    public record Reload(LocalDate day, String kind, String before, String after) {
    }

    public final Futtoboru app;
    public final long seed;
    public final Strategy strategy;
    public final Actions actions = new Actions();
    public final List<Reload> reloads = new ArrayList<>();
    /** LP-01: what reached the human, for {@link LoopProbe}. */
    public final List<LoopProbe.Event> loop = new ArrayList<>();
    /** LP-01b: main-button presses so far (Draw, Match Preview, Continue). */
    public int presses;
    private final RandomSource dice;
    private final Set<Long> readMessages = new HashSet<>();
    private final Set<Long> appliedTo = new HashSet<>();
    private LocalDate lastFriendlyTry;
    private LocalDate lastTinker;
    private LocalDate lastOfferDay;
    private final Set<Long> answeredOffers = new HashSet<>();
    private final Set<Long> registeredMen = new HashSet<>();

    private PlayerBot(Futtoboru app, long seed, Strategy strategy) {
        this.app = app;
        this.seed = seed;
        this.strategy = strategy;
        this.dice = RandomSource.seeded(seed).fork("player-bot");
    }

    // ------------------------------------------------------------------------------------------------ new game

    /**
     * MenuScreen's New career ({@code prepareNewGame}), then the New career screen's Start career
     * ({@link NewCareerBuilder}) for a new manager, England and {@code strategy.clubDataId}.
     */
    public static PlayerBot newGame(long seed, Strategy strategy) {
        return newGame(seed, strategy, "1888-89");
    }

    /** LD-14: as {@link #newGame(long, Strategy)}, starting in the season of that data id ("1893-94") */
    public static PlayerBot newGame(long seed, Strategy strategy, String seasonDataId) {
        Futtoboru app = new Futtoboru(seed);
        if ("1888-89".equals(seasonDataId)) {
            app.prepareNewGame();
        } else {
            // the database is built for one start season (pack.json startSeasons), as New Game's season step does
            app.prepareNewGame(null, seasonDataId);
        }

        Season season = DatabaseLoader.getInstance().getSeasonByDataId(seasonDataId);
        if (season == null) {
            throw new IllegalArgumentException("no season " + seasonDataId + " in the new game");
        }
        Country england = DatabaseLoader.getInstance().getCountryByDataId("england");
        Profession secretary = DatabaseLoader.getInstance().getProfessionByDataId(Profession.SECRETARY);
        Person owner = new Person();
        owner.setName("Bot");
        owner.setLastname("Secretary");
        owner.setBirthDate(LocalDateTime.of(1855, 3, 1, 0, 0));
        owner.setCountry(england);
        Club start = DatabaseLoader.getInstance().getClubByDataId(strategy.clubDataId);
        if (start == null) {
            throw new IllegalArgumentException("no club " + strategy.clubDataId + " in the new game");
        }
        List<Country> selected = new ArrayList<>();
        selected.add(england);
        for (String id : strategy.alsoCountries) {
            selected.add(DatabaseLoader.getInstance().getCountryByDataId(id));
        }
        SaveGame game = new NewCareerBuilder(app).start(new NewCareerChoices().season(season).manager(owner)
                .countries(selected).startingCountry(england).profession(secretary).club(start)
                .deskPreset(strategy.deskPreset)
                // E06-FLIP: the bot's seasons test the club's systems, pinned to the instant result (D53 made ECS the
                // default; -Dbot.engine=ecs plays the bot's career on it)
                .ecsEngine(onEcs()));
        if (game.getCurrentClub() == null) {
            throw new IllegalArgumentException("no club " + strategy.clubDataId + " in the new game");
        }
        return new PlayerBot(app, seed, strategy);
    }

    /**
     * SAVE-FIX-ECS: the bot takes over a loaded career (LoadGameDialog's Load: {@code startLoadedGame}) and plays on
     * from it, as the player does after a load.
     */
    public static PlayerBot loaded(Futtoboru app, SaveGame game, long seed) {
        app.startLoadedGame(game);
        return new PlayerBot(app, seed, new Strategy());
    }

    /** ECS-CAREER: {@code -Dbot.engine=ecs}, the bot's career plays on the ECS engine (pinned to instant otherwise). */
    public static boolean onEcs() {
        return MatchEngine.ECS.equals(System.getProperty("bot.engine"));
    }

    /** A choice the human is offered (the bot takes it). */
    private void decide(String type) {
        loop.add(new LoopProbe.Event(today(), LoopProbe.Kind.OFFERED, type));
        loop.add(new LoopProbe.Event(today(), LoopProbe.Kind.TAKEN, type));
    }

    /** A letter that asks for nothing. */
    private void info(String type) {
        loop.add(new LoopProbe.Event(today(), LoopProbe.Kind.INFO, type));
    }

    /** LP-02: a letter that needed the human's reply when he opened it. */
    private void reply(String type) {
        loop.add(new LoopProbe.Event(today(), LoopProbe.Kind.REPLY, type));
    }

    /** LP-02: a lever pulled (a choice with more than one live option), counted by class for the report. */
    private void pulled(String lever) {
        decide(lever);
        leversPulled.merge(lever, 1, Integer::sum);
    }

    /** LP-02: the levers the bot pulled, by class. */
    public final java.util.Map<String, Integer> leversPulled = new java.util.TreeMap<>();
    /** LP-02: what "Continue to next event" would not run past, taken when the day was left (null: no day yet). */
    private Set<Object> stopBaseline;

    public SaveGame game() {
        return app.getCurrentGame();
    }

    FuttoboruGameEngine engine() {
        return app.getGameEngine();
    }

    LocalDate today() {
        return game().getGameDate().toLocalDate();
    }

    /** "seed S, date": where an invariant failed. */
    String where() {
        return "seed " + seed + ", " + today();
    }

    private RandomSource dice(String what) {
        return dice.fork(what + ":" + today());
    }

    // ------------------------------------------------------------------------------------------------ one day

    /**
     * Presses the main button until the date moves on (Continue; or Draw, Match Preview, Match Result first).
     *
     * @return the clubs' fit men before today's matches, by match id and side ("id:H"/"id:A"), for the side check
     */
    public java.util.Map<String, Integer> playDay() {
        LocalDateTime before = game().getGameDate();
        java.util.Map<String, Integer> fitBefore = new java.util.HashMap<>();
        countStop();
        for (int press = 0; press < 8; press++) {
            readInbox();
            manageClub();
            // INV-01: every stop the player faces has a legal action that moves the day forward
            GameInvariants.wayForward(where(), game(), GameInvariants.Stop.of(engine(), game()));
            int action = engine().getNextGameAction();
            if (action == FuttoboruGameEngine.DRAW_ACTION) {
                presses++;
                openDraws();
                continue;
            }
            if (action == FuttoboruGameEngine.SUCCESSION_ACTION) {
                // FIX-SUCCESSION-CHOICE: the bot, as the player, carries on as the committee's first man
                presses++;
                com.rndmodgames.futtoboru.engine.jobs.Succession.choose(game(), app.random(), 0,
                        engine().getMessageManager());
                continue;
            }
            noteFitMen(fitBefore);
            presses++;
            if (action == FuttoboruGameEngine.MATCH_PREVIEW_ACTION) {
                presses++; // Match Preview, then Continue on the result
                prepareMatch();
                playMatch();
                readInbox();
            }
            // LP-02: what a "Continue to next event" run started now would not run past
            stopBaseline = engine().attentionSnapshot();
            engine().continueGame();
            // FIX-SAVE-RACE (D31): an autosave started by the day reads the game on the save worker; the player sees
            // the save overlay (every press taken) until it is written, so the bot does nothing meanwhile either
            com.rndmodgames.futtoboru.system.save.SaveJob.awaitIdle(
                    com.rndmodgames.futtoboru.system.save.SaveJob.DAY_WAIT_MILLIS);
            if (!game().getGameDate().equals(before)) {
                return fitBefore;
            }
            // INV-01: Continue returned without moving the day: something else must
            GameInvariants.wayForward(where(), game(), GameInvariants.Stop.of(engine(), game()));
        }
        throw new AssertionError("seed " + seed + ", " + before.toLocalDate()
                + ": the day does not move on after 8 presses (next action " + engine().getNextGameAction() + ")");
    }

    /**
     * LP-02: the morning check of a "Continue to next event" run (MainGameMenuTable.nextAutoDay): when the engine would
     * stop here (a draw, the human's match day, a new letter that needs an answer or an important one), one stop.
     */
    private void countStop() {
        if (stopBaseline == null) {
            return;
        }
        com.rndmodgames.futtoboru.engine.AutoAdvanceStop stop = engine().autoAdvanceStopReason(stopBaseline);
        stopBaseline = null;
        // POL-26b: the bot never picks a sheet by hand: the unpicked-sheet stop is not one of its stops
        if (stop != null && stop.kind() != com.rndmodgames.futtoboru.engine.AutoAdvanceStop.Kind.SHEET_UNPICKED) {
            loop.add(new LoopProbe.Event(today(), LoopProbe.Kind.STOP,
                    stop.kind().name().toLowerCase(java.util.Locale.ROOT)));
        }
    }

    /**
     * MATCH-02/03, the Match Result with the interval panel: the match stops at the change of ends (instant result),
     * the bot gives its word (behind: more men forward; ahead: steady; level: seeded) and its calls on men hurt in the
     * first half (the trainer's advice, now and then kept on); on the ECS engine the match is finished at once.
     */
    void playMatch() {
        FuttoboruGameEngine.PlayerMatch match = engine().startMatchResult();
        if (match == null || !engine().playToInterval(match)) {
            return;
        }
        Match m = engine().matchAtInterval();
        Club club = game().getCurrentClub();
        if (!strategy.levers || m == null || club == null) {
            engine().giveIntervalWord(null);
            return;
        }
        boolean home = engine().intervalHome();
        int mine = home ? nz(m.getHomeGoals()) : nz(m.getAwayGoals());
        int theirs = home ? nz(m.getAwayGoals()) : nz(m.getHomeGoals());
        RandomSource r = dice("interval:" + m.getId());
        com.rndmodgames.futtoboru.data.IntervalWord[] words = com.rndmodgames.futtoboru.data.IntervalWord.values();
        com.rndmodgames.futtoboru.data.IntervalWord word = mine < theirs ? com.rndmodgames.futtoboru.data.IntervalWord.ATTACK
                : mine > theirs ? com.rndmodgames.futtoboru.data.IntervalWord.STEADY : words[r.nextInt(words.length)];
        pulled("interval-word");
        java.util.Map<Long, com.rndmodgames.futtoboru.data.HurtCall> calls = new java.util.HashMap<>();
        for (com.rndmodgames.futtoboru.data.MatchInjury i : engine().intervalHurt()) {
            com.rndmodgames.futtoboru.data.HurtCall call = com.rndmodgames.futtoboru.engine.simulation.IntervalWords
                    .trainerCall(club, i.getPersonId());
            if (r.nextDouble() < strategy.leverChance) {
                call = com.rndmodgames.futtoboru.data.HurtCall.KEEP; // he stays on whatever the trainer says
            }
            calls.put(i.getPersonId(), call);
            pulled("hurt-call");
        }
        engine().giveIntervalOrders(word, calls);
    }

    private static int nz(Integer i) {
        return i == null ? 0 : i;
    }

    /** Fit men of both sides of every match today, before it is played. */
    private void noteFitMen(java.util.Map<String, Integer> out) {
        SaveGame g = game();
        for (Club c : g.getAllClubs()) {
            for (Match m : c.getScheduledMatches()) {
                if (m.getMatchDateTime() != null && m.getMatchDateTime().toLocalDate().equals(today())
                        && !Boolean.TRUE.equals(m.getIsPlayed())) {
                    // a later cup round is listed by every entrant: only its two clubs count
                    boolean home = c.getId().equals(m.getHomeClubId());
                    if (!home && !c.getId().equals(m.getAwayClubId())) {
                        continue;
                    }
                    String side = home ? "H" : "A";
                    out.putIfAbsent(m.getId() + ":" + side, TeamSheets.available(c).size());
                }
            }
        }
    }

    /** InboxScreenTable: a click on a letter's title marks it read; the bot then does what the letter asks. */
    void readInbox() {
        SaveGame g = game();
        // the inbox marks the recruitment letters it shows (as the engine does once a day and a Continue run does)
        com.rndmodgames.futtoboru.engine.messages.ReplyMarks.markRecruitmentLetters(g);
        for (Message m : new ArrayList<>(g.getAllMessages())) {
            if (m == null || m.getId() == null || Boolean.TRUE.equals(m.getIsDeleted()) || !readMessages.add(m.getId())) {
                continue;
            }
            if (isDraw(m) && Boolean.TRUE.equals(m.getIsMandatory())) {
                readMessages.remove(m.getId()); // the draw screen clears it
                continue;
            }
            // LP-02: did it need his answer when he opened it? Answered already (a delegate's desk, DEL-01) or lapsed:
            // he only reads it
            boolean awaiting = com.rndmodgames.futtoboru.engine.messages.ReplyMarks.awaiting(g, m, today());
            boolean settled = Boolean.TRUE.equals(m.getNeedsReply()) && !awaiting;
            m.setIsRead(true);
            actions.lettersRead++;
            int eventsBefore = loop.size();
            String type = m.getMessageType() != null ? m.getMessageType() : "";
            if (settled) {
                if (type.equals(InjuryManager.MSG_INJURY) && g.getCurrentClub() != null) {
                    actions.injuryLetters++;
                    pick(g.getCurrentClub());
                }
                info("settled");
                continue;
            }
            if (awaiting) {
                reply(type.toLowerCase(java.util.Locale.ROOT));
            }
            if (type.equals(InjuryManager.MSG_INJURY) || type.equals(InjuryManager.MSG_FIT_AGAIN)) {
                actions.injuryLetters++;
                if (type.equals(InjuryManager.MSG_INJURY)) {
                    treat(g, m); // MED-01: rest, the doctor or play him
                }
                if (g.getCurrentClub() != null) {
                    pick(g.getCurrentClub());
                }
            } else if (type.equals(com.rndmodgames.futtoboru.engine.fans.SupportersPetitions.MSG_PETITION)) {
                answerPetition(g, m); // DEL-01a: hear them, promise, or stand firm
            } else if (type.equals(com.rndmodgames.futtoboru.engine.finances.DarkGates.MSG_LETTER)) {
                answerDarkGate(g, m); // POL-DARKGATE: keep the gate, hand it back, or pass-out checks
            } else if (type.equals(com.rndmodgames.futtoboru.engine.jobs.TrainerHiring.MSG_APPLICANTS)) {
                engageTrainer(g); // TRN-01: engage one of the applicants
            } else if (type.startsWith("COMMITTEE_")) {
                actions.committeeLetters++; // the committee's words: read (G-05)
                if (type.equals("COMMITTEE_DISMISSAL")) {
                    actions.dismissals++;
                }
            } else if (type.startsWith("REELECTION_")) {
                actions.reElectionLetters++;
                if (awaiting) {
                    decide("reelection");
                }
                if (type.equals(com.rndmodgames.futtoboru.engine.season.ReElectionManager.MSG_CANVASS)
                        && g.getCurrentClub() != null) { // RE-01: travel when the club can pay, else write
                    com.rndmodgames.futtoboru.engine.season.ReElectionCanvass.choose(g, g.getCurrentClub(),
                            com.rndmodgames.futtoboru.engine.season.ReElectionCanvass.TRAVEL, g.getGameDate());
                    com.rndmodgames.futtoboru.engine.season.ReElectionCanvass.choose(g, g.getCurrentClub(),
                            com.rndmodgames.futtoboru.engine.season.ReElectionCanvass.WRITE, g.getGameDate());
                }
            } else if (type.equals(com.rndmodgames.futtoboru.engine.season.AnnualMeeting.MSG_MEETING)) {
                decide("annual-meeting");
                answerMeeting(g);
            } else if (type.equals(com.rndmodgames.futtoboru.engine.season.AllianceFounding.MSG_INVITATION)) {
                decide("alliance"); // ALL-01b: the bot joins (or stands for a place)
                com.rndmodgames.futtoboru.engine.season.AllianceFounding.answer(g,
                        com.rndmodgames.futtoboru.data.LeagueFounding.JOIN);
            } else if (type.equals(com.rndmodgames.futtoboru.engine.recruitment.Poaching.MSG_APPROACH)) {
                actions.recruitmentLetters++;
                decide("recruitment");
                answerApproach(g, m);
            } else if (type.equals(com.rndmodgames.futtoboru.engine.contracts.ContractManager.MESSAGE_SIGNING_PROPOSAL)) {
                decide("signings");
                engine().getContractManager().answerProposal(null, false); // BUG-12: sign the men proposed
            } else if (type.equals(com.rndmodgames.futtoboru.engine.discipline.DisciplineCases.MSG_CASE)) {
                decide("discipline");
                answerDiscipline(g, m); // DIS-01: accept, fine or leave out, by the AI secretaries' own function
            } else if (type.equals(com.rndmodgames.futtoboru.engine.morale.UnrestRequests.MSG_REQUEST)) {
                decide("unrest");
                answerUnrest(g, m); // MOR-02: release, terms, a place, listed or refused, by the AI secretaries' function
            } else if (type.equals(FriendlyArranger.MESSAGE_INVITATION) && m.getActionData() instanceof Number) {
                answerFixtureOffer(((Number) m.getActionData()).longValue()); // FC-01a: Accept / Decline
            } else if (type.startsWith("RECRUIT_")) {
                actions.recruitmentLetters++;
                decide("recruitment");
                answerRecruitment(g, m);
            }
            if (loop.size() == eventsBefore) {
                info("letter"); // asks for nothing
            } else if (!awaiting && loop.subList(eventsBefore, loop.size()).stream()
                    .anyMatch(e -> e.kind() == LoopProbe.Kind.TAKEN)) {
                reply(type.toLowerCase(java.util.Locale.ROOT)); // unmarked, but it asked for his choice
            } else if (!awaiting && loop.subList(eventsBefore, loop.size()).stream()
                    .noneMatch(e -> e.kind() == LoopProbe.Kind.INFO)) {
                info("letter");
            }
        }
    }

    /** MED-01, TreatmentLetterActions: each man's treatment, as the trainer advises, now and then rest instead. */
    void treat(SaveGame g, Message m) {
        for (com.rndmodgames.futtoboru.data.Treatment t
                : com.rndmodgames.futtoboru.engine.injuries.Treatments.ofLetter(g, m)) {
            if (t == null || !t.isOpen()) {
                continue;
            }
            com.rndmodgames.futtoboru.engine.injuries.Treatments.Option o = com.rndmodgames.futtoboru.engine.injuries
                    .Treatments.advise(g, t, today()).option();
            if (dice("treat:" + t.getPlayerId()).nextDouble() < strategy.leverChance) {
                o = com.rndmodgames.futtoboru.engine.injuries.Treatments.Option.REST;
            }
            if (com.rndmodgames.futtoboru.engine.injuries.Treatments.choose(g, t, o, g.getGameDate(), false,
                    engine().getMessageManager())) {
                pulled("treatment");
            }
        }
    }

    /** POL-DARKGATE, DarkGateLetterActions: the committee's choice, now and then a seeded other. */
    void answerDarkGate(SaveGame g, Message m) {
        Match match = com.rndmodgames.futtoboru.engine.finances.DarkGates.ofLetter(g, m);
        Club home = match != null ? g.getClubById(match.getHomeClubId()) : null;
        if (home == null || !match.getDarkGate().isOpen()) {
            return;
        }
        var p = com.rndmodgames.futtoboru.engine.finances.DarkGates.advise(g, match, home);
        RandomSource r = dice("darkgate:" + m.getId());
        if (r.nextDouble() < strategy.leverChance) {
            var all = com.rndmodgames.futtoboru.engine.finances.DarkGates.Policy.values();
            p = all[r.nextInt(all.length)];
        }
        if (com.rndmodgames.futtoboru.engine.finances.DarkGates.choose(g, match, home, p, g.getGameDate(), false)) {
            pulled("darkgate");
        }
    }

    /** DEL-01a, PetitionLetterActions: the answer the club's standing advises, now and then a seeded other. */
    void answerPetition(SaveGame g, Message m) {
        Club club = com.rndmodgames.futtoboru.engine.fans.SupportersPetitions.ofLetter(g, m);
        if (club == null || com.rndmodgames.futtoboru.engine.fans.SupportersPetitions.answered(g, m)) {
            return;
        }
        var a = com.rndmodgames.futtoboru.engine.fans.SupportersPetitions.advise(g, club);
        RandomSource r = dice("petition:" + m.getId());
        if (r.nextDouble() < strategy.leverChance) {
            var three = List.of(com.rndmodgames.futtoboru.engine.fans.SupportersPetitions.Answer.HEAR,
                    com.rndmodgames.futtoboru.engine.fans.SupportersPetitions.Answer.PROMISE,
                    com.rndmodgames.futtoboru.engine.fans.SupportersPetitions.Answer.STAND);
            a = three.get(r.nextInt(three.size()));
        }
        if (com.rndmodgames.futtoboru.engine.fans.SupportersPetitions.answer(g, club, a, g.getGameDate(),
                engine().getMessageManager()) != null) {
            pulled("petition");
        }
    }

    /** TRN-01, the Training page's Engage: the applicants in the letter's order until the committee agrees to one. */
    void engageTrainer(SaveGame g) {
        Club club = g.getCurrentClub();
        com.rndmodgames.futtoboru.data.jobs.TrainerSearch s = com.rndmodgames.futtoboru.engine.jobs.TrainerHiring
                .searchOf(g, club);
        if (s == null || !s.isApplicantsIn() || s.getEngaged() != null) {
            return;
        }
        for (Long id : new ArrayList<>(s.getApplicants())) {
            var out = com.rndmodgames.futtoboru.engine.jobs.TrainerHiring.engage(g, club, id, g.getGameDate());
            if (out.result() == com.rndmodgames.futtoboru.engine.jobs.TrainerHiring.Result.ENGAGED) {
                pulled("trainer");
                return;
            }
        }
    }

    /** MOR-02: the letter's five buttons; the bot answers as {@code UnrestRequests.settle} does for the AI clubs. */
    void answerUnrest(SaveGame g, Message m) {
        var r = com.rndmodgames.futtoboru.engine.morale.UnrestRequests.ofLetter(g, m);
        if (r != null && r.isOpen()) {
            com.rndmodgames.futtoboru.engine.morale.UnrestRequests.settle(g, r, dice("unrest"), g.getGameDate(),
                    engine().getMessageManager());
        }
    }

    /** DIS-01: the letter's three buttons; the bot picks what {@code DisciplineCases.advise} would. */
    void answerDiscipline(SaveGame g, Message m) {
        var c = com.rndmodgames.futtoboru.engine.discipline.DisciplineCases.ofLetter(g, m);
        if (c != null && c.isOpen()) {
            com.rndmodgames.futtoboru.engine.discipline.DisciplineCases.answer(g, c,
                    com.rndmodgames.futtoboru.engine.discipline.DisciplineCases.advise(g, c, dice("discipline")),
                    g.getGameDate(), engine().getMessageManager());
        }
    }

    /**
     * AGM-01c, the Annual meeting screen: "Explain the figures" to each question, then Accept the terms when the
     * committee offers them, else Look elsewhere (he is out of work and {@link #seekWork} takes over).
     */
    void answerMeeting(SaveGame g) {
        var record = com.rndmodgames.futtoboru.engine.season.AnnualMeeting.latestOf(g, g.getCurrentClub());
        if (record != null && !record.isDecided()) {
            // LP-02, FIN-ST: the season-ticket price a step either way, now and then, before he answers the meeting
            if (strategy.levers && roll("season-tickets") && com.rndmodgames.futtoboru.engine.finances.SeasonTickets
                    .step(record, dice("season-tickets-dir").nextBoolean() ? 1 : -1)) {
                pulled("season-tickets");
            }
            com.rndmodgames.futtoboru.engine.season.AnnualMeeting.settle(app, record, List.of(1, 1, 1), record.isReengaged());
        }
    }

    /**
     * R-05, the inbox's letter buttons (RecruitmentLetterActions): the first man offered goes on the shortlist, the
     * others are ignored, an agent is never paid; the Shortlist screen's Remove keeps the list at {@link #SHORTLIST_MAX}.
     */
    void answerRecruitment(SaveGame g, Message m) {
        Club club = g.getCurrentClub();
        if (club == null) {
            return;
        }
        boolean first = true;
        for (com.rndmodgames.futtoboru.data.recruitment.ShortlistEntry e
                : com.rndmodgames.futtoboru.engine.recruitment.Shortlists.ofLetter(g, m.getId())) {
            if (first && com.rndmodgames.futtoboru.engine.recruitment.Shortlists.accept(e, g.getGameDate())) {
                first = false;
            } else {
                com.rndmodgames.futtoboru.engine.recruitment.Shortlists.ignore(e);
            }
        }
        List<com.rndmodgames.futtoboru.data.recruitment.ShortlistEntry> list =
                com.rndmodgames.futtoboru.engine.recruitment.Shortlists.listed(g, club);
        for (int i = 0; i < list.size() - SHORTLIST_MAX; i++) {
            com.rndmodgames.futtoboru.engine.recruitment.Shortlists.remove(g, club, list.get(i).getPlayer());
        }
    }

    static final int SHORTLIST_MAX = 15;

    static boolean isDraw(Message m) {
        String t = m.getMessageType();
        return "LEAGUE_DRAW".equals(t) || "CUP_DRAW".equals(t) || "FIXTURE_DRAW".equals(t);
    }

    /**
     * MainGameMenuTable's DRAW button (a mandatory draw only scheduled is delivered at once) and the draw screen's
     * Continue (read, no longer mandatory).
     */
    void openDraws() {
        SaveGame g = game();
        for (Message m : new ArrayList<>(g.getScheduledMessages())) {
            if (m != null && Boolean.TRUE.equals(m.getIsMandatory()) && isDraw(m)) {
                engine().getMessageManager().deliverMessage(m);
            }
        }
        for (Message m : g.getAllMessages()) {
            if (m != null && Boolean.TRUE.equals(m.getIsMandatory()) && isDraw(m)) {
                m.setIsRead(true);
                m.setIsMandatory(false);
                actions.drawsOpened++;
                info("draw"); // LP-02: read; the stop is counted, it is not a choice
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ the club

    void manageClub() {
        SaveGame g = game();
        Club club = g.getCurrentClub();
        if (club == null) {
            seekWork();
            return;
        }
        tinker(club);
        retainedList(club);
        friendly(club);
        train(club);
        sign(club);
        if (strategy.levers && !today().equals(lastLeverDay)) {
            lastLeverDay = today();
            levers(club);
        }
    }

    private LocalDate lastLeverDay;
    private boolean trainerNoticeTried;

    /**
     * LP-02: the club's levers, each through the call its screen makes, by simple seeded rules: a lever's turn comes
     * weekly (Mondays) or monthly (the 1st), and it is pulled with {@link Strategy#leverChance} when it has a live
     * choice (its own "why not" says yes). The dice are the bot's, forked from the seed and the day.
     */
    void levers(Club club) {
        SaveGame g = game();
        LocalDate today = today();
        LocalDateTime now = g.getGameDate();
        boolean monday = today.getDayOfWeek() == DayOfWeek.MONDAY;
        boolean firstOfMonth = today.getDayOfMonth() == 1;
        if (firstOfMonth) {
            gatePrices(g, club, today);
            gatemen(club, now);
            betterTerms(g, club, now);
            turnProfessional(g, club, now);
        }
        if (today.getDayOfMonth() == 8) {
            motion(g, club, now); // the committee's monthly meeting (AI secretaries put theirs on the 8th too)
        }
        if (monday) {
            trainerPost(g, club, now);
            secondEleven(club, today);
            trialDay(g, club, now);
            watchTrip(g, club, now);
            word(g, club, now);
        }
        oppositionWatch(g, club, now);
    }

    private boolean roll(String what) {
        return dice(what).nextDouble() < strategy.leverChance;
    }

    /** GateBookCard: the League price a step dearer or cheaper; or the holiday step turned on or off. */
    void gatePrices(SaveGame g, Club club, LocalDate today) {
        if (roll("gate-price")) {
            double before = com.rndmodgames.futtoboru.engine.finances.GatePrice.pence(club,
                    com.rndmodgames.futtoboru.engine.finances.ClubEconomies.of(g, club, today), Match.LEAGUE_MATCH);
            int dir = dice("gate-price-dir").nextBoolean() ? 1 : -1;
            double after = com.rndmodgames.futtoboru.engine.finances.GatePrice.step(g, club, Match.LEAGUE_MATCH, dir,
                    today);
            if (after == before) {
                after = com.rndmodgames.futtoboru.engine.finances.GatePrice.step(g, club, Match.LEAGUE_MATCH, -dir,
                        today); // at the end of the list: the other way
            }
            if (after != before) {
                pulled("gate-price");
            }
        }
        if (roll("holiday-step")) {
            com.rndmodgames.futtoboru.engine.finances.GatePrice.setOccasionStep(club,
                    !com.rndmodgames.futtoboru.engine.finances.GatePrice.occasionStep(club));
            pulled("holiday-step");
        }
    }

    /** GateLeakCard: change the gatemen when the card allows it, else set a committee man to watch them (or not). */
    void gatemen(Club club, LocalDateTime now) {
        if (!roll("gatemen")) {
            return;
        }
        if (com.rndmodgames.futtoboru.engine.grounds.GateLeakage.changeWhyNot(club, now) == null
                && dice("gatemen-change").nextBoolean()
                && com.rndmodgames.futtoboru.engine.grounds.GateLeakage.change(club, now, app.random())) {
            pulled("gatemen");
            return;
        }
        com.rndmodgames.futtoboru.engine.grounds.GateLeakage.setWatched(club,
                !com.rndmodgames.futtoboru.engine.grounds.GateLeakage.watched(club));
        pulled("gatemen");
    }

    /**
     * CommitteeScreenTable's motions: in the close season a ground work (the cheapest the committee may vote, GRD-01a,
     * turnstiles included), else one of the money motions; only a motion its "why not" allows.
     */
    void motion(SaveGame g, Club club, LocalDateTime now) {
        if (!roll("motion")) {
            return;
        }
        List<String> kinds = new ArrayList<>();
        if (com.rndmodgames.futtoboru.engine.grounds.GroundWorks.closeSeason(now)) {
            List<String> ground = new ArrayList<>(com.rndmodgames.futtoboru.engine.grounds.GroundWorks.KINDS);
            ground.sort(java.util.Comparator.comparingInt(
                    k -> com.rndmodgames.futtoboru.engine.grounds.GroundWorks.of(k).costPence()));
            kinds.addAll(ground);
        }
        List<String> money = new ArrayList<>(com.rndmodgames.futtoboru.engine.committee.Motions.KINDS);
        java.util.Collections.rotate(money, dice("motion-kind").nextInt(money.size()));
        kinds.addAll(money);
        for (String kind : kinds) {
            if (com.rndmodgames.futtoboru.engine.committee.Motions.whyNot(g, club, kind, now) == null
                    && com.rndmodgames.futtoboru.engine.committee.Motions.put(g, club, kind, now, app.random()) != null) {
                pulled(com.rndmodgames.futtoboru.engine.grounds.GroundWorks.isKind(kind) ? "ground-works" : "motion");
                return;
            }
        }
    }

    /**
     * TrainingScreenTable: an open search is advertised; once in the close season the committee may give the trainer
     * notice (seeded), so the search, the advert and the applicants' letter come up at least sometimes.
     */
    void trainerPost(SaveGame g, Club club, LocalDateTime now) {
        if (!trainerNoticeTried && com.rndmodgames.futtoboru.engine.grounds.GroundWorks.closeSeason(now)) {
            trainerNoticeTried = true;
            if (dice("trainer-notice").nextDouble() < strategy.trainerNoticeChance
                    && com.rndmodgames.futtoboru.engine.jobs.TrainerHiring.dismiss(g, club, now) != null) {
                pulled("trainer");
            }
        }
        if (com.rndmodgames.futtoboru.engine.jobs.TrainerHiring.canAdvertise(g, club)
                && com.rndmodgames.futtoboru.engine.jobs.TrainerHiring.advertise(g, club, now)) {
            pulled("trainer");
        }
    }

    /** SecondElevenCard: pick Saturday's second eleven himself, or leave it to the committee again. */
    void secondEleven(Club club, LocalDate today) {
        if (!roll("second-eleven")) {
            return;
        }
        LocalDate saturday = today.with(java.time.temporal.TemporalAdjusters.nextOrSame(DayOfWeek.SATURDAY));
        if (club.getSecondSheet() == null) {
            if (com.rndmodgames.futtoboru.engine.team.SecondEleven.takeOver(club, saturday) != null) {
                pulled("second-eleven");
            }
        } else {
            com.rndmodgames.futtoboru.engine.team.SecondEleven.leaveToCommittee(club);
            pulled("second-eleven");
        }
    }

    /** TrialDayControl: a trial day for the man listed longest who may have one today. */
    void trialDay(SaveGame g, Club club, LocalDateTime now) {
        if (!roll("trial-day")) {
            return;
        }
        for (com.rndmodgames.futtoboru.data.recruitment.ShortlistEntry e
                : com.rndmodgames.futtoboru.engine.recruitment.Shortlists.listed(g, club)) {
            Player p = com.rndmodgames.futtoboru.engine.recruitment.Shortlists.man(g, e.getPlayer());
            if (p != null && com.rndmodgames.futtoboru.engine.recruitment.TrialDays.whyNot(g, club, p, now) == null) {
                if (com.rndmodgames.futtoboru.engine.recruitment.TrialDays.hold(g, club, p, now, app.random()) != null) {
                    pulled("trial-day");
                }
                return;
            }
        }
    }

    /** ShortlistScreenTable's watch trip: the first watcher sent to the newest man on the list, when the club can pay. */
    void watchTrip(SaveGame g, Club club, LocalDateTime now) {
        if (!roll("watch-trip")) {
            return;
        }
        List<com.rndmodgames.futtoboru.data.recruitment.ShortlistEntry> list =
                com.rndmodgames.futtoboru.engine.recruitment.Shortlists.listed(g, club);
        if (list.isEmpty()) {
            return;
        }
        Player p = com.rndmodgames.futtoboru.engine.recruitment.Shortlists.man(g, list.get(list.size() - 1).getPlayer());
        if (p == null || com.rndmodgames.futtoboru.engine.recruitment.WatchTrips.pending(g, club.getId(), p.getId()) != null
                || !com.rndmodgames.futtoboru.engine.recruitment.CandidateSources.canAfford(club,
                        com.rndmodgames.futtoboru.engine.recruitment.WatchTrips.farePence(g, club, p))) {
            return;
        }
        List<com.rndmodgames.futtoboru.engine.recruitment.Observers.Observer> watchers =
                com.rndmodgames.futtoboru.engine.recruitment.WatchTrips.watchers(g, club, app.random());
        if (!watchers.isEmpty() && com.rndmodgames.futtoboru.engine.recruitment.WatchTrips.send(g, club, p,
                watchers.get(0).key(), now, app.random()) != null) {
            pulled("watch-trip");
        }
    }

    /** PlayerDetailScreenTable's word with a man: praise or a warning (seeded) to a seeded man who may hear one. */
    void word(SaveGame g, Club club, LocalDateTime now) {
        if (!roll("word") || club.getPlayers().isEmpty()) {
            return;
        }
        RandomSource r = dice("word-man");
        List<Player> men = new ArrayList<>(club.getPlayers());
        Player man = men.get(r.nextInt(men.size()));
        String kind = r.nextBoolean() ? com.rndmodgames.futtoboru.engine.morale.Words.PRAISE
                : com.rndmodgames.futtoboru.engine.morale.Words.WARN;
        if (com.rndmodgames.futtoboru.engine.morale.Words.speak(g, club, man, kind, 0, now) == null) {
            pulled("word");
        }
    }

    /** PlayerDetailScreenTable's better terms: the first man of the standing side the button allows. */
    void betterTerms(SaveGame g, Club club, LocalDateTime now) {
        if (!roll("better-terms")) {
            return;
        }
        for (Long id : TeamSheets.standing(club).selectedIds()) {
            Player p = TeamSheets.squadById(club).get(id);
            if (p != null && com.rndmodgames.futtoboru.engine.recruitment.BetterTerms.whyNot(club, p, today()) == null) {
                com.rndmodgames.futtoboru.engine.recruitment.BetterTerms.raise(g, club, p, now);
                pulled("better-terms"); // raised or voted down: his choice was put
                return;
            }
        }
    }

    /** PlayerDetailScreenTable's paid terms for an amateur: the first of the standing side who may be asked. */
    void turnProfessional(SaveGame g, Club club, LocalDateTime now) {
        if (!roll("turn-professional")) {
            return;
        }
        for (Long id : TeamSheets.standing(club).selectedIds()) {
            Player p = TeamSheets.squadById(club).get(id);
            if (p != null && com.rndmodgames.futtoboru.engine.contracts.TurnProfessional.whyNot(g, club, p, today()) == null) {
                String kind = dice("turn-professional-kind").nextBoolean()
                        ? com.rndmodgames.futtoboru.engine.contracts.TurnProfessional.PROFESSIONAL
                        : com.rndmodgames.futtoboru.engine.contracts.TurnProfessional.SEMI_PROFESSIONAL;
                if (com.rndmodgames.futtoboru.engine.contracts.TurnProfessional.offer(g, club, p, kind, now,
                        app.random()) != null) {
                    pulled("turn-professional");
                }
                return;
            }
        }
    }

    /**
     * MatchPreviewScreenTable's opposition watch: for the next match within a week, the first watcher is sent once
     * (seeded) when the card allows it and the club can pay the fare.
     */
    void oppositionWatch(SaveGame g, Club club, LocalDateTime now) {
        List<Match> coming = com.rndmodgames.futtoboru.engine.matchday.OppositionWatch.comingMatches(club,
                today().plusDays(1), today().plusDays(14));
        if (coming.isEmpty()) {
            return;
        }
        Match ours = coming.get(0);
        // one seeded wish per match (not per day), tried each day until a match of theirs comes first
        if (ours.getId() == null || dice.fork("opposition-watch:" + ours.getId()).nextDouble() >= strategy.leverChance
                || com.rndmodgames.futtoboru.engine.matchday.OppositionWatch.tripFor(g, club.getId(), ours.getId()) != null
                || com.rndmodgames.futtoboru.engine.matchday.OppositionWatch.target(g, club, ours, today()) == null) {
            return;
        }
        var plan = com.rndmodgames.futtoboru.engine.matchday.OppositionWatch.plan(g, club, ours, now, app.random());
        if (plan.canSend() && com.rndmodgames.futtoboru.engine.recruitment.CandidateSources.canAfford(club, plan.fare())
                && com.rndmodgames.futtoboru.engine.matchday.OppositionWatch.send(g, club, ours,
                        plan.watchers().get(0).key(), now, app.random()) != null) {
            pulled("opposition-watch");
        }
    }

    /**
     * R-07, the Shortlist screen and its SigningForm. Each answer is read off the club's offers (the answer letter's
     * news): accepted, he is in the squad and registered by the rules (the sheet's Auto-pick leaves him out until
     * then); asked for more, the form's terms are his asking ones ({@code Signings.redraft}) and sent again, up to
     * {@link Strategy#maxOfferRounds}; refused or voted down, the Shortlist's Remove. A new offer (one open at a
     * time) goes to the man listed longest: a week apart while the squad is under its band's size, else every
     * {@link Strategy#signEveryDays} (a better man than the reserves, as a secretary hopes).
     */
    void sign(Club club) {
        SaveGame g = game();
        LocalDateTime now = g.getGameDate();
        Long clubId = club.getId();
        if (clubId == null) {
            return;
        }
        boolean waiting = false;
        for (com.rndmodgames.futtoboru.data.recruitment.Offer o : g.getOffers()) {
            if (!clubId.equals(o.getClub()) || o.getId() == null) {
                continue;
            }
            if (o.isOpen()) {
                waiting = true;
                continue;
            }
            if (!answeredOffers.add(o.getId())) {
                continue;
            }
            String st = o.getStatus();
            if (com.rndmodgames.futtoboru.data.recruitment.Offer.ACCEPTED.equals(st)) {
                actions.signed++;
                info("offer-answer"); // LP-02: his answer, read
            } else if (com.rndmodgames.futtoboru.data.recruitment.Offer.VOTED_DOWN.equals(st)) {
                actions.votedDown++;
                info("offer-answer"); // LP-02: his answer, read
            } else if (com.rndmodgames.futtoboru.data.recruitment.Offer.REFUSED.equals(st)) {
                actions.refusals++;
                info("offer-answer"); // LP-02: his answer, read
            }
        }
        for (com.rndmodgames.futtoboru.data.recruitment.Registration r : g.getRegistrations()) {
            if (clubId.equals(r.getClub()) && com.rndmodgames.futtoboru.data.recruitment.Registration.APPROVED.equals(r.getStatus()) && r.getPlayer() != null
                    && registeredMen.add(r.getPlayer())) {
                actions.registrations++;
                info("registration"); // LP-02: news, read
            }
        }
        if (waiting) {
            return; // one offer at a time: wait for his answer
        }
        com.rndmodgames.futtoboru.data.ContractBand band = ContractManager.bandOf(g, club,
                com.rndmodgames.futtoboru.engine.contracts.ContractCalendar.seasonOf(today()));
        boolean shortOfMen = club.getPlayers().size() < band.getSquadSize();
        boolean due = lastOfferDay == null
                || !today().isBefore(lastOfferDay.plusDays(shortOfMen ? 7 : strategy.signEveryDays));
        for (com.rndmodgames.futtoboru.data.recruitment.ShortlistEntry e : new ArrayList<>(com.rndmodgames.futtoboru.engine.recruitment.Shortlists.listed(g, club))) {
            Player p = com.rndmodgames.futtoboru.engine.recruitment.Shortlists.man(g, e.getPlayer());
            if (p == null || p.getPerson() == null) {
                continue;
            }
            com.rndmodgames.futtoboru.data.recruitment.Offer last = com.rndmodgames.futtoboru.engine.recruitment.Signings.lastOffer(g, clubId, p.getId());
            boolean asked = last != null && com.rndmodgames.futtoboru.data.recruitment.Offer.ASKED.equals(last.getStatus());
            if (last != null && (!asked || last.getRound() >= strategy.maxOfferRounds)) {
                com.rndmodgames.futtoboru.engine.recruitment.Shortlists.remove(g, club, p.getId()); // refused, voted down, or asking too often
                continue;
            }
            if (!asked && !due) {
                continue;
            }
            String result = com.rndmodgames.futtoboru.engine.recruitment.Signings.send(g, club, com.rndmodgames.futtoboru.engine.recruitment.Signings.redraft(g, club, p, last, now), now, app.random());
            if (com.rndmodgames.futtoboru.engine.recruitment.Signings.SENT.equals(result)) {
                actions.offersMade++;
                decide("offer");
                if (asked) {
                    actions.asksMet++;
                }
                lastOfferDay = today();
                return;
            }
            if (com.rndmodgames.futtoboru.engine.recruitment.Signings.VOTED_DOWN.equals(result)) {
                return; // counted with the answers, removed on the next look
            }
            com.rndmodgames.futtoboru.engine.recruitment.Shortlists.remove(g, club, p.getId()); // gone, too young, or no professionals yet
        }
    }

    /** R-07, the approach letter's buttons: a man in the standing side is countered once, any other is let go. */
    void answerApproach(SaveGame g, Message m) {
        Club club = g.getCurrentClub();
        com.rndmodgames.futtoboru.data.recruitment.Approach a = com.rndmodgames.futtoboru.engine.recruitment.Poaching.ofLetter(g, m.getId());
        if (club == null || a == null || !a.isOpen()) {
            return;
        }
        if (TeamSheets.standing(club).isSelected(a.getPlayer()) && a.getCounterPence() == null) {
            com.rndmodgames.futtoboru.engine.recruitment.Poaching.counter(g, a, a.getOfferedPence() + 2 * 12, g.getGameDate());
            actions.counters++;
            decide("approach");
        } else {
            com.rndmodgames.futtoboru.engine.recruitment.Poaching.letGo(a);
            actions.letGo++;
            decide("approach");
        }
    }

    /**
     * G-09, TrainingScreenTable: a sensible week of the day once (rest after Saturday, two walks, sprints, ball work,
     * as usual), and a week at a country inn before a cup tie the club can well afford.
     */
    void train(Club club) {
        com.rndmodgames.futtoboru.data.ClubTraining t = com.rndmodgames.futtoboru.engine.training.Training.of(club);
        if (!t.isChosen()) {
            com.rndmodgames.futtoboru.engine.training.Training.setPlan(club, strategy.training.days,
                    strategy.training.intensity);
            actions.trainingPlans++;
            decide("training");
        }
        if (!strategy.training.methods.isEmpty() && today().getDayOfWeek() == DayOfWeek.MONDAY) {
            int year = today().getYear();
            for (java.util.Map.Entry<String, String> e : com.rndmodgames.futtoboru.engine.training.TrainingMethods
                    .adviceFor(game(), club, year).entrySet()) {
                if (strategy.training.methods.contains(e.getKey())) {
                    com.rndmodgames.futtoboru.engine.training.TrainingMethods.set(club, e.getValue(), year);
                }
            }
        }
        com.rndmodgames.futtoboru.engine.training.Training.Booking got = null;
        Match tie = com.rndmodgames.futtoboru.engine.training.Training.bookableTie(club, today(), engine().trainingContext().rules());
        if (strategy.training.week != null && tie != null
                && com.rndmodgames.futtoboru.engine.training.Training.bookedFor(club, tie) == null
                && club.getClubBalance() != null && club.getClubBalance().compareTo(java.math.BigDecimal.valueOf(100)) > 0) {
            // TR-6b: the tier asked for, then a cheaper one when the house is full or the committee votes it down
            got = com.rndmodgames.futtoboru.engine.training.Training.bookSpecialWeek(game(), club, strategy.training.week,
                    game().getGameDate(), engine().trainingContext().rules());
            actions.bookTries.merge(got.name(), 1, Integer::sum);
            if (got == com.rndmodgames.futtoboru.engine.training.Training.Booking.BOOKED) {
                actions.weeksAway++;
                decide("training");
            }
        } else if (strategy.training.week != null && tie != null
                && com.rndmodgames.futtoboru.engine.training.Training.bookedFor(club, tie) == null) {
            actions.bookTries.merge("POOR", 1, Integer::sum);
        } else if (strategy.training.week != null && tie == null) {
            actions.bookTries.merge("NO_TIE", 1, Integer::sum);
        }
    }

    /** The Match Preview: the standing sheet checked as the editor shows it. */
    void prepareMatch() {
        Club club = game().getCurrentClub();
        if (club == null) {
            return;
        }
        actions.matchesPrepared++;
        pick(club);
        if (!strategy.levers) {
            return;
        }
        // LP-02: the preview's sheet is confirmed (a choice of eleven), and the dressing-room word is said
        pulled("match-sheet");
        for (Match m : club.getScheduledMatches()) {
            if (m.getMatchDateTime() == null || !m.getMatchDateTime().toLocalDate().equals(today())
                    || Boolean.TRUE.equals(m.getIsPlayed())
                    || com.rndmodgames.futtoboru.engine.morale.DressingRoomWord.wordOf(m, club) != null) {
                continue;
            }
            boolean home = club.getId().equals(m.getHomeClubId());
            RandomSource r = dice("dressing-room:" + m.getId());
            String kind = r.nextDouble() < strategy.leverChance
                    ? com.rndmodgames.futtoboru.engine.morale.DressingRoomWord.KINDS.get(
                            r.nextInt(com.rndmodgames.futtoboru.engine.morale.DressingRoomWord.KINDS.size()))
                    : com.rndmodgames.futtoboru.engine.morale.DressingRoomWord.aiChoice(club, home);
            if (com.rndmodgames.futtoboru.engine.morale.DressingRoomWord.choose(m, club, kind)) {
                pulled("dressing-room-word");
            }
        }
    }

    /** TeamSheetEditor: Auto-pick when a man on the sheet is out or a place is empty; a captain named. */
    void pick(Club club) {
        TeamSheet sheet = TeamSheets.standing(club);
        boolean unfit = false;
        for (Long id : sheet.selectedIds()) {
            Player p = TeamSheets.squadById(club).get(id);
            if (p == null || !TeamSheets.isAvailable(p)) {
                unfit = true;
            }
        }
        TeamSheets.Check check = TeamSheets.check(sheet, club);
        if (unfit || check.hasEmptyPlaces()) {
            TeamSheets.autoPick(club);
            sheet = TeamSheets.standing(club);
            actions.autoPicks++;
            decide("teamsheet");
            check = TeamSheets.check(sheet, club);
        }
        if (check.noCaptain() && !sheet.selectedIds().isEmpty()) {
            Long best = null;
            float lead = -1;
            for (Long id : sheet.selectedIds()) {
                Player p = TeamSheets.squadById(club).get(id);
                float l = p != null && p.getLeadership() != null ? p.getLeadership() : 0;
                if (l > lead) {
                    lead = l;
                    best = id;
                }
            }
            sheet.setCaptainId(best);
        }
    }

    /** Now and then the editor's man box: a fit bench man into a seeded place (he swaps if already on). */
    void tinker(Club club) {
        LocalDate today = today();
        if (lastTinker != null && today.isBefore(lastTinker.plusDays(30))) {
            return;
        }
        lastTinker = today;
        RandomSource r = dice("tinker");
        if (r.nextDouble() >= strategy.tinkerChance) {
            return;
        }
        TeamSheet sheet = TeamSheets.standing(club);
        List<Player> bench = new ArrayList<>();
        for (Player p : TeamSheets.available(club)) {
            if (!sheet.isSelected(p.getId())) {
                bench.add(p);
            }
        }
        if (bench.isEmpty()) {
            return;
        }
        sheet.setPlayerId(r.nextInt(com.rndmodgames.futtoboru.data.TeamShape.SLOTS),
                bench.get(r.nextInt(bench.size())).getId());
        actions.tinkers++;
    }

    /** RetainedListScreenTable: retain or release each man whose engagement ends, send the terms, raise a "no". */
    void retainedList(Club club) {
        ContractManager cm = engine().getContractManager();
        if (cm == null || !cm.isRetainedListOpen()) {
            return;
        }
        List<PlayerContract> ending = cm.endingContracts(club);
        if (ending.isEmpty()) {
            return;
        }
        // RET-02g: decide once with the screen's bulk press, "Follow the trainer" or "Follow the committee" (seeded)
        boolean undecided = false;
        for (PlayerContract c : ending) {
            undecided |= com.rndmodgames.futtoboru.engine.contracts.FollowAdvice.undecided(c);
        }
        if (undecided) {
            boolean trainer = dice("retained-voice").nextDouble() < strategy.followTrainerChance;
            com.rndmodgames.futtoboru.engine.contracts.FollowAdvice.Result result = cm.followAdvice(club, trainer);
            actions.retained += result.kept().size();
            actions.released += result.letGo().size();
            decide("retained-list");
        }
        // a refused offer: "Meet his terms" when he named a sum, else +2s; twice at most, then sent again
        for (PlayerContract c : ending) {
            if (c.getRetain() == PlayerContract.Retain.RETAINED && c.getAnswer() == PlayerContract.Answer.DECLINED
                    && c.getOffers() < 3) {
                if (cm.meetHisTerms(club, c) <= 0) {
                    cm.changeOfferedWage(club, c, 2);
                }
                actions.offersRaised++;
                decide("retained-list");
            }
        }
        actions.termsSent += cm.sendTerms(club);
    }

    /** FC-01a, the inbox's Accept / Decline of a fixture offer: seeded, three in four accepted (the arranger may still refuse). */
    void answerFixtureOffer(long matchId) {
        FriendlyArranger arranger = new FriendlyArranger(app);
        if (!arranger.isOpenInvitation(matchId)) {
            return;
        }
        SaveGame g = app.getCurrentGame();
        if (FixtureOffers.counterPending(g, matchId)) {
            return; // FC-01b: the counter is out; the answer comes tomorrow
        }
        // FC-01b: one offer in four is countered once (better terms, or the ground as visitors), seeded
        RandomSource counterDice = dice("fixture-counter:" + matchId);
        if (FixtureOffers.canCounter(g, matchId) && counterDice.nextDouble() < 0.25) {
            decide("fixture-counter");
            if (com.rndmodgames.futtoboru.tables.schedule.FixtureLetterActions.send(g, matchId,
                    counterDice.nextBoolean())
                    || com.rndmodgames.futtoboru.tables.schedule.FixtureLetterActions.send(g, matchId, false)) {
                return;
            }
        }
        decide("fixture-offer");
        arranger.answerInvitation(matchId, dice("fixture-offer:" + matchId).nextDouble() < 0.75);
    }

    /** ArrangeFriendlyTable: a free Saturday ahead and a seeded opponent the arranger allows. */
    void friendly(Club club) {
        LocalDate today = today();
        if (lastFriendlyTry != null && today.isBefore(lastFriendlyTry.plusDays(7))) {
            return;
        }
        lastFriendlyTry = today;
        LocalDate horizon = today.plusDays(strategy.friendlyGapDays);
        List<Match> all = new ArrayList<>(club.getScheduledMatches());
        all.addAll(club.getProposedMatches());
        for (Match m : all) {
            if (m.getMatchDateTime() != null && !m.getMatchDateTime().toLocalDate().isBefore(today)
                    && !m.getMatchDateTime().toLocalDate().isAfter(horizon)) {
                return; // a fixture soon: no friendly needed
            }
        }
        FriendlyArranger arranger = new FriendlyArranger(app);
        List<Club> opponents = arranger.possibleOpponents(club);
        if (opponents.isEmpty()) {
            return;
        }
        RandomSource r = dice("friendly");
        LocalDate day = today.plusDays(FriendlyArranger.MIN_NOTICE_DAYS);
        while (day.getDayOfWeek() != DayOfWeek.SATURDAY) {
            day = day.plusDays(1);
        }
        for (int tries = 0; tries < 4; tries++) {
            Club opponent = opponents.get(r.nextInt(opponents.size()));
            if (arranger.check(club, opponent, day) == FriendlyArranger.Reason.NONE) {
                if (arranger.propose(club, opponent, day, r.nextBoolean()) != null) {
                    actions.friendliesProposed++;
                    decide("friendly");
                }
                return;
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ job seeker

    /** JobBoardScreenTable's Apply for every open secretary's post; JobOfferScreenTable's Accept on the first offer. */
    void seekWork() {
        SaveGame g = game();
        Person owner = g.getOwner();
        actions.unemployedDays++;
        var jobs = app.getJobManager();
        if (jobs == null) {
            return;
        }
        for (JobOffer offer : new ArrayList<>(jobs.getPlayerOffers(owner))) {
            if (offer.getStatus() == OfferStatus.PENDING && jobs.acceptOffer(offer)) {
                actions.jobsAccepted++;
                decide("job");
                return;
            }
        }
        for (JobOpening job : new ArrayList<>(jobs.getAvailableJobs())) {
            if (job.getId() == null || appliedTo.contains(job.getId())
                    || !owner.getPrimaryProfession().getId().equals(job.getProfessionId())) {
                continue;
            }
            appliedTo.add(job.getId());
            JobApplication a = jobs.getApplicationFor(owner, job);
            if (a == null && jobs.applyForJob(owner, job) != null) {
                actions.applications++;
                decide("job");
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ saves

    /**
     * SaveGameDialog's Save into the slot "bot", then LoadGameDialog's Load of it. The game goes on from the
     * loaded copy, as it does for the player.
     */
    public Reload saveAndReload(String kind) {
        String before = com.rndmodgames.futtoboru.system.save.GameFingerprint.of(game()).toString();
        File file;
        if ("autosave".equals(kind)) {
            app.awaitAutosave();
            file = SaveLoadSystem.autosaveFile();
        } else {
            try {
                file = SaveLoadSystem.saveGame(game(), "bot");
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
            // SAVE-02: the save prunes the live game too (old letters, replays, thinned attribute snapshots), so the
            // game to compare the reload with is the one just saved
            before = com.rndmodgames.futtoboru.system.save.GameFingerprint.of(game()).toString();
        }
        app.awaitAutosave();
        LoadResult result = SaveLoadSystem.loadGame(file);
        if (!result.isLoaded()) {
            throw new AssertionError("seed " + seed + ", " + today() + ": the " + kind + " does not load: " + result);
        }
        app.startLoadedGame(result.getGame());
        String after = com.rndmodgames.futtoboru.system.save.GameFingerprint.of(game()).toString();
        if ("autosave".equals(kind)) {
            actions.autosaveReloads++;
        } else {
            actions.manualReloads++;
        }
        Reload r = new Reload(today(), kind, before, after);
        reloads.add(r);
        return r;
    }
}
