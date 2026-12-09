package com.rndmodgames.futtoboru.tables.match.preview;

import java.util.List;

import com.rndmodgames.futtoboru.engine.morale.DressingRoomWord;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * MD-01a (PT1-07): the match preview as the day's hub. Four steps, each with its state in a word and one line: the
 * other side, the team sheet, orders to the captain, a word to the men. A step whose card is not built yet is
 * {@link State#COMING} (its button is disabled with a tooltip, never dead). None is compulsory: with nothing touched
 * the match is still one press away. No UI code, so it is tested headless.
 */
public final class MatchHub {

    private MatchHub() {
    }

    /**
     * TAC65-13: a shape as the preview and the hub name it. The shapes of 1888-1957 keep their figures ("2-3-5",
     * "3-2-2-3": the 1888 preview reads as before); a 1958-70 shape takes its era word from the tactic book
     * ({@code tac_step_shape_*}: "Catenaccio (1-4-3-2)", "4-2-4").
     *
     * @return the shape's name on screen, or "" for none
     */
    public static String shapeWord(com.rndmodgames.futtoboru.data.TeamShape shape) {
        if (shape == null) {
            return "";
        }
        if (!shape.modern()) {
            return shape.label();
        }
        String key = "tac_step_shape_" + shape.name().toLowerCase(java.util.Locale.ROOT).replace("_", "");
        String word = LanguageModLoader.getValue(key);
        return word == null || word.isEmpty() || word.equals(key) ? shape.label() : word;
    }

    /** The four steps, in the order the strip shows them. */
    public enum Step {
        OTHER_SIDE("hub_step_other_side", null),
        TEAM_SHEET("hub_step_team_sheet", null),
        CAPTAIN_ORDERS("hub_step_orders", null),
        WORD_TO_MEN("hub_step_word", null);

        private final String titleKey;
        private final String comingKey;

        Step(String titleKey, String comingKey) {
            this.titleKey = titleKey;
            this.comingKey = comingKey;
        }

        public String titleKey() {
            return titleKey;
        }

        /** @return true while this step's card is not built (none since MD-01d) */
        public boolean coming() {
            return comingKey != null;
        }
    }

    /** A step's state, shown as a word in its colour. */
    public enum State {
        DONE("hub_state_done"), TO_DO("hub_state_to_do"), WARNING("hub_state_warning"), COMING("hub_state_coming");

        private final String labelKey;

        State(String labelKey) {
            this.labelKey = labelKey;
        }

        public String labelKey() {
            return labelKey;
        }
    }

    /**
     * One step on the strip.
     *
     * @param step    which step
     * @param state   its state
     * @param lineKey the bundle key of its one line
     * @param args    the line's {0}, {1}... values
     */
    public record StepView(Step step, State state, String lineKey, List<Object> args) {

        /** @return true when the step's button opens something (false: disabled with a tooltip) */
        public boolean opens() {
            return state != State.COMING;
        }
    }

    /** The tooltip of a step that is still coming. */
    public static final String COMING_TIP = "hub_coming_tip";

    /**
     * The four steps for the player's side.
     *
     * @param otherSide       step 1 ({@link #otherSide})
     * @param check           the player's sheet checked against his squad ({@link TeamSheets#check}); null: no sheet
     * @param committeeChange true when the committee will change a place at kick-off (D36-8b)
     * @param captainName     the captain's name, or null
     * @param ordersConfirmed MD-01c: the orders given to the captain for this match still hold
     * @param ordersChanged   MD-01c: orders were given but the sheet changed since (card or team sheet editor)
     * @param shapeLabel      the sheet's shape ("2-3-5")
     * @param styleName       the sheet's style in words ("dribbling game")
     * @param word            MD-01d: the word to the men chosen for this match ({@code DressingRoomWord} kind), or null
     */
    public static List<StepView> steps(StepView otherSide, TeamSheets.Check check, boolean committeeChange,
            String captainName, boolean ordersConfirmed, boolean ordersChanged, String shapeLabel, String styleName,
            String word) {
        return List.of(otherSide, teamSheet(check, committeeChange, captainName),
                orders(check, ordersConfirmed, ordersChanged, captainName, shapeLabel, styleName), word(word));
    }

    /** MD-01d, step 4: "Nothing said yet." until a word is chosen, then done with the word named. */
    public static StepView word(String kind) {
        if (!DressingRoomWord.isKind(kind)) {
            return new StepView(Step.WORD_TO_MEN, State.TO_DO, "hub_word_none", List.of());
        }
        return new StepView(Step.WORD_TO_MEN, State.DONE, "hub_word_said",
                List.of(LanguageModLoader.getValue(DressingRoomWord.nameKey(kind))));
    }

    /**
     * MD-01c, step 3: to do when nobody is named (the committee gives the orders), when the sheet changed since the
     * orders were given (with a line that says so; the card shows the sheet's warnings), or when none were given;
     * a warning for no captain, a short side or men out of position (the sheet's check); done while the orders given
     * still hold.
     */
    public static StepView orders(TeamSheets.Check check, boolean confirmed, boolean changed, String captainName,
            String shapeLabel, String styleName) {
        Step step = Step.CAPTAIN_ORDERS;
        if (check == null || check.filled() == 0) {
            return new StepView(step, State.TO_DO, "hub_orders_none", List.of());
        }
        List<Object> args = List.of(captainName == null ? "" : captainName, shapeLabel == null ? "" : shapeLabel,
                styleName == null ? "" : styleName);
        if (changed) { // any change since the orders were given (card or editor): give them again; the card warns
            return new StepView(step, State.TO_DO, "hub_orders_changed", args);
        }
        if (check.noCaptain()) {
            return new StepView(step, State.WARNING, "hub_sheet_no_captain", List.of());
        }
        if (check.playsShort()) {
            return new StepView(step, State.WARNING, "hub_sheet_short", List.of(check.fitMen()));
        }
        if (check.hasEmptyPlaces()) {
            return new StepView(step, State.WARNING, "hub_sheet_empty", List.of(check.filled()));
        }
        if (!check.outOfPosition().isEmpty()) {
            return new StepView(step, State.WARNING, "hub_sheet_out_of_position",
                    List.of(check.outOfPosition().size()));
        }
        return confirmed ? new StepView(step, State.DONE, "hub_orders_done", args)
                : new StepView(step, State.TO_DO, "hub_orders_to_do", args);
    }

    /**
     * MD-01b: step 1, "the other side": to do until its card has been read for this match, then done; its line is
     * the card's summary ({@link OppositionData.Card#hubLine}).
     *
     * @param line the card's hub line, or null when there is no card (a {@code hub_other_side_none} line)
     * @param read true once the card was opened for this match
     */
    public static StepView otherSide(OppositionData.Text line, boolean read) {
        State state = read ? State.DONE : State.TO_DO;
        if (line == null) {
            return new StepView(Step.OTHER_SIDE, state, "hub_other_side_none", List.of());
        }
        return new StepView(Step.OTHER_SIDE, state, line.key(), line.args());
    }

    private static StepView coming(Step step) {
        return new StepView(step, State.COMING, step.comingKey, List.of());
    }

    /**
     * Step 2: to do when nobody is named (the committee will pick); a warning for the first thing to look at (a man
     * who cannot play, too few fit men, empty places, no captain, men out of position, the committee's change);
     * otherwise done.
     */
    public static StepView teamSheet(TeamSheets.Check check, boolean committeeChange, String captainName) {
        Step step = Step.TEAM_SHEET;
        if (check == null || check.filled() == 0) {
            return new StepView(step, State.TO_DO, "hub_sheet_none", List.of());
        }
        if (!check.unavailable().isEmpty()) {
            return new StepView(step, State.WARNING, "hub_sheet_unavailable",
                    List.of(TeamSheets.nameOf(check.unavailable().get(0).player())));
        }
        if (check.playsShort()) {
            return new StepView(step, State.WARNING, "hub_sheet_short", List.of(check.fitMen()));
        }
        if (check.hasEmptyPlaces()) {
            return new StepView(step, State.WARNING, "hub_sheet_empty", List.of(check.filled()));
        }
        if (check.noCaptain()) {
            return new StepView(step, State.WARNING, "hub_sheet_no_captain", List.of());
        }
        if (!check.outOfPosition().isEmpty()) {
            return new StepView(step, State.WARNING, "hub_sheet_out_of_position",
                    List.of(check.outOfPosition().size()));
        }
        if (committeeChange) {
            return new StepView(step, State.WARNING, "hub_sheet_committee", List.of());
        }
        return new StepView(step, State.DONE, "hub_sheet_ready", List.of(captainName == null ? "" : captainName));
    }

    /**
     * The "Back to the match" bar: shown on a screen whose Back leads to the match preview (one opened from the hub,
     * or on match day any screen the preview stays one Back away from, PT1-05). Never on the result: the match is
     * played then.
     *
     * @param history the Back history, oldest first ({@code NavigationHistory#screens})
     */
    public static boolean showsBackBar(List<GameScreenId> history) {
        int n = history == null ? 0 : history.size();
        if (n < 2) {
            return false;
        }
        GameScreenId current = history.get(n - 1);
        return current != GameScreenId.MATCH_PREVIEW && current != GameScreenId.MATCH_RESULT
                && history.get(n - 2) == GameScreenId.MATCH_PREVIEW;
    }
}
