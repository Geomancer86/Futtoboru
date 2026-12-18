package com.rndmodgames.futtoboru.engine.era;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData.Body;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData.Electorate;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData.Office;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData.Term;
import com.rndmodgames.futtoboru.system.generators.NameGenerator;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;
import com.rndmodgames.futtoboru.tables.authority.AuthorityOverview;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * ASM-02 (D89, AUTHORITY_POLITICS 10): every single-seat office of a body that has dated {@code terms} has a holder on
 * each day, a real {@link Person} in the save's people (id, name, birth date, the body's country). The holder is the
 * sourced historical figure where the office's {@code holders} rows name one (older eras only; a row's {@code person}
 * is his data person), else a generated man (a name from the body's country pool, seeded stream
 * {@code cand:<body>:<office>:<date>:<n>}); from the office's {@code generatedHolderFrom} every holder is generated
 * (Q5, no living person is named). A term runs for the office's {@code years} from its start; when it ends the office's
 * dated {@code electorate} votes (AI only in this card): each voter group casts {@link #BALLOTS} ballots by a
 * placeholder preference (D30), half for the incumbent and the rest for two generated challengers, weighted by the
 * group's weight, drawn from the seeded stream {@code pol:<body>:<office>:<date>}. The result is a news line and the
 * holder changes (only the winner becomes a Person). A sourced holder whose row covers the next term carries on without
 * a vote (D17). An office with no electorate keeps its holder. The office state (since, term end) is the saved string
 * {@code personId|name|since|termEnd|G or H}; the older {@code name|since|termEnd|G} form migrates on first read.
 */
public final class OfficeHolders {

    public static final String MSG_ELECTION = "OFFICE_ELECTION";
    /** Placeholder ballots per voter group (D30). */
    static final int BALLOTS = 10;
    private static final int CHALLENGERS = 2;
    private static final int MAX_CATCH_UP = 40;
    /** ASM-05: the saved last vote of an office, {@code vote/<body>/<office>} in the blocs map */
    static final String VOTE = "vote/";

    /** A holder as saved: his Person's id, his name for display and the office state. */
    public record Holder(Long personId, String name, LocalDate since, LocalDate termEnd, boolean generated) {

        String encode() {
            return personId + "|" + name + "|" + since + "|" + termEnd + "|" + (generated ? "G" : "H");
        }

        /** The saved string, or null; the older {@code name|since|termEnd|G} form gets a Person made from the name. */
        static Holder decode(SaveGame game, String s) {
            String[] p = s == null ? new String[0] : s.split("\\|");
            if (p.length == 5) {
                return new Holder(Long.valueOf(p[0]), p[1], LocalDate.parse(p[2]), LocalDate.parse(p[3]), "G".equals(p[4]));
            }
            if (p.length == 4) {
                LocalDate since = LocalDate.parse(p[1]);
                int sp = p[0].lastIndexOf(' ');
                Person person = makePerson(game, sp < 0 ? p[0] : p[0].substring(0, sp), sp < 0 ? "" : p[0].substring(sp + 1),
                        since.getYear() - 55, null);
                return new Holder(person.getId(), p[0], since, LocalDate.parse(p[2]), "G".equals(p[3]));
            }
            return null;
        }

        /** @return the holder's Person in the save (null if the save lost him) */
        public Person person(SaveGame game) {
            if (game != null && personId != null) {
                for (Person x : game.getAllPersons()) {
                    if (x != null && personId.equals(x.getId())) {
                        return x;
                    }
                }
            }
            return null;
        }
    }

    /** A man standing in an election: an existing Person (the incumbent) or a name only until he wins; ASM-10: or the player. */
    private record Candidate(Holder incumbent, String first, String last, int birthYear, boolean player) {

        Candidate(Holder incumbent, String first, String last, int birthYear) {
            this(incumbent, first, last, birthYear, false);
        }

        String name() {
            return incumbent != null ? incumbent.name() : (first + " " + last).trim();
        }
    }

    private OfficeHolders() {
    }

    static String key(Body body, Office office) {
        return body.id() + "/" + office.id();
    }

    /** The daily hook: advances every office to {@code today} and sends the election news. Returns what was sent. */
    public static List<Message> daily(SaveGame game, LocalDate today, RandomSource rng, MessageManager messages) {
        return daily(game, today, rng, messages, Meetings.data());
    }

    static List<Message> daily(SaveGame game, LocalDate today, RandomSource rng, MessageManager messages,
            LivingHistoryData data) {
        List<Message> sent = new ArrayList<>();
        if (game == null || today == null || data == null || rng == null
                || WorldOptions.worldMode(game) == WorldMode.SANDBOX) {
            return sent;
        }
        String playerCountry = game.getCurrentClub() != null && game.getCurrentClub().getCountry() != null
                ? game.getCurrentClub().getCountry().getDataId() : null;
        for (Body body : data.bodies()) {
            if (!body.alive(today)) {
                continue;
            }
            for (Office office : body.offices()) {
                List<Message> news = new ArrayList<>();
                advance(game, data, body, office, today, rng, news);
                if (game.getCurrentClub() != null
                        && AuthorityOverview.officesInCountry(data, playerCountry, body.id(), today)) {
                    sent.addAll(news);
                }
            }
            List<Message> broken = Promises.settle(game, body.id(), today, rng); // ASM-07: due promises kept or broken
            if (game.getCurrentClub() != null && AuthorityOverview.officesInCountry(data, playerCountry, body.id(), today)) {
                sent.addAll(broken);
            }
        }
        if (messages != null) {
            for (Message m : sent) {
                messages.deliverMessage(m);
            }
        }
        return sent;
    }

    /** The holder of an office on {@code day} (ensured and brought up to the day, no news), or null for an office with no terms. */
    public static Holder holderOf(SaveGame game, LivingHistoryData data, Body body, Office office, LocalDate day,
            RandomSource rng) {
        if (game == null || data == null || body == null || office == null || day == null || rng == null) {
            return null;
        }
        return advance(game, data, body, office, day, rng, new ArrayList<>());
    }

    private static Holder advance(SaveGame game, LivingHistoryData data, Body body, Office office, LocalDate today,
            RandomSource rng, List<Message> news) {
        Term term = office.termOn(today);
        String key = key(body, office);
        Holder h = Holder.decode(game, game.getOfficeHolders().get(key));
        if (h == null) {
            if (term == null || term.from() == null || term.years() <= 0 || office.seats() > 1) {
                return null;
            }
            LocalDate start = termStart(term, today);
            LocalDate end = start.plusYears(term.years());
            LivingHistoryData.Holder sourced = office.holderOn(start);
            h = sourced != null ? sourcedHolder(game, sourced, start, rowEnd(sourced, end))
                    : crown(game, data, body, generated(data, body, office, start, 0, rng), start, end);
        }
        for (int i = 0; i < MAX_CATCH_UP && !today.isBefore(h.termEnd()); i++) {
            h = elect(game, data, body, office, h, rng, news);
        }
        LivingHistoryData.Holder row = office.holderOn(today);
        if (row != null && (h.generated() || !row.name().equals(h.name()))) { // POL67-02: a sourced man takes over on his row's day
            h = sourcedHolder(game, row, row.from() != null && row.from().isAfter(h.since()) ? row.from() : today,
                    row.until() != null ? row.until() : h.termEnd());
        }
        game.getOfficeHolders().put(key, h.encode());
        return h;
    }

    /**
     * ASM-23: a generated man takes the office on {@code today} for a full term, whoever sat in it (a board removed by
     * the world body's committee). Returns him, or null when the office has no term to give.
     */
    static Holder replace(SaveGame game, LivingHistoryData data, Body body, Office office, LocalDate today,
            RandomSource rng) {
        Term term = office.termOn(today);
        if (game == null || term == null || term.years() <= 0 || office.seats() > 1) {
            return null;
        }
        Holder h = crown(game, data, body, generated(data, body, office, today, 9, rng), today,
                today.plusYears(term.years()));
        game.getOfficeHolders().put(key(body, office), h.encode());
        return h;
    }

    /** The start of the term of {@code term} that holds on {@code day} (terms repeat every {@code years} from the row's start). */
    static LocalDate termStart(Term term, LocalDate day) {
        LocalDate start = term.from();
        while (!start.plusYears(term.years()).isAfter(day)) {
            start = start.plusYears(term.years());
        }
        return start;
    }

    /** POL67-02: a sourced man's term ends with his row (an appointed head left mid-term), else at the term's end */
    static LocalDate rowEnd(LivingHistoryData.Holder row, LocalDate end) {
        return row.until() != null && row.until().isBefore(end) ? row.until() : end;
    }

    /** A sourced row's man: his data person when the row names one the data has, else a Person made from the name. */
    private static Holder sourcedHolder(SaveGame game, LivingHistoryData.Holder row, LocalDate start, LocalDate end) {
        Person person = null;
        if (row.person() != null) {
            person = DatabaseLoader.getInstance().getPersonByDataId(row.person());
            if (person != null) {
                game.assignId(person);
                boolean known = false;
                for (Person x : game.getAllPersons()) {
                    known |= x == person || person.getId().equals(x.getId());
                }
                if (!known) {
                    game.getAllPersons().add(person);
                }
            }
        }
        if (person == null) {
            int sp = row.name().lastIndexOf(' ');
            person = makePerson(game, sp < 0 ? row.name() : row.name().substring(0, sp),
                    sp < 0 ? "" : row.name().substring(sp + 1), start.getYear() - 55, null);
        }
        return new Holder(person.getId(), row.name(), start, end, false);
    }

    private static Candidate generated(LivingHistoryData data, Body body, Office office, LocalDate day, int slot,
            RandomSource rng) {
        RandomSource r = rng.fork("cand:" + body.id() + ":" + office.id() + ":" + day + ":" + slot);
        String[] n = NameGenerator.generateName(countryOf(data, body, day), day.getYear() - 55, r);
        return new Candidate(null, n[0], n[1], day.getYear() - 42 - r.nextInt(20));
    }

    static Country countryOf(LivingHistoryData data, Body body, LocalDate day) {
        String id = AuthorityOverview.countryOf(data, body, day, c -> DatabaseLoader.getInstance().getCountryByDataId(c));
        return id == null ? null : DatabaseLoader.getInstance().getCountryByDataId(id);
    }

    /** The winner becomes a Person in the save (name, birth date, the body's country) holding the office from {@code start}. */
    private static Holder crown(SaveGame game, LivingHistoryData data, Body body, Candidate c, LocalDate start,
            LocalDate end) {
        if (c.incumbent() != null) {
            return new Holder(c.incumbent().personId(), c.incumbent().name(), start, end, c.incumbent().generated());
        }
        if (c.player() && game.getOwner() != null) { // ASM-10: the player takes the chair as himself
            game.assignId(game.getOwner());
            return new Holder(game.getOwner().getId(), c.name(), start, end, true);
        }
        Person p = makePerson(game, c.first(), c.last(), c.birthYear(), countryOf(data, body, start));
        return new Holder(p.getId(), c.name(), start, end, true);
    }

    static Person makePerson(SaveGame game, String first, String last, int birthYear, Country country) {
        Person p = new Person();
        p.setName(first);
        p.setLastname(last);
        p.setBirthDate(LocalDate.of(birthYear, 7, 1).atStartOfDay()); // SEASON-WINDOW-OK: a birth date, not a season
        p.setCountry(country);
        game.assignId(p);
        game.getAllPersons().add(p);
        return p;
    }

    /** One election at the end of {@code h}'s term. */
    private static Holder elect(SaveGame game, LivingHistoryData data, Body body, Office office, Holder h,
            RandomSource rng, List<Message> news) {
        LocalDate day = h.termEnd();
        Term term = office.termOn(day);
        if (term == null || term.from() == null || term.years() <= 0) { // the dated terms ended: he stays
            return new Holder(h.personId(), h.name(), h.since(), LocalDate.MAX.minusYears(1), h.generated());
        }
        LocalDate end = day.plusYears(term.years());
        LivingHistoryData.Holder sourced = office.holderOn(day);
        if (sourced != null) { // a sourced holder's row covers the new term: no vote (D17)
            if (!h.generated() && sourced.name().equals(h.name())) {
                return new Holder(h.personId(), h.name(), day, rowEnd(sourced, end), false);
            }
            return sourcedHolder(game, sourced, day, rowEnd(sourced, end));
        }
        Electorate electorate = office.electorateOn(day);
        if (electorate == null || electorate.voters().isEmpty()) {
            return new Holder(h.personId(), h.name(), day, end, h.generated());
        }
        List<Candidate> candidates = race(game, data, body, office, h, day, rng);
        RandomSource votes = rng.fork("pol:" + body.id() + ":" + office.id() + ":" + day);
        String country = AuthorityOverview.countryOf(data, body, day, c -> DatabaseLoader.getInstance().getCountryByDataId(c));
        if (candidates.get(0).incumbent() != null && !candidates.get(0).player()) { // ASM-14: the AI chair's term, judged against his vision
            Mandate.aiTerm(game, body.id(), candidates.get(0).name(), day, term.years(), rng);
        }
        List<BlocVote.Option> options = options(game, body, office, candidates, rng, day);
        // ASM-05: the electorate votes through the meetings' weighted electorate vote (blocs: needs + trust + favours)
        if (candidates.get(0).incumbent() != null && !candidates.get(0).player()) { // ASM-06: the sitting chair lobbies the groups by the player's table (D31)
            List<String> groups = new ArrayList<>();
            for (BlocVote.Group g : BlocVote.groups(game, body.id(), country, electorate, day)) {
                groups.add(g.id());
            }
            Lobby.seekReelection(game, body.id(), groups, day, rng);
        }
        BlocVote.Result result = Meetings.electorateVote(game, body.id(), country, electorate, day, options, votes);
        int win = result.winner();
        game.getBlocs().put(VOTE + key(body, office), BlocVote.encode(day, result, options));
        if (win != 0 || candidates.get(0).incumbent() == null) {
            BlocVote.newChair(game, body.id());
        }
        Candidate winner = candidates.get(win);
        Mandate.endTerm(game, body.id()); // ASM-14: a new term, a fresh mandate
        news.add(newsLine(body, office, day, winner.name(), h.name(), winner.name().equals(h.name()), term.years()));
        Holder next = crown(game, data, body, winner, day, end);
        int mine = -1;
        for (int i = 0; i < candidates.size(); i++) {
            mine = candidates.get(i).player() ? i : mine;
        }
        if (mine >= 0) { // ASM-10: the player stood or sat: the chair is his or not, with the why per group
            news.add(Presidency.afterElection(game, data, body, office, day, winner.player(),
                    candidates.get(mine).incumbent() != null,
                    new BlocVote.Result(result.groups(), result.tally(), mine), options));
        }
        return next;
    }

    /** ASM-10: the candidates with the player among them when he sits (the incumbent) or stood for this election */
    private static List<Candidate> race(SaveGame game, LivingHistoryData data, Body body, Office office, Holder h,
            LocalDate day, RandomSource rng) {
        boolean sits = Presidency.holds(game, body.id(), office.id());
        List<Candidate> candidates;
        if (sits) {
            candidates = new ArrayList<>();
            candidates.add(new Candidate(h, null, null, 0, true));
            for (int i = 1; i <= CHALLENGERS; i++) {
                candidates.add(generated(data, body, office, day, i, rng));
            }
        } else {
            candidates = candidates(data, body, office, h, day, rng);
            if (Presidency.standing(game, body.id(), office.id(), day.toString())
                    && Presidency.mayStand(game, data, body, office) == null && game.getOwner() != null) {
                candidates.add(new Candidate(null, game.getOwner().getName(), game.getOwner().getLastname(), 0, true));
            }
        }
        return candidates;
    }

    /** the men standing at the end of {@code h}'s term: the incumbent (or a generated man for a sourced one) and two challengers */
    private static List<Candidate> candidates(LivingHistoryData data, Body body, Office office, Holder h, LocalDate day,
            RandomSource rng) {
        List<Candidate> candidates = new ArrayList<>();
        // a sourced man whose row ended does not stand again (history says he left): a generated man takes his place
        candidates.add(h.generated() ? new Candidate(h, null, null, 0) : generated(data, body, office, day, 0, rng));
        for (int i = 1; i <= CHALLENGERS; i++) {
            candidates.add(generated(data, body, office, day, i, rng));
        }
        return candidates;
    }

    /** each candidate as an option of the vote: his name, his generated stance as the offer, chair or newcomer */
    private static List<BlocVote.Option> options(List<Candidate> candidates, RandomSource rng, LocalDate day) {
        return options(null, null, null, candidates, rng, day);
    }

    /** ASM-10: as above; the player's option is his platform ({@link Presidency#option}) */
    private static List<BlocVote.Option> options(SaveGame game, Body body, Office office, List<Candidate> candidates,
            RandomSource rng, LocalDate day) {
        List<BlocVote.Option> out = new ArrayList<>();
        for (Candidate c : candidates) {
            if (c.player()) {
                out.add(Presidency.option(game, body.id(), office.id(), day, c.name()));
                continue;
            }
            java.util.Map<String, Double> offer = BlocVote.offerOf(Needs.stance(rng, c.name(), day));
            if (game != null && body != null && c.incumbent() != null) { // ASM-14: a mandate lifts or lowers the sitting chair's offer (D31)
                offer = Mandate.lift(offer, Mandate.factor(game, body.id(), c.name()));
            }
            out.add(new BlocVote.Option(c.name(), c.name(), offer,
                    c.incumbent() != null ? BlocVote.Backer.CHAIR : BlocVote.Backer.NEWCOMER));
        }
        return out;
    }

    /** ASM-05: the next election of an office as the page forecasts it: its day, the candidates and each group's stance. */
    public record Forecast(LocalDate day, List<BlocVote.Option> options, List<BlocVote.Stance> stances) {
    }

    /**
     * ASM-05: the forecast of the next election of an office (no draw, nothing saved but the holder brought to the
     * day), or null when no vote is due: no dated term or electorate on the day his term ends, or a sourced holder
     * covers the next term (D17).
     */
    public static Forecast forecast(SaveGame game, LivingHistoryData data, Body body, Office office, LocalDate today,
            RandomSource rng) {
        Holder h = holderOf(game, data, body, office, today, rng);
        if (h == null) {
            return null;
        }
        LocalDate day = h.termEnd();
        Term term = office.termOn(day);
        Electorate electorate = office.electorateOn(day);
        if (term == null || term.from() == null || term.years() <= 0 || office.holderOn(day) != null
                || electorate == null || electorate.voters().isEmpty()) {
            return null;
        }
        List<BlocVote.Option> options = options(game, body, office, race(game, data, body, office, h, day, rng), rng, day);
        String country = AuthorityOverview.countryOf(data, body, day, c -> DatabaseLoader.getInstance().getCountryByDataId(c));
        return new Forecast(day, options, Meetings.electorateForecast(game, body.id(), country, electorate, today, options));
    }

    /** ASM-05: the last election of an office as saved (each group's ballots and why), or null */
    public static BlocVote.Saved lastVote(SaveGame game, Body body, Office office) {
        return game == null ? null : BlocVote.decode(game.getBlocs().get(VOTE + key(body, office)));
    }

    /**
     * ASM-03: the weighted tally of an electorate's voter groups, each casting {@link #BALLOTS} ballots by the
     * placeholder preference; a voter group of kind {@code bloc} weighs by {@code size} (its member clubs), every
     * other group by 1. The draw order is the voters' order, so a seed gives the same tally.
     */
    static double[] tally(Electorate electorate, int candidates, RandomSource votes,
            java.util.function.ToDoubleFunction<LivingHistoryData.Voter> size) {
        return tally(electorate, candidates, votes, size, null, null);
    }

    /**
     * ASM-04: as {@link #tally(Electorate, int, RandomSource, java.util.function.ToDoubleFunction)}, but a voter group
     * with known needs ({@code needsOf} gives a non-empty vector) splits its ballots by how well each candidate's
     * stance answers them ({@link Needs#shares}); a group without needs keeps the placeholder preference.
     */
    static double[] tally(Electorate electorate, int candidates, RandomSource votes,
            java.util.function.ToDoubleFunction<LivingHistoryData.Voter> size,
            java.util.function.Function<LivingHistoryData.Voter, java.util.Map<String, Double>> needsOf,
            List<java.util.Map<String, Double>> stances) {
        double[] tally = new double[candidates];
        for (LivingHistoryData.Voter v : electorate.voters()) {
            double scale = size.applyAsDouble(v);
            java.util.Map<String, Double> needs = needsOf == null ? null : needsOf.apply(v);
            double[] share = needs == null || needs.isEmpty() ? null : Needs.shares(needs, stances);
            for (int b = 0; b < BALLOTS; b++) {
                int pick;
                if (share == null) {
                    pick = votes.nextDouble() < 0.5 ? 0 : 1 + votes.nextInt(candidates - 1);
                } else {
                    double r = votes.nextDouble();
                    pick = candidates - 1;
                    for (int i = 0; i < candidates; i++) {
                        r -= share[i];
                        if (r < 0) {
                            pick = i;
                            break;
                        }
                    }
                }
                tally[pick] += v.weight() * scale;
            }
        }
        return tally;
    }

    static Message newsLine(Body body, Office office, LocalDate day, String winner, String old, boolean kept,
            int years) {
        String post = word("gbh_office_", office.id());
        Message m = new Message();
        m.setCategory(MessageCategory.AUTHORITY);
        m.setMessageType(MSG_ELECTION);
        m.setSender(body.id());
        m.setPriority(MessagePriority.NORMAL);
        m.setTitle(LanguageModLoader.format("asm_election_title", Bodies.nameOf(body, day), post));
        String key = (kept ? "asm_election_kept" : "asm_election_new") + (years == 1 ? "_one" : "");
        m.setPlainTextMessage(LanguageModLoader.format(key, winner, post, Bodies.nameOf(body, day), years, old));
        m.setMessageTime(day.atStartOfDay());
        m.setActionData(body.id() + "|" + day);
        m.setIsRead(false);
        m.setIsDeleted(false);
        return m;
    }

    /** FIX-POL88 (POL88-05): the word of a need dimension as the era words it (a dated {@code needword} row), else the default */
    public static String needWord(String dim, java.time.LocalDate day) {
        String key = Blocs.needWordKey(dim, day);
        return key != null && !LanguageModLoader.getValue(key).equals(key) ? LanguageModLoader.getValue(key) : word("asm_need_", dim);
    }

    /** the bundle word for {@code prefix + id}, else the id (data the bundle does not know yet) */
    public static String word(String prefix, String id) {
        String v = LanguageModLoader.getValue(prefix + id);
        return v.equals(prefix + id) ? id.replace('-', ' ') : v;
    }
}
