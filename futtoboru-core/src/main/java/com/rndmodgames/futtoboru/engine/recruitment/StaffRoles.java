package com.rndmodgames.futtoboru.engine.recruitment;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.StaffJudgement;
import com.rndmodgames.futtoboru.system.newgame.Backgrounds;
import com.rndmodgames.futtoboru.data.recruitment.PoolRegion;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.RecruitmentData;
import com.rndmodgames.futtoboru.system.generators.LanguageGenerator;
import com.rndmodgames.futtoboru.system.generators.NameGenerator;

/**
 * R-09 (docs/design/RECRUITMENT_AND_TRIALS.md §7): every club has a <b>trainer</b> and a <b>secretary</b>, AI clubs
 * too (D31); the player is the secretary of his own club. Each holder has a {@link StaffJudgement} (judging skills and
 * one bias, for R-04's perception), seeded on his own fork {@code fork("judge:" + personId)}.
 *
 * <p>The posts are kept in {@code Club.staff} (profession id -> person id) like the job-market posts, but they are not
 * on the job market ({@code ClubStaffManager.STAFF_POSITIONS}): an AI club's trainer and secretary are made here, and
 * the player's club's secretary post is never stored (it is the player, {@link #topPostOf}), so the player never
 * "holds two posts". G-05's committee judges the club's secretary ({@link #topPostOf}, BUG-11): the player at his
 * own club, an AI club's own {@code secretary} (so there always is one; a dismissed one is replaced the next day).
 * G-05's committee men (inside {@code Club.committee}, not persons) get a {@code committee-member} judgement too.
 *
 * <p>Profiles, ages and the bias draws are placeholders (D30 A3), listed for review.
 */
public final class StaffRoles {

    /** Mean judging skill per role and group: physical, technical, mental, keeper (placeholder). */
    static final int[] TRAINER_MEANS = { 15, 9, 10, 8 };
    static final int[] SECRETARY_MEANS = { 11, 11, 11, 10 };
    static final int[] COMMITTEE_MEANS = { 9, 9, 13, 7 };
    /** R-04: the captain judges on the field (technical and teamwork best, design §7); not a profession */
    static final int[] CAPTAIN_MEANS = { 10, 13, 12, 7 };
    public static final String CAPTAIN = "captain";
    /** A judging skill is its mean plus a spread of -3..+3 (two dice), on the 3..23 scale (placeholder). */
    static final int SPREAD = 3;
    /** Ages of a generated trainer and secretary (placeholder: the trainer an ex-sprinter or pedestrian). */
    static final int TRAINER_MIN_AGE = 30;
    static final int SECRETARY_MIN_AGE = 28;
    static final int AGE_SPAN = 26;
    /** The share of secretaries who know men in the west of Scotland too (placeholder; R§1.2: recruiting trips). */
    static final double SCOTS_NETWORK = 0.3;
    static final String SCOTLAND_WEST = "scotland-west";

    private StaffRoles() {
    }

    /**
     * Gives every club of the game the posts it lacks (a trainer, a secretary) and every holder (the player too) his
     * judgement. Idempotent: run it every day; it only acts on what is missing.
     *
     * @param root the game's root random source
     * @return how many people were appointed
     */
    public static int ensure(SaveGame game, LocalDateTime today, RandomSource root) {
        if (game == null || root == null) {
            return 0;
        }
        Profession trainer = DatabaseLoader.getInstance().getProfessionByDataId(Profession.TRAINER);
        Profession secretary = DatabaseLoader.getInstance().getProfessionByDataId(Profession.SECRETARY);
        if (trainer == null || secretary == null || trainer.getId() == null || secretary.getId() == null) {
            return 0;
        }
        LocalDateTime day = today != null ? today : game.getGameDate();
        Person owner = game.getOwner();
        Club mine = game.getCurrentClub();
        int appointed = 0;
        for (Club club : ContractManager.uniqueClubs(game)) {
            if (club.getId() == null) {
                continue;
            }
            // TRN-01: a post the committee is filling (notice given, advertised) is not filled for it meanwhile
            if (holder(game, club, trainer) == null
                    && com.rndmodgames.futtoboru.engine.jobs.TrainerHiring.searchOf(game, club) == null) {
                appoint(game, club, trainer, day, root);
                appointed++;
            }
            if (club == mine) {
                // the player is his club's secretary: a man left in the post (a club the player just joined) goes
                Person previous = holder(game, club, secretary);
                if (previous != null && previous != owner) {
                    club.setStaffId(secretary.getId(), null);
                    if (club.getId().equals(previous.getCurrentClubId())) {
                        previous.setCurrentClubId(null);
                    }
                }
            } else if (holder(game, club, secretary) == null && !advertised(game, club, secretary)) {
                appoint(game, club, secretary, day, root);
                appointed++;
            }
        }
        Profession manager = DatabaseLoader.getInstance().getProfessionByDataId(Profession.MANAGER);
        for (Club club : ContractManager.uniqueClubs(game)) {
            // D36-9b: a secretary the job board appointed has no judgement yet (he would recruit blind): he gets his own
            Person boardSecretary = holder(game, club, secretary);
            if (boardSecretary != null && boardSecretary != owner && boardSecretary.getJudgement() == null) {
                boardSecretary.setJudgement(judgementOf(boardSecretary, Profession.SECRETARY, networkOf(club), root));
                RandomSource languages = DatabaseLoader.getRandom() != null ? DatabaseLoader.getRandom() : root;
                LanguageGenerator.assign(boardSecretary, DatabaseLoader.getInstance().getLanguageData(), null, languages);
            }
            // a secretary-manager the job market appointed (old saves; the fallback of topPostOf) judges too
            Person secretaryManager = holder(game, club, manager);
            if (secretaryManager != null && secretaryManager != owner && secretaryManager.getJudgement() == null) {
                secretaryManager.setJudgement(judgementOf(secretaryManager, Profession.SECRETARY, networkOf(club), root));
            }
            committeeJudgements(club, root);
        }
        if (owner != null && owner.getJudgement() == null && owner.getId() != null) {
            if (owner.getBackgroundId() == null) {
                owner.setBackgroundId(Backgrounds.DEFAULT); // never drawn for the player: an old save is a clerk
            }
            owner.setJudgement(judgementOf(owner, Profession.SECRETARY, networkOf(mine), root));
        }
        // MGR-03b: every club latches its rung, every top post without a title takes his club's (draw-free)
        com.rndmodgames.futtoboru.engine.club.TopPost.ensure(game);
        // MGR-07: a club whose rung rose writes its handover letter (the player's) or steps (an AI club's)
        com.rndmodgames.futtoboru.engine.club.Handover.step(game);
        if (appointed > 0) {
            Log.info(Log.ENGINE_JOBS, "StaffRoles", appointed + " trainers and secretaries appointed");
        }
        return appointed;
    }

    /** D36-9b: a secretary who left of his own accord: the club appoints at the advert's deadline (JobManager), not here.
     * A dismissed secretary is replaced the next day as before (his post may be on the board meanwhile). */
    private static boolean advertised(SaveGame game, Club club, Profession post) {
        if (game.getActiveJobOpenings() == null) {
            return false;
        }
        for (com.rndmodgames.futtoboru.data.jobs.JobOpening job : game.getActiveJobOpenings()) {
            if (job != null && job.getStatus() == com.rndmodgames.futtoboru.data.jobs.JobStatus.OPEN
                    && job.isHeldOpen() && club.getId().equals(job.getClubId())
                    && post.getId().equals(job.getProfessionId())) {
                return true;
            }
        }
        return false;
    }

    /** @return the club's trainer, or null */
    public static Person trainerOf(SaveGame game, Club club) {
        return holder(game, club, DatabaseLoader.getInstance().getProfessionByDataId(Profession.TRAINER));
    }

    /**
     * MGR-03b (D73): the club's top post, whatever its rung calls it (secretary, secretary-manager, manager).
     *
     * @return the man G-05's committee judges (BUG-11): the player at his own club, whatever his post is called (an
     *         old save's manager or director too); else the club's secretary; else, while that post is empty, a legacy
     *         manager the job market appointed (a secretary-manager, {@code TopPost}) (or null)
     */
    public static Person topPostOf(SaveGame game, Club club) {
        Person over = appointedOver(game, club);
        if (over != null) {
            return over; // MGR-07b: the man appointed over a top post who refused holds the post (and its powers)
        }
        if (game != null && club != null && club == game.getCurrentClub() && game.getOwner() != null) {
            return game.getOwner();
        }
        Person secretary = holder(game, club, DatabaseLoader.getInstance().getProfessionByDataId(Profession.SECRETARY));
        if (secretary != null) {
            return secretary;
        }
        return holder(game, club, DatabaseLoader.getInstance().getProfessionByDataId(Profession.MANAGER));
    }

    /**
     * MGR-07b: the man a club appointed over a top post who refused the new post ({@code Handover}): he holds the
     * club's {@code manager} post (a real staff post) while he is at the club, so {@link #topPostOf} returns him and
     * the powers of the post follow him; the man who refused keeps his lower post.
     *
     * @return that man, or null (no refusal, or he has left the club or the post)
     */
    public static Person appointedOver(SaveGame game, Club club) {
        com.rndmodgames.futtoboru.data.RungHandover h = club != null ? club.getHandover() : null;
        if (h == null || h.getAppointedId() == null
                || !com.rndmodgames.futtoboru.engine.club.Handover.REFUSE.equals(h.getAnswer())) {
            return null;
        }
        Person man = holder(game, club, DatabaseLoader.getInstance().getProfessionByDataId(Profession.MANAGER));
        return man != null && h.getAppointedId().equals(man.getId()) && club.getId() != null
                && club.getId().equals(man.getCurrentClubId()) ? man : null;
    }

    /**
     * MGR-07b: the man in the club's secretary's post: the player at his own club (also under a man appointed over
     * him: he keeps his post, his eyes and his word), else the club's top post ({@link #topPostOf}).
     */
    public static Person secretaryOf(SaveGame game, Club club) {
        if (game != null && club != null && club == game.getCurrentClub() && game.getOwner() != null) {
            return game.getOwner();
        }
        return topPostOf(game, club);
    }

    /** G-05's committee men get their judgement once their committee exists ({@code fork("judge:committee:...")}). */
    private static void committeeJudgements(Club club, RandomSource root) {
        if (club.getCommittee() == null) {
            return;
        }
        List<com.rndmodgames.futtoboru.data.CommitteeMember> members = club.getCommittee().getMembers();
        for (int i = 0; i < members.size(); i++) {
            com.rndmodgames.futtoboru.data.CommitteeMember m = members.get(i);
            if (m != null && m.getJudgement() == null) {
                String key = (club.getDataId() != null ? club.getDataId() : "id" + club.getId()) + ":" + i + ":"
                        + m.getFullName();
                m.setJudgement(judgementFor(Profession.COMMITTEE_MEMBER, networkOf(club),
                        root.fork("judge:committee:" + key)));
            }
        }
    }

    /**
     * FIX-ARGREV-01 (ARGREV-12, D31): the player's club starts with the staff an AI club has by its first weeks, by the
     * same generator ({@link #generate}): the trainer, and every coaching post its country offers on the start day
     * ({@link StaffPosts#offeredPosts}: the coach, physio, chief scout, assistant and youth coach from their dated
     * rows). Idempotent; a filled post is left alone. Every country alike, no country named.
     *
     * @return how many men were appointed
     */
    public static int seedPlayerClub(SaveGame game, LocalDateTime today, RandomSource root) {
        Club club = game != null ? game.getCurrentClub() : null;
        if (club == null || club.getId() == null || today == null || root == null) {
            return 0;
        }
        String key = (club.getDataId() != null ? club.getDataId() : "id" + club.getId()) + ":" + today.toLocalDate();
        List<String> posts = new ArrayList<>();
        posts.add(Profession.TRAINER);
        posts.addAll(com.rndmodgames.futtoboru.engine.jobs.StaffPosts.offeredPosts(game, club));
        int made = 0;
        for (String id : posts) {
            Profession post = DatabaseLoader.getInstance().getProfessionByDataId(id);
            if (post == null || post.getId() == null || holder(game, club, post) != null) {
                continue;
            }
            Person man = generate(game, club, post, today, root, "staff:" + id + ":" + key);
            man.setCurrentClubId(club.getId());
            club.setStaffId(post.getId(), man.getId());
            if (!Profession.TRAINER.equals(id)) { // a coaching man is paid his post's agreed wage, as one engaged is
                game.getTrainerWages().put(com.rndmodgames.futtoboru.engine.jobs.TrainerHiring.wageKey(club, id),
                        com.rndmodgames.futtoboru.engine.jobs.TrainerHiring.askFor(man, id));
            }
            made++;
        }
        return made;
    }

    /** REV3-13: the club's committee men and staff, as {first, last}: a man made for it shares no given name with them */
    private static List<String[]> menOf(SaveGame game, Club club) {
        List<String[]> out = new ArrayList<>();
        if (club.getCommittee() != null) {
            for (com.rndmodgames.futtoboru.data.CommitteeMember m : club.getCommittee().getMembers()) {
                out.add(new String[] { m.getName(), m.getLastname() });
            }
        }
        for (Long id : club.getStaff().values()) {
            for (Person p : game.getAllPersons()) {
                if (p != null && id != null && id.equals(p.getId())) {
                    out.add(new String[] { p.getName(), p.getLastname() });
                    break;
                }
            }
        }
        return out;
    }

    private static Person holder(SaveGame game, Club club, Profession post) {
        if (game == null || club == null || post == null || post.getId() == null) {
            return null;
        }
        Long id = club.getStaffId(post.getId());
        if (id == null) {
            return null;
        }
        for (Person p : game.getAllPersons()) {
            if (p != null && id.equals(p.getId())) {
                return p;
            }
        }
        return null;
    }

    /** A man generated for the post: a name of the club's country (English without names), languages, judgement. */
    private static void appoint(SaveGame game, Club club, Profession post, LocalDateTime today, RandomSource root) {
        String key = (club.getDataId() != null ? club.getDataId() : "id" + club.getId()) + ":" + today.toLocalDate();
        Person person = generate(game, club, post, today, root, "staff:" + post.getDataId() + ":" + key);
        person.setCurrentClubId(club.getId());
        club.setStaffId(post.getId(), person.getId());
    }

    /**
     * A man made for a post of this club (not yet in it): name, age, languages and judgement from his own streams.
     * TRN-01: also the applicants for a trainer's post.
     *
     * @param stream the fork of the root that draws him ({@code "staff:..."})
     */
    public static Person generate(SaveGame game, Club club, Profession post, LocalDateTime today, RandomSource root,
            String stream) {
        RandomSource rng = root.fork(stream);
        Country country = club.getCountry();
        if (country == null && game.getOwner() != null) {
            country = game.getOwner().getCountry(); // ARG67R-07: a club with no country takes the career's names
        }
        // DC-06r (D80): a country with no names of its own takes the data's default country's
        // FIX-ARGREV-01: a country with a name pool of its own (Argentina) draws from it, never an English name
        String[] name = NameGenerator.generateInWorld(country, today.getYear() - 40, rng, game.getAllPersons(),
                post.getId(), menOf(game, club)); // NAC67-07: unique in the world
        if (country == null) {
            country = DatabaseLoader.getInstance().getCountryByDataId(
                    com.rndmodgames.futtoboru.engine.country.CountryContext.economyDefault());
        }
        Person person = new Person();
        person.setName(name[0]);
        person.setLastname(name[1]);
        person.setCountry(country);
        person.setCurrentCountry(person.getCountry());
        int minAge = post.is(Profession.TRAINER) ? TRAINER_MIN_AGE : SECRETARY_MIN_AGE;
        person.setBirthDate(today.minusYears(minAge + rng.nextInt(AGE_SPAN)).minusDays(rng.nextInt(365)));
        person.setPrimaryProfession(post);
        game.assignId(person);
        game.getAllPersons().add(person);
        person.setJudgement(judgementOf(person, post.getDataId(), networkOf(club), root));
        RandomSource languages = DatabaseLoader.getRandom() != null ? DatabaseLoader.getRandom() : root;
        LanguageGenerator.assign(person, DatabaseLoader.getInstance().getLanguageData(), null, languages);
        return person;
    }

    /**
     * CAREER-07: the judgement of a person with his background's differences. A secretary with no background yet gets
     * one from his own seeded stream ({@code "background:" + id}, so no other stream moves); the player's is the one he
     * picked at New Game (the clerk for an old save). The same model for every secretary (D31). Trainers and committee
     * men have none.
     */
    public static StaffJudgement judgementOf(Person person, String profession, List<String> network, RandomSource root) {
        StaffJudgement base = judgementFor(profession, network, root.fork("judge:" + person.getId()));
        if (!Profession.SECRETARY.equals(profession)) {
            return base;
        }
        if (person.getBackgroundId() == null) {
            person.setBackgroundId(Backgrounds.draw(root.fork("background:" + person.getId())));
            // D31: his fame moves by the background's delta, as the player's does (clamped 0..100)
            int fame = person.getReputation() + Backgrounds.of(person).fame();
            person.setReputation(Math.max(0, Math.min(100, fame)));
        }
        return com.rndmodgames.futtoboru.system.newgame.RpgPicks.judging(person, Backgrounds.apply(base, Backgrounds.of(person))); // DIFF-04
    }

    /** @return the pool regions a man at this club knows men in: the club's region, or none */
    static List<String> networkOf(Club club) {
        List<String> out = new ArrayList<>();
        RecruitmentData data = DatabaseLoader.getInstance().getRecruitmentData();
        if (club != null && data != null) {
            PoolRegion region = CandidatePools.regionOf(club); // ENG65-POOLS: the era's region
            if (region != null) {
                out.add(region.dataId());
            }
        }
        return out;
    }

    /**
     * The judgement of a holder of a post (placeholder profiles, design §7): the trainer judges physique and pace
     * well and likes pace; a committee man judges character and likes a local lad; the secretary is middling at all,
     * with his own bias. Some secretaries know men in the west of Scotland.
     *
     * @param profession {@link Profession#TRAINER}, {@link Profession#SECRETARY}, {@link Profession#COMMITTEE_MEMBER}
     *                   or {@link #CAPTAIN} (R-04)
     * @param network    his own region(s)
     * @param rng        his own fork ({@code "judge:" + id})
     */
    public static StaffJudgement judgementFor(String profession, List<String> network, RandomSource rng) {
        int[] means = Profession.TRAINER.equals(profession) ? TRAINER_MEANS
                : Profession.COMMITTEE_MEMBER.equals(profession) ? COMMITTEE_MEANS
                : CAPTAIN.equals(profession) ? CAPTAIN_MEANS : SECRETARY_MEANS;
        int[] v = new int[4];
        for (int i = 0; i < 4; i++) {
            v[i] = clamp(means[i] - SPREAD + rng.nextInt(SPREAD + 1) + rng.nextInt(SPREAD + 1));
        }
        double u = rng.nextDouble();
        String bias;
        if (Profession.TRAINER.equals(profession)) {
            bias = u < 0.7 ? StaffJudgement.BIAS_PACE : StaffJudgement.BIAS_SIZE;
        } else if (CAPTAIN.equals(profession)) {
            bias = u < 0.6 ? StaffJudgement.BIAS_FLAIR : u < 0.8 ? StaffJudgement.BIAS_SIZE : StaffJudgement.BIAS_LOCAL;
        } else if (Profession.COMMITTEE_MEMBER.equals(profession)) {
            bias = u < 0.6 ? StaffJudgement.BIAS_LOCAL : u < 0.85 ? StaffJudgement.BIAS_SIZE : StaffJudgement.BIAS_SCOTS;
        } else {
            bias = StaffJudgement.BIASES.get(Math.min(StaffJudgement.BIASES.size() - 1,
                    (int) (u * StaffJudgement.BIASES.size())));
        }
        List<String> known = new ArrayList<>(network);
        boolean scots = Profession.SECRETARY.equals(profession)
                && (StaffJudgement.BIAS_SCOTS.equals(bias) || rng.nextDouble() < SCOTS_NETWORK);
        if (scots && !known.contains(SCOTLAND_WEST)) {
            known.add(SCOTLAND_WEST);
        }
        return new StaffJudgement(v[0], v[1], v[2], v[3], bias, known);
    }

    private static int clamp(int x) {
        return Math.max(StaffJudgement.MIN, Math.min(StaffJudgement.MAX, x));
    }
}
