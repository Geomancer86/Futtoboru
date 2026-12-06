package com.rndmodgames.futtoboru.engine.foreign;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.BiPredicate;
import java.util.function.Function;

import com.rndmodgames.futtoboru.data.AiSquad;
import com.rndmodgames.futtoboru.data.AiSquadMan;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ContractType;
import com.rndmodgames.futtoboru.data.DetailUpgrade;
import com.rndmodgames.futtoboru.data.FinancialSnapshot;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.StaffJudgement;
import com.rndmodgames.futtoboru.data.Stadium;
import com.rndmodgames.futtoboru.engine.finances.BookMoney;
import com.rndmodgames.futtoboru.engine.jobs.StaffPosts;
import com.rndmodgames.futtoboru.engine.jobs.TrainerHiring;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.generators.NameGenerator;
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

    /** the one path: the saved squad, else made by {@link AiSquads} and saved */
    static AiSquad materialise(SaveGame game, RandomSource root, GameData data, String league, String season,
            String clubId, AiSquads.Names names) {
        List<AiSquads.Star> stars = data == null ? List.of() : AiSquads.starsOf(data, clubId);
        return AiSquads.ensure(game, root, league, season, clubId, stars, names);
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
    /** placeholder (D30): an engagement runs to the end of June, 1 to CONTRACT_YEARS years after the season starts */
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
            club.getPlayers().add(player);
            game.getAllPlayers().add(player);
            row.getGeneratedMen().add(person.getId());

            PlayerContract contract = new PlayerContract();
            contract.setId(game.getIdAllocator().nextId());
            contract.setPlayerId(person.getId());
            contract.setClubId(club.getId());
            contract.setSeason(year);
            contract.setStartDate(start);
            LocalDateTime end = LocalDate.of(year + 1 + manRng.nextInt(CONTRACT_YEARS), 6, 30).atTime(23, 59, 59);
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
            String[] name = NameGenerator.generateName(names.first(), names.last(), staffRng);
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
