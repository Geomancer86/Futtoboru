package com.rndmodgames.futtoboru.engine.era;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData.Body;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData.Office;

/** ASM-02: an office has a holder each day; when his term ends the electorate votes (seeded), news + new holder. */
class OfficeHoldersTests {

    private static final String BODY = "{\"bodies\":[{\"id\":\"t\",\"name\":\"Test Association\",\"from\":\"1950-01-01\","
            + "\"majority\":0.6,\"memberClubs\":\"*\",\"confidence\":\"placeholder\",\"sources\":[\"x\"],\"offices\":["
            + "{\"id\":\"president\",\"seats\":1,\"electorate\":[{\"from\":\"1960-01-01\",\"voters\":["
            + "{\"kind\":\"club\",\"of\":\"top\",\"weight\":1},{\"kind\":\"delegate\",\"weight\":2}]}],"
            + "\"terms\":[{\"from\":\"1960-01-01\",\"years\":2}],"
            + "\"holders\":[{\"name\":\"Old Sourced\",\"from\":\"1960-01-01\",\"until\":\"1962-01-01\"}],"
            + "\"generatedHolderFrom\":\"1990-01-01\"}]}]}";

    private static SaveGame game() {
        SaveGame g = new SaveGame();
        g.setGameStartDate(LocalDateTime.of(1965, 8, 1, 4, 0));
        g.setGameDate(g.getGameStartDate());
        Club c = new Club();
        c.setId(1L);
        c.setName("Club");
        g.setAllClubs(new ArrayList<>(List.of(c)));
        Person owner = new Person();
        owner.setCurrentClubId(1L);
        g.setOwner(owner);
        return g;
    }

    private static Office president(LivingHistoryData d) {
        return d.body("t").offices().get(0);
    }

    @Test
    void aSourcedHolderThenGeneratedOnesVotedByTheElectorate() {
        LivingHistoryData d = LivingHistoryData.parse(List.of(BODY), null);
        Body b = d.body("t");
        SaveGame g = game();
        RandomSource rng = RandomSource.seeded(7);
        OfficeHolders.Holder first = OfficeHolders.holderOf(g, d, b, president(d), LocalDate.of(1961, 3, 1), rng);
        assertEquals("Old Sourced", first.name());
        assertFalse(first.generated());
        // the row ends 1962-01-01: the 1962 term has no sourced man, so the electorate votes on that day
        List<Message> sent = OfficeHolders.daily(g, LocalDate.of(1962, 1, 1), rng, null, d);
        assertEquals(1, sent.size());
        assertEquals(OfficeHolders.MSG_ELECTION, sent.get(0).getMessageType());
        OfficeHolders.Holder second = OfficeHolders.holderOf(g, d, b, president(d), LocalDate.of(1962, 1, 2), rng);
        assertNotNull(second);
        assertTrue(second.generated());
        assertEquals(LocalDate.of(1962, 1, 1), second.since());
        assertEquals(LocalDate.of(1964, 1, 1), second.termEnd());

        // the same seed and the same history give the same holder; the term end after that votes again
        SaveGame g2 = game();
        OfficeHolders.holderOf(g2, d, b, president(d), LocalDate.of(1961, 3, 1), RandomSource.seeded(7));
        OfficeHolders.daily(g2, LocalDate.of(1962, 1, 1), RandomSource.seeded(7), null, d);
        assertEquals(second, OfficeHolders.holderOf(g2, d, b, president(d), LocalDate.of(1962, 1, 2), RandomSource.seeded(7)));
        List<Message> next = OfficeHolders.daily(g, LocalDate.of(1964, 1, 1), rng, null, d);
        assertEquals(1, next.size());
        Person elected = second.person(g);
        assertNotNull(elected, "the holder is a Person in the save");
        assertNotNull(elected.getId());
        assertEquals(second.name(), (elected.getName() + " " + elected.getLastname()).trim());
        assertNotNull(elected.getBirthDate());
        assertEquals(LocalDate.of(1966, 1, 1),
                OfficeHolders.holderOf(g, d, b, president(d), LocalDate.of(1964, 6, 1), rng).termEnd());
    }

    /** POL-BAR (D89): a real (sourced) holder is never tempted; a temptation reaches only generated holders. */
    @Test
    void aRealHolderIsNeverTempted() {
        LivingHistoryData d = LivingHistoryData.parse(List.of(BODY), null);
        Body b = d.body("t");
        SaveGame g = game();
        OfficeHolders.Holder real = OfficeHolders.holderOf(g, d, b, president(d), LocalDate.of(1961, 3, 1),
                RandomSource.seeded(3));
        assertFalse(real.generated());
        for (int seed = 1; seed <= 20; seed++) {
            for (LocalDate day = LocalDate.of(1961, 1, 1); day.isBefore(LocalDate.of(1961, 12, 1)); day = day.plusMonths(1)) {
                assertTrue(Exposure.daily(g, d, b, president(d), false, day, RandomSource.seeded(seed), null).isEmpty(),
                        "a sourced holder is never offered a favour");
            }
        }
    }

    @Test
    void anOlderSaveStringMigratesToAPerson() {
        LivingHistoryData d = LivingHistoryData.parse(List.of(BODY), null);
        SaveGame g = game();
        g.getOfficeHolders().put("t/president", "Juan Perez|1964-01-01|1966-01-01|G");
        OfficeHolders.Holder h = OfficeHolders.holderOf(g, d, d.body("t"), president(d), LocalDate.of(1965, 1, 1),
                RandomSource.seeded(1));
        assertEquals("Juan Perez", h.name());
        assertNotNull(h.person(g));
        assertEquals("Perez", h.person(g).getLastname());
        assertTrue(g.getOfficeHolders().get("t/president").startsWith(h.personId() + "|"));
    }

    @Test
    void theHolderIsSavedAsAnOptionalMap() {
        LivingHistoryData d = LivingHistoryData.parse(List.of(BODY), null);
        SaveGame g = game();
        OfficeHolders.holderOf(g, d, d.body("t"), president(d), LocalDate.of(1965, 1, 1), RandomSource.seeded(1));
        assertTrue(g.getOfficeHolders().containsKey("t/president"));
        assertEquals(OfficeHolders.Holder.decode(g, g.getOfficeHolders().get("t/president")),
                OfficeHolders.holderOf(g, d, d.body("t"), president(d), LocalDate.of(1965, 2, 1), RandomSource.seeded(1)));
    }
}
