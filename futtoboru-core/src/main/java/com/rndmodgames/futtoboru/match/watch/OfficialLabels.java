package com.rndmodgames.futtoboru.match.watch;

import java.util.function.Function;

import com.rndmodgames.futtoboru.engine.officials.MatchOfficials;
import com.rndmodgames.futtoboru.engine.officials.Official;

/**
 * ECS-REF-NAMES: the words over the officials on the watched pitch, pure (a key-to-template function, so tests read
 * one bundle). The viewer's official order is the crew's: 0 the referee, 1 the home umpire, 2 the away umpire. The
 * label is "Mr Hartley"; under the pointer it adds what he is ("Referee", "Preston's umpire").
 */
public final class OfficialLabels {

    private OfficialLabels() {
    }

    /** @return the man of the crew at the viewer's official order, or null */
    static Official at(MatchOfficials.Crew crew, int official) {
        return crew == null || official < 0 || official > 2 ? null : crew.all().get(official);
    }

    /** @return "Mr Hartley", or null for no such man */
    public static String name(MatchOfficials.Crew crew, int official, Function<String, String> text) {
        Official o = at(crew, official);
        return o == null ? null : text.apply("watch_official_label").replace("{0}", o.surname());
    }

    /** @return "Referee", or "Preston's umpire" ("Preston's linesman" from 1891-92); null for no such man */
    public static String role(MatchOfficials.Crew crew, int official, String homeName, String awayName,
            Function<String, String> text) {
        Official o = at(crew, official);
        if (o == null) {
            return null;
        }
        // ERA-1891-VIEW: from 1891-92 the club men run the lines ("Preston's linesman")
        if (crew.neutral() && official > 0) {
            return text.apply(official == 1 ? "official_linesman_neutral_1" : "official_linesman_neutral_2");
        }
        String key = crew.linesmen() ? "official_linesman_of" : "official_umpire_of";
        return official == 0 ? text.apply("official_referee")
                : text.apply(key).replace("{0}", official == 1 ? homeName : awayName);
    }
}
