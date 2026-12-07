package com.rndmodgames.futtoboru.autotest;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.data.AiSquad;
import com.rndmodgames.futtoboru.data.AiSquadMan;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.DetailChange;
import com.rndmodgames.futtoboru.data.DetailUpgrade;
import com.rndmodgames.futtoboru.data.DormantMan;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.foreign.DetailMaterialiser;
import com.rndmodgames.futtoboru.engine.foreign.ForeignLeagueManifest;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.Detail;
import com.rndmodgames.futtoboru.system.newgame.LeagueDetail;

/**
 * LD-14 (D73, docs/design/LEAGUE_DETAIL.md section 3.7): what must hold in a world whose league levels run at mixed
 * detail, on any day. {@link #problems} lists every breach in words; {@link #check} throws one {@link AssertionError}
 * naming them all.
 * <ul>
 * <li><b>men live where men are kept:</b> a live (not compacted) squad belongs to a level at Squads or more; a compacted
 * squad holds at least one kept man;</li>
 * <li><b>one man, one place:</b> no person (data id or runtime id) twice across the squads and the dormant pool; a
 * squad man marked live has a record; a dormant man's club has no live squad (he would have been drawn back);</li>
 * <li><b>Full records only at Full:</b> every club raised to Quick/Full ({@link DetailUpgrade}) plays at a Quick/Full
 * level, has a ground and books, and every generated staff man it still employs has a record; one row per club;</li>
 * <li><b>the ledger tells the truth:</b> at most one pending change per league, pending from the detail it runs now
 * and only for a future season; each league's last applied change is the detail it runs now;</li>
 * <li><b>playable needs Quick or Full.</b></li>
 * </ul>
 * A club's level is its league of the game (when it is in one), else the league its squad or row was made for.
 */
public final class LeagueDetailInvariants {

    private LeagueDetailInvariants() {
    }

    /** @throws AssertionError naming {@code where} and every breach, when there is one */
    public static void check(String where, SaveGame game, LocalDate today) {
        List<String> found = problems(game, today);
        if (!found.isEmpty()) {
            throw new AssertionError(where + ": league detail: " + String.join("; ", found));
        }
    }

    /** @return every breach of the mixed-world invariants in words; empty for a sound world */
    public static List<String> problems(SaveGame game, LocalDate today) {
        List<String> out = new ArrayList<>();
        if (game == null) {
            return out;
        }
        Map<String, String> clubLeague = clubLeagues(game);
        squads(game, clubLeague, out);
        oneManOnePlace(game, out);
        upgrades(game, clubLeague, out);
        ledger(game, today, out);
        playable(game, out);
        return out;
    }

    // ------------------------------------------------------------------------------------------------ squads

    private static void squads(SaveGame game, Map<String, String> clubLeague, List<String> out) {
        for (AiSquad s : game.getAiSquads()) {
            String league = clubLeague.getOrDefault(s.getClubId(), s.getLeague());
            Detail d = detailOf(game, league);
            if (s.isCompacted()) {
                if (s.getMen().isEmpty()) {
                    out.add("the compacted squad of " + s.getClubId() + " holds no kept man (it should be gone)");
                }
            } else if (!DetailMaterialiser.hasSquads(d)) {
                out.add("club " + s.getClubId() + " has a live squad in " + league + " at " + d
                        + ", a level below Squads keeps no men");
            }
        }
    }

    private static void oneManOnePlace(SaveGame game, List<String> out) {
        Map<String, String> seen = new HashMap<>();
        Map<String, Boolean> liveSquad = new HashMap<>();
        Map<Long, Person> persons = new HashMap<>();
        for (Person p : game.getAllPersons()) {
            if (p != null && p.getId() != null) {
                persons.put(p.getId(), p);
            }
        }
        for (AiSquad s : game.getAiSquads()) {
            if (!s.isCompacted()) {
                liveSquad.put(s.getClubId(), Boolean.TRUE);
            }
            for (AiSquadMan m : s.getMen()) {
                String place = "the squad of " + s.getClubId();
                seen(seen, m, place, out);
                if (m.getLiveId() != null && !persons.containsKey(m.getLiveId())) {
                    out.add(name(m) + " in " + place + " is marked live (id " + m.getLiveId() + ") but has no record");
                }
            }
        }
        for (DormantMan d : game.getDormantMen()) {
            if (d.getMan() == null || d.getClubId() == null) {
                out.add("a dormant pool entry without a man or a club: " + d);
                continue;
            }
            seen(seen, d.getMan(), "the dormant pool (" + d.getClubId() + ")", out);
            if (liveSquad.containsKey(d.getClubId())) {
                out.add(name(d.getMan()) + " is in the dormant pool while " + d.getClubId()
                        + " has a live squad: he should have been drawn back");
            }
        }
    }

    private static void seen(Map<String, String> seen, AiSquadMan m, String place, List<String> out) {
        for (String key : new String[] { m.getPersonId() == null ? null : "person " + m.getPersonId(),
                m.getLiveId() == null ? null : "live id " + m.getLiveId() }) {
            if (key == null) {
                continue;
            }
            String before = seen.putIfAbsent(key, place);
            if (before != null) {
                out.add(name(m) + " (" + key + ") is twice: in " + before + " and in " + place);
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ Full clubs

    private static void upgrades(SaveGame game, Map<String, String> clubLeague, List<String> out) {
        Map<String, Integer> rows = new HashMap<>();
        for (DetailUpgrade u : game.getDetailUpgrades()) {
            if (rows.merge(u.getClubId(), 1, Integer::sum) == 2) {
                out.add("club " + u.getClubId() + " has two Full upgrade rows");
            }
            Club club = clubOf(game, u);
            if (club == null) {
                out.add("the Full upgrade row of " + u.getClubId() + " names no club of the game");
                continue;
            }
            String league = clubLeague.getOrDefault(u.getClubId(), u.getLeague());
            Detail d = detailOf(game, league);
            if (d == null || !d.canBePlayable()) {
                out.add("club " + u.getClubId() + " keeps Full records in " + league + " at " + d
                        + ", a level below Quick (they should have folded)");
            }
            if (club.getStadium() == null) {
                out.add("Full club " + u.getClubId() + " has no ground");
            }
            if (club.getClubBalance() == null) {
                out.add("Full club " + u.getClubId() + " has no books");
            }
            if (club.getStaff() != null) {
                for (Long staff : u.getGeneratedStaff()) {
                    if (club.getStaff().containsValue(staff) && personOf(game, staff) == null) {
                        out.add("Full club " + u.getClubId() + " employs generated staff man " + staff
                                + " who has no record");
                    }
                }
            }
        }
    }

    private static Club clubOf(SaveGame game, DetailUpgrade u) {
        for (Club c : game.getAllClubs()) {
            if (c != null && u.getClubRuntimeId() != null && u.getClubRuntimeId().equals(c.getId())) {
                return c;
            }
        }
        for (Club c : game.getAllClubs()) {
            if (c != null && u.getClubId().equals(c.getDataId())) {
                return c;
            }
        }
        return null;
    }

    // ------------------------------------------------------------------------------------------------ ledger

    private static void ledger(SaveGame game, LocalDate today, List<String> out) {
        Map<String, DetailChange> pending = new HashMap<>();
        Map<String, DetailChange> lastApplied = new LinkedHashMap<>();
        for (DetailChange c : game.getDetailLedger()) {
            Detail from = Detail.parse(c.getFrom());
            Detail to = Detail.parse(c.getTo());
            if (from == null || to == null || from == to) {
                out.add("ledger row " + c + " does not name two different details");
                continue;
            }
            if (c.isPending()) {
                if (pending.put(c.getLeague(), c) != null) {
                    out.add("league " + c.getLeague() + " has two pending detail changes");
                }
                Detail now = detailOf(game, c.getLeague());
                if (from != now) {
                    out.add("the pending change of " + c.getLeague() + " starts from " + from + " but it runs at "
                            + now);
                }
                String past = pastSeason(game, c, today);
                if (past != null) {
                    out.add("the pending change of " + c.getLeague() + " waits for season " + c.getSeason()
                            + ", not a future season (" + past + ")");
                }
            } else {
                if (today != null && c.getApplied().isAfter(today)) {
                    out.add("ledger row " + c + " was applied after today " + today);
                }
                lastApplied.put(c.getLeague(), c);
            }
        }
        for (DetailChange c : lastApplied.values()) {
            Detail now = detailOf(game, c.getLeague());
            if (Detail.parse(c.getTo()) != now) {
                out.add("the ledger says " + c.getLeague() + " runs at " + c.getTo() + " since " + c.getApplied()
                        + " but it runs at " + now);
            }
        }
    }

    /** @return why the pending change's season has already begun, or null when it is still to come */
    private static String pastSeason(SaveGame game, DetailChange c, LocalDate today) {
        League l = Leagues.byDataId(game, c.getLeague());
        if (l != null) {
            int latest = Integer.MIN_VALUE;
            if (l.getEditions() != null) {
                for (CompetitionEdition e : l.getEditions()) {
                    if (e != null && e.getStartDate() != null) {
                        latest = Math.max(latest, e.getStartDate().getYear());
                    }
                }
            }
            return c.getSeason() <= latest ? "its " + latest + " season is already made" : null;
        }
        if (today == null) {
            return null;
        }
        ForeignLeagueManifest.Entry e = ForeignLeagueManifest.entry(c.getLeague());
        LocalDate opening = e != null ? e.rules().opening(c.getSeason()) : LocalDate.of(c.getSeason(), 7, 1);
        return opening.isAfter(today) ? null : "it opened on " + opening;
    }

    // ------------------------------------------------------------------------------------------------ playable

    private static void playable(SaveGame game, List<String> out) {
        List<String> ids = new ArrayList<>();
        for (League l : Leagues.all(game)) {
            String id = Leagues.declaredIdOf(game, l);
            if (id != null && !ids.contains(id)) {
                ids.add(id);
            }
        }
        for (ForeignLeagueManifest.Entry e : ForeignLeagueManifest.entries()) {
            if (!ids.contains(e.id())) {
                ids.add(e.id());
            }
        }
        for (String id : ids) {
            LeagueDetail.Value v = LeagueDetail.of(game, id);
            if (v.playable() && (v.detail() == null || !v.detail().canBePlayable())) {
                out.add("league " + id + " is playable at " + v.detail() + ", playable needs Quick or Full");
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ helpers

    /** each club (data id) of a league of the game (not lapsed) by that league's data id */
    private static Map<String, String> clubLeagues(SaveGame game) {
        Map<String, String> out = new HashMap<>();
        for (League l : Leagues.all(game)) {
            String id = l.isLapsed() ? null : Leagues.declaredIdOf(game, l);
            if (id == null || l.getLeagueClubs() == null) {
                continue;
            }
            for (Club c : l.getLeagueClubs()) {
                if (c != null && c.getDataId() != null) {
                    out.putIfAbsent(c.getDataId(), id);
                }
            }
        }
        return out;
    }

    private static Detail detailOf(SaveGame game, String league) {
        return league == null ? null : LeagueDetail.of(game, league).detail();
    }

    private static Person personOf(SaveGame game, Long id) {
        for (Person p : game.getAllPersons()) {
            if (p != null && id.equals(p.getId())) {
                return p;
            }
        }
        return null;
    }

    private static String name(AiSquadMan m) {
        return m.getFirstName() + " " + m.getLastName();
    }
}
