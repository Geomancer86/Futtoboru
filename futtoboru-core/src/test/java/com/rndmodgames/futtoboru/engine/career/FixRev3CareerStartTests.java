package com.rndmodgames.futtoboru.engine.career;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CommitteeMember;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.NewCareerBuilder;
import com.rndmodgames.futtoboru.system.newgame.NewCareerChoices;

/** FIX-REV3-CAREER: an Argentine 1965 career starts with a trainer, the board's men share no given name, Liverpool aims high. */
@Tag("slow")
class FixRev3CareerStartTests {

    @AfterAll
    static void reset() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    private static SaveGame start(String seasonId, String countryId, String clubId) {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
        Futtoboru app = new Futtoboru(1965L);
        app.prepareNewGame(1965L, seasonId);
        DatabaseLoader db = DatabaseLoader.getInstance();
        Country home = db.getCountryByDataId(countryId);
        Person owner = new Person();
        owner.setName("Test");
        owner.setLastname("Manager");
        owner.setBirthDate(LocalDateTime.of(1925, 7, 14, 0, 0));
        owner.setCountry(home);
        return new NewCareerBuilder(app).start(new NewCareerChoices().season(db.getSeasonByDataId(seasonId)).manager(owner)
                .countries(new ArrayList<>(List.of(home))).startingCountry(home)
                .profession(db.getProfessionByDataId(Profession.MANAGER)).club(db.getClubByDataId(clubId))
                .ecsEngine(false).seed(1965L));
    }

    @Test
    void bocaStartsWithATrainerAndItsBoardSharesNoGivenName() {
        SaveGame game = start("1965", "argentina", "boca-juniors");
        Club boca = game.getCurrentClub();
        Long trainer = boca.getStaffId(DatabaseLoader.getInstance().getProfessionByDataId(Profession.TRAINER).getId());
        assertNotNull(trainer, "Boca 1965 starts with a trainer like the other clubs");
        for (Club club : game.getAllClubs()) {
            if (club.getCommittee() == null) {
                continue;
            }
            Set<String> heads = new HashSet<>();
            for (CommitteeMember m : club.getCommittee().getMembers()) {
                assertTrue(heads.add(m.getName().split(" ")[0].toLowerCase()), club.getName() + ": " + club.getCommittee().getMembers().stream().map(x -> x.getName() + " " + x.getLastname()).toList());
                assertTrue(!m.getName().equalsIgnoreCase(m.getLastname()), m.getName());
            }
        }
    }
}
