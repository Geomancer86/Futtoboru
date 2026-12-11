package com.rndmodgames.futtoboru.engine.recruitment;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.engine.messages.LetterTokens;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.data.recruitment.Registration;
import com.rndmodgames.futtoboru.data.recruitment.ScotchApproach;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.contracts.ContractTerms;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * SCOT-PRO (producer, pulled forward past D57): the "Scotch professors". While the SFA bars men paid to play in England
 * (the {@code sfa-professional-ban} rule of {@code recruitment/rules.json}, until May 1893 when Scotland legalised
 * professionalism) an English club may send a man north to lure a Scot of a Scottish club south on professional terms.
 * One choice for the secretary ({@link #approach}): it costs the expenses at once ({@link #EXPENSES_PENCE}) and offers
 * the club's top weekly wage. On the day ({@link #ANSWER_MIN_DAYS}-{@link #ANSWER_MAX_DAYS} days later) the man
 * decides by a seeded draw on {@code fork("scotpro:answer:<id>")}: he refuses for fear of the ban ({@link #FEAR}, more
 * for a known man with caps to lose), or his club makes its under-the-counter counter-offer (a "job" found,
 * {@link #JOB_PENCE}) that keeps him {@link #KEEP_IF_COUNTERED} of the time, or he comes: he signs professional forms
 * and the SFA bars him (no Scottish club, no Scotland cap: {@link Bars#sfaBarred(Player)}). The press has its say in the
 * outcome letter.
 * <p>
 * D31: English AI clubs do the same on Mondays ({@link #AI_A_WEEK}, a man its means allow); Scottish AI clubs counter
 * ({@link #AI_COUNTER}, always for a man they cannot spare). A human Scottish club gets a letter and chooses to find
 * him a job or let it ride. All numbers are placeholders (D30).
 */
public final class ScotchProfessors {

    public static final String MSG_OUTCOME = "SCOTPRO_OUTCOME";
    public static final String MSG_NOTICE = "SCOTPRO_NOTICE";
    /** SCOT-PRO2: the one-time letter that points an English club at the Scots (opens Candidates on Scotland) */
    public static final String MSG_POINTER = "SCOTPRO_POINTER";
    /**
     * SCOT-PRO2: the pointer letter comes from the poached country's {@code poachPointerFrom} day (countries.json,
     * DC-06r: Scotland's 1890-91 preseason), or never when the data gives none.
     */
    static LocalDate pointerFrom(Club club) {
        String own = club != null && club.getCountry() != null ? club.getCountry().getDataId() : null;
        String source = com.rndmodgames.futtoboru.engine.country.CountryFacts.poachSourceOf(own);
        return source == null ? null : com.rndmodgames.futtoboru.engine.country.CountryFacts.poachPointerFrom(source);
    }

    // results of approach()
    public static final String SENT = "sent";
    public static final String CLOSED = "closed";
    public static final String NOT_ENGLISH = "not_english";
    public static final String NOT_SCOT = "not_scot";
    public static final String BUSY = "busy";
    public static final String NO_MONEY = "no_money";


    /** what sending a man north costs at once (fares, lodging, a drink or two): £3 (placeholder, D30) */
    public static final int EXPENSES_PENCE = 720;
    /** what a Scottish club's "job" for a man costs it (placeholder) */
    public static final int JOB_PENCE = 480;
    /** the least weekly wage offered: 30 shillings (placeholder) */
    static final int MIN_OFFER_PENCE = 360;
    static final int ANSWER_MIN_DAYS = 4;
    static final int ANSWER_MAX_DAYS = 8;
    /** he will not risk the ban this often; a known man (reputation {@link #KNOWN_REPUTATION}+) more */
    static final double FEAR = 0.25;
    static final double FEAR_KNOWN = 0.15;
    static final int KNOWN_REPUTATION = 70;
    /**
     * SCOT-PLAY-1: a plea to his loyalty (his club, his town, the SFA's ban) makes him refuse this much more often
     * (placeholder, D30). A human Scottish club pleads from its letter; an amateur AI Scottish club that finds him no job
     * pleads (only where its body is strictly amateur: a Scotland start, so no other career moves)
     */
    static final double PLEA_FEAR = 0.2;
    /** a counter-offer keeps him this often */
    static final double KEEP_IF_COUNTERED = 0.5;
    /** a Scottish AI club counters this often */
    static final double AI_COUNTER = 0.5;
    /** an English AI club sends a man north on a Monday this often */
    static final double AI_A_WEEK = 0.03;
    /**
     * SCOT-PLAY-2: the same while the Scots are strictly amateur under their body (their men earn nothing at home, so the
     * English go north far more often: the "Scotch professors" of the period came south by the dozen each season).
     * Placeholder (D30), tuned so a season sees several approaches (ScotchApproachRateTest), not a flood.
     */
    static final double AI_A_WEEK_AMATEUR = 0.08;
    /** the men an AI club looks at, and the men the screen lists */
    static final int LOOKS_AT = 5;
    public static final int LISTED = 6;
    /** the approaches a club may have open at once */
    static final int OPEN_PER_CLUB = 2;
    /** hearsay: the spread either side of what is said of him, and how far what is said may be off (attribute points) */
    static final float HEARSAY_SPREAD = 3f;
    static final float HEARSAY_ERROR = 2f;
    /** settled approaches between AI clubs are forgotten after this many days */
    static final int PRUNE_DAYS = 60;

    /** what the papers say when he comes south, and when his club keeps him */
    static final String[] PRESS_SIGNED = { "scotpro_press_signed_1", "scotpro_press_signed_2", "scotpro_press_signed_3" };
    static final String[] PRESS_KEPT = { "scotpro_press_kept_1", "scotpro_press_kept_2" };

    private ScotchProfessors() {
    }

    // ------------------------------------------------------------------------------------------------ who, when

    /**
     * @return true while the SFA bars professionals and England allows them (1885 to May 1893): the ban's country's
     *         poacher ({@code countries.json poachedBy}) registers professionals by its own rules (FIX-1211a)
     */
    public static boolean season(LocalDate day) {
        com.rndmodgames.futtoboru.data.recruitment.RegistrationRule ban = day != null ? Registrations.scottishBanRule(day)
                : null;
        String poacher = ban != null ? com.rndmodgames.futtoboru.engine.country.CountryFacts.poachedBy(ban.getCountry()) : null;
        return poacher != null && Registrations.professionalsAllowed(poacher, day);
    }

    public static boolean isScottishClub(Club c) {
        return c != null && c.getCountry() != null && com.rndmodgames.futtoboru.engine.country.CountryFacts.isPoachSource(c.getCountry().getDataId());
    }

    public static boolean isEnglishClub(Club c) {
        return c != null && c.getCountry() != null && com.rndmodgames.futtoboru.engine.country.CountryFacts.isPoacher(c.getCountry().getDataId());
    }

    /** @return true when the lever is open to this club today: an English club in the season of the ban */
    public static boolean openTo(Club club, LocalDate day) {
        return isEnglishClub(club) && season(day);
    }

    /** One Scot the club could lure: his club and what the English club hears of him (attribute scale). */
    public record Target(Player player, Club club, Perception.Range hearsay) {
    }

    /** @return the Scots of Scottish clubs the club could approach, best by hearsay first (ties by id) */
    public static List<Target> targets(SaveGame game, Club club, RandomSource root) {
        List<Target> out = new ArrayList<>();
        if (game == null || club == null) {
            return out;
        }
        for (Club scot : ContractManager.uniqueClubs(game)) {
            if (!isScottishClub(scot) || scot.getPlayers() == null) {
                continue;
            }
            for (Player p : scot.getPlayers()) {
                if (p != null && p.getId() != null && !Bars.sfaBarred(p) && openFor(game, p) == null) {
                    out.add(new Target(p, scot, hearsay(club, p, root)));
                }
            }
        }
        out.sort(Comparator.comparingDouble((Target t) -> -t.hearsay().centre())
                .thenComparing(t -> t.player().getId()));
        return out;
    }

    /** What is said of him in England: his class as the papers have it, a little off, wide either side. */
    public static Perception.Range hearsay(Club club, Player p, RandomSource root) {
        float truth = 3f + 20f * (float) ContractTerms.ability(p);
        float off = 0f;
        if (root != null) {
            off = (float) ((root.fork("scotpro:hearsay:" + CandidateSources.clubKey(club) + ":" + p.getId())
                    .nextDouble() * 2 - 1) * HEARSAY_ERROR);
        }
        float c = truth + off;
        return Perception.seen(c - HEARSAY_SPREAD, c + HEARSAY_SPREAD, c);
    }

    /** @return the weekly wage (pence) the club offers a Scot: its band's top, within the maximum wage, at least 30s */
    public static int offerPence(SaveGame game, Club club, LocalDate day) {
        ContractBand band = ContractManager.bandOf(game, club, CandidatePools.poolSeason(game, day));
        int pence = Math.max(MIN_OFFER_PENCE, Signings.pence(band.getSeasonWageMax()));
        BigDecimal cap = Signings.wageCap(game, club, day);
        if (cap != null && cap.signum() > 0) {
            pence = Math.min(pence, Signings.pence(cap));
        }
        return pence;
    }

    /**
     * FIX-RED-SLOW-1210 (D31): what an AI club sends north: {@link #offerPence}, but no more than its committee's wage
     * band (the wage its members pass without a vote), never under 30s. Since FIX-START-LEAGUES (222b51a2e) a League
     * club has its League band from a 1890-91 start's first day, whose top (£5) every committee voted down (bands of
     * £2-3), so no English AI club approached a Scot all season.
     */
    static int aiOfferPence(SaveGame game, Club club, LocalDate day) {
        int top = offerPence(game, club, day);
        BigDecimal bandPounds = com.rndmodgames.futtoboru.engine.finances.BookMoney.toPounds(club,
                com.rndmodgames.futtoboru.engine.committee.Committee.bandWeekly(club), day);
        int band = bandPounds != null ? Signings.pence(bandPounds) : top;
        return Math.max(MIN_OFFER_PENCE, Math.min(top, band));
    }

    /** @return the open approach to this man, or null */
    public static ScotchApproach openFor(SaveGame game, Player p) {
        for (ScotchApproach a : game.getScotchApproaches()) {
            if (a.isOpen() && p.getId().equals(a.getPlayer())) {
                return a;
            }
        }
        return null;
    }

    /** @return the club's approaches, open first, newest first */
    public static List<ScotchApproach> of(SaveGame game, Club club) {
        List<ScotchApproach> out = new ArrayList<>();
        for (ScotchApproach a : game.getScotchApproaches()) {
            if (club.getId() != null && (club.getId().equals(a.getClub()) || club.getId().equals(a.getScotClub()))) {
                out.add(a);
            }
        }
        out.sort(Comparator.comparing((ScotchApproach a) -> !a.isOpen())
                .thenComparing(ScotchApproach::getMade, Comparator.nullsLast(Comparator.reverseOrder())));
        return out;
    }

    static int openCount(SaveGame game, Club club) {
        int n = 0;
        for (ScotchApproach a : game.getScotchApproaches()) {
            if (a.isOpen() && club.getId() != null && club.getId().equals(a.getClub())) {
                n++;
            }
        }
        return n;
    }

    /**
     * @return why the club cannot send a man north for him today (a result id, see {@link #whyNotKey}), or null when it
     *         can
     */
    public static String whyNot(SaveGame game, Club club, Player p, Club scot, LocalDate day) {
        if (!season(day)) {
            return CLOSED;
        }
        if (!isEnglishClub(club)) {
            return NOT_ENGLISH;
        }
        if (!isScottishClub(scot) || p == null || Bars.sfaBarred(p) || !scot.getPlayers().contains(p)) {
            return NOT_SCOT;
        }
        if (openFor(game, p) != null || openCount(game, club) >= OPEN_PER_CLUB) {
            return BUSY;
        }
        if (!CandidateSources.canAfford(club, EXPENSES_PENCE)) {
            return NO_MONEY;
        }
        return null;
    }

    /** @return the bundle key of a {@link #whyNot} result */
    public static String whyNotKey(String result) {
        switch (result) {
            case CLOSED:
                return "scotpro_why_not_closed";
            case NOT_ENGLISH:
                return "scotpro_why_not_not_english";
            case BUSY:
                return "scotpro_why_not_busy";
            case NO_MONEY:
                return "scotpro_why_not_no_money";
            default:
                return "scotpro_why_not_not_scot";
        }
    }

    // ------------------------------------------------------------------------------------------------ the choice

    /**
     * The club sends a man north for {@code p} of {@code scot}: the expenses are booked now, the man answers on the due
     * day (drawn on {@code fork("scotpro:due:<id>")}).
     *
     * @return {@link #SENT} or a {@link #whyNot} result
     */
    public static String approach(SaveGame game, Club club, Player p, Club scot, LocalDateTime now,
            RandomSource root) {
        String why = whyNot(game, club, p, scot, now.toLocalDate());
        if (why != null) {
            return why;
        }
        make(game, club, p, scot, offerPence(game, club, now.toLocalDate()), now, root);
        return SENT;
    }

    /** The approach itself (also the AI's). */
    static ScotchApproach make(SaveGame game, Club club, Player p, Club scot, int offered, LocalDateTime now,
            RandomSource root) {
        Long id = game.getIdAllocator().nextId();
        int days = ANSWER_MIN_DAYS;
        if (root != null) {
            days = root.fork("scotpro:due:" + id).nextInt(ANSWER_MIN_DAYS, ANSWER_MAX_DAYS + 1);
        }
        ScotchApproach a = new ScotchApproach(club.getId(), scot.getId(), p.getId(), offered, now,
                now.toLocalDate().plusDays(days).atStartOfDay());
        a.setId(id);
        game.getScotchApproaches().add(a);
        Shortlists.book(club, EXPENSES_PENCE, now);
        if (Shortlists.isHuman(game, scot)) {
            String name = CandidateSources.name(p.getPerson());
            Message m = Signings.post(game, scot, now, MSG_NOTICE,
                    LanguageModLoader.format("scotpro_notice_title", name, club.getName()),
                    LanguageModLoader.format("scotpro_notice_body", LetterTokens.player(p, name),
                            LetterTokens.club(club), Signings.money(offered),
                            GameFormat.mediumDate(a.getDue().toLocalDate()), Signings.money(JOB_PENCE))
                            + "\n\n" + noticeWhy(game, scot, p, offered, now.toLocalDate()));
            a.setLetter(m.getId());
        }
        return a;
    }

    /**
     * SCOT-PLAY-1: the "why" of the warning letter: where he stands in the side, what England offers against what his
     * club may give him (expenses only while its body is strictly amateur), and what each answer does. SCOT-PLAY-2
     * (D46): where he stands is the committee's view, in words and stars ({@link #clubView}: the club's own man, known
     * fully, rated in his own place as the team sheet rates him), ranked by that view, never by a hidden ability; an
     * amateur club's letter adds the expenses it pays him and its policy.
     */
    static String noticeWhy(SaveGame game, Club scot, Player p, int offered, LocalDate day) {
        double his = clubView(p);
        int rank = 1;
        for (Player o : scot.getPlayers()) {
            if (o != null && o != p && clubView(o) > his) {
                rank++;
            }
        }
        String standing = com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars.withText(
                LanguageModLoader.getValue(standingKey(his)),
                com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars.exact((float) his));
        boolean strict = com.rndmodgames.futtoboru.engine.era.Amateurism.strict(game, scot, day);
        String key = strict ? "scotplay2_notice_why_amateur" : "scotplay2_notice_why";
        String body = com.rndmodgames.futtoboru.engine.era.Amateurism.bodyName(game, scot);
        String policy = com.rndmodgames.futtoboru.engine.era.AmateurExpenses.policyOf(game, scot);
        return LanguageModLoader.format(key, Integer.toString(rank), Integer.toString(scot.getPlayers().size()),
                Signings.money(offered), body != null ? body : "SFA", Signings.money(JOB_PENCE), standing,
                Signings.money(com.rndmodgames.futtoboru.engine.era.AmateurExpenses.pencePerMan(policy)),
                LanguageModLoader.getValue(com.rndmodgames.futtoboru.engine.era.AmateurExpenses.whyKey(policy)));
    }

    /** the band edges of the words on the attribute scale (as the team sheet cuts a man's rating in a place) */
    private static final double[] VIEW_CUTS = { 7, 11, 15, 19 };

    /**
     * SCOT-PLAY-2: how his own club rates a man (the attribute scale, 3..23): his rating in his own place
     * ({@code TeamRatings.inSlot}), the same figure its team sheet shows in words and stars; a man of no known place is
     * rated at half-back.
     */
    public static double clubView(Player p) {
        if (p == null) {
            return 0;
        }
        com.rndmodgames.futtoboru.data.Position place = p.getPosition() != null ? p.getPosition()
                : com.rndmodgames.futtoboru.data.Position.HALF_BACK;
        return com.rndmodgames.futtoboru.engine.team.TeamRatings.inSlot(p, place);
    }

    /** @return the bundle key of the word of a {@link #clubView} value ({@code perceive_band_1..5}) */
    static String standingKey(double view) {
        return "perceive_band_" + com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars.band(view, VIEW_CUTS);
    }

    /**
     * SCOT-PLAY-1: a human Scottish club pleads his loyalty: free, nothing booked; he is reminded of his club, his
     * town and the SFA's ban, so he refuses more often ({@link #PLEA_FEAR}). One answer per letter.
     */
    public static void plead(SaveGame game, ScotchApproach a) {
        if (a == null || !a.isOpen() || a.getCounter() != null) {
            return;
        }
        a.setPlea(true);
        a.setCounter(false);
    }

    /** A human Scottish club's answer: find him a job (true, booked now) or let it ride (false). */
    public static void counter(SaveGame game, ScotchApproach a, boolean findJob, LocalDateTime now) {
        if (a == null || !a.isOpen() || a.getCounter() != null) {
            return;
        }
        a.setCounter(findJob);
        if (findJob) {
            Shortlists.book(game.getClubById(a.getScotClub()), JOB_PENCE, now);
        }
    }

    /** @return the approach of a letter, or null */
    public static ScotchApproach ofLetter(SaveGame game, Long letter) {
        for (ScotchApproach a : game.getScotchApproaches()) {
            if (letter != null && letter.equals(a.getLetter())) {
                return a;
            }
        }
        return null;
    }

    // ------------------------------------------------------------------------------------------------ the day

    /** The day: approaches due are decided; on Mondays of the season English AI clubs send men north. */
    static void daily(SaveGame game, LocalDateTime now, RandomSource root) {
        resolve(game, now, root);
        pointer(game, now);
        LocalDate day = now.toLocalDate();
        if (day.getDayOfWeek() == DayOfWeek.MONDAY && season(day)) {
            aiApproaches(game, now, root);
        }
        game.getScotchApproaches().removeIf(a -> !a.isOpen() && a.getMade() != null
                && a.getMade().toLocalDate().plusDays(PRUNE_DAYS).isBefore(day)
                && !Shortlists.isHuman(game, game.getClubById(a.getClub()))
                && !Shortlists.isHuman(game, game.getClubById(a.getScotClub())));
    }

    /**
     * SCOT-PRO2: once per career, from the 1890-91 preseason while the ban stands (to May 1893), the committee writes to
     * an English player's club that the Scots are worth a look; the letter's button opens Candidates on a Scottish region.
     *
     * @return the letter, or null when none was due
     */
    public static Message pointer(SaveGame game, LocalDateTime now) {
        if (game == null || now == null || game.isScotchPointerSent()) {
            return null;
        }
        LocalDate day = now.toLocalDate();
        Club club = game.getCurrentClub();
        String region = scottishRegion();
        LocalDate from = pointerFrom(club);
        if (from == null || day.isBefore(from) || !openTo(club, day) || region == null) {
            return null;
        }
        game.setScotchPointerSent(true);
        Message m = Signings.post(game, club, now, MSG_POINTER, LanguageModLoader.getValue("scotpro2_letter_title"),
                LanguageModLoader.format("scotpro2_letter_body", Signings.money(offerPence(game, club, day)),
                        Signings.money(EXPENSES_PENCE)));
        m.setActionScreen(com.rndmodgames.futtoboru.menu.GameScreenId.CANDIDATES);
        m.setActionData(region);
        return m;
    }

    /** @return the first Scottish candidate pool region (the west, where most Scots of class play), or null */
    public static String scottishRegion() {
        com.rndmodgames.futtoboru.system.data.RecruitmentData data =
                com.rndmodgames.futtoboru.system.DatabaseLoader.getInstance().getRecruitmentData();
        if (data == null || data.getPools() == null) {
            return null;
        }
        for (com.rndmodgames.futtoboru.data.recruitment.PoolRegion r : data.getPools().values()) {
            if (com.rndmodgames.futtoboru.engine.country.CountryFacts.isPoachSource(r.country())) {
                return r.dataId();
            }
        }
        return null;
    }

    /** D31: an English AI club with room and means sends a man north for one of the best Scots it hears of. */
    static void aiApproaches(SaveGame game, LocalDateTime now, RandomSource root) {
        LocalDate day = now.toLocalDate();
        int season = CandidatePools.poolSeason(game, day);
        for (Club club : ContractManager.uniqueClubs(game)) {
            if (club.getId() == null || !isEnglishClub(club) || Shortlists.isHuman(game, club)
                    || openCount(game, club) > 0) {
                continue;
            }
            RandomSource rng = root.fork("scotpro:ai:" + CandidateSources.clubKey(club) + ":" + day);
            // SCOT-PLAY-2: slower while the poached country (DC-05b: countries.json poachedBy) is strictly amateur
            double rate = com.rndmodgames.futtoboru.engine.era.Amateurism.strictCountry(
                    com.rndmodgames.futtoboru.engine.country.CountryFacts.poachSourceOf(club.getCountry().getDataId()), day) ? AI_A_WEEK_AMATEUR : AI_A_WEEK;
            if (rng.nextDouble() >= rate) {
                continue;
            }
            ContractBand band = ContractManager.bandOf(game, club, season);
            if (club.getPlayers().size() >= band.getSquadSize() + Signings.AI_IMPROVE_ROOM) {
                continue;
            }
            int offered = aiOfferPence(game, club, day);
            if (!Poaching.canPay(game, club, (offered + 11) / 12, day)
                    || !CandidateSources.canAfford(club, EXPENSES_PENCE)) {
                continue;
            }
            List<Target> men = targets(game, club, root);
            if (men.isEmpty()) {
                continue;
            }
            Target t = men.get(rng.nextInt(Math.min(LOOKS_AT, men.size())));
            make(game, club, t.player(), t.club(), offered, now, root);
        }
    }

    static void resolve(SaveGame game, LocalDateTime now, RandomSource root) {
        LocalDate today = now.toLocalDate();
        for (ScotchApproach a : new ArrayList<>(game.getScotchApproaches())) {
            if (!a.isOpen() || a.getDue() == null || a.getDue().toLocalDate().isAfter(today)) {
                continue;
            }
            Club club = game.getClubById(a.getClub());
            Club scot = game.getClubById(a.getScotClub());
            Player p = Registrations.findMan(game, a.getPlayer());
            if (club == null || scot == null || p == null || !scot.getPlayers().contains(p)) {
                a.setStatus(ScotchApproach.LAPSED);
                continue;
            }
            decide(game, a, club, scot, p, now, root);
        }
    }

    /** The man's answer on the day, and the letters. */
    static void decide(SaveGame game, ScotchApproach a, Club club, Club scot, Player p, LocalDateTime now,
            RandomSource root) {
        RandomSource r = root.fork("scotpro:answer:" + a.getId());
        double fear = r.nextDouble();
        double counterDraw = r.nextDouble();
        double keepDraw = r.nextDouble();
        int pressLine = r.nextInt(3);
        Integer rep = p.getPerson() != null ? p.getPerson().getReputation() : null;
        double fearChance = FEAR + (rep != null && rep >= KNOWN_REPUTATION ? FEAR_KNOWN : 0);
        boolean humanScot = Shortlists.isHuman(game, scot);
        boolean countered = humanScot ? Boolean.TRUE.equals(a.getCounter())
                : counterDraw < AI_COUNTER || !Poaching.canLose(scot, p);
        // SCOT-PLAY-1: a plea to his loyalty (the human's answer; an amateur AI club's when it finds him no job)
        boolean plea = humanScot ? a.isPlea()
                : !countered && com.rndmodgames.futtoboru.engine.era.Amateurism.strict(game, scot, now.toLocalDate());
        if (plea) {
            a.setPlea(true);
            fearChance += PLEA_FEAR;
        }
        // SCOT-PLAY-2: men paid generous expenses are content at home; men kept to true travel listen to England
        fearChance += com.rndmodgames.futtoboru.engine.era.AmateurExpenses.fearShift(game, scot, now.toLocalDate());
        String name = CandidateSources.name(p.getPerson());
        String body;
        if (fear < fearChance) {
            a.setStatus(ScotchApproach.REFUSED);
            body = LanguageModLoader.format(plea ? "scotplay_refused_plea_body" : "scotpro_refused_body",
                    LetterTokens.player(p, name), LetterTokens.club(scot));
        } else if (countered && (keepDraw < KEEP_IF_COUNTERED || (!humanScot && !Poaching.canLose(scot, p)))) {
            a.setStatus(ScotchApproach.KEPT);
            if (!humanScot) {
                Shortlists.book(scot, JOB_PENCE, now); // the "job" his club found him
            }
            body = LanguageModLoader.format("scotpro_kept_body", LetterTokens.player(p, name), LetterTokens.club(scot))
                    + " " + LanguageModLoader.getValue(PRESS_KEPT[pressLine % PRESS_KEPT.length]);
        } else {
            a.setStatus(ScotchApproach.SIGNED);
            sign(game, a, club, scot, p, now);
            body = LanguageModLoader.format("scotpro_signed_body", LetterTokens.player(p, name), LetterTokens.club(club), Signings.money(a.getOfferedPence()))
                    + " " + LanguageModLoader.getValue(PRESS_SIGNED[pressLine % PRESS_SIGNED.length]);
        }
        String title = LanguageModLoader.format("scotpro_outcome_title", name);
        if (Shortlists.isHuman(game, club)) {
            Signings.post(game, club, now, MSG_OUTCOME, title, body);
        }
        if (humanScot) {
            Signings.post(game, scot, now, MSG_OUTCOME, title, body);
        }
    }

    /** He comes south: registered at once, engaged on the wage offered, barred by the SFA. */
    static void sign(SaveGame game, ScotchApproach a, Club club, Club scot, Player p, LocalDateTime now) {
        int season = CandidatePools.poolSeason(game, now.toLocalDate());
        Registration reg = new Registration(p.getId(), club.getId(), season, now);
        reg.setProfessional(true);
        reg.setFromClub(scot.getId());
        reg.setApproval(now);
        reg.setStatus(Registration.APPROVED);
        game.getRegistrations().add(reg);
        Poaching.move(game, scot, club, p, reg, now);
        PlayerContract c = club.getContractForPlayer(p.getId());
        if (c != null) {
            c.setWeeklyWage(Shortlists.pounds(a.getOfferedPence()));
            c.setSummerWage(BigDecimal.ZERO);
        }
        Bars.barBySfa(p, now.toLocalDate()); // TRF-03: a dated SFA bar on the man
    }

    /** @return the man of an approach wherever he is now, or null */
    public static Player man(SaveGame game, ScotchApproach a) {
        return a != null ? Registrations.findMan(game, a.getPlayer()) : null;
    }

    /** @return true when a Scottish club may not engage him (SFA ban in force) */
    public static boolean barred(Club club, Player p, LocalDate day) {
        return p != null && Bars.sfaBarred(p, day) && isScottishClub(club) && Registrations.scottishBan(day);
    }
}
