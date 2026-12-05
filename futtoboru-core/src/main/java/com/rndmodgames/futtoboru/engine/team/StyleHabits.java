package com.rndmodgames.futtoboru.engine.team;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.engine.career.CraftLearning;
import com.rndmodgames.futtoboru.engine.inbox.WhyLine;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * CAREER-05 (SECRETARY_CAREER.md section 3, "Tactics learning"): a secretary's own familiarity per style, the layer
 * keys of {@link Familiarity} ({@code s.<shape>}, {@code p.<passing game>}, {@code d.<defence>}) kept on his
 * {@link com.rndmodgames.futtoboru.data.SecretaryCraft}. It grows while his side plays the style ({@link #played},
 * from every played match, the AI men's too, D31), fades slowly while the style is unused, and at a new club
 * ({@link #arrive}, the player's and the AI appointments alike, through {@code ClubStaffManager.hireStaff}) the
 * side's familiarity with a style he knows starts higher, scaled by his tactics level. Nothing on the pitch
 * directly: the club's own book is what the engines read. Draw-free. Every number is a {@code placeholder} (D30).
 */
public final class StyleHabits {

    /** placeholder (D30): his growth per full match of a style (half the club's own rate) */
    public static final double RATE = 0.06;
    /** placeholder (D30): the club matches over which a style he did not run loses half his familiarity */
    public static final double HALF_LIFE_MATCHES = 40;
    /** placeholder (D30): under this he does not know the style (no carry, not shown) */
    public static final double KNOWN_FROM = 15;
    /** placeholder (D30): share of his familiarity the side starts at in a new club, at a top tactics level */
    public static final double CARRY = 0.6;
    /** placeholder (D30): a man at the bottom of the tactics scale carries this share of that */
    public static final double LEVEL_FLOOR = 0.5;
    /** an entry fading under this is dropped */
    public static final double PRUNE_BELOW = 0.5;
    /** the most why lines kept (as {@code CraftLearning}) */
    static final int WHY_KEPT = 6;

    private StyleHabits() {
    }

    /** @return the secretary of a club, or null: the player when he sits there, else the post's holder */
    public static Person secretaryOf(SaveGame game, Club club) {
        if (game == null || club == null || club.getId() == null) {
            return null;
        }
        Person owner = game.getOwner();
        if (owner != null && club.getId().equals(owner.getCurrentClubId())) {
            return owner;
        }
        Profession post = DatabaseLoader.getInstance().getProfessionByDataId(Profession.SECRETARY);
        Long id = post == null ? null : club.getStaffId(post.getId());
        if (id == null) {
            return null;
        }
        for (Person p : game.getAllPersons()) {
            if (p != null && id.equals(p.getId())) {
                return p;
            }
        }
        return null;
    }

    /**
     * After a match of a club: its secretary learns each style in {@code weights} (layer key to the share of a full
     * match it was in force, the win's bonus in) and the styles not played fade by one match.
     */
    public static void played(SaveGame game, Club club, Map<String, Double> weights) {
        Person man = secretaryOf(game, club);
        if (man == null || weights == null || weights.isEmpty()) {
            return;
        }
        Map<String, Double> styles = man.craft().getStyles();
        double fade = StrictMath.pow(0.5, 1.0 / HALF_LIFE_MATCHES);
        for (Iterator<Map.Entry<String, Double>> it = styles.entrySet().iterator(); it.hasNext();) {
            Map.Entry<String, Double> e = it.next();
            if (!weights.containsKey(e.getKey())) {
                e.setValue(e.getValue() * fade);
                if (e.getValue() < PRUNE_BELOW) {
                    it.remove();
                }
            }
        }
        for (Map.Entry<String, Double> e : weights.entrySet()) {
            double v = styles.getOrDefault(e.getKey(), 0.0);
            styles.put(e.getKey(), Math.round(Familiarity.grow(v, e.getValue() * RATE / Familiarity.RATE) * 10) / 10.0);
        }
    }

    /** @return the share of his familiarity that carries to a new side, by his tactics level (3..23) */
    public static double carryShare(Person man) {
        int level = Math.max(3, Math.min(23, CraftLearning.level(man, CraftLearning.TACTICS)));
        return CARRY * (LEVEL_FLOOR + (1 - LEVEL_FLOOR) * (level - 3) / 20.0);
    }

    /**
     * He takes a post at {@code club}: each style he knows is lifted in the club's book to his familiarity times
     * {@link #carryShare} when that is more than the side has. The player is told why. No draws.
     *
     * @param cameFrom the club he left (for the line), or null
     * @return the keys lifted, strongest first
     */
    public static List<String> arrive(SaveGame game, Club club, Person man, Long cameFrom) {
        List<String> lifted = new ArrayList<>();
        if (game == null || club == null || man == null || man.getCraft() == null || !man.getCraft().hasStyles()) {
            return lifted;
        }
        double share = carryShare(man);
        Map<String, Double> styles = man.getCraft().getStyles();
        List<String> keys = new ArrayList<>(styles.keySet());
        keys.sort((a, b) -> {
            int c = Double.compare(styles.get(b), styles.get(a));
            return c != 0 ? c : a.compareTo(b);
        });
        for (String key : keys) {
            double v = styles.get(key);
            if (v >= KNOWN_FROM && Familiarity.lift(game, club, key, v * share)) {
                lifted.add(key);
            }
        }
        if (!lifted.isEmpty() && man == game.getOwner()) {
            Club old = cameFrom == null ? null : game.getClubById(cameFrom);
            String style = name(lifted.get(0));
            List<String> why = man.craft().getWhy();
            why.add(old == null || old == club ? WhyLine.of("career05_why_arrive", style)
                    : WhyLine.of("career05_why_arrive_from", old.getName(), style));
            while (why.size() > WHY_KEPT) {
                why.remove(0);
            }
        }
        return lifted;
    }

    /** @return the styles he knows (at {@link #KNOWN_FROM} or more), strongest first, as key and value */
    public static List<Map.Entry<String, Double>> known(Person man) {
        List<Map.Entry<String, Double>> out = new ArrayList<>();
        if (man == null || man.getCraft() == null) {
            return out;
        }
        for (Map.Entry<String, Double> e : man.getCraft().getStyles().entrySet()) {
            if (e.getValue() >= KNOWN_FROM) {
                out.add(Map.entry(e.getKey(), e.getValue()));
            }
        }
        out.sort((a, b) -> {
            int c = Double.compare(b.getValue(), a.getValue());
            return c != 0 ? c : a.getKey().compareTo(b.getKey());
        });
        return out;
    }

    /** @return the style's name: a shape as "2-3-5", a passing game or defence by its catalogue label */
    public static String name(String key) {
        if (key == null || key.length() < 3) {
            return "";
        }
        String id = key.substring(2);
        try {
            if (key.startsWith("s.")) {
                return TeamShape.valueOf(id).label();
            }
            String setting = key.startsWith("p.") ? "passing" : "defence";
            TacticCatalogue.Step step = TacticCatalogue.loadDefault().step(setting, id);
            return step == null ? id : LanguageModLoader.getValue(step.labelKey());
        } catch (IllegalArgumentException e) {
            return id;
        }
    }
}
