package com.rndmodgames.futtoboru.engine.recruitment;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.engine.messages.LetterTokens;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.recruitment.Candidate;
import com.rndmodgames.futtoboru.data.recruitment.PoolRegion;
import com.rndmodgames.futtoboru.data.recruitment.Registration;
import com.rndmodgames.futtoboru.data.recruitment.RegistrationRule;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.country.CountryContext;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.RecruitmentData;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * R-07 (docs/design/RECRUITMENT_AND_TRIALS.md §6.2): registering a man who signed, by the rules of
 * {@code recruitment/rules.json} in force on the day for the registering club's country (FIX-1211a, D80: each row names
 * its country; a Boca Juniors 1965 career reads the AFA's, a Liverpool one the FA's and the League's). The approval waits (all placeholders, D30 A3, except the sourced
 * League wait):
 * <ul>
 * <li>a professional registers with the FA: {@link #FA_DAYS} by post;</li>
 * <li>until 1889 (the birth-or-residence rule) a professional not of the district must take up residence near the
 * ground: {@link #RESIDENCE_DAYS} more and lodgings booked ({@link #RESIDENCE_COST_PENCE});</li>
 * <li>from 1890 a League club's man waits the rule's days (7) for every registration;</li>
 * <li>a second registration in a season needs the FA Council's consent, decided after {@link #COUNCIL_DAYS} by a
 * seeded draw ({@link #COUNCIL_REFUSES}).</li>
 * </ul>
 * Until approval he is not available ({@code Player.registrationDue}, read by {@code Availability}).
 */
public final class Registrations {

    public static final int FA_DAYS = 2;
    public static final int RESIDENCE_DAYS = 14;
    /** lodgings near the ground and the removal (10s, placeholder) */
    public static final int RESIDENCE_COST_PENCE = 120;
    public static final int COUNCIL_DAYS = 10;
    public static final double COUNCIL_REFUSES = 0.2;

    public static final String MSG_COUNCIL = "RECRUIT_FA_COUNCIL";
    public static final String MSG_REGISTERED = "RECRUIT_REGISTERED";

    private Registrations() {
    }

    static RecruitmentData data() {
        return DatabaseLoader.getInstance() != null ? DatabaseLoader.getInstance().getRecruitmentData() : null;
    }

    /**
     * FIX-1211a (D80): the country (data id) whose rules bind {@code club}: its own ({@link CountryContext#of(Club)}),
     * else the data's default country (a club of no country: a test world). AI clubs and the player's alike.
     */
    public static String countryOf(Club club) {
        String c = CountryContext.of(club);
        return c != null ? c : CountryContext.economyDefault();
    }

    /**
     * @return the rule of that kind binding {@code country}'s clubs on the day that applies to a professional or an
     *         amateur, or null (FIX-1211a: a Boca Juniors 1965 career reads the AFA's rows, never the FA's)
     */
    public static RegistrationRule rule(RegistrationRule.Kind kind, LocalDate day, boolean professional, String country) {
        RecruitmentData d = data();
        return applies(d != null ? d.rule(kind, day, country) : null, professional);
    }

    /** As {@link #rule(RegistrationRule.Kind, LocalDate, boolean, String)} for {@code club}'s country. */
    public static RegistrationRule rule(RegistrationRule.Kind kind, LocalDate day, boolean professional, Club club) {
        return rule(kind, day, professional, countryOf(club));
    }

    /** As {@link #rule(RegistrationRule.Kind, LocalDate, boolean, String)} for the data's default country. */
    public static RegistrationRule rule(RegistrationRule.Kind kind, LocalDate day, boolean professional) {
        return rule(kind, day, professional, CountryContext.economyDefault());
    }

    private static RegistrationRule applies(RegistrationRule r, boolean professional) {
        if (r == null) {
            return null;
        }
        String to = r.getAppliesTo();
        boolean applies = to == null || "all".equals(to) || (professional ? "professional" : "amateur").equals(to);
        return applies ? r : null;
    }

    /**
     * FIX-1211a: true when {@code country}'s clubs may sign a professional on that day: a registration of professionals
     * in force, for a country whose rows name one (England's from 1885, Argentina's from 1931); a country with no such
     * row at all leaves it to its governing body's amateur rule ({@code Amateurism}).
     */
    public static boolean professionalsAllowed(String country, LocalDate day) {
        RecruitmentData d = data();
        if (d == null) {
            return false;
        }
        if (!d.hasKind(RegistrationRule.Kind.REGISTRATION, country)) {
            return true;
        }
        return rule(RegistrationRule.Kind.REGISTRATION, day, true, country) != null;
    }

    /** @return true when a club of the data's default country may sign a professional on that day */
    public static boolean professionalsAllowed(LocalDate day) {
        return professionalsAllowed(CountryContext.economyDefault(), day);
    }

    /**
     * ARG-PLAY-3 (D71 Q4): the same for one club: by its own country's rules (FIX-1211a), and never while its
     * governing body is strictly amateur ({@code Amateurism}: the AAFL to 1931).
     */
    public static boolean professionalsAllowed(SaveGame game, Club club, LocalDate day) {
        return professionalsAllowed(countryOf(club), day)
                && !com.rndmodgames.futtoboru.engine.era.Amateurism.strict(game, club, day);
    }

    /** @return the SFA's ban in force on the day (whatever the club's country: it bars the Scots it reaches), or null */
    public static RegistrationRule scottishBanRule(LocalDate day) {
        RecruitmentData d = data();
        return d != null ? applies(d.rule(RegistrationRule.Kind.SCOTTISH_PROFESSIONAL_BAN, day), true) : null;
    }

    /** @return true while the SFA bars men paid to play in England (before 1893) */
    public static boolean scottishBan(LocalDate day) {
        return scottishBanRule(day) != null;
    }

    /**
     * @return true while {@code country}'s men move freely between seasons (no retain and transfer, no pase: the
     *         poaching season, Q11)
     */
    public static boolean freeBetweenSeasons(String country, LocalDate day) {
        RecruitmentData d = data();
        return d != null && d.rule(RegistrationRule.Kind.RETAIN_AND_TRANSFER, day, country) == null;
    }

    /** As {@link #freeBetweenSeasons(String, LocalDate)} for the data's default country. */
    public static boolean freeBetweenSeasons(LocalDate day) {
        return freeBetweenSeasons(CountryContext.economyDefault(), day);
    }

    /**
     * @return the retaining fees the club he leaves may claim at a consented second registration (pence), by the
     *         rules of {@code country} (the registering club's)
     */
    public static int retainingFeePence(String country, LocalDate day) {
        RegistrationRule r = rule(RegistrationRule.Kind.SECOND_REGISTRATION_CONSENT, day, true, country);
        return r != null && r.getPence() != null ? r.getPence() : 0;
    }

    /**
     * FIX-1211a: the days a professional newcomer not of the district (no second registration) waits on {@code day}
     * before he may play for {@code club}, by its country's rules: the same sum {@link #register} makes, read only.
     */
    public static int newcomerWaitDays(SaveGame game, Club club, LocalDate day) {
        String country = countryOf(club);
        int days = rule(RegistrationRule.Kind.REGISTRATION, day, true, country) != null ? FA_DAYS : 0;
        if (rule(RegistrationRule.Kind.RESIDENCE, day, true, country) != null) {
            days += RESIDENCE_DAYS;
        }
        RegistrationRule wait = rule(RegistrationRule.Kind.REGISTRATION_WAIT, day, true, country);
        if (wait != null && wait.getDays() != null && ContractManager.isLeagueClub(game, club)) {
            days = Math.max(days, wait.getDays());
        }
        return days;
    }

    /** As {@link #retainingFeePence(String, LocalDate)} for the data's default country. */
    public static int retainingFeePence(LocalDate day) {
        return retainingFeePence(CountryContext.economyDefault(), day);
    }

    /**
     * Born or long settled within the rule's miles of the ground: a man of the club's own pool region who did not come
     * from abroad and is not a Scottish import; a free agent whose late club is of the same region.
     */
    public static boolean isLocal(SaveGame game, Club club, Player p) {
        PoolRegion own = CandidatePools.regionOf(game, club);
        if (own == null || p == null) {
            return false;
        }
        Candidate c = Perception.candidateOf(game, p);
        if (c != null) {
            return own.dataId().equals(c.getRegion()) && c.getArrivedAge() == null
                    && !"scottish-import".equals(c.getSourceKind());
        }
        Long late = p.getPerson() != null ? p.getPerson().getPreviousClubId() : null;
        Club lateClub = late != null ? game.getClubById(late) : null;
        PoolRegion region = lateClub != null ? CandidatePools.regionOf(game, lateClub) : null;
        return region != null && own.dataId().equals(region.dataId());
    }

    /** @return true for a man of a Scottish pool region, or Scottish-born (DC-05b: a poached country, countries.json poachedBy) */
    public static boolean isScottish(SaveGame game, Player p) {
        Candidate c = p != null ? Perception.candidateOf(game, p) : null;
        RecruitmentData d = data();
        if (c != null && d != null && c.getRegion() != null && d.getPools().get(c.getRegion()) != null) {
            return com.rndmodgames.futtoboru.engine.country.CountryFacts.isPoachSource(d.getPools().get(c.getRegion()).country());
        }
        return p != null && Perception.ofPoachedCountry(p.getPerson());
    }

    /**
     * @return the club he is registered with this season other than {@code club} (a squad he is in, or an approved or
     *         pending registration), or null
     */
    public static Long registeredElsewhere(SaveGame game, Player p, Club club, int season) {
        if (p == null || p.getId() == null) {
            return null;
        }
        for (Club c : ContractManager.uniqueClubs(game)) {
            if (c.getId() != null && !c.getId().equals(club.getId()) && c.getPlayers().contains(p)) {
                return c.getId();
            }
        }
        for (Registration r : game.getRegistrations()) {
            if (p.getId().equals(r.getPlayer()) && Integer.valueOf(season).equals(r.getSeason())
                    && !Registration.REFUSED.equals(r.getStatus()) && !club.getId().equals(r.getClub())) {
                return r.getClub();
            }
        }
        return null;
    }

    /**
     * FIX-REG-GAP (D31): true when {@code p} holds a live registration this season with another club of the same
     * association as {@code club} and the day's rules ask the FA Council's consent for a second professional one. Such
     * a man may move only by a consented registration ({@link Signings}, {@link Poaching}); an engagement that writes no
     * registration (the committee's {@code ContractManager} fills: rollover, keep-eleven, proposals) must pass him by.
     * Derby County's man of May 1892, released, was engaged by Stoke's keep-eleven with no registration, and
     * Liverpool's approach then read Stoke, not Derby, as the club whose consent it needed. Every club alike.
     */
    public static boolean heldByRegistration(SaveGame game, Player p, Club club, LocalDate day) {
        if (game == null || p == null || p.getId() == null || club == null || club.getId() == null || day == null
                || rule(RegistrationRule.Kind.SECOND_REGISTRATION_CONSENT, day, true, club) == null) {
            return false;
        }
        int season = CandidatePools.poolSeason(game, day);
        for (Registration r : game.getRegistrations()) {
            if (p.getId().equals(r.getPlayer()) && Integer.valueOf(season).equals(r.getSeason())
                    && !Registration.REFUSED.equals(r.getStatus()) && !club.getId().equals(r.getClub())
                    && sameAssociation(game.getClubById(r.getClub()), club)) {
                return true;
            }
        }
        return false;
    }

    /** SCOT-PLAY-2: both clubs register with the same association (same country; unknown counts as same) */
    static boolean sameAssociation(Club a, Club b) {
        if (a == null || b == null || a.getCountry() == null || b.getCountry() == null
                || a.getCountry().getDataId() == null) {
            return true;
        }
        return a.getCountry().getDataId().equals(b.getCountry().getDataId());
    }

    /**
     * Registers a man who just signed for {@code club}: the approval day by the rules (see the class comment). A
     * registration with no wait is approved at once.
     *
     * @param fromClub the club he is registered with this season (a second registration), or null
     */
    public static Registration register(SaveGame game, Club club, Player p, boolean professional, Long fromClub,
            LocalDateTime now) {
        return register(game, club, p, professional, fromClub, now, false);
    }

    /**
     * As {@link #register(SaveGame, Club, Player, boolean, Long, LocalDateTime)}; {@code settled} is a man already in
     * the club's squad (AMATEUR-PRO: an amateur turning professional lives there, so no residence wait or cost).
     */
    public static Registration register(SaveGame game, Club club, Player p, boolean professional, Long fromClub,
            LocalDateTime now, boolean settled) {
        LocalDate day = now.toLocalDate();
        int season = CandidatePools.poolSeason(game, day);
        Registration r = new Registration(p.getId(), club.getId(), season, now);
        r.setProfessional(professional);
        r.setSettled(settled); // TRF-06: no new signing, the transfer deadline does not bar him
        int days = 0;
        String country = countryOf(club); // FIX-1211a (D80): the registering club's country's rules
        if (professional && rule(RegistrationRule.Kind.REGISTRATION, day, true, country) != null) {
            days = FA_DAYS;
        }
        if (professional && rule(RegistrationRule.Kind.RESIDENCE, day, true, country) != null && !settled
                && !isLocal(game, club, p)) {
            days += RESIDENCE_DAYS;
            r.setResidence(true);
            Shortlists.book(club, RESIDENCE_COST_PENCE, now);
        }
        RegistrationRule wait = rule(RegistrationRule.Kind.REGISTRATION_WAIT, day, professional, country);
        if (wait != null && wait.getDays() != null && ContractManager.isLeagueClub(game, club)) {
            days = Math.max(days, wait.getDays());
        }
        if (fromClub != null && rule(RegistrationRule.Kind.SECOND_REGISTRATION_CONSENT, day, professional, country) != null) {
            r.setConsent(true);
            r.setFromClub(fromClub);
            days = Math.max(days, COUNCIL_DAYS);
        }
        r.setApproval(day.plusDays(days).atStartOfDay());
        if (days == 0) {
            r.setStatus(Registration.APPROVED);
        } else if (!r.isConsent() || club.getPlayers().contains(p)) {
            p.setRegistrationDue(r.getApproval());
        }
        game.getRegistrations().add(r);
        return r;
    }

    /** @return the pending registrations of a club, by approval day */
    public static List<Registration> pending(SaveGame game, Club club) {
        List<Registration> out = new ArrayList<>();
        for (Registration r : game.getRegistrations()) {
            if (r.isPending() && club != null && club.getId() != null && club.getId().equals(r.getClub())) {
                out.add(r);
            }
        }
        out.sort(Comparator.comparing(Registration::getApproval));
        return out;
    }

    /**
     * A man leaves {@code club}'s squad (engagement ended, released): the club's pending registrations of him lapse
     * (refused) and he is no longer held back by them.
     */
    public static void cancelPending(SaveGame game, Club club, Player p) {
        if (p == null || p.getId() == null || club == null || club.getId() == null) {
            return;
        }
        for (Registration r : game.getRegistrations()) {
            if (r.isPending() && p.getId().equals(r.getPlayer()) && club.getId().equals(r.getClub())) {
                r.setStatus(Registration.REFUSED);
                p.setRegistrationDue(null);
            }
        }
    }

    /** @return his pending registration, or null */
    public static Registration pendingOf(SaveGame game, Long player) {
        for (Registration r : game.getRegistrations()) {
            if (r.isPending() && player != null && player.equals(r.getPlayer())) {
                return r;
            }
        }
        return null;
    }

    /**
     * The day's approvals, before the day's matches: a registration due today is approved (a second one only if the
     * FA Council consents: a seeded draw on {@code fork("recruit:council:<man>:<club>:<season>")}). A consented move
     * of a man still at his old club (a close-season approach) takes him to his new club now; a refused one leaves him
     * where he was, or, signed already, returns him to the free agents.
     */
    public static void daily(SaveGame game, LocalDateTime now, RandomSource root) {
        LocalDate today = now.toLocalDate();
        SquadMoves.daily(game, now); // GD-PACK2: the sourced moves of the start season's squads
        HistoricalAnchors.daily(game, now); // TRF-16: dated real moves, Historical only
        com.rndmodgames.futtoboru.engine.jobs.StaffAnchors.daily(game, now); // STAFF-ANCHOR: dated staff changes, same
        List<Registration> due = new ArrayList<>();
        for (Registration r : game.getRegistrations()) {
            if (r.isPending() && r.getApproval() != null && !r.getApproval().toLocalDate().isAfter(today)) {
                due.add(r);
            }
        }
        for (Registration r : due) {
            Club club = game.getClubById(r.getClub());
            Player p = findMan(game, r.getPlayer());
            if (club == null || p == null) {
                r.setStatus(Registration.REFUSED);
                continue;
            }
            boolean ok = true;
            String why = null; // WHY-AUDIT: the Council's letter gives the reason of a refusal
            if (r.isConsent()) {
                ok = councilConsents(root, r.getPlayer(), r.getClub(), r.getSeason());
                why = ok ? null : COUNCIL_WHY_SECOND;
            }
            Club from = r.getFromClub() != null ? game.getClubById(r.getFromClub()) : null;
            if (ok && from != null && from.getPlayers().contains(p) && !club.getPlayers().contains(p)
                    && !Poaching.canStillLose(game, from, p)) {
                // FIX-APPLICANTS (D31): close-season approaches allowed at eleven-plus men, then each consented move
                // went through at the approval and left the old club with ten on 1 September (Linfield 1889, the
                // player's club). The same for every club: one that can no longer spare him objects, the Council
                // refuses the second registration and he stays
                ok = false;
                why = COUNCIL_WHY_SPARE;
            }
            if (ok && from != null && from.getPlayers().contains(p) && !club.getPlayers().contains(p)
                    && !TransferGates.allowed(p, from, club, now.toLocalDate())) {
                ok = false; // TRF-10: a move abroad the three gates refuse on the day is not registered
                why = COUNCIL_WHY_GATE;
            }
            if (ok) {
                r.setStatus(Registration.APPROVED);
                p.setRegistrationDue(null);
                if (from != null && from.getPlayers().contains(p) && !club.getPlayers().contains(p)) {
                    Poaching.move(game, from, club, p, r, now);
                }
            } else {
                r.setStatus(Registration.REFUSED);
                p.setRegistrationDue(null);
                if (club.getPlayers().contains(p) && (from == null || !from.getPlayers().contains(p))) {
                    Signings.release(game, club, p);
                } else if (from != null && r.isConsent()) {
                    OpenBid.refused(game, r, club, from, p, now);
                }
            }
            if (r.isConsent()) {
                councilLetter(game, club, from, p, why, now);
            }
        }
    }

    /** @return the FA Council's draw on a man's second registration of the season: the same whenever it is asked */
    public static boolean councilConsents(RandomSource root, Long player, Long club, Integer season) {
        return root.fork("recruit:council:" + player + ":" + club + ":" + season).nextDouble() >= COUNCIL_REFUSES;
    }

    /** WHY-AUDIT: bundle keys of why the Council refuses its consent (a second registration; the old club cannot spare him). */
    public static final String COUNCIL_WHY_SECOND = "signing_council_why_second";
    public static final String COUNCIL_WHY_SPARE = "signing_council_why_spare";
    /** TRF-10: the move abroad fails one of the three gates on the day */
    public static final String COUNCIL_WHY_GATE = "trf10_council_why_gate";

    /** @param why null when the Council consented, else one of the {@code COUNCIL_WHY_*} keys */
    public static void councilLetter(SaveGame game, Club club, Club from, Player p, String why, LocalDateTime now) {
        String name = CandidateSources.name(p.getPerson());
        String key = why == null ? "signing_council_yes_body" : "signing_council_no_body";
        String body = LanguageModLoader.format(key, LetterTokens.player(p, name), LetterTokens.club(club),
                from != null ? LetterTokens.club(from) : "-");
        if (why != null) {
            body += " " + LanguageModLoader.getValue(why);
        }
        String title = LanguageModLoader.format("signing_council_title", name);
        for (Club c : new Club[] { club, from }) {
            if (c != null && Shortlists.isHuman(game, c)) {
                Signings.post(game, c, now, MSG_COUNCIL, title, body);
            }
        }
    }

    /** "registered at once" or "registered from <day>" for a letter */
    static String whenText(Registration r) {
        if (r == null || !r.isPending()) {
            return LanguageModLoader.getValue("signing_registered_now");
        }
        String day = GameFormat.mediumDate(r.getApproval().toLocalDate());
        if (r.isConsent()) {
            return LanguageModLoader.format("signing_registered_council", day);
        }
        return LanguageModLoader.format(r.isResidence() ? "signing_registered_residence" : "signing_registered_on", day);
    }

    /** a man in a squad, the pools or the free agents */
    public static Player findMan(SaveGame game, Long id) {
        if (id == null) {
            return null;
        }
        for (Club c : ContractManager.uniqueClubs(game)) {
            for (Player p : c.getPlayers()) {
                if (p != null && id.equals(p.getId())) {
                    return p;
                }
            }
        }
        return Shortlists.man(game, id);
    }
}
