package com.rndmodgames.futtoboru.engine.era;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.EraProfile;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * W-11 (WORLD_SETTINGS section 6): the Sandbox rule book. In a Sandbox career the player writes his own rules: for each
 * V, T and S era event he picks "on from the start", "on at a date", "on its historical date" or "never", and may
 * lift the technology floors. The picks are kept in the save's world map ({@link #RULES_KEY}, {@link #FLOORS_KEY}, only
 * those that differ from the default) and become the game's {@link EraSchedule} and ledger, so both match engines read
 * the params through {@link EraRules} as usual. Historical and Living History never touch any of this.
 */
public final class SandboxRules {

    /** world key: the picks that differ from the default, {@code id=pick;id=pick} */
    public static final String RULES_KEY = "sandboxRules";
    /** world key: "true" when the technology floors are ignored */
    public static final String FLOORS_KEY = "sandboxFloors";

    /** what the player decides about one rule */
    public enum Mode {
        /** in force from the first day (or from tomorrow, in a career under way) */
        START,
        /** in force on a date he picks */
        DATE,
        /** in force on its sourced date */
        HISTORICAL,
        /** never in force in this career */
        NEVER;

        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }

        /** language key of the words */
        public String labelKey() {
            return "sandbox_pick_" + id();
        }
    }

    /** One pick: the mode, and the date for {@link Mode#DATE}. */
    public record Pick(Mode mode, LocalDate date) {

        public static Pick of(Mode mode) {
            return new Pick(mode, null);
        }

        public static Pick on(LocalDate date) {
            return new Pick(Mode.DATE, date);
        }

        String text() {
            return mode == Mode.DATE ? "date:" + date : mode.id();
        }

        static Pick parse(String text) {
            if (text == null) {
                return null;
            }
            String t = text.trim().toLowerCase(Locale.ROOT);
            if (t.startsWith("date:")) {
                try {
                    return on(LocalDate.parse(t.substring(5)));
                } catch (DateTimeParseException ex) {
                    return null;
                }
            }
            for (Mode m : Mode.values()) {
                if (m != Mode.DATE && m.id().equals(t)) {
                    return of(m);
                }
            }
            return null;
        }
    }

    /** The player's picks (only the ones he made) and the floors tick. */
    public static final class Picks {
        private final Map<String, Pick> map = new LinkedHashMap<>();
        private boolean ignoreFloors;
        private boolean hazards;
        private final List<SandboxScope.Rule> scoped = new ArrayList<>();
        private final Map<String, Integer> links = new LinkedHashMap<>();

        /** LD-13: the scoped rows (world / body / country) of the rule book, in the order written; editable */
        public List<SandboxScope.Rule> scoped() {
            return scoped;
        }

        /** LD-13: the link counts the player set, by {@link SandboxScope#linkKey}; editable */
        public Map<String, Integer> links() {
            return links;
        }

        public Picks put(String id, Pick pick) {
            map.put(id, pick);
            return this;
        }

        public Picks ignoreFloors(boolean on) {
            this.ignoreFloors = on;
            return this;
        }

        public boolean ignoreFloors() {
            return ignoreFloors;
        }

        /** W-10: the world rolls hazards (disasters and scandals) in this Sandbox; off by default */
        public Picks hazards(boolean on) {
            this.hazards = on;
            return this;
        }

        public boolean hazards() {
            return hazards;
        }

        /** the pick for {@code e}: his, else the default */
        public Pick get(EraProfile.Event e) {
            Pick p = map.get(e.id());
            return p != null ? p : defaultPick(e);
        }

        /** the picks that differ from the defaults, by event id */
        public Map<String, Pick> changed(List<EraProfile.Event> rows) {
            Map<String, Pick> out = new LinkedHashMap<>();
            for (EraProfile.Event e : rows) {
                Pick p = get(e);
                if (!p.equals(defaultPick(e))) {
                    out.put(e.id(), p);
                }
            }
            return out;
        }
    }

    private SandboxRules() {
    }

    /** the default pick: V and T on their sourced date, S (a modern idea) never */
    public static Pick defaultPick(EraProfile.Event e) {
        return Pick.of("S".equals(e.activation()) ? Mode.NEVER : Mode.HISTORICAL);
    }

    /** The rule book's rows: every V, T and S event of {@code era}, by sourced date. */
    public static List<EraProfile.Event> rows(EraProfile era) {
        List<EraProfile.Event> out = new ArrayList<>();
        for (EraProfile.Event e : era.events()) {
            if ("V".equals(e.activation()) || "T".equals(e.activation()) || "S".equals(e.activation())) {
                out.add(e);
            }
        }
        out.sort(Comparator.comparing(EraProfile.Event::effective));
        return out;
    }

    /** the rule book of the loaded game data */
    public static List<EraProfile.Event> rows() {
        return rows(EraRules.loadedProfile());
    }

    /** true when {@code game} is a Sandbox career */
    public static boolean sandbox(SaveGame game) {
        return game != null && WorldOptions.worldMode(game) == WorldMode.SANDBOX;
    }

    /** true when the career ignores the technology floors */
    public static boolean ignoreFloors(SaveGame game) {
        return game != null && "true".equals(game.getWorld().get(FLOORS_KEY));
    }

    /** The picks kept in the save (those that differ from the default; none outside Sandbox). */
    public static Picks picks(SaveGame game) {
        Picks picks = new Picks();
        if (!sandbox(game)) {
            return picks;
        }
        picks.ignoreFloors(ignoreFloors(game));
        picks.hazards("true".equals(game.getWorld().get(Hazards.SANDBOX_KEY)));
        picks.scoped().addAll(SandboxScope.rules(game)); // LD-13
        picks.links().putAll(SandboxScope.linkCounts(game));
        String text = game.getWorld().get(RULES_KEY);
        if (text != null) {
            for (String part : text.split(";")) {
                int eq = part.indexOf('=');
                Pick p = eq > 0 ? Pick.parse(part.substring(eq + 1)) : null;
                if (p != null) {
                    picks.put(part.substring(0, eq).trim(), p);
                }
            }
        }
        return picks;
    }

    /** The date a pick puts a rule in force, or null for never. {@code from} is the first day a pick may take. */
    public static LocalDate resolve(EraProfile.Event e, Pick pick, LocalDate from, boolean ignoreFloors) {
        LocalDate d;
        switch (pick.mode()) {
        case NEVER:
            return null;
        case START:
            d = from;
            break;
        case DATE:
            d = pick.date();
            break;
        default:
            d = e.effective();
            break;
        }
        if (!ignoreFloors && "T".equals(e.activation()) && e.earliest() != null && d.isBefore(e.earliest())) {
            d = e.earliest(); // no invention before its floor
        }
        LocalDate first = EraRules.loadedProfile().baselineDate().plusDays(1);
        return d.isBefore(first) ? first : d; // what came before the baseline is already in it
    }

    /**
     * New Career (Sandbox only): writes the picks into the save's world map and every row into the schedule and the
     * ledger. Nothing is written in another setting.
     *
     * @return the number of rules whose pick differs from the default
     */
    public static int seed(SaveGame game, Picks picks) {
        return game == null || game.getGameStartDate() == null ? 0
                : apply(game, picks, game.getGameStartDate().toLocalDate(), false);
    }

    /**
     * The rule book of a career under way: a rule already in force keeps its pick; the others take the new one, and no
     * pick may put a rule in force on or before {@code today} (it takes tomorrow).
     *
     * @return the number of rules whose pick differs from the default
     */
    public static int edit(SaveGame game, Picks picks, LocalDate today) {
        return apply(game, picks, today, true);
    }

    /** true when the rule is already in force in this career on {@code today} (its pick can no longer change) */
    public static boolean locked(SaveGame game, EraProfile.Event e, LocalDate today) {
        LocalDate d = EraSchedule.dates(game).get(e.id());
        return today != null && d != null && !d.isAfter(today);
    }

    private static int apply(SaveGame game, Picks picks, LocalDate today, boolean underWay) {
        if (!sandbox(game)) {
            return 0;
        }
        List<EraProfile.Event> rows = rows();
        Picks stored = picks(game);
        Picks use = new Picks().ignoreFloors(picks.ignoreFloors()).hazards(picks.hazards());
        LocalDate from = underWay ? today.plusDays(1) : today;
        for (EraProfile.Event e : rows) {
            use.put(e.id(), underWay && locked(game, e, today) ? stored.get(e) : picks.get(e));
        }
        for (EraProfile.Event e : rows) {
            if (underWay && locked(game, e, today)) {
                continue; // in force: history, not to be rewritten
            }
            Pick pick = use.get(e);
            LocalDate d = resolve(e, pick, from, use.ignoreFloors());
            if (d != null && underWay && d.isBefore(from)) {
                d = from;
            }
            EraSchedule.schedule(game, e.id(), d);
            if (d == null) {
                game.getEraLedger().remove(e.id());
            } else {
                EraSchedule.record(game, e.id(), d,
                        pick.equals(defaultPick(e)) ? EraSchedule.How.HISTORICAL : EraSchedule.How.SANDBOX);
            }
        }
        Map<String, Pick> changed = use.changed(rows);
        StringBuilder text = new StringBuilder();
        changed.forEach((id, p) -> text.append(text.length() > 0 ? ";" : "").append(id).append('=').append(p.text()));
        if (text.length() > 0) {
            game.getWorld().put(RULES_KEY, text.toString());
        } else {
            game.getWorld().remove(RULES_KEY);
        }
        if (use.ignoreFloors()) {
            game.getWorld().put(FLOORS_KEY, "true");
        } else {
            game.getWorld().remove(FLOORS_KEY);
        }
        if (use.hazards()) {
            game.getWorld().put(Hazards.SANDBOX_KEY, "true"); // W-10: the tick of the rule book
        } else {
            game.getWorld().remove(Hazards.SANDBOX_KEY);
        }
        SandboxScope.store(game, picks.scoped(), picks.links()); // LD-13: read from the next match / rollover
        return changed.size();
    }

    /** How many rules the career changed from their defaults (0 outside Sandbox). */
    public static int changedCount(SaveGame game) {
        return sandbox(game) ? picks(game).changed(rows()).size() : 0;
    }

    /** The short name of a rule, from its announcement title ("New law: the penalty kick" gives "the penalty kick"). */
    public static String name(EraProfile.Event e) {
        String title = LanguageModLoader.format(e.messageKey() + ".title", e.messageArgs().toArray());
        int colon = title.lastIndexOf(": ");
        return colon >= 0 ? title.substring(colon + 2) : title;
    }

    /** One changed rule in words: "the penalty kick from 1888", "the offside law: never". */
    public static String label(EraProfile.Event e, Pick pick) {
        String name = name(e);
        switch (pick.mode()) {
        case NEVER:
            return LanguageModLoader.format("sandbox_label_never", name);
        case START:
            return LanguageModLoader.format("sandbox_label_start", name);
        case DATE:
            return LanguageModLoader.format("sandbox_label_from", name, pick.date().getYear());
        default:
            return LanguageModLoader.format("sandbox_label_historical", name);
        }
    }

    /** The changed rules of the career in words, in date order; empty outside Sandbox. */
    public static List<String> labels(SaveGame game) {
        List<String> out = new ArrayList<>();
        if (!sandbox(game)) {
            return out;
        }
        Picks picks = picks(game);
        for (EraProfile.Event e : rows()) {
            Pick p = picks.get(e);
            if (!p.equals(defaultPick(e))) {
                out.add(label(e, p));
            }
        }
        out.addAll(SandboxScope.labels(game)); // LD-13
        return out;
    }

    /** "Sandbox", "Sandbox: the penalty kick from 1888" or "Sandbox: 3 rules changed"; null outside Sandbox. */
    public static String tag(SaveGame game) {
        return sandbox(game) ? tag(game.getWorld()) : null;
    }

    /** {@link #tag(SaveGame)} from a save's world map alone (the load list reads the header). */
    public static String tag(Map<String, String> world) {
        if (world == null || WorldMode.parse(world.get(WorldOptions.WORLD_MODE)) != WorldMode.SANDBOX) {
            return null;
        }
        String text = world.get(RULES_KEY);
        String floors = "true".equals(world.get(FLOORS_KEY)) ? LanguageModLoader.getValue("sandbox_tag_floors") : "";
        int n = (text == null || text.isBlank() ? 0 : text.split(";").length) + SandboxScope.count(world);
        if (n == 0) {
            return LanguageModLoader.getValue("sandbox_tag") + floors;
        }
        if (n == 1) {
            SaveGame probe = new SaveGame();
            probe.getWorld().putAll(world);
            List<String> one = labels(probe);
            if (one.size() == 1) {
                return LanguageModLoader.format("sandbox_tag_one", one.get(0)) + floors;
            }
        }
        return LanguageModLoader.format("sandbox_tag_many", n) + floors;
    }
}
