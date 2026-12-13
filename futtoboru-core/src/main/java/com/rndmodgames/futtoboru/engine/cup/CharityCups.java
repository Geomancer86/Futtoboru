package com.rndmodgames.futtoboru.engine.cup;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.rndmodgames.futtoboru.data.CharityRecord;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubEconomy;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.engine.club.ClubStature;
import com.rndmodgames.futtoboru.engine.cup.CharityCupData.Def;
import com.rndmodgames.futtoboru.engine.cup.CharityCupData.Rules;
import com.rndmodgames.futtoboru.engine.fans.Supporters;
import com.rndmodgames.futtoboru.engine.finances.BudgetManager;
import com.rndmodgames.futtoboru.engine.finances.Money;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.temporal.FriendlyArranger;
import com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * CHARITY-01 (D60 P5): the local charity cups. Each spring, for every cup of the data, the committees of its clubs are
 * invited ({@link #invite}): the AI clubs answer at once by one rule ({@link #aiAccepts}: not in debt, not crowded
 * with fixtures), the manager's club by a letter ({@link #answer}; a lapsed letter is a quiet refusal, a refusal costs
 * a little local goodwill). A week before the first round the cup is drawn ({@link #draw}) among the clubs that
 * accepted: a small knockout in the ordinary cup model (a Competition of the game's cups, drawn by the
 * {@link CupBracketGenerator}), played on days all its clubs are free, so it never clashes with the League or the
 * FA Cup. The gate of every match goes to the cup's charity ({@link #takeGate}); the home club still pays its own
 * costs of the day ({@link #afterMatch}). The winner gains a little stature and its supporters' mood
 * ({@link #onComplete}). Everything is deterministic: the AI answers by rule and the draw is a fork of the game's
 * random source. Numbers are placeholders (D30, {@code cups/charity_tuning.json}).
 */
public final class CharityCups {

    /** The data id prefix of a charity cup's Competition. */
    public static final String PREFIX = "charity-";
    public static final String MSG_INVITATION = "CHARITY_INVITATION";
    public static final String MSG_TAKINGS = "CHARITY_TAKINGS";
    public static final String MSG_RESULT = "CHARITY_RESULT";
    public static final String MSG_NOT_HELD = "CHARITY_NOT_HELD";

    public static final String CAUSE_WON = "charity_won";
    public static final String CAUSE_FINAL = "charity_final";
    public static final String CAUSE_DECLINED = "charity_declined";

    /** An AI club in debt of this level or worse declines (as the gate price rule, AiGatePrices.DEBT_LEVEL). */
    static final int DEBT_LEVEL = 2;
    /** The weeks after the first round an AI club's fixtures are counted for congestion. */
    static final int CONGESTION_DAYS = 28;
    /** How far past a round's base day the draw looks for a day all its clubs are free (FIX-DEVREDS). */
    static final int MAX_SEARCH_DAYS = 366;

    private CharityCups() {
    }

    // ------------------------------------------------------------------------------------------------ identity

    /** True for the Competition of a charity cup. */
    public static boolean isCharity(Competition cup) {
        return cup != null && cup.getDataId() != null && cup.getDataId().startsWith(PREFIX);
    }

    /** True for a match of a charity cup (its gate goes to the charity). */
    public static boolean isCharityMatch(Match match) {
        return match != null && match.getCharity() != null;
    }

    /** The first Saturday on or after the first of {@code month} of {@code year}: the day of a cup's first round. */
    public static LocalDate firstRound(int year, int month) {
        return LocalDate.of(year, month, 1).with(TemporalAdjusters.nextOrSame(DayOfWeek.SATURDAY));
    }

    // ------------------------------------------------------------------------------------------------ the year

    /**
     * Each day: invites the cups of the year when their time comes, draws the cups whose answers are in. Safe to call
     * every day (a cup is invited once and drawn once).
     */
    public static void daily(SaveGame game, GameData data, MessageManager messages, RandomSource root) {
        if (game == null || data == null || game.getGameDate() == null) {
            return;
        }
        LocalDate today = game.getGameDate().toLocalDate();
        int year = today.getYear();
        int season = year - 1;
        Rules rules = CharityCupData.rules(data, season);
        for (Def def : CharityCupData.defs(data, season)) {
            CharityRecord rec = find(game, def.id(), season);
            LocalDate first = firstRound(year, def.startMonth());
            if (rec == null) {
                if (beforeCountryJoins(game, def, today)) {
                    continue; // FIX-COMPANION-SEASON: England's 1964-65 cups are not played in an Argentina 1965 start
                }
                if (!today.isBefore(first.minusDays(rules.inviteDays())) && today.plusDays(4).isBefore(first)) {
                    invite(game, rules, def, season, first, today, messages);
                }
            } else if (rec.isOpen() && today.isAfter(rec.getReplyBy())) {
                draw(game, rules, def, rec, root, messages);
            }
        }
    }

    /**
     * FIX-COMPANION-SEASON: true while the country of the cup's clubs has not yet joined the career (a ticked country
     * on another calendar joins on its own season's start: England and Scotland on 1 April 1965 in an Argentina 1965
     * start). Every other career: false.
     */
    static boolean beforeCountryJoins(SaveGame game, Def def, LocalDate today) {
        if (game.getGameStartDate() == null || !today.isBefore(game.getGameStartDate().toLocalDate().plusYears(1))) {
            return false; // companion seasons are read from 1946 and start within a year of the career
        }
        com.rndmodgames.futtoboru.system.DatabaseLoader db = com.rndmodgames.futtoboru.system.DatabaseLoader.getInstance();
        if (db == null) {
            return false;
        }
        for (String dataId : def.clubs()) {
            Club club = clubByDataId(game, dataId);
            if (club != null && club.getCountry() != null) {
                LocalDateTime joins = db.getCompanionJoin(club.getCountry().getDataId());
                return joins != null && joins.isAfter(game.getGameStartDate()) && today.isBefore(joins.toLocalDate());
            }
        }
        return false;
    }

    /** The record of the cup {@code cupDataId} of the season starting {@code season}, or null. */
    public static CharityRecord find(SaveGame game, String cupDataId, int season) {
        for (CharityRecord r : game.getCharityRecords()) {
            if (r != null && r.getSeason() == season && cupDataId.equals(r.getCupDataId())) {
                return r;
            }
        }
        return null;
    }

    /**
     * DEPTH-TICKETS: what a home tie of the invitation's cup should draw for the manager's club (a full week's sale on
     * its first-round day) and the charity's share: the whole gate goes to the charity, the club bears its own costs.
     * Null when no forecast can be made.
     */
    public static String expectedLine(SaveGame game, GameData data, Message letter) {
        CharityRecord rec = ofLetter(game, letter);
        Club mine = game != null ? game.getCurrentClub() : null;
        if (rec == null || mine == null || rec.getFirstRound() == null) {
            return null;
        }
        Match probe = new Match();
        probe.setMatchType(Match.CUP_MATCH);
        probe.setHomeClubId(mine.getId());
        probe.setCharity(rec.getCharity());
        probe.setMatchDateTime(rec.getFirstRound().atTime(SeasonCalendar.KICK_OFF));
        com.rndmodgames.futtoboru.data.ExpectedGate gate = com.rndmodgames.futtoboru.engine.finances.GateBook.forecast(
                game, probe, rec.getFirstRound().minusDays(com.rndmodgames.futtoboru.engine.finances.GateBook.SELLING_DAYS - 1));
        if (gate == null || gate.getLow() == null || gate.getHigh() == null) {
            return null;
        }
        Rules rules = CharityCupData.rules(data, rec.getSeason());
        return FriendlyArranger.fill(LanguageModLoader.getValue("charity_expected"), Money.format(gate.getLow()),
                Money.format(gate.getHigh()), rec.getCharity(), Money.format(ClubEconomy.pounds(rules.expensePence())));
    }

    /** The record whose cup edition is {@code editionId}, or null. */
    public static CharityRecord ofEdition(SaveGame game, Long editionId) {
        if (game == null || editionId == null) {
            return null;
        }
        for (CharityRecord r : game.getCharityRecords()) {
            if (r != null && editionId.equals(r.getEditionId())) {
                return r;
            }
        }
        return null;
    }

    /** The record an invitation letter belongs to, or null. */
    public static CharityRecord ofLetter(SaveGame game, Message letter) {
        if (game == null || letter == null || !MSG_INVITATION.equals(letter.getMessageType())
                || !(letter.getActionData() instanceof Number)) {
            return null;
        }
        long id = ((Number) letter.getActionData()).longValue();
        for (CharityRecord r : game.getCharityRecords()) {
            if (r != null && r.getId() != null && r.getId() == id) {
                return r;
            }
        }
        return null;
    }

    // ------------------------------------------------------------------------------------------------ invitations

    /** Invites the clubs of {@code def}: the AI clubs answer now, the manager's club by letter. */
    static CharityRecord invite(SaveGame game, Rules rules, Def def, int season, LocalDate first, LocalDate today,
            MessageManager messages) {
        CharityRecord rec = new CharityRecord();
        rec.setId(game.getIdAllocator().nextId());
        rec.setCupDataId(def.id());
        rec.setSeason(season);
        rec.setCharity(def.charity());
        rec.setFirstRound(first);
        LocalDate replyBy = first.minusDays(rules.replyDays());
        rec.setReplyBy(replyBy.isBefore(today.plusDays(2)) ? today.plusDays(2) : replyBy);
        Club mine = game.getCurrentClub();
        for (String dataId : def.clubs()) {
            Club club = clubByDataId(game, dataId);
            if (club == null || club.getId() == null || rec.getInvited().contains(club.getId())) {
                continue;
            }
            rec.getInvited().add(club.getId());
            if (club != mine) {
                (aiAccepts(game, rules, club, first) ? rec.getAccepted() : rec.getDeclined()).add(club.getId());
            }
        }
        game.getCharityRecords().add(rec);
        if (mine != null && mine.getId() != null && rec.getInvited().contains(mine.getId()) && messages != null) {
            messages.deliverMessage(invitationLetter(def, rec, first));
        }
        Log.info(Log.ENGINE_CUP, "CharityCups", def.name() + " " + Season.label(season) + ": " + rec.getInvited().size()
                + " clubs invited, " + rec.getAccepted().size() + " accepted");
        return rec;
    }

    private static Message invitationLetter(Def def, CharityRecord rec, LocalDate first) {
        Message m = new Message();
        m.setCategory(MessageCategory.CUP);
        m.setMessageType(MSG_INVITATION);
        m.setPriority(MessagePriority.NORMAL);
        m.setActionData(rec.getId());
        m.setTitle(FriendlyArranger.fill(LanguageModLoader.getValue("charity_invite_title"), def.name()));
        m.setPlainTextMessage(FriendlyArranger.fill(LanguageModLoader.getValue("charity_invite_body"), def.name(),
                def.region(), def.charity(), FriendlyArranger.formatDate(first.atStartOfDay()),
                FriendlyArranger.formatDate(rec.getReplyBy().atStartOfDay())));
        m.setIsRead(false);
        m.setIsDeleted(false);
        return ReplyMarks.mark(m, rec.getReplyBy());
    }

    /**
     * The one rule for an AI club: it declines in debt, or when it already has {@link Rules#congestion()} fixtures in
     * the four weeks from the first round.
     */
    public static boolean aiAccepts(SaveGame game, Rules rules, Club club, LocalDate first) {
        if (BudgetManager.debtLevel(club) >= DEBT_LEVEL) {
            return false;
        }
        int busy = 0;
        LocalDate last = first.plusDays(CONGESTION_DAYS);
        for (Match m : club.getScheduledMatches()) {
            if (m != null && m.getMatchDateTime() != null && !m.getMatchDateTime().toLocalDate().isBefore(first)
                    && !m.getMatchDateTime().toLocalDate().isAfter(last)) {
                busy++;
            }
        }
        return busy < rules.congestion();
    }

    /** True when the manager's club has not answered this invitation and may still do so. */
    public static boolean canAnswer(SaveGame game, Message letter) {
        CharityRecord rec = ofLetter(game, letter);
        Club mine = game != null ? game.getCurrentClub() : null;
        return rec != null && mine != null && rec.awaits(mine.getId());
    }

    /** True when the letter's question is settled (answered, lapsed into the draw, or not the manager's). */
    public static boolean answered(SaveGame game, Message letter) {
        return !canAnswer(game, letter);
    }

    /**
     * The manager answers the invitation. A refusal costs a little local goodwill.
     *
     * @return true when the answer was taken
     */
    public static boolean answer(SaveGame game, GameData data, Message letter, boolean accept) {
        if (!canAnswer(game, letter)) {
            return false;
        }
        CharityRecord rec = ofLetter(game, letter);
        Club mine = game.getCurrentClub();
        if (accept) {
            rec.getAccepted().add(mine.getId());
        } else {
            rec.getDeclined().add(mine.getId());
            Rules rules = CharityCupData.rules(data, rec.getSeason());
            mood(game, mine, -rules.declineMood(), CAUSE_DECLINED);
        }
        return true;
    }

    /** The answer given by the manager's club to the letter's invitation: true accepted, false declined, null open. */
    public static Boolean answerOf(SaveGame game, Message letter) {
        CharityRecord rec = ofLetter(game, letter);
        Club mine = game != null ? game.getCurrentClub() : null;
        if (rec == null || mine == null) {
            return null;
        }
        if (rec.getAccepted().contains(mine.getId())) {
            return Boolean.TRUE;
        }
        return rec.getDeclined().contains(mine.getId()) ? Boolean.FALSE : null;
    }

    // ------------------------------------------------------------------------------------------------ the draw

    /** Draws the cup among the clubs that accepted, or calls it off when too few did. */
    static void draw(SaveGame game, Rules rules, Def def, CharityRecord rec, RandomSource root, MessageManager messages) {
        Club mine = game.getCurrentClub();
        for (Long id : rec.getInvited()) { // a letter left unanswered lapsed: a quiet refusal, no goodwill lost
            if (!rec.getAccepted().contains(id) && !rec.getDeclined().contains(id)) {
                rec.getDeclined().add(id);
            }
        }
        List<Long> entrants = new ArrayList<>(rec.getAccepted());
        Collections.sort(entrants);
        boolean mineIn = mine != null && entrants.contains(mine.getId());
        if (entrants.size() < Math.max(2, rules.minClubs())) {
            rec.setStage(CharityRecord.NOT_HELD);
            if (mineIn && messages != null) {
                messages.deliverMessage(plain(MSG_NOT_HELD, "charity_not_held_title", "charity_not_held_body",
                        def.name(), def.name()));
            }
            Log.info(Log.ENGINE_CUP, "CharityCups", def.name() + " not held: " + entrants.size() + " clubs");
            return;
        }
        int rounds = 32 - Integer.numberOfLeadingZeros(entrants.size() - 1);
        List<LocalDateTime> dates = roundDates(game, entrants, rec.getFirstRound(), rounds, rules.gapDays());

        Competition cup = competitionOf(game, def);
        CompetitionEdition edition = new CompetitionEdition();
        edition.setId(game.getIdAllocator().nextId());
        edition.setName(def.name() + " " + Season.label(rec.getSeason()));
        edition.setStartDate(dates.get(0));
        edition.setEndDate(dates.get(dates.size() - 1).plusDays(14));
        edition.setParticipantClubsIds(new ArrayList<>(entrants));
        edition.setParticipantClubs(entrants.size());
        cup.getEditions().add(edition);
        rec.setCompetitionId(cup.getId());
        rec.setEditionId(edition.getId());
        rec.setStage(CharityRecord.DRAWN);

        CupBracketGenerator generator = new CupBracketGenerator(game.getIdAllocator(),
                root.fork("charity-draw:" + def.id() + ":" + rec.getSeason()));
        List<Match> matches = generator.generateCompleteBracket(entrants, cup.getId(), edition.getId(), n -> dates);
        for (Match m : matches) {
            m.setCharity(def.charity());
            if (m.getRound() != null && m.getRound() == 1) {
                for (Long id : new Long[] { m.getHomeClubId(), m.getAwayClubId() }) {
                    Club c = game.getClubById(id);
                    if (c != null && !c.getScheduledMatches().contains(m)) {
                        c.getScheduledMatches().add(m);
                    }
                }
                if (mineIn && messages != null && (mine.getId().equals(m.getHomeClubId())
                        || mine.getId().equals(m.getAwayClubId()))) {
                    Message drawn = messages.createCupDrawResultMessage(cup, game.getClubById(m.getHomeClubId()),
                            game.getClubById(m.getAwayClubId()), m.getMatchDateTime(),
                            CupRounds.name(edition, 1, 2 * (int) matches.stream().filter(x -> x.getRound() != null
                                    && x.getRound() == 1).count()));
                    if (drawn != null) {
                        messages.deliverMessage(drawn);
                    }
                }
            }
        }
        // later rounds (the final) are held by every entrant, as in the FA Cup (AuthorityManager): without them the
        // bracket sees its first round as the last and calls the first semi-final's winner the champion
        for (Match m : matches) {
            if (m.getRound() != null && m.getRound() > 1) {
                for (Long id : entrants) {
                    Club c = game.getClubById(id);
                    if (c != null && !c.getScheduledMatches().contains(m)) {
                        c.getScheduledMatches().add(m);
                    }
                }
            }
        }
        Log.info(Log.ENGINE_CUP, "CharityCups", edition.getName() + " drawn: " + entrants.size() + " clubs, "
                + matches.size() + " ties");
    }

    /**
     * The days of the rounds: from the first round's day, a round a gap later each (the next day all the clubs are
     * free, never a Sunday, never sooner than three days after the round before). A day with a League or cup match of
     * any of the clubs is skipped, so the cup never clashes with them.
     */
    public static List<LocalDateTime> roundDates(SaveGame game, List<Long> clubs, LocalDate first, int rounds,
            int gapDays) {
        List<LocalDateTime> out = new ArrayList<>();
        LocalDate previous = null;
        for (int r = 0; r < rounds; r++) {
            LocalDate base = first.plusDays((long) r * gapDays);
            if (previous != null && base.isBefore(previous.plusDays(3))) {
                base = previous.plusDays(3);
            }
            // FIX-DEVREDS (D31): the search used to stop after 21 days and then book the round on its base day anyway,
            // a double booking for every club busy there. It now runs on to the first day all the clubs are free (the
            // summer is empty, so a day is always found well within a year).
            LocalDate pick = null;
            for (int offset = 0; offset < MAX_SEARCH_DAYS && pick == null; offset++) {
                LocalDate d = base.plusDays(offset);
                if (d.getDayOfWeek() != DayOfWeek.SUNDAY && allFree(game, clubs, d)) {
                    pick = d;
                }
            }
            if (pick == null) {
                pick = base;
                Log.warn(Log.ENGINE_CUP, "CharityCups", "no free day for a round within " + MAX_SEARCH_DAYS
                        + " days of " + base + ": booked on it");
            }
            out.add(pick.atTime(SeasonCalendar.KICK_OFF));
            previous = pick;
        }
        return out;
    }

    private static boolean allFree(SaveGame game, List<Long> clubs, LocalDate day) {
        for (Long id : clubs) {
            if (!SeasonCalendar.isFree(game, id, day)) {
                return false;
            }
        }
        return true;
    }

    private static Competition competitionOf(SaveGame game, Def def) {
        String dataId = PREFIX + def.id();
        for (Competition c : game.getAllCups()) {
            if (c != null && dataId.equals(c.getDataId())) {
                organise(game, c, def);
                return c;
            }
        }
        Competition cup = new Competition();
        cup.setId(game.getIdAllocator().nextId());
        cup.setDataId(dataId);
        cup.setName(def.name());
        cup.setFullname(def.name());
        cup.setCompetitionType(Competition.COMPETITION_CUP);
        cup.setLevel(9);
        if (game.getMainAuthority() != null) {
            cup.setAuthorityId(game.getMainAuthority().getId());
        }
        organise(game, cup, def);
        cup.setCreationDate(game.getGameDate());
        game.getAllCups().add(cup);
        return cup;
    }

    /**
     * FIX-SCO65-A (SCO65-03): the cup's governing body and country from its data {@code organiser} (the Glasgow
     * Charity Cup is the Glasgow FA's, in Scotland), never the save's main authority's (IFAB, listed as International).
     * A save made before keeps its cup and gets the body the next time the cup is read.
     */
    static void organise(SaveGame game, Competition cup, Def def) {
        com.rndmodgames.futtoboru.system.DatabaseLoader db = com.rndmodgames.futtoboru.system.DatabaseLoader.getInstance();
        com.rndmodgames.futtoboru.data.Authority body = def.organiser() != null && db != null
                ? db.getAuthorityByDataId(def.organiser()) : null;
        if (body == null) {
            return;
        }
        cup.setAuthorityId(body.getId());
        if (body.getCountry() != null) {
            cup.setCountryId(body.getCountry().getId());
        }
    }

    // ------------------------------------------------------------------------------------------------ the gate

    /**
     * A selling day's takings of a charity match go to its charity, not to the home club. Counts the cash on the cup's
     * record.
     *
     * @return true when the cash was taken for charity (the caller books nothing to a club)
     */
    public static boolean takeGate(SaveGame game, Match match, BigDecimal cash) {
        if (!isCharityMatch(match)) {
            return false;
        }
        CharityRecord rec = ofEdition(game, match.getCompetitionEditionId());
        if (rec != null && cash != null) {
            rec.setRaised(rec.getRaised().add(cash));
        }
        return true;
    }

    /**
     * Once a charity match is played: the home club pays its own costs of the day (they are not taken from the
     * gate), and the manager's club is told where the gate went.
     */
    public static void afterMatch(SaveGame game, GameData data, MessageManager messages, Match match, Club home,
            Club away) {
        if (!isCharityMatch(match) || home == null) {
            return;
        }
        CharityRecord rec = ofEdition(game, match.getCompetitionEditionId());
        if (rec == null || match.getId() == null || rec.getBooked().contains(match.getId())) {
            return;
        }
        rec.getBooked().add(match.getId());
        Rules rules = CharityCupData.rules(data, rec.getSeason());
        BigDecimal cost = ClubEconomy.pounds(rules.expensePence());
        // ECO-06: the club books its costs in its own money; the charity's record keeps engine pounds
        // FIX-ECOSEASON (D31): booked as a match-day record too, not only off the balance (the books explain it)
        LocalDateTime at = game.getGameDate() != null ? game.getGameDate() : match.getMatchDateTime();
        BigDecimal booked = com.rndmodgames.futtoboru.engine.finances.BookMoney.toBooks(home, cost);
        com.rndmodgames.futtoboru.engine.recruitment.Shortlists.pay(home, booked, at,
                com.rndmodgames.futtoboru.data.ClubExpenses::setMatchdayExpenses);
        rec.setExpenses(rec.getExpenses().add(cost));
        // DEPTH-TICKETS: the season-ticket holders the perk let in free are paid for by the club, to the charity
        BigDecimal holders = com.rndmodgames.futtoboru.engine.finances.SeasonTickets.charityDue(game, home, match);
        if (holders.signum() > 0) {
            BigDecimal paid = com.rndmodgames.futtoboru.engine.finances.BookMoney.toBooks(home, holders);
            com.rndmodgames.futtoboru.engine.recruitment.Shortlists.pay(home, paid, at,
                    com.rndmodgames.futtoboru.data.ClubExpenses::setMatchdayExpenses);
            rec.setRaised(rec.getRaised().add(holders));
        }
        Club mine = game.getCurrentClub();
        if (messages != null && mine != null && (mine == home || mine == away)) {
            BigDecimal gate = match.getMatchRevenue() != null ? match.getMatchRevenue() : BigDecimal.ZERO;
            gate = gate.add(holders);
            String costs = mine == home
                    ? FriendlyArranger.fill(LanguageModLoader.getValue("charity_costs_own"), Money.format(cost))
                    : LanguageModLoader.getValue("charity_costs_away");
            if (mine == home && holders.signum() > 0) {
                costs = costs + " " + FriendlyArranger.fill(LanguageModLoader.getValue("charity_holders_paid"),
                        Money.format(holders));
            }
            messages.deliverMessage(plain(MSG_TAKINGS, "charity_takings_title", "charity_takings_body",
                    home.getName(), away != null ? away.getName() : "", Money.format(gate), rec.getCharity(),
                    costs));
        }
    }

    // ------------------------------------------------------------------------------------------------ the end

    /** The cup is won: the winner gains a little stature and supporters' mood, the finalist a little mood. */
    public static void onComplete(SaveGame game, GameData data, MessageManager messages, Competition cup,
            CompetitionEdition edition, Club winner) {
        CharityRecord rec = ofEdition(game, edition != null ? edition.getId() : null);
        if (rec == null || winner == null) {
            return;
        }
        rec.setStage(CharityRecord.DONE);
        Rules rules = CharityCupData.rules(data, rec.getSeason());
        double ceiling = ClubStature.ceiling(data, rec.getSeason());
        Double points = winner.getStature();
        if (points != null) {
            winner.setStature(Math.max(points, Math.min(ceiling, points + rules.winStature())));
        }
        mood(game, winner, rules.winMood(), CAUSE_WON);
        Club runnerUp = edition.getRunnersUpId() != null ? game.getClubById(edition.getRunnersUpId()) : null;
        if (runnerUp != null) {
            mood(game, runnerUp, rules.finalMood(), CAUSE_FINAL);
        }
        Club mine = game.getCurrentClub();
        if (messages != null && mine != null && (mine == winner || mine == runnerUp)) {
            messages.deliverMessage(plain(MSG_RESULT, "charity_result_title", "charity_result_body", cup.getName(),
                    winner.getName(), Money.format(rec.getRaised()), rec.getCharity()));
        }
    }

    // ------------------------------------------------------------------------------------------------ helpers

    /** Moves a club's supporters' mood and tells the cause (a charity cup win, a refused invitation). */
    static void mood(SaveGame game, Club club, int delta, String cause) {
        Supporters.shift(club, game.getGameDate(), delta, cause);
    }

    private static Club clubByDataId(SaveGame game, String dataId) {
        for (Club c : game.getAllClubs()) {
            if (c != null && dataId.equals(c.getDataId())) {
                return c;
            }
        }
        return null;
    }

    /** A plain letter of the bundle's period wording: title and body keys, filled with {@code args}. */
    private static Message plain(String type, String titleKey, String bodyKey, Object... args) {
        Message m = new Message();
        m.setCategory(MessageCategory.CUP);
        m.setMessageType(type);
        m.setPriority(MessagePriority.NORMAL);
        m.setTitle(FriendlyArranger.fill(LanguageModLoader.getValue(titleKey), args));
        m.setPlainTextMessage(FriendlyArranger.fill(LanguageModLoader.getValue(bodyKey), args));
        m.setIsRead(false);
        m.setIsDeleted(false);
        return m;
    }
}
