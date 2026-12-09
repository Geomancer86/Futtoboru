package com.rndmodgames.futtoboru.engine.messages;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.jobs.TrainerHiring;
import com.rndmodgames.futtoboru.system.newgame.Inflation;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;
import com.rndmodgames.futtoboru.tables.main.HomeDashboard;

/** FIX-ARGREV-10/19/20: digest-only rival news, the Home count of letters to answer, the advert cost scale. */
class FixArgrev09Tests extends BaseTest {

    private static final LocalDate MONDAY = LocalDate.of(1888, 10, 15);
    private EngineTestWorld world;

    @BeforeEach
    void world() {
        application.setSeed(1888L);
        world = new EngineTestWorld(application, 2);
        Person owner = new Person();
        owner.setId(world.game.getIdAllocator().nextId());
        owner.setCurrentClubId(world.club(0).getId());
        world.game.setOwner(owner);
        world.game.setGameDate(MONDAY.atTime(12, 0));
    }

    private Message letter(String type, String text) {
        Message m = new Message();
        m.setId(world.game.getIdAllocator().nextId());
        m.setTitle("t");
        m.setPlainTextMessage(text);
        m.setCategory(MessageCategory.JOB);
        m.setMessageType(type);
        m.setPriority(MessagePriority.LOW);
        m.setIsRead(false);
        m.setIsDeleted(false);
        m.setMessageTime(MONDAY.atTime(9, 0));
        world.game.getAllMessages().add(m);
        return m;
    }

    @Test
    void rivalNewsGoesToTheDigestOnlyNeverTheTray() {
        Message news = letter(TrainerHiring.MSG_RIVAL, "x");
        InboxBudget.digestOnly(world.game, news, MONDAY);
        assertTrue(Boolean.TRUE.equals(news.getIsFiled()) && Boolean.TRUE.equals(news.getIsRead()), "filed and read");
        Message digest = world.game.getAllMessages().stream()
                .filter(m -> InboxBudget.MSG_DIGEST.equals(m.getMessageType())).findFirst().orElseThrow();
        assertEquals(digest.getId(), news.getFoldedInto());
        assertFalse(Boolean.TRUE.equals(digest.getIsRead()));
        assertEquals(1, InboxBudget.foldedInto(world.game, digest).size());
    }

    @Test
    void theHomeCardCountsLettersToAnswerNotTheUnreadTotal() {
        for (int i = 0; i < 5; i++) {
            letter("AUTHORITY_ANNOUNCEMENT", "n");
        }
        ReplyMarks.mark(letter("AUTHORITY_ANNOUNCEMENT", "q"), MONDAY.plusDays(3));
        HomeDashboard d = HomeDashboard.of(world.game);
        assertEquals(6, d.getUnreadMessages());
        assertEquals(1, d.getToAnswer());
    }

    @Test
    void theAdvertCostFollowsThePriceLevelOfTheGame() {
        assertEquals(TrainerHiring.ADVERT_PENCE, TrainerHiring.advertPence(null, MONDAY));
        world.game.getWorld().put(WorldOptions.INFLATION, Inflation.HISTORICAL);
        world.game.setGameStartDate(java.time.LocalDateTime.of(1967, 1, 1, 0, 0));
        int later = TrainerHiring.advertPence(world.game, LocalDate.of(1967, 3, 1));
        assertTrue(later > 5 * TrainerHiring.ADVERT_PENCE, "a 1967 advert is not the 1888 three shillings: " + later);
    }
}
