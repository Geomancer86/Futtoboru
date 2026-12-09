package com.rndmodgames.futtoboru.system.newgame;

import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.State;

/**
 * U-20e: the "Create a new manager" form as typed (first and last name, date of birth as {@code dd/MM/yyyy}, country
 * and state of birth). {@link NewCareerBuilder#validateManager} checks it, {@link NewCareerBuilder#buildManager}
 * makes the person.
 */
public final class NewManagerForm {

    public String firstName;
    public String lastName;
    /** {@code dd/MM/yyyy}, the same in every language */
    public String birthDate;
    public Country country;
    public State state;
    /** CAREER-07: the background's data id ({@link Backgrounds}); null or unknown is the clerk */
    public String background = Backgrounds.DEFAULT;

    public NewManagerForm() {
    }

    public NewManagerForm(String firstName, String lastName, String birthDate, Country country, State state) {
        this.firstName = firstName;
        this.lastName = lastName;
        this.birthDate = birthDate;
        this.country = country;
        this.state = state;
    }

    public NewManagerForm(String firstName, String lastName, String birthDate, Country country, State state,
            String background) {
        this(firstName, lastName, birthDate, country, state);
        this.background = background;
    }
}
