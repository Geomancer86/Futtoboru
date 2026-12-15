package com.rndmodgames.futtoboru.history;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * FIX-REV3-CAREER (REV3-11): the sourced honours of seasons before a start season, one {@code season_history} record
 * each ({@code history-honour-*}, summary {@code "<competition> <yyyy-yy>: champions|winners <club>."}, the winner in
 * {@code clubs}). They give a club its last honour on the History screen and tell a board that its club is the
 * reigning champion. Reference data only (D17): read by the history screens and the committee's first expectation.
 */
public final class SeasonHonours {

    private static final Pattern SUMMARY = Pattern.compile("^(.*) (\\d{4})-\\d{2}: (?:champions|winners) .*$");

    /** one honour: the winner club's data id and country, the competition, the season's start year */
    public record Honour(String season, int startYear, String competition, boolean cup, String clubId, String country) {
    }

    private SeasonHonours() {
    }

    /** @return the honours of the data, in file order (empty when the data has none) */
    public static List<Honour> all(GameData data) {
        List<Honour> out = new ArrayList<>();
        if (data == null) {
            return out;
        }
        for (DataRecord r : data.records("season_history", null)) {
            String id = r.str("id");
            List<String> clubs = r.refs("clubs");
            if (id == null || !id.startsWith("history-honour-") || clubs == null || clubs.size() != 1) {
                continue;
            }
            Matcher m = SUMMARY.matcher(r.str("summary") == null ? "" : r.str("summary"));
            if (!m.matches()) {
                continue;
            }
            int year = Integer.parseInt(m.group(2));
            DataRecord club = data.get(GameData.CLUB, clubs.get(0));
            out.add(new Honour(m.group(2) + id.substring(id.length() - 3), year, m.group(1),
                    m.group(1).endsWith("Cup"), clubs.get(0), club == null ? null : club.ref("country")));
        }
        return out;
    }

    /** @return the history entries (winner only, no table) of the honours that start before {@code beforeYear} */
    static List<HistoryEntry> entries(GameData data, int beforeYear) {
        List<HistoryEntry> out = new ArrayList<>();
        for (Honour h : all(data)) {
            if (h.startYear() < beforeYear) {
                DataRecord country = h.country() == null ? null : data.get(GameData.COUNTRY, h.country());
                out.add(new HistoryEntry(h.season(), h.startYear(), h.competition(), h.cup(),
                        HistoryEntry.Source.REFERENCE, ReferenceResults.clubName(data, h.clubId()), null,
                        new ArrayList<>(), new ArrayList<>(), h.country(),
                        country != null && country.str("name") != null ? country.str("name") : h.country(),
                        h.cup() ? 0 : 1));
            }
        }
        return out;
    }

    /**
     * @return true when the club won its country's top league in the season starting {@code year} (a reigning champion
     *         asked to aim high by a board with no played table to read)
     */
    public static boolean champion(GameData data, String clubDataId, String country, int year) {
        for (Honour h : all(data)) {
            if (!h.cup() && h.startYear() == year && h.clubId().equals(clubDataId)
                    && java.util.Objects.equals(h.country(), country)) {
                return true;
            }
        }
        return false;
    }

    private static final Pattern SEASON = Pattern.compile("(\\d{4})(?:-\\d{2})?");

    /**
     * FIX-SCO65-A (SCO65-03): the final table of {@code competition} (a game competition id) in the season starting
     * {@code startYear}, top first, from the sourced records that name their {@code competition}: a full table
     * ({@code history-league-table-*}), else the honour's champion alone. History before a start season only (D17):
     * the caller asks for a season the save never played (the continental entry of a start season).
     *
     * @return the clubs' data ids (empty when the data has none)
     */
    public static List<String> table(GameData data, String competition, int startYear) {
        List<String> full = clubsOf(data, competition, startYear, "history-league-table-");
        return !full.isEmpty() ? full : clubsOf(data, competition, startYear, "history-honour-");
    }

    /**
     * FIX-SCO65-A: a cup's finalists of the season starting {@code startYear}, winner first, from the sourced final
     * record ({@code history-*-final-*}), else the honour's winner alone. History before a start season only (D17).
     */
    public static List<String> finalists(GameData data, String competition, int startYear) {
        List<String> fin = clubsOf(data, competition, startYear, null);
        return !fin.isEmpty() ? fin : clubsOf(data, competition, startYear, "history-honour-");
    }

    /** the clubs of the first record of the competition and season whose id starts with {@code prefix} (null: a final) */
    private static List<String> clubsOf(GameData data, String competition, int startYear, String prefix) {
        if (data == null || competition == null) {
            return List.of();
        }
        for (DataRecord r : data.records("season_history", null)) {
            String id = r.str("id");
            List<String> clubs = r.refs("clubs");
            if (id == null || clubs == null || clubs.isEmpty() || !competition.equals(r.ref("competition"))) {
                continue;
            }
            boolean kind = prefix != null ? id.startsWith(prefix) : id.contains("-final-");
            Matcher m = SEASON.matcher(id);
            if (kind && m.find() && Integer.parseInt(m.group(1)) == startYear) {
                return new ArrayList<>(clubs);
            }
        }
        return List.of();
    }
}
