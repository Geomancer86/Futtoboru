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
 * REV-ASM (D89 review): the real Argentina 1967 world in Historical mode; the player climbs club board, club presidency,
 * AFA executive seat, AFA presidency, driving the ASM seams (campaign, lobby, promise, stand, vision quiz, advisor,
 * temptation, clean tool). Writes target/asm-review/asm-review.txt and collects findings. No matches are played.
 */
@ReviewDump
class AsmReviewDumpTest extends BaseTest {

    private static final String BODY = "aafl";
    private static final String CLUB = "boca-juniors";
    private static final Pattern ENGLISH = Pattern.compile(
            "\\b(First Division|Second Division|Football Association|FA Cup|Southern League|Lord|Esq\\b|shilling|guinea|pounds?|county)\\b",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern PERSON = Pattern.compile("\\b(Grondona|Julio|Menotti|Havelange|Blatter|Macri|Per[oó]n)\\b");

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

    private SaveGame start() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
        Futtoboru app = new Futtoboru(1967L);
        app.prepareNewGame(1967L, "1967");
        DatabaseLoader db = DatabaseLoader.getInstance();
        Country argentina = db.getCountryByDataId("argentina");
        Person owner = new Person();
        owner.setName("Test");
        owner.setLastname("Secretario");
        owner.setBirthDate(LocalDateTime.of(1925, 7, 14, 0, 0));
        owner.setCountry(argentina);
        return new NewCareerBuilder(app).start(new NewCareerChoices().season(db.getSeasonByDataId("1967")).manager(owner)
                .countries(new ArrayList<>(List.of(argentina))).startingCountry(argentina)
                .profession(db.getProfessionByDataId(Profession.MANAGER)).club(db.getClubByDataId(CLUB))
                .worldMode(WorldMode.HISTORICAL).seed(1967L));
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
    void theRoadToTheAfaChair() throws Exception {
        try {
            road();
        } finally {
            Path p = Path.of("target", "asm-review");
            Files.createDirectories(p);
            DumpStamp.write(p.resolve("asm-review.txt"), out);
        }
        assertTrue(findings.isEmpty(), findings.toString());
    }

    private void road() {
        SaveGame g = start();
        LivingHistoryData data = Meetings.data();
        Body body = data.body(BODY);
        Office exec = ExecSeat.officeOf(body);
        Office pres = Presidency.officeOf(body);
        Club club = g.getCurrentClub();
        LocalDate d = g.getGameDate().toLocalDate();
        say("START " + d + " club " + club.getName() + " standing " + Delegate.standing(g).points());
        say("body name: " + body.name());
        RandomSource rng = RandomSource.seeded(1967L);
        Blocs.refreshAll(g, d);
        Needs.refreshAll(g, d);
        g.getAllClubs().stream().filter(c -> c != null && c.getCountry() != null && "argentina".equals(c.getCountry().getDataId()))
                .sorted(java.util.Comparator.comparingDouble(c -> -com.rndmodgames.futtoboru.engine.club.ClubStature.points(c)))
                .limit(8).forEach(c -> say("stature " + c.getName() + " pts " + com.rndmodgames.futtoboru.engine.club.ClubStature.points(c)
                        + " level " + (c.getCurrentLeague() == null ? null : c.getCurrentLeague().getLevel())
                        + " cap " + (c.getStadium() == null ? null : c.getStadium().getCapacity()) + " bal " + c.getClubBalance()));
        g.getAllClubs().stream().filter(c -> c != null && ("Boca Juniors".equals(c.getName()) || "River Plate".equals(c.getName())))
                .forEach(c -> say("probe " + c.getName() + " L" + (c.getCurrentLeague() == null ? null : c.getCurrentLeague().getLevel())
                        + " stature " + c.getStature() + " cap " + (c.getStadium() == null ? null : c.getStadium().getCapacity()) + " bal " + c.getClubBalance()));
        say("argentine clubs " + g.getAllClubs().stream().filter(c -> c != null && c.getCountry() != null && "argentina".equals(c.getCountry().getDataId())).count()
                + " with a state " + g.getAllClubs().stream().filter(c -> c != null && c.getCountry() != null && "argentina".equals(c.getCountry().getDataId()) && c.getState() != null).count()
                + " in the world; Talleres: " + g.getAllClubs().stream().filter(c -> c != null && c.getName() != null && c.getName().contains("Talleres")).map(c -> c.getName() + "/L" + (c.getCurrentLeague() == null ? null : c.getCurrentLeague().getLevel()) + "/" + (c.getState() == null ? null : c.getState().getName())).toList());
        for (String bloc : Blocs.kinds("argentina", d)) {
            say("bloc " + bloc + " members " + Blocs.members(g, "argentina", bloc, d).size());
            if (Blocs.members(g, "argentina", bloc, d).isEmpty()) {
                say("CARD ASMR-03: bloc '" + bloc + "' has no clubs in the 1967 Argentina world (no club has a state)");
            }
        }
        if (Delegate.standing(g).points() < ExecSeat.BAR) {
            Delegate.adjust(g, ExecSeat.BAR + 20 - Delegate.standing(g).points());
        }

        // ---- R1: the club board, then the club presidency
        say("== R1 club board: elects=" + ClubBoardElection.elects(g, club) + " next=" + ClubBoardElection.next(g, club));
        if (!ClubBoardElection.elects(g, club)) {
            find("Boca 1967 does not elect its board (ComisionElections.votes false)");
        } else {
            String bodyId = ClubBoardElection.bodyId(club);
            for (String bloc : ClubBoardElection.BLOCS.keySet()) {
                say("club bloc " + bloc + " trust words: " + BlocVote.trustWords(BlocVote.trust(g, bodyId, bloc)));
            }
            for (int round = 0; round < 2; round++) {
                for (String bloc : ClubBoardElection.BLOCS.keySet()) {
                    BlocVote.setTrust(g, bodyId, bloc, 1);
                    BlocVote.setFavours(g, bodyId, bloc, 1);
                }
                say("forecast: " + ClubBoardElection.forecast(g, club, d, rng));
                if (!ClubBoardElection.stand(g, "prices")) {
                    find("cannot stand for " + ClubBoardElection.next(g, club));
                }
                ClubBoardElection.hold(g, club, d.plusYears(round).atStartOfDay(), RandomSource.seeded(7L + round));
                say("held: " + ClubBoardElection.held(g, club));
            }
            for (Message m : g.getAllMessages()) {
                letter("R1", m);
            }
            if (!ClubBoardElection.PRESIDENT.equals(ClubBoardElection.held(g, club))) {
                find("campaigned player did not reach club president: " + ClubBoardElection.held(g, club));
            }
        }

        // ---- R3: lobby a bloc, promise, stand for the executive
        LocalDate election = LocalDate.of(1969, 1, 1);
        say("== R3 executive; election day " + ExecSeat.electionDay(exec, election) + " next " + ExecSeat.nextElection(exec, d));
        LocalDate lobbyDay = election.minusMonths(3);
        g.setGameDate(lobbyDay.atTime(4, 0));
        for (String bloc : new String[] { "big", "small-top", "lower", "regions" }) {
            say("bloc " + bloc + " needs: " + Needs.of(g, "argentina", bloc, lobbyDay));
            Lobby.Outcome o = Lobby.take(g, Lobby.Action.MEETING, BODY, bloc, "places", lobbyDay, rng, lobbyDay.atStartOfDay());
            say("meeting " + bloc + " -> " + o.done() + " : " + o.why());
            lobbyDay = lobbyDay.plusDays(8);
            if (o.why() == null || o.why().isBlank()) {
                find("lobby action without a why line");
            }
        }
        Lobby.Outcome pr = Lobby.take(g, Lobby.Action.PROMISE, BODY, "regions", "access", lobbyDay, rng, lobbyDay.atStartOfDay());
        say("promise -> " + pr.done() + " : " + pr.why());
        Lobby.Outcome le = Lobby.take(g, Lobby.Action.LETTER, BODY, "lower", "grants", lobbyDay, rng, lobbyDay.atStartOfDay());
        say("letter -> " + le.done() + " : " + le.why());
        for (String bloc : new String[] { "big", "small-top", "lower", "regions" }) {
            BlocVote.setTrust(g, BODY, bloc, 1);
            BlocVote.setFavours(g, BODY, bloc, 1);
        }
        Delegate.adjust(g, 30);
        String why = ExecSeat.mayHoldWith(g, data, body, exec);
        say("mayHoldWith (club president + exec): " + why);
        if (why != null) {
            find("club president barred from the AFA executive although data lists club:president: " + why);
        }
        ExecSeat.Stood st = ExecSeat.stand(g, data, body, exec, election.toString(), "places");
        say("stand exec: " + st);
        if (!st.ok()) {
            find("cannot stand for exec: " + st.why());
        }
        d = run(g, d.plusDays(1), election.plusDays(1), RandomSource.seeded(11L), data, "R3");
        say("seated exec: " + ExecSeat.seated(g, body, exec));
        if (!ExecSeat.seated(g, body, exec)) {
            // retry other seeds is not fair; record the vote and force the seat via the seam to continue the climb
            find("campaigned, well-trusted player not elected to the executive on seed 11");
            g.getDelegateBook().put(Committee.officeKey(BODY, exec.id()), "1969");
        }

        // ---- R4: presidency
        LocalDate pel = Presidency.nextElection(g, data, body, pres, election.plusDays(2), RandomSource.seeded(11L));
        say("== R4 presidency; next election " + pel + " mayStand " + Presidency.mayStand(g, data, body, pres));
        if (pel == null) {
            find("no presidential election date for AFA after 1969 (the first club vote is due 15 Jan 1973, POL67-02)");
            return;
        }
        for (String bloc : new String[] { "big", "small-top", "lower", "regions" }) {
            BlocVote.setTrust(g, BODY, bloc, 1);
            BlocVote.setFavours(g, BODY, bloc, 1);
        }
        say("CARD ASMR-02: mayStand says '" + Presidency.mayStand(g, data, body, pres) + "' and no screen lets him resign the club office; the test resigns by the seam");
        g.getBlocs().remove("clubboard/office/" + ClubBoardElection.bodyId(club));
        d = run(g, election.plusDays(2), pel.minusDays(20), RandomSource.seeded(12L), data, "R4-pre");
        String focus = ExecSeat.defaultFocus(g, data, body, pres, pel.toString());
        ExecSeat.Stood ps = Presidency.stand(g, data, body, pres, pel.toString(), focus);
        say("stand president: " + ps + " focus " + focus);
        if (!ps.ok()) {
            find("cannot stand for president: " + ps.why());
        }
        d = run(g, d, pel.plusDays(1), RandomSource.seeded(12L), data, "R4");
        say("holds chair: " + Presidency.holds(g, body));
        if (!Presidency.holds(g, body)) {
            say("NOTE not elected president on seed 12 (a seeded vote); forced by the seam to review the chair");
            PoliticsState.of(g).presidencies().put(BODY + "/president", pel.toString());
        }

        // ---- office: vision quiz, advisors, temptation, clean tools, hist block
        d = run(g, d, d.plusDays(3), RandomSource.seeded(13L), data, "R4-chair");
        say("== vision quiz complete=" + VisionQuiz.complete(g, BODY));
        for (VisionQuiz.Question q : VisionQuiz.questions()) {
            say("Q " + q.id() + ": " + VisionQuiz.text(q) + " | A=" + VisionQuiz.text(q, "a") + " leans " + VisionQuiz.leans(q, "a")
                    + " | B=" + VisionQuiz.text(q, "b") + " leans " + VisionQuiz.leans(q, "b"));
            VisionQuiz.answer(g, BODY, q.id(), "b");
        }
        say("stated vision: " + VisionQuiz.line(g, data, body, d));
        for (VisionIndicators.Reading r : VisionIndicators.all(g)) {
            say("indicator " + r);
        }
        for (String portfolio : Advisors.portfolios()) {
            List<Advisors.Candidate> cs = Advisors.candidates(data, body, portfolio, "lawful", "good", d, RandomSource.seeded(5L));
            String res = Advisors.hire(g, data, body, Advisors.PLAYER, portfolio, cs.get(0), d);
            say("hire " + portfolio + " " + cs.get(0) + " -> " + res);
        }
        // a selfish treasurer to bring a temptation, then refuse it
        Advisors.dismiss(g, Advisors.PLAYER, BODY, "treasurer");
        Advisors.hire(g, data, body, Advisors.PLAYER, "treasurer",
                Advisors.candidates(data, body, "treasurer", "chaotic", "selfish", d, RandomSource.seeded(5L)).get(0), d);
        boolean refused = false;
        LocalDate end = d.plusYears(3);
        for (; !d.isAfter(end); d = d.plusDays(1)) {
            g.setGameDate(d.atTime(4, 0));
            for (Message m : day(g, d, RandomSource.seeded(14L + d.toEpochDay() % 5), data)) {
                letter("OFFICE", m);
                if (Exposure.MSG_OFFER.equals(m.getMessageType()) && !Exposure.answered(g, m)) {
                    Exposure.Offer o = Exposure.offer(g, m);
                    say("TEMPTATION " + o);
                    refused |= Exposure.decline(g, o.key(), d);
                }
                if (CleanTools.MSG_OFFER.equals(m.getMessageType()) && !CleanTools.answered(g, m)) {
                    CleanTools.Entry e = CleanTools.offer(g, m);
                    say("CLEAN TOOL " + e + " adopt: " + CleanTools.adopt(g, e.key(), "argentina", d));
                }
            }
        }
        say("refused a temptation: " + refused + "; mandate " + Mandate.points(g, BODY, Presidency.CAST_PLAYER) + " stars "
                + Mandate.stars(g, BODY, Presidency.CAST_PLAYER));
        say("minutes: " + FormatProposal.minutes(g));
        if (FormatProposal.minutes(g).keySet().stream().anyMatch(k -> !k.startsWith("block/"))) {
            find("an AI president tabled a format over the sourced sizes in Historical: " + FormatProposal.minutes(g).keySet());
        }
        say("hist block minutes: " + PoliticsState.read(g).proposals());
        if (PoliticsState.read(g).proposals().isEmpty()) {
            find("president of the AFA met no HIST_BLOCK vote in 3 years of office (1971-73 sourced size changes)");
        }
        say("consequences: " + PoliticsState.read(g).consequences());
        say("AI presidents/offices: " + g.getOfficeHolders());
    }
}
