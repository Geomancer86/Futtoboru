package com.rndmodgames.futtoboru.engine.internationals;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.NationalData;
import com.rndmodgames.futtoboru.system.generators.PlayerAttributeGenerator;
import com.rndmodgames.futtoboru.system.generators.PositionAssigner;
import com.rndmodgames.futtoboru.system.generators.RatingProfile;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * NAT-ARG67 (D88): the call-up pool built from a side's SOURCED line-ups ({@code internationals/capped.json}). A man
 * printed in them is in the pool from a year before his first printed cap to a year after his last (data, placeholder).
 * Identity is by a printed link only: when the research linked him to a club man ({@code link}) and that exact data id
 * is a man of a club of the world, the club man IS that man (the club's selectors already see him, he gets no second
 * record); else the capped man is his own record, kept as a {@link Player} of the save's holding club (never in the
 * club list, so no AI loop, ledger or wage sees it), made once, with placeholder abilities (D30). No name is ever
 * compared. The AI sides and the player's pool draw on it like on any club (D31): {@link #uniqueClubs} is the club
 * list every call-up and match-day scan uses, with the holding club added.
 */
public final class NationalCapped {

    /** The holding club's id: negative, never a real club's, above the stand-ins' ({@link NationalStandIn#ID_BASE}). */
    public static final long HOLDER_ID = -500_000_000L;

    /**
     * Placeholder (D30): the selectors' score bonus (ability is 0..1) of a man the sourced line-ups name for the
     * period: the side of those years was these men, so they are drawn first while fit and free.
     */
    public static final double SOURCED_BONUS = 1.0;

    private NationalCapped() {
    }

    /** @return the data ids of the men (own records and linked club men) the sourced caps name for {@code country} on {@code day} */
    static Set<String> pooled(String country, LocalDate day) {
        Set<String> out = new HashSet<>();
        NationalData nat = CallUps.national();
        if (nat == null || country == null || day == null) {
            return out;
        }
        for (NationalData.Capped c : nat.cappedOn(country, day)) {
            out.add(c.person());
            if (c.link() != null) {
                out.add(c.link());
            }
        }
        return out;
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

    /** @return the clubs of the world, and the holding club when it holds men, its pool made up for {@code day} */
    public static List<Club> uniqueClubs(SaveGame game, LocalDate day) {
        List<Club> clubs = new ArrayList<>(ContractManager.uniqueClubs(game));
        Club holder = refresh(game, clubs, day);
        if (holder != null && holder.getPlayers() != null && !holder.getPlayers().isEmpty()) {
            clubs.add(holder);
        }
        return clubs;
    }

    /**
     * Makes the holding club's men for {@code day}: every capped man of a country with sourced caps who is in the pool
     * that day, is not a club man by a printed link, and has no record there yet gets one; a man out of the pool who
     * is not called up leaves. A hurt man whose days have run out is fit again (no club doctor looks after him).
     *
     * @return the holding club, or null when the data has no sourced caps (or {@code day} is unknown)
     */
    static Club refresh(SaveGame game, List<Club> clubs, LocalDate day) {
        NationalData nat = CallUps.national();
        DatabaseLoader db = DatabaseLoader.loadedOrNull();
        if (game == null || day == null || nat == null || db == null || nat.cappedCountries().isEmpty()) {
            return game == null ? null : game.getCappedHolder();
        }
        Club holder = game.getCappedHolder();
        if (holder == null && activeRecords(nat, day).isEmpty()) {
            return null; // no sourced caps in this era: no holding club in the save
        }
        if (holder == null) {
            holder = new Club("Sourced caps");
            holder.setId(HOLDER_ID);
            holder.setPlayers(new ArrayList<>());
            game.setCappedHolder(holder);
        }
        if (holder.getPlayers() == null) {
            holder.setPlayers(new ArrayList<>());
        }
        Set<String> wanted = new HashSet<>();
        for (NationalData.Capped c : activeRecords(nat, day)) {
            if (c.link() != null) {
                wanted.add(c.link());
            }
        }
        Set<String> clubMen = new HashSet<>();
        if (!wanted.isEmpty()) {
            for (Club club : clubs) {
                if (club == null || club.getPlayers() == null) {
                    continue;
                }
                for (Player p : club.getPlayers()) {
                    String id = p == null || p.getPerson() == null ? null : p.getPerson().getDataId();
                    if (id != null && wanted.contains(id)) {
                        clubMen.add(id);
                    }
                }
            }
        }
        Set<String> inPool = new HashSet<>();
        List<Player> made = new ArrayList<>();
        Set<String> have = new HashSet<>();
        for (Player p : holder.getPlayers()) {
            if (p.getPerson() != null && p.getPerson().getDataId() != null) {
                have.add(p.getPerson().getDataId());
            }
        }
        for (NationalData.Capped c : activeRecords(nat, day)) {
            if (c.link() != null && clubMen.contains(c.link())) {
                continue; // a printed link to a club man of this world: he is that man
            }
            inPool.add(c.person());
            if (!have.contains(c.person())) {
                Player p = make(game, db, c, day);
                if (p != null) {
                    made.add(p);
                }
            }
        }
        if (!made.isEmpty()) {
            PositionAssigner.fillMissing(made);
            for (Player p : made) {
                RatingProfile.applyPlaceholder(p, p.getPosition(),
                        RandomSource.seeded(seed(game)).fork("natcapped:" + p.getId()).fork("placeholder"));
                holder.getPlayers().add(p);
            }
        }
        holder.getPlayers().removeIf(p -> p.getCallUpDate() == null && (p.getPerson() == null
                || !inPool.contains(p.getPerson().getDataId())));
        for (Player p : holder.getPlayers()) {
            if (p.getInjury() != null && p.getInjury().getUntil() != null
                    && !p.getInjury().getUntil().toLocalDate().isAfter(day)) {
                p.setInjury(null);
            }
        }
        return holder;
    }

    private static List<NationalData.Capped> activeRecords(NationalData nat, LocalDate day) {
        List<NationalData.Capped> out = new ArrayList<>();
        for (String country : nat.cappedCountries()) {
            out.addAll(nat.cappedOn(country, day));
        }
        return out;
    }

    private static long seed(SaveGame game) {
        return game.getSeed() == null ? 0L : game.getSeed();
    }

    private static Player make(SaveGame game, DatabaseLoader db, NationalData.Capped c, LocalDate day) {
        Person person = db.getPersonByDataId(c.person());
        if (person == null) {
            return null;
        }
        Player p = new Player();
        p.setId(person.getId());
        p.setPerson(person);
        new PlayerAttributeGenerator().generatePlayerAttributes(p, person, day.atStartOfDay(),
                RandomSource.seeded(seed(game)).fork("natcapped:" + person.getId()).fork("attributes"));
        return p;
    }
}
