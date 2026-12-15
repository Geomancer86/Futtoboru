package com.rndmodgames.futtoboru.system.generators;

import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.DatabaseLoader;

/**
 * Name Generator v1
 * 
 * TODO: load names and lastnames from scripts / filesystem
 * 
 * @author Geomancer86
 */
public class NameGenerator {

    /**
     * Generates an unique Name and Lastname Pair
     * 
     * Names will be returned as Name,Lastname separated by commas
     * 
     * NOTE: uniqueness will be managed in-game when adding new players/people to the database
     * 
     * TODO: support for dual names and dual lastnames
     * 
     * @param country
     * @param rng picks the names
     * @return
     */
    public static String [] generateName(Country country, RandomSource rng) {
        
        //
        java.util.List<String> names = DatabaseLoader.getInstance().getFirstNames(country);
        java.util.List<String> lastnames = DatabaseLoader.getInstance().getLastNames(country);
        if (names.size() < 2 || lastnames.size() < 2) {
            throw new IllegalArgumentException("No names to generate a person from " + country);
        }
        return generateName(names, lastnames, rng);
    }

    /**
     * RG-1b (D75, REGENS.md §6.1): a name from the country's pool for a man born in {@code birthYear}
     * ({@code core/names/<country>.json}, his birth decade or the nearest well-filled one; England's pool when the
     * country has none), never a sourced man's barred full name. Two numbers from {@code rng}, like the flat lists;
     * with no pools loaded at all it falls back to {@link #generateName(Country, RandomSource)} on England.
     */
    public static String [] generateName(Country country, int birthYear, RandomSource rng) {
        DatabaseLoader db = DatabaseLoader.getInstance();
        NamePool pool = db.getNamePool(country);
        if (pool != null) {
            return pool.draw(birthYear, rng);
        }
        Country flat = country;
        if (flat == null || db.getFirstNames(flat).size() < 2 || db.getLastNames(flat).size() < 2) {
            flat = db.getCountryByDataId("england");
        }
        return generateName(flat, rng);
    }

    /**
     * FIX-ARGREV-01: a name for a man of a club's or body's country born in {@code birthYear}. A country with a flat
     * list (England) keeps it, draw for draw; a country with only a pool of its own (Argentina, Scotland) takes its
     * pool; one with neither takes the default country's flat list. Never an English name for an Argentine body.
     */
    public static String [] generateForCountry(Country country, int birthYear, RandomSource rng) {
        DatabaseLoader db = DatabaseLoader.getInstance();
        if (country != null && db.getFirstNames(country).size() >= 2 && db.getLastNames(country).size() >= 2) {
            return generateName(country, rng);
        }
        NamePool own = db.getOwnNamePool(country);
        if (own != null) {
            return own.draw(birthYear, rng);
        }
        Country home = db.getCountryByDataId(com.rndmodgames.futtoboru.engine.country.CountryContext.economyDefault());
        return generateName(home, rng);
    }

    /**
     * SUCC-12 (D83 Q-1): the same as {@link #generateName(Country, int, RandomSource)} for a chosen sex. MALE is that
     * method, draw for draw. FEMALE draws her first name from the country's women's list (the default country's when it
     * has none, so a country without women's names still gives a name), her surname from the men's pool.
     */
    public static String [] generateName(Country country, int birthYear, NameSex sex, RandomSource rng) {
        if (sex != NameSex.FEMALE) {
            return generateName(country, birthYear, rng);
        }
        DatabaseLoader db = DatabaseLoader.getInstance();
        NamePool pool = db.getNamePool(country);
        if (pool != null && pool.hasFemale()) {
            return pool.drawFemale(birthYear, rng);
        }
        NamePool home = db.getNamePool(null); // the default country's pool (CountryContext)
        if (home != null && home.hasFemale()) {
            String[] name = home.drawFemale(birthYear, rng);
            if (pool != null) { // keep the country's own surnames
                name[1] = pool.draw(birthYear, rng.fork("female-last"))[1];
            }
            return name;
        }
        return generateName(country, birthYear, rng);
    }

    /**
     * W65-10: a first name and a last name drawn from the given lists, the same draws as
     * {@link #generateName(Country, RandomSource)}, for callers that already hold the lists (an AI-only club's squad).
     */
    public static String [] generateName(java.util.List<String> names, java.util.List<String> lastnames, RandomSource rng) {
        int numberOfNames = names.size();
        int numberOfLastnames = lastnames.size();
        if (numberOfNames < 2 || numberOfLastnames < 2) {
            throw new IllegalArgumentException("No names to generate a person from");
        }
        
        /**
         * TODO: small chance of having more than 1 name or more than 1 lastname or both
         */
        // G-04 fix: nextInt(size - 1) never drew the last name of either list
        String randomName = names.get(rng.nextInt(numberOfNames));
        String randomLastName = lastnames.get(rng.nextInt(numberOfLastnames));
        for (int k = 1; k <= 8 && randomName.equalsIgnoreCase(randomLastName); k++) { // REV3-13: never "Antonio Antonio"
            randomLastName = lastnames.get(rng.fork("name-same:" + k + ":" + randomName + " " + randomLastName).nextInt(numberOfLastnames));
        }
        
        //
        String generatedName [] = new String [2]; 
        
        //
        generatedName[0] = randomName;
        generatedName[1] = randomLastName;        
        
        return generatedName;
    }

    /**
     * REV3-13: {@link #generateForCountry} for a man of a club or body that already has men ({@code taken}, each
     * {first, last}): the draw is kept unless his first given name or his surname is one of theirs, then drawn again
     * from named forks of {@code rng} (the source itself moves by the one draw only). The last draw stays after
     * {@link #MAX_DISTINCT} tries.
     */
    public static String [] generateDistinct(Country country, int birthYear, RandomSource rng,
            java.util.Collection<String[]> taken) {
        String[] name = generateForCountry(country, birthYear, rng);
        for (int k = 1; k <= MAX_DISTINCT && clashes(name, taken); k++) {
            name = generateForCountry(country, birthYear, rng.fork("name-distinct:" + k + ":" + name[0] + " " + name[1]));
        }
        return name;
    }

    static final int MAX_DISTINCT = 24;

    /**
     * NAC67-07: a name for a man made for a post, unique in the world: never the full name of anyone already in
     * {@code everyone} (a sourced man's name included), never the surname of a man of the same profession (so a
     * generated "Juan Zubeldia" does not stand beside the real coach), and distinct from {@code taken} as in
     * {@link #generateDistinct}. The draw is kept as is when it is free; else redrawn from named forks of {@code rng}.
     */
    public static String [] generateInWorld(Country country, int birthYear, RandomSource rng,
            java.util.Collection<com.rndmodgames.futtoboru.data.Person> everyone, Long professionId,
            java.util.Collection<String[]> taken) {
        java.util.Set<String> full = new java.util.HashSet<>();
        java.util.Set<String> sameTradeSurnames = new java.util.HashSet<>();
        if (everyone != null) {
            for (com.rndmodgames.futtoboru.data.Person p : everyone) {
                if (p == null || p.getLastname() == null) {
                    continue;
                }
                full.add(fullKey(p.getName(), p.getLastname()));
                if (professionId != null && p.getPrimaryProfession() != null
                        && professionId.equals(p.getPrimaryProfession().getId())) {
                    sameTradeSurnames.add(p.getLastname().toLowerCase(java.util.Locale.ROOT));
                }
            }
        }
        NamePool pool = DatabaseLoader.getInstance().getOwnNamePool(country);
        String[] name = generateForCountry(country, birthYear, rng);
        for (int k = 1; k <= MAX_DISTINCT && (full.contains(fullKey(name[0], name[1]))
                || (pool != null && pool.isBarredSurname(name[1])) // JUJ-07: never a famous real coach's surname
                || sameTradeSurnames.contains(name[1].toLowerCase(java.util.Locale.ROOT)) || clashes(name, taken)); k++) {
            name = generateForCountry(country, birthYear, rng.fork("name-world:" + k + ":" + name[0] + " " + name[1]));
        }
        return name;
    }

    private static String fullKey(String first, String last) {
        return ((first == null ? "" : first.trim()) + " " + (last == null ? "" : last.trim()))
                .toLowerCase(java.util.Locale.ROOT);
    }

    private static String head(String given) {
        String g = given == null ? "" : given.trim();
        int space = g.indexOf(' ');
        return (space > 0 ? g.substring(0, space) : g).toLowerCase(java.util.Locale.ROOT);
    }

    /** @return true when the name shares a first given name or a surname with one of the men */
    static boolean clashes(String[] name, java.util.Collection<String[]> taken) {
        if (taken == null) {
            return false;
        }
        for (String[] other : taken) {
            if (other != null && other.length >= 2 && (head(other[0]).equals(head(name[0]))
                    || (other[1] != null && other[1].equalsIgnoreCase(name[1])))) {
                return true;
            }
        }
        return false;
    }
}
