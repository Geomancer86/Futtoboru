package com.rndmodgames.futtoboru.engine.team;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.data.BookTrigger;
import com.rndmodgames.futtoboru.data.CaptainsBook;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.SetPieceTakers;
import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.club.BoardTraits;
import com.rndmodgames.futtoboru.engine.contracts.ContractTerms;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.ClubJudges;
import com.rndmodgames.futtoboru.engine.tactics.AiLeanings;
import com.rndmodgames.futtoboru.engine.tactics.RoleCatalogue;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue;
import com.rndmodgames.futtoboru.engine.tactics.TacticEra;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * TAC66-16 (D84 Q-6, TACTICS_MODERN.md 3c): how an AI club picks the modern instructions, by <b>identity first, then
 * manager trait</b>. Only on the modern sheet ({@link TacticEra#modernSheet}); on any other season every method does
 * nothing, so 1888-1964 AI sheets are untouched. No year or country in this class: the gates are those of the
 * catalogue and the roles ({@link TacticEra}) and the dated rows of {@code tactics/modern_identities.json}.
 * <ol>
 *   <li>The club's sourced identity of the day ({@link AiLeanings#identity}): its shape (when printed) and steps.</li>
 *   <li>The manager trait's leanings ({@code tactics/leanings.json}), only for settings the identity left alone, one
 *       seeded draw per club, season and setting (the same answer in the preview and at kick-off).</li>
 *   <li>Roles from skills: a man gets a role only where his skills reach the rule's minimum and his place fits.</li>
 *   <li>A named marker on the opponent's danger man, when the identity or the trait says so and he rates clearly
 *       above the rest (as the club's own judges see him).</li>
 * </ol>
 * All numbers are placeholders (D30).
 */
public final class AiModern {

    /** the root of every draw here (a fixed number: a pick depends on club, season and setting only) */
    static final long SEED = 0x7AC6616L;

    private AiModern() {
    }

    /** TAC66-21: the manager trait of the day: the identity's (its manager of those years), else the club's own. */
    static String traitOf(Club club, AiLeanings.Identity identity) {
        return identity != null && identity.trait() != null ? identity.trait() : BoardTraits.managerOf(club);
    }

    /** The club's sourced identity on {@code when}, or null (also null off the modern sheet). */
    static AiLeanings.Identity identity(Club club, LocalDateTime when, int season, String country) {
        if (club == null || when == null || !TacticEra.modernSheet(season, country)) {
            return null;
        }
        return AiLeanings.loadDefault().identity(club.getDataId(), when.toLocalDate());
    }

    /**
     * The identity's steps, then the trait's leanings, set on {@code played}. @return the identity of the day (or null)
     * for the later steps
     */
    static AiLeanings.Identity settings(Club club, Tactic played, LocalDateTime when, int season, String country) {
        AiLeanings.Identity identity = identity(club, when, season, country);
        if (!TacticEra.modernSheet(season, country)) {
            return null;
        }
        TacticCatalogue catalogue = TacticCatalogue.loadDefault();
        List<String> fixed = new ArrayList<>();
        if (identity != null) {
            for (Map.Entry<String, String> s : identity.settings().entrySet()) {
                TacticCatalogue.Setting setting = catalogue.setting(s.getKey());
                TacticCatalogue.Step step = setting != null ? setting.step(s.getValue()) : null;
                if (step == null || !step.allowedIn(season, country)) {
                    continue; // a step the season or country has not opened is left out
                }
                fixed.add(s.getKey());
                if (!setting.defaultId().equals(step.id())) {
                    played.setStep(s.getKey(), step.id());
                }
            }
        }
        AiLeanings.TraitLean lean = AiLeanings.loadDefault().trait(traitOf(club, identity));
        if (lean != null) {
            for (AiLeanings.Lean l : lean.settings()) {
                TacticCatalogue.Setting setting = catalogue.setting(l.setting());
                TacticCatalogue.Step step = setting != null ? setting.step(l.step()) : null;
                if (step == null || !step.allowedIn(season, country) || fixed.contains(l.setting())
                        || played.getStep(l.setting()) != null) {
                    continue;
                }
                if (draw(club, season, "lean:" + l.setting()) < l.weight()) {
                    played.setStep(l.setting(), step.id());
                }
            }
        }
        return identity;
    }

    /**
     * Roles from skills: for each rule of {@code leanings.json}, the man (of the sheet's outfield slots, no role yet)
     * whose skills fit best, if they reach the minimum, takes the role; one man per role. A role the era has not
     * opened, or no slot of its places, is skipped.
     */
    static void roles(Tactic played, TeamSheet sheet, Map<Long, Player> squad, int season, String country,
            AiLeanings.Identity identity) {
        roles(null, played, sheet, squad, season, country, identity);
    }

    /**
     * As {@link #roles(Tactic, TeamSheet, Map, int, String, AiLeanings.Identity)} for {@code club}: TAC66AI-03, a rule
     * that names the manager traits asking for its role holds the club's man to {@link AiLeanings.RoleRule#minFor} of
     * the club's trait (a manager who does not ask for a ball-winner names one only in a man who plainly is one).
     */
    static void roles(Club club, Tactic played, TeamSheet sheet, Map<Long, Player> squad, int season, String country,
            AiLeanings.Identity identity) {
        if (!TacticEra.modernSheet(season, country)) {
            return;
        }
        String trait = club != null ? traitOf(club, identity) : identity != null ? identity.trait() : null;
        RoleCatalogue roles = RoleCatalogue.loadDefault();
        TeamShape shape = played.getShape();
        List<AiLeanings.RoleRule> rules = new ArrayList<>();
        // TAC66-21: the roles a sourced side is known for come first, whoever fits best (no skill minimum)
        for (String id : identity == null ? List.<String>of() : identity.roles()) {
            AiLeanings.RoleRule own = AiLeanings.loadDefault().roleRules().stream().filter(r -> r.role().equals(id))
                    .findFirst().orElse(null);
            rules.add(new AiLeanings.RoleRule(id, own != null ? own.skills() : List.of("footballIq", "passing"), 0));
        }
        rules.addAll(AiLeanings.loadDefault().roleRules());
        java.util.Set<String> given = new java.util.HashSet<>();
        for (AiLeanings.RoleRule rule : rules) {
            if (!given.add(rule.role())) {
                continue; // one rule per role: the identity's came first
            }
            RoleCatalogue.Role role = roles.role(rule.role());
            if (role == null || !role.allowedIn(season, country)) {
                continue;
            }
            int bestSlot = -1;
            double best = -1;
            for (int slot = 1; slot < TeamShape.SLOTS; slot++) {
                Long id = sheet.getPlayerId(slot);
                Player p = id != null ? squad.get(id) : null;
                if (p == null || played.getRole(slot) != null || !role.fits(shape.slot(slot))) {
                    continue;
                }
                double score = skill(p, rule.skills());
                if (score >= rule.minFor(trait) && score > best + 1e-9) {
                    best = score;
                    bestSlot = slot;
                }
            }
            if (bestSlot > 0) {
                played.setRole(bestSlot, role.id());
            }
        }
    }

    /** The mean of the named attributes (3-23; a missing one counts as the sheet's default). */
    public static double skill(Player p, List<String> skills) {
        double sum = 0;
        for (String s : skills) {
            sum += TeamRatings.v(attribute(p, s));
        }
        return skills.isEmpty() ? 0 : sum / skills.size();
    }

    private static Float attribute(Player p, String name) {
        return switch (name) {
            case "passing" -> p.getPassing();
            case "footballIq" -> p.getFootballIq();
            case "heading" -> p.getHeading();
            case "strength" -> p.getStrength();
            case "tackling" -> p.getTackling();
            case "stamina" -> p.getStamina();
            case "marking" -> p.getMarking();
            case "speed" -> p.getSpeed();
            case "dribbling" -> p.getDribbling();
            case "jumping" -> p.getJumping(); // TAC66-27
            case "longShots" -> p.getLongShots(); // TAC66-27
            case "cornerKicks" -> p.getCornerKicks(); // TAC66AI-04
            case "freeKicks" -> p.getFreeKicks(); // TAC66AI-04
            case "throwIns" -> p.getThrowIns(); // TAC66AI-04
            default -> null;
        };
    }

    /**
     * A named marker on the opponent's danger man, set on {@code sheet} (the sheet's other named men are kept): when
     * the identity says so, or the trait's chance is drawn, and the man rates {@code clearMargin} above the next
     * outfielder of the other side; the marker is our best back or half-back at marking and tackling. @return true
     * when one was named
     */
    static boolean marker(SaveGame game, Club club, Club opponent, AiLeanings.Identity identity, TeamSheet sheet,
            Map<Long, Player> squad, int season, String country) {
        if (opponent == null || sheet == null || !TacticEra.modernSheet(season, country)) {
            return false;
        }
        boolean want = identity != null && identity.markDanger();
        AiLeanings.TraitLean lean = AiLeanings.loadDefault().trait(traitOf(club, identity));
        if (!want && lean != null && lean.markDanger() > 0) {
            want = draw(club, season, "mark") < lean.markDanger();
        }
        if (!want) {
            return false;
        }
        Player danger = dangerMan(game, club, opponent);
        if (danger == null) {
            return false;
        }
        Long markerId = null;
        double best = -1;
        for (int slot = 1; slot < TeamShape.SLOTS; slot++) {
            Long id = sheet.getPlayerId(slot);
            Player p = id != null ? squad.get(id) : null;
            Position.Line line = p != null ? sheet.getShape().slot(slot).getLine() : null;
            if (line != Position.Line.BACK && line != Position.Line.HALF) {
                continue;
            }
            double score = skill(p, List.of("marking", "tackling"));
            if (score > best + 1e-9) {
                best = score;
                markerId = id;
            }
        }
        if (markerId == null) {
            return false;
        }
        SetPieceTakers named = sheet.getSetPieceTakers() != null ? sheet.getSetPieceTakers().copy()
                : new SetPieceTakers();
        named.setMarker(markerId, danger.getId());
        sheet.setSetPieceTakers(named);
        return true;
    }

    /**
     * TAC66-17 (TACTICS_MODERN.md 3c): the captain's book an AI club writes from its manager trait: when behind from
     * minute {@code chasing.from} the chasing steps, when ahead from {@code holding.from} the holding steps
     * ({@code tactics/leanings.json} {@code book}), each a STEP trigger the engines carry out through the captain
     * (instant result: at the interval; ECS: the STEP order of TAC66-14). A step the club already plays, or the era
     * and country have not opened, is left out. Modern sheet only; a sheet with a book of its own is left alone.
     * @return true when a book was written
     */
    static boolean book(Club club, Tactic played, TeamSheet sheet, int season, String country,
            AiLeanings.Identity identity) {
        if (sheet == null || played == null || !TacticEra.modernSheet(season, country) || sheet.hasCaptainsBook()
                && !sheet.getCaptainsBook().isEmpty()) {
            return false;
        }
        AiLeanings.BookLean lean = AiLeanings.loadDefault().book(traitOf(club, identity));
        if (lean == null) {
            return false;
        }
        TacticCatalogue catalogue = TacticCatalogue.loadDefault();
        CaptainsBook book = new CaptainsBook();
        addSteps(book, lean.chasing(), BookTrigger.When.BEHIND_AFTER, catalogue, played, season, country);
        addSteps(book, lean.holding(), BookTrigger.When.AHEAD_AFTER, catalogue, played, season, country);
        // TAC66AI-09: a man off or a passenger with no substitute left: the side tightens (no minute)
        addSteps(book, lean.shortHanded(), BookTrigger.When.MAN_HURT, catalogue, played, season, country);
        if (book.isEmpty()) {
            return false;
        }
        sheet.setCaptainsBook(book);
        return true;
    }

    private static void addSteps(CaptainsBook book, AiLeanings.BookPart part, BookTrigger.When when,
            TacticCatalogue catalogue, Tactic played, int season, String country) {
        for (AiLeanings.Lean l : part == null ? List.<AiLeanings.Lean>of() : part.steps()) {
            TacticCatalogue.Setting setting = catalogue.setting(l.setting());
            TacticCatalogue.Step step = setting != null ? setting.step(l.step()) : null;
            if (step == null || !step.allowedIn(season, country) || l.step().equals(played.getStep(l.setting()))) {
                continue;
            }
            book.add(BookTrigger.step(when, part.from(), l.setting(), l.step()));
        }
    }

    /**
     * The opponent's danger man as {@code club}'s judges see him: its best outfield man, when he rates at least
     * {@code clearMargin} above the next; else null.
     */
    static Player dangerMan(SaveGame game, Club club, Club opponent) {
        ClubJudges judges = game != null ? ClubJudges.of(game, club, RandomSource.seeded(SEED)) : null;
        Player top = null;
        double topValue = -1, second = -1;
        for (Player p : RivalView.available(game, club, opponent, null)) { // AI-DOUBT-B: what is public
            if (p.getId() == null || p.getPosition() == Position.GOALKEEPER) {
                continue;
            }
            // TAC66AI-07: a man the club's own eyes have not seen counts at one flat default there, so no star could ever
            // stand out; the league's reputation of him (his public ability) stands in for the unseen (placeholder, D30)
            double v = judges != null && judges.quality(p).seen() ? judges.ability(p)
                    : com.rndmodgames.futtoboru.engine.recruitment.RivalDoubt.strength(game, club, opponent,
                            "danger:" + p.getId(), ContractTerms.ability(p));
            if (v > topValue) {
                second = topValue;
                topValue = v;
                top = p;
            } else if (v > second) {
                second = v;
            }
        }
        return top != null && second >= 0 && topValue - second >= AiLeanings.loadDefault().clearMargin() ? top : null;
    }

    /** TAC66-27 (placeholder D30): the chance an AI club leaves a set-piece setting to the taker or as usual. */
    static final double SET_PIECE_PLAIN = 0.25;
    /**
     * TAC66-27: the corner routines an AI club weighs and the men's skills each wants of its best man (the catalogue's
     * step ids of {@code corners}): the near-post flick wants a header, the far post a header who jumps, the edge of
     * the box a shot, the short corner a passer who dribbles.
     */
    private static final String[][] CORNER_WANTS = { {"nearPost", "heading"}, {"farPost", "heading", "jumping"},
            {"edge", "longShots"}, {"short", "passing", "dribbling"} };

    /**
     * TAC66-27 (AI parity): the planned set pieces of an AI club on the modern sheet, for the settings the identity and
     * the trait left alone: the corner routine whose man it has (the routine whose wanted skills the best man of the
     * sheet has highest), and the corner set-up (man for man when its outfielders mark better than they head, else
     * zonal); each left plain on a seeded draw (club, season, setting). Steps the season or country has not opened are
     * left out. @return the routine picked, or null
     */
    static String setPieces(Club club, Tactic played, TeamSheet sheet, Map<Long, Player> squad, int season,
            String country, AiLeanings.Identity identity) {
        if (!TacticEra.modernSheet(season, country)) {
            return null;
        }
        TacticCatalogue catalogue = TacticCatalogue.loadDefault();
        List<Player> men = new ArrayList<>();
        for (int slot = 1; slot < TeamShape.SLOTS; slot++) {
            Long id = sheet.getPlayerId(slot);
            Player p = id != null ? squad.get(id) : null;
            if (p != null) {
                men.add(p);
            }
        }
        if (men.isEmpty()) {
            return null;
        }
        String picked = null;
        if (open(catalogue, played, "corners") && draw(club, season, "corners") >= SET_PIECE_PLAIN) {
            picked = cornerRoutine(club, men, identity, season, country, catalogue);
            if (picked != null) {
                played.setStep("corners", picked);
            }
        }
        nameTakers(club, sheet, men, season);
        if (open(catalogue, played, "cornerDefence")
                && draw(club, season, "cornerDefence") >= SET_PIECE_PLAIN) {
            double marking = 0;
            double heading = 0;
            for (Player p : men) {
                marking += skill(p, List.of("marking"));
                heading += skill(p, List.of("heading"));
            }
            String setUp = marking >= heading ? "man" : "zonal";
            TacticCatalogue.Step step = catalogue.setting("cornerDefence").step(setUp);
            if (step != null && step.allowedIn(season, country)) {
                played.setStep("cornerDefence", setUp);
            }
        }
        return picked;
    }

    /** TAC66AI-05 (placeholder D30): how hard a man's edge over his own squad's norm counts in the routine pick. */
    static final double FIT_POWER = 3.0;
    /** TAC66AI-04 (placeholder D30): the share of AI clubs that name a long-throw man. */
    static final double LONG_THROW_CHANCE = 0.15;

    /**
     * TAC66AI-05: the corner routine, a seeded weighted pick. Each routine's weight is the edge of the sheet's best man
     * at its skills over the sheet's own norm for them (so a scale where headers simply rate higher does not make the
     * near post everybody's choice), to a power, times the manager trait's taste and the identity's tags.
     */
    static String cornerRoutine(Club club, List<Player> men, AiLeanings.Identity identity, int season, String country,
            TacticCatalogue catalogue) {
        List<String> names = new ArrayList<>();
        List<Double> weights = new ArrayList<>();
        double total = 0;
        String trait = traitOf(club, identity);
        for (String[] want : CORNER_WANTS) {
            TacticCatalogue.Step step = catalogue.setting("corners").step(want[0]);
            if (step == null || !step.allowedIn(season, country)) {
                continue;
            }
            List<String> skills = List.of(want).subList(1, want.length);
            double top = -1, sum = 0;
            for (Player p : men) {
                double v = skill(p, skills);
                top = Math.max(top, v);
                sum += v;
            }
            double norm = sum / men.size();
            double fit = norm > 0 ? Math.max(0.2, top / norm) : 1;
            double w = Math.pow(fit, FIT_POWER) * cornerTaste(trait, identity, want[0]);
            names.add(want[0]);
            weights.add(w);
            total += w;
        }
        if (names.isEmpty()) {
            return null;
        }
        double at = draw(club, season, "cornerPick") * total;
        for (int i = 0; i < names.size(); i++) {
            at -= weights.get(i);
            if (at < 0) {
                return names.get(i);
            }
        }
        return names.get(names.size() - 1);
    }

    /** TAC66AI-05 (placeholder D30): the trait's and the identity's taste for a routine (1 = none). */
    private static double cornerTaste(String trait, AiLeanings.Identity identity, String routine) {
        double f = 1;
        if ("attacking".equals(trait)) {
            f *= "short".equals(routine) || "edge".equals(routine) ? 1.5 : 1;
        } else if ("cautious".equals(trait)) {
            f *= "nearPost".equals(routine) || "farPost".equals(routine) ? 1.4 : "short".equals(routine) ? 0.6 : 1;
        }
        if (identity != null) {
            boolean attack = identity.tags().contains("attacking") || identity.tags().contains("attack first")
                    || identity.tags().contains("short passing");
            boolean setPiece = identity.tags().contains("set pieces") || identity.tags().contains("direct");
            if (attack && ("short".equals(routine) || "edge".equals(routine))) {
                f *= 1.3;
            }
            if (setPiece && ("nearPost".equals(routine) || "farPost".equals(routine))) {
                f *= 1.5;
            }
        }
        return f;
    }

    /**
     * TAC66AI-04: names the corner and the free-kick takers (the sheet's best by {@code cornerKicks} / {@code freeKicks}),
     * each left to the engine's own pick on a seeded draw (club, season, setting), and for a few clubs a long-throw man
     * (best at throw-ins, then strength). The marker is named later and kept.
     */
    static void nameTakers(Club club, TeamSheet sheet, List<Player> men, int season) {
        SetPieceTakers named = sheet.getSetPieceTakers() != null ? sheet.getSetPieceTakers().copy()
                : new SetPieceTakers();
        if (draw(club, season, "cornerTaker") >= SET_PIECE_PLAIN) {
            named.setCornerTakerId(bestAt(men, List.of("cornerKicks")));
        }
        if (draw(club, season, "freeKickTaker") >= SET_PIECE_PLAIN) {
            named.setFreeKickTakerId(bestAt(men, List.of("freeKicks")));
        }
        if (draw(club, season, "longThrow") < LONG_THROW_CHANCE) {
            named.setLongThrowTakerId(bestAt(men, List.of("throwIns", "strength")));
        }
        if (!named.none()) {
            sheet.setSetPieceTakers(named);
        }
    }

    private static Long bestAt(List<Player> men, List<String> skills) {
        Long id = null;
        double best = -1;
        for (Player p : men) {
            double v = skill(p, skills);
            if (p.getId() != null && v > best + 1e-9) {
                best = v;
                id = p.getId();
            }
        }
        return id;
    }

    /** TAC66-27: the setting exists and nobody has set it yet (each step's own gate is read when it is picked). */
    private static boolean open(TacticCatalogue catalogue, Tactic played, String id) {
        return catalogue.setting(id) != null && played.getStep(id) == null;
    }

    private static double draw(Club club, int season, String what) {
        String key = club.getDataId() != null ? club.getDataId() : String.valueOf(club.getId());
        return RandomSource.seeded(SEED).fork(what + ":" + key + ":" + season).nextDouble();
    }
}
