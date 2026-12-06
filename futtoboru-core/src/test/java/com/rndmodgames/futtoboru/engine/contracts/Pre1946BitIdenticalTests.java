package com.rndmodgames.futtoboru.engine.contracts;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.HexFormat;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/**
 * TRF-04 (D73): a career before 1946 is bit-identical to what it was before multi-season engagements. A seeded world
 * plays three rollovers (1889, 1890, 1891) and the whole saved text is digested; the digest was taken from
 * {@code develop} before the change and is pinned here, so any draw, field or wage the new rule moves fails it.
 */
class Pre1946BitIdenticalTests extends BaseTest {

    /** SHA-256 of the saved text after the three rollovers, from develop at b5bdfc4b8 (TRF-04 not yet in) */
    private static final String PINNED = "702232a155e807cda9296b08c6183b0c96d7d89c0619e4222d5a64349faaf5c8";

    @Test
    void threeRolloversBefore1946SaveExactlyAsBefore() throws Exception {
        application.setSeed(1888L);
        EngineTestWorld world = new EngineTestWorld(application, 4);
        Club mine = world.club(0);
        FollowAdviceTests.squad(world, mine, 14);
        FollowAdviceTests.squad(world, world.club(1), 14);
        Person owner = new Person();
        owner.setId(world.game.getIdAllocator().nextId());
        owner.setCurrentClubId(mine.getId());
        world.game.setOwner(owner);
        ContractManager contracts = world.engine.getContractManager();
        for (int season = 1888; season <= 1890; season++) {
            world.game.setContractsSeason(season);
            world.game.setGameDate(LocalDateTime.of(season + 1, 4, 20, 12, 0));
            contracts.rollover(season, LocalDateTime.of(season + 1, 5, 1, 4, 0));
        }
        String text = SaveCodec.encode(world.game, "pre1946", LocalDateTime.of(2000, 1, 1, 0, 0));
        String digest = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest(text.getBytes(StandardCharsets.UTF_8)));
        System.out.println("PRE1946-DIGEST " + digest + " length " + text.length());
        assertEquals(PINNED, digest);
    }
}
