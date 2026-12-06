package com.rndmodgames.futtoboru.engine.recruitment;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.recruitment.Registration;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;

/**
 * TRF-16 (D73, TRANSFERS_ABROAD 9): historical anchors. {@code gamedata/core/transfers/anchors.json} (spec
 * {@code transfer_anchor}) holds dated real moves. In a <b>Historical</b> career the AI buyer makes the move on its
 * day, if both clubs and the man are in the save and the man is still at the selling club; otherwise the anchor is
 * skipped with a log line, never forced. <b>Living</b> and Sandbox careers ignore anchors (the AI clubs buy by need and
 * money only). The player's own club is never forced: an anchor that names it as seller or buyer is skipped (the
 * player may always refuse, so nothing is done to his books). An anchor fires on its own day only, so a start after
 * the day, or a man who has moved since, leaves it unused. The fee is data (as printed, in its currency) for the
 * record; the move books no money (like {@link SquadMoves}).
 */
public final class HistoricalAnchors {

    /** One dated real move: man, selling club, buying club (data ids) and the fee as printed, when known. */
    public record Anchor(String id, LocalDate date, String person, String from, String to, Double fee, String currency,
            String feeText) {
    }

    private HistoricalAnchors() {
    }

    /** The day's anchors, before the day's matches (a Historical career only). */
    public static void daily(SaveGame game, LocalDateTime now) {
        if (WorldOptions.worldMode(game) != WorldMode.HISTORICAL) {
            return;
        }
        DatabaseLoader db = DatabaseLoader.getInstance();
        GameData data = db != null ? db.getGameData() : null;
        if (data != null) {
            apply(game, read(data), now);
        }
    }

    /** {@link #daily} over a given list: Historical makes the day's anchors, Living and Sandbox drop them. */
    static void daily(SaveGame game, LocalDateTime now, List<Anchor> anchors) {
        if (WorldOptions.worldMode(game) == WorldMode.HISTORICAL) {
            apply(game, anchors, now);
        }
    }

    /** @return the anchors of the loaded data */
    public static List<Anchor> read(GameData data) {
        List<Anchor> out = new ArrayList<>();
        for (DataRecord r : data.records("transfer_anchor", null)) {
            out.add(new Anchor(r.id(), LocalDate.parse(r.str("date")), r.str("person"), r.str("from"), r.str("to"),
                    r.decimal("fee") == null ? null : r.decimal("fee").doubleValue(), r.str("currency"),
                    r.str("feeText")));
        }
        return out;
    }

    /** Makes each of {@code anchors} that falls on today's date (the mode is the caller's to check). */
    static void apply(SaveGame game, List<Anchor> anchors, LocalDateTime now) {
        LocalDate today = now.toLocalDate();
        Club mine = game.getCurrentClub();
        for (Anchor a : anchors) {
            if (!today.equals(a.date())) {
                continue;
            }
            Club from = club(game, a.from());
            Club to = club(game, a.to());
            Player p = from == null ? null : man(from, a.person());
            String why = from == null || to == null ? "a club is not in this save"
                    : p == null ? "the man is not at the selling club"
                    : man(to, a.person()) != null ? "the man is already at the buying club"
                    : from == mine || to == mine ? "the player's club is never forced"
                    : null;
            if (why != null) {
                Log.info(Log.ENGINE_GAME, "HistoricalAnchors", "anchor " + a.id() + " skipped: " + why);
                continue;
            }
            Registration r = new Registration(p.getId(), to.getId(), ContractCalendar.seasonOf(today), now);
            r.setStatus(Registration.APPROVED);
            r.setApproval(now);
            r.setFromClub(from.getId());
            game.getRegistrations().add(r);
            Poaching.move(game, from, to, p, r, now);
            Log.info(Log.ENGINE_GAME, "HistoricalAnchors", "anchor " + a.id() + ": " + a.person() + " " + a.from()
                    + " to " + a.to() + (a.feeText() != null ? " (" + a.feeText() + ")" : ""));
        }
    }

    private static Club club(SaveGame game, String dataId) {
        for (Club c : game.getAllClubs()) {
            if (dataId.equals(c.getDataId())) {
                return c;
            }
        }
        return null;
    }

    private static Player man(Club c, String personDataId) {
        for (Player p : c.getPlayers()) {
            if (p.getPerson() != null && personDataId.equals(p.getPerson().getDataId())) {
                return p;
            }
        }
        return null;
    }
}
