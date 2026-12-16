package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * L6-AUDIT (FUT-05 checklist L6): a 1965 Boca Juniors career to 30 June 1965 shows nothing English that an Argentine
 * manager of 1965 would not see: no sterling money, no FA / Football League, no board words, no English-only rules.
 */
@Tag("slow")
class L6AuditEnglandLeakTests extends BaseTest {

    private static final Pattern LEAK = Pattern.compile(
            "£|\\d\\s?s\\.?\\s?\\d*\\s?d\\b|\\bFootball League\\b|\\bFA Cup\\b|\\bThe FA\\b|\\bFA\\b|\\bLeague Cup\\b"
            + "|(?i:\\b(committee|board|chairman|shareholders?|re-election|guineas?)\\b)"
            + "|\\b(Daily Telegraph|The Times|Daily Mirror|Daily Express|Sunday People|Athletic News|Sporting Life"
            + "|Match of the Day|Wembley|Football Pools|Pools|Mr|England|English|Scotland|Scottish|British|Britain"
            + "|London|Manchester|Liverpool|Birmingham|Lancashire|Yorkshire|pence|pennies|shillings?|pounds? sterling)\\b");

    /** A paper anywhere prints the national sides' results: England and Scotland are news in that column, a leak elsewhere. */
    private static boolean nationalSideInTheInternationals(String text, Matcher x) {
        int column = text.lastIndexOf("## ", x.start());
        return column >= 0 && text.startsWith("## The internationals", column)
                && (x.group().equals("England") || x.group().equals("Scotland"));
    }

    @Test
    void anArgentine1965CareerReadsNothingEnglish() {
        Career1965 run = Career1965.start("1965", "argentina", "boca-juniors", List.of("argentina"), false);
        try {
            run.playTo(LocalDate.of(1965, 6, 30));
            List<String> leaks = new ArrayList<>();
            int checked = 0;
            for (Message m : run.game.getAllMessages()) {
                String text = m.getTitle() + " | " + m.getPlainTextMessage();
                Matcher x = LEAK.matcher(text);
                while (x.find()) {
                    if (nationalSideInTheInternationals(text, x)) {
                        continue;
                    }
                    leaks.add(m.getMessageType() + " [" + x.group() + "]: " + text.replace('\n', ' '));
                }
                checked++;
            }
            // the screens' data: the club's own books, its league and fixtures, the grounds
            var own = run.game.getCurrentClub();
            List<String> screens = new ArrayList<>();
            screens.add("money " + com.rndmodgames.futtoboru.engine.finances.BookMoney.text(own, own.getClubBalance()));
            for (var l : com.rndmodgames.futtoboru.engine.season.Leagues.all(run.game)) {
                screens.add("league " + l.getName());
            }
            for (var c : run.game.getAllClubs()) {
                screens.add("club " + c.getName() + (c.getStadium() == null ? "" : " / " + c.getStadium().getName()));
                if (c.getCountry() != null && "England".equals(c.getCountry().getCommonName())) {
                    screens.add("ENGLISH CLUB IN THE GAME " + c.getName());
                }
            }
            for (String s : screens) {
                Matcher x = LEAK.matcher(s);
                if (x.find() || s.startsWith("ENGLISH")) {
                    leaks.add("SCREEN [" + (x.find(0) ? x.group() : "country") + "]: " + s);
                }
            }
            leaks.forEach(l -> System.out.println("L6LEAK " + l));
            System.out.println("L6LEAKS " + leaks.size() + " of " + checked + " messages");
            assertTrue(checked > 20, "months 1-3 produced letters: " + checked);
            assertTrue(leaks.isEmpty(), () -> leaks.size() + " leaks, first: " + leaks.get(0));
        } finally {
            LanguageModLoader.useCountry(null);
            Career1965.finish();
        }
    }
}
