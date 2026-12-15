package com.rndmodgames.futtoboru.engine.jobs;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.CommitteeMember;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Kin;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.jobs.SuccessionOffer;
import com.rndmodgames.futtoboru.engine.career.FamilyLife;
import com.rndmodgames.futtoboru.engine.career.FamilyRules;
import com.rndmodgames.futtoboru.engine.career.Heirs;
import com.rndmodgames.futtoboru.engine.career.Inheritance;
import com.rndmodgames.futtoboru.engine.career.SuccessionRules;
import com.rndmodgames.futtoboru.engine.committee.CommitteeManager;
import com.rndmodgames.futtoboru.engine.country.CountryContext;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.generators.NameGenerator;
import com.rndmodgames.futtoboru.system.generators.NameSex;
import com.rndmodgames.futtoboru.system.newgame.Backgrounds;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * SUCC-03 (D83, docs/design/SUCCESSION_V2.md 3, 6, Q-8, Q-9): the successor kinds as one {@link SuccessionChoices.Provider}.
 * It offers 3 to 5 men of the kinds protege (the club's assistant, coach, trainer or captain), ex-player (its retired
 * former men), local (a committee man, the press, a man of the town's name pools) and stranger (real out-of-work
 * secretaries and managers first, then generated fill). Three different kinds come first, drawn by the kind weights of
 * {@code succession.json} for the club's country and season (no country or year in Java, D80); the extra men repeat
 * a kind with another man. Every draw is a seeded fork, so the same offer lists the same men.
 *
 * <p>SUCC-06: the heirs (the old man's sons, daughters and nephews, {@link Heirs}) come first, up to {@link #MAX_HEIRS},
 * outside the draw: see {@link #HEIR_HOOK}. {@link #candidates} takes the club and the old
 * man as arguments, so an AI club's succession (SUCC-10) calls the same function. Ages and counts are placeholders (D30).
 * Not yet in the {@link SuccessionChoices#PROVIDERS} list: SUCC-04 puts the cards on the screen.
 */
public final class SuccessionKinds implements SuccessionChoices.Provider {

    /** the fewest and the most men offered */
    public static final int MIN_MEN = 3;
    public static final int MAX_MEN = 5;
    /** age bands per kind (placeholder, D30, the 3 table); the protege keeps his own age */
    static final int EX_MIN_AGE = 30;
    static final int EX_MAX_AGE = 50;
    static final int LOCAL_MIN_AGE = 30;
    static final int LOCAL_MAX_AGE = 60;
    static final int STRANGER_MIN_AGE = 28;
    static final int STRANGER_MAX_AGE = 46;
    /** a real man is picked among this many of the best-known */
    static final int TOP = 3;

    /** SUCC-06: the heir's source is the old man's family ({@link Heirs}): every son, daughter and nephew, before the draw. */
    public static final String HEIR_HOOK = Inheritance.HEIR;
    /** the most heir cards offered (the eldest first) */
    public static final int MAX_HEIRS = 3;

    private static final String CAPTAIN = "captain";

    @Override
    public List<SuccessionChoices.Choice> choices(SaveGame save, RandomSource root) {
        SuccessionOffer offer = save == null ? null : save.getSuccession();
        if (offer == null || offer.isEnded() || root == null || save.getOwner() == null) {
            return new ArrayList<>();
        }
        Club club = offer.getClub() != null ? save.getClubById(offer.getClub()) : null;
        return candidates(save, club, save.getOwner(), offer.getDate(), root);
    }

    /**
     * @return 3 to 5 cards for the post the old man leaves at {@code club} (null: out of work), seeded by the old man
     *         and the day; the same call serves the player's committee and an AI club
     */
    public static List<SuccessionChoices.Choice> candidates(SaveGame save, Club club, Person old, LocalDateTime day,
            RandomSource root) {
        List<SuccessionChoices.Choice> out = new ArrayList<>();
        if (save == null || old == null || day == null || root == null) {
            return out;
        }
        String countryId = club != null ? CountryContext.of(club)
                : old.getCountry() != null ? old.getCountry().getDataId() : null;
        int year = CommitteeManager.seasonOf(save, day);
        RandomSource seed = root.fork("succ-kinds:" + old.getId() + ":" + day.toLocalDate());
        Sources src = new Sources(save, club, old, day, seed, club != null && club.getCountry() != null ? club.getCountry()
                : old.getCountry());

        for (Kin kin : heirKin(old, countryId, year, day, seed)) {
            if (out.size() >= MAX_HEIRS) {
                break;
            }
            out.add(src.heir(kin, countryId, year, out.size()));
        }
        int heirs = out.size();
        List<String> pool = new ArrayList<>();
        for (String kind : Inheritance.KINDS) {
            if (!Inheritance.HEIR.equals(kind) && SuccessionRules.kindWeight(kind, countryId, year) > 0) {
                pool.add(kind);
            }
        }
        if (!pool.contains(Inheritance.STRANGER)) {
            pool.add(Inheritance.STRANGER); // the market is always open: it fills a short list
        }
        int want = MIN_MEN + seed.fork("count").nextInt(MAX_MEN - MIN_MEN + 1);
        List<String> left = new ArrayList<>(pool);
        for (int draw = 0; out.size() < want + heirs && draw < 40; draw++) {
            if (left.isEmpty()) {
                left = new ArrayList<>(pool);
            }
            String kind = weighed(left, countryId, year, seed.fork("kind:" + draw));
            Person man = src.take(kind);
            left.remove(kind);
            if (man == null) {
                if (!Inheritance.STRANGER.equals(kind)) {
                    pool.remove(kind); // nothing left of this kind: do not come back to it
                }
                continue;
            }
            out.add(new KindChoice(kind + "-" + out.size(), man, kind, src.whyOf(man)));
        }
        return out;
    }

    /** the old man's family who may be heirs today: the eldest first (a stable order) */
    private static List<Kin> heirKin(Person old, String country, int year, LocalDateTime day, RandomSource seed) {
        List<Kin> kin = new ArrayList<>(Heirs.kin(old, country, year, day.toLocalDate(), seed.fork("heirs")));
        kin.sort(Comparator.comparing(Kin::getBirthDate).thenComparing(Kin::fullName));
        return kin;
    }

    /**
     * SUCC-15 (Q-9): an AI club's pick among the cards: the kinds on offer (the heir kind when the old man has a son,
     * daughter or nephew of age) are weighed by the data's kind weights for the country and date, and the first card
     * of the drawn kind is taken.
     *
     * @return the card, or null when there are none
     */
    public static SuccessionChoices.Choice aiPick(List<SuccessionChoices.Choice> cards, String country, int year,
            RandomSource rng) {
        if (cards == null || cards.isEmpty()) {
            return null;
        }
        List<String> kinds = new ArrayList<>();
        for (SuccessionChoices.Choice c : cards) {
            if (!kinds.contains(c.kind())) {
                kinds.add(c.kind());
            }
        }
        String kind = weighed(kinds, country, year, rng);
        for (SuccessionChoices.Choice c : cards) {
            if (kind.equals(c.kind())) {
                return c;
            }
        }
        return cards.get(0);
    }

    /** @return the bundle key naming how an heir card is related to the old man (son, daughter or nephew), else null */
    public static String heirRelationKey(SuccessionChoices.Choice card) {
        if (card instanceof HeirChoice h) {
            return Heirs.NEPHEW.equals(h.kin().getRelation()) ? "succession_heir_nephew"
                    : h.kin().getSex() == NameSex.FEMALE ? "family_daughter" : "family_son";
        }
        return null;
    }

    private static String weighed(List<String> kinds, String country, int year, RandomSource rng) {
        double total = 0;
        for (String k : kinds) {
            total += Math.max(0.001, SuccessionRules.kindWeight(k, country, year));
        }
        double at = rng.nextDouble() * total;
        for (String k : kinds) {
            at -= Math.max(0.001, SuccessionRules.kindWeight(k, country, year));
            if (at < 0) {
                return k;
            }
        }
        return kinds.get(kinds.size() - 1);
    }

    private static String postKey(String post) {
        switch (post) {
        case Profession.ASSISTANT_MANAGER:
            return "succession_kind_post_assistant_manager";
        case Profession.COACH:
            return "succession_kind_post_coach";
        case Profession.TRAINER:
            return "succession_kind_post_trainer";
        default:
            return "succession_kind_post_captain";
        }
    }

    private static String kindKey(String kind) {
        switch (kind) {
        case Inheritance.PROTEGE:
            return "succession_kind_protege";
        case Inheritance.EX_PLAYER:
            return "succession_kind_ex_player";
        case Inheritance.LOCAL:
            return "succession_kind_local";
        default:
            return "succession_kind_stranger";
        }
    }

    private record Staff(Person man, String post) {
    }

    private record Local(String what, CommitteeMember member) {
    }

    /** the men of each kind still to give, built on first use */
    private static final class Sources {
        private final SaveGame save;
        private final Club club;
        private final Person old;
        private final LocalDateTime day;
        private final RandomSource rng;
        private final Country country;
        private final int rank;
        private final List<Person> usedMen = new ArrayList<>();
        private final Map<Person, String[]> why = new IdentityHashMap<>();
        private List<Staff> proteges;
        private List<Person> exPlayers;
        private List<Person> market;
        private List<Local> locals;
        private int generated;

        Sources(SaveGame save, Club club, Person old, LocalDateTime day, RandomSource rng, Country country) {
            this.save = save;
            this.club = club;
            this.old = old;
            this.day = day;
            this.rng = rng;
            this.country = country;
            this.rank = club != null ? SecretaryMoves.rank(save, club) : 0;
            usedMen.add(old);
        }

        String[] whyOf(Person man) {
            return why.get(man);
        }

        private boolean free(Person p) {
            for (Person u : usedMen) {
                if (u == p || (u.getId() != null && u.getId().equals(p.getId()))) {
                    return false;
                }
            }
            return true;
        }

        private void mark(Person p, String key, String... args) {
            usedMen.add(p);
            String[] w = new String[args.length + 1];
            w[0] = key;
            System.arraycopy(args, 0, w, 1, args.length);
            why.put(p, w);
        }

        Person take(String kind) {
            switch (kind) {
            case Inheritance.PROTEGE:
                return protege();
            case Inheritance.EX_PLAYER:
                return exPlayer();
            case Inheritance.LOCAL:
                return local();
            default:
                return stranger();
            }
        }

        /** an heir card of one of the old man's family: his schooling seeds his start profile (3.1) */
        SuccessionChoices.Choice heir(Kin kin, String countryId, int year, int index) {
            Person man = madeUp(kin.getName(), kin.getLastname(), kin.getBirthDate().getYear(), "gentleman-amateur");
            man.setBirthDate(kin.getBirthDate().atStartOfDay());
            Heirs.seed(man, kin.getSchooling(), countryId, year);
            usedMen.add(man);
            boolean notHistorical = kin.getSex() == NameSex.FEMALE
                    && WorldOptions.worldMode(save) == WorldMode.HISTORICAL
                    && year < FamilyRules.womenInPostFrom(countryId, year);
            return new HeirChoice(Inheritance.HEIR + "-" + index, man, kin, countryId, year, notHistorical);
        }

        private Person protege() {
            if (proteges == null) {
                proteges = new ArrayList<>();
                if (club != null) {
                    for (String post : new String[] { Profession.ASSISTANT_MANAGER, Profession.COACH, Profession.TRAINER }) {
                        addStaff(StaffPosts.holderOf(save, club, post), post);
                    }
                    addStaff(captain(), CAPTAIN);
                }
            }
            List<Staff> free = new ArrayList<>();
            for (Staff s : proteges) {
                if (free(s.man())) {
                    free.add(s);
                }
            }
            if (free.isEmpty()) {
                return null;
            }
            Staff s = free.get(rng.fork("protege:" + usedMen.size()).nextInt(free.size()));
            mark(s.man(), "succession_kind_why_protege", LanguageModLoader.format(postKey(s.post())),
                    club.getName());
            return s.man();
        }

        private void addStaff(Person p, String post) {
            if (p != null && !p.isRetired()) {
                proteges.add(new Staff(p, post));
            }
        }

        private Person captain() {
            if (club.getTeamSheet() == null || club.getTeamSheet().getCaptainId() == null) {
                return null;
            }
            for (Player pl : club.getPlayers()) {
                if (pl != null && club.getTeamSheet().getCaptainId().equals(pl.getId())) {
                    return pl.getPerson();
                }
            }
            return null;
        }

        private Person exPlayer() {
            if (exPlayers == null) {
                exPlayers = new ArrayList<>();
                if (club != null && club.getId() != null) {
                    for (Person p : save.getAllPersons()) {
                        int age = Succession.age(p, day);
                        if (p.isRetired() && club.getId().equals(p.getPreviousClubId()) && p.getCurrentClubId() == null
                                && age >= EX_MIN_AGE && age <= EX_MAX_AGE) {
                            exPlayers.add(p);
                        }
                    }
                    exPlayers.sort(byStanding());
                }
            }
            Person p = bestOf(exPlayers, "ex");
            if (p != null) {
                mark(p, "succession_kind_why_ex_player", club.getName());
            }
            return p;
        }

        private Person local() {
            if (locals == null) {
                locals = new ArrayList<>();
                ClubCommittee cc = club != null ? club.getCommittee() : null;
                if (cc != null) {
                    for (CommitteeMember m : cc.getMembers()) {
                        locals.add(new Local("committee", m));
                    }
                    if (cc.getPress() != null && !cc.getPress().getPapers().isEmpty()) {
                        locals.add(new Local("press", null));
                    }
                }
                locals.add(new Local("pools", null));
            }
            if (locals.isEmpty()) {
                return null;
            }
            Local l = locals.get(rng.fork("local:" + usedMen.size()).nextInt(locals.size()));
            String clubName = club != null ? club.getName() : "-";
            Person p;
            if (l.member() != null) {
                locals.remove(l);
                int birth = l.member().getBirthYear() != null ? l.member().getBirthYear() : day.getYear() - 45;
                if (day.getYear() - birth > LOCAL_MAX_AGE) {
                    return local(); // FIX-SUCC: the age cap holds for the committee too; he stays off the card
                }
                p = madeUp(l.member().getName(), l.member().getLastname(), birth, "gentleman-amateur");
                mark(p, "succession_kind_why_committee", clubName);
                return p;
            }
            RandomSource r = rng.fork("local-man:" + usedMen.size());
            int age = LOCAL_MIN_AGE + r.fork("age").nextInt(LOCAL_MAX_AGE - LOCAL_MIN_AGE);
            String[] n = NameGenerator.generateName(country, day.getYear() - age, r.fork("name"));
            boolean press = "press".equals(l.what());
            if (press) {
                locals.remove(l); // one paper's man only
            }
            p = madeUp(n[0], n[1], day.getYear() - age, press ? "clerk" : "tradesman");
            mark(p, press ? "succession_kind_why_press" : "succession_kind_why_pools", clubName);
            return p;
        }

        private Person stranger() {
            if (market == null) {
                market = new ArrayList<>();
                for (Person p : save.getAllPersons()) {
                    int age = Succession.age(p, day);
                    if (p.getPrimaryProfession() != null
                            && (p.getPrimaryProfession().is(Profession.SECRETARY) || p.getPrimaryProfession().is(Profession.MANAGER))
                            && p.getCurrentClubId() == null && !p.isRetired() && age >= STRANGER_MIN_AGE
                            && p != save.getOwner()) {
                        market.add(p);
                    }
                }
                market.sort(byStanding());
            }
            Person p = bestOf(market, "market");
            if (p != null) {
                mark(p, "succession_kind_why_market");
                return p;
            }
            RandomSource r = rng.fork("fill:" + generated++);
            int age = STRANGER_MIN_AGE + r.fork("age").nextInt(STRANGER_MAX_AGE - STRANGER_MIN_AGE + 1);
            String[] n = NameGenerator.generateName(country, day.getYear() - age, r.fork("name"));
            p = madeUp(n[0], n[1], day.getYear() - age, Backgrounds.draw(r.fork("bg")));
            mark(p, "succession_kind_why_fill");
            return p;
        }

        /** a seeded pick among the best-known men of a sorted list who are still free; null when none */
        private Person bestOf(List<Person> sorted, String stream) {
            List<Person> free = new ArrayList<>();
            for (Person p : sorted) {
                if (free(p)) {
                    free.add(p);
                }
            }
            return free.isEmpty() ? null : free.get(rng.fork(stream + ":" + usedMen.size()).nextInt(Math.min(TOP, free.size())));
        }

        private Comparator<Person> byStanding() {
            return Comparator.comparing((Person p) -> -(p.getReputation() == null ? 0 : p.getReputation()))
                    .thenComparing(p -> p.getId() == null ? 0L : p.getId());
        }

        private Person madeUp(String name, String lastname, int birthYear, String background) {
            Person p = new Person();
            p.setName(name);
            p.setLastname(lastname);
            p.setCountry(country);
            p.setCurrentCountry(country);
            p.setBackgroundId(Backgrounds.idOrDefault(background));
            p.setBirthDate(LocalDateTime.of(birthYear, 1, 1, 0, 0) // SEASON-WINDOW-OK: a birth date, not a season
                    .plusDays(rng.fork("born:" + name + lastname).nextInt(365)));
            p.setReputation(Math.max(0, Math.min(100,
                    Backgrounds.startFame(Backgrounds.of(p)) + Succession.FAME_PER_RANK * rank)));
            if (old.getPrimaryProfession() != null) {
                p.setPrimaryProfession(old.getPrimaryProfession());
            }
            return p;
        }
    }

    /** one card: a man of a successor kind, taken with the kind's inheritance */
    private record KindChoice(String id, Person man, String kind, String[] whyParts) implements SuccessionChoices.Choice {

        @Override
        public String title(SaveGame save) {
            return Succession.fullName(man) + ": " + LanguageModLoader.format(kindKey(kind)) + ". "
                    + LanguageModLoader.format("succession_candidate_age", Succession.age(man, save.getGameDate()));
        }

        @Override
        public String why(SaveGame save) {
            Object[] args = new Object[whyParts.length - 1];
            System.arraycopy(whyParts, 1, args, 0, args.length);
            return LanguageModLoader.format(whyParts[0], args);
        }

        @Override
        public List<String> details(SaveGame save) {
            List<String> lines = Backgrounds.effectLines(Backgrounds.of(man));
            return lines.subList(0, Math.min(2, lines.size()));
        }

        @Override
        public String kind() {
            return kind;
        }

        @Override
        public Person take(SaveGame save, RandomSource root, MessageManager messages) {
            return Succession.choose(save, root, man, kind, messages);
        }
    }

    /** one heir card: a son, a daughter or a nephew of the old man, taken as the {@code heir} kind */
    private record HeirChoice(String id, Person man, Kin kin, String country, int year, boolean notHistorical)
            implements SuccessionChoices.Choice {

        private String relation() {
            return LanguageModLoader.getValue(Heirs.NEPHEW.equals(kin.getRelation()) ? "succession_heir_nephew"
                    : kin.getSex() == NameSex.FEMALE ? "family_daughter" : "family_son");
        }

        @Override
        public String title(SaveGame save) {
            return Succession.fullName(man) + ": " + relation()
                    + (notHistorical ? " (" + LanguageModLoader.getValue("succession_heir_not_historical") + ")" : "")
                    + ". " + LanguageModLoader.format("succession_candidate_age", Succession.age(man, save.getGameDate()));
        }

        @Override
        public String why(SaveGame save) {
            Person old = save.getOwner();
            return LanguageModLoader.format("succession_heir_why", relation(), old != null ? Succession.fullName(old) : "-");
        }

        @Override
        public List<String> details(SaveGame save) {
            List<String> lines = new ArrayList<>();
            String path = man.getSchooling();
            lines.add(path != null ? LanguageModLoader.format("succession_heir_school", LanguageModLoader.getValue(
                    FamilyLife.schoolingButtonKey(path)), FamilyLife.seedLine(path, country, year))
                    : LanguageModLoader.getValue("succession_heir_school_none"));
            String young = Succession.youngHeirLine(save, man, Inheritance.HEIR);
            if (young != null) {
                lines.add(young);
            }
            if (notHistorical) {
                lines.add(LanguageModLoader.getValue("succession_heir_not_historical_why"));
            }
            return lines;
        }

        @Override
        public String kind() {
            return Inheritance.HEIR;
        }

        @Override
        public Person take(SaveGame save, RandomSource root, MessageManager messages) {
            Person taken = Succession.choose(save, root, man, Inheritance.HEIR, messages);
            if (taken != null) {
                kin.setPersonId(taken.getId());
            }
            return taken;
        }
    }
}
