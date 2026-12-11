package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.autotest.Career1965;
import com.rndmodgames.futtoboru.data.AnnualMeetingRecord;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.LeagueStandingRow;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.recruitment.ShortlistEntry;
import com.rndmodgames.futtoboru.engine.season.AnnualMeeting;
import com.rndmodgames.futtoboru.engine.season.SeasonPage;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.tables.club.ClubActions;
import com.rndmodgames.futtoboru.tables.season.SeasonPageScreenTable;
import com.rndmodgames.futtoboru.ui.EmptyState;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * UXP-26, headless: the Club page of another club (the primary fits the relation: the next match against them, men of
 * theirs on the list, else the squad; standing, ground and money in words with stars; the chairman a link) and the
 * Season page (the verdict in words with stars, the primary reads the final table, clubs and men as links, an empty
 * state), in the 1888 save, Liverpool 1965 and Boca 1965 at 1920x1080, 2560x1440, 3840x2160 and 1280x720.
 */
@Tag("slow")
class DrillDownUxpLayoutTest extends SaveScreenHarness {

    private static final int[][] WINDOWS = { { 1920, 1080 }, { 2560, 1440 }, { 3840, 2160 }, { 1280, 720 } };

    @AfterEach
    void endCareer() {
        Career1965.finish();
    }

    private void bind(Career1965 run) {
        game = run.game;
        NewGameFixture.bind(application, game);
        application.getSession().navigation().reset();
    }

    private void use(String where, int width) {
        Actor panel = screen.contentPanel();
        float top = panel.localToStageCoordinates(new Vector2(0, panel.getHeight())).y;
        StringBuilder gaps = new StringBuilder();
        int use = ScreenUsageTest.usePercent(stage().getRoot(), stage().getWidth(), top, gaps);
        if (width == 1920 || width == 3840) {
            assertTrue(use >= ScreenUsageTest.MIN_USE_PERCENT, where + ": uses " + use + "% gaps" + gaps);
        } else if (width == 2560) {
            assertTrue(use >= ScreenUsageTest.MIN_USE_PERCENT_1440, where + ": uses " + use + "% gaps" + gaps);
        }
    }

    private void noRawKeys(String where) {
        String page = text(stage().getRoot());
        assertFalse(page.contains("uxp26_"), where + ": a raw key\n" + page);
    }

    private void showClub(int[] size, Club club) {
        application.getSession().navigation().reset();
        openScreen(size[0], size[1]);
        screen.menuManager.setSelectedClubForDetail(club);
        open(GameScreenId.CLUB_DETAIL);
    }

    private Club opponent() {
        Club own = game.getCurrentClub();
        for (Match m : own.getScheduledMatches()) {
            if (m != null && !Boolean.TRUE.equals(m.getIsPlayed())) {
                Long id = own.getId().equals(m.getHomeClubId()) ? m.getAwayClubId() : m.getHomeClubId();
                Club c = id == null ? null : game.getClubById(id);
                if (c != null && c.getPlayers() != null && !c.getPlayers().isEmpty()) {
                    return c;
                }
            }
        }
        return null;
    }

    private Club stranger(Club... not) {
        Club own = game.getCurrentClub();
        outer:
        for (Club c : game.getAllClubs()) {
            if (c == own || c.getPlayers() == null || c.getPlayers().isEmpty() || ClubActions.nextAgainst(game, c) != null) {
                continue;
            }
            for (Club n : not) {
                if (c == n) {
                    continue outer;
                }
            }
            return c;
        }
        return null;
    }

    private void clubPass(String who) {
        Club next = opponent();
        assertNotNull(next, who + ": a next opponent");
        for (int[] size : WINDOWS) {
            String where = who + " next opponent " + size[0] + "x" + size[1];
            showClub(size, next);
            VisTextButton primary = find(ClubActions.PRIMARY);
            assertNotNull(primary, where);
            String shown = primary.getText().toString();
            assertTrue(shown.contains(next.getName()), where + ": names them: " + shown);
            assertNotNull(find(ClubActions.WHY), where + ": why");
            Actor words = find(ClubActions.WORDS);
            assertNotNull(words, where + ": standing, ground and money");
            assertTrue(text(words).length() > 10, where);
            noRawKeys(where);
            assertFits(where);
            noErrors(where);
            use(where, size[0]);
            if (size[0] == 1920) {
                press(primary);
                frame();
                assertEquals(GameScreenId.MAIN_SQUAD, current(), where + ": the primary opens the team sheet");
            }
        }
        // a man of a club that is not the next opponent is on the list: the primary is "men of theirs you watch"
        Club far = stranger(next);
        assertNotNull(far, who + ": another club");
        Player man = far.getPlayers().get(0);
        ShortlistEntry entry = new ShortlistEntry(far.getId(), man.getId(), ShortlistEntry.LOCAL, ShortlistEntry.LISTED,
                game.getGameDate());
        game.getShortlist().add(entry);
        for (int[] size : WINDOWS) {
            String where = who + " watched " + size[0] + "x" + size[1];
            showClub(size, far);
            VisTextButton primary = find(ClubActions.PRIMARY);
            assertNotNull(primary, where);
            assertEquals(LanguageModLoader.format("uxp26_club_watch", ClubActions.watchedMen(game, far)), primary.getText().toString(), where);
            assertNotNull(find(ClubActions.STAFF), where + ": the staff as a link");
            noRawKeys(where);
            assertFits(where);
            noErrors(where);
            use(where, size[0]);
            if (size[0] == 1920) {
                press(primary);
                frame();
                assertEquals(GameScreenId.SHORTLIST, current(), where);
            }
        }
        game.getShortlist().remove(entry);
        for (int[] size : WINDOWS) {
            String where = who + " squad " + size[0] + "x" + size[1];
            showClub(size, far);
            VisTextButton primary = find(ClubActions.PRIMARY);
            assertNotNull(primary, where);
            if (ClubActions.watchedMen(game, far) == 0) {
                assertEquals(LanguageModLoader.getValue("uxp_club_squad"), primary.getText().toString(), where);
            }
            noRawKeys(where);
            assertFits(where);
        }
    }

    // ----------------------------------------------------------------------------------------------- season page

    private void hold() {
        Club own = game.getCurrentClub();
        List<LeagueStandingRow> table = new ArrayList<>();
        List<Club> others = new ArrayList<>(game.getAllClubs());
        others.remove(own);
        for (int i = 0; i < 10; i++) {
            Club c = i == 2 ? own : others.get(i);
            table.add(LeagueStandingRow.of(i + 1, c));
        }
        LocalDateTime at = game.getGameDate();
        LocalDateTime from = at.minusMonths(8);
        AnnualMeetingRecord r = AnnualMeeting.build(own, own.getCommittee(), null, 3, table.size(), at.getYear() - 1, from, at);
        r.setSeasonFacts(SeasonPage.facts(own, table, from, at, game));
        game.getAnnualMeetings().add(r);
    }

    private void seasonPass(String who) {
        for (int[] size : WINDOWS) {
            String where = who + " season (none) " + size[0] + "x" + size[1];
            application.getSession().navigation().reset();
            openScreen(size[0], size[1]);
            open(GameScreenId.SEASON_PAGE);
            assertNotNull(find(EmptyState.NAME), where + ": the empty state");
            assertNull(find(SeasonPageScreenTable.PRIMARY_NAME), where);
            noRawKeys(where);
        }
        hold();
        for (int[] size : WINDOWS) {
            String where = who + " season " + size[0] + "x" + size[1];
            application.getSession().navigation().reset();
            openScreen(size[0], size[1]);
            screen.menuManager.openSeasonPage(null);
            frame();
            assertEquals(GameScreenId.SEASON_PAGE, current(), where);
            VisTextButton primary = find(SeasonPageScreenTable.PRIMARY_NAME);
            assertNotNull(primary, where + ": the primary");
            assertNotNull(find(SeasonPageScreenTable.WHY_NAME), where + ": why");
            Actor verdict = find(SeasonPageScreenTable.VERDICT_NAME);
            assertNotNull(verdict, where + ": the verdict");
            assertTrue(text(verdict).contains("*") || text(verdict).contains("★") || text(verdict).length() > 12,
                    where + ": " + text(verdict));
            assertNotNull(find(SeasonPageScreenTable.CLUB_LINK_NAME), where + ": clubs are links");
            noRawKeys(where);
            assertFits(where);
            noErrors(where);
            use(where, size[0]);
            press(primary);
            frame();
            assertEquals(GameScreenId.SEASON_PAGE, current(), where + ": the primary stays on the page");
        }
    }

    private void all(String who) {
        clubPass(who);
        seasonPass(who);
    }

    @Test
    void liverpool1965() {
        bind(Career1965.start());
        all("1965 England");
    }

    @Test
    void boca1965() {
        bind(Career1965.start("1965", "argentina", "boca-juniors", List.of("argentina"), false));
        all("1965 Argentina");
    }

    @Test
    void autumn1888() {
        all("1888");
    }
}
