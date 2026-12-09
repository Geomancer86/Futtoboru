package com.rndmodgames.futtoboru.engine.era;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.EraProfile;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData.Body;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData.Constants;
import com.rndmodgames.futtoboru.system.data.StatesByDate;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;

/**
 * W-05 (WORLD_SETTINGS 4.2 and 4.4): in Living History, V-class laws arrive through meetings. Historical and Sandbox
 * never meet, so their play is unchanged.
 * <ul>
 * <li><b>Career start</b> ({@link #ensureSeeded}): every V event sourced after the career's start goes into the game's
 * schedule as {@code pending} (W-03's empty-schedule rule: pending from career start; an older Living save is seeded on
 * its next day).</li>
 * <li><b>Meeting</b>: each body of {@code era/bodies.json} meets once a year on its day. A pending V event of that body is
 * a candidate when the law would commence no earlier than its anchor (sourced date) minus the bound, not before its
 * {@code earliest}, and its {@code requires} are in force by then. Its commencement is the first anniversary of the
 * anchor after the meeting.</li>
 * <li><b>Neutral</b> (D63 Q9): an event that cannot be voted (no body, not coded, or a pressure word with no reader)
 * follows its anchor date: it is scheduled at the last meeting before it, marked historical.</li>
 * <li><b>Motion</b>: the pressure (the stored monthly levels, 0.5 = era baseline; scoring counts its distance from the
 * baseline either way) plus the return bonus of failed motions is at or above {@code formation} for {@code streakMonths}
 * months running, or for {@code streakWindowMonths} of the last {@code streakWindow}. Above {@code urgent} it is an
 * urgent motion.</li>
 * <li><b>Vote</b>: each member's support is the pressure + his own state (a club in the red favours a solvency or
 * wage law) - the body's conservatism (laws already passed at this meeting) + a draw within {@code voteBand}; he votes
 * for at 0.5 or more. The weight for over the weight cast at or above the body's majority carries; a passed law is
 * scheduled and recorded as "vote". Each seat's stance is {@link Stances} (W-07): a club reads how the law hits it, an
 * association its era outlook; the reasons go to the log as "{@code date body why event}" lines.</li>
 * <li><b>Bounds</b> (D63 Q3): never more than {@code boundSeasons} before the anchor; at anchor + bound the law carries
 * "by custom"; at most {@code lawsPerBodyYear} motions carried per body per meeting (long stops first, then urgent,
 * then by pressure), the rest wait a year. Neutral events are history, not motions, and are not counted.</li>
 * </ul>
 * Draws come from {@code fork("meetings").fork(body).fork(year).fork(event)}, so a seed and a world give the same
 * meetings. Every meeting writes one line to {@link SaveGame#getMeetingLog()} (W-06 turns it into minutes).
 */
public final class Meetings {

    /** The meeting log's word for each motion's outcome. */
    public static final String PASSED = "passed";
    public static final String FAILED = "failed";
    public static final String DEFERRED = "deferred";
    public static final String CUSTOM = "custom";
    public static final String ANCHOR = "anchor";
    /** W-13: a motion the club's delegate tabled that found no seconder (never voted). */
    public static final String LAPSED = "lapsed";

    /** One motion (or neutral law) treated at a meeting. */
    public record Motion(String eventId, String outcome, double forWeight, double cast, boolean urgent,
            boolean narrowly, LocalDate inForce, List<String> why) {

        Motion(String eventId, String outcome, double forWeight, double cast, boolean urgent, boolean narrowly,
                LocalDate inForce) {
            this(eventId, outcome, forWeight, cast, urgent, narrowly, inForce, List.of());
        }

        public boolean carried() {
            return PASSED.equals(outcome) || CUSTOM.equals(outcome) || ANCHOR.equals(outcome);
        }
    }

    /** One meeting: the body, the day and what it treated. */
    public record Meeting(String body, LocalDate date, List<Motion> motions) {
    }

    /** A voter: a seat id, its weight, and the club behind it (null for an association seat). */
    record Voter(String id, double weight, Club club) {
    }

    private record Candidate(EraProfile.Event event, LocalDate inForce, boolean forced, double pressure,
            boolean urgent) {
    }

    /** W-13: one pending law that a body may treat at a meeting (formed, or only tableable when not formed). */
    public record AgendaItem(EraProfile.Event event, double pressure, boolean urgent, boolean forced,
            boolean formed) {
    }

    private static final double FOR_LINE = 0.5;

    private Meetings() {
    }

    /** True when {@code game} is a Living History career (the only setting that meets). */
    public static boolean living(SaveGame game) {
        return game != null && WorldOptions.worldMode(game) == WorldMode.LIVING_HISTORY;
    }

    /** The loaded bodies and constants, or the shipped core files. */
    public static LivingHistoryData data() {
        GameData gd = DatabaseLoader.getInstance().getGameData();
        if (gd != null && gd.livingHistory() != null) {
            return gd.livingHistory();
        }
        return LivingHistoryData.loadDefault();
    }

    /** {@link #ensureSeeded(SaveGame, EraProfile, LivingHistoryData)} with the loaded profile and bodies. */
    public static int ensureSeeded(SaveGame game) {
        return living(game) && game.getEraSchedule().isEmpty() ? ensureSeeded(game, EraRules.loadedProfile(), data())
                : 0;
    }

    /**
     * Career start (Living History only, once): every V event sourced after the start goes into the schedule as
     * pending; one whose authority has no body in the data is decided on its sourced date instead (WORLD_SETTINGS 4.2
     * fallback, marked historical). Does nothing when the schedule already has entries.
     *
     * @return the events put as pending
     */
    public static int ensureSeeded(SaveGame game, EraProfile base, LivingHistoryData data) {
        if (!living(game) || game.getGameStartDate() == null || !game.getEraSchedule().isEmpty()) {
            return 0;
        }
        LocalDate start = game.getGameStartDate().toLocalDate();
        int n = 0;
        for (EraProfile.Event e : base.events()) {
            if (!"V".equals(e.activation()) || !e.effective().isAfter(start)) {
                continue;
            }
            if (data.ownerOf(e, start) == null) {
                pass(game, e.id(), e.effective(), EraSchedule.How.HISTORICAL);
            } else {
                EraSchedule.schedule(game, e.id(), null);
                n++;
            }
        }
        return n;
    }

    /**
     * The daily hook: in Living History, seeds the schedule if needed and holds each body's meeting on its day.
     *
     * @return the ids of the events carried today (empty in Historical and Sandbox)
     */
    public static List<String> daily(SaveGame game, LocalDate today, RandomSource root) {
        if (!living(game) || today == null) {
            return List.of();
        }
        EraProfile base = EraRules.loadedProfile();
        LivingHistoryData data = data();
        ensureSeeded(game, base, data);
        List<String> out = new ArrayList<>();
        for (Body body : data.meetingBodies()) {
            if (today.equals(body.meeting(today.getYear())) && !today.isBefore(body.from())) {
                for (Motion m : meet(game, body, today, root, data.constants(), base, data).motions()) {
                    if (m.carried()) {
                        out.add(m.eventId());
                    }
                }
            }
        }
        return out;
    }

    /** One meeting of {@code body} on {@code date}: candidates, neutral laws, motions, votes, the cap and the log. */
    public static Meeting meet(SaveGame game, Body body, LocalDate date, RandomSource root, Constants c,
            EraProfile base) {
        return meet(game, body, date, root, c, base, data());
    }

    /** {@link #meet(SaveGame, Body, LocalDate, RandomSource, Constants, EraProfile)} with explicit stance data. */
    public static Meeting meet(SaveGame game, Body body, LocalDate date, RandomSource root, Constants c,
            EraProfile base, LivingHistoryData data) {
        List<Motion> motions = new ArrayList<>();
        List<Candidate> candidates = gather(game, body, date, c, base, false, motions, data);
        // W-13: the club's delegate may have tabled a pending law for this meeting, below the pressure threshold
        Club mine = Delegate.seatClub(game, body, date);
        String tabledId = mine == null ? null : Delegate.tabledEvent(game, date.getYear());
        Candidate tabled = null;
        if (tabledId != null) {
            for (Candidate x : gather(game, body, date, c, base, true, null, data)) {
                if (x.event.id().equals(tabledId)) {
                    tabled = x;
                }
            }
        }
        candidates.sort(Comparator.comparing((Candidate x) -> !x.forced).thenComparing(x -> !x.urgent)
                .thenComparing(x -> -x.pressure).thenComparing(x -> x.event.id()));
        int carried = 0;
        List<Voter> voters = null;
        Map<Long, Stances.ClubState> states = null;
        double meanInjury = 0;
        if (!candidates.isEmpty() || tabled != null) {
            voters = voters(game, body, date);
            states = Stances.states(game, date);
            meanInjury = Stances.meanInjury(states);
        }
        boolean tabledFormed = false;
        for (Candidate x : candidates) {
            tabledFormed |= tabled != null && x.event.id().equals(tabledId);
        }
        if (tabled != null && !tabledFormed) {
            String second = Delegate.seconder(voters, tabled.event.pressure(), tabled.pressure, c, states, meanInjury,
                    data, mine);
            if (second == null) {
                Delegate.tabledLapsed(game, date.getYear());
                motions.add(new Motion(tabledId, LAPSED, 0, 0, false, false, null));
            } else {
                Delegate.tabledSeconded(game, date.getYear(), second);
                candidates.add(0, tabled);
            }
        } else if (tabled != null) {
            Delegate.tabledSeconded(game, date.getYear(), "formed");
        }
        for (Candidate cand : candidates) {
            String id = cand.event.id();
            if (carried >= c.lawsPerBodyYear()) {
                motions.add(new Motion(id, DEFERRED, 0, 0, cand.urgent, false, null));
                continue;
            }
            if (cand.forced) {
                pass(game, id, cand.inForce, EraSchedule.How.CUSTOM);
                motions.add(new Motion(id, CUSTOM, 0, 0, true, false, cand.inForce));
                carried++;
                continue;
            }
            RandomSource rng = root.fork("meetings").fork(body.id()).fork(String.valueOf(date.getYear())).fork(id);
            double forWeight = 0;
            double cast = 0;
            List<String> why = new ArrayList<>();
            Delegate.Choice seatChoice = null;
            boolean isTabled = id.equals(tabledId);
            LivingHistoryData.Electorate assembly = BlocVote.assembly(body, date);
            if (assembly != null) {
                // ASM-05: a body with a bloc electorate votes as weighted blocs; the club's delegate adds his own seat
                String country = com.rndmodgames.futtoboru.tables.authority.AuthorityOverview.countryOf(data, body, date,
                        x -> DatabaseLoader.getInstance().getCountryByDataId(x));
                List<BlocVote.Option> options = BlocVote.motion(id, BlocVote.effect(cand.event.pressure()));
                BlocVote.Result r = electorateVote(game, body.id(), country, assembly, date, options,
                        rng.fork("pol:" + body.id() + ":" + date));
                forWeight = r.tally()[0];
                cast = r.cast();
                for (BlocVote.GroupResult g : r.groups()) {
                    if (g.cast() > 0) {
                        why.add("bloc:" + g.stance().group().id() + " " + fmt(g.ballots()[0]) + "/" + fmt(g.cast())
                                + " for, lean " + Stances.label(g.stance().lean()[0]));
                    }
                }
                if (mine != null) {
                    seatChoice = isTabled ? Delegate.Choice.FOR : Delegate.choice(game, body.id(), date.getYear(), id);
                    if (seatChoice != Delegate.Choice.ABSTAIN) {
                        cast += 1;
                        forWeight += seatChoice == Delegate.Choice.FOR ? 1 : 0;
                        why.add("club:" + mine.getId() + (seatChoice == Delegate.Choice.FOR ? " for " : " against ")
                                + "(your delegate)");
                    }
                }
            }
            for (Voter v : assembly != null ? List.<Voter>of() : voters) {
                Stances.Stance st = stance(v, cand.event.pressure(), c, states, meanInjury, data);
                double support = cand.pressure + st.value() - c.conservatism() * carried
                        + (rng.nextDouble() * 2 - 1) * c.voteBand();
                boolean yes = support >= FOR_LINE;
                if (mine != null && v.club() != null && mine.getId().equals(v.club().getId())) {
                    // W-13: the club's seat votes as its delegate chose (his own motion: for); no answer abstains
                    seatChoice = isTabled ? Delegate.Choice.FOR : Delegate.choice(game, body.id(), date.getYear(), id);
                    if (seatChoice == Delegate.Choice.ABSTAIN) {
                        why.add(v.id() + " abstains (your delegate)");
                        continue;
                    }
                    yes = seatChoice == Delegate.Choice.FOR;
                    why.add(v.id() + (yes ? " for " : " against ") + "(your delegate)");
                    cast += v.weight();
                    if (yes) {
                        forWeight += v.weight();
                    }
                    continue;
                }
                cast += v.weight();
                if (yes) {
                    forWeight += v.weight();
                }
                if (!st.why().isEmpty()) {
                    why.add(v.id() + (yes ? " for " : " against ") + Stances.label(st.value()) + " " + st.why());
                }
            }
            double share = cast <= 0 ? 0 : forWeight / cast;
            boolean passed = share >= body.majority();
            boolean narrowly = Math.abs(share - body.majority()) < c.narrowly();
            if (passed) {
                pass(game, id, cand.inForce, EraSchedule.How.VOTE);
                carried++;
            }
            if (seatChoice != null) {
                Delegate.judge(game, date.getYear(), seatChoice, passed, isTabled);
            }
            motions.add(new Motion(id, passed ? PASSED : FAILED, forWeight, cast, cand.urgent, narrowly,
                    passed ? cand.inForce : null, why));
        }
        log(game, body, date, motions);
        return new Meeting(body.id(), date, motions);
    }

    /**
     * ASM-05: the weighted electorate vote of {@code bodyId} on {@code day}: the electorate's groups (blocs by member
     * clubs, needs, trust and favours toward the chair; the stakeholders who move votes) vote the options with ballots
     * drawn from {@code votes} ({@link BlocVote}). Office elections and bloc-assembly motions both come here.
     */
    public static BlocVote.Result electorateVote(SaveGame game, String bodyId, String country,
            LivingHistoryData.Electorate electorate, LocalDate day, List<BlocVote.Option> options, RandomSource votes) {
        return BlocVote.vote(BlocVote.groups(game, bodyId, country, electorate, day), options, votes);
    }

    /** ASM-05: the forecast of {@link #electorateVote}: each group's stance on the options, no draw. */
    public static List<BlocVote.Stance> electorateForecast(SaveGame game, String bodyId, String country,
            LivingHistoryData.Electorate electorate, LocalDate day, List<BlocVote.Option> options) {
        return BlocVote.stances(BlocVote.groups(game, bodyId, country, electorate, day), options);
    }

    /** GBH-04: whether {@code body} decides {@code e} on {@code date} (the power router, authority as fallback). */
    static boolean isOwner(LivingHistoryData data, Body body, EraProfile.Event e, LocalDate date) {
        Body owner = data.ownerOf(e, date);
        return owner != null ? owner.id().equals(body.id()) : body.id().equals(e.authority());
    }

    /**
     * The pending laws of {@code body} the meeting of {@code date} may treat, inside the bounds. A law whose pressure
     * has not formed a motion is listed only when {@code unformed} (the delegate may table it, W-13). When
     * {@code neutral} is not null, neutral laws are decided at their anchor and added to it, as the meeting does.
     */
    private static List<Candidate> gather(SaveGame game, Body body, LocalDate date, Constants c, EraProfile base,
            boolean unformed, List<Motion> neutral, LivingHistoryData data) {
        Map<String, LocalDate> dates = EraSchedule.dates(game);
        LocalDate start = game.getGameStartDate() == null ? null : game.getGameStartDate().toLocalDate();
        EraProfile scheduled = base.withSchedule(dates, start);
        List<Candidate> candidates = new ArrayList<>();
        for (EraProfile.Event e : base.events()) {
            if (!"V".equals(e.activation()) || !isOwner(data, body, e, date) || !dates.containsKey(e.id())
                    || dates.get(e.id()) != null) {
                continue; // not this body's, or not pending
            }
            if (PenaltyVote.owns(game, e.id())) {
                continue; // VOTE-91: the spring 1891 scene decides the penalty kick in this career
            }
            if (!votable(e)) {
                // D63 Q9: neutral, follows its anchor; decided at the last meeting before it
                if (neutral != null && e.effective().isBefore(date.plusYears(1))) {
                    pass(game, e.id(), e.effective(), EraSchedule.How.HISTORICAL);
                    neutral.add(new Motion(e.id(), ANCHOR, 0, 0, false, false, e.effective()));
                }
                continue;
            }
            LocalDate inForce = commencement(e.effective(), date);
            int k = inForce.getYear() - e.effective().getYear();
            if (k < -c.boundSeasons() || (e.earliest() != null && inForce.isBefore(e.earliest()))
                    || (start != null && !inForce.isAfter(start)) || !requiresInForce(e, scheduled, dates, inForce)) {
                continue;
            }
            if (k >= c.boundSeasons()) {
                candidates.add(new Candidate(e, inForce, true, 1, true));
                continue;
            }
            double bonus = failures(game, e.id()) * c.returnBonus();
            List<Double> levels = levels(game, e.pressure(), bonus);
            double p = levels.isEmpty() ? PressureLedger.NEUTRAL : levels.get(levels.size() - 1);
            if (formed(levels, c)) {
                candidates.add(new Candidate(e, inForce, false, p, p > c.urgent()));
            } else if (unformed) {
                candidates.add(new Candidate(e, inForce, false, p, false));
            }
        }
        return candidates;
    }

    /**
     * W-13: what the meeting of {@code body} on {@code date} would treat, as the delegate's letter lists it: the
     * formed motions first (the order of the vote), then, with {@code unformed}, the other pending laws he may table.
     */
    public static List<AgendaItem> agenda(SaveGame game, Body body, LocalDate date, boolean unformed) {
        return agenda(game, body, date, unformed, data(), EraRules.loadedProfile());
    }

    static List<AgendaItem> agenda(SaveGame game, Body body, LocalDate date, boolean unformed, LivingHistoryData data,
            EraProfile era) {
        Constants c = data.constants();
        List<Candidate> all = gather(game, body, date, c, era, unformed, null, data);
        all.sort(Comparator.comparing((Candidate x) -> !x.forced).thenComparing(x -> !x.urgent)
                .thenComparing(x -> -x.pressure).thenComparing(x -> x.event.id()));
        List<AgendaItem> out = new ArrayList<>();
        for (Candidate x : all) {
            boolean formed = x.forced
                    || formed(levels(game, x.event.pressure(), failures(game, x.event.id()) * c.returnBonus()), c);
            out.add(new AgendaItem(x.event, x.pressure, x.urgent, x.forced, formed));
        }
        return out;
    }

    /** W-13: the newest stored pressure level of an event's word (0..1), the baseline when it has none. */
    static double levelOf(SaveGame game, EraProfile.Event e) {
        if (e.pressure() == null || !PressureLedger.WORDS.contains(e.pressure())) {
            return PressureLedger.NEUTRAL;
        }
        List<Double> l = levels(game, e.pressure(), 0);
        return l.isEmpty() ? PressureLedger.NEUTRAL : l.get(l.size() - 1);
    }

    /** True when a V event can be voted: coded, and its pressure word has a reader. */
    static boolean votable(EraProfile.Event e) {
        return e.coded() && e.pressure() != null && PressureLedger.WORDS.contains(e.pressure());
    }

    /** The first anniversary of {@code anchor} after {@code meeting}. */
    static LocalDate commencement(LocalDate anchor, LocalDate meeting) {
        LocalDate d = anchor.plusYears((long) meeting.getYear() - anchor.getYear());
        return d.isAfter(meeting) ? d : d.plusYears(1);
    }

    /** The motions of {@code eventId} that failed at earlier meetings (each adds the return bonus). */
    static int failures(SaveGame game, String eventId) {
        String needle = eventId + "=" + FAILED;
        int n = 0;
        for (String line : game.getMeetingLog().values()) {
            for (String part : line.split(";")) {
                if (part.trim().startsWith(needle)) {
                    n++;
                }
            }
        }
        return n;
    }

    /** The stored monthly levels of a word as pressure (0..1, scoring as its distance from baseline) plus the bonus. */
    static List<Double> levels(SaveGame game, String word, double bonus) {
        List<Double> out = new ArrayList<>();
        for (int v : PressureLedger.values(game, word)) {
            double level = v / 100.0;
            if (PressureLedger.SCORING.equals(word)) {
                level = PressureLedger.NEUTRAL + Math.abs(level - PressureLedger.NEUTRAL);
            }
            out.add(level + bonus);
        }
        return out;
    }

    /** A motion forms: the last N months at or above formation, or M of the last W. */
    static boolean formed(List<Double> levels, Constants c) {
        int n = levels.size();
        if (n >= c.streakMonths()) {
            boolean run = true;
            for (int i = n - c.streakMonths(); i < n; i++) {
                run &= levels.get(i) >= c.formation();
            }
            if (run) {
                return true;
            }
        }
        int high = 0;
        for (int i = Math.max(0, n - c.streakWindow()); i < n; i++) {
            if (levels.get(i) >= c.formation()) {
                high++;
            }
        }
        return high >= c.streakWindowMonths();
    }

    private static boolean requiresInForce(EraProfile.Event e, EraProfile scheduled, Map<String, LocalDate> dates,
            LocalDate inForce) {
        for (String r : e.requires()) {
            if (dates.containsKey(r) && dates.get(r) == null) {
                return false; // still pending
            }
            for (EraProfile.Event s : scheduled.events()) {
                if (s.id().equals(r) && s.effective().isAfter(inForce)) {
                    return false;
                }
            }
        }
        return true;
    }

    /** A voter's stance on a law driven by {@code word} (W-07: {@link Stances}). */
    static Stances.Stance stance(Voter v, String word, Constants c, Map<Long, Stances.ClubState> states,
            double meanInjury, LivingHistoryData data) {
        return Stances.of(v, word, states, meanInjury, c.ownState(), data);
    }

    /** The members of a body: its listed seats, else its member clubs (by id), else anonymous equal seats. */
    static List<Voter> voters(SaveGame game, Body body, LocalDate date) {
        List<Voter> out = new ArrayList<>();
        for (LivingHistoryData.Member m : body.members()) {
            out.add(new Voter(m.id(), m.weight(), null));
        }
        if (out.isEmpty() && body.memberClubs() != null) {
            for (Club club : memberClubs(game, body.memberClubs(), body.country(), date)) {
                out.add(new Voter("club:" + club.getId(), 1, club));
            }
        }
        if (out.isEmpty()) {
            for (int i = 0; i < Math.max(1, body.seats()); i++) {
                out.add(new Voter("seat:" + i, 1, null));
            }
        }
        return out;
    }

    /** GBH-05: the clubs that sit in {@code body} on {@code date} (its member clubs; empty when it lists seats or has none). */
    public static List<Club> clubsOf(SaveGame game, Body body, LocalDate date) {
        return body.memberClubs() == null || !body.members().isEmpty() ? List.of()
                : memberClubs(game, body.memberClubs(), body.country(), date);
    }

    /** GBH-01: a body with a country only seats the clubs of that country (a club of no country has no seat). */
    private static boolean inCountry(Club c, String country) {
        return country == null || c.getCountry() != null && country.equals(c.getCountry().getDataId());
    }

    private static List<Club> memberClubs(SaveGame game, String prefix, String country, LocalDate date) {
        // POL-04: a body of a state that has ended seats the clubs of its successor (the DFB of west-germany: germany from 3 Oct 1990)
        country = StatesByDate.countryIdOn(country, date, id -> DatabaseLoader.getInstance().getCountryByDataId(id));
        Set<Long> ids = new HashSet<>();
        boolean all = "*".equals(prefix);
        if (!all) {
            for (Competition comp : game.getAllLeagues()) {
                if (comp.getDataId() == null || !comp.getDataId().toLowerCase(Locale.ROOT).startsWith(prefix)) {
                    continue;
                }
                CompetitionEdition latest = null;
                for (CompetitionEdition ed : comp.getEditions()) {
                    if (ed.getStartDate() != null && !ed.getStartDate().toLocalDate().isAfter(date.plusMonths(4))
                            && (latest == null || ed.getStartDate().isAfter(latest.getStartDate()))) {
                        latest = ed;
                    }
                }
                if (latest != null && latest.getParticipantClubsIds() != null) {
                    ids.addAll(latest.getParticipantClubsIds());
                }
            }
        }
        List<Club> out = new ArrayList<>();
        Set<Long> seen = new HashSet<>();
        for (Club c : game.getAllClubs()) {
            if (c != null && c.getId() != null && (all || ids.contains(c.getId())) && inCountry(c, country) && seen.add(c.getId())) {
                out.add(c);
            }
        }
        out.sort(Comparator.comparing(Club::getId));
        return out;
    }

    private static void pass(SaveGame game, String id, LocalDate inForce, EraSchedule.How how) {
        EraSchedule.schedule(game, id, inForce);
        EraSchedule.record(game, id, inForce, how);
    }

    private static void log(SaveGame game, Body body, LocalDate date, List<Motion> motions) {
        if (motions.isEmpty()) {
            return;
        }
        StringBuilder sb = new StringBuilder();
        for (Motion m : motions) {
            sb.append(sb.length() == 0 ? "" : ";").append(m.eventId()).append('=').append(m.outcome());
            if (PASSED.equals(m.outcome()) || FAILED.equals(m.outcome())) {
                sb.append(' ').append(fmt(m.forWeight())).append('/').append(fmt(m.cast()));
                if (m.narrowly()) {
                    sb.append(" narrowly");
                }
            }
            if (m.urgent() && !CUSTOM.equals(m.outcome())) {
                sb.append(" urgent");
            }
        }
        game.getMeetingLog().put(date + " " + body.id(), sb.toString());
        for (Motion m : motions) {
            if (!m.why().isEmpty()) { // W-06's minutes: "<date> <body> why <event>" -> the seats with a stake
                game.getMeetingLog().put(date + " " + body.id() + " why " + m.eventId(), String.join(" | ", m.why()));
            }
        }
    }

    private static String fmt(double w) {
        return w == Math.rint(w) ? String.valueOf((long) w) : String.format(Locale.ROOT, "%.2f", w);
    }

    /** The meeting log lines of {@code game}, oldest first ("{@code yyyy-mm-dd body}" to its motions). */
    public static Map<String, String> log(SaveGame game) {
        return java.util.Collections.unmodifiableMap(game.getMeetingLog());
    }
}
