package com.rndmodgames.futtoboru.engine.club;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.Ladder;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * MGR-08 (D73, docs/design/MANAGER_CAREER.md §6.3, §7): a club's top-post advert by its rung. The job board lists the
 * one top post of each club under the title its rung gives it ({@link RoleTitles#postName}): "Secretary" before the
 * club reaches a higher rung, "Secretary-manager" or "Manager" after, so before any club of a country reaches a rung no
 * such post appears. The advert says in words which powers the post holds ({@link ClubRoles#holderOf}) and which it
 * only proposes.
 *
 * <p>Applications across rungs: a man may apply one rung above the post he last held, or any rung below it (a manager
 * may take a secretary-manager's post and share selection). Two rungs up (a secretary to a manager's chair) needs a
 * name: standing {@link #STEP_UP_STANDING} or more (placeholder, D30). A man who never held a top post (no contract
 * title) is judged on standing alone. The player and every AI man by the same rule (D31): the player's applications
 * and approaches, AI picks and AI secretaries' moves.
 */
public final class PostAdvert {

    /** placeholder (D30): the standing a man needs to apply two rungs above the post he last held */
    public static final int STEP_UP_STANDING = 60;

    /** the bundle-key prefix of a power's word ({@code mgr08_power_select} ..) */
    private static final String POWER_KEY = "mgr08_power_";

    /** the powers in the order the advert names them */
    static final List<String> POWER_ORDER = List.of("select", "tactics", "sign", "fee", "staff", "retained-list",
            "train", "ground", "appoint");

    /** The powers (ladder power ids) a post decides alone and those it only proposes, in {@link #POWER_ORDER}. */
    public record Powers(String rung, List<String> decides, List<String> proposes) {
    }

    private PostAdvert() {
    }

    /** @return the powers of the club's top post on the date, as these roles give them */
    public static Powers powers(ClubRoles roles, Club club, LocalDate date) {
        String rung = roles.rungOf(club, date);
        List<String> decides = new ArrayList<>();
        List<String> proposes = new ArrayList<>();
        for (String power : POWER_ORDER) {
            String holder = roles.holderOf(club, power, date);
            Ladder.Power p = roles.ladder().power(rung, power);
            if ("top-post".equals(holder)) {
                decides.add(power);
            } else if (p != null && "top-post".equals(p.proposer())) {
                proposes.add(power);
            }
        }
        return new Powers(rung, decides, proposes);
    }

    /** @return the powers of the club's top post today, in the game's world */
    public static Powers powers(SaveGame game, Club club) {
        LocalDate today = game != null && game.getGameDate() != null ? game.getGameDate().toLocalDate()
                : LocalDate.MIN;
        return powers(RoleTitles.roles(game), club, today);
    }

    /** @return the powers in words: "Decides: the side, tactics, signings. Proposes: staff." */
    public static String words(Powers powers) {
        String decides = powers.decides().isEmpty() ? LanguageModLoader.getValue("mgr08_decides_none")
                : LanguageModLoader.format("mgr08_decides", list(powers.decides()));
        if (powers.proposes().isEmpty()) {
            return decides;
        }
        return decides + " " + LanguageModLoader.format("mgr08_proposes", list(powers.proposes()));
    }

    /** @return the advert's powers line for the club's top post today */
    public static String line(SaveGame game, Club club) {
        return words(powers(game, club));
    }

    private static String list(List<String> powers) {
        List<String> words = new ArrayList<>();
        for (String power : powers) {
            words.add(LanguageModLoader.getValue(POWER_KEY + power.replace('-', '_')));
        }
        return String.join(", ", words);
    }

    /** @return the rung of the top post the man last held (his contract title), or null when he never held one */
    public static String rungOf(Person man) {
        String title = man != null ? man.getContractTitle() : null;
        return title != null && Ladder.RUNGS.contains(title) ? title : null;
    }

    /** @return how many rungs the post stands above the man's last one (0 or less: level or below; 0 without one) */
    public static int stepUp(Person man, String postRung) {
        String own = rungOf(man);
        if (own == null || postRung == null || !Ladder.RUNGS.contains(postRung)) {
            return 0;
        }
        return Ladder.RUNGS.indexOf(postRung) - Ladder.RUNGS.indexOf(own);
    }

    /** @return true when the man may apply for (or be picked for) a top post on that rung */
    public static boolean mayApply(Person man, String postRung) {
        return man != null && (stepUp(man, postRung) <= 1 || man.getReputation() >= STEP_UP_STANDING);
    }

    /** @return true when the man may apply for the club's top post today */
    public static boolean mayApply(SaveGame game, Person man, Club club) {
        return mayApply(man, TopPost.rungToday(game, club));
    }

    /**
     * @return the advert's line on why the man is out of reach of the post ("A secretary needs standing 60 to step up
     *         to Manager; yours is 41"), or null when he may apply
     */
    public static String reachLine(SaveGame game, Person man, Club club) {
        if (man == null || mayApply(game, man, club)) {
            return null;
        }
        Ladder ladder = RoleTitles.roles(game).ladder();
        String own = rungOf(man);
        String ownName = ladder.rung(own) != null ? ladder.rung(own).name() : own;
        return LanguageModLoader.format("mgr08_out_of_reach", ownName, RoleTitles.postName(game, club, null),
                STEP_UP_STANDING, man.getReputation());
    }
}
