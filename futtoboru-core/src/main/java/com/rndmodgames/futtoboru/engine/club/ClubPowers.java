package com.rndmodgames.futtoboru.engine.club;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.engine.recruitment.StaffRoles;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.Ladder;

/**
 * MGR-05 (D73, docs/design/MANAGER_CAREER.md §3): the powers wired. The {@code fee}, {@code staff} and
 * {@code retained-list} decisions ask {@link ClubRoles#holderOf} who holds them at the club today: where the top post
 * holds the power, the committee's vote for it is skipped and the top post decides (the player: his own choice; an AI
 * club: the rule its AI already uses); where the committee holds it, nothing changes. Every 1888 club is below the
 * rung at which the shipped ladder gives any of the three to the top post, so seeded results do not move. The
 * player's club and every AI club ask the same way (D31). Draw-free: the holder reads its own forks of a fresh root
 * ({@link RoleTitles#roles}), so no seeded stream moves.
 */
public final class ClubPowers {

    public static final String FEE = "fee";
    public static final String STAFF = "staff";
    public static final String RETAINED_LIST = "retained-list";
    public static final String TOP_POST = "top-post";
    public static final String COMMITTEE = "committee";

    /** the powers in the order the "Who decides" panel lists them */
    public static final List<String> SHOWN = Collections.unmodifiableList(Arrays.asList("select", "tactics", "train",
            "sign", FEE, STAFF, RETAINED_LIST, "ground", "appoint"));

    /**
     * Who decides a power at a club on a date. {@code voteHeld}: the committee votes it as before (the committee or
     * an unknown holder); false when another holder decides alone.
     */
    public record Decision(String power, String holder, String proposer, boolean byTopPost, boolean voteHeld) {
    }

    private ClubPowers() {
    }

    /** @return the roles of the game (its loaded ladder, world mode and options, a root of its seed) */
    public static ClubRoles roles(SaveGame game) {
        return RoleTitles.roles(game);
    }

    /** MGR-09: @return the ladder of the loaded packs (its staff posts and their dates) */
    public static Ladder ladder() {
        return RoleTitles.ladder();
    }

    /** @return who decides the power at the club on the date, as these roles give its holder */
    public static Decision decide(ClubRoles roles, Club club, String power, LocalDate date) {
        String holder = club == null || date == null ? null : roles.holderOf(club, power, date);
        Ladder.Power p = club == null || date == null ? null : roles.ladder().power(roles.rungOf(club, date), power);
        String proposer = p != null ? p.proposer() : null;
        String shown = holder != null ? holder : COMMITTEE; // no ladder row: the committee, as before
        boolean top = TOP_POST.equals(shown);
        return new Decision(power, shown, proposer, top, COMMITTEE.equals(shown));
    }

    /** @return who decides the power at the club on the game's day */
    public static Decision decide(SaveGame game, Club club, String power) {
        LocalDate today = game != null && game.getGameDate() != null ? game.getGameDate().toLocalDate() : null;
        return decide(roles(game), club, power, today);
    }

    /** @return true when the club's top post holds the power today: the committee's vote for it is skipped */
    public static boolean topPostDecides(SaveGame game, Club club, String power) {
        return game != null && club != null && decide(game, club, power).byTopPost();
    }

    /**
     * MGR-07b: true when the player holds his club's top post: his own club, with no man appointed over him
     * ({@link StaffRoles#topPostOf}). Where he does not, the powers of the post are that man's: the callers that let
     * the player decide what the top post holds ask this, and that man decides as an AI club's top post does.
     */
    public static boolean playerIsTopPost(SaveGame game, Club club) {
        return game != null && club != null && game.getOwner() != null && club == game.getCurrentClub()
                && StaffRoles.topPostOf(game, club) == game.getOwner();
    }

    /**
     * MGR-07b: true when the power is the top post's at the player's club today and the post is held by the man
     * appointed over him (the player refused it): that man decides it, as an AI club's top post would.
     */
    public static boolean overThePlayer(SaveGame game, Club club, String power) {
        LocalDate today = game != null && game.getGameDate() != null ? game.getGameDate().toLocalDate() : null;
        return overThePlayer(game, club, power, today);
    }

    /** MGR-07b: {@link #overThePlayer(SaveGame, Club, String)} on a date (a match day). */
    public static boolean overThePlayer(SaveGame game, Club club, String power, LocalDate date) {
        if (game == null || club == null || date == null || game.getOwner() == null
                || club != game.getCurrentClub() || playerIsTopPost(game, club)) {
            return false;
        }
        return decide(roles(game), club, power, date).byTopPost();
    }

    /** @return each power the panel lists and who decides it at the club on the date */
    public static List<Decision> all(ClubRoles roles, Club club, LocalDate date) {
        List<Decision> out = new ArrayList<>();
        for (String power : SHOWN) {
            out.add(decide(roles, club, power, date));
        }
        return out;
    }

    /** @return the bundle-key form of an id ({@code retained-list} as {@code retained_list}) */
    public static String keyPart(String id) {
        return id == null ? "" : id.replace('-', '_');
    }
}
