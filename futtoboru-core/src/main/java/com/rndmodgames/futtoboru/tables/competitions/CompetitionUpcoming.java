package com.rndmodgames.futtoboru.tables.competitions;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.engine.foreign.ForeignLeagues;
import com.rndmodgames.futtoboru.engine.season.SplitYear;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * NAC67-04: a competition of the season that has not started yet (a split year's second tournament, the Nacional after
 * the Metropolitano) listed on the Competitions screen with its start date and how clubs qualify, so the secretary
 * sees it coming. Data only: the split block of the league decides, no country named.
 */
public final class CompetitionUpcoming {

    /** one competition to come: its name, its first day and the why line */
    public record Row(String dataId, String name, LocalDate opens, String why) {
    }

    private CompetitionUpcoming() {
    }

    /** @return the competitions of {@code leagues} that have not begun on {@code today}, soonest first */
    public static List<Row> rows(SaveGame game, List<League> leagues, LocalDate today) {
        List<Row> out = new ArrayList<>();
        if (game == null || leagues == null || today == null) {
            return out;
        }
        int year = today.getYear();
        for (League league : leagues) {
            if (league == null || league.getDataId() == null || !SplitYear.splits(league, year)) {
                continue;
            }
            ForeignLeagues.Split split = ForeignLeagues.split(league.getDataId(), year);
            String id = split.second();
            LocalDate opens = split.secondOpening(year);
            if (id == null || !opens.isAfter(today) || begun(game, id, year)) {
                continue;
            }
            String first = nameOf(game, split.first());
            out.add(new Row(id, nameOf(game, id), opens, LanguageModLoader.format("nac67_upcoming_why",
                    split.secondClubs(), first)));
        }
        out.sort(java.util.Comparator.comparing(Row::opens));
        return out;
    }

    /** true when the save already holds an edition of the competition that starts in {@code year} */
    private static boolean begun(SaveGame game, String id, int year) {
        List<Competition> all = new ArrayList<>();
        if (game.getAllLeagues() != null) {
            all.addAll(game.getAllLeagues());
        }
        if (game.getAllCups() != null) {
            all.addAll(game.getAllCups());
        }
        for (Competition c : all) {
            if (c != null && id.equals(c.getDataId()) && c.getEditions() != null) {
                for (CompetitionEdition e : c.getEditions()) {
                    if (e != null && e.getStartDate() != null && e.getStartDate().getYear() == year) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static String nameOf(SaveGame game, String id) {
        if (id == null) {
            return "";
        }
        List<Competition> data = DatabaseLoader.getInstance() == null ? null : DatabaseLoader.getInstance().getCompetitions();
        for (Competition c : data != null ? data : List.<Competition>of()) {
            if (c != null && id.equals(c.getDataId()) && c.getName() != null) {
                return c.getName();
            }
        }
        return id;
    }
}
