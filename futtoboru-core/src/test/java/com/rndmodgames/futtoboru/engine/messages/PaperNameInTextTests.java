package com.rndmodgames.futtoboru.engine.messages;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;

/** FIX-ARG-DOUBLE: a paper's name inside a sentence never doubles its article ("from the The Standard"). */
class PaperNameInTextTests {

    private static Press.Paper paper(String name) {
        return new Press.Paper("p", name, "", List.of(), Press.SOBER, "newsprint", "heavy", "heading", "center", 1,
                "plain", List.of(), List.of(), 0, List.of(), List.of(), List.of(), List.of(), List.of());
    }

    @Test
    void aNameWithItsOwnArticleReadsOnce() {
        assertEquals("the Standard", paper("The Standard").inText());
        assertEquals("the Mill Towns Pioneer", paper("The Mill Towns Pioneer").inText());
    }

    @Test
    void aNameWithoutAnArticleGetsOne() {
        assertEquals("the Athletic News", paper("Athletic News").inText());
        assertEquals("the Theatre Gazette", paper("Theatre Gazette").inText());
    }

    /** ARG68-02: "the El Gráfico" never; a Spanish article is part of the name */
    @Test
    void aSpanishArticleIsTheNamesOwn() {
        assertEquals("El Gráfico", paper("El Gráfico").inText());
        assertEquals("La Nación", paper("La Nación").inText());
        assertEquals("the Clarín", paper("Clarín").inText());
    }

    @Test
    void theLetterReadsTheArticleOnce() throws java.io.IOException {
        java.util.Properties en = new java.util.Properties();
        try (java.io.Reader r = new java.io.InputStreamReader(getClass().getClassLoader().getResourceAsStream(
                "mods/language/fragments/en_uk/DEPTH-PRESS.properties"), java.nio.charset.StandardCharsets.UTF_8)) {
            en.load(r);
        }
        Press.Paper standard = paper("The Standard");
        String title = java.text.MessageFormat.format(en.getProperty("press_reporter_title"), standard.name(),
                "Apr 16, 1893", standard.inText());
        assertEquals("A letter from the Standard (Apr 16, 1893)", title);
        String body = java.text.MessageFormat.format(en.getProperty("press_reporter_body").replace("'", "''"),
                standard.name(), "Lomas Athletic", standard.inText());
        assertEquals(true, body.startsWith("Sir, the Standard would be glad"), body);
    }
}
