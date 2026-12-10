package com.rndmodgames.futtoboru.system.newgame;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.StaffJudgement;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * CAREER-07 (docs/design/SECRETARY_CAREER.md, D66 Q5): what a secretary was before the post: clerk, schoolmaster, old
 * player, tradesman, gentleman amateur. Five fixed choices read from {@code gamedata/core/career/backgrounds.json}
 * (all {@code placeholder}, D30; research card CAREER-R). A background is a period choice and part of Normal
 * (DIFFICULTY.md section 3.2), not a game aid. It sets small starting differences: fame (a few points either side of 50),
 * the four judging skills, the committee's first impression, the press and the players' first view (stored; read by
 * nothing yet) and the regions he knows men in. The same model serves the AI's secretaries (D31): theirs is drawn by
 * weight from their own seeded stream.
 */
public final class Backgrounds {

    /** the default, and what a person with none (an old save) is */
    public static final String DEFAULT = "clerk";
    private static final String FILE = "gamedata/core/career/backgrounds.json";
    private static List<Background> all;

    private Backgrounds() {
    }

    /**
     * One background. The deltas are added to the generated value (judging on the 3..23 scale), fame to 50, the committee
     * impression to its starting confidence.
     */
    public record Background(String id, int fame, int physical, int technical, int mental, int keeper, int committee,
            int press, int players, List<String> network, int weight, String rung, LocalDate from, LocalDate until,
            String country, boolean isDefault) {

        /** @return true when this row is offered on the rung, the country and the day (REV65-05) */
        public boolean offeredOn(String onRung, String onCountry, LocalDate day) {
            return rung.equals(onRung) && (country == null || country.equals(onCountry))
                    && (day == null || ((from == null || !day.isBefore(from)) && (until == null || day.isBefore(until))));
        }

        /** @return the judging skills as one word-and-stars score on 1..5 */
        public int judgingStars() {
            return stars(physical + technical + mental + keeper, 3.0);
        }

        public int fameStars() {
            return stars(fame, 2.5);
        }

        public int committeeStars() {
            return stars(committee, 3.0);
        }

        public int pressStars() {
            return stars(press, 2.5);
        }

        public int playersStars() {
            return stars(players, 3.0);
        }

        /** one star for his own town, one more for each further region he knows men in */
        public int networkStars() {
            return Math.max(1, Math.min(5, 1 + network.size()));
        }

        private static int stars(int delta, double perStar) {
            return Math.max(1, Math.min(5, 3 + (int) Math.round(delta / perStar)));
        }
    }

    /** every background, in file order (empty when the data is missing) */
    public static synchronized List<Background> all() {
        if (all == null) {
            all = Collections.unmodifiableList(load());
        }
        return all;
    }

    /** the rung whose list the first post offers (REV65-05): the secretary's, today's five backgrounds */
    public static final String SECRETARY = "secretary";
    /** the manager rung (the ladder's {@code manager}): the modern list */
    public static final String MANAGER = "manager";

    /**
     * REV65-05: the backgrounds offered to a career starting in the country on the day, in file order. The rung comes
     * from the ladder ({@code roles/ladder.json}: a country at the manager rung offers the manager list, anything else
     * the secretary list); a dated row of the country replaces the general rows. Without a date, the secretary list.
     */
    public static List<Background> forStart(String country, LocalDate day) {
        String ladderRung = day != null && country != null
                ? com.rndmodgames.futtoboru.engine.club.RoleTitles.ladderRungAt(country, day) : null;
        String rung = MANAGER.equals(ladderRung) ? MANAGER : SECRETARY;
        List<Background> general = new ArrayList<>();
        List<Background> own = new ArrayList<>();
        for (Background b : all()) {
            if (b.offeredOn(rung, country, day)) {
                (b.country() != null ? own : general).add(b);
            }
        }
        List<Background> out = own.isEmpty() ? general : own;
        return out.isEmpty() && !SECRETARY.equals(rung) ? forStart(null, null) : out;
    }

    /** @return the id a New Career pick starts on for this list: its default row, else the first */
    public static String defaultOf(List<Background> list) {
        for (Background b : list) {
            if (b.isDefault()) {
                return b.id();
            }
        }
        return list.isEmpty() ? DEFAULT : list.get(0).id();
    }

    /** the background with this id; the default (clerk) for null or an unknown id; null only when no data loaded */
    public static Background get(String id) {
        Background fallback = null;
        for (Background b : all()) {
            if (b.id().equals(id)) {
                return b;
            }
            if (b.id().equals(DEFAULT)) {
                fallback = b;
            }
        }
        return fallback;
    }

    /** the background of a person (the default for one with none) */
    public static Background of(Person person) {
        return get(person != null ? person.getBackgroundId() : null);
    }

    /** the id a new person with this id has: the id itself when known, else the default */
    public static String idOrDefault(String id) {
        Background b = get(id);
        return b != null ? b.id() : DEFAULT;
    }

    /** AI: a background drawn by weight from the person's own stream (same seed, same background) */
    public static String draw(RandomSource rng) {
        int total = 0;
        for (Background b : all()) {
            if (!SECRETARY.equals(b.rung())) {
                continue; // the AI's secretaries keep the secretary list (seeded draws unchanged)
            }
            total += Math.max(0, b.weight());
        }
        if (total <= 0) {
            return DEFAULT;
        }
        int roll = rng.nextInt(total);
        for (Background b : all()) {
            if (!SECRETARY.equals(b.rung())) {
                continue;
            }
            roll -= Math.max(0, b.weight());
            if (roll < 0) {
                return b.id();
            }
        }
        return DEFAULT;
    }

    /** the judging skills and network of a background added to a generated judgement (clamped to 3..23) */
    public static StaffJudgement apply(StaffJudgement base, Background bg) {
        if (base == null || bg == null) {
            return base;
        }
        List<String> network = new ArrayList<>(base.getNetwork());
        for (String region : bg.network()) {
            if (!network.contains(region)) {
                network.add(region);
            }
        }
        return new StaffJudgement(clamp(base.getPhysical() + bg.physical()), clamp(base.getTechnical() + bg.technical()),
                clamp(base.getMental() + bg.mental()), clamp(base.getKeeper() + bg.keeper()), base.getBias(), network);
    }

    /** the fame a man of this background starts with */
    public static int startFame(Background bg) {
        return Math.max(0, Math.min(100, 50 + (bg != null ? bg.fame() : 0)));
    }

    /** the era description of a background, one line (key career_bg_{id}_desc) */
    public static String description(Background bg) {
        return LanguageModLoader.getValue(KEY + keyId(bg) + "_desc");
    }

    /** the name of a background */
    public static String name(Background bg) {
        return LanguageModLoader.getValue(KEY + keyId(bg));
    }

    private static final String KEY = "career" + "_bg_";

    private static String keyId(Background bg) {
        return bg != null && bg.id() != null ? bg.id() : DEFAULT;
    }

    /** what a background changes, one line each in words and stars (D46): judging, name, committee, press, players, network */
    public static List<String> effectLines(Background bg) {
        List<String> out = new ArrayList<>();
        out.add(effect("judging", bg.judgingStars()));
        out.add(effect("fame", bg.fameStars()));
        out.add(effect("committee", bg.committeeStars()));
        out.add(effect("press", bg.pressStars()));
        out.add(effect("players", bg.playersStars()));
        out.add(effect("network", bg.networkStars()));
        return out;
    }

    private static String effect(String what, int stars) {
        String word = LanguageModLoader.getValue(switch (stars) {
        case 1 -> "career_bg_w1";
        case 2 -> "career_bg_w2";
        case 4 -> "career_bg_w4";
        case 5 -> "career_bg_w5";
        default -> "career_bg_w3";
        });
        String label = LanguageModLoader.getValue(switch (what) {
        case "judging" -> "career_bg_line_judging";
        case "fame" -> "career_bg_line_fame";
        case "committee" -> "career_bg_line_committee";
        case "press" -> "career_bg_line_press";
        case "players" -> "career_bg_line_players";
        default -> "career_bg_line_network";
        });
        return LanguageModLoader.format("career_bg_line", label,
                LanguageModLoader.format("stars_in_words", word,
                        LanguageModLoader.format("stars_text_exact", PerceptionStars.starsText(stars * 2))));
    }

    private static LocalDate date(String text) {
        return text == null || text.isEmpty() ? null : LocalDate.parse(text);
    }

    private static int clamp(int x) {
        return Math.max(StaffJudgement.MIN, Math.min(StaffJudgement.MAX, x));
    }

    private static List<Background> load() {
        List<Background> out = new ArrayList<>();
        try (InputStream in = Backgrounds.class.getClassLoader().getResourceAsStream(FILE)) {
            if (in == null) {
                return out;
            }
            JsonValue root = new JsonReader().parse(new InputStreamReader(in, StandardCharsets.UTF_8));
            for (JsonValue r = root.child; r != null; r = r.next) {
                List<String> network = new ArrayList<>();
                JsonValue n = r.get("network");
                if (n != null) {
                    for (JsonValue c = n.child; c != null; c = c.next) {
                        network.add(c.asString());
                    }
                }
                out.add(new Background(r.getString("id"), r.getInt("fame", 0), r.getInt("physical", 0),
                        r.getInt("technical", 0), r.getInt("mental", 0), r.getInt("keeper", 0),
                        r.getInt("committee", 0), r.getInt("press", 0), r.getInt("players", 0),
                        Collections.unmodifiableList(network), r.getInt("weight", 1), r.getString("rung", SECRETARY),
                        date(r.getString("from", null)), date(r.getString("until", null)),
                        r.getString("country", null), r.getBoolean("default", false)));
            }
        } catch (java.io.IOException e) {
            return out;
        }
        return out;
    }
}
