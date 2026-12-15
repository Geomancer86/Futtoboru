package com.rndmodgames.futtoboru.engine.temporal;

import com.rndmodgames.futtoboru.engine.messages.LetterTokens;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.DelegationPolicy;
import com.rndmodgames.futtoboru.data.FixtureOffer;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.engine.discipline.AllianceFines;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * Friendly matches (U-08). Friendlies filled most Saturdays of a club's year in 1888-89: the secretary wrote to
 * another club, which answered by letter.
 *
 * <ol>
 * <li>{@link #propose}: the manager picks an opponent, a day at least {@link #MIN_NOTICE_DAYS} ahead and the ground.
 * The match waits in the proposing club's proposed list.</li>
 * <li>{@link #answerProposals} (each day, from {@link MatchScheduler#checkClubProposedMatches}): the day after the
 * letter the other club accepts or declines with a reason, and the manager gets a letter in the inbox. An accepted
 * friendly goes to both clubs' scheduled lists and is played like any other match through
 * {@code MatchResultRecorder} (which leaves the league table alone). The home club sells the tickets
 * ({@link MatchScheduler#checkClubSheduledMatches}).</li>
 * <li>{@link #cancelClashes}: a friendly is called off when a league or cup match is fixed for one of its clubs on
 * the same day (cup ties and league fixtures come first).</li>
 * </ol>
 * The answer comes from {@code RandomSource.fork("friendly:<match id>")}, so the same seed gives the same answers.
 */
public class FriendlyArranger {

    /** Chance that a club with a free day accepts. */
    public static final double DEFAULT_ACCEPT_CHANCE = 0.8;
    /** The letter needs a day to arrive and a day to be answered. */
    public static final int MIN_NOTICE_DAYS = 2;
    /** AI friendlies are fixed on a Monday for the Saturday after next (placeholder, D30). */
    public static final int AI_NOTICE_DAYS = 12;
    /** Saturday afternoon kick-off. */
    public static final int KICK_OFF_HOUR = 15;

    public static final String MESSAGE_ACCEPTED = "FRIENDLY_ACCEPTED";
    public static final String MESSAGE_DECLINED = "FRIENDLY_DECLINED";
    public static final String MESSAGE_CANCELLED = "FRIENDLY_CANCELLED";
    /** G-13: an AI club invites the manager's club (actionData = match id); answered from the inbox. */
    public static final String MESSAGE_INVITATION = "FRIENDLY_INVITATION";
    public static final String MESSAGE_LAPSED = "FRIENDLY_LAPSED";

    /** Why a friendly cannot be proposed (shown on the arrange form) or was declined (sent by letter). */
    public enum Reason {
        NONE(null),
        NO_OPPONENT("friendly_error_opponent"),
        TOO_SOON("friendly_error_too_soon"),
        OWN_ENGAGED("friendly_reason_own_engaged"),
        PENDING("friendly_error_pending"),
        ENGAGED("friendly_reason_engaged"),
        TOO_LATE("friendly_reason_too_late"),
        NO_SIDE("friendly_reason_no_side"),
        TRAVEL("friendly_reason_travel"),
        GROUND_LET("friendly_reason_ground"),
        COMPETITION("friendly_reason_competition");

        /** Bundle key of the reason text. */
        public final String key;

        Reason(String key) {
            this.key = key;
        }
    }

    private final Futtoboru app;
    private final double acceptChance;

    public FriendlyArranger(Futtoboru app) {
        this(app, DEFAULT_ACCEPT_CHANCE);
    }

    /** {@code acceptChance} 1 or 0 lets tests fix the answer of a club with a free day. */
    public FriendlyArranger(Futtoboru app, double acceptChance) {
        this.app = app;
        this.acceptChance = acceptChance;
    }

    private SaveGame game() {
        return app.getCurrentGame();
    }

    /** Clubs that can play a friendly with {@code own}: a ground, eleven men and within reach ({@link FriendlyReach}), sorted by name. */
    public List<Club> possibleOpponents(Club own) {
        List<Club> clubs = new ArrayList<>();
        if (game() == null || own == null) {
            return clubs;
        }
        for (Club club : game().getAllClubs()) {
            if (club == null || club.getId() == null || club.getId().equals(own.getId())) {
                continue;
            }
            if (club.getStadium() == null || club.getStadium().getCapacity() == null
                    || club.getPlayers() == null || club.getPlayers().size() < 11) {
                continue;
            }
            if (!FriendlyReach.withinReach(own, club)) {
                continue; // FIX-ARG-MATCHDAY: no Saturday friendly across the ocean
            }
            clubs.add(club);
        }
        // SCO65-04: the manager's own country first, then the neighbours, each by name
        clubs.sort(Comparator.<Club, Boolean>comparing(c -> !FriendlyReach.sameCountry(own, c))
                .thenComparing(c -> c.getName() != null ? c.getName() : ""));
        return clubs;
    }

    /** {@link Reason#NONE} when {@code own} may invite {@code opponent} for {@code date}. */
    public Reason check(Club own, Club opponent, LocalDate date) {
        if (own == null || opponent == null || opponent.getId() == null || opponent.getId().equals(own.getId())) {
            return Reason.NO_OPPONENT;
        }
        if (!FriendlyReach.withinReach(own, opponent)) {
            return Reason.TRAVEL; // FIX-ARG-MATCHDAY
        }
        LocalDate today = game().getGameDate().toLocalDate();
        if (date == null || date.isBefore(today.plusDays(MIN_NOTICE_DAYS))) {
            return Reason.TOO_SOON;
        }
        if (ownEngaged(own, date, null)) {
            return Reason.OWN_ENGAGED;
        }
        for (Match proposed : own.getProposedMatches()) {
            if (proposed != null && sameDay(proposed, date)) {
                return Reason.PENDING;
            }
        }
        return Reason.NONE;
    }

    /**
     * E-05: the same invitation as a lamp-lit exhibition night: the host's friendly at 19:30 under {@code kind}, with
     * the visitors' guarantee raised. Refused (null) unless {@link ExhibitionArranger#check} lets the night through
     * as well as {@link #check}; the failure is drawn and the deposit booked when the offer is accepted.
     */
    public Match propose(Club own, Club opponent, LocalDate date, boolean atHome, ExhibitionKinds.Kind kind) {
        GameData data = DatabaseLoader.getInstance().getGameData();
        ExhibitionArranger.Refusal no = ExhibitionArranger.check(game(), data, own, opponent, date, kind, atHome);
        if (no != ExhibitionArranger.Refusal.NONE) {
            Log.info(Log.ENGINE_SCHEDULING, "FriendlyArranger", "Exhibition not proposed: " + no);
            return null;
        }
        Match match = propose(own, opponent, date, atHome);
        if (match != null) {
            ExhibitionArranger.attach(match, kind, data.exhibitions().rules());
            com.rndmodgames.futtoboru.engine.finances.GateBook.fix(game(), match); // FC-01c: with the exhibition's gate
        }
        return match;
    }

    /**
     * GALA-01: the same invitation as a daytime gala: the host's friendly carrying {@code kind}. Refused (null) unless
     * {@link GalaArranger#check} lets the day through as well as {@link #check}; the cost is booked when the offer
     * is accepted.
     */
    public Match propose(Club own, Club opponent, LocalDate date, boolean atHome, GalaKinds.Kind kind) {
        GameData data = DatabaseLoader.getInstance().getGameData();
        GalaArranger.Refusal no = GalaArranger.check(game(), data, own, date, kind, atHome);
        if (no != GalaArranger.Refusal.NONE) {
            Log.info(Log.ENGINE_SCHEDULING, "FriendlyArranger", "Gala not proposed: " + no);
            return null;
        }
        Match match = propose(own, opponent, date, atHome);
        if (match != null) {
            GalaArranger.attach(match, kind);
            match.setExpectedGate(null);
            com.rndmodgames.futtoboru.engine.finances.GateBook.fix(game(), match); // with the gala's crowd
        }
        return match;
    }

    /**
     * Sends the invitation: a friendly in {@code own}'s proposed list, answered the next day.
     *
     * @return the proposed match, or null when {@link #check} refuses it
     */
    public Match propose(Club own, Club opponent, LocalDate date, boolean atHome) {
        return propose(own, opponent, date, atHome, (java.time.LocalTime) null);
    }

    /**
     * POL-KICKOFF-LIGHT: the same invitation at the kick-off the secretary picked ({@code kickOff}, one of
     * {@link com.rndmodgames.futtoboru.engine.grounds.KickOffLight#CHOICES}); null or a lit weekday evening: the
     * usual one.
     */
    public Match propose(Club own, Club opponent, LocalDate date, boolean atHome, java.time.LocalTime kickOff) {
        Reason reason = check(own, opponent, date);
        if (reason != Reason.NONE) {
            Log.info(Log.ENGINE_SCHEDULING, "FriendlyArranger", "Friendly not proposed: " + reason);
            return null;
        }
        Match match = new Match();
        match.setId(game().getIdAllocator().nextId());
        match.setMatchType(Match.FRIENDLY_MATCH);
        match.setHomeClubId(atHome ? own.getId() : opponent.getId());
        match.setAwayClubId(atHome ? opponent.getId() : own.getId());
        match.setProposeDateTime(game().getGameDate());
        match.setMatchDateTime(com.rndmodgames.futtoboru.engine.grounds.Floodlights.kickOff(atHome ? own : opponent,
                date)); // ECO-14: a lit ground's weekday friendly is an evening match
        if (kickOff != null && com.rndmodgames.futtoboru.engine.grounds.KickOffLight.settable(atHome ? own : opponent,
                date)) {
            match.setMatchDateTime(date.atTime(kickOff)); // POL-KICKOFF-LIGHT: the secretary's time
        }
        match.setIsProposed(true);
        match.setIsAccepted(false);
        // FC-01b: the manager's own offers carry terms too, from the visitors' figures (stream apart)
        match.setFriendlyTerms(FixtureOffers.termsFor(game(), atHome ? opponent : own, atHome ? own : opponent, date,
                Futtoboru.randomOf(app).fork(FixtureOffers.streamName(own, date))));
        com.rndmodgames.futtoboru.engine.finances.GateBook.fix(game(), match); // FC-01c
        own.getProposedMatches().add(match);
        Log.info(Log.ENGINE_SCHEDULING, "FriendlyArranger", own.getName() + " invite " + opponent.getName()
                + " to a friendly on " + date + (atHome ? " at home" : " away"));
        return match;
    }

    /** G-13: an invitation from an AI club to the manager's club waits for the manager's answer. */
    private boolean awaitsManager(Club proposer, Club opponent) {
        Club current = game().getCurrentClub();
        return current != null && current.getId() != null && opponent != null
                && current.getId().equals(opponent.getId()) && !current.getId().equals(proposer.getId());
    }

    /** G-13: true while the invitation {@code matchId} to the manager's club can still be answered. */
    public boolean isOpenInvitation(Long matchId) {
        return matchId != null && proposerOf(matchId) != null;
    }

    private Club proposerOf(Long matchId) {
        if (game() == null || matchId == null) {
            return null;
        }
        for (Club club : game().getAllClubs()) {
            if (club == null || club.getProposedMatches() == null) {
                continue;
            }
            for (Match m : club.getProposedMatches()) {
                if (m != null && matchId.equals(m.getId())) {
                    return club;
                }
            }
        }
        return null;
    }

    /**
     * G-13: the manager answers an AI club's invitation from the inbox. Accepting fixes the friendly (through the
     * same scheduled lists as any friendly) unless one of the clubs now has a match that day or the day has come;
     * declining just drops it.
     *
     * @return {@link Reason#NONE} when the answer was taken (accepted and fixed, or declined); otherwise why the
     *         friendly could not be fixed ({@link Reason#TOO_LATE} also when the invitation is no longer open)
     */
    public Reason answerInvitation(Long matchId, boolean accept) {
        Club proposer = proposerOf(matchId);
        Club manager = game() != null ? game().getCurrentClub() : null;
        if (proposer == null || manager == null) {
            return Reason.TOO_LATE;
        }
        Match match = null;
        for (Match m : proposer.getProposedMatches()) {
            if (m != null && matchId.equals(m.getId())) {
                match = m;
            }
        }
        return settle(game(), proposer, manager, match, accept);
    }

    /**
     * DELEG-01: the manager's answer to a friendly invitation without the {@link Futtoboru} app, so a delegate's
     * chooser ({@code engine/inbox/InboxDelegate}) can apply the same answer the inbox button does. The manager is
     * {@code game.getCurrentClub()} (the invitation is in his inbox); the proposer and match are found by id.
     *
     * @return {@link Reason#NONE} when the answer was taken, else why the friendly could not be fixed
     */
    public static Reason answerInvitation(SaveGame game, Long matchId, boolean accept) {
        return answerInvitation(game, game != null ? game.getCurrentClub() : null, matchId, accept);
    }

    /**
     * DELEG-02: the same, for a named invited club rather than always the player's. So a delegate's chooser can settle
     * an invitation for the club it belongs to — the player's inbox or an AI club's desk alike (D31, one path). The
     * proposer and match are found by id; {@code manager} is the invited club that is answering.
     *
     * @return {@link Reason#NONE} when the answer was taken, else why the friendly could not be fixed
     */
    public static Reason answerInvitation(SaveGame game, Club manager, Long matchId, boolean accept) {
        if (game == null || manager == null || matchId == null || game.getAllClubs() == null) {
            return Reason.TOO_LATE;
        }
        Club proposer = null;
        Match match = null;
        for (Club club : game.getAllClubs()) {
            if (club == null || club.getProposedMatches() == null) {
                continue;
            }
            for (Match m : club.getProposedMatches()) {
                if (m != null && matchId.equals(m.getId())) {
                    proposer = club;
                    match = m;
                }
            }
        }
        if (proposer == null) {
            return Reason.TOO_LATE;
        }
        return settle(game, proposer, manager, match, accept);
    }

    /**
     * FC-01a: the one answer to an offer, for the manager (from the inbox) and for an AI club alike (D31): the match
     * leaves the proposer's list; accepted it goes to both scheduled lists unless a match or the day got in the way.
     */
    static Reason settle(SaveGame g, Club proposer, Club manager, Match match, boolean accept) {
        proposer.getProposedMatches().remove(match);
        match.setIsProposed(false);
        if (!accept) {
            Log.info(Log.ENGINE_SCHEDULING, "FriendlyArranger", manager.getName() + " decline the invitation of "
                    + proposer.getName() + " for " + match.getMatchDateTime());
            FixtureOffers.close(g, match.getId(), FixtureOffer.DECLINED);
            return Reason.NONE;
        }
        LocalDate today = g.getGameDate().toLocalDate();
        LocalDate day = match.getMatchDateTime() != null ? match.getMatchDateTime().toLocalDate() : null;
        Reason reason = Reason.NONE;
        if (day == null || !day.isAfter(today)) {
            reason = Reason.TOO_LATE;
        } else if (hasMatchOn(manager, day, match)) {
            reason = Reason.OWN_ENGAGED;
        } else if (hasMatchOn(proposer, day, match)) {
            reason = Reason.ENGAGED;
        }
        if (reason != Reason.NONE) {
            FixtureOffers.close(g, match.getId(), FixtureOffer.LAPSED);
            return reason;
        }
        match.setIsAccepted(true);
        com.rndmodgames.futtoboru.engine.finances.GateBook.fix(g, match); // FC-01c: kept if the offer fixed it
        ExhibitionArranger.onAccepted(g, DatabaseLoader.getInstance().getGameData(), match); // E-05
        GalaArranger.onAccepted(g, DatabaseLoader.getInstance().getGameData(), match); // GALA-01
        proposer.getScheduledMatches().add(match);
        manager.getScheduledMatches().add(match);
        FixtureOffers.close(g, match.getId(), FixtureOffer.ACCEPTED);
        Log.info(Log.ENGINE_SCHEDULING, "FriendlyArranger", manager.getName() + " accept the invitation of "
                + proposer.getName() + " for " + day);
        return Reason.NONE;
    }

    /** G-13: the letter inviting the manager's club ({@code to}) to a friendly with {@code from}. */
    private void invitationLetter(Match match, Club from, Club to) {
        MessageManager messages = app.getGameEngine() != null ? app.getGameEngine().getMessageManager() : null;
        if (messages == null) {
            return;
        }
        String date = formatDate(match.getMatchDateTime());
        boolean away = !to.getId().equals(match.getHomeClubId());
        String ground = LanguageModLoader.getValue(away ? "friendly_letter_away" : "friendly_letter_home");
        Message message = new Message();
        message.setCategory(MessageCategory.MATCH);
        message.setMessageType(MESSAGE_INVITATION);
        message.setPriority(MessagePriority.NORMAL);
        message.setActionData(match.getId());
        message.setTitle(fill(LanguageModLoader.getValue("fixture_offer_title"), from.getName(), date));
        LocalDate answerBy = com.rndmodgames.futtoboru.engine.messages.ReplyMarks
                .invitationReplyBy(match.getMatchDateTime());
        LetterTokens.set(message, fill(LanguageModLoader.getValue("fixture_offer_body"), LetterTokens.club(from), date,
                ground, FixtureOffers.describe(match.getFriendlyTerms()),
                answerBy != null ? formatDate(answerBy.atStartOfDay()) : "")
                + ExhibitionLetters.offerLine(DatabaseLoader.getInstance().getGameData(), match, from) // E-05 S11
                + GalaArranger.offerLine(DatabaseLoader.getInstance().getGameData(), match, from) // GALA-01
                + com.rndmodgames.futtoboru.engine.grounds.KickOffLight.letterLine( // POL-KICKOFF-LIGHT
                        com.rndmodgames.futtoboru.engine.grounds.KickOffLight.of(FixtureOffers.atmosphere(), game(),
                                match), match.getMatchDateTime())
                + com.rndmodgames.futtoboru.engine.finances.GateBook.expectedLine(match) // FC-01c
                + FixtureOffers.guaranteeNote(game(), match, away ? to : from)); // SEEN-M1
        message.setIsRead(false);
        message.setIsDeleted(false);
        com.rndmodgames.futtoboru.engine.messages.ReplyMarks.mark(message,
                com.rndmodgames.futtoboru.engine.messages.ReplyMarks.invitationReplyBy(match.getMatchDateTime())); // BUG-01
        messages.deliverMessage(message);
    }

    /**
     * The other club answers each invitation of {@code club} posted before today.
     *
     * @return the answers by match id ({@link Reason#NONE} = accepted), in the order of the proposals
     */
    public Map<Long, Reason> answerProposals(Club club) {
        Map<Long, Reason> answers = new LinkedHashMap<>();
        if (club == null || club.getProposedMatches() == null || club.getProposedMatches().isEmpty()) {
            return answers;
        }
        LocalDate today = game().getGameDate().toLocalDate();
        for (Match match : new ArrayList<>(club.getProposedMatches())) {
            if (match == null) {
                club.getProposedMatches().remove(match);
                continue;
            }
            if (match.getProposeDateTime() != null && !match.getProposeDateTime().toLocalDate().isBefore(today)) {
                continue; // the letter is still in the post
            }
            Club opponent = game().getClubById(otherClubId(match, club));
            if (opponent != null && awaitsManager(club, opponent)) {
                // FC-01b: the counter sent yesterday is answered today, by the same rule for any club
                if (FixtureOffers.counterDue(game(), match.getId(), today)) {
                    String refusal = FixtureOffers.resolveCounter(game(), Futtoboru.randomOf(app), match);
                    if (refusal == null) {
                        Reason fixed = settle(game(), club, opponent, match, true);
                        answers.put(match.getId(), fixed);
                        counterLetter(opponent, club, match, fixed == Reason.NONE ? null : fixed.key,
                                fixed == Reason.NONE);
                        continue;
                    }
                    counterLetter(opponent, club, match, refusal, false);
                }
                // G-13: the manager answers from the inbox; still unanswered two days before the match, it lapses
                LocalDate day = match.getMatchDateTime() != null ? match.getMatchDateTime().toLocalDate() : null;
                if (day != null && day.isAfter(today.plusDays(MIN_NOTICE_DAYS))) {
                    continue;
                }
                club.getProposedMatches().remove(match);
                match.setIsProposed(false);
                FixtureOffers.close(game(), match.getId(), FixtureOffer.LAPSED);
                answers.put(match.getId(), Reason.TOO_LATE);
                letter(opponent, MESSAGE_LAPSED, "friendly_lapsed_title", "friendly_lapsed_body", match, club, null);
                continue;
            }
            club.getProposedMatches().remove(match);
            if (opponent == null) {
                Log.warn(Log.ENGINE_SCHEDULING, "FriendlyArranger: dropping friendly " + match.getId()
                        + ", opponent not found");
                FixtureOffers.close(game(), match.getId(), FixtureOffer.LAPSED);
                continue;
            }
            Reason reason = decide(match, club, opponent, today);
            answers.put(match.getId(), reason);
            // INV-01: an offer on record (an AI club's to the manager's club, answered here when he has left it)
            // is closed like any other, never left open
            FixtureOffers.close(game(), match.getId(),
                    reason == Reason.NONE ? FixtureOffer.ACCEPTED : FixtureOffer.DECLINED);
            if (reason == Reason.NONE) {
                match.setIsProposed(false);
                match.setIsAccepted(true);
                ExhibitionArranger.onAccepted(game(), DatabaseLoader.getInstance().getGameData(), match); // E-05
                GalaArranger.onAccepted(game(), DatabaseLoader.getInstance().getGameData(), match); // GALA-01
                club.getScheduledMatches().add(match);
                opponent.getScheduledMatches().add(match);
                Log.info(Log.ENGINE_SCHEDULING, "FriendlyArranger", opponent.getName() + " accept the friendly on "
                        + match.getMatchDateTime().toLocalDate());
                letter(club, MESSAGE_ACCEPTED, "friendly_accepted_title", "friendly_accepted_body", match, opponent,
                        null);
                if (app.getGameEngine() != null) { // E-05 S11
                    ExhibitionLetters.accepted(game(), DatabaseLoader.getInstance().getGameData(),
                            app.getGameEngine().getMessageManager(), match, opponent);
                }
            } else {
                match.setIsProposed(false);
                Log.info(Log.ENGINE_SCHEDULING, "FriendlyArranger", opponent.getName() + " decline the friendly on "
                        + match.getMatchDateTime().toLocalDate() + ": " + reason);
                letter(club, MESSAGE_DECLINED, "friendly_declined_title", "friendly_declined_body", match, opponent,
                        reason);
                if (app.getGameEngine() != null) { // E-05 S11
                    ExhibitionLetters.declined(game(), DatabaseLoader.getInstance().getGameData(),
                            app.getGameEngine().getMessageManager(), match, opponent);
                }
            }
        }
        return answers;
    }

    /**
     * AI friendlies (D31, G-12a): every Monday of the playing season (September to April) the AI clubs fix their
     * friendlies for the Saturday after next, the way the secretaries wrote to each other. Each club free that day
     * (no match, no possible cup tie, no invitation out) seeks one with its standing's chance (economy.json
     * {@code friendlyChance}); the seekers, in a seeded order ({@code fork("ai-friendlies:<day>")}), pair off, a club
     * preferring one of its own country; a coin decides the ground. The player's club is never paired: its
     * friendlies are his to arrange. A match fixed later for that day calls the friendly off ({@link #cancelClashes}).
     *
     * @return the friendlies fixed today
     */
    public List<Match> arrangeAiFriendlies() {
        List<Match> fixed = new ArrayList<>();
        SaveGame g = game();
        if (g == null || g.getGameDate() == null) {
            return fixed;
        }
        LocalDate today = g.getGameDate().toLocalDate();
        if (today.getDayOfWeek() != java.time.DayOfWeek.MONDAY) {
            return fixed;
        }
        LocalDate day = today.plusDays(AI_NOTICE_DAYS);
        boolean careerClose = com.rndmodgames.futtoboru.engine.contracts.ContractCalendar.isCloseSeason(day);
        Club player = g.getCurrentClub();
        // DELEG-EXT (playtest 2026-12-03): when the player hands friendlies to the committee, his club seeks a friendly
        // into its fixture gaps on the same path the AI clubs do (settled at once, no inbox), instead of being invited
        boolean playerDelegates = player != null && friendliesDelegated(g, player);
        RandomSource random = Futtoboru.randomOf(app).fork("ai-friendlies:" + day);
        List<Club> seekers = new ArrayList<>();
        for (Club club : com.rndmodgames.futtoboru.engine.contracts.ContractManager.uniqueClubs(g)) {
            if (club.getId() == null || FriendlyReach.isFiller(club) // FIX-L4-MISC: real clubs only
                    || com.rndmodgames.futtoboru.engine.contracts.ContractCalendar.isCloseSeason(club, day) // REV3-03: its own country's
                    || (player != null && club.getId().equals(player.getId()) && !playerDelegates)
                    || club.getStadium() == null || club.getStadium().getCapacity() == null
                    || club.getPlayers() == null || club.getPlayers().size() < 11
                    || hasMatchOn(club, day, null) || hasProposalOn(club, day)) {
                continue;
            }
            double chance = seekChance(g, club, day);
            if (random.nextDouble() < chance) {
                seekers.add(club);
            }
        }
        if (careerClose && seekers.isEmpty()) {
            return fixed;
        }
        java.util.Collections.shuffle(seekers, random.asRandom());
        if (!playerDelegates) {
            invitePlayer(player, seekers, day, Futtoboru.randomOf(app).fork("ai-invitations:" + day));
        } else {
            arrangeByMotive(g, player, seekers, day, fixed);
        }
        while (seekers.size() >= 2) {
            Club own = seekers.remove(0);
            // a club of its own country first, else the first within reach (FIX-ARG-MATCHDAY); none: it sits out
            int pick = -1;
            for (int i = 0; i < seekers.size(); i++) {
                if (FriendlyReach.sameCountry(own, seekers.get(i))
                        && !FriendlyReach.metRecently(own, seekers.get(i), day)) { // ARG68-16
                    pick = i;
                    break;
                }
            }
            for (int i = 0; pick < 0 && i < seekers.size(); i++) {
                if (FriendlyReach.pairingAllowed(own, seekers.get(i), day)) {
                    pick = i; // SCO65-04: the neighbour country's side only as an occasional visit
                }
            }
            if (pick < 0) {
                continue;
            }
            Club opponent = seekers.remove(pick);
            boolean atHome = random.nextBoolean();
            atHome = visitToTheInterior(own, opponent, atHome); // ARG67R-01: a Buenos Aires club's visit
            // E-05 S9 (D31): the host may hold the friendly under lamps; the roll is on its own fork
            Club host = atHome ? own : opponent;
            Club visitor = atHome ? opponent : own;
            ExhibitionArranger.AiNight night = ExhibitionArranger.aiRoll(g,
                    DatabaseLoader.getInstance().getGameData(), Futtoboru.randomOf(app), host, visitor, day);
            // FC-01a (D31): AI clubs write and answer through the same offer functions as the manager's club
            // GALA-01 (D31): or as a daytime gala on its own fork (no draw at all while the chance is 0)
            GalaKinds.Kind gala = night != null ? null
                    : GalaArranger.aiRoll(g, DatabaseLoader.getInstance().getGameData(), Futtoboru.randomOf(app), host,
                            day);
            Match match = FixtureOffers.send(g, Futtoboru.randomOf(app), own, opponent,
                    night != null ? night.date() : day, atHome);
            if (gala != null) {
                GalaArranger.attach(match, gala);
                match.setExpectedGate(null);
                com.rndmodgames.futtoboru.engine.finances.GateBook.fix(g, match); // with the gala's crowd
            }
            if (night != null) {
                ExhibitionArranger.attach(match, night.kind(),
                        DatabaseLoader.getInstance().getGameData().exhibitions().rules());
                com.rndmodgames.futtoboru.engine.finances.GateBook.fix(g, match); // FC-01c: with the lamps' gate
            }
            boolean accepts = FixtureOffers.aiAccepts(opponent, match);
            if (accepts) {
                FixtureOffers.aiCounters(g, Futtoboru.randomOf(app), match); // FC-01b
            }
            settle(g, own, opponent, match, accepts);
            if (Boolean.TRUE.equals(match.getIsAccepted())) {
                fixed.add(match);
            }
        }
        if (!fixed.isEmpty()) {
            Log.info(Log.ENGINE_SCHEDULING, "FriendlyArranger", fixed.size() + " AI friendlies fixed for " + day);
        }
        return fixed;
    }

    /** ARG67R-01: a club with no match within this many days of the day is "idle" (placeholder, D30). */
    public static final int IDLE_DAYS = 6;

    /**
     * ARG67R-01 (D31, player's committee and AI clubs alike): the chance a club seeks a friendly on {@code day}: its
     * standing's {@code friendlyChance}, raised to {@code idleFriendlyChance} (economy.json, dated data; 0 = off) when
     * the club has no match within {@link #IDLE_DAYS} of the day, so an interior league's club with a fixture every
     * fortnight fills its empty weeks with the visits real interior clubs had.
     */
    static double seekChance(SaveGame g, Club club, LocalDate day) {
        com.rndmodgames.futtoboru.data.ClubEconomy economy = com.rndmodgames.futtoboru.engine.finances.ClubEconomies
                .of(g, club, day);
        double chance = economy.getFriendlyChance();
        double idle = economy.getIdleFriendlyChance();
        if (idle > chance && isIdle(club, day)) {
            return idle;
        }
        return chance;
    }

    /** True when {@code club} has no unplayed match within {@link #IDLE_DAYS} of {@code day} */
    static boolean isIdle(Club club, LocalDate day) {
        for (int d = -IDLE_DAYS; d <= IDLE_DAYS; d++) {
            if (d != 0 && hasMatchOn(club, day.plusDays(d), null)) {
                return false;
            }
        }
        return true;
    }

    /**
     * ARG67R-01: when one club plays in a regional pyramid (an interior league) and the other does not (a metropolitan
     * club), the interior club hosts: the visit of a Buenos Aires side is the draw. Otherwise the coin stands.
     */
    private static boolean visitToTheInterior(Club first, Club second, boolean coin) {
        boolean a = FriendlyReach.regionOf(first) != null;
        boolean b = FriendlyReach.regionOf(second) != null;
        return a == b ? coin : a;
    }

    /**
     * FRIENDLY-MOTIVE: when the player has handed his friendlies to the committee and set a motive, it picks his
     * opponent from the day's seekers to best serve that aim ({@link FriendlyMotive}) instead of the generic pairing,
     * and writes a one-line reason naming the motive on the fixture. The player and the chosen opponent leave the
     * seekers so the AI clubs pair among the rest. Nothing happens when no motive is set (default arranging) or the
     * player is not seeking a friendly that day. A dedicated stream ({@code friendly-motive:<day>}) draws the ground, so
     * the AI pairings that follow are unchanged. On the same offer path as any club (D31): send, counter, settle.
     */
    private void arrangeByMotive(SaveGame g, Club player, List<Club> seekers, LocalDate day, List<Match> fixed) {
        if (player == null) {
            return;
        }
        FriendlyMotive.Motive motive = FriendlyMotive.motiveOf(player);
        if (motive == null || !seekers.remove(player)) {
            return;
        }
        List<Club> reachable = new ArrayList<>();
        for (Club c : seekers) {
            if (FriendlyReach.withinReach(player, c)) {
                reachable.add(c); // FIX-ARG-MATCHDAY
            }
        }
        Club opponent = FriendlyMotive.bestOpponent(g, player, reachable, day, motive);
        if (opponent == null) {
            return;
        }
        seekers.remove(opponent);
        RandomSource motiveRandom = Futtoboru.randomOf(app).fork("friendly-motive:" + day);
        boolean atHome = FriendlyMotive.prefersHome(motive) || motiveRandom.nextBoolean();
        Match match = FixtureOffers.send(g, Futtoboru.randomOf(app), player, opponent, day, atHome);
        match.setMotiveWhyKey(FriendlyMotive.whyKey(motive));
        boolean accepts = FixtureOffers.aiAccepts(opponent, match);
        if (accepts) {
            FixtureOffers.aiCounters(g, Futtoboru.randomOf(app), match); // FC-01b
        }
        settle(g, player, opponent, match, accepts);
        if (Boolean.TRUE.equals(match.getIsAccepted())) {
            fixed.add(match);
        }
        Log.info(Log.ENGINE_SCHEDULING, "FriendlyArranger", player.getName() + " arrange a friendly with "
                + opponent.getName() + " on " + day + " (motive " + motive + ")");
    }

    /** FS-01c: practice matches a club gets before its first League match, at least and at most (placeholder, D30). */
    public static final int PRACTICE_MIN = 2;
    public static final int PRACTICE_MAX = 4;

    /**
     * FS-01c (D31): the dated practice matches before the first League match, for every club through this one
     * function (the player's too). Candidate days are the Saturdays strictly between {@code today + 1} and the first
     * match (Wednesdays are added when there are fewer than three), thinned evenly to {@link #PRACTICE_MAX}. Each
     * club wants {@link #PRACTICE_MIN} to {@link #PRACTICE_MAX} matches; each day the clubs short of matches pair
     * off in a seeded order, a pair not meeting twice when it can be helped, a coin deciding the ground. A club
     * never gets two matches on a day nor a day it already has a match.
     *
     * @return the matches fixed (in both clubs' scheduled lists, accepted)
     */
    public static List<Match> arrangePractice(SaveGame g, RandomSource random, LocalDate today,
            LocalDateTime firstMatch) {
        List<Match> fixed = new ArrayList<>();
        if (g == null || random == null || today == null || firstMatch == null) {
            return fixed;
        }
        List<LocalDate> days = new ArrayList<>();
        for (java.time.DayOfWeek dow : new java.time.DayOfWeek[] { java.time.DayOfWeek.SATURDAY,
                java.time.DayOfWeek.WEDNESDAY }) {
            for (LocalDate d = today.plusDays(2); d.isBefore(firstMatch.toLocalDate()); d = d.plusDays(1)) {
                if (d.getDayOfWeek() == dow) {
                    days.add(d);
                }
            }
            if (days.size() >= 3) {
                break;
            }
        }
        java.util.Collections.sort(days);
        List<LocalDate> chosen = new ArrayList<>();
        if (days.size() <= PRACTICE_MAX) {
            chosen.addAll(days);
        } else {
            for (int i = 0; i < PRACTICE_MAX; i++) {
                chosen.add(days.get(i * (days.size() - 1) / (PRACTICE_MAX - 1)));
            }
        }
        List<Club> clubs = new ArrayList<>();
        Map<Club, Integer> target = new java.util.IdentityHashMap<>();
        Map<Club, Integer> count = new java.util.IdentityHashMap<>();
        for (Club club : com.rndmodgames.futtoboru.engine.contracts.ContractManager.uniqueClubs(g)) {
            if (club.getId() != null && !club.isPlaceholderEntrant() && club.getStadium() != null
                    && club.getStadium().getCapacity() != null
                    && club.getPlayers() != null && club.getPlayers().size() >= 11) {
                clubs.add(club);
                target.put(club, random.nextInt(PRACTICE_MIN, PRACTICE_MAX + 1));
                count.put(club, 0);
            }
        }
        java.util.Set<String> met = new java.util.HashSet<>();
        for (LocalDate day : chosen) {
            RandomSource dayRandom = random.fork("day:" + day);
            List<Club> free = new ArrayList<>();
            for (Club club : clubs) {
                if (count.get(club) < target.get(club) && !hasMatchOn(club, day, null)) {
                    free.add(club);
                }
            }
            java.util.Collections.shuffle(free, dayRandom.asRandom());
            free.sort(Comparator.comparingInt(count::get)); // stable: the clubs with fewest matches pair first
            if (free.size() % 2 == 1) {
                free.remove(free.size() - 1); // the club with most matches sits out
            }
            while (free.size() >= 2) {
                Club own = free.remove(0);
                // FIX-ARG-MATCHDAY: a club within reach, one not met yet when it can be helped; none: it sits out
                int pick = -1;
                for (int i = 0; i < free.size(); i++) {
                    if (FriendlyReach.withinReach(own, free.get(i))) {
                        if (pick < 0) {
                            pick = i;
                        }
                        if (!met.contains(own.getId() + "|" + free.get(i).getId())) {
                            pick = i;
                            break;
                        }
                    }
                }
                if (pick < 0) {
                    continue;
                }
                Club opponent = free.remove(pick);
                met.add(own.getId() + "|" + opponent.getId());
                met.add(opponent.getId() + "|" + own.getId());
                boolean atHome = dayRandom.nextBoolean();
                Match match = new Match();
                match.setId(g.getIdAllocator().nextId());
                match.setMatchType(Match.FRIENDLY_MATCH);
                match.setHomeClubId(atHome ? own.getId() : opponent.getId());
                match.setAwayClubId(atHome ? opponent.getId() : own.getId());
                match.setProposeDateTime(g.getGameDate());
                match.setMatchDateTime(com.rndmodgames.futtoboru.engine.grounds.KickOffLight.aiKickOff(
                        FixtureOffers.atmosphere(), atHome ? own : opponent, day)); // ECO-14, POL-KICKOFF-LIGHT
                match.setIsProposed(false);
                match.setIsAccepted(true);
                com.rndmodgames.futtoboru.engine.finances.GateBook.fix(g, match); // FC-01c
                own.getScheduledMatches().add(match);
                opponent.getScheduledMatches().add(match);
                count.merge(own, 1, Integer::sum);
                count.merge(opponent, 1, Integer::sum);
                fixed.add(match);
            }
        }
        if (!fixed.isEmpty()) {
            Log.info(Log.ENGINE_SCHEDULING, "FriendlyArranger", fixed.size() + " practice matches fixed before "
                    + firstMatch.toLocalDate());
        }
        return fixed;
    }

    /**
     * G-13: the first seeker in the shuffled order writes to the manager's club instead of pairing with an AI club,
     * when the manager has nothing fixed or invited for {@code day} and the manager's standing's
     * {@code friendlyChance} says a club writes. The invitation waits in the proposer's proposed list, with a letter
     * in the inbox ({@link #answerInvitation}); it lapses two days before the match.
     */
    private void invitePlayer(Club player, List<Club> seekers, LocalDate day, RandomSource random) {
        if (player == null || player.getId() == null || seekers.isEmpty() || hasMatchOn(player, day, null)
                || hasProposalOn(player, day) || proposalToOn(player, day)) {
            return;
        }
        double chance = seekChance(game(), player, day);
        if (random.nextDouble() >= chance) {
            return;
        }
        Club from = null;
        for (Club c : seekers) {
            if (FriendlyReach.pairingAllowed(c, player, day)) {
                from = c; // FIX-ARG-MATCHDAY: the first seeker within reach writes; SCO65-04: of the manager's country, or an occasional visit
                break;
            }
        }
        if (from == null) {
            return;
        }
        seekers.remove(from);
        boolean atHome = visitToTheInterior(from, player, random.nextBoolean()); // ARG67R-01
        // E-05 S9 (D31): the AI host may invite the manager's club to a night under the lamps (it then plays at home)
        GameData data = DatabaseLoader.getInstance().getGameData();
        ExhibitionArranger.AiNight night = ExhibitionArranger.aiRoll(game(), data, Futtoboru.randomOf(app), from,
                player, day);
        if (night != null) {
            atHome = true;
        }
        GalaKinds.Kind gala = night != null || !atHome ? null
                : GalaArranger.aiRoll(game(), data, Futtoboru.randomOf(app), from, day); // GALA-01 (D31)
        Match match = FixtureOffers.send(game(), Futtoboru.randomOf(app), from, player,
                night != null ? night.date() : day, atHome);
        if (gala != null) {
            GalaArranger.attach(match, gala);
            match.setExpectedGate(null);
            com.rndmodgames.futtoboru.engine.finances.GateBook.fix(game(), match);
        }
        if (night != null) {
            ExhibitionArranger.attach(match, night.kind(), data.exhibitions().rules());
            com.rndmodgames.futtoboru.engine.finances.GateBook.fix(game(), match);
        }
        Log.info(Log.ENGINE_SCHEDULING, "FriendlyArranger", from.getName() + " invite " + player.getName()
                + " to a friendly on " + day);
        invitationLetter(match, from, player);
    }

    /** True when an AI club's invitation to {@code club} for {@code day} is still unanswered. */
    private boolean proposalToOn(Club club, LocalDate day) {
        for (Club other : game().getAllClubs()) {
            if (other == null || other.getProposedMatches() == null || other == club) {
                continue;
            }
            for (Match m : other.getProposedMatches()) {
                if (m != null && sameDay(m, day) && club.getId().equals(otherClubId(m, other))) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * DELEG-EXT: true when {@code club} has a standing policy handing its friendlies to a deputy — the same policy the
     * inbox toggle writes for a friendly invitation ({@link #MESSAGE_INVITATION}), which both auto-answers invitations
     * and (here) auto-arranges friendlies into the club's gaps. Read straight off the save so no inbox code is pulled
     * in and the AI path stays on the one resolver (D31).
     */
    public static boolean friendliesDelegated(SaveGame g, Club club) {
        if (g == null || club == null || club.getId() == null || g.getDelegationPolicies() == null) {
            return false;
        }
        for (DelegationPolicy p : g.getDelegationPolicies()) {
            if (p != null && p.isEnabled() && club.getId().equals(p.getClubId())
                    && DelegationPolicy.SCOPE_MESSAGE_TYPE.equals(p.getScope())
                    && MESSAGE_INVITATION.equals(p.getKey())) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasProposalOn(Club club, LocalDate day) {
        for (Match proposed : club.getProposedMatches()) {
            if (proposed != null && sameDay(proposed, day)) {
                return true;
            }
        }
        return false;
    }

    /** Calls off {@code club}'s friendlies on a day it now has a league or cup match. */
    public void cancelClashes(Club club) {
        if (club == null || club.getScheduledMatches() == null) {
            return;
        }
        for (Match friendly : new ArrayList<>(club.getScheduledMatches())) {
            if (!isFriendly(friendly) || Boolean.TRUE.equals(friendly.getIsPlayed())
                    || friendly.getMatchDateTime() == null) {
                continue;
            }
            Club other = game().getClubById(otherClubId(friendly, club));
            LocalDate day = friendly.getMatchDateTime().toLocalDate();
            settleAllianceClash(club, friendly, day); // ALL-01e: booked over a published fixture: fined, match put back
            if (other != null) {
                settleAllianceClash(other, friendly, day);
            }
            boolean clash = hasCompetitionMatchOn(club, day) || (other != null && hasCompetitionMatchOn(other, day));
            if (!clash) {
                continue;
            }
            club.getScheduledMatches().remove(friendly);
            if (other != null) {
                other.getScheduledMatches().remove(friendly);
            }
            // FIN-OD (D31): tickets already sold for it are handed back
            com.rndmodgames.futtoboru.engine.finances.GateRefund.refund(friendly, club, other);
            Log.info(Log.ENGINE_SCHEDULING, "FriendlyArranger", "Friendly " + friendly.getId() + " on " + day
                    + " called off: a competition match that day"
                    + (friendly.getExhibition() != null ? " (the lamp firm keeps the deposit)" : ""));
            Club current = game().getCurrentClub();
            if (current != null && other != null) {
                if (current.getId().equals(club.getId())) {
                    letter(club, MESSAGE_CANCELLED, "friendly_cancelled_title", "friendly_cancelled_body", friendly,
                            other, Reason.COMPETITION);
                } else if (current.getId().equals(other.getId())) {
                    letter(other, MESSAGE_CANCELLED, "friendly_cancelled_title", "friendly_cancelled_body", friendly,
                            club, Reason.COMPETITION);
                }
            }
        }
    }

    /** ALL-01e: the Alliance settles a friendly of its member over its fixture that day ({@link AllianceFines#settle}). */
    private void settleAllianceClash(Club member, Match friendly, LocalDate day) {
        Match fixture = AllianceFines.fixtureOn(game(), member, day);
        if (fixture != null) {
            AllianceFines.settle(game(), member, friendly, fixture,
                    app.getGameEngine() != null ? app.getGameEngine().getMessageManager() : null);
        }
    }

    private Reason decide(Match match, Club own, Club opponent, LocalDate today) {
        LocalDate day = match.getMatchDateTime() != null ? match.getMatchDateTime().toLocalDate() : null;
        if (day == null || !day.isAfter(today)) {
            return Reason.TOO_LATE;
        }
        if (ownEngaged(own, day, match)) {
            return Reason.OWN_ENGAGED;
        }
        if (hasMatchOn(opponent, day, match)) {
            return Reason.ENGAGED;
        }
        RandomSource random = Futtoboru.randomOf(app).fork("friendly:" + match.getId());
        if (random.nextDouble() < acceptChance) {
            return Reason.NONE;
        }
        boolean opponentAtHome = opponent.getId().equals(match.getHomeClubId());
        // a club asked to play at home may have let its ground; a club asked to travel may not pay the fares
        return random.nextBoolean() ? Reason.NO_SIDE : (opponentAtHome ? Reason.GROUND_LET : Reason.TRAVEL);
    }

    /**
     * ALL-01e: the manager's own engagements on {@code day}. His club's Alliance fixture does not stop him: he may book
     * a friendly over it, and the Alliance puts its match back and fines the club ({@link AllianceFines}, the
     * arrange form says so first). Any other club (the AI) is engaged by any match, so it never books over a fixture.
     */
    private boolean ownEngaged(Club own, LocalDate day, Match except) {
        if (!hasMatchOn(own, day, except)) {
            return false;
        }
        return !(TeamSheets.isManaged(own, game()) && AllianceFines.onlyAllianceFixturesOn(game(), own, day, except));
    }

    /** ALL-01e: the manager's club's Alliance fixture on {@code day}, which a friendly then would clash with, or null */
    public Match allianceClashOn(Club own, LocalDate day) {
        return own != null && day != null ? AllianceFines.fixtureOn(game(), own, day) : null;
    }

    /** True when {@code club} has an unplayed match other than {@code except} on {@code day}. */
    public static boolean hasMatchOn(Club club, LocalDate day, Match except) {
        if (com.rndmodgames.futtoboru.engine.travel.Tours.awayOn(club, day)) {
            return true; // TOUR-01: the first team is abroad
        }
        if (club.hasTrialMatchOn(day)) {
            return true; // TS-02b: the August trial match takes the evening (the player's and the AI's alike)
        }
        if (club.getScheduledMatches() == null) {
            return false;
        }
        for (Match m : club.getScheduledMatches()) {
            if (m == null || m == except || (except != null && m.getId() != null && m.getId().equals(except.getId()))
                    || Boolean.TRUE.equals(m.getIsPlayed())) {
                continue;
            }
            if (sameDay(m, day) && isClubFixture(club, m)) {
                return true;
            }
        }
        return false;
    }

    /**
     * True when {@code club} plays or may still play {@code m}: one of its two clubs, or a cup tie of a later round
     * whose clubs are not known yet (it sits in every entrant's list) and the club has not lost a tie of that cup.
     */
    public static boolean isClubFixture(Club club, Match m) {
        if (club == null || club.getId() == null || m == null) {
            return false;
        }
        if (club.getId().equals(m.getHomeClubId()) || club.getId().equals(m.getAwayClubId())) {
            return true;
        }
        if (m.getHomeClubId() != null && m.getAwayClubId() != null) {
            return false;
        }
        if (m.getCompetitionEditionId() == null || club.getPlayedMatches() == null) {
            return true;
        }
        for (Match played : club.getPlayedMatches()) {
            if (played != null && m.getCompetitionEditionId().equals(played.getCompetitionEditionId())
                    && Boolean.TRUE.equals(played.getIsPlayed()) && played.getHomeGoals() != null
                    && played.getAwayGoals() != null) {
                boolean home = club.getId().equals(played.getHomeClubId());
                int own = home ? played.getHomeGoals() : played.getAwayGoals();
                int other = home ? played.getAwayGoals() : played.getHomeGoals();
                if (own < other) {
                    return false; // knocked out
                }
            }
        }
        return true;
    }

    private static boolean hasCompetitionMatchOn(Club club, LocalDate day) {
        if (club.getScheduledMatches() == null) {
            return false;
        }
        for (Match m : club.getScheduledMatches()) {
            if (m == null || isFriendly(m) || Boolean.TRUE.equals(m.getIsPlayed()) || !sameDay(m, day)) {
                continue;
            }
            if (club.getId().equals(m.getHomeClubId()) || club.getId().equals(m.getAwayClubId())) {
                return true;
            }
        }
        return false;
    }

    private static boolean sameDay(Match m, LocalDate day) {
        return m.getMatchDateTime() != null && m.getMatchDateTime().toLocalDate().equals(day);
    }

    public static boolean isFriendly(Match m) {
        return m != null && m.getMatchType() != null && m.getMatchType() == Match.FRIENDLY_MATCH;
    }

    private static Long otherClubId(Match match, Club club) {
        return club.getId().equals(match.getHomeClubId()) ? match.getAwayClubId() : match.getHomeClubId();
    }

    /** FC-01b: the sender's answer to the manager's counter (agreed, or refused with the reason). */
    private void counterLetter(Club to, Club from, Match match, String reasonKey, boolean agreed) {
        Club current = game().getCurrentClub();
        MessageManager messages = app.getGameEngine() != null ? app.getGameEngine().getMessageManager() : null;
        if (current == null || !current.getId().equals(to.getId()) || messages == null) {
            return;
        }
        String date = formatDate(match.getMatchDateTime());
        String ground = LanguageModLoader.getValue(to.getId().equals(match.getHomeClubId())
                ? "friendly_letter_home" : "friendly_letter_away");
        Message message = new Message();
        message.setCategory(MessageCategory.MATCH);
        message.setMessageType(agreed ? MESSAGE_ACCEPTED : MESSAGE_DECLINED);
        message.setPriority(MessagePriority.NORMAL);
        message.setTitle(fill(LanguageModLoader.getValue("fixture_counter_title"), from.getName(), date));
        String body = agreed ? LanguageModLoader.getValue("fixture_counter_agreed_body")
                : LanguageModLoader.getValue("fixture_counter_refused_body");
        LetterTokens.set(message, fill(body, LetterTokens.club(from), date, ground, agreed
                ? FixtureOffers.describe(match.getFriendlyTerms()) + FixtureOffers.guaranteeNote(game(), match, // SEEN-M1
                        to.getId().equals(match.getHomeClubId()) ? from : to)
                : LanguageModLoader.getValue(reasonKey != null ? reasonKey : Reason.TOO_LATE.key)));
        message.setIsRead(false);
        message.setIsDeleted(false);
        messages.deliverMessage(message);
    }

    /** A letter to the manager of {@code to}, only when that is the manager's club. */
    private void letter(Club to, String type, String titleKey, String bodyKey, Match match, Club opponent,
            Reason reason) {
        Club current = game().getCurrentClub();
        if (current == null || !current.getId().equals(to.getId())) {
            return;
        }
        MessageManager messages = app.getGameEngine() != null ? app.getGameEngine().getMessageManager() : null;
        if (messages == null) {
            return;
        }
        String date = formatDate(match.getMatchDateTime());
        String ground = LanguageModLoader.getValue(to.getId().equals(match.getHomeClubId())
                ? "friendly_letter_home" : "friendly_letter_away");
        Message message = new Message();
        message.setCategory(MessageCategory.MATCH);
        message.setMessageType(type);
        message.setPriority(MessagePriority.NORMAL);
        message.setTitle(fill(LanguageModLoader.getValue(titleKey), opponent.getName(), date));
        LetterTokens.set(message, fill(LanguageModLoader.getValue(bodyKey), LetterTokens.club(opponent), date, ground,
                reason != null ? LanguageModLoader.getValue(reason.key) : ""));
        message.setIsRead(false);
        message.setIsDeleted(false);
        messages.deliverMessage(message);
    }

    /** The date in words, in the game language (QOL2-U5). */
    public static String formatDate(LocalDateTime date) {
        if (date == null) {
            return "";
        }
        return GameFormat.mediumDate(date);
    }

    /** The label with {0}, {1}... replaced by {@code args} (the bundles hold plain patterns). */
    public static String fill(String pattern, Object... args) {
        String result = pattern;
        for (int i = 0; i < args.length; i++) {
            result = result.replace("{" + i + "}", String.valueOf(args[i]));
        }
        return result;
    }
}
