package com.rndmodgames.futtoboru.engine.foreign;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import com.rndmodgames.futtoboru.data.AiSquad;
import com.rndmodgames.futtoboru.data.AiSquadMan;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.regen.Regens;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.generators.NameGenerator;
import com.rndmodgames.futtoboru.system.generators.NamePool;

/**
 * W65-10 (WORLD_1965 §5.2 "L1 AI club"; LEAGUE_DETAIL §3.4 / LD-07 "Scores to Squads"): the squad of an AI-only club
 * ({@code aiOnly: true} in clubs.json). It is built around the sourced stars listed on the club record
 * ({@code stars}), the rest generated (D65, every generated man labelled), from the named fork
 * {@code detail:<league>:<season>:squads} and then the club ({@code club:<id>}), so the same seed gives the same squad
 * whatever else the game drew. {@link #ensure} makes it once, when the league first runs, and keeps it in
 * {@link SaveGame#getAiSquads()}: a load never makes it again, and a club already materialised keeps its men. The
 * club's strength is derived from its men ({@link #strength}). AI-only: nothing here touches the player's club.
 *
 * <p>Numbers ({@link #LEVEL}, {@link #SPREAD}, the star band, the ages) are {@code placeholder} (D30) until the
 * TRANSFERS_ABROAD / calibration work sets them.
 */
public final class AiSquads {

    /** the men of an AI-only squad, by position: 2 keepers, 4 backs, 6 halves, 2 of each forward place (22) */
    static final Position[] TEMPLATE = {
            Position.GOALKEEPER, Position.GOALKEEPER,
            Position.FULL_BACK, Position.FULL_BACK, Position.FULL_BACK, Position.FULL_BACK,
            Position.HALF_BACK, Position.HALF_BACK, Position.HALF_BACK, Position.HALF_BACK, Position.HALF_BACK,
            Position.HALF_BACK,
            Position.RIGHT_WING, Position.RIGHT_WING, Position.INSIDE_RIGHT, Position.INSIDE_RIGHT,
            Position.CENTRE_FORWARD, Position.CENTRE_FORWARD, Position.INSIDE_LEFT, Position.INSIDE_LEFT,
            Position.LEFT_WING, Position.LEFT_WING };

    public static final int SQUAD_SIZE = TEMPLATE.length;

    /** placeholder (D30): the mean rating percentile of a generated man, and its spread */
    public static final double LEVEL = 0.45;
    public static final double SPREAD = 0.12;
    /** placeholder (D30): a sourced star with no rating of his own is drawn in [STAR_LOW, STAR_LOW + STAR_SPAN) */
    public static final double STAR_LOW = 0.80;
    public static final double STAR_SPAN = 0.15;
    /** placeholder (D30): a generated man's age on 1 January of the season's first year, [AGE_MIN, AGE_MAX] */
    public static final int AGE_MIN = 18;
    public static final int AGE_MAX = 33;
    /** RG-1b: the birth decade of a generated man's names is taken from this age (the middle of the range) */
    static final int MID_AGE = (AGE_MIN + AGE_MAX) / 2;

    /** A sourced man the squad is built around; {@code position} and {@code r} may be null (slotted / drawn). */
    public record Star(String personId, String firstName, String lastName, String born, Position position, Double r) {
    }

    /**
     * The names generated men are drawn from: RG-1b the club country's pool ({@code core/names/<country>.json}, by
     * birth decade, barred names re-drawn) when {@code pool} is set, else the flat lists (names.json, tests).
     */
    public record Names(List<String> first, List<String> last, NamePool pool) {

        public Names(List<String> first, List<String> last) {
            this(first, last, null);
        }

        /** @return the pool's names (empty lists stand in for the flat ones) */
        public static Names of(NamePool pool) {
            return new Names(java.util.Collections.emptyList(), java.util.Collections.emptyList(), pool);
        }

        /** @return {first, last} for a man born in {@code birthYear}; two numbers from {@code rng} either way */
        public String[] draw(int birthYear, RandomSource rng) {
            return pool != null ? pool.draw(birthYear, rng) : NameGenerator.generateName(first, last, rng);
        }
    }

    private AiSquads() {
    }

    /** LEAGUE_DETAIL §3.4: the named seeded fork of the Scores to Squads step of a league in a season. */
    public static String forkName(String league, String season) {
        return "detail:" + league + ":" + season + ":squads";
    }

    /** @return the saved squad of a club, or null when it was never made */
    public static AiSquad find(SaveGame game, String clubId) {
        for (AiSquad s : game.getAiSquads()) {
            if (clubId.equals(s.getClubId())) {
                return s;
            }
        }
        return null;
    }

    /**
     * The club's squad: the saved one when it exists (whatever league or season it was made for), else made now from
     * the club record's stars and saved.
     */
    public static AiSquad ensure(SaveGame game, RandomSource root, GameData data, String league, String season,
            String clubId, Names names) {
        AiSquad saved = find(game, clubId);
        return saved != null ? saved : ensure(game, root, league, season, clubId, starsOf(data, clubId), names);
    }

    /** As {@link #ensure(SaveGame, RandomSource, GameData, String, String, String, Names)} with the stars given. */
    public static AiSquad ensure(SaveGame game, RandomSource root, String league, String season, String clubId,
            List<Star> stars, Names names) {
        AiSquad saved = find(game, clubId);
        if (saved != null) {
            return saved;
        }
        Regens.Door door = Regens.Door.of(game); // RG-6: the generated men may be regens
        AiSquad made = generate(root, league, season, clubId, stars, names, door,
                door == null ? null : countryOf(clubId));
        game.getAiSquads().add(made);
        return made;
    }

    /** @return the data id of the club's country, or null when the club or its country is not known */
    static String countryOf(String clubId) {
        com.rndmodgames.futtoboru.data.Club club = DatabaseLoader.getInstance().getClubByDataId(clubId);
        return club == null || club.getCountry() == null ? null : club.getCountry().getDataId();
    }

    /**
     * @return the sourced stars of an {@code aiOnly} club record (people.json men, in the record's order); empty for
     *         a club without stars or not in the data
     */
    public static List<Star> starsOf(GameData data, String clubId) {
        DataRecord club = data.get(GameData.CLUB, clubId);
        if (club == null || !Boolean.TRUE.equals(club.bool("aiOnly", false))) {
            return Collections.emptyList();
        }
        List<Star> out = new ArrayList<>();
        for (String id : club.refs("stars")) {
            DataRecord p = data.get(GameData.PERSON, id);
            if (p != null) {
                out.add(new Star(p.id(), p.str("firstName"), p.str("knownAs", p.str("lastName")), p.str("born"), null,
                        null));
            }
        }
        return out;
    }

    /**
     * Makes a club's squad (pure: no save, no data lookup). The stars come first, each in his own position or a drawn
     * open place of {@link #TEMPLATE}; the open places are then filled with generated men.
     *
     * @param season the season id; its first four digits are the year the ages count from
     */
    public static AiSquad generate(RandomSource root, String league, String season, String clubId, List<Star> stars,
            Names names) {
        return generate(root, league, season, clubId, stars, names, null, null);
    }

    /**
     * As {@link #generate(RandomSource, String, String, String, List, Names)}; RG-6 (D75, REGENS.md §4): with a regen
     * door, a generated man young enough (18-19) may be a regen of a profile of the club's {@code country}, one of his
     * slot's position likelier (§4.2): his age the regen's, his name never the template's, his {@code regenOf} and
     * ceiling kept on the squad (his body takes the shape when his club is raised, {@link DetailMaterialiser}), the
     * template labelled for the cooldown. Every regen draw is on the slot's own {@code "regen-slot:<n>"} fork, so a man
     * who is not one, and every man after him, is drawn exactly as before.
     */
    public static AiSquad generate(RandomSource root, String league, String season, String clubId, List<Star> stars,
            Names names, Regens.Door door, String country) {
        RandomSource rng = root.fork(forkName(league, season)).fork("club:" + clubId);
        int year = Integer.parseInt(season.substring(0, 4));
        AiSquad squad = new AiSquad(clubId, league, season);
        List<Position> open = new ArrayList<>(List.of(TEMPLATE));
        for (Star s : stars) {
            Position pos = s.position();
            if (pos == null || !open.contains(pos)) {
                pos = open.isEmpty() ? Position.HALF_BACK : open.get(rng.nextInt(open.size()));
            }
            open.remove(pos);
            double r = s.r() != null ? s.r() : STAR_LOW + STAR_SPAN * rng.nextDouble();
            squad.getMen().add(new AiSquadMan(s.personId(), s.firstName(), s.lastName(), s.born(), pos, clamp(r), false));
        }
        int slot = 0;
        for (Position pos : open) {
            String[] name = names.draw(year - MID_AGE, rng); // RG-1b: drawn before his age, so by the middle age
            int age = AGE_MIN + rng.nextInt(AGE_MAX - AGE_MIN + 1);
            int month = 1 + rng.nextInt(12);
            int day = 1 + rng.nextInt(28);
            double r = clamp(LEVEL + SPREAD * rng.nextGaussian());
            Regens.Pick regen = door == null || country == null ? null
                    : door.roll(country, null, p -> pos.name().equals(p), year, AGE_MIN, AGE_MAX,
                            rng.fork("regen-slot:" + slot));
            slot++;
            if (regen != null) {
                age = regen.age();
                for (int i = 0; i < Regens.NAME_REDRAWS && Regens.sameName(name[0], name[1], regen.template()); i++) {
                    name = names.draw(year - age, regen.fork().fork("name:" + i));
                }
            }
            String born = java.time.LocalDate.of(year - age, month, day).toString();
            AiSquadMan man = new AiSquadMan(null, name[0], name[1], born, pos, r, true);
            if (regen != null) {
                man.setCeiling(Regens.ceiling(r, regen.template(), year, regen.fork()));
                man.setRegenOf(regen.template().getId());
                regen.template().setLastRegenSeason(year);
            }
            squad.getMen().add(man);
        }
        return squad;
    }

    /**
     * The club's strength from its men: the mean rating of its best eleven (its best keeper and the ten best outfield
     * men), 0-1; 0 for an empty squad. Used where an L0 league reads last season's ppg (WORLD_1965 §5.1).
     */
    public static double strength(AiSquad squad) {
        List<AiSquadMan> keepers = new ArrayList<>();
        List<AiSquadMan> outfield = new ArrayList<>();
        for (AiSquadMan m : squad.getMen()) {
            (m.getPosition() == Position.GOALKEEPER ? keepers : outfield).add(m);
        }
        Comparator<AiSquadMan> best = Comparator.comparingDouble(AiSquadMan::getR).reversed();
        keepers.sort(best);
        outfield.sort(best);
        double sum = 0;
        int n = 0;
        if (!keepers.isEmpty()) {
            sum += keepers.get(0).getR();
            n++;
        }
        for (int i = 0; i < Math.min(10, outfield.size()); i++) {
            sum += outfield.get(i).getR();
            n++;
        }
        return n == 0 ? 0 : sum / n;
    }

    private static double clamp(double r) {
        return Math.max(0.0, Math.min(0.999, r));
    }
}
