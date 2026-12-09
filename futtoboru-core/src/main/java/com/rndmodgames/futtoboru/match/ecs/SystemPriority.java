package com.rndmodgames.futtoboru.match.ecs;

/**
 * The one priority table of the match engine (§2): Ashley runs systems in ascending priority, so this table, not
 * registration order, fixes the order of a tick. Each lane adds its constant here and one line in
 * {@link MatchSystems}. Two systems may not share a priority ({@link MatchWorld} refuses it).
 */
public final class SystemPriority {

    // Simulation systems: one engine.update() = one tick.
    public static final int INPUT_COMMAND = 10;
    public static final int PERCEPTION = 20;
    /** B-19: voices on the pitch (shouts, hearing, the captain's relay), between perception and decision. */
    public static final int VOICE = 25;
    public static final int DECISION = 30;
    public static final int OFFICIALS = 40;
    public static final int LOCOMOTION = 50;
    public static final int ACTION = 60;
    public static final int BALL = 70;
    public static final int CONTACT = 80;
    public static final int LAWS = 90;
    /** SUB-05b: substitutes come on at a dead ball, after the laws have stopped play. */
    public static final int SUBSTITUTION = 95;
    public static final int CROWD = 100;
    public static final int EVENT_DETECTION = 110;
    public static final int CLOCK = 120;

    // Draw passes (viewer, E-21; docs/design/MATCH_VIEWER_PLAN.md §2.2): run once per frame by MatchWorld.draw, in
    // this order. Bands leave gaps: a second pass in a band takes band + 1, + 2 ... and gets its own constant here.
    /** FRAME band: view state every later pass reads (interpolated transforms, camera, sky). */
    public static final int DRAW_FRAME = 1000;
    public static final int DRAW_INTERPOLATION = DRAW_FRAME;
    public static final int DRAW_CAMERA = 1002;
    public static final int DRAW_SKY = 1004;
    /** Match events turned into view events (particles, camera kicks, crowd reactions). */
    public static final int DRAW_EVENTS = 1010;
    /** SND-04a: match facts turned into sound cues (pure data, output only). */
    public static final int DRAW_SOUND_CUES = 1011;
    /** Light sources gathered for the light map. */
    public static final int DRAW_LIGHTS = 1015;
    /** Skyline backdrop behind the far side of the ground (K1), with chimney smoke. */
    public static final int DRAW_SKYLINE = 1090;
    public static final int DRAW_PITCH = 1100;
    /** Mud, divots, footprints, wear overlay. */
    public static final int DRAW_MARKS = 1120;
    public static final int DRAW_SHADOWS = 1150;
    /** Touchline buildings behind the far bank (T1: pavilion, shed, tent, carriage, telegraph pole). */
    public static final int DRAW_TOUCHLINE_BACK = 1170;
    /** STANDS-01: the ground's stands behind the far crowd (banks, back walls, roofs). */
    public static final int DRAW_STANDS_BACK = 1171;
    /** Crowd along the far touchline (behind the players in a three-quarter view). */
    public static final int DRAW_CROWD_BACK = 1180;
    /** VIEW-ADVERTS-2: the pitch-side advertising boards behind the far touchline and the goal lines (before the touchline strip). */
    public static final int DRAW_BOARDS_BACK = 1185;
    /** Far touchline strip in front of the bank (T1: rope, press table, committee, trainer, pressman, constable). */
    public static final int DRAW_TOUCHLINE = 1190;
    /** STANDS-01: posts, rails and eave boards in front of the far crowd. */
    public static final int DRAW_STANDS_FRONT = 1191;
    /** Players, officials, ball and goal frames, depth-sorted together. */
    public static final int DRAW_ACTORS = 1200;
    /** VIEW-ADVERTS-2: the advertising boards along the near touchline, in front of the players. */
    public static final int DRAW_BOARDS_NEAR = 1205;
    /** The ball in the air above heads. */
    public static final int DRAW_OVERHEAD = 1250;
    /** VIEW-NIGHT: the floodlight pylons of a ground with the flag (above the players, under the light grade). */
    public static final int DRAW_PYLONS = 1255;
    /** Lamp light map (later, E-21i optional; no lamps in the 1888 era). The daylight grade is {@link #DRAW_GRADE}. */
    public static final int DRAW_LIGHT = 1300;
    public static final int DRAW_PARTICLES = 1350;
    /** VFX-01: mud, dust, frost, header puffs, breath and woodwork spray ({@code ParticlePass}), after the rain pass. */
    public static final int DRAW_VFX = 1351;
    /** Crowd along the near touchline (in front of the players). */
    /** STANDS-01: posts and rails of a near-side structure, just before the near crowd. */
    public static final int DRAW_STANDS_NEAR = 1399;
    public static final int DRAW_CROWD_FRONT = 1400;
    /** Rain, snow, fog, cloud shadows. */
    public static final int DRAW_ATMOSPHERE = 1500;
    /** Shake, grade, flashes. */
    public static final int DRAW_CAMERA_FX = 1800;
    /** C-13: weather and hour grade and vignette, before the dusk map; the labels and flashes stay clear of it. */
    public static final int DRAW_POST_GRADE = 1799;
    /** Daylight grade by the match clock and date (E-21i), over everything including weather and fog. */
    public static final int DRAW_GRADE = 1801;
    /** C-14: the goalmouth flash of a goal, after the dusk grade so the grade never dims it. */
    public static final int DRAW_FLASH = 1802;
    /** Name labels over the players (F-02) and the ball's outline: after the dusk grade (C-14), so they stay legible. */
    public static final int DRAW_LABELS = 1803;
    /** C-06: emissive particles (sparks, flames), after the dusk grade so it never dims them. */
    public static final int DRAW_EMISSIVE = 1810;
    public static final int DRAW_DEBUG = 1850;
    /** D-10: the replay plate (sepia, frame) over everything, while a goal replay is on screen. */
    public static final int DRAW_POST = 1900;

    private SystemPriority() {
    }
}
