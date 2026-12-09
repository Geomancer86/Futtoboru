package com.rndmodgames.futtoboru.engine.jobs;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.jobs.TrainerSearch;
import com.rndmodgames.futtoboru.engine.club.ClubPowers;
import com.rndmodgames.futtoboru.engine.committee.Committee;
import com.rndmodgames.futtoboru.engine.finances.BookMoney;
import com.rndmodgames.futtoboru.engine.finances.Money;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * STAFF-HIRE (D31, playtest 15cd879d): the short way to fill an empty staff post. The old path was an advert on the
 * Training page, a wait and a second visit; this one lists the empty posts of the club on its date
 * ({@link #emptyPosts}), gives each a short list of men drawn today ({@link #candidates}: the same men, asks and vote as
 * {@link TrainerHiring}, from the club's own country and era through {@code StaffRoles.generate}, no id literal) with a
 * line on why each is worth the money, and hires one in a click ({@link #hire}). Any club alike (D31): the AI clubs
 * fill their posts by the same search through {@link StaffPosts#aiAdvertise}.
 */
public final class StaffHire {

    private static final String EFFECT_PREFIX = "staff_overview_effect_";

    private StaffHire() {
    }

    /** One man on a post's short list. */
    public record Candidate(Long id, String name, String why, PerceptionStars.Rating stars, int askPence,
            boolean committeeAgrees) {
    }

    /** @return the club's coaching posts open in its country today and empty, in order */
    public static List<String> emptyPosts(SaveGame game, Club club) {
        List<String> out = new ArrayList<>();
        if (game == null || club == null) {
            return out;
        }
        for (String post : StaffPosts.offeredPosts(game, club)) {
            TrainerSearch s = TrainerHiring.searchOf(game, club, post);
            if (StaffPosts.holderOf(game, club, post) == null && (s == null || s.getEngaged() == null)) {
                out.add(post);
            }
        }
        return out;
    }

    /** @return true when the committee votes the man's wage (always where the top post holds the staff power) */
    static boolean agrees(SaveGame game, Club club, int askPence) {
        if (ClubPowers.topPostDecides(game, club, ClubPowers.STAFF)) {
            return true;
        }
        return Committee.previewWage(game, club, BookMoney.toBooks(club, Shortlists.pounds(askPence)), false).approved();
    }

    /**
     * The short list for an empty post: the search is opened and its applicants drawn today when they are not yet in.
     *
     * @return the men, best first; none when the post is held, engaged or not open in the club's country
     */
    public static List<Candidate> candidates(SaveGame game, Club club, String post, LocalDateTime today,
            RandomSource root) {
        List<Candidate> out = new ArrayList<>();
        if (game == null || club == null || post == null || !StaffPosts.offered(game, club, post)) {
            return out;
        }
        TrainerSearch s = TrainerHiring.shortlistNow(game, club, post, today, root);
        if (s == null) {
            return out;
        }
        for (int i = 0; i < s.getApplicants().size(); i++) {
            Long id = s.getApplicants().get(i);
            Person man = TrainerHiring.personById(game, id);
            if (man == null || s.getVoted().contains(id)) {
                continue;
            }
            int ask = s.getAsks().get(i);
            boolean agrees = agrees(game, club, ask);
            boolean modest = ask < TrainerHiring.askOf(club, man, post);
            String why = LanguageModLoader.format(modest ? "staff_hire_why_modest" : "staff_hire_why",
                    LanguageModLoader.getValue(StaffPosts.skillKey(man, post)),
                    LanguageModLoader.getValue(EFFECT_PREFIX + post),
                    Money.format(Shortlists.pounds(ask)),
                    LanguageModLoader.getValue(agrees ? "staff_hire_agrees" : "staff_hire_over_band"));
            out.add(new Candidate(id, TrainerHiring.fullName(man), why, StaffPosts.stars(game, club, man, post), ask,
                    agrees));
        }
        out.sort((a, b) -> {
            int byStars = Integer.compare(b.stars().lo() + b.stars().hi(), a.stars().lo() + a.stars().hi());
            return byStars != 0 ? byStars : Long.compare(a.id(), b.id());
        });
        return out;
    }

    /** one click: the committee votes the wage (or the top post decides) and the man takes the post today when it passes */
    public static TrainerHiring.Outcome hire(SaveGame game, Club club, String post, Long personId, LocalDateTime today) {
        return TrainerHiring.engage(game, club, post, personId, today);
    }
}
