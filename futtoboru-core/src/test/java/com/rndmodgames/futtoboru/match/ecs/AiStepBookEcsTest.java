package com.rndmodgames.futtoboru.match.ecs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.match.ecs.ai.CaptainBook;
import com.rndmodgames.futtoboru.match.ecs.ai.MatchCommand;
import com.rndmodgames.futtoboru.match.ecs.ai.StepOrders;
import com.rndmodgames.futtoboru.match.ecs.ai.TacticKnobs;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamInstruction;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamStyle;
import com.rndmodgames.futtoboru.match.ecs.body.AthleteInputs;
import com.rndmodgames.futtoboru.match.ecs.body.Shape;
import com.rndmodgames.futtoboru.match.ecs.body.TeamSheet;
import com.rndmodgames.futtoboru.match.ecs.body.Traits;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;

/** TAC66-17: a book rule carrying a catalogue step code is ordered as a STEP order on the ECS engine. */
class AiStepBookEcsTest {

    private static final int PRESS = 321;

    private static TeamSheet sheet(double r) {
        List<AthleteInputs> men = new ArrayList<>();
        for (Shape.Slot s : Shape.FOUR_TWO_FOUR.slots()) {
            men.add(new AthleteInputs(s.position(), r, r, r, r, r, r, 25, 1.0, null, r, r, r, r, r, r, r,
                    Traits.uniform(r)));
        }
        return new TeamSheet(Shape.FOUR_TWO_FOUR, men);
    }

    private static List<MatchCommand> play(boolean offered) {
        CaptainBook book = new CaptainBook(9, List.of(new CaptainBook.Rule(CaptainBook.When.HEAVY_GROUND, 0,
                CaptainBook.Then.ORDER, TeamInstruction.NONE, PRESS)), null, null, true, false);
        Map<Integer, StepOrders.Entry> t = new TreeMap<>();
        t.put(PRESS, new StepOrders.Entry("closing", TacticKnobs.deltas(Map.of("lineBiasM", 4.0))));
        EcsMatchInput.Side home = new EcsMatchInput.Side(sheet(15), TeamStyle.COMBINATION, List.of(), null, book)
                .withSteps(offered ? StepOrders.of(t) : StepOrders.NONE);
        EcsMatchInput.Side away = new EcsMatchInput.Side(sheet(15), TeamStyle.COMBINATION, List.of(), null);
        EcsMatchInput in = new EcsMatchInput("aistep", new UniformPitch(Surface.MUDDY, 0.8), 0.0, 3, home, away,
                false, 0);
        EcsMatchEngine.Live live = new EcsMatchEngine().start(in, RandomSource.seeded(1966L).fork("match:aistep"));
        live.autoCaptains(Team.HOME, Team.AWAY);
        while (!live.finished()) {
            live.tick();
        }
        return live.commands().stream().filter(c -> c.side() == Team.HOME).toList();
    }

    @Test
    void theCaptainIssuesTheBookStepAsASTEPOrder() {
        List<MatchCommand> home = play(true);
        assertTrue(home.stream().anyMatch(c -> c.kind() == MatchCommand.Kind.STEP && c.arg() == PRESS),
                "a STEP order " + home);
        assertEquals(0, home.stream().filter(c -> c.kind() == MatchCommand.Kind.INSTRUCTION).count());
    }

    @Test
    void aSideNotOfferedTheStepIssuesNothing() {
        assertTrue(play(false).stream().noneMatch(c -> c.kind() == MatchCommand.Kind.STEP));
    }
}
