package com.rndmodgames.futtoboru.engine.tactics;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.data.TeamShape;

/**
 * TAC66-16 (D84 Q-6): the data an AI club reads to pick modern instructions, {@code gamedata/core/tactics/leanings.json}
 * (a lean per manager trait, the skills that fit a role, the marker margin) and
 * {@code tactics/modern_identities.json} (dated, sourced identities of famous sides). Read by
 * {@code engine.team.AiModern}; every gate (season, country) is applied there through {@link TacticEra}. Immutable;
 * all numbers are placeholders (D30). {@code tools/data/validate.py} checks the same files.
 */
public final class AiLeanings {

    public static final String LEANINGS = "gamedata/core/tactics/leanings.json";
    public static final String IDENTITIES = "gamedata/core/tactics/modern_identities.json";

    /** One lean: the chance {@code weight} that a club of the trait takes {@code step} of {@code setting}. */
    public record Lean(String setting, String step, double weight) {
    }

    /** One trait's leanings: its settings and the chance it names a marker on the danger man. */
    public record TraitLean(List<Lean> settings, double markDanger) {
        public TraitLean {
            settings = List.copyOf(settings);
        }
    }

    /** TAC66-17: one half of an AI captain's book: from minute {@code from}, these steps ({@code weight} unused: 1). */
    public record BookPart(int from, List<Lean> steps) {
        public BookPart {
            steps = List.copyOf(steps);
        }
    }

    /**
     * TAC66-17: the captain's book an AI club writes: the steps when behind (chasing) and when ahead (holding).
     * TAC66AI-09: {@code shortHanded}, the steps when a man is off or a passenger and no substitute is left (the
     * book's MAN_HURT situation; null: none).
     */
    public record BookLean(BookPart chasing, BookPart holding, BookPart shortHanded) {
        public BookLean(BookPart chasing, BookPart holding) {
            this(chasing, holding, null);
        }
    }

    /**
     * A role a man earns by skills: the mean of his {@code skills} (attribute names) must reach {@code min}.
     * TAC66AI-03: when {@code traits} is not empty and the manager's trait is not in it, the bar is {@code offTraitMin}
     * (a manager who does not ask for the role gives it only to a man who plainly is one).
     */
    public record RoleRule(String role, List<String> skills, double min, List<String> traits, double offTraitMin) {
        public RoleRule {
            skills = List.copyOf(skills);
            traits = traits == null ? List.of() : List.copyOf(traits);
        }

        public RoleRule(String role, List<String> skills, double min) {
            this(role, skills, min, List.of(), min);
        }

        /** The skill bar for a club whose manager has {@code trait} (null: none known, the off-trait bar). */
        public double minFor(String trait) {
            return traits.isEmpty() || trait != null && traits.contains(trait) ? min : Math.max(min, offTraitMin);
        }
    }

    /**
     * TAC66AI-02: the situational reshape of an AI side on the modern sheet. Its caution for a match is
     * {@code strength} x the opponent's strength edge over {@code strengthScale}, plus {@code away} (away; minus at
     * home), plus {@code form} x how far its recent points fall below half, plus the manager trait's bias. Past
     * {@code threshold} (either way) it may move one shape more defensive (or more attacking), the chance rising to one
     * over {@code span}, never into a shape whose eleven is more than {@code maxCost} weaker. All placeholders (D30).
     */
    public record Reshape(double strengthScale, double strength, double away, double form,
            Map<String, Double> traitBias, double threshold, double span, double maxCost) {
        public Reshape {
            traitBias = Map.copyOf(traitBias);
        }

        public double bias(String trait) {
            return trait == null ? 0 : traitBias.getOrDefault(trait, 0.0);
        }
    }

    /**
     * One dated, sourced row of a famous side (from and until inclusive; shape null: none printed). TAC66-21: optional
     * {@code tags} (style words), {@code roles} (role ids the side is known for) and the {@code trait} of the manager
     * of those years (a manager trait of leanings.json; null: the club's own manager decides).
     */
    public record Row(String club, LocalDate from, LocalDate until, TeamShape shape, Map<String, String> settings,
            boolean markDanger, String sourceTag, String sourceRef, List<String> tags, List<String> roles,
            String trait) {
        public Row {
            settings = Collections.unmodifiableMap(new TreeMap<>(settings));
            tags = List.copyOf(new java.util.LinkedHashSet<>(tags)); // REV-NAT66: "narrow, wingless" and "wingless" are one word once
            roles = List.copyOf(roles);
        }

        public boolean inForce(LocalDate day) {
            return day != null && !day.isBefore(from) && !day.isAfter(until);
        }
    }

    /** The identity in force for a club on a day: its rows merged in file order. */
    public record Identity(TeamShape shape, Map<String, String> settings, boolean markDanger, List<String> tags,
            List<String> roles, String trait) {
        public Identity {
            settings = Collections.unmodifiableMap(new TreeMap<>(settings));
            tags = List.copyOf(tags);
            roles = List.copyOf(roles);
        }
    }

    private final Map<String, TraitLean> traits;
    private final Map<String, BookLean> books;
    private final BookLean defaultBook;
    private final List<RoleRule> roles;
    private final double clearMargin;
    private final Reshape reshape;
    private final Map<String, List<Row>> rows;
    private final Set<String> sideIds;

    private AiLeanings(Map<String, TraitLean> traits, Map<String, BookLean> books, BookLean defaultBook,
            List<RoleRule> roles, double clearMargin, Reshape reshape, Map<String, List<Row>> rows,
            Set<String> sideIds) {
        this.sideIds = sideIds;
        this.reshape = reshape;
        this.traits = traits;
        this.books = books;
        this.defaultBook = defaultBook;
        this.roles = roles;
        this.clearMargin = clearMargin;
        this.rows = rows;
    }

    private static final class Default {
        static final AiLeanings VALUE = parse(readResource(LEANINGS), readResource(IDENTITIES));
    }

    /** The core pack's data (empty when the files are missing). */
    public static AiLeanings loadDefault() {
        return Default.VALUE;
    }

    /** From the text of a {@code leanings.json} and a {@code modern_identities.json} (either may be null: none). */
    public static AiLeanings parse(String leanings, String identities) {
        Map<String, TraitLean> traits = new LinkedHashMap<>();
        Map<String, BookLean> books = new LinkedHashMap<>();
        BookLean defaultBook = null;
        List<RoleRule> roles = new ArrayList<>();
        double margin = 0.08;
        Reshape reshape = null;
        if (leanings != null) {
            JsonValue root = new JsonReader().parse(leanings);
            if (root == null || root.getInt("version", 0) != 1) {
                throw new IllegalArgumentException("tactics/leanings.json: version must be 1");
            }
            defaultBook = book(root.get("book"));
            JsonValue t = root.get("traits");
            for (JsonValue e = t == null ? null : t.child; e != null; e = e.next) {
                List<Lean> leans = new ArrayList<>();
                JsonValue s = e.get("settings");
                for (JsonValue l = s == null ? null : s.child; l != null; l = l.next) {
                    leans.add(new Lean(l.getString("setting"), l.getString("step"), l.getDouble("weight")));
                }
                traits.put(e.name, new TraitLean(leans, e.getDouble("markDanger", 0)));
                BookLean own = book(e.get("book"));
                if (own != null) {
                    books.put(e.name, own);
                }
            }
            JsonValue r = root.get("roles");
            for (JsonValue e = r == null ? null : r.child; e != null; e = e.next) {
                List<String> skills = new ArrayList<>();
                for (JsonValue k = e.get("skills").child; k != null; k = k.next) {
                    skills.add(k.asString());
                }
                double min = e.getDouble("min");
                roles.add(new RoleRule(e.getString("role"), skills, min, words(e.get("traits")),
                        e.getDouble("offTraitMin", min)));
            }
            JsonValue m = root.get("marker");
            if (m != null) {
                margin = m.getDouble("clearMargin", margin);
            }
            JsonValue rs = root.get("reshape");
            if (rs != null) {
                Map<String, Double> bias = new LinkedHashMap<>();
                JsonValue tb = rs.get("traitBias");
                for (JsonValue x = tb == null ? null : tb.child; x != null; x = x.next) {
                    bias.put(x.name, x.asDouble());
                }
                reshape = new Reshape(rs.getDouble("strengthScale"), rs.getDouble("strength"), rs.getDouble("away"),
                        rs.getDouble("form"), bias, rs.getDouble("threshold"), rs.getDouble("span"),
                        rs.getDouble("maxCost"));
            }
        }
        Map<String, List<Row>> rows = new LinkedHashMap<>();
        Set<String> sides = new java.util.LinkedHashSet<>();
        if (identities != null) {
            JsonValue root = new JsonReader().parse(identities);
            if (root == null || root.getInt("version", 0) != 1) {
                throw new IllegalArgumentException("tactics/modern_identities.json: version must be 1");
            }
            JsonValue list = root.get("rows");
            for (JsonValue c = list == null ? null : list.child; c != null; c = c.next) {
                Map<String, String> settings = new TreeMap<>();
                JsonValue s = c.get("settings");
                for (JsonValue x = s == null ? null : s.child; x != null; x = x.next) {
                    settings.put(x.name, x.asString());
                }
                JsonValue src = c.get("source");
                String shape = c.getString("shape", null);
                String id = c.getString("side", c.getString("club", null));
                if (c.has("side")) {
                    sides.add(id); // NAT-IDENT: a national side's row, not a club's
                }
                rows.computeIfAbsent(id, k -> new ArrayList<>())
                        .add(new Row(id, LocalDate.parse(c.getString("from")),
                                LocalDate.parse(c.getString("until")), shape != null ? TeamShape.valueOf(shape) : null,
                                settings, c.getBoolean("markDanger", false), src.getString("tag"),
                                src.getString("ref"), words(c.get("tags")), words(c.get("roles")),
                                c.getString("trait", null)));
            }
        }
        return new AiLeanings(Collections.unmodifiableMap(traits), Collections.unmodifiableMap(books), defaultBook,
                List.copyOf(roles), margin, reshape, rows, Set.copyOf(sides));
    }

    private static List<String> words(JsonValue list) {
        List<String> out = new ArrayList<>();
        for (JsonValue w = list == null ? null : list.child; w != null; w = w.next) {
            out.add(w.asString());
        }
        return out;
    }

    private static BookLean book(JsonValue b) {
        if (b == null) {
            return null;
        }
        return new BookLean(bookPart(b.get("chasing")), bookPart(b.get("holding")), bookPart(b.get("shortHanded")));
    }

    private static BookPart bookPart(JsonValue p) {
        if (p == null) {
            return null;
        }
        List<Lean> steps = new ArrayList<>();
        JsonValue s = p.get("steps");
        for (JsonValue l = s == null ? null : s.child; l != null; l = l.next) {
            steps.add(new Lean(l.getString("setting"), l.getString("step"), 1));
        }
        return new BookPart(p.getInt("from", 0), steps); // TAC66AI-09: shortHanded has no minute
    }

    /** TAC66-17: the captain's book of a manager trait (its own, else the default one); null when the data has none. */
    public BookLean book(String managerTrait) {
        BookLean own = managerTrait == null ? null : books.get(managerTrait);
        return own != null ? own : defaultBook;
    }

    /** @return the leanings of a manager trait, or null (no trait, or one the file does not know) */
    public TraitLean trait(String managerTrait) {
        return managerTrait == null ? null : traits.get(managerTrait);
    }

    public List<RoleRule> roleRules() {
        return roles;
    }

    /** TAC66AI-02: the situational reshape's weights, or null when the data has none (no reshape). */
    public Reshape reshape() {
        return reshape;
    }

    /** How far above the next man the danger man must rate (0-1 ability scale). */
    public double clearMargin() {
        return clearMargin;
    }

    /** @return the club's sourced identity on {@code day} (its rows in force, merged in file order), or null when none */
    public Identity identity(String clubDataId, LocalDate day) {
        List<Row> list = clubDataId == null ? null : rows.get(clubDataId);
        TeamShape shape = null;
        boolean mark = false;
        Map<String, String> settings = new TreeMap<>();
        List<String> tags = new ArrayList<>();
        List<String> roleIds = new ArrayList<>();
        String trait = null;
        boolean any = false;
        for (Row r : list == null ? List.<Row>of() : list) {
            if (r.inForce(day)) {
                any = true;
                if (shape == null) {
                    shape = r.shape();
                }
                settings.putAll(r.settings());
                mark |= r.markDanger();
                r.tags().stream().filter(t -> !tags.contains(t)).forEach(tags::add);
                r.roles().stream().filter(t -> !roleIds.contains(t)).forEach(roleIds::add);
                if (trait == null) {
                    trait = r.trait();
                }
            }
        }
        return any ? new Identity(shape, settings, mark, tags, roleIds, trait) : null;
    }

    /** TAC66-30: the data ids of every club with a row, file order */
    public List<String> clubIds() {
        return List.copyOf(rows.keySet());
    }

    /** NAT-IDENT: true when {@code id} is a national side's (a row keyed by {@code side}), not a club's. */
    public boolean isSide(String id) {
        return sideIds.contains(id);
    }

    /** @return every row of the club, file order */
    public List<Row> rows(String clubDataId) {
        List<Row> list = clubDataId == null ? null : rows.get(clubDataId);
        return list == null ? List.of() : list;
    }

    private static String readResource(String path) {
        ClassLoader cl = Thread.currentThread().getContextClassLoader();
        if (cl == null) {
            cl = AiLeanings.class.getClassLoader();
        }
        try (InputStream in = cl.getResourceAsStream(path)) {
            return in == null ? null : new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            return null;
        }
    }
}
