package com.rndmodgames.futtoboru.engine.recruitment;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.engine.messages.LetterTokens;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.data.recruitment.Approach;
import com.rndmodgames.futtoboru.engine.finances.BookMoney;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.localization.LanguageModLoader;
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
 * money only). An anchor fires on its own day only, so a start after
 * the day, or a man who has moved since, leaves it unused. H-10a (Q-9): an AI-AI move books the fee on both
 * ledgers when it is given in the seller's money; a move naming the player's club is never forced: his man gets the
 * buying club's approach (the poaching path, his answer decides), and a man the player's club is to buy comes as a
 * letter.
 */
public final class HistoricalAnchors {

    /** One dated real move: man, selling club, buying club (data ids) and the fee as printed, when known. */
    public record Anchor(String id, LocalDate date, String person, String from, String to, Double fee, String currency,
            String feeText) {
    }

    public static final String MSG_MOVE = "RECRUIT_HISTORICAL_MOVE";
    /** H-10a: the buying club offers this times his wage (placeholder, D30) */
    static final double OFFER_RAISE = 1.3;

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
                    : null;
            if (why != null) {
                Log.info(Log.ENGINE_GAME, "HistoricalAnchors", "anchor " + a.id() + " skipped: " + why);
                continue;
            }
            if (from == mine) {
                offerToPlayer(game, a, from, to, p, now);
                continue;
            }
            if (to == mine) {
                letterToPlayer(game, a, from, to, p, now);
                continue;
            }
            Registration r = new Registration(p.getId(), to.getId(), ContractCalendar.seasonOf(today), now);
            r.setStatus(Registration.APPROVED);
            r.setApproval(now);
            r.setFromClub(from.getId());
            game.getRegistrations().add(r);
            bookFee(game, a, from, to, p, now);
            Poaching.move(game, from, to, p, r, now);
            Log.info(Log.ENGINE_GAME, "HistoricalAnchors", "anchor " + a.id() + ": " + a.person() + " " + a.from()
                    + " to " + a.to() + (a.feeText() != null ? " (" + a.feeText() + ")" : ""));
        }
    }

    /**
     * H-10a (Q-9): a fee given in the selling club's own money is carried by a settled approach, so
     * {@link Poaching#move} books it on both ledgers (a fee in another money, or none, books nothing).
     */
    private static void bookFee(SaveGame game, Anchor a, Club from, Club to, Player p, LocalDateTime now) {
        PlayerContract old = from.getContractForPlayer(p.getId());
        if (a.fee() == null || a.currency() == null || TransferMoney.crossed(to, from)
                || !a.currency().equals(BookMoney.of(from, now.toLocalDate()))) {
            return;
        }
        int wage = old != null ? Signings.pence(old.getWeeklyWage()) : 0;
        Approach ap = new Approach(to.getId(), from.getId(), p.getId(), wage, now, now);
        ap.setId(game.getIdAllocator().nextId());
        ap.setFeePence((int) Math.min(Integer.MAX_VALUE, Math.round(a.fee() * 100)));
        ap.setStatus(Approach.LEFT);
        game.getApproaches().add(ap);
    }

    /** The player's man: the buying club approaches him by the poaching path (his answer decides; never forced). */
    private static void offerToPlayer(SaveGame game, Anchor a, Club mine, Club rival, Player p, LocalDateTime now) {
        PlayerContract c = mine.getContractForPlayer(p.getId());
        if (c == null || Poaching.open(game, mine).stream().anyMatch(x -> p.getId().equals(x.getPlayer()))) {
            Log.info(Log.ENGINE_GAME, "HistoricalAnchors", "anchor " + a.id() + " skipped: no engagement or already approached");
            return;
        }
        LocalDate day = now.toLocalDate();
        int wage = ContractBand.shillings(c.getWeeklyWage());
        int offered = TransferMoney.shillings(mine, rival, (int) Math.ceil(Math.max(1, wage) * OFFER_RAISE));
        RandomSource root = RandomSource.seeded(game.getSeed() != null ? game.getSeed() : 0L);
        Integer fee = Poaching.fee(game, rival, mine, p, offered * 12, day, root);
        Poaching.make(game, rival, mine, p, offered * 12, now, fee != null && fee < 0 ? null : fee);
        Log.info(Log.ENGINE_GAME, "HistoricalAnchors", "anchor " + a.id() + ": approach to the player's man " + a.person());
    }

    /** The player's club is the buyer: a letter tells the secretary the man is to be had; signing him is his choice. */
    private static void letterToPlayer(SaveGame game, Anchor a, Club seller, Club mine, Player p, LocalDateTime now) {
        String name = CandidateSources.name(p.getPerson());
        Signings.postAbout(game, mine, now, MSG_MOVE, LanguageModLoader.format("anchor_title", name, seller.getName()),
                LanguageModLoader.format("anchor_body", LetterTokens.player(p, name), LetterTokens.club(seller))
                        + (a.feeText() != null ? "\n\n" + LanguageModLoader.format("anchor_fee", a.feeText()) : ""),
                p, seller);
        Log.info(Log.ENGINE_GAME, "HistoricalAnchors", "anchor " + a.id() + ": letter to the player, " + a.person() + " is to be had");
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
