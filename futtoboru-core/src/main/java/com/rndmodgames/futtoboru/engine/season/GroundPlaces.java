package com.rndmodgames.futtoboru.engine.season;

import java.util.HashMap;
import java.util.Map;

/**
 * Where the 1888-93 grounds are: a town and a rough latitude/longitude, by ground data id. D30: placeholder (the
 * ground records carry no location yet; a town to a few km is all the test-match rule needs). A ground not listed has
 * no place and counts as far from everything.
 */
public final class GroundPlaces {

    /** A town and its coordinates in degrees. */
    public record Place(String town, double lat, double lon) {
    }

    /** Distance used when a ground has no place (D30). */
    public static final double UNKNOWN_KM = 1000.0;

    private static final Map<String, Place> PLACES = new HashMap<>();

    private static void put(String ground, String town, double lat, double lon) {
        PLACES.put(ground, new Place(town, lat, lon));
    }

    static {
        put("deepdale", "Preston", 53.772, -2.688);
        put("wellington-road", "Birmingham", 52.522, -1.888);
        put("dudley-road", "Wolverhampton", 52.593, -2.130);
        put("ewood-park", "Blackburn", 53.729, -2.489);
        put("leamington-road", "Blackburn", 53.745, -2.478);
        put("redlam-brow", "Blackburn", 53.745, -2.483);
        put("pikes-lane", "Bolton", 53.583, -2.435);
        put("halliwell-road-ground", "Bolton", 53.595, -2.455);
        put("stoney-lane", "West Bromwich", 52.521, -1.995);
        put("thorneyholme-road", "Accrington", 53.753, -2.362);
        put("anfield", "Liverpool", 53.431, -2.961);
        put("hawthorne-road", "Bootle", 53.452, -2.995);
        put("turf-moor", "Burnley", 53.789, -2.230);
        put("racecourse-ground", "Derby", 52.918, -1.485);
        put("derby-junction-ground", "Derby", 52.925, -1.480);
        put("trent-bridge", "Nottingham", 52.936, -1.132);
        put("gregory-ground", "Nottingham", 52.947, -1.178);
        put("castle-ground", "Nottingham", 52.945, -1.140);
        put("meadow-lane-1886", "Nottingham", 52.940, -1.137);
        put("victoria-ground", "Stoke", 52.989, -2.175);
        put("vincent-square", "London", 51.494, -0.131);
        put("kennington-oval", "London", 51.484, -0.115);
        put("dolphin-ground", "Slough", 51.510, -0.595);
        put("brighton-college-grounds", "Brighton", 50.826, -0.121);
        put("charterhouse-school-grounds", "Godalming", 51.186, -0.614);
        put("racecourse-ground-wrexham", "Wrexham", 53.052, -3.003);
        put("ulsterville-avenue", "Belfast", 54.585, -5.955);
        put("the-meadow-belfast", "Belfast", 54.590, -5.950);
        put("archway-ground", "Northwich", 53.260, -2.500);
        put("maidstone-road-ground", "Chatham", 51.380, 0.530);
        put("great-lines-chatham", "Chatham", 51.385, 0.535);
        put("south-shore-ground", "Blackpool", 53.790, -3.050);
        put("abbey-park", "Grimsby", 53.565, -0.080);
        put("clee-park", "Grimsby", 53.560, -0.060);
        put("blue-house-field", "Sunderland", 54.905, -1.390);
        put("alexandra-recreation-ground", "Crewe", 53.097, -2.440);
        put("olive-grove", "Sheffield", 53.360, -1.470);
        put("heeley-ground", "Sheffield", 53.340, -1.470);
        put("bramall-lane", "Sheffield", 53.371, -1.469);
        put("cape-hill", "Smethwick", 52.490, -1.960);
        put("muntz-street", "Birmingham", 52.474, -1.870);
        put("recreation-ground", "Long Eaton", 52.898, -1.270);
        put("chuckery-ground", "Walsall", 52.575, -1.975);
        // SCO-1890: the Scottish League founders' grounds (town level, D30)
        put("underwood-park", "Paisley", 55.845, -4.435);
        put("whitefield-park", "Cambuslang", 55.810, -4.160);
        put("celtic-park-1888", "Glasgow", 55.850, -4.208);
        put("gourlay-park", "Glasgow", 55.880, -4.228);
        put("boghead-park", "Dumbarton", 55.948, -4.567);
        put("tynecastle-park", "Edinburgh", 55.939, -3.232);
        put("ibrox-park-1887", "Glasgow", 55.852, -4.305);
        put("tontine-park", "Renton", 55.970, -4.588);
        put("west-march", "Paisley", 55.852, -4.428);
        put("cathkin-park-old", "Glasgow", 55.830, -4.252);
        put("millburn-park", "Alexandria", 55.985, -4.578);
    }

    private GroundPlaces() {
    }

    /** The ground's place, or null when it is not listed. */
    public static Place of(String groundId) {
        return groundId != null ? PLACES.get(groundId) : null;
    }

    /** Great-circle distance in km between two grounds; {@link #UNKNOWN_KM} when either has no place. */
    public static double km(String a, String b) {
        Place p = of(a);
        Place q = of(b);
        if (p == null || q == null) {
            return UNKNOWN_KM;
        }
        double dLat = Math.toRadians(q.lat() - p.lat());
        double dLon = Math.toRadians(q.lon() - p.lon());
        double h = Math.sin(dLat / 2) * Math.sin(dLat / 2) + Math.cos(Math.toRadians(p.lat()))
                * Math.cos(Math.toRadians(q.lat())) * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return 2 * 6371.0 * Math.asin(Math.sqrt(Math.min(1.0, h)));
    }
}
