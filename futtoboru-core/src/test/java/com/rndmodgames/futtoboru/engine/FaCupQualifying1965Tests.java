package com.rndmodgames.futtoboru.engine;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.engine.simulation.MatchResultRecorder;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.NewCareerBuilder;
import com.rndmodgames.futtoboru.system.newgame.NewCareerChoices;

class FaCupQualifying1965Tests extends BaseTest {
    private static final long SEED = 1965L;
    static SaveGame game;
    static Competition fa;
    static CompetitionEdition edition;
    static final Map<String, List<Match>> byRound = new TreeMap<>();

    @BeforeAll
    static void play() {
        Futtoboru app = new Futtoboru(SEED);
        app.prepareNewGame(SEED, "1965-66");
        DatabaseLoader db = DatabaseLoader.getInstance();
        Season season = db.getSeasonByDataId("1965-66");
        Country england = db.getCountryByDataId("england");
        Person owner = new Person();
        owner.setName("Test");
        owner.setLastname("Secretary");
        owner.setBirthDate(LocalDateTime.of(1930, 7, 14, 0, 0));
        owner.setCountry(england);
        List<Country> selected = new ArrayList<>(List.of(england, db.getCountryByDataId("scotland")));
        game = new NewCareerBuilder(app).start(new NewCareerChoices().season(season).manager(owner)
                .countries(selected).startingCountry(england)
                .profession(db.getProfessionByDataId(Profession.MANAGER)).club(db.getClubByDataId("liverpool")).seed(SEED));
        ScriptsManager scripts = new ScriptsManager(app);
        AuthorityManager authority = new AuthorityManager(app);
        app.setScriptsManager(scripts);
        app.setGameEngine(new FuttoboruGameEngine(app, scripts, authority));
        MatchResultRecorder recorder = new MatchResultRecorder(app, app.getGameEngine().getMessageManager());
        for (Competition c : game.getAllCups()) {
            if ("fa-cup".equals(c.getDataId())) fa = c;
        }
        for (CompetitionEdition e : fa.getEditions()) {
            System.out.println("ED " + e.getName() + " data=" + e.getDataId() + " n=" + e.getParticipantClubsIds().size()
                + " ex=" + e.getExemptClubsIds().size() + " q=" + e.getQualifyingRounds() + " start=" + e.getStartDate());
        }
        for (LocalDate day = LocalDate.of(1965, 8, 1); !day.isAfter(LocalDate.of(1966, 1, 23)); day = day.plusDays(1)) {
            game.setGameDate(day.atTime(9, 0));
            authority.checkAndScheduleCupDraws();
            authority.checkCupOpenDraws();
            if (edition == null) {
                for (CompetitionEdition e : fa.getEditions()) {
                    if (e.getStartDate() != null && e.getName() != null && e.getName().contains("1965-66")) edition = e;
                }
                if (edition != null) System.out.println("OPEN " + day + " n=" + edition.getParticipantClubsIds().size()
                    + " ex=" + edition.getExemptClubsIds().size() + " q=" + edition.getQualifyingRounds());
            }
            if (edition == null) continue;
            for (Match m : today(day)) {
                EngineTestWorld.score(m, 2, 1);
                recorder.record(m);
                byRound.computeIfAbsent(String.valueOf(m.getRound()) + "@" + day, k -> new ArrayList<>()).add(m);
            }
        }
        byRound.forEach((k, v) -> System.out.println("ROUND " + k + " ties=" + v.size()));
    }

    private static List<Match> today(LocalDate day) {
        Map<Long, Match> out = new LinkedHashMap<>();
        for (Club c : game.getAllClubs()) {
            for (Match m : new ArrayList<>(c.getScheduledMatches())) {
                if (m != null && edition.getId().equals(m.getCompetitionEditionId()) && m.getHomeClubId() != null
                        && m.getAwayClubId() != null && !Boolean.TRUE.equals(m.getIsPlayed())
                        && m.getMatchDateTime() != null && !m.getMatchDateTime().toLocalDate().isAfter(day)) {
                    out.putIfAbsent(m.getId(), m);
                }
            }
        }
        return new ArrayList<>(out.values());
    }

    @AfterAll
    static void finish() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @Test
    void probe() {
    }
}
