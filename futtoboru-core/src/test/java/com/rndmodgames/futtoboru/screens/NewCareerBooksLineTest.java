package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.system.newgame.NewCareerBuilder.SeasonOption;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * ARG65-08 (START_1965): the hidden 1965 Argentina card words its books line (m$n from the first day) under its
 * description; a start with no such line keeps its data description as it was.
 */
class NewCareerBooksLineTest extends BaseTest {

    private static SeasonOption option(String id, String data) {
        Season s = new Season();
        s.setDataId(id);
        return new SeasonOption(s, id, data, LocalDateTime.of(1965, 1, 1, 4, 0), null, 1, null);
    }

    @Test
    void the1965CardCarriesItsBooksLine() {
        String line = NewCareerScreen.description(option("1965", "data line"));
        String desc = LanguageModLoader.getValue("newcareer_season_desc_1965");
        String books = LanguageModLoader.getValue("newcareer_season_books_1965");
        assertEquals(desc + "\n" + books, line);
        assertTrue(books.contains("m$n") && books.contains("comision directiva"), books);
        assertFalse(line.isEmpty());
    }

    @Test
    void otherCardsKeepTheirLines() {
        assertEquals("data line", NewCareerScreen.description(option("1888-89", "data line")));
        assertEquals(LanguageModLoader.getValue("newcareer_season_desc_1893"),
                NewCareerScreen.description(option("1893", "data line")));
    }
}
