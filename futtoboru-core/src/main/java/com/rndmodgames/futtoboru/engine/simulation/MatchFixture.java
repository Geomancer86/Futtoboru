package com.rndmodgames.futtoboru.engine.simulation;

import java.time.LocalDateTime;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ExhibitionPlan;
import com.rndmodgames.futtoboru.data.MatchInjury;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.injuries.InjuryRules;
import com.rndmodgames.futtoboru.engine.tactics.SideUnderstanding;

/**
 * What a {@link MatchEngine} gets to decide a match (E-17a).
 *
 * @param matchKey      stable key of the match ({@code MatchFacts.key}); the match stream is forked from it
 * @param home          home club (its squad, ground)
 * @param away          away club
 * @param kickOff       date and time of the match, may be null
 * @param weather       ground and weather, seeded from date and ground ({@link MatchWeather})
 * @param neutral       played at a neutral ground (P2-14): no home advantage
 * @param homeSheet     home side's team sheet frozen at kick-off (G-01, {@code TeamSheets.kickOff}): the line-up,
 *                      shape, style and captain; the engines read who plays from here and nothing else
 * @param awaySheet     away side's frozen sheet
 * @param homeInjuries  men of the home side hurt in the match (G-02, rolled by {@link MatchSimulator} on their own
 *                      stream before the result), empty when none
 * @param awayInjuries  away side's
 * @param injuryRules   rules the injuries were rolled with
 * @param engineSnapshot F-07b: engine inputs of a match already played ({@link EngineSnapshot}), null to build them
 *                      from the clubs as they are now
 * @param competition   E-19d: data id of the competition (null: a friendly), which picks the clock of a match nobody
 *                      watches ({@link TickProfiles})
 * @param abandonAtMinute E-05 (S10): the minute the referee abandons the match (a total lamp failure), 0 = none
 * @param anachronism   TAC-13: the world's anachronism option (tactic era gates lifted), false = laws of the day
 * @param venue         PITCH-01b: data id of the neutral ground the match is played at ({@code Match.getVenue()}), null
 *                      for the home club's ground; the ECS engine plays on that ground's pitch
 * @param homeUnderstanding TAC-08: the home side's familiarity and cohesion frozen at kick-off
 *                      ({@code engine.team.Understanding}); null: none (both engines play as before TAC-08)
 * @param awayUnderstanding TAC-08: the away side's
 * @param exhibition    ENG-SIGHT-a: the lamp plan of an exhibition night ({@code Match.getExhibition()}), null for any
 *                      other match; the ECS engine reads the unlit patches of the ground from it (zero effect for now)
 * @param continental   FIX-CONTSLICE-b: a continental tie, a floodlit night: no dusk falls on it ({@link MatchSight})
 * @param abandonWhy    ENG-FOGSTOP: why the referee stops it at {@code abandonAtMinute} ("darkness", "fog"); null for
 *                      a lamp failure or no stop. The viewer's caption only: no result reads it
 */
public record MatchFixture(String matchKey, Club home, Club away, LocalDateTime kickOff, MatchWeather weather,
        boolean neutral, TeamSheet homeSheet, TeamSheet awaySheet, List<MatchInjury> homeInjuries,
        List<MatchInjury> awayInjuries, InjuryRules injuryRules, String engineSnapshot, String competition,
        int abandonAtMinute, boolean anachronism, String venue, SideUnderstanding homeUnderstanding,
        SideUnderstanding awayUnderstanding, ExhibitionPlan exhibition, boolean continental,
        String abandonWhy) {

    public MatchFixture {
        if (matchKey == null || home == null || away == null || weather == null || homeSheet == null
                || awaySheet == null) {
            throw new IllegalArgumentException("matchKey, both clubs, the weather and both team sheets are required");
        }
        homeInjuries = homeInjuries == null ? List.of() : homeInjuries;
        awayInjuries = awayInjuries == null ? List.of() : awayInjuries;
    }

    /** TAC-08: with both sides' understanding readings, not an exhibition night. */
    public MatchFixture(String matchKey, Club home, Club away, LocalDateTime kickOff, MatchWeather weather,
            boolean neutral, TeamSheet homeSheet, TeamSheet awaySheet, List<MatchInjury> homeInjuries,
            List<MatchInjury> awayInjuries, InjuryRules injuryRules, String engineSnapshot, String competition,
            int abandonAtMinute, boolean anachronism, String venue, SideUnderstanding homeUnderstanding,
            SideUnderstanding awayUnderstanding) {
        this(matchKey, home, away, kickOff, weather, neutral, homeSheet, awaySheet, homeInjuries, awayInjuries,
                injuryRules, engineSnapshot, competition, abandonAtMinute, anachronism, venue, homeUnderstanding,
                awayUnderstanding, null, false, null);
    }

    /** ENG-SIGHT-a: with the exhibition night's lamp plan, not a continental tie. */
    public MatchFixture(String matchKey, Club home, Club away, LocalDateTime kickOff, MatchWeather weather,
            boolean neutral, TeamSheet homeSheet, TeamSheet awaySheet, List<MatchInjury> homeInjuries,
            List<MatchInjury> awayInjuries, InjuryRules injuryRules, String engineSnapshot, String competition,
            int abandonAtMinute, boolean anachronism, String venue, SideUnderstanding homeUnderstanding,
            SideUnderstanding awayUnderstanding, ExhibitionPlan exhibition) {
        this(matchKey, home, away, kickOff, weather, neutral, homeSheet, awaySheet, homeInjuries, awayInjuries,
                injuryRules, engineSnapshot, competition, abandonAtMinute, anachronism, venue, homeUnderstanding,
                awayUnderstanding, exhibition, false, null);
    }

    /** FIX-CONTSLICE-b: the same fixture as a continental tie (a floodlit night, no dusk). */
    public MatchFixture withContinental(boolean on) {
        return new MatchFixture(matchKey, home, away, kickOff, weather, neutral, homeSheet, awaySheet, homeInjuries,
                awayInjuries, injuryRules, engineSnapshot, competition, abandonAtMinute, anachronism, venue,
                homeUnderstanding, awayUnderstanding, exhibition, on, abandonWhy);
    }

    /** ENG-SIGHT-a: the same fixture with the exhibition night's lamp plan (null: not an exhibition). */
    public MatchFixture withExhibition(ExhibitionPlan plan) {
        return new MatchFixture(matchKey, home, away, kickOff, weather, neutral, homeSheet, awaySheet, homeInjuries,
                awayInjuries, injuryRules, engineSnapshot, competition, abandonAtMinute, anachronism, venue,
                homeUnderstanding, awayUnderstanding, plan, continental, abandonWhy);
    }

    /** PITCH-01b: at {@code venue}, without understanding readings (TAC-08: both engines as before). */
    public MatchFixture(String matchKey, Club home, Club away, LocalDateTime kickOff, MatchWeather weather,
            boolean neutral, TeamSheet homeSheet, TeamSheet awaySheet, List<MatchInjury> homeInjuries,
            List<MatchInjury> awayInjuries, InjuryRules injuryRules, String engineSnapshot, String competition,
            int abandonAtMinute, boolean anachronism, String venue) {
        this(matchKey, home, away, kickOff, weather, neutral, homeSheet, awaySheet, homeInjuries, awayInjuries,
                injuryRules, engineSnapshot, competition, abandonAtMinute, anachronism, venue, null, null);
    }

    /** TAC-08: the same fixture with both sides' familiarity and cohesion readings (null: none). */
    public MatchFixture withUnderstanding(SideUnderstanding home, SideUnderstanding away) {
        return new MatchFixture(matchKey, this.home, this.away, kickOff, weather, neutral, homeSheet, awaySheet,
                homeInjuries, awayInjuries, injuryRules, engineSnapshot, competition, abandonAtMinute, anachronism,
                venue, home, away, exhibition, continental, abandonWhy);
    }

    /** TAC-08: the readings of the side whose frozen sheet is {@code sheet} (null: none, or not one of the two). */
    public SideUnderstanding understandingOf(TeamSheet sheet) {
        return sheet == homeSheet ? homeUnderstanding : sheet == awaySheet ? awayUnderstanding : null;
    }

    /** Era gates in force, on the home club's ground (or a neutral ground not named). */
    public MatchFixture(String matchKey, Club home, Club away, LocalDateTime kickOff, MatchWeather weather,
            boolean neutral, TeamSheet homeSheet, TeamSheet awaySheet, List<MatchInjury> homeInjuries,
            List<MatchInjury> awayInjuries, InjuryRules injuryRules, String engineSnapshot, String competition,
            int abandonAtMinute) {
        this(matchKey, home, away, kickOff, weather, neutral, homeSheet, awaySheet, homeInjuries, awayInjuries,
                injuryRules, engineSnapshot, competition, abandonAtMinute, false, null);
    }

    /** On the home club's ground (or a neutral ground not named), with the world's anachronism option. */
    public MatchFixture(String matchKey, Club home, Club away, LocalDateTime kickOff, MatchWeather weather,
            boolean neutral, TeamSheet homeSheet, TeamSheet awaySheet, List<MatchInjury> homeInjuries,
            List<MatchInjury> awayInjuries, InjuryRules injuryRules, String engineSnapshot, String competition,
            int abandonAtMinute, boolean anachronism) {
        this(matchKey, home, away, kickOff, weather, neutral, homeSheet, awaySheet, homeInjuries, awayInjuries,
                injuryRules, engineSnapshot, competition, abandonAtMinute, anachronism, null);
    }

    /** The same fixture with the world's anachronism option (TAC-13). */
    public MatchFixture withAnachronism(boolean on) {
        return new MatchFixture(matchKey, home, away, kickOff, weather, neutral, homeSheet, awaySheet, homeInjuries,
                awayInjuries, injuryRules, engineSnapshot, competition, abandonAtMinute, on, venue,
                homeUnderstanding, awayUnderstanding, exhibition, continental, abandonWhy);
    }

    /** PITCH-01b: the same fixture at the neutral ground {@code venueId} (null: the home club's ground). */
    public MatchFixture withVenue(String venueId) {
        return new MatchFixture(matchKey, home, away, kickOff, weather, neutral, homeSheet, awaySheet, homeInjuries,
                awayInjuries, injuryRules, engineSnapshot, competition, abandonAtMinute, anachronism, venueId,
                homeUnderstanding, awayUnderstanding, exhibition, continental, abandonWhy);
    }

    /** Not abandoned. */
    public MatchFixture(String matchKey, Club home, Club away, LocalDateTime kickOff, MatchWeather weather,
            boolean neutral, TeamSheet homeSheet, TeamSheet awaySheet, List<MatchInjury> homeInjuries,
            List<MatchInjury> awayInjuries, InjuryRules injuryRules, String engineSnapshot, String competition) {
        this(matchKey, home, away, kickOff, weather, neutral, homeSheet, awaySheet, homeInjuries, awayInjuries,
                injuryRules, engineSnapshot, competition, 0);
    }

    /** The same fixture abandoned at {@code minute} (0 = not). */
    public MatchFixture withAbandon(int minute) {
        return new MatchFixture(matchKey, home, away, kickOff, weather, neutral, homeSheet, awaySheet, homeInjuries,
                awayInjuries, injuryRules, engineSnapshot, competition, minute, anachronism, venue,
                homeUnderstanding, awayUnderstanding, exhibition, continental, abandonWhy);
    }

    /** ENG-FOGSTOP: the same fixture with the why of its referee's stop (null: none, or a lamp failure). */
    public MatchFixture withAbandonWhy(String why) {
        return new MatchFixture(matchKey, home, away, kickOff, weather, neutral, homeSheet, awaySheet, homeInjuries,
                awayInjuries, injuryRules, engineSnapshot, competition, abandonAtMinute, anachronism, venue,
                homeUnderstanding, awayUnderstanding, exhibition, continental, why);
    }

    /** Without a competition (a friendly's clock). */
    public MatchFixture(String matchKey, Club home, Club away, LocalDateTime kickOff, MatchWeather weather,
            boolean neutral, TeamSheet homeSheet, TeamSheet awaySheet, List<MatchInjury> homeInjuries,
            List<MatchInjury> awayInjuries, InjuryRules injuryRules, String engineSnapshot) {
        this(matchKey, home, away, kickOff, weather, neutral, homeSheet, awaySheet, homeInjuries, awayInjuries,
                injuryRules, engineSnapshot, null);
    }

    /** Without a snapshot. */
    public MatchFixture(String matchKey, Club home, Club away, LocalDateTime kickOff, MatchWeather weather,
            boolean neutral, TeamSheet homeSheet, TeamSheet awaySheet, List<MatchInjury> homeInjuries,
            List<MatchInjury> awayInjuries, InjuryRules injuryRules) {
        this(matchKey, home, away, kickOff, weather, neutral, homeSheet, awaySheet, homeInjuries, awayInjuries,
                injuryRules, null);
    }

    /** A match nobody is hurt in. */
    public MatchFixture(String matchKey, Club home, Club away, LocalDateTime kickOff, MatchWeather weather,
            boolean neutral, TeamSheet homeSheet, TeamSheet awaySheet) {
        this(matchKey, home, away, kickOff, weather, neutral, homeSheet, awaySheet, List.of(), List.of(), null);
    }
}
