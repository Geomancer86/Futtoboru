package com.rndmodgames.futtoboru.engine.recruitment;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.recruitment.TrialDay;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.simulation.EcsMatchEngineAdapter;
import com.rndmodgames.futtoboru.match.ecs.PitchConditions;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.UniformPitch;
import com.rndmodgames.futtoboru.match.ecs.body.AthleteInputs;
import com.rndmodgames.futtoboru.match.ecs.scene.DrillMeasure;
import com.rndmodgames.futtoboru.match.ecs.scene.SceneInput;
import com.rndmodgames.futtoboru.match.ecs.scene.SceneParams;
import com.rndmodgames.futtoboru.match.ecs.scene.SceneParticipant;
import com.rndmodgames.futtoboru.match.ecs.scene.SceneParticipant.Role;
import com.rndmodgames.futtoboru.match.ecs.scene.SceneParticipant.Side;
import com.rndmodgames.futtoboru.match.ecs.scene.SceneResult;
import com.rndmodgames.futtoboru.match.ecs.scene.SceneType;
import com.rndmodgames.futtoboru.match.ecs.scene.TrialScenes;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * R-06b (RECRUITMENT_AND_TRIALS.md §5.2-5.4): a trial day on the club's own ground. The trainer puts the man through
 * the drills of the trial scenes (R-06a): the hundred yards beside two of our men, then shooting at our keeper, a duel
 * with our back and crosses to head (a keeper: the hundred yards and shots from our forwards, one of whom charges him).
 * The scenes run headless when the day is held, so the secretary, the trainer and the committee who were there have
 * seen him ({@link ObservationAccumulator}, {@link Perception#watch}) whether or not the human watches; watching
 * replays the same scenes from the same streams the same day ({@link #replay}). The trainer's report goes in a letter.
 *
 * One trial day per man every {@link #GAP_DAYS} days, never on a match day. AI clubs hold one for their first choice
 * from their own region when the trainer has not seen him (D31, {@link #aiDay}). Placeholders (D30): the gap, the
 * weather of the day (a damp pitch), the drills' numbers.
 */
public final class TrialDays {

    public static final String MSG_TRIAL_DAY = "RECRUIT_TRIAL_DAY";
    /** days between two trial days for the same man at the same club (placeholder, D30) */
    public static final int GAP_DAYS = 7;
    private static final int TICK_HZ = 30;
    /** FU-PRACTICEWATCH: halves of the watched practice game, so its two halves are {@link PracticeGame#MINUTES} */
    private static final int GAME_HALF_MINUTES = 15;
    private static final String[] PLACES = { "trialday_place_1", "trialday_place_2", "trialday_place_3" };

    /** A trial day held now: its record, its scenes and what they gave. */
    public record Session(TrialDay day, Player man, List<SceneInput> scenes, List<SceneResult> results) {
    }

    /** TS-01: what the trial day is: the drills, or a practice game of small sides. */
    public enum Kind {
        DRILLS, GAME,
        /** TS-02a: the August trial match, First XI v Reserves ({@link TrialMatches}): the whole match is seen */
        MATCH
    }

    private static final java.util.Set<String> DRILL_ATTRS = java.util.Set.of("speed", "acceleration", "dribbling",
            "kicking", "long_shots", "trick_shots", "heading", "jumping", "strength");
    private static final java.util.Set<String> DRILL_KEEPER_ATTRS = java.util.Set.of("speed", "acceleration",
            "shot_stopping", "hand_to_hand", "punching", "rushing_out");
    private static final java.util.Set<String> GAME_ATTRS = java.util.Set.of("perception", "positioning", "footballIq",
            "concentration", "teamwork", "passing", "one_twos", "marking", "tackling", "courage");
    private static final java.util.Set<String> GAME_KEEPER_ATTRS = java.util.Set.of("area_positioning", "area_control",
            "positioning", "concentration", "footballIq");
    /** TS-02a: a full match shows his game and his pace, shooting and heading in it (placeholder, D30) */
    private static final java.util.Set<String> MATCH_ATTRS = union(GAME_ATTRS, "speed", "acceleration", "stamina",
            "dribbling", "kicking", "heading", "strength");
    private static final java.util.Set<String> MATCH_KEEPER_ATTRS = union(GAME_KEEPER_ATTRS, "shot_stopping",
            "punching", "hand_to_hand", "rushing_out", "courage");

    private static java.util.Set<String> union(java.util.Set<String> base, String... more) {
        java.util.Set<String> out = new java.util.TreeSet<>(base);
        out.addAll(java.util.List.of(more));
        return java.util.Collections.unmodifiableSet(out);
    }

    private TrialDays() {
    }

    /** @return the attributes this kind of day shows him in (ids of {@link Perception#ATTRIBUTES}), on top of the minutes */
    public static java.util.Set<String> focusOf(Kind kind, Player man) {
        boolean k = keeper(man);
        if (kind == Kind.MATCH) {
            return k ? MATCH_KEEPER_ATTRS : MATCH_ATTRS;
        }
        return kind == Kind.GAME ? (k ? GAME_KEEPER_ATTRS : GAME_ATTRS) : (k ? DRILL_KEEPER_ATTRS : DRILL_ATTRS);
    }

    /** The AI's choice (D31, placeholder D30): keepers and backs get the drills, halves and forwards a game. */
    public static Kind preferred(Player man) {
        Position pos = man.getPosition();
        return pos == Position.GOALKEEPER || (pos != null && pos.getLine() == Position.Line.BACK) ? Kind.DRILLS
                : Kind.GAME;
    }

    /** @return the club's latest trial day for this man, or null */
    public static TrialDay latest(SaveGame game, Long club, Long player) {
        TrialDay out = null;
        for (TrialDay d : game.getTrialDays()) {
            if (club != null && club.equals(d.getClub()) && player != null && player.equals(d.getPlayer())) {
                out = d;
            }
        }
        return out;
    }

    /**
     * @return why a trial day for this man is not possible today, as a bundle key ({@code trial_own_man},
     *         {@code trialday_recent}, {@code trialday_matchday}), or null when it is
     */
    public static String whyNot(SaveGame game, Club club, Player man, LocalDateTime today) {
        if (game == null || club == null || man == null || man.getId() == null || today == null
                || Perception.isOwn(game, man) || owns(club, man)) {
            return "trial_own_man";
        }
        TrialDay last = latest(game, club.getId(), man.getId());
        if (last != null && last.getDate() != null
                && last.getDate().toLocalDate().plusDays(GAP_DAYS).isAfter(today.toLocalDate())) {
            return "trialday_recent";
        }
        if (club.getScheduledMatches() != null) {
            for (Match m : club.getScheduledMatches()) {
                if (m != null && m.getMatchDateTime() != null && !Boolean.TRUE.equals(m.getIsPlayed())
                        && m.getMatchDateTime().toLocalDate().equals(today.toLocalDate())) {
                    return "trialday_matchday";
                }
            }
        }
        return null;
    }

    private static boolean owns(Club club, Player man) {
        for (Player q : club.getPlayers()) {
            if (q == man || (q != null && q.getId() != null && q.getId().equals(man.getId()))) {
                return true;
            }
        }
        return false;
    }

    /** @return the session key of a trial day: club, man and date */
    static String sessionKey(Club club, Player man, LocalDateTime day) {
        return "trialday:" + club.getId() + ":" + man.getId() + ":" + day.toLocalDate();
    }

    /** @return the drills for this man, in order */
    static List<SceneType> drillsFor(Player man) {
        return keeper(man) ? List.of(SceneType.SPRINT, SceneType.KEEPER_TRIAL)
                : List.of(SceneType.SPRINT, SceneType.SHOOTING, SceneType.DRIBBLE_DUEL, SceneType.HEADING);
    }

    private static boolean keeper(Player man) {
        return man.getPosition() == Position.GOALKEEPER;
    }

    /** The trial day's scenes for the man at the club on {@code day} (the club's men as they stand today). */
    public static List<SceneInput> scenes(Club club, Player man, LocalDateTime day, String session,
            List<SceneType> types) {
        List<Player> squad = new ArrayList<>();
        for (Player p : club.getPlayers()) {
            if (p != null && p.getId() != null && p.getPerson() != null && !p.getId().equals(man.getId())) {
                squad.add(p);
            }
        }
        squad.sort(Comparator.comparing(Player::getId));
        Position own = man.getPosition() != null ? man.getPosition() : Position.CENTRE_FORWARD;
        SceneParticipant trialist = participant(man, own, day,
                Side.B, keeper(man) ? Role.KEEPER : Role.TRIALIST);
        SceneParticipant ourKeeper = ours(squad, day, Role.KEEPER, Position.GOALKEEPER);
        SceneParticipant back = ours(squad, day, Role.DEFENDER, Position.FULL_BACK, Position.HALF_BACK);
        SceneParticipant server = ours(squad, day, Role.SERVER, Position.LEFT_WING, Position.RIGHT_WING,
                Position.INSIDE_LEFT, Position.INSIDE_RIGHT, Position.CENTRE_FORWARD);
        SceneParticipant forward = ours(squad, day, Role.MATE, Position.CENTRE_FORWARD, Position.INSIDE_RIGHT,
                Position.INSIDE_LEFT);
        List<SceneInput> out = new ArrayList<>();
        UniformPitch pitch = new UniformPitch(Surface.DRY, PitchConditions.DAMP);
        for (int i = 0; i < types.size(); i++) {
            SceneType t = types.get(i);
            List<SceneParticipant> men = switch (t) {
                case SPRINT -> sprinters(squad, day, trialist);
                case SHOOTING -> List.of(trialist, ourKeeper);
                case DRIBBLE_DUEL -> List.of(trialist, back, ourKeeper);
                case HEADING -> List.of(trialist, server, ourKeeper);
                case KEEPER_TRIAL -> List.of(trialist, server, forward);
                case PRACTICE_GAME -> practiceSides(club, man, day);
                default -> List.of(trialist);
            };
            SceneParams params = t == SceneType.PRACTICE_GAME
                    ? new SceneParams(2 * GAME_HALF_MINUTES * 60 * TICK_HZ, 0, 0, GAME_HALF_MINUTES)
                    : SceneParams.defaults(t, TICK_HZ);
            out.add(new SceneInput(t, "scene:" + session + ":" + i, pitch, men, params, 0));
        }
        return out;
    }

    /**
     * FU-PRACTICEWATCH: the watched practice game's small sides: the trialist first on side B with two of our men,
     * three of ours on side A (our five outfield men, {@link PracticeGame#ourMen}, dealt in turn; short of men, stand-ins
     * make up the numbers). All outfield: no keeper on either side.
     */
    private static List<SceneParticipant> practiceSides(Club club, Player man, LocalDateTime day) {
        List<Player> ours = PracticeGame.ourMen(club, man);
        List<SceneParticipant> a = new ArrayList<>();
        List<SceneParticipant> b = new ArrayList<>();
        b.add(participant(man, man.getPosition() != null ? man.getPosition() : Position.CENTRE_FORWARD, day, Side.B,
                Role.TRIALIST));
        for (int i = 0; i < Math.max(ours.size(), 2); i++) {
            SceneParticipant p = i < ours.size()
                    ? participant(ours.get(i), ours.get(i).getPosition(), day, i % 2 == 0 ? Side.A : Side.B, Role.MATE)
                    : new SceneParticipant(0, "", AthleteInputs.stub(Position.HALF_BACK), i % 2 == 0 ? Side.A : Side.B,
                            Role.MATE);
            (p.side() == Side.A ? a : b).add(p);
        }
        List<SceneParticipant> out = new ArrayList<>(a);
        out.addAll(b);
        return out;
    }

    /** The man and two of our outfield men (the first two by id), all in lanes. */
    private static List<SceneParticipant> sprinters(List<Player> squad, LocalDateTime day, SceneParticipant trialist) {
        List<SceneParticipant> men = new ArrayList<>();
        SceneParticipant runner = trialist.role() == Role.TRIALIST ? trialist
                : new SceneParticipant(trialist.participantId(), trialist.name(), trialist.athlete(), Side.B,
                        Role.TRIALIST);
        for (Player p : squad) {
            if (men.size() == 2) {
                break;
            }
            if (p.getPosition() != Position.GOALKEEPER) {
                men.add(participant(p, p.getPosition(), day, Side.A, Role.MATE));
            }
        }
        List<SceneParticipant> out = new ArrayList<>();
        if (!men.isEmpty()) {
            out.add(men.get(0));
        }
        out.add(runner);
        if (men.size() > 1) {
            out.add(men.get(1));
        }
        return out;
    }

    /** Our first man by id at one of {@code positions}, else a stand-in. */
    private static SceneParticipant ours(List<Player> squad, LocalDateTime day, Role role, Position... positions) {
        for (Position want : positions) {
            for (Player p : squad) {
                if (p.getPosition() == want) {
                    return participant(p, want, day, Side.A, role);
                }
            }
        }
        return new SceneParticipant(0, "", AthleteInputs.stub(positions[0]), Side.A, role);
    }

    private static SceneParticipant participant(Player p, Position pos, LocalDateTime day, Side side, Role role) {
        Position at = pos != null ? pos : Position.CENTRE_FORWARD;
        return new SceneParticipant(p.getId(), surname(p), EcsMatchEngineAdapter.sceneInputs(p, at, day), side, role);
    }

    static String surname(Player p) {
        Person person = p != null ? p.getPerson() : null;
        return person == null || person.getLastname() == null ? "" : person.getLastname();
    }

    /** The man's name and surname, "?" without a person. */
    public static String fullName(Player p) {
        Person person = p != null ? p.getPerson() : null;
        if (person == null) {
            return "?";
        }
        return ((person.getName() == null ? "" : person.getName()) + " "
                + (person.getLastname() == null ? "" : person.getLastname())).trim();
    }

    /**
     * Holds the trial day now: plays the scenes headless, gives the observers present what they saw, writes the
     * trainer's report (a letter to the player's club) and records the day.
     *
     * @param root the game's root stream (each scene forks its own name from it)
     * @return the session, or null when {@link #whyNot} says no
     */
    public static Session hold(SaveGame game, Club club, Player man, LocalDateTime today, RandomSource root) {
        return hold(game, club, man, today, root, Kind.DRILLS);
    }

    /** As {@link #hold(SaveGame, Club, Player, LocalDateTime, RandomSource)}, drills or a practice game (TS-01). */
    public static Session hold(SaveGame game, Club club, Player man, LocalDateTime today, RandomSource root,
            Kind kind) {
        return hold(game, club, man, today, root, kind, false);
    }

    /**
     * As above; {@code watched} (FU-PRACTICEWATCH) makes a practice game a scene the human can watch: the small-sided
     * game is played headless on its own forked stream, the report and what the observers saw come from what happened
     * in it ({@link PracticeGame#read}), and {@link #replay} shows the same game. The unwatched game stays the cheap
     * resolver. Only the human's club watches (AI clubs call the shorter form).
     */
    public static Session hold(SaveGame game, Club club, Player man, LocalDateTime today, RandomSource root,
            Kind kind, boolean watched) {
        if (root == null || whyNot(game, club, man, today) != null) {
            return null;
        }
        if (kind == Kind.GAME) {
            return watched ? holdWatchedGame(game, club, man, today, root) : holdGame(game, club, man, today, root);
        }
        String session = sessionKey(club, man, today);
        List<SceneType> types = drillsFor(man);
        List<SceneInput> scenes = scenes(club, man, today, session, types);
        List<SceneResult> results = new ArrayList<>();
        float minutes = 0;
        for (SceneInput in : scenes) {
            SceneResult r = TrialScenes.play(in, root);
            results.add(r);
            minutes += ObservationAccumulator.minutes(r, man.getId());
            // TAC-06: a practice match teaches the club its tactic in force a little (no draw)
            if (in.type() == SceneType.TRIAL_MATCH || in.type() == SceneType.PRACTICE_GAME) {
                com.rndmodgames.futtoboru.engine.team.Familiarity.practiceMatch(game, club,
                        ObservationAccumulator.minutes(r, man.getId()));
            }
        }
        TrialDay day = new TrialDay(club.getId(), man.getId(), today, session);
        for (SceneType t : types) {
            day.getScenes().add(t.name());
        }
        day.getObservers().addAll(Perception.present(game, club, true, null));
        day.setMinutes(minutes);
        for (String key : day.getObservers()) {
            Perception.watch(game, key, man, minutes);
            Perception.watchFocus(game, key, man, focusOf(Kind.DRILLS, man), minutes);
        }
        day.getReport().addAll(report(man, scenes, results));
        game.getTrialDays().add(day);
        if (Shortlists.isHuman(game, club)) {
            letter(game, club, man, day, today);
        }
        return new Session(day, man, scenes, results);
    }

    /** TS-01: the practice game, resolved without scenes (nothing to watch): the report says what he did in it. */
    private static Session holdGame(SaveGame game, Club club, Player man, LocalDateTime today, RandomSource root) {
        String session = sessionKey(club, man, today);
        PracticeGame.Result r = PracticeGame.play(man, PracticeGame.ourMen(club, man),
                root.fork("scene:" + session + ":game"));
        TrialDay day = new TrialDay(club.getId(), man.getId(), today, session);
        day.setKind(Kind.GAME.name());
        day.getObservers().addAll(Perception.present(game, club, true, null));
        day.setMinutes(PracticeGame.MINUTES);
        for (String key : day.getObservers()) {
            Perception.watch(game, key, man, PracticeGame.MINUTES);
            Perception.watchFocus(game, key, man, focusOf(Kind.GAME, man), PracticeGame.MINUTES);
        }
        com.rndmodgames.futtoboru.engine.team.Familiarity.practiceMatch(game, club, PracticeGame.MINUTES);
        day.getReport().addAll(gameReport(man, r));
        game.getTrialDays().add(day);
        if (Shortlists.isHuman(game, club)) {
            letter(game, club, man, day, today);
        }
        return new Session(day, man, List.of(), List.of());
    }

    /**
     * FU-PRACTICEWATCH: the practice game as a scene (small sides on the ECS match, {@link #practiceSides}): played
     * headless now, so the report and the observers' knowledge do not wait on the viewer; watching replays it from the
     * same stream. The observers see the same {@link PracticeGame#MINUTES} and the same focus as the cheap game.
     */
    private static Session holdWatchedGame(SaveGame game, Club club, Player man, LocalDateTime today,
            RandomSource root) {
        String session = sessionKey(club, man, today);
        List<SceneInput> scenes = scenes(club, man, today, session, List.of(SceneType.PRACTICE_GAME));
        SceneResult result = TrialScenes.play(scenes.get(0), root);
        TrialDay day = new TrialDay(club.getId(), man.getId(), today, session);
        day.setKind(Kind.GAME.name());
        day.getScenes().add(SceneType.PRACTICE_GAME.name());
        day.getObservers().addAll(Perception.present(game, club, true, null));
        day.setMinutes(PracticeGame.MINUTES);
        for (String key : day.getObservers()) {
            Perception.watch(game, key, man, PracticeGame.MINUTES);
            Perception.watchFocus(game, key, man, focusOf(Kind.GAME, man), PracticeGame.MINUTES);
        }
        com.rndmodgames.futtoboru.engine.team.Familiarity.practiceMatch(game, club, PracticeGame.MINUTES);
        day.getReport().addAll(gameReport(man, PracticeGame.read(result)));
        game.getTrialDays().add(day);
        if (Shortlists.isHuman(game, club)) {
            letter(game, club, man, day, today);
        }
        return new Session(day, man, scenes, List.of(result));
    }

    /** The trainer's report on a practice game, in period words from the counts. */
    static List<String> gameReport(Player man, PracticeGame.Result r) {
        String who = surname(man).isEmpty() ? fullName(man) : surname(man);
        List<String> lines = new ArrayList<>();
        lines.add(LanguageModLoader.format("trialday_report_game_head", who));
        if (r.involved() == 0) {
            lines.add(LanguageModLoader.format("trialday_report_game_quiet", who));
            return lines;
        }
        lines.add(LanguageModLoader.format("trialday_report_game_read", who, r.involved(), r.reads(),
                LanguageModLoader.getValue(wordKey(r.reads(), r.involved()))));
        if (r.passes() > 0) {
            lines.add(LanguageModLoader.format("trialday_report_game_pass", who, r.passesOk(), r.passes()));
        }
        if (PracticeGame.attacker(man)) {
            lines.add(LanguageModLoader.format("trialday_report_game_shots", who, r.shots(), r.goals()));
        } else {
            lines.add(LanguageModLoader.format("trialday_report_game_duels", who, r.duels(), r.duelsWon()));
        }
        lines.add(LanguageModLoader.format(r.ourGoals() > r.theirGoals() ? "trialday_report_game_won"
                : r.ourGoals() < r.theirGoals() ? "trialday_report_game_lost" : "trialday_report_game_drawn",
                r.ourGoals(), r.theirGoals()));
        return lines;
    }

    private static String wordKey(int good, int of) {
        double f = of == 0 ? 0 : good / (double) of;
        return f >= 0.6 ? "trialday_word_quick" : f >= 0.4 ? "trialday_word_fair" : "trialday_word_slow";
    }

    /** True when the day's scenes can be watched again: the same game day, the men as they were. */
    public static boolean canWatch(TrialDay day, LocalDateTime today) {
        return day != null && day.getDate() != null && today != null
                && day.getDate().toLocalDate().equals(today.toLocalDate()) && !day.getScenes().isEmpty();
    }

    /** The day's scenes again, for the viewer (same streams, same men): null when {@link #canWatch} says no. */
    public static Session replay(SaveGame game, TrialDay day, LocalDateTime today) {
        if (!canWatch(day, today)) {
            return null;
        }
        Club club = game.getClubById(day.getClub());
        Player man = Shortlists.man(game, day.getPlayer());
        if (club == null || man == null) {
            return null;
        }
        List<SceneType> types = new ArrayList<>();
        for (String s : day.getScenes()) {
            types.add(SceneType.valueOf(s));
        }
        return new Session(day, man, scenes(club, man, day.getDate(), day.getSession(), types), List.of());
    }

    /** The trainer's report, one line per scene, in period words from the measures. */
    static List<String> report(Player man, List<SceneInput> scenes, List<SceneResult> results) {
        String who = surname(man).isEmpty() ? fullName(man) : surname(man);
        long id = man.getId();
        List<String> lines = new ArrayList<>();
        for (int i = 0; i < scenes.size(); i++) {
            SceneResult r = results.get(i);
            switch (scenes.get(i).type()) {
                case SPRINT -> {
                    List<Double> t = r.measures(id, DrillMeasure.SPRINT_SECONDS);
                    lines.add(t.isEmpty() ? LanguageModLoader.format("trialday_report_sprint_dnf", who)
                            : LanguageModLoader.format("trialday_report_sprint", who,
                                    String.format(Locale.ROOT, "%.1f", t.get(0)), place(r, id)));
                }
                case SHOOTING -> lines.add(LanguageModLoader.format("trialday_report_shooting", who,
                        count(r, id, DrillMeasure.SHOT_ON_TARGET), (int) r.sum(id, DrillMeasure.SHOT_ON_TARGET),
                        (int) r.sum(id, DrillMeasure.GOAL)));
                case DRIBBLE_DUEL -> lines.add(LanguageModLoader.format("trialday_report_duel", who,
                        count(r, id, DrillMeasure.DUEL_WON), (int) r.sum(id, DrillMeasure.DUEL_WON)));
                case HEADING -> lines.add(LanguageModLoader.format("trialday_report_heading", who,
                        (int) r.sum(id, DrillMeasure.HEADER_WON), count(r, id, DrillMeasure.HEADER_WON)));
                case KEEPER_TRIAL -> lines.add(LanguageModLoader.format("trialday_report_keeper", who,
                        count(r, id, DrillMeasure.SAVE), (int) r.sum(id, DrillMeasure.SAVE)));
                default -> {
                }
            }
        }
        return lines;
    }

    private static int count(SceneResult r, long id, String kind) {
        return r.measures(id, kind).size();
    }

    /** His place in the race in words ("first", "second", "behind our men"). */
    private static String place(SceneResult r, long id) {
        List<Double> mine = r.measures(id, DrillMeasure.SPRINT_SECONDS);
        int place = 1;
        for (DrillMeasure m : r.measures()) {
            if (DrillMeasure.SPRINT_SECONDS.equals(m.kind()) && m.participantId() != id && m.value() < mine.get(0)) {
                place++;
            }
        }
        return LanguageModLoader.getValue(PLACES[Math.min(place, PLACES.length) - 1]);
    }

    private static void letter(SaveGame game, Club club, Player man, TrialDay day, LocalDateTime today) {
        Message m = new Message();
        m.setId(game.nextLetterId());
        m.setCategory(MessageCategory.RECRUITMENT);
        m.setMessageType(MSG_TRIAL_DAY);
        m.setPriority(MessagePriority.NORMAL);
        m.setTitle(LanguageModLoader.format("trialday_letter_title", fullName(man)));
        String body = day.isGame() ? LanguageModLoader.getValue("trialday_letter_body_game")
                : LanguageModLoader.getValue("trialday_letter_body");
        m.setPlainTextMessage(java.text.MessageFormat.format(body, fullName(man), String.join(" ", day.getReport())));
        m.setMessageTime(today);
        m.setActionData(club.getId());
        m.setActionScreen(GameScreenId.SHORTLIST);
        m.setIsRead(false);
        m.setIsDeleted(false);
        game.getAllMessages().add(m);
    }

    /** The man's region: his candidate pool's, else his club's. */
    static String regionOf(SaveGame game, Player man) {
        com.rndmodgames.futtoboru.data.recruitment.Candidate c = Perception.candidateOf(game, man);
        return c != null && c.getRegion() != null ? c.getRegion() : Perception.regionOfPlayer(game, man);
    }

    /**
     * The AI side (D31): a club about to make an offer to its first choice holds a trial day for him first when he
     * lives in its own region (he can come to the ground) and its trainer has not seen him a whole match; the offer
     * goes the same day (an extra step: it never holds the signing up).
     *
     * @return true when a trial day was held
     */
    static boolean aiDay(SaveGame game, Club club, Player man, LocalDateTime now, RandomSource root,
            ClubJudges judges) {
        String region = regionOf(game, man);
        com.rndmodgames.futtoboru.data.recruitment.PoolRegion home = CandidatePools.regionOf(game, club);
        if (region == null || home == null || !region.equals(home.dataId())) {
            return false;
        }
        for (Observers.Observer o : WatchTrips.watchers(game, club, root)) {
            if (Observers.TRAINER.equals(o.role())) {
                return !judges.hasSeen(o, man) && hold(game, club, man, now, root, preferred(man)) != null;
            }
        }
        return false;
    }
}
