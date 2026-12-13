package com.rndmodgames.futtoboru.engine.club;

import java.util.ArrayList;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CommitteeMember;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * START65-09 (docs/design/START_1965.md): a start season whose squads name their posts (the 1965-66 pack's
 * {@code manager} and {@code president}, people.json records: sourced, or placeholders labelled D30) sets every club up
 * with them, the player's club and the AI's alike (D31).
 *
 * <ul>
 * <li>{@link #topPosts}: the squad's manager holds the club's top post (the {@code secretary} slot of
 * {@code StaffRoles}; its title is the club's rung, {@code TopPost}: "Manager" for an English club in 1965). The
 * player's own club keeps the player in it (the data's man is not engaged). Run before the first day's staff, so no
 * man is generated for a post the data fills.</li>
 * <li>{@link #chairmen}: the squad's president is the committee's president (chairman, casting vote). Run after the
 * committees exist; only the name and birth year change, nothing seeded moves.</li>
 * </ul>
 * A season without these fields (every pack before 1965) changes nothing. Draw-free.
 */
public final class PackPosts {

    private PackPosts() {
    }

    /** @return how many clubs took the squad's manager into their top post */
    public static int topPosts(SaveGame game) {
        if (game == null || game.getAllClubs() == null) {
            return 0;
        }
        DatabaseLoader db = DatabaseLoader.getInstance();
        Profession post = db.getProfessionByDataId(Profession.SECRETARY);
        if (post == null || post.getId() == null) {
            return 0;
        }
        if (game.getAllPersons() == null) {
            game.setAllPersons(new ArrayList<>());
        }
        Club mine = game.getCurrentClub();
        int placed = 0;
        for (Club club : game.getAllClubs()) {
            DatabaseLoader.SquadPosts posts = club == null ? null : db.getSquadPosts(club.getDataId());
            Person man = posts == null ? null : posts.manager();
            if (man == null || club == mine || club.getId() == null || club.getStaffId(post.getId()) != null
                    || man.getId() == null || engagedElsewhere(game, man, club)) {
                continue;
            }
            man.setPrimaryProfession(post);
            man.setCurrentClubId(club.getId());
            man.setCurrentCountry(club.getCountry() != null ? club.getCountry() : man.getCountry());
            man.setContractTitle(null); // TopPost titles him with the club's rung on the start day
            if (!game.getAllPersons().contains(man)) {
                game.getAllPersons().add(man);
            }
            club.setStaffId(post.getId(), man.getId());
            placed++;
        }
        return placed;
    }

    /** a man the data names at two clubs holds the first post only */
    private static boolean engagedElsewhere(SaveGame game, Person man, Club club) {
        return man.getCurrentClubId() != null && !man.getCurrentClubId().equals(club.getId())
                && game.getAllPersons().contains(man);
    }

    private static boolean sharesName(CommitteeMember a, CommitteeMember b) {
        String ga = a.getName() == null ? "" : a.getName().split(" ")[0], gb = b.getName() == null ? "" : b.getName().split(" ")[0];
        return ga.equalsIgnoreCase(gb) || (a.getLastname() != null && a.getLastname().equalsIgnoreCase(b.getLastname()));
    }

    /** @return how many committees took the squad's president as their chairman */
    public static int chairmen(SaveGame game) {
        if (game == null || game.getAllClubs() == null) {
            return 0;
        }
        DatabaseLoader db = DatabaseLoader.getInstance();
        int named = 0;
        for (Club club : game.getAllClubs()) {
            DatabaseLoader.SquadPosts posts = club == null ? null : db.getSquadPosts(club.getDataId());
            Person chairman = posts == null ? null : posts.president();
            CommitteeMember president = chairman == null || club.getCommittee() == null ? null
                    : club.getCommittee().member(CommitteeMember.PRESIDENT);
            if (president == null) {
                continue;
            }
            president.setName(chairman.getName());
            president.setLastname(chairman.getLastname());
            if (chairman.getBirthDate() != null) {
                president.setBirthYear(chairman.getBirthDate().getYear());
            }
            named++;
            // REV3-13: a generated man who now shares the sourced chairman's given name or surname is made again
            for (CommitteeMember other : club.getCommittee().getMembers()) {
                if (other != president && sharesName(other, president)) {
                    java.util.List<String[]> kept = new java.util.ArrayList<>();
                    for (CommitteeMember m : club.getCommittee().getMembers()) {
                        if (m != other) {
                            kept.add(new String[] { m.getName(), m.getLastname() });
                        }
                    }
                    String[] name = com.rndmodgames.futtoboru.system.generators.NameGenerator.generateDistinct(
                            club.getCountry(), (other.getBirthYear() == null ? 1915 : other.getBirthYear()),
                            com.rndmodgames.futtoboru.engine.random.RandomSource.seeded(
                                    game.getSeed() == null ? 0L : game.getSeed()).fork("chairman-distinct:" + club.getDataId()
                                            + ":" + other.getName() + " " + other.getLastname()), kept);
                    other.setName(name[0]);
                    other.setLastname(name[1]);
                }
            }
        }
        return named;
    }
}
