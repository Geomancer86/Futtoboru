package com.rndmodgames.futtoboru.engine.career;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.SecretaryCraft;
import com.rndmodgames.futtoboru.data.language.LanguageSkill;
import com.rndmodgames.futtoboru.engine.committee.CommitteeManager;
import com.rndmodgames.futtoboru.engine.inbox.WhyLine;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.LanguageData;

/**
 * CAREER-11 (docs/design/SECRETARY_CAREER.md 3.4): the four uses of a secretary's languages, on the existing
 * {@link LanguageSkill} levels 0-4. All numbers are placeholders (D30) in {@code gamedata/core/career/language_use.json}.
 * <ol>
 * <li>signing a man whose home tongue he lacks ({@link #talksFactor}, {@link #interpreterFee});</li>
 * <li>a post abroad ({@link #fit}, {@link #firstSeasonHandicap});</li>
 * <li>a journey abroad ({@link #tourFactor});</li>
 * <li>learning: living abroad and evening classes ({@link #monthly}, {@link #weekly}).</li>
 * </ol>
 * The rules are the same for AI secretaries (D31). In a British-only season every club speaks English and every man is
 * taken to speak it, so nothing fires but the classes lever. Nothing here draws a random number.
 */
public final class CareerLanguages {

    public static final String INTERPRETER = "interpreter";
    public static final String SECRETARY = "secretary";
    /**
     * FIX-SOAK4: the tag of an interpreter's or evening-classes fee in the club's books. Booked as an administrative
     * one-off (the secretary's office), not as "other" expenses: those the money audit reads as weeks away, travel,
     * friendlies and bone-setters, and an untagged interpreter's fee there was "an unexplained one-off payment".
     */
    public static final String TAG_LANGUAGE = "LANGUAGE";

    private static final String FILE = "gamedata/core/career/language_use.json";
    private static final Map<String, Double> FALLBACK = Map.ofEntries(Map.entry("talk.barrier-level", 2.0),
            Map.entry("talk.penalty", 0.15), Map.entry("talk.go-between", 0.5), Map.entry("talk.interpreter-fee", 600.0),
            Map.entry("post.points-per-level", 4.0), Map.entry("post.target-level", 3.0),
            Map.entry("post.confidence-per-level", 3.0), Map.entry("tour.surcharge", 0.25),
            Map.entry("learn.months-per-level", 12.0), Map.entry("classes.fee", 360.0),
            Map.entry("classes.credit-per-week", 0.25), Map.entry("abroad.discount-country", 0.8),
            Map.entry("abroad.discount-continent", 0.5), Map.entry("abroad.settle-months-per-level", 3.0));
    private static Map<String, Double> numbers;


    private CareerLanguages() {
    }

    static synchronized double num(String id) {
        if (numbers == null) {
            Map<String, Double> m = new HashMap<>(FALLBACK);
            try (InputStream in = CareerLanguages.class.getClassLoader().getResourceAsStream(FILE)) {
                if (in != null) {
                    JsonValue root = new JsonReader().parse(new InputStreamReader(in, StandardCharsets.UTF_8));
                    for (JsonValue r = root.child; r != null; r = r.next) {
                        m.put(r.getString("id"), r.getDouble("value"));
                    }
                }
            } catch (java.io.IOException e) {
                // the fallback rows stand
            }
            numbers = m;
        }
        return numbers.get(id);
    }

    // ----------------------------------------------------------------------------------------------- levels

    /** @return the language the people of a country speak (English when unknown) */
    public static String languageOf(Country country) {
        return country == null ? LanguageData.ENGLISH : languageOfId(country.getDataId());
    }

    private static String languageOfId(String countryId) {
        if (countryId == null) {
            return LanguageData.ENGLISH;
        }
        LanguageData data = DatabaseLoader.getInstance() != null ? DatabaseLoader.getInstance().getLanguageData() : null;
        return data == null ? LanguageData.ENGLISH : data.nationalLanguage(countryId);
    }

    /** @return the language of a club's country */
    public static String languageOf(Club club) {
        return club == null ? LanguageData.ENGLISH : languageOf(club.getCountry());
    }

    /** @return how well he speaks a language, 0..4; a man with no languages listed is taken to speak English only */
    public static int speak(Person man, String language) {
        if (man == null || language == null) {
            return 0;
        }
        LanguageSkill s = man.getLanguage(language);
        if (s != null) {
            return s.getSpeak();
        }
        return man.getLanguages().isEmpty() && LanguageData.ENGLISH.equals(language) ? LanguageSkill.MAX : 0;
    }

    /** @return the secretary of a club (the player's man at his own club), or null */
    public static Person topPostOf(SaveGame game, Club club) {
        if (game == null || club == null) {
            return null;
        }
        return CommitteeManager.person(game, CommitteeManager.judgedId(game, club));
    }

    // ----------------------------------------------------------------------------------------------- 1. signing

    /** @return true when the secretary and the man have no tongue between them (both below the barrier level) */
    public static boolean barrier(SaveGame game, Club club, Person man) {
        Person secretary = topPostOf(game, club);
        if (secretary == null || man == null) {
            return false;
        }
        double level = num("talk.barrier-level");
        String his = man.getHomeLanguage() != null ? man.getHomeLanguage() : LanguageData.ENGLISH;
        return speak(secretary, his) < level && speak(man, languageOf(club)) < level
                && !his.equals(languageOf(club));
    }

    /** @return the penalty share the offer's choice leaves: 1 (none), the go-between's share, or 0 (an interpreter) */
    static double lost(String goBetween) {
        return INTERPRETER.equals(goBetween) ? 0 : SECRETARY.equals(goBetween) ? num("talk.go-between") : 1;
    }

    /**
     * @return the factor on the worth of an offer: 1 with a common tongue or an interpreter, less when he must manage
     *         alone or through the other club's secretary ("negotiating counts less")
     */
    public static double talksFactor(SaveGame game, Club club, Person man, String goBetween) {
        if (!barrier(game, club, man)) {
            return 1;
        }
        return 1 - num("talk.penalty") * lost(goBetween);
    }

    /** @return the pence an interpreter costs for an offer, 0 when talks are easy */
    public static int interpreterFee(SaveGame game, Club club, Person man) {
        return barrier(game, club, man) ? (int) Math.round(num("talk.interpreter-fee")) : 0;
    }

    /** @return true when the man's own club has a secretary who may carry the talks (another club, another man) */
    public static boolean goBetweenAvailable(SaveGame game, Club club, Person man) {
        if (!barrier(game, club, man) || man.getCurrentClubId() == null || club == null
                || man.getCurrentClubId().equals(club.getId())) {
            return false;
        }
        return topPostOf(game, game.getClubById(man.getCurrentClubId())) != null;
    }

    /**
     * At the send of an offer: the club pays the interpreter when it was chosen. An AI club (D31) with a barrier and the
     * money chooses the interpreter, else goes without.
     *
     * @return the pence charged (0 when none)
     */
    public static int settle(SaveGame game, Club club, com.rndmodgames.futtoboru.data.recruitment.Offer offer, Person man,
            boolean human, LocalDateTime now) {
        if (!barrier(game, club, man)) {
            offer.setGoBetween(null);
            return 0;
        }
        int fee = interpreterFee(game, club, man);
        if (!human) {
            boolean can = club.getClubBalance() != null && com.rndmodgames.futtoboru.engine.finances.BookMoney.balancePounds(club).compareTo(com.rndmodgames.futtoboru.engine.recruitment.Shortlists.pounds(fee * 20)) > 0;
            offer.setGoBetween(can ? INTERPRETER : null);
        }
        if (SECRETARY.equals(offer.getGoBetween()) && !goBetweenAvailable(game, club, man)) {
            offer.setGoBetween(null);
        }
        if (INTERPRETER.equals(offer.getGoBetween())) {
            bookFee(club, fee, now);
            return fee;
        }
        return 0;
    }

    // ----------------------------------------------------------------------------------------------- 2. a post abroad

    static int shortOf(Person man, Club club) {
        String lang = languageOf(club);
        return Math.max(0, (int) num("post.target-level") - speak(man, lang));
    }

    /** @return the weight a club abroad adds (a negative number) to a candidate for what he lacks of its language */
    public static int fit(Club club, Person man) {
        return (int) -Math.round(shortOf(man, club) * num("post.points-per-level"));
    }

    /** @return the committee confidence he starts with less, in his first season at a club abroad */
    public static int firstSeasonHandicap(Club club, Person man) {
        return (int) Math.round(shortOf(man, club) * num("post.confidence-per-level"));
    }

    // ----------------------------------------------------------------------------------------------- 3. a tour abroad

    /** @return the factor on the cost of {@code away}'s journey to {@code home}: more when it is abroad and he lacks the tongue */
    public static double tourFactor(SaveGame game, Club away, Club home) {
        if (away == null || home == null) {
            return 1;
        }
        String lang = languageOf(home);
        boolean abroad = away.getCountry() != null && home.getCountry() != null
                && !java.util.Objects.equals(away.getCountry().getDataId(), home.getCountry().getDataId());
        if (!abroad || lang.equals(languageOf(away))) {
            return 1;
        }
        Person secretary = topPostOf(game, away);
        if (secretary == null || speak(secretary, lang) >= num("talk.barrier-level")) {
            return 1;
        }
        return 1 + num("tour.surcharge");
    }

    // ----------------------------------------------------------------------------------------------- 4. learning

    /** @return the language he is learning by living where he works: his club's, unless he already has it as a native */
    static String living(SaveGame game, Person man) {
        Club club = man.getCurrentClubId() == null ? null : game.getClubById(man.getCurrentClubId());
        return club == null ? null : languageOf(club);
    }

    private static void credit(Person man, String language, double months, String why, LocalDate day) {
        SecretaryCraft c = man.craft();
        int level = speak(man, language);
        if (level >= LanguageSkill.MAX) {
            return;
        }
        double now = c.getLanguageCredit().merge(language, months * c.getLanguageRate(), Double::sum);
        double need = num("learn.months-per-level");
        if (now >= need) {
            c.getLanguageCredit().put(language, now - need);
            raise(man, language);
            CraftLearning.why(man, WhyLine.of("lang_why_" + why, WhyLine.word("language_" + language.replace('-', '_')),
                    WhyLine.rated("language_level_" + (level + 1), com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars
                            .whole(level + 2))));
        }
    }

    /** one level more in speaking and understanding (reading and writing stay as they were) */
    static void raise(Person man, String language) {
        LanguageSkill s = man.getLanguage(language);
        int lvl = Math.min(LanguageSkill.MAX, speak(man, language) + 1);
        List<LanguageSkill> list = new ArrayList<>(man.getLanguages());
        if (list.isEmpty() && LanguageData.ENGLISH.equals(language)) {
            return;
        }
        list.removeIf(x -> language.equals(x.getLanguage()));
        list.add(new LanguageSkill(language, lvl, Math.max(lvl, s != null ? s.getUnderstand() : 0),
                s != null ? s.getReadWrite() : 0));
        man.setLanguages(list);
    }

    /** the 1st of a month: a man at a club abroad earns a month of credit in its language (AI men too, D31) */
    public static void monthly(SaveGame game, LocalDate today) {
        if (game == null || today == null || today.getDayOfMonth() != 1) {
            return;
        }
        for (Person p : game.getAllPersons()) {
            if (p == null || p.getCurrentClubId() == null || topPostOf(game, game.getClubById(p.getCurrentClubId())) != p) {
                continue;
            }
            String lang = living(game, p);
            if (lang != null && !lang.equals(p.getHomeLanguage()) && !(p.getHomeLanguage() == null
                    && LanguageData.ENGLISH.equals(lang) && p.getLanguages().isEmpty())) {
                credit(p, lang, 1, "living", today);
            }
        }
    }

    /** Mondays: a man with classes pays the fee (his club's books) and earns the credit; AI men take none */
    public static void weekly(SaveGame game, LocalDate today) {
        if (game == null || today == null) {
            return;
        }
        Person me = game.getOwner();
        Club club = me == null || me.getCurrentClubId() == null ? null : game.getClubById(me.getCurrentClubId());
        if (me == null || club == null || me.getCraft() == null || me.getCraft().getClassesLanguage() == null) {
            return;
        }
        String lang = me.getCraft().getClassesLanguage();
        if (speak(me, lang) >= LanguageSkill.MAX) {
            me.getCraft().setClassesLanguage(null);
            return;
        }
        bookFee(club, classesFee(), today.atStartOfDay());
        credit(me, lang, num("classes.credit-per-week"), "classes", today);
    }

    /** FIX-SOAK4: books a language fee once: off the balance, a tagged administrative one-off in the expense history. */
    static void bookFee(Club club, int pence, LocalDateTime now) {
        if (club == null || pence <= 0) {
            return;
        }
        // ECO-06: booked in the club's own money
        BigDecimal cost = com.rndmodgames.futtoboru.engine.finances.BookMoney.toBooks(club, com.rndmodgames.futtoboru.engine.recruitment.Shortlists.pounds(pence));
        com.rndmodgames.futtoboru.data.ClubExpenses e = new com.rndmodgames.futtoboru.data.ClubExpenses(club.getId(), now,
                now, com.rndmodgames.futtoboru.engine.recruitment.Shortlists.ONE_OFF);
        e.setAdministrativeExpenses(cost);
        e.setTag(TAG_LANGUAGE);
        e.calculateTotal();
        club.addExpense(e);
        BigDecimal balance = club.getClubBalance() != null ? club.getClubBalance() : BigDecimal.ZERO;
        club.setClubBalance(balance.subtract(cost));
        club.setSeasonExpenditure(club.getSeasonExpenditure().add(cost));
        club.setMonthExpenditure(club.getMonthExpenditure().add(cost));
    }

    public static int classesFee() {
        return (int) Math.round(num("classes.fee"));
    }

    /** the lever: classes in a language ({@code null} to stop); only the player's man may take them */
    public static void setClasses(Person man, String language) {
        man.craft().setClassesLanguage(language);
    }

    /** @return the languages he may take classes in: those of the data he does not yet speak as a native */
    public static List<String> classChoices(Person man) {
        List<String> out = new ArrayList<>();
        LanguageData data = DatabaseLoader.getInstance() != null ? DatabaseLoader.getInstance().getLanguageData() : null;
        if (data == null) {
            return out;
        }
        for (String id : data.getLanguages().keySet()) {
            if (speak(man, id) < LanguageSkill.MAX) {
                out.add(id);
            }
        }
        return out;
    }

    /** a small helper for the why line of the lever: the key of the line that says what the classes do */
    public static boolean learning(Person man) {
        return man.getCraft() != null && man.getCraft().getClassesLanguage() != null;
    }
}
