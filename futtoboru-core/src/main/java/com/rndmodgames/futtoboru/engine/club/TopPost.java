package com.rndmodgames.futtoboru.engine.club;

import java.time.LocalDate;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.engine.recruitment.StaffRoles;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.Ladder;

/**
 * MGR-03b (D73, docs/design/MANAGER_CAREER.md §5-6): the club's top post as stored state. Every club latches the
 * highest rung it has reached ({@link Club#getRung}), so {@link ClubRoles#rungOf} never reads a lower one later (a
 * stature band that falls moves a seeded date, never the club back down the ladder). The man in the top post
 * ({@link StaffRoles#topPostOf}) carries the title of his engagement ({@link Person#getContractTitle}): his club's rung
 * when he took the post. An old save's {@code manager} loads as a {@code secretary-manager}. The player's club and
 * every AI club alike (D31). Draw-free: the rung reads its own forks of a fresh root ({@link RoleTitles#roles}), so no
 * seeded stream moves.
 */
public final class TopPost {

    /** the title an old save's {@code manager} loads with (MANAGER_CAREER §6.5) */
    public static final String LEGACY_MANAGER_TITLE = "secretary-manager";

    private TopPost() {
    }

    /**
     * The day's latch for every club and the title of every top post that has none. Idempotent; run daily (with the
     * staff posts) and on load and save.
     */
    public static void ensure(SaveGame game) {
        if (game == null || game.getAllClubs() == null || game.getGameDate() == null) {
            return;
        }
        legacyManagers(game);
        LocalDate today = game.getGameDate().toLocalDate();
        ClubRoles roles = RoleTitles.roles(game);
        for (Club club : game.getAllClubs()) {
            if (club == null || club.getId() == null) {
                continue;
            }
            String rung = latch(roles, club, today);
            Person holder = StaffRoles.topPostOf(game, club);
            if (holder != null && holder.getContractTitle() == null) {
                holder.setContractTitle(rung);
            }
        }
    }

    /**
     * Latches the club's rung on the date: the stored rung rises to it, never falls.
     *
     * @return the club's rung now (the latched one when the dates would read lower)
     */
    public static String latch(ClubRoles roles, Club club, LocalDate date) {
        String rung = roles.rungOf(club, date);
        if (rank(rung) > rank(club.getRung())) {
            club.setRung(rung);
        }
        return rung;
    }

    /** @return the club's rung on the game's day (its latch counted), for the title of a man taking the post */
    public static String rungToday(SaveGame game, Club club) {
        if (club == null) {
            return ClubRoles.BASE;
        }
        LocalDate today = game != null && game.getGameDate() != null ? game.getGameDate().toLocalDate() : null;
        return today == null ? ClubRoles.BASE : RoleTitles.roles(game).rungOf(club, today);
    }

    /** A man taking a club's top post: his engagement names the club's rung today. Other posts: nothing. */
    public static void engaged(SaveGame game, Club club, Profession post, Person man) {
        if (man != null && RoleTitles.isTopPost(post)) {
            man.setContractTitle(rungToday(game, club));
        }
    }

    /**
     * An old save's {@code manager} (the job market's post before the ladder, {@code StaffRoles}' fallback) holds the
     * title {@code secretary-manager}: the AI men in the post and a player whose profession is {@code manager}.
     */
    static void legacyManagers(SaveGame game) {
        Profession manager = DatabaseLoader.getInstance().getProfessionByDataId(Profession.MANAGER);
        if (manager == null || manager.getId() == null) {
            return;
        }
        Person owner = game.getOwner();
        if (owner != null && owner.getContractTitle() == null && owner.getPrimaryProfession() != null
                && owner.getPrimaryProfession().is(Profession.MANAGER)) {
            owner.setContractTitle(LEGACY_MANAGER_TITLE);
        }
        for (Club club : game.getAllClubs()) {
            Long id = club == null ? null : club.getStaffId(manager.getId());
            if (id == null) {
                continue;
            }
            for (Person p : game.getAllPersons()) {
                if (p != null && id.equals(p.getId())) {
                    if (p.getContractTitle() == null) {
                        p.setContractTitle(LEGACY_MANAGER_TITLE);
                    }
                    break;
                }
            }
        }
    }

    /** @return the rung's place on the ladder (0 base), -1 for none or an unknown id */
    static int rank(String rung) {
        return rung == null ? -1 : Ladder.RUNGS.indexOf(rung);
    }
}
