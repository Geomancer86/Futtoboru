package com.rndmodgames.futtoboru.engine.team;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.report.TacticLedger;
import com.rndmodgames.futtoboru.engine.simulation.LeagueStandingsManager;
import com.rndmodgames.futtoboru.engine.tactics.AiLeanings;
import com.rndmodgames.futtoboru.engine.tactics.ClubIdentities;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue;
import com.rndmodgames.futtoboru.engine.tactics.TacticCompiler;
import com.rndmodgames.futtoboru.engine.tactics.TacticContext;
import com.rndmodgames.futtoboru.engine.tactics.TacticEffect;
import com.rndmodgames.futtoboru.engine.tactics.TacticLibrary;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * TAC-11 (Tactics Core 5.6, producer C11, D31): how an AI club plays. Every AI club keeps an <b>identity</b>, its usual
 * way of playing, in its tactic library: sourced from the period evidence ({@link ClubIdentities}) or, when none was
 * found, derived from its eleven at the start (the committee's shape and the style that suits the men). Then, match by
 * match, by the same rules and the same price as the player's club:
 * <ol>
 *   <li><b>Keep the identity.</b> The side plays it every match, so it learns it (familiarity grows as for the player).</li>
 *   <li><b>Shape for the men available.</b> The identity's shape stays unless another shape's eleven is clearly
 *       stronger ({@link #RESHAPE_MARGIN}; the old {@link TeamSelector#USUAL_SHAPE_MARGIN} with a man short). A side a
 *       man short also keeps its backs at home.</li>
 *   <li><b>Counter the opponent's usual tactic</b> (its ledger, else its tactic in force) with one small change from
 *       the counter table, only in a setting the identity leaves at the default (never the shape or the passing
 *       game), and only when the captain's and the club's football sense allow it ({@link #counterChance}).</li>
 *   <li><b>Adapt slowly.</b> After a poor run ({@link #RUN_MAX_WINS} win or fewer in the last {@link #RUN} League and
 *       cup matches, below mid-table) the club takes the next-best passing game for its eleven; it then holds that
 *       game at least {@link #HOLD_MATCHES} matches (hysteresis). The papers print the change.</li>
 * </ol>
 * A club with no identity (none made yet) falls back to {@link TeamSelector#bestSheet}, the committee's old rule.
 *
 * <p>Determinism: the only draw is the counter's, on a fork of the club's existing team-sheet stream
 * ({@code fork("tactic:counter")}); everything else is a pure function of the save, so the preview, the committee's
 * letter and the kick-off agree, in any order of play. All numbers are {@code placeholder} (D30).
 */
public final class AiTactics {

    /** The library id of the identity; its shape variants are {@code identity-<shape label>}. */
    public static final String IDENTITY_ID = "identity";

    /** placeholder (D30): how much stronger another shape's eleven must be before an AI side leaves its identity's shape */
    static final double RESHAPE_MARGIN = 0.06;
    /** placeholder (D30): the poor run: at most this many wins ... */
    static final int RUN_MAX_WINS = 1;
    /** ... in this many League and cup matches */
    static final int RUN = 6;
    /** placeholder (D30): matches a new passing game is kept before the club may change it again (hysteresis) */
    static final int HOLD_MATCHES = 12;
    /** placeholder (D30): football sense below this never counters; the chance then rises to one over SENSE_SPAN */
    static final double SENSE_FLOOR = 0.35, SENSE_SPAN = 0.4;

    /** One AI club's choice for one match. */
    public record Choice(TeamSheet sheet, String libraryId, String newPassing, String counter) {
    }

    private AiTactics() {
    }

    // ----------------------------------------------------------------------------------------------- set-up

    /**
     * New game and load: every club the player does not manage gets its identity (a club with one is left alone).
     */
    public static void ensureAll(SaveGame game) {
        if (game == null || game.getAllClubs() == null) {
            return;
        }
        LocalDateTime today = game.getGameDate();
        ClubIdentities ids = ClubIdentities.loadDefault();
        for (Club club : game.getAllClubs()) {
            if (club != null && !TeamSheets.isManaged(club, game)) {
                ensure(club, today, ids);
            }
        }
    }

    /**
     * Gives {@code club} its identity tactic (in force) plus the variants in the other shapes, beside the plain
     * tactic of its sheet ({@link TacticLibrary#ensure}). @return the identity
     */
    public static Tactic ensure(Club club, LocalDateTime today, ClubIdentities ids) {
        Tactic have = identity(club);
        if (have != null) {
            return have;
        }
        TacticLibrary.ensure(club, today);
        int season = today != null ? TacticContext.seasonOf(today) : 1888;
        String country = countryOf(club);
        // TAC65-07: the entry in force on the day; a sourced shape the era no longer plays (an 1888 2-3-5 on a 1965
        // sheet) is left to the committee, as a club with no entry
        ClubIdentities.Identity entry = ids != null ? ids.of(club.getDataId(), today) : null;
        if (entry != null && entry.sourced() && !baseKept(entry.shape(), season, country)) {
            entry = null;
        }
        Tactic identity;
        if (entry != null && entry.sourced()) {
            identity = new Tactic(IDENTITY_ID, entry.name(), entry.shape(), today);
            TacticCatalogue catalogue = TacticCatalogue.loadDefault();
            for (Map.Entry<String, String> s : entry.settings().entrySet()) {
                TacticCatalogue.Setting setting = catalogue.setting(s.getKey());
                if (setting != null && setting.step(s.getValue()) != null
                        && !setting.defaultId().equals(s.getValue())) {
                    identity.setStep(s.getKey(), s.getValue()); // sparse: a default step is not stored
                }
            }
            club.setIdentityBasis(ClubIdentities.SOURCED);
        } else if (com.rndmodgames.futtoboru.engine.tactics.TacticEra.modernSheet(season, country)) {
            // TAC65-07: an unknown club on the modern sheet takes one of the era's committee shapes (seeded by club
            // and season), with the passing game that suits its men in it
            List<Player> fit = TeamSheets.available(club);
            TeamShape shape = eraShape(club, season, country);
            TeamSheet sheet = TeamSelector.pick(club.getId(), shape,
                    com.rndmodgames.futtoboru.data.ClubStyle.COMBINATION, fit, null);
            identity = Tactic.fromLegacy(IDENTITY_ID, shape, TeamStrength.bestStyle(sheet, byId(fit)), today);
            if (shape == TeamShape.FOUR_THREE_THREE) {
                // TAC65-11 (placeholder, D30): a 4-3-3 has a winger fewer, so its full-backs overlap for width
                identity.setStep("fullBacks", "overlap");
            }
            club.setIdentityBasis(ClubIdentities.DERIVED);
        } else {
            TeamSheet best = TeamSheets.committeeSheet(club, TeamSheets.available(club), null, today); // TAC65-04
            identity = Tactic.fromLegacy(IDENTITY_ID, best.getShape(), best.getStyle(), today);
            club.setIdentityBasis(ClubIdentities.DERIVED);
        }
        club.getTactics().removeIf(t -> t.getId() != null && t.getId().startsWith(IDENTITY_ID));
        club.getTactics().add(identity);
        for (TeamShape shape : TeamShape.values()) {
            // ERA-25: no variant in a shape the laws of the day do not allow yet (the W-M before 1926-27)
            // TAC65-04: the reshape candidates of the era (no 2-3-5 variant on a modern sheet)
            if (shape != identity.getShape() && reshapeCandidate(shape, season, country)) {
                club.getTactics().add(variant(identity, shape));
            }
        }
        club.setIdentityTacticId(IDENTITY_ID);
        TacticLibrary.setActive(club, IDENTITY_ID);
        return identity;
    }

    /** TAC65-07: the root seed of the era-shape pick (a fixed number: the pick depends on club and season only). */
    static final long ERA_SHAPE_SEED = 0x7AC6507L;

    /**
     * TAC65-07 (placeholder, D30, until RP-40): the shape an unknown club takes on the modern sheet, one of
     * {@link com.rndmodgames.futtoboru.engine.tactics.TacticEra#committeeShapes} drawn by club and season (the usual
     * shape, the 4-2-4 of 1965, counts twice). Deterministic: the same club in the same season always draws the same.
     */
    static TeamShape eraShape(Club club, int season, String country) {
        List<TeamShape> shapes = com.rndmodgames.futtoboru.engine.tactics.TacticEra.committeeShapes(season, country);
        String key = club.getDataId() != null ? club.getDataId() : String.valueOf(club.getId());
        int r = RandomSource.seeded(ERA_SHAPE_SEED).fork("identity:" + key + ":" + season).nextInt(shapes.size() + 1);
        return r == 0 ? shapes.get(0) : shapes.get(r - 1);
    }

    /** TAC65-04: the club's country data id (null: unknown, the general era gates). */
    static String countryOf(Club club) {
        return club == null || club.getCountry() == null ? null : club.getCountry().getDataId();
    }

    /**
     * TAC65-04: true when an AI committee may reshape into {@code shape} in {@code season}: before the 1958-70 shapes
     * are offered, every shape the laws of the day allow (ERA-25, as before); once they are, only the committee's
     * era shapes ({@link com.rndmodgames.futtoboru.engine.tactics.TacticEra#committeeShapes}).
     */
    static boolean reshapeCandidate(TeamShape shape, int season, String country) {
        if (com.rndmodgames.futtoboru.engine.tactics.TacticEra.modernSheet(season, country)) {
            return com.rndmodgames.futtoboru.engine.tactics.TacticEra.committeeShapes(season, country).contains(shape);
        }
        return !shape.modern()
                && com.rndmodgames.futtoboru.engine.tactics.TacticEra.shapePlayed(shape, season, country, false) == shape;
    }

    /**
     * TAC65-04: true when the identity's {@code shape} is still played in {@code season}: always before the modern
     * sheet (the old rule); on it, a 1958-70 shape the gates allow or a W-M holdover (producer Q3), never a 2-3-5.
     */
    static boolean baseKept(TeamShape shape, int season, String country) {
        if (!com.rndmodgames.futtoboru.engine.tactics.TacticEra.modernSheet(season, country)) {
            return true;
        }
        return (shape.modern() || shape == TeamShape.W_M)
                && com.rndmodgames.futtoboru.engine.tactics.TacticEra.shapePlayed(shape, season, country, false) == shape;
    }

    /** @return the club's identity tactic, or null when it has none */
    public static Tactic identity(Club club) {
        return club == null ? null : TacticLibrary.find(club, club.getIdentityTacticId());
    }

    /** The library id of the identity played in {@code shape}. */
    static String variantId(TeamShape shape, Tactic identity) {
        return shape == identity.getShape() ? IDENTITY_ID : IDENTITY_ID + "-" + shape.label();
    }

    private static Tactic variant(Tactic identity, TeamShape shape) {
        Tactic v = identity.copy();
        v.setShape(shape);
        v.setId(variantId(shape, identity));
        return v;
    }

    // ------------------------------------------------------------------------------------------------ choice

    /**
     * The choice of an AI club for {@code match}: null when it has no identity (the caller falls back to
     * {@link TeamSelector#bestSheet}). Pure: nothing is changed ({@link #commit} at kick-off).
     */
    public static Choice choose(SaveGame game, Match match, Club club, List<Player> fit, Map<Long, Double> form,
            RandomSource rng) {
        LocalDateTime when = match != null && match.getMatchDateTime() != null ? match.getMatchDateTime()
                : game != null ? game.getGameDate() : null;
        Club opponent = null;
        Boolean home = null;
        if (match != null && club.getId() != null) {
            boolean atHome = club.getId().equals(match.getHomeClubId());
            // TAC66AI-02: the venue (a neutral ground counts as neither)
            home = match.getVenue() != null ? null : atHome;
            if (game != null) {
                Long other = atHome ? match.getAwayClubId() : match.getHomeClubId();
                opponent = other != null ? game.getClubById(other) : null;
            }
        }
        return choose(game, club, opponent, home, when, fit, form, rng);
    }

    /** As {@link #choose(SaveGame, Match, Club, List, Map, RandomSource)} with the opponent and date given. */
    public static Choice choose(SaveGame game, Club club, Club opponent, LocalDateTime when, List<Player> fit,
            Map<Long, Double> form, RandomSource rng) {
        return choose(game, club, opponent, null, when, fit, form, rng);
    }

    /**
     * As {@link #choose(SaveGame, Club, Club, LocalDateTime, List, Map, RandomSource)} with the venue: {@code home}
     * true at home, false away, null unknown or neutral (TAC66AI-02).
     */
    public static Choice choose(SaveGame game, Club club, Club opponent, Boolean home, LocalDateTime when,
            List<Player> fit, Map<Long, Double> form, RandomSource rng) {
        Tactic identity = identity(club);
        if (identity == null) {
            return null;
        }
        int season = when != null ? TacticContext.seasonOf(when) : 1888;
        Map<Long, Player> squad = byId(fit);
        Tactic base = identity.copy();
        String newPassing = adaptation(game, club, base, when, fit, squad, season);
        if (newPassing != null) {
            base.setStep(Tactic.PASSING, newPassing);
        }
        // CAL-DRIFT (D31): the 1880s dribbling game (backers-up, chasers, little passing) is no AI club's game on the
        // modern sheet; an identity that carries it (bestStyle's pick for a squad of dribblers, older saves) plays the
        // default passing game there (1965 ECS sides on it scored ~0.6 goals a game fewer)
        if (Tactic.DRIBBLING_STEP.equals(base.getStep(Tactic.PASSING))
                && com.rndmodgames.futtoboru.engine.tactics.TacticEra.modernSheet(season, countryOf(club))) {
            base.setStep(Tactic.PASSING, null);
        }
        // the shape for the men available
        boolean shortSide = fit.size() < TeamShape.SLOTS;
        double margin = shortSide ? TeamSelector.USUAL_SHAPE_MARGIN : RESHAPE_MARGIN;
        String country = countryOf(club);
        // TAC66-16: a sourced side's printed shape (dated, modern sheet only) is its base shape while the era plays it
        AiLeanings.Identity modernIdentity = AiModern.identity(club, when, season, country);
        if (modernIdentity != null && modernIdentity.shape() != null
                && reshapeCandidate(modernIdentity.shape(), season, country)) {
            base.setShape(modernIdentity.shape());
        }
        // TAC65-04: the identity's shape is kept only while the era plays it (a 2-3-5 identity on a 1965 sheet
        // reshapes into the era's shapes; a W-M identity is a holdover and stays)
        boolean keepBase = baseKept(base.getShape(), season, country);
        TeamSheet best = null;
        TeamShape bestShape = keepBase ? base.getShape()
                : com.rndmodgames.futtoboru.engine.tactics.TacticEra.usualShape(season, country);
        double bestOverall = -1;
        // GP-05a: a shape with a clearly losing record is dropped while another is on offer (placeholder, D30);
        // FIX-SCOT88 (D31): when every shape of the day is losing (one era shape, a 1889 side that loses) none is
        // dropped, else no shape was picked and the side took the field with no men
        List<TeamShape> offered = new ArrayList<>();
        Map<TeamShape, TeamSheet> sheets = new java.util.EnumMap<>(TeamShape.class);
        Map<TeamShape, Double> strengths = new java.util.EnumMap<>(TeamShape.class);
        List<TeamShape> notLosing = new ArrayList<>();
        for (TeamShape shape : TeamShape.values()) {
            if (!(keepBase && shape == base.getShape()) && !reshapeCandidate(shape, season, country)) {
                continue; // ERA-25 / TAC65-04: not a shape of the day for a committee
            }
            offered.add(shape);
            if (!com.rndmodgames.futtoboru.engine.report.ShapeRecords.losing(game, club, shape)) {
                notLosing.add(shape);
            }
        }
        for (TeamShape shape : notLosing.isEmpty() ? offered : notLosing) {
            TeamSheet sheet = TeamSelector.pick(club.getId(), shape, base.legacyStyle(), fit, form);
            double overall = TeamStrength.of(sheet, squad).overall();
            sheets.put(shape, sheet);
            strengths.put(shape, overall);
            if (keepBase && shape == base.getShape()) {
                overall *= 1 + margin;
            }
            if (overall > bestOverall + 1e-9) {
                best = sheet;
                bestShape = shape;
                bestOverall = overall;
            }
        }
        // TAC66AI-02: the situational reshape by the opponent, the venue and the form (modern sheet only)
        if (best != null && !shortSide) {
            TeamShape situational = situationalShape(game, club, opponent, home, when, bestShape, strengths, season,
                    country, AiModern.traitOf(club, modernIdentity), rng);
            if (situational != bestShape) {
                bestShape = situational;
                best = sheets.get(situational);
            }
        }
        Tactic played = base.copy();
        played.setShape(bestShape);
        played.setId(variantId(bestShape, identity));
        // TAC66-16: the sourced identity's steps first, then the manager trait's leanings (modern sheet only)
        modernIdentity = AiModern.settings(club, played, when, season, country);
        if (shortSide && played.getStep("backs") == null) {
            played.setStep("backs", "stayHome");
        }
        // a counter to the opponent's usual way, when the side has the sense for it
        String counter = null;
        Tactic usual = usualTactic(game, club, opponent, when);
        if (usual != null && best != null) {
            if (senseAllows(best, squad, rng)) {
                counter = counter(played, usual, season, TacticCatalogue.loadDefault());
            }
        }
        if (best == null) {
            best = new TeamSheet(club.getId(), bestShape, played.legacyStyle());
        }
        AiModern.roles(club, played, best, squad, season, country, modernIdentity); // TAC66-16: a role only where a man's skills fit
        AiModern.setPieces(club, played, best, squad, season, country, modernIdentity); // TAC66-27: planned corners and the corner set-up
        best.applyTactic(played);
        best.setClubId(club.getId());
        AiModern.marker(game, club, opponent, modernIdentity, best, squad, season, country); // TAC66-16
        AiModern.book(club, played, best, season, country, modernIdentity); // TAC66-17: the captain's book, chasing and holding steps
        return new Choice(best, played.getId(), newPassing, counter);
    }

    // ------------------------------------------------------------------------------------ situational reshape

    /**
     * TAC66AI-02: the shape an AI side plays for this match's situation, from the shapes on offer ({@code strengths},
     * each shape's eleven): on the modern sheet only, a side whose caution ({@link #caution}) passes the data's
     * threshold moves one shape more defensive (fewer forwards, more backs: a cautious manager away at a stronger side
     * drops a forward, or plays a sweeper where the era offers one), one below minus it one more attacking, with a
     * seeded chance ({@code fork("tactic:reshape")}; no source: only a sure case); never into a shape whose eleven is
     * more than {@code maxCost} weaker. @return {@code current} when nothing moves it
     */
    static TeamShape situationalShape(SaveGame game, Club club, Club opponent, Boolean home, LocalDateTime when,
            TeamShape current, Map<TeamShape, Double> strengths, int season, String country, String trait,
            RandomSource rng) {
        AiLeanings.Reshape r = AiLeanings.loadDefault().reshape();
        Double ours = strengths.get(current);
        if (r == null || ours == null || ours <= 0 || strengths.size() < 2
                || !com.rndmodgames.futtoboru.engine.tactics.TacticEra.modernSheet(season, country)) {
            return current;
        }
        double c = caution(r, ours, opponentStrength(game, club, opponent, when), home, formShare(club, when), trait);
        double over = Math.abs(c) - r.threshold();
        if (over <= 0) {
            return current;
        }
        double p = Math.min(1, over / r.span());
        boolean go = rng == null ? p >= 0.5 : rng.fork("tactic:reshape").nextDouble() < p;
        if (!go) {
            return current;
        }
        int now = defensiveness(current);
        double floor = maxOf(strengths) * (1 - r.maxCost());
        TeamShape target = current;
        int bestGap = Integer.MAX_VALUE;
        double bestStrength = -1;
        for (Map.Entry<TeamShape, Double> e : strengths.entrySet()) {
            int d = defensiveness(e.getKey());
            int gap = c > 0 ? d - now : now - d;
            if (gap <= 0 || e.getValue() < floor - 1e-9) {
                continue;
            }
            if (gap < bestGap || gap == bestGap && e.getValue() > bestStrength + 1e-9) {
                bestGap = gap;
                bestStrength = e.getValue();
                target = e.getKey();
            }
        }
        return target;
    }

    /**
     * TAC66AI-02: an AI side's caution for a match (above 0 careful, below 0 bold): the opponent's eleven over ours,
     * the venue (null: neither), the side's recent points share (null: no run yet) and the manager trait's bias.
     */
    static double caution(AiLeanings.Reshape r, double ours, double theirs, Boolean home, Double formShare,
            String trait) {
        double c = theirs > 0 && ours > 0 ? r.strength() * (theirs / ours - 1) / r.strengthScale() : 0;
        if (home != null) {
            c += home ? -r.away() : r.away();
        }
        if (formShare != null) {
            c += r.form() * (0.5 - formShare) * 2;
        }
        return c + r.bias(trait);
    }

    /** Backs (the sweeper among them) less forwards: how defensive a shape is (4-2-4: 0, 4-4-2: 2, 1-4-3-2: 3). */
    static int defensiveness(TeamShape shape) {
        int d = 0;
        for (int slot = 1; slot < TeamShape.SLOTS; slot++) {
            com.rndmodgames.futtoboru.data.Position.Line line = shape.slot(slot).getLine();
            d += line == com.rndmodgames.futtoboru.data.Position.Line.BACK ? 1
                    : line == com.rndmodgames.futtoboru.data.Position.Line.FORWARD ? -1 : 0;
        }
        return d;
    }

    /** The opponent's eleven as it usually lines up (its identity's shape, else the era's usual), 0 when unknown, as
     * {@code club} reads it (AI-DOUBT: through the player's doubt; exact for its own club). */
    static double opponentStrength(SaveGame game, Club club, Club opponent, LocalDateTime when) {
        if (opponent == null) {
            return 0;
        }
        List<Player> fit = RivalView.available(game, club, opponent, when); // AI-DOUBT-B: what is public
        if (fit.isEmpty()) {
            return 0;
        }
        Tactic t = identity(opponent);
        int season = when != null ? TacticContext.seasonOf(when) : 1888;
        TeamShape shape = t != null && t.getShape() != null ? t.getShape()
                : com.rndmodgames.futtoboru.engine.tactics.TacticEra.usualShape(season, countryOf(opponent));
        com.rndmodgames.futtoboru.data.ClubStyle style = t != null ? t.legacyStyle()
                : com.rndmodgames.futtoboru.data.ClubStyle.COMBINATION;
        TeamSheet sheet = TeamSelector.pick(opponent.getId(), shape, style, fit, null);
        // AI-DOUBT (D31): a rival's eleven is read through the doubt the player's screens give, not at its true value
        return com.rndmodgames.futtoboru.engine.recruitment.RivalDoubt.strength(game, club, opponent, "eleven",
                TeamStrength.of(sheet, byId(fit)).overall());
    }

    /** The side's points share (a win 1, a draw a half) of its last {@link #RUN} League and cup matches; null: fewer than 3. */
    static Double formShare(Club club, LocalDateTime when) {
        List<Match> played = competitive(club, when);
        if (played.size() < 3) {
            return null;
        }
        List<Match> last = played.subList(Math.max(0, played.size() - RUN), played.size());
        double pts = 0;
        for (Match m : last) {
            boolean home = club.getId().equals(m.getHomeClubId());
            int us = home ? m.getHomeGoals() : m.getAwayGoals();
            int them = home ? m.getAwayGoals() : m.getHomeGoals();
            pts += us > them ? 1 : us == them ? 0.5 : 0;
        }
        return pts / last.size();
    }

    private static double maxOf(Map<TeamShape, Double> strengths) {
        double m = 0;
        for (double v : strengths.values()) {
            m = Math.max(m, v);
        }
        return m;
    }

    /**
     * Kick-off: the choice becomes the club's: the variant played is put in force, and an adapted passing game
     * replaces the old one in the identity and its variants (dated, for the papers).
     */
    public static void commit(Club club, Choice choice, LocalDateTime when) {
        if (club == null || choice == null) {
            return;
        }
        Tactic identity = identity(club);
        if (identity == null) {
            return;
        }
        if (choice.newPassing() != null) {
            String old = passingOf(identity);
            for (Tactic t : club.getTactics()) {
                if (t.getId() != null && t.getId().startsWith(IDENTITY_ID)) {
                    t.setStep(Tactic.PASSING, choice.newPassing());
                }
            }
            club.setIdentityChanged(when);
            club.setIdentityGivenUp(old);
        }
        if (TacticLibrary.find(club, choice.libraryId()) != null) {
            club.setActiveTacticId(choice.libraryId());
        }
    }

    // ---------------------------------------------------------------------------------------------- counters

    /**
     * The opponent's usual tactic as {@code club} can know it (AI-DOUBT-B, D31): once a man of the club has watched the
     * opponent (the player's own trip, {@link RivalView#scouted}) the exact one, as {@link #usualTactic(SaveGame, Club)};
     * else only what the papers print of past matches (the shape and passing game of the system its ledger shows most
     * played this season, at least {@link TacticLedger#MIN_JUDGED} matches), else the opponent's identity shape, else
     * the era's usual shape. Never the steps and notes of a tactic in force.
     */
    static Tactic usualTactic(SaveGame game, Club club, Club opponent, LocalDateTime when) {
        if (opponent == null) {
            return null;
        }
        if (club == null || RivalView.scouted(game, club, opponent, when)
                || club.getId() != null && club.getId().equals(opponent.getId())) {
            return usualTactic(game, opponent);
        }
        if (game != null) {
            Tactic top = ledgerSystem(game, opponent);
            if (top != null) {
                return top;
            }
        }
        Tactic id = identity(opponent);
        if (id != null && id.getShape() != null) {
            Tactic t = new Tactic("usual", null, id.getShape(), null);
            if (id.getStep(Tactic.PASSING) != null) {
                t.setStep(Tactic.PASSING, id.getStep(Tactic.PASSING));
            }
            return t;
        }
        int season = when != null ? TacticContext.seasonOf(when)
                : game != null && game.getGameDate() != null ? TacticContext.seasonOf(game.getGameDate()) : 1888;
        return new Tactic("usual", null, com.rndmodgames.futtoboru.engine.tactics.TacticEra.usualShape(season,
                countryOf(opponent)), null);
    }

    /** the shape and passing game of the opponent's most played system this season (public past matches), or null */
    private static Tactic ledgerSystem(SaveGame game, Club opponent) {
        List<TacticLedger.Row> rows = TacticLedger.rows(game, opponent);
        TacticLedger.Row top = null;
        int season = rows.isEmpty() ? 0 : rows.get(0).season();
        for (TacticLedger.Row r : rows) {
            if (r.season() == season && (top == null || r.matches() > top.matches())) {
                top = r;
            }
        }
        if (top == null || top.matches() < TacticLedger.MIN_JUDGED) {
            return null;
        }
        Tactic t = new Tactic("usual", null, TeamShape.fromLabel(top.shape()), null);
        t.setStep(Tactic.PASSING, top.passing());
        return t;
    }

    /**
     * The opponent's usual tactic, exact: the one its ledger shows most played this season (at least
     * {@link TacticLedger#MIN_JUDGED} matches), else its tactic in force; null when nothing is known.
     */
    static Tactic usualTactic(SaveGame game, Club opponent) {
        if (opponent == null) {
            return null;
        }
        if (game != null) {
            List<TacticLedger.Row> rows = TacticLedger.rows(game, opponent);
            TacticLedger.Row top = null;
            int season = rows.isEmpty() ? 0 : rows.get(0).season();
            for (TacticLedger.Row r : rows) {
                if (r.season() == season && (top == null || r.matches() > top.matches())) {
                    top = r;
                }
            }
            if (top != null && top.matches() >= TacticLedger.MIN_JUDGED) {
                Tactic kept = TacticLibrary.find(opponent, top.tacticId());
                if (kept != null && TacticLedger.hash(kept).equals(top.hash())) {
                    return kept;
                }
                TeamShape shape = TeamShape.fromLabel(top.shape());
                Tactic t = new Tactic("usual", null, shape, null);
                t.setStep(Tactic.PASSING, top.passing());
                return t;
            }
        }
        return Familiarity.inForce(opponent);
    }

    /**
     * The one counter step that does the most for {@code mine} against {@code theirs} (the counters it earns, less
     * those it gives them), in a setting {@code mine} leaves at the default, other than shape and passing game, and
     * allowed in the season. It is set on {@code mine}. @return the counter's step ref, or null when none helps
     */
    static String counter(Tactic mine, Tactic theirs, int season, TacticCatalogue catalogue) {
        TacticContext ctx = TacticContext.neutral(season);
        TacticEffect them = TacticCompiler.compile(theirs, ctx, catalogue);
        double now = net(TacticCompiler.compile(mine, ctx, catalogue), them);
        String bestRef = null;
        double bestNet = now;
        for (TacticCatalogue.Counter c : catalogue.counters()) {
            TacticCatalogue.Step step = catalogue.step(c.side());
            if (step == null || TacticCatalogue.SHAPE.equals(step.setting()) || Tactic.PASSING.equals(step.setting())
                    || mine.getStep(step.setting()) != null || !step.allowedIn(season)
                    || step.id().equals(catalogue.setting(step.setting()).defaultId())) {
                continue;
            }
            Tactic trial = mine.copy();
            trial.setStep(step.setting(), step.id());
            double n = net(TacticCompiler.compile(trial, ctx, catalogue), them);
            if (n > bestNet + 1e-9) {
                bestNet = n;
                bestRef = step.ref();
            }
        }
        if (bestRef != null) {
            TacticCatalogue.Step step = catalogue.step(bestRef);
            mine.setStep(step.setting(), step.id());
        }
        return bestRef;
    }

    /** What the counter table does for {@code mine} over what it does for them (attack x defence, both ways). */
    private static double net(TacticEffect mine, TacticEffect theirs) {
        TacticCatalogue.Factors us = mine.against(theirs);
        TacticCatalogue.Factors them = theirs.against(mine);
        return us.attack() * us.defence() / (them.attack() * them.defence());
    }

    /**
     * The side's football sense, 0..1: the captain's football IQ and leadership and the strength of the eleven
     * (the secretary of 1888 leaves the reading of the other side to the captain).
     */
    static double sense(TeamSheet sheet, Map<Long, Player> squad) {
        Player captain = sheet.getCaptainId() != null ? squad.get(sheet.getCaptainId()) : null;
        double iq = captain != null ? unit(TeamRatings.v(captain.getFootballIq())) : 0.4;
        double lead = captain != null ? unit(TeamRatings.v(captain.getLeadership())) : 0.4;
        double strength = Math.max(0, Math.min(1, (TeamStrength.of(sheet, squad).overall() - 6) / 12));
        return 0.45 * iq + 0.35 * lead + 0.2 * strength;
    }

    /** The chance a side of this sense reads the other side and counters it. */
    static double counterChance(double sense) {
        return Math.max(0, Math.min(1, (sense - SENSE_FLOOR) / SENSE_SPAN));
    }

    private static boolean senseAllows(TeamSheet sheet, Map<Long, Player> squad, RandomSource rng) {
        double p = counterChance(sense(sheet, squad));
        if (p <= 0) {
            return false;
        }
        if (rng == null) {
            return p >= 0.5;
        }
        return rng.fork("tactic:counter").nextDouble() < p;
    }

    private static double unit(double attribute) {
        return Math.max(0, Math.min(1, (attribute - 3) / 20));
    }

    // ------------------------------------------------------------------------------------------- adaptation

    /**
     * The passing game the club turns to after a poor run, or null to keep its own: at most {@link #RUN_MAX_WINS}
     * wins in its last {@link #RUN} League and cup matches, below the middle of its League table (a club in no
     * League: the run alone), and at least {@link #HOLD_MATCHES} such matches since its last change. The new game is
     * the one that suits the eleven best after the present one (era-allowed).
     */
    static String adaptation(SaveGame game, Club club, Tactic identity, LocalDateTime when, List<Player> fit,
            Map<Long, Player> squad, int season) {
        List<Match> played = competitive(club, when);
        if (played.size() < RUN) {
            return null;
        }
        if (club.getIdentityChanged() != null) {
            int since = 0;
            for (Match m : played) {
                if (m.getMatchDateTime().isAfter(club.getIdentityChanged())) {
                    since++;
                }
            }
            if (since < HOLD_MATCHES) {
                return null;
            }
        }
        int wins = 0;
        for (Match m : played.subList(played.size() - RUN, played.size())) {
            if (won(club, m)) {
                wins++;
            }
        }
        if (wins > RUN_MAX_WINS || !belowMidTable(game, club)) {
            return null;
        }
        String current = passingOf(identity);
        TeamSheet eleven = TeamSelector.pick(club.getId(), identity.getShape(), identity.legacyStyle(), fit, null);
        TacticCatalogue.Setting passing = TacticCatalogue.loadDefault().setting(Tactic.PASSING);
        String best = null;
        double bestFit = -1;
        for (TacticCatalogue.Step step : passing.steps()) {
            if (step.id().equals(current) || !step.allowedIn(season) || Tactic.DRIBBLING_STEP.equals(step.id())
                    && com.rndmodgames.futtoboru.engine.tactics.TacticEra.modernSheet(season, countryOf(club))) {
                continue;
            }
            double f = passingFit(step.id(), eleven, squad);
            if (f > bestFit + 1e-9) {
                bestFit = f;
                best = step.id();
            }
        }
        return best;
    }

    /** placeholder (D30): how well the eleven's outfield men suit a passing game (mean of what it asks, 3..23). */
    static double passingFit(String passing, TeamSheet sheet, Map<Long, Player> squad) {
        double sum = 0;
        int n = 0;
        for (int s = 1; s < TeamShape.SLOTS; s++) {
            Player p = sheet.getPlayerId(s) != null ? squad.get(sheet.getPlayerId(s)) : null;
            if (p == null) {
                continue;
            }
            n++;
            sum += switch (passing) {
                case "dribbling" -> avg(p.getDribbling(), p.getDexterity(), p.getTrickShots());
                case "longRushes" -> avg(p.getKicking(), p.getSpeed(), p.getStrength());
                case "longShort" -> avg(p.getPassing(), p.getKicking(), p.getTeamwork());
                default -> avg(p.getPassing(), p.getTeamwork(), p.getOneTwos());
            };
        }
        return n == 0 ? 0 : sum / n;
    }

    private static double avg(Float... values) {
        double s = 0;
        for (Float f : values) {
            s += TeamRatings.v(f);
        }
        return s / values.length;
    }

    /** The club's played League and cup matches before {@code when}, oldest first. */
    static List<Match> competitive(Club club, LocalDateTime when) {
        List<Match> out = new ArrayList<>();
        if (club.getPlayedMatches() == null) {
            return out;
        }
        for (Match m : club.getPlayedMatches()) {
            if (m != null && m.getMatchDateTime() != null && m.getHomeGoals() != null && m.getAwayGoals() != null
                    && m.getMatchType() != null
                    && (m.getMatchType() == Match.LEAGUE_MATCH || m.getMatchType() == Match.CUP_MATCH)
                    && (when == null || m.getMatchDateTime().isBefore(when))) {
                out.add(m);
            }
        }
        out.sort(Comparator.comparing(Match::getMatchDateTime).thenComparing(m -> m.getId() != null ? m.getId() : 0L));
        return out;
    }

    private static boolean won(Club club, Match m) {
        boolean home = club.getId().equals(m.getHomeClubId());
        int us = home ? m.getHomeGoals() : m.getAwayGoals();
        int them = home ? m.getAwayGoals() : m.getHomeGoals();
        return us > them;
    }

    /** True in the bottom half of its League table, or when it is in no League. */
    static boolean belowMidTable(SaveGame game, Club club) {
        if (game == null || game.getMainAuthority() == null || game.getMainAuthority().getLeagues() == null) {
            return true;
        }
        for (League league : com.rndmodgames.futtoboru.engine.season.Leagues.all(game)) {
            if (league == null || league.getLeagueClubs() == null || !league.getLeagueClubs().contains(club)) {
                continue;
            }
            List<Club> table = new LeagueStandingsManager().calculateStandings(league);
            int place = table.indexOf(club);
            return place >= 0 && place >= (table.size() + 1) / 2;
        }
        return true;
    }

    /** The passing step a tactic plays (the catalogue default when none is chosen). */
    static String passingOf(Tactic t) {
        String step = t.getStep(Tactic.PASSING);
        return step != null ? step : TacticCatalogue.loadDefault().setting(Tactic.PASSING).defaultId();
    }

    private static Map<Long, Player> byId(List<Player> men) {
        Map<Long, Player> out = new HashMap<>();
        for (Player p : men) {
            if (p != null && p.getId() != null) {
                out.put(p.getId(), p);
            }
        }
        return out;
    }
}
