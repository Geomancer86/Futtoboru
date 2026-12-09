package com.rndmodgames.futtoboru.engine.internationals;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.system.data.NationalData;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * NAT-24 NAT-START (D88 Q-NAT-1 = B): the national posts a New Career may start in. A side's post is offered when the
 * start date's selection row is a manager's ({@code manager} or {@code committee-manager}) and names no man, or when no
 * row covers the day (the side then runs on a generated manager, as {@link NationalManagers#ensure} makes one). A row
 * naming a sourced holder (a manager who held the post then) is never displaced; a committee-mode row has no manager
 * post to take. Every side of the data is listed with a why line. Nothing here names a country or a year (D80).
 */
public final class NationalStart {

    /** One side on the New Career list: whether the post is open to the player, and why (a language key and its args). */
    public record Option(String country, boolean available, String whyKey, String detail) {

        /** @return the side's name */
        public String name() {
            return CallUps.countryName(country);
        }

        /** @return the why line */
        public String why() {
            return LanguageModLoader.format(whyKey, name(), detail == null ? "" : detail);
        }
    }

    private NationalStart() {
    }

    /** @return every side of the data with its post on {@code day}, in data order (empty without data or a day) */
    public static List<Option> options(NationalData data, LocalDate day) {
        List<Option> out = new ArrayList<>();
        if (data == null || day == null) {
            return out;
        }
        for (NationalData.Side side : data.sides()) {
            out.add(option(data, side.country(), day));
        }
        return out;
    }

    /** @return the side's post on {@code day}, or null when the data has no such side */
    public static Option option(NationalData data, String country, LocalDate day) {
        if (data == null || day == null || country == null || data.side(country) == null) {
            return null;
        }
        if (!data.side(country).existsOn(day)) {
            return new Option(country, false, "nat_start_why_not_yet", data.side(country).from().toString());
        }
        NationalData.Selection row = data.selection(country, day);
        if (row == null) {
            return new Option(country, true, "nat_start_why_open", null);
        }
        if (row.person() != null && !row.person().isBlank()) {
            return new Option(country, false, "nat_start_why_sourced", row.person());
        }
        if ("manager".equals(row.mode())) {
            return new Option(country, true, "nat_start_why_open", null);
        }
        if ("committee-manager".equals(row.mode())) {
            return new Option(country, true, "nat_start_why_open_committee", null);
        }
        return new Option(country, false, "nat_start_why_committee", null);
    }

    /** @return true when the player may start in the side's post on {@code day} */
    public static boolean available(NationalData data, String country, LocalDate day) {
        Option o = option(data, country, day);
        return o != null && o.available();
    }

    /**
     * @return true when the side's body lets its manager hold a club post as well on {@code day} (its {@code dualRole};
     *         unsourced: not allowed, placeholder D30)
     */
    public static boolean mayHoldClub(NationalData data, String country, LocalDate day) {
        return NationalOffers.mayHoldBoth(data, NationalOffers.loadedBodies(), country, day);
    }
}
