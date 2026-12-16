package com.rndmodgames.futtoboru.system.newgame;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * NG-WORLD (DIV-03): the research depth of a start season, counted from a fixture pack's squads and confidence
 * flags, and the word + stars the shipped 1888-89 data earns.
 */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class ResearchDepthTests {

    @Test
    void aFixturePackIsCountedFromSquadsAndConfidence() {
        GameData data = GameData.load(new GameData.ClasspathSource("gamedata-fixtures/research"));
        assertEquals("", data.getReport().errorsText());

        ResearchDepth.Counts c = ResearchDepth.of(data, "1900-01");
        assertEquals(3, c.clubs(), "the edition's three clubs, one without a squad");
        assertEquals(1, c.squadsNamed(), "Beta has a placeholder man, Gamma no squad");
        assertEquals(4, c.players());
        assertEquals(3, c.playersSourced());
        assertEquals(2, c.birthsKnown(), "a bare year is not a known birth");
        assertEquals(50, c.birthsPercent());
        assertEquals(75, c.sourcedPercent());
        // 0.5 * 0.75 + 0.3 * 1/3 + 0.2 * 0.5 = 0.575: the third band
        assertEquals(0.575, c.score(), 1e-9);
        assertEquals(3, c.stars());
        assertEquals("research_depth_3", c.wordKey());
        assertEquals(6, c.rating().lo(), "whole stars, no spread");
        assertEquals(c.rating().lo(), c.rating().hi());
    }

    @Test
    void aSourcedManWithAPlaceholderBirthIsNamedButAGeneratedOneIsNot() {
        GameData data = GameData.load(new GameData.ClasspathSource("gamedata-fixtures/named"));
        assertEquals("", data.getReport().errorsText());
        ResearchDepth.Counts c = ResearchDepth.of(data, "1900-01");
        // Alpha: Ann + Eve (sourced, placeholder birth) = named; Beta: Carl + Fay (generated) = not; Delta: Fay = not
        assertEquals(1, c.squadsNamed());
        assertEquals(5, c.players());
        assertEquals(3, c.playersSourced(), "Ann, Eve, Carl; the generated Fay is not");
        assertEquals(1, c.birthsKnown(), "only Ann has a full date and a real confidence");
        assertEquals(1, c.tops().size(), "the lowest level only");
        assertEquals("Test League", c.tops().get(0).name());
        assertEquals(3, c.tops().get(0).clubs());
        assertEquals(1, c.tops().get(0).squadsNamed());
    }

    @Test
    void anUnknownSeasonHasNoRating() {
        GameData data = GameData.load(new GameData.ClasspathSource("gamedata-fixtures/research"));
        ResearchDepth.Counts none = ResearchDepth.of(data, "1999-00");
        assertEquals(0, none.stars());
        assertEquals("research_depth_none", none.wordKey());
        assertEquals(0, ResearchDepth.of(null, "1888-89").stars());
    }

    @Test
    void theBandsFollowTheScore() {
        assertEquals(5, new ResearchDepth.Counts(10, 10, 100, 100, 100).stars());
        assertEquals(1, new ResearchDepth.Counts(10, 0, 100, 10, 0).stars());
    }

    @Test
    void the1888SeasonIsWellResearched() {
        ResearchDepth.Counts c = ResearchDepth.of(GameData.loadDefault(), "1888-89");
        assertEquals(35, c.clubs());
        assertTrue(c.squadsNamed() > 0 && c.squadsNamed() < c.clubs(), "some squads have placeholder men");
        assertEquals(4, c.stars(), "Well researched: score " + c.score());
        assertEquals("research_depth_4", c.wordKey());
    }
}
