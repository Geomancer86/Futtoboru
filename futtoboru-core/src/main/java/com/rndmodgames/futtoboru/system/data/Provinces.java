package com.rndmodgames.futtoboru.system.data;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.HashMap;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.State;

/**
 * FIX-ASMR-03 (D89): a club's province. The club record's optional {@code province} is a slug of a name in
 * {@code mods/states/<country>.txt} ("cordoba", "ciudad-de-buenos-aires"); {@link #of} resolves it to the {@link State}
 * the blocs read ({@code Club.getState()}). A club with no province, or one the file does not know, has no state.
 */
public final class Provinces {

    private static final Map<String, Map<String, State>> BY_COUNTRY = new HashMap<>();

    private Provinces() {
    }

    /** the lower-case, hyphenated, accent-free form of a province name */
    public static String slug(String name) {
        String s = Normalizer.normalize(name, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase();
        return s.replaceAll("[^a-z]+", "-").replaceAll("^-|-$", "");
    }

    /** the province named by {@code slug} among the provinces of the country, or null */
    public static State of(Country country, String slug) {
        if (country == null || country.getCommonName() == null || slug == null || slug.isBlank()) {
            return null;
        }
        return table(country.getCommonName().toLowerCase()).get(slug);
    }

    /** sets the province of the club's record on the club (no change when the record names none) */
    public static void apply(Club club, String slug) {
        State state = of(club.getCountry(), slug);
        if (state != null) {
            club.setState(state);
        }
    }

    private static synchronized Map<String, State> table(String country) {
        return BY_COUNTRY.computeIfAbsent(country, c -> {
            Map<String, State> out = new HashMap<>();
            try (InputStream in = Provinces.class.getClassLoader().getResourceAsStream("mods/states/" + c + ".txt")) {
                if (in == null) {
                    return out;
                }
                BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
                String line;
                while ((line = reader.readLine()) != null) {
                    if (line.startsWith("#") || line.isBlank()) {
                        continue;
                    }
                    String[] parts = line.split(",");
                    State state = new State();
                    state.setId(Long.valueOf(parts[0].trim()));
                    state.setName(parts[1].trim());
                    out.put(slug(state.getName()), state);
                }
            } catch (IOException | RuntimeException e) {
                out.clear();
            }
            return out;
        });
    }
}
