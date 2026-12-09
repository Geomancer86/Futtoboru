package com.rndmodgames.futtoboru.engine.recruitment;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.contracts.MidSeasonRelease;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * SQD-03: the circular. A club names the men it would let go ({@link #set}); every club looking for men reads the
 * list ({@link Poaching}: a rival approaches a listed man in any month, an answering club lets a listed man go by the
 * same {@link Poaching#letGo}). The player lists a man from his page (confirmed first); an AI club lists its
 * least-picked man while it has more than its band's minimum squad plus {@link #AI_SURPLUS} (D31), and withdraws him
 * when the surplus is gone. No draw. Placeholder numbers (D30).
 */
public final class OpenToOffers {

    /** an AI club lists a man while it has more than minimum squad plus this (placeholder) */
    static final int AI_SURPLUS = 1;

    private OpenToOffers() {
    }

    /** @return true when the club lists him as open to offers */
    public static boolean isOpen(Club club, Player p) {
        PlayerContract c = club != null && p != null && p.getId() != null ? club.getContractForPlayer(p.getId()) : null;
        return c != null && c.isOpenToOffers();
    }

    /** @return the men the club lists, in squad order */
    public static List<Player> listed(Club club) {
        List<Player> out = new ArrayList<>();
        if (club != null) {
            for (Player p : club.getPlayers()) {
                if (isOpen(club, p)) {
                    out.add(p);
                }
            }
        }
        return out;
    }

    /** @return the bundle key saying why he cannot be listed (not in the squad, no engagement), or null */
    public static String whyNot(Club club, Player p) {
        if (club == null || p == null || !ContractManager.containsSame(club.getPlayers(), p)) {
            return "release_not_ours";
        }
        if (club.getContractForPlayer(ContractManager.idOf(p)) == null) {
            return "release_no_contract";
        }
        return null;
    }

    /** Lists him (or takes him off the list). @return true when it was done */
    public static boolean set(Club club, Player p, boolean open) {
        if (whyNot(club, p) != null) {
            return false;
        }
        club.getContractForPlayer(ContractManager.idOf(p)).setOpenToOffers(open);
        return true;
    }

    /** D31, Mondays: every AI club keeps its list by its surplus of men. @return how many men are listed after */
    public static int aiDaily(SaveGame game, LocalDateTime now) {
        if (game == null || now == null || now.getDayOfWeek() != DayOfWeek.MONDAY) {
            return 0;
        }
        int total = 0;
        int season = CandidatePools.poolSeason(game, now.toLocalDate());
        for (Club club : ContractManager.uniqueClubs(game)) {
            if (club.getId() == null || Shortlists.isHuman(game, club)) {
                continue;
            }
            ContractBand band = ContractManager.bandOf(game, club, season);
            boolean surplus = club.getPlayers().size() > Math.max(MidSeasonRelease.MIN_MEN, band.getMinimumSquad())
                    + AI_SURPLUS;
            List<Player> listed = listed(club);
            if (!surplus) {
                for (Player p : listed) {
                    set(club, p, false);
                }
            } else if (listed.isEmpty()) {
                Player p = MidSeasonRelease.leastPicked(club, now.toLocalDate());
                if (p != null) {
                    set(club, p, true);
                }
            }
            total += listed(club).size();
        }
        return total;
    }
}
