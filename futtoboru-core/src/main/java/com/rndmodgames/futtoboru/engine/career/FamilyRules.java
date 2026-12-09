package com.rndmodgames.futtoboru.engine.career;

/**
 * SUCC-01 (D83, docs/design/SUCCESSION_V2.md 3.1, 7): the family numbers from
 * {@code gamedata/core/people/family.json} by country and date, placeholders until SUCC-12/SUCC-R source them (D30):
 * marriage age band, child spacing and cap, school leaving age, heir minimum age, the year women may hold the post
 * (Sandbox frees it) and the naming custom. SUCC-05/06 read them; nothing here draws.
 */
public final class FamilyRules {

    private static final DatedRules TABLE = DatedRules.load("gamedata/core/people/family.json");

    private FamilyRules() {
    }

    private static int num(String key, String country, int year, int def) {
        return (int) TABLE.value("family", key, country, year, def);
    }

    public static int marryAgeMin(String country, int year) {
        return num("marry-age-min", country, year, 25);
    }

    /**
     * FAM-AGES (D83): the age this person first marries at, centred on the sourced mean age of first marriage for the
     * country and date (men or women) with a seeded spread ({@code first-marriage-age-spread}, placeholder, D30). The draw
     * depends only on {@code key}, so it is the same on every call.
     *
     * @return the age, or -1 when no sourced row covers the country and date (callers fall back to the placeholders)
     */
    public static int firstMarriageAge(String country, int year, boolean male, String key) {
        String k = male ? "first-marriage-age-men" : "first-marriage-age-women";
        if (!TABLE.has("family", k, country, year)) {
            return -1;
        }
        double mean = TABLE.value("family", k, country, year, 0);
        double spread = TABLE.value("family", "first-marriage-age-spread", country, year, 3);
        com.rndmodgames.futtoboru.engine.random.RandomSource rng =
                com.rndmodgames.futtoboru.engine.random.RandomSource.seeded(key.hashCode()).fork("family:firstmarriage");
        double u = rng.nextDouble() + rng.nextDouble() - 1.0; // triangular, mean 0
        return Math.max(16, (int) Math.round(mean + u * spread));
    }

    public static int marryAgeMax(String country, int year) {
        return num("marry-age-max", country, year, 30);
    }

    public static int childSpacingMin(String country, int year) {
        return num("child-spacing-min", country, year, 2);
    }

    public static int childSpacingMax(String country, int year) {
        return num("child-spacing-max", country, year, 3);
    }

    public static int childCap(String country, int year) {
        return num("child-cap", country, year, 4);
    }

    public static int leaveSchoolAge(String country, int year) {
        return num("leave-school-age", country, year, 12);
    }

    public static int heirMinAge(String country, int year) {
        return num("heir-min-age", country, year, 21);
    }

    /** @return the first year a woman may hold the post in this country (Historical mode; Sandbox ignores it) */
    public static int womenInPostFrom(String country, int year) {
        return num("women-in-post-from", country, year, Integer.MAX_VALUE);
    }

    /** @return true when sons take both surnames (the two-apellidos custom) */
    public static boolean twoSurnames(String country, int year) {
        return num("naming-two-surnames", country, year, 0) != 0;
    }

    /** SUCC-05: the most brothers and sisters drawn at New Game */
    public static int siblingsMax(String country, int year) {
        return num("siblings-max", country, year, 3);
    }

    /** SUCC-05: a brother or sister is born up to this many years before or after the man */
    public static int siblingAgeGap(String country, int year) {
        return num("sibling-age-gap", country, year, 8);
    }

    /** SUCC-05: the bride is up to this many years younger than the man */
    public static int spouseAgeGap(String country, int year) {
        return num("spouse-age-gap", country, year, 6);
    }

    /** SUCC-05: no more children once the wife is past this age */
    public static int motherAgeMax(String country, int year) {
        return num("mother-age-max", country, year, 42);
    }

    /** SUCC-05: no marriage letter after this age */
    public static int marryOfferAgeLast(String country, int year) {
        return num("marry-offer-age-last", country, year, 50);
    }

    /** SUCC-05: days to answer a marriage letter */
    public static int marriageReplyDays(String country, int year) {
        return num("marriage-reply-days", country, year, 30);
    }

    /** SUCC-06 (Q-6): the youngest child offered as an heir card; under {@link #heirMinAge} he carries the penalty */
    public static int heirYoungestAge(String country, int year) {
        return num("heir-youngest-age", country, year, 16);
    }

    /**
     * SUCC-06 (3.1): a schooling seed of a path ({@code ground-staff}, {@code grammar}, {@code trade}): {@code skill} is
     * a craft skill id, {@code dressing-room}, {@code committee} or {@code fan-tiers}
     */
    public static int schoolingSeed(String path, String skill, String country, int year) {
        return (int) TABLE.value("schooling", path + "." + skill, country, year, 0);
    }

    /** SUCC-14: the weight of a path a child takes at the leaving age: school, trade, football or leave */
    public static int pathWeight(String path, String country, int year) {
        return num("path-weight-" + path, country, year, 1);
    }

    /** SUCC-14: the age a child marries from (a seeded chance each month after) */
    public static int childMarryAge(String country, int year) {
        return num("child-marry-age", country, year, 24);
    }

    /** SUCC-14: the age a football child plays a first match */
    public static int firstMatchAge(String country, int year) {
        return num("first-match-age", country, year, 16);
    }

    public static boolean isPlaceholder(String key, String country, int year) {
        return TABLE.placeholder("family", key, country, year);
    }

    public static int rowCount() {
        return TABLE.size();
    }
}
