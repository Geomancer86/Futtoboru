package com.rndmodgames.futtoboru.data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.OptionalInt;

import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.system.data.DataRecord;

/**
 * PLACE-01 (D61 F7): a town, city, village or district from {@code places.json} (docs/DATA_MODEL.md "Places"): where a
 * club belongs and how many people lived there, by year. Nothing in gameplay reads it yet beyond the club's link
 * ({@link Club#getPlace()}); a later lane may use the population (the influenza town factor, gates, recruitment).
 * <p>
 * Population figures are reference facts or {@code placeholder}s (D30), kept as the list of the record; no figure is
 * ever invented between two entries: {@link #populationFor} gives the latest figure on or before the year, and nothing
 * for a year before the first one.
 */
public final class Place implements Serializable {

    private static final long serialVersionUID = 1L;

    /** One population figure: the people counted or estimated in {@code year}. */
    public record Population(int year, int population, String confidence) implements Serializable { }

    private final String dataId;
    private final String name;
    private final String kind;
    private final String areaId;
    private final String countryId;
    private final List<String> aliases;
    private final List<Population> population;

    private Place(String dataId, String name, String kind, String areaId, String countryId, List<String> aliases,
            List<Population> population) {
        this.dataId = dataId;
        this.name = name;
        this.kind = kind;
        this.areaId = areaId;
        this.countryId = countryId;
        this.aliases = aliases;
        this.population = population;
    }

    /** @return the place of a {@code places.json} record (aliases of area and country followed) */
    public static Place of(DataRecord r) {
        List<Population> pop = new ArrayList<>();
        JsonValue list = r.raw("population");
        for (JsonValue e = list != null && list.isArray() ? list.child : null; e != null; e = e.next) {
            pop.add(new Population(e.getInt("year", 0), e.getInt("population", 0), e.getString("confidence", null)));
        }
        pop.sort((a, b) -> Integer.compare(a.year(), b.year())); // the validator wants them ordered; be safe anyway
        return new Place(r.id(), r.str("name"), r.str("kind"), r.ref("area"), r.ref("country"),
                Collections.unmodifiableList(r.strs("aliases")), Collections.unmodifiableList(pop));
    }

    /**
     * @return the latest population figure dated on or before {@code year}; empty when the place has none that early
     *         (or none at all): callers must cope, nothing is guessed
     */
    public OptionalInt populationFor(int year) {
        OptionalInt found = OptionalInt.empty();
        for (Population p : population) {
            if (p.year() <= year) {
                found = OptionalInt.of(p.population());
            }
        }
        return found;
    }

    public String getDataId() {
        return dataId;
    }

    public String getName() {
        return name;
    }

    /** @return city, town, village or district */
    public String getKind() {
        return kind;
    }

    /** @return the data id of the area (county or region), or null */
    public String getAreaId() {
        return areaId;
    }

    public String getCountryId() {
        return countryId;
    }

    public List<String> getAliases() {
        return aliases;
    }

    public List<Population> getPopulation() {
        return population;
    }

    @Override
    public String toString() {
        return name;
    }
}