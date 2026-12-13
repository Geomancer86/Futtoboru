package com.rndmodgames.futtoboru.engine.recruitment;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.engine.messages.LetterTokens;
import com.rndmodgames.futtoboru.data.ContractType;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.data.recruitment.Registration;
import com.rndmodgames.futtoboru.data.recruitment.UnderTheTable;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.contracts.ContractTerms;
import com.rndmodgames.futtoboru.engine.era.Amateurism;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * ARG-PLAY-3 (D71 Q4): "amateurismo marron", the under-the-table lever of a strictly amateur body (the AAFL until 1931,
 * {@link Amateurism}), shaped like the Scotch professors ({@link ScotchProfessors}). Where no man may be paid, the
 * secretary may still slip one money ({@link UnderTheTable#MONEY}) or find him a job, a clerkship with a railway or a
 * British firm ({@link UnderTheTable#JOB}, cheaper, safer):
 * <ul>
 * <li>to lure a man of another club of the same body ({@link #lure}): the cost is booked at once, he answers on the day
 * ({@link #ANSWER_MIN_DAYS}-{@link #ANSWER_MAX_DAYS} later, stream {@code marron:answer:<id>}): his club may keep him
 * with its own money or job ({@link #KEEP_IF_COUNTERED}), else he comes ({@link #COMES_MONEY}/{@link #COMES_JOB}) as a
 * member of the new club (a registration only, no wage) or refuses to leave his club;</li>
 * <li>to keep a man another club tries to lure ({@link #keep}, the button of the warning letter; AI clubs
 * {@link #AI_COUNTER} of the time).</li>
 * </ul>
 * Every case draws at once (stream {@code marron:inquiry:<id>}) whether the body hears of it ({@link #RISK_MONEY},
 * {@link #RISK_JOB}): its inquiry rules {@link #INQUIRY_MIN_DAYS}-{@link #INQUIRY_MAX_DAYS} days later with a fine
 * ({@link #FINE_PENCE}), points off ({@link #POINTS_OFF}) or the man banned to the end of the season. The weekly paper
 * may hint first ({@link UnderTheTable#isHinted}). AI clubs lure on Mondays ({@link #AI_A_WEEK}) and keep their men
 * (D31). Every number is a placeholder (D30).
 */
public final class AmateurismoMarron {

    public static final String MSG_NOTICE = "MARRON_NOTICE";
    public static final String MSG_OUTCOME = "MARRON_OUTCOME";
    public static final String MSG_INQUIRY = "MARRON_INQUIRY";

    // results of lure()
    public static final String SENT = "sent";
    public static final String CLOSED = "closed";
    public static final String NOT_SAME_BODY = "not_same_body";
    public static final String BUSY = "busy";
    public static final String NO_MONEY = "no_money";

    /** money slipped into his boot: £5 (placeholder, D30) */
    public static final int MONEY_PENCE = 1200;
    /** a clerkship found with a railway or a firm (the favour asked of a member who works there): £2 (placeholder) */
    public static final int JOB_PENCE = 480;
    static final int ANSWER_MIN_DAYS = 4;
    static final int ANSWER_MAX_DAYS = 8;
    /** he comes for money / for a job this often when his club does not keep him */
    static final double COMES_MONEY = 0.65;
    static final double COMES_JOB = 0.5;
    /** his club's money / job keeps him this often */
    static final double KEEP_MONEY = 0.6;
    static final double KEEP_JOB = 0.5;
    /** the chance of the body's inquiry for a case paid in money / in a job */
    static final double RISK_MONEY = 0.3;
    static final double RISK_JOB = 0.15;
    /** the paper hints at a case the body will hear of / will not hear of this often */
    static final double HINT_IF_INQUIRY = 0.6;
    static final double HINT_IF_NONE = 0.15;
    static final int INQUIRY_MIN_DAYS = 14;
    static final int INQUIRY_MAX_DAYS = 42;
    /** the verdict: a fine this often, points off the next share, else the man banned */
    static final double VERDICT_FINE = 0.5;
    static final double VERDICT_POINTS = 0.25;
    public static final int FINE_PENCE = 2400;
    public static final int POINTS_OFF = 2;
    /** an AI club tries a lure on a Monday this often; counters a lure on its man this often */
    static final double AI_A_WEEK = 0.04;
    static final double AI_COUNTER = 0.5;
    /** an AI club pays in money (not a job) this often */
    static final double AI_MONEY = 0.5;
    static final int LOOKS_AT = 5;
    public static final int LISTED = 6;
    static final int OPEN_PER_CLUB = 2;
    /** settled AI-only cases are forgotten this many days after their inquiry (or their making) */
    static final int PRUNE_DAYS = 120;
    /**
     * FIX-CAMBUSLANG: a points verdict is kept this long, past the end of any league season running on its day (a
     * season lasts under a year; a Scottish table of 1890-91 still runs in May 1891, after the 1 May rollover)
     */
    static final int POINTS_KEEP_DAYS = 400;
    /** what the paper says of a case at most each week */
    public static final int PAPER_LINES = 2;

    private AmateurismoMarron() {
    }

    // ------------------------------------------------------------------------------------------------ who, when

    /** @return true when the lever is open to the club today: its body is strictly amateur */
    public static boolean openTo(SaveGame game, Club club, LocalDate day) {
        return Amateurism.strict(game, club, day);
    }

    /** @return the cost of a case of this kind (pence) */
    public static int cost(String kind) {
        return UnderTheTable.JOB.equals(kind) ? JOB_PENCE : MONEY_PENCE;
    }

    /** One man the club could lure: his club and how good he looks (ability 0-1). */
    public record Target(Player player, Club club, double ability) {
    }

    /** @return the men of the other clubs of the club's body it could lure, best first (ties by id) */
    public static List<Target> targets(SaveGame game, Club club, LocalDate day) {
        List<Target> out = new ArrayList<>();
        String body = Amateurism.bodyOf(game, club);
        if (game == null || club == null || body == null || !openTo(game, club, day)) {
            return out;
        }
        for (Club other : ContractManager.uniqueClubs(game)) {
            if (other.getId() == null || other.getId().equals(club.getId()) || other.getPlayers() == null
                    || !body.equals(Amateurism.bodyOf(game, other))) {
                continue;
            }
            for (Player p : other.getPlayers()) {
                if (p != null && p.getId() != null && p.getFaBanUntil() == null && openLure(game, p) == null) {
                    out.add(new Target(p, other, ContractTerms.ability(p)));
                }
            }
        }
        out.sort(Comparator.comparingDouble((Target t) -> -t.ability()).thenComparing(t -> t.player().getId()));
        return out;
    }

    /** @return the open lure for this man, or null */
    public static UnderTheTable openLure(SaveGame game, Player p) {
        for (UnderTheTable c : game.getUnderTheTable()) {
            if (c.isOpen() && c.isLure() && p.getId().equals(c.getPlayer())) {
                return c;
            }
        }
        return null;
    }

    /** @return the club's cases (paid by it or aimed at its men), open first, newest first */
    public static List<UnderTheTable> of(SaveGame game, Club club) {
        List<UnderTheTable> out = new ArrayList<>();
        for (UnderTheTable c : game.getUnderTheTable()) {
            if (club.getId() != null && (club.getId().equals(c.getClub()) || club.getId().equals(c.getOtherClub()))) {
                out.add(c);
            }
        }
        out.sort(Comparator.comparing((UnderTheTable c) -> !c.isOpen())
                .thenComparing(UnderTheTable::getMade, Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(UnderTheTable::getId, Comparator.nullsLast(Comparator.reverseOrder())));
        return out;
    }

    static int openLures(SaveGame game, Club club) {
        int n = 0;
        for (UnderTheTable c : game.getUnderTheTable()) {
            if (c.isOpen() && c.isLure() && club.getId() != null && club.getId().equals(c.getClub())) {
                n++;
            }
        }
        return n;
    }

    /** @return why the club cannot lure him today (a result id, {@link #whyNotKey}), or null when it can */
    public static String whyNot(SaveGame game, Club club, Player p, Club his, String kind, LocalDate day) {
        if (!openTo(game, club, day)) {
            return CLOSED;
        }
        String body = Amateurism.bodyOf(game, club);
        if (his == null || p == null || his == club || his.getPlayers() == null || !his.getPlayers().contains(p)
                || !Objects.equals(body, Amateurism.bodyOf(game, his))) {
            return NOT_SAME_BODY;
        }
        if (openLure(game, p) != null || openLures(game, club) >= OPEN_PER_CLUB) {
            return BUSY;
        }
        if (!CandidateSources.canAfford(club, cost(kind))) {
            return NO_MONEY;
        }
        return null;
    }

    /** @return the bundle key of a {@link #whyNot} result */
    public static String whyNotKey(String result) {
        switch (result) {
            case CLOSED:
                return "marron_why_not_closed";
            case BUSY:
                return "marron_why_not_busy";
            case NO_MONEY:
                return "marron_why_not_no_money";
            default:
                return "marron_why_not_body";
        }
    }

    // ------------------------------------------------------------------------------------------------ the choices

    /**
     * The club slips {@code p} of {@code his} money or a job to come over: the cost is booked now, he answers on the
     * due day (stream {@code marron:due:<id>}).
     *
     * @return {@link #SENT} or a {@link #whyNot} result
     */
    public static String lure(SaveGame game, Club club, Player p, Club his, String kind, LocalDateTime now,
            RandomSource root) {
        String why = whyNot(game, club, p, his, kind, now.toLocalDate());
        if (why != null) {
            return why;
        }
        makeLure(game, club, p, his, kind, now, root);
        return SENT;
    }

    /** The lure itself (also the AI's), with the warning letter to a human club whose man it is. */
    static UnderTheTable makeLure(SaveGame game, Club club, Player p, Club his, String kind, LocalDateTime now,
            RandomSource root) {
        UnderTheTable c = new UnderTheTable(club.getId(), his.getId(), p.getId(), UnderTheTable.LURE, kind,
                cost(kind), now);
        c.setId(game.getIdAllocator().nextId());
        int days = root != null ? root.fork("marron:due:" + c.getId()).nextInt(ANSWER_MIN_DAYS, ANSWER_MAX_DAYS + 1)
                : ANSWER_MIN_DAYS;
        c.setDue(now.toLocalDate().plusDays(days).atStartOfDay());
        risk(c, c.getDue(), root);
        game.getUnderTheTable().add(c);
        Shortlists.book(club, c.getCostPence(), now);
        if (Shortlists.isHuman(game, his)) {
            String name = CandidateSources.name(p.getPerson());
            Message m = Signings.post(game, his, now, MSG_NOTICE,
                    LanguageModLoader.format("marron_notice_title", name, club.getName()),
                    LanguageModLoader.format(c.isJob() ? "marron_notice_body_job" : "marron_notice_body_money",
                            LetterTokens.player(p, name), LetterTokens.club(club), GameFormat.mediumDate(c.getDue().toLocalDate()),
                            Signings.money(MONEY_PENCE), Signings.money(JOB_PENCE)));
            c.setLetter(m.getId());
        }
        return c;
    }

    /**
     * His club answers a lure: money or a job to keep him (booked now, its own inquiry risk), or nothing when
     * {@code kind} is null ("let it ride").
     *
     * @return the keep case, or null
     */
    public static UnderTheTable keep(SaveGame game, UnderTheTable lure, String kind, LocalDateTime now,
            RandomSource root) {
        if (lure == null || !lure.isOpen() || !lure.isLure() || answered(game, lure) != null || kind == null) {
            return null;
        }
        UnderTheTable c = new UnderTheTable(lure.getOtherClub(), lure.getClub(), lure.getPlayer(), UnderTheTable.KEEP,
                kind, cost(kind), now);
        c.setId(game.getIdAllocator().nextId());
        c.setAnswers(lure.getId());
        c.setStatus(UnderTheTable.GIVEN);
        risk(c, now, root);
        game.getUnderTheTable().add(c);
        Shortlists.book(game.getClubById(c.getClub()), c.getCostPence(), now);
        return c;
    }

    /** A human club lets a lure ride (no money, no job): remembered so the letter shows it. */
    public static void letRide(UnderTheTable lure) {
        if (lure != null && lure.isOpen()) {
            lure.setRidden(true);
        }
    }

    /** @return the keep case that answers a lure, or null */
    public static UnderTheTable answered(SaveGame game, UnderTheTable lure) {
        for (UnderTheTable c : game.getUnderTheTable()) {
            if (lure.getId() != null && lure.getId().equals(c.getAnswers())) {
                return c;
            }
        }
        return null;
    }

    /** @return the lure of a warning letter, or null */
    public static UnderTheTable ofLetter(SaveGame game, Long letter) {
        for (UnderTheTable c : game.getUnderTheTable()) {
            if (letter != null && letter.equals(c.getLetter())) {
                return c;
            }
        }
        return null;
    }

    /** The case's inquiry risk and the paper's hint, drawn once on its own stream. */
    static void risk(UnderTheTable c, LocalDateTime from, RandomSource root) {
        if (root == null) {
            return;
        }
        RandomSource r = root.fork("marron:inquiry:" + c.getId());
        boolean inquiry = r.nextDouble() < (c.isJob() ? RISK_JOB : RISK_MONEY);
        int days = r.nextInt(INQUIRY_MIN_DAYS, INQUIRY_MAX_DAYS + 1);
        double hint = r.nextDouble();
        if (inquiry) {
            c.setInquiry(from.toLocalDate().plusDays(days).atStartOfDay());
        }
        c.setHinted(hint < (inquiry ? HINT_IF_INQUIRY : HINT_IF_NONE));
    }

    // ------------------------------------------------------------------------------------------------ the day

    /** The day: lures due are answered, inquiries due rule, and on Mondays AI clubs lure. */
    static void daily(SaveGame game, LocalDateTime now, RandomSource root) {
        if (game.getUnderTheTable().isEmpty() && now.getDayOfWeek() != DayOfWeek.MONDAY) {
            return;
        }
        resolve(game, now, root);
        inquiries(game, now, root);
        if (now.getDayOfWeek() == DayOfWeek.MONDAY) {
            aiLures(game, now, root);
        }
        HiddenCoach.daily(game, now, root); // MGR-12: a coach paid under the table
        LocalDate day = now.toLocalDate();
        game.getUnderTheTable().removeIf(c -> !c.isOpen() && (c.getInquiry() == null || c.getVerdict() != null)
                && !(c.isCoach() && UnderTheTable.GIVEN.equals(c.getStatus()))
                && c.getMade() != null && last(c).plusDays(PRUNE_DAYS).isBefore(day)
                && !standsInTable(c, day)
                && !Shortlists.isHuman(game, game.getClubById(c.getClub()))
                && !Shortlists.isHuman(game, game.getClubById(c.getOtherClub())));
    }

    /**
     * FIX-CAMBUSLANG (D31): a points verdict is the record of the points the body took off a club's table, so it is
     * kept until the league season it was ruled in is surely over ({@link #POINTS_KEEP_DAYS}); pruning it after
     * {@link #PRUNE_DAYS} left an AI club's table two points below its matches with no sanction on record
     * (Cambuslang, Scottish League 1890-91, seed 1888).
     */
    static boolean standsInTable(UnderTheTable c, LocalDate day) {
        return UnderTheTable.POINTS.equals(c.getVerdict()) && !last(c).plusDays(POINTS_KEEP_DAYS).isBefore(day);
    }

    private static LocalDate last(UnderTheTable c) {
        return (c.getInquiry() != null ? c.getInquiry() : c.getMade()).toLocalDate();
    }

    /** D31: an AI club under an amateur body, with room and means, lures one of the best men of its body's clubs. */
    static void aiLures(SaveGame game, LocalDateTime now, RandomSource root) {
        LocalDate day = now.toLocalDate();
        for (Club club : ContractManager.uniqueClubs(game)) {
            if (club.getId() == null || Shortlists.isHuman(game, club) || openLures(game, club) > 0
                    || !openTo(game, club, day)) {
                continue;
            }
            RandomSource rng = root.fork("marron:ai:" + CandidateSources.clubKey(club) + ":" + day);
            if (rng.nextDouble() >= AI_A_WEEK) {
                continue;
            }
            String kind = rng.nextDouble() < AI_MONEY ? UnderTheTable.MONEY : UnderTheTable.JOB;
            if (!CandidateSources.canAfford(club, cost(kind))) {
                kind = UnderTheTable.JOB;
                if (!CandidateSources.canAfford(club, cost(kind))) {
                    continue;
                }
            }
            List<Target> men = targets(game, club, day);
            if (men.isEmpty()) {
                continue;
            }
            Target t = men.get(rng.nextInt(Math.min(LOOKS_AT, men.size())));
            makeLure(game, club, t.player(), t.club(), kind, now, root);
        }
    }

    static void resolve(SaveGame game, LocalDateTime now, RandomSource root) {
        LocalDate today = now.toLocalDate();
        for (UnderTheTable c : new ArrayList<>(game.getUnderTheTable())) {
            if (!c.isOpen() || !c.isLure() || c.getDue() == null || c.getDue().toLocalDate().isAfter(today)) {
                continue;
            }
            Club club = game.getClubById(c.getClub());
            Club his = game.getClubById(c.getOtherClub());
            Player p = Registrations.findMan(game, c.getPlayer());
            if (club == null || his == null || p == null || !his.getPlayers().contains(p)) {
                c.setStatus(UnderTheTable.LAPSED);
                continue;
            }
            decide(game, c, club, his, p, now, root);
        }
    }

    /** His answer on the day, and the letters. */
    static void decide(SaveGame game, UnderTheTable c, Club club, Club his, Player p, LocalDateTime now,
            RandomSource root) {
        RandomSource r = root.fork("marron:answer:" + c.getId());
        double counterDraw = r.nextDouble();
        double keepDraw = r.nextDouble();
        double comeDraw = r.nextDouble();
        boolean humanHis = Shortlists.isHuman(game, his);
        UnderTheTable kept = answered(game, c);
        if (kept == null && !humanHis && (counterDraw < AI_COUNTER || !Poaching.canLose(his, p))) {
            String kind = CandidateSources.canAfford(his, MONEY_PENCE) && counterDraw < AI_COUNTER * AI_MONEY
                    ? UnderTheTable.MONEY : UnderTheTable.JOB;
            if (CandidateSources.canAfford(his, cost(kind))) {
                kept = keep(game, c, kind, now, root); // his AI club's own money or clerkship
            }
        }
        String name = CandidateSources.name(p.getPerson());
        String body;
        if (kept != null && keepDraw < (kept.isJob() ? KEEP_JOB : KEEP_MONEY)) {
            c.setStatus(UnderTheTable.KEPT);
            body = LanguageModLoader.format("marron_kept_body", LetterTokens.player(p, name), LetterTokens.club(his));
        } else if (comeDraw < (c.isJob() ? COMES_JOB : COMES_MONEY)) {
            c.setStatus(UnderTheTable.JOINED);
            join(game, club, his, p, now);
            body = LanguageModLoader.format(c.isJob() ? "marron_joined_body_job" : "marron_joined_body_money",
                    LetterTokens.player(p, name), LetterTokens.club(club), LetterTokens.club(his));
        } else {
            c.setStatus(UnderTheTable.REFUSED);
            body = LanguageModLoader.format("marron_refused_body", LetterTokens.player(p, name), LetterTokens.club(his));
        }
        String title = LanguageModLoader.format("marron_outcome_title", name);
        if (Shortlists.isHuman(game, club)) {
            Signings.post(game, club, now, MSG_OUTCOME, title, body);
        }
        if (humanHis) {
            Signings.post(game, his, now, MSG_OUTCOME, title, body);
        }
    }

    /**
     * He joins as a member: registered for the new club at once (an amateur's registration, no wage, no fee and no
     * retain under the amateur body), off his old club's sheet and books.
     */
    static void join(SaveGame game, Club to, Club from, Player p, LocalDateTime now) {
        int season = CandidatePools.poolSeason(game, now.toLocalDate());
        Registration reg = new Registration(p.getId(), to.getId(), season, now);
        reg.setProfessional(false);
        reg.setFromClub(from.getId());
        reg.setApproval(now);
        reg.setStatus(Registration.APPROVED);
        game.getRegistrations().add(reg);
        PlayerContract old = from.getContractForPlayer(p.getId());
        ContractManager.removeSame(from.getPlayers(), p);
        if (old != null) {
            from.getPlayerContracts().remove(old);
        }
        if (from.getTeamSheet() != null) {
            TeamSheets.standing(from);
        }
        PlayerContract c = new PlayerContract();
        c.setId(game.getIdAllocator().nextId());
        c.setPlayerId(p.getId());
        c.setClubId(to.getId());
        c.setSeason(ContractCalendar.contractSeason(to, season, now.toLocalDate())); // FIX-CAL-COUNTRY
        c.setStartDate(now);
        c.setEndDate(ContractCalendar.seasonEnd(to, c.getSeason()));
        c.setContractLengthMonths((int) Math.max(1, ChronoUnit.MONTHS.between(now, c.getEndDate())));
        c.setContractType(ContractType.AMATEUR);
        c.setWeeklyWage(BigDecimal.ZERO);
        c.setSummerWage(BigDecimal.ZERO);
        c.setIsActive(true);
        to.getPlayers().add(p);
        to.addPlayerContract(c);
        com.rndmodgames.futtoboru.engine.records.Career.manSigned(game, to);
        if (p.getPerson() != null) {
            p.getPerson().setCurrentClubId(to.getId());
            p.getPerson().setPreviousClubId(from.getId());
        }
    }

    /** Inquiries due today rule: a fine, points off, or the man banned to the end of the season; a letter. */
    static void inquiries(SaveGame game, LocalDateTime now, RandomSource root) {
        LocalDate today = now.toLocalDate();
        for (UnderTheTable c : new ArrayList<>(game.getUnderTheTable())) {
            if (c.getInquiry() == null || c.getVerdict() != null || c.getInquiry().toLocalDate().isAfter(today)
                    || c.isOpen()) {
                continue;
            }
            Club club = game.getClubById(c.getClub());
            if (club == null) {
                c.setVerdict(UnderTheTable.FINE);
                continue;
            }
            rule(game, c, club, now, root);
        }
    }

    /** The body's verdict on one case (stream {@code marron:verdict:<id>}). */
    static void rule(SaveGame game, UnderTheTable c, Club club, LocalDateTime now, RandomSource root) {
        double v = root.fork("marron:verdict:" + c.getId()).nextDouble();
        Player p = c.isCoach() ? null : Registrations.findMan(game, c.getPlayer());
        String bodyName = Amateurism.bodyName(game, club);
        String name = c.isCoach() ? HiddenCoach.name(game, c) : p != null ? CandidateSources.name(p.getPerson()) : "?";
        if (c.isCoach()) {
            HiddenCoach.sendAway(game, c, UnderTheTable.LAPSED); // MGR-12: the body's verdict ends the hidden coach
        }
        String key;
        if (v < VERDICT_FINE || p == null && v >= VERDICT_FINE + VERDICT_POINTS) {
            c.setVerdict(UnderTheTable.FINE);
            Shortlists.book(club, FINE_PENCE, now);
            key = "marron_verdict_fine";
        } else if (v < VERDICT_FINE + VERDICT_POINTS) {
            c.setVerdict(UnderTheTable.POINTS);
            int points = club.getPoints() != null ? club.getPoints() : 0;
            club.setPoints(Math.max(0, points - POINTS_OFF));
            key = "marron_verdict_points";
        } else {
            c.setVerdict(UnderTheTable.BAN);
            p.setFaBanUntil(ContractCalendar.seasonEnd(ContractCalendar.seasonOf(now.toLocalDate())));
            key = "marron_verdict_ban";
        }
        if (Shortlists.isHuman(game, club)) {
            Signings.post(game, club, now, MSG_INQUIRY, LanguageModLoader.format("marron_inquiry_title", bodyName),
                    LanguageModLoader.format(key, bodyName, LetterTokens.club(club),
                            p != null ? LetterTokens.player(p, name) : name, Signings.money(FINE_PENCE),
                            POINTS_OFF));
        }
    }

    /** @return the man of a case wherever he is now, or null */
    public static Player man(SaveGame game, UnderTheTable c) {
        return c != null ? Registrations.findMan(game, c.getPlayer()) : null;
    }
}
