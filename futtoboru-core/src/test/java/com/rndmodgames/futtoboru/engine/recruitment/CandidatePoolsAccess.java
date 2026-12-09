package com.rndmodgames.futtoboru.engine.recruitment;

import java.time.LocalDateTime;

import com.rndmodgames.futtoboru.data.recruitment.Candidate;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.regen.Regens;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;

/** RG-5 tests: the package-private doors of {@link CandidatePools} for tests outside the package. */
public final class CandidatePoolsAccess {

    private CandidatePoolsAccess() {
    }

    public static Candidate generated(SaveGame game, String region, int season, LocalDateTime now, RandomSource rng,
            Regens.Door door) {
        return CandidatePools.generated(game,
                DatabaseLoader.getInstance().getRecruitmentData().getPools().get(region), season, now, rng, door);
    }

    public static void build(SaveGame game, int season, LocalDateTime now, RandomSource root) {
        CandidatePools.build(game, season, now, root);
    }
}
