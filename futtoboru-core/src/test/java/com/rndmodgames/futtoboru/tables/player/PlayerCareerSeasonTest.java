package com.rndmodgames.futtoboru.tables.player;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.Perception;
import com.rndmodgames.futtoboru.engine.simulation.MatchSimulator;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/**
 * HIST-01: a seeded run across the 1 May rollover on the real 1888-89 game: the matches before it are still there,
 * so a man's page has last season and this one; an AI club's man gets the same table, seen through our doubt; a save
 * keeps it all (nothing new is stored: the played matches are the source).
 */
@Tag("slow")
class PlayerCareerSeasonTest extends BaseTest {

    private long nextId = 990_000L;

    @Test
    void lastSeasonAndThisOneSurviveTheRolloverAndASave() {
        application.setSeed(1888L);
        SaveGame game = NewGameFixture.newGame(application);
        Club preston = game.getCurrentClub();
        Club villa = clubByData(game, "aston-villa");
        MatchSimulator sim = new MatchSimulator(application, RandomSource.seeded(1888L));

        for (int i = 0; i < 4; i++) {
            friendly(game, sim, preston, villa, LocalDateTime.of(1889, 3, 2, 15, 0).plusDays(7L * i));
        }
        ContractManager contracts = application.getGameEngine().getContractManager();
        LocalDateTime april = LocalDateTime.of(1889, 4, 16, 4, 0);
        game.setGameDate(april);
        contracts.afterDay(april);
        LocalDateTime may = LocalDateTime.of(1889, 5, 1, 4, 0);
        game.setGameDate(may);
        contracts.afterDay(may);
        contracts.answerProposal(null, false);
        assertEquals(Integer.valueOf(1889), game.getContractsSeason(), "the rollover ran");

        for (int i = 0; i < 3; i++) {
            friendly(game, sim, preston, villa, LocalDateTime.of(1889, 9, 7, 15, 0).plusDays(7L * i));
        }
        LocalDate today = LocalDate.of(1889, 10, 1);
        game.setGameDate(today.atTime(9, 0));

        Player ours = regular(game, preston);
        assertNotNull(ours, "a Preston man who played both sides of the rollover: " + squadCareers(game, preston, today));
        List<PlayerDetailData.CareerRow> rows = career(game, ours, today);
        assertEquals(1888, rows.get(0).season, "last season is kept: " + describe(rows));
        assertTrue(rows.get(0).apps > 0 && rows.get(0).apps <= 4, describe(rows));
        PlayerDetailData.CareerRow now = rows.get(rows.size() - 1);
        assertEquals(1889, now.season);
        assertTrue(now.current && now.apps > 0 && now.average > 0, describe(rows));
        assertEquals(0.0, PlayerDetailData.markSpread(Perception.report(game, ours, application.random())),
                "our own man: exact stars");

        Player theirs = regular(game, villa);
        assertNotNull(theirs, "a Villa man who played both seasons");
        List<PlayerDetailData.CareerRow> aiRows = career(game, theirs, today);
        assertTrue(aiRows.size() >= 2 && aiRows.get(0).club.equals(villa.getName()), describe(aiRows));
        double spread = PlayerDetailData.markSpread(Perception.report(game, theirs, application.random()));
        assertTrue(spread > 0 && spread <= PlayerDetailData.UNSEEN_SPREAD, "an AI man is seen with doubt: " + spread);

        // the save round trip: the same rows from the loaded game
        String text = SaveCodec.encode(game, "HIST-01", LocalDateTime.of(2000, 1, 1, 0, 0));
        LoadResult loaded = SaveCodec.decode(text);
        assertTrue(loaded.isLoaded(), loaded.toString());
        SaveGame back = loaded.getGame();
        assertEquals(describe(rows), describe(career(back, find(back, ours.getId()), today)));
        assertEquals(describe(aiRows), describe(career(back, find(back, theirs.getId()), today)));
    }

    private void friendly(SaveGame game, MatchSimulator sim, Club home, Club away, LocalDateTime when) {
        game.setGameDate(when.withHour(9));
        Match m = new Match();
        m.setId(nextId++);
        m.setMatchType(Match.FRIENDLY_MATCH);
        m.setHomeClubId(home.getId());
        m.setAwayClubId(away.getId());
        m.setMatchDateTime(when);
        m.setIsAccepted(true);
        assertTrue(new com.rndmodgames.futtoboru.engine.simulation.MatchResultRecorder(application,
                application.getGameEngine().getMessageManager()).play(m, sim), "played " + when);
    }

    /** a man of the club's squad today with apps in both seasons */
    private static Player regular(SaveGame game, Club club) {
        LocalDate today = game.getGameDate().toLocalDate();
        for (Player p : club.getPlayers()) {
            List<PlayerDetailData.CareerRow> rows = career(game, p, today);
            if (rows.size() >= 2 && rows.get(0).season == 1888 && rows.get(rows.size() - 1).apps > 0) {
                return p;
            }
        }
        return null;
    }

    private static List<PlayerDetailData.CareerRow> career(SaveGame game, Player p, LocalDate today) {
        return PlayerDetailData.career(game.getAllClubs(), p, squadOf(game, p), today, id -> {
            Club c = game.getClubById(id);
            return c == null ? "?" : c.getName();
        });
    }

    private static Club squadOf(SaveGame game, Player p) {
        for (Club c : game.getAllClubs()) {
            for (Player q : c.getPlayers()) {
                if (q.getId() != null && q.getId().equals(p.getId())) {
                    return c;
                }
            }
        }
        return null;
    }

    private static Player find(SaveGame game, Long id) {
        for (Club c : game.getAllClubs()) {
            for (Player q : c.getPlayers()) {
                if (id.equals(q.getId())) {
                    return q;
                }
            }
        }
        for (Player q : game.getFreeAgents()) {
            if (id.equals(q.getId())) {
                return q;
            }
        }
        throw new AssertionError("no man " + id + " in the loaded game");
    }

    private static Club clubByData(SaveGame game, String dataId) {
        for (Club c : game.getAllClubs()) {
            if (dataId.equals(c.getDataId())) {
                return c;
            }
        }
        throw new AssertionError(dataId);
    }

    private static String squadCareers(SaveGame game, Club club, LocalDate today) {
        StringBuilder sb = new StringBuilder();
        sb.append(club.getPlayedMatches().size()).append(" played; ");
        for (Player p : club.getPlayers()) {
            sb.append(p.getId()).append(describe(career(game, p, today))).append("; ");
        }
        return sb.toString();
    }

    private static String describe(List<PlayerDetailData.CareerRow> rows) {
        List<String> out = new ArrayList<>();
        for (PlayerDetailData.CareerRow r : rows) {
            out.add(r.seasonName() + " " + r.club + " " + r.apps + "/" + r.goals + "/" + r.average + (r.current ? " now" : ""));
        }
        return out.toString();
    }
}
