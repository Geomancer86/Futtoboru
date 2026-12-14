package com.rndmodgames.futtoboru.engine.era;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.regex.Pattern;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.NewCareerBuilder;
import com.rndmodgames.futtoboru.system.newgame.NewCareerChoices;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;
import com.rndmodgames.localization.BundleFragments;
import com.rndmodgames.localization.LanguageModLoader;

/** FIX-POL88 (D89, D31): the 1888 politics review cards POL88-01..07 and the double-article guard. */
@Tag("slow")
class FixPol88Tests extends BaseTest {

    private static final LocalDate DAY_1888 = LocalDate.of(1888, 9, 20);
    private static final LocalDate DAY_1967 = LocalDate.of(1967, 9, 20);

    @AfterAll
    static void finish() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    static SaveGame start1888() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
        Futtoboru app = new Futtoboru(1888L);
        app.prepareNewGame(1888L, "1888-89");
        DatabaseLoader db = DatabaseLoader.getInstance();
        Country england = db.getCountryByDataId("england");
        Person owner = new Person();
        owner.setName("Test");
        owner.setLastname("Secretary");
        owner.setBirthDate(LocalDateTime.of(1850, 7, 14, 0, 0));
        owner.setCountry(england);
        return new NewCareerBuilder(app).start(new NewCareerChoices().season(db.getSeasonByDataId("1888-89")).manager(owner)
                .countries(new ArrayList<>(List.of(england))).startingCountry(england)
                .profession(db.getProfessionByDataId(Profession.MANAGER)).club(db.getClubByDataId("preston-north-end"))
                .worldMode(WorldMode.HISTORICAL).seed(1888L));
    }

    private static List<String> ids(List<Long> members, SaveGame g) {
        List<String> out = new ArrayList<>();
        for (Club c : g.getAllClubs()) {
            if (members.contains(c.getId())) {
                out.add(c.getDataId());
            }
        }
        return out;
    }

    @Test
    void worldCards() {
        SaveGame g = start1888();
        // POL88-01: twelve League clubs in a league, the rest of the association in none
        League league = new League();
        league.setLevel(1);
        int inLeague = 0;
        List<String> season = List.of("preston-north-end", "aston-villa", "wolverhampton-wanderers", "blackburn-rovers",
                "bolton-wanderers", "west-bromwich-albion", "accrington", "everton", "burnley", "derby-county",
                "notts-county", "stoke");
        for (Club c : g.getAllClubs()) {
            if (season.contains(c.getDataId())) {
                c.setCurrentLeague(league);
                inLeague++;
            } else {
                c.setCurrentLeague(null);
            }
        }
        assertEquals(12, inLeague);
        Map<String, List<Long>> blocs = Blocs.compute(Blocs.data(), "england", clubsOfEngland(g), DAY_1888,
                c -> c.getCurrentLeague() == null ? Integer.MAX_VALUE : c.getCurrentLeague().getLevel());
        assertEquals(12, blocs.get("big").size() + blocs.get("small-top").size(), "the League clubs split big / small");
        assertEquals(21, blocs.get("lower").size(), "every other FA member club is in the lower bloc");
        List<String> lower = ids(blocs.get("lower"), g);
        assertFalse(lower.contains("preston-north-end"));
        assertTrue(lower.contains("swifts") && lower.contains("sheffield-wednesday"), lower.toString());
        List<String> regions = ids(blocs.get("regions"), g);
        assertFalse(regions.isEmpty(), "regions come from the counties");
        assertFalse(regions.contains("preston-north-end"), "Lancashire holds most of the top flight: the capital region");
        assertTrue(regions.contains("aston-villa") && regions.contains("swifts"), regions.toString());
        assertEquals(null, Blocs.outsideLevel("argentina", DAY_1967), "no outside row for another country or era");

        // POL88-03: the broadcaster question is not asked of an 1888 body; the era's own business is
        assertFalse(Blocs.questionOpen("fa", "tv", 1888));
        assertTrue(Blocs.questionOpen("fa", "tv", 1967));
        assertTrue(Blocs.questionOpen("fa", "grants", 1888) && Blocs.questionOpen("fa", "fixtures", 1888)
                && Blocs.questionOpen("fa", "referees", 1888) && Blocs.questionOpen("fa", "nationalside", 1888));
        List<String> pending = Presidency.pendingIds(g, "fa", "executive", 1888);
        assertFalse(pending.contains("tv"), pending.toString());
        assertTrue(pending.containsAll(List.of("fixtures", "referees", "nationalside", "grants")), pending.toString());

        // POL88-07: the council's meeting day in Historical sends an informational letter, once
        g.getDelegateBook().put("office fa council", "1888");
        LocalDate meeting = LocalDate.of(1888, 6, 1);
        List<Message> sent = Council.daily(g, meeting, null, Meetings.data());
        Message m = sent.stream().filter(x -> Council.MSG_MEETING.equals(x.getMessageType())).findFirst().orElse(null);
        assertNotNull(m, "no council meeting letter: " + sent);
        assertFalse(m.getTitle().contains("The The") || m.getTitle().contains("the The"), m.getTitle());
        assertTrue(Council.daily(g, meeting, null, Meetings.data()).stream()
                .noneMatch(x -> Council.MSG_MEETING.equals(x.getMessageType())), "once a year");
    }

    private static List<Club> clubsOfEngland(SaveGame g) {
        List<Club> out = new ArrayList<>();
        for (Club c : g.getAllClubs()) {
            if (c.getCountry() != null && "england".equals(c.getCountry().getDataId())) {
                out.add(c);
            }
        }
        return out;
    }

    @Test
    void stakeholdersAreDated() { // POL88-04
        List<String> in1888 = Blocs.stakeholders("england", "fa", DAY_1888).stream().map(Blocs.Stakeholder::id).toList();
        assertFalse(in1888.contains("players-union") || in1888.contains("sponsors") || in1888.contains("government"), in1888.toString());
        assertTrue(in1888.contains("fans") && in1888.contains("media"));
        List<String> in1967 = Blocs.stakeholders("argentina", "afa", DAY_1967).stream().map(Blocs.Stakeholder::id).toList();
        assertTrue(in1967.containsAll(List.of("players-union", "sponsors", "government")), in1967.toString());
    }

    @Test
    void needWordsReadRightInTheirEra() { // POL88-05
        assertEquals(LanguageModLoader.getValue("asm_need_wages_early"), OfficeHolders.needWord("wages", DAY_1888));
        assertEquals(LanguageModLoader.getValue("asm_need_tv_early"), OfficeHolders.needWord("tv", DAY_1888));
        assertEquals(LanguageModLoader.getValue("asm_need_wages"), OfficeHolders.needWord("wages", DAY_1967));
        assertEquals(LanguageModLoader.getValue("asm_need_tv"), OfficeHolders.needWord("tv", DAY_1967));
        assertEquals(LanguageModLoader.getValue("asm_need_safety"), OfficeHolders.needWord("safety", DAY_1888));
    }

    @Test
    void yourListReadsInTheSentence() { // POL88-06
        String label = LanguageModLoader.getValue("exec_your_list");
        assertEquals("your list", BlocVote.inSentence(label));
        assertEquals("A. Smith", BlocVote.inSentence("A. Smith"));
        String why = BlocVote.whyText(new BlocVote.SavedGroup("big", "bloc", 1, 2, "safety", true, 0.5, 0), label, DAY_1888);
        assertTrue(why.contains("your list offers it"), why);
        assertFalse(why.contains("and Your list"), why);
    }

    @Test
    void noDoubleArticleInAnyPoliticsLetter() { // POL88-02 and the guard
        assertEquals("the Football Association", LanguageModLoader.noDoubleArticle("the The Football Association"));
        assertEquals("The Football Association", LanguageModLoader.noDoubleArticle("The The Football Association"));
        assertEquals("the smaller top-flight clubs", LanguageModLoader.noDoubleArticle("the The smaller top-flight clubs"));
        assertEquals("The press is here", LanguageModLoader.noDoubleArticle("The press is here"));
        Properties all = BundleFragments.builtIn("en_uk");
        Pattern bad = Pattern.compile("\\b[Tt]he [Tt]he\\b");
        Pattern politics = Pattern.compile("^(asm|exec|pres|hist|fmt|vision|delegate|fixpol|occ|minutes|mandate|council|committee|fixpol67|cont|pol)[0-9a-z]*_.*");
        List<String> failures = new ArrayList<>();
        for (String key : all.stringPropertyNames()) {
            if (!politics.matcher(key).matches()) {
                continue;
            }
            Object[] names = { "The Football Association", "The smaller top-flight clubs", "The players' union", "The Football Association",
                    "The Football Association", "The Football Association" };
            String out = LanguageModLoader.format(key, names);
            if (bad.matcher(out).find()) {
                failures.add(key + " -> " + out);
            }
        }
        assertTrue(failures.isEmpty(), failures.toString());
    }
}
