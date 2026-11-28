package com.rndmodgames.components;

import java.io.BufferedReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisSelectBox;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.data.City;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.State;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * The place of birth: a country, then a place in it. The second box holds the country's provinces when
 * {@code mods/states/<country>.txt} lists them (labelled "Province"), else its towns from the game data (labelled
 * "Town"); with neither, the second box is hidden.
 */
public class CountryAndCitySelectBox extends VisTable {

    private Country selectedCountry;
    private State selectedState;
    private City selectedCity;

    private final VisSelectBox<Country> countrySelectBox = new VisSelectBox<>();
    private final VisSelectBox<State> stateSelectBox = new VisSelectBox<>();
    private final VisLabel stateLabel = new VisLabel("");
    private final Function<Country, List<String>> towns;

    /** a selector over these countries, without towns (provinces from the states files only) */
    public CountryAndCitySelectBox(List<Country> countries) {
        this(countries, null);
    }

    /**
     * A selector over these countries; {@code towns} gives a country's towns (data order) for countries without a
     * states file, may be null.
     */
    public CountryAndCitySelectBox(List<Country> countries, Function<Country, List<String>> towns) {

        // This enables the automatic component spacing
        super(true);
        this.towns = towns;

        VisLabel countryLabel = new VisLabel(LanguageModLoader.getValue("country"));

        countrySelectBox.setItems(countries.toArray(new Country[countries.size()]));
        countrySelectBox.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                fillPlaces(countrySelectBox.getSelected());
            }
        });

        stateSelectBox.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                selectedState = stateSelectBox.getSelected();
            }
        });

        super.add(countryLabel);
        super.add(countrySelectBox);
        super.add(stateLabel);
        super.add(stateSelectBox).grow();

        if (!countries.isEmpty()) {
            fillPlaces(countries.get(0));
        }
    }

    /** selects this country (when listed) and its first province or town */
    public void selectCountry(Country country) {
        if (country == null) {
            return;
        }
        if (countrySelectBox.getSelected() == country) {
            fillPlaces(country);
        } else {
            countrySelectBox.setSelected(country);
        }
    }

    /** the second box for this country: provinces, else towns, else hidden; the first entry selected */
    private void fillPlaces(Country country) {
        selectedCountry = country;
        List<State> places = provinces(country);
        String labelKey = "place_province";
        if (places.isEmpty()) {
            labelKey = "place_town";
            long id = 1;
            for (String town : towns != null && country != null ? towns.apply(country)
                    : Collections.<String>emptyList()) {
                State state = new State();
                state.setId(id++);
                state.setName(town);
                places.add(state);
            }
        }
        boolean any = !places.isEmpty();
        stateLabel.setText(LanguageModLoader.getValue(labelKey));
        stateLabel.setVisible(any);
        stateSelectBox.setVisible(any);
        if (any) {
            stateSelectBox.setItems(places.toArray(new State[places.size()]));
            stateSelectBox.setSelectedIndex(0);
            selectedState = stateSelectBox.getSelected();
        } else {
            stateSelectBox.clearItems();
            selectedState = null;
        }
        invalidateHierarchy();
    }

    /** the provinces of {@code mods/states/<country>.txt} ("id,name" lines, # for comments), or an empty list */
    private static List<State> provinces(Country country) {
        List<State> out = new ArrayList<>();
        if (country == null || country.getCommonName() == null) {
            return out;
        }
        FileHandle statesTxt = Gdx.files.internal("mods/states/" + country.getCommonName().toLowerCase() + ".txt");
        if (!statesTxt.exists()) {
            return out;
        }
        try (BufferedReader reader = new BufferedReader(statesTxt.reader())) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.startsWith("#") || line.isBlank()) {
                    continue;
                }
                String[] splitted = line.split(",");
                State state = new State();
                state.setId(Long.valueOf(splitted[0].trim()));
                state.setName(splitted[1].trim());
                out.add(state);
            }
        } catch (IOException | RuntimeException e) {
            out.clear();
        }
        return out;
    }

    public Country getSelectedCountry() {
        return selectedCountry;
    }

    public void setSelectedCountry(Country selectedCountry) {
        this.selectedCountry = selectedCountry;
    }

    public State getSelectedState() {
        return selectedState;
    }

    public void setSelectedState(State selectedState) {
        this.selectedState = selectedState;
    }

    public City getSelectedCity() {
        return selectedCity;
    }

    public void setSelectedCity(City selectedCity) {
        this.selectedCity = selectedCity;
    }
}
