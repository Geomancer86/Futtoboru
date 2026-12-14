package com.rndmodgames.futtoboru.engine.era;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData.Body;
import com.rndmodgames.futtoboru.system.generators.NameGenerator;

/**
 * ASM-15 (D89, AUTHORITY_POLITICS 7): the advisors of a president. Each portfolio (treasurer, legal, competitions...)
 * holds one man with a skill and a TTRPG alignment on two axes (lawful / neutral / chaotic, good / neutral / selfish)
 * that the president picks at the hire: candidates are offered for the chosen cell and a lawful-good man is scarcer
 * and dearer. The wage is paid from the body's advisors' budget (a yearly allowance, hired wages may not pass it).
 * An AI president hires the same way (D31). Every number is data ({@code politics/advisors.json}, placeholder, D30);
 * no body, country or year is named here (D80). The man is a generated Person of the body's country (no living person
 * is named, D89). State lives in {@link PoliticsState#advisors()}; the advisor's speech before votes is ASM-16.
 */
public final class Advisors {

    public static final String PLAYER = "player";
    public static final String AI = "ai";
    /** candidates offered for a cell */
    public static final int OFFERED = 3;

    public static final String[] LAWS = { "lawful", "neutral", "chaotic" };
    public static final String[] ETHICS = { "good", "neutral", "selfish" };

    private static final String RESOURCE = "gamedata/core/politics/advisors.json";

    /** a cell of the alignment grid and its price factor */
    public record Cell(String law, String ethic, double factor) {
        public String id() {
            return law + "-" + ethic;
        }
    }

    /** a man for hire in one cell */
    public record Candidate(String first, String last, int birthYear, int skill, String law, String ethic, int wage) {
        public String name() {
            return first + " " + last;
        }
    }

    /** a hired man */
    public record Advisor(Long personId, String name, int skill, String law, String ethic, int wage, LocalDate since) {
        public String encode() {
            return personId + "|" + name + "|" + skill + "|" + law + "|" + ethic + "|" + wage + "|" + since;
        }

        static Advisor decode(String s) {
            if (s == null) {
                return null;
            }
            String[] p = s.split("\\|");
            if (p.length < 7) {
                return null;
            }
            return new Advisor(Long.valueOf(p[0]), p[1], Integer.parseInt(p[2]), p[3], p[4], Integer.parseInt(p[5]),
                    LocalDate.parse(p[6]));
        }
    }

    /** the file's rows */
    record Table(Map<String, Integer> portfolios, List<Cell> cells, int skillLo, int skillHi, double skillMid,
            int budget) {
    }

    private static Table shipped;

    private Advisors() {
    }

    static synchronized Table data() {
        if (shipped == null) {
            shipped = load(RESOURCE);
        }
        return shipped;
    }

    static Table load(String resource) {
        try (InputStream in = Advisors.class.getClassLoader().getResourceAsStream(resource)) {
            if (in != null) {
                return parse(new JsonReader().parse(new InputStreamReader(in, StandardCharsets.UTF_8)));
            }
        } catch (IOException e) {
            // an unreadable file leaves no advisors
        }
        return new Table(new LinkedHashMap<>(), new ArrayList<>(), 6, 20, 13, 0);
    }

    static Table parse(JsonValue root) {
        Map<String, Integer> portfolios = new LinkedHashMap<>();
        List<Cell> cells = new ArrayList<>();
        int lo = 6;
        int hi = 20;
        double mid = 13;
        int budget = 0;
        for (JsonValue r = root.child; r != null; r = r.next) {
            switch (r.getString("type", "")) {
            case "portfolio" -> portfolios.put(r.getString("key"), r.getInt("wage", 0));
            case "alignment" -> cells.add(new Cell(r.getString("law"), r.getString("ethic"), r.getDouble("factor", 1)));
            case "skill" -> {
                lo = r.getInt("lo", lo);
                hi = r.getInt("hi", hi);
                mid = r.getDouble("factor", mid);
            }
            case "budget" -> budget = r.getInt("wage", 0);
            default -> {
            }
            }
        }
        cells.sort((a, b) -> Integer.compare(index(LAWS, a.law()) * 3 + index(ETHICS, a.ethic()),
                index(LAWS, b.law()) * 3 + index(ETHICS, b.ethic())));
        return new Table(portfolios, cells, lo, hi, mid, budget);
    }

    private static int index(String[] a, String v) {
        for (int i = 0; i < a.length; i++) {
            if (a[i].equals(v)) {
                return i;
            }
        }
        return a.length;
    }

    // ------------------------------------------------------------------------------------------------ the data

    /** the portfolio ids, file order */
    public static List<String> portfolios() {
        return new ArrayList<>(data().portfolios().keySet());
    }

    /** the alignment grid, lawful to chaotic then good to selfish */
    public static List<Cell> cells() {
        return data().cells();
    }

    /** the body's yearly advisors' allowance */
    public static int budget() {
        return data().budget();
    }

    /** the yearly wage of a man of {@code skill} in a portfolio and a cell (whole money) */
    public static int wage(String portfolio, String law, String ethic, int skill) {
        Integer base = data().portfolios().get(portfolio);
        double f = 1;
        for (Cell c : data().cells()) {
            if (c.law().equals(law) && c.ethic().equals(ethic)) {
                f = c.factor();
            }
        }
        return base == null ? 0 : (int) Math.round(base * f * skill / data().skillMid());
    }

    // ------------------------------------------------------------------------------------------------ the state

    static String key(String side, String bodyId, String portfolio) {
        return side + "/" + bodyId + "/" + portfolio;
    }

    /** the advisors of a side in a body, by portfolio */
    public static Map<String, Advisor> held(SaveGame game, String side, String bodyId) {
        Map<String, Advisor> out = new LinkedHashMap<>();
        for (String p : portfolios()) {
            Advisor a = Advisor.decode(PoliticsState.read(game).advisors().get(key(side, bodyId, p)));
            if (a != null) {
                out.put(p, a);
            }
        }
        return out;
    }

    /** the yearly wages already committed by a side in a body */
    public static int committed(SaveGame game, String side, String bodyId) {
        int sum = 0;
        for (Advisor a : held(game, side, bodyId).values()) {
            sum += a.wage();
        }
        return sum;
    }

    /** the yearly allowance left to a side in a body */
    public static int room(SaveGame game, String side, String bodyId) {
        return budget() - committed(game, side, bodyId);
    }

    /** the wages paid so far by a side in a body */
    public static int paid(SaveGame game, String side, String bodyId) {
        String v = PoliticsState.read(game).advisorPaid().get(side + "/" + bodyId);
        return v == null ? 0 : Integer.parseInt(v);
    }

    // ------------------------------------------------------------------------------------------------ hiring

    /**
     * The men offered for a portfolio in one alignment cell: {@link #OFFERED} generated people of the body's country,
     * the same on the same day of the same year ({@code adv:} stream), their wage priced by cell and skill.
     */
    public static List<Candidate> candidates(LivingHistoryData data, Body body, String portfolio, String law,
            String ethic, LocalDate day, RandomSource rng) {
        List<Candidate> out = new ArrayList<>();
        if (!data().portfolios().containsKey(portfolio) || body == null) {
            return out;
        }
        for (int i = 0; i < OFFERED; i++) {
            RandomSource r = rng.fork("adv:" + body.id() + ":" + portfolio + ":" + law + "-" + ethic + ":" + day.getYear()
                    + ":" + i);
            int age = 30 + r.nextInt(30);
            String[] n = NameGenerator.generateName(OfficeHolders.countryOf(data, body, day), day.getYear() - age, r);
            int skill = data().skillLo() + r.nextInt(data().skillHi() - data().skillLo() + 1);
            out.add(new Candidate(n[0], n[1], day.getYear() - age, skill, law, ethic, wage(portfolio, law, ethic, skill)));
        }
        return out;
    }

    /** POL67-03: how much of the allowance this man's wage overshoots (0 when it fits) */
    public static int shortfall(SaveGame game, String side, String bodyId, Candidate c) {
        return Math.max(0, c.wage() - room(game, side, bodyId));
    }

    /** why a side may not hire this man now, or null */
    public static String why(SaveGame game, String side, String bodyId, String portfolio, Candidate c) {
        if (!data().portfolios().containsKey(portfolio)) {
            return "portfolio";
        }
        if (PoliticsState.read(game).advisors().containsKey(key(side, bodyId, portfolio))) {
            return "filled";
        }
        if (c.wage() > room(game, side, bodyId)) {
            return "budget";
        }
        return null;
    }

    /** Hires {@code c} for a side; the reason it failed ("portfolio", "filled", "budget", "chair"), or null when hired. */
    public static String hire(SaveGame game, LivingHistoryData data, Body body, String side, String portfolio,
            Candidate c, LocalDate day) {
        if (PLAYER.equals(side) && !Presidency.holds(game, body)) {
            return "chair";
        }
        String why = why(game, side, body.id(), portfolio, c);
        if (why != null) {
            return why;
        }
        Person p = OfficeHolders.makePerson(game, c.first(), c.last(), c.birthYear(), OfficeHolders.countryOf(data, body, day));
        PoliticsState.of(game).advisors().put(key(side, body.id(), portfolio),
                new Advisor(p.getId(), c.name(), c.skill(), c.law(), c.ethic(), c.wage(), day).encode());
        return null;
    }

    /** Dismisses a side's man of a portfolio; true when there was one (his wage stops, the portfolio is vacant). */
    public static boolean dismiss(SaveGame game, String side, String bodyId, String portfolio) {
        return PoliticsState.read(game).advisors().containsKey(key(side, bodyId, portfolio))
                && PoliticsState.of(game).advisors().remove(key(side, bodyId, portfolio)) != null;
    }

    // ------------------------------------------------------------------------------------------------ the day

    /**
     * The day step for a body with a chair: an AI president fills every vacant portfolio from a cell he draws (a
     * stream per body, portfolio and year), and on the first of each month every hired man is paid a twelfth of his
     * wage (the player's from his budget). Returns the number of hires made.
     */
    public static int daily(SaveGame game, LivingHistoryData data, Body body, boolean playerChair, LocalDate today,
            RandomSource rng) {
        int hired = 0;
        List<Cell> cells = cells();
        if (!playerChair && !cells.isEmpty()) {
            for (String portfolio : portfolios()) {
                if (PoliticsState.read(game).advisors().containsKey(key(AI, body.id(), portfolio))) {
                    continue;
                }
                RandomSource r = rng.fork("advai:" + body.id() + ":" + portfolio + ":" + today.getYear());
                Cell cell = cells.get(r.nextInt(cells.size()));
                List<Candidate> offer = candidates(data, body, portfolio, cell.law(), cell.ethic(), today, rng);
                Candidate best = null;
                for (Candidate c : offer) {
                    if (c.wage() <= room(game, AI, body.id()) && (best == null || c.skill() > best.skill())) {
                        best = c;
                    }
                }
                if (best != null && hire(game, data, body, AI, portfolio, best, today) == null) {
                    hired++;
                }
            }
        }
        if (today.getDayOfMonth() == 1) {
            for (String side : new String[] { PLAYER, AI }) {
                int wages = committed(game, side, body.id());
                if (wages > 0) {
                    String k = side + "/" + body.id();
                    PoliticsState.of(game).advisorPaid().put(k, String.valueOf(paid(game, side, body.id()) + wages / 12));
                }
            }
        }
        return hired;
    }
}
