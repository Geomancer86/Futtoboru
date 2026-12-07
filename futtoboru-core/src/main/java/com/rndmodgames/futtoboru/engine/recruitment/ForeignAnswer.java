package com.rndmodgames.futtoboru.engine.recruitment;

import java.time.LocalDate;
import java.util.Locale;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.language.LanguageSkill;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * TRF-11 (D73, TRANSFERS_ABROAD 8): the man's answer to an approach from a club in another country. The wage (the
 * offer read in his own money against what he keeps) is weighed as for any approach ({@link Poaching#goes}); abroad
 * two more things weigh on it: whether he speaks the buyer's language ({@code Person.languages}, his home language,
 * else his country's), and how far the buyer's country is from home (same continent, or across the sea). The chance
 * he goes is the wage chance times the two factors, so a man may refuse to go abroad at any price; the why line names
 * the three. Pure: no draw, nothing changed, so a domestic approach never comes here and stays byte for byte as
 * before. All weights are placeholders (D30).
 */
public final class ForeignAnswer {

    /** he speaks the buyer's language: no weight against the move */
    static final double LANGUAGE_SHARED = 1.0;
    /** he has none of it: placeholder (D30) */
    static final double LANGUAGE_NONE = 0.7;
    /** the buyer's country is on his own continent */
    static final double DISTANCE_NEAR = 1.0;
    /** an ocean between him and home: placeholder (D30) */
    static final double DISTANCE_FAR = 0.75;
    /** the offer at this many times his wage reads as a strong pull */
    static final double WAGE_STRONG = 1.5;
    /** the least chance he goes once he is weighing it */
    static final double FLOOR = 0.02;
    /** speaking at this level or better counts as having the language (2 basic) */
    static final int SPEAKS = 2;

    /** the national language of each market's country: placeholder (D30); languages.json lists only a few */
    static final Map<String, String> LANGUAGE_OF = Map.ofEntries(Map.entry("england", "english"),
            Map.entry("scotland", "english"), Map.entry("wales", "english"), Map.entry("ireland", "english"),
            Map.entry("italy", "italian"), Map.entry("spain", "spanish"), Map.entry("argentina", "spanish"),
            Map.entry("uruguay", "spanish"), Map.entry("colombia", "spanish"), Map.entry("mexico", "spanish"),
            Map.entry("chile", "spanish"), Map.entry("paraguay", "spanish"), Map.entry("peru", "spanish"),
            Map.entry("brazil", "portuguese"), Map.entry("portugal", "portuguese"), Map.entry("france", "french"),
            Map.entry("west-germany", "german"), Map.entry("germany", "german"), Map.entry("austria", "german"),
            Map.entry("switzerland", "german"), Map.entry("netherlands", "dutch"), Map.entry("hungary", "hungarian"),
            Map.entry("yugoslavia", "serbo-croatian"), Map.entry("soviet-union", "russian"),
            Map.entry("sweden", "swedish"), Map.entry("denmark", "danish"), Map.entry("norway", "norwegian"));
    /** the continent of each market's country when the country carries none: placeholder (D30) */
    static final Map<String, String> CONTINENT_OF = Map.ofEntries(Map.entry("argentina", "south-america"),
            Map.entry("uruguay", "south-america"), Map.entry("brazil", "south-america"),
            Map.entry("colombia", "south-america"), Map.entry("chile", "south-america"),
            Map.entry("paraguay", "south-america"), Map.entry("peru", "south-america"),
            Map.entry("mexico", "north-america"), Map.entry("united-states", "north-america"));
    static final String EUROPE = "europe";

    static final String KEY = "trf11_";

    /**
     * The answer of one man to one approach from abroad.
     *
     * @param wageRatio the offer over what he keeps (both in his money)
     * @param speaks    he speaks the buyer's language
     * @param near      the buyer's country is on his continent
     * @param factor    the language and distance weights multiplied (1 = nothing against the move)
     * @param why       the line naming the three
     */
    public record Answer(double wageRatio, boolean speaks, boolean near, double factor, String why) {

        /** @return the wage chance {@code wageChance} weighed by language and distance */
        public double weigh(double wageChance) {
            return Math.max(FLOOR, Math.min(1.0, wageChance * factor));
        }
    }

    private ForeignAnswer() {
    }

    /**
     * @param man          the man approached
     * @param buyer        the club abroad that offers
     * @param own          his club
     * @param offeredPence the buyer's weekly offer read in his club's money
     * @param keepPence    what he keeps by staying (his wage, or a counter-offer above it)
     */
    public static Answer of(Player man, Club buyer, Club own, int offeredPence, int keepPence, LocalDate day) {
        double ratio = offeredPence / (double) Math.max(12, keepPence);
        String to = ContractCalendar.countryOf(buyer);
        String home = homeCountry(man, own);
        String language = to != null ? LANGUAGE_OF.get(to) : null;
        boolean speaks = language == null || speaks(man, language, to, home);
        boolean near = continent(to, buyer) == null || continent(to, buyer).equals(continent(home, own));
        // TRF-14: while his union is on strike (Argentina 1948) an offer from abroad is the more welcome
        double factor = (speaks ? LANGUAGE_SHARED : LANGUAGE_NONE) * (near ? DISTANCE_NEAR : DISTANCE_FAR)
                * OutlawLeagues.strikePull(own, day);
        String name = man != null ? CandidateSources.name(man.getPerson()) : "";
        String wage = ratio >= WAGE_STRONG ? LanguageModLoader.format(KEY + "wage_strong", times(ratio))
                : ratio > 1 ? LanguageModLoader.format(KEY + "wage_better", times(ratio))
                        : LanguageModLoader.getValue(KEY + "wage_none");
        String lang = language == null ? LanguageModLoader.getValue(KEY + "lang_unknown")
                : LanguageModLoader.format(KEY + (speaks ? "lang_yes" : "lang_no"), languageName(language));
        String far = LanguageModLoader.format(KEY + (near ? "near" : "far"), countryName(buyer, to, day));
        String why = LanguageModLoader.format(KEY + "answer", name, buyer != null ? buyer.getName() : "", wage, lang,
                far);
        String strike = OutlawLeagues.strikeLine(own, day);
        if (strike != null) {
            why += " " + strike;
        }
        return new Answer(ratio, speaks, near, factor, why);
    }

    /** @return the country he calls home: his nationality, else his club's */
    static String homeCountry(Player man, Club own) {
        Person person = man != null ? man.getPerson() : null;
        Country c = person != null ? person.getCountry() : null;
        if (c != null && c.getDataId() != null) {
            return c.getDataId();
        }
        return ContractCalendar.countryOf(own);
    }

    /**
     * @return true when he speaks {@code language}: his skill in it, his home language, else (no language data) the
     *         language of his country; an oriundo of the buyer's country speaks it at home
     */
    static boolean speaks(Player man, String language, String buyerCountry, String home) {
        Person person = man != null ? man.getPerson() : null;
        if (person != null) {
            LanguageSkill s = person.getLanguage(language);
            if (s != null && s.getSpeak() >= SPEAKS) {
                return true;
            }
            if (language.equals(person.getHomeLanguage())) {
                return true;
            }
            if (buyerCountry != null && buyerCountry.equals(person.getParentsOrigin())) {
                return true;
            }
            if (!person.getLanguages().isEmpty() || person.getHomeLanguage() != null) {
                return false; // his languages are known, and this is not one of them
            }
        }
        return home != null && language.equals(LANGUAGE_OF.get(home));
    }

    /** @return the continent of a country: the placeholder list, else the country's own, else Europe */
    static String continent(String country, Club club) {
        if (country == null) {
            return null;
        }
        String listed = CONTINENT_OF.get(country);
        if (listed != null) {
            return listed;
        }
        Country c = club != null ? club.getCountry() : null;
        if (c != null && country.equals(c.getDataId()) && c.getContinent() != null
                && c.getContinent().getDataId() != null) {
            return c.getContinent().getDataId();
        }
        return EUROPE;
    }

    private static String times(double ratio) {
        return String.format(Locale.ROOT, "%.1f", ratio);
    }

    private static String languageName(String id) {
        return Character.toUpperCase(id.charAt(0)) + id.substring(1).replace('-', ' ');
    }

    private static String countryName(Club club, String id, LocalDate day) {
        Country c = club != null ? club.getCountry() : null;
        String name = c != null ? (day != null ? c.getNameOn(day) : null) : null;
        if (name == null && c != null) {
            name = c.getCommonName();
        }
        if (name == null || name.isEmpty()) {
            name = id == null ? "" : Character.toUpperCase(id.charAt(0)) + id.substring(1).replace('-', ' ');
        }
        return name;
    }
}
