package com.rndmodgames.futtoboru.lab;

import java.io.File;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;

/**
 * TAC-LAB-01 (D86): the Jenkins entry of the tactics lab ({@code Jenkinsfile.tacticslab}). Skipped unless
 * {@code -Dlab.out=<folder>} is given, so it never runs in a normal build. Parameters (system properties):
 * {@code lab.season} (season id or date), {@code lab.club}, {@code lab.candidates}, {@code lab.rounds},
 * {@code lab.field}, {@code lab.engine} (instant, ecs, both), {@code lab.seed}, {@code lab.clubs} (TAC-LAB-01a: the field
 * by club name, comma list; blank or ALL = the first {@code lab.field} clubs). How to run: TACTICS_MODERN.md §11.
 */
@Tag("slow")
class TacticsLabJob extends BaseTest {

    @Test
    void run() throws Exception {
        String out = System.getProperty("lab.out");
        Assumptions.assumeTrue(out != null && !out.isBlank(), "lab.out not set: the tactics lab is a Jenkins job");
        TacticsLab.Config cfg = new TacticsLab.Config(System.getProperty("lab.season", "1888-89"),
                System.getProperty("lab.club", ""), Integer.getInteger("lab.candidates", 24),
                Integer.getInteger("lab.rounds", 10), Integer.getInteger("lab.field", 8),
                System.getProperty("lab.engine", "instant"), Long.getLong("lab.seed", 86L),
                TacticsLab.Config.clubList(System.getProperty("lab.clubs", "")));
        new TacticsLab(cfg).run(new File(out));
    }
}
