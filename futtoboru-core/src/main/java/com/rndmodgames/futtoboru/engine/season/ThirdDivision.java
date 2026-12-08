package com.rndmodgames.futtoboru.engine.season;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.LeagueStandingRow;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.ReElection;
import com.rndmodgames.futtoboru.data.TestMatchSeries;
import com.rndmodgames.futtoboru.data.TestMatchTie;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * FIX-DIV3: promotion and relegation between the Football League's Second Division and its Third Division sections
 * (the Third Division of 1920-21, the Third Division North and South from 1921-22). After a season every section
 * played, each section's champion goes up to the Second Division and as many of the Second's bottom clubs go down,
 * each into a section that lost a club to promotion (the sections keep their size): the more northern relegated club
 * into the more northern section, by the latitude of the club's town ({@code rules/football-league-third-moves.json},
 * placeholder D30; geography is only the tie-break). 1920-21: one section, one up and one down; 1921-22 on: two and
 * two, as the League's tables show. No match is played.
 * <p>
 * Kept on the Second Division's edition as an automatic {@link TestMatchSeries} (ties: the Second's club, the
 * section's champion) so a save remembers the moves were made. Until they are, neither the Second Division nor a
 * section holds its annual meeting or makes its next season ({@link #blocks}). The same path for every club, the
 * player's and the AI's (D31).
 * <p>
 * C2-07 (D73): an adapter; the moves are the generic {@link PyramidSeason} step over the pyramid's level 2/3 link
 * ({@code auto} per group, {@code assign by: latitude}). C2-19 deletes it.
 */
public final class ThirdDivision {

    /** The data id prefix of the Third Division sections (football-league-third, -third-north, -third-south). */
    public static final String PREFIX = "football-league-third";
    /** The rule file with the latitudes of the clubs' towns. */
    static final String RULE = PyramidSeason.LATITUDES;

    public static final String MSG_MOVES = "THIRD_DIVISION_MOVES";

    private final Futtoboru app;

    public ThirdDivision(Futtoboru app) {
        this.app = app;
    }

    private SaveGame save() {
        return app != null ? app.getCurrentGame() : null;
    }

    /** @return true when the league is a Third Division section (by its data id) */
    public static boolean isSection(SaveGame game, League league) {
        String id = league != null ? Leagues.dataIdOf(game, league) : null;
        return id != null && id.startsWith(PREFIX);
    }

    /** @return the game's Third Division sections that are not lapsed, in the authority's order */
    public static List<League> sections(SaveGame game) {
        List<League> out = new ArrayList<>();
        for (League l : Leagues.all(game)) {
            if (!l.isLapsed() && isSection(game, l)) {
                out.add(l);
            }
        }
        return out;
    }

    // ------------------------------------------------------------------------------------------------ the rule

    /** @return the latest start year the Second Division has a final table for, or -1 */
    static int finishedYear(League second) {
        int year = -1;
        if (second == null || second.getEditions() == null) {
            return year;
        }
        for (CompetitionEdition e : second.getEditions()) {
            if (e != null && e.getStartDate() != null && !e.getFinalStandings().isEmpty()
                    && TestMatches.edition(second, e.getStartDate().getYear()) == e) {
                year = Math.max(year, e.getStartDate().getYear());
            }
        }
        return year;
    }

    /** The sections that played the season starting in {@code year} (their editions; final or not). */
    static List<CompetitionEdition> played(SaveGame game, int year, List<League> withThem) {
        List<CompetitionEdition> out = new ArrayList<>();
        for (League l : sections(game)) {
            CompetitionEdition e = TestMatches.edition(l, year);
            if (e != null) {
                out.add(e);
                if (withThem != null) {
                    withThem.add(l);
                }
            }
        }
        return out;
    }

    /**
     * @return true while the moves between the Second Division and the sections after the finished season are still
     *         to be made: no annual meeting and no next season for either
     */
    public boolean blocks(League league) {
        SaveGame game = save();
        League second = SecondDivision.of(game);
        if (game == null || league == null || second == null || (league != second && !isSection(game, league))) {
            return false;
        }
        int year = finishedYear(second);
        if (year < 0 || played(game, year, null).isEmpty()) {
            return false;
        }
        TestMatchSeries series = TestMatches.edition(second, year).getTestMatches();
        return series == null || !series.isApplied();
    }

    /** Called by the authority every day before the annual meetings: once every table is final, the clubs move. */
    public void daily(LocalDateTime now) {
        SaveGame game = save();
        League second = SecondDivision.of(game);
        if (game == null || now == null || second == null || second.isLapsed()) {
            return;
        }
        int year = finishedYear(second);
        if (year < 0) {
            return;
        }
        CompetitionEdition other = TestMatches.edition(second, year);
        if (other.getTestMatches() != null) {
            return;
        }
        List<League> sections = new ArrayList<>();
        List<CompetitionEdition> tables = played(game, year, sections);
        if (tables.isEmpty()) {
            return;
        }
        for (CompetitionEdition e : tables) {
            if (e.getFinalStandings().isEmpty()) {
                return; // a section is still being played
            }
        }
        TestMatchSeries series = moves(game, second, other, sections, tables, now);
        other.setTestMatches(series);
        apply(game, second, sections, series);
    }

    /**
     * The moves, by the generic step ({@link PyramidSeason#autoMoves}) over England's level 2/3 link of the data
     * (the pre-C2-07 rule when the data has none): each section's champion up; the Second's bottom clubs, one per
     * section that lost a club, down, paired with the sections by latitude. A tie's first club is the Second's (down),
     * its second the section's champion (up, the winner).
     */
    static TestMatchSeries moves(SaveGame game, League second, CompetitionEdition other, List<League> sections,
            List<CompetitionEdition> tables, LocalDateTime now) {
        TestMatchSeries series = new TestMatchSeries(other.getStartDate() != null ? other.getStartDate().getYear()
                : SeasonCalendar.startYearOf(now.toLocalDate(), Leagues.calendarCountry(second)));
        series.setAutomatic(true);
        List<LeagueStandingRow> bottom = other.getFinalStandings();
        String pyramid = Leagues.pyramidOf(game, second);
        PyramidSeason.Link link = PyramidSeason.autoLink(pyramid, Leagues.levelOf(game, second),
                Leagues.levelOf(game, sections.get(0)), series.getYear());
        if (link == null) {
            link = PyramidSeason.THIRD_DIVISION_DEFAULT;
        }
        List<List<LeagueStandingRow>> groups = new ArrayList<>();
        for (CompetitionEdition e : tables) {
            groups.add(e.getFinalStandings());
        }
        List<PyramidSeason.Swap<LeagueStandingRow>> swaps = PyramidSeason.autoMoves(link, bottom, groups,
                row -> latitude(game, row.getClubId()));
        for (int i = 0; i < swaps.size(); i++) {
            PyramidSeason.Swap<LeagueStandingRow> swap = swaps.get(i);
            LeagueStandingRow low = swap.down();
            LeagueStandingRow high = swap.up();
            TestMatchTie tie = new TestMatchTie(low.getClubId(),
                    low.getPosition() != null ? low.getPosition() : bottom.size() - i, high.getClubId(), 1);
            tie.setWinnerId(high.getClubId());
            tie.setVenue(Leagues.dataIdOf(game, sections.get(swap.group()))); // where the relegated club goes
            series.getTies().add(tie);
        }
        return series;
    }

    /** The pairing rule ({@code assign by: latitude}, {@link PyramidSeason#byLatitude}). */
    public static int[] assign(List<Double> clubLatitudes, List<Double> sectionLatitudes) {
        return PyramidSeason.byLatitude(clubLatitudes, sectionLatitudes);
    }

    /** The latitude of a club's town from the rule file, or NaN when it is not listed. */
    public static double latitude(String clubDataId) {
        return PyramidSeason.latitude(clubDataId);
    }

    private static double latitude(SaveGame game, Long clubId) {
        Club c = clubId != null ? game.getClubById(clubId) : null;
        return c != null ? latitude(c.getDataId()) : Double.NaN;
    }

    // ------------------------------------------------------------------------------------------------ the moves

    /** The champions join the Second Division, the relegated clubs their sections; the letters say so. */
    void apply(SaveGame game, League second, List<League> sections, TestMatchSeries series) {
        List<String> up = new ArrayList<>();
        List<String> down = new ArrayList<>();
        for (TestMatchTie tie : series.getTies()) {
            League section = sectionOf(game, sections, tie.getVenue());
            Club promoted = game.getClubById(tie.getSecondClubId());
            Club relegated = game.getClubById(tie.getFirstClubId());
            if (promoted != null) {
                Leagues.join(game, second, promoted);
            }
            if (relegated != null && section != null) {
                Leagues.join(game, section, relegated);
                dropFromVote(second, series.getYear(), relegated.getId());
            }
            up.add(name(game, tie.getSecondClubId()));
            down.add(LanguageModLoader.format("third_moves_down_line", name(game, tie.getFirstClubId()),
                    section != null ? section.getName() : String.valueOf(tie.getVenue())));
        }
        series.setApplied(true);
        Log.info(Log.ENGINE_AUTHORITY, "ThirdDivision", "Third Division moves: " + String.join(", ", up) + " up to "
                + second.getName() + "; " + String.join("; ", down));
        MessageManager messages = app != null && app.getGameEngine() != null
                ? app.getGameEngine().getMessageManager() : null;
        if (messages == null) {
            return;
        }
        String season = com.rndmodgames.futtoboru.data.Season.label(series.getYear());
        messages.deliverMessage(message(MessagePriority.NORMAL, LanguageModLoader.format("third_moves_title", season),
                LanguageModLoader.format("third_moves_text", String.join(", ", up), second.getName(),
                        String.join("; ", down))));
        Club own = game.getCurrentClub();
        TestMatchTie mine = own != null ? series.tieOf(own.getId()) : null;
        if (mine != null) {
            boolean promoted = own.getId().equals(mine.getSecondClubId());
            League section = sectionOf(game, sections, mine.getVenue());
            String sectionName = section != null ? section.getName() : String.valueOf(mine.getVenue());
            messages.deliverMessage(message(MessagePriority.URGENT,
                    LanguageModLoader.format(promoted ? "third_moves_own_up_title" : "third_moves_own_down_title",
                            own.getName(), season),
                    LanguageModLoader.format(promoted ? "third_moves_own_up_text" : "third_moves_own_down_text",
                            own.getName(), second.getName(), sectionName) + "\n\n" + whyOwn(series, mine, promoted, second, section)));
        }
    }

    /** A relegated club no longer seeks re-election to the Second Division (its place is decided). */
    private static void dropFromVote(League second, Integer year, Long clubId) {
        CompetitionEdition e = year != null ? TestMatches.edition(second, year) : null;
        ReElection vote = e != null ? e.getReElection() : null;
        if (vote != null && !vote.isHeld()) {
            vote.getRetiringIds().remove(clubId);
        }
    }

    private static League sectionOf(SaveGame game, List<League> sections, String dataId) {
        for (League l : sections) {
            if (dataId != null && dataId.equals(Leagues.dataIdOf(game, l))) {
                return l;
            }
        }
        return null;
    }

    /** FIX-SQUADTARGET: the why line of the player's own move: the rule and the table place. */
    private static String whyOwn(TestMatchSeries series, TestMatchTie mine, boolean promoted, League second,
            League section) {
        int n = series.getTies().size();
        if (promoted) {
            int size = Math.max(1, section != null && section.getLeagueClubs() != null ? section.getLeagueClubs().size() : 1);
            return MoveWhy.line("move_why_third_up", 0, Math.max(1, mine.getSecondPlace()), size);
        }
        int size = Math.max(1, second.getLeagueClubs().size());
        return MoveWhy.line("move_why_down" + (n == 1 ? "_one" : ""), n == 1 ? 0 : n, Math.max(1, mine.getFirstPlace()), size);
    }

    private static String name(SaveGame game, Long id) {
        Club c = id != null ? game.getClubById(id) : null;
        return c != null ? c.getName() : String.valueOf(id);
    }

    private static Message message(MessagePriority priority, String title, String text) {
        Message m = new Message();
        m.setCategory(MessageCategory.AUTHORITY);
        m.setMessageType(MSG_MOVES);
        m.setPriority(priority);
        m.setTitle(title);
        m.setPlainTextMessage(text);
        m.setIsRead(false);
        m.setIsDeleted(false);
        return m;
    }
}
