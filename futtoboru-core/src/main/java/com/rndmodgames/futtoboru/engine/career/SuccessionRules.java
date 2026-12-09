package com.rndmodgames.futtoboru.engine.career;

/**
 * SUCC-01 (D83, docs/design/SUCCESSION_V2.md 3, 4.1, 7): the succession numbers from
 * {@code gamedata/core/career/succession.json}, all placeholders until sourced (D30): the successor kind weights by
 * country and date (Q-9), the keep shares per kind and skill (4.1), the relearn multiplier, the early hand-over legacy
 * cost (Q-4) and the young-heir penalty (Q-6). SUCC-02/03/10 read them; nothing here draws.
 */
public final class SuccessionRules {

    private static final DatedRules TABLE = DatedRules.load("gamedata/core/career/succession.json");

    private SuccessionRules() {
    }

    /** @return how often a club of this country names this kind of successor in this year (0 when no row) */
    public static double kindWeight(String kind, String country, int year) {
        return TABLE.value("kind-weight", kind, country, year, 0);
    }

    /** @return the share of the old man's points above the new man's own that a man of this kind keeps (0..1) */
    public static double keepShare(String kind, String skill, String country, int year) {
        return TABLE.value("keep-share", kind + "." + skill, country, year, 0);
    }

    /** @return the growth multiplier while the relearn pool lasts (0: this kind has no pool) */
    public static double relearnRate(String kind, String country, int year) {
        return TABLE.value("relearn-rate", kind, country, year, 0);
    }

    /** @return the age under which a voluntary hand-over costs the legacy a share */
    public static int earlyHandoverAge(String country, int year) {
        return (int) TABLE.value("early-handover", "age", country, year, 60);
    }

    /** @return the share of the legacy a voluntary hand-over under that age costs */
    public static double earlyHandoverLegacyShare(String country, int year) {
        return TABLE.value("early-handover", "legacy-share", country, year, 0);
    }

    /** @return a young-heir penalty number: {@code committee-trust} points, {@code fan-tiers}, {@code legacy-share} */
    public static double youngHeir(String key, String country, int year) {
        return TABLE.value("young-heir", key, country, year, 0);
    }

    /** SUCC-02 (4.4): a legacy score number: {@code fame-point}, {@code honour}, {@code season}, {@code end.<reason>} */
    public static double legacyScore(String key, String country, int year) {
        return TABLE.value("legacy-score", key, country, year, 0);
    }

    /** SUCC-02 (4.4): the share of the legacy score a kind takes into {@code fame}, {@code committee} or {@code fans} */
    public static double legacySplit(String kind, String part, String country, int year) {
        return TABLE.value("legacy-split", kind + "." + part, country, year, 0);
    }

    /** SUCC-02 (4.4): a flat legacy number of a kind's own (a local committee man's seat: {@code committee}) */
    public static double legacyFlat(String kind, String part, String country, int year) {
        return TABLE.value("legacy-flat", kind + "." + part, country, year, 0);
    }

    /** SUCC-11 (4.5): the old man's backing: {@code start}, {@code weekly}, {@code seasons}, {@code good-fame}, {@code bad-fame} */
    public static double backing(String key, String country, int year) {
        return TABLE.value("committee-backing", key, country, year, 0);
    }

    /** SUCC-11 (Q-10): the doctor's letter: {@code min-age} (the age the risk counts as high), {@code lead-months} */
    public static double doctor(String key, String country, int year) {
        return TABLE.value("doctor", key, country, year, 0);
    }

    /** SUCC-08 (4.4): a fan-standing number: {@code honour}, {@code derby-win}, {@code derby-loss}, {@code year}, {@code band}, {@code ex-player-carry} */
    public static double fanStanding(String key, String country, int year) {
        return TABLE.value("fan-standing", key, country, year, 0);
    }

    /** SUCC-02 (4.3): a language number: {@code heir.min-level}, {@code heir.step}, {@code protege.club-years}, ... */
    public static double language(String key, String country, int year) {
        return TABLE.value("language", key, country, year, 0);
    }

    /** @return true when the row that holds is an unsourced placeholder (listed for review, D30) */
    public static boolean isPlaceholder(String group, String key, String country, int year) {
        return TABLE.placeholder(group, key, country, year);
    }

    /** SUCC-17: the same table for the XP/level curve ({@link CareerLevels}) */
    static DatedRules table() {
        return TABLE;
    }

    public static int rowCount() {
        return TABLE.size();
    }
}
