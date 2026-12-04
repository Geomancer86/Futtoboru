package com.rndmodgames.futtoboru.engine.tactics;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubStyle;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue.Setting;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue.Step;
import com.rndmodgames.futtoboru.engine.team.Cohesion;
import com.rndmodgames.futtoboru.engine.team.Familiarity;
import com.rndmodgames.futtoboru.engine.team.TeamRatings;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * TAC-04 (Tactics Core §5): what the tactic sheet shows besides the choices, in words and stars (D46): the step each
 * setting plays, the era gate of a step, <b>Fit</b> (do these men suit the passing game, from the same style marks the
 * instant result reads, {@link TeamRatings#style}), <b>Complexity</b> (how much there is to remember: the settings
 * changed from the default and the place notes) and the captain's comment (a few plain rules: combined marking with
 * backs who hardly know each other "would be a gamble", read from {@link Cohesion#reading}) and the familiarity (TAC-06,
 * {@link Familiarity#reading}). No UI code and no draws, so it is tested headless. The cuts are
 * <b>placeholders</b> (D30).
 */
public final class TacticSheetView {

    private TacticSheetView() {
    }

    /** placeholder (D30): the four cuts of the five fit words, on the attribute scale (the style mark, 3..23) */
    public static final double[] FIT_CUTS = { 7, 11, 15, 19 };
    /** placeholder (D30): the four cuts of the five complexity words (settings changed + notes) */
    public static final double[] COMPLEXITY_CUTS = { 2, 4, 6, 9 };
    /** placeholder (D30): at or above this many changes the captain says it is a lot to remember */
    public static final int BUSY = 7;
    /** placeholder (D30): back and half-back understanding under this makes combined marking a gamble */
    public static final double GAMBLE_BELOW = Cohesion.STAR_CUTS[1];
    /** placeholder (D30): a fit band at or under this and the captain says the men are not made for the game */
    public static final int POOR_FIT_BAND = 2;
    /** at most this many sentences in the captain's comment */
    public static final int COMMENT_LINES = 2;

    /** Gate reason keys ({0}: the season's start year). */
    public static final String GATE_FROM = "tac_sheet_gate_from", GATE_UNTIL = "tac_sheet_gate_until";

    /**
     * A rating in a word and stars.
     *
     * @param wordKey the bundle key of the word
     * @param stars   the stars ({@link PerceptionStars#NONE}: no opinion)
     * @param value   the number behind it (the style mark, or the count of changes)
     */
    public record Rated(String wordKey, PerceptionStars.Rating stars, double value) {
    }

    /** One sentence: a bundle key and its {0}, {1}... values. */
    public record Line(String key, List<Object> args) {
    }

    // ----------------------------------------------------------------------------------------------- the steps

    /** @return the step {@code tactic} plays for {@code setting}: the one chosen, or the default (an unknown id too) */
    public static Step stepOf(Tactic tactic, Setting setting, TacticCatalogue catalogue) {
        if (TacticCatalogue.SHAPE.equals(setting.id())) {
            Step s = catalogue.shapeStep(tactic.getShape());
            return s != null ? s : setting.defaultStep();
        }
        Step s = setting.step(tactic.getStep(setting.id()));
        return s != null ? s : setting.defaultStep();
    }

    /**
     * Chooses {@code step} on {@code tactic}: the shape setting sets the shape, a default step clears the setting (the
     * tactic stays sparse), any other step is stored.
     */
    public static void choose(Tactic tactic, Step step, TacticCatalogue catalogue) {
        if (step == null) {
            return;
        }
        if (TacticCatalogue.SHAPE.equals(step.setting())) {
            if (step.shape() != null) {
                tactic.setShape(step.shape());
            }
            return;
        }
        Setting setting = catalogue.setting(step.setting());
        tactic.setStep(step.setting(), setting != null && step.id().equals(setting.defaultId()) ? null : step.id());
    }

    /** @return the reason key a step cannot be chosen in the season starting {@code season}, or null when allowed */
    public static String gateKey(Step step, int season) {
        if (step == null || step.allowedIn(season)) {
            return null;
        }
        return step.fromSeason() != null && season < step.fromSeason() ? GATE_FROM : GATE_UNTIL;
    }

    /** @return the year a gated step's reason names (its first or last season) */
    public static int gateYear(Step step, int season) {
        return GATE_FROM.equals(gateKey(step, season)) ? step.fromSeason() : step.untilSeason();
    }

    /** @return the settings whose chosen step the laws of {@code season} do not allow (they play the default) */
    public static List<Step> anachronisms(Tactic tactic, TacticCatalogue catalogue, int season) {
        List<Step> out = new ArrayList<>();
        for (Setting s : catalogue.settings()) {
            Step step = stepOf(tactic, s, catalogue);
            if (!step.allowedIn(season)) {
                out.add(step);
            }
        }
        return out;
    }

    // --------------------------------------------------------------------------------------- fit and complexity

    /** @return the old style the tactic's passing game asks for (combination when the catalogue has no passing) */
    public static ClubStyle passingStyle(Tactic tactic, TacticCatalogue catalogue) {
        Setting passing = catalogue.setting(Tactic.PASSING);
        Step step = passing != null ? stepOf(tactic, passing, catalogue) : null;
        return step != null && step.legacyStyle() != null ? step.legacyStyle() : tactic.legacyStyle();
    }

    /**
     * Fit: the mean style mark of the sheet's outfield men for the passing game's style, in a word and exact stars
     * (the club knows its own men). No one on the sheet: no opinion ({@code tac_fit_none}).
     */
    public static Rated fit(Club club, TeamSheet sheet, Tactic tactic, TacticCatalogue catalogue) {
        if (club == null || sheet == null) {
            return new Rated("tac_fit_none", PerceptionStars.NONE, 0);
        }
        ClubStyle style = passingStyle(tactic, catalogue);
        Map<Long, Player> squad = TeamSheets.squadById(club);
        double sum = 0;
        int men = 0;
        for (int s = 0; s < TeamShape.SLOTS; s++) {
            if (sheet.position(s) == Position.GOALKEEPER) {
                continue;
            }
            Long id = sheet.getPlayerId(s);
            Player p = id != null ? squad.get(id) : null;
            if (p != null) {
                sum += TeamRatings.style(p, style);
                men++;
            }
        }
        if (men == 0) {
            return new Rated("tac_fit_none", PerceptionStars.NONE, 0);
        }
        double mark = sum / men;
        int band = PerceptionStars.band(mark, FIT_CUTS);
        return new Rated("tac_fit_" + band, PerceptionStars.onScale(mark, FIT_CUTS), mark);
    }

    /** Complexity: the settings changed from the catalogue default (the shape too) plus the place notes. */
    public static int complexity(Tactic tactic, TacticCatalogue catalogue) {
        int n = 0;
        for (Setting s : catalogue.settings()) {
            if (!stepOf(tactic, s, catalogue).id().equals(s.defaultId())) {
                n++;
            }
        }
        for (Map.Entry<String, String> note : tactic.getNotes().entrySet()) {
            if (catalogue.placeNote(note.getValue()) != null) {
                n++;
            }
        }
        return n;
    }

    /** Complexity in a word and stars: a plain plan is one star, a sheet full of changes five. */
    public static Rated complexityRating(Tactic tactic, TacticCatalogue catalogue) {
        int n = complexity(tactic, catalogue);
        int band = PerceptionStars.band(n, COMPLEXITY_CUTS);
        return new Rated("tac_complexity_" + band, PerceptionStars.whole(band), n);
    }

    /**
     * TAC-06: the club's familiarity with the tactic ({@link Familiarity#reading}, any tactic: a new one starts from
     * what the club knows of its shape, passing game and defensive system) in a word and exact stars; with no game, no
     * opinion (the sheet shows a dash).
     */
    public static Rated familiarity(SaveGame game, Club club, Tactic tactic) {
        if (game == null || club == null || club.getId() == null) {
            return new Rated(null, PerceptionStars.NONE, 0);
        }
        double overall = Familiarity.reading(game, club, tactic).overall();
        return new Rated(Familiarity.word(overall).key(), Familiarity.stars(overall), overall);
    }

    // ------------------------------------------------------------------------------------------- the captain

    /**
     * The captain's comment on the tactic for the men on the standing sheet: at most {@link #COMMENT_LINES} sentences
     * from a few plain rules, the risks first; a content line when nothing worries him; with nobody wearing the
     * armband, a line saying so.
     */
    public static List<Line> captainSays(SaveGame game, Club club, TeamSheet sheet, Tactic tactic,
            TacticCatalogue catalogue) {
        List<Line> lines = new ArrayList<>();
        Player captain = captain(club, sheet);
        if (captain == null) {
            lines.add(new Line("tac_capt_no_captain", List.of()));
            return lines;
        }
        Cohesion.Reading reading = Cohesion.reading(game, club, sheet);
        if ("combined".equals(tactic.getStep("defence"))) {
            double backs = line(reading, Cohesion.Line.BACKS);
            double halves = line(reading, Cohesion.Line.HALF_BACKS);
            if (Math.min(backs, halves) < GAMBLE_BELOW) {
                lines.add(new Line("tac_capt_combined_gamble", List.of()));
            }
        }
        if ("playUp".equals(tactic.getStep("backs")) && line(reading, Cohesion.Line.BACKS) < GAMBLE_BELOW) {
            lines.add(new Line("tac_capt_playup_new", List.of()));
        }
        Rated fit = fit(club, sheet, tactic, catalogue);
        if (fit.stars().seen() && PerceptionStars.band(fit.value(), FIT_CUTS) <= POOR_FIT_BAND) {
            Step passing = stepOf(tactic, catalogue.setting(Tactic.PASSING), catalogue);
            lines.add(new Line("tac_capt_poor_fit", List.of(LanguageModLoader.getValue(passing.labelKey()))));
        }
        if (complexity(tactic, catalogue) >= BUSY) {
            lines.add(new Line("tac_capt_busy", List.of()));
        }
        if ("allOut".equals(tactic.getStep("effort"))) {
            lines.add(new Line("tac_capt_all_out", List.of()));
        }
        if (!anachronisms(tactic, catalogue, TacticContext.seasonOf(game != null ? game.getGameDate() : null))
                .isEmpty()) {
            lines.add(new Line("tac_capt_not_allowed", List.of()));
        }
        if (lines.isEmpty()) {
            lines.add(new Line(tactic.isPlain() ? "tac_capt_plain" : "tac_capt_content", List.of()));
        }
        return lines.size() > COMMENT_LINES ? new ArrayList<>(lines.subList(0, COMMENT_LINES)) : lines;
    }

    private static double line(Cohesion.Reading reading, Cohesion.Line line) {
        Double v = reading.lines().get(line);
        return v != null ? v : reading.side();
    }

    /** @return the armband captain of the sheet when he is one of the eleven, else null */
    public static Player captain(Club club, TeamSheet sheet) {
        if (club == null || sheet == null || sheet.getCaptainId() == null || !sheet.isSelected(sheet.getCaptainId())) {
            return null;
        }
        return TeamSheets.squadById(club).get(sheet.getCaptainId());
    }
}
