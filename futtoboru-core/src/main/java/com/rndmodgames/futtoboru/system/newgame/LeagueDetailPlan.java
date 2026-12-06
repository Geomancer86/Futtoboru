package com.rndmodgames.futtoboru.system.newgame;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * LD-06 (D73, docs/design/LEAGUE_DETAIL.md section 3.3): the league detail of a new world as the New Career World
 * step edits it. One row per loaded league level of each chosen country, each with the two dials the LD-03 resolver
 * gives it under the picked preset and the hand changes; a hand change turns the preset to Custom and writes the
 * {@link NewCareerChoices#leagueDetailOverrides} ({@code country:level=word}, LD-02) and, where the playable dial is
 * set apart from what the level would get, {@link NewCareerChoices#leagueDetailPlayable}. Custom keeps every row as it
 * stood (a snapshot of the preset into overrides), so the career runs what the step showed. No UI: the screen lays it
 * out.
 */
public final class LeagueDetailPlan {

    /** the id of the Custom entry on the preset dial (not a preset of the data: a hand mix over the default) */
    public static final String CUSTOM = "custom";

    /** the World size cuts: a weighted level count at or under each cut is that many stars (placeholder, D30) */
    private static final double[] SIZE_CUTS = { 2, 5, 10, 20 };

    /** the World size words, one per star */
    private static final String[] SIZE_KEYS = { "league_detail_size_1", "league_detail_size_2", "league_detail_size_3",
            "league_detail_size_4", "league_detail_size_5" };

    /** what the step can say is wrong, in words, never a dead button */
    public enum Problem {
        /** the start club's level is not playable */
        CLUB_NOT_PLAYABLE("league_detail_check_club"),
        /** no level of the world is playable */
        NONE_PLAYABLE("league_detail_check_none");

        private final String key;

        Problem(String key) {
            this.key = key;
        }

        public String key() {
            return key;
        }
    }

    /**
     * one loaded league level of a country: the country's data id and shown name, the level (1 = top), its divisions'
     * names, the first league's data id (the resolver's pack baseline) and the clubs it holds
     */
    public record Level(String country, String countryName, int level, List<String> names, String leagueId, int clubs) {

        /** @return the override key of the level ({@code scotland:1}) */
        public String key() {
            return country + ":" + level;
        }
    }

    /** a level with the dials it gets now */
    public record Row(Level level, LeagueDetail.Value value) {

        /** @return true when the playable dial may be set (the detail is Quick or Full) */
        public boolean playableAllowed() {
            return value.detail().canBePlayable();
        }
    }

    private final DetailPresets presets;
    private final NewCareerChoices choices;
    private final String startCountry;
    private final Map<String, String> tiers;
    private final List<Level> levels;
    private final String clubKey;

    /**
     * @param presets      the loaded presets (null: only the start country and the hand changes count)
     * @param choices      the New Career choices it reads and writes
     * @param startCountry the career's start country data id, or null
     * @param tiers        country tiers of the start season, or null
     * @param levels       the loaded levels of the chosen countries, in order
     * @param clubKey      the start club's level key ({@code england:1}), or null without a club in a league
     */
    public LeagueDetailPlan(DetailPresets presets, NewCareerChoices choices, String startCountry,
            Map<String, String> tiers, List<Level> levels, String clubKey) {
        this.presets = presets;
        this.choices = choices;
        this.startCountry = startCountry;
        this.tiers = tiers;
        this.levels = List.copyOf(levels);
        this.clubKey = clubKey;
    }

    // ------------------------------------------------------------------------------------------------ presets

    /** @return the preset ids of the dial, the data's in load order, then Custom */
    public List<String> presetIds() {
        List<String> out = new ArrayList<>();
        if (presets != null) {
            for (DetailPresets.Preset p : presets.all()) {
                out.add(p.id());
            }
        }
        if (out.isEmpty()) {
            out.add(DetailPresets.TIERS);
        }
        out.add(CUSTOM);
        return out;
    }

    /** @return the index of the picked preset on the dial (an id the data does not know reads as Custom) */
    public int presetIndex() {
        List<String> ids = presetIds();
        int i = ids.indexOf(choices.leagueDetail());
        return i >= 0 ? i : ids.size() - 1;
    }

    /** a preset picked on the dial: its own rows and no hand changes; Custom keeps every row as it stands */
    public void pickPreset(String id) {
        if (CUSTOM.equals(id)) {
            toCustom();
            return;
        }
        choices.leagueDetail(id);
        choices.leagueDetailOverrides().clear();
        choices.leagueDetailPlayable().clear();
    }

    /** @return true when the dial stands on Custom */
    public boolean custom() {
        return CUSTOM.equals(choices.leagueDetail()) || presetIndex() == presetIds().size() - 1;
    }

    // ------------------------------------------------------------------------------------------------ rows

    /** @return every level with its dials now */
    public List<Row> rows() {
        List<Row> out = new ArrayList<>();
        for (Level l : levels) {
            out.add(new Row(l, value(l)));
        }
        return out;
    }

    /** @return the row of a level key, or null */
    public Row row(String key) {
        for (Level l : levels) {
            if (l.key().equals(key)) {
                return new Row(l, value(l));
            }
        }
        return null;
    }

    private LeagueDetail.Value value(Level l) {
        return LeagueDetail.resolve(presets, choices.leagueDetail(), choices.leagueDetailOverrides(),
                choices.leagueDetailPlayable(), startCountry, tiers,
                new LeagueDetail.Place(l.leagueId(), l.country(), l.level()), LeagueDetail.baseline(l.leagueId(), l.country()));
    }

    /** a detail picked by hand for a level: the dial turns to Custom; the playable dial stays where the detail allows */
    public void setDetail(String key, Detail detail) {
        Level l = level(key);
        if (l == null || detail == null) {
            return;
        }
        LeagueDetail.Value was = value(l);
        toCustom();
        choices.leagueDetailOverrides().remove(l.leagueId());
        choices.leagueDetailOverrides().put(key, detail);
        if (was.detail().canBePlayable()) {
            settle(l, was.playable() && detail.canBePlayable());
        } else {
            choices.leagueDetailPlayable().remove(key); // raised from below Quick: playable as the level would get it
        }
    }

    /** the playable dial set by hand for a level (ignored below Quick): the dial turns to Custom */
    public void setPlayable(String key, boolean playable) {
        Level l = level(key);
        if (l == null) {
            return;
        }
        Detail detail = value(l).detail();
        toCustom();
        choices.leagueDetailOverrides().remove(l.leagueId());
        choices.leagueDetailOverrides().put(key, detail);
        settle(l, playable && detail.canBePlayable());
    }

    /** keeps a playable entry for the level only when the level would not get that playable without it */
    private void settle(Level l, boolean playable) {
        choices.leagueDetailPlayable().remove(l.key());
        if (value(l).playable() != playable) {
            choices.leagueDetailPlayable().put(l.key(), playable);
        }
    }

    /** turns the dial to Custom keeping every row as it stands (the preset's rows become hand changes) */
    private void toCustom() {
        if (CUSTOM.equals(choices.leagueDetail())) {
            return;
        }
        List<Row> before = rows();
        choices.leagueDetail(CUSTOM);
        for (Row r : before) {
            choices.leagueDetailOverrides().remove(r.level().leagueId());
            choices.leagueDetailOverrides().put(r.level().key(), r.value().detail());
        }
        for (Row r : before) {
            settle(r.level(), r.value().playable());
        }
    }

    private Level level(String key) {
        for (Level l : levels) {
            if (l.key().equals(key)) {
                return l;
            }
        }
        return null;
    }

    // ------------------------------------------------------------------------------------------------ totals

    /** @return 1-5 stars of how much of the world is simulated: levels weighted by their detail (people and clubs) */
    public int worldSizeStars() {
        double weight = 0;
        for (Row r : rows()) {
            weight += weightOf(r.value().detail());
        }
        int stars = 1;
        for (double cut : SIZE_CUTS) {
            if (weight > cut) {
                stars++;
            }
        }
        return stars;
    }

    /** a level's share of the world's size: Full and Quick whole, Squads about half, Scores a little (placeholder) */
    static double weightOf(Detail detail) {
        switch (detail) {
        case FULL:
            return 1.0;
        case QUICK:
            return 0.9;
        case SQUADS:
            return 0.5;
        case SCORES:
            return 0.1;
        default:
            return 0;
        }
    }

    /** @return the World size word with its stars ("Small (1 star)") */
    public String worldSizeText() {
        int stars = worldSizeStars();
        return PerceptionStars.withText(LanguageModLoader.getValue(SIZE_KEYS[stars - 1]),
                PerceptionStars.whole(stars));
    }

    /** @return the clubs of the playable levels */
    public int playableClubs() {
        int clubs = 0;
        for (Row r : rows()) {
            if (r.value().playable()) {
                clubs += r.level().clubs();
            }
        }
        return clubs;
    }

    /** @return the hand changes (keys) of the levels shown, for the badge */
    public Set<String> changedKeys() {
        return choices.leagueDetailOverrides().keySet();
    }

    // ------------------------------------------------------------------------------------------------ checks

    /** @return what is wrong with the world as set, in order; empty when it can start */
    public List<Problem> problems() {
        List<Problem> out = new ArrayList<>();
        List<Row> rows = rows();
        if (clubKey != null) {
            for (Row r : rows) {
                if (r.level().key().equals(clubKey) && !r.value().playable()) {
                    out.add(Problem.CLUB_NOT_PLAYABLE);
                }
            }
        }
        boolean any = false;
        for (Row r : rows) {
            any |= r.value().playable();
        }
        if (!any && !rows.isEmpty()) {
            out.add(Problem.NONE_PLAYABLE);
        }
        return out;
    }

    /** @return the problems as lines ("Your club's league must be playable: set England, level 1 ..."); empty when none */
    public List<String> problemLines() {
        List<String> out = new ArrayList<>();
        for (Problem p : problems()) {
            Level l = p == Problem.CLUB_NOT_PLAYABLE ? level(clubKey) : null;
            out.add(l != null ? LanguageModLoader.format(p.key(), placeOf(l)) : LanguageModLoader.getValue(p.key()));
        }
        return out;
    }

    /** @return a level in words: its divisions' names, else "Country, level n" */
    public static String placeOf(Level l) {
        return l.names().isEmpty() ? LanguageModLoader.format("league_detail_place_level", l.countryName(), l.level())
                : String.join(" / ", l.names());
    }
}
