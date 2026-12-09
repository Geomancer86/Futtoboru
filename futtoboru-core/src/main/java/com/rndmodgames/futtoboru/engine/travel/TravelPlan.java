package com.rndmodgames.futtoboru.engine.travel;

import java.util.ArrayList;
import java.util.List;

/**
 * TRAVEL-01: how a side goes to an away match: by train in third class, by train in a hired saloon, or by brake (a
 * horse-drawn charabanc, short trips only), and whether it goes on the day or stays the night before.
 */
public record TravelPlan(Mode mode, boolean overnight) {

    /** The means of travel. */
    public enum Mode {
        THIRD("third"), SALOON("saloon"), BRAKE("brake");

        private final String code;

        Mode(String code) {
            this.code = code;
        }

        public String code() {
            return code;
        }

        /** @return the bundle key of the means' name */
        public String nameKey() {
            return "travel_mode_" + code;
        }
    }

    /** @return the bundle key of this plan's whole name ("By train, third class, on the day") */
    public String nameKey() {
        return "travel_plan_" + mode.code() + (overnight ? "_night" : "_day");
    }

    /** @return the plan as a short code ("third:day") for the match and the club */
    public String encode() {
        return mode.code() + ":" + (overnight ? "night" : "day");
    }

    /** @return the plan of a code, or null when it is null or unknown */
    public static TravelPlan decode(String code) {
        if (code == null) {
            return null;
        }
        String[] p = code.split(":");
        if (p.length != 2 || !(p[1].equals("day") || p[1].equals("night"))) {
            return null;
        }
        for (Mode m : Mode.values()) {
            if (m.code().equals(p[0])) {
                return new TravelPlan(m, p[1].equals("night"));
            }
        }
        return null;
    }

    /** @return the six plans, cheapest means first */
    public static List<TravelPlan> all() {
        List<TravelPlan> l = new ArrayList<>();
        for (Mode m : Mode.values()) {
            l.add(new TravelPlan(m, false));
            l.add(new TravelPlan(m, true));
        }
        return l;
    }
}
