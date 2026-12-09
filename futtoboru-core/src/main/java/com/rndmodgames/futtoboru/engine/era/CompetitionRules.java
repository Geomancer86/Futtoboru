package com.rndmodgames.futtoboru.engine.era;

import java.time.LocalDate;
import java.time.Month;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.data.ContinentalCompetitions;
import com.rndmodgames.futtoboru.system.data.ContinentalSeasonKeys;
import com.rndmodgames.futtoboru.system.data.EraProfile;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * CONT-12 (CONTINENTAL_CUPS.md, D76 Q5): match rules read from the competition, not only the country and season. A
 * continental file may carry dated {@code rules} blocks ({@code from} a season key, {@code set} era parameter values);
 * the block in force for a match's date is put over the scoped era read ({@link EraRules#at(LocalDate, String,
 * String)} and the ECS engine's read), so no substitute comes on in a UEFA cup tie of 1965-66 whatever the clubs' own
 * leagues allow. Domestic competitions carry no block: their reads are unchanged. The loaded data is read when there is
 * one, else the shipped pack files (unit tests, tools).
 */
public final class CompetitionRules {

    /** The applied id a block adds to a resolved read ({@code competition:<id>@<from>}). */
    static final String SOURCE_PREFIX = "competition:";

    private static final Map<String, ContinentalCompetitions.Competition> SHIPPED = new ConcurrentHashMap<>();
    private static final ContinentalCompetitions.Competition NONE = new ContinentalCompetitions.Competition("", "", "",
            List.of(), List.of(), List.of(), "news", "1888-89", ContinentalSeasonKeys.Kind.SPLIT, List.of(), null, null,
            null, List.of(), List.of(), null, null);

    private CompetitionRules() {
    }

    /** {@code r} with the rule block of {@code competition} in force on {@code date} put over it (r when none). */
    public static EraProfile.Resolved apply(EraProfile.Resolved r, String competition, LocalDate date) {
        ContinentalCompetitions.RuleBlock b = block(competition, date != null ? date : r != null ? r.date() : null);
        return b == null || r == null ? r : r.with(b.set(), SOURCE_PREFIX + competition + "@" + b.from());
    }

    /** The rule block of {@code competition} in force on {@code date} (the latest whose season has begun), or null. */
    public static ContinentalCompetitions.RuleBlock block(String competition, LocalDate date) {
        ContinentalCompetitions.Competition c = competition(competition);
        if (c == null || c.rules() == null || c.rules().isEmpty() || date == null) {
            return null;
        }
        int season = c.seasonKey() == ContinentalSeasonKeys.Kind.CALENDAR ? date.getYear()
                : date.getMonthValue() >= Month.JULY.getValue() ? date.getYear() : date.getYear() - 1;
        ContinentalCompetitions.RuleBlock best = null;
        for (ContinentalCompetitions.RuleBlock b : c.rules()) {
            if (b.fromStart() <= season && (best == null || b.fromStart() >= best.fromStart())) {
                best = b;
            }
        }
        return best;
    }

    /**
     * The why line of a match whose competition's own rule allows no substitute on {@code date} ("No substitutes in
     * the European Champion Clubs' Cup: its rules allow none."), or null when the competition sets no such rule.
     */
    public static String substituteWhy(String competition, LocalDate date) {
        ContinentalCompetitions.RuleBlock b = block(competition, date);
        if (b == null) {
            return null;
        }
        Object max = b.set().get(PostwarRules.MAX_SUBSTITUTES);
        Object reason = b.set().get(PostwarRules.SUBSTITUTE_REASON);
        boolean none = (max instanceof Double d && d <= 0) || "NONE".equals(reason);
        return none ? LanguageModLoader.format("cont12_sub_why_competition", competition(competition).name()) : null;
    }

    /** The continental competition {@code id} of the loaded data, else of the shipped packs; null when none. */
    static ContinentalCompetitions.Competition competition(String id) {
        if (id == null) {
            return null;
        }
        GameData data = DatabaseLoader.getInstance().getGameData();
        if (data != null && data.continental() != null && !data.continental().all().isEmpty()) {
            return data.continental().get(id);
        }
        ContinentalCompetitions.Competition c = SHIPPED.computeIfAbsent(id, CompetitionRules::shipped);
        return c == NONE ? null : c;
    }

    /** The shipped {@code continental/<id>.json} of the last pack in {@code gamedata/index.txt} that has one. */
    private static ContinentalCompetitions.Competition shipped(String id) {
        if (!id.matches("[a-z0-9-]+")) {
            return NONE;
        }
        java.util.List<String> packs = new java.util.ArrayList<>();
        packs.add("core");
        String index = resource("gamedata/index.txt");
        if (index != null) {
            for (String line : index.split("\\R")) {
                String pack = line.trim();
                if (!pack.isEmpty() && !pack.startsWith("#") && !packs.contains(pack)) {
                    packs.add(pack);
                }
            }
        }
        String text = null;
        for (String pack : packs) {
            String t = resource("gamedata/" + pack + "/continental/" + id + ".json");
            if (t != null) {
                text = t;
            }
        }
        return text == null ? NONE : ContinentalCompetitions.parse(List.of(text)).get(id);
    }

    private static String resource(String path) {
        try (java.io.InputStream in = CompetitionRules.class.getClassLoader().getResourceAsStream(path)) {
            return in == null ? null : new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
        } catch (java.io.IOException e) {
            return null;
        }
    }
}
