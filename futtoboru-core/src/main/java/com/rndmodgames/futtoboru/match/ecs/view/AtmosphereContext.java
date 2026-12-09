package com.rndmodgames.futtoboru.match.ecs.view;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.LinkedHashSet;
import java.util.Set;

import com.rndmodgames.futtoboru.data.ExhibitionPlan;
import com.rndmodgames.futtoboru.data.Match;

/**
 * E-02 (MATCH_ERA_ATMOSPHERE.md 1.5): everything the era gate needs to know about one match, built once and handed to
 * each pass, so passes never read the date themselves. {@code exhibition} is null on a normal match.
 *
 * @param region the ground's country id, "england" today
 * @param occasion null, or a gala / ground-opening occasion (the same string as its event kind)
 * @param galaKind GALA-02: the gala kind id (occasions.json: athletic-sports, band-and-display, cycling-meeting), or null
 */
public record AtmosphereContext(LocalDate day, LocalTime kickOff, String region, Set<String> eventKinds,
        String groundId, ExhibitionPlan exhibition, String occasion, String galaKind) {

    /** A context with no gala kind. */
    public AtmosphereContext(LocalDate day, LocalTime kickOff, String region, Set<String> eventKinds, String groundId,
            ExhibitionPlan exhibition, String occasion) {
        this(day, kickOff, region, eventKinds, groundId, exhibition, occasion, null);
    }

    /** The attendance share of the ground's capacity above which a tie counts as `cup-tie-big` (placeholder). */
    public static final double BIG_TIE_FILL = 0.8;

    public AtmosphereContext {
        eventKinds = eventKinds == null ? Set.of() : Set.copyOf(eventKinds);
    }

    /** A plain context with no exhibition or occasion. */
    public static AtmosphereContext plain(LocalDate day, LocalTime kickOff, String region, String... kinds) {
        return new AtmosphereContext(day, kickOff, region, Set.of(kinds), null, null, null);
    }

    /** GALA-02: a plain context of a gala of this kind (a home friendly on a gala day). */
    public static AtmosphereContext gala(LocalDate day, LocalTime kickOff, String region, String galaKind) {
        return new AtmosphereContext(day, kickOff, region, Set.of("friendly", "gala"), null, null, "gala", galaKind);
    }

    /**
     * Builds the context of a fixture. The kinds are computed, never stored (1.3): `league` / `cup` / `friendly` from the
     * match type, `cup-tie-big` for a cup semi-final or later ({@code lastRound}, 0 = unknown) or a gate over
     * {@link #BIG_TIE_FILL} of {@code capacity}, `exhibition` when the match carries a plan, and the occasion kind.
     */
    public static AtmosphereContext of(Match m, String groundId, String region, int capacity, int lastRound) {
        Set<String> kinds = new LinkedHashSet<>();
        Integer type = m.getMatchType();
        if (type != null && type == Match.LEAGUE_MATCH) {
            kinds.add("league");
        } else if (type != null && type == Match.CUP_MATCH) {
            kinds.add("cup");
            int att = m.getAttendance() == null ? 0 : m.getAttendance();
            boolean late = lastRound > 0 && m.getRound() != null && m.getRound() >= lastRound - 1;
            if (late || (capacity > 0 && att > BIG_TIE_FILL * capacity)) {
                kinds.add("cup-tie-big");
            }
        } else {
            kinds.add("friendly");
        }
        if (m.getExhibition() != null) {
            kinds.add("exhibition");
        }
        if (m.getOccasion() != null) {
            kinds.add(m.getOccasion());
        }
        if (AwayExcursion.of(m)) {
            kinds.add(AwayExcursion.KIND);
        }
        LocalDate day = m.getMatchDateTime() == null ? null : m.getMatchDateTime().toLocalDate();
        int hour = m.getKickOffHour() != null ? m.getKickOffHour()
                : m.getMatchDateTime() != null ? m.getMatchDateTime().getHour() : 15;
        int minute = m.getKickOffHour() == null && m.getMatchDateTime() != null ? m.getMatchDateTime().getMinute() : 0;
        return new AtmosphereContext(day, LocalTime.of(hour, minute), region, kinds, groundId, m.getExhibition(),
                m.getOccasion(), m.getGalaKind());
    }

    /** May {@code effect} show in this match? The one question every pass asks (no day = deny). */
    public AtmosphereEra.Verdict allow(AtmosphereEra era, String effect) {
        return day == null ? AtmosphereEra.Verdict.DENY : era.allow(effect, day, region, eventKinds);
    }
}
