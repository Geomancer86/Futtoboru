package com.rndmodgames.futtoboru.engine.internationals;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.time.LocalDate;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.finances.CareerCurrency;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.national.NationalDeskScreenTable;

/** NATARG-11/12: a desk-only national manager is paid in his side's money; desk lists capitalise a competition. */
@Tag("slow") // D111: 6 s, over the 2 s of a per-merge test
class NatArg11Tests extends BaseTest {

    @AfterEach
    void clean() {
        CareerCurrency.useGame(null);
    }

    @Test
    void aDeskOnlyNationalManagerIsPaidInHisSidesMoney() {
        SaveGame game = new SaveGame();
        Person owner = new Person();
        owner.setId(1L);
        game.setOwner(owner);
        game.setGameDate(LocalDate.of(1965, 6, 1).atStartOfDay());
        CareerCurrency.useGame(game);
        assertNull(CareerCurrency.country(), "no club, no post: pounds");
        game.setNationalPost(new NationalPost("argentina", LocalDate.of(1965, 1, 1)));
        assertNotNull(CareerCurrency.country(), "the post's country");
        assertEquals("argentina", CareerCurrency.country().getDataId());
    }

    @Test
    void aCompetitionInAListStartsWithACapital() {
        assertEquals("Friendly", NationalDeskScreenTable.listed("friendly"));
        assertEquals("Tour", NationalDeskScreenTable.listed("Tour"));
        assertEquals("", NationalDeskScreenTable.listed(""));
    }
}
