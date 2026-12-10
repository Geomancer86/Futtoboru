package com.rndmodgames.futtoboru.engine.recruitment;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.contracts.ContractTerms;
import com.rndmodgames.futtoboru.engine.country.CountryContext;
import com.rndmodgames.futtoboru.engine.positions.Place;
import com.rndmodgames.futtoboru.engine.positions.Places;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;

/**
 * UXP-04 / MKT-01: the domestic market the Transfers screen lists: the men of other clubs of the buyer's own country
 * that would be sold on the day. One search for every buyer (D31): the clubs and men come through
 * {@link AiOffers#sellsTo} and {@link AiOffers#buyable}, the price through {@link AskingPrice}, the same rules the AI
 * clubs and the recruitment desk ({@link BriefDesk}) use. His quality is the club's staff's estimate in stars, never his
 * true value.
 */
public final class MarketList {

    private MarketList() {
    }

    /**
     * One man for sale.
     *
     * @param man     the man
     * @param seller  his club
     * @param pence   the price his club asks, in pence
     * @param rating  the club's staff's estimate of him, in stars
     * @param placeId the id of the place he would play for the buyer (null: none)
     * @param age     his age on the day
     */
    public record Entry(Player man, Club seller, int pence, PerceptionStars.Rating rating, String placeId, int age) {
    }

    /** @return the men on sale at home on the day, the best-rated first (ties: the cheaper, then by id) */
    public static List<Entry> list(SaveGame game, Club buyer, LocalDate day, RandomSource root) {
        List<Entry> out = new ArrayList<>();
        if (game == null || buyer == null || day == null) {
            return out;
        }
        String country = CountryContext.of(buyer);
        ClubJudges judges = ClubJudges.of(game, buyer, root);
        for (Club own : ContractManager.uniqueClubs(game)) {
            if (!country.equals(CountryContext.of(own)) || !AiOffers.sellsTo(game, buyer, own, day)
                    || TransferWindow.closed(game, buyer, own, day)) {
                continue;
            }
            for (Player p : own.getPlayers()) {
                if (p == null || p.getPerson() == null || !AiOffers.buyable(game, buyer, own, p, day)) {
                    continue;
                }
                AskingPrice.Ask ask = AskingPrice.of(game, own, p, day);
                if (ask.pence() == null || !ask.willSell() || TransferFees.overCap(buyer, own, ask.pence(), day)
                        || (!Shortlists.isHuman(game, own) && !Poaching.canLose(own, p))) {
                    continue;
                }
                Place place = Places.of(p, country, day);
                out.add(new Entry(p, own, ask.pence(), PerceptionStars.of(judges.quality(p)),
                        place != null ? place.id() : null, ContractTerms.age(p, day)));
            }
        }
        out.sort(Comparator.comparingInt((Entry e) -> -e.rating().hi()).thenComparingInt(e -> -e.rating().lo())
                .thenComparingInt(Entry::pence).thenComparing(e -> e.man().getId()));
        return out;
    }
}
