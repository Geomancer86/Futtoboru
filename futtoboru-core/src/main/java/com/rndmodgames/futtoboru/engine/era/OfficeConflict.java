package com.rndmodgames.futtoboru.engine.era;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.engine.internationals.CallUps;
import com.rndmodgames.futtoboru.engine.internationals.NationalManagers;
import com.rndmodgames.futtoboru.engine.internationals.NationalOffers;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData.Body;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData.Office;
import com.rndmodgames.futtoboru.system.data.NationalData;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * ASM-11 OFFICE-CONFLICT (D89, AUTHORITY_POLITICS 2 "two offices at once"): a national manager is never also the
 * president (or an executive member) of the body that appoints him. The rule is data: the dated {@code conflicts} of a
 * body's {@code posts.json} row names the office kinds ({@link #PRESIDENT}, {@link #EXECUTIVE}) that bar the post; the
 * body is the era body whose {@code authority} is the row's body, and the kinds are read by shape (no ids, D80). When
 * the player is offered the post while holding such an office, {@link #offer} sends a choice letter (the why line says
 * what is barred) instead of appointing him; {@link #take} leaves the office cleanly (the chair or seat is vacated and
 * the office-holder path goes on without him) and appoints him, {@link #keep} keeps the office and lets the post go.
 * An AI manager who comes to hold the office of the body that appointed him is resolved by {@link #daily}: the
 * appointment lapses and the post opens on the job board (placeholder rule, D30). Nothing here names a country,
 * body or year.
 */
public final class OfficeConflict {

    public static final String MSG_CONFLICT = "OFFICE_CONFLICT";
    public static final String PRESIDENT = "president";
    public static final String EXECUTIVE = "executive";
    private static final String KEY = "occ/";

    /** The office that bars the post: its body, office id and kind. */
    public record Held(String bodyId, String officeId, String kind) {
    }

    private OfficeConflict() {
    }

    /** @return the era body whose authority is {@code authority} (or whose id it is), or null */
    static Body bodyOf(LivingHistoryData data, String authority) {
        if (data == null || authority == null) {
            return null;
        }
        for (Body b : data.bodies()) {
            if (authority.equals(b.authority())) {
                return b;
            }
        }
        return data.body(authority);
    }

    private static Office officeOf(Body body, String kind) {
        return PRESIDENT.equals(kind) ? Presidency.officeOf(body)
                : EXECUTIVE.equals(kind) ? ExecSeat.officeOf(body) : null;
    }

    /** @return the office the player holds that this row bars, or null (no rule, no such body, or he holds none) */
    public static Held held(SaveGame game, LivingHistoryData data, NationalData.Posts row) {
        if (game == null || row == null || row.conflicts() == null || row.conflicts().isEmpty()) {
            return null;
        }
        Body body = bodyOf(data, row.body());
        if (body == null) {
            return null;
        }
        for (String kind : row.conflicts()) {
            Office o = officeOf(body, kind);
            if (o == null) {
                continue;
            }
            boolean holds = PRESIDENT.equals(kind) ? Presidency.holds(game, body.id(), o.id())
                    : ExecSeat.seated(game, body, o);
            if (holds) {
                return new Held(body.id(), o.id(), kind);
            }
        }
        return null;
    }

    private static String key(String what, String country) {
        return KEY + what + "/" + country;
    }

    /** @return true while the choice letter for this side's post waits for his answer */
    public static boolean asked(SaveGame game, String country) {
        return game.getBlocs().containsKey(key("ask", country));
    }

    /** @return true when he chose to keep his office for the vacancy that opened on {@code opened} */
    public static boolean kept(SaveGame game, String country, LocalDate opened) {
        return opened != null && opened.toString().equals(game.getBlocs().get(key("kept", country)));
    }

    /**
     * The post is offered to him. If he holds an office the row bars, the choice letter goes out (once while it waits)
     * and nothing else happens.
     *
     * @return true when the conflict was found (the caller does not appoint him)
     */
    public static boolean offer(SaveGame game, LivingHistoryData data, NationalData.Posts row, String country,
            LocalDate day, MessageManager messages) {
        Held h = held(game, data, row);
        if (h == null) {
            return false;
        }
        if (!asked(game, country)) {
            game.getBlocs().put(key("ask", country), day.toString());
            Message m = letter(data, h, country, day);
            if (messages != null) {
                messages.deliverMessage(m);
            }
        }
        return true;
    }

    static Message letter(LivingHistoryData data, Held h, String country, LocalDate day) {
        Body body = data.body(h.bodyId());
        String side = CallUps.countryName(country);
        String office = OfficeHolders.word("exec_post_", h.officeId());
        Message m = new Message();
        m.setCategory(MessageCategory.AUTHORITY);
        m.setMessageType(MSG_CONFLICT);
        m.setSender(h.bodyId());
        m.setPriority(MessagePriority.NORMAL);
        m.setTitle(LanguageModLoader.format("occ_title", side));
        m.setPlainTextMessage(LanguageModLoader.format("occ_text", side, Bodies.nameOf(body, day), office) + "\n\n"
                + LanguageModLoader.format("occ_why", Bodies.nameOf(body, day), office));
        m.setMessageTime(day.atStartOfDay());
        m.setActionData(country + "|" + h.bodyId() + "|" + h.officeId() + "|" + h.kind());
        m.setIsRead(false);
        m.setIsDeleted(false);
        return m;
    }

    public static boolean owns(Message letter) {
        return letter != null && MSG_CONFLICT.equals(letter.getMessageType());
    }

    /** @return {country, body, office, kind} of a choice letter, or null */
    public static String[] data(Message letter) {
        if (!owns(letter) || letter.getActionData() == null) {
            return null;
        }
        String[] p = String.valueOf(letter.getActionData()).split("\\|");
        return p.length == 4 ? p : null;
    }

    /** @return true once he has answered this letter (the question is no longer asked of the side) */
    public static boolean answered(SaveGame game, Message letter) {
        String[] p = data(letter);
        return p == null || !asked(game, p[0]);
    }

    /** he gives up the office: the chair or seat is vacated and the office-holder path carries on without him */
    static void vacate(SaveGame game, LivingHistoryData data, Held h, LocalDate day) {
        Body body = data.body(h.bodyId());
        if (PRESIDENT.equals(h.kind())) {
            PoliticsState.of(game).presidencies().remove(Presidency.key(h.bodyId(), h.officeId()));
        } else {
            Office o = ExecSeat.officeOf(body);
            if (o != null && ExecSeat.seated(game, body, o)) {
                ExecSeat.seat(body, o).drop(game, day.getYear(), "national-post");
            }
        }
    }

    /**
     * He answers "take the post": the office is vacated, then he is appointed (leaving his club unless the body's
     * dualRole lets him keep it).
     *
     * @return true when he was appointed
     */
    public static boolean take(SaveGame game, LivingHistoryData data, NationalData nat, Map<String, String> bodyCountry,
            String country, LocalDate day, MessageManager messages) {
        return take(game, data, NationalOffers.postsOf(nat, bodyCountry, country, day), nat, bodyCountry, country, day,
                messages);
    }

    /** as {@link #take(SaveGame, LivingHistoryData, NationalData, Map, String, LocalDate, MessageManager)} with the row given */
    public static boolean take(SaveGame game, LivingHistoryData data, NationalData.Posts row, NationalData nat,
            Map<String, String> bodyCountry, String country, LocalDate day, MessageManager messages) {
        Held h = held(game, data, row);
        if (h != null) {
            vacate(game, data, h, day);
        }
        game.getBlocs().remove(key("ask", country));
        return NationalOffers.appointNow(game, nat, bodyCountry, country, day, messages);
    }

    /** He answers "keep the office": the post goes, and this vacancy does not ask him again. */
    public static void keep(SaveGame game, String country) {
        String since = game.getBlocs().remove(key("ask", country));
        NationalOffers.Vacancy v = NationalOffers.vacancy(game, country);
        game.getBlocs().put(key("kept", country), v != null ? v.opened().toString() : since == null ? "" : since);
    }

    /**
     * The AI side of the rule (D31): a manager the player does not run, whose name is the sitting president's or an
     * executive member's of the body that appointed him, loses the post (his office stands) and it opens on the job
     * board.
     */
    public static void daily(SaveGame game, LivingHistoryData data, NationalData nat, Map<String, String> bodyCountry,
            LocalDate day) {
        if (game == null || data == null || nat == null || bodyCountry == null || day == null) {
            return;
        }
        for (Map.Entry<String, String> b : bodyCountry.entrySet()) {
            resolveAi(game, data, nat.posts(b.getKey(), day), b.getValue(), day);
        }
    }

    /** the AI rule for one side's row; @return true when its manager lost the post */
    public static boolean resolveAi(SaveGame game, LivingHistoryData data, NationalData.Posts row, String country,
            LocalDate day) {
        NationalManagers.Post man = NationalManagers.post(game, country);
        Body body = row == null || row.conflicts().isEmpty() || man == null || man.player() ? null
                : bodyOf(data, row.body());
        if (body == null) {
            return false;
        }
        for (String kind : row.conflicts()) {
            Office o = officeOf(body, kind);
            if (o != null && aiHolds(game, body, o, kind, man.fullName())) {
                game.getNationalManagers().remove(man);
                NationalOffers.open(game, country, day, "ended");
                return true;
            }
        }
        return false;
    }

    private static boolean aiHolds(SaveGame game, Body body, Office o, String kind, String name) {
        if (PRESIDENT.equals(kind)) {
            OfficeHolders.Holder h = OfficeHolders.Holder.decode(game,
                    game.getOfficeHolders().get(OfficeHolders.key(body, o)));
            return h != null && name.equals(h.name());
        }
        String saved = game.getBlocs().get(ExecSeat.stateKey("members", body.id(), o.id(), null));
        return saved != null && !saved.isEmpty() && List.of(saved.split("\\|")).contains(name);
    }
}
