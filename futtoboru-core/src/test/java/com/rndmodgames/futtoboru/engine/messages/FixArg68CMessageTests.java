package com.rndmodgames.futtoboru.engine.messages;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;

/** FIX-ARG68-C ARG68-14: a stage the game forms between levels is labelled a stage, not a cup match, in letters. */
class FixArg68CMessageTests {

    @Test
    void arg6814AStageOfALeagueCompetitionIsNotCalledACupMatch() {
        SaveGame game = new SaveGame();
        Competition stage = new Competition();
        stage.setId(7000L);
        stage.setName("Stage");
        game.setAllLeagues(new ArrayList<>(List.of(stage)));
        Match m = new Match();
        m.setMatchType(Match.CUP_MATCH);
        m.setCompetitionId(7000L);
        assertTrue(MessageManager.isLeagueStage(game, m));
        assertEquals(LanguageModLoader.getValue("fix_arg68c_match_type_stage"), MessageManager.matchTypeName(game, m));
        Match cup = new Match();
        cup.setMatchType(Match.CUP_MATCH);
        cup.setCompetitionId(9000L);
        assertFalse(MessageManager.isLeagueStage(game, cup));
        assertEquals(LanguageModLoader.getValue("msg_match_type_cup"), MessageManager.matchTypeName(game, cup));
    }
}
