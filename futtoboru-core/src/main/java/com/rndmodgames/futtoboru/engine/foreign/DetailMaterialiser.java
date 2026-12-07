package com.rndmodgames.futtoboru.engine.foreign;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiPredicate;
import java.util.function.Function;

import com.rndmodgames.futtoboru.data.AiSquad;
import com.rndmodgames.futtoboru.data.AiSquadMan;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ContractType;
import com.rndmodgames.futtoboru.data.DetailUpgrade;
import com.rndmodgames.futtoboru.data.DormantMan;
import com.rndmodgames.futtoboru.data.FinancialSnapshot;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.recruitment.ShortlistEntry;
import com.rndmodgames.futtoboru.data.recruitment.WatchTrip;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.RegenProfile;
import com.rndmodgames.futtoboru.data.StaffJudgement;
import com.rndmodgames.futtoboru.data.Stadium;
import com.rndmodgames.futtoboru.engine.finances.BookMoney;
import com.rndmodgames.futtoboru.engine.jobs.StaffPosts;
import com.rndmodgames.futtoboru.engine.jobs.TrainerHiring;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.regen.Regens;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.generators.RatingProfile;
import com.rndmodgames.futtoboru.system.newgame.Detail;

/**
 * LD-07 (D73, docs/design/LEAGUE_DETAIL.md section 3.4 "Scores to Squads"): materialises clubs up to Squads detail.
 * Two triggers, ONE generator path ({@link AiSquads#ensure}, fork {@code detail:<league>:<season>:squads} then
 * {@code club:<id>}):
 * <ul>
 * <li>{@link #raiseLeague}: a league's detail rises from Scores (or Names/Off) to Squads or more, so its clubs get
 * squads;</li>
 * <li>{@link #onEntry}: a club of a lower-detail league enters a competition that needs squads (a T3 club in a
 * European cup, COMPETITIONS_V2 Q3 A): the club alone gets a squad, forked by its <b>own league</b>, never the cup, so
 * the squad is the same man for man as the one its league's rise would have made.</li>
 * </ul>
 * Saved once ({@link SaveGame#getAiSquads()}): a club already materialised keeps its men, whichever trigger came
 * first. AI only.
 *
 * <p>LD-08 (section 3.4 "Squads to Quick/Full"): {@link #raiseToFull} takes a league on from Squads to Quick or Full,
 * on fork {@code detail:<league>:<season>:full} then {@code club:<id>}: each club's saved squad becomes real people
 * records with contracts, its books open from its {@link WealthBand}, its open staff posts (MGR-09
 * {@link StaffPosts}) are filled with generated men and it gets a ground when it has none. Everything made is
 * labelled generated (D65) on the club's {@link DetailUpgrade} row, made once per club.
 *
 * <p>LD-09 (section 3.4 "Downgrade", Q4): {@link #lowerLeague} compacts a league down (Full to Squads to Scores),
 * reversing the LD-08 row: men tied to the player ({@link #keptBy}: signed, sold or watched) stay live, the others
 * fold back into the squad and, below Squads, go to the dormant pool; a later rise draws them back before generating.
 */
public final class DetailMaterialiser {

    private DetailMaterialiser() {
    }

    /** @return true when a league moving from {@code from} to {@code to} crosses up into Squads (needs squads made) */
    public static boolean crossesUp(Detail from, Detail to) {
        return from != null && to != null && !hasSquads(from) && hasSquads(to);
    }

    /** @return true when a level at this detail keeps saved squads (Squads, Quick or Full) */
    public static boolean hasSquads(Detail d) {
        return d != null && d.stars() >= Detail.SQUADS.stars();
    }

    /**
     * A league's detail rose: every club of it gets its squad (made once; one already made is kept). A move that does
     * not cross up into Squads, or one into Quick/Full (real records: {@link #raiseToFull}), makes nothing.
     *
     * @param data   for each club's sourced stars ({@link AiSquads#starsOf}); may be null (no stars)
     * @param names  the name lists of a club (its country)
     * @return the squads of the league's clubs, in {@code clubIds} order; empty when nothing was to be made
     */
    public static List<AiSquad> raiseLeague(SaveGame game, RandomSource root, GameData data, String league,
            String season, Detail from, Detail to, List<String> clubIds, Function<String, AiSquads.Names> names) {
        if (!crossesUp(from, to) || to.canBePlayable()) {
            return Collections.emptyList();
        }
        List<AiSquad> out = new ArrayList<>(clubIds.size());
        for (String clubId : clubIds) {
            out.add(materialise(game, root, data, league, season, clubId, names.apply(clubId)));
        }
        return out;
    }

    /**
     * A club enters a competition. When the competition needs squads and the club's own league runs below Squads
     * (or at Squads, idempotent), the club gets its squad through the same path as its league's rise. A club of a
     * Quick/Full league has real records: null.
     *
     * @param competitionDetail the detail the competition needs (Squads or more needs squads)
     * @param clubLeague        the data id of the club's own league (the fork is named by it, not by the cup)
     * @param clubLeagueDetail  that league's detail in this world
     * @return the club's squad, or null when none is needed (competition below Squads, or a Quick/Full club)
     */
    public static AiSquad onEntry(SaveGame game, RandomSource root, GameData data, Detail competitionDetail,
            String clubLeague, Detail clubLeagueDetail, String season, String clubId, AiSquads.Names names) {
        if (!hasSquads(competitionDetail) || (clubLeagueDetail != null && clubLeagueDetail.canBePlayable())) {
            return null;
        }
        return materialise(game, root, data, clubLeague, season, clubId, names);
    }

    /**
     * The one path: the saved squad, else made by {@link AiSquads} and saved. LD-09: a squad compacted on a downgrade
     * (only the men tied to the player left), or a club with men in the dormant pool, is filled again: the kept men,
     * then the club's dormant men drawn back, then the open places of {@link AiSquads#TEMPLATE} from the squad the
     * seeded fork would have made.
     */
    static AiSquad materialise(SaveGame game, RandomSource root, GameData data, String league, String season,
            String clubId, AiSquads.Names names) {
        List<AiSquads.Star> stars = data == null ? List.of() : AiSquads.starsOf(data, clubId);
        AiSquad saved = AiSquads.find(game, clubId);
        if (saved != null && !saved.isCompacted()) {
            return saved;
        }
        int room = AiSquads.SQUAD_SIZE - (saved == null ? 0 : saved.getMen().size());
        List<AiSquadMan> back = drawBack(game, clubId, room);
        if (saved == null && back.isEmpty()) {
            return AiSquads.ensure(game, root, league, season, clubId, stars, names);
        }
        AiSquad squad = saved != null ? saved : new AiSquad(clubId, league, season);
        squad.getMen().addAll(back);
        List<Position> open = new ArrayList<>(List.of(AiSquads.TEMPLATE));
        Set<String> sourced = new HashSet<>();
        for (AiSquadMan m : squad.getMen()) {
            open.remove(m.getPosition());
            if (m.getPersonId() != null) {
                sourced.add(m.getPersonId());
            }
        }
        // RG-6: the refill's regens as a fresh squad's; a template whose regen is not taken keeps its cooldown as it was
        Regens.Door door = Regens.Door.of(game);
        Map<String, Integer> lastRegen = new HashMap<>();
        if (door != null) {
            for (RegenProfile r : game.getRegenProfiles()) {
                lastRegen.put(r.getId(), r.getLastRegenSeason());
            }
        }
        for (AiSquadMan m : AiSquads.generate(root, league, season, clubId, stars, names, door,
                door == null ? null : AiSquads.countryOf(clubId)).getMen()) {
            boolean taken = squad.getMen().size() < AiSquads.SQUAD_SIZE
                    && (m.getPersonId() == null || !sourced.contains(m.getPersonId())) && open.remove(m.getPosition());
            if (taken) {
                squad.getMen().add(m);
            } else if (m.getRegenOf() != null) {
                RegenProfile t = Regens.profile(game, m.getRegenOf());
                if (t != null) {
                    t.setLastRegenSeason(lastRegen.get(t.getId()));
                }
            }
        }
        squad.setCompacted(false);
        if (saved == null) {
            game.getAiSquads().add(squad);
        }
        return squad;
    }

    /**
     * RG-6: a squad's regen raised to a live record keeps his label and his ceiling, and his body takes the template's
     * shape (his slot's position kept), on his own {@code "regen"} fork ({@code manRng} itself is not drawn). A man who
     * is not a regen, or whose template has left the pool, is unchanged.
     */
    public static void raiseRegen(SaveGame game, AiSquadMan m, Person person, Player player, RandomSource manRng) {
        if (m.getRegenOf() == null) {
            return;
        }
        person.setRegenOf(m.getRegenOf());
        RegenProfile t = Regens.profile(game, m.getRegenOf());
        if (t != null) {
            RandomSource fork = manRng.fork("regen");
            Regens.body(player, t, fork.fork("body"));
            player.setPosition(m.getPosition());
            Regens.rederive(player);
            Regens.traits(player, t, fork);
        }
        if (m.getCeiling() != null) {
            player.setCeiling(Math.max(m.getCeiling(),
                    com.rndmodgames.futtoboru.engine.season.Ceiling.currentR(player)));
        }
    }

    /** the club's men in the dormant pool, in pool order, at most {@code room}; taken out of the pool */
    private static List<AiSquadMan> drawBack(SaveGame game, String clubId, int room) {
        List<AiSquadMan> out = new ArrayList<>();
        Iterator<DormantMan> it = game.getDormantMen().iterator();
        while (it.hasNext() && out.size() < room) {
            DormantMan d = it.next();
            if (clubId.equals(d.getClubId()) && d.getMan() != null) {
                out.add(d.getMan());
                it.remove();
            }
        }
        return out;
    }

    // ------------------------------------------------------------------------------- LD-09: compact a league down

    /**
     * LD-09 (LEAGUE_DETAIL section 3.4 "Downgrade", Q4): whether a man is tied to the player, so he stays live when
     * his league is compacted. {@code liveId} is his runtime person id (null for a man who only lives in a squad),
     * {@code personId} his data id (null for a generated man).
     */
    @FunctionalInterface
    public interface KeptMen {
        boolean kept(Long liveId, String personId);
    }

    /** nobody is kept (a world with no player's club, or a test) */
    public static final KeptMen NOBODY = (liveId, personId) -> false;

    /**
     * The kept-men rule read from the game: men the player's club has signed (at the club now, or it was the club he
     * left), sold (his previous club is the player's) or watched (on its shortlist list in any status, or a watching
     * trip sent for him). A man who is only in a squad (no live record) cannot have been any of those.
     */
    public static KeptMen keptBy(SaveGame game, Long playerClubId) {
        if (playerClubId == null) {
            return NOBODY;
        }
        Set<Long> ids = new HashSet<>();
        for (ShortlistEntry e : game.getShortlist()) {
            if (playerClubId.equals(e.getClub()) && e.getPlayer() != null) {
                ids.add(e.getPlayer());
            }
        }
        for (WatchTrip t : game.getWatchTrips()) {
            if (playerClubId.equals(t.getClub()) && t.getPlayer() != null) {
                ids.add(t.getPlayer());
            }
        }
        for (Person p : game.getAllPersons()) {
            if (p.getId() != null && (playerClubId.equals(p.getCurrentClubId())
                    || playerClubId.equals(p.getPreviousClubId()))) {
                ids.add(p.getId());
            }
        }
        return (liveId, personId) -> liveId != null && ids.contains(liveId);
    }

    /** what a compaction did: men folded back from records into squads, men kept live, men sent to the dormant pool */
    public record Compaction(int folded, int kept, int dormant) {
    }

    /** @return true when a league moving from {@code from} to {@code to} leaves Quick/Full */
    public static boolean crossesDownFromFull(Detail from, Detail to) {
        return from != null && to != null && from.canBePlayable() && !to.canBePlayable();
    }

    /** @return true when a league moving from {@code from} to {@code to} drops below Squads */
    public static boolean crossesDown(Detail from, Detail to) {
        return from != null && to != null && hasSquads(from) && !hasSquads(to);
    }

    /**
     * A league's detail fell: one step at a time on the same day, the reverse of the rises.
     * <ul>
     * <li><b>Quick/Full to Squads:</b> each raised club's generated men fold back into its saved squad (men, ratings
     * and ages kept as the squad holds them); their records and engagements go, unless the man is kept (he stays a
     * live record at the club and in the squad). A man who left the club leaves its squad; a man tied to the player
     * who joined the club joins its squad. Generated staff and a generated ground go, the last balance is kept as a
     * history row and the books fold into the squad's wealth band; the {@link DetailUpgrade} row is removed, so a
     * later rise labels what it makes afresh.</li>
     * <li><b>Squads to Scores:</b> each club's men go to the dormant pool ({@link SaveGame#getDormantMen()}), except
     * the kept men, who stay in a compacted squad of their club; a later rise draws the dormant men back first.</li>
     * </ul>
     *
     * @param world the day and the professions, for the Full step; may be null when the league leaves Squads only
     */
    public static Compaction lowerLeague(SaveGame game, String league, String season, Detail from, Detail to,
            List<Club> clubs, KeptMen kept, FullWorld world) {
        KeptMen rule = kept == null ? NOBODY : kept;
        int folded = 0;
        int keptLive = 0;
        int dormant = 0;
        if (crossesDownFromFull(from, to)) {
            for (Club club : clubs) {
                int[] n = foldClub(game, club, rule, world);
                folded += n[0];
                keptLive += n[1];
            }
        }
        if (crossesDown(from, to)) {
            keptLive = 0;
            for (Club club : clubs) {
                AiSquad squad = AiSquads.find(game, club.getDataId());
                if (squad == null) {
                    continue;
                }
                List<AiSquadMan> stay = new ArrayList<>();
                for (AiSquadMan m : squad.getMen()) {
                    if (rule.kept(m.getLiveId(), m.getPersonId())) {
                        stay.add(m);
                    } else {
                        m.setLiveId(null);
                        game.getDormantMen().add(new DormantMan(league, season, club.getDataId(), m));
                        dormant++;
                    }
                }
                keptLive += stay.size();
                if (stay.isEmpty()) {
                    game.getAiSquads().remove(squad);
                } else {
                    squad.getMen().clear();
                    squad.getMen().addAll(stay);
                    squad.setCompacted(true);
                }
            }
        }
        return new Compaction(folded, keptLive, dormant);
    }

    /** Full to Squads for one club; @return {folded, kept} */
    private static int[] foldClub(SaveGame game, Club club, KeptMen rule, FullWorld world) {
        DetailUpgrade row = upgradeOf(game, club.getDataId());
        AiSquad squad = AiSquads.find(game, club.getDataId());
        if (row == null || squad == null) {
            return new int[] { 0, 0 };
        }
        int folded = 0;
        int keptLive = 0;
        List<Long> ids = row.getGeneratedMen();
        List<AiSquadMan> stay = new ArrayList<>();
        Set<Long> seen = new HashSet<>();
        List<AiSquadMan> men = squad.getMen();
        for (int i = 0; i < men.size(); i++) {
            AiSquadMan m = men.get(i);
            Long id = m.getLiveId() != null ? m.getLiveId() : (i < ids.size() ? ids.get(i) : null);
            Person p = id == null ? null : personOf(game, id);
            if (p == null || !club.getId().equals(p.getCurrentClubId())) {
                continue; // he left the club (or has no record): he leaves its squad
            }
            seen.add(id);
            if (rule.kept(id, m.getPersonId())) {
                m.setLiveId(id);
                keptLive++;
            } else {
                dropRecord(game, club, p);
                m.setLiveId(null);
                folded++;
            }
            stay.add(m);
        }
        // a man tied to the player who joined the club (sold to it) joins its squad, live
        for (Player pl : new ArrayList<>(club.getPlayers())) {
            Long id = pl.getId();
            if (id != null && !seen.contains(id) && !ids.contains(id) && rule.kept(id, null)) {
                Person p = pl.getPerson() != null ? pl.getPerson() : personOf(game, id);
                if (p == null) {
                    continue;
                }
                AiSquadMan joined = new AiSquadMan(p.getDataId(), p.getName(), p.getLastname(),
                        p.getBirthDate() == null ? null : p.getBirthDate().toLocalDate().toString(), pl.getPosition(),
                        AiSquads.LEVEL, p.getDataId() == null);
                joined.setLiveId(id);
                joined.setRegenOf(p.getRegenOf()); // RG-6: a regen stays one in the squad
                if (p.getRegenOf() != null) {
                    joined.setCeiling(pl.getCeiling());
                }
                stay.add(joined);
                keptLive++;
            }
        }
        men.clear();
        men.addAll(stay);

        // generated staff go
        if (world != null && world.professions() != null) {
            for (String post : StaffPosts.POSTS) {
                Profession prof = world.professions().apply(post);
                if (prof == null || prof.getId() == null) {
                    continue;
                }
                Long staffId = club.getStaffId(prof.getId());
                if (staffId != null && row.getGeneratedStaff().contains(staffId)) {
                    club.setStaffId(prof.getId(), null);
                    game.getTrainerWages().remove(TrainerHiring.wageKey(club, post));
                    Person man = personOf(game, staffId);
                    if (man != null) {
                        game.getAllPersons().remove(man);
                    }
                }
            }
        }
        if (row.isGeneratedGround()) {
            club.setStadium(null);
        }
        // the books fold into the band; the last balance stays as a history row
        squad.setWealthBand(row.getWealthBand());
        if (world != null && world.day() != null && club.getClubBalance() != null) {
            club.addFinancialSnapshot(
                    new FinancialSnapshot(club.getId(), world.day().atStartOfDay(), club.getClubBalance()));
        }
        game.getDetailUpgrades().remove(row);
        return new int[] { folded, keptLive };
    }

    /** a man's records and engagements go: he lives on in his club's squad */
    private static void dropRecord(SaveGame game, Club club, Person p) {
        Long id = p.getId();
        club.getPlayers().removeIf(pl -> id.equals(pl.getId()));
        game.getAllPlayers().removeIf(pl -> id.equals(pl.getId()));
        club.getPlayerContracts().removeIf(k -> id.equals(k.getPlayerId()));
        game.getAllPersons().remove(p);
    }

    private static Person personOf(SaveGame game, Long id) {
        for (Person p : game.getAllPersons()) {
            if (id.equals(p.getId())) {
                return p;
            }
        }
        return null;
    }

    // ------------------------------------------------------------------------------------- LD-08: Squads to Full

    /** placeholder (D30): a staff man's age on the day, [STAFF_AGE_MIN, STAFF_AGE_MIN + STAFF_AGE_SPAN) */
    public static final int STAFF_AGE_MIN = 35;
    public static final int STAFF_AGE_SPAN = 25;
    /** placeholder (D30): a generated staff man's skill in each judging group, [SKILL_MIN, SKILL_MIN + SKILL_SPAN) */
    public static final int SKILL_MIN = 6;
    public static final int SKILL_SPAN = 12;
    /** placeholder (D30): a man's wage is the band's middling wage times (WAGE_BASE + his rating) */
    public static final double WAGE_BASE = 0.5;
    /** placeholder (D30): an engagement runs 1 to CONTRACT_YEARS seasons of the club's country */
    public static final int CONTRACT_YEARS = 3;

    /**
     * What a Full step needs from the world: the day, the name lists of a club, a profession by its data id and
     * whether a staff post is open at a club (ladder.json). {@link #live} reads the loaded game; tests pass their own.
     */
    public record FullWorld(LocalDate day, Function<String, AiSquads.Names> names,
            Function<String, Profession> professions, BiPredicate<Club, String> postOpen) {

        /** the loaded game's professions and the ladder's dated posts */
        public static FullWorld live(LocalDate day, Function<String, AiSquads.Names> names) {
            return new FullWorld(day, names, id -> DatabaseLoader.getInstance().getProfessionByDataId(id),
                    (club, post) -> StaffPosts.offered(club, post, day));
        }
    }

    /** LEAGUE_DETAIL section 3.4: the named seeded fork of the Squads to Quick/Full step of a league in a season */
    public static String fullForkName(String league, String season) {
        return "detail:" + league + ":" + season + ":full";
    }

    /** @return true when a league moving from {@code from} to {@code to} crosses up into Quick/Full */
    public static boolean crossesToFull(Detail from, Detail to) {
        return from != null && to != null && !from.canBePlayable() && to.canBePlayable();
    }

    /** @return the club's Full upgrade row (by data id), or null when it was never raised */
    public static DetailUpgrade upgradeOf(SaveGame game, String clubId) {
        for (DetailUpgrade u : game.getDetailUpgrades()) {
            if (clubId.equals(u.getClubId())) {
                return u;
            }
        }
        return null;
    }

    /**
     * A league's detail rose into Quick or Full: one step at a time on the same day, Squads first when the league ran
     * below it (the one squads path), then each club's records. A club already raised keeps what it has.
     *
     * @param clubs the league's club records (each with its data id and runtime id), in league order
     * @return the upgrade rows of the league's clubs, in {@code clubs} order; empty when the move does not cross up
     */
    public static List<DetailUpgrade> raiseToFull(SaveGame game, RandomSource root, GameData data, String league,
            String season, Detail from, Detail to, List<Club> clubs, FullWorld world) {
        if (!crossesToFull(from, to)) {
            return Collections.emptyList();
        }
        List<AiSquad> squads = new ArrayList<>(clubs.size());
        for (Club club : clubs) {
            squads.add(materialise(game, root, data, league, season, club.getDataId(),
                    world.names().apply(club.getDataId())));
        }
        Map<AiSquad, WealthBand> bands = WealthBand.assign(squads);
        RandomSource fork = root.fork(fullForkName(league, season));
        List<DetailUpgrade> out = new ArrayList<>(clubs.size());
        for (int i = 0; i < clubs.size(); i++) {
            Club club = clubs.get(i);
            DetailUpgrade done = upgradeOf(game, club.getDataId());
            if (done == null) {
                done = raiseClub(game, fork.fork("club:" + club.getDataId()), league, season, to, club, squads.get(i),
                        bands.get(squads.get(i)), world);
                game.getDetailUpgrades().add(done);
            }
            out.add(done);
        }
        return out;
    }

    /** one club's Full records from its saved squad and band (draws in a fixed order: men, staff) */
    private static DetailUpgrade raiseClub(SaveGame game, RandomSource rng, String league, String season, Detail to,
            Club club, AiSquad squad, WealthBand band, FullWorld world) {
        LocalDate day = world.day();
        int year = Integer.parseInt(season.substring(0, 4));
        DetailUpgrade row = new DetailUpgrade(club.getDataId(), club.getId(), league, season, to.id(), day);
        row.setWealthBand(band.id());

        // the ground, when the club has none
        if (club.getStadium() == null) {
            Stadium ground = new Stadium();
            ground.setName(club.getName() + " Ground");
            ground.setCapacity(band.capacity());
            ground.setValue(band.groundValue());
            ground.setOwned(true);
            ground.setAnnualRent(BigDecimal.ZERO);
            club.setStadium(ground);
            row.setGeneratedGround(true);
        }

        // the books open from the band (a club with books of its own keeps them)
        if (club.getClubBalance() == null || club.getClubBalance().signum() == 0) {
            BigDecimal opening = BookMoney.toBooks(club, band.opening(), day);
            club.setClubBalance(opening);
            row.setOpeningBalance(opening);
            club.addFinancialSnapshot(new FinancialSnapshot(club.getId(), day.atStartOfDay(), opening));
        }

        // the squad's men become people, players and engagements
        Profession playerProfession = world.professions().apply(Profession.PLAYER);
        LocalDateTime start = day.atStartOfDay();
        int n = 0;
        for (AiSquadMan m : squad.getMen()) {
            RandomSource manRng = rng.fork("man:" + n++);
            Person live = m.getLiveId() == null ? null : personOf(game, m.getLiveId());
            if (live != null && club.getId().equals(live.getCurrentClubId())) {
                // LD-09: a man kept live through a downgrade keeps his record and engagement
                row.getGeneratedMen().add(live.getId());
                continue;
            }
            m.setLiveId(null);
            Person person = new Person();
            person.setName(m.getFirstName());
            person.setLastname(m.getLastName());
            person.setBirthDate(birthOf(m.getBorn()));
            person.setCountry(club.getCountry());
            person.setCurrentCountry(club.getCountry());
            person.setPrimaryProfession(playerProfession);
            game.assignId(person);
            person.setCurrentClubId(club.getId());
            game.getAllPersons().add(person);

            Player player = new Player();
            player.setId(person.getId());
            player.setPerson(person);
            player.setPosition(m.getPosition());
            RatingProfile.applyContinuous(player, m.getPosition(), m.getR(), RatingProfile.ageOn(m.getBorn(), year),
                    List.of(), manRng);
            // RG-3a: a generated man's ceiling from his own "ceiling" fork (manRng itself is not drawn)
            com.rndmodgames.futtoboru.engine.season.Ceiling.assignGenerated(player,
                    com.rndmodgames.futtoboru.engine.contracts.ContractTerms.age(player, day), day.getYear(), manRng);
            raiseRegen(game, m, person, player, manRng);
            club.getPlayers().add(player);
            game.getAllPlayers().add(player);
            row.getGeneratedMen().add(person.getId());

            PlayerContract contract = new PlayerContract();
            contract.setId(game.getIdAllocator().nextId());
            contract.setPlayerId(person.getId());
            contract.setClubId(club.getId());
            contract.setSeason(year);
            contract.setStartDate(start);
            // FIX-REDDEV: the engagement ends with a season of the club's own country (30 April; 31 December)
            int first = com.rndmodgames.futtoboru.engine.contracts.ContractCalendar.seasonOf(club, day);
            LocalDateTime end = com.rndmodgames.futtoboru.engine.contracts.ContractCalendar.seasonEnd(club,
                    first + manRng.nextInt(CONTRACT_YEARS));
            contract.setEndDate(end);
            contract.setContractLengthMonths((int) Math.max(1, ChronoUnit.MONTHS.between(start, end)));
            contract.setContractType(ContractType.PROFESSIONAL);
            contract.setWeeklyWage(band.wage().multiply(BigDecimal.valueOf(WAGE_BASE + m.getR()))
                    .setScale(2, RoundingMode.HALF_UP)); // engine pounds, as contract terms are (ECO-06)
            contract.setIsActive(true);
            club.addPlayerContract(contract);
        }

        // the open staff posts, filled with generated men
        AiSquads.Names names = world.names().apply(club.getDataId());
        for (String post : StaffPosts.POSTS) {
            Profession p = world.professions().apply(post);
            if (p == null || p.getId() == null || !world.postOpen().test(club, post)
                    || club.getStaffId(p.getId()) != null) {
                continue;
            }
            RandomSource staffRng = rng.fork("staff:" + post);
            String[] name = names.draw(start.getYear() - STAFF_AGE_MIN - STAFF_AGE_SPAN / 2, staffRng); // RG-1b
            Person man = new Person();
            man.setName(name[0]);
            man.setLastname(name[1]);
            man.setBirthDate(start.minusYears(STAFF_AGE_MIN + staffRng.nextInt(STAFF_AGE_SPAN))
                    .minusDays(staffRng.nextInt(365)));
            man.setCountry(club.getCountry());
            man.setCurrentCountry(club.getCountry());
            man.setPrimaryProfession(p);
            man.setJudgement(new StaffJudgement(skill(staffRng), skill(staffRng), skill(staffRng), skill(staffRng),
                    null, Collections.emptyList()));
            game.assignId(man);
            man.setCurrentClubId(club.getId());
            game.getAllPersons().add(man);
            club.setStaffId(p.getId(), man.getId());
            game.getTrainerWages().put(TrainerHiring.wageKey(club, post), band.staffPence());
            row.getGeneratedStaff().add(man.getId());
        }
        return row;
    }

    private static int skill(RandomSource rng) {
        return SKILL_MIN + rng.nextInt(SKILL_SPAN);
    }

    /** an ISO date, or a bare year (1 July), or null */
    static LocalDateTime birthOf(String born) {
        if (born == null || born.length() < 4) {
            return null;
        }
        try {
            if (born.length() >= 10) {
                return LocalDate.parse(born.substring(0, 10)).atStartOfDay();
            }
            return LocalDate.of(Integer.parseInt(born.substring(0, 4)), 7, 1).atStartOfDay();
        } catch (RuntimeException e) {
            return null;
        }
    }
}
