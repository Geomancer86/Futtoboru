package com.rndmodgames.futtoboru.engine.committee;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.CommitteeChange;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.team.TeamRatings;
import com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * D36-8a (producer D36-8): the committee ratifies the eleven; when its confidence is low it may change one place.
 * A pure rule over the sheet, called from {@code TeamSheets.kickOff} for every club (the same function for an AI
 * club's pick, D31). Numbers are placeholders ({@code gamedata/core/committee/rules.json}, D30).
 *
 * <p>The committee never acts: when it is confident (at or above the threshold), in the first month of a
 * secretary's post, in the first month of the season (D37-5), or without a committee. Otherwise, the lower the confidence the likelier a change
 * ({@code rate-base + rate-per-point x points under the threshold}, at most {@code rate-max}), drawn from the
 * stream {@code committee-night:<club>:<match>}. The place changed is the one where a fit man off the sheet beats
 * the named man by the most, at least {@code min-gain} on the attribute scale; the captain's place is never changed.
 * At most one place per side per match.
 */
public final class CommitteeNight {

    public static final String CONFIDENCE_THRESHOLD = "confidence-threshold";
    public static final String RATE_BASE = "rate-base";
    public static final String RATE_PER_POINT = "rate-per-point";
    public static final String RATE_MAX = "rate-max";
    public static final String NEW_POST_DAYS = "new-post-days";
    public static final String MIN_GAIN = "min-gain";
    public static final String NEW_SEASON_DAYS = "new-season-days";
    /** RIV-01b: extra confidence weight of a win over / defeat by a rival, and the days ahead the derby letter comes. */
    public static final String DERBY_WIN_WEIGHT = "derby-win-weight";
    public static final String DERBY_DEFEAT_WEIGHT = "derby-defeat-weight";
    public static final String DERBY_LETTER_DAYS = "derby-letter-days";

    private static Object cachedFor; // GameData.keyOf: never the data itself
    private static Map<String, Double> cached;

    private CommitteeNight() {
    }

    /** The code defaults (the shipped placeholders). */
    public static Map<String, Double> defaults() {
        Map<String, Double> m = new HashMap<>();
        m.put(CONFIDENCE_THRESHOLD, 40.0);
        m.put(RATE_BASE, 0.15);
        m.put(RATE_PER_POINT, 0.01);
        m.put(RATE_MAX, 0.5);
        m.put(NEW_POST_DAYS, 30.0);
        m.put(MIN_GAIN, 1.0);
        m.put(NEW_SEASON_DAYS, 30.0);
        m.put(DERBY_WIN_WEIGHT, 2.0);
        m.put(DERBY_DEFEAT_WEIGHT, 3.0);
        m.put(DERBY_LETTER_DAYS, 3.0);
        return m;
    }

    /** The rule values of the loaded game data over the code defaults. */
    public static synchronized Map<String, Double> rules() {
        GameData data = DatabaseLoader.getInstance().getGameData();
        if (data == null) {
            return defaults();
        }
        if (GameData.keyOf(data) != cachedFor) {
            Map<String, Double> m = defaults();
            for (DataRecord r : data.all(GameData.COMMITTEE_RULE)) {
                BigDecimal v = r.has("value") ? r.decimal("value") : null;
                if (v != null) {
                    m.put(r.id(), v.doubleValue());
                }
            }
            cached = m;
            cachedFor = GameData.keyOf(data);
        }
        return cached;
    }

    /** The stream name of one club's committee night for one match. */
    public static String streamName(Long clubId, String matchKey) {
        return "committee-night:" + clubId + ":" + matchKey;
    }

    /**
     * The change the committee makes to {@code sheet} (the club's eleven for the match on {@code day}), or null.
     * Nothing is changed: {@link #apply} puts it on the sheet. The draw is made only once every gate is passed.
     */
    public static CommitteeChange evaluate(Club club, TeamSheet sheet, LocalDateTime day, RandomSource random,
            String matchKey) {
        return evaluate(rules(), club, sheet, day, random, matchKey);
    }

    /** As {@link #evaluate(Club, TeamSheet, LocalDateTime, RandomSource, String)} with explicit rule values. */
    public static CommitteeChange evaluate(Map<String, Double> rules, Club club, TeamSheet sheet, LocalDateTime day,
            RandomSource random, String matchKey) {
        ClubCommittee committee = club != null ? club.getCommittee() : null;
        if (committee == null || sheet == null || random == null) {
            return null;
        }
        double threshold = rules.get(CONFIDENCE_THRESHOLD);
        int confidence = committee.getConfidence();
        if (confidence >= threshold) {
            return null;
        }
        LocalDateTime since = committee.getSecretarySince();
        if (since != null && day != null && day.isBefore(since.plusDays(rules.get(NEW_POST_DAYS).longValue()))) {
            return null;
        }
        // D37-5: nor in the first month of the season
        if (day != null && day.toLocalDate().isBefore(
                CommitteeManager.openingOfPlayedSeason(day).plusDays(rules.get(NEW_SEASON_DAYS).longValue()))) {
            return null;
        }
        double rate = Math.min(rules.get(RATE_MAX),
                rules.get(RATE_BASE) + rules.get(RATE_PER_POINT) * (threshold - confidence));
        if (random.fork(streamName(club.getId(), matchKey)).nextDouble() >= rate) {
            return null;
        }
        // RES-01: a man on the player's second-eleven sheet that day is not the first eleven's to take
        return bestChange(club, sheet, rules.get(MIN_GAIN),
                com.rndmodgames.futtoboru.engine.team.SecondEleven.chosenOn(club,
                        day != null ? day.toLocalDate() : null));
    }

    /** The place where a fit man off the sheet beats the named man by most (at least {@code minGain}), or null. */
    static CommitteeChange bestChange(Club club, TeamSheet sheet, double minGain) {
        return bestChange(club, sheet, minGain, java.util.Set.of());
    }

    /** As {@link #bestChange(Club, TeamSheet, double)} without the men in {@code kept} (RES-01: the second eleven). */
    static CommitteeChange bestChange(Club club, TeamSheet sheet, double minGain, java.util.Set<Long> kept) {
        Map<Long, Player> squad = TeamSheets.squadById(club);
        List<Player> fit = new java.util.ArrayList<>(TeamSheets.available(club));
        fit.removeIf(p -> kept.contains(p.getId()));
        double bestGain = minGain;
        CommitteeChange best = null;
        for (int s = 0; s < TeamShape.SLOTS; s++) {
            Long id = sheet.getPlayerId(s);
            Player named = id != null ? squad.get(id) : null;
            if (named == null || id.equals(sheet.getCaptainId())) {
                continue;
            }
            Position place = sheet.position(s);
            double was = TeamRatings.inSlot(named, place);
            for (Player p : fit) {
                if (sheet.isSelected(p.getId())) {
                    continue;
                }
                double gain = TeamRatings.inSlot(p, place) - was;
                if (gain > bestGain + 1e-9) {
                    bestGain = gain;
                    String reason = TeamRatings.outOfPosition(named, place) && !TeamRatings.outOfPosition(p, place)
                            ? CommitteeChange.OUT_OF_POSITION : CommitteeChange.WEAKER;
                    best = new CommitteeChange(s, id, p.getId(), reason);
                }
            }
        }
        return best;
    }

    /** Puts a change on the sheet (the man in comes into the place; the man out leaves the eleven). */
    public static void apply(TeamSheet sheet, CommitteeChange change) {
        if (sheet != null && change != null) {
            sheet.setPlayerId(change.getSlot(), change.getInPlayerId());
        }
    }
}
