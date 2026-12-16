package com.rndmodgames.futtoboru.engine.committee;

import java.time.LocalDate;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.CommitteeMember;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.engine.grounds.LimitedCompanies;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.data.Ladder;

/**
 * MGR-04 (D73, docs/design/MANAGER_CAREER.md §2.2): the kind of a club's governing body. One {@link ClubCommittee}
 * per club, as before; its kind only changes the words on screen (title, roles, confidence) and names who holds the
 * chairman's casting vote ({@link Committee}). The default comes from {@code roles/ladder.json} {@code bodies} per
 * country and date (placeholder dates, D30); a limited company (GRD-03b) is always a board. AI clubs read the same.
 */
public final class CommitteeBodies {

    public static final String MEMBERS_COMMITTEE = "members-committee";
    public static final String BOARD = "board";
    public static final String COMISION_DIRECTIVA = "comision-directiva";

    private static Object cachedFor; // GameData.keyOf: never the data itself
    private static Ladder cached;

    private CommitteeBodies() {
    }

    /** @return the default kind for a club of the country on the date (members-committee when the data has none) */
    public static String defaultKind(String countryId, LocalDate date) {
        Ladder ladder = ladder();
        String kind = ladder != null && countryId != null ? ladder.bodyAt(countryId, date) : null;
        return kind != null ? kind : MEMBERS_COMMITTEE;
    }

    /** @return the default kind for the club on the game's day (1888 when there is no day, as a bare forecast) */
    public static String defaultKind(SaveGame game, Club club) {
        LocalDate day = game != null && game.getGameDate() != null ? game.getGameDate().toLocalDate()
                : LocalDate.of(1888, 9, 1);
        return defaultKind(club != null && club.getCountry() != null ? club.getCountry().getDataId() : null, day);
    }

    /**
     * @return the club's body kind: a board once incorporated (GRD-03b), else the kind kept on its committee, else
     *         (an older save) the country's default on the game's day
     */
    public static String kindOf(SaveGame game, Club club) {
        if (LimitedCompanies.isCompany(club)) {
            return BOARD;
        }
        ClubCommittee c = club != null ? club.getCommittee() : null;
        if (c != null && c.getKind() != null) {
            return c.getKind();
        }
        return defaultKind(game, club);
    }

    /**
     * FIX-REV88-C: the bundle key a club reads: {@code <key>_committee} for a club run by a members' committee when
     * the bundle has it (a President, no chairman or directors), else {@code key} (board and comision clubs unchanged).
     */
    public static String wording(SaveGame game, Club club, String key) {
        return game != null && club != null && MEMBERS_COMMITTEE.equals(kindOf(game, club))
                && com.rndmodgames.localization.LanguageModLoader.hasValue(key + "_committee") ? key + "_committee" : key;
    }

    private static synchronized Ladder ladder() {
        GameData data = DatabaseLoader.getInstance().getGameData();
        if (data == null) {
            return null;
        }
        if (GameData.keyOf(data) != cachedFor) {
            cached = Ladder.of(data);
            cachedFor = GameData.keyOf(data);
        }
        return cached;
    }

    /** The bundle prefix of the kind: {@code committee}, {@code board} or {@code comision}. */
    static String prefix(String kind) {
        if (BOARD.equals(kind)) {
            return "board";
        }
        return COMISION_DIRECTIVA.equals(kind) ? "comision" : "committee";
    }

    /** @return the bundle key of the screen's title ({0} = the club) for the kind */
    public static String titleKey(String kind) {
        return prefix(kind) + "_title";
    }

    /** @return the bundle key of the confidence row's label for the kind */
    public static String confidenceLabelKey(String kind) {
        return prefix(kind) + "_confidence";
    }

    /** @return the bundle key of the members' heading for the kind */
    public static String membersKey(String kind) {
        return prefix(kind) + "_members";
    }

    /** @return the bundle key of the confidence in words for the kind (a members' committee: {@link Committee#confidenceKey}) */
    public static String confidenceKey(String kind, int confidence) {
        String key = Committee.confidenceKey(confidence);
        return MEMBERS_COMMITTEE.equals(kind) || kind == null ? key : key.replace("committee_", prefix(kind) + "_");
    }

    /** @return the bundle key of a member's role for the kind (a members' committee: {@link Committee#roleKey}) */
    public static String roleKey(String kind, String role) {
        String key = Committee.roleKey(role);
        return MEMBERS_COMMITTEE.equals(kind) || kind == null ? key : key.replace("committee_", prefix(kind) + "_");
    }

    /** @return the member who holds the casting vote (the president or chairman), or null when the body has none */
    public static CommitteeMember chair(java.util.List<CommitteeMember> members) {
        for (CommitteeMember m : members) {
            if (CommitteeMember.PRESIDENT.equals(m.getRole())) {
                return m;
            }
        }
        return null;
    }
}
