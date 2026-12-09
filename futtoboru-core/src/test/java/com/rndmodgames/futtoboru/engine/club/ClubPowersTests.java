package com.rndmodgames.futtoboru.engine.club;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.data.Ladder;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;

/**
 * MGR-05 (D73, MANAGER_CAREER §3): {@link ClubPowers} reads the holder of {@code fee}, {@code staff} and
 * {@code retained-list} from {@link ClubRoles#holderOf}: the top post decides alone (no vote) where he holds the
 * power, the committee votes as before where it does; every 1888 club leaves all three to the committee.
 */
class ClubPowersTests {

    private static JsonValue shippedJson() {
        return new JsonReader().parse(new GameData.ClasspathSource("gamedata").read("core/roles/ladder.json"));
    }

    private static Ladder ladder(JsonValue root) {
        List<JsonValue> records = new ArrayList<>();
        for (JsonValue v = root.child; v != null; v = v.next) {
            records.add(v);
        }
        return Ladder.parse(records);
    }

    /** the shipped ladder with the secretary-manager's {@code fee} given to the top post (a Sandbox-style world) */
    private static Ladder feeToTopPost() {
        JsonValue root = shippedJson();
        for (JsonValue rung = root.child.get("rungs").child; rung != null; rung = rung.next) {
            if (!"secretary-manager".equals(rung.getString("id"))) {
                continue;
            }
            for (JsonValue p = rung.get("powers").child; p != null; p = p.next) {
                if ("fee".equals(p.getString("power"))) {
                    p.get("holder").set("top-post");
                }
            }
        }
        return ladder(root);
    }

    private static Club club(String id) {
        Club c = new Club(id);
        c.setId((long) id.hashCode());
        c.setDataId(id);
        Country k = new Country();
        k.setDataId("england");
        c.setCountry(k);
        c.setStature(50.0);
        return c;
    }

    private static ClubRoles roles(Ladder ladder) {
        return new ClubRoles(ladder, WorldMode.HISTORICAL, new HashMap<>(), RandomSource.seeded(1888L));
    }

    @Test
    void aSecretaryManagerWhoHoldsTheFeeDecidesItWithNoVote() {
        ClubRoles r = roles(feeToTopPost());
        Club wolves = club("wolverhampton-wanderers"); // secretary-manager from August 1885 (sourced)
        LocalDate day = LocalDate.of(1889, 1, 5);
        assertEquals("secretary-manager", r.rungOf(wolves, day));
        ClubPowers.Decision fee = ClubPowers.decide(r, wolves, ClubPowers.FEE, day);
        assertEquals(ClubPowers.TOP_POST, fee.holder());
        assertTrue(fee.byTopPost());
        assertFalse(fee.voteHeld(), "the committee's vote is skipped");
    }

    @Test
    void aCommitteeClubVotesAsBefore() {
        ClubRoles r = roles(feeToTopPost());
        Club wolves = club("wolverhampton-wanderers");
        LocalDate before = LocalDate.of(1885, 1, 1); // still a secretary: the committee holds the fee
        ClubPowers.Decision fee = ClubPowers.decide(r, wolves, ClubPowers.FEE, before);
        assertEquals(ClubPowers.COMMITTEE, fee.holder());
        assertFalse(fee.byTopPost());
        assertTrue(fee.voteHeld());
    }

    @Test
    void everyClubOf1888LeavesTheThreePowersToTheCommittee() {
        ClubRoles r = roles(ladder(shippedJson()));
        LocalDate day = LocalDate.of(1888, 9, 8);
        for (String id : new String[] { "wolverhampton-wanderers", "stoke", "aston-villa", "preston-north-end",
                "everton", "accrington" }) {
            for (String power : new String[] { ClubPowers.FEE, ClubPowers.STAFF, ClubPowers.RETAINED_LIST }) {
                ClubPowers.Decision d = ClubPowers.decide(r, club(id), power, day);
                assertTrue(d.voteHeld(), id + " " + power);
                assertFalse(d.byTopPost(), id + " " + power);
            }
        }
    }

    @Test
    void atTheManagersRungTheTopPostHoldsStaffAndTheRetainedListButTheBoardKeepsTheFee() {
        ClubRoles r = roles(ladder(shippedJson()));
        Club wolves = club("wolverhampton-wanderers");
        LocalDate manager = r.rungFrom(wolves, "manager");
        assertTrue(ClubPowers.decide(r, wolves, ClubPowers.STAFF, manager).byTopPost());
        assertTrue(ClubPowers.decide(r, wolves, ClubPowers.RETAINED_LIST, manager).byTopPost());
        assertTrue(ClubPowers.decide(r, wolves, ClubPowers.FEE, manager).voteHeld());
        assertEquals(ClubPowers.SHOWN.size(), ClubPowers.all(r, wolves, manager).size());
    }

    @Test
    void anEmptyLadderLeavesEveryPowerToTheCommittee() {
        ClubRoles r = roles(Ladder.parse(new ArrayList<>()));
        ClubPowers.Decision d = ClubPowers.decide(r, club("everton"), ClubPowers.STAFF, LocalDate.of(1888, 9, 8));
        assertEquals(ClubPowers.COMMITTEE, d.holder());
        assertTrue(d.voteHeld());
    }
}
