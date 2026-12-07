package com.rndmodgames.futtoboru.engine.foreign;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.AiSquad;
import com.rndmodgames.futtoboru.data.AiSquadMan;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.DetailUpgrade;
import com.rndmodgames.futtoboru.data.DormantMan;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.recruitment.ShortlistEntry;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.Detail;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/** LD-09: compact a league down (Full to Squads to Scores), the kept-men rule, the dormant pool and the draw-back. */
class DetailMaterialiserDownTests {

    private static final AiSquads.Names NAMES = new AiSquads.Names(List.of("Juan", "Pedro", "Luis", "Carlos"),
            List.of("Rocha", "Silva", "Cortes", "Lezcano"));
    private static final String LEAGUE = "test-t2-primera-b";
    private static final List<String> IDS = List.of("alpha", "beta", "gamma", "delta");
    private static final Long PLAYER_CLUB = 900L;
    private static final Map<String, Profession> PROFESSIONS = new HashMap<>();

    static {
        long id = 1;
        for (String p : List.of(Profession.PLAYER, Profession.COACH, Profession.PHYSIO, Profession.CHIEF_SCOUT,
                Profession.ASSISTANT_MANAGER, Profession.YOUTH_COACH)) {
            Profession prof = new Profession();
            prof.setId(id++);
            prof.setDataId(p);
            PROFESSIONS.put(p, prof);
        }
    }

    private static DetailMaterialiser.FullWorld world(int year) {
        return new DetailMaterialiser.FullWorld(LocalDate.of(year, 7, 1), c -> NAMES, PROFESSIONS::get,
                (club, post) -> true);
    }

    private static List<Club> clubs() {
        List<Club> out = new ArrayList<>();
        long id = 500;
        for (String dataId : IDS) {
            Club c = new Club();
            c.setId(id++);
            c.setDataId(dataId);
            c.setName(dataId);
            out.add(c);
        }
        return out;
    }

    private static Player player(SaveGame game, Long id) {
        for (Player p : game.getAllPlayers()) {
            if (id.equals(p.getId())) {
                return p;
            }
        }
        return null;
    }

    /** a small world raised to Full, where the player's club signed, sold to and watched men of the league */
    private record World(SaveGame game, List<Club> clubs, Long signed, Long sold, Long watched) {
    }

    private static World signedSoldWatched(long seed) {
        SaveGame game = new SaveGame();
        List<Club> clubs = clubs();
        DetailMaterialiser.raiseToFull(game, RandomSource.seeded(seed), null, LEAGUE, "1966", Detail.SCORES,
                Detail.FULL, clubs, world(1966));
        Club alpha = clubs.get(0);
        Club beta = clubs.get(1);
        Club gamma = clubs.get(2);
        // signed: alpha's third man moves to the player's club
        Player signed = alpha.getPlayers().get(2);
        alpha.getPlayers().remove(signed);
        alpha.getPlayerContracts().removeIf(k -> k.getPlayerId().equals(signed.getId()));
        signed.getPerson().setPreviousClubId(alpha.getId());
        signed.getPerson().setCurrentClubId(PLAYER_CLUB);
        // sold: one of the player's men goes to beta
        Person soldMan = new Person();
        soldMan.setName("Old");
        soldMan.setLastname("Boy");
        soldMan.setBirthDate(LocalDateTime.of(1940, 3, 3, 0, 0));
        game.assignId(soldMan);
        soldMan.setPreviousClubId(PLAYER_CLUB);
        soldMan.setCurrentClubId(beta.getId());
        game.getAllPersons().add(soldMan);
        Player sold = new Player();
        sold.setId(soldMan.getId());
        sold.setPerson(soldMan);
        sold.setPosition(Position.CENTRE_FORWARD);
        beta.getPlayers().add(sold);
        game.getAllPlayers().add(sold);
        // watched: gamma's fifth man is on the player's shortlist
        Player watched = gamma.getPlayers().get(4);
        game.getShortlist().add(new ShortlistEntry(PLAYER_CLUB, watched.getId(), ShortlistEntry.OWN,
                ShortlistEntry.LISTED, LocalDateTime.of(1966, 9, 1, 0, 0)));
        return new World(game, clubs, signed.getId(), sold.getId(), watched.getId());
    }

    private static DetailMaterialiser.Compaction down(World w) {
        return DetailMaterialiser.lowerLeague(w.game(), LEAGUE, "1967", Detail.FULL, Detail.SCORES, w.clubs(),
                DetailMaterialiser.keptBy(w.game(), PLAYER_CLUB), world(1967));
    }

    private static List<AiSquad> up(World w, long seed) {
        List<AiSquad> out = new ArrayList<>();
        DetailMaterialiser.raiseToFull(w.game(), RandomSource.seeded(seed), null, LEAGUE, "1968", Detail.SCORES,
                Detail.FULL, w.clubs(), world(1968));
        for (String id : IDS) {
            out.add(AiSquads.find(w.game(), id));
        }
        return out;
    }

    @Test
    void theDirectionsCross() {
        assertTrue(DetailMaterialiser.crossesDownFromFull(Detail.FULL, Detail.SQUADS));
        assertTrue(DetailMaterialiser.crossesDownFromFull(Detail.QUICK, Detail.SCORES));
        assertFalse(DetailMaterialiser.crossesDownFromFull(Detail.SQUADS, Detail.SCORES));
        assertTrue(DetailMaterialiser.crossesDown(Detail.SQUADS, Detail.SCORES));
        assertTrue(DetailMaterialiser.crossesDown(Detail.FULL, Detail.NAMES));
        assertFalse(DetailMaterialiser.crossesDown(Detail.FULL, Detail.SQUADS));
    }

    @Test
    void downKeepsThePlayersMenLiveAndSendsTheRestToTheDormantPool() {
        World w = signedSoldWatched(1966);
        DetailMaterialiser.Compaction c = down(w);
        SaveGame game = w.game();
        assertTrue(game.getDetailUpgrades().isEmpty(), "LD-08's labels reversed");
        for (Club club : w.clubs()) {
            assertNull(club.getStadium(), "the generated ground goes");
            for (String post : List.of(Profession.COACH, Profession.PHYSIO)) {
                assertNull(club.getStaffId(PROFESSIONS.get(post).getId()), "the generated staff go");
            }
        }
        // the signed man is the player's: untouched
        assertNotNull(player(game, w.signed()));
        assertEquals(PLAYER_CLUB, player(game, w.signed()).getPerson().getCurrentClubId());
        // the sold and watched men stay live at their clubs, in compacted squads
        assertNotNull(player(game, w.sold()));
        assertNotNull(player(game, w.watched()));
        AiSquad beta = AiSquads.find(game, "beta");
        AiSquad gamma = AiSquads.find(game, "gamma");
        assertTrue(beta.isCompacted() && gamma.isCompacted());
        assertEquals(1, beta.getMen().size());
        assertEquals(w.sold(), beta.getMen().get(0).getLiveId());
        assertEquals(1, gamma.getMen().size());
        assertEquals(w.watched(), gamma.getMen().get(0).getLiveId());
        assertNull(AiSquads.find(game, "alpha"), "nobody kept at alpha");
        assertNull(AiSquads.find(game, "delta"));
        // the rest are dormant and their records gone
        assertEquals(4 * AiSquads.SQUAD_SIZE - 1 - 1, game.getDormantMen().size(), "less the signed and watched men");
        assertEquals(c.dormant(), game.getDormantMen().size());
        assertEquals(3, game.getAllPlayers().size(), "only the three tied to the player are records");
        assertTrue(w.clubs().get(0).getPlayers().isEmpty() && w.clubs().get(3).getPlayers().isEmpty());
        assertEquals(1, w.clubs().get(1).getPlayers().size(), "beta keeps its sold man");
        assertTrue(w.clubs().get(0).getPlayerContracts().isEmpty(), "the engagements go with the records");
        for (DormantMan d : game.getDormantMen()) {
            assertNull(d.getMan().getLiveId());
            assertEquals(LEAGUE, d.getLeague());
        }
    }

    @Test
    void downThenUpKeepsThePlayersExMenAndDrawsTheDormantMenBack() {
        World w = signedSoldWatched(1966);
        List<String> alphaBefore = new ArrayList<>();
        for (AiSquadMan m : AiSquads.find(w.game(), "alpha").getMen()) {
            alphaBefore.add(m.getFirstName() + " " + m.getLastName() + " " + m.getBorn());
        }
        down(w);
        List<AiSquad> squads = up(w, 4242);
        SaveGame game = w.game();
        assertEquals(1, game.getDormantMen().size(), "every dormant man drawn back but one: beta's sold man took a place");
        assertEquals("beta", game.getDormantMen().get(0).getClubId());
        for (AiSquad s : squads) {
            assertEquals(AiSquads.SQUAD_SIZE, s.getMen().size(), s.getClubId());
            assertFalse(s.isCompacted());
        }
        // alpha: its 21 dormant men back (the signed man is the player's), one new man in the signed man's place
        AiSquad alpha = squads.get(0);
        for (int i = 0; i < AiSquads.SQUAD_SIZE - 1; i++) {
            AiSquadMan m = alpha.getMen().get(i);
            assertTrue(alphaBefore.contains(m.getFirstName() + " " + m.getLastName() + " " + m.getBorn()));
        }
        assertEquals(PLAYER_CLUB, player(game, w.signed()).getPerson().getCurrentClubId());
        // the sold and watched men are the same records, not new faces
        Club beta = w.clubs().get(1);
        Club gamma = w.clubs().get(2);
        assertSame(player(game, w.sold()), beta.getPlayers().stream().filter(p -> w.sold().equals(p.getId())).findFirst()
                .orElse(null));
        assertEquals(1, beta.getPlayers().stream().filter(p -> w.sold().equals(p.getId())).count());
        assertEquals(1, gamma.getPlayers().stream().filter(p -> w.watched().equals(p.getId())).count());
        assertEquals(AiSquads.SQUAD_SIZE, gamma.getPlayers().size(), "no double record for the watched man");
        DetailUpgrade row = DetailMaterialiser.upgradeOf(game, "gamma");
        assertTrue(row.getGeneratedMen().contains(w.watched()), "labelled afresh by the new row");
        assertEquals(AiSquads.SQUAD_SIZE, Set.copyOf(row.getGeneratedMen()).size());
    }

    @Test
    void sameSeedSameResult() {
        World a = signedSoldWatched(1966);
        World b = signedSoldWatched(1966);
        assertEquals(down(a), down(b));
        assertEquals(a.game().getDormantMen().toString(), b.game().getDormantMen().toString());
        assertEquals(up(a, 77).toString(), up(b, 77).toString());
    }

    @Test
    void theDormantPoolSurvivesASaveAndLoad() {
        SaveGame game = new SaveGame();
        List<Club> clubs = clubs();
        DetailMaterialiser.raiseLeague(game, RandomSource.seeded(5), null, LEAGUE, "1965", Detail.SCORES,
                Detail.SQUADS, IDS, c -> NAMES);
        String keptStar = "kept-star";
        AiSquad beta = AiSquads.find(game, "beta");
        beta.getMen().set(0, new AiSquadMan(keptStar, "Kept", "Star", "1941", beta.getMen().get(0).getPosition(),
                0.9, false));
        DetailMaterialiser.Compaction c = DetailMaterialiser.lowerLeague(game, LEAGUE, "1966", Detail.SQUADS,
                Detail.SCORES, clubs, (liveId, personId) -> keptStar.equals(personId), null);
        assertEquals(4 * AiSquads.SQUAD_SIZE - 1, c.dormant());
        assertEquals(1, c.kept());

        String text = SaveCodec.encode(game, "dormant", LocalDateTime.of(2000, 1, 1, 0, 0));
        LoadResult back = SaveCodec.decode(text);
        assertNotNull(back.getGame(), String.valueOf(back.getMessage()));
        SaveGame loaded = back.getGame();
        assertEquals(game.getDormantMen().toString(), loaded.getDormantMen().toString());
        assertTrue(AiSquads.find(loaded, "beta").isCompacted());
        assertEquals(text, SaveCodec.encode(loaded, "dormant", LocalDateTime.of(2000, 1, 1, 0, 0)));

        List<AiSquad> a = DetailMaterialiser.raiseLeague(game, RandomSource.seeded(9), null, LEAGUE, "1967",
                Detail.SCORES, Detail.SQUADS, IDS, x -> NAMES);
        List<AiSquad> b = DetailMaterialiser.raiseLeague(loaded, RandomSource.seeded(9), null, LEAGUE, "1967",
                Detail.SCORES, Detail.SQUADS, IDS, x -> NAMES);
        assertEquals(a.toString(), b.toString(), "a loaded world rises the same");
        assertEquals(keptStar, a.get(1).getMen().get(0).getPersonId(), "the kept man first");
        assertTrue(loaded.getDormantMen().isEmpty());
    }
}
