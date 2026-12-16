package com.rndmodgames.futtoboru.engine.club;

import java.time.LocalDate;
import java.util.Collections;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.StaffRoles;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.data.Ladder;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * MGR-03 (D73, docs/design/MANAGER_CAREER.md §2.3, §6): the title of a club's top post on a date. The club's rung comes
 * from {@link ClubRoles#rungOf}; its words from the ladder's dated label for the club's country ({@link Ladder#label},
 * {@link Ladder#nativeLabel}): "Secretary" at an English club in 1888, "Secretary-manager" at Wolves from August 1885,
 * "Coach (entrenador)" at an Argentine club once it holds the manager's rung. Before a club reaches a rung its post
 * reads as the lower one. The player's club and every AI club read the same way (D31). Words only: the rung is
 * draw-free apart from its own forks of a fresh root, so nothing seeded moves.
 */
public final class RoleTitles {

    /** The rung of a club's top post and its words: {@code nativeLabel} is the local term, or null. */
    public record Title(String rung, String label, String nativeLabel) {

        /** @return the label with the local term after it ("Coach (entrenador)"), or the label alone */
        public String shown() {
            return nativeLabel == null || nativeLabel.isEmpty() ? label
                    : LanguageModLoader.format("role_title_native", label, nativeLabel);
        }
    }

    /** the last parsed ladder and the data it came from (the ladder changes only with the loaded packs) */
    private static Object cachedData; // GameData.keyOf: never the data itself
    private static Ladder cachedLadder;

    private RoleTitles() {
    }

    /** @return the title of the club's top post on the date, as these roles give its rung */
    public static Title of(ClubRoles roles, Club club, LocalDate date) {
        String rung = club == null || date == null ? ClubRoles.BASE : roles.rungOf(club, date);
        Ladder ladder = roles.ladder();
        if (ladder.rung(rung) == null) {
            // no ladder in the loaded packs: the 1888 word
            return new Title(rung, LanguageModLoader.getValue("role_secretary_display"), null);
        }
        String country = club != null && club.getCountry() != null ? club.getCountry().getDataId() : null;
        LocalDate on = date != null ? date : LocalDate.MIN;
        return new Title(rung, ladder.label(country, rung, on), ladder.nativeLabel(country, rung, on));
    }

    /** REV65-07: the rung of the club's top post on the game's date; {@link ClubRoles#BASE} when none is known */
    public static String rungOf(SaveGame game, Club club) {
        LocalDate date = game != null && game.getGameDate() != null ? game.getGameDate().toLocalDate() : null;
        return club == null || date == null ? ClubRoles.BASE : roles(game).rungOf(club, date);
    }

    /** @return the title of the club's top post on the game's date, in the game's world mode */
    public static Title of(SaveGame game, Club club) {
        LocalDate date = game != null && game.getGameDate() != null ? game.getGameDate().toLocalDate() : null;
        return of(roles(game), club, date);
    }

    /** @return the shown title of the club's top post today ("Secretary", "Secretary-manager", "Coach (entrenador)") */
    public static String shown(SaveGame game, Club club) {
        return of(game, club).shown();
    }

    /**
     * MGR-07b: the shown title of a man's post at the club today: the club's top post reads the club's rung
     * ({@link #shown}); a man who refused the step and kept his lower post (the player under the man appointed over
     * him) reads the rung of his own engagement ({@link Person#getContractTitle}).
     */
    public static String shownFor(SaveGame game, Club club, Person person) {
        String held = person != null ? person.getContractTitle() : null;
        if (club == null || held == null || StaffRoles.topPostOf(game, club) == person) {
            return shown(game, club);
        }
        Ladder ladder = ladder();
        if (ladder.rung(held) == null) {
            return shown(game, club);
        }
        String country = club.getCountry() != null ? club.getCountry().getDataId() : null;
        LocalDate on = game != null && game.getGameDate() != null ? game.getGameDate().toLocalDate() : LocalDate.MIN;
        return new Title(held, ladder.label(country, held, on), ladder.nativeLabel(country, held, on)).shown();
    }

    /**
     * @return the name of a post at the club as the job board and its letters show it: the club's top post (the
     *         secretary, or an old save's manager) by the club's rung today; any other post by its profession's name
     */
    public static String postName(SaveGame game, Club club, Profession profession) {
        if (profession != null && !isTopPost(profession)) {
            return profession.getName();
        }
        return shown(game, club);
    }

    /** @return true for the professions that are a club's top post: the secretary and the legacy manager */
    public static boolean isTopPost(Profession profession) {
        return profession != null && (profession.is(Profession.SECRETARY) || profession.is(Profession.MANAGER));
    }

    /** @return the roles of the game: the loaded ladder, its world mode and options, a root of its seed */
    static ClubRoles roles(SaveGame game) {
        long seed = game != null && game.getSeed() != null ? game.getSeed() : 0L;
        return new ClubRoles(ladder(), WorldOptions.worldMode(game), game != null ? game.getWorld() : null,
                RandomSource.seeded(seed));
    }

    /** @return the highest rung a club of the country may hold on the day (REV65-05: the New Career background list), or null */
    public static String ladderRungAt(String country, LocalDate day) {
        return ladder().rungAt(country, day);
    }

    /** @return the ladder of the loaded packs (parsed once per loaded data; MGR-10: the New Game card) */
    static synchronized Ladder ladder() {
        DatabaseLoader loader = DatabaseLoader.getInstance();
        GameData data = loader != null ? loader.getGameData() : null;
        if (data == null) {
            return Ladder.parse(Collections.emptyList());
        }
        if (GameData.keyOf(data) != cachedData) {
            cachedLadder = Ladder.of(data);
            cachedData = GameData.keyOf(data);
        }
        return cachedLadder;
    }
}
