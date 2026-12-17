package com.rndmodgames.futtoboru.engine.internationals;

import com.rndmodgames.futtoboru.engine.messages.LetterTokens;
import java.time.LocalDate;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.messages.Press;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.simulation.MatchEngine;
import com.rndmodgames.futtoboru.engine.simulation.MatchEngines;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue;
import com.rndmodgames.futtoboru.system.data.NationalData;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * NAT-19 (D88): the player's international on the full match day, like a club match. The day's background step
 * ({@link InternationalPlay}) leaves the player's own fixture alone; this class finds it ({@link #today}), builds the
 * two sides as the background would ({@link #sides}), plays or stages it for the watch screen, records it through the
 * same path the background uses ({@link InternationalPlay#record}), and writes the press before and after in the
 * paper of his country. Every other international stays background. Nothing here names a country or a year (D80).
 */
public final class NationalMatchDay {

    public static final String MSG_PREVIEW = "NATIONAL_PREVIEW";
    public static final String MSG_REPORT = "NATIONAL_REPORT";

    private NationalMatchDay() {
    }

    /** The two squads of a fixture on its day (the player's side in the order he named it) and each side's tactic. */
    public record Sides(NationalSelection.Squad home, NationalSelection.Squad away, Tactic homeTactic,
            Tactic awayTactic) {
    }

    /** True when {@code f} is a fixture of the player's own side that he plays (both sides can field a team). */
    static boolean holds(SaveGame game, CallUps.Fixture f) {
        String country = NationalJob.country(game);
        return country != null && f != null && f.id() != null && (country.equals(f.home()) || country.equals(f.away()))
                && sides(game, f) != null;
    }

    /** @return the player's international of {@code day} still to be played, or null */
    public static CallUps.Fixture today(SaveGame game, LocalDate day) {
        if (game == null || day == null || NationalJob.country(game) == null) {
            return null;
        }
        CallUps.Fixture f = today(game, day, CallUps.withAi(game, day, CallUps.current()));
        return f != null ? f : TournamentPlay.nextFor(game, day, NationalJob.country(game)); // NAT-21
    }

    /** As above, with the fixtures given (tests). */
    public static CallUps.Fixture today(SaveGame game, LocalDate day, List<CallUps.Fixture> fixtures) {
        String country = NationalJob.country(game);
        if (country == null || day == null || fixtures == null) {
            return null;
        }
        for (CallUps.Fixture f : fixtures) {
            if (f.id() != null && f.date().equals(day) && (country.equals(f.home()) || country.equals(f.away()))
                    && !NationalRecord.has(game, f.id()) && sides(game, f) != null) {
                return f;
            }
        }
        return null;
    }

    /**
     * The fixture the day after {@code day} whose XI the player has not named, once per fixture (POL-26b for the
     * national side): null when he named his XI, or the run already stopped for it.
     */
    public static CallUps.Fixture unnamedTomorrow(SaveGame game, LocalDate day) {
        if (game == null || day == null || NationalJob.country(game) == null) {
            return null;
        }
        CallUps.Fixture f = today(game, day.plusDays(1));
        if (f == null) {
            return null;
        }
        NationalSideState s = NationalSideState.of(game, NationalJob.country(game));
        if (s.xi().size() >= NationalPool.XI || s.stopped().contains(f.id())) {
            return null;
        }
        s.stopped().add(f.id());
        return f;
    }

    /**
     * The morning of the match: the paper's word before it, once (kept on the side's state so a reload never repeats it).
     */
    public static void announce(SaveGame game, LocalDate day, MessageManager messages) {
        CallUps.Fixture f = today(game, day);
        if (f == null || messages == null) {
            return;
        }
        NationalSideState s = NationalSideState.of(game, NationalJob.country(game));
        String key = "preview:" + f.id();
        if (!s.stopped().contains(key)) {
            s.stopped().add(key);
            messages.deliverMessage(preview(game, f));
            Message swapped = swapLetter(game, f, sides(game, f)); // NAT66C-04: no silent change to the XI he named
            if (swapped != null) {
                messages.deliverMessage(swapped);
            }
        }
    }

    /**
     * NAT66C-04: when a man of the XI the player named does not play (hurt, or not fit and free), the letter that says
     * who is out and why, and who takes his place. Null when the XI is as he named it (or he named none).
     */
    public static Message swapLetter(SaveGame game, CallUps.Fixture f, Sides s) {
        String own = NationalJob.country(game);
        if (s == null || own == null) {
            return null;
        }
        List<Long> named = NationalPool.namedXi(game, own);
        if (named.isEmpty()) {
            return null;
        }
        NationalSelection.Squad squad = own.equals(f.home()) ? s.home() : s.away();
        List<Player> played = new java.util.ArrayList<>();
        for (NationalSelection.Chosen c : squad.xi(CallUps.SIDE)) {
            played.add(c.player());
        }
        java.util.Set<Long> playedIds = new java.util.HashSet<>();
        for (Player p : played) {
            playedIds.add(p.getId());
        }
        List<Player> instead = new java.util.ArrayList<>();
        for (Player p : played) {
            if (!named.contains(p.getId())) {
                instead.add(p);
            }
        }
        StringBuilder lines = new StringBuilder();
        int k = 0;
        for (Long id : named) {
            if (playedIds.contains(id)) {
                continue;
            }
            Player out = findMan(game, id);
            if (out == null) {
                continue;
            }
            String why = LanguageModLoader.getValue(out.getInjury() != null ? "nat66c_swapped_hurt" : "nat66c_swapped_not_called");
            String name = LetterTokens.player(out, CallUps.fullName(out));
            Player in = k < instead.size() ? instead.get(k) : null;
            k++;
            lines.append(in == null ? LanguageModLoader.format("nat66c_swapped_line_none", name, why)
                    : LanguageModLoader.format("nat66c_swapped_line", name, why, LetterTokens.player(in, CallUps.fullName(in))))
                    .append('\n');
        }
        if (lines.length() == 0) {
            return null;
        }
        Message m = letter(MSG_PREVIEW, game);
        m.setTitle(dated(LanguageModLoader.format("nat66c_swapped_title", CallUps.countryName(
                own.equals(f.home()) ? f.away() : f.home())), f.date()));
        LetterTokens.set(m, LanguageModLoader.format("nat66c_swapped_text", GameFormat.mediumDate(f.date())) + "\n\n"
                + LetterTokens.tidy(lines.toString()));
        return m;
    }

    private static Player findMan(SaveGame game, Long id) {
        return com.rndmodgames.futtoboru.engine.recruitment.Registrations.findMan(game, id);
    }

    /** The squads and tactics {@code f} is played with, or null when a side cannot field a team. */
    public static Sides sides(SaveGame game, CallUps.Fixture f) {
        if (TournamentPlay.isTournament(game, f)) {
            return tournamentSides(game, f);
        }
        List<Club> clubs = NationalCapped.uniqueClubs(game, f.date());
        NationalData nat = CallUps.national();
        NationalManagers.Post hm = NationalManagers.ensure(game, nat, f.home(), f.date());
        NationalManagers.Post am = NationalManagers.ensure(game, nat, f.away(), f.date());
        // NAT-21 (Q-NAT-4 A): a side short of men is made up with generated men, so the player's match is always played
        NationalSelection.Squad home = NationalPool.order(game, f.home(), NationalGenerated.topUp(game, f.home(), f.date(),
                NationalPool.withNamed(game, f.home(), f.date(),
                        InternationalPlay.squad(clubs, f, f.home(), NationalManagers.nudge(hm, f.home())))));
        NationalSelection.Squad away = NationalPool.order(game, f.away(), NationalGenerated.topUp(game, f.away(), f.date(),
                NationalPool.withNamed(game, f.away(), f.date(),
                        InternationalPlay.squad(clubs, f, f.away(), NationalManagers.nudge(am, f.away())))));
        if (home.men().size() < CallUps.SIDE || away.men().size() < CallUps.SIDE) {
            return null;
        }
        return new Sides(home, away, tacticOf(game, f, f.home(), hm), tacticOf(game, f, f.away(), am));
    }

    /**
     * NAT-21: the two squads of a tournament match: the men called up for the finals (the player's in the order he
     * named his XI, NAT-15); a qualifier, or a side of the player with too few men called, takes his eligible men.
     * A side short of men is made up with generated men (Q-NAT-4 A), so this is null only without data.
     */
    static Sides tournamentSides(SaveGame game, CallUps.Fixture f) {
        List<Club> clubs = NationalCapped.uniqueClubs(game, f.date());
        NationalData nat = CallUps.national();
        NationalSelection.Squad home = tournamentSquad(game, clubs, f, f.home());
        NationalSelection.Squad away = tournamentSquad(game, clubs, f, f.away());
        if (home.men().size() < CallUps.SIDE || away.men().size() < CallUps.SIDE) {
            return null;
        }
        return new Sides(home, away, tacticOf(game, f, f.home(), NationalManagers.ensure(game, nat, f.home(), f.date())),
                tacticOf(game, f, f.away(), NationalManagers.ensure(game, nat, f.away(), f.date())));
    }

    private static NationalSelection.Squad tournamentSquad(SaveGame game, List<Club> clubs, CallUps.Fixture f, String country) {
        LocalDate day = f.date();
        // NAT66B-07: a round-robin's men are the ones CallUps named for the match, as for any international
        NationalSelection.Squad squad = TournamentPlay.calledUp(f) ? InternationalPlay.squad(clubs, f, country)
                : TournamentPlay.squad(clubs, country, day);
        if (squad.men().size() < CallUps.SIDE && country.equals(NationalJob.country(game))) {
            squad = new NationalSelection.Squad(NationalPool.eligible(game, country, day));
        }
        return NationalPool.order(game, country, NationalGenerated.topUp(game, country, day,
                NationalPool.withNamed(game, country, day, squad)));
    }

    /** The player's own tactic for his side (NAT-19), else the manager's style, else null (the era's pick). */
    private static Tactic tacticOf(SaveGame game, CallUps.Fixture f, String country, NationalManagers.Post post) {
        if (country.equals(NationalJob.country(game))) {
            NationalSideState s = NationalSideState.peek(game, country);
            if (s != null && s.tactic() != null) {
                return s.tactic().copy();
            }
        }
        Tactic known = country.equals(NationalJob.country(game)) ? null : identityTactic(country, f.date());
        return known != null ? known : NationalManagers.tactic(post, f.date().atStartOfDay());
    }

    /** NAT-IDENT: an AI side's famous identity of the day (modern_identities.json, a {@code side} row), or null. */
    public static Tactic identityTactic(String country, LocalDate day) {
        NationalData.Side side = CallUps.national().side(country);
        com.rndmodgames.futtoboru.engine.tactics.AiLeanings.Identity id = side == null ? null
                : com.rndmodgames.futtoboru.engine.tactics.AiLeanings.loadDefault().identity(side.id(), day);
        int season = com.rndmodgames.futtoboru.engine.tactics.TacticContext.seasonOf(day.atStartOfDay());
        if (id == null || !com.rndmodgames.futtoboru.engine.tactics.TacticEra.modernSheet(season, country)) {
            return null;
        }
        Tactic t = new Tactic(null, side.id(), null, day.atStartOfDay());
        com.rndmodgames.futtoboru.engine.tactics.PlayLike.apply(t, id, null, null, season, country,
                TacticCatalogue.loadDefault());
        return t;
    }

    /** The match made ready: stand-in clubs and fixture, to watch; the caller vanishes the stand-ins after. */
    public static InternationalMatch.Staged stage(SaveGame game, RandomSource root, CallUps.Fixture f, Sides s) {
        return InternationalMatch.stage(game, root, f.id(), f.date().atTime(InternationalMatch.KICK_OFF),
                new InternationalMatch.Side(f.home(), CallUps.countryName(f.home()), s.home(), s.homeTactic()),
                new InternationalMatch.Side(f.away(), CallUps.countryName(f.away()), s.away(), s.awayTactic()),
                f.venue(), TournamentPlay.neutral(game, f));
    }

    /** Plays the match unwatched on the game's engine (or {@code engine}) and records it. */
    public static NationalRecord.Entry play(SaveGame game, RandomSource root, MessageManager messages,
            CallUps.Fixture f, MatchEngine engine) {
        Sides s = sides(game, f);
        if (s == null) {
            return null;
        }
        MatchEngine e = engine != null ? engine : MatchEngines.forGame(game);
        InternationalMatch.Result r = InternationalMatch.play(game, root, e, f.id(), f.date().atTime(InternationalMatch.KICK_OFF),
                new InternationalMatch.Side(f.home(), CallUps.countryName(f.home()), s.home(), s.homeTactic()),
                new InternationalMatch.Side(f.away(), CallUps.countryName(f.away()), s.away(), s.awayTactic()),
                f.venue(), TournamentPlay.neutral(game, f));
        return finish(game, root, messages, f, s, r);
    }

    /** Records a match played or watched: the record, the caps, the levers, the managers, and the paper's report. */
    public static NationalRecord.Entry finish(SaveGame game, RandomSource root, MessageManager messages,
            CallUps.Fixture f, Sides s, InternationalMatch.Result r) {
        NationalRecord.Entry e = InternationalPlay.record(game, root, f, s.home(), s.away(), r, messages);
        TournamentState.Match tie = TournamentPlay.settle(game, root, f, s, r); // NAT-21: the table and the draw advance
        if (messages != null) {
            Message m = report(game, f, e);
            if (tie != null && TournamentPlay.knockout(game, f) && tie.winner() != null) {
                LetterTokens.append(m, " " + koLine(game, f, tie));
            }
            messages.deliverMessage(m);
            Press.Paper second = secondPaper(game);
            if (second != null) { // NATARG-02: the country's other paper (the English-language one) reports it too
                Message other = report(game, f, e, second);
                if (tie != null && TournamentPlay.knockout(game, f) && tie.winner() != null) {
                    LetterTokens.append(other, " " + koLine(game, f, tie));
                }
                messages.deliverMessage(other);
            }
        }
        return e;
    }

    /**
     * NAT66B-03: the closing line of a knock-out report with how the tie was decided: the score after extra time,
     * a replay, or the drawing of lots, then through/out/champions ({@link #koKey}).
     */
    public static String koLine(SaveGame game, CallUps.Fixture f, TournamentState.Match tie) {
        String key = koKey(game, f, tie);
        String next = "nat21_ko_through".equals(key) ? TournamentPlay.nextStageOf(game, f) : null;
        return howDecided(tie) + (next == null ? LanguageModLoader.getValue(key)
                : LanguageModLoader.format("nat16_ko_through_to", next)); // NATARG-16: name the round they go to
    }

    /** NAT66B-03: how a level knock-out tie went on (extra time and its score, a replay, lots), with a trailing space; "" for a plain win. */
    public static String howDecided(TournamentState.Match tie) {
        String how = "";
        if (tie.replay()) {
            how = LanguageModLoader.getValue("nat66fb_ko_replay") + " ";
        } else if (tie.extraTime() && !tie.lots()) {
            how = LanguageModLoader.format("nat66fb_ko_aet", tie.homeEt(), tie.awayEt()) + " ";
        } else if (tie.extraTime()) {
            how = LanguageModLoader.format("nat66fb_ko_aet_lots", tie.homeEt(), tie.awayEt()) + " ";
        }
        if (tie.lots()) {
            how += LanguageModLoader.getValue("nat66fb_ko_lots") + " ";
        }
        return how;
    }

    /** NAT66B-08: the closing line of a knock-out report: through, out, or (the final) the champions or the beaten finalists. */
    public static String koKey(SaveGame game, CallUps.Fixture f, TournamentState.Match tie) {
        boolean won = tie.winner().equals(NationalJob.country(game));
        String stage = TournamentPlay.stageOf(game, f);
        if (Tournament.GROUP_PLAY_OFF.equals(stage)) { // NAT66C-01b: the place in the finals was at stake
            return won ? "nat66q_ko_through" : "nat66q_ko_out";
        }
        boolean last = "final".equals(stage);
        return last ? (won ? "nat66b_ko_champions" : "nat66b_ko_runnersup") : won ? "nat21_ko_through" : "nat21_ko_out";
    }

    /**
     * NATARG-02: a second paper of the player's country, read in the year: the last of its press that is not the own
     * paper (the data lists the English-language paper after the Spanish ones); null when the country has one paper.
     */
    public static Press.Paper secondPaper(SaveGame game) {
        DatabaseLoader db = DatabaseLoader.getInstance();
        Press press = db == null ? Press.none() : db.getPress();
        LocalDate day = game.getGameDate() == null ? null : game.getGameDate().toLocalDate();
        java.util.List<Press.Paper> all = press.forCountry(NationalJob.country(game))
                .during(day == null ? null : day.getYear()).all();
        Press.Paper own = paper(game);
        for (int i = all.size() - 1; i >= 0; i--) {
            // NAT66B-06: a regional paper (the Ulster paper of England's pool) is not a national word on the side
            if (!all.get(i).id().equals(own.id()) && all.get(i).regions().isEmpty()) {
                return all.get(i);
            }
        }
        return null;
    }

    /** The paper of the player's country (the default press when it has none of its own). */
    private static Press.Paper paper(SaveGame game) {
        DatabaseLoader db = DatabaseLoader.getInstance();
        Press press = db == null ? Press.none() : db.getPress();
        LocalDate day = game.getGameDate() == null ? null : game.getGameDate().toLocalDate();
        return press.forCountry(NationalJob.country(game)).during(day == null ? null : day.getYear()).forRegion(null);
    }

    /** The paper's word before the match: who plays whom, where and when. */
    public static Message preview(SaveGame game, CallUps.Fixture f) {
        String own = NationalJob.country(game);
        String other = own.equals(f.home()) ? f.away() : f.home();
        Press.Paper paper = paper(game);
        Message m = letter(MSG_PREVIEW, game);
        m.setTitle(dated(LanguageModLoader.format("nat19_preview_title", paper.name(), CallUps.countryName(own),
                CallUps.countryName(other)), f.date()));
        LetterTokens.set(m, LanguageModLoader.format(f.venue() == null || f.venue().isBlank() ? "nat19_preview_text_noground" : "nat19_preview_text",
                paper.name(), CallUps.linked(own), CallUps.linked(other), f.venue() == null ? "" : f.venue(),
                GameFormat.mediumDate(f.date())));
        return m;
    }

    /** The paper's word after the match: the score and a line by the result. */
    public static Message report(SaveGame game, CallUps.Fixture f, NationalRecord.Entry e) {
        return report(game, f, e, paper(game));
    }

    /** The report of {@code paper} on the match. */
    static Message report(SaveGame game, CallUps.Fixture f, NationalRecord.Entry e, Press.Paper paper) {
        String own = NationalJob.country(game);
        boolean home = own.equals(e.home());
        int mine = home ? e.homeGoals() : e.awayGoals();
        int theirs = home ? e.awayGoals() : e.homeGoals();
        String other = home ? e.away() : e.home();
        Message m = letter(MSG_REPORT, game);
        m.setTitle(dated(LanguageModLoader.format("nat19_report_title", paper.name(), CallUps.countryName(e.home()),
                e.homeGoals(), e.awayGoals(), CallUps.countryName(e.away())), f.date()));
        String verdict = LanguageModLoader.getValue(mine > theirs ? "nat19_report_won"
                : mine < theirs ? "nat19_report_lost" : "nat19_report_drawn");
        LetterTokens.set(m, LanguageModLoader.format("nat19_report_text", paper.name(), CallUps.linked(own),
                CallUps.linked(other), mine, theirs, verdict));
        return m;
    }

    /**
     * NAT66B-09: a title with its day. The inbox drops a second letter of the same type and title, so the same two sides
     * meeting again (a friendly, then the final) lost their preview and report.
     */
    static String dated(String title, LocalDate day) {
        return LanguageModLoader.format("nat66fb_dated_title", title, GameFormat.mediumDate(day));
    }

    private static Message letter(String type, SaveGame game) {
        Message m = new Message();
        m.setCategory(MessageCategory.MATCH);
        m.setMessageType(type);
        m.setPriority(MessagePriority.NORMAL);
        m.setMessageTime(game.getGameDate());
        m.setIsRead(false);
        m.setIsDeleted(false);
        return m;
    }
}
