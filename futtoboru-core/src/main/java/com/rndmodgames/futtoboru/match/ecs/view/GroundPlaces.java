package com.rndmodgames.futtoboru.match.ecs.view;

import java.util.Map;

/**
 * FUT-03 C-02: where a club plays, for the sun of the match viewer: the latitude and longitude of the club's town
 * (town-centre coordinates rounded to two decimals; common geographic knowledge, not a sourced ground position). The
 * game data stores no place coordinates yet; when it does, this table goes. View-only: nothing in the simulation reads
 * it. An unknown club gives NaN, which {@link LightGrade} reads as northern England.
 */
public final class GroundPlaces {

    /** Club data id -> { latitude north, longitude east }. */
    private static final Map<String, double[]> TOWNS = Map.ofEntries(
            Map.entry("preston-north-end", new double[] { 53.76, -2.70 }),
            Map.entry("aston-villa", new double[] { 52.52, -1.90 }),
            Map.entry("wolverhampton-wanderers", new double[] { 52.59, -2.13 }),
            Map.entry("blackburn-rovers", new double[] { 53.75, -2.48 }),
            Map.entry("bolton-wanderers", new double[] { 53.58, -2.43 }),
            Map.entry("west-bromwich-albion", new double[] { 52.52, -1.99 }),
            Map.entry("accrington", new double[] { 53.75, -2.36 }),
            Map.entry("everton", new double[] { 53.44, -2.97 }),
            Map.entry("burnley", new double[] { 53.79, -2.24 }),
            Map.entry("derby-county", new double[] { 52.92, -1.48 }),
            Map.entry("notts-county", new double[] { 52.95, -1.15 }),
            Map.entry("stoke", new double[] { 53.00, -2.18 }),
            Map.entry("old-westminsters", new double[] { 51.50, -0.13 }),
            Map.entry("swifts", new double[] { 51.51, -0.59 }),
            Map.entry("old-brightonians", new double[] { 51.50, -0.13 }),
            Map.entry("wrexham", new double[] { 53.05, -2.99 }),
            Map.entry("nottingham-forest", new double[] { 52.95, -1.15 }),
            Map.entry("linfield", new double[] { 54.60, -5.93 }),
            Map.entry("witton", new double[] { 53.75, -2.50 }),
            Map.entry("bootle", new double[] { 53.45, -3.00 }),
            Map.entry("chatham-town", new double[] { 51.38, 0.53 }),
            Map.entry("south-shore", new double[] { 53.80, -3.05 }),
            Map.entry("grimsby-town", new double[] { 53.57, -0.08 }),
            Map.entry("sunderland-albion", new double[] { 54.91, -1.38 }),
            Map.entry("halliwell", new double[] { 53.59, -2.45 }),
            Map.entry("crewe-alexandra", new double[] { 53.10, -2.44 }),
            Map.entry("old-carthusians", new double[] { 51.19, -0.62 }),
            Map.entry("derby-junction", new double[] { 52.92, -1.48 }),
            Map.entry("notts-rangers", new double[] { 52.95, -1.15 }),
            Map.entry("sheffield-wednesday", new double[] { 53.38, -1.47 }),
            Map.entry("birmingham-st-georges", new double[] { 52.48, -1.90 }),
            Map.entry("long-eaton-rangers", new double[] { 52.90, -1.27 }),
            Map.entry("small-heath", new double[] { 52.48, -1.87 }),
            Map.entry("walsall", new double[] { 52.59, -1.98 }),
            Map.entry("heeley", new double[] { 53.36, -1.47 }),
            // SCO-1890: the Scottish League founders
            Map.entry("abercorn", new double[] { 55.85, -4.43 }),
            Map.entry("cambuslang", new double[] { 55.81, -4.16 }),
            Map.entry("celtic", new double[] { 55.85, -4.21 }),
            Map.entry("cowlairs", new double[] { 55.88, -4.23 }),
            Map.entry("dumbarton", new double[] { 55.95, -4.57 }),
            Map.entry("heart-of-midlothian", new double[] { 55.94, -3.23 }),
            Map.entry("rangers", new double[] { 55.85, -4.30 }),
            Map.entry("renton", new double[] { 55.97, -4.59 }),
            Map.entry("st-mirren", new double[] { 55.85, -4.43 }),
            Map.entry("third-lanark", new double[] { 55.83, -4.25 }),
            Map.entry("vale-of-leven", new double[] { 55.98, -4.58 }),
            // FIX-RED486 (PACK-89): the league-less Scottish clubs of the start world
            Map.entry("leith-athletic", new double[] { 55.97, -3.17 }),
            Map.entry("hibernian", new double[] { 55.96, -3.17 }),
            Map.entry("kilmarnock", new double[] { 55.61, -4.50 }),
            Map.entry("mossend-swifts", new double[] { 55.85, -3.57 }),
            Map.entry("queens-park", new double[] { 55.83, -4.25 }),
            Map.entry("partick-thistle", new double[] { 55.87, -4.31 }),
            Map.entry("east-stirlingshire", new double[] { 56.00, -3.78 }),
            Map.entry("kilbirnie", new double[] { 55.75, -4.69 }),
            Map.entry("montrose", new double[] { 56.71, -2.47 }),
            Map.entry("hurlford", new double[] { 55.60, -4.46 }),
            Map.entry("greenock-morton", new double[] { 55.95, -4.76 }),
            Map.entry("motherwell", new double[] { 55.79, -3.99 }),
            Map.entry("raith-rovers", new double[] { 56.11, -3.16 }),
            Map.entry("ayr", new double[] { 55.47, -4.62 }),
            Map.entry("alloa-athletic", new double[] { 56.12, -3.79 }),
            Map.entry("linthouse", new double[] { 55.86, -4.32 }),
            Map.entry("royal-albert", new double[] { 55.74, -3.97 }),
            Map.entry("moffat", new double[] { 55.33, -3.44 }),
            Map.entry("dykebar", new double[] { 55.85, -4.43 }));

    private GroundPlaces() {
    }

    /** The club data ids with a known town (C-11: each needs a smoke level in {@link FogClimate}). */
    public static java.util.Set<String> clubIds() {
        return TOWNS.keySet();
    }

    /** Degrees north of the club's town, NaN when unknown. */
    public static double latitude(String clubDataId) {
        double[] place = clubDataId == null ? null : TOWNS.get(clubDataId);
        return place == null ? Double.NaN : place[0];
    }

    /** Degrees east of the club's town, NaN when unknown. */
    public static double longitude(String clubDataId) {
        double[] place = clubDataId == null ? null : TOWNS.get(clubDataId);
        return place == null ? Double.NaN : place[1];
    }
}
