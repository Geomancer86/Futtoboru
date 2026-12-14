package com.rndmodgames.futtoboru.engine.jobs;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.data.CareerRecord;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.jobs.ApplicationStatus;
import com.rndmodgames.futtoboru.data.jobs.JobApplication;
import com.rndmodgames.futtoboru.data.jobs.Predecessor;
import com.rndmodgames.futtoboru.data.jobs.SecretaryMove;
import com.rndmodgames.futtoboru.data.jobs.SuccessionOffer;
import com.rndmodgames.futtoboru.engine.career.CareerLanguages;
import com.rndmodgames.futtoboru.engine.career.Heirs;
import com.rndmodgames.futtoboru.engine.career.Inheritance;
import com.rndmodgames.futtoboru.engine.committee.CommitteeManager;
import com.rndmodgames.futtoboru.engine.country.CountryContext;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.StaffRoles;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.generators.LanguageGenerator;
import com.rndmodgames.futtoboru.system.generators.NameGenerator;
import com.rndmodgames.futtoboru.system.newgame.Backgrounds;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * CAREER-12 (D66 Q8): succession. When the player's secretary retires (of his own choice from {@link #MAY_RETIRE_AT},
 * asked to from {@link #ASKED_AT}, the committee ending it at {@link #FORCED_AT}) or dies, the career may go on in the
 * same save as a new man the committee names (three to choose from: background, fame from the club's standing, skills
 * starting low), or end on the career summary. FIX-SUCCESSION-CHOICE ("the game should follow me"): the player's man is
 * never replaced without his choice: a forced offer waits on him ({@link #awaitsPlayer}: the day does not move on) and
 * is never answered by the committee; a dismissal leaves him out of work on the job market, never followed by another
 * man. The letters go through the {@code MessageManager}, URGENT, with the why line (age, reason). The old man stays in the world,
 * retired; his record goes in {@code SaveGame.predecessors}; a successful one leaves the new man a small name and
 * committee-trust bonus, shown as a why line. A committee man keeps his own skills; a man of a successor kind (SUCC-02,
 * {@link #choose(SaveGame, RandomSource, Person, String, MessageManager)}) takes a share through {@link Inheritance}.
 * AI secretaries retire by the same
 * age rule and their clubs appoint a successor through the usual vacancy flow ({@code StaffRoles}, {@link SecretaryMoves}).
 * Every number is a placeholder (D30). Draw-free except the seeded streams named below.
 */
public final class Succession {

    /** he may retire of his own choice from this age */
    public static final int MAY_RETIRE_AT = 60;
    /** the committee asks him to go from this age */
    public static final int ASKED_AT = 70;
    /** the committee ends it at this age */
    public static final int FORCED_AT = 73;
    public static final int CANDIDATES = 3;
    /** SUCC-07 (placeholder, until SUCC-01's succession.json): a hand-over before this age costs the legacy a share */
    public static final int HANDOVER_FREE_AT = 60;
    /** SUCC-07 (placeholder): the share of the legacy an early hand-over loses, percent */
    public static final int EARLY_HANDOVER_COST_PERCENT = 50;
    /** SUCC-07 (placeholder): the goodwill a man who stays on the committee leaves his successor */
    /** SUCC-07 (placeholder): an AI top-post man of this age to 59 may hand over of his own choice, per month */
    public static final int AI_HANDOVER_MIN_AGE = 50;
    static final double AI_HANDOVER_PER_MONTH = 0.001;
    /** a predecessor needs this much fame to leave a legacy; the bonus is a fifth of the excess, at most */
    public static final int LEGACY_MIN_FAME = 60;
    public static final int LEGACY_FAME_MAX = 6;
    /** an AI man's chance each month: retiring (per year of age over 59, percent) and dying (per year over 59, per mille) */
    static final double RETIRE_PER_YEAR = 0.01;
    static final double DEATH_PER_YEAR = 0.0005;
    /** candidates are this old: base plus a draw of the span */
    static final int CANDIDATE_MIN_AGE = 28;
    static final int CANDIDATE_AGE_SPAN = 18;
    /** fame a candidate gains per step of the club's standing (small 0, middling 1, leading 2) */
    static final int FAME_PER_RANK = 2;

    public static final String MSG_TYPE = "SUCCESSION";
    /** the why line of the legacy bonus ({@code fame_why_predecessor}) */
    public static final String FAME_PREDECESSOR = "predecessor";

    private Succession() {
    }

    /** @return his age in whole years on {@code day} (0 when his birth is unknown) */
    public static int age(Person p, LocalDateTime day) {
        return p == null || p.getBirthDate() == null || day == null ? 0
                : (int) ChronoUnit.YEARS.between(p.getBirthDate(), day);
    }

    /**
     * FIX-SUCCESSION-CHOICE: true while the player must answer: a forced offer (he is 73, or has died) or a career he
     * ended. The day does not move on; the full-screen choice (or the career summary) is shown.
     */
    public static boolean awaitsPlayer(SaveGame game) {
        SuccessionOffer offer = game == null ? null : game.getSuccession();
        return offer != null && (offer.isForced() || offer.isEnded());
    }

    /** @return true when the player's secretary may retire of his own choice and nothing is pending */
    public static boolean mayRetire(SaveGame game) {
        Person owner = game == null ? null : game.getOwner();
        return owner != null && !owner.isRetired() && game.getSuccession() == null
                && age(owner, game.getGameDate()) >= MAY_RETIRE_AT;
    }

    /** the legacy fame a man leaves his successor: 0 below {@link #LEGACY_MIN_FAME} */
    public static int legacyFame(Person old) {
        int excess = old == null ? 0 : old.getReputation() - 50;
        return old != null && old.getReputation() >= LEGACY_MIN_FAME ? Math.min(LEGACY_FAME_MAX, Math.max(1, excess / 5)) : 0;
    }

    /** FIX-SUCC-FAME: true when the man's name is a player's: a player's or retired player's post, or a man on a club's books */
    public static boolean knownAsPlayer(SaveGame game, Person man) {
        if (man == null) {
            return false;
        }
        Profession pro = man.getPrimaryProfession();
        if (pro != null ? pro.is(Profession.PLAYER) || pro.is(Profession.RETIRED_PLAYER) : man.isRetired()) {
            return true;
        }
        if (game != null && man.getId() != null) {
            for (Club c : game.getAllClubs()) {
                for (com.rndmodgames.futtoboru.data.Player pl : c.getPlayers()) {
                    if (pl != null && pl.getPerson() != null && man.getId().equals(pl.getPerson().getId())) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /**
     * FIX-SUCC-FAME: the man's fame as the secretary he would be (what a card shows and the take carries), never his
     * playing name: a man known as a player starts as a new man of his background at the club's standing, at most his
     * own name; any other man keeps his reputation.
     */
    public static int managerialFame(SaveGame game, Person man) {
        int own = man.getReputation() == null ? 50 : man.getReputation();
        if (!knownAsPlayer(game, man)) {
            return own;
        }
        Person old = game == null ? null : game.getOwner();
        Club club = old != null && old.getCurrentClubId() != null ? game.getClubById(old.getCurrentClubId()) : null;
        int rank = club != null ? SecretaryMoves.rank(game, club) : 0;
        return Math.min(own, Math.max(0, Math.min(100,
                Backgrounds.startFame(Backgrounds.of(man)) + FAME_PER_RANK * rank)));
    }

    /** SUCC-07: true when the pending offer is a hand-over before {@link #HANDOVER_FREE_AT}: the legacy pays a share */
    public static boolean earlyHandover(SaveGame game) {
        SuccessionOffer offer = game == null ? null : game.getSuccession();
        Person old = game == null ? null : game.getOwner();
        return offer != null && SuccessionOffer.HANDOVER.equals(offer.getReason()) && old != null
                && age(old, game.getGameDate()) < HANDOVER_FREE_AT;
    }

    /** SUCC-07: the legacy fame the owner's pending offer would leave: {@link #legacyFame} less the early share */
    public static int legacyFor(SaveGame game) {
        int fame = legacyFame(game == null ? null : game.getOwner());
        return earlyHandover(game) ? fame * (100 - EARLY_HANDOVER_COST_PERCENT) / 100 : fame;
    }

    /** SUCC-04: the share of the legacy that passes: 100, less the early hand-over cost (SUCC-07) */
    public static int legacyPercent(SaveGame game) {
        return earlyHandover(game) ? 100 - EARLY_HANDOVER_COST_PERCENT : 100;
    }

    /**
     * SUCC-04: the rules {@link #choose} would hand over by for a man of a kind, for the cards' preview.
     *
     * @return the rules, or null when nothing is pending
     */
    public static Inheritance.Rules previewRules(SaveGame game, Person man) {
        SuccessionOffer offer = game == null ? null : game.getSuccession();
        Person old = game == null ? null : game.getOwner();
        if (offer == null || offer.isEnded() || old == null) {
            return null;
        }
        Club club = old.getCurrentClubId() != null ? game.getClubById(old.getCurrentClubId()) : null;
        Predecessor gone = new Predecessor();
        gone.setReason(offer.getReason());
        gone.setSeasons(game.careerRecord().getSeasons());
        return rules(old, gone, club, CommitteeManager.seasonOf(game, game.getGameDate()), man)
                .withLegacyPercent(legacyPercent(game));
    }

    /** SUCC-04: exactly what taking {@code man} as {@code kind} would pass and lose (null: nothing pending) */
    public static Inheritance.Preview preview(SaveGame game, Person man, String kind) {
        Inheritance.Rules rules = previewRules(game, man);
        if (rules != null && man != null) {
            ensureJudgement(game, man); // as the take will: a man outside the world judges as he will once in it
        }
        return rules == null || !Inheritance.isKind(kind) ? null
                : Inheritance.preview(game.getOwner(), man, kind, heirRules(rules, game, man, kind));
    }

    /**
     * SUCC-06 (Q-6): an heir's own marks on the rules: a boyhood in the club (his schooling) adds committee trust and
     * fan standing; an heir under the data's minimum age loses trust and fan standing and carries only a share of the
     * name. Any other kind keeps the rules as they are.
     */
    static Inheritance.Rules heirRules(Inheritance.Rules rules, SaveGame game, Person man, String kind) {
        if (rules == null || !Inheritance.HEIR.equals(kind) || man == null) {
            return rules;
        }
        String c = rules.country();
        int y = rules.year();
        int trust = Heirs.trustBonus(man, c, y);
        int fans = Heirs.fansBonus(man, c, y);
        int percent = rules.legacyPercent();
        if (isYoungHeir(game, man, kind, rules)) {
            trust += Heirs.youngTrust(c, y);
            fans += Heirs.youngFans(c, y);
            percent = percent * Heirs.youngLegacyPercent(c, y) / 100;
        }
        return rules.withLegacyPercent(percent).withBonus(trust, fans);
    }

    /** SUCC-06 (Q-6): true when an heir is under the minimum age of the data on the day */
    static boolean isYoungHeir(SaveGame game, Person man, String kind, Inheritance.Rules rules) {
        return Inheritance.HEIR.equals(kind) && rules != null
                && Heirs.young(age(man, game.getGameDate()), rules.country(), rules.year());
    }

    /**
     * SUCC-06 (Q-6): the why line of a young heir ("X is 16, under 21: the committee trusts him 5 less ..."), or null
     * when he is not young or not an heir
     */
    public static String youngHeirLine(SaveGame game, Person man, String kind) {
        Inheritance.Rules rules = previewRules(game, man);
        if (!isYoungHeir(game, man, kind, rules)) {
            return null;
        }
        String c = rules.country();
        int y = rules.year();
        return LanguageModLoader.format("succession_heir_young", age(man, game.getGameDate()),
                com.rndmodgames.futtoboru.engine.career.FamilyRules.heirMinAge(c, y), -Heirs.youngTrust(c, y),
                -(int) com.rndmodgames.futtoboru.engine.career.SuccessionRules.youngHeir("fan-tiers", c, y),
                100 - Heirs.youngLegacyPercent(c, y));
    }

    /** SUCC-07: the why line of an early hand-over ("the legacy pays a share"), null when it costs nothing */
    public static String handoverCostLine(SaveGame game) {
        if (!earlyHandover(game)) {
            return null;
        }
        Person old = game.getOwner();
        return LanguageModLoader.format("succession_handover_cost", age(old, game.getGameDate()), HANDOVER_FREE_AT,
                EARLY_HANDOVER_COST_PERCENT, legacyFame(old), legacyFor(game));
    }

    /**
     * SUCC-07: the player opens a voluntary hand-over of the club (any age, only with a club). It only opens the
     * choice: nothing changes until he takes a man ({@link #choose}); "Stay on" ({@link #decline}) closes it. No letter.
     *
     * @return the offer, or null when he has no club
     */
    public static SuccessionOffer handOver(SaveGame game) {
        Person owner = game == null ? null : game.getOwner();
        if (owner == null || owner.getId() == null || owner.isRetired() || owner.getCurrentClubId() == null) {
            return null;
        }
        if (game.getSuccession() != null) {
            return game.getSuccession();
        }
        SuccessionOffer offer = new SuccessionOffer(SuccessionOffer.HANDOVER, game.getGameDate(), owner.getId(),
                owner.getCurrentClubId(), false);
        game.setSuccession(offer);
        return offer;
    }

    /** SUCC-07: the player's pick of the old man's fate on the pending offer; @return false when none or unknown */
    public static boolean setFate(SaveGame game, String fate) {
        SuccessionOffer offer = game == null ? null : game.getSuccession();
        if (offer == null || offer.isEnded() || !(SuccessionOffer.FATE_COMMITTEE.equals(fate)
                || SuccessionOffer.FATE_ELSEWHERE.equals(fate) || SuccessionOffer.FATE_RETIRED.equals(fate))) {
            return false;
        }
        offer.setFate(fate);
        return true;
    }

    /** the committee confidence that goes with it: half, at least one when there is a legacy */
    public static int legacyTrust(int fame) {
        return fame <= 0 ? 0 : Math.max(1, fame / 2);
    }

    // ------------------------------------------------------------------------------------------------ the offer

    /**
     * The committee names its men: the player's secretary is going. Does nothing when an offer is pending already.
     *
     * @param forced false: he may stay on (decline)
     * @return the offer
     */
    public static SuccessionOffer offer(SaveGame game, String reason, boolean forced) {
        return offer(game, reason, forced, null);
    }

    /**
     * As {@link #offer(SaveGame, String, boolean)}, the letter delivered through {@code messages} (the inbox and the
     * log; null: added to the inbox directly, logged the same).
     */
    public static SuccessionOffer offer(SaveGame game, String reason, boolean forced, MessageManager messages) {
        Person owner = game == null ? null : game.getOwner();
        if (owner == null || owner.getId() == null) {
            return null;
        }
        if (game.getSuccession() != null) {
            return game.getSuccession();
        }
        Long club = owner.getCurrentClubId() != null ? owner.getCurrentClubId() : owner.getPreviousClubId();
        if (!SuccessionOffer.JOBLESS.equals(reason) && owner.getCurrentClubId() == null) {
            club = null; // jobless men have no post to hand over
        }
        SuccessionOffer offer = new SuccessionOffer(reason, game.getGameDate(), owner.getId(), club, forced);
        game.setSuccession(offer);
        boolean died = SuccessionOffer.DIED.equals(reason);
        boolean jobless = SuccessionOffer.JOBLESS.equals(reason);
        if (SuccessionOffer.HANDOVER.equals(reason)) {
            return handOver(game);
        }
        String text = LanguageModLoader.format(died ? "succession_offer_text_died" : jobless ? "succession_offer_text_jobless"
                : "succession_offer_text_retired",
                owner.getLastname() != null ? owner.getLastname() : owner.getName())
                + "\n\n" + whyLine(owner, reason, game.getGameDate())
                + (forced ? "\n\n" + LanguageModLoader.getValue("succession_letter_choice") : "");
        letter(game, messages, died ? "succession_offer_title_died" : jobless ? "succession_offer_title_jobless"
                : "succession_offer_title_retired", text, MessagePriority.URGENT);
        Log.info(Log.ENGINE_JOBS, "Succession", fullName(owner) + " (" + age(owner, game.getGameDate()) + ", " + reason
                + (forced ? ", forced" : "") + "): the committee names its men; the player chooses");
        return offer;
    }

    /** FIX-SUCCESSION-CHOICE: the letter's why line: "Why: John Smith, aged 74 (retired)." */
    public static String whyLine(Person man, String reason, LocalDateTime day) {
        return LanguageModLoader.format("succession_letter_why", fullName(man), age(man, day),
                LanguageModLoader.getValue(reasonKey("reason", reason)));
    }

    /** the bundle key for a reason: {@code "why"} (the card's line) or {@code "reason"} (a word in the history) */
    public static String reasonKey(String kind, String reason) {
        boolean died = SuccessionOffer.DIED.equals(reason);
        boolean jobless = SuccessionOffer.JOBLESS.equals(reason);
        if (SuccessionOffer.HANDOVER.equals(reason)) {
            return "why".equals(kind) ? "succession_offer_why_handover" : "succession_reason_handover";
        }
        if ("why".equals(kind)) {
            return died ? "succession_offer_why_died" : jobless ? "succession_offer_why_jobless" : "succession_offer_why_retired";
        }
        return died ? "succession_reason_died" : jobless ? "succession_reason_jobless" : "succession_reason_retired";
    }

    /** He stays on (only an offer that is not forced). The letters of this age are not sent again. */
    public static boolean decline(SaveGame game) {
        SuccessionOffer offer = game == null ? null : game.getSuccession();
        if (offer == null || offer.isForced() || offer.isEnded()) {
            return false;
        }
        game.setSuccession(null);
        return true;
    }

    /**
     * The men the committee would name: the same three for the same offer (a seeded stream per offer and place).
     * They are not in the world until one is chosen. Backgrounds differ where the data allows.
     */
    public static List<Person> candidates(SaveGame game, RandomSource root) {
        SuccessionOffer offer = game == null ? null : game.getSuccession();
        List<Person> out = new ArrayList<>();
        if (offer == null || root == null) {
            return out;
        }
        Club club = offer.getClub() != null ? game.getClubById(offer.getClub()) : null;
        Person old = game.getOwner();
        // FIX-SUCCESSION-CHOICE (D80): the club's country (else his own) and the name pool of the men's birth decade
        // (NameGenerator falls back to the default country's pool only when the country has none)
        Country country = club != null && club.getCountry() != null ? club.getCountry()
                : old != null ? old.getCountry() : null;
        int rank = club != null ? SecretaryMoves.rank(game, club) : 0;
        List<String> used = new ArrayList<>();
        for (int i = 0; i < CANDIDATES; i++) {
            RandomSource rng = root.fork("succession:" + offer.getPerson() + ":" + offer.getDate().toLocalDate() + ":" + i);
            Person p = new Person();
            LocalDateTime born = offer.getDate().minusYears(CANDIDATE_MIN_AGE + rng.nextInt(CANDIDATE_AGE_SPAN))
                    .minusDays(rng.nextInt(365));
            String[] name = NameGenerator.generateName(country, born.getYear(), rng.fork("name"));
            p.setName(name[0]);
            p.setLastname(name[1]);
            p.setCountry(country);
            p.setCurrentCountry(country);
            String bg = Backgrounds.draw(rng.fork("background"));
            for (int tries = 0; used.contains(bg) && tries < 8; tries++) {
                bg = Backgrounds.draw(rng.fork("background" + tries));
            }
            used.add(bg);
            p.setBackgroundId(Backgrounds.idOrDefault(bg));
            p.setReputation(Math.max(0, Math.min(100,
                    Backgrounds.startFame(Backgrounds.of(p)) + FAME_PER_RANK * rank)));
            p.setBirthDate(born);
            if (old != null) {
                p.setPrimaryProfession(old.getPrimaryProfession());
            }
            out.add(p);
        }
        return out;
    }

    /**
     * The player takes one of the committee's men: the career goes on as him, in the same save and the same club
     * (or out of work as the old man was). The old man is retired and stays in the world; his record is kept.
     *
     * @return the new man, now the game's owner, or null when nothing is pending or the index is wrong
     */
    public static Person choose(SaveGame game, RandomSource root, int index) {
        return choose(game, root, index, null);
    }

    /** As {@link #choose(SaveGame, RandomSource, int)}, the letter through {@code messages} (null: straight to the inbox). */
    public static Person choose(SaveGame game, RandomSource root, int index, MessageManager messages) {
        List<Person> men = candidates(game, root);
        if (index < 0 || index >= men.size()) {
            return null;
        }
        return choose(game, root, men.get(index), null, messages);
    }

    /**
     * SUCC-02: the player takes a candidate of a successor kind ({@link Inheritance#KINDS}: heir, protégé, ex-player,
     * local, stranger): as the committee's man, and then {@link Inheritance#apply} hands over the kind's share of the
     * old man's skills, XP, relearn pool, languages and legacy (in place of the committee man's name bonus). A null
     * kind is the committee's plain man (CAREER-12: his own skills, the small name bonus). Not yet in the world.
     *
     * @return the new man, now the game's owner, or null when nothing is pending
     */
    public static Person choose(SaveGame game, RandomSource root, Person man, String kind, MessageManager messages) {
        SuccessionOffer offer = game == null ? null : game.getSuccession();
        Person old = game == null ? null : game.getOwner();
        if (offer == null || offer.isEnded() || old == null || man == null || root == null) {
            return null;
        }
        LocalDateTime today = game.getGameDate();
        int year = CommitteeManager.seasonOf(game, today);
        Club club = old.getCurrentClubId() != null ? game.getClubById(old.getCurrentClubId()) : null;
        boolean successful = !SuccessionOffer.JOBLESS.equals(offer.getReason());
        String fate = offer.getFate();
        boolean handover = SuccessionOffer.HANDOVER.equals(offer.getReason());

        // FIX-SUCC-FAME: the background the card showed (the default's for a man with none) is his, so judgementOf
        // draws no other and moves no fame the card did not show
        if (man.getBackgroundId() == null) {
            man.setBackgroundId(Backgrounds.of(man).id());
        }
        // FIX-SUCC-FAME: a man known as a player keeps that name apart and takes the desk with his standing in the role
        if (knownAsPlayer(game, man) && man.getPlayingFame() == null) {
            int asSecretary = managerialFame(game, man);
            man.setPlayingFame(man.getReputation());
            man.setReputation(asSecretary);
        }
        enterWorld(game, root, man, old);

        // the old man: retired, out of the post, his record kept as a predecessor
        CareerRecord rec = game.careerRecord();
        Predecessor gone = new Predecessor();
        gone.setPerson(old.getId());
        gone.setName(((old.getName() != null ? old.getName() : "") + " " + (old.getLastname() != null ? old.getLastname() : "")).trim());
        gone.setReason(offer.getReason());
        gone.setYear(year);
        gone.setSeasons(rec.getSeasons());
        gone.setCups(rec.getCups());
        gone.setMenSigned(rec.getMenSigned());
        gone.setDismissals(rec.getDismissedBy().size());
        gone.setFame(old.getReputation());
        gone.setClub(club != null ? club.getId() : offer.getClub());
        gone.setSuccessorKind(Inheritance.isKind(kind) ? kind : null); // SUCC-09: the dynasty page's family link
        game.getPredecessors().add(gone);
        game.setCareerRecord(new CareerRecord());
        withdrawApplications(game, old);
        if (club != null) {
            for (Long post : new ArrayList<>(club.getStaff().keySet())) {
                if (old.getId().equals(club.getStaffId(post))) {
                    club.setStaffId(post, null);
                }
            }
        }
        // SUCC-07: after a hand-over he may look for a post elsewhere instead of retiring
        if (!(handover && SuccessionOffer.FATE_ELSEWHERE.equals(fate))) {
            old.setRetiredSeason(year);
        }
        old.setPreviousClubId(club != null ? club.getId() : old.getPreviousClubId());
        old.setCurrentClubId(null);
        old.setSuccessorId(man.getId());

        // the new man: the same post, a name from the predecessor, his own skills (SecretaryCraft starts low)
        man.setPredecessorId(old.getId());
        man.setPreviousClubId(old.getPreviousClubId());
        man.setCurrentClubId(club != null ? club.getId() : null);
        if (club != null) {
            com.rndmodgames.futtoboru.engine.career.ManagerStanding.appoint(man, club.getId(), year);
            // MGR-03b: he takes the top post under the club's rung today
            man.setContractTitle(com.rndmodgames.futtoboru.engine.club.TopPost.rungToday(game, club));
        }
        if (Inheritance.isKind(kind)) {
            // SUCC-02 (D83): the kind's share of the old man's skills, XP and legacy; the same function serves AI clubs
            // SUCC-04/06: the early hand-over share and the heir's schooling/age terms, through the one door (SUCC-10)
            applyInheritance(old, man, kind,
                    heirRules(rules(old, gone, club, year, man).withLegacyPercent(legacyPercent(game)), game, man, kind));
        }
        // SUCC-07: legacyFor carries the early hand-over cost; a kinded successor takes his legacy through Inheritance
        int fame = successful && !Inheritance.isKind(kind) ? legacyFor(game) : 0;
        if (fame > 0) {
            int made = SecretaryFame.move(man, fame);
            FameLog.add(man, year, made, List.of(FAME_PREDECESSOR));
            man.setLegacyTrust(legacyTrust(fame));
        }
        // SUCC-11 supersedes SUCC-07's flat committee-seat bonus: the old man's backing below scales with his name
        if (SuccessionOffer.FATE_COMMITTEE.equals(fate)) {
            SuccessionCare.backing(game, old, man, club, kind, year); // SUCC-11: the old man backs (or harms) his successor
        }
        game.setOwner(man);
        game.setSuccession(null);
        letter(game, messages, "succession_done_title", LanguageModLoader.format("succession_done_text",
                fullName(man), fullName(old), club != null ? club.getName() : "-"), MessagePriority.NORMAL);
        Log.info(Log.ENGINE_JOBS, "Succession", fullName(old) + " (" + offer.getReason() + ") is followed by "
                + fullName(man) + ", the player's choice");
        return man;
    }

    /**
     * SUCC-03 / SUCC-10: a successor enters the world as the old man's profession: a real man (a staff man, an old
     * player, a man out of work) leaves his post, a made-up man is given an id; both get a judgement and languages.
     * The player's and the AI clubs' successions share it.
     */
    /**
     * FIX-SUCC: the judging of a man who has none, drawn from the game's seed and his name and birth (not his id, which
     * he has only once in the world), so the card's preview and the take give him the same levels.
     */
    static void ensureJudgement(SaveGame game, Person man) {
        if (man.getJudgement() == null) {
            long seed = game.getSeed() != null ? game.getSeed() : 0L;
            man.setJudgement(StaffRoles.judgementOf(man, Profession.SECRETARY, new ArrayList<>(), RandomSource.seeded(seed)
                    .fork("succession-judge:" + man.getName() + "_" + man.getLastname() + "_" + man.getBirthDate())));
        }
    }

    static void enterWorld(SaveGame game, RandomSource root, Person man, Person old) {
        boolean inWorld = man.getId() != null && game.getAllPersons().contains(man);
        if (inWorld) {
            for (Club c : game.getAllClubs()) {
                for (Long post : new ArrayList<>(c.getStaff().keySet())) {
                    if (man.getId().equals(c.getStaffId(post))) {
                        c.setStaffId(post, null);
                    }
                }
            }
            man.setRetiredSeason(null);
            if (old.getPrimaryProfession() != null) {
                man.setPrimaryProfession(old.getPrimaryProfession());
            }
        } else {
            game.assignId(man);
            game.getAllPersons().add(man);
        }
        ensureJudgement(game, man);
        if (man.getLanguages().isEmpty() && DatabaseLoader.getInstance().getLanguageData() != null) {
            LanguageGenerator.assign(man, DatabaseLoader.getInstance().getLanguageData(), null,
                    root.fork("succession-languages:" + man.getId()));
        }
    }

    /**
     * SUCC-10 (D83, D31): an AI club whose top-post man has gone (retired, died or handed over) names a successor from
     * the same sources and by the same kind weights as the player's committee ({@link SuccessionKinds#candidates}; SUCC-15: the
     * heir kind comes from the old man's lazily drawn family), through the same {@link Inheritance#apply}. The club's post is not
     * left vacant; the paper prints "X follows Y at Z" (a {@link SecretaryMove} with a predecessor).
     *
     * @return the successor, or null when the man had no club or no candidate came
     */
    static Person nameAiSuccessor(SaveGame game, Person old, Club club, String reason, LocalDateTime today,
            RandomSource root, ClubStaffManager staff) {
        if (game == null || old == null || club == null || staff == null || old.getPrimaryProfession() == null) {
            return null;
        }
        RandomSource rng = root.fork("succession-ai-successor:" + old.getId() + ":" + today.getYear() + "-"
                + today.getMonthValue());
        String country = CountryContext.of(club);
        // SUCC-15: the old man's family is drawn now (lazily, by the data), so a son can be named
        com.rndmodgames.futtoboru.engine.career.FamilyLife.ensureAi(game, old, country, today.toLocalDate());
        List<SuccessionChoices.Choice> cards = SuccessionKinds.candidates(game, club, old, today, rng.fork("kinds"));
        SuccessionChoices.Choice pick = SuccessionKinds.aiPick(cards, country, CommitteeManager.seasonOf(game, today),
                rng.fork("ai-pick")); // Q-9: the data's kind weights, heirs among them
        Person man = pick == null ? null : pick.man();
        if (man == null) {
            return null;
        }
        String kind = pick.kind();
        int year = CommitteeManager.seasonOf(game, today);
        enterWorld(game, rng.fork("enter"), man, old);
        Predecessor gone = new Predecessor();
        gone.setPerson(old.getId());
        gone.setName(fullName(old));
        gone.setReason(reason);
        gone.setYear(year);
        gone.setSeasons(com.rndmodgames.futtoboru.engine.career.ManagerStanding.yearsAt(old, club.getId(), year));
        gone.setFame(old.getReputation());
        gone.setClub(club.getId());
        old.setSuccessorId(man.getId());
        man.setPredecessorId(old.getId());
        man.setPreviousClubId(old.getPreviousClubId());
        man.setCurrentClubId(club.getId());
        com.rndmodgames.futtoboru.engine.career.ManagerStanding.appoint(man, club.getId(), year);
        staff.hireStaff(club, old.getPrimaryProfession(), man);
        applyInheritance(old, man, kind, gone, club, year);
        game.getSecretaryMoves().removeIf(m -> m == null || m.getDate() == null
                || m.getDate().isBefore(today.minusDays(SecretaryMoves.KEEP_DAYS)));
        SecretaryMove line = new SecretaryMove(today, man.getId(), club.getId(), club.getId());
        line.setSucceeded(old.getId());
        line.setHeirOf(SuccessionKinds.heirRelationKey(pick));
        game.getSecretaryMoves().add(line);
        Log.info(Log.ENGINE_JOBS, "Succession", fullName(man) + " (" + kind + ") follows " + fullName(old) + " at "
                + club.getName());
        return man;
    }

    /** SUCC-02 / SUCC-10: the one door the player's and the AI clubs' successions take the old man's share through */
    static Inheritance.Preview applyInheritance(Person old, Person man, String kind, Predecessor gone, Club club,
            int year) {
        return applyInheritance(old, man, kind, rules(old, gone, club, year, man));
    }

    /** the one door with rules already built (the player's path adds the hand-over share and heir terms) */
    static Inheritance.Preview applyInheritance(Person old, Person man, String kind, Inheritance.Rules rules) {
        return Inheritance.apply(old, man, kind, rules);
    }

    /**
     * SUCC-02: the inheritance rules for a hand-over: the club's country and language (else his own), the season, how
     * he went, his seasons and his honours at the club.
     */
    public static Inheritance.Rules rules(Person old, Predecessor gone, Club club, int year) {
        return rules(old, gone, club, year, null);
    }

    /**
     * SUCC-08: as {@link #rules(Person, Predecessor, Club, int)}, with the old man's fan standing at the club (kept
     * fresh from his honours and seasons) and the successor's own playing standing there (an ex-player's carry-over).
     */
    public static Inheritance.Rules rules(Person old, Predecessor gone, Club club, int year, Person man) {
        String country = club != null ? CountryContext.of(club)
                : old.getCountry() != null ? old.getCountry().getDataId() : null;
        int honours = 0;
        if (club != null) {
            for (String h : old.getHonours()) {
                String[] f = h.split(";", -1);
                if (f.length > 2 && String.valueOf(club.getId()).equals(f[2])) {
                    honours++;
                }
            }
        }
        double fanPoints = 0;
        double playerPoints = 0;
        if (club != null) {
            fanPoints = com.rndmodgames.futtoboru.engine.career.ManagerStanding
                    .live(old, club.getId(), country, year).getPoints();
            if (man != null) {
                for (com.rndmodgames.futtoboru.data.Player p : club.getPlayers()) {
                    if (p.getPerson() == man && p.getFans() != null) {
                        playerPoints = p.getFans().getPoints();
                    }
                }
            }
        }
        return new Inheritance.Rules(country, year, gone.getReason(), gone.getSeasons(), honours,
                club != null ? CareerLanguages.languageOf(club) : old.getHomeLanguage(), 0, fanPoints, playerPoints);
    }

    /**
     * FIX-SUCCESSION-CHOICE: the player ends the career instead of naming a successor: the man leaves his post
     * (retired, or dead), his record stays as it was, and the offer is kept, marked ended, so the save opens on the
     * career summary and the day never moves on again.
     *
     * @return true when the career ended now
     */
    public static boolean endCareer(SaveGame game) {
        SuccessionOffer offer = game == null ? null : game.getSuccession();
        Person old = game == null ? null : game.getOwner();
        if (offer == null || offer.isEnded() || old == null || old.getId() == null) {
            return false;
        }
        LocalDateTime today = game.getGameDate();
        Club club = old.getCurrentClubId() != null ? game.getClubById(old.getCurrentClubId()) : null;
        withdrawApplications(game, old);
        if (club != null) {
            for (Long post : new ArrayList<>(club.getStaff().keySet())) {
                if (old.getId().equals(club.getStaffId(post))) {
                    club.setStaffId(post, null);
                }
            }
            old.setPreviousClubId(club.getId());
        }
        old.setCurrentClubId(null);
        old.setRetiredSeason(CommitteeManager.seasonOf(game, today));
        offer.setEnded(true);
        com.rndmodgames.futtoboru.engine.career.Hall.record(game); // SUCC-16: the per-profile Hall of the game
        Log.info(Log.ENGINE_JOBS, "Succession", fullName(old) + " (" + offer.getReason() + ") ends the career, the player's choice");
        return true;
    }

    private static void withdrawApplications(SaveGame game, Person old) {
        if (game.getAllApplications() == null) {
            return;
        }
        for (JobApplication app : game.getAllApplications()) {
            if (app != null && app.isActive() && old.getId().equals(app.getApplicantId())) {
                app.setStatus(ApplicationStatus.WITHDRAWN);
            }
        }
        old.getActiveApplicationIds().clear();
        old.getPendingOfferIds().clear();
    }

    // ------------------------------------------------------------------------------------------------ the month

    /**
     * On the 1st of a month: AI secretaries of 60 and over retire (or die) by the age rule and their posts fall vacant
     * for the usual vacancy flow; the player's secretary is written to by age and may die; a pending offer waits on
     * the player (never answered for him). Nothing on any other day.
     */
    public static void monthly(SaveGame game, RandomSource root, ClubStaffManager staff) {
        monthly(game, root, staff, null);
    }

    /** As {@link #monthly(SaveGame, RandomSource, ClubStaffManager)}, the player's letters through {@code messages}. */
    public static void monthly(SaveGame game, RandomSource root, ClubStaffManager staff, MessageManager messages) {
        if (game == null || game.getGameDate() == null || game.getGameDate().getDayOfMonth() != 1 || root == null
                || game.getAllPersons() == null) {
            return;
        }
        LocalDateTime today = game.getGameDate();
        Person owner = game.getOwner();
        for (Person p : new ArrayList<>(game.getAllPersons())) {
            // MGR-03b: every top post's man (a secretary, a legacy secretary-manager) by the same age rule
            if (p != null && p != owner && p.getId() != null && !p.isRetired()
                    && com.rndmodgames.futtoboru.engine.club.RoleTitles.isTopPost(p.getPrimaryProfession())) {
                if (!retireAi(game, p, today, root, staff)) {
                    handOverAi(game, p, today, root, staff);
                }
            }
        }
        if (owner != null && owner.getId() != null && !owner.isRetired()) {
            player(game, owner, today, root, messages);
        }
    }

    /**
     * SUCC-07 (D31): an AI top-post man of {@link #AI_HANDOVER_MIN_AGE} to 59 may hand his club over of his own choice,
     * by the same rule as the player (the post falls vacant for the usual vacancy flow). A seeded draw picks his fate:
     * a seat on the committee (stays at the club's side, retired), a post elsewhere (he stays in the market), or retirement.
     *
     * @return true when he handed over
     */
    static boolean handOverAi(SaveGame game, Person p, LocalDateTime today, RandomSource root, ClubStaffManager staff) {
        int age = age(p, today);
        if (age < AI_HANDOVER_MIN_AGE || age >= HANDOVER_FREE_AT || p.getCurrentClubId() == null) {
            return false;
        }
        RandomSource rng = root.fork("succession-ai-handover:" + p.getId() + ":" + today.getYear() + "-" + today.getMonthValue());
        if (rng.nextDouble() >= AI_HANDOVER_PER_MONTH) {
            return false;
        }
        Club club = game.getClubById(p.getCurrentClubId());
        if (club != null) {
            staff.vacatePostsOf(club, p);
            p.setPreviousClubId(club.getId());
        }
        p.setCurrentClubId(null);
        boolean elsewhere = rng.nextDouble() < 0.5;
        if (!elsewhere) {
            p.setRetiredSeason(CommitteeManager.seasonOf(game, today));
        }
        Log.info(Log.ENGINE_JOBS, "Succession", fullName(p) + " (" + age + ") hands over" + (club != null ? " " + club.getName() : "")
                + (elsewhere ? ", looks for a post elsewhere" : ", retires from the desk"));
        nameAiSuccessor(game, p, club, SuccessionOffer.HANDOVER, today, root, staff);
        return true;
    }

    /** an AI secretary of 60 or more may retire or die this month; @return true when he left */
    static boolean retireAi(SaveGame game, Person p, LocalDateTime today, RandomSource root, ClubStaffManager staff) {
        int age = age(p, today);
        if (age < MAY_RETIRE_AT) {
            return false;
        }
        RandomSource rng = root.fork("succession-ai:" + p.getId() + ":" + today.getYear() + "-" + today.getMonthValue());
        double over = age - (MAY_RETIRE_AT - 1);
        boolean dies = rng.nextDouble() < DEATH_PER_YEAR * over;
        boolean retires = dies || age >= ASKED_AT && (age >= FORCED_AT || rng.nextDouble() < 0.5)
                || rng.nextDouble() < RETIRE_PER_YEAR * over;
        if (!retires) {
            return false;
        }
        Club club = p.getCurrentClubId() != null ? game.getClubById(p.getCurrentClubId()) : null;
        if (club != null) {
            staff.vacatePostsOf(club, p);
            p.setPreviousClubId(club.getId());
        }
        p.setCurrentClubId(null);
        p.setRetiredSeason(CommitteeManager.seasonOf(game, today));
        Log.info(Log.ENGINE_JOBS, "Succession", fullName(p) + " (" + age + ") " + (dies ? "died" : "retired")
                + (club != null ? ", the post at " + club.getName() + " falls vacant" : ""));
        nameAiSuccessor(game, p, club, dies ? SuccessionOffer.DIED : SuccessionOffer.RETIRED, today, root, staff);
        return true;
    }

    /** the monthly chance of his death at this age (zero below {@link #MAY_RETIRE_AT}) */
    static double deathChance(int age) {
        return age < MAY_RETIRE_AT ? 0 : DEATH_PER_YEAR * (age - (MAY_RETIRE_AT - 1));
    }

    /**
     * SUCC-11: the player's man's seeded death draw of the month of {@code day}: a named fork of the root, which
     * depends on nothing drawn before, so reading it ahead (the doctor's letter) leaves the date where it was.
     */
    static boolean deathDraw(RandomSource root, Person owner, LocalDateTime day) {
        int age = age(owner, day);
        if (age < MAY_RETIRE_AT) {
            return false;
        }
        RandomSource rng = root.fork("succession-death:" + owner.getId() + ":" + day.getYear() + "-" + day.getMonthValue());
        return rng.nextDouble() < deathChance(age);
    }

    private static void player(SaveGame game, Person owner, LocalDateTime today, RandomSource root,
            MessageManager messages) {
        SuccessionOffer pending = game.getSuccession();
        if (pending != null) {
            if (SuccessionOffer.JOBLESS.equals(pending.getReason()) && !pending.isEnded()) {
                // FIX-SUCCESSION-CHOICE: an older save's "out of work too long" offer is withdrawn: a dismissed man
                // stays himself, on the job market
                game.setSuccession(null);
                Log.info(Log.ENGINE_JOBS, "Succession", fullName(owner) + ": the out-of-work succession offer is withdrawn");
            }
            return; // FIX-SUCCESSION-CHOICE: an offer waits on the player; the committee never answers it for him
        }
        // out of work (a dismissal): he stays himself, on the job market; the days are only counted
        // NAT-14a: a man in a national post is not out of work
        if (owner.getCurrentClubId() == null && !game.isCommitteeInCharge()
                && !com.rndmodgames.futtoboru.engine.internationals.NationalJob.holds(game)) {
            if (owner.getJoblessSince() == null) {
                owner.setJoblessSince(today);
            }
        } else {
            owner.setJoblessSince(null);
        }
        SuccessionCare.doctor(game, owner, today, root, messages); // SUCC-11: the doctor writes a season ahead
        int age = age(owner, today);
        if (age < MAY_RETIRE_AT) {
            return;
        }
        if (deathDraw(root, owner, today)) {
            offer(game, SuccessionOffer.DIED, true, messages);
        } else if (age >= FORCED_AT) {
            offer(game, SuccessionOffer.RETIRED, true, messages);
        } else if (age >= ASKED_AT && owner.getRetirementLetter() < 2) {
            owner.setRetirementLetter(2);
            letter(game, messages, "succession_asked_title", LanguageModLoader.format("succession_asked_text", age),
                    MessagePriority.URGENT);
        } else if (owner.getRetirementLetter() < 1) {
            owner.setRetirementLetter(1);
            letter(game, messages, "succession_may_title", LanguageModLoader.format("succession_may_text", age),
                    MessagePriority.NORMAL);
        }
    }

    // ------------------------------------------------------------------------------------------------ letters

    public static String fullName(Person p) {
        return ((p.getName() != null ? p.getName() : "") + " " + (p.getLastname() != null ? p.getLastname() : "")).trim();
    }

    /**
     * A letter to the player through the {@code MessageManager} (the inbox and the log). The title carries his name,
     * so a second man's letter of the same kind is never taken for a duplicate.
     */
    private static void letter(SaveGame game, MessageManager messages, String titleKey, String text,
            MessagePriority priority) {
        letter(game, messages, titleKey, text, priority, MSG_TYPE);
    }

    static void letter(SaveGame game, MessageManager messages, String titleKey, String text,
            MessagePriority priority, String type) {
        Message message = new Message();
        message.setId(game.nextLetterId());
        message.setMessageTime(game.getGameDate());
        message.setCategory(MessageCategory.JOB);
        message.setPriority(priority);
        message.setMessageType(type);
        Person owner = game.getOwner();
        String title = LanguageModLoader.getValue(titleKey);
        message.setTitle(owner != null ? title + " (" + fullName(owner) + ")" : title);
        message.setPlainTextMessage(text);
        message.setIsRead(false);
        message.setIsDeleted(false);
        if (messages != null) {
            messages.deliverMessage(message);
            return;
        }
        if (game.getAllMessages() == null) {
            game.setAllMessages(new ArrayList<>());
        }
        game.getAllMessages().add(message);
        Log.info(Log.ENGINE_MESSAGES, "Succession", "Delivered message ID " + message.getId() + ": " + message.getTitle());
    }
}
