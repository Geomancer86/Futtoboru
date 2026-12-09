package com.rndmodgames.futtoboru.engine.season;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.CompetitionRules;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.LeagueFounding;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.ReElection;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.engine.AuthorityManager;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.temporal.LeagueFixtureGenerator;
import com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * ALL-01b: the Football Alliance is founded in the running game by a rule (docs/design/ALLIANCE.md §4), not loaded as
 * a 1889-90 edition (D17). In the close season (no earlier than the rule's day, May 1889, and
 * {@link FoundingRule#afterDays} after the League's annual meeting) the invitations go out: clubs voted out of the
 * League in this save first, then the sourced list ({@link FoundingRule#invitations}), skipping any club in a league,
 * missing from the world, or without an XI and a ground. Every AI club answers by the same rule (standing and money,
 * seeded); the player's club gets a letter that needs a reply (join / decline; a non-League club not on the list may
 * stand for an empty chair). At the founding meeting ({@link FoundingRule#replyDays} later) the empty chairs go to a
 * ballot among the other non-League clubs that stand, the founders voting ({@link ReElectionManager#tally}). Fewer than
 * {@link FoundingRule#minimum} clubs: it lapses with a letter and is tried again the next close season. Else the
 * league joins the main authority with its first season (its own dates) and fixtures. The numbers are placeholders
 * (D30). Nothing here draws a number before the rule's day, so 1888-89 runs do not move.
 */
public final class AllianceFounding {

    public static final String MSG_INVITATION = "ALLIANCE_INVITATION";
    public static final String MSG_NEWS = "ALLIANCE_NEWS";
    public static final String MSG_FOUNDED = "ALLIANCE_FOUNDED";
    public static final String MSG_LAPSED = "ALLIANCE_LAPSED";

    /** An invited AI club's chance to accept: base + standing (D30: placeholder). */
    static final double ACCEPT_BASE = 0.50;
    static final double ACCEPT_PER_STANDING = 0.50;
    /** A club just voted out of the League wants a league at once. */
    static final double VOTED_OUT_BONUS = 0.30;
    /** A club in debt is wary of the travelling (D30: placeholder). */
    static final double IN_DEBT_PENALTY = 0.30;
    /** A non-League AI club's chance to stand for an empty chair. */
    static final double STAND_BASE = 0.25;
    static final double STAND_PER_STANDING = 0.50;

    private final Futtoboru game;
    private final ReElectionManager votes;
    private final MessageManager messages;
    private final FoundingRule rule;

    public AllianceFounding(Futtoboru game, ReElectionManager votes, MessageManager messages, FoundingRule rule) {
        this.game = game;
        this.votes = votes;
        this.messages = messages;
        this.rule = rule;
    }

    /** The day step ({@code alliance.founding}): the game's Alliance rule on the day. */
    public static void daily(Futtoboru game, LocalDateTime now) {
        if (game == null || game.getCurrentGame() == null || game.getGameEngine() == null || now == null) {
            return;
        }
        FoundingRule rule = FoundingRule.alliance(DatabaseLoader.getInstance().getGameData());
        if (rule == null || now.toLocalDate().isBefore(rule.from())) {
            return; // before May 1889 nothing is read or drawn
        }
        new AllianceFounding(game, game.getGameEngine().getAuthorityManager().getReElectionManager(),
                game.getGameEngine().getMessageManager(), rule).step(now);
    }

    private SaveGame save() {
        return game.getCurrentGame();
    }

    /** One day: open the invitations when due, or hold the founding meeting when its day has come. */
    public void step(LocalDateTime now) {
        SaveGame save = save();
        if (save == null || rule == null || now == null || Leagues.byDataId(save, rule.dataId()) != null) {
            return;
        }
        LocalDate today = now.toLocalDate();
        if (today.isBefore(rule.from())) {
            return;
        }
        LeagueFounding f = save.getAllianceFounding();
        if (f != null && f.isOpen()) {
            if (!now.isBefore(f.getMeeting())) {
                hold(f, now);
            }
            return;
        }
        if (f != null && (LeagueFounding.FOUNDED.equals(f.getState()) || f.getYear() >= today.getYear())) {
            return; // founded, or this close season's attempt lapsed: next spring
        }
        if (SecondDivision.of(save) != null) {
            return; // FOUND-DIV3 (D31): the Alliance's clubs became the Second Division in 1892; no Alliance after it
        }
        LocalDate opens = opensOn(today);
        if (opens != null && !today.isBefore(opens)) {
            open(now);
        }
    }

    // ------------------------------------------------------------------------------------------------ the day

    /** The season of the League that has just ended (started last year, final table made), or null. */
    private CompetitionEdition endedLeagueSeason(League fl, int year) {
        if (fl == null || fl.getEditions() == null) {
            return null;
        }
        for (CompetitionEdition e : fl.getEditions()) {
            if (e != null && !e.getFinalStandings().isEmpty() && e.getStartDate() != null
                    && e.getStartDate().getYear() == year - 1) {
                return e;
            }
        }
        return null;
    }

    /**
     * @return the day the invitations may go out this close season: the League's season has ended and its annual
     *         meeting is held, plus {@link FoundingRule#afterDays}; null while that has not happened, or too late
     *         (the founders could not meet before the season opens)
     */
    LocalDate opensOn(LocalDate today) {
        League fl = Leagues.topOf(save(), Leagues.legacyPyramid());
        if (fl == null || votes.isPending(fl)) {
            return null;
        }
        CompetitionEdition ended = endedLeagueSeason(fl, today.getYear());
        if (ended == null) {
            return null;
        }
        LocalDate seasonOpens = AuthorityManager.nextSeasonStart(today.getYear()).toLocalDate();
        if (!today.plusDays(rule.replyDays() + 1L).isBefore(seasonOpens)) {
            return null;
        }
        ReElection vote = ended.getReElection();
        LocalDate base = vote != null && vote.getMeeting() != null ? vote.getMeeting().toLocalDate() : today;
        LocalDate opens = base.plusDays(vote != null ? rule.afterDays() : 0);
        return opens.isBefore(rule.from()) ? rule.from() : opens;
    }

    /** @return true when the club may found a league: in no league, with an XI and a ground */
    boolean eligible(Club club) {
        return club != null && club.getId() != null && Leagues.of(save(), club) == null && club.getPlayers() != null
                && club.getPlayers().size() >= 11 && club.getStadium() != null;
    }

    private Club byDataId(String dataId) {
        if (dataId == null || save().getAllClubs() == null) {
            return null;
        }
        for (Club c : save().getAllClubs()) {
            if (c != null && dataId.equals(c.getDataId())) {
                return c;
            }
        }
        return null;
    }

    /** The clubs to invite: voted out of the League this spring first, then the rule's list; at most the chairs. */
    List<Club> invitees(LocalDate today) {
        List<Club> out = new ArrayList<>();
        for (Long id : votedOut(today)) {
            Club c = save().getClubById(id);
            if (eligible(c) && !out.contains(c)) {
                out.add(c);
            }
        }
        for (String dataId : rule.invitations()) {
            Club c = byDataId(dataId);
            if (eligible(c) && !out.contains(c)) {
                out.add(c);
            }
        }
        return out.size() > rule.chairs() ? new ArrayList<>(out.subList(0, rule.chairs())) : out;
    }

    /** The League members that lost their place at this spring's annual meeting. */
    List<Long> votedOut(LocalDate today) {
        List<Long> out = new ArrayList<>();
        CompetitionEdition ended = endedLeagueSeason(Leagues.topOf(save(), Leagues.legacyPyramid()), today.getYear());
        ReElection vote = ended != null ? ended.getReElection() : null;
        if (vote != null && vote.isHeld()) {
            for (Long id : vote.getRetiringIds()) {
                if (!vote.getElectedIds().contains(id)) {
                    out.add(id);
                }
            }
        }
        return out;
    }

    private double standing(Club club, LocalDateTime now) {
        League fl = Leagues.topOf(save(), Leagues.legacyPyramid());
        CompetitionEdition ended = endedLeagueSeason(fl, now.getYear());
        CompetitionEdition season = ended != null ? ended : new CompetitionEdition();
        return votes.standing(club, fl != null ? fl : new League(), season, now, false);
    }

    /** The AI rule: does an invited club accept? (standing and money, seeded on {@code alliance:accept:<year>:<club>}) */
    boolean accepts(Club club, boolean votedOut, LocalDateTime now) {
        double chance = ACCEPT_BASE + ACCEPT_PER_STANDING * Math.min(1.0, standing(club, now))
                + (votedOut ? VOTED_OUT_BONUS : 0.0)
                - (club.getClubBalance() != null && club.getClubBalance().signum() < 0 ? IN_DEBT_PENALTY : 0.0);
        RandomSource dice = game.random().fork("alliance:accept:" + now.getYear() + ":" + club.getId());
        return dice.nextDouble() < chance;
    }

    /** The AI rule: does a club not invited stand for an empty chair? */
    boolean stands(Club club, LocalDateTime now) {
        double chance = STAND_BASE + STAND_PER_STANDING * Math.min(1.0, standing(club, now));
        RandomSource dice = game.random().fork("alliance:stand:" + now.getYear() + ":" + club.getId());
        return dice.nextDouble() < chance;
    }

    // ------------------------------------------------------------------------------------------------ open

    void open(LocalDateTime now) {
        SaveGame save = save();
        LeagueFounding f = new LeagueFounding();
        f.setDataId(rule.dataId());
        f.setYear(now.getYear());
        f.setState(LeagueFounding.OPEN);
        f.setOpened(now);
        f.setMeeting(now.toLocalDate().plusDays(rule.replyDays()).atStartOfDay());
        save.setAllianceFounding(f);

        List<Long> votedOut = votedOut(now.toLocalDate());
        Club own = save.getCurrentClub();
        for (Club c : invitees(now.toLocalDate())) {
            f.getInvitedIds().add(c.getId());
            if (own != null && own.getId().equals(c.getId())) {
                f.setPlayerClubId(own.getId());
                f.setPlayerInvited(true);
            } else if (accepts(c, votedOut.contains(c.getId()), now)) {
                f.getAcceptedIds().add(c.getId());
            } else {
                f.getDeclinedIds().add(c.getId());
            }
        }
        // PACK-91 (D31): a club of another country (the player at Linfield) does not stand for an English chair; it
        // was elected, then the Irish League took it mid-season on 14 March 1890 with 15 Alliance games on its table
        if (own != null && f.getPlayerClubId() == null && mayStand(own, now.getYear())) {
            f.setPlayerClubId(own.getId()); // not on the list: may stand for an empty chair
        }
        Log.info(Log.ENGINE_AUTHORITY, "AllianceFounding", rule.name() + ": " + f.getInvitedIds().size()
                + " clubs invited, " + f.getAcceptedIds().size() + " AI acceptances, meeting " + f.getMeeting().toLocalDate());

        if (messages == null) {
            return;
        }
        String meeting = day(f.getMeeting());
        String invited = names(f.getInvitedIds());
        if (f.getPlayerClubId() != null) {
            boolean invitedOwn = f.isPlayerInvited();
            Message letter = message(MSG_INVITATION, MessagePriority.URGENT,
                    LanguageModLoader.format(invitedOwn ? "alliance_invite_title" : "alliance_stand_title", rule.name(),
                            f.getYear()),
                    LanguageModLoader.format(invitedOwn ? "alliance_invite_text" : "alliance_stand_text", own.getName(),
                            rule.name(), meeting, invited));
            letter.setId(save.nextLetterId());
            letter.setActionData(own.getId());
            ReplyMarks.mark(letter, f.getMeeting().toLocalDate().minusDays(1));
            f.setLetterId(letter.getId());
            messages.deliverMessage(letter);
        } else {
            messages.deliverMessage(message(MSG_NEWS, MessagePriority.NORMAL,
                    LanguageModLoader.format("alliance_news_title", rule.name(), f.getYear()),
                    LanguageModLoader.format("alliance_news_text", rule.name(), meeting, invited)));
        }
    }

    // ------------------------------------------------------------------------------------------------ the player

    /** @return the open founding that waits for the player's answer to {@code letter}, or null */
    private static LeagueFounding waiting(SaveGame save) {
        LeagueFounding f = save != null ? save.getAllianceFounding() : null;
        Club own = save != null ? save.getCurrentClub() : null;
        if (f == null || !f.isOpen() || f.getPlayerClubId() == null || own == null
                || !f.getPlayerClubId().equals(own.getId()) || f.getPlayerAnswer() != null) {
            return null;
        }
        return f;
    }

    /** @return true when the player can still answer (join / decline) */
    public static boolean canAnswer(SaveGame save) {
        return waiting(save) != null;
    }

    /** @return true when the player's club was invited (false: it may stand for an empty chair) */
    public static boolean invited(SaveGame save) {
        LeagueFounding f = save != null ? save.getAllianceFounding() : null;
        return f != null && f.isPlayerInvited();
    }

    /**
     * The player's answer to the invitation ({@link LeagueFounding#JOIN} or {@link LeagueFounding#DECLINE}).
     *
     * @return true when it was recorded (false: nothing waits for an answer, or an unknown answer)
     */
    public static boolean answer(SaveGame save, String answer) {
        LeagueFounding f = waiting(save);
        if (f == null || !(LeagueFounding.JOIN.equals(answer) || LeagueFounding.DECLINE.equals(answer))) {
            return false;
        }
        f.setPlayerAnswer(answer);
        return true;
    }

    /** @return true when the invitation letter needs nothing more (answered, held, or not this founding's letter) */
    public static boolean answered(SaveGame save, Message letter) {
        LeagueFounding f = save != null ? save.getAllianceFounding() : null;
        return f == null || letter == null || letter.getId() == null || !letter.getId().equals(f.getLetterId())
                || !f.isOpen() || f.getPlayerAnswer() != null;
    }

    // ------------------------------------------------------------------------------------------------ the meeting

    void hold(LeagueFounding f, LocalDateTime now) {
        SaveGame save = save();
        boolean committee = false;
        Club own = f.getPlayerClubId() != null ? save.getClubById(f.getPlayerClubId()) : null;
        boolean ownStands = false;
        if (own != null && eligible(own)) {
            String a = f.getPlayerAnswer();
            if (a == null && f.isPlayerInvited()) {
                a = LeagueFounding.JOIN; // no answer: the committee accepts for the club
                committee = true;
                f.setPlayerAnswer(a);
            }
            if (f.isPlayerInvited()) {
                (LeagueFounding.JOIN.equals(a) ? f.getAcceptedIds() : f.getDeclinedIds()).add(own.getId());
            } else {
                ownStands = LeagueFounding.JOIN.equals(a) && mayStand(own, f.getYear());
            }
        }
        // a club that took a League place since its answer is no founder
        f.getAcceptedIds().removeIf(id -> !eligible(save.getClubById(id)));

        int empty = Math.max(0, rule.chairs() - f.getAcceptedIds().size());
        List<Club> candidates = new ArrayList<>();
        if (empty > 0) {
            if (ownStands) {
                candidates.add(own);
            }
            for (Club c : standingCandidates(f, own)) {
                if (stands(c, now)) {
                    candidates.add(c);
                }
            }
        }
        for (Club c : candidates) {
            f.getCandidateIds().add(c.getId());
        }
        f.getElectedIds().addAll(ballot(f, candidates, empty, now));

        List<Long> members = new ArrayList<>(f.getAcceptedIds());
        members.addAll(f.getElectedIds());
        if (members.size() < rule.minimum()) {
            f.setState(LeagueFounding.LAPSED);
            Log.info(Log.ENGINE_AUTHORITY, "AllianceFounding", rule.name() + " lapses: " + members.size() + " clubs");
            if (messages != null) {
                messages.deliverMessage(message(MSG_LAPSED, f.getPlayerClubId() != null ? MessagePriority.URGENT
                        : MessagePriority.NORMAL, LanguageModLoader.format("alliance_lapsed_title", rule.name(), f.getYear()),
                        LanguageModLoader.format("alliance_lapsed_text", rule.name(), members.size(), rule.minimum())));
            }
            return;
        }
        League league = found(members, now);
        f.setState(LeagueFounding.FOUNDED);
        if (messages != null) {
            foundedLetter(f, league, members, own, committee);
        }
    }

    /** true when the club is of the Football League's country (or the League has no country yet) */
    boolean ofLeagueCountry(Club club) {
        String country = null;
        League fl = Leagues.topOf(save(), Leagues.legacyPyramid());
        if (fl != null && fl.getLeagueClubs() != null) {
            for (Club c : fl.getLeagueClubs()) {
                if (countryKey(c) != null) {
                    country = countryKey(c);
                    break;
                }
            }
        }
        return country == null || country.equals(countryKey(club));
    }

    /** The club's country by data id, else by runtime id (a country made by a save migration carries no runtime id). */
    private static String countryKey(Club c) {
        if (c == null || c.getCountry() == null) {
            return null;
        }
        if (c.getCountry().getDataId() != null) {
            return c.getCountry().getDataId();
        }
        return c.getCountry().getId() != null ? "#" + c.getCountry().getId() : null;
    }

    /**
     * FIX-ALLIANCE-AM (D31): a club not on the invitation list may stand for an empty chair: eligible, of the League's
     * country, and not an amateur club by stance ({@link ReElectionManager#amateurClub}: the data's {@code amateur} wage
     * band, no professional on its books). The old boys', university and gentlemen's sides never sought league
     * football; a club the sourced invitations name is asked still.
     */
    boolean mayStand(Club club, int year) {
        return eligible(club) && ofLeagueCountry(club) && !ReElectionManager.amateurClub(club, year);
    }

    /** Non-League clubs of the League's country with an XI and a ground, not invited, not amateur by stance, by id. */
    private List<Club> standingCandidates(LeagueFounding f, Club own) {
        List<Club> out = new ArrayList<>();
        for (Club c : save().getAllClubs()) {
            if (c == null || f.getInvitedIds().contains(c.getId()) || (own != null && own.getId().equals(c.getId()))
                    || out.contains(c)) {
                continue;
            }
            if (!mayStand(c, f.getYear())) {
                continue;
            }
            out.add(c);
        }
        out.sort(Comparator.comparing(Club::getId));
        return out;
    }

    /** The ballot for the empty chairs: the founders vote ({@link ReElectionManager#tally}); all in when few stand. */
    List<Long> ballot(LeagueFounding f, List<Club> candidates, int empty, LocalDateTime now) {
        List<Long> out = new ArrayList<>();
        if (empty <= 0 || candidates.isEmpty()) {
            return out;
        }
        if (candidates.size() <= empty) {
            for (Club c : candidates) {
                out.add(c.getId());
            }
            return out;
        }
        List<Long> ids = new ArrayList<>();
        double[] standing = new double[candidates.size()];
        for (int i = 0; i < candidates.size(); i++) {
            ids.add(candidates.get(i).getId());
            standing[i] = standing(candidates.get(i), now);
        }
        List<Club> voters = new ArrayList<>();
        for (Long id : f.getAcceptedIds()) {
            Club c = save().getClubById(id);
            if (c != null) {
                voters.add(c);
            }
        }
        int[] tally = votes.tally(ids, standing, voters, empty, -(long) f.getYear()); // "reelection:vote:-1889:<club>"
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < ids.size(); i++) {
            order.add(i);
        }
        order.sort((a, b) -> tally[a] != tally[b] ? Integer.compare(tally[b], tally[a])
                : standing[a] != standing[b] ? Double.compare(standing[b], standing[a])
                : Long.compare(ids.get(a), ids.get(b)));
        for (int k = 0; k < empty; k++) {
            out.add(ids.get(order.get(k)));
        }
        return out;
    }

    /** The league, its competition record, its first season and fixtures; the members join it. */
    League found(List<Long> members, LocalDateTime now) {
        SaveGame save = save();
        League fl = Leagues.topOf(save, Leagues.legacyPyramid());
        League league = new League();
        league.setId(save.getIdAllocator().nextId());
        league.setName(rule.name());
        league.setDataId(rule.dataId());
        league.setPyramidId(Leagues.pyramidOfDivision(rule.dataId())); // C2-05a: none for the Alliance
        league.setLevel(rule.level());
        league.setRules(CompetitionRules.createHistoricalRules());
        league.setLeagueClubs(new ArrayList<>());
        // DC-02: the league and its record carry their country explicitly (the League's, else its data's)
        league.setCountry(fl != null && fl.getCountry() != null ? fl.getCountry()
                : com.rndmodgames.futtoboru.engine.country.CountryContext.country(
                        com.rndmodgames.futtoboru.engine.country.CountryContext.of(league)));
        if (Leagues.competitionOf(save, league) == null) {
            Competition record = new Competition();
            record.setId(save.getIdAllocator().nextId());
            record.setName(rule.name());
            record.setDataId(rule.dataId());
            record.setCompetitionType(Competition.COMPETITION_LEAGUE);
            record.setCountryId(league.getCountry() != null ? league.getCountry().getId() : null);
            save.getAllLeagues().add(record);
        }
        int year = now.getYear();
        CompetitionEdition first = new CompetitionEdition();
        first.setId(save.getIdAllocator().nextId());
        first.setName(rule.name() + " " + Season.label(year));
        first.setStartDate(AuthorityManager.nextSeasonStart(year));
        first.setEndDate(SeasonCalendar.forSeason(year).leagueEnd());
        league.getEditions().add(first);
        save.getMainAuthority().getLeagues().add(league);
        for (Long id : members) {
            Club c = save.getClubById(id);
            if (c != null) {
                Leagues.join(save, league, c);
                first.getParticipantClubsIds().add(id);
                // FIX-FULLSEASON (D31): founded after the rollover, a member signs the men its new band needs
                com.rndmodgames.futtoboru.engine.contracts.ContractManager.topUpJoiningClub(save, c, now.toLocalDate(),
                        game.random().fork("alliance:join:" + year));
            }
        }
        first.setParticipantClubs(first.getParticipantClubsIds().size());
        // the first fixture list now, with the season's own dates (a club voted out of the League has played League
        // matches, so the "never scheduled yet" path of the authority would skip it)
        new LeagueFixtureGenerator(game).generateLeagueFixtures(league, first.getStartDate(), first.getEndDate());
        Log.info(Log.ENGINE_AUTHORITY, "AllianceFounding", rule.name() + " founded with " + members.size()
                + " clubs; " + first.getName() + " opens " + first.getStartDate().toLocalDate());
        return league;
    }

    // ------------------------------------------------------------------------------------------------ letters

    private void foundedLetter(LeagueFounding f, League league, List<Long> members, Club own, boolean committee) {
        CompetitionEdition first = league.getEditions().get(0);
        StringBuilder text = new StringBuilder(LanguageModLoader.format("alliance_founded_text", rule.name(),
                members.size(), names(f.getAcceptedIds()), names(f.getElectedIds()), names(f.getDeclinedIds()),
                day(first.getStartDate())));
        boolean ownIn = own != null && members.contains(own.getId());
        if (ownIn) {
            text.append("\n\n").append(LanguageModLoader.format("alliance_founded_own", own.getName(), rule.name()));
            if (committee) {
                text.append("\n\n").append(LanguageModLoader.getValue("alliance_founded_committee"));
            }
        } else if (own != null && f.getPlayerClubId() != null) {
            text.append("\n\n").append(LanguageModLoader.format("alliance_founded_out", own.getName()));
        }
        messages.deliverMessage(message(MSG_FOUNDED, ownIn ? MessagePriority.URGENT : MessagePriority.NORMAL,
                LanguageModLoader.format("alliance_founded_title", rule.name(), f.getYear()), text.toString()));
    }

    private String names(List<Long> ids) {
        List<String> out = new ArrayList<>();
        for (Long id : ids) {
            Club c = save().getClubById(id);
            out.add(c != null ? c.getName() : String.valueOf(id));
        }
        return out.isEmpty() ? LanguageModLoader.getValue("alliance_none") : String.join(", ", out);
    }

    private static String day(LocalDateTime date) {
        return MessageManager.formatDay(date.getDayOfMonth(), date.getMonthValue(), date.getYear());
    }

    private static Message message(String type, MessagePriority priority, String title, String text) {
        Message m = new Message();
        m.setCategory(MessageCategory.AUTHORITY);
        m.setMessageType(type);
        m.setPriority(priority);
        m.setTitle(title);
        m.setPlainTextMessage(text);
        m.setIsRead(false);
        m.setIsDeleted(false);
        return m;
    }
}
