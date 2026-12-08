package com.rndmodgames.futtoboru.engine.country;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;

/** GP-15: a letter reads in the local words of an Argentine club (pase, socios, comision) and unchanged at an English one. */
class CountryWordsTests extends BaseTest {

    private static Message letter() {
        Message m = new Message();
        m.setTitle("Transfer: the board and the members");
        m.setPlainTextMessage("The board of directors asks the transfer of a man; members pay their dues.");
        return m;
    }

    private static SaveGame gameOf(String country) {
        Club club = new Club();
        club.setCountry(DatabaseLoader.getInstance().getCountryByDataId(country));
        return new SaveGame() {
            private static final long serialVersionUID = 1L;

            @Override
            public Club getCurrentClub() {
                return club;
            }
        };
    }

    @Test
    void argentineClubReadsLocalWordsEnglishClubDoesNot() {
        Message boca = letter();
        CountryWords.localise(boca, gameOf("argentina"));
        assertEquals("Pase: the comisión directiva and the socios", boca.getTitle());
        assertEquals("The comisión directiva asks the pase of a man; socios pay their cuota.", boca.getPlainTextMessage());

        Message english = letter();
        CountryWords.localise(english, gameOf("england"));
        assertEquals(letter().getTitle(), english.getTitle());
        assertEquals(letter().getPlainTextMessage(), english.getPlainTextMessage());
    }
}
