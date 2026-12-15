package com.rndmodgames.futtoboru.engine.era;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData.Body;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData.Office;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * ASM-23 (D89, AUTHORITY_POLITICS 8): what the exposure of ASM-22 brings down. When something comes out about a
 * president, the rows of {@code politics/consequences.json} (dated, per country, placeholder numbers, D30) are read
 * against the ledger: a row fires when enough has landed on its channel within its window and its seeded draw
 * ({@code con:<row>:<day>}) succeeds, at most once per cooldown per president. The kinds: the world body's
 * <b>normalisation committee</b> removes the board (a generated man takes the chair), a <b>suspension</b> from office
 * (no chair powers, no temptations, until its day), a <b>players' strike</b> over unpaid wages, a <b>club's bankruptcy
 * step</b>, a <b>court case</b> that ends the man's career in office (he may never stand again). Each is a letter with
 * its why and a press item; an AI office-holder (a generated man only, Q5) suffers the same, with the press item (D31).
 * The wrongdoing is fiction and no person is named in data or text (D89); no body, country or year is named here (D80).
 */
public final class Consequences {

    public static final String MSG = "ASM_CONSEQUENCE";
    public static final String MSG_ADMIN = "ASM_ADMINISTRATION";
    public static final String MSG_PRESS = "ASM_CONSEQUENCE_PRESS";

    public static final String NORMALISATION = "normalisation-committee";
    public static final String SUSPENSION = "suspension";
    public static final String STRIKE = "players-strike";
    public static final String BANKRUPTCY = "club-bankruptcy";
    public static final String COURT_CASE = "court-case";

    /** the world key prefix of a club's bankruptcy step (1 = in administration, 2 = wound up, ...) */
    public static final String STEP_KEY = "club.bankruptcy.";

    /** the world key prefix of the day a club took its latest step */
    public static final String STEP_SINCE = "club.bankruptcy.since.";

    private static final String RESOURCE = "gamedata/core/politics/consequences.json";

    /** one consequence row: fires when {@code landed} exposures came out on {@code channel} (any when null) within {@code withinYears} */
    public record Rule(String id, String kind, String channel, int landed, double withinYears, double chance,
            int months, int mandateLoss, double cooldownYears, String country, int from, int to, double seizeShare,
            int creditEndsAtStep, int strikeCap) {

        boolean holds(String forCountry, int year) {
            return year >= from && year <= to && (country == null || country.equals(forCountry));
        }
    }

    /** a consequence as saved */
    public record Done(LocalDate day, String ruleId, String kind, LocalDate until, String detail) {
    }

    private static List<Rule> shipped;

    private Consequences() {
    }

    private static synchronized List<Rule> data() {
        if (shipped == null) {
            shipped = load(RESOURCE);
        }
        return shipped;
    }

    static List<Rule> load(String resource) {
        List<Rule> rows = new ArrayList<>();
        try (InputStream in = Consequences.class.getClassLoader().getResourceAsStream(resource)) {
            if (in != null) {
                JsonValue root = new JsonReader().parse(new InputStreamReader(in, StandardCharsets.UTF_8));
                for (JsonValue r = root.child; r != null; r = r.next) {
                    rows.add(new Rule(r.getString("id"), r.getString("kind"), r.getString("channel", null),
                            r.getInt("landed", 1), r.getDouble("withinYears", 3), r.getDouble("chance", 0),
                            r.getInt("months", 0), r.getInt("mandateLoss", 0), r.getDouble("cooldownYears", 3),
                            r.getString("country", null), r.getInt("from", Integer.MIN_VALUE),
                            r.getInt("to", Integer.MAX_VALUE), r.getDouble("seizeShare", 0),
                            r.getInt("creditEndsAtStep", 0), r.getInt("strikeCap", 0)));
                }
            }
        } catch (IOException e) {
            // an unreadable file brings nothing down
        }
        return rows;
    }

    /** the rows on the table for a country on a day, in file order */
    public static List<Rule> available(String country, LocalDate day) {
        List<Rule> out = new ArrayList<>();
        for (Rule r : data()) {
            if (r.holds(country, day.getYear())) {
                out.add(r);
            }
        }
        return out;
    }

    // ------------------------------------------------------------------------------------------------ the state

    private static String prefix(String bodyId, String who) {
        return bodyId + "/" + Mandate.part(who) + "/";
    }

    /** everything that came down on a president, oldest first */
    public static List<Done> history(SaveGame game, String bodyId, String who) {
        List<Done> out = new ArrayList<>();
        String p = prefix(bodyId, who);
        for (Map.Entry<String, String> e : PoliticsState.read(game).consequences().subMap(p, p + '\uffff').entrySet()) {
            String[] k = e.getKey().substring(p.length()).split("/");
            String[] v = e.getValue().split("\\|", -1);
            out.add(new Done(LocalDate.parse(k[0]), k[1], v[0], v[1].isEmpty() ? null : LocalDate.parse(v[1]), v[2]));
        }
        return out;
    }

    /** true while a suspension of this president runs on {@code day} (no chair powers, no temptations) */
    public static boolean suspended(SaveGame game, String bodyId, String who, LocalDate day) {
        for (Done d : history(game, bodyId, who)) {
            if (SUSPENSION.equals(d.kind()) && d.until() != null && !day.isBefore(d.day()) && day.isBefore(d.until())) {
                return true;
            }
        }
        return false;
    }

    /** true once a court case ended this man's career in office: he may never stand for the chair again */
    public static boolean barred(SaveGame game, String bodyId, String who) {
        for (Done d : history(game, bodyId, who)) {
            if (COURT_CASE.equals(d.kind())) {
                return true;
            }
        }
        return false;
    }

    /** true while a players' strike of this president's tenure runs on {@code day} */
    public static boolean strikeOn(SaveGame game, String bodyId, String who, LocalDate day) {
        for (Done d : history(game, bodyId, who)) {
            if (STRIKE.equals(d.kind()) && d.until() != null && !day.isBefore(d.day()) && day.isBefore(d.until())) {
                return true;
            }
        }
        return false;
    }

    /** ASM-23b: the countries whose league players are on strike on {@code day} (the strike's detail is its country) */
    public static java.util.Set<String> strikeCountries(SaveGame game, LocalDate day) {
        java.util.Set<String> out = new java.util.TreeSet<>();
        for (Map.Entry<String, String> e : PoliticsState.read(game).consequences().entrySet()) {
            String[] k = e.getKey().split("/");
            String[] v = e.getValue().split("\\|", -1);
            if (k.length == 4 && STRIKE.equals(v[0]) && !v[1].isEmpty() && !v[2].isEmpty()
                    && !day.isBefore(LocalDate.parse(k[2])) && day.isBefore(LocalDate.parse(v[1]))) {
                out.add(v[2]);
            }
        }
        return out;
    }

    /** ASM-23b: the most times a strike may put one match off before it is played (the country's row; 0 = none) */
    public static int strikeCap(String country, LocalDate day) {
        for (Rule r : available(country, day)) {
            if (STRIKE.equals(r.kind())) {
                return r.strikeCap();
            }
        }
        return 0;
    }

    /** ASM-23b: the row of a club's country that sets what its bankruptcy steps do (null when none) */
    private static Rule bankruptcyRule(Club club, LocalDate day) {
        String country = club == null || club.getCountry() == null ? null : club.getCountry().getDataId();
        for (Rule r : available(country, day)) {
            if (BANKRUPTCY.equals(r.kind())) {
                return r;
            }
        }
        return null;
    }

    /** ASM-23b: true when the club's step has reached the row's credit end: the bank's facility is withdrawn (player and AI alike) */
    public static boolean creditEnded(SaveGame game, Club club) {
        return game != null && game.getGameDate() != null && creditEnded(game, club, game.getGameDate().toLocalDate());
    }

    public static boolean creditEnded(SaveGame game, Club club, LocalDate day) {
        if (game == null || club == null || club.getDataId() == null || day == null) {
            return false;
        }
        int step = step(game, club.getDataId());
        Rule r = step <= 0 ? null : bankruptcyRule(club, day);
        return r != null && r.creditEndsAtStep() > 0 && step >= r.creditEndsAtStep();
    }

    /** ASM-23b: the club page's line for a club in trouble, with its why; null for a sound club */
    public static String administrationLine(SaveGame game, Club club) {
        if (game == null || club == null || club.getDataId() == null) {
            return null;
        }
        int step = step(game, club.getDataId());
        if (step <= 0) {
            return null;
        }
        String since = game.getWorld().get(STEP_SINCE + club.getDataId());
        String why = LanguageModLoader.format("asm23b_admin_why", step,
                since == null ? "" : GameFormat.mediumDate(LocalDate.parse(since)));
        return LanguageModLoader.format(creditEnded(game, club) ? "asm23b_admin_credit" : "asm23b_admin", why);
    }

    /** a club's bankruptcy step (0 = sound) */
    public static int step(SaveGame game, String clubDataId) {
        String v = game.getWorld().get(STEP_KEY + clubDataId);
        return v == null ? 0 : Integer.parseInt(v);
    }

    // ------------------------------------------------------------------------------------------------ the day

    /**
     * Called the day something came out about a president: reads the rows for the country, fires those whose ledger and
     * draw hold, applies them and sends the letters. At most one removal a day. Returns the messages sent.
     */
    public static List<Message> after(SaveGame game, LivingHistoryData data, Body body, Office pres, String country,
            String who, LocalDate today, RandomSource rng, MessageManager messages) {
        List<Message> sent = new ArrayList<>();
        List<Exposure.Landed> landed = Exposure.landed(game, body.id(), who);
        if (landed.isEmpty() || !landed.get(landed.size() - 1).day().equals(today)) {
            return sent;
        }
        List<Done> past = history(game, body.id(), who);
        for (Rule r : available(country, today)) {
            int count = 0;
            LocalDate since = null;
            for (Exposure.Landed l : landed) {
                boolean in = !l.day().isBefore(today.minusDays(Math.round(r.withinYears() * 365.25)))
                        && (r.channel() == null || r.channel().equals(l.channel()));
                if (in) {
                    count++;
                    since = since == null ? l.day() : since;
                }
            }
            if (count < r.landed() || cooling(past, r, today)
                    || rng.fork("con:" + r.id() + ":" + today).nextDouble() >= r.chance()) {
                continue;
            }
            boolean removed = apply(game, data, body, pres, country, who, today, rng, r, count, since, sent, messages);
            past = history(game, body.id(), who);
            if (removed) {
                break;
            }
        }
        return sent;
    }

    private static boolean cooling(List<Done> past, Rule r, LocalDate today) {
        for (Done d : past) {
            if (d.ruleId().equals(r.id()) && d.day().isAfter(today.minusDays(Math.round(r.cooldownYears() * 365.25)))) {
                return true;
            }
        }
        return false;
    }

    /** applies a row; true when it removed the president from his chair */
    private static boolean apply(SaveGame game, LivingHistoryData data, Body body, Office pres, String country,
            String who, LocalDate today, RandomSource rng, Rule r, int count, LocalDate since, List<Message> sent,
            MessageManager messages) {
        boolean player = Presidency.CAST_PLAYER.equals(who);
        String detail = "";
        String clubName = "";
        LocalDate until = r.months() > 0 ? today.plusMonths(r.months()) : null;
        boolean removes = NORMALISATION.equals(r.kind()) || COURT_CASE.equals(r.kind());
        if (BANKRUPTCY.equals(r.kind())) {
            Club club = pickClub(game, country, rng.fork("con:club:" + r.id() + ":" + today));
            if (club == null) {
                return false;
            }
            int step = bankrupt(game, club, r, today, sent, messages);
            detail = club.getDataId() + ":" + step;
            clubName = club.getName();
        } else if (STRIKE.equals(r.kind())) {
            detail = country == null ? "" : country;
        }
        PoliticsState.of(game).consequences().put(prefix(body.id(), who) + today + "/" + r.id(),
                r.kind() + "|" + (until == null ? "" : until) + "|" + detail);
        if (r.mandateLoss() > 0 && player) {
            Mandate.nudge(game, body.id(), who, -r.mandateLoss());
        }
        if (removes && OfficeHolders.replace(game, data, body, pres, today, rng.fork("con:heir:" + today)) != null) {
            if (player) {
                PoliticsState.of(game).presidencies().remove(Presidency.key(body.id(), pres.id()));
                Mandate.endTerm(game, body.id());
            }
        } else {
            removes = false;
        }
        String channel = r.channel() == null ? Exposure.CHECK : OfficeHolders.word("asm22_channel_", r.channel());
        String why = LanguageModLoader.format("asm23_why", count, channel, GameFormat.mediumDate(since));
        String key = "asm23_" + r.kind() + "_";
        List<Message> out = new ArrayList<>();
        if (player) {
            String text = LanguageModLoader.format(key + "text", Bodies.nameOf(data, body, today), clubName,
                    until == null ? "" : GameFormat.mediumDate(until)) + "\n\n" + why;
            out.add(Presidency.letter(MSG, body.id(), LanguageModLoader.format(key + "title", Bodies.nameOf(data, body, today)), text,
                    r.kind(), today));
            out.add(Presidency.letter(MSG_PRESS, body.id(), LanguageModLoader.format("asm23_press_title", Bodies.nameOf(data, body, today)),
                    LanguageModLoader.format(key + "press", Bodies.nameOf(data, body, today), clubName, ""), r.kind(), today));
        } else {
            out.add(Presidency.letter(MSG_PRESS, body.id(), LanguageModLoader.format("asm23_press_title", Bodies.nameOf(data, body, today)),
                    LanguageModLoader.format(key + "press_ai", Bodies.nameOf(data, body, today), clubName, who), r.kind(), today));
        }
        sent.addAll(out);
        if (messages != null) {
            out.forEach(messages::deliverMessage);
        }
        return removes;
    }

    /**
     * ASM-23b: a step of administration changes the books: the creditors seize a share of a positive balance, and from
     * the row's step the bank withdraws the facility (the budget's overdraft limit, so no club can spend into debt).
     * The player's club gets a letter with the why; an AI club's books change the same way (D31).
     */
    public static int bankrupt(SaveGame game, Club club, Rule r, LocalDate today, List<Message> sent,
            MessageManager messages) {
        int step = step(game, club.getDataId()) + 1;
        game.getWorld().put(STEP_KEY + club.getDataId(), String.valueOf(step));
        game.getWorld().put(STEP_SINCE + club.getDataId(), today.toString());
        if (club.getClubBalance() != null && club.getClubBalance().signum() > 0 && r.seizeShare() > 0) {
            club.setClubBalance(club.getClubBalance().subtract(
                    club.getClubBalance().multiply(java.math.BigDecimal.valueOf(r.seizeShare()))
                            .setScale(0, java.math.RoundingMode.HALF_UP)));
        }
        if (creditEnded(game, club, today) && club.getBudget() != null) {
            club.getBudget().setFacilityLimit(java.math.BigDecimal.ZERO);
        }
        Club mine = game.getCurrentClub();
        if (mine != null && mine.getId() != null && mine.getId().equals(club.getId())) {
            Message m = Presidency.letter(MSG_ADMIN, club.getName(), LanguageModLoader.format("asm23b_admin_title", club.getName()),
                    administrationLine(game, club), club.getDataId(), today);
            sent.add(m);
            if (messages != null) {
                messages.deliverMessage(m);
            }
        }
        return step;
    }

    /** a seeded club of the country that is not yet wound up (step below 2), or null */
    private static Club pickClub(SaveGame game, String country, RandomSource rng) {
        List<Club> pool = new ArrayList<>();
        for (Club c : game.getAllClubs()) {
            if (c != null && c.getDataId() != null && c.getCountry() != null && c.getCountry().getDataId() != null
                    && c.getCountry().getDataId().equals(country) && step(game, c.getDataId()) < 2) {
                pool.add(c);
            }
        }
        return pool.isEmpty() ? null : pool.get(rng.nextInt(pool.size()));
    }
}
