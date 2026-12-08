package com.rndmodgames.futtoboru.engine.regen;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Month;
import java.util.ArrayList;
import java.util.List;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.data.Boy;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.recruitment.PoolRegion;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.CandidatePools;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.Detail;
import com.rndmodgames.futtoboru.system.newgame.LeagueDetail;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;

/**
 * RG-15 (REGENS.md section 12, P5 youth): the yearly intake of boys. On 1 May every pool region where schoolboy football
 * exists notes boys of 14-16 through {@link Regens.Door#boy}, and every AI club of a Full or Quick league notes one of
 * its own local boys on its own list ({@code followedBy} holds the club's id, D31). Where and from when is data
 * ({@code gamedata/core/youth/intake.json}: Sheffield 1889 and London 1892 sourced, everywhere else 1904 placeholder).
 *
 * <p>About a third of the regens that would come ({@link #BOY_SHARE}) come as boys: each region draws
 * {@code size} slots, each slot is a regen with the world's regen share and then a boy with {@link #BOY_SHARE}; the rest
 * of regens keep arriving at 17 by the pools. Boys already on the list grow a year older first; one who was already
 * 17 goes to the pools (RG-17, {@link BoyPromotion}). Work is O(regions x slots + clubs), never clubs squared. Every draw is on a fork named by year,
 * region (or club) and slot, so the same seed notes the same boys. Numbers are placeholders (D30).
 */
public final class YouthIntake {

    public static final String RESOURCE = "gamedata/core/youth/intake.json";

    /** the share of regens that arrive as boys (Q-P5-4: about a third) */
    public static final double BOY_SHARE = 1.0 / 3.0; // placeholder (D30)
    /** the boys one AI club notes each year from its own region */
    public static final int CLUB_BOYS = 1; // placeholder (D30)

    public static final String SOURCED = "sourced";
    public static final String PLACEHOLDER = "placeholder";

    /** One date of the file: a region id (or {@code *}), the first year, and whether it is sourced. */
    public record Entry(String id, String region, int from, String status) {
        public boolean sourced() {
            return SOURCED.equals(status);
        }
    }

    private static List<Entry> loaded;

    private YouthIntake() {
    }

    // ------------------------------------------------------------------------------------------------ the dates

    /** The core pack's dates (read once; none when the file is missing: no boys). */
    public static synchronized List<Entry> entries() {
        if (loaded == null) {
            ClassLoader cl = Thread.currentThread().getContextClassLoader();
            if (cl == null) {
                cl = YouthIntake.class.getClassLoader();
            }
            try (InputStream in = cl.getResourceAsStream(RESOURCE)) {
                loaded = in == null ? List.of() : parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
            } catch (IOException e) {
                loaded = List.of();
            }
        }
        return loaded;
    }

    /** The dates of the text of an {@code intake.json}. */
    public static List<Entry> parse(String json) {
        JsonValue root = new JsonReader().parse(json);
        if (root == null || !root.isObject() || root.getInt("version", 0) != 1) {
            throw new IllegalArgumentException("youth/intake.json: version must be 1");
        }
        List<Entry> out = new ArrayList<>();
        JsonValue list = root.get("entries");
        for (JsonValue e = list == null ? null : list.child; e != null; e = e.next) {
            out.add(new Entry(e.getString("id", ""), e.getString("region", "*"), e.getInt("from", Integer.MAX_VALUE),
                    e.getString("status", PLACEHOLDER)));
        }
        return List.copyOf(out);
    }

    /** @return the entry that rules a pool region (its own, else {@code *}), or null when the file has none */
    public static Entry entryFor(List<Entry> entries, String regionId) {
        Entry any = null;
        for (Entry e : entries) {
            if (e.region().equals(regionId)) {
                return e;
            }
            if ("*".equals(e.region())) {
                any = e;
            }
        }
        return any;
    }

    /**
     * @param sourcedOnly true when only sourced dates count (RG-19's switch; false while placeholder dates are on, Q-P5-5)
     * @return true when the region's boys are noted in {@code year}
     */
    public static boolean open(List<Entry> entries, String regionId, int year, boolean sourcedOnly) {
        Entry e = entryFor(entries, regionId);
        return e != null && year >= e.from() && (!sourcedOnly || e.sourced());
    }

    /** RG-19: the New Game switch (WorldOptions.YOUTH_DATES); placeholder dates are on by default (Q-P5-5). */
    public static boolean sourcedOnly(SaveGame game) {
        return WorldOptions.youthSourcedOnly(game);
    }

    /** RG-19: true when the date that opens this region's intake is a placeholder, not sourced */
    public static boolean placeholderDate(List<Entry> entries, String regionId) {
        Entry e = entryFor(entries, regionId);
        return e != null && !e.sourced();
    }

    /** RG-16: true when the region's boys are noted in {@code year} in this game (the era gate, as the intake reads it) */
    public static boolean openIn(SaveGame game, PoolRegion region, int year) {
        return region != null && open(entries(), region.dataId(), year, sourcedOnly(game));
    }

    // ------------------------------------------------------------------------------------------------ the day

    /** @return true on 1 May, the only day the intake runs */
    public static boolean intakeDay(LocalDate day) {
        return day != null && day.getMonth() == Month.MAY && day.getDayOfMonth() == 1; // SEASON-WINDOW-OK: the world's one fixed intake day, 1 May like Ageing (REGENS.md section 12), not a club's season date
    }

    /** The day step: on 1 May only, the intake of the game's regions and clubs. @return the boys noted */
    public static int daily(SaveGame game, LocalDateTime now, RandomSource root) {
        if (game == null || now == null || root == null || !intakeDay(now.toLocalDate())) {
            return 0;
        }
        return intake(game, now, root, CandidatePools.regions(game), ContractManager.uniqueClubs(game),
                Regens.Door.of(game), entries(), sourcedOnly(game));
    }

    /**
     * One intake: the boys on the list grow a year older (one turning 17 goes to the pools, RG-17), then every open region notes its
     * boys and every AI club of a Full or Quick league its own.
     *
     * @param door the game's regen door, or null (regens off, no pool: nothing happens)
     * @return the number of boys noted
     */
    public static int intake(SaveGame game, LocalDateTime now, RandomSource root, List<PoolRegion> regions,
            List<Club> clubs, Regens.Door door, List<Entry> entries, boolean sourcedOnly) {
        if (door == null) {
            return 0;
        }
        int year = now.getYear();
        int season = ContractCalendar.seasonOf(now.toLocalDate());
        List<Boy> up = grow(game);
        // RG-17: the boys who are 17 now come to the pools as the same men, before this year's new boys are noted
        BoyPromotion.promote(game, now, root.fork("boys-up:" + year), up, regions, clubs, c -> simulated(game, c));
        double share = WorldOptions.regenShare(game).share() * BOY_SHARE;
        int noted = 0;
        for (PoolRegion region : regions) {
            if (!open(entries, region.dataId(), year, sourcedOnly)) {
                continue;
            }
            RandomSource rr = root.fork("boys:" + year + ":" + region.dataId());
            for (int slot = 0; slot < region.size(); slot++) {
                RandomSource rng = rr.fork("slot:" + slot);
                if (rng.fork("share").nextDouble() >= share) {
                    continue;
                }
                Boy boy = door.boy(game, region.country(), region.area(), season, now, rng.fork("boy"));
                if (boy != null) {
                    boy.setPlaceholderDate(placeholderDate(entries, region.dataId()));
                    game.getBoys().add(boy);
                    noted++;
                }
            }
        }
        Club ours = game.getCurrentClub();
        for (Club club : clubs) {
            if (club == ours || club.getId() == null || !simulated(game, club)) {
                continue;
            }
            PoolRegion region = CandidatePools.homeRegionOf(game, club);
            if (region == null || !open(entries, region.dataId(), year, sourcedOnly)) {
                continue;
            }
            for (int n = 0; n < CLUB_BOYS; n++) {
                Boy boy = door.boy(game, region.country(), region.area(), season, now,
                        root.fork("boys:" + year + ":club:" + club.getId() + ":" + n));
                if (boy != null) {
                    boy.setPlaceholderDate(placeholderDate(entries, region.dataId()));
                    boy.getFollowedBy().add(club.getId());
                    game.getBoys().add(boy);
                    noted++;
                }
            }
        }
        return noted;
    }

    /** @return the boys of one club's own list (those it follows) */
    public static List<Boy> listOf(SaveGame game, Club club) {
        List<Boy> out = new ArrayList<>();
        for (Boy b : game.getBoys()) {
            if (club != null && b.getFollowedBy().contains(club.getId())) {
                out.add(b);
            }
        }
        return out;
    }

    /** every boy a year older; the boys of 17 (RG-17: now, or kept from an older save) leave the list and are returned */
    private static List<Boy> grow(SaveGame game) {
        for (Boy b : game.getBoys()) {
            Regens.growBoy(b);
        }
        List<Boy> up = new ArrayList<>();
        for (java.util.Iterator<Boy> it = game.getBoys().iterator(); it.hasNext();) {
            Boy b = it.next();
            if (b.getAge() >= Regens.BOY_PRO_AGE) {
                up.add(b);
                it.remove();
            }
        }
        return up;
    }

    /** a Full or Quick league's club: the levels the world simulates match by match (D31) */
    static boolean simulated(SaveGame game, Club club) {
        Detail d = LeagueDetail.of(game, club).detail();
        return d == Detail.FULL || d == Detail.QUICK;
    }
}
