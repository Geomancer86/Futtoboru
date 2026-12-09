package com.rndmodgames.futtoboru.engine.club;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.utils.JsonReader;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.data.Ladder;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;

/**
 * MGR-08 (D73): the powers a top-post advert lists by the club's rung, and the rule for applications across rungs (one
 * rung up or any down; two up only with standing {@link PostAdvert#STEP_UP_STANDING}).
 */
class PostAdvertTests {

    private static final Ladder SHIPPED = Ladder.parse(Arrays.asList(new JsonReader()
            .parse(new GameData.ClasspathSource("gamedata").read("core/roles/ladder.json")).child));

    private static final ClubRoles ROLES = new ClubRoles(SHIPPED, WorldMode.HISTORICAL, new HashMap<>(),
            RandomSource.seeded(1L));

    private static Club club(String id) {
        Club c = new Club(id);
        c.setId((long) id.hashCode());
        c.setDataId(id);
        Country england = new Country();
        england.setDataId("england");
        c.setCountry(england);
        c.setStature(50.0);
        return c;
    }

    private static Person man(String title, int standing) {
        Person p = new Person();
        p.setContractTitle(title);
        p.setReputation(standing);
        return p;
    }

    @Test
    void aSecretaryManagersAdvertListsWhatHeDecidesAndProposes() {
        Club wolves = club("wolverhampton-wanderers");
        PostAdvert.Powers p = PostAdvert.powers(ROLES, wolves, LocalDate.of(1888, 10, 1));
        assertEquals("secretary-manager", p.rung());
        assertTrue(p.decides().containsAll(List.of("tactics", "sign")), p.toString());
        assertTrue(p.proposes().containsAll(List.of("staff", "retained-list")), p.toString());
        assertFalse(p.decides().contains("fee"), "the committee keeps the fees");
    }

    @Test
    void beforeItsRungTheClubsPostIsASecretarysThatDecidesNothingAlone() {
        Club wolves = club("wolverhampton-wanderers");
        PostAdvert.Powers p = PostAdvert.powers(ROLES, wolves, LocalDate.of(1885, 7, 1));
        assertEquals("secretary", p.rung(), "no secretary-manager post before the club reaches the rung");
        assertTrue(p.decides().isEmpty(), p.toString());
        assertEquals(List.of("select", "sign"), p.proposes());
    }

    @Test
    void aManagerPicksTheSide() {
        Club villa = club("aston-villa");
        villa.setRung("manager");
        PostAdvert.Powers p = PostAdvert.powers(ROLES, villa, LocalDate.of(1888, 10, 1));
        assertEquals("manager", p.rung());
        assertTrue(p.decides().contains("select"), p.toString());
    }

    @Test
    void applicationsAcrossRungsFollowTheRule() {
        Person secretary = man("secretary", 40);
        assertTrue(PostAdvert.mayApply(secretary, "secretary"));
        assertTrue(PostAdvert.mayApply(secretary, "secretary-manager"), "one rung up");
        assertFalse(PostAdvert.mayApply(secretary, "manager"), "two rungs up without a name");
        assertTrue(PostAdvert.mayApply(man("secretary", PostAdvert.STEP_UP_STANDING), "manager"), "with a name");
        assertTrue(PostAdvert.mayApply(man("secretary-manager", 10), "manager"), "one rung up");
        assertTrue(PostAdvert.mayApply(man("manager", 10), "secretary"), "any rung down");
        assertTrue(PostAdvert.mayApply(man(null, 10), "manager"), "never held a top post: standing alone decides");
        assertEquals(2, PostAdvert.stepUp(secretary, "manager"));
        assertEquals(-1, PostAdvert.stepUp(man("manager", 10), "secretary-manager"));
        assertFalse(PostAdvert.mayApply(null, "secretary"));
    }
}
