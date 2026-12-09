package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * SCO-1890 (D58, D60 P2): {@link PlayerBot} at Nottingham Forest from the 1888 new game to June 1891, every invariant
 * checked daily. The Scottish League is founded on 30 April 1890, plays its whole 1890-91 season AI only on
 * Scotland's calendar (110 matches, a final table, a champion), rolls over on Scotland's 1 June with its 1891-92
 * season, and England is the game it was: every English match up to the founding and England's 1890-91 League fixture
 * list are bit-identical to the run without the Scottish League (pinned with {@link EnglandDigest} from develop
 * 2129157c9 (DISMISS-CHECK in) with the `scottish-league` competition and its founders' squads taken out of the data).
 * England's results after the founding do move (shared match ids, AI friendlies and other streams that walk every
 * club): reported in the log, not asserted. A change elsewhere that moves England's own run before May 1890 re-pins
 * these the same way.
 */
@Tag("slow")
class ScottishSeasonBotTest extends BaseTest {

    /** {@link EnglandDigest#played} to 29 April 1890, seed 1888, Forest, without the Scottish League. */
    // PACK-91 (D31): re-pinned: the bot (at Linfield by May 1889) no longer stands for the English Alliance, which
    // the Irish League then raided mid-season; England's run before May 1890 moves with the Alliance's members
    // PACK-89 re-pin (was b3cc94dd3d1460b9/1100, 07b5decc7f2d61bb/278, fd43075f67a1ed03/1758): develop 3a454d7bf alone
    // already gives the first two (England's own run moved after the PACK-91 pin: its 1890 Alliance elects five, 7 -> 12
    // clubs, so 1890-91 has 132 + 132 + 56 Irish League fixtures); PACK-89 leaves them bit-identical. Only the reported
    // 1891 digest moves (develop 3a454d7bf: b9b9a374d0029b1e/1771): the league-less Scots join the AI friendlies
    // SCO-CUP re-pin (was f2555e3ddc76ddc0/1102): develop a9b868f21 alone, without SCO-CUP, already gives
    // 27d3f122a5b955d0/1387 (run in a detached develop worktree with this test): England's run before May 1890 moved on
    // develop after the PACK-89 pin (1102 -> 1387 English matches to 29 Apr 1890), not with the Scottish Cup, which
    // leaves it bit-identical (it joins the game on 30 April 1890 and draws nothing before)
    // SCOT-PLAY-2 sync re-pin (was 27d3f122a5b955d0/1387): plain develop 4c7ab8ec5 alone already gives
    // 98c22c79860e94d8/1393 (run in a detached develop worktree): the WS money merges (ECO-06/08/11, FIX-ECORATE) moved
    // England's run before May 1890; SCOT-PLAY-2 leaves it bit-identical (the same digest on this branch)
    // FIX-SCOTREG re-pin (was 98c22c79860e94d8/1393): develop drift first: b47b1705d (TRF-13, FIX-LINDEBT part 1,
    // ECO-15, FIX-DUES in) gives 90574f6fa5f35f1a/1394 and plain develop 3ea828f49 (FIX-LINDEBT2 in) d166c55e1a4541b8/1397
    // (run in a detached develop worktree); then FIX-SCOTREG on purpose: every club left under eleven men or without a
    // 2-3-5 engages local men at once (Signings.keepEleven), which English and Irish clubs short of a keeper or a line do
    // before May 1890 (Newcastle West End June 1889, Forest August 1889, Oldpark, Glentoran, Milford spring 1890)
    // FIX-LINDEBT3 re-pin (was 6fa0e2e83243fabe/1391; measured on develop with PACK-CHAIN), on purpose: an AI club on bare books scratches an away cup tie
    // whose fare it cannot meet (CupScratch, walkover from the FA Cup of Feb 1889), a man engaged by keepEleven leaves
    // every shortlist at once, and a points verdict stays on record a year: the run before May 1890 moves
    // FIX-L1892 re-pin (was d9079ae8e862fb9e/1397): moved by tonight's merges (START-LEAGUES/COMPANION/D80); DC-03c founds only the
    // ticked countries' leagues, so this run now ticks Scotland and Ireland (England-only it lost both leagues: 264 fixtures)
    // FIX-SCOTCUP-DAY re-pin (was b1d6ea629040697d/1420): moved by FIX-SECTION-VOTE (RS-01 sections, the next season waits for a vote above that may take its clubs, the one Leagues.leave path) and FIX-REG-GAP (no man registered elsewhere this season is signed; famous-friendly guarantee refunds), merged with FIX-L1892 + FIX-SCOTCUP-DAY
    // FIX-SCOT88 re-pin (was fac9b9c8a07f7d60/1430): develop drift (GAPS-1's youth-minded AiOffers and AI-to-AI moves
    // move England's 1888 run, see ScotlandStartEnglandUnchangedTest) plus FIX-SCOT88 on purpose: an AI side that had
    // lost in every shape of the day (GP-05a) took the field with no men (Halliwell v Old Carthusians, 14 Sep 1889, 0-9)
    // and now fields its eleven
    // FIX-DOUBLEREG re-pin (was 1f9dc767272d56b3/1435): batch 30/31 drift (INT-B rebuilt the 1889-90 pack's people and
    // squads, England's 1889-90 men move); FIX-DOUBLEREG acts on the Scottish founding day only (30 April 1890), after
    // this digest's last day
    // FIX-UNPLAYED90 re-pin (was 52eb8200f37aa6b9/1430): batch 33 data drift (PACK-POS-CARRY rebuilt the 1889-90 pack's
    // positions from --evidence, and the england/scotland name pools were rebuilt), so England's AI sides pick other
    // elevens before May 1890; the run also reaches a League match stopped for bad light (Grimsby Town v Newcastle West
    // End, 29 Nov 1890, voided and replayed 1 Dec) that GameInvariants now reads as rearranged, not left unplayed
    // batch 33 develop merge re-pin (was 14b02f65e055f696/1433): B3's POL-KICKOFF-LIGHT (AI kick-off times from sunset and bad-light
    // risk) and POL-DARKGATE (gate of a stopped match) change when matches kick off and which stop for darkness
    // FIX-START-HOLIDAY re-pin (was 04b8f3a2b4fe90ef/1435): close-season days before the desk day are lighter (instant results, no
    // open-market AiOffers.weekly bids, no regen hype, AI squads filled not strengthened)
    // FIX-PINS41 re-pin (was e2dcb74cf14d5392/1440): batch 40's FIX-REQUESTS-FLOOD (f8c4ffeac, bisected): low spirits
    // alone raise no request (real cause, two a month, no new or just-picked man), so AI squads and play move;
    // FIX-PINS41 also ties a voided match's fare to it (Travel.tagOf), which the Oxford University invariant needed
    // STAFF-HIRE-2 (8 Dec): every short list now holds a man within the committee band, so AI clubs engage staff sooner and AI play moves
    // batch 42 (8 Dec), attributed by FIX-PINS42 (bisect): the whole move is POS-b (merged via POS-c, 545a675d4): ContractManager, Poaching, TrialMatches and PositionAssigner read each club's own shape, so 1888 2-2-6/1-2-7 AI clubs sign for it; intended. SUCC-05/08/13/17, H-02b, H03-DATA, SUCC-02/03 and H16-DATA moved nothing here (pin is identical at 545a675d4 and at the tip)
    // batch 43 re-pin (was 98da6826114a5d9d/1446): D83 succession day steps (AI successors SUCC-10, family/kids SUCC-14R)
    // FIX-PINS44 (bisect): ENG-FOGSTOP (B3, develop b77a0cca9, merged in with batch 43 at ab623d0ed untested) moves it: the referee stops a Nov-Jan match for fog from the 1889 law and it is replayed; intended (pin is identical at ab623d0ed with FogStops.decide off); batch 44 moves nothing before the founding
    // NAT-08 re-pin (was 63c3be2f927b227b/1439): NAT-07 crashed this run (CallUps fixtures had a null id); with the id fixed
    // (D31) the Home Championship internationals are played from the national selection and the men are away, so AI play moves
    // FIX-ALLIANCE-AM re-pin (was 909a2bf1373b8d34/1440): the 1889 Alliance takes no amateur club by stance (Corinthians, the old boys' do not stand),
    // Corinthians, Casuals, Oxford University and the Wellingborough side read the amateur band (no applications,
    // no wages, not put on wages in April 1889): England's run from April 1889 moves
    static final String ENGLAND_TO_FOUNDING = "fe10bedc81f44dcb/1436";
    /** {@link EnglandDigest#leagueFixtures} 1 Aug 1890 to 31 May 1891, same run. */
    // SCO-CUP re-pin (was fb350ad15cb33c32/320): develop a9b868f21 alone gives e4279acf781f85a3/320 too (same run as
    // above); SCO-CUP leaves it bit-identical (England's calendar and the FA Cup's dates are untouched)
    // SCOT-PLAY-2 sync re-pin (was e4279acf781f85a3/320): develop 4c7ab8ec5 alone gives 892604faf2963177/320 (WS
    // money merges); on top of it SCOT-PLAY-2 gives 0b7831521354db92/320, on purpose: from 30 April 1890 the Scots are
    // amateur and English AI clubs go north at the amateur rate, paying journeys and Scots' wages, so English clubs'
    // means and squads before the 1890 elections and fixture draw differ (still 320 fixtures)
    // FIX-SCOTREG re-pin (was 0b7831521354db92/320): plain develop 3ea828f49 gives 807ecd977ff825ee/320 (drift, as
    // above); FIX-SCOTREG moves it on purpose with England's run before the 1890 elections (same cause)
    // FIX-LINDEBT3 re-pin (was 7e6ceeab2d7cc537/320): the same cause (see ENGLAND_TO_FOUNDING)
    // FIX-L1892 re-pin (was c475319045276185/320): moved by tonight's merges (START-LEAGUES/COMPANION/D80); DC-03c founds only the
    // ticked countries' leagues, so this run now ticks Scotland and Ireland (England-only it lost both leagues: 264 fixtures)
    // FIX-SCOTCUP-DAY re-pin (was 5a51fef7e34ae051/320): the same cause (see ENGLAND_TO_FOUNDING)
    // FIX-SCOT88 re-pin (was 1125a86c76855ac9/320): the same cause (see ENGLAND_TO_FOUNDING)
    // FIX-DOUBLEREG re-pin (was 14de49d4b34f7363/320): the same drift (see ENGLAND_TO_FOUNDING), and on the founding
    // day Hearts no longer bring John Waterston and one more man St Bernard's registered at its 1889 arrival
    // FIX-UNPLAYED90 re-pin (was 3ca5aeee22d0f4f5/320): the same batch 33 drift (see ENGLAND_TO_FOUNDING)
    // batch 33 develop merge re-pin (was c37e62eefd8b45c8/320): B3's POL-KICKOFF-LIGHT (AI kick-off times from sunset and bad-light
    // risk) and POL-DARKGATE (gate of a stopped match) change when matches kick off and which stop for darkness
    // FIX-START-HOLIDAY re-pin (was 853c22c81bf53350/320): close-season days before the desk day are lighter (instant results, no
    // open-market AiOffers.weekly bids, no regen hype, AI squads filled not strengthened)
    // FIX-PINS41 re-pin (was 82a0da993e08cf83/320): the same FIX-REQUESTS-FLOOD drift (see ENGLAND_TO_FOUNDING)
    // STAFF-HIRE-2 (8 Dec): every short list now holds a man within the committee band, so AI clubs engage staff sooner and AI play moves
    // batch 42 (8 Dec), attributed by FIX-PINS42 (bisect): the whole move is POS-b (merged via POS-c, 545a675d4): ContractManager, Poaching, TrialMatches and PositionAssigner read each club's own shape, so 1888 2-2-6/1-2-7 AI clubs sign for it; intended. SUCC-05/08/13/17, H-02b, H03-DATA, SUCC-02/03 and H16-DATA moved nothing here (pin is identical at 545a675d4 and at the tip)
    // FIX-PINS44 (bisect): ENG-FOGSTOP (B3, develop b77a0cca9, merged in with batch 43 at ab623d0ed untested) moves it: the referee stops a Nov-Jan match for fog from the 1889 law and it is replayed; intended (pin is identical at ab623d0ed with FogStops.decide off): fogbound replays move 1890-91 dates and the 1890 votes read a different run; batch 44 moves nothing here
    // NAT-08 re-pin (was 6b0bf50937f1021b/320): the same cause (see ENGLAND_TO_FOUNDING)
    // FIX-ALLIANCE-AM re-pin (was a7b2101faa23bdc2/320): the same cause (see ENGLAND_TO_FOUNDING)
    static final String ENGLAND_FIXTURES_1890 = "b3f4eb2f9640f09e/320";
    /** {@link EnglandDigest#played} to 30 April 1891, same run (reported, not asserted: see the class note). */
    // SCO-CUP re-pin (reported only; develop a9b868f21: 5abb987a7ed45cf8/2357): the Scottish Cup's ties (from 15 Nov
    // 1890) keep Scottish clubs off friendly dates and draw from the shared id and random streams, so England's
    // friendlies and later results after the founding move; no FA Cup or League rule reads the Scottish Cup
    // SCOT-PLAY-2 re-pin (reported only; was 41e47e89a9fb9bd5/2375): the Scots now enter under the SFA's amateur rule
    // (DatabaseLoader.entersLater), so from 30 April 1890 their clubs pay no wages, book men's expenses, take the
    // under-the-table lever and its verdicts, and England goes north at the amateur rate: shared streams after the
    // founding move. England to the founding and its 1890-91 fixtures stay bit-identical (asserted above)
    // SCOT-PLAY-2 sync (reported only): 5ed0bfc4f33d7662/2378 after the WS money merges (develop alone: a060c78f0dc1abc8/2390)
    // FIX-SCOTREG (reported only): edce86c55cf31e9c/2390 (plain develop 3ea828f49: 07c7f717c67a8fd3/2385)
    // FIX-LINDEBT3 (reported only): 420d4ff05859bd1d/2386 (cup scratches, see ENGLAND_TO_FOUNDING)
    // FIX-L1892 re-pin (was 420d4ff05859bd1d/2386): moved by tonight's merges (START-LEAGUES/COMPANION/D80); DC-03c founds only the
    // ticked countries' leagues, so this run now ticks Scotland and Ireland (England-only it lost both leagues: 264 fixtures)
    // FIX-SCOTCUP-DAY (reported only; was 46877037d7a199b6/2448): the same cause (see ENGLAND_TO_FOUNDING)
    // FIX-SCOT88 (reported only; was f5ddd04812eaefd1/2452): the same cause (see ENGLAND_TO_FOUNDING)
    // FIX-DOUBLEREG (reported only; was 389177a331feb360/2453): the same causes (see ENGLAND_FIXTURES_1890)
    // FIX-UNPLAYED90 (reported only; was ea7cf4bfc8c4d998/2448): the same batch 33 drift
    // batch 33 develop merge re-pin (was 4db3c0185e4c05a0/2455): B3's POL-KICKOFF-LIGHT (AI kick-off times from sunset and bad-light
    // risk) and POL-DARKGATE (gate of a stopped match) change when matches kick off and which stop for darkness
    // FIX-START-HOLIDAY re-pin (was d73c6359493d1dc3/2458): close-season days before the desk day are lighter (instant results, no
    // open-market AiOffers.weekly bids, no regen hype, AI squads filled not strengthened)
    // FIX-PINS41 re-pin (was 86e8879d0128ca78/2451): the same FIX-REQUESTS-FLOOD drift (see ENGLAND_TO_FOUNDING)
    // STAFF-HIRE-2 (8 Dec): every short list now holds a man within the committee band, so AI clubs engage staff sooner and AI play moves
    // batch 42 (8 Dec), attributed by FIX-PINS42 (bisect): the whole move is POS-b (merged via POS-c, 545a675d4): ContractManager, Poaching, TrialMatches and PositionAssigner read each club's own shape, so 1888 2-2-6/1-2-7 AI clubs sign for it; intended. SUCC-05/08/13/17, H-02b, H03-DATA, SUCC-02/03 and H16-DATA moved nothing here (pin is identical at 545a675d4 and at the tip)
    // batch 43 re-pin (was 44f49ca02e7c80cc/2466): D83 succession day steps; FIX-PINS44: ENG-FOGSTOP gives 2e1957ead7c91fbc/2451,
    // then SUCC-15 (AI succession picks by the data's kind weights, heirs from a lazily drawn family) gives this; intended
    // FIX-ALLIANCE-AM re-pin (was 1509a07d28766906/2446): the same cause (see ENGLAND_TO_FOUNDING); with NAT-08 merged in (was 88408e4ae4ee5a10/2452) it reads 58a9f916f4a006c5/2451
    static final String ENGLAND_TO_1891 = "58a9f916f4a006c5/2451";
    /** SCO-CUP: the played ties of the 1890-91 Scottish Cup in this run (seeded, AI only). */
    // SCOT-PLAY-2 re-pin (was d67460c1f2bbc741/36): the same cause, on purpose: amateur Scottish sides (their men's
    // spirits follow the expenses policy and reach the instant result; men lured south or kept by a job) play other
    // ties (33 played, fewer replays)
    // SCOT-PLAY-2 sync re-pin (was cbc0d79509064df8/33): the WS money merges moved the whole run before the founding
    // (see ENGLAND_TO_FOUNDING), so every stream after it draws differently; 36 ties
    // FIX-SCOTREG re-pin (was ab8081e6d68ae857/36): the whole run moved before the founding (develop drift plus this
    // fix, see ENGLAND_TO_FOUNDING; plain develop 3ea828f49 stops at the England asserts, its cup digest not reached),
    // and Scottish clubs short of a line now engage a local man (Greenock Morton July 1890, Linthouse, Raith Rovers):
    // 31 ties, 2 replays
    // FIX-LINDEBT3 re-pin (was 78c6af985972d1aa/31): the whole run moved before the founding (cup scratches, see
    // ENGLAND_TO_FOUNDING), so every stream after it draws differently; 34 ties
    // FIX-L1892 re-pin (was 85f8c86b0672ec21/34): the run moved before the founding (see ENGLAND_TO_FOUNDING): 36 ties
    // FIX-SCOTCUP-DAY re-pin (was e227761ed2c9bf33/36, measured on the tree before develop 71689fd20 was merged in):
    // on the merged tree the Scottish run drew other ties (f9d5abd9fd8a8bb1/39, Cowlairs; that final, fixed for 7 Feb
    // 1891, was put off by a flooded ground, POST-01, to Monday 9 Feb); then FIX-SECTION-VOTE and FIX-REG-GAP moved
    // the whole run (see ENGLAND_TO_FOUNDING): 34 ties, 3 replays, Mossend Swifts win
    // FIX-SCOT88 re-pin (was 955d045a8f8b9bd3/34): the whole run moved before the founding (see ENGLAND_TO_FOUNDING):
    // 35 ties, 4 replays, Heart of Midlothian win
    // FIX-DOUBLEREG re-pin (was ef134a2d6688e85e/35): the whole run moved (batch 30/31 drift, and Hearts enter on the
    // founding day without the two men St Bernard's already held, see ENGLAND_FIXTURES_1890): 34 ties, 3 replays,
    // Dykebar win
    // FIX-UNPLAYED90 re-pin (was 1c5e2941ffe2320c/34): the whole run moved (batch 33 data drift, see
    // ENGLAND_TO_FOUNDING; 1890-91's Scottish squads also took PACK-POS-CARRY's sourced positions and RAT-E1 ratings):
    // 36 ties, 5 replays, Hurlford win
    // batch 33 develop merge re-pin (was 0229e2df244d3c04/36): B3's POL-KICKOFF-LIGHT / POL-DARKGATE (see above)
    // FIX-START-HOLIDAY re-pin (was ead4084bbeb2d5b9/38): lighter close-season days (see ENGLAND_TO_FOUNDING)
    // FIX-PINS41 re-pin (was ba326f60f208328b/37): the whole run moved (FIX-REQUESTS-FLOOD, see ENGLAND_TO_FOUNDING): 35 ties
    // STAFF-HIRE-2 (8 Dec): every short list now holds a man within the committee band, so AI clubs engage staff sooner and AI play moves
    // batch 42 (8 Dec), FIX-PINS42: all of it is POS-b (see ENGLAND_TO_FOUNDING); the later SUCC merges move nothing
    // SUCC-15 re-pin (was 94192076e6b18c8b/36): an AI club's succession now draws the old man's family and picks its kind by
    // the data's weights (heirs among them) instead of the first card, so the Scottish clubs' new managers differ: 34 ties
    // FIX-PINS44 re-pin (was a581ef3d72102930/34, measured on SUCC-15's own base): the whole run moved before the founding
    // (ENG-FOGSTOP, see ENGLAND_TO_FOUNDING; 4e48e61a71b636c0/33 without SUCC-15), then SUCC-15 as above; intended: 33 ties
    // NAT-08 re-pin (was adb2fab90cfeb7d1/33): the same cause (see ENGLAND_TO_FOUNDING): Scots away on Home Championship days
    // FIX-ALLIANCE-AM re-pin (was 44dfcd8913034836/36): the same cause (see ENGLAND_TO_FOUNDING)
    static final String SCOTTISH_CUP_1891 = "a6dda4ce3b54cf50/34";

    @AfterAll
    static void finish() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @Test
    void theScottishLeaguePlaysItsFirstSeasonAndEnglandIsUnchanged() {
        GameplayRun.Plan p = GameplayRun.Plan.of(1888L);
        p.strategy.clubDataId = "nottingham-forest";
        // FIX-L1892: DC-03c founds only the ticked countries' leagues; this run plays the British game it had before
        p.strategy.alsoCountries = java.util.List.of("scotland", "ireland");
        p.until = LocalDate.of(1891, 6, 5);
        LocalDate[] founded = new LocalDate[1];
        LocalDate[] nextSeason = new LocalDate[1];
        p.afterDay = r -> {
            League sl = Leagues.byDataId(r.bot.game(), "scottish-league");
            if (sl != null && founded[0] == null) {
                founded[0] = r.bot.today();
            }
            if (sl != null && nextSeason[0] == null && edition(sl, "1891-92") != null) {
                nextSeason[0] = r.bot.today();
            }
        };
        GameplayRun run = GameplayRun.play(p);
        SaveGame g = run.bot.game();

        String toFounding = EnglandDigest.sha(EnglandDigest.played(g, LocalDate.of(1890, 4, 29)));
        String fixtures = EnglandDigest.sha(EnglandDigest.leagueFixtures(g, LocalDate.of(1890, 8, 1),
                LocalDate.of(1891, 5, 31)));
        String to1891 = EnglandDigest.sha(EnglandDigest.played(g, LocalDate.of(1891, 4, 30)));
        Log.info(Log.ENGINE_GAME, "SCO-1890 England digests: to founding " + toFounding + ", fixtures 1890-91 "
                + fixtures + ", to 30 Apr 1891 " + to1891 + (to1891.equals(ENGLAND_TO_1891) ? " (unchanged)"
                        : " (moved since the founding)"));

        // England first: the proof that the Scots (their League, their cup) leave England's run as it was
        String digests = " (to founding " + toFounding + ", fixtures 1890-91 " + fixtures + ", to 1891 " + to1891 + ")";
        assertEquals(ENGLAND_TO_FOUNDING, toFounding, "England to the founding day is bit-identical" + digests);
        assertEquals(ENGLAND_FIXTURES_1890, fixtures, "England's 1890-91 League fixtures are the same" + digests);
        assertEquals(LocalDate.of(1890, 4, 30), founded[0], "founded on its day");
        League sl = Leagues.byDataId(g, "scottish-league");
        assertNotNull(sl);
        // SCO-CUP (D31 fix): PROMO-91's roll call (1 June 1891) makes 1891-92 a League of 12 (Clyde and Leith Athletic
        // elected, Cowlairs out): the 1890-91 checks below read the first season's eleven, not today's members
        assertEquals(12, sl.getLeagueClubs().size(), "1891-92's sourced members");
        assertTrue(Leagues.inTwoLeagues(g).isEmpty(), "a club in two leagues");

        CompetitionEdition first = edition(sl, "1890-91");
        assertNotNull(first, "the 1890-91 season");
        assertEquals(11, first.getFinalStandings().size(), "the final table");
        assertNotNull(first.getChampionsId(), "a champion");
        Set<Long> ids = new HashSet<>();
        assertEquals(11, first.getParticipantClubsIds().size(), "the eleven founders played 1890-91");
        for (Long id : first.getParticipantClubsIds()) {
            Club c = g.getClubById(id);
            int games = 0;
            for (Match m : c.getPlayedMatches()) {
                if (m.getMatchType() != null && m.getMatchType() == Match.LEAGUE_MATCH
                        && !m.getMatchDateTime().toLocalDate().isBefore(LocalDate.of(1890, 8, 16))) {
                    games++;
                    ids.add(m.getId());
                    assertTrue(m.getHomeGoals() != null && m.getAwayGoals() != null);
                }
            }
            assertEquals(20, games, c.getName() + " played 20 League matches");
            if (Leagues.lists(sl, c)) { // Cowlairs left at the roll call
                assertEquals(0, (int) c.getMatchesPlayed(), c.getName() + ": the table was reset for 1891-92");
            }
        }
        assertEquals(110, ids.size(), "every fixture played once");

        assertEquals(LocalDate.of(1891, 6, 1), nextSeason[0], "the next season on Scotland's rollover day");
        CompetitionEdition second = edition(sl, "1891-92");
        assertEquals(SeasonCalendar.forSeason(1891, "scotland").leagueOpening(), second.getStartDate().toLocalDate());
        assertEquals(12, second.getParticipantClubsIds().size(), "PROMO-91: 1891-92's twelve");

        // PACK-89 re-pin: a Scot plays only in a Scottish cup (the Glasgow and East of Scotland charity cups), and the
        // Scottish clubs outside the League do enter them; no Scot is ever in an English cup
        boolean scottishCupPlayed = false;
        for (Competition cup : g.getAllCups()) {
            for (CompetitionEdition e : cup.getEditions()) {
                boolean scots = false;
                boolean others = false;
                for (Long id : e.getParticipantClubsIds()) {
                    Club c = g.getClubById(id);
                    boolean scot = c != null && c.getCountry() != null && "scotland".equals(c.getCountry().getDataId());
                    scots |= scot;
                    others |= !scot;
                }
                assertFalse(scots && others, cup.getName() + " mixed Scots and English clubs");
                scottishCupPlayed |= scots;
            }
        }
        assertTrue(scottishCupPlayed, "a Scottish cup was held (the Scottish Cup, the charity cups of May 1891)");

        // SCO-CUP: the 1890-91 Scottish Cup, AI only, on Scotland's calendar: drawn, replayed, won
        Competition sc = null;
        for (Competition cup : g.getAllCups()) {
            sc = "scottish-cup".equals(cup.getDataId()) ? cup : sc;
        }
        assertNotNull(sc, "the Scottish Cup joined the game");
        CompetitionEdition sc90 = null;
        for (CompetitionEdition e : sc.getEditions()) {
            sc90 = "Scottish Cup 1890-91".equals(e.getName()) ? e : sc90;
        }
        assertNotNull(sc90, "the 1890-91 Scottish Cup");
        assertTrue(sc90.getParticipantClubsIds().size() >= 28, "Scotland's clubs enter: " + sc90.getParticipantClubsIds().size());
        assertNotNull(sc90.getChampionsId(), "a winner");
        assertNotNull(sc90.getRunnersUpId(), "a runner-up");
        java.util.Map<Long, Match> ties = new java.util.TreeMap<>();
        for (Club c : g.getAllClubs()) {
            for (Match m : c.getPlayedMatches()) {
                if (sc90.getId().equals(m.getCompetitionEditionId())) {
                    ties.put(m.getId(), m);
                }
            }
        }
        int finalRound = 0;
        for (Match m : ties.values()) {
            finalRound = Math.max(finalRound, m.getRound());
            assertTrue(m.getHomeGoals() != null && m.getAwayGoals() != null, "played");
            assertFalse(m.getMatchDateTime().toLocalDate().isBefore(LocalDate.of(1890, 11, 15)), "not before round 1");
        }
        int replays = 0;
        for (Match m : ties.values()) {
            boolean replay = m.getBracketPath() != null && m.getBracketPath().endsWith("R");
            replays += replay ? 1 : 0;
            if (m.getHomeGoals().equals(m.getAwayGoals()) && !replay) {
                boolean replayed = false;
                for (Match r : ties.values()) {
                    replayed |= m.getId().equals(r.getParentMatch1Id());
                }
                assertTrue(replayed, "a drawn tie is replayed: " + m.getBracketPath());
            }
        }
        // FIX-SCOTCUP-DAY: the calendar names the day the final is fixed for; the weather may still put it off (POST-01,
        // every match alike: in this run Cowlairs' ground flooded on 7 Feb 1891 and the final was played on Monday
        // 9 Feb), so the check reads the day it was fixed for and allows only a frost or flood call-off after it
        LocalDate finalDay = null;
        for (Match m : ties.values()) {
            if (m.getRound() == finalRound && !(m.getBracketPath() != null && m.getBracketPath().endsWith("R"))) {
                java.time.LocalDateTime fixed = m.getPostponedFrom() != null ? m.getPostponedFrom() : m.getMatchDateTime();
                finalDay = fixed.toLocalDate();
                if (m.getPostponedFrom() != null) {
                    assertTrue("frost".equals(m.getPostponedWhy()) || "flood".equals(m.getPostponedWhy()),
                            "the final was put off only by the weather: " + m.getPostponedWhy());
                }
            }
        }
        assertEquals(LocalDate.of(1891, 2, 7), finalDay, "the final fixed for Scotland's calendar day");
        String scottishCup = EnglandDigest.sha(scottishCupLines(g, ties.values()));
        Log.info(Log.ENGINE_GAME, "SCO-CUP 1890-91: " + ties.size() + " ties, " + replays + " replays, won by "
                + g.getClubById(sc90.getChampionsId()).getName() + "; digest " + scottishCup);
        CompetitionEdition fl90 = edition(Leagues.topOf(g, "england-fl"), "1890-91");
        assertNotNull(fl90);
        assertFalse(fl90.getFinalStandings().isEmpty(), "England's 1890-91 completed too");

        assertEquals(SCOTTISH_CUP_1891, scottishCup, "the seeded 1890-91 Scottish Cup (England to 30 Apr 1891: " + to1891 + ")");
    }

    /** SCO-CUP: the played ties of an edition, one line each (date, clubs by data id, score, round, path) */
    static java.util.List<String> scottishCupLines(SaveGame g, java.util.Collection<Match> ties) {
        java.util.List<String> out = new java.util.ArrayList<>();
        for (Match m : ties) {
            out.add(m.getMatchDateTime() + " " + g.getClubById(m.getHomeClubId()).getDataId() + " "
                    + g.getClubById(m.getAwayClubId()).getDataId() + " " + m.getHomeGoals() + "-" + m.getAwayGoals()
                    + " R" + m.getRound() + " " + m.getBracketPath());
        }
        java.util.Collections.sort(out);
        return out;
    }

    static CompetitionEdition edition(League league, String label) {
        for (CompetitionEdition e : league.getEditions()) {
            if (e != null && e.getName() != null && e.getName().endsWith(label)) {
                return e;
            }
        }
        return null;
    }
}
