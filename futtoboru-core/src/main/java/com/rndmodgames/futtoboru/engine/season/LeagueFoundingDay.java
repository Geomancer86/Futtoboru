package com.rndmodgames.futtoboru.engine.season;

import com.rndmodgames.futtoboru.engine.messages.LetterTokens;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.CompetitionRules;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.engine.committee.CommitteeManager;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.team.AiTactics;
import com.rndmodgames.futtoboru.engine.tactics.ClubIdentities;
import com.rndmodgames.futtoboru.engine.temporal.LeagueFixtureGenerator;
import com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar;
import com.rndmodgames.futtoboru.game.GameSession;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.FoundedLeague;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * SCO-1890 (D58, D60 P2): a league founded during the game by its data (competitions.json {@code founded} +
 * {@code founders}), not by a rule like the Alliance: on its founding day its founders enter the world (their squads
 * were built by the loader as of that day), the league joins the game with its first season on its own country's
 * calendar ({@code season.json countryCalendars}: Scotland's 16 August 1890 to 9 May 1891) and its fixtures. From then
 * on the authority plays it like any league (AI only: the player stays in England). The Scottish League of 30 April
 * 1890 is the first. Nothing here draws a random number; the founders' committees fork the root by club. Before the
 * founding day nothing is read, so a game that has not reached it is the game it was (England's 1888-90 goldens).
 */
public final class LeagueFoundingDay {

    public static final String MSG_FOUNDED = "LEAGUE_FOUNDED";

    private LeagueFoundingDay() {
    }

    /**
     * What a founding needs (RF-02: passed in, not looked up).
     *
     * @param game     the game being played
     * @param database the database the game plays on (the founders' clubs, the competition records)
     * @param random   the root random source (the founders' committees fork it by club)
     * @param messages where the news letter goes, or null (tests)
     */
    public record Context(SaveGame game, DatabaseLoader database, RandomSource random, MessageManager messages) {

        /** The context of the session's game, as the day loop builds it. */
        public static Context of(GameSession session, RandomSource random, MessageManager messages) {
            return new Context(session.getGame(), session.database(), random, messages);
        }
    }

    /**
     * The day step ({@code leagues.founding}): every league whose founding day has come and that the game lacks.
     * FIX-ARG-DOUBLE: a career whose start season opens the league by its own edition (Argentina 1893, founded 21
     * February 1893) never founds it again: the edition's league is it, under its season name.
     */
    public static List<League> daily(Context ctx, LocalDateTime now) {
        List<League> out = new ArrayList<>();
        if (ctx == null || ctx.game() == null || ctx.database() == null || now == null
                || ctx.game().getGameStartDate() == null || ctx.game().getMainAuthority() == null) {
            return out;
        }
        for (FoundedLeague f : ctx.database().getFoundedLeagues()) {
            if (now.isBefore(f.founded()) || !f.founded().isAfter(ctx.game().getGameStartDate())
                    || !selected(ctx.game(), f.countryDataId()) // DC-03c: a country the career did not tick has no league
                    || Leagues.byDataId(ctx.game(), f.competitionDataId()) != null
                    || splitTournament(f) // FIX-ARGREV-07: played inside its league's year, never founded empty
                    || opensByEdition(ctx.database(), f.competitionDataId()) // FIX-ARG-DOUBLE: started with it
                    || replacedBy(ctx.database(), f.competitionDataId(), now) // FOUND-DIV3: taken over
                    || dissolvedBy(ctx.database(), f.competitionDataId(), now)) { // ARG-PLAY-8: its body is gone
                continue;
            }
            League replaced = f.replaces() != null ? Leagues.byDataId(ctx.game(), f.replaces()) : null;
            League league = replaced != null ? takeOver(ctx, f, replaced, now) : found(ctx, f, now);
            if (league != null) {
                out.add(league);
            }
        }
        // SCO-CUP: a country's own cup (the Scottish Cup) joins the game once its clubs are in the world; an older
        // save that has them already gets it the same way
        com.rndmodgames.futtoboru.engine.cup.NationalCups.join(ctx.game(), ctx.database());
        return out;
    }

    /**
     * FIX-ARGREV-07 (D31): a split year's tournament (the Metropolitano, the Nacional: the manifest's split block) has
     * a founding day in its record but is played inside its league's edition ({@link SplitYear}); founding it made a
     * second, empty league ("formed today by 0 clubs") that the Competitions page listed beside the real table.
     */
    static boolean splitTournament(FoundedLeague f) {
        return f.founders().isEmpty()
                && com.rndmodgames.futtoboru.engine.foreign.ForeignLeagues.splitLeagueOf(f.competitionDataId()) != null;
    }

    /**
     * START-1892 (D31, the Scotland gap): at a new career's start, every league the data founded on or before the start
     * day (the Scottish League of 30 April 1890 in an 1892-93 start) that the start season does not open by its own
     * edition: it exists from the start, with its founders and its edition for the start season. No letter (it is
     * old news). An 1888-89 start has none, so nothing is read or drawn there. PLAY65-01: only a league founded
     * within {@link #FOUNDING_REACH_YEARS} of the start ({@link #withinReach}).
     */
    public static List<League> atStart(Context ctx) {
        List<League> out = new ArrayList<>();
        if (ctx == null || ctx.game() == null || ctx.database() == null || ctx.game().getGameStartDate() == null
                || ctx.game().getMainAuthority() == null) {
            return out;
        }
        LocalDateTime start = ctx.game().getGameStartDate();
        for (FoundedLeague f : ctx.database().getFoundedLeagues()) {
            if (f.founded().isAfter(start) || Leagues.byDataId(ctx.game(), f.competitionDataId()) != null
                    || splitTournament(f) // FIX-ARGREV-07
                    || !selected(ctx.game(), f.countryDataId()) // DC-03c
                    || opensByEdition(ctx.database(), f.competitionDataId())
                    || replacedBy(ctx.database(), f.competitionDataId(), start)
                    || f.replaces() != null // FOUND-DIV3: a take-over is a day of play, never a start
                    || !withinReach(f, start) // PLAY65-01: its founders no longer stand for it
                    || dissolvedBy(ctx.database(), f.competitionDataId(), start)) { // ARG-PLAY-8: its body is gone
                continue;
            }
            League league = found(new Context(ctx.game(), ctx.database(), ctx.random(), null), f, start);
            if (league != null) {
                out.add(league);
            }
        }
        com.rndmodgames.futtoboru.engine.cup.NationalCups.join(ctx.game(), ctx.database()); // SCO-CUP
        return out;
    }

    /**
     * DC-03c (D80): true when the league's country is one the career selected (any country, from data). A game with no
     * selected countries recorded (a bare test game) and a league of no country are not filtered.
     */
    public static boolean selected(SaveGame game, String countryDataId) {
        if (game == null || countryDataId == null || game.getSelectedCountries() == null
                || game.getSelectedCountries().isEmpty()) {
            return true;
        }
        for (com.rndmodgames.futtoboru.data.Country c : game.getSelectedCountries()) {
            if (c != null && countryDataId.equals(c.getDataId())) {
                return true;
            }
        }
        return false;
    }

    /**
     * PLAY65-01 (placeholder, D30): how long after its founding a league can still be built at a start from its
     * founders. Within it the founders stand for the league (the Scottish League of 1890 in an 1892-93 start, the 1894
     * Southern League in a 1919-20 one, every start before 1930 as before); beyond it they do not: a 1965-66 start
     * built the Third Division North of 1921 (gone in 1958), the 1894 Southern League and the 1890 Irish League from
     * their founders, playing beside the four divisions of the pack. Such a league waits for an edition of its own.
     */
    static final int FOUNDING_REACH_YEARS = 40;

    /** PLAY65-01: true when the league was founded no more than {@link #FOUNDING_REACH_YEARS} before {@code start} */
    public static boolean withinReach(FoundedLeague f, LocalDateTime start) {
        return !f.founded().plusYears(FOUNDING_REACH_YEARS).isBefore(start);
    }

    /**
     * ARG-PLAY-8: true when the body that runs the competition was dissolved on or before {@code day} (the 1891
     * Argentine Association Football League, founded 7 March 1891 and gone in 1892): an 1893 start never founds it.
     */
    public static boolean dissolvedBy(DatabaseLoader db, String competitionDataId, LocalDateTime day) {
        LocalDate gone = db.getCompetitionDissolved(competitionDataId);
        return gone != null && day != null && !gone.isAfter(day.toLocalDate());
    }

    /**
     * FOUND-DIV3: true when another founded league took the competition over on or before {@code day} (the Third
     * Division of 1920 became the Third Division South in 1921): a 1925-26 start never founds the old one again.
     */
    static boolean replacedBy(DatabaseLoader db, String competitionDataId, LocalDateTime day) {
        for (FoundedLeague other : db.getFoundedLeagues()) {
            if (competitionDataId.equals(other.replaces()) && !other.founded().isAfter(day)) {
                return true;
            }
        }
        return false;
    }

    /** true when the start season has a data edition of the competition (its creation script makes the league) */
    private static boolean opensByEdition(DatabaseLoader db, String competitionDataId) {
        Competition c = db.getCompetitionByDataId(competitionDataId);
        if (c == null || c.getEditions() == null) {
            return false;
        }
        for (CompetitionEdition e : c.getEditions()) {
            if (db.isPlayEdition(e)) {
                return true;
            }
        }
        return false;
    }

    /**
     * The first season a league founded on {@code founded} plays: the country's season whose opening day is on or after
     * the founding (30 April 1890 is in Scotland's 1889-90 by date; its first season is 1890-91).
     */
    public static int firstSeason(LocalDate founded, String country) {
        int year = SeasonCalendar.startYearOf(founded, country);
        return SeasonCalendar.forSeason(year, country).leagueOpening().isBefore(founded) ? year + 1 : year;
    }

    /** The league, its competition record, its founders in the world, its first season and its fixtures. */
    static League found(Context ctx, FoundedLeague f, LocalDateTime now) {
        SaveGame save = ctx.game();
        Competition data = ctx.database().getCompetitionByDataId(f.competitionDataId());
        if (data == null) {
            Log.error(Log.ENGINE_AUTHORITY, "LeagueFoundingDay", "no competition `" + f.competitionDataId() + "`");
            return null;
        }
        League league = new League();
        league.setId(save.getIdAllocator().nextId());
        league.setName(data.getName());
        league.setDataId(f.competitionDataId());
        // FOUND-DIV3 / C2-05a: the division's level and pyramid from pyramids.json (the Third Division level 3)
        Integer dataLevel = Leagues.pyramidLevel(f.competitionDataId());
        league.setPyramidId(Leagues.pyramidOfDivision(f.competitionDataId()));
        league.setLevel(dataLevel != null ? dataLevel : 1);
        // C2-06: the competition's dated `table` block; 2-1-0 and goal average (placeholder) without one
        league.setRules(com.rndmodgames.futtoboru.engine.era.TableRules.leagueRules(now.toLocalDate(),
                f.competitionDataId(), CompetitionRules.createHistoricalRules()));
        league.setLeagueClubs(new ArrayList<>());
        league.setCountryDataId(f.countryDataId());
        league.setCountry(ctx.database().getCountryByDataId(f.countryDataId()));
        if (Leagues.competitionOf(save, league) == null) {
            save.getAllLeagues().add(data.copyForGame());
        }

        // START-1892: a league older than the career plays the start season, not its first one
        LocalDateTime from = now.isAfter(f.founded()) ? now : f.founded();
        int year = firstSeason(from.toLocalDate(), f.countryDataId());
        List<Club> founders = enter(ctx, f, league, year, now);
        SeasonCalendar calendar = SeasonCalendar.forSeason(year, f.countryDataId());
        CompetitionEdition first = new CompetitionEdition();
        first.setId(save.getIdAllocator().nextId());
        first.setName(league.getName() + " " + calendar.label());
        first.setStartDate(calendar.leagueOpening().atStartOfDay());
        first.setEndDate(calendar.leagueEnd());
        for (Club club : founders) {
            first.getParticipantClubsIds().add(club.getId());
        }
        first.setParticipantClubs(first.getParticipantClubsIds().size());
        league.getEditions().add(first);
        save.getMainAuthority().getLeagues().add(league);
        fillShort(ctx, founders, year, now);
        new LeagueFixtureGenerator(save).generateLeagueFixtures(league, first.getStartDate(), first.getEndDate());
        List<Club> outside = enterLeagueless(ctx, f, year, now);
        fillShort(ctx, outside, year, now);
        Log.info(Log.ENGINE_AUTHORITY, "LeagueFoundingDay", league.getName() + " founded on " + now.toLocalDate()
                + " with " + founders.size() + " clubs; " + first.getName() + " opens " + first.getStartDate().toLocalDate());

        if (ctx.messages() != null && !founders.isEmpty()) { // REV-NAC67-B: a stage with no founders (the Reclasificatorio) sends no "0 clubs" letter
            List<String> names = new ArrayList<>();
            for (Club club : founders) {
                names.add(club.getName());
            }
            Message m = new Message();
            m.setCategory(MessageCategory.AUTHORITY);
            m.setMessageType(MSG_FOUNDED);
            m.setPriority(MessagePriority.NORMAL);
            m.setTitle(LanguageModLoader.format("league_founded_title", league.getName(), now.getYear()));
            LetterTokens.set(m, LanguageModLoader.format("league_founded_text", LetterTokens.league(league, league.getName()), founders.size(),
                    String.join(", ", names), MessageManager.formatDay(first.getStartDate().getDayOfMonth(),
                            first.getStartDate().getMonthValue(), first.getStartDate().getYear())));
            m.setIsRead(false);
            m.setIsDeleted(false);
            ctx.messages().deliverMessage(m);
        }
        return league;
    }

    // ------------------------------------------------------------------------------------------------ FOUND-DIV3

    /** Days before its founding a league's founding holds back the next season of a league it takes clubs from. */
    static final int HOLD_DAYS = 120;

    /**
     * FOUND-DIV3: the founders who enter the league, in data order, and what every club of a new game gets on its
     * first day. A founder not in the world is made from its club record ({@link DatabaseLoader#foundingClubFromRecord},
     * its men signed by {@link #fillShort} once the league is in the game). A founder playing in a higher league of
     * the same country stays there (in-game it was not voted out or relegated as it was in history); its place goes
     * to a club that came down this summer or lost the vote ({@link #cameDown}). The player's club is treated
     * like any other.
     */
    static List<Club> enter(Context ctx, FoundedLeague f, League league, int year, LocalDateTime now) {
        SaveGame save = ctx.game();
        int level = league.getLevel() != null ? league.getLevel() : 1;
        List<Club> founders = new ArrayList<>();
        int stayed = 0;
        for (String id : f.founders()) {
            Club club = ctx.database().getClubByDataId(id);
            // FIX-SOAK175: a founder already in the game (Linfield, in the world from the 1888 start) joins as the game's own
            // club object, never the database's copy: the league listed the copy, so its table read the copy's
            // points (0) while the matches scored the game's club, and the save (by id) loaded the other table
            Club inGame = club != null ? save.getClubById(club.getId()) : null;
            if (inGame == null) {
                inGame = ClubArrivals.inGame(save, id); // CLUB-ARRIVALS: it arrived earlier as a non-league club
            }
            if (inGame != null) {
                club = inGame;
            }
            if (club == null) {
                club = ctx.database().foundingClubFromRecord(id, year, save.getIdAllocator());
            }
            if (club == null) {
                Log.error(Log.ENGINE_AUTHORITY, "LeagueFoundingDay", f.competitionDataId() + ": founder `" + id
                        + "` has no record in the data, left out");
                continue;
            }
            League now0 = Leagues.of(save, club);
            if (now0 != null && now0 != league && higher(save, now0, league, level)) {
                Log.info(Log.ENGINE_AUTHORITY, "LeagueFoundingDay", f.competitionDataId() + ": " + club.getName()
                        + " stays in the " + now0.getName());
                stayed++;
                continue;
            }
            if (!founders.contains(club)) {
                founders.add(club);
            }
        }
        for (Club club : cameDown(save, league, level)) {
            if (stayed <= 0) {
                break;
            }
            if (!founders.contains(club)) {
                founders.add(club);
                stayed--;
            }
        }
        ClubIdentities identities = ClubIdentities.loadDefault();
        for (Club club : founders) {
            if (save.getClubById(club.getId()) == null) {
                leaveMenInGame(save, club);
            }
            if (save.addClub(club)) {
                // what every club of a new game gets on its first day (NewCareerBuilder step 12b)
                CommitteeManager.ensure(save, club, ctx.random());
                AiTactics.ensure(club, now, identities);
            }
        }
        PyramidSeason.assignByData(save, league, founders); // C2-07: `assign by: data`, the record's clubs
        com.rndmodgames.futtoboru.engine.club.ClubStature.ensureAll(save, ctx.database().getGameData());
        return founders;
    }

    /**
     * PACK-89 (producer's pick): the country's clubs that were not founders (competitions.json {@code leaguelessClubs}:
     * Queen's Park, Hibernian... in 1890) enter the world the same day, outside the league: no table row, but grounds,
     * squads, committees, friendlies, local cups and finances like every AI club (D31). Only clubs with a squad in the
     * data (built by the loader as of the day) enter; a club already in the world or in a league is left as it is.
     */
    static List<Club> enterLeagueless(Context ctx, FoundedLeague f, int year, LocalDateTime now) {
        SaveGame save = ctx.game();
        List<Club> out = new ArrayList<>();
        ClubIdentities identities = null;
        for (String id : f.leagueless()) {
            Club club = ctx.database().getClubByDataId(id);
            if (club == null || f.founders().contains(id) || out.contains(club) || Leagues.of(save, club) != null) {
                continue;
            }
            if (save.getClubById(club.getId()) == null) {
                leaveMenInGame(save, club);
            }
            if (save.addClub(club)) {
                if (identities == null) {
                    identities = ClubIdentities.loadDefault();
                }
                CommitteeManager.ensure(save, club, ctx.random());
                AiTactics.ensure(club, now, identities);
                out.add(club);
            }
        }
        if (!out.isEmpty()) {
            com.rndmodgames.futtoboru.engine.club.ClubStature.ensureAll(save, ctx.database().getGameData());
            Log.info(Log.ENGINE_AUTHORITY, "LeagueFoundingDay", out.size() + " " + f.countryDataId()
                    + " clubs outside the " + f.competitionDataId() + " enter the world on " + now.toLocalDate());
        }
        return out;
    }

    /**
     * FIX-DOUBLEREG (D31): a club entering the world from the data brings its squad as of the day, but a man of it
     * already in the game (registered at a club that arrived earlier, CLUB-ARRIVALS, or a free agent) stays where the
     * save has him: he leaves this club's squad with its contract, never two registrations (John Waterston, at St
     * Bernard's from its 1889 arrival, is also in Hearts' 1890 squad). {@link #fillShort} tops a squad left short up. A
     * pack man waiting in a pool as a candidate joins his club instead, as an arrival's does.
     *
     * @return how many men were left out
     */
    static int leaveMenInGame(SaveGame save, Club club) {
        if (club.getPlayers() == null || club.getPlayers().isEmpty()) {
            return 0;
        }
        java.util.Set<Long> taken = new java.util.HashSet<>();
        if (save.getAllClubs() != null) {
            for (Club c : save.getAllClubs()) {
                if (c != null && c != club && c.getPlayers() != null) {
                    for (com.rndmodgames.futtoboru.data.Player p : c.getPlayers()) {
                        if (p != null && p.getId() != null) {
                            taken.add(p.getId());
                        }
                    }
                }
            }
        }
        if (save.getFreeAgents() != null) {
            for (com.rndmodgames.futtoboru.data.Player p : save.getFreeAgents()) {
                if (p != null && p.getId() != null) {
                    taken.add(p.getId());
                }
            }
        }
        List<com.rndmodgames.futtoboru.data.Player> out = new ArrayList<>();
        for (com.rndmodgames.futtoboru.data.Player p : club.getPlayers()) {
            if (p != null && p.getId() != null && taken.contains(p.getId())) {
                out.add(p);
            }
        }
        for (com.rndmodgames.futtoboru.data.Player p : out) {
            club.getPlayers().remove(p);
            club.getPlayerContracts().removeIf(k -> p.getId().equals(k.getPlayerId()));
            Log.info(Log.ENGINE_AUTHORITY, "LeagueFoundingDay", club.getName() + ": " + p.getId()
                    + " is already registered in the game, left out of its squad");
        }
        java.util.Set<Long> joining = new java.util.HashSet<>();
        for (com.rndmodgames.futtoboru.data.Player p : club.getPlayers()) {
            if (p != null && p.getId() != null) {
                joining.add(p.getId());
            }
        }
        if (save.getCandidates() != null) {
            save.getCandidates().removeIf(c -> c != null && c.getPlayer() != null
                    && joining.contains(c.getPlayer().getId()));
        }
        return out.size();
    }

    /**
     * true when {@code other} is a league of the same country above {@code level} (a smaller number).
     * FIX-DIV3-SOUTHERN (D31): when the founded league stands in a pyramid, only a league of that pyramid outranks it:
     * a league outside it (the 1894 Southern League a 1919-20 start builds from its founders, level 1 of its own) never
     * holds a founder back, as the Southern League's clubs left it en bloc for the Third Division in 1920.
     */
    private static boolean higher(SaveGame save, League other, League league, int level) {
        String a = other.getCountryDataId();
        String b = league.getCountryDataId();
        boolean sameCountry = a == null || b == null || a.equals(b);
        String pyramid = Leagues.pyramidOf(save, league);
        if (pyramid != null && !pyramid.equals(Leagues.pyramidOf(save, other))) {
            return false;
        }
        return sameCountry && Leagues.levelOf(save, other) < level;
    }

    /**
     * FOUND-DIV3: the clubs that came down from a higher league of the country after its season just finished, bottom
     * first: those its re-election voted out (now in no league), those relegated to a league of this level (now in
     * another league of the level: in-game the club relegated into the Third in 1921 takes Stockport County's place in
     * the North), then the clubs that applied at its meeting and lost (in no league), in the vote's order.
     */
    static List<Club> cameDown(SaveGame save, League league, int level) {
        List<Long> ids = new ArrayList<>();
        List<Integer> places = new ArrayList<>();
        for (League higher : Leagues.all(save)) {
            if (higher == league || !higher(save, higher, league, level)) {
                continue;
            }
            CompetitionEdition last = null;
            for (CompetitionEdition e : higher.getEditions()) {
                if (e != null && e.getStartDate() != null && !e.getFinalStandings().isEmpty()
                        && (last == null || e.getStartDate().isAfter(last.getStartDate()))) {
                    last = e;
                }
            }
            if (last == null) {
                continue;
            }
            com.rndmodgames.futtoboru.data.ReElection vote = last.getReElection();
            if (vote != null && vote.isHeld()) {
                for (Long id : vote.getRetiringIds()) {
                    Club c = save.getClubById(id);
                    if (!vote.getElectedIds().contains(id) && c != null && Leagues.of(save, c) == null) {
                        ids.add(id);
                        places.add(placeOf(last, id));
                    }
                }
                // then the clubs that applied and lost (in no league, wanting League football), in the vote's order
                for (Long id : vote.getApplicantIds()) {
                    Club c = save.getClubById(id);
                    if (!vote.getElectedIds().contains(id) && c != null && Leagues.of(save, c) == null
                            && !ids.contains(id)) {
                        ids.add(id);
                        places.add(0);
                    }
                }
            }
            com.rndmodgames.futtoboru.data.TestMatchSeries moves = last.getTestMatches();
            if (moves != null && moves.isApplied()) {
                for (com.rndmodgames.futtoboru.data.TestMatchTie t : moves.getTies()) {
                    Long id = t.getFirstClubId();
                    Club c = id != null && !id.equals(t.getWinnerId()) ? save.getClubById(id) : null;
                    League in = c != null ? Leagues.of(save, c) : null;
                    if (in != null && in != league && Leagues.levelOf(save, in) == level && !ids.contains(id)) {
                        ids.add(id);
                        places.add(placeOf(last, id));
                    }
                }
            }
        }
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < ids.size(); i++) {
            order.add(i);
        }
        order.sort((x, y) -> Integer.compare(places.get(y), places.get(x))); // the bottom club first
        List<Club> out = new ArrayList<>();
        for (int i : order) {
            out.add(save.getClubById(ids.get(i)));
        }
        return out;
    }

    private static int placeOf(CompetitionEdition e, Long clubId) {
        for (com.rndmodgames.futtoboru.data.LeagueStandingRow row : e.getFinalStandings()) {
            if (clubId.equals(row.getClubId())) {
                return row.getPosition() != null ? row.getPosition() : 0;
            }
        }
        return 0;
    }

    /** FOUND-DIV3: a founder with fewer than eleven men (one made from its record has none) signs them by the rule. */
    static void fillShort(Context ctx, List<Club> founders, int year, LocalDateTime now) {
        if (ctx.random() == null) {
            return;
        }
        for (Club club : founders) {
            if (club.getPlayers().size() < 11) {
                int n = com.rndmodgames.futtoboru.engine.contracts.ContractManager.fillFoundingClub(ctx.game(), club,
                        year, now.toLocalDate(), ctx.random());
                Log.info(Log.ENGINE_AUTHORITY, "LeagueFoundingDay", club.getName() + " signed " + n
                        + " men to found its League side");
            }
        }
    }

    /**
     * FOUND-DIV3: a league founded by taking another over on its day (the Third Division South of 1921 takes over the
     * Third Division of 1920): the league keeps its clubs, editions and history, takes the new competition's name,
     * id and level, and its founders join it (Aberdare Athletic and Charlton Athletic). Its next season is made by the
     * authority as any league's, now with them ({@link #holdsNextSeason} kept it back until today).
     */
    static League takeOver(Context ctx, FoundedLeague f, League league, LocalDateTime now) {
        SaveGame save = ctx.game();
        Competition data = ctx.database().getCompetitionByDataId(f.competitionDataId());
        if (data == null) {
            Log.error(Log.ENGINE_AUTHORITY, "LeagueFoundingDay", "no competition `" + f.competitionDataId() + "`");
            return null;
        }
        String was = league.getName();
        league.setName(data.getName());
        league.setDataId(f.competitionDataId());
        league.setPyramidId(Leagues.pyramidOfDivision(f.competitionDataId())); // C2-05a
        Integer dataLevel = Leagues.pyramidLevel(f.competitionDataId());
        if (dataLevel != null) {
            league.setLevel(dataLevel);
        }
        if (Leagues.competitionOf(save, league) == null) {
            save.getAllLeagues().add(data.copyForGame());
        }
        int year = firstSeason(now.toLocalDate(), f.countryDataId());
        List<Club> joined = enter(ctx, f, league, year, now);
        fillShort(ctx, joined, year, now);
        Log.info(Log.ENGINE_AUTHORITY, "LeagueFoundingDay", was + " becomes the " + league.getName() + " on "
                + now.toLocalDate() + "; " + joined.size() + " clubs join, " + league.getLeagueClubs().size() + " in all");
        if (ctx.messages() != null) {
            List<String> names = new ArrayList<>();
            for (Club club : joined) {
                names.add(club.getName());
            }
            Message m = new Message();
            m.setCategory(MessageCategory.AUTHORITY);
            m.setMessageType(MSG_FOUNDED);
            m.setPriority(MessagePriority.NORMAL);
            m.setTitle(LanguageModLoader.format("league_renamed_title", was, league.getName()));
            LetterTokens.set(m, LanguageModLoader.format("league_renamed_text", was, LetterTokens.league(league, league.getName()),
                    String.join(", ", names)));
            m.setIsRead(false);
            m.setIsDeleted(false);
            ctx.messages().deliverMessage(m);
        }
        return league;
    }

    /**
     * FOUND-DIV3: true while a league founded during the game is due within {@link #HOLD_DAYS} days (up to and
     * including its day: the authority's step runs before the founding's) and will take clubs from {@code league}
     * (a founder plays in it, or it takes it over): the league's next season waits for it, so its fixtures are made
     * with the clubs it keeps (the Third Division's 1921-22, after Grimsby Town left for the North).
     */
    public static boolean holdsNextSeason(SaveGame game, DatabaseLoader db, League league, LocalDateTime now) {
        if (game == null || db == null || league == null || now == null || game.getGameStartDate() == null) {
            return false;
        }
        String id = Leagues.dataIdOf(game, league);
        for (FoundedLeague f : db.getFoundedLeagues()) {
            if (!f.founded().isAfter(game.getGameStartDate()) || now.toLocalDate().isAfter(f.founded().toLocalDate())
                    || now.isBefore(f.founded().minusDays(HOLD_DAYS))
                    || Leagues.byDataId(game, f.competitionDataId()) != null
                    || opensByEdition(db, f.competitionDataId())) { // FIX-ARG-DOUBLE: never founded again
                continue;
            }
            if (id != null && id.equals(f.replaces())) {
                return true;
            }
            for (String founder : f.founders()) {
                Club c = db.getClubByDataId(founder);
                if (c != null && Leagues.lists(league, c)) {
                    return true;
                }
            }
        }
        return false;
    }
}
