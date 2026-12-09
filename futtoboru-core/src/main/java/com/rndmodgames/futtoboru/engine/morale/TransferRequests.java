package com.rndmodgames.futtoboru.engine.morale;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.UnrestRequest;
import com.rndmodgames.futtoboru.engine.career.DressingRoom;
import com.rndmodgames.futtoboru.engine.club.BoardTraits;
import com.rndmodgames.futtoboru.engine.recruitment.AiOffers;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.contracts.ContractTerms;
import com.rndmodgames.futtoboru.engine.contracts.MidSeasonRelease;
import com.rndmodgames.futtoboru.engine.fans.FanMeter;
import com.rndmodgames.futtoboru.engine.fans.Supporters;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.OpenToOffers;
import com.rndmodgames.futtoboru.engine.recruitment.StaffRoles;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * GP-02 (Council FUT-05): the transfer request. A discontented man (spirits under {@link #BELOW}, or good enough for a
 * bigger club and not in good heart) may hand in a request to be sold, as a letter with his why (his main reason from
 * {@link UnrestRequests#reasonOf}, or {@link #BIGGER_CLUB}). Same request record and letter as MOR-02
 * ({@link UnrestRequest#TRANSFER}); the answers are two: list him (he goes on the list open to offers, so his price is
 * his asking price (GP-01a) and any club may bid by GP-01b's open bid) or refuse (his spirits fall, the other men and
 * the dressing room take a small hit, and a crowd favourite's refusal dips the crowd's mood). A refused man may ask
 * again after {@link UnrestRequests} cooldown. An AI club's request is settled at once by {@link #advise}, the same
 * rule the PlayerBot uses (D31). Numbers are placeholders (D30).
 */
public final class TransferRequests {

    /** His reason when he is good enough for a bigger club. */
    public static final String BIGGER_CLUB = "bigger-club";

    /** Spirits under this make a man discontented (placeholder). */
    static final double BELOW = 40.0;
    /** A man this far above his squad's mean ability (0-1) wants a bigger club (placeholder). */
    static final double OUTGROWN_BY = 0.08;
    /** ...but only while his spirits are under this (placeholder). */
    static final double NOT_CONTENT = 60.0;
    /** The weekly chance a discontented man asks (placeholder). */
    static final double WEEK_CHANCE = 0.4;
    /** Spirits change for the man when he is refused (placeholder). */
    static final double REFUSE_SHIFT = -8.0;
    /** Spirits change for each other man of the squad when he is refused (placeholder). */
    static final double TEAM_SHIFT = -1.0;
    /** The secretary's standing with the dressing room when he refuses (placeholder). */
    static final double ROOM_SHIFT = -0.5;
    /** Fan tier from which a man is a crowd favourite (placeholder). */
    static final int FAVOURITE_TIER = 3;
    /** The crowd's mood falls this much when a favourite is refused (placeholder). */
    static final int CROWD_DIP = 2;
    /** Spirits gain when he is listed as he asked (placeholder). */
    static final double LIST_GAIN = 3.0;
    /** An AI secretary keeps a man ranked in the squad's best this many (placeholder). */
    static final int AI_KEEP_TOP = 8;

    /** A youth-minded AI manager refuses to list a man under this age (placeholder, D30). */
    static final int YOUTH_KEEP_UNDER = 21;

    public static final String ROOM_SOURCE = "transfer_refused";
    public static final String CROWD_CAUSE = "transfer_refused";

    private TransferRequests() {
    }

    /** @return his reason for asking, or null when he is content: low spirits (his main cause) or outgrowing the club */
    public static String discontent(SaveGame game, Club club, Player p, LocalDateTime today) {
        // FIX-REQUESTS-FLOOD: low spirits alone are no cause; he names a real one (wage gap, no place, broken promise,
        // results). Outgrowing the club no longer asks by itself (OUTGROWN_BY/NOT_CONTENT kept for the reason text only).
        if (Spirits.of(p) < BELOW) {
            return UnrestRequests.causeOf(game, club, p, today);
        }
        return null;
    }

    static double meanAbility(Club club) {
        double sum = 0;
        int n = 0;
        for (Player p : club.getPlayers()) {
            if (p != null) {
                sum += ContractTerms.ability(p);
                n++;
            }
        }
        return n == 0 ? 0 : sum / n;
    }

    /** One club's Monday: at most one discontented man asks. @return the request or null */
    static UnrestRequest weekly(SaveGame game, Club club, LocalDateTime today, RandomSource root, MessageManager messages) {
        if (club.getPlayers() == null || club.getId() == null || root == null) {
            return null;
        }
        for (Player p : new ArrayList<>(club.getPlayers())) {
            if (p == null || p.getId() == null || !UnrestRequests.mayWrite(game, club, p, today)
                    || OpenToOffers.isOpen(club, p)) {
                continue;
            }
            String why = discontent(game, club, p, today);
            if (why == null) {
                continue;
            }
            RandomSource r = root.fork("transfer-ask:" + club.getId() + ":" + p.getId() + ":" + today.toLocalDate());
            if (r.nextDouble() < WEEK_CHANCE) {
                return raise(game, club, p, why, today, root, messages);
            }
        }
        return null;
    }

    /** Opens the request: the player's club gets the letter, an AI club's is settled at once. */
    public static UnrestRequest raise(SaveGame game, Club club, Player p, String reason, LocalDateTime today,
            RandomSource root, MessageManager messages) {
        return UnrestRequests.raise(game, club, p, UnrestRequest.TRANSFER, reason, today, root, messages);
    }

    /**
     * The AI secretary's rule (and the bot's): list him when the club can spare him (more men than the minimum and
     * he is not among its {@link #AI_KEEP_TOP} best), refuse when he is a key man or the squad is thin; a club whose
     * top post stands badly with the dressing room (below zero) holds the line and refuses too.
     */
    public static UnrestRequests.Answer advise(SaveGame game, Club club, Player p) {
        if (club == null || p == null) {
            return UnrestRequests.Answer.VOID;
        }
        if (club.getPlayers() != null && AiOffers.YOUTH_MINDED.equals(BoardTraits.managerOf(club)) && game != null
                && game.getGameDate() != null
                && ContractTerms.age(p, game.getGameDate().toLocalDate()) < YOUTH_KEEP_UNDER) {
            return UnrestRequests.Answer.REFUSE; // GAPS-1: a youth-minded manager keeps his young men
        }
        boolean spare = club.getPlayers().size() > MidSeasonRelease.MIN_MEN + 1 && rank(club, p) >= AI_KEEP_TOP;
        if (!spare) {
            return UnrestRequests.Answer.REFUSE;
        }
        return DressingRoom.of(StaffRoles.topPostOf(game, club)) < 0 ? UnrestRequests.Answer.REFUSE
                : UnrestRequests.Answer.LIST;
    }

    /** @return his rank in the squad by ability, 0 = the best */
    static int rank(Club club, Player p) {
        List<Player> squad = new ArrayList<>(club.getPlayers());
        squad.sort(Comparator.comparingDouble((Player q) -> -ContractTerms.ability(q)));
        Long id = ContractManager.idOf(p);
        for (int i = 0; i < squad.size(); i++) {
            if (id != null && id.equals(ContractManager.idOf(squad.get(i)))) {
                return i;
            }
        }
        return squad.size();
    }

    /** Applies an answer (LIST or REFUSE; anything else is a refusal). @return null when closed, else a failure key */
    static String answer(SaveGame game, UnrestRequest r, Club club, Player p, UnrestRequests.Answer a, LocalDateTime today,
            boolean human) {
        if (a == UnrestRequests.Answer.LIST) {
            if (!OpenToOffers.set(club, p, true)) {
                return "unrest_failed_list";
            }
            Spirits.shift(p, LIST_GAIN);
            p.setLowSince(null);
        } else {
            refuse(game, club, p, today, human);
        }
        r.setAnswer(a == UnrestRequests.Answer.LIST ? a.name() : UnrestRequests.Answer.REFUSE.name());
        r.setAnsweredOn(today);
        return null;
    }

    private static void refuse(SaveGame game, Club club, Player p, LocalDateTime today, boolean human) {
        Spirits.shift(p, REFUSE_SHIFT);
        for (Player q : club.getPlayers()) {
            if (q != null && q != p) {
                Spirits.shift(q, TEAM_SHIFT);
            }
        }
        if (human) {
            DressingRoom.move(StaffRoles.topPostOf(game, club), ROOM_SOURCE, ROOM_SHIFT, today.toLocalDate());
        }
        if (FanMeter.tierOf(p, club) >= FAVOURITE_TIER) {
            Supporters.shift(club, today, -CROWD_DIP, CROWD_CAUSE);
        }
    }
}
