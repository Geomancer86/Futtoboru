package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.BookTrigger;
import com.rndmodgames.futtoboru.data.CaptainsBook;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubStyle;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.match.ecs.ai.CaptainBook;

/**
 * TAC66AI-09: the AI book's man-down steps (MAN_HURT, no minute) reach the ECS engine as STEP orders the captain
 * carries out when a man is off or a passenger with no substitute left.
 */
class AiShortHandedBookTests {

    @Test
    void aManDownStepBecomesAnEcsOrder() {
        Club club = new Club("Ten Men");
        club.setId(1L);
        Country england = new Country();
        england.setDataId("england");
        club.setCountry(england);
        TeamSheet sheet = new TeamSheet(1L, TeamShape.FOUR_TWO_FOUR, ClubStyle.COMBINATION);
        CaptainsBook book = new CaptainsBook();
        book.add(BookTrigger.step(BookTrigger.When.MAN_HURT, 0, "backs", "stayHome"));
        book.add(BookTrigger.step(BookTrigger.When.MAN_HURT, 0, "transition", "counter"));
        sheet.setCaptainsBook(book);
        Club other = new Club("Other");
        other.setId(2L);
        MatchFixture fixture = new MatchFixture("ten", club, other, LocalDateTime.of(1966, 10, 1, 15, 0),
                new MatchWeather(com.rndmodgames.futtoboru.match.ecs.Surface.DRY,
                        com.rndmodgames.futtoboru.match.ecs.PitchConditions.DRY),
                false, sheet, new TeamSheet(2L, TeamShape.FOUR_TWO_FOUR, ClubStyle.COMBINATION));
        CaptainBook ecs = EcsMatchEngineAdapter.bookOf(sheet, club, fixture);
        long orders = ecs.rules().stream().filter(r -> r.when() == CaptainBook.When.MAN_HURT
                && r.then() == CaptainBook.Then.ORDER).count();
        assertTrue(orders >= 1, "the man-down steps are orders: " + ecs.rules());
    }
}
