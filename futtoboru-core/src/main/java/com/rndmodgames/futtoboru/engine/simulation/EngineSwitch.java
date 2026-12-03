package com.rndmodgames.futtoboru.engine.simulation;

import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * E06-FLIP (D53 C-6): a career saved before the ECS engine became the default plays on it from its next match. Called
 * once a save is loaded: {@link WorldOptions#switchToEcs} marks the world, and a career that moved from the instant
 * result gets one letter saying so (matches already played keep their results; the legacy instant result is a pick
 * of a new career only, not of a career under way). A career whose engine the player picked keeps it, with no letter.
 */
public final class EngineSwitch {

    /** the letter's message type */
    public static final String MESSAGE_TYPE = "ENGINE_SWITCH";

    private EngineSwitch() {
    }

    /**
     * Switches an older career to the ECS engine and leaves the letter in its inbox.
     *
     * @return the letter, or null when nothing changed
     */
    public static Message onLoad(SaveGame game) {
        if (!WorldOptions.switchToEcs(game)) {
            return null;
        }
        Message m = new Message();
        m.setCategory(MessageCategory.SYSTEM);
        m.setMessageType(MESSAGE_TYPE);
        m.setPriority(MessagePriority.NORMAL);
        m.setTitle(LanguageModLoader.getValue("engine_switch_title"));
        m.setPlainTextMessage(LanguageModLoader.getValue("engine_switch_body"));
        m.setId(game.getIdAllocator().nextId());
        m.setMessageTime(game.getGameDate());
        m.setIsRead(false);
        m.setIsDeleted(false);
        m.setIsMandatory(false);
        game.getAllMessages().add(m);
        Log.info(Log.ENGINE_MATCH, "EngineSwitch", "Older career switched to the ECS engine from its next match (D53)");
        return m;
    }
}
