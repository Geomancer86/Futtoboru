package com.rndmodgames.futtoboru.engine.messages;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;

/** REV-NAC67-JUJ: a list whose first line opens with a token must survive trimming (String.trim() ate the U+0001 marker) */
class LetterTokensLeadingTokenTests {

    @Test
    void leadingTokenSurvivesStrip() {
        Club c = new Club();
        c.setId(713171L);
        c.setName("Jacinto");
        String lines = LetterTokens.club(c) + ", late of x\n";
        Message m = LetterTokens.set(new Message(), "Still without a club:\n" + lines.strip());
        assertFalse(m.getPlainTextMessage().contains("C:713171"), m.getPlainTextMessage());
        Message first = LetterTokens.set(new Message(), lines.strip());
        assertEquals("Jacinto, late of x", first.getPlainTextMessage());
    }
}
