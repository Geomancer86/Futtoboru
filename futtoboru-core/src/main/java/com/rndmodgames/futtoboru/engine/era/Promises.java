package com.rndmodgames.futtoboru.engine.era;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * ASM-07 (D89, AUTHORITY_POLITICS): the promise ledger. A promise made through {@link Lobby} (the player's or an AI
 * chair's) gets a due date and a condition read from game state; on its day it is kept or broken, the bloc's trust in
 * the chair moves ({@link BlocVote#setTrust}) and a broken one is written up by the press. Entries live in the save's
 * blocs map ({@code pledge/<body>/<group>/<day>}), so an old save with none simply has an empty ledger. All numbers are
 * placeholders (D30); the AI's keeping is a seeded draw (RandomSource only); no body, country or year is named (D80).
 */
public final class Promises {

    public static final String MSG_BROKEN = "PROMISE_BROKEN";
    static final String PREFIX = "pledge/";
    /** days from the promise to its due day */
    static final int DUE_DAYS = 365;
    static final double KEPT_TRUST = 0.10;
    static final double BROKEN_TRUST = -0.25;
    /** the AI chair keeps a promise with this chance at no trust, more with trust */
    static final double AI_KEEP_BASE = 0.35;
    static final double AI_KEEP_PER_TRUST = 0.5;

    public enum Status { OPEN, KEPT, BROKEN }

    /** one promise: who it was made to, by whom (player's seat or an AI chair), when due, the Standing it must hold */
    public record Pledge(String body, String group, String kind, LocalDate made, LocalDate due, boolean player,
            int standing, Status status) {
    }

    private Promises() {
    }

    /** writes a promise into the ledger; the player's must keep its Standing at least where it is now */
    public static void record(SaveGame game, String body, String group, String kind, LocalDate day, boolean player) {
        int standing = player ? Delegate.standing(game).points() : 0;
        put(game, new Pledge(body, group, kind, day, day.plusDays(DUE_DAYS), player, standing, Status.OPEN));
    }

    private static void put(SaveGame game, Pledge p) {
        game.getBlocs().put(PREFIX + p.body() + "/" + p.group() + "/" + p.made(), p.due() + "|" + p.status().name() + "|"
                + (p.player() ? "p" : "a") + "|" + p.standing() + "|" + p.kind());
    }

    /** every pledge in the ledger of {@code body}, oldest first; a damaged row is skipped */
    public static List<Pledge> ledger(SaveGame game, String body) {
        List<Pledge> out = new ArrayList<>();
        if (game == null) {
            return out;
        }
        for (Map.Entry<String, String> e : new TreeMap<>(game.getBlocs()).entrySet()) {
            String[] k = e.getKey().split("/");
            String[] v = e.getValue().split("\\|");
            if (!e.getKey().startsWith(PREFIX) || k.length != 4 || v.length != 5 || !k[1].equals(body)) {
                continue;
            }
            try {
                out.add(new Pledge(k[1], k[2], v[4], LocalDate.parse(k[3]), LocalDate.parse(v[0]), "p".equals(v[2]),
                        Integer.parseInt(v[3]), Status.valueOf(v[1])));
            } catch (RuntimeException ex) {
                // skip a row we cannot read
            }
        }
        return out;
    }

    /** the condition of a promise on its due day: the player's Standing held, an AI chair's a seeded draw by trust */
    static boolean kept(SaveGame game, Pledge p, RandomSource rng) {
        if (p.player()) {
            return Delegate.standing(game).points() >= p.standing();
        }
        double chance = AI_KEEP_BASE + AI_KEEP_PER_TRUST * BlocVote.trust(game, p.body(), p.group());
        return rng.fork("pledge:" + p.body() + ":" + p.group() + ":" + p.made()).nextDouble() < chance;
    }

    /**
     * Settles the promises of {@code body} that fall due on or before {@code today}: trust moves, and a broken one
     * returns its press story. Idempotent: a settled promise is never settled twice.
     */
    public static List<Message> settle(SaveGame game, String body, LocalDate today, RandomSource rng) {
        List<Message> news = new ArrayList<>();
        for (Pledge p : ledger(game, body)) {
            if (p.status() != Status.OPEN || p.due().isAfter(today)) {
                continue;
            }
            boolean ok = kept(game, p, rng);
            BlocVote.setTrust(game, body, p.group(),
                    BlocVote.trust(game, body, p.group()) + (ok ? KEPT_TRUST : BROKEN_TRUST));
            put(game, new Pledge(p.body(), p.group(), p.kind(), p.made(), p.due(), p.player(), p.standing(),
                    ok ? Status.KEPT : Status.BROKEN));
            if (!ok) {
                news.add(story(p, today));
            }
        }
        return news;
    }

    private static Message story(Pledge p, LocalDate day) {
        String group = BlocVote.groupName(p.group(), p.kind());
        Message m = new Message();
        m.setCategory(MessageCategory.AUTHORITY);
        m.setMessageType(MSG_BROKEN);
        m.setSender(p.body());
        m.setPriority(MessagePriority.NORMAL);
        m.setTitle(LanguageModLoader.format("asm_promise_news_title", group));
        String key;
        if (p.player()) {
            key = "asm_promise_news_player";
        } else {
            key = "asm_promise_news_chair";
        }
        m.setPlainTextMessage(LanguageModLoader.format(key, group, com.rndmodgames.localization.GameFormat.mediumDate(p.made())));
        m.setMessageTime(day.atStartOfDay());
        m.setActionData(p.body() + "|" + day);
        m.setIsRead(false);
        m.setIsDeleted(false);
        return m;
    }

    /** the "why" lines of the Authorities page for a body: one per promise, open or settled ("id|text") */
    public static List<String> lines(SaveGame game, String body) {
        List<String> out = new ArrayList<>();
        for (Pledge p : ledger(game, body)) {
            String key = "asm_promise_" + p.status().name().toLowerCase(java.util.Locale.ROOT);
            out.add("promise-" + p.group() + "-" + p.made() + "|" + LanguageModLoader.format(key,
                    BlocVote.groupName(p.group(), p.kind()), com.rndmodgames.localization.GameFormat.mediumDate(p.made()),
                    com.rndmodgames.localization.GameFormat.mediumDate(p.due())));
        }
        return out;
    }
}
