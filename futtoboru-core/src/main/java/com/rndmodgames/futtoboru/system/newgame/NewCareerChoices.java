package com.rndmodgames.futtoboru.system.newgame;

import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.Season;

/**
 * U-20e: what the player chose for a new career (the New career screen gathers it, {@link NewCareerBuilder#start}
 * starts the game from it). Plain data, no UI.
 *
 * <ul>
 * <li>{@code season}: the season the career starts in;</li>
 * <li>{@code manager}: the game's owner, a saved manager profile or one made with
 * {@link NewCareerBuilder#buildManager};</li>
 * <li>{@code countries}: the simulated countries (at least one), {@code startingCountry}: where the career begins
 * (one of them);</li>
 * <li>{@code profession}: the background, a {@code playerSelectable} profession;</li>
 * <li>{@code club}: the starting club, or null to start unattached (a profession without a club ignores it).</li>
 * </ul>
 */
public final class NewCareerChoices {

    private Season season;
    private Person manager;
    private final List<Country> countries = new ArrayList<>();
    private Country startingCountry;
    private Profession profession;
    private Club club;
    /** NG-WORLD (DIV-02): the world seed, or null = the seed the session drew for this new game */
    private Long seed;
    /** true when the player typed the seed by hand (a non-default world choice, badged) */
    private boolean seedTyped;

    /** SET-PRESET: the Realism preset dial (Historical by default, Custom after a hand change of a governed row) */
    private RealismPreset preset = RealismPreset.DEFAULT;

    /** DESK-PRESET (D57 Q-G2): who answers which desk from the first day (Secretary's desk by default) */
    private com.rndmodgames.futtoboru.engine.inbox.DeskPreset deskPreset =
            com.rndmodgames.futtoboru.engine.inbox.DeskPreset.DEFAULT;

    /** POL-18: true once the player (or a test) picked a preset; else the club's rung decides at the start */
    private boolean deskPresetPicked;

    public com.rndmodgames.futtoboru.engine.inbox.DeskPreset deskPreset() {
        return deskPreset;
    }

    public boolean deskPresetPicked() {
        return deskPresetPicked;
    }

    /**
     * POL-18: the preset the career starts on: the picked one, else the one of the start rung. FIX-DEV7: a pick the
     * rung does not offer (the manager's desk, then a secretary's start) falls back to the rung's own.
     */
    public com.rndmodgames.futtoboru.engine.inbox.DeskPreset deskPresetFor(String rung) {
        return deskPresetPicked && com.rndmodgames.futtoboru.engine.inbox.DeskPreset.offered(rung).contains(deskPreset)
                ? deskPreset : com.rndmodgames.futtoboru.engine.inbox.DeskPreset.forRung(rung);
    }

    public NewCareerChoices deskPreset(com.rndmodgames.futtoboru.engine.inbox.DeskPreset preset) {
        this.deskPreset = preset != null ? preset : com.rndmodgames.futtoboru.engine.inbox.DeskPreset.DEFAULT;
        this.deskPresetPicked = preset != null;
        return this;
    }

    /** START-AUG (D57 Q-G6): when the career begins (1 April by default) */
    private StartDate startDate = StartDate.DEFAULT;

    public StartDate startDate() {
        return startDate;
    }

    public NewCareerChoices startDate(StartDate start) {
        this.startDate = start != null ? start : StartDate.DEFAULT;
        return this;
    }

    /** FIX-START-HOLIDAY: told each day of the close season played before the desk day (not a choice: a listener) */
    private StartProgress progress = StartProgress.NONE;

    public StartProgress progress() {
        return progress;
    }

    public NewCareerChoices progress(StartProgress listener) {
        this.progress = listener != null ? listener : StartProgress.NONE;
        return this;
    }

    /** E06-PLUMB: true when the world plays its matches on the ECS engine ({@link WorldOptions#ECS_BY_DEFAULT}) */
    private boolean ecsEngine = WorldOptions.ECS_BY_DEFAULT;

    /** E06-PLUMB: true when the new world plays on the ECS engine, false for the instant result */
    public boolean ecsEngine() {
        return ecsEngine;
    }

    public NewCareerChoices ecsEngine(boolean ecs) {
        this.ecsEngine = ecs;
        return this;
    }

    /** TAC-13: true when the new world lifts the era gates of tactic steps (a labelled anachronism; off by default) */
    private boolean anachronism;

    public boolean anachronism() {
        return anachronism;
    }

    public NewCareerChoices anachronism(boolean on) {
        this.anachronism = on;
        return this;
    }

    /** RG-7: regens on (the default) or off, and the share of generated newcomers that are regens */
    private boolean regens = true;
    private RegenShare regenShare = RegenShare.DEFAULT;

    public boolean regens() {
        return regens;
    }

    public NewCareerChoices regens(boolean on) {
        this.regens = on;
        return this;
    }

    /** RG-7b: press hype on (the default) or off */
    private boolean hype = true;

    public boolean hype() {
        return hype;
    }

    public NewCareerChoices hype(boolean on) {
        this.hype = on;
        return this;
    }

    public RegenShare regenShare() {
        return regenShare;
    }

    public NewCareerChoices regenShare(RegenShare share) {
        this.regenShare = share != null ? share : RegenShare.DEFAULT;
        return this;
    }

    /** RG-19: true when only sourced youth dates count; false (placeholder dates on) by default (Q-P5-5) */
    private boolean youthSourcedOnly;

    public boolean youthSourcedOnly() {
        return youthSourcedOnly;
    }

    public NewCareerChoices youthSourcedOnly(boolean on) {
        this.youthSourcedOnly = on;
        return this;
    }

    /** RG-11: the regen archives (mod folder ids) the career opts into; none by default (REGENS Q3) */
    private final java.util.TreeSet<String> regenArchives = new java.util.TreeSet<>();

    /** @return the chosen archive ids, sorted (a copy) */
    public java.util.List<String> regenArchives() {
        return new java.util.ArrayList<>(regenArchives);
    }

    public NewCareerChoices regenArchive(String id, boolean on) {
        if (id != null) {
            if (on) {
                regenArchives.add(id);
            } else {
                regenArchives.remove(id);
            }
        }
        return this;
    }

    /** W-11: the Sandbox rule book picks of the new career (only read when the world setting is Sandbox) */
    private final com.rndmodgames.futtoboru.engine.era.SandboxRules.Picks sandboxPicks =
            new com.rndmodgames.futtoboru.engine.era.SandboxRules.Picks();

    public com.rndmodgames.futtoboru.engine.era.SandboxRules.Picks sandboxPicks() {
        return sandboxPicks;
    }

    /** W-01: the world setting (Historical by default; a preset sets it, a hand pick turns the dial to Custom) */
    private WorldMode worldMode = WorldMode.DEFAULT;

    public WorldMode worldMode() {
        return worldMode;
    }

    public NewCareerChoices worldMode(WorldMode mode) {
        this.worldMode = mode != null ? mode : WorldMode.DEFAULT;
        return this;
    }

    /** LD-02: the league-detail preset id (Historical world by default; LD-06 adds the dial) */
    private String leagueDetail = DetailPresets.TIERS;

    /** LD-02: the per-level hand changes over the preset (none by default) */
    private final java.util.Map<String, Detail> leagueDetailOverrides = new java.util.TreeMap<>();

    public String leagueDetail() {
        return leagueDetail;
    }

    public NewCareerChoices leagueDetail(String presetId) {
        this.leagueDetail = presetId == null || presetId.isBlank() ? DetailPresets.TIERS : presetId;
        return this;
    }

    public java.util.Map<String, Detail> leagueDetailOverrides() {
        return leagueDetailOverrides;
    }

    /** LD-06: the playable dial set by hand, per override key (only where it differs from what the level gets) */
    private final java.util.Map<String, Boolean> leagueDetailPlayable = new java.util.TreeMap<>();

    public java.util.Map<String, Boolean> leagueDetailPlayable() {
        return leagueDetailPlayable;
    }

    /** LD-02: true when the league detail differs from the default world (the summary badges it) */
    public boolean leagueDetailNonDefault() {
        return WorldOptions.nonDefaultLeagueDetail(leagueDetail, leagueDetailOverrides);
    }

    /** DIFF-01: the difficulty level (Normal by default; inert until DIFF-02) */
    private Difficulty difficulty = Difficulty.DEFAULT;

    public Difficulty difficulty() {
        return difficulty;
    }

    /** DIFF-03: the rows picked by hand for a Custom career (a row not here is as Normal) */
    private final java.util.Map<String, Double> customMods = new java.util.TreeMap<>();

    public java.util.Map<String, Double> customMods() {
        return customMods;
    }

    /** DIFF-04: the RPG pick entries chosen (Custom only; {@link RpgPicks#valid} drops them on any other level) */
    private final java.util.List<String> rpgPicks = new java.util.ArrayList<>();

    public java.util.List<String> rpgPicks() {
        return rpgPicks;
    }

    public NewCareerChoices difficulty(Difficulty level) {
        this.difficulty = level != null ? level : Difficulty.DEFAULT;
        return this;
    }

    public RealismPreset preset() {
        return preset;
    }

    public NewCareerChoices preset(RealismPreset preset) {
        this.preset = preset != null ? preset : RealismPreset.DEFAULT;
        return this;
    }

    /** the world seed, or null for the seed the session already drew */
    public Long seed() {
        return seed;
    }

    public NewCareerChoices seed(Long seed) {
        this.seed = seed;
        return this;
    }

    /** true when the seed was typed by hand (not the drawn one, not a dice roll) */
    public boolean seedTyped() {
        return seedTyped;
    }

    public NewCareerChoices seedTyped(boolean typed) {
        this.seedTyped = typed;
        return this;
    }

    /**
     * NG-WORLD: the seed text of the World step read as a seed: digits with an optional minus, else any other text
     * hashed to a number (so "preston" is a seed too, the same one every time); null for blank text.
     */
    public static Long parseSeed(String text) {
        if (text == null || text.trim().isEmpty()) {
            return null;
        }
        String t = text.trim();
        try {
            return Long.parseLong(t);
        } catch (NumberFormatException e) {
            long h = 1125899906842597L;
            for (int i = 0; i < t.length(); i++) {
                h = 31 * h + t.charAt(i);
            }
            return h;
        }
    }

    public Season season() {
        return season;
    }

    public NewCareerChoices season(Season season) {
        this.season = season;
        return this;
    }

    public Person manager() {
        return manager;
    }

    public NewCareerChoices manager(Person manager) {
        this.manager = manager;
        return this;
    }

    /** the selected countries (a live list: the screen adds and removes) */
    public List<Country> countries() {
        return countries;
    }

    public NewCareerChoices countries(List<Country> selected) {
        countries.clear();
        if (selected != null) {
            countries.addAll(selected);
        }
        return this;
    }

    /** the starting country, or the first selected country when none was picked (or the one picked was dropped) */
    public Country startingCountry() {
        if (startingCountry != null && countries.contains(startingCountry)) {
            return startingCountry;
        }
        return countries.isEmpty() ? null : countries.get(0);
    }

    public NewCareerChoices startingCountry(Country country) {
        this.startingCountry = country;
        return this;
    }

    public Profession profession() {
        return profession;
    }

    public NewCareerChoices profession(Profession profession) {
        this.profession = profession;
        return this;
    }

    /** the starting club; null = unattached */
    public Club club() {
        return club;
    }

    public NewCareerChoices club(Club club) {
        this.club = club;
        return this;
    }

    /** NAT-24: the country data id of the national post the career starts in, or null (a club career as before) */
    private String nationalPost;

    public String nationalPost() {
        return nationalPost;
    }

    public NewCareerChoices nationalPost(String country) {
        this.nationalPost = country == null || country.isBlank() ? null : country;
        return this;
    }
}
