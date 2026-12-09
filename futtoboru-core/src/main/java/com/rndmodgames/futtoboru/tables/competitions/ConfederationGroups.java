package com.rndmodgames.futtoboru.tables.competitions;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.engine.era.Bodies;

/**
 * W65-14 (D73, docs/design/WORLD_1965.md): the Competitions screen's countries grouped by the confederation their
 * association belonged to on the game's day (the dated {@code memberships} of W65-03, {@link Bodies}), each country with
 * its tier of the world pack (T1-T4, the start season's {@code tiers}). Before any confederation exists (every career
 * before 1916) nothing is grouped and the screen reads as it did. No UI, so it is tested headless.
 */
public final class ConfederationGroups {

    /** the confederations in the order the screen lists them (authorities.json ids) */
    public static final List<String> CONFEDERATIONS = List.of("uefa", "conmebol", "concacaf", "caf", "afc", "ofc");
    /** the tiers a pack may give a country (D72) */
    public static final List<String> TIERS = List.of("T1", "T2", "T3", "T4");

    /** a test's tiers in place of the start season's (null: the data's) */
    private static Map<String, String> testTiers;

    private ConfederationGroups() {
    }

    /** @return the first confederation (in {@link #CONFEDERATIONS} order) the country was in on the day, or null */
    public static String confederationOf(Bodies.Table table, String countryId, LocalDate day) {
        if (table == null || countryId == null || day == null) {
            return null;
        }
        for (String body : CONFEDERATIONS) {
            if (table.memberOn(countryId, body, day)) {
                return body;
            }
        }
        return null;
    }

    /** @return true when at least one row's country sits in a confederation (the screen groups by them) */
    public static boolean anyConfederation(List<CompetitionListing.Row> rows, Function<Country, String> confederationOf) {
        for (CompetitionListing.Row row : rows) {
            if (row.country() != null && confederationOf.apply(row.country()) != null) {
                return true;
            }
        }
        return false;
    }

    /**
     * @return the rows (already in country order, {@link CompetitionListing#grouped}) by confederation: the home
     *         country's first, then the {@link #CONFEDERATIONS} order, the countries in none last; the order within a
     *         confederation is kept
     */
    public static List<CompetitionListing.Row> ordered(List<CompetitionListing.Row> rows,
            Function<Country, String> confederationOf, Country home) {
        String homeConfederation = home == null ? null : confederationOf.apply(home);
        List<CompetitionListing.Row> out = new ArrayList<>(rows);
        out.sort(Comparator.comparingInt(r -> rank(r.country() == null ? null : confederationOf.apply(r.country()),
                homeConfederation)));
        return out;
    }

    private static int rank(String confederation, String home) {
        if (confederation == null) {
            return CONFEDERATIONS.size() + 1;
        }
        if (confederation.equals(home)) {
            return 0;
        }
        int i = CONFEDERATIONS.indexOf(confederation);
        return i < 0 ? CONFEDERATIONS.size() : i + 1;
    }

    /** @return the country's tier T1-T4 in {@code tiers} (country data id to tier), or null when it has none */
    public static String tierOf(Map<String, String> tiers, Country country) {
        if (tiers == null || country == null || country.getDataId() == null) {
            return null;
        }
        String tier = tiers.get(country.getDataId());
        return tier != null && TIERS.contains(tier) ? tier : null;
    }

    /** @return the tiers of the loaded world pack (a test's when set); empty when the pack gives none */
    public static Map<String, String> tiers(com.rndmodgames.futtoboru.system.data.GameData data) {
        if (testTiers != null) {
            return testTiers;
        }
        return com.rndmodgames.futtoboru.system.newgame.LeagueDetail.tiers(data);
    }

    /** a test's tiers in place of the data's; null puts the data's back */
    public static void useTiers(Map<String, String> tiers) {
        testTiers = tiers;
    }
}
