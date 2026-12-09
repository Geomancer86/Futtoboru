package com.rndmodgames.futtoboru.tables.club;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.ToIntFunction;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.history.HistoryFacts;
import com.rndmodgames.futtoboru.tables.competitions.LeagueTableData;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.data.HistoryName;

/**
 * F-18: the headless facts behind the club's front page (Club Detail): the squad strip, the latest results with the
 * league position, and the legends (historic players by fan tier). No UI types, so it is testable without libGDX.
 */
public final class ClubDetailData {

    public static final int STRIP_MAX = 14;
    public static final int RESULTS_MAX = 5;
    public static final int LEGENDS_MAX = 8;

    /** One finished match of the club: {@code outcome} is W, D or L. {@code opponentClub} may be null (LINK-04). */
    public record Result(String opponent, Club opponentClub, boolean home, int goalsFor, int goalsAgainst,
            char outcome) {
    }

    /** A historic player; {@code nickname} may be null. */
    public record Legend(String personDataId, String name, int tier, String nickname) {
    }

    public final List<Player> strip;
    /** latest first */
    public final List<Result> results;
    /** league position (1-based), 0 when the club is in no league table */
    public final int position;
    public final int leagueSize;
    public final List<Legend> legends;
    /** the secretary's name, or null */
    public final String secretary;

    private ClubDetailData(List<Player> strip, List<Result> results, int position, int leagueSize, List<Legend> legends,
            String secretary) {
        this.strip = strip;
        this.results = results;
        this.position = position;
        this.leagueSize = leagueSize;
        this.legends = legends;
        this.secretary = secretary;
    }

    /**
     * @param tierOf the fan tier of a squad player (strip order: tier high to low, then id)
     * @param clubById resolves a club id (opponent names); may return null
     * @param personById resolves the secretary; may return null
     * @param data game data for the legends; null gives none
     */
    public static ClubDetailData of(Club club, ToIntFunction<Player> tierOf, Function<Long, Club> clubById,
            Function<Long, Person> personById, GameData data) {
        List<Player> strip = new ArrayList<>();
        if (club != null && club.getPlayers() != null) {
            for (Player p : club.getPlayers()) {
                if (p != null && p.getPerson() != null) {
                    strip.add(p);
                }
            }
        }
        strip.sort(Comparator.comparingInt((Player p) -> -tierOf.applyAsInt(p))
                .thenComparing(p -> p.getId() == null ? Long.MAX_VALUE : p.getId()));
        if (strip.size() > STRIP_MAX) {
            strip = new ArrayList<>(strip.subList(0, STRIP_MAX));
        }
        int position = 0;
        int size = 0;
        if (club != null && club.getCurrentLeague() != null) {
            List<LeagueTableData.Row> rows = LeagueTableData.rows(club.getCurrentLeague(), club);
            size = rows.size();
            boolean started = false; // ENGREV-19: no place before the first match of the season
            for (LeagueTableData.Row r : rows) {
                started |= r.played() > 0;
                if (r.club() == club) {
                    position = r.position();
                }
            }
            if (!started) {
                position = 0;
            }
        }
        String secretary = null;
        if (club != null && club.getCommittee() != null) {
            Person p = personById.apply(club.getCommittee().getSecretaryId());
            if (p != null) {
                secretary = ((p.getName() == null ? "" : p.getName()) + " "
                        + (p.getLastname() == null ? "" : p.getLastname())).trim();
            }
        }
        return new ClubDetailData(strip, results(club, clubById), position, size, legends(club, data), secretary);
    }

    static List<Result> results(Club club, Function<Long, Club> clubById) {
        List<Match> played = new ArrayList<>();
        if (club != null && club.getId() != null && club.getPlayedMatches() != null) {
            for (Match m : club.getPlayedMatches()) {
                if (m != null && m.getHomeGoals() != null && m.getAwayGoals() != null && m.getMatchDateTime() != null
                        && (club.getId().equals(m.getHomeClubId()) || club.getId().equals(m.getAwayClubId()))) {
                    played.add(m);
                }
            }
        }
        played.sort(Comparator.comparing(Match::getMatchDateTime).reversed());
        List<Result> out = new ArrayList<>();
        for (Match m : played.subList(0, Math.min(RESULTS_MAX, played.size()))) {
            boolean home = club.getId().equals(m.getHomeClubId());
            Club other = clubById.apply(home ? m.getAwayClubId() : m.getHomeClubId());
            int mine = home ? m.getHomeGoals() : m.getAwayGoals();
            int theirs = home ? m.getAwayGoals() : m.getHomeGoals();
            out.add(new Result(other == null ? "?" : other.getName(), other, home, mine, theirs,
                    mine > theirs ? 'W' : mine == theirs ? 'D' : 'L'));
        }
        return out;
    }

    /** The club's historic squad by fan tier (high first, then name), with the first nickname of each. */
    static List<Legend> legends(Club club, GameData data) {
        List<Legend> out = new ArrayList<>();
        if (club == null || club.getDataId() == null || data == null) {
            return out;
        }
        Map<String, Integer> tiers = data.squadFanTiers(data.squadOf(club.getDataId()));
        for (Map.Entry<String, Integer> e : tiers.entrySet()) {
            DataRecord rec = data.get(GameData.PERSON, e.getKey());
            if (rec == null || e.getValue() <= 0) {
                continue;
            }
            String name = (rec.str("firstName", "") + " " + rec.str("lastName", "")).trim();
            List<HistoryName> nicks = data.nicknames(rec);
            out.add(new Legend(e.getKey(), name, Math.min(HistoryFacts.MAX_TIER, e.getValue()),
                    nicks.isEmpty() ? null : nicks.get(0).getName()));
        }
        out.sort(Comparator.comparingInt((Legend l) -> -l.tier()).thenComparing(Legend::name));
        return out.size() > LEGENDS_MAX ? new ArrayList<>(out.subList(0, LEGENDS_MAX)) : out;
    }
}
