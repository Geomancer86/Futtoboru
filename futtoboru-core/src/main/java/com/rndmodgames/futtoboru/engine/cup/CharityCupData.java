package com.rndmodgames.futtoboru.engine.cup;

import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * CHARITY-01: the local charity cups and their tuning numbers, read from {@code cups/charity_cups.json} and
 * {@code cups/charity_tuning.json} (every number a placeholder, D30). Pure data: the code defaults below stand in
 * when a pack lists none, so a mod without the files still plays.
 */
public final class CharityCupData {

    /**
     * One cup. {@code startMonth}: the month of its first round (late in the season); {@code from}/{@code to}: the
     * first and last season (start year) it is held; its rounds are played in the spring after the season's start.
     * FIX-SCO65-A: {@code organiser} is the authority's data id that ran it (its country and governing body on the
     * Competitions screen), null when the data names none.
     */
    public record Def(String id, String name, String region, String charity, Integer founded, List<String> clubs,
            int startMonth, int from, Integer to, String organiser) {

        public Def(String id, String name, String region, String charity, Integer founded, List<String> clubs,
                int startMonth, int from, Integer to) {
            this(id, name, region, charity, founded, clubs, startMonth, from, to, null);
        }

        public boolean heldIn(int season) {
            return season >= from && (to == null || season <= to);
        }
    }

    /** The rules of the cups and of the season-ticket extras for one year. */
    public record Rules(int inviteDays, int replyDays, int gapDays, int minClubs, int congestion, double winStature,
            int winMood, int finalMood, int declineMood, long expensePence, boolean ticketsCup,
            boolean ticketsFriendly, int refundAfter, double refundSharePct, double refundCapPct, double dearPct,
            double cheapPct, int moodDear, int moodCheap) {
    }

    /** The defaults when no pack lists a number. */
    public static final Rules DEFAULTS = new Rules(28, 7, 7, 2, 3, 1, 4, 1, 1, 240, true, false, 3, 5, 25, 135, 85, 2,
            1);

    private CharityCupData() {
    }

    /** The cups held in the season starting in {@code season}, in file order. */
    public static List<Def> defs(GameData data, int season) {
        List<Def> out = new ArrayList<>();
        if (data == null) {
            return out;
        }
        for (DataRecord r : data.records("charity_cup", null)) {
            Def d = new Def(r.str("id"), r.str("name", r.str("id")), r.str("region", ""), r.str("charity", ""),
                    r.integer("founded"), r.refs("clubs"), r.integer("startMonth") != null ? r.integer("startMonth") : 4,
                    r.integer("from") != null ? r.integer("from") : 0, r.integer("to"), r.str("organiser"));
            if (d.heldIn(season)) {
                out.add(d);
            }
        }
        return out;
    }

    /** The rules of the season starting in {@code season}. */
    public static Rules rules(GameData data, int season) {
        Rules d = DEFAULTS;
        return new Rules((int) n(data, "dates", "invite-days", season, d.inviteDays()),
                (int) n(data, "dates", "reply-days", season, d.replyDays()),
                (int) n(data, "dates", "round-gap-days", season, d.gapDays()),
                (int) n(data, "dates", "min-clubs", season, d.minClubs()),
                (int) n(data, "entry", "congestion-matches", season, d.congestion()),
                n(data, "effects", "win-stature", season, d.winStature()),
                (int) n(data, "effects", "win-mood", season, d.winMood()),
                (int) n(data, "effects", "final-mood", season, d.finalMood()),
                (int) n(data, "effects", "decline-mood", season, d.declineMood()),
                (long) n(data, "effects", "match-expense-pence", season, d.expensePence()),
                n(data, "tickets", "cup-home", season, d.ticketsCup() ? 1 : 0) > 0,
                n(data, "tickets", "friendly-home", season, d.ticketsFriendly() ? 1 : 0) > 0,
                (int) n(data, "tickets", "refund-after", season, d.refundAfter()),
                n(data, "tickets", "refund-share-pct", season, d.refundSharePct()),
                n(data, "tickets", "refund-cap-pct", season, d.refundCapPct()),
                n(data, "tickets", "dear-pct", season, d.dearPct()),
                n(data, "tickets", "cheap-pct", season, d.cheapPct()),
                (int) n(data, "tickets", "mood-dear", season, d.moodDear()),
                (int) n(data, "tickets", "mood-cheap", season, d.moodCheap()));
    }

    private static double n(GameData data, String group, String key, int season, double fallback) {
        if (data == null) {
            return fallback;
        }
        DataRecord best = null;
        for (DataRecord r : data.records("charity_tuning", null)) {
            if (group.equals(r.str("group", null)) && key.equals(r.str("key", null)) && r.decimal("value") != null
                    && r.integer("from") != null && season >= r.integer("from")
                    && (r.integer("to") == null || season <= r.integer("to"))
                    && (best == null || r.integer("from") > best.integer("from"))) {
                best = r;
            }
        }
        return best != null ? best.decimal("value").doubleValue() : fallback;
    }
}
