package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.kotcrab.vis.ui.widget.VisSelectBox;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.finances.ClubEconomies;
import com.rndmodgames.futtoboru.engine.finances.GatePrice;
import com.rndmodgames.futtoboru.engine.morale.Spirits;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * HL-B3b (D46): the Schedule screen (the gate book's price panel and lines, Arrange a friendly with its open
 * Saturdays and filter) and the own-man buttons of the player page (Release him, Better terms, Open to offers, A word
 * with him, the spirits row), headless on the autumn save at 1280x720. Each press asks first; nothing changes before
 * the answer.
 */
@Tag("slow")
class ScheduleAndPlayerFlowTest extends SaveScreenHarness {

    private static String t(String key) {
        return LanguageModLoader.getValue(key);
    }

    private double leaguePence() {
        Club mine = game.getCurrentClub();
        return GatePrice.pence(mine, ClubEconomies.of(game, mine, game.getGameDate().toLocalDate()),
                Match.LEAGUE_MATCH);
    }

    // ================================================================================================ schedule

    @Test
    void theScheduleShowsTheGateBookThePricePanelAndTheArrangeCardAndFits() {
        openScreen(SIZES[0][0], SIZES[0][1]);
        open(GameScreenId.SCHEDULE);
        String shown = text(stage().getRoot());
        assertTrue(shown.contains(t("gate_book_title")), "the gate book");
        assertTrue(shown.contains(t("gate_price_hint")), "the price panel's hint");
        assertTrue(shown.contains(com.rndmodgames.futtoboru.engine.fans.Supporters.gateLine(game.getCurrentClub())),
                "FAN-02: the crowd's mood and what it does to the gate");
        assertTrue(shown.contains(t("arrange_friendly")), "the arrange card");
        assertEquals(3, buttons(t("gate_price_less")).size(), "a step down for the League, the Cup and friendlies");
        assertEquals(3, buttons(t("gate_price_more")).size());
        assertNotNull(button("friendly_send"));
        assertTrue(button("friendly_send").isDisabled(), "nothing picked: nothing to send");
        assertSound("schedule");
    }

    @Test
    void aPriceStepMovesTheLeaguePriceAndTheLineSaysSo() {
        openScreen(SIZES[0][0], SIZES[0][1]);
        open(GameScreenId.SCHEDULE);
        double before = leaguePence();
        String up = buttons(t("gate_price_more")).get(0).isDisabled() ? "gate_price_less" : "gate_price_more";
        String down = "gate_price_more".equals(up) ? "gate_price_less" : "gate_price_more";
        assertFalse(buttons(t(up)).get(0).isDisabled(), "the League price can go one way");
        pressAndFrame(buttons(t(up)).get(0));
        double moved = leaguePence();
        assertTrue(moved != before, "the League price moved from " + before);
        assertSound("schedule after a price step");
        assertFalse(buttons(t(down)).get(0).isDisabled(), "and back the other way");
        pressAndFrame(buttons(t(down)).get(0));
        assertEquals(before, leaguePence(), "back where it was");
        assertSound("schedule after a second step");
    }

    @Test
    void theGateBookListsTheClubsHomeGatesAndTheFilterNarrowsIt() {
        Club mine = game.getCurrentClub();
        openScreen(SIZES[0][0], SIZES[0][1]);
        open(GameScreenId.SCHEDULE);
        List<com.badlogic.gdx.scenes.scene2d.ui.Label> lines = lines();
        int all = lines.size();
        if (all == 0) {
            assertTrue(text(stage().getRoot()).contains(t("gate_book_empty")), "an empty book says so");
            return;
        }
        // the competition filter: the last box with an "every competition" first item
        VisSelectBox<String> filter = boxStarting(t("list_filter_every_competition"));
        assertNotNull(filter, "the book's competition filter");
        assertTrue(filter.getItems().size >= 2, "a competition to filter by");
        filter.setSelectedIndex(filter.getItems().size - 1); // friendlies: always the last
        frame();
        assertTrue(lines().size() <= all, "a filter never adds lines");
        assertSound("gate book filtered");
        VisSelectBox<String> again = boxStarting(t("list_filter_every_competition"));
        again.setSelectedIndex(0);
        frame();
        assertEquals(all, lines().size(), "every competition again: the whole book");
        assertNotNull(mine);
    }

    private List<com.badlogic.gdx.scenes.scene2d.ui.Label> lines() {
        return visible(stage().getRoot(), com.badlogic.gdx.scenes.scene2d.ui.Label.class).stream()
                .filter(l -> "gate-line".equals(l.getName())).toList();
    }

    @SuppressWarnings("unchecked")
    private VisSelectBox<String> boxStarting(String first) {
        for (VisSelectBox<?> b : visible(stage().getRoot(), VisSelectBox.class)) {
            if (b.getItems().size > 0 && first.equals(String.valueOf(b.getItems().first()))) {
                return (VisSelectBox<String>) b;
            }
        }
        return null;
    }

    @Test
    void arrangingAFriendlyNeedsAnOpenSaturdayAndAnOpponentThenSends() {
        Club mine = game.getCurrentClub();
        openScreen(SIZES[0][0], SIZES[0][1]);
        open(GameScreenId.SCHEDULE);
        VisSelectBox<String> open = boxStarting(t("friendly_open_choose"));
        VisSelectBox<String> opponent = boxStarting(t("friendly_choose_opponent"));
        assertNotNull(open, "the open Saturdays");
        assertNotNull(opponent, "the opponents");
        assertTrue(open.getItems().size > 1, "the club has an open Saturday");
        assertTrue(opponent.getItems().size > 1, "and someone to play");
        TextButton send = button("friendly_send");
        assertTrue(send.isDisabled());

        open.setSelectedIndex(1);
        frame();
        assertTrue(send.isDisabled(), "a day but no opponent");
        assertFalse(text(stage().getRoot()).contains(t("select_a_date")), "the day is shown");
        // the filter: League only keeps a subset of the opponents
        VisSelectBox<String> filter = boxStarting(t("friendly_filter_all"));
        assertNotNull(filter);
        int everyone = opponent.getItems().size;
        filter.setSelectedIndex(1);
        frame();
        VisSelectBox<String> narrowed = boxStarting(t("friendly_choose_opponent"));
        assertTrue(narrowed.getItems().size <= everyone, "the League filter never adds opponents");
        filter.setSelectedIndex(0);
        frame();
        opponent = boxStarting(t("friendly_choose_opponent"));
        assertEquals(everyone, opponent.getItems().size, "all clubs again");

        opponent.setSelectedIndex(1);
        frame();
        send = button("friendly_send");
        assertFalse(send.isDisabled(), "a day and an opponent: the invitation may go");
        int proposed = mine.getProposedMatches().size();
        pressAndFrame(send);
        assertEquals(proposed + 1, mine.getProposedMatches().size(), "the invitation is in the proposed list");
        assertTrue(button("friendly_send").isDisabled(), "the form is cleared");
        assertSound("schedule after an invitation");
    }

    /**
     * ALL-01e: the manager of an Alliance club who picks his Alliance match day on the calendar is told, on the
     * arrange card, that a friendly then is fined and the match put back; the card still fits.
     */
    @Test
    void anAllianceMatchDayOnTheArrangeCardWarnsOfTheFine() {
        Club mine = game.getCurrentClub();
        com.rndmodgames.futtoboru.data.League ally = new com.rndmodgames.futtoboru.data.League();
        ally.setId(game.getIdAllocator().nextId());
        ally.setName("Football Alliance");
        ally.setDataId(com.rndmodgames.futtoboru.engine.season.FoundingRule.ALLIANCE);
        ally.setLevel(2);
        ally.setLeagueClubs(new java.util.ArrayList<>());
        game.getMainAuthority().getLeagues().add(ally);
        Club rival = null;
        for (Club c : game.getAllClubs()) {
            if (c != null && c != mine && !com.rndmodgames.futtoboru.engine.season.Leagues.lists(
                    com.rndmodgames.futtoboru.engine.season.Leagues.topOf(game, com.rndmodgames.futtoboru.engine.season.Leagues.ENGLAND_FL), c)) {
                rival = c;
                break;
            }
        }
        assertNotNull(rival);
        com.rndmodgames.futtoboru.engine.season.Leagues.join(game, ally, mine);
        com.rndmodgames.futtoboru.engine.season.Leagues.join(game, ally, rival);
        java.time.LocalDate day = game.getGameDate().toLocalDate().plusDays(3);
        while (day.getDayOfWeek() != java.time.DayOfWeek.SATURDAY) {
            day = day.plusDays(1);
        }
        Match fixture = new Match();
        fixture.setId(game.getIdAllocator().nextId());
        fixture.setMatchType(Match.LEAGUE_MATCH);
        fixture.setCompetitionId(ally.getId());
        fixture.setHomeClubId(mine.getId());
        fixture.setAwayClubId(rival.getId());
        fixture.setMatchDateTime(day.atTime(15, 0));
        mine.getScheduledMatches().add(fixture);
        rival.getScheduledMatches().add(fixture);

        openScreen(SIZES[0][0], SIZES[0][1]);
        open(GameScreenId.SCHEDULE);
        List<com.rndmodgames.futtoboru.tables.schedule.ArrangeFriendlyTable> cards = visible(stage().getRoot(),
                com.rndmodgames.futtoboru.tables.schedule.ArrangeFriendlyTable.class);
        assertEquals(1, cards.size(), "the arrange card");
        String warning = t("friendly_alliance_clash").replace("{0}", rival.getName()).substring(0, 20);
        assertFalse(text(stage().getRoot()).contains(warning), "no warning before a day is picked");
        cards.get(0).setSelectedDate(day.atStartOfDay()); // as the calendar does
        cards.get(0).updateDynamicComponents();
        frame();
        assertTrue(text(stage().getRoot()).contains(rival.getName()) && text(stage().getRoot())
                .contains(warning), "the card warns of the Alliance fine");
        assertSound("schedule on an Alliance match day");
    }

    /**
     * FIX-FLOODTIME: at a lit ground in the floodlit era the arrange card shows a weekday friendly at 19:30 (the kick-off
     * {@code Floodlights.kickOff} gives the match) and a Saturday at 15:00; the open-Saturday list says 15:00 too.
     */
    @Test
    void aWeekdayAtALitGroundShowsTheEveningKickOffAndSaturdayTheAfternoon() {
        Club mine = game.getCurrentClub();
        mine.getCommittee().getGroundBuilt().add(new com.rndmodgames.futtoboru.data.GroundWork(
                com.rndmodgames.futtoboru.engine.grounds.GroundWorks.FLOODLIGHTS, null, null, 0, 0));
        java.time.LocalDateTime before = game.getGameDate();
        game.setGameDate(java.time.LocalDateTime.of(1957, 9, 2, 4, 0));
        try {
            openScreen(SIZES[0][0], SIZES[0][1]);
            open(GameScreenId.SCHEDULE);
            List<com.rndmodgames.futtoboru.tables.schedule.ArrangeFriendlyTable> cards = visible(stage().getRoot(),
                    com.rndmodgames.futtoboru.tables.schedule.ArrangeFriendlyTable.class);
            assertEquals(1, cards.size(), "the arrange card");
            String evening = com.rndmodgames.localization.GameFormat.time(java.time.LocalTime.of(19, 30));
            String afternoon = com.rndmodgames.localization.GameFormat.time(java.time.LocalTime.of(15, 0));
            java.time.LocalDate wednesday = java.time.LocalDate.of(1957, 9, 18);
            cards.get(0).setSelectedDate(wednesday.atStartOfDay()); // as the calendar does
            cards.get(0).updateDynamicComponents();
            frame();
            assertTrue(text(stage().getRoot()).contains(cards.get(0).describeDay(wednesday)), "the day is shown");
            assertTrue(cards.get(0).describeDay(wednesday).contains(evening), "a weekday under lights: 19:30");
            java.time.LocalDate saturday = java.time.LocalDate.of(1957, 9, 21);
            cards.get(0).setSelectedDate(saturday.atStartOfDay());
            cards.get(0).updateDynamicComponents();
            frame();
            assertTrue(cards.get(0).describeDay(saturday).contains(afternoon), "a Saturday: 15:00");
            assertTrue(text(stage().getRoot()).contains(cards.get(0).describeDay(saturday)), "the Saturday is shown");
            VisSelectBox<String> openDays = boxStarting(t("friendly_open_choose"));
            assertNotNull(openDays);
            assertTrue(openDays.getItems().size > 1 && openDays.getItems().get(1).contains(afternoon),
                    "the open Saturdays carry their 15:00 kick-off");
            assertSound("schedule, lit ground, 1957");
        } finally {
            game.setGameDate(before);
            mine.getCommittee().getGroundBuilt().clear();
        }
    }

    // ============================================================================================ player page

    private Player ownMan() {
        Club mine = game.getCurrentClub();
        for (Player p : mine.getPlayers()) {
            if (p.getId() != null && p.getPerson() != null && mine.getContractForPlayer(p.getId()) != null) {
                return p;
            }
        }
        return mine.getPlayers().get(0);
    }

    private void openPlayer(Player man) {
        openScreen(SIZES[0][0], SIZES[0][1]);
        screen.menuManager.setSelectedPlayer(man);
        open(GameScreenId.PLAYER_DETAIL);
    }

    @Test
    void theOwnMansPageHasHisButtonsHisSpiritsAndFits() {
        Player man = ownMan();
        openPlayer(man);
        String shown = text(stage().getRoot());
        assertTrue(shown.contains(t("player_spirits")), "the spirits row");
        assertTrue(shown.contains(t(com.rndmodgames.futtoboru.engine.morale.SpiritsWords.word(Spirits.of(man)))),
                "his spirits in words");
        assertNotNull(button("release_button"), "Release him");
        assertNotNull(buttonStarting(t("terms_button").split("\\{")[0]), "Better terms");
        assertTrue(button("opento_button_on") != null || button("opento_button_off") != null, "Open to offers");
        assertEquals(3, ownWords(), "praise, warn and promise: a word with him");
        assertSound("own man");
    }

    private int ownWords() {
        int n = 0;
        for (String k : new String[] { "word_button_praise", "word_button_warn", "word_button_promise" }) {
            n += button(k) != null ? 1 : 0;
        }
        return n;
    }

    @Test
    void releaseHimAsksFirstCancelKeepsHimYesLetsHimGo() {
        Player man = ownMan();
        Club mine = game.getCurrentClub();
        mine.setClubBalance(new BigDecimal("500"));
        openPlayer(man);
        TextButton release = button("release_button");
        if (release.isDisabled()) { // the club would go under eleven men: the reason is on the page
            assertTrue(text(stage().getRoot()).contains(t(
                    com.rndmodgames.futtoboru.engine.contracts.MidSeasonRelease.whyNot(mine, man))), "why not");
            return;
        }
        pressAndFrame(release);
        assertTrue(dialogOpen(), "asked first");
        assertTrue(mine.getPlayers().contains(man));
        pressAndFrame(button("cancel"));
        assertTrue(mine.getPlayers().contains(man), "cancelled: he stays");
        pressAndFrame(button("release_button"));
        answerYes("release_yes");
        assertFalse(mine.getPlayers().contains(man), "he is released");
        assertEquals(GameScreenId.MAIN_SQUAD, current(), "the page of a man no longer ours gives way to the squad");
        noErrors("release");
    }

    @Test
    void betterTermsAsksFirstThenTellsHimAnswer() {
        Player man = ownMan();
        Club mine = game.getCurrentClub();
        mine.setClubBalance(new BigDecimal("500"));
        openPlayer(man);
        TextButton terms = buttonStarting(t("terms_button").split("\\{")[0]);
        assertNotNull(terms);
        if (terms.isDisabled()) {
            assertTrue(text(stage().getRoot()).contains(t(com.rndmodgames.futtoboru.engine.recruitment.BetterTerms
                    .whyNot(mine, man, game.getGameDate().toLocalDate()))), "the reason is on the page");
            return;
        }
        int wage = mine.getContractForPlayer(man.getId()).getWeeklyWage().hashCode();
        pressAndFrame(terms);
        assertTrue(dialogOpen());
        assertEquals(wage, mine.getContractForPlayer(man.getId()).getWeeklyWage().hashCode(), "nothing before the answer");
        answerYes("terms_yes");
        assertTrue(text(stage().getRoot()).contains(t("terms_title")), "his answer in a box");
        assertSound("better terms");
    }

    /** AMATEUR-PRO: the own amateur's page offers professional and semi-professional terms; each asks first */
    @Test
    void anOwnAmateurHasTheTwoPaidTermsButtonsAndEachAsksFirst() {
        Player man = ownMan();
        Club mine = game.getCurrentClub();
        mine.setClubBalance(new BigDecimal("500"));
        com.rndmodgames.futtoboru.data.PlayerContract c = mine.getContractForPlayer(man.getId());
        c.setContractType(com.rndmodgames.futtoboru.data.ContractType.AMATEUR);
        c.setWeeklyWage(BigDecimal.ZERO);
        c.setSummerWage(BigDecimal.ZERO);
        c.setWeeklyExpenses(new BigDecimal("0.1"));
        c.setRetain(null);
        c.setProApproach(null);
        openPlayer(man);
        TextButton pro = buttonStarting(t("turnpro_button_pro").split("\\{")[0]);
        TextButton semi = buttonStarting(t("turnpro_button_semi").split("\\{")[0]);
        assertNotNull(pro, "Offer professional terms");
        assertNotNull(semi, "Offer semi-professional terms");
        if (pro.isDisabled()) { // the reason is on the page
            assertTrue(text(stage().getRoot()).contains(t(com.rndmodgames.futtoboru.engine.contracts.TurnProfessional
                    .whyNot(game, mine, man, game.getGameDate().toLocalDate()))), "why not");
            return;
        }
        pressAndFrame(semi);
        assertTrue(dialogOpen(), "asked first");
        assertTrue(c.isAmateur(), "nothing before the answer");
        pressAndFrame(button("cancel"));
        assertTrue(c.isAmateur(), "cancelled: still an amateur");
        pressAndFrame(buttonStarting(t("turnpro_button_semi").split("\\{")[0]));
        answerYes("turnpro_yes");
        assertNotNull(c.getProApproach(), "he was asked (or the committee's vote stopped it): " + text(stage().getRoot()));
        noErrors("turn professional"); // (the harness closes the answer box with the click)        assertSound("turn professional");
    }

    @Test
    void openToOffersAsksThenTheButtonTurnsAroundAndTheStateIsSaid() {
        Player man = ownMan();
        Club mine = game.getCurrentClub();
        openPlayer(man);
        assertFalse(com.rndmodgames.futtoboru.engine.recruitment.OpenToOffers.isOpen(mine, man));
        pressAndFrame(button("opento_button_on"));
        assertTrue(dialogOpen());
        answerYes("opento_yes_on");
        assertTrue(com.rndmodgames.futtoboru.engine.recruitment.OpenToOffers.isOpen(mine, man), "listed");
        assertNotNull(button("opento_button_off"), "the button turns round");
        assertTrue(text(stage().getRoot()).contains(t("opento_state")), "the page says he is listed");
        pressAndFrame(button("opento_button_off"));
        answerYes("opento_yes_off");
        assertFalse(com.rndmodgames.futtoboru.engine.recruitment.OpenToOffers.isOpen(mine, man), "off the list");
        assertNotNull(button("opento_button_on"));
        assertSound("open to offers");
    }

    @Test
    void aWordWithHimAsksFirstAndTheMinuteBookKeepsAPromise() {
        Player man = ownMan();
        Club mine = game.getCurrentClub();
        openPlayer(man);
        TextButton promise = button("word_button_promise");
        TextButton praise = button("word_button_praise");
        assertNotNull(praise);
        if (praise.isDisabled() || promise.isDisabled()) {
            assertSound("a word is off"); // one word a week: the reason is shown
            return;
        }
        pressAndFrame(promise);
        assertTrue(dialogOpen(), "asked first");
        assertTrue(com.rndmodgames.futtoboru.engine.morale.Words.minuteBook(game, mine).isEmpty()
                || com.rndmodgames.futtoboru.engine.morale.Words.minuteBook(game, mine).stream()
                        .noneMatch(p -> man.getId().equals(p.getPlayerId())), "nothing before the answer");
        pressAndFrame(button("cancel"));
        pressAndFrame(button("word_button_promise"));
        answerYes("word_yes_promise");
        assertTrue(com.rndmodgames.futtoboru.engine.morale.Words.minuteBook(game, mine).stream()
                .anyMatch(p -> man.getId().equals(p.getPlayerId())), "the promise is in the minute book");
        assertTrue(text(stage().getRoot()).contains(t("word_minute_book")), "and on his page");
        assertTrue(button("word_button_praise").isDisabled(), "one word a week");
        assertSound("a word with him");
    }
}
