package com.rndmodgames.futtoboru.engine.internationals;

import java.io.Serializable;
import java.time.LocalDate;

/**
 * NAT-14a (D88): the national post the player holds: the side (a country data id) and the day he took it. Kept in the
 * save ({@code game.nationalPost}, save v16); null when he holds none. He may hold it with or without a club.
 */
public final class NationalPost implements Serializable {

    private static final long serialVersionUID = 1L;

    private String country;
    private String since;

    /** For the save codec. */
    public NationalPost() {
    }

    public NationalPost(String country, LocalDate since) {
        this.country = country;
        this.since = since == null ? null : since.toString();
    }

    /** @return the side's country data id */
    public String country() {
        return country;
    }

    /** @return the day he took the post, or null */
    public LocalDate since() {
        return since == null ? null : LocalDate.parse(since);
    }
}
