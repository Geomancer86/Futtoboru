package com.rndmodgames.futtoboru.engine.finances;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * ECO-09 (D73, docs/design/ECONOMY_1965.md §2.2): the redenominations as era events. From the day a money is replaced
 * ({@code currencies.json} {@code redenominations}: the new franc on 1 Jan 1960, 100:1; the cruzeiro novo on
 * 13 Feb 1967, 1000:1; the peso ley on 1 Jan 1970, 100:1), every club whose book money is the old one, the player's and
 * the AI's alike (D31), has every book figure ({@link BookMoney#rescale}: balance, totals, snapshots, match incomes,
 * expense weeks, budget, contract terms, and the committee's wage band) divided by the ratio, and its book money
 * switched to the new one; one news line tells the secretary. The switch makes it idempotent (a club already in the new
 * money is never divided again), and a day missed (a save from before the day loaded later) is caught on the next day.
 * A club whose books are still pounds (its country has no era rate) only changes its tag.
 * <p>
 * The pound's Decimal Day (15 Feb 1971) converts nothing: it is a display switch ({@link Money#decimalPounds}); this
 * step only sends its news line on the day.
 */
public final class Redenominations {

    /** the news message type of a redenomination */
    public static final String MSG = "REDENOMINATION";
    /** the news message type of the pound's Decimal Day */
    public static final String MSG_DECIMAL = "DECIMAL_DAY";

    private Redenominations() {
    }

    /** One money replaced: how many clubs moved to {@code to}, at {@code ratio} old units to one new. */
    public record Change(String from, String to, BigDecimal ratio, int clubs) {
    }

    /**
     * The day's step: converts every club of the game ({@link #apply}) and sends one news line per money replaced, and
     * the Decimal Day line on its day.
     *
     * @return the moneys replaced today (empty on almost every day)
     */
    public static Map<String, Change> daily(SaveGame game, LocalDate day, Consumer<Message> deliver) {
        if (game == null || day == null) {
            return Map.of();
        }
        Currencies.Table table = Currencies.table();
        Map<String, Change> changes = apply(game.getAllClubs(), day, table);
        if (deliver != null) {
            for (Change c : changes.values()) {
                deliver.accept(news(c, table));
            }
            Currencies.Redenomination decimal = table.on(Amount.GBP, day);
            if (decimal != null && decimal.displaySwitch(Amount.GBP)) {
                deliver.accept(message(MSG_DECIMAL, LanguageModLoader.getValue("decimal_day_title"),
                        LanguageModLoader.getValue("decimal_day_text")));
            }
        }
        return changes;
    }

    /**
     * Moves every club whose book money has been replaced by {@code day} into its successor, dividing its books by the
     * ratio when they are kept in the old money.
     *
     * @return the moneys replaced, by old id, with how many clubs moved
     */
    public static Map<String, Change> apply(Collection<Club> clubs, LocalDate day, Currencies.Table table) {
        Map<String, Change> changes = new LinkedHashMap<>();
        if (clubs == null || day == null || table == null) {
            return changes;
        }
        for (Club club : clubs) {
            String from = club == null ? null : club.getBookCurrency();
            if (from == null) {
                continue;
            }
            String to = table.successor(from, day);
            BigDecimal ratio = to == null || to.equals(from) ? null : table.ratio(from, to);
            if (ratio == null || ratio.signum() <= 0) {
                continue;
            }
            boolean ownMoney = !Amount.GBP.equals(BookMoney.ledgerMoney(club));
            if (ownMoney) {
                BookMoney.rescale(club, BigDecimal.ONE.divide(ratio, MathContext.DECIMAL64));
                divideWageBand(club, ratio);
            }
            club.setBookCurrency(to);
            Change was = changes.get(from);
            changes.put(from, new Change(from, to, ratio, was == null ? 1 : was.clubs() + 1));
        }
        for (Change c : changes.values()) {
            Log.info(Log.ENGINE_GAME, "Redenominations", c.clubs() + " clubs moved from " + c.from() + " to " + c.to()
                    + " (" + c.ratio().toPlainString() + ":1) on " + day);
        }
        return changes;
    }

    /** the committee's wage band is in the club's money's "pence" (ECO-11): divided too, to the nearest */
    private static void divideWageBand(Club club, BigDecimal ratio) {
        if (club.getCommittee() == null || club.getCommittee().getWageBandPence() == null) {
            return;
        }
        int pence = BigDecimal.valueOf(club.getCommittee().getWageBandPence()).divide(ratio, 0, RoundingMode.HALF_UP)
                .intValue();
        club.getCommittee().setWageBandPence(Math.max(1, pence));
    }

    private static Message news(Change c, Currencies.Table table) {
        Currencies.Money from = table.get(c.from());
        Currencies.Money to = table.get(c.to());
        String newName = to != null ? to.name() : c.to();
        String oldName = from != null ? from.name() : c.from();
        return message(MSG, LanguageModLoader.format("redenomination_title", newName),
                LanguageModLoader.format("redenomination_text", newName, c.ratio().stripTrailingZeros().toPlainString(),
                        oldName, c.clubs()));
    }

    private static Message message(String type, String title, String text) {
        Message m = new Message();
        m.setCategory(MessageCategory.AUTHORITY);
        m.setMessageType(type);
        m.setPriority(MessagePriority.NORMAL);
        m.setTitle(title);
        m.setPlainTextMessage(text);
        m.setIsRead(false);
        m.setIsDeleted(false);
        return m;
    }
}
