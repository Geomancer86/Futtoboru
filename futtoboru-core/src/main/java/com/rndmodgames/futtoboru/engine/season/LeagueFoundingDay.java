package com.rndmodgames.futtoboru.engine.season;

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

    /** The day step ({@code leagues.founding}): every league whose founding day has come and that the game lacks. */
    public static List<League> daily(Context ctx, LocalDateTime now) {
        List<League> out = new ArrayList<>();
        if (ctx == null || ctx.game() == null || ctx.database() == null || now == null
                || ctx.game().getGameStartDate() == null || ctx.game().getMainAuthority() == null) {
            return out;
        }
        for (FoundedLeague f : ctx.database().getFoundedLeagues()) {
            if (now.isBefore(f.founded()) || !f.founded().isAfter(ctx.game().getGameStartDate())
                    || Leagues.byDataId(ctx.game(), f.competitionDataId()) != null) {
                continue;
            }
            League league = found(ctx, f, now);
            if (league != null) {
                out.add(league);
            }
        }
        return out;
    }

    /**
     * START-1892 (D31, the Scotland gap): at a new career's start, every league the data founded on or before the start
     * day (the Scottish League of 30 April 1890 in an 1892-93 start) that the start season does not open by its own
     * edition: it exists from the start, with its founders and its edition for the start season. No letter (it is
     * old news). An 1888-89 start has none, so nothing is read or drawn there.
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
                    || opensByEdition(ctx.database(), f.competitionDataId())) {
                continue;
            }
            League league = found(new Context(ctx.game(), ctx.database(), ctx.random(), null), f, start);
            if (league != null) {
                out.add(league);
            }
        }
        return out;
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
        league.setLevel(1);
        league.setRules(CompetitionRules.createHistoricalRules()); // 2-1-0; equal points by goal average (placeholder)
        league.setLeagueClubs(new ArrayList<>());
        league.setCountryDataId(f.countryDataId());
        league.setCountry(ctx.database().getCountryByDataId(f.countryDataId()));
        if (Leagues.competitionOf(save, league) == null) {
            save.getAllLeagues().add(data.copyForGame());
        }

        ClubIdentities identities = ClubIdentities.loadDefault();
        List<Club> founders = new ArrayList<>();
        for (String id : f.founders()) {
            Club club = ctx.database().getClubByDataId(id);
            if (club == null) {
                Log.error(Log.ENGINE_AUTHORITY, "LeagueFoundingDay", f.competitionDataId() + ": founder `" + id
                        + "` has no squad in the data, left out");
                continue;
            }
            if (save.addClub(club)) {
                // what every club of a new game gets on its first day (NewCareerBuilder step 12b)
                CommitteeManager.ensure(save, club, ctx.random());
                AiTactics.ensure(club, now, identities);
            }
            founders.add(club);
        }
        for (Club club : founders) {
            Leagues.join(save, league, club);
        }
        com.rndmodgames.futtoboru.engine.club.ClubStature.ensureAll(save, ctx.database().getGameData());

        // START-1892: a league older than the career plays the start season, not its first one
        LocalDateTime from = now.isAfter(f.founded()) ? now : f.founded();
        int year = firstSeason(from.toLocalDate(), f.countryDataId());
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
        new LeagueFixtureGenerator(save).generateLeagueFixtures(league, first.getStartDate(), first.getEndDate());
        Log.info(Log.ENGINE_AUTHORITY, "LeagueFoundingDay", league.getName() + " founded on " + now.toLocalDate()
                + " with " + founders.size() + " clubs; " + first.getName() + " opens " + first.getStartDate().toLocalDate());

        if (ctx.messages() != null) {
            List<String> names = new ArrayList<>();
            for (Club club : founders) {
                names.add(club.getName());
            }
            Message m = new Message();
            m.setCategory(MessageCategory.AUTHORITY);
            m.setMessageType(MSG_FOUNDED);
            m.setPriority(MessagePriority.NORMAL);
            m.setTitle(LanguageModLoader.format("league_founded_title", league.getName(), now.getYear()));
            m.setPlainTextMessage(LanguageModLoader.format("league_founded_text", league.getName(), founders.size(),
                    String.join(", ", names), MessageManager.formatDay(first.getStartDate().getDayOfMonth(),
                            first.getStartDate().getMonthValue(), first.getStartDate().getYear())));
            m.setIsRead(false);
            m.setIsDeleted(false);
            ctx.messages().deliverMessage(m);
        }
        return league;
    }
}
