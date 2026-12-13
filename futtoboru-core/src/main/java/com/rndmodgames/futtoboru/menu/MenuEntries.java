package com.rndmodgames.futtoboru.menu;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * The in-game left menu, for every profession, in one list (U-04b).
 *
 * <p><b>To add a screen to the menu, add one {@link MenuEntry} to {@link #ALL}</b> (label key in the language bundles,
 * screen id, who sees it, group) and, if it has drill-down pages, map them to it in {@link #DRILL_DOWNS} so the entry
 * stays highlighted there. Nothing else needs to change for the button to appear. No UI code, so it is tested
 * headless.
 */
public final class MenuEntries {

    /** Who sees an entry. */
    public enum Audience {
        /** every profession */
        ALL,
        /** a manager with a club */
        MANAGER,
        /** no club: unemployed or retired player looking for a job */
        UNEMPLOYED,
        /** NAT-14a: the holder of a national post, with or without a club */
        NATIONAL,
        /** REV65-13: the Transfers hub: only a man with a club on a role rung above the base one (see {@link #forPosts(boolean, boolean, boolean)}) */
        HUB;

        boolean includes(boolean manager) {
            return includes(manager, false);
        }

        boolean includes(boolean manager, boolean national) {
            if (this == NATIONAL) {
                return national;
            }
            if (this == HUB) {
                return false;
            }
            return this == ALL || (this == MANAGER) == manager;
        }
    }

    /**
     * One menu button.
     *
     * @param labelKey key in {@code mods/language/BaseBundle_*.properties}
     * @param screen   the screen it opens
     * @param audience who sees it
     * @param group    entries of different groups are separated by a line
     */
    public record MenuEntry(String labelKey, GameScreenId screen, Audience audience, int group) {
    }

    private static final int GROUP_MAIN = 0;
    private static final int GROUP_MATCHES = 1;
    private static final int GROUP_CLUB = 2;
    private static final int GROUP_NATIONAL = 5;
    private static final int GROUP_JOBS = 3;
    private static final int GROUP_PERSON = 4;

    /** Every entry, in menu order. */
    public static final List<MenuEntry> ALL = List.of(
            new MenuEntry("home", GameScreenId.HOME, Audience.ALL, GROUP_MAIN),
            new MenuEntry("inbox", GameScreenId.INBOX, Audience.ALL, GROUP_MAIN),
            new MenuEntry("squad", GameScreenId.MAIN_SQUAD, Audience.MANAGER, GROUP_MAIN),
            new MenuEntry("tactics_menu", GameScreenId.TACTICS, Audience.MANAGER, GROUP_MAIN), // TB-10: the board one click away

            new MenuEntry("fixtures_menu", GameScreenId.SCHEDULE, Audience.MANAGER, GROUP_MATCHES),
            new MenuEntry("match_history", GameScreenId.MATCH_HISTORY, Audience.MANAGER, GROUP_MATCHES),
            new MenuEntry("competitions", GameScreenId.COMPETITIONS, Audience.MANAGER, GROUP_MATCHES),
            new MenuEntry("history", GameScreenId.HISTORY, Audience.ALL, GROUP_MATCHES),
            new MenuEntry("season_laws_menu", GameScreenId.LAWS, Audience.ALL, GROUP_MATCHES), // POL-06

            new MenuEntry("club_info", GameScreenId.CLUB_INFO, Audience.MANAGER, GROUP_CLUB),
            new MenuEntry("finances", GameScreenId.FINANCES, Audience.MANAGER, GROUP_CLUB),
            new MenuEntry("committee", GameScreenId.COMMITTEE, Audience.MANAGER, GROUP_CLUB),
            new MenuEntry("training", GameScreenId.TRAINING, Audience.MANAGER, GROUP_CLUB),
            new MenuEntry("staff_overview_menu", GameScreenId.STAFF, Audience.MANAGER, GROUP_CLUB), // POL-10
            new MenuEntry("transfers_menu", GameScreenId.TRANSFERS, Audience.HUB, GROUP_CLUB), // REV65-13: one entry for buying and selling
            new MenuEntry("candidates", GameScreenId.CANDIDATES, Audience.MANAGER, GROUP_CLUB),
            new MenuEntry("registrations", GameScreenId.REGISTRATIONS, Audience.MANAGER, GROUP_CLUB),

            new MenuEntry("national_desk", GameScreenId.NATIONAL_DESK, Audience.NATIONAL, GROUP_NATIONAL), // NAT-14a

            new MenuEntry("club_browser", GameScreenId.CLUB_BROWSER, Audience.UNEMPLOYED, GROUP_JOBS),
            new MenuEntry("job_board", GameScreenId.JOB_BOARD, Audience.UNEMPLOYED, GROUP_JOBS),
            new MenuEntry("my_applications", GameScreenId.MY_APPLICATIONS, Audience.UNEMPLOYED, GROUP_JOBS),

            new MenuEntry("personal_details", GameScreenId.PERSON_DETAILS, Audience.ALL, GROUP_PERSON),
            new MenuEntry("authority", GameScreenId.AUTHORITY, Audience.ALL, GROUP_PERSON));

    /** Screens reached from inside another screen, mapped to the menu entry that stays highlighted. */
    public static final Map<GameScreenId, GameScreenId> DRILL_DOWNS = Map.ofEntries(
            Map.entry(GameScreenId.LEAGUE_DETAIL, GameScreenId.COMPETITIONS),
            Map.entry(GameScreenId.CUP_DETAIL, GameScreenId.COMPETITIONS),
            Map.entry(GameScreenId.CUP_PLAYOFFS, GameScreenId.COMPETITIONS),
            Map.entry(GameScreenId.WORLD_CUP, GameScreenId.COMPETITIONS),
            Map.entry(GameScreenId.NATIONAL_POOL, GameScreenId.NATIONAL_DESK),
            Map.entry(GameScreenId.NATIONAL_HISTORY, GameScreenId.NATIONAL_DESK),
            Map.entry(GameScreenId.NATIONAL_MATCH, GameScreenId.NATIONAL_DESK),
            Map.entry(GameScreenId.PLAYER_DETAIL, GameScreenId.MAIN_SQUAD),
            Map.entry(GameScreenId.RETAINED_LIST, GameScreenId.MAIN_SQUAD),
            Map.entry(GameScreenId.SIGNING_PROPOSAL, GameScreenId.MAIN_SQUAD),
            Map.entry(GameScreenId.ANNUAL_MEETING, GameScreenId.INBOX),
            Map.entry(GameScreenId.SEASON_PAGE, GameScreenId.HISTORY),
            Map.entry(GameScreenId.SHORTLIST, GameScreenId.CANDIDATES),
            Map.entry(GameScreenId.CLUB_DETAIL, GameScreenId.CLUB_BROWSER),
            Map.entry(GameScreenId.JOB_OFFER, GameScreenId.MY_APPLICATIONS),
            Map.entry(GameScreenId.NEGOTIATION, GameScreenId.MY_APPLICATIONS),
            Map.entry(GameScreenId.LEAGUE_DRAW, GameScreenId.INBOX),
            Map.entry(GameScreenId.CUP_DRAW, GameScreenId.INBOX),
            Map.entry(GameScreenId.CALENDAR, GameScreenId.SCHEDULE), // QOL2-U4: merged into Fixtures
            Map.entry(GameScreenId.MATCH_PREVIEW, GameScreenId.SCHEDULE),
            Map.entry(GameScreenId.MATCH_RESULT, GameScreenId.SCHEDULE),
            // UI-LINKS-A (LINK-03): the country page is reached from a nationality link, most often on a person page
            Map.entry(GameScreenId.COUNTRY, GameScreenId.PERSON_DETAILS),
            // MC-05: the governing bodies are reached from the Authority screen
            Map.entry(GameScreenId.AUTHORITIES, GameScreenId.AUTHORITY));

    /**
     * FIX-PERC-NAV: screens that show one chosen subject (a man, a club, a league, an offer, a draw). The subject is
     * held by the {@link MainMenuManager} that picked it, so a manager built anew (another window size, a load) cannot
     * restore them: it opens on Home instead.
     */
    public static final java.util.Set<GameScreenId> SUBJECT_SCREENS = java.util.Set.of(GameScreenId.LEAGUE_DETAIL,
            GameScreenId.CUP_DETAIL, GameScreenId.CUP_PLAYOFFS, GameScreenId.PLAYER_DETAIL, GameScreenId.CLUB_DETAIL,
            GameScreenId.JOB_OFFER, GameScreenId.NEGOTIATION, GameScreenId.LEAGUE_DRAW, GameScreenId.CUP_DRAW);

    private MenuEntries() {
    }

    /** @return the screen a new {@link MainMenuManager} opens on: {@code last} unless its subject is gone, then Home */
    public static GameScreenId openingScreen(GameScreenId last) {
        return last == null || last == GameScreenId.NONE || SUBJECT_SCREENS.contains(last) ? GameScreenId.HOME : last;
    }

    /** @return the entries a manager ({@code true}) or a person without a club ({@code false}) sees, in order */
    public static List<MenuEntry> forProfession(boolean manager) {
        return forPosts(manager, false);
    }

    /**
     * NAT-14a: the entries for a man with a club ({@code club}) and/or a national post ({@code national}): the national
     * desk beside the club menu, or in place of it (with the job-seeker entries) when he has no club.
     */
    public static List<MenuEntry> forPosts(boolean club, boolean national) {
        return forPosts(club, national, false);
    }

    /** REV65-13: the screens the Transfers hub groups (the menu shows the hub instead of them on a role rung above the base) */
    public static final List<GameScreenId> TRANSFER_CHILDREN = List.of(GameScreenId.CANDIDATES, GameScreenId.SHORTLIST,
            GameScreenId.REGISTRATIONS);

    /**
     * REV65-13: as {@link #forPosts(boolean, boolean)}; with {@code hub} (a man with a club on a role rung above the base
     * one, {@code RoleTitles.rungOf}) one "Transfers" entry stands in for Candidates and Registrations.
     */
    public static List<MenuEntry> forPosts(boolean club, boolean national, boolean hub) {
        boolean grouped = club && hub;
        List<MenuEntry> entries = new ArrayList<>();
        for (MenuEntry entry : ALL) {
            if (entry.audience() == Audience.HUB ? grouped
                    : entry.audience().includes(club, national) && !(grouped && TRANSFER_CHILDREN.contains(entry.screen()))) {
                entries.add(entry);
            }
        }
        return Collections.unmodifiableList(entries);
    }

    /**
     * Which menu the owner sees (J-01): the club menu ({@link Audience#MANAGER}) when he works at a club, whatever
     * his post (a director or scout hired from the job board too), else the job-seeker menu. It went by the
     * profession alone: a hired director kept the job-seeker menu, a manager without a club got the club menu.
     *
     * @return true for {@code forProfession(true)}
     */
    public static boolean hasClub(SaveGame game) {
        return game != null && game.getCurrentClub() != null;
    }

    /** NAT-14a: @return true when the owner holds a national post (the national desk entry shows) */
    public static boolean hasNationalPost(SaveGame game) {
        return com.rndmodgames.futtoboru.engine.internationals.NationalJob.holds(game);
    }

    /** @return the menu entry screen to highlight while {@code screen} is shown (itself for an entry screen) */
    public static GameScreenId entryScreenFor(GameScreenId screen) {
        return DRILL_DOWNS.getOrDefault(screen, screen);
    }

    /** REV65-13: as {@link #entryScreenFor(GameScreenId)}; with the Transfers hub in the menu its children highlight it */
    public static GameScreenId entryScreenFor(GameScreenId screen, boolean hub) {
        GameScreenId entry = entryScreenFor(screen);
        return hub && (entry == GameScreenId.TRANSFERS || TRANSFER_CHILDREN.contains(entry)) ? GameScreenId.TRANSFERS : entry;
    }
}
