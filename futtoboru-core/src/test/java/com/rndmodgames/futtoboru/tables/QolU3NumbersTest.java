package com.rndmodgames.futtoboru.tables;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Authority;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.FinancialSnapshot;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.finances.Money;
import com.rndmodgames.futtoboru.engine.committee.CommitteeManager;
import com.rndmodgames.futtoboru.engine.finances.FinanceForecast;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.inbox.InboxData;
import com.rndmodgames.futtoboru.tables.person.ManagerDetailsData;
import com.rndmodgames.localization.LanguageModLoader;

/** QOL2-U3: each label reads the live model value (one source). */
class QolU3NumbersTest extends BaseTest {

    private static Club club(long id) {
        Club c = new Club("Club " + id);
        c.setId(id);
        c.setPoints(0);
        c.setMatchesPlayed(0);
        c.setGoalsScored(0);
        c.setGoalsConceded(0);
        return c;
    }

    @Test
    void inboxListTitleCountsTheSameUnreadAsTheFilter() {
        List<Message> all = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            Message m = new Message();
            m.setId((long) i);
            m.setIsRead(i == 0);
            all.add(m);
        }
        int unread = InboxData.unreadCounts(all).get(InboxData.Tab.ALL);
        assertEquals(2, unread);
        assertEquals(LanguageModLoader.format("inbox_messages_count_unread", 3, unread),
                InboxData.listTitle(InboxData.filter(all, InboxData.Tab.ALL)));
    }

    @Test
    void forecastNeverSaysTheMoneyHoldsWhileOverdrawn() {
        List<FinancialSnapshot> weeks = new ArrayList<>();
        int[] balances = { -50, -30, -12 };
        for (int i = 0; i < balances.length; i++) {
            FinancialSnapshot s = new FinancialSnapshot(1L, LocalDateTime.of(1888, 9, 1, 12, 0).plusWeeks(i),
                    BigDecimal.valueOf(balances[i]));
            s.setPeriodType("WEEKLY");
            weeks.add(s);
        }
        FinanceForecast.Forecast f = FinanceForecast.of(weeks, BigDecimal.valueOf(-12), BigDecimal.valueOf(100));
        assertEquals(FinanceForecast.Kind.MENDING, f.kind());
        FinanceForecast.Forecast flat = FinanceForecast.of(weeks.subList(2, 3), BigDecimal.valueOf(-12),
                BigDecimal.valueOf(100));
        assertTrue(flat.kind() != FinanceForecast.Kind.HOLDS);
    }

    @Test
    void committeeBalanceLineNamesTheLiveBalance() {
        Club c = club(1);
        c.setClubBalance(new BigDecimal("-12.35"));
        ClubCommittee committee = new ClubCommittee();
        committee.setSeasonYear(1888);
        committee.setKeepBalancePositive(true);
        committee.setStartBalance(new BigDecimal("190.36"));
        List<String> lines = CommitteeManager.expectationLines(null, committee, c,
                com.rndmodgames.futtoboru.tables.club.CommitteeScreenTable.balanceOf(c));
        String expected = LanguageModLoader.format("committee_exp_balance_positive", Money.format(c.getClubBalance()));
        assertTrue(lines.contains(expected), lines.toString());
    }

    @Test
    void personalLeagueIsFoundThroughTheGameAndPlaceMatchesTheTable() {
        Club a = club(1);
        Club b = club(2);
        League league = new League();
        league.setName("The Football League");
        league.setLeagueClubs(new ArrayList<>(List.of(a, b)));
        Authority authority = new Authority();
        authority.setLeagues(new ArrayList<>(List.of(league)));
        SaveGame game = new SaveGame();
        game.setMainAuthority(authority);
        assertEquals(null, a.getCurrentLeague());
        ManagerDetailsData d = ManagerDetailsData.of(game, new Person(), a, LocalDateTime.of(1888, 10, 18, 0, 0));
        assertEquals(league, d.league);
        assertEquals(2, d.leagueSize);
        assertEquals(CommitteeManager.leagueOf(game, a).getLeagueClubs().size(), d.leagueSize);
    }
}
