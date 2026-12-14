package com.rndmodgames.futtoboru.engine.season;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.committee.CommitteeManager;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.tactics.ClubIdentities;
import com.rndmodgames.futtoboru.engine.team.AiTactics;
import com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar;
import com.rndmodgames.futtoboru.game.GameSession;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * CLUB-ARRIVALS (WORLD_DIVERGENCE §6, SEASON_PACKS §5): the clubs a later season pack lists (its {@code squads.json})
 * that the running career does not have enter it as non-league clubs: on their founding day ({@code clubs.json}
 * {@code foundedOn}, Sheffield United 22 March 1889) or, with no day known, at the pack's handover (its season's
 * {@code start}, 1 April). Each comes with its ground and its pack men (a man already in the game stays where the save
 * has him), topped up to an XI and the band's minimum by the rule every club short of men follows (free agents, else
 * generated local men). From then on it is a club like any other: it may apply to the Alliance or the League and the
 * save's own votes decide (D17). The player's world and the AI's alike (D31); only clubs of the career's selected
 * countries, and never a founder of a league founded later (it enters with its league, SCO-1890).
 *
 * <p>The day's arrivals make one news letter ("A new club, Liverpool, has been formed at Anfield"), which the paper
 * prints under "New clubs". An older save picks up, at load, every arrival whose day it has passed, with one "clubs
 * formed since" item ({@link #catchUp}). Nothing is read before the first arrival day, so a game that has not reached
 * it is the game it was.
 */
public final class ClubArrivals {

    /** The day's news letter of the clubs formed (the paper prints its lines). */
    public static final String MSG_ARRIVED = "CLUB_ARRIVED";
    /** The one item an older save gets at load for the clubs formed since its day. */
    public static final String MSG_SINCE = "CLUBS_FORMED_SINCE";

    private ClubArrivals() {
    }

    /**
     * One club due to enter.
     *
     * @param clubDataId  the club's data id
     * @param squadSeason the data season whose squad it brings (the first later season listing it)
     * @param seasonYear  that season's start year
     * @param day         the day it enters
     * @param founded     the year it was founded, or null
     * @param country     C2-15: the club's country (data id), whose calendar reckons its seasons; null = England's
     */
    public record Arrival(String clubDataId, String squadSeason, int seasonYear, LocalDate day, Integer founded,
            String country) {
    }

    /**
     * What an arrival needs (RF-02: passed in).
     *
     * @param messages where the news goes, or null (tests)
     */
    public record Context(SaveGame game, DatabaseLoader database, RandomSource random, Consumer<Message> messages) {

        /** The context of the session's game, as the day loop builds it. */
        public static Context of(GameSession session, RandomSource random, MessageManager messages) {
            return new Context(session.getGame(), session.database(), random,
                    messages != null ? messages::deliverMessage : null);
        }
    }

    private record Cache(GameData data, LocalDateTime start, Set<String> countries, List<Arrival> list) {
    }

    private static volatile Cache cache;

    // ------------------------------------------------------------------------------------------------- the list

    /** The arrivals of this game's world, by day (data order within a day). */
    public static List<Arrival> arrivals(SaveGame game, DatabaseLoader db) {
        if (game == null || db == null || db.getGameData() == null || game.getGameStartDate() == null) {
            return List.of();
        }
        Set<String> countries = new HashSet<>();
        if (game.getSelectedCountries() != null) {
            for (Country c : game.getSelectedCountries()) {
                if (c != null && c.getDataId() != null) {
                    countries.add(c.getDataId());
                }
            }
        }
        Cache c = cache;
        if (c != null && c.data() == db.getGameData() && c.start().equals(game.getGameStartDate())
                && c.countries().equals(countries)) {
            return c.list();
        }
        List<Arrival> list = compute(db, game.getGameStartDate(), countries);
        cache = new Cache(db.getGameData(), game.getGameStartDate(), countries, list);
        return list;
    }

    static List<Arrival> compute(DatabaseLoader db, LocalDateTime start, Set<String> countries) {
        GameData data = db.getGameData();
        List<DataRecord> seasons = new ArrayList<>();
        for (DataRecord s : data.all(GameData.SEASON)) {
            if (s.has("start") && LocalDateTime.parse(s.str("start")).isAfter(start)) {
                seasons.add(s);
            }
        }
        seasons.sort(Comparator.comparing(s -> LocalDateTime.parse(s.str("start"))));
        Set<String> seen = new HashSet<>(); // the start season's clubs are in the world from the first day
        if (db.getStartSeason() != null) {
            for (DataRecord sq : data.records("squad", db.getStartSeason())) {
                DataRecord club = data.get(GameData.CLUB, sq.ref("club"));
                if (club != null) {
                    seen.add(club.id());
                }
            }
        }
        List<Arrival> out = new ArrayList<>();
        for (DataRecord s : seasons) {
            LocalDate handover = LocalDateTime.parse(s.str("start")).toLocalDate();
            for (DataRecord sq : data.records("squad", s.id())) {
                DataRecord club = data.get(GameData.CLUB, sq.ref("club"));
                if (club == null || !seen.add(club.id()) || !countries.contains(club.ref("country"))
                        || db.entersLater(club.id()) || db.entersWithItsLeague(club.id())) { // ARG-PLAY-7
                    continue;
                }
                String country = club.ref("country");
                int year = SeasonCalendar.dataSeasonOf(handover, country); // C2-15: the club's calendar
                LocalDate day = handover;
                if (club.has("foundedOn")) {
                    LocalDate on = LocalDate.parse(club.str("foundedOn"));
                    if (on.isAfter(start.toLocalDate())) {
                        day = on;
                    }
                }
                out.add(new Arrival(club.id(), s.id(), year, day, club.integer("founded"), country));
            }
        }
        out.sort(Comparator.comparing(Arrival::day)); // stable: data order within a day
        return out;
    }

    // ------------------------------------------------------------------------------------------------- the day

    /** The day step ({@code clubs.arrivals}): every arrival due on or before {@code now} that the game lacks. */
    public static List<Club> daily(Context ctx, LocalDateTime now) {
        return due(ctx, now, false);
    }

    /**
     * At load: an older save takes in every club whose arrival day it has passed, with one "clubs formed since" item
     * (no letter per club). A save the day loop kept up to date has none, so loading it changes nothing.
     */
    public static List<Club> catchUp(Context ctx) {
        return ctx == null || ctx.game() == null ? List.of() : due(ctx, ctx.game().getGameDate(), true);
    }

    private static List<Club> due(Context ctx, LocalDateTime now, boolean atLoad) {
        List<Club> out = new ArrayList<>();
        if (ctx == null || ctx.game() == null || ctx.database() == null || now == null || ctx.random() == null) {
            return out;
        }
        List<Arrival> all = arrivals(ctx.game(), ctx.database());
        LocalDate today = now.toLocalDate();
        if (all.isEmpty() || all.get(0).day().isAfter(today)) {
            return out;
        }
        Set<String> present = dataIds(ctx.game());
        List<Club> fresh = new ArrayList<>();
        List<Club> since = new ArrayList<>();
        for (Arrival a : all) {
            if (a.day().isAfter(today)) {
                break;
            }
            if (present.contains(a.clubDataId())) {
                continue;
            }
            Club club = arrive(ctx, a, now);
            if (club == null) {
                continue;
            }
            present.add(a.clubDataId());
            out.add(club);
            (atLoad || a.day().isBefore(today) ? since : fresh).add(club);
        }
        if (ctx.messages() != null) {
            if (!fresh.isEmpty()) {
                ctx.messages().accept(news(fresh, now));
            }
            if (!since.isEmpty()) {
                ctx.messages().accept(since(since, now));
            }
        }
        return out;
    }

    /**
     * The club enters: built from its record and ground, listed in the game, its committee, stature and identity as a
     * new game gives every club, its pack men engaged and the squad filled to the band's minimum.
     */
    static Club arrive(Context ctx, Arrival a, LocalDateTime now) {
        SaveGame save = ctx.game();
        DatabaseLoader db = ctx.database();
        int year = Math.max(a.seasonYear(), SeasonCalendar.dataSeasonOf(now.toLocalDate(), a.country())); // C2-15
        Club club = db.arrivalClub(a.clubDataId(), a.squadSeason(), year, save.getIdAllocator(),
                id -> stadiumInUse(save, id));
        if (club == null) {
            Log.error(Log.ENGINE_AUTHORITY, "ClubArrivals", "club `" + a.clubDataId() + "` has no record, left out");
            return null;
        }
        Club clash = save.getClubById(club.getId());
        if (clash != null) {
            Log.error(Log.ENGINE_AUTHORITY, "ClubArrivals", a.clubDataId() + ": id " + club.getId() + " is "
                    + clash.getName() + "'s in this game, left out");
            return null;
        }
        Set<String> taken = peopleInGame(save);
        List<Player> men = db.arrivalMen(a.clubDataId(), a.squadSeason(), now, taken::contains,
                ctx.random().fork("arrival:" + a.clubDataId()));
        Set<String> joining = new HashSet<>();
        for (Player p : men) {
            joining.add(p.getPerson().getDataId());
        }
        // a pack man waiting in a pool as a candidate joins his club instead (never two of him)
        save.getCandidates().removeIf(c -> c != null && c.getPlayer() != null && c.getPlayer().getPerson() != null
                && joining.contains(c.getPlayer().getPerson().getDataId()));
        save.addClub(club);
        CommitteeManager.ensure(save, club, ctx.random());
        // FU-FLOODLIT: an arriving club's ground has its lights when the data says they were on by today
        com.rndmodgames.futtoboru.engine.grounds.Floodlights.fitFromData(club, db.getGameData(), now.toLocalDate());
        // FIX-PACKROLL: its own stature only (ensureAll stamped every club lacking one, so an arrival moved the gates
        // of the clubs already in the world and a later pack changed the earlier season)
        com.rndmodgames.futtoboru.engine.club.ClubStature.ensure(save, club, db.getGameData());
        int engaged = ContractManager.engageArrivingClub(save, club, men, year, now.toLocalDate(), ctx.random());
        AiTactics.ensure(club, now, ClubIdentities.loadDefault());
        Log.info(Log.ENGINE_AUTHORITY, "ClubArrivals", club.getName() + " enters on " + now.toLocalDate() + " at "
                + club.getStadium().getName() + ": " + men.size() + " men of its " + a.squadSeason() + " squad, "
                + (engaged - men.size()) + " more signed");
        return club;
    }

    // ------------------------------------------------------------------------------------------------- the news

    static Message news(List<Club> clubs, LocalDateTime now) {
        String title;
        if (clubs.size() == 1) {
            title = line(clubs.get(0), now);
        } else {
            title = LanguageModLoader.format("club_arrival_title_many", clubs.size());
        }
        return message(MSG_ARRIVED, title, body(clubs, now, "club_arrival_text"), now);
    }

    static Message since(List<Club> clubs, LocalDateTime now) {
        return message(MSG_SINCE, LanguageModLoader.format("club_arrival_since_title", clubs.size()),
                body(clubs, now, "club_arrival_since_text"), now);
    }

    private static String body(List<Club> clubs, LocalDateTime now, String key) {
        StringBuilder lines = new StringBuilder();
        for (Club c : clubs) {
            lines.append("- ").append(line(c, now)).append('\n');
        }
        return LanguageModLoader.format(key, lines.toString().strip());
    }

    /** "A new club, Liverpool, has been formed at Anfield." or, for an older club, "Royal Arsenal (founded 1886)...". */
    public static String line(Club club, LocalDateTime now) {
        Integer founded = club.getYear();
        String ground = club.getStadium() != null ? club.getStadium().getName() : "";
        if (founded == null) {
            return LanguageModLoader.format("club_arrival_noticed_plain", club.getName(), ground);
        }
        if (founded >= now.getYear() - 1) {
            return LanguageModLoader.format("club_arrival_formed", club.getName(), ground);
        }
        return LanguageModLoader.format("club_arrival_noticed", club.getName(), ground, String.valueOf(founded));
    }

    private static Message message(String type, String title, String text, LocalDateTime now) {
        Message m = new Message();
        m.setCategory(MessageCategory.AUTHORITY);
        m.setMessageType(type);
        m.setPriority(MessagePriority.LOW);
        m.setTitle(title);
        m.setPlainTextMessage(text);
        m.setMessageTime(now);
        m.setIsRead(false);
        m.setIsDeleted(false);
        m.setIsMandatory(false);
        return m;
    }

    /** At load (no message manager): the item goes straight into the game's messages with an id of its own. */
    public static Consumer<Message> intoGame(SaveGame game) {
        return m -> {
            m.setId(game.nextLetterId());
            if (game.getAllMessages() == null) {
                game.setAllMessages(new ArrayList<>());
            }
            game.getAllMessages().add(m);
        };
    }

    // ------------------------------------------------------------------------------------------------- lookups

    /** The game's own club with this data id (FIX-CLUBREF: never a database copy), or null. */
    public static Club inGame(SaveGame game, String dataId) {
        if (game == null || dataId == null || game.getAllClubs() == null) {
            return null;
        }
        for (Club c : game.getAllClubs()) {
            if (c != null && dataId.equals(c.getDataId())) {
                return c;
            }
        }
        return null;
    }

    private static Set<String> dataIds(SaveGame game) {
        Set<String> out = new HashSet<>();
        if (game.getAllClubs() != null) {
            for (Club c : game.getAllClubs()) {
                if (c != null && c.getDataId() != null) {
                    out.add(c.getDataId());
                }
            }
        }
        return out;
    }

    /** The data ids of the men in a squad of the game or among its free agents. */
    static Set<String> peopleInGame(SaveGame game) {
        Set<String> out = new HashSet<>();
        if (game.getAllClubs() != null) {
            for (Club club : game.getAllClubs()) {
                if (club == null || club.getPlayers() == null) {
                    continue;
                }
                for (Player p : club.getPlayers()) {
                    if (p != null && p.getPerson() != null && p.getPerson().getDataId() != null) {
                        out.add(p.getPerson().getDataId());
                    }
                }
            }
        }
        if (game.getFreeAgents() != null) {
            for (Player p : game.getFreeAgents()) {
                if (p != null && p.getPerson() != null && p.getPerson().getDataId() != null) {
                    out.add(p.getPerson().getDataId());
                }
            }
        }
        return out;
    }

    private static boolean stadiumInUse(SaveGame game, long id) {
        if (game.getAllClubs() == null) {
            return false;
        }
        for (Club c : game.getAllClubs()) {
            if (c != null && c.getStadium() != null && c.getStadium().getId() != null && c.getStadium().getId() == id) {
                return true;
            }
        }
        return false;
    }
}
