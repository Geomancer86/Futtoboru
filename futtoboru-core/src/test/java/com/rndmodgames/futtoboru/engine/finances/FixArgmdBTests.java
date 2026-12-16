package com.rndmodgames.futtoboru.engine.finances;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.jobs.TrainerHiring;
import com.rndmodgames.futtoboru.engine.messages.InboxBudget;
import com.rndmodgames.futtoboru.engine.recruitment.StaffRoles;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.BundleFragments;
import com.rndmodgames.localization.LanguageModLoader;

/** FIX-ARGMD-B: Argentine text says "coach" (FIX-FH-ARG: the post's own label, never entrenador beside Technical director); rival-trainer letters stay capped; a friendly's gate by visitor and season. */
@Tag("slow") // D111: 7 s, over the 2 s of a per-merge test
class FixArgmdBTests extends BaseTest {

    @Test
    void noArgentineTextSaysTrainer() {
        Properties en = BundleFragments.builtIn("en_uk");
        List<String> left = new ArrayList<>();
        try {
            LanguageModLoader.useCountry("argentina");
            LanguageModLoader.useRungSource(() -> "manager");
            for (String key : en.stringPropertyNames()) {
                if (key.indexOf('@') < 0 && en.getProperty(key).toLowerCase().contains("trainer")) {
                    String v = LanguageModLoader.getValue(key);
                    if (v.toLowerCase().contains("trainer")) {
                        left.add(key + "=" + v);
                    }
                }
            }
            for (String key : List.of("trainer_rival_dismissed", "trainer_rival_engaged", "trainer_rival_title",
                    "inbox_digest_rivals", "motion_kind_sack_trainer", "trainer_note_title", "msg_injury_text")) {
                assertFalse(LanguageModLoader.getValue(key).toLowerCase().contains("trainer"), key);
            }
            assertEquals("Give the coach notice", LanguageModLoader.getValue("motion_kind_sack_trainer"));
            assertEquals("Applicants for the coach's post", LanguageModLoader.getValue("training_trainer_applicants"));
        } finally {
            LanguageModLoader.useRungSource(null);
            LanguageModLoader.useCountry(null);
        }
        assertTrue(left.isEmpty(), "still a trainer in Argentina: " + left);
        assertTrue(LanguageModLoader.getValue("motion_kind_sack_trainer").contains("trainer"), "England keeps its trainer");
    }

    @Test
    void anArgentineSecretaryRungKeepsTrainerAndTheSwapIsWholeWord() {
        try {
            LanguageModLoader.useCountry("argentina");
            LanguageModLoader.useRungSource(() -> null); // 1891/1893: a British-run club, the secretary rung
            assertEquals("Give the trainer notice", LanguageModLoader.getValue("motion_kind_sack_trainer"));
            LanguageModLoader.useRungSource(() -> "manager");
            assertEquals("The coach, a coach, Coaches, trainership, coaches', Coach's",
                    LanguageModLoader.countryWords("The trainer, a trainer, Trainers, trainership, trainers', Trainer's"));
            assertEquals("a man, a train", LanguageModLoader.countryWords("a man, a train"));
        } finally {
            LanguageModLoader.useRungSource(null);
            LanguageModLoader.useCountry(null);
        }
    }

    /** FIX-FH-ARG: the trainer word of the Argentine 1967 text is the dated Coach label, not the native entrenador */
    @Test
    void theArgentineTrainerWordIsTheLadderLabelOfTheCoachPost() {
        String label = com.rndmodgames.futtoboru.engine.club.ClubPowers.ladder().label("argentina",
                com.rndmodgames.futtoboru.data.Profession.COACH, java.time.LocalDate.of(1967, 3, 5));
        try {
            LanguageModLoader.useCountry("argentina");
            LanguageModLoader.useRungSource(() -> "manager");
            assertEquals(label.toLowerCase(), LanguageModLoader.countryWords("trainer"));
            assertFalse(LanguageModLoader.getValue("msg_injury_text").toLowerCase().contains("entrenador"));
        } finally {
            LanguageModLoader.useRungSource(null);
            LanguageModLoader.useCountry(null);
        }
    }

    /** FIX-FH-ARG: an away club with no share of the gate and no guarantee gets a why line, anyone else none */
    @Test
    void anAwayTakeOfNothingSaysWhy() {
        java.math.BigDecimal z = java.math.BigDecimal.ZERO;
        java.math.BigDecimal ten = java.math.BigDecimal.TEN;
        assertEquals("pmg_take_none_why", GateFacts.awayNothingWhyKey(new GateFacts.Facts(ten, z, z, z, 0.5), false));
        assertEquals(null, GateFacts.awayNothingWhyKey(new GateFacts.Facts(ten, z, z, z, 0.5), true));
        assertEquals(null, GateFacts.awayNothingWhyKey(new GateFacts.Facts(ten, z, ten, ten, 0.5), false));
        assertTrue(LanguageModLoader.hasValue("pmg_take_none_why"));
    }

    @Test
    void rivalTrainerLettersStayInTheCapThroughAWeekOfDailyFolds() {
        application.setSeed(1888L);
        SaveGame game = NewGameFixture.newGame(application);
        LocalDateTime day = game.getGameDate();
        while (day.getDayOfWeek() != java.time.DayOfWeek.MONDAY) {
            day = day.plusDays(1);
        }
        StaffRoles.ensure(game, day, application.random());
        List<Club> rivals = new ArrayList<>();
        for (Club c : ContractManager.uniqueClubs(game)) {
            if (c != game.getCurrentClub() && TrainerHiring.canDismiss(game, c)) {
                rivals.add(c);
            }
        }
        assertTrue(rivals.size() >= 6, "rivals: " + rivals.size());
        for (int d = 0; d < 7; d++) {
            LocalDateTime today = day.plusDays(d);
            for (int i = d; i < rivals.size(); i += 7) {
                TrainerHiring.dismiss(game, rivals.get(i), today);
            }
            InboxBudget.daily(game, today.toLocalDate());
        }
        String letterTitle = LanguageModLoader.getValue("trainer_rival_title");
        long letters = game.getAllMessages().stream()
                .filter(m -> TrainerHiring.MSG_RIVAL.equals(m.getMessageType()) && letterTitle.equals(m.getTitle()))
                .count();
        assertTrue(letters <= TrainerHiring.RIVAL_LETTERS_PER_WEEK, "rival letters in a week: " + letters);
    }

    @Test
    void aFriendlyAgainstALowerDivisionSideInTheOffSeasonDrawsAFractionOfALeagueGate() {
        application.setSeed(1888L);
        SaveGame game = NewGameFixture.newGame(application);
        Club home = game.getCurrentClub();
        Club away = ContractManager.uniqueClubs(game).stream().filter(c -> c != home).findFirst().orElseThrow();
        League top = new League();
        top.setLevel(1);
        top.setPyramidId("test-pyr");
        top.setLeagueClubs(new ArrayList<>(List.of(home)));
        League low = new League();
        low.setLevel(3);
        low.setPyramidId("test-pyr");
        low.setLeagueClubs(new ArrayList<>(List.of(away)));
        home.setCurrentLeague(top);
        away.setCurrentLeague(low);
        assertEquals(FriendlyDraw.PER_LEVEL * FriendlyDraw.PER_LEVEL, FriendlyDraw.opponent(game, home, away), 1e-9);
        assertEquals(1.0, FriendlyDraw.opponent(game, away, home), 1e-9, "a bigger visitor loses nothing");

        Match friendly = new Match();
        friendly.setMatchType(Match.FRIENDLY_MATCH);
        friendly.setHomeClubId(home.getId());
        friendly.setAwayClubId(away.getId());
        friendly.setMatchDateTime(LocalDateTime.of(1888, 1, 20, 15, 0));
        assertEquals(FriendlyDraw.OFF_SEASON, FriendlyDraw.season(home, friendly), 1e-9);
        Match league = new Match();
        league.setMatchType(Match.LEAGUE_MATCH);
        league.setMatchDateTime(LocalDateTime.of(1888, 1, 10, 15, 0));
        home.getPlayedMatches().add(league);
        assertEquals(1.0, FriendlyDraw.season(home, friendly), 1e-9);
        home.getPlayedMatches().clear();

        double share = FriendlyDraw.opponent(game, home, away) * FriendlyDraw.season(home, friendly);
        int capacity = 57000;
        int leagueGate = com.rndmodgames.futtoboru.engine.simulation.MatchSimulator.gateFor(capacity, 0.5, 1.0, 1.0);
        int friendlyGate = com.rndmodgames.futtoboru.engine.simulation.MatchSimulator.gateFor(capacity, 0.5, 1.0, share,
                friendly);
        assertTrue(friendlyGate < leagueGate * 0.3 && friendlyGate > leagueGate * 0.05,
                "friendly " + friendlyGate + " v league " + leagueGate);
        assertEquals(1.0, FriendlyDraw.factor(game, league), 1e-9, "a league match is not scaled");
    }
}
