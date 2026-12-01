package com.rndmodgames.futtoboru.system.newgame;

import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.Season;

/**
 * U-20e: what the player chose for a new career (the New career screen gathers it, {@link NewCareerBuilder#start}
 * starts the game from it). Plain data, no UI.
 *
 * <ul>
 * <li>{@code season}: the season the career starts in;</li>
 * <li>{@code manager}: the game's owner, a saved manager profile or one made with
 * {@link NewCareerBuilder#buildManager};</li>
 * <li>{@code countries}: the simulated countries (at least one), {@code startingCountry}: where the career begins
 * (one of them);</li>
 * <li>{@code profession}: the background, a {@code playerSelectable} profession;</li>
 * <li>{@code club}: the starting club, or null to start unattached (a profession without a club ignores it).</li>
 * </ul>
 */
public final class NewCareerChoices {

    private Season season;
    private Person manager;
    private final List<Country> countries = new ArrayList<>();
    private Country startingCountry;
    private Profession profession;
    private Club club;

    public Season season() {
        return season;
    }

    public NewCareerChoices season(Season season) {
        this.season = season;
        return this;
    }

    public Person manager() {
        return manager;
    }

    public NewCareerChoices manager(Person manager) {
        this.manager = manager;
        return this;
    }

    /** the selected countries (a live list: the screen adds and removes) */
    public List<Country> countries() {
        return countries;
    }

    public NewCareerChoices countries(List<Country> selected) {
        countries.clear();
        if (selected != null) {
            countries.addAll(selected);
        }
        return this;
    }

    /** the starting country, or the first selected country when none was picked (or the one picked was dropped) */
    public Country startingCountry() {
        if (startingCountry != null && countries.contains(startingCountry)) {
            return startingCountry;
        }
        return countries.isEmpty() ? null : countries.get(0);
    }

    public NewCareerChoices startingCountry(Country country) {
        this.startingCountry = country;
        return this;
    }

    public Profession profession() {
        return profession;
    }

    public NewCareerChoices profession(Profession profession) {
        this.profession = profession;
        return this;
    }

    /** the starting club; null = unattached */
    public Club club() {
        return club;
    }

    public NewCareerChoices club(Club club) {
        this.club = club;
        return this;
    }
}
