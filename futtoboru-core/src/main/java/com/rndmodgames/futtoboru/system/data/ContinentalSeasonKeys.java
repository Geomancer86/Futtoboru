package com.rndmodgames.futtoboru.system.data;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * CONT-04 (CONTINENTAL_CUPS 3.2): maps a domestic season key to the continental edition it feeds, and an edition back
 * to the season that feeds it, across split ({@code 1964-65}) and calendar-year ({@code 1965}) keys. Pure logic: the
 * edition's kind comes from its competition file ({@code seasonKey}), the domestic kind from the key itself.
 *
 * <p>Two edges, two rules:
 * <ul>
 * <li><b>Domestic entry</b> (champion, cup-winner, runner-up): the club enters the first edition that starts after its
 * season ends. A split season ends in May, a calendar season in December; a split edition starts in September, a
 * calendar edition in February. So England 1964-65 and Sweden 1964 both feed UEFA 1965-66 (the Nordic season ends after
 * UEFA 1964-65 has begun), and Argentina 1965 feeds the Libertadores 1966.</li>
 * <li><b>Winner-of</b> (the Intercontinental): the edition that starts in the year the feeding edition ends, so the
 * European Cup 1965-66 and the Libertadores 1966 both feed the Intercontinental 1966.</li>
 * </ul>
 * Month cut-offs per country are not modelled yet (the design's <i>verify</i> notes); a later pack may add them.
 */
public final class ContinentalSeasonKeys {

    /** How a season or edition is keyed. */
    public enum Kind {
        /** {@code 1965-66}: August/September to May. */
        SPLIT,
        /** {@code 1966}: one calendar year. */
        CALENDAR;

        /** The kind of a season key ({@code 1964-65} split, {@code 1965} calendar). */
        public static Kind of(String key) {
            return parseKey(key)[1] == 1 ? SPLIT : CALENDAR;
        }

        /**
         * A competition's {@code seasonKey} field ({@code split} or {@code calendar}); when absent, the kind of its
         * first season {@code from}.
         */
        public static Kind parse(String field, String from) {
            if (field == null) {
                return from == null ? SPLIT : of(from);
            }
            return Kind.valueOf(field.toUpperCase(Locale.ROOT));
        }
    }

    private static final Pattern KEY = Pattern.compile("^(\\d{4})(?:-(\\d{2}|\\d{4}))?$");

    private ContinentalSeasonKeys() {
    }

    /** The domestic entry rule: the edition of a {@code editionKind} competition that {@code domesticKey} feeds. */
    public static String editionFed(String domesticKey, Kind editionKind) {
        int end = endYear(domesticKey);
        return key(end + entryLag(Kind.of(domesticKey), editionKind), editionKind);
    }

    /** The edition that {@code competition} plays fed by {@code domesticKey} (England 1964-65 to UEFA 1965-66). */
    public static String editionFed(String domesticKey, ContinentalCompetitions.Competition competition) {
        return editionFed(domesticKey, competition.seasonKey());
    }

    /** Back: the domestic season of {@code domesticKind} that feeds {@code editionKey} (UEFA 1965-66 from 1964-65). */
    public static String feedingSeason(String editionKey, Kind domesticKind) {
        Kind editionKind = Kind.of(editionKey);
        int end = startYear(editionKey) - entryLag(domesticKind, editionKind);
        return key(domesticKind == Kind.SPLIT ? end - 1 : end, domesticKind);
    }

    /** The winner-of rule: the edition of a {@code toKind} competition fed by edition {@code fromEditionKey}. */
    public static String editionAfter(String fromEditionKey, Kind toKind) {
        return key(endYear(fromEditionKey), toKind);
    }

    /** Back: the edition of a {@code fromKind} competition whose winner plays in {@code toEditionKey}. */
    public static String feedingEdition(String toEditionKey, Kind fromKind) {
        int end = startYear(toEditionKey);
        return key(fromKind == Kind.SPLIT ? end - 1 : end, fromKind);
    }

    /** The start year of a season key ({@code 1964-65}, {@code 1899-00}, {@code 1899-1900} or {@code 1965}). */
    public static int startYear(String key) {
        return parseKey(key)[0];
    }

    /** The year a season ends: the start year plus one for a split key. */
    public static int endYear(String key) {
        int[] p = parseKey(key);
        return p[0] + p[1];
    }

    /** The key of the season starting in {@code startYear}: {@code 1965-66} (game style) or {@code 1965}. */
    public static String key(int startYear, Kind kind) {
        return kind == Kind.SPLIT ? com.rndmodgames.futtoboru.data.Season.label(startYear) : Integer.toString(startYear);
    }

    /**
     * Years from the end of a domestic season to the start of the edition it feeds: a split season (May) is over
     * before a split edition starts (September) the same year; every other pair waits for the next year.
     */
    private static int entryLag(Kind domestic, Kind edition) {
        return domestic == Kind.SPLIT && edition == Kind.SPLIT ? 0 : 1;
    }

    /** {start year, 1 for split or 0 for calendar}; throws on a malformed key. */
    private static int[] parseKey(String key) {
        Matcher m = key == null ? null : KEY.matcher(key);
        if (m == null || !m.matches()) {
            throw new IllegalArgumentException("not a season key: " + key);
        }
        int start = Integer.parseInt(m.group(1));
        String end = m.group(2);
        if (end == null) {
            return new int[] {start, 0};
        }
        int expected = end.length() == 2 ? (start + 1) % 100 : start + 1;
        if (Integer.parseInt(end) != expected) {
            throw new IllegalArgumentException("not a season key: " + key);
        }
        return new int[] {start, 1};
    }
}
