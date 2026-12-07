package com.rndmodgames.futtoboru.system.data;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * NAT-01 (docs/design/NATIONAL_SIDES.md §6): the national-side data of {@code internationals/}: the tournaments
 * ({@code competitions.json}), who selects a country's side by date ({@code selection.json}) and the sides themselves
 * ({@code sides.json}). Data only for now: NAT-02 (call-up windows) and NAT-03 (selection by era) read it. The
 * fixtures stay in {@code home_championship.json} ({@code CallUps} reads them); the checks are validate.py's.
 */
public final class NationalData {

    /** A tournament shape: {@code kind} round-robin, tournament or knockout; {@code until} 0 = still running. */
    public record Competition(String id, String name, String kind, int from, int until, int sides, int groups,
            int pointsForWin, List<String> tieBreaks) {
    }

    /** Who selects a country's side from {@code from} (inclusive) to {@code until} (exclusive, null = open). */
    public record Selection(String id, String country, LocalDate from, LocalDate until, String mode, String person,
            boolean clubMustRelease, boolean leagueStops, boolean picksAbroad) {

        boolean covers(LocalDate day) {
            return !day.isBefore(from) && (until == null || day.isBefore(until));
        }
    }

    /** A side: {@code tier} 1 to 4, {@code strength} 0 to 1, the T4 standing squad as person ids. */
    public record Side(String id, String country, int tier, double strength, List<String> colours,
            List<String> homeGrounds, List<String> standingSquad) {
    }

    private final Map<String, Competition> competitions = new LinkedHashMap<>();
    private final Map<String, List<Selection>> selections = new LinkedHashMap<>();
    private final Map<String, Side> sides = new LinkedHashMap<>();

    private NationalData() {
    }

    /** @return the national-side data of every loaded pack (a later pack's record with the same id is a second row) */
    public static NationalData of(GameData data) {
        NationalData out = new NationalData();
        for (DataRecord r : data.records("international_competition", null)) {
            out.competitions.put(r.str("id"), new Competition(r.str("id"), r.str("name", r.str("id")), r.str("kind", ""),
                    r.integer("from") == null ? 0 : r.integer("from"),
                    r.integer("until") == null ? 0 : r.integer("until"),
                    r.integer("sides") == null ? 0 : r.integer("sides"),
                    r.integer("groups") == null ? 1 : r.integer("groups"),
                    r.integer("pointsForWin") == null ? 2 : r.integer("pointsForWin"), r.strs("tieBreaks")));
        }
        for (DataRecord r : data.records("national_selection", null)) {
            String until = r.str("until");
            out.selections.computeIfAbsent(r.str("country"), k -> new ArrayList<>()).add(new Selection(r.str("id"),
                    r.str("country"), day(r.str("from")), until == null ? null : day(until), r.str("mode", ""),
                    r.str("person"), r.bool("clubMustRelease", false), r.bool("leagueStops", false),
                    r.bool("picksAbroad", true)));
        }
        for (DataRecord r : data.records("national_side", null)) {
            out.sides.put(r.str("country"), new Side(r.str("id"), r.str("country"),
                    r.integer("tier") == null ? 0 : r.integer("tier"),
                    r.decimal("strength") == null ? 0 : r.decimal("strength").doubleValue(), r.strs("colours"),
                    r.strs("homeGrounds"), r.strs("standingSquad")));
        }
        return out;
    }

    /** yyyy, yyyy-mm or yyyy-mm-dd as the first day it names */
    private static LocalDate day(String s) {
        String[] p = s.split("-");
        return LocalDate.of(Integer.parseInt(p[0]), p.length > 1 ? Integer.parseInt(p[1]) : 1,
                p.length > 2 ? Integer.parseInt(p[2]) : 1);
    }

    public List<Competition> competitions() {
        return Collections.unmodifiableList(new ArrayList<>(competitions.values()));
    }

    /** @return the competition with this id, or null */
    public Competition competition(String id) {
        return competitions.get(id);
    }

    /** @return the selection row of this country that covers the day, or null (the caller's default applies) */
    public Selection selection(String country, LocalDate day) {
        for (Selection s : selections.getOrDefault(country, Collections.emptyList())) {
            if (s.covers(day)) {
                return s;
            }
        }
        return null;
    }

    /** @return the country's side, or null */
    public Side side(String country) {
        return sides.get(country);
    }

    public List<Side> sides() {
        return Collections.unmodifiableList(new ArrayList<>(sides.values()));
    }
}
