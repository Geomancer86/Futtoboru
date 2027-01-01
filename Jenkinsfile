// Futtoboru CI on the local Jenkins (same pattern as DarkBlade: labelled agent, parameters, mvn + junit).
// Jenkins setup (once): a Pipeline job "Futtoboru DEV" with "Pipeline script from SCM" -> this repo, script path "Jenkinsfile".
// T-01 test tiers (D27, docs/BUILD.md "The gate" and "Test tiers"): TEST_TIER=auto runs
//   a develop commit (pollSCM)     -> fast tier only (D40: no full suites per change); moves nothing
//   the daily verdict (cron, 03:xx) -> GATE-01 / INF-03: full + smoke (DesktopSmokeIT, PlaythroughIT under xvfb) + coverage,
//                                     game data, the soak (instant: SoakTests + GameplayLongTests) and the ECS soak
//                                     (SoakTests, every match on the ECS engine; then E19-SOAK: the whole 1888-89 season
//                                     on ECS, timing + determinism + save; the cron run alone adds ECS-SOAK2: four
//                                     seasons on ECS). Green on develop -> moves green/develop
//                                     and archives playable-latest; red moves nothing and bisects the day's merges.
//                                     TEST_TIER=daily by hand runs the same thing (it publishes only for develop in this job).
//   main                           -> full + smoke
//   any other branch               -> fast tier (ask for TEST_TIER=full to verify a branch before merging it)
// `python tools/dev/verdict.py` prints the one status line of the latest daily run.
// INF-01 (D33): no disableConcurrentBuilds, so branches build side by side on the shared executors. The "Futtoboru DEV"
// job builds develop (and main / a chosen branch by hand); the multibranch job "Futtoboru Branches" builds ws/* and b3/*
// with this same file only when started by hand (INF-03: branch pushes no longer trigger it, docs/BUILD.md "CI").
// The triggers below are for the DEV job only.
// INF-ONCE (producer 1 Jan 2027): the same code is never tested twice by a timer, whatever the first result was (green, red
// or timed out). 127c5ea8c ran 14 nights in a row, about 6 h each. A build started by hand always runs.

// The newest earlier build of this job that tried this tier on this branch, as [number, sha], or null.
def lastTried(String tier, String branch) {
    def b = currentBuild.previousBuild
    while (b != null) {
        def v = b.buildVariables
        if (v?.GIT_COMMIT_FULL && v.BRANCH == branch && (v.TRIED_TIER ?: v.TIER) == tier) {
            return [b.number, v.GIT_COMMIT_FULL]
        }
        b = b.previousBuild
    }
    return null
}

// True when nothing a test can see changed since that commit: only Jenkinsfiles, the root and docs/ notes, or the logs.
// Everything else counts, docs/data included (pytest reads it). An unknown commit (git exits 128) counts as changed.
def sameCode(String sha) {
    def cmd = 'git diff --quiet ' + sha + ' HEAD -- . ":(exclude,glob)Jenkinsfile*" ":(exclude,glob)*.md" ' +
            '":(exclude,glob)docs/*.md" ":(exclude,glob)docs/log/**"'
    return (isUnix() ? sh(script: cmd, returnStatus: true) : bat(script: '@' + cmd, returnStatus: true)) == 0
}

pipeline {

    agent {
        // auto (and null on a job's very first run): the job "Futtoboru Windows" builds on TOSHIBA, every other job on EXECUTOR_BACKUP
        label "${(params.BUILD_NODE && params.BUILD_NODE != 'auto') ? params.BUILD_NODE : ((env.JOB_NAME == 'Futtoboru Windows' || env.JOB_NAME == 'Futtoboru Long' || params.TEST_TIER == 'long') ? 'TOSHIBA' : 'EXECUTOR_BACKUP')}"
    }

    parameters {
        choice(
            name: 'BUILD_NODE',
            choices: ['auto', 'EXECUTOR_BACKUP', 'TOSHIBA'],
            description: 'Agent to build on. auto: TOSHIBA for the job "Futtoboru Windows", EXECUTOR_BACKUP otherwise. EXECUTOR_BACKUP: Linux VM with xvfb (all tiers). TOSHIBA: Windows laptop agent, 1 executor (no xvfb: smoke/daily run as full there, VIEWER_SHOTS stays on EXECUTOR_BACKUP). Use it to offload branch checks and to catch Windows-only test failures'
        )
        string(
            name: 'BUILD_BRANCH',
            defaultValue: 'develop',
            description: 'Branch to build: develop, main, or a ws/... or b3/... branch before merging it (the multibranch job ignores this: it builds its own branch)'
        )
        choice(
            name: 'TEST_TIER',
            choices: ['auto', 'fast', 'slow', 'full', 'smoke', 'daily', 'long'],
            description: 'auto: fast per develop commit, the daily verdict from the cron, full+smoke for main, fast for other branches. smoke = full + the desktop smoke/playthrough. daily = the GATE-01 verdict by hand. long (SPD-01) = only the @Tag(long) tests (season calibration, CompetitionParity, 1967 headless, ViewerTour; hours), -Xmx3g, runs on TOSHIBA, never part of the VM daily'
        )
        string(name: 'SOAK_SEEDS', defaultValue: '8', description: 'Daily: instant-engine soak seeds (SoakTests)')
        string(name: 'SOAK_SEASONS', defaultValue: '3', description: 'Daily: seasons per instant soak seed')
        string(name: 'ECS_SOAK_SEEDS', defaultValue: '2', description: 'Daily: ECS-engine soak seeds (about 2.5 s per match)')
        string(name: 'ECS_SOAK_SEASONS', defaultValue: '2', description: 'Daily: seasons per ECS soak seed')
        string(name: 'E19_SEEDS', defaultValue: '1888,1889', description: 'Daily: E19-SOAK whole-season ECS soak seeds (comma list; each played twice)')
        string(name: 'ECS4_SOAK_SEEDS', defaultValue: '1888', description: 'Nightly (cron) only: ECS-SOAK2 four-season ECS soak seeds, 1888-89 to 1891-92 (comma list; each played twice; empty skips it)')
        booleanParam(name: 'TACTIC_SWEEP', defaultValue: true, description: 'Nightly (cron) only: TAC-12 developer tactic sweep (TacticSweepTests, tag sweep, advisory; about 30-45 min). Counts: -Dsweep.* in the stage, docs/BUILD.md')
        booleanParam(
            name: 'BISECT_ON_RED',
            defaultValue: true,
            description: 'Daily only: when the run fails, git bisect (first parent) between the last green daily run and HEAD'
        )
        booleanParam(
            name: 'RUN_DATA_CHECKS',
            defaultValue: true,
            description: 'Run pytest tools/data and tools/data/validate.py (needs python3 + pytest on the agent)'
        )
        booleanParam(
            name: 'RUN_DRIFT',
            defaultValue: false,
            description: 'DIV-00: run the drift probe (DriftProbe): AI-only careers from 1888-89, measured against the real history. Advisory (UNSTABLE at worst); report in the artifacts at futtoboru-core/target/drift/drift-report.md'
        )
        string(name: 'DRIFT_SEEDS', defaultValue: '4', description: 'With RUN_DRIFT: seeded careers to play')
        string(name: 'DRIFT_SEASONS', defaultValue: '2', description: 'With RUN_DRIFT: seasons per career (history exists for 1888-89 and 1889-90)')
        booleanParam(
            name: 'VIEWER_SHOTS',
            defaultValue: false,
            description: 'E-21l: run ViewerShotRegressionTest under xvfb against the llvmpipe baselines in ~/.futtoboru/viewer-shots on the agent (docs/BUILD.md)'
        )
        booleanParam(
            name: 'VIEWER_SHOTS_UPDATE',
            defaultValue: false,
            description: 'With VIEWER_SHOTS: (re)write those baselines instead of comparing (only after an intended look change)'
        )
        booleanParam(
            name: 'RUN_SONAR',
            defaultValue: false,
            description: 'SonarQube analysis of develop (project "futtoboru" on the build VM SonarQube) after a coverage tier (slow/full/daily). The nightly daily run does it by itself. Advisory: never fails the build'
        )
    }

    tools {
        jdk 'OpenJDK 17'
    }

    // GitHub webhooks can't reach the LAN Jenkins: poll develop instead (cheap, no build when nothing changed)
    triggers {
        // INF-WIN (producer 6 Dec): "Futtoboru Windows" is nightly only (the cron below); polling it every 15 min
        // re-ran the fast tier on the TOSHIBA laptop for each develop commit, red for 36 builds (heap), 12 min each
        // INF-NIGHTLY (producer 6 Dec): "do all the dev and less testing on Jenkins": no per-commit polling on any job;
        // develop is checked by the nightly cron below (lanes still run their own tests + the nine guards before push)
        pollSCM('')
        // GATE-01 / INF-03: the daily verdict on develop, early morning (TimerTrigger cause -> tier daily)
        // SPD-01 (producer 11 Dec): TOSHIBA runs the @Tag(long) tier nightly in "Futtoboru Long"; its Windows full tier is weekly
        cron(env.BRANCH_NAME ? '' : (env.JOB_NAME == 'Futtoboru Long' ? 'H 1 * * *' : (env.JOB_NAME == 'Futtoboru Windows' ? 'H 3 * * 0' : 'H 3 * * *')))
    }

    options {
        buildDiscarder(logRotator(numToKeepStr: '40', artifactNumToKeepStr: '10'))
        // the per-commit fast tier has its own 45-minute limit on its Maven stage; this bounds the daily run.
        // FIX-NIGHTLY (7 Dec): 300 cut the nightly before the soaks (#515-#519); verify 4 h + soaks 5.3 h + sweep/drift fit 12 h
        timeout(time: 720, unit: 'MINUTES')
        timestamps()
    }

    stages {
        stage('Checkout') {
            steps {
                script {
                    // the multibranch job builds its own branch; the DEV job the BUILD_BRANCH parameter
                    env.BRANCH = env.BRANCH_NAME ?: params.BUILD_BRANCH
                    if (env.BRANCH_NAME) {
                        milestone(1)   // a newer push to this branch aborts this older build
                        checkout([
                            $class: 'GitSCM',
                            branches: scm.branches,
                            extensions: scm.extensions + [[$class: 'CleanBeforeCheckout']],
                            userRemoteConfigs: scm.userRemoteConfigs
                        ])
                    } else {
                        checkout([
                            $class: 'GitSCM',
                            branches: [[name: "*/${params.BUILD_BRANCH}"]],
                            extensions: [[$class: 'CleanBeforeCheckout']],
                            userRemoteConfigs: [[
                                credentialsId: 'GITHUB_GEOMANCER86',
                                url: 'https://github.com/Geomancer86/Futtoboru.git'
                            ]]
                        ])
                    }
                    env.GIT_COMMIT_SHORT = isUnix()
                        ? sh(script: 'git rev-parse --short HEAD', returnStdout: true).trim()
                        : bat(script: '@git rev-parse --short HEAD', returnStdout: true).trim()
                    env.GIT_COMMIT_FULL = isUnix()
                        ? sh(script: 'git rev-parse HEAD', returnStdout: true).trim()
                        : bat(script: '@git rev-parse HEAD', returnStdout: true).trim()
                    // T-01: which tier this build runs
                    env.NIGHTLY = currentBuild.getBuildCauses('hudson.triggers.TimerTrigger$TimerTriggerCause') ? 'true' : 'false'
                    def tier = params.TEST_TIER ?: 'auto'
                    if (tier == 'auto') {
                        if (env.JOB_NAME == 'Futtoboru Long') {
                            tier = 'long'
                        } else if (env.NIGHTLY == 'true') {
                            tier = 'daily'
                        } else if (env.BRANCH == 'main') {
                            tier = 'smoke'
                        } else {
                            tier = 'fast'
                        }
                    }
                    // Windows agents (TOSHIBA) have no xvfb and no GL in the SYSTEM session: the desktop smoke can't run there
                    if (!isUnix() && (tier == 'smoke' || tier == 'daily')) {
                        tier = 'full'
                    }
                    // INF-ONCE: a skipped build has TIER "skipped", so no later stage, verdict or bisect takes it for a test run;
                    // TRIED_TIER keeps the real tier, so the next night still finds it
                    env.TRIED_TIER = tier
                    def tried = env.NIGHTLY == 'true' ? lastTried(tier, env.BRANCH) : null
                    if (tried && sameCode(tried[1])) {
                        tier = 'skipped'
                        currentBuild.result = 'NOT_BUILT'
                        currentBuild.description = "Same code as #${tried[0]} (${tried[1].take(9)}): ${env.TRIED_TIER} tier not run again"
                        echo currentBuild.description
                    }
                    env.TIER = tier
                    // T-02: coverage (JaCoCo) only in the long Jenkins runs, never in the fast tier
                    env.MVN_PROFILES = [fast: '', slow: '-Pslow,coverage', full: '-Pfull,coverage', smoke: '-Pfull,smoke',
                                        daily: '-Pfull,smoke,coverage', long: '-Plong'][tier]
                    // verdict.py finds the daily runs by the tier word at the end of the display name
                    currentBuild.displayName = "#${env.BUILD_NUMBER} ${env.BRANCH} @ ${env.GIT_COMMIT_SHORT} ${tier}"
                }
            }
        }

        stage('Maven verify') {
            when { expression { env.TIER != 'skipped' } }
            steps {
                // FIX-NIGHTLY: #519 hit 120 min at 1751 tests (single surefire fork, -Pfull,smoke,coverage)
                // FIX-J520: #520 ran 2109 tests in 240 min (MatchEngineSeasonCalibrationContractTest alone ~150 min, 2,000 ECS matches); performance is not a goal (producer 5 Dec), so the daily stage gets room
                timeout(time: env.TIER == 'long' ? 1200 : (env.TIER == 'daily' ? 360 : 240), unit: 'MINUTES') {
                    script {
                        if (isUnix()) {
                            // libGDX tests need a display on Linux agents: xvfb-run (installed on EXECUTOR_BACKUP)
                            sh '''
                                chmod +x mvnw
                                if command -v xvfb-run >/dev/null 2>&1; then
                                    # Q-01: a 1080p 24-bit screen (the default 640x480x8 cannot hold the 1280x720 playthrough window)
                                    xvfb-run -a -s "-screen 0 1920x1080x24" ./mvnw -B -ntp clean verify $MVN_PROFILES
                                else
                                    ./mvnw -B -ntp clean verify $MVN_PROFILES
                                fi
                                python3 tools/test_tiers.py || echo "WARNING: an untagged test class over 5 s (tools/test_tiers.py)"
                            '''
                        } else {
                            // INF-WIN: the forked test JVM ran out of heap on TOSHIBA (default = 1/4 of its RAM); fix it at 4 GB
                            bat "mvnw.cmd -B -ntp clean verify ${env.MVN_PROFILES} \"-DargLine=-Xmx${env.TIER == 'long' ? '3g' : '4g'}\""
                        }
                    }
                }
            }
            post {
                always {
                    junit testResults: '**/target/surefire-reports/TEST-*.xml, **/target/failsafe-reports/TEST-*.xml', allowEmptyResults: true
                    // Q-01: the UI playthrough's own log (smoke tier)
                    archiveArtifacts artifacts: 'futtoboru-desktop/target/playthrough.log', allowEmptyArchive: true
                    // Sonar: here in post/always so a red test run is still analysed (a stage after a failed one is skipped).
                    // SonarQube Community analyses one branch only: develop. Coverage = the JaCoCo data of a coverage tier
                    // (slow/full/daily), turned into the XML report here because a failed surefire stops before 'report'.
                    script {
                        if (isUnix() && env.BRANCH == 'develop' && !env.BRANCH_NAME &&
                                (env.TIER == 'daily' || (params.RUN_SONAR && env.TIER in ['slow', 'full']))) {
                            // advisory: a Sonar outage or a scanner error never changes the verdict
                            catchError(buildResult: null, stageResult: null, message: 'Sonar analysis failed (advisory)') {
                                timeout(time: 30, unit: 'MINUTES') {
                                    // server + token from Jenkins (Manage Jenkins -> System -> SonarQube servers "SonarQube")
                                    withSonarQubeEnv('SonarQube') {
                                        sh '''
                                            ./mvnw -B -ntp -Djacoco.skip=false \
                                                org.jacoco:jacoco-maven-plugin:0.8.10:report \
                                                org.sonarsource.scanner.maven:sonar-maven-plugin:5.1.0.4751:sonar \
                                                -Dsonar.projectKey=futtoboru -Dsonar.projectName=Futtoboru \
                                                -Dsonar.projectVersion=$GIT_COMMIT_SHORT -Dsonar.scm.revision=$GIT_COMMIT_FULL
                                        '''
                                    }
                                }
                            }
                        }
                    }
                }
                success {
                    archiveArtifacts artifacts: 'futtoboru-desktop/target/*-jar-with-dependencies.jar', fingerprint: true
                }
            }
        }

        stage('Viewer shots') {
            when { expression { env.TIER != 'skipped' && params.VIEWER_SHOTS && isUnix() } }
            steps {
                timeout(time: 15, unit: 'MINUTES') {
                    // E-21l: baselines are game art, never committed: they stay on the agent, outside the workspace
                    sh '''
                        mkdir -p "$HOME/.futtoboru/viewer-shots"
                        UPD=false; [ "$VIEWER_SHOTS_UPDATE" = "true" ] && UPD=true
                        xvfb-run -a -s "-screen 0 1920x1080x24" ./mvnw -B -ntp -pl futtoboru-core -Dtest=ViewerShotRegressionTest                             -Dtest.excludedGroups=smoke,soak -Dsurefire.failIfNoSpecifiedTests=false                             -DargLine="-Dfuttoboru.shots.baseline=$HOME/.futtoboru/viewer-shots -Dfuttoboru.shots.update=$UPD" test
                    '''
                }
            }
            post {
                always {
                    junit testResults: 'futtoboru-core/target/surefire-reports/TEST-*ViewerShotRegressionTest.xml', allowEmptyResults: true
                }
            }
        }

        stage('Game data') {
            when { expression { env.TIER != 'skipped' && params.RUN_DATA_CHECKS } }
            steps {
                script {
                    // GATE-ONCE (D111): a develop commit has its own tools/data run (status jenkins/data), so the fast tier
                    // leaves that suite to it: ~40 min less per merge, and a data red no longer turns jenkins/fast red too
                    env.DATA_TESTS = (env.TIER == 'fast' && env.BRANCH == 'develop') ? 'tools/art' : 'tools/data tools/art'
                    if (isUnix()) {
                        sh '''
                            PY=python3
                            if ! $PY -m pytest --version >/dev/null 2>&1; then
                                python3 -m venv .ci-venv && .ci-venv/bin/pip install -q pytest
                                PY=.ci-venv/bin/python
                            fi
                            $PY -m pytest -q $DATA_TESTS
                            $PY tools/data/validate.py
                            $PY docs/data/check_results_1888-89.py
                        '''
                    } else {
                        bat 'python -m pytest -q %DATA_TESTS% && python tools/data/validate.py'
                    }
                }
            }
        }

        // GATE-01: the soaks of the daily verdict. Both always run; either red makes the run red (and moves nothing).
        stage('Soak') {
            when { expression { env.TIER == 'daily' } }
            steps {
                timeout(time: 170, unit: 'MINUTES') {
                    // instant engine: SoakTests (league/cup/save invariants, solvency, champion's share) + GameplayLongTests (PlayerBot)
                    catchError(buildResult: 'FAILURE', stageResult: 'FAILURE') {
                        sh '''
                            ARGS="-B -ntp test -Psoak -pl futtoboru-core -Dsoak.seeds=$SOAK_SEEDS -Dsoak.seasons=$SOAK_SEASONS"
                            if command -v xvfb-run >/dev/null 2>&1; then xvfb-run -a ./mvnw $ARGS; else ./mvnw $ARGS; fi
                        '''
                    }
                    junit testResults: 'futtoboru-core/target/surefire-reports/TEST-*SoakTests.xml, futtoboru-core/target/surefire-reports/TEST-*GameplayLongTests.xml', allowEmptyResults: true
                    // ECS engine for every match (AI clubs included), different seeds from the instant soak
                    catchError(buildResult: 'FAILURE', stageResult: 'FAILURE') {
                        sh '''
                            ARGS="-B -ntp test -pl futtoboru-core -Dtest=SoakTests -Dsurefire.failIfNoSpecifiedTests=false -Dsoak.engine=ecs -Dsoak.seeds=$ECS_SOAK_SEEDS -Dsoak.seasons=$ECS_SOAK_SEASONS -Dsoak.firstSeed=101"
                            if command -v xvfb-run >/dev/null 2>&1; then xvfb-run -a ./mvnw $ARGS; else ./mvnw $ARGS; fi
                        '''
                    }
                    junit testResults: 'futtoboru-core/target/surefire-reports/TEST-*SoakTests.xml', allowEmptyResults: true
                    // E19-SOAK (E-06 card 4): the whole 1888-89 season on ECS (League, Cup, friendlies), twice per seed for
                    // determinism, timing vs the E-19 budget, E-20 bands (advisory), save round trip. Runs AFTER the ECS
                    // SoakTests: it puts its summary on top of soak-report-ecs.txt, the line GATE-36 (ecs_gate.py) reads.
                    catchError(buildResult: 'FAILURE', stageResult: 'FAILURE') {
                        sh '''
                            ARGS="-B -ntp test -pl futtoboru-core -Dtest=EcsSeasonE19SoakTests -Dsurefire.failIfNoSpecifiedTests=false -De19.soak=true -De19.seeds=$E19_SEEDS"
                            if command -v xvfb-run >/dev/null 2>&1; then xvfb-run -a ./mvnw $ARGS; else ./mvnw $ARGS; fi
                        '''
                    }
                    junit testResults: 'futtoboru-core/target/surefire-reports/TEST-*EcsSeasonE19SoakTests.xml', allowEmptyResults: true
                }
            }
            post {
                always {
                    archiveArtifacts artifacts: 'futtoboru-core/target/soak-report*.txt, futtoboru-core/target/e19-soak.txt, futtoboru-core/target/autotest/*.md', allowEmptyArchive: true
                    script {
                        def lines = []
                        ['futtoboru-core/target/soak-report.txt', 'futtoboru-core/target/soak-report-ecs.txt'].each { f ->
                            if (fileExists(f)) {
                                lines << readFile(f).readLines()[0]
                            }
                        }
                        if (lines) {
                            currentBuild.description = lines.join('; ')
                        }
                    }
                }
            }
        }

        // ECS-SOAK2: the four seasons of 1.0 on the ECS engine, twice per seed (determinism), save size and event-log share,
        // drift season over season (advisory). Only in the nightly (cron) daily verdict, never a daily run started by hand.
        // Fails only on an exception, unplayed/unstored fixtures, determinism, a save that does not load or is over 30 MB.
        // Its own report (soak-report-ecs4.txt); GATE-36 does not read it.
        stage('Soak ECS 4 seasons') {
            when {
                allOf {
                    expression { env.TIER == 'daily' && env.NIGHTLY == 'true' && isUnix() }
                    expression { params.ECS4_SOAK_SEEDS?.trim() }
                }
            }
            steps {
                timeout(time: 150, unit: 'MINUTES') {
                    catchError(buildResult: 'FAILURE', stageResult: 'FAILURE') {
                        sh '''
                            ARGS="-B -ntp test -pl futtoboru-core -Dtest=EcsFourSeasonSoakTests -Dsurefire.failIfNoSpecifiedTests=false -Decs4.soak=true -Decs4.seeds=$ECS4_SOAK_SEEDS"
                            if command -v xvfb-run >/dev/null 2>&1; then xvfb-run -a ./mvnw $ARGS; else ./mvnw $ARGS; fi
                        '''
                    }
                    junit testResults: 'futtoboru-core/target/surefire-reports/TEST-*EcsFourSeasonSoakTests.xml', allowEmptyResults: true
                }
            }
            post {
                always {
                    archiveArtifacts artifacts: 'futtoboru-core/target/soak-report-ecs4.txt', allowEmptyArchive: true
                    script {
                        def f = 'futtoboru-core/target/soak-report-ecs4.txt'
                        if (fileExists(f)) {
                            def line = readFile(f).readLines()[0]
                            currentBuild.description = currentBuild.description ? "${currentBuild.description}; ${line}" : line
                        }
                    }
                }
            }
        }

        // TAC-12: the developer tactic sweep (design section 5.5): every catalogue step against the default on both engines, plus
        // the sourced presets round-robin, with intervals and flags (DOMINANT / TRAP / USELESS). Only in the nightly (cron)
        // daily verdict, never a daily run started by hand, never the fast/full tiers (tag sweep). Advisory: an exception marks
        // the build UNSTABLE, a flag never does; the report is archived.
        stage('Tactic sweep') {
            when {
                expression { env.TIER == 'daily' && env.NIGHTLY == 'true' && params.TACTIC_SWEEP && isUnix() }
            }
            steps {
                timeout(time: 60, unit: 'MINUTES') {
                    catchError(buildResult: 'UNSTABLE', stageResult: 'UNSTABLE') {
                        sh '''
                            ./mvnw -B -ntp test -pl futtoboru-core -Dtest=TacticSweepTests -Dsurefire.failIfNoSpecifiedTests=false -Dsweep.instantPairs=1000 -Dsweep.ecsPairs=16 -Dsweep.presetPairs=200 -Dsweep.ecsPresetPairs=6
                        '''
                    }
                }
            }
            post {
                always {
                    archiveArtifacts artifacts: 'futtoboru-core/target/tactic-sweep.txt, futtoboru-core/target/tactic-sweep.html', allowEmptyArchive: true
                    script {
                        def f = 'futtoboru-core/target/tactic-sweep.txt'
                        if (fileExists(f)) {
                            def line = readFile(f).readLines()[0]
                            currentBuild.description = currentBuild.description ? "${currentBuild.description}; ${line.take(160)}" : line.take(160)
                        }
                    }
                }
            }
        }

        // DIV-00: the drift probe, only when asked (RUN_DRIFT). Advisory: a broken probe marks the build UNSTABLE, never red,
        // and the probe itself never fails on a band (it marks rows AMBER or RED in target/drift/drift-report.md)
        stage('Drift') {
            when { expression { env.TIER != 'skipped' && params.RUN_DRIFT } }
            steps {
                timeout(time: 120, unit: 'MINUTES') {
                    catchError(buildResult: 'UNSTABLE', stageResult: 'UNSTABLE') {
                        script {
                            def args = "-B -ntp test -pl futtoboru-core -Dtest=DriftProbe -Dsurefire.failIfNoSpecifiedTests=false -Ddrift.seeds=${params.DRIFT_SEEDS} -Ddrift.seasons=${params.DRIFT_SEASONS}"
                            if (isUnix()) {
                                sh "chmod +x mvnw; if command -v xvfb-run >/dev/null 2>&1; then xvfb-run -a ./mvnw ${args}; else ./mvnw ${args}; fi"
                            } else {
                                bat "mvnw.cmd ${args}"
                            }
                        }
                    }
                }
            }
            post {
                always {
                    archiveArtifacts artifacts: 'futtoboru-core/target/drift/**', allowEmptyArchive: true
                    script {
                        def f = 'futtoboru-core/target/drift/drift-summary.txt'
                        if (fileExists(f)) {
                            def line = readFile(f).readLines()[0]
                            currentBuild.description = currentBuild.description ? "${currentBuild.description}; ${line}" : line
                        }
                    }
                }
            }
        }

        // D33 G4 / GATE-01: only a green daily run on develop is "playable": the fat jar as playable-latest, green/develop moved
        stage('Publish green develop') {
            when {
                allOf {
                    expression { env.BRANCH == 'develop' && !env.BRANCH_NAME }
                    expression { env.TIER == 'daily' }
                    expression { currentBuild.currentResult == 'SUCCESS' }
                }
            }
            steps {
                sh '''
                    mkdir -p playable-latest
                    cp futtoboru-desktop/target/*-jar-with-dependencies.jar playable-latest/futtoboru-playable-latest.jar
                    echo "develop @ $GIT_COMMIT_FULL, Jenkins build $BUILD_NUMBER (daily verdict green)" > playable-latest/BUILD.txt
                '''
                archiveArtifacts artifacts: 'playable-latest/*', fingerprint: true
                // the tag is lightweight and moves with each green daily run; an older build that finishes late never moves it back
                catchError(buildResult: 'SUCCESS', stageResult: 'UNSTABLE', message: 'could not move green/develop (credential rights?)') {
                    withCredentials([usernamePassword(credentialsId: 'GITHUB_GEOMANCER86', usernameVariable: 'GH_USER', passwordVariable: 'GH_PASS')]) {
                        sh '''
                            set +x
                            HELPER='!f() { echo username=$GH_USER; echo password=$GH_PASS; }; f'
                            git -c credential.helper="$HELPER" fetch -q origin "+refs/tags/green/develop:refs/tags/green/develop" || true
                            if git rev-parse -q --verify refs/tags/green/develop >/dev/null \
                               && git merge-base --is-ancestor HEAD refs/tags/green/develop; then
                                echo "green/develop is already at or past this commit"
                                exit 0
                            fi
                            git tag -f green/develop HEAD
                            git -c credential.helper="$HELPER" push -q origin "+refs/tags/green/develop:refs/tags/green/develop"
                        '''
                    }
                }
            }
        }
    }

    post {
        always {
            echo "Futtoboru build ${env.BUILD_NUMBER}: branch ${env.BRANCH} @ ${env.GIT_COMMIT_SHORT ?: 'N/A'} tier ${env.TIER ?: '?'} -> ${currentBuild.currentResult}"
            script {
                // GATE-NAMES (D111 rule 5): the failing tests of a develop build, by name, on the branch ci-results
                // (`python tools/ci_results.py show`), so either machine can fix a red. Advisory: never changes the result.
                if (env.BRANCH == 'develop' && !env.BRANCH_NAME && env.TIER) {
                    catchError(buildResult: null, stageResult: null, message: 'failing test names not published (advisory)') {
                        withCredentials([usernamePassword(credentialsId: 'GITHUB_GEOMANCER86', usernameVariable: 'GH_USER', passwordVariable: 'GH_PASS')]) {
                            withEnv(["CI_RESULT=${currentBuild.currentResult}"]) {
                                if (isUnix()) {
                                    sh '''
                                        set +x
                                        python3 tools/ci_results.py publish --tier "$TIER" --build "$BUILD_NUMBER" \
                                            --sha "$GIT_COMMIT_SHORT" --result "$CI_RESULT"
                                    '''
                                } else { // TOSHIBA: "Futtoboru Long" (tier long) and "Futtoboru Windows" (full)
                                    bat '@python tools/ci_results.py publish --tier %TIER% --build %BUILD_NUMBER% --sha %GIT_COMMIT_SHORT% --result %CI_RESULT%'
                                }
                            }
                        }
                    }
                }
            }
            script {
                // GATE-36 (E-06 needs 7 green ECS daily verdicts, D36-1): a daily run on develop appends its ECS verdict
                // (calibration, ECS soak, determinism, perf budget) to a history kept on the agent OUTSIDE the workspace
                // (the 2-day workspace prune and the build discarder never touch it). Every build of this job on the Linux
                // agent archives a copy (verdicts/ecs-daily.jsonl), so a recent build always holds the whole streak.
                // `python tools/dev/verdict.py --gate` reads it. Advisory: never changes the build result.
                if (isUnix() && !env.BRANCH_NAME && env.TIER) {
                    catchError(buildResult: null, stageResult: null, message: 'ECS verdict not recorded (advisory)') {
                        withEnv(["VERDICT_RESULT=${currentBuild.currentResult}", "VERDICT_START=${currentBuild.startTimeInMillis}"]) {
                            sh '''
                                HIST="$HOME/.futtoboru/verdicts/ecs-daily.jsonl"
                                mkdir -p verdicts
                                if [ "$TIER" = daily ] && [ "$BRANCH" = develop ] && [ -f tools/dev/ecs_gate.py ]; then
                                    python3 tools/dev/ecs_gate.py collect --reports futtoboru-core/target --history "$HIST" \
                                        --out verdicts/ecs-verdict.json --build "$BUILD_NUMBER" --sha "$GIT_COMMIT_SHORT" \
                                        --branch "$BRANCH" --result "$VERDICT_RESULT" --started-ms "$VERDICT_START"
                                fi
                                if [ -f "$HIST" ]; then cp "$HIST" verdicts/ecs-daily.jsonl; fi
                            '''
                        }
                        archiveArtifacts artifacts: 'verdicts/*', allowEmptyArchive: true
                    }
                }
            }
        }
        failure {
            script {
                // T-01 / GATE-01: a red daily run on develop bisects the merges since the last green daily run (first parent)
                def good = null
                def b = currentBuild.previousBuild
                while (b != null && good == null) {
                    def vars = b.buildVariables
                    if (b.result == 'SUCCESS' && vars?.TIER == 'daily' && vars?.BRANCH == 'develop') {
                        good = vars.GIT_COMMIT_FULL
                    }
                    b = b.previousBuild
                }
                if (env.TIER == 'daily' && env.BRANCH == 'develop' && !env.BRANCH_NAME && params.BISECT_ON_RED && good && isUnix()) {
                    timeout(time: 90, unit: 'MINUTES') {
                        sh """
                            git bisect start --first-parent ${env.GIT_COMMIT_FULL} ${good}
                            git bisect run sh -c 'xvfb-run -a ./mvnw -B -ntp -q -o test -Pfull' || true
                            git bisect log | tee bisect.log
                            git bisect reset
                        """
                    }
                    archiveArtifacts artifacts: 'bisect.log', allowEmptyArchive: true
                } else {
                    echo "no bisect (tier=${env.TIER}, last green daily=${good ?: 'unknown'})"
                }
            }
        }
    }
}
