package com.rndmodgames.futtoboru.tables.inbox;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import com.rndmodgames.futtoboru.DumpStamp;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * REV-READ (FUT-07 card 35): a review dump that plays a career also writes twenty of the player's letters as the
 * player reads them, to {@code <dir>/<start>.html}: subject, sender (period role), date, body, reply state. The twenty
 * are one per letter kind (message type) first, then the latest. A raw key, "null", "{0}" or an empty body shows red.
 */
public final class ReviewLetters {

    /** How many letters a page carries. */
    public static final int MAX = 20;

    private static final Pattern RAW_KEY = Pattern.compile("\\b[a-z][a-z0-9]*(?:_[a-z0-9]+){1,}\\b");
    private static final Pattern BAD = Pattern.compile("\\bnull\\b|\\{\\d*\\}|\\$\\{");

    private ReviewLetters() {
    }

    /** Writes {@code dir/<start>.html}; returns the file. Never throws on a bad letter, it flags it. */
    public static Path write(SaveGame game, String start, Path dir) throws IOException {
        Files.createDirectories(dir);
        Path file = dir.resolve(start.replaceAll("[^A-Za-z0-9_-]+", "_") + ".html");
        String stamp = DumpStamp.line("ReviewLetters " + start, Map.of());
        Files.writeString(file, html(game, start).replace("<!--STAMP-->",
                "<pre class=\"stamp\">" + esc(stamp) + "</pre>"), java.nio.charset.StandardCharsets.UTF_8);
        return file;
    }

    /** The twenty letters: the latest of each message type (newest type first), then the latest of the rest. */
    static List<Message> pick(List<Message> all) {
        List<Message> live = new ArrayList<>();
        for (Message m : all) {
            if (m != null && !Boolean.TRUE.equals(m.getIsDeleted()) && !m.isScheduled()) {
                live.add(m);
            }
        }
        live.sort((a, b) -> time(b).compareTo(time(a)));
        Map<String, Message> perKind = new LinkedHashMap<>();
        for (Message m : live) {
            perKind.putIfAbsent(String.valueOf(m.getMessageType()), m);
        }
        List<Message> out = new ArrayList<>();
        for (Message m : perKind.values()) {
            if (out.size() < MAX) {
                out.add(m);
            }
        }
        for (Message m : live) {
            if (out.size() < MAX && !out.contains(m)) {
                out.add(m);
            }
        }
        out.sort((a, b) -> time(b).compareTo(time(a)));
        return out;
    }

    private static java.time.LocalDateTime time(Message m) {
        return m.getMessageTime() == null ? java.time.LocalDateTime.MIN : m.getMessageTime();
    }

    /** Problems of one letter's text: raw keys, "null", "{0}", an empty body. */
    static List<String> problems(String text) {
        List<String> out = new ArrayList<>();
        if (text == null || text.isBlank()) {
            out.add("empty");
            return out;
        }
        var k = RAW_KEY.matcher(text);
        while (k.find()) {
            out.add("raw key " + k.group());
        }
        var b = BAD.matcher(text);
        while (b.find()) {
            out.add(b.group());
        }
        return out;
    }

    private static String sender(Message m) {
        try {
            return MessageView.senderName(m);
        } catch (RuntimeException e) {
            return String.valueOf(m.getSender());
        }
    }

    private static String get(String key) {
        try {
            return LanguageModLoader.getValue(key);
        } catch (RuntimeException e) {
            return key;
        }
    }

    private static String date(Message m) {
        if (m.getMessageTime() == null) {
            return get("inbox_no_date");
        }
        try {
            return GameFormat.mediumDate(m.getMessageTime().toLocalDate());
        } catch (RuntimeException e) {
            return m.getMessageTime().toLocalDate().toString();
        }
    }

    static String html(SaveGame game, String start) {
        List<Message> picked = pick(game.getAllMessages());
        StringBuilder h = new StringBuilder("<!DOCTYPE html>\n<html><head><meta charset=\"utf-8\"><title>Letters: ")
                .append(esc(start)).append("</title><style>")
                .append("body{background:#f3ecd9;color:#222;font:16px/1.5 Georgia,serif;max-width:46em;margin:1.5em auto;padding:0 1em}")
                .append("pre.stamp{font:11px monospace;color:#666;white-space:pre-wrap}")
                .append("article{background:#fbf7ea;border:1px solid #b9ad8a;padding:.6em 1em;margin:1em 0}")
                .append("h2{font-size:1.1em;margin:.1em 0}.meta{color:#665;font-size:.85em}")
                .append(".body{white-space:pre-wrap;margin:.5em 0}.reply{font-style:italic;color:#445}")
                .append(".bad{color:#b00020;font-weight:bold}</style></head><body>\n")
                .append("<h1>").append(esc(start)).append(": the secretary's letters</h1>\n");
        h.append("<!--STAMP-->\n");
        LocalDate today = game.getGameDate() == null ? null : game.getGameDate().toLocalDate();
        int flagged = 0;
        for (Message m : picked) {
            String body = m.getPlainTextMessage() != null ? m.getPlainTextMessage() : get("inbox_no_content");
            String title = m.getTitle() != null ? m.getTitle() : get("inbox_no_title");
            List<String> bad = new ArrayList<>(problems(body));
            bad.addAll(problems(title).stream().filter(p -> !p.equals("empty")).toList());
            bad.addAll(problems(sender(m)).stream().filter(p -> !p.equals("empty")).toList());
            flagged += bad.isEmpty() ? 0 : 1;
            h.append("<article><h2").append(bad.isEmpty() ? "" : " class=\"bad\"").append(">").append(esc(title)).append("</h2>\n")
                    .append("<div class=\"meta\">").append(esc(sender(m))).append(" &middot; ").append(esc(date(m)))
                    .append(" &middot; ").append(InboxData.kindOf(m)).append(" &middot; ")
                    .append(esc(String.valueOf(m.getMessageType()))).append("</div>\n")
                    .append("<div class=\"body").append(bad.isEmpty() ? "" : " bad").append("\">").append(esc(body)).append("</div>\n");
            if (Boolean.TRUE.equals(m.getNeedsReply())) {
                h.append("<div class=\"reply\">Asks for an answer");
                if (m.getReplyBy() != null) {
                    h.append(" by ").append(esc(date(m.getReplyBy().toLocalDate())));
                }
                if (m.getAnsweredChoice() != null) {
                    h.append("; answered: ").append(esc(m.getAnsweredChoice()));
                } else if (m.getHandledChoiceKey() != null) {
                    h.append("; handled: ").append(esc(get(m.getHandledChoiceKey())));
                }
                h.append(".</div>\n");
            }
            if (!bad.isEmpty()) {
                h.append("<div class=\"bad\">FLAG: ").append(esc(String.join("; ", bad))).append("</div>\n");
            }
            h.append("</article>\n");
        }
        h.append("<p class=\"meta\">").append(picked.size()).append(" letters shown, ").append(flagged)
                .append(" flagged, of ").append(game.getAllMessages().size()).append(" in the tray")
                .append(today == null ? "" : ", game date " + today).append(".</p></body></html>\n");
        return h.toString();
    }

    private static String date(LocalDate d) {
        try {
            return GameFormat.mediumDate(d);
        } catch (RuntimeException e) {
            return d.toString();
        }
    }

    private static String esc(String s) {
        return s == null ? "" : s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
