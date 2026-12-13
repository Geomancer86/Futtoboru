package com.rndmodgames.futtoboru.engine.internationals;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.data.NationalData;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * NAT-ARG67 (D88): the sourced caps of a side ({@code internationals/capped.json}). FIX-NATARG-A (D88 "call-ups from
 * all clubs", D31): every man called up is a man of a club of the world. A capped row names a club man only by the
 * pack's id data: its {@code link} (or its own {@code person} id), followed through the pack's aliases, when that is
 * the data id of a club man; he gets the selectors' {@link #SOURCED_BONUS} while the row's pool span covers the day.
 * A row that resolves to no club man stays history only (the printed line-ups, the caps count): it never becomes a
 * playable record, so no duplicate of a real club man (wrong age, wrong position) is ever made. No name is ever
 * compared. Old saves (v19+) may hold a holding club of such records: those still called up finish their match, then
 * leave; the holding club is never made again.
 */
public final class NationalCapped {

    /** The holding club's id of old saves: negative, never a real club's, above the stand-ins' ({@link NationalStandIn#ID_BASE}). */
    public static final long HOLDER_ID = -500_000_000L;

    /**
     * Placeholder (D30): the selectors' score bonus (ability is 0..1) of a club man the sourced line-ups name for the
     * period: the side of those years was these men, so they are drawn first while fit and free.
     */
    public static final double SOURCED_BONUS = 1.0;

    private NationalCapped() {
    }

    /**
     * @return the data ids of the club men the sourced caps name for {@code country} on {@code day}: each row's link
     *         and own id, followed through the pack's aliases (an id no club man bears simply matches nobody)
     */
    static Set<String> pooled(String country, LocalDate day) {
        Set<String> out = new HashSet<>();
        NationalData nat = CallUps.national();
        if (nat == null || country == null || day == null) {
            return out;
        }
        for (NationalData.Capped c : nat.cappedOn(country, day)) {
            out.addAll(keys(c));
        }
        return out;
    }

    /** @return the canonical person ids a capped row may be: its link and its own id, aliases followed (never a name) */
    static List<String> keys(NationalData.Capped c) {
        List<String> out = new ArrayList<>(2);
        for (String id : new String[] { c.link(), c.person() }) {
            if (id != null && !id.isBlank()) {
                out.add(canonical(id));
            }
        }
        return out;
    }

    private static String canonical(String id) {
        DatabaseLoader db = DatabaseLoader.loadedOrNull();
        GameData data = db == null ? null : db.getGameData();
        String c = data == null ? null : data.resolve(GameData.PERSON, id);
        return c != null ? c : id;
    }

    /**
     * NAT-ARG67b: the caps the sourced line-ups print for {@code p} up to {@code day} (0 when he is no sourced
     * international, or none is printed yet): a club man by his printed link, or a capped man by his own record.
     */
    public static int sourcedCaps(Player p, LocalDate day) {
        NationalData nat = CallUps.national();
        if (nat == null || p == null || p.getPerson() == null) {
            return 0;
        }
        return nat.sourcedCapsUpTo(p.getPerson().getDataId(), day);
    }

    /** NAT-ARG67b: the small badge text ("12 caps"), empty for a man with no sourced cap by {@code day}. */
    public static String badge(Player p, LocalDate day) {
        int n = sourcedCaps(p, day);
        return n <= 0 ? "" : LanguageModLoader.format("nat67b_badge", n);
    }

    /** NAT-ARG67b: the caps line of the player page ("12 by 3 Jun 1967"), empty when there is none. */
    public static String capsLine(Player p, LocalDate day) {
        int n = sourcedCaps(p, day);
        return n <= 0 ? "" : LanguageModLoader.format("nat67b_caps_line", n, GameFormat.mediumDate(day));
    }

    /** True for the holding club of the sourced capped men. */
    public static boolean isHolder(Club club) {
        return club != null && club.getId() != null && club.getId() == HOLDER_ID;
    }

    /** @return the clubs of the world, and an old save's holding club while it still holds men called up */
    public static List<Club> uniqueClubs(SaveGame game, LocalDate day) {
        List<Club> clubs = new ArrayList<>(ContractManager.uniqueClubs(game));
        Club holder = refresh(game, day);
        if (holder != null && holder.getPlayers() != null && !holder.getPlayers().isEmpty()) {
            clubs.add(holder);
        }
        return clubs;
    }

    /**
     * FIX-NATARG-A: an old save's holding club keeps only its men still called up (they finish their match, then
     * leave); a hurt man whose days have run out is fit again. No record is ever made here.
     *
     * @return the save's holding club, or null when it has none
     */
    static Club refresh(SaveGame game, LocalDate day) {
        Club holder = game == null ? null : game.getCappedHolder();
        if (holder == null || day == null) {
            return holder;
        }
        if (holder.getPlayers() == null) {
            holder.setPlayers(new ArrayList<>());
        }
        holder.getPlayers().removeIf(p -> p == null || p.getCallUpDate() == null);
        for (Player p : holder.getPlayers()) {
            if (p.getInjury() != null && p.getInjury().getUntil() != null
                    && !p.getInjury().getUntil().toLocalDate().isAfter(day)) {
                p.setInjury(null);
            }
        }
        return holder;
    }
}
