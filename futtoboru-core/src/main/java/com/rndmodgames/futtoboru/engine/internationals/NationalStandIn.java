package com.rndmodgames.futtoboru.engine.internationals;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.Stadium;
import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.era.EraRules;
import com.rndmodgames.futtoboru.engine.era.PostwarRules;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.data.EraProfile;

/**
 * NAT-06 (D88, D73 5.5): a national side as a transient {@link Club}, so an international is played by the same
 * engines as a club match ({@code MatchFixture} on the instant result and on ECS). It holds the men of a
 * {@link NationalSelection.Squad} (the same {@link Player} objects, never moved from their clubs), a team sheet of the
 * squad's XI with its tactic (the side's own, else the era's committee pick for its country), the bench its era names,
 * and no finances, contracts, matches or wages. It is never added to the save: not in its club list, so no AI loop,
 * ledger or save ever sees it. Its id is negative ({@link #idOf}), stable per country, and never a real club's.
 */
public final class NationalStandIn {

    /** Stand-in ids lie below this; real club ids are positive. */
    static final long ID_BASE = -1_000_000_000L;

    private NationalStandIn() {
    }

    /** The stand-in id of {@code country}: negative, the same in every run (String.hashCode is fixed by the JLS). */
    public static long idOf(String country) {
        return ID_BASE - Math.floorMod(country == null ? 0 : country.hashCode(), 1_000_000_000);
    }

    /** True for a stand-in's id (never a club of the save). */
    public static boolean isStandIn(Long clubId) {
        return clubId != null && clubId <= ID_BASE;
    }

    /**
     * @param country     the side's country data id
     * @param countryObj  its {@link Country} (null: the first chosen man's birth country, when it is this one)
     * @param name        the side's name as shown (null: the country id)
     * @param squad       the selectors' squad, best first; its first eleven play
     * @param tactic      the side's own tactic, or null for the committee's pick of the era for its country
     * @param ground      the home ground (null for an away side or an unknown ground)
     * @param kickOff     the day and time (the era of the shapes and of the bench)
     */
    public static Club of(String country, Country countryObj, String name, NationalSelection.Squad squad, Tactic tactic,
            Stadium ground, LocalDateTime kickOff) {
        Club side = new Club(name != null ? name : country);
        side.setShortName(name != null ? name : country);
        side.setId(idOf(country));
        side.setCountry(countryObj != null ? countryObj : countryOf(squad, country));
        side.setStadium(ground);
        List<Player> men = new ArrayList<>();
        Set<Player> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        if (squad != null) {
            for (NationalSelection.Chosen c : squad.men()) {
                if (c != null && c.player() != null && seen.add(c.player())) {
                    men.add(c.player());
                }
            }
        }
        side.setPlayers(men);
        List<Player> xi = new ArrayList<>(men.subList(0, Math.min(CallUps.SIDE, men.size())));
        TeamSheet sheet = TeamSheets.committeeSheet(side, xi, null, kickOff);
        if (tactic != null) {
            if (tactic.getShape() == null) {
                tactic.setShape(sheet.getShape()); // NAT-13: a manager's style keeps the era's shape
            }
            sheet.applyTactic(tactic);
        }
        sheet.setClubId(side.getId());
        side.setTeamSheet(sheet);
        EraProfile.Resolved era = era(kickOff, side);
        sheet.setBench(bench(sheet, men, PostwarRules.substitutesNamed(era), PostwarRules.substituteReason(era)));
        return side;
    }

    /**
     * The bench the era names: the squad's next men in the selectors' order, not hurt (the men are called up today, so
     * the club availability rule, which sends them away, does not apply); keepers only when only a hurt keeper may be
     * replaced. Null when the era names no bench.
     */
    static List<Long> bench(TeamSheet sheet, List<Player> men, int size, PostwarRules.SubstituteReason reason) {
        if (size <= 0) {
            return null;
        }
        List<Long> out = new ArrayList<>();
        for (Player p : men) {
            if (out.size() >= size) {
                break;
            }
            if (p.getId() == null || sheet.isSelected(p.getId()) || p.getInjury() != null) {
                continue;
            }
            if (reason == PostwarRules.SubstituteReason.GOALKEEPER_INJURY && p.getPosition() != Position.GOALKEEPER) {
                continue;
            }
            out.add(p.getId());
        }
        return out;
    }

    /** The era read of a friendly in the side's country on that day (the bench size and who may be replaced). */
    private static EraProfile.Resolved era(LocalDateTime kickOff, Club side) {
        LocalDate day = kickOff != null ? kickOff.toLocalDate() : null;
        return EraRules.matchAt(day, null, EraRules.countryOf(side));
    }

    private static Country countryOf(NationalSelection.Squad squad, String country) {
        if (squad == null) {
            return null;
        }
        for (NationalSelection.Chosen c : squad.men()) {
            Player p = c.player();
            if (p != null && p.getPerson() != null && p.getPerson().getCountry() != null
                    && country != null && country.equals(p.getPerson().getCountry().getDataId())) {
                return p.getPerson().getCountry();
            }
        }
        return null;
    }
}
