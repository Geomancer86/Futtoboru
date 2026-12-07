package com.rndmodgames.futtoboru.engine.tactics;

import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue.Setting;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue.Step;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * TAC-13 (Tactics Core, era gates): which steps of a tactic the laws of a season allow. The one place that decides it:
 * {@link TacticCompiler} asks {@link #checkStep} for every step, and the library's import check (TAC-04) asks
 * {@link #check} for a whole tactic and shows each denial with its reason.
 *
 * <p>A step's window is its {@code fromSeason}/{@code untilSeason} in {@code options.json}, which {@code validate.py}
 * ties to the era timeline ({@code era/events.json}: {@code eraFrom}/{@code eraUntil} name the event). The
 * <b>anachronism</b> world option (New Career, off by default) lifts the windows and nothing else; a step that
 * {@code needsEngine} stays denied until an engine can play it. Pure: no clock, no dice.
 */
public final class TacticEra {

    /** What the era says about one step. */
    public enum Verdict {
        /** inside its window, or ungated */
        ALLOWED,
        /** outside its window, played because the anachronism option is on (label it "anachronism" wherever shown) */
        ANACHRONISM,
        /** before its first season */
        TOO_EARLY,
        /** after its last season */
        TOO_LATE,
        /** a later-era placeholder no engine can play yet */
        NEEDS_ENGINE,
        /** a step the catalogue does not know */
        UNKNOWN
    }

    /**
     * One step's answer.
     *
     * @param setting    the setting id
     * @param step       the step id asked about
     * @param verdict    the verdict
     * @param reasonKey  the generic reason text key when denied ({@code tac_gate_from}, {@code tac_gate_until},
     *                   {@code tac_gate_engine}, {@code tac_gate_unknown}), else null
     * @param whyKey     the step's own "why" text key (the law behind its gate), or null
     * @param gateSeason the season start year the reason names ({0} of the reason text), or null
     * @param playedAs   the step played instead when denied (the setting's default), else the step itself
     */
    public record Check(String setting, String step, Verdict verdict, String reasonKey, String whyKey,
            Integer gateSeason, String playedAs) {

        /** True when the step plays as chosen (allowed, or allowed by the anachronism option). */
        public boolean allowed() {
            return verdict == Verdict.ALLOWED || verdict == Verdict.ANACHRONISM;
        }

        public boolean anachronism() {
            return verdict == Verdict.ANACHRONISM;
        }

        /** The reason in the current language ("Not allowed before the 1925-26 season: played as X"), "" if allowed. */
        public String reasonText() {
            if (reasonKey == null) {
                return "";
            }
            TacticCatalogue.Step played = TacticCatalogue.loadDefault().step(setting, playedAs);
            String playedLabel = played != null ? LanguageModLoader.getValue(played.labelKey()) : String.valueOf(playedAs);
            return LanguageModLoader.format(reasonKey, gateSeason == null ? "" : Season.label(gateSeason), playedLabel);
        }
    }

    private TacticEra() {
    }

    /** True when the game was made with the anachronism option (a null game: no). */
    public static boolean anachronism(SaveGame game) {
        return WorldOptions.anachronism(game);
    }

    /** Every non-default step of {@code tactic} (with the shape) checked against {@code season}, game options read. */
    public static List<Check> check(Tactic tactic, int season, SaveGame game) {
        return check(tactic, season, anachronism(game));
    }

    /** {@link #check(Tactic, int, boolean, TacticCatalogue)} with the core catalogue. */
    public static List<Check> check(Tactic tactic, int season, boolean anachronism) {
        return check(tactic, season, anachronism, TacticCatalogue.loadDefault());
    }

    /**
     * Per-step allow or deny with the reason, for each catalogue setting in catalogue order, for the step the tactic
     * chose there (the shape setting: the step of its shape). A setting the tactic does not choose plays its default
     * and is allowed.
     */
    public static List<Check> check(Tactic tactic, int season, boolean anachronism, TacticCatalogue catalogue) {
        List<Check> out = new ArrayList<>();
        for (Setting setting : catalogue.settings()) {
            String wanted;
            Step step;
            if (TacticCatalogue.SHAPE.equals(setting.id())) {
                step = catalogue.shapeStep(tactic.getShape());
                wanted = step != null ? step.id() : tactic.getShape().name();
            } else {
                wanted = tactic.getStep(setting.id());
                step = wanted == null ? setting.defaultStep() : setting.step(wanted);
                wanted = wanted == null ? setting.defaultId() : wanted;
            }
            out.add(checkStep(setting, wanted, step, season, anachronism));
        }
        return out;
    }

    /**
     * ERA-25: the shapes a sheet may pick in {@code season} (in enum order): those whose shape step the era allows (or
     * the anachronism option lifts), plus {@code current} so a sheet never loses the shape it has. A shape the catalogue
     * does not list is offered (the 1888 shapes predate the gates).
     */
    public static com.rndmodgames.futtoboru.data.TeamShape[] shapesOffered(int season, boolean anachronism,
            com.rndmodgames.futtoboru.data.TeamShape current) {
        return shapesOffered(season, null, anachronism, current);
    }

    /**
     * TAC65-03: {@link #shapesOffered(int, boolean, com.rndmodgames.futtoboru.data.TeamShape)} in {@code country} (a
     * country data id, null: unknown): the shape steps' {@code fromSeason}, or their {@code countryFrom} entry for that
     * country, decide (the 1958-70 shapes included).
     */
    public static com.rndmodgames.futtoboru.data.TeamShape[] shapesOffered(int season, String country,
            boolean anachronism, com.rndmodgames.futtoboru.data.TeamShape current) {
        TacticCatalogue catalogue = TacticCatalogue.loadDefault();
        Setting setting = catalogue.setting(TacticCatalogue.SHAPE);
        List<com.rndmodgames.futtoboru.data.TeamShape> out = new ArrayList<>();
        for (com.rndmodgames.futtoboru.data.TeamShape shape : com.rndmodgames.futtoboru.data.TeamShape.values()) {
            Step step = catalogue.shapeStep(shape);
            if (shape == current || step == null || setting == null
                    || checkStep(setting, step.id(), step, season, country, anachronism).allowed()) {
                out.add(shape);
            }
        }
        return out.toArray(new com.rndmodgames.futtoboru.data.TeamShape[0]);
    }

    /**
     * TAC65-04 (producer Q3): the shapes an AI committee picks by itself in {@code season} in {@code country}, era
     * gates in force. Before any 1958-70 shape is offered there (every career before 1958): the old committee shapes
     * ({@link com.rndmodgames.futtoboru.data.TeamShape#usualPick()}: 2-3-5, 2-2-6, 1-2-7), so old careers pick exactly
     * as before. Once one is offered: only the 1958-70 shapes the gates offer (1965 England: 4-2-4 and 4-3-3; the
     * 4-4-2 from 1966-67), never a 2-3-5; the W-M stays a holdover by identity ({@code AiTactics}), not a pick of its
     * own. Enum order; the first is the committee's usual shape ({@link #usualShape}).
     */
    public static List<com.rndmodgames.futtoboru.data.TeamShape> committeeShapes(int season, String country) {
        List<com.rndmodgames.futtoboru.data.TeamShape> modern = new ArrayList<>();
        for (com.rndmodgames.futtoboru.data.TeamShape shape : shapesOffered(season, country, false, null)) {
            if (shape.modern()) {
                modern.add(shape);
            }
        }
        if (!modern.isEmpty()) {
            return modern;
        }
        List<com.rndmodgames.futtoboru.data.TeamShape> old = new ArrayList<>();
        for (com.rndmodgames.futtoboru.data.TeamShape shape : com.rndmodgames.futtoboru.data.TeamShape.values()) {
            if (shape.usualPick()) {
                old.add(shape);
            }
        }
        return old;
    }

    /** TAC65-04: true once the gates offer a 1958-70 shape in {@code season} in {@code country} (the modern sheet). */
    public static boolean modernSheet(int season, String country) {
        return committeeShapes(season, country).get(0).modern();
    }

    /** TAC65-04: the committee's usual shape (the 2-3-5 of 1888; the 4-2-4 once the modern shapes are offered). */
    public static com.rndmodgames.futtoboru.data.TeamShape usualShape(int season, String country) {
        return committeeShapes(season, country).get(0);
    }

    /**
     * ERA-25: the shape a sheet's {@code shape} plays in {@code season}: itself when its step is allowed, else the shape
     * of the setting's default step (the 2-3-5), as {@link TacticCompiler} plays its knobs.
     */
    public static com.rndmodgames.futtoboru.data.TeamShape shapePlayed(com.rndmodgames.futtoboru.data.TeamShape shape,
            int season, boolean anachronism) {
        return shapePlayed(shape, season, null, anachronism);
    }

    /** TAC65-03: {@link #shapePlayed(com.rndmodgames.futtoboru.data.TeamShape, int, boolean)} in {@code country}. */
    public static com.rndmodgames.futtoboru.data.TeamShape shapePlayed(com.rndmodgames.futtoboru.data.TeamShape shape,
            int season, String country, boolean anachronism) {
        TacticCatalogue catalogue = TacticCatalogue.loadDefault();
        Setting setting = catalogue.setting(TacticCatalogue.SHAPE);
        Step step = shape == null ? null : catalogue.shapeStep(shape);
        if (step == null || setting == null
                || checkStep(setting, step.id(), step, season, country, anachronism).allowed()) {
            return shape;
        }
        Step def = setting.defaultStep();
        return def != null && def.shape() != null ? def.shape() : com.rndmodgames.futtoboru.data.TeamShape.TWO_THREE_FIVE;
    }

    /** TAC65-03: the country data id of club {@code clubId} in {@code game}, or null when unknown. */
    public static String countryOf(SaveGame game, Long clubId) {
        com.rndmodgames.futtoboru.data.Club club = game == null || clubId == null ? null : game.getClubById(clubId);
        return club == null || club.getCountry() == null ? null : club.getCountry().getDataId();
    }

    /** One step of the catalogue against a season (an unknown step: {@link Verdict#UNKNOWN}). */
    public static Check checkStep(Setting setting, String stepId, Step step, int season, boolean anachronism) {
        return checkStep(setting, stepId, step, season, null, anachronism);
    }

    /**
     * TAC65-03: {@link #checkStep(Setting, String, Step, int, boolean)} in {@code country} (a country data id, null:
     * unknown, the step's general {@code fromSeason} applies).
     */
    public static Check checkStep(Setting setting, String stepId, Step step, int season, String country,
            boolean anachronism) {
        String def = setting.defaultId();
        if (step == null) {
            return new Check(setting.id(), stepId, Verdict.UNKNOWN, TacticCompiler.REASON_UNKNOWN, null, null, def);
        }
        boolean in = step.allowedIn(season, country);
        Verdict verdict = Verdict.ALLOWED;
        if (!in) {
            if (!anachronism) {
                boolean late = step.untilSeason() != null && season > step.untilSeason();
                return new Check(setting.id(), step.id(), late ? Verdict.TOO_LATE : Verdict.TOO_EARLY,
                        late ? TacticCompiler.REASON_UNTIL : TacticCompiler.REASON_FROM, step.gateKey(),
                        late ? step.untilSeason() : step.fromSeason(country), def);
            }
            verdict = Verdict.ANACHRONISM;
        }
        if (step.needsEngine()) {
            return new Check(setting.id(), step.id(), Verdict.NEEDS_ENGINE, TacticCompiler.REASON_ENGINE,
                    step.gateKey(), step.fromSeason(), def);
        }
        return new Check(setting.id(), step.id(), verdict, null, verdict == Verdict.ALLOWED ? null : step.gateKey(),
                null, step.id());
    }
}
