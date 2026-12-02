package com.rndmodgames.futtoboru.engine.training;

import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.game.GameSession;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * RF-02: everything training needs from outside, passed in instead of looked up statically (the proof slice of
 * passing the {@link GameSession} into engine code; see docs/CODE_GUIDE.md "Engine context").
 *
 * @param game     the game being played
 * @param database the database the game plays on (its game data gives {@link #rules()})
 * @param random   the root random source (training forks it per club and day)
 * @param messages where the player's club letters go, or null (tests, headless tools)
 */
public record TrainingContext(SaveGame game, DatabaseLoader database, RandomSource random, MessageManager messages) {

    /** The context of the session's game, as the engine's day loop builds it. */
    public static TrainingContext of(GameSession session, RandomSource random, MessageManager messages) {
        return new TrainingContext(session.getGame(), session.database(), random, messages);
    }

    /** @return the training rules of this context's game data (defaults without a database) */
    public TrainingRules rules() {
        return TrainingRules.of(database);
    }
}
