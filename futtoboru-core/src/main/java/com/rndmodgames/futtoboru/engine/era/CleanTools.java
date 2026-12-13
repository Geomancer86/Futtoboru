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
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * ASM-24 (D89, AUTHORITY_POLITICS 8): the clean tools of a president: open accounts, an independent referees' body, a
 * fair tender, club licensing ({@code politics/clean_tools.json}: dated, per country, placeholder numbers, D30). A
 * tool costs standing now (mandate points) and cleans the books a little at once ({@code exposureCut}); once its
 * {@code paybackMonths} have run it pays back mandate and the groups' trust and, from then on, covers its risk channel:
 * {@link #cover} cuts the chance that what was taken on that channel comes out ({@link Exposure#settle}). The chair is
 * offered the next undecided tool of his country on the first of a month by a seeded draw ({@code clean:<body>:<month>},
 * a letter with the cost and the payback in words, Adopt / Decline); an AI president (a generated holder) takes it by his
 * traits' chance ({@code rules/clean-tools.json}, D31). State: {@link PoliticsState#cleanTools()}. No person is named
 * in data or text (D89); no body, country or year is named here (D80).
 */
public final class CleanTools {

    public static final String MSG_OFFER = "ASM_CLEAN_OFFER";
    public static final String MSG_PAYBACK = "ASM_CLEAN_PAYBACK";

    public static final String OPEN = "open";
    public static final String ADOPTED = "adopted";
    public static final String DECLINED = "declined";
    public static final String LAPSED = "lapsed";
    /** the answered letter's line: this + the offer's status */
    private static final String COST_KEY = "asm24_cost_";
    public static final String DONE_KEY = "asm24_done_";

    /** one tool row: what it costs now, what it covers, what it pays back after {@code paybackMonths} */
    public record Tool(String id, String kind, String channel, int costMandate, double exposureCut, double cover,
            int paybackMonths, int paybackMandate, double paybackTrust, int costPence, String country, int from,
            int to) {

        boolean holds(String forCountry, int year) {
            return year >= from && year <= to && (country == null || country.equals(forCountry));
        }
    }

    /** a tool's record for a president as saved */
    public record Entry(String key, String bodyId, String who, String toolId, String status, LocalDate offered,
            LocalDate statusDay, LocalDate paid) {

        static Entry decode(String key, String v) {
            String[] k = key.split("/");
            String[] p = v == null ? new String[0] : v.split("\\|", -1);
            if (k.length < 3 || p.length < 4) {
                return null;
            }
            return new Entry(key, k[0], k[1], k[2], p[0], LocalDate.parse(p[1]), p[2].isEmpty() ? null : LocalDate.parse(p[2]),
                    p[3].isEmpty() ? null : LocalDate.parse(p[3]));
        }

        String encode() {
            return status + "|" + offered + "|" + (statusDay == null ? "" : statusDay) + "|" + (paid == null ? "" : paid);
        }

        Entry with(String s, LocalDate day, LocalDate paidDay) {
            return new Entry(key, bodyId, who, toolId, s, offered, day, paidDay);
        }
    }

    record Table(double offerChance, int replyDays, Map<String, Double> aiAdopt, double coverCap) {
    }

    private static List<Tool> shipped;
    private static Table table;

    private CleanTools() {
    }

    private static synchronized List<Tool> tools() {
        if (shipped == null) {
            shipped = new ArrayList<>();
            try (InputStream in = CleanTools.class.getClassLoader()
                    .getResourceAsStream("gamedata/core/politics/clean_tools.json")) {
                if (in != null) {
                    JsonValue root = new JsonReader().parse(new InputStreamReader(in, StandardCharsets.UTF_8));
                    for (JsonValue r = root.child; r != null; r = r.next) {
                        shipped.add(new Tool(r.getString("id"), r.getString("kind"), r.getString("channel"),
                                r.getInt("costMandate", 0), r.getDouble("exposureCut", 0), r.getDouble("cover", 0),
                                r.getInt("paybackMonths", 12), r.getInt("paybackMandate", 0),
                                r.getDouble("paybackTrust", 0), r.getInt("costPence", 0), r.getString("country", null),
                                r.getInt("from", Integer.MIN_VALUE), r.getInt("to", Integer.MAX_VALUE)));
                    }
                }
            } catch (IOException e) {
                // an unreadable file offers no tool
            }
        }
        return shipped;
    }

    static synchronized Table data() {
        if (table == null) {
            Map<String, Double> ai = new LinkedHashMap<>();
            Table t = new Table(0, 28, ai, 0.9);
            try (InputStream in = CleanTools.class.getClassLoader().getResourceAsStream("rules/clean-tools.json")) {
                if (in != null) {
                    JsonValue r = new JsonReader().parse(new InputStreamReader(in, StandardCharsets.UTF_8));
                    for (JsonValue v = r.get("aiAdopt") == null ? null : r.get("aiAdopt").child; v != null; v = v.next) {
                        ai.put(v.name, v.asDouble());
                    }
                    t = new Table(r.getDouble("offerChance", 0.5), r.getInt("replyDays", 28), ai,
                            r.getDouble("coverCap", 0.9));
                }
            } catch (IOException e) {
                // keep the empty table: nothing is offered
            }
            table = t;
        }
        return table;
    }

    /** the tools on the table for a country on a day, in file order */
    public static List<Tool> available(String country, LocalDate day) {
        List<Tool> out = new ArrayList<>();
        for (Tool t : tools()) {
            if (t.holds(country, day.getYear())) {
                out.add(t);
            }
        }
        return out;
    }

    static Tool byId(String id) {
        for (Tool t : tools()) {
            if (t.id().equals(id)) {
                return t;
            }
        }
        return null;
    }

    // ------------------------------------------------------------------------------------------------ the state

    private static String key(String bodyId, String who, String toolId) {
        return bodyId + "/" + Mandate.part(who) + "/" + toolId;
    }

    private static String whoOf(String part) {
        return part.startsWith(PoliticsState.AI_PREFIX) ? part.substring(PoliticsState.AI_PREFIX.length())
                : Presidency.CAST_PLAYER;
    }

    /** every record of a president, in tool order */
    public static List<Entry> entries(SaveGame game, String bodyId, String who) {
        List<Entry> out = new ArrayList<>();
        String p = bodyId + "/" + Mandate.part(who) + "/";
        for (Map.Entry<String, String> e : PoliticsState.read(game).cleanTools().subMap(p, p + '\uffff').entrySet()) {
            Entry x = Entry.decode(e.getKey(), e.getValue());
            if (x != null) {
                out.add(x);
            }
        }
        return out;
    }

    public static Entry entry(SaveGame game, String key) {
        return key == null ? null : Entry.decode(key, PoliticsState.read(game).cleanTools().get(key));
    }

    public static boolean adopted(SaveGame game, String bodyId, String who, String toolId) {
        Entry e = entry(game, key(bodyId, who, toolId));
        return e != null && ADOPTED.equals(e.status());
    }

    /** the share of a channel's risk the president's matured tools take away (0..the data's cap) */
    public static double cover(SaveGame game, String bodyId, String who, String channel, LocalDate day) {
        double sum = 0;
        for (Entry e : entries(game, bodyId, who)) {
            Tool t = byId(e.toolId());
            if (t != null && ADOPTED.equals(e.status()) && t.channel().equals(channel) && matured(e, t, day)) {
                sum += t.cover();
            }
        }
        return Math.min(data().coverCap(), sum);
    }

    private static boolean matured(Entry e, Tool t, LocalDate day) {
        return e.statusDay() != null && !day.isBefore(e.statusDay().plusMonths(t.paybackMonths()));
    }

    // ------------------------------------------------------------------------------------------------ the offer

    public static boolean owns(Message letter) {
        return letter != null && MSG_OFFER.equals(letter.getMessageType());
    }

    public static Entry offer(SaveGame game, Message letter) {
        return owns(letter) && letter.getActionData() instanceof String s ? entry(game, s) : null;
    }

    public static boolean answered(SaveGame game, Message letter) {
        Entry e = offer(game, letter);
        return e == null || !OPEN.equals(e.status());
    }

    /** the words of a tool's cost: 1 a little, 2 some, 3 a good deal of standing */
    static int level(int points) {
        return points <= 3 ? 1 : points <= 5 ? 2 : 3;
    }

    private static String offerText(String bodyName, Tool t, String country, LocalDate day) {
        return LanguageModLoader.format("asm24_offer_text", bodyName, OfficeHolders.word("asm24_kind_", t.kind())) + "\n\n"
                + LanguageModLoader.getValue(COST_KEY + level(t.costMandate())) + "\n"
                + (t.costPence() > 0 ? LanguageModLoader.format("asm24_cost_books", costText(t, country, day)) + "\n" : "")
                + LanguageModLoader.format("asm24_payback", t.paybackMonths(),
                        OfficeHolders.word("asm22_channel_", t.channel()));
    }

    /**
     * The day's step for a president ({@code who} = "player" or a generated AI holder's name): an offer past its reply day
     * lapses; a tool that has run its months pays back (mandate, the groups' trust, a letter for the player); on the
     * first of a month the chair is offered the next undecided tool of his country (the player by letter, an AI president
     * decides at once by his traits). Returns the messages sent.
     */
    public static List<Message> daily(SaveGame game, String bodyId, String bodyName, String country, String who,
            LocalDate today, RandomSource rng, MessageManager messages) {
        List<Message> sent = new ArrayList<>();
        boolean player = Presidency.CAST_PLAYER.equals(who);
        boolean open = false;
        for (Entry e : entries(game, bodyId, who)) {
            Tool t = byId(e.toolId());
            if (OPEN.equals(e.status())) {
                if (today.isAfter(e.offered().plusDays(data().replyDays()))) {
                    PoliticsState.of(game).cleanTools().put(e.key(), e.with(LAPSED, today, null).encode());
                } else {
                    open = true;
                }
            } else if (ADOPTED.equals(e.status()) && e.paid() == null && t != null && matured(e, t, today)) {
                PoliticsState.of(game).cleanTools().put(e.key(), e.with(ADOPTED, e.statusDay(), today).encode());
                Mandate.nudge(game, bodyId, who, t.paybackMandate());
                trust(game, bodyId, t.paybackTrust());
                if (player) {
                    Message m = Presidency.letter(MSG_PAYBACK, bodyId,
                            LanguageModLoader.format("asm24_payback_title", bodyName),
                            LanguageModLoader.format("asm24_payback_text", bodyName,
                                    OfficeHolders.word("asm24_kind_", t.kind()),
                                    GameFormatDate.of(e.statusDay()))
                                    + "\n" + LanguageModLoader.format("mandate_now", Mandate.words(Mandate.stars(game, bodyId, who))),
                            e.key(), today);
                    sent.add(m);
                    if (messages != null) {
                        messages.deliverMessage(m);
                    }
                }
            }
        }
        if (open || today.getDayOfMonth() != 1 || Consequences.suspended(game, bodyId, who, today)) {
            return sent;
        }
        Tool next = null;
        for (Tool t : available(country, today)) {
            if (!PoliticsState.read(game).cleanTools().containsKey(key(bodyId, who, t.id()))) {
                next = t;
                break;
            }
        }
        RandomSource r = rng.fork("clean:" + bodyId + ":" + Mandate.part(who) + ":" + today.toString().substring(0, 7));
        if (next == null || r.nextDouble() >= data().offerChance()) {
            return sent;
        }
        String k = key(bodyId, who, next.id());
        Entry o = new Entry(k, bodyId, Mandate.part(who), next.id(), OPEN, today, null, null);
        PoliticsState.of(game).cleanTools().put(k, o.encode());
        if (!player) {
            if (r.nextDouble() < aiChance(game, bodyId, who)) {
                adopt(game, k, country, today);
            } else {
                decline(game, k, today);
            }
            return sent;
        }
        Message m = Presidency.letter(MSG_OFFER, bodyId, LanguageModLoader.format("asm24_offer_title", bodyName),
                offerText(bodyName, next, country, today), k, today);
        ReplyMarks.mark(m, today.plusDays(data().replyDays()));
        sent.add(m);
        if (messages != null) {
            messages.deliverMessage(m);
        }
        return sent;
    }

    /** an AI president's chance to adopt: the best of his traits' chances (the data's "other" for the rest) */
    static double aiChance(SaveGame game, String bodyId, String who) {
        double best = data().aiAdopt().getOrDefault("other", 0.0);
        for (String trait : PresidentTraits.of(game, bodyId, who)) {
            best = Math.max(best, data().aiAdopt().getOrDefault(trait, 0.0));
        }
        return best;
    }

    private static void trust(SaveGame game, String bodyId, double by) {
        if (by == 0) {
            return;
        }
        String p = "trust/" + bodyId + "/";
        for (String k : new ArrayList<>(game.getBlocs().keySet())) {
            if (k.startsWith(p)) {
                String group = k.substring(p.length());
                BlocVote.setTrust(game, bodyId, group, BlocVote.trust(game, bodyId, group) + by);
            }
        }
    }

    /**
     * ASMR-05: the cost of a tool in the money of the authority's country on {@code day} (the dated currency, at the
     * day's rate); pounds where the country has no money of its own then.
     */
    public static String costText(Tool t, String country, LocalDate day) {
        java.math.BigDecimal pounds = com.rndmodgames.futtoboru.engine.recruitment.Shortlists.pounds(t.costPence());
        com.rndmodgames.futtoboru.engine.finances.Currencies.Table table = com.rndmodgames.futtoboru.engine.finances.Currencies.table();
        String money = table == null || country == null ? null : table.countryCurrency(country, day);
        java.math.BigDecimal rate = money == null || com.rndmodgames.futtoboru.engine.finances.Amount.GBP.equals(money) ? null
                : com.rndmodgames.futtoboru.engine.finances.FxRates.rate(com.rndmodgames.futtoboru.engine.finances.Amount.GBP, money, day);
        if (rate == null) {
            return com.rndmodgames.futtoboru.engine.finances.Money.format(com.rndmodgames.futtoboru.engine.finances.Amount.gbp(pounds), day);
        }
        return com.rndmodgames.futtoboru.engine.finances.Money.format(com.rndmodgames.futtoboru.engine.finances.Amount
                .of(pounds.multiply(rate).setScale(2, java.math.RoundingMode.HALF_UP), money), day);
    }

    /** ASMR-05: engine pence the authority {@code bodyId} has spent from its own books on clean tools */
    public static long spent(SaveGame game, String bodyId) {
        String v = PoliticsState.read(game).authorityBooks().get(bodyId);
        return v == null ? 0 : Long.parseLong(v);
    }

    /** The authority pays from its own books, which have no floor here: nothing refuses an open tool for money. */
    public static String refusal(SaveGame game, String key) {
        return null;
    }

    /** Adopts an open tool: the cost now (mandate, and the club's money for the player), the risk on its channel cut at once. False when not open or he cannot pay. */
    public static boolean adopt(SaveGame game, String key, String country, LocalDate day) {
        Entry e = entry(game, key);
        Tool t = e == null ? null : byId(e.toolId());
        if (e == null || t == null || !OPEN.equals(e.status()) || refusal(game, key) != null) {
            return false;
        }
        String who = whoOf(e.who());
        if (t.costPence() > 0) { // ASMR-05: the authority's own books, never the player's club
            PoliticsState.of(game).authorityBooks().put(e.bodyId(), Long.toString(spent(game, e.bodyId()) + t.costPence()));
        }
        PoliticsState.of(game).cleanTools().put(key, e.with(ADOPTED, day, null).encode());
        Mandate.nudge(game, e.bodyId(), who, -t.costMandate());
        if (t.exposureCut() > 0) {
            Exposure.add(game, e.bodyId(), who, t.channel(), -t.exposureCut());
        }
        return true;
    }

    /** Declines an open tool: nothing changes. False when not open. */
    public static boolean decline(SaveGame game, String key, LocalDate day) {
        Entry e = entry(game, key);
        if (e == null || !OPEN.equals(e.status())) {
            return false;
        }
        PoliticsState.of(game).cleanTools().put(key, e.with(DECLINED, day, null).encode());
        return true;
    }

    /** a date in the language's medium form (kept apart so the class reads straight) */
    private static final class GameFormatDate {
        static String of(LocalDate d) {
            return com.rndmodgames.localization.GameFormat.mediumDate(d);
        }
    }
}
