package com.rndmodgames.futtoboru.engine.era;

import com.rndmodgames.futtoboru.ReviewDump;
import com.rndmodgames.futtoboru.DumpStamp;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData.Body;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData.Office;
import com.rndmodgames.futtoboru.system.newgame.NewCareerBuilder;
import com.rndmodgames.futtoboru.system.newgame.NewCareerChoices;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;

/**
 * REV-POL88 (D89 review): the real Argentina 1967 world in Historical mode; the player climbs club board, club presidency,
 * AFA executive seat, AFA presidency, driving the ASM seams (campaign, lobby, promise, stand, vision quiz, advisor,
 * temptation, clean tool). Writes target/asm-review/asm-review.txt and collects findings. No matches are played.
 */
@ReviewDump
class Pol88ReviewDumpTest extends BaseTest {

    private static final String BODY = "fa";
    private static final String CLUB = "preston-north-end";
    private static final Pattern ENGLISH = Pattern.compile(
            "\\b(television|TV|broadcast|sponsor\\w*|kickbacks?|VAR|m\\$n|pesos?|Libertadores|dollars?|euros?|agent fees?|Premier League|UEFA|FIFA|Champions League|Metropolitano|AFA)\\b");
    private static final Pattern PERSON = Pattern.compile("\\b(Alcock|Kinnaird|Sudell|Lord Kinnaird|Pickford|Crump|Charles Clegge|Wollaston|Marindin)\\b");

    private final StringBuilder out = new StringBuilder();
    private final List<String> findings = new ArrayList<>();
    private final Set<Message> shown = new HashSet<>();

    @AfterAll
    static void finish() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    private void say(String s) {
        out.append(s).append('\n');
    }

    private void find(String s) {
        findings.add(s);
        say("FINDING: " + s);
    }

    private void letter(String stage, Message m) {
        if (m == null || !shown.add(m)) {
            return;
        }
        say("--- [" + stage + "] " + m.getMessageType() + " | " + m.getTitle() + "\n" + m.getPlainTextMessage());
        String all = m.getTitle() + " " + m.getPlainTextMessage();
        if (ENGLISH.matcher(all).find()) {
            find("English-league word in " + m.getMessageType() + ": " + ENGLISH.matcher(all).results().findFirst().get().group());
        }
        if (PERSON.matcher(all).find()) {
            find("a living/real name in " + m.getMessageType());
        }
        String t = m.getPlainTextMessage() == null ? "" : m.getPlainTextMessage();
        if (t.matches("(?s).*\\b[a-z]+_[a-z0-9_]+\\b.*") && t.matches("(?s).*\\b(asm|exec|pres|hist)[0-9a-z]*_[a-z_0-9]+\\b.*")) {
            find("raw language key in " + m.getMessageType());
        }
    }

    private Futtoboru app;

    /** plays the real engine (instant results) to {@code stop}, so the leagues, blocs and rollover exist as in a career */
    private void playTo(SaveGame g, LocalDate stop) {
        var engine = app.getGameEngine();
        int days = 0;
        while (days < 400 && g.getGameDate().toLocalDate().isBefore(stop)) {
            LocalDateTime before = g.getGameDate();
            for (int press = 0; press < 8; press++) {
                for (Message m : g.getAllMessages()) {
                    if (m != null && Boolean.TRUE.equals(m.getIsMandatory()) && !Boolean.TRUE.equals(m.getIsRead())) {
                        m.setIsRead(true);
                        m.setIsMandatory(false);
                    }
                }
                if (engine.getNextGameAction() == com.rndmodgames.futtoboru.engine.FuttoboruGameEngine.MATCH_PREVIEW_ACTION) {
                    engine.playMatchAndContinue();
                } else {
                    engine.continueGame();
                }
                if (g.getGameDate().isAfter(before)) {
                    break;
                }
            }
            days++;
        }
        say("engine played to " + g.getGameDate() + " in " + days + " days");
    }

    private SaveGame start() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
        app = new Futtoboru(1888L);
        app.prepareNewGame(1888L, "1888-89");
        DatabaseLoader db = DatabaseLoader.getInstance();
        Country argentina = db.getCountryByDataId("england");
        Person owner = new Person();
        owner.setName("Test");
        owner.setLastname("Secretary");
        owner.setBirthDate(LocalDateTime.of(1850, 7, 14, 0, 0));
        owner.setCountry(argentina);
        return new NewCareerBuilder(app).start(new NewCareerChoices().season(db.getSeasonByDataId("1888-89")).manager(owner)
                .countries(new ArrayList<>(List.of(argentina))).startingCountry(argentina)
                .profession(db.getProfessionByDataId(Profession.MANAGER)).club(db.getClubByDataId(CLUB))
                .worldMode(WorldMode.HISTORICAL).seed(1888L));
    }

    /** one day of the era hooks, in the engine's order; returns what was sent */
    private List<Message> day(SaveGame g, LocalDate d, RandomSource rng, LivingHistoryData data) {
        List<Message> sent = new ArrayList<>();
        Delegate.daily(g, d, null);
        Committee.daily(g, d, null);
        sent.addAll(ExecSeat.daily(g, d, rng, null, data));
        sent.addAll(OfficeHolders.daily(g, d, rng, null, data));
        sent.addAll(Presidency.daily(g, d, rng, null, data));
        sent.addAll(HistBlock.daily(g, d, rng, null, data));
        sent.addAll(FormatProposal.daily(g, d, rng, null, data));
        ClubBoardElection.day(g, g.getCurrentClub(), d.atStartOfDay(), rng);
        return sent;
    }

    private LocalDate run(SaveGame g, LocalDate from, LocalDate to, RandomSource rng, LivingHistoryData data, String stage) {
        LocalDate d = from;
        for (; !d.isAfter(to); d = d.plusDays(1)) {
            g.setGameDate(d.atTime(4, 0));
            for (Message m : day(g, d, rng, data)) {
                letter(stage, m);
            }
            for (Message m : new ArrayList<>(g.getAllMessages())) {
                letter(stage, m);
            }
        }
        return d;
    }

    @Test
    void theRoadToTheFaChair() throws Exception {
        try {
            road();
        } finally {
            Path p = Path.of("target", "pol88-review");
            Files.createDirectories(p);
            DumpStamp.write(p.resolve("pol88-review.txt"), out);
        }
        // a review dump, not a gate: the findings are in the file (cards POL88-nn in the log)
        assertTrue(Files.exists(Path.of("target", "pol88-review", "pol88-review.txt")));
    }

    private void road() {
        SaveGame g = start();
        LivingHistoryData data = Meetings.data();
        Body body = data.body(BODY);
        Office exec = ExecSeat.officeOf(body);
        Office pres = Presidency.officeOf(body);
        Club club = g.getCurrentClub();
        playTo(g, LocalDate.of(1888, 9, 20));
        LocalDate d = g.getGameDate().toLocalDate();
        say("START " + d + " club " + club.getName() + " standing " + Delegate.standing(g).points() + " bodyOffices "
                + body.offices().stream().map(Office::id).toList());
        RandomSource rng = RandomSource.seeded(1888L);
        Blocs.refreshAll(g, d);
        Needs.refreshAll(g, d);
        for (String bloc : Blocs.kinds("england", d)) {
            say("bloc " + bloc + " members " + Blocs.members(g, "england", bloc, d).size() + " needs " + Needs.of(g, "england", bloc, d));
            if (Blocs.members(g, "england", bloc, d).isEmpty()) {
                say("CARD: bloc '" + bloc + "' empty in 1888 England");
            }
        }
        say("england clubs " + g.getAllClubs().stream().filter(c -> c != null && c.getCountry() != null && "england".equals(c.getCountry().getDataId())).count()
                + " with a league " + g.getAllClubs().stream().filter(c -> c != null && c.getCountry() != null && "england".equals(c.getCountry().getDataId()) && c.getCurrentLeague() != null).count()
                + " preston league " + (club.getCurrentLeague() == null ? null : club.getCurrentLeague().getName() + " L" + club.getCurrentLeague().getLevel()));
        LocalDate sep = LocalDate.of(1888, 9, 1);
        Blocs.refreshAll(g, sep);
        for (String bloc : Blocs.kinds("england", sep)) {
            say("SEPT bloc " + bloc + " members " + Blocs.members(g, "england", bloc, sep).size());
        }
        say("club board elects=" + ClubBoardElection.elects(g, club));
        say("old seats: delegate ceremonial=" + Delegate.ceremonial(g) + " brief=" + Delegate.brief(g, BODY, d.getYear()));
        say("exec: mayHoldWith=" + ExecSeat.mayHoldWith(g, data, body, exec) + " next " + ExecSeat.nextElection(exec, d)
                + " electorate " + (exec == null ? null : exec.electorateOn(d)) + " term " + (exec == null ? null : exec.termOn(d)));
        if (Delegate.standing(g).points() < ExecSeat.BAR) {
            say("standing below the bar " + ExecSeat.BAR + ": " + ExecSeat.mayHoldWith(g, data, body, exec));
            Delegate.adjust(g, ExecSeat.BAR + 20 - Delegate.standing(g).points());
        }
        LocalDate election = ExecSeat.nextElection(exec, d);
        say("election " + election);
        LocalDate lobbyDay = election.minusMonths(3).isBefore(d) ? d.plusDays(1) : election.minusMonths(3);
        g.setGameDate(lobbyDay.atTime(4, 0));
        for (String bloc : new String[] { "big", "small-top", "lower", "regions" }) {
            Lobby.Outcome o = Lobby.take(g, Lobby.Action.MEETING, BODY, bloc, "places", lobbyDay, rng, lobbyDay.atStartOfDay());
            say("meeting " + bloc + " -> " + o.done() + " : " + o.why());
            lobbyDay = lobbyDay.plusDays(3);
            if (o.why() == null || o.why().isBlank()) {
                find("lobby action without a why line");
            }
        }
        Lobby.Outcome pr = Lobby.take(g, Lobby.Action.PROMISE, BODY, "regions", "access", lobbyDay, rng, lobbyDay.atStartOfDay());
        say("promise -> " + pr.done() + " : " + pr.why());
        Lobby.Outcome le = Lobby.take(g, Lobby.Action.LETTER, BODY, "lower", "grants", lobbyDay, rng, lobbyDay.atStartOfDay());
        say("letter -> " + le.done() + " : " + le.why());
        ExecSeat.Stood st = ExecSeat.stand(g, data, body, exec, election.toString(), ExecSeat.defaultFocus(g, data, body, exec, election.toString()));
        say("stand exec: " + st);
        if (!st.ok()) {
            find("cannot stand for the FA executive: " + st.why());
        }
        say("forecast: " + BlocVote.class.getSimpleName());
        d = run(g, lobbyDay, election.plusDays(1), RandomSource.seeded(11L), data, "R3");
        say("seated exec: " + ExecSeat.seated(g, body, exec));
        if (!ExecSeat.seated(g, body, exec)) {
            say("NOTE not elected on seed 11; forced by the seam");
            g.getDelegateBook().put(Committee.officeKey(BODY, exec.id()), String.valueOf(election.getYear()));
        }
        // second year: the one-year cycle, then the presidency
        LocalDate next = ExecSeat.nextElection(exec, election.plusDays(2));
        say("== 1-year cycle: next exec election " + next + " (expected about a year after " + election + ")");
        if (next == null || next.isAfter(election.plusMonths(14))) {
            find("the FA executive does not re-elect on a 1-year cycle: " + next);
        }
        LocalDate pel = Presidency.nextElection(g, data, body, pres, election.plusDays(2), RandomSource.seeded(11L));
        say("presidency next " + pel + " mayStand " + Presidency.mayStand(g, data, body, pres));
        if (pel == null) {
            find("no presidential election date for the FA");
            return;
        }
        for (String bloc : new String[] { "big", "small-top", "lower", "regions" }) {
            BlocVote.setTrust(g, BODY, bloc, 1);
            BlocVote.setFavours(g, BODY, bloc, 1);
        }
        d = run(g, election.plusDays(2), pel.minusDays(20), RandomSource.seeded(12L), data, "R4-pre");
        String focus = ExecSeat.defaultFocus(g, data, body, pres, pel.toString());
        ExecSeat.Stood ps = Presidency.stand(g, data, body, pres, pel.toString(), focus);
        say("stand president: " + ps + " focus " + focus);
        if (!ps.ok()) {
            find("cannot stand for FA president: " + ps.why());
        }
        d = run(g, d, pel.plusDays(1), RandomSource.seeded(12L), data, "R4");
        say("holds chair: " + Presidency.holds(g, body));
        if (!Presidency.holds(g, body)) {
            say("NOTE not elected president on seed 12; forced by the seam");
            PoliticsState.of(g).presidencies().put(BODY + "/president", pel.toString());
        }
        d = run(g, d, d.plusDays(3), RandomSource.seeded(13L), data, "R4-chair");
        say("== vision quiz complete=" + VisionQuiz.complete(g, BODY));
        for (VisionQuiz.Question q : VisionQuiz.questions()) {
            say("Q " + q.id() + ": " + VisionQuiz.text(q) + " | A=" + VisionQuiz.text(q, "a") + " | B=" + VisionQuiz.text(q, "b"));
            String all = VisionQuiz.text(q) + VisionQuiz.text(q, "a") + VisionQuiz.text(q, "b");
            if (ENGLISH.matcher(all).find()) {
                say("CARD: quiz " + q.id() + " not 1888-worded: " + ENGLISH.matcher(all).results().findFirst().get().group());
            }
            VisionQuiz.answer(g, BODY, q.id(), "b");
        }
        say("stated vision: " + VisionQuiz.line(g, data, body, d));
        for (VisionIndicators.Reading r : VisionIndicators.all(g)) {
            say("indicator " + r);
        }
        Advisors.Candidate dear = new Advisors.Candidate("A", "B", 1830, 15, "lawful", "good", Advisors.budget() + 500);
        say("advisor over budget: why=" + Advisors.why(g, Advisors.PLAYER, BODY, "treasurer", dear) + " shortfall="
                + Advisors.shortfall(g, Advisors.PLAYER, BODY, dear));
        for (String portfolio : Advisors.portfolios()) {
            List<Advisors.Candidate> cs = Advisors.candidates(data, body, portfolio, "lawful", "good", d, RandomSource.seeded(5L));
            say("candidates " + portfolio + " " + cs);
            if (!cs.isEmpty()) {
                say("hire " + portfolio + " -> " + Advisors.hire(g, data, body, Advisors.PLAYER, portfolio, cs.get(0), d));
            }
        }
        Advisors.dismiss(g, Advisors.PLAYER, BODY, "treasurer");
        Advisors.hire(g, data, body, Advisors.PLAYER, "treasurer",
                Advisors.candidates(data, body, "treasurer", "chaotic", "selfish", d, RandomSource.seeded(5L)).get(0), d);
        boolean refused = false;
        int offers = 0;
        int cleans = 0;
        int asks = 0;
        LocalDate end = d.plusYears(3);
        for (; !d.isAfter(end); d = d.plusDays(1)) {
            g.setGameDate(d.atTime(4, 0));
            for (Message m : day(g, d, RandomSource.seeded(14L + d.toEpochDay() % 5), data)) {
                letter("OFFICE", m);
                asks += ClubAsks.MSG_ASK.equals(m.getMessageType()) ? 1 : 0;
                if (Exposure.MSG_OFFER.equals(m.getMessageType()) && !Exposure.answered(g, m)) {
                    offers++;
                    Exposure.Offer o = Exposure.offer(g, m);
                    say("TEMPTATION " + o);
                    refused |= Exposure.decline(g, o.key(), d);
                }
                if (CleanTools.MSG_OFFER.equals(m.getMessageType()) && !CleanTools.answered(g, m)) {
                    cleans++;
                    CleanTools.Entry e = CleanTools.offer(g, m);
                    say("CLEAN TOOL " + e + " adopt: " + CleanTools.adopt(g, e.key(), "england", d));
                }
            }
        }
        say("asks " + asks + " offers " + offers + " cleanTools " + cleans + " refused " + refused + " mandate "
                + Mandate.points(g, BODY, Presidency.CAST_PLAYER) + " stars " + Mandate.stars(g, BODY, Presidency.CAST_PLAYER));
        if (offers == 0) {
            say("CARD: no temptation in 3 years of office with a selfish treasurer");
        }
        if (asks == 0) {
            find("no ClubAsks letter in 3 years of office");
        }
        say("minutes: " + FormatProposal.minutes(g));
        say("consequences: " + PoliticsState.read(g).consequences());
        say("AI offices: " + g.getOfficeHolders());
    }
}
