package com.rndmodgames.futtoboru.engine.career;

import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.Set;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.era.EraRules;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.EraProfile;
import com.rndmodgames.futtoboru.system.data.LanguageData;
import com.rndmodgames.futtoboru.tables.person.ManagerDetailsData;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * MGR-11 (D73, docs/design/MANAGER_CAREER.md 6.4): a top post in another country. Three rules, for the player and every
 * AI man alike (D31), read by the job board's advert, the player's application, a club's approach and AI secretaries'
 * moves ({@code SecretaryMoves}):
 * <ol>
 * <li><b>Fame by distance</b> ({@link #fameAbroad}): a man's name is world-wide but heard less far away: in full in a
 * country he knows (his own, his club's, one he held a post in), {@code abroad.discount-country} of it elsewhere in his
 * continent, {@code abroad.discount-continent} in another continent (the design's other confederation).</li>
 * <li><b>Months to settle</b> ({@link #settleMonths}): each level of the club's language he lacks (CAREER-11's target)
 * is {@code abroad.settle-months-per-level} months; the handicap itself is CAREER-11's first-season committee
 * confidence, this is its why line.</li>
 * <li><b>Foreign coaches</b> ({@link #foreignCoachesAllowed}): the era parameter {@value #FOREIGN_COACHES} of the club's
 * country; absent (no pack says otherwise) = allowed. A man is foreign when his nationality is not the club's
 * country.</li>
 * </ol>
 * Numbers in {@code gamedata/core/career/language_use.json}, all placeholders (D30). Nothing here draws a random number.
 */
public final class AbroadMoves {

    /** the era parameter (TRANSFERS_ABROAD / ERA_RULES): may a club of the country appoint a foreign man to its top post */
    public static final String FOREIGN_COACHES = "league.foreignCoaches";

    private AbroadMoves() {
    }

    // ------------------------------------------------------------------------------------------- countries

    static String countryId(Country c) {
        return c == null ? null : c.getDataId();
    }

    static String continentId(Country c) {
        if (c == null || c.getContinent() == null) {
            return null;
        }
        return c.getContinent().getDataId() != null ? c.getContinent().getDataId() : String.valueOf(c.getContinent().getId());
    }

    /** @return the countries his name is known in at full worth: his nationality, his club's, every club he held a post at */
    static Set<Country> knownCountries(SaveGame game, Person man) {
        Set<Country> out = new LinkedHashSet<>();
        if (man == null) {
            return out;
        }
        if (man.getCountry() != null) {
            out.add(man.getCountry());
        }
        if (game != null && man.getCurrentClubId() != null) {
            Club own = game.getClubById(man.getCurrentClubId());
            if (own != null && own.getCountry() != null) {
                out.add(own.getCountry());
            }
        }
        if (game != null) {
            for (Spells.Spell s : Spells.rows(man, man.getCurrentClubId())) {
                Club c = s.clubId() == null ? null : game.getClubById(s.clubId());
                if (c != null && c.getCountry() != null) {
                    out.add(c.getCountry());
                }
            }
        }
        return out;
    }

    /** @return true when the club is in a country he is not known in at full worth */
    public static boolean isAbroad(SaveGame game, Person man, Club club) {
        return distanceFactor(game, man, club) < 1;
    }

    /**
     * @return the share of his fame heard at {@code club}: 1 in a country he knows (or when a country is unknown), the
     *         continent's share in another country of a continent he knows, else the far share
     */
    public static double distanceFactor(SaveGame game, Person man, Club club) {
        String target = club == null ? null : countryId(club.getCountry());
        Set<Country> known = knownCountries(game, man);
        if (target == null || known.isEmpty()) {
            return 1;
        }
        String continent = continentId(club.getCountry());
        boolean nearby = false;
        for (Country c : known) {
            if (target.equals(countryId(c))) {
                return 1;
            }
            nearby |= continent != null && continent.equals(continentId(c));
        }
        return CareerLanguages.num(nearby ? "abroad.discount-country" : "abroad.discount-continent");
    }

    /** @return his fame as the club's committee hears it (his reputation discounted by distance) */
    public static int fameAbroad(SaveGame game, Person man, Club club) {
        if (man == null) {
            return 0;
        }
        return (int) Math.round(man.getReputation() * distanceFactor(game, man, club));
    }

    /** @return the standing distance takes off his name at the club (0 at home) */
    public static int fameShort(SaveGame game, Person man, Club club) {
        return man == null ? 0 : man.getReputation() - fameAbroad(game, man, club);
    }

    // ------------------------------------------------------------------------------------------- language

    /** @return the months he needs to settle at the club for the language he lacks (0 when he speaks it well enough) */
    public static int settleMonths(Person man, Club club) {
        if (man == null || club == null) {
            return 0;
        }
        return (int) Math.round(CareerLanguages.shortOf(man, club) * CareerLanguages.num("abroad.settle-months-per-level"));
    }

    // ------------------------------------------------------------------------------------------- era rule

    /** @return true when the era read allows a foreign top post: the parameter absent or true */
    public static boolean foreignCoachesAllowed(EraProfile.Resolved era) {
        return era == null || !era.has(FOREIGN_COACHES) || era.getBoolean(FOREIGN_COACHES);
    }

    /** @return true when the man is not a national of the club's country (both known) */
    public static boolean isForeign(Person man, Club club) {
        String his = man == null ? null : countryId(man.getCountry());
        String its = club == null ? null : countryId(club.getCountry());
        return his != null && its != null && !his.equals(its);
    }

    /** @return true when the club may appoint the man today: a national, or its country's era allows foreign coaches */
    public static boolean mayAppoint(SaveGame game, Person man, Club club) {
        if (!isForeign(man, club)) {
            return true;
        }
        LocalDate today = game != null && game.getGameDate() != null ? game.getGameDate().toLocalDate() : null;
        EraProfile.Resolved era;
        try {
            era = EraRules.at(today, countryId(club.getCountry()), null);
        } catch (RuntimeException e) {
            era = null; // no era data (a bare test world): the rule is absent, so allowed
        }
        return foreignCoachesAllowed(era);
    }

    // ------------------------------------------------------------------------------------------- words (D46)

    static String countryName(SaveGame game, Club club) {
        Country c = club == null ? null : club.getCountry();
        if (c == null) {
            return "";
        }
        String name = c.getNameOn(game != null && game.getGameDate() != null ? game.getGameDate().toLocalDate() : null);
        return name == null ? "" : name;
    }

    static String languageName(String id) {
        LanguageData data = DatabaseLoader.getInstance() != null ? DatabaseLoader.getInstance().getLanguageData() : null;
        LanguageData.Language l = data == null ? null : data.language(id);
        return l != null && l.name() != null ? l.name() : id;
    }

    /** @return his name as words and stars, heard by others (the spread follows the observer, D46) */
    static String fameWords(int reputation) {
        return PerceptionStars.withText(LanguageModLoader.getValue(ManagerDetailsData.reputationKey(reputation)),
                ManagerDetailsData.reputationStars(reputation, ManagerDetailsData.OTHER_SPREAD));
    }

    /**
     * @return the advert's or offer's why line for a post abroad ("Abroad in Germany: your name, Well regarded (3
     *         stars) at home, is heard as Of local note (2 stars) here. Little German: about 9 months to settle in."),
     *         or null for a post at home
     */
    public static String line(SaveGame game, Person man, Club club) {
        if (man == null || club == null) {
            return null;
        }
        if (!mayAppoint(game, man, club)) {
            return LanguageModLoader.format("mgr11_foreign_closed", countryName(game, club));
        }
        boolean abroad = isAbroad(game, man, club);
        int months = settleMonths(man, club);
        if (!abroad && months == 0) {
            return null;
        }
        StringBuilder out = new StringBuilder();
        if (abroad) {
            out.append(LanguageModLoader.format("mgr11_abroad_fame", countryName(game, club), fameWords(man.getReputation()),
                    fameWords(fameAbroad(game, man, club))));
        }
        if (months > 0) {
            if (out.length() > 0) {
                out.append(' ');
            }
            out.append(LanguageModLoader.format("mgr11_settle", languageName(CareerLanguages.languageOf(club)),
                    GameFormat.integer(months)));
        }
        return out.toString();
    }
}
