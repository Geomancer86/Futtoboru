package com.rndmodgames.futtoboru.engine.club;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.localization.LanguageModLoader;

/** MGR65-DESK: the chairman writes to a manager about budget and squad; a secretary (1888) gets no such letter. */
class ChairmanLetterTest extends BaseTest {

    @Test
    void aManagerIsWrittenToByTheChairmanAndASecretaryIsNot() {
        application.setSeed(1965L);
        EngineTestWorld world = new EngineTestWorld(application, 2);
        Club club = world.club(0);
        club.setCountry(DatabaseLoader.getInstance().getCountryByDataId("england"));
        world.game.setGameDate(LocalDateTime.of(1965, 4, 1, 9, 0));

        assertNull(ChairmanLetter.letter(world.game, club, ClubRoles.BASE), "a secretary: no chairman's letter");
        assertNull(ChairmanLetter.letter(world.game, club, null));
        assertFalse(ChairmanLetter.applies("secretary-manager"));

        Message m = ChairmanLetter.letter(world.game, club, ClubRoles.MANAGER);
        assertNotNull(m);
        assertEquals(ChairmanLetter.MESSAGE_TYPE, m.getMessageType());
        String body = m.getPlainTextMessage();
        assertTrue(body.contains(club.getName()), body);
        assertTrue(body.contains(LanguageModLoader.format("chairman_letter_wage_free_since", "1961")),
                "1965: no maximum wage since 1961 (the dated era row)\n" + body);
        assertFalse(body.contains("{"), "every slot filled: " + body);
        assertFalse(body.contains("chairman_letter"), "no raw key: " + body);
    }
}
