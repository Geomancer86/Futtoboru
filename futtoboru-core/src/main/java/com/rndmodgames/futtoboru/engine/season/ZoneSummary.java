package com.rndmodgames.futtoboru.engine.season;

import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.CupSection;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.LeagueStandingRow;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * ARG68-15 (D31): the season-end letter of a division played in zones. One merged list ("and 16 more clubs") hid the
 * zones; the letter now names each zone's winner, the places of each zone that go on to a stage between the levels
 * (the link's data), and the reader club's own place in its own zone. Nothing names a country, a stage or a year.
 */
public final class ZoneSummary {

    private ZoneSummary() {
    }

    /** true when the edition was played in two or more zones with tables kept */
    public static boolean zoned(CompetitionEdition edition) {
        if (edition == null || edition.getSections().size() < 2) {
            return false;
        }
        for (CupSection s : edition.getSections()) {
            if (s.getRows() == null || s.getRows().isEmpty()) {
                return false;
            }
        }
        return true;
    }

    /** the letter's lines for a zoned edition: a winner per zone, the stage places, the reader's own place */
    public static List<String> lines(SaveGame game, League league, CompetitionEdition edition, Club reader, int year) {
        List<String> out = new ArrayList<>();
        if (!zoned(edition)) {
            return out;
        }
        List<CupSection> zones = new ArrayList<>(edition.getSections());
        zones.sort(java.util.Comparator.comparingInt(CupSection::getNumber));
        List<Integer> places = stagePlaces(game, league, year);
        String stage = stageName(game, league, year);
        for (CupSection z : zones) {
            LeagueStandingRow top = z.getRows().get(0);
            out.add(LanguageModLoader.format("fix_arg68c_zone_winner", zoneName(z), name(game, top.getClubId()),
                    top.getPoints() != null ? top.getPoints() : 0));
            if (!places.isEmpty() && stage != null) {
                List<String> names = new ArrayList<>();
                for (Integer p : places) {
                    if (p != null && p >= 1 && p <= z.getRows().size()) {
                        names.add(LanguageModLoader.format("fix_arg68c_zone_place", MoveWhy.ordinal(p),
                                name(game, z.getRows().get(p - 1).getClubId())));
                    }
                }
                if (!names.isEmpty()) {
                    out.add(LanguageModLoader.format("fix_arg68c_zone_stage", zoneName(z), String.join(", ", names), stage));
                }
            }
        }
        if (reader != null && reader.getId() != null) {
            for (CupSection z : zones) {
                for (int i = 0; i < z.getRows().size(); i++) {
                    if (reader.getId().equals(z.getRows().get(i).getClubId())) {
                        out.add(LanguageModLoader.format("fix_arg68c_zone_own", reader.getName(),
                                MoveWhy.ordinal(i + 1), z.getRows().size(), zoneName(z)));
                    }
                }
            }
        }
        return out;
    }

    private static String zoneName(CupSection z) {
        return z.getName() != null ? z.getName() : LanguageModLoader.format("fix_arg68c_zone_n", z.getNumber());
    }

    private static String name(SaveGame game, Long id) {
        Club c = id != null ? game.getClubById(id) : null;
        return c != null ? c.getName() : String.valueOf(id);
    }

    /** the lower places of the pyramid link that sends this division's zone places to a stage; empty when none */
    private static List<Integer> stagePlaces(SaveGame game, League league, int year) {
        PyramidSeason.Mechanism m = stageMechanism(game, league, year);
        return m != null && m.lowerPlaces() != null ? m.lowerPlaces() : List.of();
    }

    private static PyramidSeason.Mechanism stageMechanism(SaveGame game, League league, int year) {
        String pyramid = Leagues.pyramidOf(game, league);
        if (pyramid == null) {
            return null;
        }
        int level = Leagues.levelOf(game, league);
        for (PyramidSeason.Link l : Pyramids.links(pyramid)) {
            PyramidSeason.Mechanism m = ReclassificationStage.of(l);
            if (m != null && l.lower() != null && l.lower() == level && l.holdsIn(year)) {
                return m;
            }
        }
        return null;
    }

    private static String stageName(SaveGame game, League league, int year) {
        PyramidSeason.Mechanism m = stageMechanism(game, league, year);
        String id = m != null ? m.competition() : null;
        if (id == null) {
            return null;
        }
        for (Competition c : game.getAllLeagues() != null ? game.getAllLeagues() : List.<Competition>of()) {
            if (c != null && id.equals(c.getDataId()) && c.getName() != null) {
                return c.getName();
            }
        }
        DatabaseLoader db = DatabaseLoader.getInstance();
        Competition data = db != null ? db.getCompetitionByDataId(id) : null;
        return data != null ? data.getName() : null;
    }
}
