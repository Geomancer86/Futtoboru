package com.rndmodgames.futtoboru.engine.career;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.rndmodgames.futtoboru.data.Boy;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Family;
import com.rndmodgames.futtoboru.data.Kin;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.engine.regen.Regens;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.generators.PlayerAttributeGenerator;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.generators.NameSex;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * SUCC-14 (D83 Q-5, docs/design/SUCCESSION_V2.md 3.1): the lives of the owner's children, on the 1st of each month.
 * A child reaching the country's school leaving age ({@link FamilyRules#leaveSchoolAge}) takes a path by seeded
 * weights from family.json: stays at school, a trade, football (sons only) or leaves home. A football son plays a
 * first match at {@code first-match-age}; a grown child may marry from {@code child-marry-age}. Each is a dated entry
 * ({@link FamilyEvents}); the leaving, the first match and the marriage write an inbox line. Every draw is a named
 * fork of the game's seed (the child and the day in the name), so no other stream moves. The choice of a schooling
 * letter is SUCC-06, not here.
 */
public final class FamilyKids {

    public static final String MSG_CHILD = "FAMILY_CHILD";

    public static final String SCHOOL = "school";
    public static final String TRADE = "trade";
    public static final String FOOTBALL = "football";
    public static final String HOME = "leave";
    /** the paths, in draw order */
    public static final java.util.List<String> PATHS = java.util.List.of(SCHOOL, TRADE, FOOTBALL, HOME);

    private FamilyKids() {
    }

    /**
     * The monthly step for the owner's children.
     *
     * @return the letters written
     */
    public static int monthly(SaveGame game, LocalDateTime now, MessageManager messages) {
        Person owner = game != null ? game.getOwner() : null;
        Family f = owner != null ? owner.getFamily() : null;
        if (f == null || now == null) {
            return 0;
        }
        LocalDate today = now.toLocalDate();
        String country = FamilyLife.countryOf(game);
        RandomSource root = FamilyLife.root(game);
        int written = 0;
        for (Kin child : f.getChildren()) {
            if (!child.isAlive() || child.getBirthDate() == null) {
                continue;
            }
            for (Message m : step(owner, f, child, country, today, root, true)) {
                FamilyLife.deliver(game, m, messages);
                written++;
            }
            if (FOOTBALL.equals(child.getPath()) && child.getPersonId() == null
                    && child.getSex() != NameSex.FEMALE) {
                joinBoys(game, owner, child, today, root.fork("family:boy:" + owner.getId() + ":"
                        + child.getBirthDate() + ":" + child.getName()));
            }
        }
        return written;
    }

    /** One child's month for a kinsman with no schooling letter (seeded path): the letters that came of it. */
    static java.util.List<Message> step(Person man, Family f, Kin child, String country, LocalDate today,
            RandomSource root) {
        return step(man, f, child, country, today, root, false);
    }

    /**
     * One child's month. For the player's own child ({@code ownChild}) the schooling letter's answer, or its lapse,
     * decides the path (ground staff: football, grammar: school, trade: trade); the child waits for it. For kin
     * who get no letter (siblings' children, nephews; AI families later) the path is seeded by the data's weights.
     */
    static java.util.List<Message> step(Person man, Family f, Kin child, String country, LocalDate today,
            RandomSource root, boolean ownChild) {
        java.util.List<Message> out = new java.util.ArrayList<>();
        int year = today.getYear();
        int age = child.ageOn(today);
        String id = man.getId() + ":" + child.getBirthDate() + ":" + child.getName();
        if (child.getPath() == null) {
            if (age < FamilyRules.leaveSchoolAge(country, year)) {
                return out;
            }
            if (ownChild) {
                if (child.getSchooling() == null) {
                    return out; // the letter is still open: its answer decides
                }
                child.setPath(pathOfSchooling(child));
            } else {
                child.setPath(path(child, country, year, root.fork("family:path:" + id + ":" + today)));
            }
            child.setLeftSchoolOn(today);
            out.add(letter(man, today, "family_leave_title", "family_leave_body", child,
                    pathWord(child.getPath()), age));
        }
        if (FOOTBALL.equals(child.getPath()) && child.getFirstMatchOn() == null
                && age >= FamilyRules.firstMatchAge(country, year)) {
            child.setFirstMatchOn(today);
            out.add(letter(man, today, "family_match_title", "family_match_body", child, null, age));
        }
        if (child.getMarriedOn() == null && age >= childWedAge(child, country, year, id)
                && root.fork("family:wed:" + id + ":" + today).nextDouble() < 1.0 / 12) {
            String[] n = FamilyLife.name(country, today.getYear() - age, child.getSex() == NameSex.FEMALE
                    ? NameSex.MALE : NameSex.FEMALE, root.fork("family:partner:" + id));
            child.setPartner((n[0] + " " + n[1]).trim());
            child.setMarriedOn(today);
            out.add(letter(man, today, "family_childwed_title", "family_childwed_body", child, child.getPartner(),
                    age));
        }
        return out;
    }

    /** @return the age a grown child marries at: the sourced mean for his or her sex with a seeded spread, else the placeholder */
    static int childWedAge(Kin child, String country, int year, String id) {
        int a = FamilyRules.firstMarriageAge(country, year, child.getSex() != NameSex.FEMALE, id);
        return a >= 0 ? a : FamilyRules.childMarryAge(country, year);
    }

    /** @return the path in a word ("-" before one is taken) */
    public static String pathWord(String path) {
        if (path == null) {
            return "-";
        }
        return switch (path) {
        case SCHOOL -> LanguageModLoader.getValue("family_path_school");
        case TRADE -> LanguageModLoader.getValue("family_path_trade");
        case FOOTBALL -> LanguageModLoader.getValue("family_path_football");
        default -> LanguageModLoader.getValue("family_path_leave");
        };
    }

    /** @return the path a schooling answer maps to; a daughter's ground-staff answer leaves home (no football) */
    static String pathOfSchooling(Kin child) {
        return switch (child.getSchooling()) {
        case Heirs.GRAMMAR -> SCHOOL;
        case Heirs.TRADE -> TRADE;
        default -> child.getSex() == NameSex.FEMALE ? HOME : FOOTBALL;
        };
    }

    /**
     * A football son's real youth chance: he joins the club's boys list ({@link Boy}, followed by the owner's club)
     * as a real person with the kin's name and birth day. Draws only from the fork given.
     *
     * @return the boy, or null when there is no club
     */
    static Boy joinBoys(SaveGame game, Person man, Kin child, LocalDate today, RandomSource rng) {
        Long clubId = man.getCurrentClubId();
        if (clubId == null || child.getBirthDate() == null) {
            return null;
        }
        int age = Math.max(Regens.BOY_YOUNGEST, Math.min(Regens.BOY_PRO_AGE - 1, child.ageOn(today)));
        Person person = new Person();
        person.setName(child.getName());
        person.setLastname(child.getLastname());
        person.setBirthDate(child.getBirthDate().atStartOfDay());
        person.setPrimaryProfession(DatabaseLoader.getInstance().getProfessionByDataId(Profession.PLAYER));
        String country = FamilyLife.countryOf(game);
        Country home = DatabaseLoader.getInstance().getCountryByDataId(country);
        person.setCountry(home);
        person.setCurrentCountry(home);
        game.assignId(person);
        Player player = new Player();
        player.setId(person.getId());
        player.setPerson(person);
        new PlayerAttributeGenerator().generatePlayerAttributes(player, person, today.atStartOfDay(),
                rng.fork("attributes"));
        Regens.rederive(player);
        Regens.scaleToAge(player, age);
        Boy boy = new Boy();
        boy.setPlayer(player);
        boy.setAge(age);
        boy.setYearNoted(today.getYear());
        boy.setHomeCountry(country);
        boy.getFollowedBy().add(clubId);
        game.getBoys().add(boy);
        child.setPersonId(person.getId());
        return boy;
    }

    /** @return the child's path: seeded by the data's weights; a daughter never plays football */
    static String path(Kin child, String country, int year, RandomSource rng) {
        int[] w = new int[PATHS.size()];
        int total = 0;
        for (int i = 0; i < w.length; i++) {
            w[i] = FOOTBALL.equals(PATHS.get(i)) && child.getSex() == NameSex.FEMALE ? 0
                    : Math.max(0, FamilyRules.pathWeight(PATHS.get(i), country, year));
            total += w[i];
        }
        if (total <= 0) {
            return HOME;
        }
        int r = rng.nextInt(total);
        for (int i = 0; i < w.length; i++) {
            if (r < w[i]) {
                return PATHS.get(i);
            }
            r -= w[i];
        }
        return HOME;
    }

    private static Message letter(Person man, LocalDate today, String titleKey, String bodyKey, Kin child,
            String extra, int age) {
        Message m = new Message();
        m.setCategory(MessageCategory.SYSTEM);
        m.setMessageType(MSG_CHILD);
        m.setPriority(MessagePriority.NORMAL);
        m.setMessageTime(today.atStartOfDay());
        m.setActionData(man.getId());
        m.setTitle(LanguageModLoader.format(titleKey, child.fullName()));
        m.setPlainTextMessage(LanguageModLoader.format(bodyKey, child.fullName(), age,
                GameFormat.mediumDate(today), extra == null ? "" : extra));
        m.setIsRead(false);
        m.setIsDeleted(false);
        return m;
    }
}
