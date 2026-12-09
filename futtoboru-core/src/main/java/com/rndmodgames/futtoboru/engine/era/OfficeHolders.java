package com.rndmodgames.futtoboru.engine.era;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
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
 * each day. The holder is the sourced historical figure where the office's {@code holders} rows name one (older eras
 * only), else a generated man (a name from the body's country pool, seeded stream
 * {@code cand:<body>:<office>:<date>:<n>}); from the office's {@code generatedHolderFrom} every holder is generated
 * (Q5, no living person is named). A term runs for the office's {@code years} from its start; when it ends the office's
 * dated {@code electorate} votes (AI only in this card): each voter group casts {@link #BALLOTS} ballots by a
 * placeholder preference (D30), half for the incumbent and the rest for two generated challengers, weighted by the
 * group's weight, drawn from the seeded stream {@code pol:<body>:<office>:<date>}. The result is a news line and the
 * holder changes. A sourced holder whose row covers the next term carries on without a vote (D17). An office with no
 * electorate keeps its holder.
 */
public final class OfficeHolders {

    public static final String MSG_ELECTION = "OFFICE_ELECTION";
    /** Placeholder ballots per voter group (D30). */
    static final int BALLOTS = 10;
    private static final int CHALLENGERS = 2;
    private static final int MAX_CATCH_UP = 40;

    /** A holder as saved. */
    public record Holder(String name, LocalDate since, LocalDate termEnd, boolean generated) {

        String encode() {
            return name + "|" + since + "|" + termEnd + "|" + (generated ? "G" : "H");
        }

        static Holder decode(String s) {
            String[] p = s == null ? new String[0] : s.split("\\|");
            if (p.length != 4) {
                return null;
            }
            return new Holder(p[0], LocalDate.parse(p[1]), LocalDate.parse(p[2]), "G".equals(p[3]));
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
        Holder h = Holder.decode(game.getOfficeHolders().get(key));
        if (h == null) {
            if (term == null || term.from() == null || term.years() <= 0 || office.seats() > 1) {
                return null;
            }
            LocalDate start = termStart(term, today);
            LocalDate end = start.plusYears(term.years());
            LivingHistoryData.Holder sourced = office.holderOn(start);
            h = sourced != null ? new Holder(sourced.name(), start, end, false)
                    : new Holder(generated(data, body, office, start, 0, rng), start, end, true);
        }
        for (int i = 0; i < MAX_CATCH_UP && !today.isBefore(h.termEnd()); i++) {
            h = elect(data, body, office, h, rng, news);
        }
        game.getOfficeHolders().put(key, h.encode());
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

    private static String generated(LivingHistoryData data, Body body, Office office, LocalDate day, int slot,
            RandomSource rng) {
        Country country = null;
        String id = AuthorityOverview.countryOf(data, body, day, c -> DatabaseLoader.getInstance().getCountryByDataId(c));
        if (id != null) {
            country = DatabaseLoader.getInstance().getCountryByDataId(id);
        }
        String[] n = NameGenerator.generateName(country, day.getYear() - 55,
                rng.fork("cand:" + body.id() + ":" + office.id() + ":" + day + ":" + slot));
        return n[0] + " " + n[1];
    }

    /** One election at the end of {@code h}'s term. */
    private static Holder elect(LivingHistoryData data, Body body, Office office, Holder h, RandomSource rng,
            List<Message> news) {
        LocalDate day = h.termEnd();
        Term term = office.termOn(day);
        if (term == null || term.from() == null || term.years() <= 0) { // the dated terms ended: he stays
            return new Holder(h.name(), h.since(), LocalDate.MAX.minusYears(1), h.generated());
        }
        LocalDate end = day.plusYears(term.years());
        LivingHistoryData.Holder sourced = office.holderOn(day);
        if (sourced != null) { // a sourced holder's row covers the new term: no vote (D17)
            return new Holder(sourced.name(), day, end, false);
        }
        Electorate electorate = office.electorateOn(day);
        if (electorate == null || electorate.voters().isEmpty()) {
            return new Holder(h.name(), day, end, h.generated());
        }
        List<String> candidates = new ArrayList<>();
        // a sourced man whose row ended does not stand again (history says he left): a generated man takes his place
        candidates.add(h.generated() ? h.name() : generated(data, body, office, day, 0, rng));
        for (int i = 1; i <= CHALLENGERS; i++) {
            candidates.add(generated(data, body, office, day, i, rng));
        }
        RandomSource votes = rng.fork("pol:" + body.id() + ":" + office.id() + ":" + day);
        double[] tally = new double[candidates.size()];
        for (LivingHistoryData.Voter v : electorate.voters()) {
            for (int b = 0; b < BALLOTS; b++) {
                int pick = votes.nextDouble() < 0.5 ? 0 : 1 + votes.nextInt(CHALLENGERS);
                tally[pick] += v.weight();
            }
        }
        int win = 0;
        for (int i = 1; i < tally.length; i++) {
            if (tally[i] > tally[win]) {
                win = i;
            }
        }
        String winner = candidates.get(win);
        news.add(newsLine(body, office, day, winner, h.name(), candidates.get(win).equals(h.name()), term.years()));
        return new Holder(winner, day, end, true);
    }

    private static Message newsLine(Body body, Office office, LocalDate day, String winner, String old, boolean kept,
            int years) {
        String post = word("gbh_office_", office.id());
        Message m = new Message();
        m.setCategory(MessageCategory.AUTHORITY);
        m.setMessageType(MSG_ELECTION);
        m.setSender(body.id());
        m.setPriority(MessagePriority.NORMAL);
        m.setTitle(LanguageModLoader.format("asm_election_title", body.name(), post));
        m.setPlainTextMessage(kept ? LanguageModLoader.format("asm_election_kept", winner, post, body.name(), years, old)
                : LanguageModLoader.format("asm_election_new", winner, post, body.name(), years, old));
        m.setMessageTime(day.atStartOfDay());
        m.setActionData(body.id() + "|" + day);
        m.setIsRead(false);
        m.setIsDeleted(false);
        return m;
    }

    /** the bundle word for {@code prefix + id}, else the id (data the bundle does not know yet) */
    public static String word(String prefix, String id) {
        String v = LanguageModLoader.getValue(prefix + id);
        return v.equals(prefix + id) ? id.replace('-', ' ') : v;
    }
}
