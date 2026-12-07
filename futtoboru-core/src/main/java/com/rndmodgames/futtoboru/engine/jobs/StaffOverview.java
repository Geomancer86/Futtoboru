package com.rndmodgames.futtoboru.engine.jobs;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.jobs.TrainerSearch;
import com.rndmodgames.futtoboru.engine.club.ClubPowers;
import com.rndmodgames.futtoboru.engine.club.RoleTitles;
import com.rndmodgames.futtoboru.engine.recruitment.StaffRoles;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * POL-10 (D46): the club's staff posts on the game's date for the staff overview: the top post (the secretary, or
 * what the club's rung calls it), the trainer, and the coaching posts open in the club's country that day
 * ({@link StaffPosts#offeredPosts}: an 1888 club has no coach, physio, scout or assistant). Each row names the post, its
 * holder, what the post does in words and, for a man the club rates, his skill in words and stars. Nothing is computed
 * twice: the holders, titles, powers, skill words and stars are those of {@link StaffRoles}, {@link RoleTitles},
 * {@link ClubPowers} and {@link StaffPosts}. A vacant post carries a line on how to fill it. Any club alike (D31);
 * read only, draw-free.
 */
public final class StaffOverview {

    /** the id of the top post's row */
    public static final String TOP = "top-post";

    private StaffOverview() {
    }

    /**
     * One post.
     *
     * @param post       the post's id: {@link #TOP} or a profession data id
     * @param label      the post's name in the club's country today
     * @param holder     the man's full name, or null when vacant
     * @param holderId   his person id, or null
     * @param effect     what the post does, in words
     * @param skillWords his skill for the post in words, or null (the top post is judged by the committee; vacant)
     * @param stars      his skill in stars as the club sees him ({@link PerceptionStars#NONE} when none)
     * @param vacancy    how to fill the post, or null when held
     * @param hireScreen the screen where the post is filled, or null where there is none
     */
    public record Row(String post, String label, String holder, Long holderId, String effect, String skillWords,
            PerceptionStars.Rating stars, String vacancy, GameScreenId hireScreen) {

        /** @return true when no man holds the post */
        public boolean vacant() {
            return holder == null;
        }
    }

    /** @return the club's posts on the game's day, top post first, then the trainer, then the coaching posts in order */
    public static List<Row> rows(SaveGame game, Club club) {
        List<Row> out = new ArrayList<>();
        if (game == null || club == null || game.getGameDate() == null) {
            return out;
        }
        out.add(top(game, club));
        out.add(post(game, club, Profession.TRAINER));
        for (String post : StaffPosts.offeredPosts(game, club)) {
            out.add(post(game, club, post));
        }
        return out;
    }

    private static Row top(SaveGame game, Club club) {
        Person man = StaffRoles.topPostOf(game, club);
        LocalDate today = game.getGameDate().toLocalDate();
        List<String> held = new ArrayList<>();
        for (ClubPowers.Decision d : ClubPowers.all(ClubPowers.roles(game), club, today)) {
            if (d.byTopPost()) {
                held.add(LanguageModLoader.getValue(key("who_power_", ClubPowers.keyPart(d.power()))));
            }
        }
        String effect = held.isEmpty() ? LanguageModLoader.getValue("staff_overview_effect_top_none")
                : LanguageModLoader.format("staff_overview_effect_top", String.join("; ", held));
        String vacancy = man == null ? LanguageModLoader.getValue("staff_overview_vacant_top") : null;
        return new Row(TOP, RoleTitles.shown(game, club), man == null ? null : name(man), man == null ? null : man.getId(),
                effect, null, PerceptionStars.NONE, vacancy, null);
    }

    private static Row post(SaveGame game, Club club, String post) {
        Person man = StaffPosts.holderOf(game, club, post);
        boolean trainer = Profession.TRAINER.equals(post);
        String label = trainer ? trainerName() : StaffPosts.label(game, club, post);
        String effect = LanguageModLoader.getValue(key("staff_overview_effect_", post));
        if (man == null) {
            return new Row(post, label, null, null, effect, null, PerceptionStars.NONE, vacancy(game, club, post, label),
                    GameScreenId.TRAINING);
        }
        String words = LanguageModLoader.getValue(trainer ? TrainerHiring.skillKey(man) : StaffPosts.skillKey(man, post));
        return new Row(post, label, name(man), man.getId(), effect, words, StaffPosts.stars(game, club, man, post), null,
                null);
    }

    /** how to fill an empty post: by where its search stands, else how to start one */
    static String vacancy(SaveGame game, Club club, String post, String label) {
        TrainerSearch s = TrainerHiring.searchOf(game, club, post);
        if (s == null || s.getAdvertised() == null) {
            return LanguageModLoader.format("staff_overview_vacant_advertise", label);
        }
        if (!s.isApplicantsIn()) {
            return LanguageModLoader.format("staff_overview_vacant_waiting",
                    GameFormat.mediumDate(s.getApplicantsDue().toLocalDate()));
        }
        return LanguageModLoader.getValue(s.getEngaged() != null ? "staff_overview_vacant_engaged"
                : "staff_overview_vacant_applicants");
    }

    private static String key(String prefix, String id) {
        return prefix + id;
    }

    private static String trainerName() {
        Profession p = DatabaseLoader.getInstance().getProfessionByDataId(Profession.TRAINER);
        return p != null ? p.getName() : Profession.TRAINER;
    }

    private static String name(Person man) {
        return ((man.getName() != null ? man.getName() : "") + " " + (man.getLastname() != null ? man.getLastname() : ""))
                .trim();
    }
}
