package com.rndmodgames.futtoboru.menu;

/**
 * RF-01: the in-game screens of {@link MainMenuManager}. The numbers are the old int screen ids and must never
 * change: inbox messages store them in saves ({@code Message.actionScreen}).
 */
public enum GameScreenId {

    /** no screen (the old -1): nothing to go back to, or a stored number no screen has */
    NONE(-1),

    HOME(100),
    INBOX(200),
    PERSON_DETAILS(300),
    AUTHORITY(400),

    LEAGUE(500), // not used
    LEAGUE_DETAIL(501),
    CUP_DETAIL(502),
    CUP_PLAYOFFS(503),
    WORLD(600), // not used

    MAIN_SQUAD(1000),
    SCHEDULE(2000),
    CALENDAR(2001),    // F-15 month grid
    CLUB_INFO(3000),
    COMMITTEE(3001),   // G-05
    CANDIDATES(3002),  // R-03
    SHORTLIST(3003),   // R-05 (from Candidates)
    TRAINING(3004),    // G-09
    FINANCES(4000),
    COMPETITIONS(5000),

    MATCH_PREVIEW(10000),
    MATCH_RESULT(20000),
    MATCH_HISTORY(30000),
    HISTORY(40000),    // U-07 champions, cup winners, final tables

    // Job System Screens (v1.0)
    CLUB_BROWSER(10001),
    CLUB_DETAIL(10002),
    JOB_BOARD(10003),
    MY_APPLICATIONS(10004),
    JOB_OFFER(10005),
    NEGOTIATION(10006),

    PLAYER_DETAIL(10007),

    LEAGUE_DRAW(10008),
    CUP_DRAW(10009),

    // G-04: the retained list (from the Squad screen or the club's April letter)
    RETAINED_LIST(10010),

    // AGM-01b: the annual meeting at the end of the season (from the League's letter)
    ANNUAL_MEETING(10011),

    // AN-01: the season page (from History and at the end of the annual meeting)
    SEASON_PAGE(10012),
    // BUG-12: the men the committee would sign on 1 May (from its letter)
    SIGNING_PROPOSAL(10013),
    // TAC-04: the tactic sheet and the club's tactic library (from the team sheet and the match hub; no menu entry)
    TACTICS(10020),
    // UI-REG: registrations pending, rivals' approaches, our offers and watch trips (read-only; from the menu)
    REGISTRATIONS(50000),

    // UI-LINKS-A (LINK-03): a read-only country/nation page, reached from any nationality link (no menu entry)
    COUNTRY(50001),

    // MC-05: the governing bodies, as a tree or one body's page (from the Authority screen and any authority link; no menu entry)
    AUTHORITIES(50002),

    // POL-06: the laws of the season in words, a menu entry in every era (START65-13's letter opens it)
    LAWS(50003),

    // POL-10: the club's staff posts, who holds them, what they do (a menu entry for a manager)
    STAFF(50004),

    // H-14c: the World Cup of a 1965-66 career (from the Competitions list; no menu entry)
    WORLD_CUP(50005),

    // NAT-14a: the national desk (the player's national post: post, standing, fixtures, squad, results; a menu entry)
    NATIONAL_DESK(50006),

    // NAT-15: the national manager's squad pool (from the desk; no menu entry)
    NATIONAL_POOL(50007),
    // NAT-23: one national side's history (results, caps leaders, scorers, honours; from the national desk, no menu entry)
    NATIONAL_HISTORY(50008),
    // NAT-19: the player's international on its match day (sheet, tactics, watch or play, press, result; from the bar)
    NATIONAL_MATCH(50009),

    // REV65-13: the Transfers hub (Targets, Shortlist, Registrations, open bids; a menu entry on a role rung above the base)
    TRANSFERS(50010);

    private final int id;

    GameScreenId(int id) {
        this.id = id;
    }

    /** @return the stored number of this screen (saves keep it) */
    public int id() {
        return id;
    }

    /** @return the screen with this stored number, or {@link #NONE} for null or a number no screen has */
    public static GameScreenId fromId(Integer id) {
        if (id != null) {
            for (GameScreenId screen : values()) {
                if (screen.id == id) {
                    return screen;
                }
            }
        }
        return NONE;
    }
}
