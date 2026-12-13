package com.rndmodgames.futtoboru.engine.training;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;

/**
 * TR-4b: the venues and tiers of a week away: a country inn near home, the seaside, a spa town with baths. The stays
 * of the data ({@code training/weeks.json}: {@code country-retreat}, {@code seaside}) keep their days, activities and
 * injury chance; what a tier adds is the price per man per day, the fare and travel days, how much of the condition
 * and spirits it gives, the spree risk and the chance of a full house. All numbers are placeholders (D30); the spa
 * has no record in the data yet, so its week is the code default below.
 */
public final class AwayVenues {

    /** The id of the spa week (code default; a data record of that id overrides it). */
    public static final String SPA = "spa";
    public static final String INN = "country-retreat";
    public static final String SEASIDE = "seaside";

    /**
     * One tier. {@code perManDayPence} and {@code farePence} are per man (240 pence to the pound).
     *
     * @param spreeBase    the chance a fit man goes on the spree on a day away (before the drink rule and the trainer)
     * @param conditionMul share of the week's condition gain it gives
     * @param spiritsMul   share of the change of air's spirits it gives
     * @param fullHouse    the chance a booking is turned away (busy cup week)
     */
    public record Tier(String weekId, int perManDayPence, int farePence, int travelDays, double conditionMul,
            double spiritsMul, double spreeBase, double fullHouse, List<String> resorts) {
    }

    /** placeholder (D30): a booking above this total (stay and wages made good) goes to the committee, pence (code default; TR-1: {@code training/tuning.json}) */
    public static final int COMMITTEE_BAND_PENCE = 6720;
    private static final String G = "venues";

    /** TR-1: the code defaults of the tiers; {@code training/tuning.json} (group venues) overrides them by era. */
    static final List<Tier> DEFAULTS = List.of(
            new Tier(INN, 32, 8, 0, 1.0, 1.0, 0.004, 0.05, List.of("a country inn near home")),
            new Tier(SEASIDE, 44, 36, 1, 1.0, 1.6, 0.012, 0.30,
                    List.of("Southport", "Lytham", "Blackpool", "Skegness", "St Anne's")),
            new Tier(SPA, 64, 48, 1, 1.5, 1.2, 0.0025, 0.20, List.of("Matlock", "Buxton", "Harrogate", "Droitwich")));

    private static volatile long builtAt = -1;
    private static volatile List<Tier> built = DEFAULTS;

    private static Tier tuned(Tier d) {
        String id = d.weekId();
        return new Tier(id, (int) Math.round(TrainingTuning.num(G, id + "-per-man-day-pence", d.perManDayPence())),
                (int) Math.round(TrainingTuning.num(G, id + "-fare-pence", d.farePence())),
                (int) Math.round(TrainingTuning.num(G, id + "-travel-days", d.travelDays())),
                TrainingTuning.num(G, id + "-condition-mul", d.conditionMul()),
                TrainingTuning.num(G, id + "-spirits-mul", d.spiritsMul()),
                TrainingTuning.num(G, id + "-spree-base", d.spreeBase()),
                TrainingTuning.num(G, id + "-full-house", d.fullHouse()), d.resorts());
    }

    private static List<Tier> tierList() {
        long now = TrainingTuning.stamp();
        if (now != builtAt) {
            List<Tier> l = new ArrayList<>();
            for (Tier d : DEFAULTS) {
                l.add(tuned(d));
            }
            built = List.copyOf(l);
            builtAt = now;
        }
        return built;
    }

    /** @return the committee band in pence (TR-1: from the data, else {@link #COMMITTEE_BAND_PENCE}) */
    public static int committeeBandPence() {
        return (int) Math.round(TrainingTuning.num(G, "committee-band-pence", COMMITTEE_BAND_PENCE));
    }

    private AwayVenues() {
    }

    /** @return the tiers, cheapest first */
    public static List<Tier> tiers() {
        return tierList();
    }

    /** @return the tier of that week id, or null */
    public static Tier tier(String weekId) {
        for (Tier t : tierList()) {
            if (t.weekId().equals(weekId)) {
                return t;
            }
        }
        return null;
    }

    /**
     * REV88-03: the bundle key of a week's example line: the line that cites a precedent ("as Liverpool did in 1899")
     * only once that year is not after the game's year; before it, the plain line with {@code _plain}.
     */
    public static String exampleKey(TrainingRules.Week w, int gameYear, String keyBase) {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("(\\d{4})s?$").matcher(w.example().trim());
        return m.find() && Integer.parseInt(m.group(1)) > gameYear ? keyBase + "_plain" : keyBase;
    }

    /** @return the week of that id: the data's, or the code default of the spa; null when unknown */
    public static TrainingRules.Week week(TrainingRules rules, String weekId) {
        TrainingRules.Week w = rules.week(weekId);
        if (w == null && SPA.equals(weekId)) {
            return new TrainingRules.Week(SPA, "Matlock hydropathic, 1890s", 6,
                    List.of("walking", TrainingRules.REST_DAY), "normal", 0, 22, 0.004);
        }
        return w;
    }

    /** @return the weeks on offer, the cheapest tier first */
    public static List<TrainingRules.Week> offers(TrainingRules rules) {
        List<TrainingRules.Week> out = new ArrayList<>();
        for (Tier t : tierList()) {
            TrainingRules.Week w = week(rules, t.weekId());
            if (w != null) {
                out.add(w);
            }
        }
        return out;
    }

    /** @return the stay's price for {@code days} days away for the whole squad (pence): board and the fare */
    public static int stayPence(Club club, Tier tier, int days) {
        return (tier.perManDayPence() * days + tier.farePence()) * TrainingMethods.squadSize(club);
    }

    /** @return the share of the days left for the work after the travel days (0..1) */
    public static double workShare(Tier tier, int days) {
        return days <= 0 ? 0 : Math.max(0, days - tier.travelDays()) / (double) days;
    }

    /** @return the condition the whole stay gives: the week's, scaled by the tier and the travel days */
    public static double conditionOf(TrainingRules.Week w, int days) {
        Tier t = tier(w.id());
        return t == null ? w.condition() : w.condition() * t.conditionMul() * workShare(t, days);
    }

    public static double spiritsMul(String weekId) {
        Tier t = tier(weekId);
        return t != null ? t.spiritsMul() : 1;
    }

    public static double spreeBase(String weekId) {
        Tier t = tier(weekId);
        return t != null ? t.spreeBase() : TrainingTuning.num(G, "default-spree-base", 0.004);
    }

    /** @return the resort the booking names (stable for the club and tie) */
    public static String resortOf(Tier tier, Club club, Match tie) {
        int h = Math.abs(Objects.hash(club.getId(), tie != null ? tie.getId() : 0L));
        return tier.resorts().get(h % tier.resorts().size());
    }

    /** @return true when the house is full for that club, tie and tier (the same answer every time it is asked) */
    public static boolean isFull(Club club, Match tie, Tier tier) {
        RandomSource rng = RandomSource.seeded(0x7A4BL).fork("full-house:" + club.getId() + ":"
                + (tie != null ? tie.getId() : 0L) + ":" + tier.weekId());
        return rng.nextDouble() < tier.fullHouse();
    }

    /** @return the tie's weight 0..1 (a later cup round counts more; unknown round 0.5) */
    public static double importance(Match tie) {
        Integer r = tie != null ? tie.getRound() : null;
        return r == null ? 0.5 : Math.max(0, Math.min(1, r / TrainingTuning.num(G, "importance-rounds", 5.0)));
    }

    /** @return the dearest tier the tie's weight asks for (spa from 0.75, seaside from 0.4, else the inn) */
    public static String aiWant(Match tie) {
        double imp = importance(tie);
        return imp >= TrainingTuning.num(G, "ai-spa-from", 0.75) ? SPA
                : imp >= TrainingTuning.num(G, "ai-seaside-from", 0.4) ? SEASIDE : INN;
    }

    /**
     * An AI club's pick (D31): the tier the tie's weight asks for, or cheaper while its purse is not {@code purseTimes}
     * over the price; null when not even the inn.
     */
    public static String aiPick(Club club, Match tie, int days, double purseTimes) {
        return aiPick(club, tie, days, purseTimes, null);
    }

    /** TR-6a: as {@link #aiPick(Club, Match, int, double)}, the tier the tie asks for moved by the club's profile. */
    public static String aiPick(Club club, Match tie, int days, double purseTimes, String profile) {
        BigDecimal balance = com.rndmodgames.futtoboru.engine.finances.BookMoney.balancePounds(club);
        List<Tier> tiers = tierList();
        int from = tiers.indexOf(tier(TrainingProfiles.tierFor(profile, aiWant(tie))));
        for (int i = from; i >= 0; i--) {
            Tier t = tiers.get(i);
            int total = stayPence(club, t, days) + Training.awayWagesPence(club, days);
            if (balance.compareTo(Shortlists.pounds(total).multiply(BigDecimal.valueOf(purseTimes))) >= 0) {
                return t.weekId();
            }
        }
        return null;
    }
}
