package com.rndmodgames.futtoboru.engine.era;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.engine.club.ClubStature;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.simulation.LeagueStandingsManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * ASM-04 (D89, D80, D46, AUTHORITY_POLITICS 5): what every voter group and stakeholder needs, a number 0..1 per policy
 * dimension ({@link #DIMS}) computed from its situation in the world: a club from its table place, division, money, name,
 * supporters' mood and region; a bloc is the mean of its member clubs; a stakeholder reads the whole country's clubs (a
 * union needs wage guarantees when clubs are in debt, the fans need fair prices when the mood is low). All weights are
 * placeholders (D30). The vectors are kept in the save on each season start ({@link #refreshAll}, called with the blocs;
 * the key {@code needs/<country>/<id>}), computed on first read when missing. An observer sees a need as a word and 1-5
 * stars whose spread follows his distance from the group ({@link #stars}). AI only: an election weighs a candidate's
 * stance (a generated vector) by how well it answers the voters' needs ({@link #appeal}).
 */
public final class Needs {

    /** The policy dimensions a need and a stance are measured on. */
    public static final List<String> DIMS = List.of("safety", "places", "split", "grants", "access", "wages", "prices", "tv");
    /** the id of the country-wide mean vector (voters that are no bloc or stakeholder) */
    public static final String ALL = "all";
    /** the stakeholder that speaks for the players (a voter of kind union) */
    static final String UNION = "players-union";

    /** the four cuts of the five words on the 0..1 scale (placeholder) */
    static final double[] CUTS = { 0.2, 0.4, 0.6, 0.8 };
    private static final String[] BAND_KEYS = { "asm_need_band_1", "asm_need_band_2", "asm_need_band_3", "asm_need_band_4",
            "asm_need_band_5" };
    /** attribute points of doubt either side for a group the observer knows nothing of (placeholder) */
    static final double MAX_SPREAD = 4.0;
    /** how much of a group the observer knows: his own club's blocs, any other (placeholder, no lobbying yet) */
    static final double KNOWN_OWN = 0.75;
    static final double KNOWN_OTHER = 0.25;
    /** the appeal is sharpened by this power so the better answer wins more ballots (placeholder) */
    static final double SHARPEN = 2.0;

    /** A club's situation, every fraction 0 (best / first) .. 1 (worst / last). */
    record Situation(int level, double tableFrac, double poorFrac, boolean debt, double smallFrac, double mood,
            boolean region) {
    }

    private Needs() {
    }

    private static double clamp(double v) {
        return Math.max(0, Math.min(1, v));
    }

    /** One club's needs from its situation (placeholder weights, D30). */
    static Map<String, Double> ofClub(Situation s) {
        Map<String, Double> n = new LinkedHashMap<>();
        double down = Math.max(0, (s.tableFrac() - 0.5) * 2); // 0 mid-table or better .. 1 last
        n.put("safety", clamp(0.7 * down + (s.debt() ? 0.3 : 0)));
        n.put("places", s.level() > 1 ? clamp(0.5 + 0.5 * (1 - s.tableFrac())) : clamp(0.2 + 0.4 * s.smallFrac()));
        n.put("split", clamp(s.poorFrac()));
        n.put("grants", clamp(0.6 * s.poorFrac() + (s.level() > 1 ? 0.4 : 0)));
        n.put("access", s.region() ? 0.8 : 0.1);
        n.put("wages", s.debt() ? 0.7 : clamp(0.2 + 0.3 * s.poorFrac()));
        n.put("prices", clamp(0.5 * (1 - s.mood()) + 0.2 * s.poorFrac()));
        n.put("tv", clamp(0.2 + 0.6 * (1 - s.smallFrac())));
        return n;
    }

    /** the mean of several vectors (empty when none) */
    static Map<String, Double> mean(List<Map<String, Double>> list) {
        Map<String, Double> out = new LinkedHashMap<>();
        if (list.isEmpty()) {
            return out;
        }
        for (String d : DIMS) {
            double sum = 0;
            for (Map<String, Double> m : list) {
                sum += m.getOrDefault(d, 0.0);
            }
            out.put(d, sum / list.size());
        }
        return out;
    }

    /** a stakeholder's needs from the clubs' mean, its own concern first (placeholder) */
    static Map<String, Double> ofStakeholder(String id, List<Map<String, Double>> clubs, double debtShare, double mood) {
        Map<String, Double> n = new LinkedHashMap<>();
        for (String d : DIMS) {
            n.put(d, 0.0);
        }
        switch (id) {
        case UNION:
            n.put("wages", clamp(0.3 + 0.7 * debtShare));
            n.put("safety", clamp(0.5 * debtShare));
            break;
        case "fans":
            n.put("prices", clamp(1 - mood));
            n.put("tv", 0.4);
            break;
        case "media":
            n.put("tv", 0.8);
            n.put("places", 0.4);
            break;
        case "sponsors":
            n.put("tv", 0.7);
            n.put("split", 0.4);
            break;
        case "government":
            n.put("access", 0.6);
            n.put("grants", 0.5);
            break;
        default:
            return mean(clubs);
        }
        return n;
    }

    // ------------------------------------------------------------------------------------------ the world

    /** every club's needs of one country on {@code day}, in club id order; pure reading of the world */
    static Map<Long, Map<String, Double>> clubNeeds(SaveGame game, String country, LocalDate day) {
        List<Club> clubs = new ArrayList<>();
        Blocs.seatLeagues(game, country);
        Integer outside = Blocs.outsideLevel(country, day); // POL88-01: clubs in no league count as that division
        for (Club c : game.getAllClubs()) {
            if (c != null && c.getId() != null && (c.getCurrentLeague() != null || outside != null)
                    && c.getCountry() != null && country.equals(c.getCountry().getDataId())) {
                clubs.add(c);
            }
        }
        clubs.sort(Comparator.comparing(Club::getId));
        Map<Long, Double> poor = rankFrac(clubs, c -> c.getClubBalance() == null ? 0 : -c.getClubBalance().doubleValue());
        Map<Long, Double> small = rankFrac(clubs, c -> -ClubStature.points(c));
        Map<Long, Double> table = tableFracs(clubs);
        List<Long> regions = Blocs.members(game, country, "regions", day);
        Map<Long, Map<String, Double>> out = new LinkedHashMap<>();
        for (Club c : clubs) {
            double mood = c.getSupporters() == null ? 0.5 : c.getSupporters().getMood() / 100.0;
            boolean debt = c.getClubBalance() != null && c.getClubBalance().signum() < 0;
            out.put(c.getId(), ofClub(new Situation(c.getCurrentLeague() == null ? outside : com.rndmodgames.futtoboru.engine.season.Leagues.levelOf(game, c.getCurrentLeague()), table.getOrDefault(c.getId(), 0.5),
                    poor.get(c.getId()), debt, small.get(c.getId()), clamp(mood), regions.contains(c.getId()))));
        }
        return out;
    }

    /** 0 = first by the key .. 1 = last */
    private static Map<Long, Double> rankFrac(List<Club> clubs, java.util.function.ToDoubleFunction<Club> key) {
        List<Club> order = new ArrayList<>(clubs);
        order.sort(Comparator.comparingDouble(key));
        Map<Long, Double> out = new HashMap<>();
        for (int i = 0; i < order.size(); i++) {
            out.put(order.get(i).getId(), order.size() < 2 ? 0.5 : i / (double) (order.size() - 1));
        }
        return out;
    }

    /** each club's place in its league table, 0 = top .. 1 = bottom (a league with no table: mid) */
    private static Map<Long, Double> tableFracs(List<Club> clubs) {
        Map<Long, Double> out = new HashMap<>();
        List<League> done = new ArrayList<>();
        for (Club c : clubs) {
            League l = c.getCurrentLeague();
            if (l == null || done.contains(l) || l.getLeagueClubs() == null || l.getLeagueClubs().size() < 2) {
                continue;
            }
            done.add(l);
            List<Club> standings = new LeagueStandingsManager().calculateStandings(l);
            for (int i = 0; i < standings.size(); i++) {
                if (standings.get(i).getId() != null) {
                    out.put(standings.get(i).getId(), i / (double) (standings.size() - 1));
                }
            }
        }
        return out;
    }

    /** Computes and saves the vectors of every bloc, stakeholder and the country mean (the season start). */
    public static void refresh(SaveGame game, String country, LocalDate day) {
        Map<Long, Map<String, Double>> byClub = clubNeeds(game, country, day);
        Map<String, String> saved = game.getBlocs();
        saved.keySet().removeIf(k -> k.startsWith("needs/" + country + "/"));
        saved.put("needs/" + country + "/@", day.toString());
        if (byClub.isEmpty()) {
            return;
        }
        List<Map<String, Double>> all = new ArrayList<>(byClub.values());
        put(saved, country, ALL, mean(all));
        for (String bloc : Blocs.kinds(country, day)) {
            List<Map<String, Double>> members = new ArrayList<>();
            for (Long id : Blocs.members(game, country, bloc, day)) {
                if (byClub.containsKey(id)) {
                    members.add(byClub.get(id));
                }
            }
            if (!members.isEmpty()) {
                put(saved, country, bloc, mean(members));
            }
        }
        double debt = 0;
        double mood = 0;
        for (Club c : game.getAllClubs()) {
            if (c != null && byClub.containsKey(c.getId())) {
                debt += c.getClubBalance() != null && c.getClubBalance().signum() < 0 ? 1 : 0;
                mood += c.getSupporters() == null ? 0.5 : c.getSupporters().getMood() / 100.0;
            }
        }
        for (Blocs.Stakeholder s : Blocs.stakeholders(country, null, day)) {
            put(saved, country, s.id(), ofStakeholder(s.id(), all, debt / byClub.size(), mood / byClub.size()));
        }
    }

    /** The season start hook: every country that has clubs gets its needs again (after its blocs). */
    public static void refreshAll(SaveGame game, LocalDate day) {
        if (game == null || day == null) {
            return;
        }
        java.util.Set<String> countries = new java.util.LinkedHashSet<>();
        for (Club c : game.getAllClubs()) {
            if (c != null && c.getCountry() != null && c.getCountry().getDataId() != null) {
                countries.add(c.getCountry().getDataId());
            }
        }
        for (String country : countries) {
            refresh(game, country, day);
        }
    }

    /** The needs of a bloc, stakeholder or {@link #ALL} (computed on first read when the save has none); empty if no club. */
    public static Map<String, Double> of(SaveGame game, String country, String id, LocalDate day) {
        if (game == null || country == null || id == null || day == null) {
            return Map.of();
        }
        if (!game.getBlocs().containsKey("needs/" + country + "/@")) {
            refresh(game, country, day);
        }
        String s = game.getBlocs().get("needs/" + country + "/" + id);
        Map<String, Double> out = new LinkedHashMap<>();
        if (s != null) {
            for (String kv : s.split(";")) {
                int eq = kv.indexOf('=');
                if (eq > 0) {
                    out.put(kv.substring(0, eq), Double.valueOf(kv.substring(eq + 1)));
                }
            }
        }
        return out;
    }

    private static void put(Map<String, String> saved, String country, String id, Map<String, Double> needs) {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, Double> e : needs.entrySet()) {
            sb.append(sb.length() == 0 ? "" : ";").append(e.getKey()).append('=')
                    .append(String.format(Locale.ROOT, "%.4f", e.getValue()));
        }
        saved.put("needs/" + country + "/" + id, sb.toString());
    }

    /** the needs of a voter group of an electorate: a bloc, the union, else the country mean */
    static Map<String, Double> ofVoter(SaveGame game, String country, String kind, String of, LocalDate day) {
        String id = "bloc".equals(kind) ? of : "union".equals(kind) ? UNION : ALL;
        return of(game, country, id, day);
    }

    // ------------------------------------------------------------------------------------------ reading

    /** the dimension a vector needs most (file order on a tie), null for an empty vector */
    public static String top(Map<String, Double> needs) {
        String best = null;
        for (String d : DIMS) {
            if (needs.containsKey(d) && (best == null || needs.get(d) > needs.get(best))) {
                best = d;
            }
        }
        return best;
    }

    /** the band 1..5 (the word) of a need */
    public static int band(double need) {
        return PerceptionStars.band(need, CUTS);
    }

    /** a need as an observer who knows {@code knowledge} (0 nothing .. 1 all) of the group sees it: stars with a spread */
    public static PerceptionStars.Rating stars(double need, double knowledge) {
        return PerceptionStars.around(need, CUTS, (1 - clamp(knowledge)) * MAX_SPREAD);
    }

    /** how much the player knows of a bloc: his own club's blocs well, the others little (distance, D46) */
    public static double knowledge(SaveGame game, String bloc, LocalDate day) {
        Club mine = game == null ? null : game.getCurrentClub();
        double base = mine != null && Blocs.blocsOf(game, mine, day).contains(bloc) ? KNOWN_OWN : KNOWN_OTHER;
        return clamp(base + Lobby.knowledge(game, bloc)); // ASM-06: meetings, letters and polls narrow the spread
    }

    /** "pressing safety (4 stars)": the need's word and dimension, with the stars the observer sees */
    public static String words(String dim, double need, double knowledge) {
        return words(dim, need, knowledge, null);
    }

    /** as {@link #words(String, double, double)} with the dimension worded as the era words it (POL88-05) */
    public static String words(String dim, double need, double knowledge, LocalDate day) {
        String what = OfficeHolders.needWord(dim, day);
        String word = LanguageModLoader.getValue(BAND_KEYS[band(need) - 1]);
        return PerceptionStars.withText(word + " " + what, stars(need, knowledge));
    }

    // ------------------------------------------------------------------------------------------ elections

    /** an AI candidate's stance: how much he offers on each dimension, generated and seeded by his name and the day */
    static Map<String, Double> stance(RandomSource rng, String name, LocalDate day) {
        RandomSource r = rng.fork("stance:" + name + ":" + day);
        Map<String, Double> out = new LinkedHashMap<>();
        for (String d : DIMS) {
            out.put(d, r.nextDouble());
        }
        return out;
    }

    /** how well a stance answers the needs: the needs-weighted mean of what it offers, 0..1 (0.5 when nothing is needed) */
    static double appeal(Map<String, Double> needs, Map<String, Double> stance) {
        double sum = 0;
        double w = 0;
        for (String d : DIMS) {
            double n = needs.getOrDefault(d, 0.0);
            sum += n * stance.getOrDefault(d, 0.0);
            w += n;
        }
        return w <= 0 ? 0.5 : sum / w;
    }

    /** the share of a voter group's ballots each candidate draws, by the sharpened appeal of his stance */
    static double[] shares(Map<String, Double> needs, List<Map<String, Double>> stances) {
        double[] p = new double[stances.size()];
        double sum = 0;
        for (int i = 0; i < p.length; i++) {
            p[i] = Math.pow(Math.max(1e-6, appeal(needs, stances.get(i))), SHARPEN);
            sum += p[i];
        }
        for (int i = 0; i < p.length; i++) {
            p[i] /= sum;
        }
        return p;
    }
}
