package com.rndmodgames.futtoboru.engine.inbox;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.training.Training;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * WHO-RUNS (FUT-07 card 16, D93): who runs training, the team sheet and the tactic while the manager has not touched
 * them. Reads the state that already exists (the training delegation or an untouched week, the selector's pick and
 * tactic on the sheet); owns only the one saved answer to "who runs training: your trainer or you?", asked once.
 */
public final class WhoRuns {

    public static final String TRAINER = "trainer";
    public static final String MANAGER = "manager";

    /** @param kind training, sheet or tactic; {@code why} the reason in a sentence */
    public record Line(String kind, String text, String why, GameScreenId screen) {
    }

    private WhoRuns() {
    }

    /** @return true until the manager has answered the question (it is never asked twice) */
    public static boolean askPending(SaveGame game) {
        return game != null && game.getTrainingRunner() == null;
    }

    /** Saves the answer; "trainer" hands training to the trainer (the standing policy), "manager" keeps it with him. */
    public static void answer(SaveGame game, Club club, boolean trainerRuns, LocalDateTime now) {
        if (game == null) {
            return;
        }
        game.setTrainingRunner(trainerRuns ? TRAINER : MANAGER);
        if (club == null) {
            return;
        }
        if (trainerRuns) {
            TrainingDelegate.delegate(game, club, now);
        } else {
            TrainingDelegate.takeBack(game, club);
        }
    }

    public static boolean trainerRunsTraining(SaveGame game, Club club) {
        return TrainingDelegate.isDelegated(game, club) || Training.untouchedMine(game, club, Training.of(club));
    }

    public static boolean trainerPicksSheet(Club club) {
        TeamSheet s = club.getTeamSheet();
        return s == null || s.isSelectorPick();
    }

    public static boolean trainerPicksTactic(Club club) {
        TeamSheet s = club.getTeamSheet();
        return s == null || s.isSelectorTactic();
    }

    /** The lines for the club's week card: one for each of the three that the trainer still runs. */
    public static List<Line> lines(SaveGame game, Club club) {
        List<Line> out = new ArrayList<>();
        if (game == null || club == null) {
            return out;
        }
        if (trainerRunsTraining(game, club)) {
            boolean chose = TrainingDelegate.isDelegated(game, club);
            out.add(new Line("training", LanguageModLoader.getValue("whoruns_training"),
                    LanguageModLoader.getValue(chose ? "whoruns_training_why_chosen" : "whoruns_training_why"),
                    GameScreenId.TRAINING));
        }
        if (trainerPicksSheet(club)) {
            out.add(new Line("sheet", LanguageModLoader.getValue("whoruns_sheet"),
                    LanguageModLoader.getValue("whoruns_sheet_why"), GameScreenId.MATCH_PREVIEW));
        }
        if (trainerPicksTactic(club)) {
            out.add(new Line("tactic", LanguageModLoader.getValue("whoruns_tactic"),
                    LanguageModLoader.getValue("whoruns_tactic_why"), GameScreenId.TACTICS));
        }
        return out;
    }

    /** "Take it back": hands training back (it was the trainer's by policy); the screen the line names does the rest. */
    public static GameScreenId takeBack(SaveGame game, Club club, Line line) {
        if ("training".equals(line.kind()) && TrainingDelegate.isDelegated(game, club)) {
            TrainingDelegate.takeBack(game, club);
            game.setTrainingRunner(MANAGER);
        }
        return line.screen();
    }
}
