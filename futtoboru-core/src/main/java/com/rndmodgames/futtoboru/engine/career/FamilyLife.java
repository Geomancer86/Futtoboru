package com.rndmodgames.futtoboru.engine.career;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.MonthDay;
import java.time.Period;
import java.time.temporal.ChronoUnit;
import java.util.List;

import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Family;
import com.rndmodgames.futtoboru.data.Kin;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.country.CountryContext;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.generators.NameGenerator;
import com.rndmodgames.futtoboru.system.generators.NameSex;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * SUCC-05 (D83, docs/design/SUCCESSION_V2.md 3.1, 8, 11 Q-5): the player's man's family as life events, every number
 * from {@link FamilyRules} by his club's country and the date (placeholders, D30):
 * <ul>
 * <li><b>Brothers and sisters</b> are drawn at New Game ({@link #atNewGame}): 0 to {@code siblings-max}, born within
 * {@code sibling-age-gap} years of him, so heirs exist even for a bachelor.</li>
 * <li><b>Marriage</b> is a letter, never automatic: from {@code marry-age-min} (up to {@code marry-offer-age-last}),
 * once a year after his birthday, his friends propose a bride. Marry / Not yet / Not for me, with a why line; an
 * unanswered letter is "not yet" at its reply-by day. "Not for me" ends the letters.</li>
 * <li><b>Children</b> come to a married man on the 1st of a month by seeded chance: never sooner than
 * {@code child-spacing-min} years after the wedding or the last birth, at the latest {@code child-spacing-max} years
 * after, up to {@code child-cap}, while his wife is no older than {@code mother-age-max}. A letter names the child.</li>
 * </ul>
 * Names come from the club country's name pool for the birth year and sex ({@link NameGenerator}); a child takes both
 * surnames where the country's custom says so ({@link FamilyRules#twoSurnames}). Every draw is a named fork of the
 * game's seed (the man's id and the day in the name), so no other stream moves. AI families are SUCC-15; the family
 * screen SUCC-13; children's ageing SUCC-14.
 */
public final class FamilyLife {

    public static final String MSG_MARRIAGE = "FAMILY_MARRIAGE";
    public static final String MSG_BIRTH = "FAMILY_BIRTH";
    /** SUCC-06: the schooling letter of a child at the leaving age (ground staff / grammar / a trade) */
    public static final String MSG_SCHOOLING = "FAMILY_SCHOOLING";

    public static final String PENDING = "pending";
    public static final String NOT_YET = "not-yet";
    public static final String NEVER = "never";
    public static final String MARRY = "marry";
    /** the answers to a marriage letter, in button order */
    public static final List<String> ANSWERS = List.of(MARRY, NOT_YET, NEVER);

    private FamilyLife() {
    }

    // -------------------------------------------------------------------------------------------- New Game

    /** New Game: the owner's brothers and sisters and, from marriage age, his marriage and children (none without a birth day). */
    public static void atNewGame(SaveGame game) {
        Person owner = game != null ? game.getOwner() : null;
        if (owner == null || game.getGameDate() == null) {
            return;
        }
        LocalDate today = game.getGameDate().toLocalDate();
        String country = countryOf(game);
        RandomSource root = root(game);
        drawSiblings(owner, country, today, root);
        // FIX-SUCC (SUCCESSION_V2 11): a man of marriage age or older starts with his past (wife, children by the
        // country's spacing, no letters), so a career played to retirement can offer an heir
        if (owner.getBirthDate() != null) {
            backfillMarriage(owner, country, today, root.fork("family:backfill:" + key(owner)));
        }
    }

    /**
     * Draws the man's brothers and sisters once (a second call keeps them).
     *
     * @return his brothers and sisters
     */
    public static List<Kin> drawSiblings(Person man, String country, LocalDate today, RandomSource root) {
        Family f = man.family();
        if (f.isSiblingsDrawn() || man.getBirthDate() == null) {
            return f.getSiblings();
        }
        LocalDate born = man.getBirthDate().toLocalDate();
        int year = born.getYear();
        RandomSource rng = root.fork("family:siblings:" + key(man));
        int n = rng.nextInt(Math.max(0, FamilyRules.siblingsMax(country, year)) + 1);
        int gapDays = Math.max(1, FamilyRules.siblingAgeGap(country, year)) * 365;
        for (int i = 0; i < n; i++) {
            int days = rng.nextInt(-gapDays, gapDays + 1);
            if (Math.abs(days) < 300) { // not his twin: at least ten months apart
                days = days < 0 ? days - 300 : days + 300;
            }
            LocalDate b = born.plusDays(days);
            if (today != null && b.isAfter(today)) {
                b = born.minusDays(Math.abs(days)); // not born yet: the elder instead
            }
            NameSex sex = rng.nextBoolean() ? NameSex.MALE : NameSex.FEMALE;
            String[] name = name(country, b.getYear(), sex, rng.fork("name:" + i));
            f.getSiblings().add(new Kin(Kin.SIBLING, name[0], man.getLastname(), b, sex));
        }
        f.setSiblingsDrawn(true);
        return f.getSiblings();
    }

    /**
     * SUCC-15 (D83): an AI man's family, drawn lazily the first time it is wanted (his club's succession), by the same
     * data and code as the owner's save-14 backfill: brothers and sisters, then a marriage at his country's age and
     * children by its spacing up to {@code today}. Named forks of the game's seed keyed by his id, so the draw is the
     * same whenever it is asked; a family already drawn is kept. No letters: nobody reads an AI family.
     *
     * @return his family
     */
    public static Family ensureAi(SaveGame game, Person man, String country, LocalDate today) {
        if (game == null || man == null || today == null || man.getBirthDate() == null) {
            return man != null ? man.getFamily() : null;
        }
        if (man.getFamily() != null && man.getFamily().isSiblingsDrawn()) {
            return man.getFamily();
        }
        RandomSource root = root(game);
        drawSiblings(man, country, today, root);
        backfillMarriage(man, country, today, root.fork("family:backfill:" + key(man)));
        return man.getFamily();
    }

    // -------------------------------------------------------------------------------------------- the day

    /**
     * The day step: a marriage letter past its reply-by day lapses to "not yet"; the year's marriage letter when one
     * is due; on the 1st of a month a child may be born. The owner only (AI families: SUCC-15).
     *
     * @return the letters written today
     */
    public static int daily(SaveGame game, LocalDateTime now, MessageManager messages) {
        Person owner = game != null ? game.getOwner() : null;
        if (owner == null || now == null) {
            return 0;
        }
        LocalDate today = now.toLocalDate();
        String country = countryOf(game);
        Family f = owner.getFamily();
        if (f != null && PENDING.equals(f.getMarriageAnswer()) && f.getMarriageReplyBy() != null
                && today.isAfter(f.getMarriageReplyBy())) {
            settle(owner, NOT_YET, today); // the default: no answer is never a marriage
        }
        int written = 0;
        if (offerDue(owner, country, today)) {
            deliver(game, writeOffer(game, owner, country, now), messages);
            written++;
        }
        if (today.getDayOfMonth() == 1 && birthDue(owner, country, today, root(game))) {
            deliver(game, birth(owner, country, today, root(game)), messages);
            written++;
        }
        written += schoolingDaily(game, owner, country, now, messages);
        if (today.getDayOfMonth() == 1) {
            written += FamilyKids.monthly(game, now, messages);
        }
        return written;
    }

    // -------------------------------------------------------------------------------------------- schooling (SUCC-06)

    /**
     * SUCC-06 (3.1): a child who reaches the country's school leaving age gets one letter offering the paths of
     * {@link Heirs#PATHS}; an unanswered letter lapses to the club's ground staff at its reply-by day.
     *
     * @return the letters written today
     */
    static int schoolingDaily(SaveGame game, Person man, String country, LocalDateTime now, MessageManager messages) {
        Family f = man.getFamily();
        if (f == null || f.getChildren().isEmpty()) {
            return 0;
        }
        LocalDate today = now.toLocalDate();
        int written = 0;
        for (Kin child : f.getChildren()) {
            if (!child.isAlive() || child.getBirthDate() == null || child.getSchooling() != null) {
                continue;
            }
            if (child.getSchoolingLetterId() != null) {
                if (child.getSchoolingReplyBy() != null && today.isAfter(child.getSchoolingReplyBy())) {
                    child.setSchooling(Heirs.GROUND_STAFF); // the default: the boy goes to the club's ground staff
                }
                continue;
            }
            if (child.ageOn(today) >= FamilyRules.leaveSchoolAge(country, today.getYear())) {
                deliver(game, writeSchooling(game, man, child, country, now), messages);
                written++;
            }
        }
        return written;
    }

    /** Writes the schooling letter of a child (why line and what each path seeds) and marks him asked. */
    static Message writeSchooling(SaveGame game, Person man, Kin child, String country, LocalDateTime now) {
        LocalDate today = now.toLocalDate();
        int year = today.getYear();
        LocalDate replyBy = today.plusDays(Math.max(1, FamilyRules.marriageReplyDays(country, year)));
        String word = LanguageModLoader.getValue(child.getSex() == NameSex.FEMALE ? "family_daughter" : "family_son");
        StringBuilder paths = new StringBuilder();
        for (String path : Heirs.PATHS) {
            paths.append("\n").append(LanguageModLoader.getValue(schoolingButtonKey(path))).append(": ")
                    .append(seedLine(path, country, year));
        }
        Message m = new Message();
        m.setId(game.nextLetterId());
        m.setCategory(MessageCategory.SYSTEM);
        m.setMessageType(MSG_SCHOOLING);
        m.setPriority(MessagePriority.NORMAL);
        m.setMessageTime(now);
        m.setActionData(man.getId());
        m.setTitle(LanguageModLoader.format("family_schooling_title", child.fullName()));
        m.setPlainTextMessage(LanguageModLoader.format("family_schooling_body", child.fullName(), word,
                child.ageOn(today), GameFormat.mediumDate(replyBy), paths.toString())
                + "\n\n" + LanguageModLoader.format("family_schooling_why", countryName(country, today),
                        FamilyRules.leaveSchoolAge(country, year)));
        m.setIsRead(false);
        m.setIsDeleted(false);
        ReplyMarks.mark(m, replyBy);
        child.setSchoolingLetterId(m.getId());
        child.setSchoolingReplyBy(replyBy);
        Log.info(Log.ENGINE_JOBS, "FamilyLife", "schooling letter: " + child.fullName());
        return m;
    }

    /** @return what a path seeds, in words (from the data), for the letter and the family screen */
    public static String seedLine(String path, String country, int year) {
        String key = switch (path) {
        case Heirs.GRAMMAR -> "family_schooling_seed_grammar";
        case Heirs.TRADE -> "family_schooling_seed_trade";
        default -> "family_schooling_seed_ground_staff";
        };
        return LanguageModLoader.format(key,
                FamilyRules.schoolingSeed(path, "judging", country, year),
                FamilyRules.schoolingSeed(path, "dressing-room", country, year),
                FamilyRules.schoolingSeed(path, "committee", country, year),
                FamilyRules.schoolingSeed(path, "fan-tiers", country, year),
                FamilyRules.schoolingSeed(path, "press", country, year),
                FamilyRules.schoolingSeed(path, "administration", country, year),
                FamilyRules.schoolingSeed(path, "negotiating", country, year));
    }

    /** @return the bundle key of a schooling path's button */
    public static String schoolingButtonKey(String path) {
        return "family_schooling_" + path.replace('-', '_');
    }

    /** @return the child a schooling letter asks about, or null */
    public static Kin schoolingChild(SaveGame game, Message letter) {
        Person owner = game != null ? game.getOwner() : null;
        if (owner == null || owner.getFamily() == null || letter == null || letter.getId() == null
                || !MSG_SCHOOLING.equals(letter.getMessageType())) {
            return null;
        }
        for (Kin k : owner.getFamily().getChildren()) {
            if (letter.getId().equals(k.getSchoolingLetterId())) {
                return k;
            }
        }
        return null;
    }

    /** @return true once the child's path is chosen (or the letter lapsed), or the child is not on the list */
    public static boolean schoolingAnswered(SaveGame game, Message letter) {
        Kin k = schoolingChild(game, letter);
        return k == null || k.getSchooling() != null;
    }

    /**
     * The player chooses a child's schooling path. The choice seeds the child's skills when he becomes an heir.
     *
     * @return true when the choice was taken (the letter was waiting and the path is one of {@link Heirs#PATHS})
     */
    public static boolean chooseSchooling(SaveGame game, Message letter, String path) {
        Kin k = schoolingChild(game, letter);
        if (k == null || k.getSchooling() != null || !Heirs.PATHS.contains(path)) {
            return false;
        }
        k.setSchooling(path);
        letter.setIsRead(true);
        letter.setAnsweredChoice(LanguageModLoader.getValue(schoolingButtonKey(path)));
        return true;
    }

    /** @return true when the man is owed this year's marriage letter today */
    public static boolean offerDue(Person man, String country, LocalDate today) {
        if (man.getBirthDate() == null) {
            return false;
        }
        Family f = man.getFamily();
        if (f != null && (f.isMarried() || PENDING.equals(f.getMarriageAnswer()) || NEVER.equals(f.getMarriageAnswer())
                || MARRY.equals(f.getMarriageAnswer()))) {
            return false;
        }
        if (f != null && f.getLastOfferYear() != null && f.getLastOfferYear() >= today.getYear()) {
            return false;
        }
        LocalDate born = man.getBirthDate().toLocalDate();
        int age = Period.between(born, today).getYears();
        int year = today.getYear();
        if (age < marryAgeOf(man, country, year) || age > FamilyRules.marryOfferAgeLast(country, year)) {
            return false;
        }
        return !MonthDay.from(today).isBefore(MonthDay.from(born)); // after his birthday this year
    }

    /** @return the age his first marriage letter is due: the sourced mean with a seeded spread, else the placeholder minimum */
    public static int marryAgeOf(Person man, String country, int year) {
        int a = FamilyRules.firstMarriageAge(country, year, true, key(man));
        return a >= 0 ? a : FamilyRules.marryAgeMin(country, year);
    }

    /** Writes the marriage letter (the proposed bride is drawn now) and marks the family pending. */
    static Message writeOffer(SaveGame game, Person man, String country, LocalDateTime now) {
        LocalDate today = now.toLocalDate();
        Family f = man.family();
        Kin bride = drawBride(man, country, today, root(game).fork("family:bride:" + key(man) + ":" + today));
        int replyDays = Math.max(1, FamilyRules.marriageReplyDays(country, today.getYear()));
        LocalDate replyBy = today.plusDays(replyDays);
        int year = today.getYear();
        Message m = new Message();
        m.setId(game.nextLetterId());
        m.setCategory(MessageCategory.SYSTEM);
        m.setMessageType(MSG_MARRIAGE);
        m.setPriority(MessagePriority.NORMAL);
        m.setMessageTime(now);
        m.setActionData(man.getId());
        m.setTitle(LanguageModLoader.format("family_marriage_title", bride.fullName()));
        m.setPlainTextMessage(LanguageModLoader.format("family_marriage_body", bride.fullName(),
                bride.ageOn(today), GameFormat.mediumDate(replyBy))
                + "\n\n" + whyMarriage(man, country, today));
        m.setIsRead(false);
        m.setIsDeleted(false);
        ReplyMarks.mark(m, replyBy);
        f.setProposed(bride);
        f.setMarriageAnswer(PENDING);
        f.setMarriageLetterId(m.getId());
        f.setMarriageReplyBy(replyBy);
        f.setLastOfferYear(year);
        Log.info(Log.ENGINE_JOBS, "FamilyLife", "marriage letter: " + bride.fullName());
        return m;
    }

    /** @return the why line of a marriage letter (his age, the country's usual band) */
    public static String whyMarriage(Person man, String country, LocalDate today) {
        int year = today.getYear();
        int age = man.getBirthDate() == null ? 0 : Period.between(man.getBirthDate().toLocalDate(), today).getYears();
        return LanguageModLoader.format("family_marriage_why", age, countryName(country, today),
                FamilyRules.marryAgeMin(country, year), FamilyRules.marryAgeMax(country, year));
    }

    /** The bride: up to {@code spouse-age-gap} years younger than him, a name of the country for her birth year. */
    static Kin drawBride(Person man, String country, LocalDate today, RandomSource rng) {
        LocalDate born = man.getBirthDate() != null ? man.getBirthDate().toLocalDate() : today.minusYears(30);
        int year = today.getYear();
        int gapMax = Math.max(0, FamilyRules.spouseAgeGap(country, year));
        LocalDate b = born.plusYears(rng.nextInt(gapMax + 1)).plusDays(rng.nextInt(365));
        // never younger than the youngest age men marry at less the gap (a girl is no bride)
        LocalDate youngest = today.minusYears(Math.max(0, FamilyRules.marryAgeMin(country, year) - gapMax));
        if (b.isAfter(youngest)) {
            b = youngest;
        }
        String[] name = name(country, b.getYear(), NameSex.FEMALE, rng.fork("name"));
        return new Kin(Kin.SPOUSE, name[0], name[1], b, NameSex.FEMALE);
    }

    // -------------------------------------------------------------------------------------------- the answer

    /** @return true while the letter waits for the player's answer */
    public static boolean canAnswer(SaveGame game, Message letter) {
        return !answered(game, letter);
    }

    /** @return true once the marriage letter is answered, lapsed or superseded */
    public static boolean answered(SaveGame game, Message letter) {
        Person owner = game != null ? game.getOwner() : null;
        Family f = owner != null ? owner.getFamily() : null;
        return f == null || !PENDING.equals(f.getMarriageAnswer()) || letter == null || letter.getId() == null
                || !letter.getId().equals(f.getMarriageLetterId());
    }

    /**
     * The player answers the marriage letter: {@link #MARRY}, {@link #NOT_YET} or {@link #NEVER}.
     *
     * @return true when the answer was taken (the letter was waiting)
     */
    public static boolean answer(SaveGame game, Message letter, String answer) {
        if (letter == null || !MSG_MARRIAGE.equals(letter.getMessageType()) || !ANSWERS.contains(answer)
                || !canAnswer(game, letter)) {
            return false;
        }
        LocalDate today = game.getGameDate() != null ? game.getGameDate().toLocalDate() : null;
        settle(game.getOwner(), answer, today);
        letter.setIsRead(true);
        letter.setAnsweredChoice(LanguageModLoader.getValue(buttonKey(answer)));
        return true;
    }

    /** @return the answer the family gave last (null when never asked) */
    public static String answerOf(SaveGame game) {
        Person owner = game != null ? game.getOwner() : null;
        return owner != null && owner.getFamily() != null ? owner.getFamily().getMarriageAnswer() : null;
    }

    /** @return the bundle key of an answer's button */
    public static String buttonKey(String answer) {
        return "family_marriage_" + answer.replace('-', '_');
    }

    static void settle(Person man, String answer, LocalDate today) {
        Family f = man.family();
        if (MARRY.equals(answer) && f.getProposed() != null) {
            f.setSpouse(f.getProposed());
            f.setMarriedOn(today);
        }
        f.setMarriageAnswer(answer);
        f.setProposed(null);
        f.setMarriageReplyBy(null);
    }

    // -------------------------------------------------------------------------------------------- children

    /**
     * @return true when a child is born to the man today: married, his wife alive and no older than
     *         {@code mother-age-max}, fewer than {@code child-cap} children, at least {@code child-spacing-min} years
     *         since the wedding or the last birth, then a seeded chance each month and certain at
     *         {@code child-spacing-max} years
     */
    public static boolean birthDue(Person man, String country, LocalDate today, RandomSource root) {
        Family f = man.getFamily();
        if (f == null || !f.isMarried() || !f.getSpouse().isAlive()) {
            return false;
        }
        int year = today.getYear();
        if (f.getChildren().size() >= FamilyRules.childCap(country, year)
                || f.getSpouse().ageOn(today) > FamilyRules.motherAgeMax(country, year)) {
            return false;
        }
        LocalDate since = f.lastBirth() != null ? f.lastBirth() : f.getMarriedOn();
        if (since == null) {
            return false;
        }
        long months = ChronoUnit.MONTHS.between(since, today);
        int min = Math.max(1, FamilyRules.childSpacingMin(country, year)) * 12;
        int max = Math.max(min, FamilyRules.childSpacingMax(country, year) * 12);
        if (months < min) {
            return false;
        }
        if (months >= max) {
            return true;
        }
        double chance = 1.0 / (max - min + 1);
        return root.fork("family:birth:" + key(man) + ":" + today).nextDouble() < chance;
    }

    /** A child is born today: on the family list, and the letter that says so. */
    static Message birth(Person man, String country, LocalDate today, RandomSource root) {
        Family f = man.family();
        RandomSource rng = root.fork("family:child:" + key(man) + ":" + today);
        Kin child = child(man, f.getSpouse(), country, today, rng);
        f.getChildren().add(child);
        int year = today.getYear();
        Message m = new Message();
        m.setCategory(MessageCategory.SYSTEM);
        m.setMessageType(MSG_BIRTH);
        m.setPriority(MessagePriority.NORMAL);
        m.setMessageTime(today.atStartOfDay());
        m.setActionData(man.getId());
        String word = LanguageModLoader.getValue(child.getSex() == NameSex.FEMALE ? "family_daughter" : "family_son");
        m.setTitle(LanguageModLoader.format("family_birth_title", word, child.fullName()));
        m.setPlainTextMessage(LanguageModLoader.format("family_birth_body", f.getSpouse().fullName(), word,
                GameFormat.mediumDate(today), child.fullName())
                + "\n\n" + LanguageModLoader.format("family_birth_why", countryName(country, today),
                        FamilyRules.childSpacingMin(country, year), FamilyRules.childSpacingMax(country, year),
                        FamilyRules.childCap(country, year)));
        m.setIsRead(false);
        m.setIsDeleted(false);
        Log.info(Log.ENGINE_JOBS, "FamilyLife", "a child is born: " + child.fullName());
        return m;
    }

    /** A child of the man and his wife born on {@code day}: a name of the country, the country's surname custom. */
    static Kin child(Person man, Kin mother, String country, LocalDate day, RandomSource rng) {
        NameSex sex = rng.nextBoolean() ? NameSex.MALE : NameSex.FEMALE;
        String[] name = name(country, day.getYear(), sex, rng.fork("name"));
        return new Kin(Kin.CHILD, name[0], surname(man, mother, country, day.getYear()), day, sex);
    }

    /** @return the child's surname: the father's, or the father's first and the mother's first (two surnames) */
    static String surname(Person man, Kin mother, String country, int year) {
        String father = man.getLastname() == null ? "" : man.getLastname().trim();
        if (!FamilyRules.twoSurnames(country, year) || mother == null || mother.getLastname() == null
                || mother.getLastname().isBlank()) {
            return father;
        }
        return (first(father) + " " + first(mother.getLastname().trim())).trim();
    }

    private static String first(String surname) {
        int at = surname.indexOf(' ');
        return at > 0 ? surname.substring(0, at) : surname;
    }

    // -------------------------------------------------------------------------------------------- save 14

    /**
     * Save 13 to 14: a loaded owner gets his brothers and sisters; one of marriage age or older is married at the
     * country's age with children by its spacing up to today (no letters: it is his past). Seeded, once (a family
     * already drawn is left alone).
     */
    public static void backfill(SaveGame game) {
        Person owner = game != null ? game.getOwner() : null;
        if (owner == null || owner.getBirthDate() == null || game.getGameDate() == null
                || (owner.getFamily() != null && owner.getFamily().isSiblingsDrawn())) {
            return;
        }
        LocalDate today = game.getGameDate().toLocalDate();
        String country = countryOf(game);
        RandomSource root = root(game);
        drawSiblings(owner, country, today, root);
        backfillMarriage(owner, country, today, root.fork("family:backfill:" + key(owner)));
        Log.info(Log.SYSTEM_INIT, "FamilyLife", "save 14: family backfilled for the owner");
    }

    /** The marriage and children of a man of marriage age or older, up to today. */
    static void backfillMarriage(Person man, String country, LocalDate today, RandomSource rng) {
        Family f = man.family();
        if (f.isMarried()) {
            return;
        }
        LocalDate born = man.getBirthDate().toLocalDate();
        int age = Period.between(born, today).getYears();
        int sourced = FamilyRules.firstMarriageAge(country, born.getYear() + age, true, key(man));
        int minAge = sourced >= 0 ? sourced : FamilyRules.marryAgeMin(country, born.getYear() + age);
        if (age < minAge) {
            return;
        }
        int at;
        if (sourced >= 0) {
            at = sourced;
        } else {
            int wedYear = born.plusYears(minAge).getYear();
            int lo = FamilyRules.marryAgeMin(country, wedYear);
            int hi = Math.max(lo, FamilyRules.marryAgeMax(country, wedYear));
            at = Math.min(age, lo + rng.nextInt(hi - lo + 1));
        }
        LocalDate wed = born.plusYears(at).plusDays(rng.nextInt(365));
        if (wed.isAfter(today)) {
            wed = today;
        }
        Kin bride = drawBride(man, country, wed, rng.fork("bride"));
        f.setSpouse(bride);
        f.setMarriedOn(wed);
        f.setMarriageAnswer(MARRY);
        f.setLastOfferYear(today.getYear());
        LocalDate cursor = wed;
        for (int i = 0; i < 64; i++) {
            int y = cursor.getYear();
            int min = Math.max(1, FamilyRules.childSpacingMin(country, y)) * 12;
            int max = Math.max(min, FamilyRules.childSpacingMax(country, y) * 12);
            LocalDate next = cursor.plusMonths(min + rng.nextInt(max - min + 1));
            if (next.isAfter(today) || f.getChildren().size() >= FamilyRules.childCap(country, next.getYear())
                    || bride.ageOn(next) > FamilyRules.motherAgeMax(country, next.getYear())) {
                break;
            }
            f.getChildren().add(child(man, bride, country, next, rng.fork("child:" + i)));
            cursor = next;
        }
    }

    // -------------------------------------------------------------------------------------------- helpers

    /** @return the country whose rules and names the owner's family follows: his club's (CountryContext.home) */
    public static String countryOf(SaveGame game) {
        return CountryContext.home(game);
    }

    static RandomSource root(SaveGame game) {
        return RandomSource.seeded(game.getSeed() != null ? game.getSeed() : 0L);
    }

    private static String key(Person man) {
        return man.getId() != null ? String.valueOf(man.getId()) : (man.getName() + "_" + man.getLastname());
    }

    static void deliver(SaveGame game, Message m, MessageManager messages) {
        if (m.getId() == null) {
            m.setId(game.nextLetterId());
        }
        if (messages != null) {
            messages.deliverMessage(m);
        } else if (game.getAllMessages() != null) {
            game.getAllMessages().add(m);
        }
    }

    static String countryName(String country, LocalDate day) {
        Country c = CountryContext.country(country);
        String name = c != null ? c.getNameOn(day) : null;
        return name != null ? name : country;
    }

    /** @return {first, last} from the country's name pool for the birth year and sex; blanks when there is none */
    static String[] name(String country, int birthYear, NameSex sex, RandomSource rng) {
        try {
            Country c = CountryContext.country(CountryContext.namesFrom(country));
            String[] n = NameGenerator.generateName(c, birthYear, sex, rng);
            if (n != null && n.length >= 2) {
                return n;
            }
        } catch (RuntimeException e) {
            Log.warn(Log.ENGINE_JOBS, "FamilyLife", "no name pool for " + country + ": " + e);
        }
        return new String[] { "", "" };
    }
}
