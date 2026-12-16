package com.rndmodgames.futtoboru.engine.recruitment;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.data.recruitment.Registration;
import com.rndmodgames.futtoboru.engine.contracts.ContractTerms;
import com.rndmodgames.futtoboru.engine.finances.BookMoney;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * GP-01a (Council FUT-05, producer Q-4: the open transfer market): every registered man has an asking price, listed or
 * not, with a one-line why in period words ("Everton value him at £45,000: a regular in the Football League First
 * Division, two seasons left on his engagement"). The price comes from the seller's market's fee model, a dated data
 * file ({@code gamedata/core/transfers/fee_models.json}, spec {@code transfer_fee_model}, placeholders D30): a base for
 * an ordinary top-division regular, scaled by his ability, his age, the seasons left on his engagement (where the
 * market signs men for more than one) and his club's level; cut to the day's fee limit. A country without rows reads
 * the default market's country's model (D80: no country in code).
 * <p>
 * A club may answer "will not sell" for a man it has not listed: a key man of its side, or a man it signed lately.
 * Once given ({@link #answer}), that answer is held on his engagement for {@link #HOLD_DAYS} days, whatever changes.
 * Before retain and transfer (1893, {@link TransferFees}) there are no fees: no price, the line says so.
 * <p>
 * The same price serves every club (D31): the player's screens show it, and an AI club buys only a man whose club
 * will sell and whose asking price it can pay ({@link #aiMayBuy}). GP-01b (the bid form) and GP-01c (AI bids for the
 * player's men) read {@link #of} / {@link #answer}. Pure apart from {@link #answer}'s hold: no draw.
 */
public final class AskingPrice {

    public static final String RESOURCE = "gamedata/core/transfers/fee_models.json";
    public static final String SPEC = "transfer_fee_model";

    /** the ability (0-1) of the base's ordinary regular (placeholder, D30) */
    static final double REFERENCE_ABILITY = 0.45;
    /** a club's best this many men are its key men (placeholder) */
    static final int KEY_MEN = 3;
    /** the men of a side: below this rank a man is a reserve */
    static final int SIDE = 11;
    /** a man signed from another club this many days ago or less is a recent signing (placeholder) */
    static final int RECENT_DAYS = 90;
    /** a "will not sell" holds this many days (placeholder) */
    static final int HOLD_DAYS = 60;
    /** the least share of the price an engagement short of its longest term keeps (placeholder) */
    static final double CONTRACT_FLOOR = 0.5;
    /** a price never falls below this many pounds */
    static final int MIN_POUNDS = 5;

    private static final int PENCE_A_POUND = 240;
    static final String KEY = "gp01a_";

    /** why a club will not sell an unlisted man */
    public enum Refusal {
        /** it would sell at the price */
        NONE,
        /** one of its best {@link #KEY_MEN} men */
        KEY_MAN,
        /** signed from another club within {@link #RECENT_DAYS} days */
        RECENT_SIGNING,
        /** GP-01c: the player's own answer to a bid for him (AiOffers) */
        SECRETARY
    }

    /** One dated row of a country's fee model. */
    public record Model(String id, String country, LocalDate from, double basePounds, double ratingPower,
            List<Double> levelScale, double noLeagueScale, double yearLeftShare) {

        /** @return the scale for a club at {@code level} (1 = top; the last entry for deeper levels) */
        public double levelScale(int level) {
            if (levelScale.isEmpty()) {
                return 1;
            }
            return levelScale.get(Math.max(0, Math.min(levelScale.size() - 1, level - 1)));
        }
    }

    /**
     * A club's answer on one man.
     *
     * @param pence   the asking price in engine pence, null when no fee is asked (before retain and transfer)
     * @param refusal why the club will not sell, {@link Refusal#NONE} when it would
     * @param held    true when the refusal is an answer already given and still held
     * @param why     the one line saying it
     */
    public record Ask(Integer pence, Refusal refusal, boolean held, String why) {

        /** @return true when there is a price and the club would sell at it */
        public boolean willSell() {
            return pence != null && refusal == Refusal.NONE;
        }

        /** @return true when the club will not sell him */
        public boolean willNotSell() {
            return refusal != Refusal.NONE;
        }
    }

    private static Object cachedFor; // GameData.keyOf: never the data itself
    private static Map<String, List<Model>> cached;
    private static Map<String, List<Model>> classpath;

    private AskingPrice() {
    }

    // ------------------------------------------------------------------------------------------------ the answer

    /** @return {@code seller}'s answer on {@code man} on {@code day}: his price, a refusal, and the line (pure) */
    public static Ask of(SaveGame game, Club seller, Player man, LocalDate day) {
        String club = seller != null ? seller.getName() : "";
        if (seller == null || man == null || day == null) {
            return new Ask(null, Refusal.NONE, false, null);
        }
        if (!TransferFees.retainAndTransfer(game, seller, day)) {
            return new Ask(null, Refusal.NONE, false, LanguageModLoader.format(KEY + "no_fee", club));
        }
        PlayerContract c = man.getId() != null ? seller.getContractForPlayer(man.getId()) : null;
        int rank = rank(seller, man);
        int pence = pricePence(game, seller, man, c, rank, day);
        String price = text(seller, pence, day);
        boolean listed = c != null && c.isOpenToOffers();
        if (listed) {
            Integer fixed = c.getTribunalFeePence() != null ? c.getTribunalFeePence() : c.getListedFeePence();
            if (fixed != null) {
                return new Ask(fixed, Refusal.NONE, false,
                        LanguageModLoader.format(KEY + "why_listed", club, text(seller, fixed, day)));
            }
            return new Ask(pence, Refusal.NONE, false, line(game, seller, man, c, rank, price, day));
        }
        Refusal held = held(c, day);
        if (held != Refusal.NONE) {
            return new Ask(pence, held, true, refusalLine(club, held));
        }
        Refusal now = refusal(game, seller, man, rank, day);
        if (now != Refusal.NONE) {
            return new Ask(pence, now, false, refusalLine(club, now));
        }
        return new Ask(pence, Refusal.NONE, false, line(game, seller, man, c, rank, price, day));
    }

    /**
     * {@link #of}, given as the club's answer to an approach: a "will not sell" is held on his engagement for
     * {@link #HOLD_DAYS} days (it stays final for a while, whatever changes). For GP-01b / GP-01c.
     */
    public static Ask answer(SaveGame game, Club seller, Player man, LocalDateTime now) {
        Ask a = of(game, seller, man, now != null ? now.toLocalDate() : null);
        PlayerContract c = seller != null && man != null && man.getId() != null
                ? seller.getContractForPlayer(man.getId()) : null;
        if (a.willNotSell() && !a.held() && c != null) {
            c.holdNotForSale(now.plusDays(HOLD_DAYS), a.refusal().name());
        }
        return a;
    }

    /**
     * GP-01c: the secretary answers a bid for {@code man} "will not sell": held on his engagement for
     * {@link #HOLD_DAYS} days, so no club bids for him meanwhile ({@link #of} reads it back as held).
     *
     * @return true when held (false when he has no engagement with the club)
     */
    public static boolean refuse(Club seller, Player man, LocalDateTime now) {
        PlayerContract c = seller != null && man != null && man.getId() != null && now != null
                ? seller.getContractForPlayer(man.getId()) : null;
        if (c == null) {
            return false;
        }
        c.holdNotForSale(now.plusDays(HOLD_DAYS), Refusal.SECRETARY.name());
        return true;
    }

    /** GP-01c: true while a "will not sell" is held on {@code man} at {@code seller} */
    public static boolean heldOn(Club seller, Player man, LocalDate day) {
        PlayerContract c = seller != null && man != null && man.getId() != null
                ? seller.getContractForPlayer(man.getId()) : null;
        return held(c, day) != Refusal.NONE;
    }

    /**
     * D31: may an AI club buy {@code man} of {@code seller}: no fee is asked, or his club would sell and the buyer's
     * balance covers the asking price (in its own book money).
     */
    public static boolean aiMayBuy(SaveGame game, Club buyer, Club seller, Player man, LocalDate day) {
        if (!Poaching.feeAsked(game, buyer, seller, day)) {
            return true;
        }
        Ask a = of(game, seller, man, day);
        if (a.pence() == null) {
            return true;
        }
        if (!a.willSell()) {
            return false;
        }
        BigDecimal fee = BookMoney.toBooks(buyer, Shortlists.pounds(a.pence()), day);
        return BookMoney.balanceBooks(buyer).compareTo(fee) >= 0;
    }

    // ------------------------------------------------------------------------------------------------ the price

    /** @return the model price of {@code man} at {@code seller} on {@code day}, in engine pence (whole pounds) */
    static int pricePence(SaveGame game, Club seller, Player man, PlayerContract c, int rank, LocalDate day) {
        TransferMarkets.Market market = TransferMarkets.forClub(seller, day);
        Model m = model(market.country(), day);
        if (m == null) {
            return MIN_POUNDS * PENCE_A_POUND;
        }
        double ability = Math.max(0.05, ContractTerms.ability(man));
        double pounds = m.basePounds() * Math.pow(ability / REFERENCE_ABILITY, m.ratingPower())
                * ageScale(ContractTerms.age(man, day)) * contractScale(market, m, c)
                * levelScale(game, seller, m);
        int whole = round(pounds);
        Integer cap = TransferFees.capPence(market, day);
        int pence = whole * PENCE_A_POUND;
        return cap != null ? Math.min(pence, cap) : pence;
    }

    /** the age curve: young men and old men are worth less than men at their peak (placeholder, D30) */
    static double ageScale(int age) {
        if (age <= 19) {
            return 0.7;
        }
        if (age <= 23) {
            return 0.9;
        }
        if (age <= 28) {
            return 1.0;
        }
        if (age <= 30) {
            return 0.75;
        }
        return age <= 32 ? 0.5 : 0.25;
    }

    private static double contractScale(TransferMarkets.Market market, Model m, PlayerContract c) {
        int max = market.maxSeasons();
        if (max <= 1 || c == null) {
            return 1;
        }
        int left = c.getSeason() != null ? c.seasonsLeft(c.getSeason()) : 1;
        return Math.max(CONTRACT_FLOOR, 1 - m.yearLeftShare() * Math.max(0, max - left));
    }

    private static double levelScale(SaveGame game, Club seller, Model m) {
        League league = game != null ? Leagues.of(game, seller) : null;
        return league == null ? m.noLeagueScale() : m.levelScale(Leagues.effectiveLevelOf(game, league));
    }

    /** whole pounds to two figures (£45,000, £3,400, £85), never below {@link #MIN_POUNDS} */
    static int round(double pounds) {
        if (pounds < 100) {
            return Math.max(MIN_POUNDS, (int) (Math.round(pounds / 5) * 5));
        }
        double mag = Math.pow(10, Math.floor(Math.log10(pounds)) - 1);
        return (int) (Math.round(pounds / mag) * mag);
    }

    /** @return his rank in his club's squad by ability, 0 = the best (ties by id) */
    static int rank(Club club, Player man) {
        List<Player> squad = new ArrayList<>(club.getPlayers());
        squad.sort(Comparator.comparingDouble((Player p) -> -ContractTerms.ability(p))
                .thenComparing(p -> p.getId() == null ? Long.MAX_VALUE : p.getId()));
        for (int i = 0; i < squad.size(); i++) {
            Player p = squad.get(i);
            if (p == man || (p.getId() != null && p.getId().equals(man.getId()))) {
                return i;
            }
        }
        return squad.size();
    }

    // ------------------------------------------------------------------------------------------------ refusals

    private static Refusal held(PlayerContract c, LocalDate day) {
        if (c == null || c.getNotForSaleUntil() == null || c.getNotForSaleWhy() == null
                || !c.getNotForSaleUntil().toLocalDate().isAfter(day)) {
            return Refusal.NONE;
        }
        try {
            return Refusal.valueOf(c.getNotForSaleWhy());
        } catch (IllegalArgumentException e) {
            return Refusal.NONE;
        }
    }

    private static Refusal refusal(SaveGame game, Club seller, Player man, int rank, LocalDate day) {
        if (rank < KEY_MEN && seller.getPlayers().size() > KEY_MEN) {
            return Refusal.KEY_MAN;
        }
        if (game != null && man.getId() != null) {
            for (Registration r : game.getRegistrations()) {
                if (man.getId().equals(r.getPlayer()) && seller.getId() != null && seller.getId().equals(r.getClub())
                        && r.getFromClub() != null && !r.getFromClub().equals(seller.getId()) && r.getSigned() != null
                        && !r.getSigned().toLocalDate().plusDays(RECENT_DAYS).isBefore(day)) {
                    return Refusal.RECENT_SIGNING;
                }
            }
        }
        return Refusal.NONE;
    }

    private static String refusalLine(String club, Refusal r) {
        return LanguageModLoader.format(KEY + "will_not_sell", club,
                LanguageModLoader.getValue(KEY + "refusal_" + r.name().toLowerCase(java.util.Locale.ROOT)));
    }

    // ------------------------------------------------------------------------------------------------ words

    private static String text(Club seller, int pence, LocalDate day) {
        return BookMoney.text(seller, BookMoney.toBooks(seller, Shortlists.pounds(pence), day));
    }

    /** "Everton value him at £45,000: a regular in the ..., two seasons left on his engagement." */
    private static String line(SaveGame game, Club seller, Player man, PlayerContract c, int rank, String price,
            LocalDate day) {
        List<String> parts = new ArrayList<>();
        League league = game != null ? Leagues.of(game, seller) : null;
        String role = rank < KEY_MEN ? "key" : rank < SIDE ? "regular" : "reserve";
        parts.add(league != null ? LanguageModLoader.format(KEY + "role_" + role, league.getName())
                : LanguageModLoader.getValue(KEY + "role_" + role + "_no_league"));
        TransferMarkets.Market market = TransferMarkets.forClub(seller, day);
        if (market.maxSeasons() > 1 && c != null && c.getSeason() != null) {
            int left = c.seasonsLeft(c.getSeason());
            parts.add(com.rndmodgames.localization.GameFormat.plural(KEY + "seasons_left", left));
        }
        int age = ContractTerms.age(man, day);
        if (age <= 20) {
            parts.add(LanguageModLoader.format(KEY + "age_young", age));
        } else if (age >= 30) {
            parts.add(LanguageModLoader.format(KEY + "age_old", age));
        }
        return LanguageModLoader.format(KEY + "why", seller.getName(), price, String.join(", ", parts));
    }

    // ------------------------------------------------------------------------------------------------ the data

    /** @return {@code country}'s model row on {@code day}, else the default market's country's (null for none) */
    public static Model model(String country, LocalDate day) {
        Map<String, List<Model>> all = all();
        Model m = of(all, country, day);
        if (m == null) {
            String fallback = TransferMarkets.defaultCountry();
            m = of(all, fallback, day);
            if (m == null && fallback != null && all.containsKey(fallback)) {
                m = all.get(fallback).get(0); // a fee day before the default's first row: its first row
            }
        }
        return m;
    }

    private static Model of(Map<String, List<Model>> all, String country, LocalDate day) {
        List<Model> rows = country == null ? null : all.get(country);
        Model at = null;
        for (Model m : rows == null ? List.<Model>of() : rows) {
            if (m.from().isAfter(day)) {
                break;
            }
            at = m;
        }
        return at;
    }

    /** The fee models of the loaded game data (the shipped file without one), by country, each by day. */
    public static synchronized Map<String, List<Model>> all() {
        DatabaseLoader db = DatabaseLoader.getInstance();
        GameData data = db != null ? db.getGameData() : null;
        if (data != null) {
            if (GameData.keyOf(data) != cachedFor) {
                List<Model> rows = new ArrayList<>();
                for (DataRecord r : data.records(SPEC, null)) {
                    rows.add(read(r::raw));
                }
                cached = index(rows);
                cachedFor = GameData.keyOf(data);
            }
            if (!cached.isEmpty()) {
                return cached;
            }
        }
        if (classpath == null) {
            classpath = parse(readResource());
        }
        return classpath;
    }

    /** @return the models of a JSON list of {@code transfer_fee_model} rows, by country, each by day */
    public static Map<String, List<Model>> parse(String json) {
        List<Model> rows = new ArrayList<>();
        if (json != null) {
            for (JsonValue v = new JsonReader().parse(json).child; v != null; v = v.next) {
                JsonValue row = v;
                rows.add(read(f -> {
                    JsonValue x = row.get(f);
                    return x == null || x.isNull() ? null : x;
                }));
            }
        }
        return index(rows);
    }

    private static Model read(Function<String, JsonValue> f) {
        List<Double> levels = new ArrayList<>();
        JsonValue l = f.apply("levelScale");
        for (JsonValue s = l == null ? null : l.child; s != null; s = s.next) {
            levels.add(s.asDouble());
        }
        return new Model(f.apply("id").asString(), f.apply("country").asString(),
                LocalDate.parse(f.apply("from").asString()), num(f, "basePounds", 0), num(f, "ratingPower", 1),
                Collections.unmodifiableList(levels), num(f, "noLeagueScale", 1), num(f, "yearLeftShare", 0));
    }

    private static double num(Function<String, JsonValue> f, String field, double absent) {
        JsonValue v = f.apply(field);
        return v == null ? absent : v.asDouble();
    }

    private static Map<String, List<Model>> index(List<Model> rows) {
        Map<String, List<Model>> by = new HashMap<>();
        for (Model m : rows) {
            by.computeIfAbsent(m.country(), k -> new ArrayList<>()).add(m);
        }
        Map<String, List<Model>> out = new HashMap<>();
        by.forEach((k, v) -> {
            v.sort(Comparator.comparing(Model::from));
            out.put(k, Collections.unmodifiableList(v));
        });
        return Collections.unmodifiableMap(out);
    }

    private static String readResource() {
        ClassLoader cl = Thread.currentThread().getContextClassLoader();
        if (cl == null) {
            cl = AskingPrice.class.getClassLoader();
        }
        try (InputStream in = cl.getResourceAsStream(RESOURCE)) {
            return in == null ? null : new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            return null;
        }
    }
}
