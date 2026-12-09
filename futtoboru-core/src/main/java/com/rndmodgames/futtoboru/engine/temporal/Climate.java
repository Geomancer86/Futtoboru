package com.rndmodgames.futtoboru.engine.temporal;

import java.time.LocalDate;
import java.time.Month;
import java.util.Set;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;

/**
 * ARG-PLAY-2b (D43, docs/design/ARGENTINA_PLAYABLE.md): the one source of the climate's months. The weather, the
 * frost that calls a ground off, the winter upkeep of the turf and the "this winter" wording ask here instead of
 * writing a northern month. A country in the southern hemisphere ({@code countries.json} {@code southernHemisphere},
 * Argentina) has its winter from June to August: its day is read as the day six months on in the northern year, so
 * a July day in Buenos Aires weathers like a January day in Lancashire. England (and every country without the flag)
 * reads its own month, so an England career is unchanged.
 *
 * <p>The country is the club's when one is at hand, else the career's (the start season's country when it plays a
 * calendar year, {@link ContractCalendar#country()}), else England's.
 */
public final class Climate {

    /** Season words of the meteorological quarters (Dec-Feb, Mar-May, Jun-Aug, Sep-Nov) in the northern year */
    public static final String WINTER = "winter";
    public static final String SPRING = "spring";
    public static final String SUMMER = "summer";
    public static final String AUTUMN = "autumn";

    /** Southern-hemisphere countries (data ids), installed from the game data at load */
    private static volatile Set<String> southern = Set.of();

    private Climate() {
    }

    /** DatabaseLoader: the countries of the southern hemisphere (data ids) */
    public static void install(Set<String> southernCountries) {
        southern = southernCountries == null ? Set.of() : Set.copyOf(southernCountries);
    }

    /** @return true for a country (data id) of the southern hemisphere */
    public static boolean isSouthern(String countryDataId) {
        return countryDataId != null && southern.contains(countryDataId);
    }

    /** @return the career's country (data id): the start season's on a calendar-year career, else null (England) */
    public static String careerCountry() {
        return ContractCalendar.country();
    }

    /** @return the club's country (data id: {@link com.rndmodgames.futtoboru.engine.country.CountryContext}), else the career's */
    public static String countryOf(Club club) {
        String own = com.rndmodgames.futtoboru.engine.country.CountryContext.of(club); // D80 DC-03a2: club, else its record
        return own != null ? own : careerCountry();
    }

    /**
     * @return the month of the northern year whose weather {@code day} has in the country: its own month in the
     *         north, six months on in the south (July in Buenos Aires = January)
     */
    public static Month month(LocalDate day, String countryDataId) {
        return isSouthern(countryDataId) ? day.getMonth().plus(6) : day.getMonth();
    }

    /** @return {@link #month(LocalDate, String)} in the career's country */
    public static Month month(LocalDate day) {
        return month(day, careerCountry());
    }

    /** @return true in deep winter: December to February in the north, June to August in the south */
    public static boolean isDeepWinter(LocalDate day, String countryDataId) {
        Month m = month(day, countryDataId);
        return m == Month.DECEMBER || m == Month.JANUARY || m == Month.FEBRUARY;
    }

    public static boolean isDeepWinter(LocalDate day) {
        return isDeepWinter(day, careerCountry());
    }

    /** @return true in the windy half: November to March in the north (May to September in the south) */
    public static boolean isWindyHalf(LocalDate day) {
        Month m = month(day);
        return m == Month.NOVEMBER || m == Month.DECEMBER || m == Month.JANUARY || m == Month.FEBRUARY
                || m == Month.MARCH;
    }

    /** @return true in the cold months: November to February in the north (May to August in the south) */
    public static boolean isColdMonths(LocalDate day, String countryDataId) {
        int m = month(day, countryDataId).getValue();
        return m >= 11 || m <= 2;
    }

    /**
     * @return the turf's upkeep multiplier of the month: 1.2 in the cold months (November to February), 1.1 in
     *         spring and autumn (March-April, September-October), 1.0 in summer (May to August), northern months
     */
    public static double upkeepFactor(LocalDate day, String countryDataId) {
        int m = month(day, countryDataId).getValue();
        if (m >= 11 || m <= 2) {
            return 1.2;
        }
        if (m >= 3 && m <= 4) {
            return 1.1;
        }
        if (m >= 9 && m <= 10) {
            return 1.1;
        }
        return 1.0;
    }

    /**
     * @return the first day of the quarter {@code day} falls in (December-February, March-May, June-August,
     *         September-November; the same months in both hemispheres, only their season word differs)
     */
    public static LocalDate quarterStart(LocalDate day) {
        int m = day.getMonthValue();
        int start = m == 12 || m <= 2 ? 12 : m >= 9 ? 9 : m >= 6 ? 6 : 3;
        int year = start == 12 && m <= 2 ? day.getYear() - 1 : day.getYear();
        return LocalDate.of(year, start, 1);
    }

    /** @return the season word of a quarter's start in the country ({@link #WINTER} for December in the north) */
    public static String seasonWord(LocalDate quarterStart, String countryDataId) {
        return switch (month(quarterStart, countryDataId)) {
            case DECEMBER, JANUARY, FEBRUARY -> WINTER;
            case MARCH, APRIL, MAY -> SPRING;
            case JUNE, JULY, AUGUST -> SUMMER;
            default -> AUTUMN;
        };
    }
}
