package com.rndmodgames.futtoboru.engine.internationals;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.NewCareerBuilder;
import com.rndmodgames.futtoboru.system.newgame.NewCareerChoices;

/** FIX-NATARG-A: England's 1966 call-up (REV-NAT66) is as before in kind: men of the game's clubs, from many clubs. */
@Tag("slow")
class NatEngClubCallUpsTest extends BaseTest {

    @AfterAll
    static void reset() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @Test
    void englandsCallUpComesFromTheClubs() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
        Futtoboru app = new Futtoboru(1965L);
        app.prepareNewGame(1965L, "1965-66");
        DatabaseLoader db = DatabaseLoader.getInstance();
        Country england = db.getCountryByDataId("england");
        Person owner = new Person();
        owner.setName("Test");
        owner.setLastname("Manager");
        owner.setBirthDate(LocalDateTime.of(1925, 7, 14, 0, 0));
        owner.setCountry(england);
        SaveGame game = new NewCareerBuilder(app).start(new NewCareerChoices().season(db.getSeasonByDataId("1965-66"))
                .manager(owner).countries(new ArrayList<>(List.of(england))).startingCountry(england)
                .profession(db.getProfessionByDataId(Profession.MANAGER)).club(db.getClubByDataId("liverpool"))
                .seed(1965L));
        LocalDate day = LocalDate.of(1966, 4, 2);
        CallUps.Fixture f = new CallUps.Fixture("nateng-a-test", day, "england", "scotland", "Hampden Park, Glasgow",
                "home-championship");
        List<Club> pool = CallUps.withMen(game, NationalCapped.uniqueClubs(game, day));
        List<CallUps.Pick> picks = NationalPool.picks(game, pool, f, "england", CallUps.national(), null);
        assertTrue(picks.size() >= 11, "a full side: " + picks.size());
        Set<Club> world = java.util.Collections.newSetFromMap(new IdentityHashMap<>());
        world.addAll(ContractManager.uniqueClubs(game));
        Set<Club> from = java.util.Collections.newSetFromMap(new IdentityHashMap<>());
        for (CallUps.Pick p : picks) {
            assertFalse(NationalCapped.isHolder(p.club()));
            assertTrue(world.contains(p.club()), p.club().getName());
            assertEquals("england", NationalSelection.nationality(p.player()));
            from.add(p.club());
        }
        assertTrue(from.size() >= 4, "drawn from many clubs: " + from.size());
    }
}
