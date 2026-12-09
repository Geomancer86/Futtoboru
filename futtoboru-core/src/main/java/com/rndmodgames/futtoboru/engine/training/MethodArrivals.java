package com.rndmodgames.futtoboru.engine.training;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.recruitment.PoolRegion;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.recruitment.CandidatePools;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * TR-7a (G-11): training methods come through the decades. A method has a year it began (<b>placeholder</b>, D30, for
 * the research review; not history) and a district where it began; it reaches a club later the further the club's
 * district is from that one ({@link #lagYears}, whole years, placeholder). Until then the Training page shows it locked
 * with the year and a line why, and on 1 January of the club's year an inbox note ("Word from Sheffield: ...") tells
 * the player's club it is open. AI clubs take a method up by their TR-6a profile ({@link #delay}): a hard club the
 * strain-heavy ones at once and the restorative ones late, a careful club the other way, a thrifty club everything
 * late (D31).
 */
public final class MethodArrivals {

    public static final String MSG_TRAINING_METHOD = "TRAINING_METHOD";
    private static final String METHOD = "training_method_";
    private static final String NEWS = "training_method_news_";

    /** placeholder (D30): where a method began (a pool region id); a method not listed has no district and no lag */
    static final Map<String, String> ORIGIN = Map.of(
            "massage", "lancashire",
            "swedish-drill", "sheffield",
            "scientific-diet", "birmingham",
            "ball-much", "lancashire");

    /** placeholder (D30): rough centre of each district (latitude, longitude) for the lag */
    static final Map<String, double[]> CENTRE = Map.ofEntries(
            Map.entry("lancashire", new double[] { 53.8, -2.6 }), Map.entry("liverpool", new double[] { 53.4, -3.0 }),
            Map.entry("birmingham", new double[] { 52.5, -2.0 }),
            Map.entry("derby-nottingham", new double[] { 52.9, -1.3 }),
            Map.entry("stoke", new double[] { 53.0, -2.2 }), Map.entry("sheffield", new double[] { 53.4, -1.5 }),
            Map.entry("lincolnshire", new double[] { 53.2, -0.5 }),
            Map.entry("north-east", new double[] { 54.9, -1.6 }), Map.entry("london", new double[] { 51.5, -0.1 }),
            Map.entry("scotland-west", new double[] { 55.9, -4.3 }),
            Map.entry("scotland-east", new double[] { 55.95, -3.2 }),
            Map.entry("north-wales", new double[] { 53.1, -3.8 }), Map.entry("ulster", new double[] { 54.6, -5.9 }));

    /** placeholder (D30): distances (km) under which a district hears the same year / a year later; else two years */
    static final double NEAR_KM = 60;
    static final double MID_KM = 150;

    /** placeholder (D30): years an AI club waits after a method has reached it: at once, or late */
    static final int FAST = 0;
    static final int LATE = 2;

    private static final String G = "arrivals";

    private MethodArrivals() {
    }

    /** TR-1: the district's centre (data, else the code's); null when unknown */
    private static double[] centreOf(String district) {
        double[] d = CENTRE.get(district);
        double lat = TrainingTuning.num(G, "centre-" + district + "-lat", d != null ? d[0] : Double.NaN);
        double lon = TrainingTuning.num(G, "centre-" + district + "-lon", d != null ? d[1] : Double.NaN);
        return Double.isNaN(lat) || Double.isNaN(lon) ? null : new double[] { lat, lon };
    }

    private static int fast() {
        return (int) Math.round(TrainingTuning.num(G, "delay-fast", FAST));
    }

    private static int late() {
        return (int) Math.round(TrainingTuning.num(G, "delay-late", LATE));
    }

    /** @return the pool region id where the method began, or null */
    public static String originOf(TrainingMethods.Method m) {
        return TrainingTuning.text(G, "origin-" + m.id(), ORIGIN.get(m.id()));
    }

    /** @return the club's district id (its pool region), or null when unknown (no recruitment data in a bare test) */
    static String districtOf(Club club) {
        try {
            PoolRegion r = CandidatePools.regionOf(club);
            return r != null ? r.dataId() : null;
        } catch (RuntimeException e) {
            return null;
        }
    }

    /** @return the name of a district for letters, or its id */
    public static String districtName(DatabaseLoader db, String id) {
        try {
            PoolRegion r = db != null && db.getRecruitmentData() != null ? db.getRecruitmentData().getPools().get(id)
                    : null;
            return r != null ? r.name() : id;
        } catch (RuntimeException e) {
            return id;
        }
    }

    /** @return whole years the method takes to reach this club after it began (0 at its district; 0 when unknown) */
    public static int lagYears(Club club, TrainingMethods.Method m) {
        String from = originOf(m);
        String here = districtOf(club);
        double[] a = from != null ? centreOf(from) : null;
        double[] b = here != null ? centreOf(here) : null;
        if (a == null || b == null) {
            return 0;
        }
        double km = km(a, b);
        return km < TrainingTuning.num(G, "near-km", NEAR_KM) ? (int) Math.round(TrainingTuning.num(G, "lag-near", 0))
                : km < TrainingTuning.num(G, "mid-km", MID_KM) ? (int) Math.round(TrainingTuning.num(G, "lag-mid", 1))
                : (int) Math.round(TrainingTuning.num(G, "lag-far", 2));
    }

    private static double km(double[] a, double[] b) {
        double dLat = Math.toRadians(b[0] - a[0]);
        double dLon = Math.toRadians(b[1] - a[1]);
        double h = Math.pow(Math.sin(dLat / 2), 2)
                + Math.cos(Math.toRadians(a[0])) * Math.cos(Math.toRadians(b[0])) * Math.pow(Math.sin(dLon / 2), 2);
        return 6371 * 2 * Math.asin(Math.min(1, Math.sqrt(h)));
    }

    /** @return the year the method is open to this club (1 January) */
    public static int arrivalYear(Club club, TrainingMethods.Method m) {
        return m.from() + lagYears(club, m);
    }

    /** @return true when the method has reached the club by that year */
    public static boolean has(Club club, TrainingMethods.Method m, int year) {
        return year >= arrivalYear(club, m);
    }

    /** @return strain-heavy: more injury or a harder pull on the men */
    static boolean strain(TrainingMethods.Method m) {
        return m.injury() > 1 || m.drift() > 1.2;
    }

    /** @return years an AI club of this profile waits to take up the method once it has reached it */
    public static int delay(String profile, TrainingMethods.Method m) {
        if (profile == null) {
            return 0;
        }
        boolean strain = strain(m);
        switch (profile) {
        case TrainingProfiles.HARD:
            return strain ? fast() : late();
        case TrainingProfiles.CAREFUL:
            return strain ? late() : fast();
        default:
            return late(); // thrifty: late for everything
        }
    }

    /** @return true when an AI club of that profile has taken the method up by that year */
    public static boolean adopted(Club club, TrainingMethods.Method m, int year, String profile) {
        return year >= arrivalYear(club, m) + delay(profile, m);
    }

    /** @return the methods of the kind not yet open to the club in that year, soonest first */
    public static List<TrainingMethods.Method> locked(Club club, String kind, int year) {
        List<TrainingMethods.Method> out = new ArrayList<>();
        for (TrainingMethods.Method m : TrainingMethods.of(kind)) {
            if (!has(club, m, year)) {
                out.add(m);
            }
        }
        out.sort((x, y) -> Integer.compare(arrivalYear(club, x), arrivalYear(club, y)));
        return out;
    }

    // ------------------------------------------------------------------------------------------------ the note

    /** @return the methods that reach this club on 1 January of that year */
    public static List<TrainingMethods.Method> arriving(Club club, int year) {
        List<TrainingMethods.Method> out = new ArrayList<>();
        for (String kind : TrainingMethods.KINDS) {
            for (TrainingMethods.Method m : TrainingMethods.of(kind)) {
                if (arrivalYear(club, m) == year && originOf(m) != null) {
                    out.add(m);
                }
            }
        }
        return out;
    }

    /** The note of a method that has reached the player's club. */
    public static String note(DatabaseLoader db, TrainingMethods.Method m) {
        String key = keyOf(m.id());
        return LanguageModLoader.format("msg_training_method_text", districtName(db, originOf(m)),
                LanguageModLoader.getValue(METHOD + key),
                LanguageModLoader.getValue(NEWS + key));
    }

    /**
     * 1 January: a letter for each method reaching the player's club that year. Each method reaches each club once,
     * so no memory is needed.
     *
     * @return the methods told
     */
    static List<TrainingMethods.Method> deliver(DatabaseLoader db, Club club, LocalDateTime today,
            MessageManager messages) {
        List<TrainingMethods.Method> told = new ArrayList<>();
        if (club == null || messages == null || today.getMonthValue() != 1 || today.getDayOfMonth() != 1) { // SEASON-WINDOW-OK: New Year
            return told;
        }
        LocalDate day = today.toLocalDate();
        for (TrainingMethods.Method m : arriving(club, today.getYear())) {
            Message msg = new Message();
            msg.setCategory(MessageCategory.MATCH);
            msg.setMessageType(MSG_TRAINING_METHOD);
            msg.setPriority(MessagePriority.NORMAL);
            msg.setTitle(LanguageModLoader.format("msg_training_method_title",
                    LanguageModLoader.getValue(METHOD + keyOf(m.id())), GameFormat.mediumDate(day)));
            msg.setPlainTextMessage(note(db, m));
            msg.setIsRead(false);
            msg.setIsDeleted(false);
            messages.deliverMessage(msg);
            told.add(m);
        }
        return told;
    }

    static String keyOf(String id) {
        return id.replace('-', '_');
    }
}
