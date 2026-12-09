package com.rndmodgames.futtoboru.engine.club;

import java.time.LocalDate;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * MGR-10 (D73, docs/design/MANAGER_CAREER.md §6.4): the post a new career starts in. A later start puts the player
 * straight into the rung his club holds on the start date ({@link ClubRoles#rungOf}): an English club in 1965 makes
 * him its Manager, an 1888 club its Secretary (Wolves: Secretary-manager, sourced). The New Game card names the post
 * and its powers ({@link PostAdvert}); at the start every club latches its rung and every top post, the player's and
 * the AI's alike (D31), takes the title of that rung ({@link TopPost}). Draw-free: the rung reads its own forks of a
 * fresh root, so nothing seeded moves.
 */
public final class StartPost {

    /** The starting post: its rung, its shown title and its powers in words. */
    public record Card(String rung, String title, String powers) {

        /** @return the card line: "Manager: Decides: the side, tactics. Proposes: staff." */
        public String line() {
            return LanguageModLoader.format("mgr10_post_line", title, powers);
        }
    }

    private StartPost() {
    }

    /** @return the post of the club's top post on the date, as these roles give it */
    public static Card of(ClubRoles roles, Club club, LocalDate date) {
        RoleTitles.Title title = RoleTitles.of(roles, club, date);
        return new Card(title.rung(), title.shown(), PostAdvert.words(PostAdvert.powers(roles, club, date)));
    }

    /**
     * @return the post the New Game card shows before the game exists: the club's rung on the start day in the chosen
     *         world mode and seed, or null without a club or a date
     */
    public static Card preview(Club club, LocalDate startDay, WorldMode mode, long seed) {
        if (club == null || startDay == null) {
            return null;
        }
        return of(new ClubRoles(RoleTitles.ladder(), mode, null, RandomSource.seeded(seed)), club, startDay);
    }

    /**
     * The start of a new career: every club latches its rung on the start day and every AI top post takes its title
     * ({@link TopPost#ensure}); the player, in a top post at a club, takes his club's rung as the title of his
     * engagement, and holds none without a club (he never held a top post).
     *
     * @return the player's starting rung, or null when he starts without a top post
     */
    public static String assign(SaveGame game) {
        if (game == null) {
            return null;
        }
        Person owner = game.getOwner();
        Club club = game.getCurrentClub();
        if (owner != null) {
            owner.setContractTitle(null); // a saved manager profile carries no post into a new world
        }
        TopPost.ensure(game);
        if (owner == null) {
            return null;
        }
        Profession profession = owner.getPrimaryProfession();
        if (club == null || !RoleTitles.isTopPost(profession)) {
            owner.setContractTitle(null);
            return null;
        }
        String rung = TopPost.rungToday(game, club);
        owner.setContractTitle(rung);
        return rung;
    }
}
