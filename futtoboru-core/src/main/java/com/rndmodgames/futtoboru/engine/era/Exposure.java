package com.rndmodgames.futtoboru.engine.era;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData.Body;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData.Office;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * ASM-22 (D89, AUTHORITY_POLITICS 8): the exposure ledger. Once a month a president's selfish advisor ({@link Advisors},
 * ethic {@code selfish}) may bring him a temptation, one of the event kinds on the table for the body's country that
 * month ({@link Temptations#available}); the player gets it as a letter with the man's line (he hides the risk, Q-POL-5),
 * Accept or Decline. Accepting gives the kind's gain now (mandate points: the delegates owe him) and adds its exposure to
 * the kind's risk channel; declining costs nothing but the advisor's mood. Each month a seeded check per channel
 * ({@code exp:<channel>:<month>}) may bring the exposure out early; an accepted favour with a delay returns when it runs
 * out ("an accepted favour returns as an audit next year"), likelier the more is exposed on its channel. What comes out
 * is a letter with its why and a press item, costs mandate, and is recorded in {@link PoliticsState#exposed()}: the
 * heavier consequences (normalisation, suspension, the end of a career) read it in ASM-23. An AI president takes a
 * temptation by his advisor's law (D31), only a generated holder (a historical figure is never tied to one, Q5).
 * The player's wrongdoing is fiction and no person is named in the data (D89). Numbers are data
 * ({@code rules/exposure.json}, placeholder, D30); no body, country or year is named here (D80).
 */
public final class Exposure {

    public static final String MSG_OFFER = "ASM_TEMPT";
    public static final String MSG_EXPOSED = "ASM_EXPOSED";
    public static final String MSG_PRESS = "ASM_EXPOSED_PRESS";

    public static final String OPEN = "open";
    public static final String ACCEPTED = "accepted";
    public static final String DECLINED = "declined";
    public static final String LAPSED = "lapsed";
    /** how an exposure came out: a delayed favour returning, or a monthly check */
    public static final String LATE = "late";
    public static final String CHECK = "check";

    private static final String RESOURCE = "rules/exposure.json";
    private static final String PORTFOLIO_KEY = "asm15_portfolio_";
    private static final String LINE_KEY = "asm22_line_";
    private static final String GAIN_KEY = "asm22_gain_";
    /** the answered letter's line: this + the offer's status */
    public static final String DONE_KEY = "asm22_done_";
    private static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("yyyy-MM");
    /** ASMR-06 placeholder (D30): months after a refused temptation before the same president is tempted again */
    static final int REFUSED_COOLDOWN_MONTHS = 6;

    /** an offer as saved */
    public record Offer(String key, String bodyId, String who, String kindId, String portfolio, LocalDate day,
            String status, LocalDate statusDay) {

        static Offer decode(String key, String v) {
            if (v == null) {
                return null;
            }
            String[] p = v.split("\\|", -1);
            String[] k = key.split("/");
            if (p.length < 5 || k.length < 3) {
                return null;
            }
            return new Offer(key, k[0], k[1], p[0], p[1], LocalDate.parse(p[2]), p[3],
                    p[4].isEmpty() ? null : LocalDate.parse(p[4]));
        }

        String encode() {
            return kindId + "|" + portfolio + "|" + day + "|" + status + "|" + (statusDay == null ? "" : statusDay);
        }

        Offer with(String s, LocalDate d) {
            return new Offer(key, bodyId, who, kindId, portfolio, day, s, d);
        }

        public Temptations.Kind kind(String country) {
            for (Temptations.Kind k : Temptations.available(country, day)) {
                if (k.id().equals(kindId)) {
                    return k;
                }
            }
            return byId(kindId);
        }
    }

    /** what came out: the day, the channel, the kind, how ({@link #LATE} or {@link #CHECK}) and the day it was accepted */
    public record Landed(LocalDate day, String channel, String kindId, String how, LocalDate accepted) {
    }

    record Table(double offerChance, Map<String, Double> aiAccept, int gainStep, double checkPerPoint,
            double checkCap, double lateBase, double latePerPoint, double lateCap, int lossPerPoint, int replyDays,
            int declineMood) {
    }

    private static Table shipped;
    private static List<Temptations.Kind> every;

    private Exposure() {
    }

    static synchronized Table data() {
        if (shipped == null) {
            shipped = load();
        }
        return shipped;
    }

    private static Table load() {
        Map<String, Double> ai = new LinkedHashMap<>();
        try (InputStream in = Exposure.class.getClassLoader().getResourceAsStream(RESOURCE)) {
            if (in != null) {
                JsonValue r = new JsonReader().parse(new InputStreamReader(in, StandardCharsets.UTF_8));
                JsonValue a = r.get("aiAccept");
                for (JsonValue v = a == null ? null : a.child; v != null; v = v.next) {
                    ai.put(v.name, v.asDouble());
                }
                return new Table(r.getDouble("offerChance", 0.35), ai, r.getInt("gainStep", 2),
                        r.getDouble("checkPerPoint", 0.015), r.getDouble("checkCap", 0.5), r.getDouble("lateBase", 0.5),
                        r.getDouble("latePerPoint", 0.1), r.getDouble("lateCap", 0.95), r.getInt("lossPerPoint", 3),
                        r.getInt("replyDays", 14), r.getInt("declineMood", -1));
            }
        } catch (IOException e) {
            // an unreadable file offers nothing
        }
        return new Table(0, ai, 0, 0, 0, 0, 0, 0, 0, 14, 0);
    }

    private static synchronized Temptations.Kind byId(String id) {
        if (every == null) {
            every = Temptations.load("gamedata/core/politics/temptations.json");
        }
        for (Temptations.Kind k : every) {
            if (k.id().equals(id)) {
                return k;
            }
        }
        return null;
    }

    // ------------------------------------------------------------------------------------------------ the state

    private static String base(String bodyId, String who) {
        return bodyId + "/" + Mandate.part(who);
    }

    private static String sideOf(String who) {
        return Presidency.CAST_PLAYER.equals(who) ? Advisors.PLAYER : Advisors.AI;
    }

    /** the exposure points of a president on a channel */
    public static double on(SaveGame game, String bodyId, String who, String channel) {
        String v = PoliticsState.read(game).exposure().get(base(bodyId, who) + "/" + channel);
        return v == null ? 0 : Double.parseDouble(v);
    }

    static void add(SaveGame game, String bodyId, String who, String channel, double delta) {
        double now = Math.max(0, on(game, bodyId, who, channel) + delta);
        String k = base(bodyId, who) + "/" + channel;
        if (now <= 0) {
            PoliticsState.of(game).exposure().remove(k);
        } else {
            PoliticsState.of(game).exposure().put(k, String.valueOf(now));
        }
    }

    /** an advisor's mood (0 when never crossed) */
    public static int mood(SaveGame game, String side, String bodyId, String portfolio) {
        String v = PoliticsState.read(game).advisorMoods().get(side + "/" + bodyId + "/" + portfolio);
        return v == null ? 0 : Integer.parseInt(v);
    }

    /** the offer of a key, or null */
    public static Offer offer(SaveGame game, String key) {
        return key == null ? null : Offer.decode(key, PoliticsState.read(game).temptations().get(key));
    }

    /** the offer a letter carries, or null */
    public static Offer offer(SaveGame game, Message letter) {
        return owns(letter) && letter.getActionData() instanceof String s ? offer(game, s) : null;
    }

    /** ASM-23's hook: everything that came out about a president, oldest first */
    public static List<Landed> landed(SaveGame game, String bodyId, String who) {
        List<Landed> out = new ArrayList<>();
        String prefix = base(bodyId, who) + "/";
        for (Map.Entry<String, String> e : PoliticsState.read(game).exposed().subMap(prefix, prefix + '￿').entrySet()) {
            String[] k = e.getKey().substring(prefix.length()).split("/");
            String[] v = e.getValue().split("\\|", -1);
            out.add(new Landed(LocalDate.parse(k[0]), k[1], v[0], v[1], v[2].isEmpty() ? null : LocalDate.parse(v[2])));
        }
        return out;
    }

    // ------------------------------------------------------------------------------------------------ the offer

    /** the first selfish advisor a side holds in a body (portfolio order), or null */
    static Map.Entry<String, Advisors.Advisor> tempter(SaveGame game, String side, String bodyId) {
        for (Map.Entry<String, Advisors.Advisor> e : Advisors.held(game, side, bodyId).entrySet()) {
            if ("selfish".equals(e.getValue().ethic())) {
                return e;
            }
        }
        return null;
    }

    /**
     * The month's temptation for a president ({@code who} = "player" or an AI holder's name): when his selfish advisor
     * draws one ({@code exp:offer:<body>:<who>:<month>}), a kind on the table for the country is picked and recorded.
     * The player gets the letter; an AI president decides at once by his advisor's law. Null when none is offered.
     */
    public static Message monthly(SaveGame game, String bodyId, String bodyName, String country, String who,
            LocalDate today, RandomSource rng, MessageManager messages) {
        String side = sideOf(who);
        Map.Entry<String, Advisors.Advisor> man = tempter(game, side, bodyId);
        String key = base(bodyId, who) + "/" + today.format(MONTH);
        if (man == null || PoliticsState.read(game).temptations().containsKey(key) || coolingDown(game, bodyId, who, today)) {
            return null;
        }
        List<Temptations.Kind> table = Temptations.available(country, today);
        RandomSource r = rng.fork("exp:offer:" + bodyId + ":" + Mandate.part(who) + ":" + today.format(MONTH));
        if (table.isEmpty() || r.nextDouble() >= data().offerChance()) {
            return null;
        }
        Temptations.Kind k = table.get(r.nextInt(table.size()));
        Offer o = new Offer(key, bodyId, Mandate.part(who), k.id(), man.getKey(), today, OPEN, null);
        PoliticsState.of(game).temptations().put(key, o.encode());
        if (Advisors.AI.equals(side)) {
            double chance = data().aiAccept().getOrDefault(man.getValue().law(), 0.0);
            boolean takes = r.nextDouble() < chance;
            if (takes) {
                accept(game, key, country, today);
            } else {
                decline(game, key, today);
            }
            return null;
        }
        Message m = Presidency.letter(MSG_OFFER, bodyId, LanguageModLoader.format("asm22_offer_title", bodyName),
                offerText(game, o, man.getValue(), k), key, today);
        ReplyMarks.mark(m, today.plusDays(data().replyDays()));
        if (messages != null) {
            messages.deliverMessage(m);
        }
        return m;
    }

    /** ASMR-06: true when this president refused (declined or let lapse) a temptation within the cool-down */
    static boolean coolingDown(SaveGame game, String bodyId, String who, LocalDate today) {
        String prefix = base(bodyId, who) + "/";
        for (Map.Entry<String, String> e : PoliticsState.read(game).temptations().entrySet()) {
            if (!e.getKey().startsWith(prefix)) {
                continue;
            }
            Offer o = Offer.decode(e.getKey(), e.getValue());
            if (o != null && DECLINED.equals(o.status()) && o.statusDay() != null
                    && today.isBefore(o.statusDay().plusMonths(REFUSED_COOLDOWN_MONTHS))) {
                return true;
            }
        }
        return false;
    }

    static String kindWord(String kind) {
        return OfficeHolders.word("asm22_kind_", kind);
    }

    private static String offerText(SaveGame game, Offer o, Advisors.Advisor man, Temptations.Kind k) {
        StringBuilder t = new StringBuilder(LanguageModLoader.format("asm22_offer_text", man.name(),
                LanguageModLoader.getValue(PORTFOLIO_KEY + o.portfolio())));
        t.append("\n\n\"").append(LanguageModLoader.getValue(LINE_KEY + man.law())).append("\"");
        t.append("\n\n").append(LanguageModLoader.format("asm22_offer_kind", kindWord(k.kind())));
        t.append("\n").append(LanguageModLoader.getValue(GAIN_KEY + gainLevel(k.gain())));
        if (mood(game, Advisors.PLAYER, o.bodyId(), o.portfolio()) < 0) {
            t.append("\n").append(LanguageModLoader.getValue("asm22_mood_sour"));
        }
        return t.toString();
    }

    /** 1-3: a little, some, a good deal */
    static int gainLevel(double gain) {
        return gain <= 2 ? 1 : gain <= 3 ? 2 : 3;
    }

    /**
     * Accepts an open offer: the gain now (mandate points), the exposure on the kind's channel, and a favour that returns
     * after the kind's delay. False when the offer is not open.
     */
    public static boolean accept(SaveGame game, String key, String country, LocalDate day) {
        Offer o = offer(game, key);
        if (o == null || !OPEN.equals(o.status())) {
            return false;
        }
        Temptations.Kind k = o.kind(country);
        PoliticsState.of(game).temptations().put(key, o.with(ACCEPTED, day).encode());
        if (k == null) {
            return true;
        }
        String who = whoOf(o.who());
        Mandate.nudge(game, o.bodyId(), who, (int) Math.round(k.gain() * data().gainStep()));
        add(game, o.bodyId(), who, k.channel(), k.exposure());
        long months = Math.round(k.delayYears() * 12);
        if (months > 0) {
            PoliticsState.of(game).exposureDue().put(base(o.bodyId(), who) + "/" + day.plusMonths(months) + "/" + k.id(),
                    day + "|" + k.channel() + "|" + k.exposure());
        }
        return true;
    }

    /** Declines an open offer: nothing but the advisor's mood. False when the offer is not open. */
    public static boolean decline(SaveGame game, String key, LocalDate day) {
        return close(game, key, DECLINED, day);
    }

    private static boolean close(SaveGame game, String key, String status, LocalDate day) {
        Offer o = offer(game, key);
        if (o == null || !OPEN.equals(o.status())) {
            return false;
        }
        PoliticsState.of(game).temptations().put(key, o.with(status, day).encode());
        String side = sideOf(whoOf(o.who()));
        String mk = side + "/" + o.bodyId() + "/" + o.portfolio();
        PoliticsState.of(game).advisorMoods().put(mk, String.valueOf(mood(game, side, o.bodyId(), o.portfolio())
                + data().declineMood()));
        return true;
    }

    private static String whoOf(String part) {
        return part.startsWith(PoliticsState.AI_PREFIX) ? part.substring(PoliticsState.AI_PREFIX.length())
                : Presidency.CAST_PLAYER;
    }

    // ------------------------------------------------------------------------------------------------ what comes out

    /**
     * The day's ledger for a president: an open offer past its reply day lapses (declined); each favour whose delay ran
     * out returns or stays quiet (a seeded draw from the channel's exposure); on the first of the month a seeded check
     * per channel may bring its exposure out. What comes out is a letter with its why, a press item and a loss of
     * mandate. Returns the messages sent.
     */
    public static List<Message> settle(SaveGame game, String bodyId, String bodyName, String who, LocalDate today,
            RandomSource rng, MessageManager messages) {
        List<Message> sent = new ArrayList<>();
        PoliticsState s = PoliticsState.read(game);
        String prefix = base(bodyId, who) + "/";
        for (Map.Entry<String, String> e : new ArrayList<>(s.temptations().subMap(prefix, prefix + '￿').entrySet())) {
            Offer o = Offer.decode(e.getKey(), e.getValue());
            if (o != null && OPEN.equals(o.status()) && today.isAfter(o.day().plusDays(data().replyDays()))) {
                close(game, e.getKey(), LAPSED, today);
            }
        }
        for (Map.Entry<String, String> e : new ArrayList<>(s.exposureDue().subMap(prefix, prefix + '￿').entrySet())) {
            String[] k = e.getKey().substring(prefix.length()).split("/");
            LocalDate due = LocalDate.parse(k[0]);
            if (due.isAfter(today)) {
                continue;
            }
            String[] v = e.getValue().split("\\|", -1);
            String channel = v[1];
            double points = Double.parseDouble(v[2]);
            double chance = Math.min(data().lateCap(),
                    data().lateBase() + data().latePerPoint() * on(game, bodyId, who, channel))
                    * (1 - CleanTools.cover(game, bodyId, who, channel, today)); // ASM-24
            boolean lands = rng.fork("exp:" + channel + ":" + today.format(MONTH) + ":" + e.getKey()).nextDouble() < chance;
            PoliticsState.of(game).exposureDue().remove(e.getKey());
            if (lands) {
                sent.addAll(land(game, bodyId, bodyName, who, channel, k[1], LATE, LocalDate.parse(v[0]), points, today,
                        messages));
            }
            add(game, bodyId, who, channel, -points);
        }
        if (today.getDayOfMonth() == 1) {
            for (Map.Entry<String, String> e : new ArrayList<>(s.exposure().subMap(prefix, prefix + '￿').entrySet())) {
                String channel = e.getKey().substring(prefix.length());
                double points = Double.parseDouble(e.getValue());
                double chance = Math.min(data().checkCap(), data().checkPerPoint() * points)
                        * (1 - CleanTools.cover(game, bodyId, who, channel, today)); // ASM-24
                if (rng.fork("exp:" + channel + ":" + today.format(MONTH) + ":" + e.getKey()).nextDouble() < chance) {
                    sent.addAll(land(game, bodyId, bodyName, who, channel, null, CHECK, null, points, today, messages));
                    add(game, bodyId, who, channel, -points);
                }
            }
        }
        return sent;
    }

    private static List<Message> land(SaveGame game, String bodyId, String bodyName, String who, String channel,
            String kindId, String how, LocalDate accepted, double points, LocalDate today, MessageManager messages) {
        PoliticsState.of(game).exposed().put(base(bodyId, who) + "/" + today + "/" + channel,
                (kindId == null ? "" : kindId) + "|" + how + "|" + (accepted == null ? "" : accepted));
        Mandate.nudge(game, bodyId, who, -(int) Math.round(points * data().lossPerPoint()));
        List<Message> out = new ArrayList<>();
        String channelWord = OfficeHolders.word("asm22_channel_", channel);
        if (Presidency.CAST_PLAYER.equals(who)) {
            Temptations.Kind k = kindId == null ? null : byId(kindId);
            String why = LATE.equals(how) && accepted != null
                    ? LanguageModLoader.format("asm22_why_late", GameFormat.mediumDate(accepted),
                            k == null ? kindId : kindWord(k.kind()))
                    : LanguageModLoader.format("asm22_why_check", channelWord);
            String text = LanguageModLoader.format("asm22_exposed_text", bodyName, channelWord) + "\n\n" + why + "\n"
                    + LanguageModLoader.format("mandate_now", Mandate.words(Mandate.stars(game, bodyId, who)));
            out.add(Presidency.letter(MSG_EXPOSED, bodyId,
                    LanguageModLoader.format("asm22_exposed_title", bodyName, channelWord), text, how, today));
            out.add(Presidency.letter(MSG_PRESS, bodyId, LanguageModLoader.format("asm22_press_title", bodyName),
                    LanguageModLoader.format("asm22_press_player", bodyName, channelWord), how, today));
        } else {
            out.add(Presidency.letter(MSG_PRESS, bodyId, LanguageModLoader.format("asm22_press_title", bodyName),
                    LanguageModLoader.format("asm22_press_ai", bodyName, who, channelWord), how, today));
        }
        if (messages != null) {
            out.forEach(messages::deliverMessage);
        }
        return out;
    }

    // ------------------------------------------------------------------------------------------------ the day

    /**
     * The day step of a body with a chair (from {@link Presidency#daily}): the president is the player when he holds it,
     * else the AI holder when he is a generated man (a historical figure is never tempted, Q5). On the first of the
     * month his selfish advisor may bring a temptation; every day the ledger is settled.
     */
    static List<Message> daily(SaveGame game, LivingHistoryData data, Body body, Office pres, boolean chair,
            LocalDate today, RandomSource rng, MessageManager messages) {
        List<Message> sent = new ArrayList<>();
        String who;
        if (chair) {
            who = Presidency.CAST_PLAYER;
        } else {
            OfficeHolders.Holder h = OfficeHolders.Holder.decode(game,
                    game.getOfficeHolders().get(OfficeHolders.key(body, pres)));
            if (h == null || !h.generated()) {
                return sent;
            }
            who = h.name();
        }
        if (today.getDayOfMonth() == 1 && !Consequences.suspended(game, body.id(), who, today)) {
            Country c = OfficeHolders.countryOf(data, body, today);
            Message m = monthly(game, body.id(), Bodies.nameOf(data, body, today), c == null ? null : c.getDataId(), who, today, rng,
                    messages);
            if (m != null) {
                sent.add(m);
            }
        }
        Country cc = OfficeHolders.countryOf(data, body, today);
        sent.addAll(CleanTools.daily(game, body.id(), Bodies.nameOf(data, body, today), cc == null ? null : cc.getDataId(), who, today, rng,
                messages)); // ASM-24
        if (game.getPolitics() != null) {
            sent.addAll(settle(game, body.id(), Bodies.nameOf(data, body, today), who, today, rng, messages));
            if (!sent.isEmpty()) { // ASM-23: what came out today may bring something down
                Country c = OfficeHolders.countryOf(data, body, today);
                sent.addAll(Consequences.after(game, data, body, pres, c == null ? null : c.getDataId(), who, today,
                        rng, messages));
            }
        }
        return sent;
    }

    // ------------------------------------------------------------------------------------------------ the letter

    public static boolean owns(Message letter) {
        return letter != null && MSG_OFFER.equals(letter.getMessageType());
    }

    /** true once the offer is accepted, declined or lapsed (ReplyMarks) */
    public static boolean answered(SaveGame game, Message letter) {
        Offer o = offer(game, letter);
        return o == null || !OPEN.equals(o.status());
    }

    /** the country whose temptations a body's offer reads */
    public static String countryOf(LivingHistoryData data, String bodyId, LocalDate day) {
        Body b = data == null ? null : data.body(bodyId);
        Country c = b == null ? null : OfficeHolders.countryOf(data, b, day);
        return c == null ? null : c.getDataId();
    }
}
