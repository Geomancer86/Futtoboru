package com.rndmodgames.futtoboru.engine.committee;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.data.SeasonVerdict;
import com.rndmodgames.futtoboru.data.SeasonVerdict.Aim;
import com.rndmodgames.futtoboru.data.SeasonVerdict.Man;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.season.SeasonVerdicts;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * WK-04: the season-end verdict from a built end-of-season state: aims met and missed with a word and stars, the money
 * of the year, three men of the year each with a why, the board's word with its why; and the review stores the same
 * for an AI club (D31).
 */
@Tag("slow")
class SeasonVerdictTests extends BaseTest {

    private static final LocalDateTime FROM = LocalDateTime.of(1888, 8, 1, 0, 0);
    private static final LocalDateTime TO = LocalDateTime.of(1889, 4, 30, 0, 0);

    private SaveGame game;
    private Club club;

    private void fresh() {
        application.setSeed(1888L);
        game = NewGameFixture.newGame(application);
        for (Club c : ContractManager.uniqueClubs(game)) {
            if (c != game.getCurrentClub() && c.getPlayers() != null && c.getPlayers().size() >= 12) {
                club = c;
                break;
            }
        }
        assertNotNull(club);
        club.getPlayedMatches().clear();
    }

    /** eight League games; each row is the tenths of the slots 0..10 (slot i = the club's player i) */
    private void games(int[][] tenths) {
        for (int k = 0; k < tenths.length; k++) {
            Match m = new Match();
            m.setHomeClubId(club.getId());
            m.setAwayClubId(-1L);
            m.setMatchType(Match.LEAGUE_MATCH);
            m.setMatchDateTime(LocalDateTime.of(1888, 10, 1, 15, 0).plusDays(14L * k));
            m.setIsPlayed(true);
            m.setHomeGoals(1);
            m.setAwayGoals(0);
            TeamSheet sheet = new TeamSheet();
            StringBuilder r = new StringBuilder();
            for (int i = 0; i < 22; i++) {
                if (i < 11) {
                    sheet.setPlayerId(i, club.getPlayers().get(i).getId());
                }
                r.append(i == 0 ? "" : ",").append(i < 11 ? tenths[k][i] : 0);
            }
            m.setHomeSheet(sheet);
            m.setHomeOutIds(new ArrayList<>());
            m.setRatings(r.append(";0").toString());
            club.getPlayedMatches().add(m);
        }
    }

    private int[][] season() {
        int[][] t = new int[8][11];
        for (int k = 0; k < 8; k++) {
            for (int i = 0; i < 11; i++) {
                t[k][i] = 60;
            }
            t[k][0] = 82; // the best player
            t[k][1] = 72; // the young man
            t[k][2] = 66; // the signing
            t[k][3] = k < 4 ? 50 : 70; // improves through the year
        }
        return t;
    }

    @Test
    void threeMenOfTheYearEachWithAWhy() {
        fresh();
        games(season());
        Player young = club.getPlayers().get(1);
        young.getPerson().setBirthDate(LocalDateTime.of(1869, 5, 1, 0, 0));
        for (int i = 4; i < club.getPlayers().size(); i++) {
            club.getPlayers().get(i).getPerson().setBirthDate(LocalDateTime.of(1850, 1, 1, 0, 0));
        }
        club.getPlayers().get(0).getPerson().setBirthDate(LocalDateTime.of(1860, 1, 1, 0, 0));
        club.getPlayers().get(2).getPerson().setBirthDate(LocalDateTime.of(1860, 1, 1, 0, 0));
        club.getPlayers().get(3).getPerson().setBirthDate(LocalDateTime.of(1860, 1, 1, 0, 0));
        PlayerContract pc = club.getContractForPlayer(club.getPlayers().get(2).getId());
        pc.setStartDate(LocalDateTime.of(1888, 9, 1, 0, 0));

        ClubCommittee c = new ClubCommittee();
        c.setStartBalance(new BigDecimal("1000"));
        SeasonVerdict v = SeasonVerdicts.build(club, c, 1888, List.of(), FROM, TO, new BigDecimal("1500"), 50, 50,
                false);

        assertEquals(3, v.getMen().size(), v.getMen().toString());
        Man player = v.getMen().get(0);
        assertEquals(SeasonVerdicts.AWARD_PLAYER, player.getAward());
        assertEquals(club.getPlayers().get(0).getPerson().getName() + " " + club.getPlayers().get(0).getPerson().getLastname(),
                player.getName());
        assertEquals("wk04_why_player", player.getWhyKey());
        assertEquals("8", player.getArgs().get(1), "his games");
        assertEquals(SeasonVerdicts.AWARD_YOUNG, v.getMen().get(1).getAward());
        assertTrue(v.getMen().get(1).getName().endsWith(young.getPerson().getLastname()));
        assertEquals("19", v.getMen().get(1).getArgs().get(0), "his age on 30 April 1889");
        assertEquals(SeasonVerdicts.AWARD_SIGNING, v.getMen().get(2).getAward());

        String letter = SeasonVerdicts.letterBody(club, v);
        assertFalse(letter.contains("wk04_"), "a raw key: " + letter);
        assertTrue(letter.contains("Player of the year"), letter);
        assertTrue(letter.contains("Best signing"), letter);
    }

    @Test
    void withoutASigningTheMostImprovedManIsNamed() {
        fresh();
        games(season());
        for (Player p : club.getPlayers()) {
            p.getPerson().setBirthDate(LocalDateTime.of(1850, 1, 1, 0, 0));
        }
        club.getPlayers().get(1).getPerson().setBirthDate(LocalDateTime.of(1869, 5, 1, 0, 0));
        List<Man> men = SeasonVerdicts.build(club, new ClubCommittee(), 1888, List.of(), FROM, TO, BigDecimal.ZERO, 50,
                50, false).getMen();
        assertEquals(3, men.size(), men.toString());
        assertEquals(SeasonVerdicts.AWARD_IMPROVED, men.get(2).getAward());
        assertEquals(club.getPlayers().get(3).getPerson().getLastname(),
                men.get(2).getName().substring(men.get(2).getName().lastIndexOf(' ') + 1));
        assertEquals("wk04_why_improved", men.get(2).getWhyKey());
    }

    @Test
    void aimsAreWordedWithStarsAndTheBoardGivesItsWhy() {
        fresh();
        games(season());
        ClubCommittee c = new ClubCommittee();
        c.setStartBalance(new BigDecimal("1000"));
        c.setSecretaryId(1L);
        List<Aim> aims = List.of(new Aim(SeasonVerdicts.AIM_LEAGUE, SeasonVerdicts.leagueStars(2, 5, 12), 8, "League: 2 of 12."),
                new Aim(SeasonVerdicts.AIM_BALANCE, SeasonVerdicts.metStars(false), -5, "Balance: short."),
                new Aim(SeasonVerdicts.AIM_CUP, SeasonVerdicts.metStars(true), 3, "Cup: won two."));
        SeasonVerdict v = SeasonVerdicts.build(club, c, 1888, aims, FROM, TO, new BigDecimal("400"), 50, 56, false);

        assertEquals(5, v.getAims().get(0).getStars(), "second when the aim was fifth");
        assertEquals(2, v.getAims().get(1).getStars());
        assertEquals(1, SeasonVerdicts.leagueStars(10, 4, 12), "six places short");
        assertEquals(3, SeasonVerdicts.leagueStars(7, 12, 12), "an aim as big as the League: fair");
        assertEquals("wk04_why_aim", v.getWhyKey());
        assertEquals(SeasonVerdicts.AIM_LEAGUE, v.getWhyAim(), "the League moved the board most");
        assertTrue(v.isTermsLikely(), "confidence 56 keeps the man");

        List<SeasonVerdicts.Section> sections = SeasonVerdicts.sections(club, v);
        assertEquals(4, sections.size());
        String aimsText = String.join("\n", sections.get(0).lines());
        assertTrue(aimsText.contains("A triumph") && aimsText.contains("5 stars"), aimsText);
        assertTrue(aimsText.contains("Short of the mark") && aimsText.contains("2 stars"), aimsText);
        String money = String.join("\n", sections.get(1).lines());
        assertFalse(money.contains("wk04_"), money);
        // 1000 -> 400: the accounts of the built year hold no gates or wages, so the whole move is "fees and other"
        assertEquals(new BigDecimal("-600"), v.getTransfersNet().stripTrailingZeros().setScale(0));
        String verdict = String.join("\n", sections.get(3).lines());
        assertTrue(verdict.contains("up from") && verdict.contains("annual meeting"), verdict);

        SeasonVerdict low = SeasonVerdicts.build(club, c, 1888, aims, FROM, TO, BigDecimal.ZERO, 40, 30, false);
        assertFalse(low.isTermsLikely());
        assertTrue(String.join("\n", SeasonVerdicts.sections(club, low).get(3).lines()).contains("not sure"));
        SeasonVerdict fresh = SeasonVerdicts.build(club, c, 1888, aims, FROM, TO, BigDecimal.ZERO, 50, 50, true);
        assertEquals("wk04_why_new", fresh.getWhyKey());
    }

    @Test
    void theReviewStoresTheSameVerdictForAnAiClub() {
        fresh();
        games(season());
        ClubCommittee c = CommitteeManager.seated(game, club);
        c.setSeasonYear(1888);
        c.setTargetPosition(null);
        c.setStartBalance(club.getClubBalance());
        LocalDateTime today = LocalDateTime.of(1889, 5, 6, 9, 0);
        CommitteeManager.review(game, club, c, today, false, null);
        SeasonVerdict v = c.getVerdict();
        assertNotNull(v, "every club's review keeps its verdict (D31)");
        assertEquals(1888, v.getSeasonYear());
        assertTrue(v.getAims().stream().anyMatch(a -> SeasonVerdicts.AIM_BALANCE.equals(a.getKind())));
        assertNotNull(v.getBalanceEnd());
    }
}
