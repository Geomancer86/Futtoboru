"""Validate Futtoboru game data packs (gamedata/<pack>/...).

Same rules as DarkBlade's book validator: a typo in a field name is an error, every
reference must resolve (after aliases), ids are stable lower-case slugs and unique per
kind across all packs, and every record has a runtime number in its pack's append-only
`ids.json` registry (see `assign_ids.py`). Suspicious but possible data (a person at two clubs, a short
squad, an odd age) is a warning: it goes to the human review, it doesn't block.

Usage:  python tools/data/validate.py [--root DIR] [--quiet] [--mod FOLDER ...]
  --mod  MOD-01b: also check a mod data pack folder (or a folder of them, e.g. <game>/mods/data) after the root's
         packs, as the game loads it: same rules, plus its own ids.json number range
Exit 1 when there is any error.
"""
from __future__ import annotations

import argparse
import json
import os
import re
from datetime import date
import sys
from collections import Counter, defaultdict
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import season_rules  # noqa: E402  VAL-03: the season-pack rules (SEASON_PACKS §7)

DEFAULT_ROOT = Path(__file__).resolve().parents[2] / "futtoboru-core" / "src" / "main" / "resources" / "gamedata"

ID_RE = re.compile(r"^([a-z0-9]+(-[a-z0-9]+)*\.)?[a-z0-9]+(-[a-z0-9]+)*$")  # core: slug; mods: author.slug
LINK_ID_RE = re.compile(r"^[a-z0-9]+(-[a-z0-9]+)*(--[a-z0-9]+(-[a-z0-9]+)*){2}$")  # club_link: <club>--<who>--<relation>
DATE_RE = re.compile(r"^\d{4}(-(0[1-9]|1[0-2])(-(0[1-9]|[12]\d|3[01]))?)?$")
DATETIME_RE = re.compile(r"^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}$")
ATTRS = {"strength", "endurance", "stamina", "speed", "acceleration", "jumping", "dexterity", "concentration",
         "courage", "determination", "leadership", "perception", "positioning", "teamwork"}
CONFIDENCE = {"verified", "unverified", "placeholder"}
OCCUPATION_CATEGORIES = {"TEXTILE", "RAILWAY", "MINING", "CONSTRUCTION", "FACTORY", "TRANSPORT", "EDUCATION",
                         "SKILLED_TRADE", "AGRICULTURE", "SERVICE", "OTHER"}
COMPETITION_TYPES = {"LEAGUE", "CUP"}
# E-01: the slots of the 1888 2-3-5 (DATA_MODEL.md "Positions and dribbling"); a squad entry's position this season
POSITIONS = {"goalkeeper", "full-back", "half-back", "right-wing", "inside-right", "centre-forward", "inside-left",
             "left-wing", "forward",
             # TAC65-01 Positions v2 (data/Position): centre-half, sweeper, wing-half, striker
             "centre-half", "libero", "wing-half", "striker"}
# TAC65-01: staged words Position.fromDataId reads (aliases; same list as Position.aliasWords, GameData ENUMS)
POSITION_ALIASES = {"defender", "fullback", "midfielder", "halfback", "inside-forward", "centre-back",
                    "centre-half-back"}
POSITIONS |= POSITION_ALIASES
# POS-a: the stored positions an era/positions.json place reads (data ids only, no aliases, no line word)
STORED_POSITIONS = {"goalkeeper", "full-back", "half-back", "right-wing", "inside-right", "centre-forward",
                    "inside-left", "left-wing", "centre-half", "libero", "wing-half", "striker"}
PLACE_LINES = {"goal", "defence", "midfield", "attack"}
# POS-91: `forward` = the source names the line only (a forward, no slot); the game gives him a free forward slot of
# his squad (GameData.squadPositions; same list there)
# where a position comes from: the slot named in docs/data/history/PLAYERS_1888-89.md, only the line named there
# (forward / winger / inside forward / defender; the slot within it assigned), or a placeholder to fill the 2-3-5.
# H-04: the club's 1888-89 Wikipedia season article (slot / line), the player's own Wikipedia article (slot / line),
# the 1889 FA Cup final line-up; docs/data/history/POSITIONS_1888-89.md lists each with its URLs
POSITION_SOURCES = {"players-1888-89", "players-1888-89-line", "placeholder", "wp-season-1888-89",
                    "wp-season-1888-89-line", "wp-player", "wp-player-line", "fa-cup-final-1889"}
# POS-91: a position may name its source page directly instead (an http(s) link: the sidecar row's `source`)
URL_ENUMS = {"position_source"}
# H-05 (HISTORY_DATA_PROPOSAL.md, D30): what kind of body a club grew out of, and the fan-love scale of a squad entry
CLUB_ORIGINS = {"church", "cricket", "works", "school", "old-boys", "rugby", "merger", "other"}
FAN_TIER_MIN, FAN_TIER_MAX = 0, 5
# RAT-01 (D39): the role notes of a squad's `ratings`; same ids as RatingProfile.ROLES (a test keeps them equal)
RATING_ROLES = {"fast-winger", "skilful-dribbler", "prolific-scorer", "clever-passer", "tough-tackler",
                "tireless-runner", "commanding-centre-half", "long-kicker", "safe-goalkeeper", "tall-goalkeeper",
                "captain-leader"}
RATING_TIER_MIN, RATING_TIER_MAX = 1, 5
LANG_RE = re.compile(r"^[a-z]{2,3}(-[A-Z]{2})?$")
ATTR_MIN, ATTR_MAX = 3, 23  # the attribute scale (3d6 plus modifiers, PlayerAttributeGenerator)
# G-04: the wage band a club's men are engaged on (seasons/<id>/contracts.json): a Football League club, any other
# club, or a club of amateurs only (listed by id in that band's `clubs`)
CLUB_STANDINGS = {"league", "other", "amateur"}
# P2-14: the season calendar (season.json `calendar`) and a cup's neutral grounds (edition `neutralVenues`)
WEEKDAYS = {"monday", "tuesday", "wednesday", "thursday", "friday", "saturday", "sunday"}
CUP_ROUNDS = {"quarter-final", "semi-final", "final"}  # counted back from the final
NEUTRAL_GATES = {"association", "shared", "home"}  # who books the gate of a tie at a neutral ground
CUP_EXEMPT_RULES = {"previous-run"}  # VAL-03: clubs that reached `round` last season skip the qualifying rounds
SEASON_HISTORY_KINDS = {"agm", "election", "re-election", "vote", "adjustment", "other"}  # adjustment: a points change (SJ-89)
LATER_DRAWS = {"open-draw", "bracket"}  # each round drawn after the one before, or paired by the first draw
MONTHDAY_RE = re.compile(r"^(0[1-9]|1[0-2])-(0[1-9]|[12]\d|3[01])$")
DAYS_IN_MONTH = [31, 29, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31]
KINDS = ["continent", "country", "profession", "occupation", "competition", "club", "ground", "person", "region",
         "season", "edition",
         # R-02 recruitment data, R-11a languages (DATA_MODEL.md "Recruitment and languages")
         "rule", "wage", "origin", "origin-club", "area", "language",
         # G-02 injury kinds (DATA_MODEL.md "Injuries")
         "injury",
         # G-10 fan-love meter rules (DATA_MODEL.md "Fan-love meter")
         "fan-rule",
         # D36-8a committee night rules
         "committee-rule",
         # MOR-01a spirits rules
         "spirits-rule",
         # DIS-01 discipline rules
         "discipline-rule",
         # ARGD-11 a country's disciplinary body
         "discipline-body",
         # CAL-01e club running-cost figures
         "finance-rule",
         # RET-02b retained-list advice weights
         "advice-rule",
         # R-03 candidate pool regions (DATA_MODEL.md "Recruitment and languages")
         "pool-region",
         # R-05 candidate sources: newspapers for adverts, Scottish agents (DATA_MODEL.md "Recruitment and languages")
         "newspaper", "agent",
         # NP-04 regional papers (DATA_MODEL.md "Press")
         "press-paper",
         # G-09 training (DATA_MODEL.md "Training")
         "training-activity", "training-intensity", "training-plan", "training-week", "training-rule", "training-template",
         # DATA-INST founding institutions and patrons of clubs (DATA_MODEL.md "Institutions and club links")
         "institution", "club-link",
         # PLACE-01 (D61 F7): towns and cities with a population by year (DATA_MODEL.md "Places")
         "place",
         # REF-02 (D68): real match officials, history only (DATA_MODEL.md "Match officials")
         "match-official", "official-season",
         # C2-01 (D73, COMPETITIONS_V2 §2.1): a governing body's pyramid of divisions (pyramids.json)
         "pyramid",
         # ECO-01 (D73, ECONOMY_1965 §2.2): a currency with its dated redenominations (currencies.json)
         "currency"]
# R-02 / R-11a: research grade of a rule, wage, origin, area or rate row (RECRUITMENT_1888-1900.md H/M/L; `estimate` =
# no direct source, the reasoning is in `sources`; `placeholder` = gameplay tuning, D30 A3)
DATA_CONFIDENCE = {"high", "medium", "low", "estimate", "placeholder"}
UNSOURCED_OK = {"estimate", "placeholder"}   # the only grades that may have an empty `sources`
RULE_KINDS = {"registration", "residence", "second-registration-consent", "registration-wait",
              "scottish-professional-ban", "retain-and-transfer", "max-wage"}
RULE_VALUES = {"residence": ("miles", "years"), "registration-wait": ("days",), "max-wage": ("pence",)}
RULE_BODIES = {"fa", "fa-council", "football-league", "sfa", "aafl"}  # era/bodies.json ids (FIX-1211a: the AFA line)
APPLIES_TO = {"professional", "amateur", "all"}
WAGE_TYPES = {"example", "band", "cap"}
STANDINGS = {"leading", "middling", "small", "any"}
# docs/design/RECRUITMENT_AND_TRIALS.md §3.1 candidate source kinds
SOURCE_KINDS = {"local-junior", "works-team", "scottish-import", "league-poach", "released", "amateur", "veteran",
                "schoolboy"}
ORIGIN_CLUB_KINDS = {"church", "sunday-school", "works", "junior", "school", "scottish"}
NUDGE_MAX = 2                 # an origin's attribute nudge is small (D28 Q12): -2..+2
LITERACY_SHIFT_MAX = 1        # an origin moves literacy by at most one level
RATE_FIELDS = ("speaks", "only", "signsMen", "signsWomen", "parentsBorn", "readWriteIfSigns")
# G-10: the fan-love meter's weights and shape (fans.json, one record each)
FAN_RULES = {"appearance", "goal", "derby-goal", "cup-tie-won", "cup-final-won", "absence", "band", "hysteresis",
             "legend-damping", "jitter"}
INJURY_KINDS = {"knock", "passenger", "carried-off"}  # D19-3: plays on / stays on hurt / leaves, may return
# G-09 training: what a session trains, and the attributes a session may train (Player fields, PlayerAttributeGenerator)
TRAINING_GROUPS = {"physical", "technical", "rest"}
TRAINABLE = {"physical": {"acceleration", "speed", "stamina", "strength", "endurance", "jumping", "dexterity"},
             "technical": {"passing", "kicking", "longShots", "trickShots", "heading", "oneTwos", "freeKicks",
                           "cornerKicks", "penaltyKicks", "throwIns", "marking", "tackling", "dribbling"}}
READ_WRITE_LEVELS = 4         # readWriteIfSigns: signs his name / reads slowly / reads well / writes well

# H-06 era events (docs/design/ERA_EVENTS_PROPOSAL.md, D30): gamedata/<pack>/era/{baseline,events}.json
ERA_KINDS = {"rule", "equipment", "ball", "authority"}
ERA_AUTHORITIES = {"ifab", "fa", "football-league", "press", "unknown"}  # DC-AUTH-UNKNOWN: unresearched owner
ERA_ACTIVATIONS = {"Q", "V", "T", "E", "S"}  # W-02, WORLD_SETTINGS section 2
ERA_PRESSURES = {"injuries", "scoring", "crowd-safety", "solvency", "wages", "league-size", "discipline",
                 "officiating-disputes", "time-wasting", "fixture-congestion", "competitiveness"}
ERA_CONFIDENCE = {"verified", "unverified", "disputed", "placeholder"}  # placeholder: a gameplay step (D30)
ERA_CERTAINTY = {"day", "month", "year", "season"}
ERA_OPS = {"set", "scale", "add"}
ERA_CLUB_OPS = {"club.dissolved"}  # ER66-08
ERA_CATEGORIES = {"AUTHORITY", "LEAGUE", "SYSTEM"}
ERA_PRIORITIES = {"LOW", "NORMAL", "HIGH"}
# VIEW-LAMPS-ERA: the street lamps of the viewer skyline by date (era/street_lamps.json)
ERA_LAMP_KINDS = {"gas", "electric", "sodium"}
# E-02 atmosphere era gate table (docs/design/MATCH_ERA_ATMOSPHERE.md 1.2-1.4): gamedata/<pack>/era/atmosphere.json
ERA_ATMO_RARITY = {"common", "sparse", "rare"}
ERA_ATMO_STATUS = {"active", "later"}
ERA_ATMO_EVENTS = {"league", "cup", "friendly", "cup-tie-big", "exhibition", "ground-opening", "gala", "away-excursion"}
ERA_ATMO_EFFECTS = {
    "goal-toss-hats", "goal-toss-sticks", "goal-toss-handkerchiefs", "crowd-favours", "crowd-rattles", "crowd-bugles",
    "pipe-haze", "cigarette-embers", "cigars-stand", "match-flares", "breath-vapour", "chimney-smoke", "train-steam",
    "fog", "town-lamps", "pitch-lamps", "lamp-moths", "whitewashed-ball", "fireworks-display", "fireworks-squibs",
    "umpires-with-flags", "referee-linesmen", "reporter-pigeon", "wall-watchers", "women-in-crowd", "band",
    "goal-handshake", "darkness-cue", "goal-toss-paper", "flares-smoke-bombs", "glowing-insects",
    "crowd-hats", "crowd-scarves", "crowd-rosettes", "bunting", "flags", "gala-track", "press-photographers", "adverts", "adverts-boards", "tv-gantry", "hawkers", "hawkers-cards", "hawkers-programmes", "hawkers-short-jackets", "press-bulb"}
# DATA-INST: what a club's founding body was, how a club is tied to it (or to a patron), what the tie gives, why it ended
INSTITUTION_TYPES = {"church", "cricket", "rugby", "old-boys", "pub", "brewery", "works", "railway", "school", "athletic"}
LINK_RELATIONS = {"founded-by", "landlord", "patron", "absorbed", "meeting-place", "section-of", "works-team-of"}
LINK_CHANNELS = {"ground", "members", "money", "standing", "jobs"}
MONEY_EVENT_KINDS = {"grant", "loan", "other"}  # MONEY-EVENTS
LINK_END_REASONS = {"lapsed", "quarrel", "unknown"}
OFFICIAL_ROLES = {"referee", "umpire", "linesman"}  # REF-02: era-bound, see check_official_season
OFFICIAL_COMPETITIONS = {"football-league", "fa-cup"}
OFFICIAL_SEASON_RE = re.compile(r"^\d{4}-\d{2}$")
PLACE_KINDS = {"city", "town", "village", "district"}  # PLACE-01 (same list as GameData.java)
# TRF-02: a country's transfer market (same lists as GameData)
TRANSFER_SYSTEMS = {"FREE", "RETAIN_1893", "RETAIN_1963", "PASE", "LIFE_CONTRACT", "STATE"}
AMATEUR_STATUSES = {"NONE", "STRICT", "STATE"}
FOREIGN_IMPORTS = {"OPEN", "RESIDENCY", "QUOTA", "CLOSED"}
FOREIGN_COUNTS = {"citizen", "oriundo", "colonial", "home-nations"}
EXIT_ALLOWED = {"OPEN", "AGE", "NONE"}  # TRF-10
CURRENCY_DISPLAYS = {"sd", "decimal"}  # ECO-01: £sd (pounds, shillings, pence) or a decimal money
# ECO-02 (ECONOMY_1965 §2.3): what a rate is quoted against, the money's regime, its market (same lists as GameData)
# ECO-03: `gold-premium` is a paper money per its own country's gold coin (`gold-coin`, Argentina's gold peso), the
# series GoldPremium reads (was finances/gold_premium.json)
FX_PIVOTS = {"gold", "usd", "gbp", "gold-coin"}
FX_REGIMES = {"gold", "paper", "peg", "float", "controlled"}
FX_MARKETS = {"official", "free", "gold-premium"}
# NP-04 regional papers: the voice and the look a paper is drawn with (same lists as GameData.java, ui/theme.json)
PAPER_TONES = {"sober", "partisan", "sensational"}
PAPER_PALETTES = {"newsprint", "buff", "rose", "slate"}
PAPER_RULES = {"heavy", "double", "thin"}
PAPER_SCALES = {"heading", "title", "display"}
PAPER_ALIGNS = {"center", "left"}
PAPER_HEADINGS = {"plain", "caps"}
LINK_DATE_RE = re.compile(r"^\d{4}(-(0[1-9]|1[0-2])-(0[1-9]|[12]\d|3[01]))?$")  # a year or a full date
ERA_GROUPS = ("rules", "ball", "kit", "league", "tie")  # ER66-09: tie.decider
# ER65-02 (D73, ERA_RULES_1946_1966 2.1): the words a text era parameter may hold (EraProfile.WORDS checks the new three)
ERA_WORDS = {
    "rules.substituteReason": ("NONE", "GOALKEEPER_INJURY", "INJURY", "ANY"),
    "rules.substituteBefore": ("ANY", "INTERVAL"),  # ERA-SUBWIN
    "league.titleTie": ("TIEBREAK", "PLAYOFF"),
    "league.relegation": ("PLACES", "AVERAGES", "NONE"),
    "league.reelection": ("VOTE", "NONE"),  # ER66-02
    "tie.decider": ("REPLAY", "SHOOTOUT"),  # ER66-09
    "league.tieBreak": ("GOAL_AVERAGE", "GOAL_DIFFERENCE"),
    "league.promotion": ("NONE", "TEST_MATCHES", "AUTOMATIC"),
}
# ER65-02: whole-number era parameters and their range (inclusive)
ERA_COUNTS = {
    "rules.maxSubstitutes": (0, 11), "rules.substitutesNamed": (0, 11), "kit.substituteNumber": (0, 99),
    "league.loansPerSeason": (0, 50), "league.averageSeasons": (0, 10), "league.foreignOnField": (0, 11),
    "league.pointsWin": (1, 5), "league.pointsDraw": (0, 5),
    # DATA-DARKPARAMS: the darkness stop and the kick-off light
    "rules.darkMaxVoids": (0, 5), "rules.darkKickOffHour": (10, 20), "rules.kickOffAiMaxBand": (1, 5),
    "rules.kickOffEarliest": (0, 1439), "rules.kickOffLatest": (0, 1439), "rules.kickOffStepMinutes": (1, 240),
    # ENG-FOGSTOP: the fog months
    "rules.fogMonthFirst": (1, 12), "rules.fogMonthLast": (1, 12), "rules.fogThickenMinutes": (1, 90),
}
ERA_MONTH_DAY_RE = re.compile(r"(0[1-9]|1[0-2])-(0[1-9]|[12]\d|3[01])")
BUNDLES = ("BaseBundle_en_us", "BaseBundle_en_uk", "BaseBundle_sp_sp", "BaseBundle_sp_la")

# LD-01 (D73, docs/design/LEAGUE_DETAIL.md 3.1): the six league-detail words (Detail.java), top to bottom, and the old
# names a data file may still hold (WORLD_1965 manifest L0/L1/L2, COMPETITIONS_V2 `digest`)
DETAIL_WORDS = ("full", "quick", "squads", "scores", "names", "off")
DETAIL_ALIASES = {"l2": "full", "l1": "squads", "l0": "scores", "digest": "scores"}
DETAIL_PLAYABLE = ("full", "quick")
DETAIL_SCOPES = ("start", "T1", "T2", "T3", "T4")
DETAIL_LEVELS = ("all", "top", "lower", "feeders")


def detail_word(value):
    """LD-01: the detail word of a manifest `detail` value (a word or an old name, any case); None when unknown."""
    if not isinstance(value, str):
        return None
    key = value.strip().lower()
    return key if key in DETAIL_WORDS else DETAIL_ALIASES.get(key)


# field spec: name -> (type, required). Types: str, int, num, bool, date, datetime, strs, nums, attrs,
# monthday (MM-DD), monthdays, ref:<kind>, refs:<kind>, refs?:<kind> (an id in no loaded pack is a warning:
# FOUND-DIV3, a founder only a later pack holds, in a core-only tree), enum:<name>, enums:<name> (a list), list:<record spec
# name>, map:<record spec name> (an object: id -> record), obj:<record spec name> (one nested object),
# shares:<kind> (an object: id of that kind -> a share 0..1)
# W65-01: AM Aug-May, SJ Sep-Jun, CY calendar year (WORLD_1965 calendar codes)
COUNTRY_CALENDARS = {"AM", "SJ", "CY"}
# NAT-02: the enums of the new national files (GameData.ENUMS holds the same lists)
WINDOW_KINDS = {"friendly", "tour", "qualifier", "finals"}
NATIONAL_MATCH_KINDS = {"home-championship", "qualifier", "finals", "friendly"}
ELIGIBILITY_RULES = {"birth", "parentage", "residence", "one-country"}
NATIONAL_POST_ROLES = {"manager", "coach", "selector", "assistant", "trainer", "physio", "doctor", "scout"}
POST_APPOINTERS = {"committee", "council", "president"}
DUAL_ROLES = {"allowed", "forbidden", "part-time"}
FRIENDLY_RULES = {"body-arranges", "manager-proposes", "committee-approves"}
MINI_CHAMPION = {"previous", "current"}  # ARG67-23
MINI_FORMAT = {"knockout", "roundRobin"}  # ARG67-23
ENUMS = {"mini_champion": MINI_CHAMPION, "mini_format": MINI_FORMAT, "era_atmo_rarity": ERA_ATMO_RARITY, "era_atmo_status": ERA_ATMO_STATUS, "data_confidence": DATA_CONFIDENCE,
         "era_kind": ERA_KINDS, "era_authority": ERA_AUTHORITIES, "era_confidence": ERA_CONFIDENCE, "era_activation": ERA_ACTIVATIONS,
         "era_certainty": ERA_CERTAINTY, "era_op": ERA_OPS, "era_club_op": ERA_CLUB_OPS, "era_category": ERA_CATEGORIES,
         "era_priority": ERA_PRIORITIES, "confidence": CONFIDENCE, "occupation_category": OCCUPATION_CATEGORIES, "competition_type": COMPETITION_TYPES,
         "position": POSITIONS, "position_source": POSITION_SOURCES, "data_confidence": DATA_CONFIDENCE,
         "rule_kind": RULE_KINDS, "rule_body": RULE_BODIES, "applies_to": APPLIES_TO, "wage_type": WAGE_TYPES,
         "standing": STANDINGS, "source_kind": SOURCE_KINDS, "origin_club_kind": ORIGIN_CLUB_KINDS,
         "cup_exempt_rule": CUP_EXEMPT_RULES, "season_history_kind": SEASON_HISTORY_KINDS,
         "window_kind": WINDOW_KINDS, "national_match_kind": NATIONAL_MATCH_KINDS, "eligibility_rule": ELIGIBILITY_RULES,
         "national_post_role": NATIONAL_POST_ROLES, "post_appointer": POST_APPOINTERS, "dual_role": DUAL_ROLES,
         "friendly_rule": FRIENDLY_RULES,
         "weekday": WEEKDAYS, "cup_round": CUP_ROUNDS, "neutral_gate": NEUTRAL_GATES, "later_draws": LATER_DRAWS,
         "club_origin": CLUB_ORIGINS, "rating_role": RATING_ROLES, "injury_kind": INJURY_KINDS, "fan_rule_kind": FAN_RULES,
         "club_standing": CLUB_STANDINGS, "training_group": TRAINING_GROUPS,
         "institution_type": INSTITUTION_TYPES, "link_relation": LINK_RELATIONS, "link_channel": LINK_CHANNELS, "money_event_kind": MONEY_EVENT_KINDS,
         "link_end_reason": LINK_END_REASONS, "place_kind": PLACE_KINDS, "currency_display": CURRENCY_DISPLAYS,
         "fx_pivot": FX_PIVOTS, "fx_regime": FX_REGIMES, "fx_market": FX_MARKETS,
         "official_role": OFFICIAL_ROLES, "official_competition": OFFICIAL_COMPETITIONS,
         "paper_tone": PAPER_TONES, "paper_palette": PAPER_PALETTES, "paper_rule": PAPER_RULES,
         "paper_masthead_scale": PAPER_SCALES, "paper_align": PAPER_ALIGNS, "paper_headings": PAPER_HEADINGS,
         "league_detail": DETAIL_WORDS, "detail_scope": DETAIL_SCOPES, "detail_levels": DETAIL_LEVELS,
         "country_calendar": COUNTRY_CALENDARS, "transfer_system": TRANSFER_SYSTEMS,
         "amateur_status": AMATEUR_STATUSES, "foreign_import": FOREIGN_IMPORTS, "foreign_count": FOREIGN_COUNTS,
         "exit_allowed": EXIT_ALLOWED}
SPECS = {
    # DATA-INST: a founding body (church, cricket club, pub...); a club_link ties a club to one institution OR one person
    "institution": {"id": ("str", True), "name": ("str", True), "type": ("enum:institution_type", True),
                    "founded": ("int", False), "confidence": ("enum:confidence", True), "sources": ("strs", True),
                    "notes": ("str", False)},
    # REF-02 (D68): a printed official (one man or name), and one row per official, season and role
    "match_official": {"id": ("str", True), "printedName": ("str", True), "place": ("str", False),
                       "person": ("ref:person", False), "personCandidate": ("str", False), "candidateNote": ("str", False),
                       "sameSurnamePrinted": ("refs:match-official", False), "confidence": ("enum:confidence", True),
                       "sources": ("strs", True), "notes": ("str", False)},
    "official_season": {"id": ("str", True), "official": ("ref:match-official", True), "season": ("str", True),
                        "role": ("enum:official_role", True), "association": ("str", False), "place": ("str", False),
                        "matches": ("list:official_match", False), "confidence": ("enum:confidence", True),
                        "sources": ("strs", True), "notes": ("str", False)},
    "official_match": {"date": ("str", True), "competition": ("enum:official_competition", False),
                       "competitionPrinted": ("str", False), "home": ("str", False), "away": ("str", False),
                       "homePrinted": ("str", False), "awayPrinted": ("str", False), "eventId": ("str", False),
                       "printedNote": ("str", False), "matchNote": ("str", False), "flags": ("strs", False),
                       "printedRole": ("str", False), "source": ("str", False)},
    "club_link": {"id": ("str", True), "club": ("ref:club", True), "institution": ("ref:institution", False),
                  "person": ("ref:person", False), "relation": ("enum:link_relation", True), "from": ("str", True),
                  "until": ("str", False), "channels": ("enums:link_channel", True), "strength": ("int", True),
                  "endReason": ("enum:link_end_reason", False), "confidence": ("enum:confidence", True),
                  "sources": ("strs", True), "notes": ("str", False)},
    "era_event": {"id": ("str", True), "kind": ("enum:era_kind", True), "authority": ("enum:era_authority", True),
                  "announced": ("str", True), "effective": ("str", True),
                  "dateCertainty": ("enum:era_certainty", False), "scope": ("obj:era_scope", False),
                  "effects": ("list:era_effect", True), "message": ("obj:era_message", True),
                  "requires": ("strs", False), "confidence": ("enum:era_confidence", True),
                  "sources": ("strs", True), "notes": ("str", False),
                  "activation": ("enum:era_activation", False), "earliest": ("any", False),
                  "pressure": ("any", False), "coded": ("bool", False), "affordability": ("str", False),
                  "power": ("str", False), "clubOps": ("list:era_club_op", False)},
    "era_club_op": {"op": ("enum:era_club_op", True), "club": ("ref:club", True), "rescue": ("obj:era_rescue", False)},
    "era_rescue": {"letter": ("str", True), "cost": ("num", True)},
    "era_scoring": {"id": ("str", True), "from": ("str", True), "country": ("str", False),
                    "competition": ("str", False), "goals": ("num", False), "homeAdvantage": ("num", False),
                    "strengthExponent": ("num", False), "drawPull": ("num", False), "ecs": ("any", False),
                    "confidence": ("enum:data_confidence", True), "sources": ("strs", True), "note": ("str", False)},
    "era_position_row": {"id": ("str", True), "set": ("str", True), "from": ("str", True), "country": ("str", False),
                         "confidence": ("enum:data_confidence", True), "sources": ("strs", True),
                         "note": ("str", False)},
    "era_street_lamp": {"id": ("str", True), "kind": ("str", True), "from": ("any", True), "to": ("any", False),
                        "rgb": ("str", True), "brightness": ("num", True), "confidence": ("enum:data_confidence", True),
                        "sources": ("strs", True), "note": ("str", False)},
    "era_atmo_row": {"id": ("str", True), "effect": ("str", True), "from": ("any", True), "to": ("any", False),
                     "region": ("strs", True), "event": ("str", False), "share": ("any", False),
                     "rarity": ("enum:era_atmo_rarity", True), "status": ("enum:era_atmo_status", True),
                     "confidence": ("enum:data_confidence", True), "sources": ("strs", True), "note": ("str", False)},
    "exhibition_kind": {"id": ("str", True), "name": ("str", True), "from": ("any", True), "to": ("any", True),
                        "lampCount": ("int", True), "hireShillings": ("int", True), "failChance": ("num", True),
                        "ballColour": ("str", True), "colourRgb": ("str", True), "flicker": ("num", True),
                        "smoke": ("bool", True), "confidence": ("enum:data_confidence", True),
                        "sources": ("strs", True)},
    "occasion_kind": {"id": ("str", True), "name": ("str", True), "from": ("any", True), "to": ("any", True),
                      "months": ("any", True), "costShillings": ("int", True), "gateBonus": ("num", True),
                      "bandIncluded": ("bool", True), "fireworks": ("bool", True),
                      "confidence": ("enum:data_confidence", True), "sources": ("strs", True)},
    "occasion_rules": {"weekdays": ("any", True), "noticeDays": ("int", True), "perClubPerSeason": ("int", True),
                       "leagueWidePerSeason": ("int", True), "aiChance": ("num", True),
                       "confidence": ("enum:data_confidence", True), "sources": ("strs", True)},
    "exhibition_rules": {"months": ("any", True), "weekdays": ("any", True), "kickOffHour": ("int", True),
                         "kickOffMinute": ("int", True), "noticeDays": ("int", True),
                         "perClubPerSeason": ("int", True), "leaguePerSeason": ("int", True),
                         "smallGroundCapacity": ("int", True), "aiAcceptBonus": ("num", True),
                         "gateMultiplier": ("num", True), "admissionMultiplier": ("num", True),
                         "guaranteeMultiplier": ("num", True), "noveltyDecay": ("num", True),
                         "noveltySeasons": ("int", True), "rainHalvesBonus": ("bool", True),
                         "depositShare": ("num", True), "aiChance": ("num", True), "failureMix": ("any", True),
                         "failureMinuteMin": ("int", True), "failureMinuteMax": ("int", True),
                         "confidence": ("enum:data_confidence", True), "sources": ("strs", True)},
    "era_scope": {"countries": ("refs:country", False), "competitions": ("refs:competition", False)},
    "era_effect": {"param": ("str", True), "op": ("enum:era_op", True), "value": ("any", True), "adoption": ("obj:era_adoption", False)},
    "era_adoption": {"seasons": ("int", True), "from": ("num", False)},
    "era_message": {"key": ("str", True), "args": ("strs", False), "category": ("enum:era_category", False),
                    "priority": ("enum:era_priority", False), "mandatory": ("bool", False),
                    "newsOnly": ("bool", False),
                    # DC-06w2: an engine-only row (a placeholder era boundary): never an inbox message
                    "silent": ("bool", False)},
    "continent": {"id": ("str", True), "name": ("str", True)},
    "country": {"id": ("str", True), "name": ("str", True), "formalName": ("str", False),
                "continent": ("ref:continent", True), "selectableByDefault": ("bool", False),
                "southernHemisphere": ("bool", False),
                # FIX-ARG-MATCHDAY: clubs of countries in one group are within reach of a friendly (FriendlyReach)
                "friendlyReach": ("str", False),
                # DC-05 (D80): option facts as data: the national language (ForeignAnswer), groups such as
                # `home-nations` (one market, TransferGates), the colonial body and the association's id (a bar)
                "language": ("str", False), "groups": ("strs", False), "colonialOf": ("ref:country", False),
                "association": ("str", False),
                "exchangeControls": ("list:country_exchange_control", False),
                # DC-05b: the country whose professional clubs poach its men (Scotland: England, the Scotch professors)
                "poachedBy": ("ref:country", False),
                # DC-06r: the day the poachers' clubs are first pointed at its men (SCOT-PRO2 letter)
                "poachPointerFrom": ("date", False),
                "namesFrom": ("ref:country", False),  # ENG65-POOLS (D80): whose name pool its men take
                # FIX-1211a (D80, D30 placeholder): whose recruitment/rules.json rows its clubs read for a kind it has
                # no row of its own (the home nations read England's until their associations' rules are researched)
                "registrationRulesFrom": ("ref:country", False),
                # ARG-PLAY-4 (D71 Q3): the country's own money; engine pounds show as currencyPerPound of it, and
                # goldPerPound gold units make a pound sterling (the £ comparison line at the dated gold premium)
                "currencySymbol": ("str", False), "currencyCode": ("str", False),
                "currencyPerPound": ("num", False), "goldPerPound": ("num", False),
                # W65-01 (WORLD_1965 §5.4): a dated state (1965 USSR, GDR...): its first and last day, the states
                # that took its place, its names by date, and the default calendar of its AI leagues
                "from": ("date", False), "until": ("date", False), "successors": ("refs:country", False),
                "nameHistory": ("list:country_name", False), "calendar": ("enum:country_calendar", False),
                # ECO-01 (D73, ECONOMY_1965 §2.2): the dated money of the country (currencies.json ids); the
                # currencyPerPound fields above stay read for old data until ECO-04/05 move the engine
                "currencies": ("list:country_currency", False),
                # W65-03 (D73, WORLD_1965 §4.2): dated spells in FIFA and the confederations (authorities.json ids)
                "memberships": ("list:country_membership", False),
                # W65-02: where a historical state's dates come from
                "confidence": ("enum:confidence", False), "sources": ("strs", False), "notes": ("str", False)},
    # W65-01: one dated name of a country (in force from `from`, to `until` inclusive, else to the next entry)
    "country_name": {"from": ("date", True), "until": ("date", False), "name": ("str", True)},
    # W65-03: one spell of the country's association in a governing body (from..until inclusive; no until = still in)
    # DC-05 (D80): a dated exchange control on money leaving the country (CrossBorderFees); until inclusive
    "country_exchange_control": {"from": ("date", True), "until": ("date", False), "days": ("int", True),
                                 "body": ("str", True), "confidence": ("enum:confidence", False),
                                 "sources": ("strs", False), "notes": ("str", False)},
    "country_membership": {"body": ("str", True), "from": ("date", True), "until": ("date", False),
                           "confidence": ("enum:confidence", False), "sources": ("strs", True), "notes": ("str", False)},
    "country_currency": {"currency": ("ref:currency", True), "from": ("date", False), "until": ("date", False),
                         "notes": ("str", False)},
    "profession": {"id": ("str", True), "name": ("str", True), "playerSelectable": ("bool", True)},
    "occupation": {"id": ("str", True), "name": ("str", True),
                   "category": ("enum:occupation_category", True), "bonuses": ("attrs", True), "notes": ("str", False)},
    "names": {"country": ("ref:country", True), "firstNames": ("strs", True), "lastNames": ("strs", True)},
    # RG-1a (D75, REGENS.md §6.1): names/<country>.json, built by tools/data/build_name_pools.py; first/last name counts
    # per birth decade (`origin` packs | staging | packs+staging) and the sourced full names a generator must re-draw
    "name_pool": {"country": ("ref:country", True), "generatedBy": ("str", True), "barRule": ("str", True),
                  "decades": ("list:name_decade", True), "barred": ("strs", True), "notes": ("str", False),
                  # SUCC-12 (D83 Q-1): women's first names per birth decade 1850s-1960s, a source on each row
                  "female": ("list:female_decade", False),
                  # JUJ-07: surnames of famous real coaches a generated trainer never carries
                  "barredSurnames": ("strs", False)},
    "female_decade": {"decade": ("int", True), "source": ("str", True), "confidence": ("enum:confidence", True),
                      "notes": ("str", False), "firstNames": ("weights", True)},
    "name_decade": {"decade": ("int", True), "origin": ("enum:name_origin", True), "people": ("int", True),
                    "firstNames": ("weights", True), "lastNames": ("weights", True)},
    "competition": {"id": ("str", True), "name": ("str", True), "longName": ("str", False),
                    "type": ("enum:competition_type", True), "sources": ("strs", True), "notes": ("str", False),
                    # G-08: the bottom clubs seek re-election at the annual meeting (seasons starting in From..Until)
                    "reElectionPlaces": ("int", False), "reElectionFrom": ("int", False),
                    "reElectionUntil": ("int", False), "annualMeetingAfterDays": ("int", False),
                    "annualMeetingConfidence": ("enum:confidence", False),
                    # GD-PACK2: the level of the competition in the pyramid (1 = top); wins over the rule file
                    "level": ("int", False),
                    # SCO-CUP2: a cup not played in the seasons starting suspendedFrom..suspendedUntil (a war), sourced
                    "suspendedFrom": ("int", False), "suspendedUntil": ("int", False),
                    "suspendedSources": ("strs", False),
                    # C2-18a: the first season (start year) the cup engine opens an edition; pyramidStage: never
                    "openFrom": ("int", False), "pyramidStage": ("bool", False),
                    # MC-01 (D58): the country and the authority (authorities.json id) that run it
                    "country": ("ref:country", False), "authority": ("str", False),
                    # SCO-1890 (D58): a league founded during the game: its day, and the clubs that enter the world then
                    "founded": ("datetime", False), "founders": ("refs?:club", False),
                    # FOUND-DIV3: the competition a founded league takes over on its day (Third South of 1921)
                    "replaces": ("ref:competition", False),
                    # ER65-01 (D73 Q4): the scope family: an era event scoped to it reaches this competition
                    "family": ("ref:competition", False),
                    # PACK-89: the country's clubs that enter the world on the founding day outside the league
                    "leaguelessClubs": ("refs?:club", False),
                    # C2-01 (D73 Q2, COMPETITIONS_V2 §2.2-2.4): dated format, table and stage blocks; nothing reads
                    # them yet (C2-06/C2-10/C2-11 will)
                    "format": ("list:competition_format", False), "table": ("list:table_block", False),
                    "stages": ("list:stage_block", False),
                    # C2-10/C2-11: dated cup tie rules, read by TieRules (a block may name its rounds)
                    "ties": ("list:tie_block", False),
                    # C2-11: dated cup structure (stages' draws, exemptRound, optIn), read by CupStructure
                    "structure": ("list:cup_structure", False),
                    # C2-16: dated simulation depth (full, quick, digest), read by LeagueDepth
                    "depth": ("list:depth_block", False),
                    # ARG67-19: an edition that was never finished (the 1970 Copa Argentina): season start year, the stage
                    # after which it stopped, a dated note
                    "abandoned": ("list:cup_abandoned", False),
                    # ARG67-23: a league's dated mini-tournament (the Torneo de los 4), read by MiniTournament
                    "miniTournaments": ("list:mini_tournament", False)},
    "cup_abandoned": {"season": ("int", True), "after": ("str", True), "note": ("str", True),
                      "sources": ("strs", True), "confidence": ("enum:confidence", False)},
    "authority": {"id": ("str", True), "name": ("str", True), "shortName": ("str", False),
                  "country": ("ref:country", True), "parent": ("str", False), "level": ("int", False),
                  "founded": ("datetime", True), "sources": ("strs", True),
                  # PROMO-BODIES: end date, the dates the parent held it, confidence and notes
                  "dissolved": ("datetime", False), "parentFrom": ("datetime", False),
                  "parentUntil": ("datetime", False), "confidence": ("enum:confidence", False),
                  "notes": ("str", False),
                  # ARG-PLAY-3 (D71 Q4): the body allows no professionals (wages, fees, retain) before this day
                  "amateurUntil": ("datetime", False),
                  # FIX-ARG-BODIES-PTS: the leagues the body ran (words)
                  "ran": ("strs", False),
                  # SCOT-PLAY-1: the amateur rule holds only in a career whose start season plays the body's country
                  "amateurStartOnly": ("bool", False),
                  # ARG67-03 (ARGENTINA_1967 2.1): the kind of body (`regional` = a provincial league's) and the names
                  # it bore by date (the Federacion Tucumana before the Liga Tucumana)
                  "kind": ("enum:authority_kind", False), "nameHistory": ("list:country_name", False)},
    "club": {"id": ("str", True), "name": ("str", True), "fullName": ("str", False),
             "founded": ("int", False), "country": ("ref:country", True), "sources": ("strs", True),
             # CLUB-ARRIVALS: the founding day when sourced (a running career takes the club in that day)
             "foundedOn": ("date", False),
             "notes": ("str", False),
             # ARG-PLAY-8b: the country whose name pool draws this club's generated men, when a community other than
             # the country's founded it (British clubs in Argentina); the club's `notes` say who
             "namePool": ("ref:country", False),
             # H-05: identity facts (the prose is in text/<lang>/history.json)
             "origin": ("enum:club_origin", False), "nicknames": ("list:nickname", False),
             "rivals": ("refs:club", False), "rivalryNames": ("list:rivalry_name", False), "nameHistory": ("list:club_name", False),
             # amateur touring / old-boys / university side whose men also hold a League or Alliance place (squad rule 9)
             "amateurDual": ("bool", False),
             # PLACE-01 (D61 F7): the town the club belongs to (places.json id), optional
             "place": ("ref:place", False),
             # FIX-ASMR-03 (D89): the province (a slug of mods/states/<country>.txt, e.g. cordoba), read by the bloc "regions"
             "province": ("str", False),
             # W65-10 (WORLD_1965 §5.2): an L1 AI-only club (squad generated by the game, saved once made) and the
             # sourced star players its generated squad is built around (people.json ids; only on an aiOnly club)
             "aiOnly": ("bool", False), "stars": ("refs:person", False),
             # W65-15 (WORLD_1965 Q2): the states the club played for by date, when its successors are ambiguous
             "stateHistory": ("list:club_state", False),
             # FILLER-FLAG: a generated club the sources do not name (a builder made it; placeholder, D30)
             "generated": ("bool", False)},
    "club_state": {"from": ("date", False), "until": ("date", False), "country": ("ref:country", True)},
    # PLACE-01 (D61 F7): a town or city; the population is a list by year (DATA_MODEL.md "Places")
    "place": {"id": ("str", True), "name": ("str", True), "kind": ("enum:place_kind", True), "area": ("ref:area", False),
              "country": ("ref:country", True), "aliases": ("strs", False), "population": ("list:place_population", False),
              "lat": ("num", False), "lon": ("num", False), "confidence": ("enum:data_confidence", True),
              "sources": ("strs", False), "notes": ("str", False)},
    "place_population": {"year": ("int", True), "population": ("int", True), "confidence": ("enum:data_confidence", True),
                         "sources": ("strs", False), "notes": ("str", False)},
    # period: true = sourced as used at the time (the game shows only these in-season), false = a later name
    "nickname": {"name": ("str", True), "from": ("int", False), "to": ("int", False), "period": ("bool", False),
                 "sources": ("strs", True)},
    # ARGD-05: the name a rivalry is known by ("Superclasico"), per rival club listed in `rivals`
    "rivalry_name": {"club": ("ref:club", True), "name": ("str", True)},
    "club_name": {"name": ("str", True), "from": ("int", True), "to": ("int", False), "rename": ("bool", False), "sources": ("strs", True)},
    # text/<lang>/history.json: prose keyed by data id, per kind (the structured facts stay in the records)
    "history_club": {"hook": ("str", True), "history": ("strs", True), "seasons": ("seasontexts", False),
                     "historyFrom": ("strs", False), "hookFrom": ("date", False), "sources": ("strs", True)},
    "history_person": {"bio": ("str", True), "sources": ("strs", True)},
    "ground": {"id": ("str", True), "name": ("str", True), "opened": ("int", False),
               "capacity": ("int", False), "value": ("num", False), "description": ("str", False),
               "landValue": ("num", False), "ownedByClub": ("bool", False), "annualRent": ("num", False),
               "sources": ("strs", True), "notes": ("str", False),
               # HON-a (D82 Q-7): the figures that are game estimates (capacity, value, landValue, annualRent)
               "estimates": ("strs", False),
               # GRD-01 (D61 F4): a ground through time (DATA_MODEL.md "Grounds through time"); all optional
               "capacityHistory": ("list:ground_capacity", False), "works": ("list:ground_work", False),
               "recordGate": ("obj:ground_record", False), "closed": ("obj:ground_closed", False),
               # FU-FLOODLIT: the day the floodlights were switched on
               "floodlights": ("obj:ground_floodlights", False),
               # ENGREV-13/21: who owned the ground and what it cost, by season
               "tenureHistory": ("list:ground_tenure", False)},
    "ground_tenure": {"from": ("int", True), "owned": ("bool", False), "annualRent": ("num", False),
                      "value": ("num", False), "landValue": ("num", False),
                      "confidence": ("enum:data_confidence", True), "sources": ("strs", False), "notes": ("str", False)},
    "ground_capacity": {"from": ("int", True), "capacity": ("int", True), "confidence": ("enum:data_confidence", True),
                        "sources": ("strs", False), "notes": ("str", False)},
    "ground_work": {"date": ("date", True), "kind": ("str", False), "name": ("str", False), "places": ("int", False),
                    "confidence": ("enum:data_confidence", True), "sources": ("strs", False), "notes": ("str", False)},
    "ground_record": {"date": ("date", True), "attendance": ("int", True), "confidence": ("enum:data_confidence", True),
                      "sources": ("strs", False), "notes": ("str", False)},
    "ground_floodlights": {"date": ("date", True), "confidence": ("enum:data_confidence", True),
                           "sources": ("strs", False), "notes": ("str", False)},
    "ground_closed": {"date": ("date", True), "successor": ("ref:ground", False),
                      "confidence": ("enum:data_confidence", True), "sources": ("strs", False),
                      "notes": ("str", False)},
    "person": {"id": ("str", True), "firstName": ("str", True), "lastName": ("str", True), "born": ("date", True),
               "country": ("ref:country", True), "confidence": ("enum:confidence", True), "sources": ("strs", True),
               "notes": ("str", False),
               # H-05: nicknames (same shape as a club's) and the display name where it differs
               "nicknames": ("list:nickname", False), "knownAs": ("str", False),
               # R-11a: his birth area, only when a source says so (else drawn from the area weights)
               "birthArea": ("ref:area", False),
               # PREP-FILL (Q-1 A): a generated filler man (tools/data/fill_squad.py); always `placeholder`
               "generated": ("bool", False)},
    "season": {"id": ("str", True), "name": ("str", True), "description": ("str", False),
               "start": ("datetime", True), "sources": ("strs", True), "countries": ("refs:country", True),
               "editions": ("list:edition", True), "calendar": ("obj:calendar", False),
               "countryCalendars": ("list:calendar", False),
               # DC-04b: a calendar-year start that ticks the other countries reads their companion seasons (was year >= 1946)
               "companions": ("bool", False),
               # W65-11 (WORLD_1965 Q8): the world pack decides each country's tier (country id -> T1..T4)
               "countryTiers": ("countrytiers", False),
               # START-89b: men free on the start day (released at the retained lists)
               "freeAgents": ("refs:person", False),
               # GATE-SCOPE2: a season shipped as history only (no start, no play); data only, the game ignores it
               "historyOnly": ("bool", False),
               # SCOT-PLAY-1: the only countries a career may start in on this start season (none = any selected)
               "startCountries": ("refs:country", False),
               # POL-14: where a new career starts by default: "opening" = the first League day (else the start day)
               "startAt": ("str", False)},
    "edition": {"id": ("str", True), "competition": ("ref:competition", True),
                "name": ("str", True), "participants": ("refs:club", True), "sources": ("strs", True),
                "notes": ("str", False), "neutralVenues": ("obj:neutral_venues", False),
                # FIX-TUC65: true = the listed clubs are a sourced sample, not the league's full list: the edition
                # stays history/names only even when every listed club is in the world
                "namesOnly": ("bool", False),
                # VAL-03 (SEASON_PACKS §2): a cup edition's entry rule (a rule; `participants` stays start state/reference)
                "format": ("obj:cup_format", False),
                # RS-01: a division played in regional sections (each its own round robin and table; the clubs of
                # every section are participants) and how the division's outcome is decided between them
                "sections": ("list:league_section", False), "sectionOutcome": ("obj:section_outcome", False)},
    "league_section": {"id": ("str", True), "name": ("str", True), "clubs": ("refs:club", True),
                       "notes": ("str", False)},
    "section_outcome": {"champion": ("enum:section_champion", True), "confidence": ("enum:data_confidence", True),
                        "sources": ("strs", False), "notes": ("str", False)},
    "cup_format": {"qualifyingRounds": ("int", True), "properClubs": ("int", True), "exempt": ("obj:cup_exempt", True),
                   "sources": ("strs", False), "notes": ("str", False),
                   # FA-QUAL65: the start season's qualifying-round days (ISO dates, one per round) and the round each
                   # listed club enters at (start state, like participants; the rest enter by the cup's structure)
                   "qualifyingDays": ("strs", False), "qualifyingEntry": ("list:cup_entry_round", False)},
    "cup_entry_round": {"round": ("str", True), "clubs": ("refs:club", True), "confidence": ("enum:data_confidence", True),
                        "notes": ("str", False)},
    "cup_exempt": {"rule": ("enum:cup_exempt_rule", True), "round": ("str", True), "plusLeague": ("bool", False),
                   "count": ("int", True), "confidence": ("enum:data_confidence", True), "notes": ("str", False)},
    # VAL-03: a season's real AGM outcomes and dates (`seasons/<season>/history.json`): REFERENCE ONLY (D17), a running
    # career never reads it (ReferenceDataGuardTest); the history screens may
    "season_history": {"id": ("str", True), "kind": ("enum:season_history_kind", True), "date": ("date", False),
                       "clubs": ("refs:club", False), "summary": ("str", True),
                       "confidence": ("enum:data_confidence", True), "sources": ("strs", True), "notes": ("str", False),
                       # SJ-89: kind `adjustment` = a real points change that reproduces the published table
                       # (Sunderland -2, 1890-91): one club in `clubs`, the `edition` it applies to, signed `points`
                       "edition": ("str", False), "points": ("int", False),
                       # FIX-SCO65-A: the competition a table/final/honour of a season before the start belongs to
                       "competition": ("ref:competition", False)},
    # VAL-03: a sourced move of a man between two clubs inside one season (the one way he may be in two squads)
    "squad_move": {"person": ("ref:person", True), "from": ("ref:club", True), "to": ("ref:club", True),
                   "date": ("date", False), "source": ("str", True)},
    # P2-14 (D30 A9): the season's calendar rules; a later season without one keeps the latest earlier one's rules.
    # A date rule is a month-day and a weekday: the first such weekday on or after it, or the last on or before it;
    # months from July on fall in the season's first year, January to June in the next.
    "calendar": {"league": ("obj:calendar_league", False), "cups": ("list:calendar_cup", False),
                 "notes": ("str", False), "country": ("ref:country", False), "inverted": ("bool", False),
                 "seasonTurns": ("monthday", False), "rollover": ("monthday", False),
                 # ARG67-04: a `countryCalendars` entry of a regional body (an authority id): its divisions' calendar
                 "body": ("str", False)},
    "calendar_league": {"opens": ("obj:day_rule", True), "closes": ("obj:day_rule", True),
                        "midweek": ("enum:weekday", False), "matchDay": ("enum:weekday", False), "noMatchOn": ("monthdays", False), "extraDays": ("monthdays", False), "breakFrom": ("monthday", False), "breakTo": ("monthday", False), "founding": ("monthday", False),
                        "sources": ("strs", True), "notes": ("str", False)},
    "calendar_cup": {"competition": ("ref:competition", True), "opens": ("obj:day_rule", True),
                     "firstDraw": ("obj:day_rule", True), "laterDraws": ("enum:later_draws", True),
                     "drawDaysAfterRound": ("int", False), "final": ("obj:day_rule", True),
                     "properFrom": ("monthday", True), "daysBetweenRounds": ("int", True),
                     "earlyRoundsOn": ("enum:weekday", False), "maxEarlyRounds": ("int", False), "roundDays": ("monthdays", False), "groupDays": ("monthdays", False), "legPairs": ("monthdays", False), "tieDays": ("monthdays", False), "roundDaysSource": ("str", False), "roundDaysConfidence": ("enum:confidence", False),
                     "sources": ("strs", True), "notes": ("str", False)},
    "day_rule": {"onOrAfter": ("monthday", False), "onOrBefore": ("monthday", False), "weekday": ("enum:weekday", True),
                 "confidence": ("enum:confidence", True), "source": ("str", False), "notes": ("str", False)},
    # the cup ties of this season played on a neutral ground (P2-14): candidate grounds per round, the gate rule
    "neutral_venues": {"rounds": ("list:neutral_round", True), "gate": ("enum:neutral_gate", True),
                       "gateConfidence": ("enum:confidence", True), "sources": ("strs", True),
                       "notes": ("str", False)},
    "neutral_round": {"round": ("enum:cup_round", True), "grounds": ("refs:ground", True),
                      "confidence": ("enum:confidence", True), "notes": ("str", False)},
    "squad": {"club": ("ref:club", True), "ground": ("ref:ground", False), "balance": ("num", False),
              # ARG65-04: the money of `balance`/`wageBill` (default gbp), the director tecnico, the comision president
              "currency": ("ref:currency", False), "manager": ("ref:person", False), "president": ("ref:person", False),
              "managerPost": ("str", False),  # CLUB-NOMGR: "secretary" = a secretary-run club, no manager
              "managerPostUntil": ("str", False),  # CLUB-NOMGR-b: ISO day the board appoints a manager (ends the secretary run)
              "wageBill": ("num", False), "wageBillFit": ("str", False), "subscriptions": ("num", False), "leagueCrowdAverage": ("int", False), "foreignGuarantee": ("num", False), "socios": ("int", False),
              "players": ("refs:person", True), "notes": ("str", False),
              # VAL-03: sourced moves of men between squads of this season (the exception to "one squad per man")
              "moves": ("list:squad_move", False),
              # PREP-DEDUPE2: this club is an amateur touring/old-boys/university side whose men also hold a League or
              # Alliance place (set on the club record where it is staged, here where the club is still core-only)
              "amateurDual": ("bool", False),
              # E-01, keyed by a person id of `players`: this season's position, and a sourced dribbling value
              "positions": ("map:squad_position", False), "dribbling": ("map:squad_dribbling", False),
              # H-05: the club's fans' tier (0-5) of a player at the start of the season; missing = derived default
              "fanTiers": ("tiers:person", False),
              # RAT-01: a sourced rating tier (1-5) and role notes per man; no entry = the generated attributes
              "ratings": ("map:squad_rating", False),
              # FUT-03 IQ-03: a sourced football sense value; no entry = derived from the mental attributes
              "footballIq": ("map:squad_footballIq", False),
              # START65-15 (RG-2): sourced caps and honours of a man who has no rating entry (reputation only)
              "fame": ("map:squad_fame", False)},
    # RAT-E4 (D62): a hand `tier` or a continuous `R` (0-1, RATINGS_FROM_EVIDENCE.md) with its `confidence` (0-1)
    "squad_rating": {"tier": ("int", False), "R": ("num", False), "confidence": ("num", False),
                     "roles": ("enums:rating_role", True), "source": ("str", True),
                     "evidence": ("obj:squad_evidence", False)},
    # RAT-E8: the counted facts behind an R (the page's "why" line)
    "squad_evidence": {"leagueApps": ("int", False), "leagueGoals": ("int", False), "cupApps": ("int", False),
                       "caps": ("int", False), "captain": ("bool", False), "honours": ("strs", False)},
    "squad_fame": {"caps": ("int", False), "honours": ("strs", False), "source": ("str", True)},
    "squad_position": {"position": ("enum:position", True), "source": ("enum:position_source", True)},
    "squad_dribbling": {"value": ("int", True), "source": ("str", True)},
    "squad_footballIq": {"value": ("int", True), "source": ("str", True), "confidence": ("enum:confidence", True),
                         "notes": ("str", False)},
    "nationality_modifier": {"country": ("ref:country", True), "modifiers": ("attrs", True), "notes": ("str", False),
                             "footballingStrength": ("num", False)},
    "region": {"id": ("str", True), "name": ("str", True), "country": ("ref:country", True),
               "modifiers": ("attrs", True), "places": ("strs", False), "notes": ("str", False)},
    # one real match of a season (E-00b): reference data only (D17), never used to schedule or decide a match
    "result": {"edition": ("ref:edition", True), "round": ("str", False), "date": ("date", False),
               "home": ("ref:club", True), "away": ("ref:club", True), "homeGoals": ("int", False),
               "awayGoals": ("int", False), "walkover": ("ref:club", False), "attendance": ("int", False),
               "venue": ("str", False), "source": ("str", True), "notes": ("str", False)},
    # G-04: one-season engagements of a season, per club standing; money in shillings a week (docs/DATA_MODEL.md)
    "contract_band": {"standing": ("enum:club_standing", True), "country": ("str", False), "clubs": ("refs:club", False),
                      "professionalShare": ("num", True), "seasonWageMin": ("num", True),
                      "seasonWageMax": ("numornone", True), "summerWageMin": ("num", True),
                      "summerWageMax": ("numornone", True),
                      "summerPayShare": ("num", True), "amateurExpenses": ("num", True),
                      "minimumSquad": ("int", True), "squadSize": ("int", True),
                      "confidence": ("enum:confidence", True), "sources": ("strs", True), "notes": ("str", False)},
    # G-12a: a club standing's money outside its players' wages (seasons/<id>/economy.json): starting balance and
    # subscriptions in pounds, admission in pence, shares 0-1 (docs/DATA_MODEL.md)
    "economy": {"standing": ("enum:club_standing", True), "country": ("str", False), "startingBalance": ("num", True),
                "leagueAdmissionPence": ("num", True), "cupAdmissionPence": ("num", True),
                "friendlyAdmissionPence": ("num", True), "friendlyCrowd": ("num", True),
                "friendlyCrowdMax": ("int", True),
                "subscriptions": ("num", True), "overheads": ("num", True), "friendlyChance": ("num", True), "idleFriendlyChance": ("num", False),
                "friendlyGuarantee": ("num", False), "domesticGuaranteeShare": ("num", False), "friendlyGateShare": ("num", False),
                "admissionSteps": ("nums", False),
                # CAL-GATE65b: the League crowd curve on a club's own members' money (LeagueGate.membersShare)
                "leagueCrowdScale": ("num", False), "leagueCrowdPull": ("num", False), "leagueCrowdLevels": ("nums", False),
                # CAL-GATE88-B: the clubs' own League crowds carried into a season without a curve (CarriedCrowd)
                "leagueCrowdCarry": ("bool", False),
                # ENG65M-03: the committee's wage share of a season's receipts (StartingTerms.meansOf)
                "wageShare": ("num", False),
                "confidence": ("enum:confidence", True), "sources": ("strs", True), "notes": ("str", False)},
    # R-02 (docs/design/RECRUITMENT_AND_TRIALS.md §6): registration rules by date, wages, origin backstories and
    # clubs. Money in pence (240 to the pound).
    # FIX-1211a (D80): every rule names the country whose clubs it binds (a country with none of its own reads its
    # countries.json `registrationRulesFrom` country's, kind by kind; with neither it has no such rule)
    "rule": {"id": ("str", True), "rule": ("enum:rule_kind", True), "country": ("ref:country", True),
             "from": ("date", True), "until": ("date", False),
             "body": ("enum:rule_body", True), "appliesTo": ("enum:applies_to", True), "days": ("int", False),
             "miles": ("int", False), "years": ("int", False), "pence": ("int", False),
             "confidence": ("enum:data_confidence", True), "sources": ("strs", True), "notes": ("str", False)},
    "wage": {"id": ("str", True), "type": ("enum:wage_type", True), "from": ("date", True), "until": ("date", False),
             "standing": ("enum:standing", True), "club": ("ref:club", False), "person": ("ref:person", False),
             "weeklyPence": ("int", False), "summerWeeklyPence": ("int", False), "minWeeklyPence": ("int", False),
             "maxWeeklyPence": ("int", False),
             # ECO-11: a country's own bands in its money (minWeekly/maxWeekly) and a country's cap (maxMonthly)
             "country": ("ref:country", False), "currency": ("ref:currency", False), "minWeekly": ("num", False),
             "maxWeekly": ("num", False), "maxMonthly": ("num", False),
             "confidence": ("enum:data_confidence", True),
             "sources": ("strs", True), "notes": ("str", False)},
    "origin": {"id": ("str", True), "name": ("str", True), "occupations": ("refs:occupation", True),
               "sourceKinds": ("enums:source_kind", True), "nudges": ("attrs", True), "literacyShift": ("int", True),
               "confidence": ("enum:data_confidence", True), "sources": ("strs", True), "notes": ("str", False)},
    "origin_club": {"id": ("str", True), "name": ("str", True), "kind": ("enum:origin_club_kind", True),
                    "place": ("str", True), "country": ("ref:country", True), "area": ("ref:area", False),
                    "founded": ("int", False), "club": ("ref:club", False), "origins": ("refs:origin", False),
                    "confidence": ("enum:confidence", True), "sources": ("strs", True), "notes": ("str", False)},
    # R-11a (design §10): languages, rate areas (weight = share of the country's people) and rate rows
    "language": {"id": ("str", True), "name": ("str", True), "countries": ("refs:country", True),
                 "sources": ("strs", True), "notes": ("str", False)},
    "area": {"id": ("str", True), "name": ("str", True), "country": ("ref:country", True), "weight": ("num", True),
             "places": ("strs", False), "confidence": ("enum:data_confidence", True), "sources": ("strs", True),
             "notes": ("str", False)},
    # DELEG-01: one record per delegable inbox category/messageType (who may answer it, the AI default)
    "delegation_rule": {"id": ("str", True), "scope": ("str", True), "key": ("str", True),
                        "eligible": ("strs", True), "default": ("str", True), "delegable": ("bool", True),
                        "weights": ("obj:delegation_weights", False),
                        "confidence": ("enum:data_confidence", True), "sources": ("strs", True),
                        "notes": ("str", False)},
    # GP-16: the one-time help line of a letter kind (`letter` = the message type, `text` = a bundle key)
    "letter_help": {"id": ("str", True), "letter": ("str", False), "kindPrefix": ("str", False),
                    "kindSuffix": ("str", False), "text": ("str", True),
                    "confidence": ("enum:data_confidence", True), "sources": ("strs", True), "notes": ("str", False)},
    # DEL-01a: a delegation scorer's placeholder weights (discipline; supporters' petition)
    "delegation_weights": {"absence": ("num", False), "lateTrain": ("num", False), "drink": ("num", False),
                           "repeat": ("num", False), "faPending": ("num", False), "worthScale": ("num", False),
                           "ownMinutes": ("num", False), "gapDays": ("num", False), "replyDays": ("num", False),
                           "hearGain": ("num", False), "promiseGain": ("num", False), "standGain": ("num", False),
                           "lapseLoss": ("num", False), "strengthScale": ("num", False),
                           # DEL-01b: a man's unrest; trainer applicants
                           "mendIdeal": ("num", False), "refuseIdeal": ("num", False), "listIdeal": ("num", False),
                           "releaseIdeal": ("num", False), "homeRefusePenalty": ("num", False),
                           "interviewMinutes": ("num", False), "perShilling": ("num", False),
                           "declineBelow": ("num", False)},
    "language_rate": {"area": ("ref:area", False), "countries": ("refs:country", False), "bornFrom": ("int", True),
                      "bornUntil": ("int", True), "speaks": ("shares:language", False),
                      "only": ("shares:language", False), "signsMen": ("num", False), "signsWomen": ("num", False),
                      "parentsBorn": ("shares:country", False), "readWriteIfSigns": ("nums", False),
                      "confidence": ("enum:data_confidence", True), "sources": ("strs", True),
                      "notes": ("str", False)},
    # G-02 (D19-3): one record per injury kind: chance per man per match, days out after it, in-match effect
    "injury": {"id": ("str", True), "kind": ("enum:injury_kind", True), "chancePerMatch": ("num", True),
               "minDays": ("int", True), "maxDays": ("int", True), "returnChance": ("num", False),
               "strengthWhileHurt": ("num", False), "confidence": ("enum:data_confidence", True),
               "sources": ("strs", True), "notes": ("str", False)},
    # G-10: one record per fan-meter rule (points per event, or the meter's band / hysteresis / damping / jitter)
    "fan_rule": {"id": ("str", True), "rule": ("enum:fan_rule_kind", True), "value": ("num", True),
                 "confidence": ("enum:data_confidence", True), "sources": ("strs", True), "notes": ("str", False)},
    # R-03 (RECRUITMENT_AND_TRIALS.md 3.2): a candidate pool region; `foreignBorn` = share of its men born in that
    # country (D28 Q13), `upbringing` = the football culture he learned the game in (Q14), `people` = real men first (Q2);
    # ARG-POOL: `community` = the country a man born here takes his names and home language from (a British community
    # abroad), `careerCountries` = the region is built only in careers that include one of them (absent: every career);
    # FIX-ARG65-POOLS: `from`/`until` = the seasons (start years) the region is built in (absent: always);
    # ENG65-POOLS: `communities` = share of the men born here who take that country's names (a family from there)
    "pool_region": {"id": ("str", True), "name": ("str", True), "country": ("ref:country", True),
                    "area": ("ref:area", False), "places": ("strs", True), "clubs": ("refs:club", True),
                    "size": ("int", True), "monthly": ("int", True), "sourceKinds": ("enums:source_kind", True),
                    "originClubs": ("refs:origin-club", False), "localClubs": ("strs", True),
                    "foreignBorn": ("shares:country", False), "upbringing": ("obj:upbringing", True),
                    "people": ("list:pool_person", False), "community": ("ref:country", False),
                    "careerCountries": ("refs:country", False), "from": ("int", False), "until": ("int", False),
                    "communities": ("shares:country", False), "confidence": ("enum:data_confidence", True), "sources": ("strs", True), "notes": ("str", False)},
    # R-05 (RECRUITMENT_AND_TRIALS.md 3.3): a paper the secretary may advertise in (cost in pence, expected replies,
    # replies arriving replyMinDays..replyMaxDays later) and an agent who sells names (fee per man, men a letter, how
    # many attribute points he talks them up)
    "newspaper": {"id": ("str", True), "name": ("str", True), "place": ("str", True),
                  "region": ("ref:pool-region", True), "founded": ("int", True), "costPence": ("int", True),
                  "replies": ("num", True), "replyMinDays": ("int", True), "replyMaxDays": ("int", True),
                  "confidence": ("enum:data_confidence", True), "sources": ("strs", True), "notes": ("str", False)},
    # NP-04: a regional paper: the pool regions it covers (none = the fallback), its voice (tone, house phrases, the
    # clubs it favours and needles, how much gossip it prints) and its look (palette, rule, masthead, columns)
    "press_paper": {"id": ("str", True), "name": ("str", True), "tagline": ("str", True),
                    "regions": ("refs?:pool-region", True), "tone": ("enum:paper_tone", True),  # ARGD-06: a season pack may define them (soft)
                    "palette": ("enum:paper_palette", True), "rule": ("enum:paper_rule", True),
                    "mastheadScale": ("enum:paper_masthead_scale", True), "mastheadAlign": ("enum:paper_align", True),
                    "columns": ("int", True), "headings": ("enum:paper_headings", True),
                    "favours": ("refs:club", True), "needles": ("refs:club", True), "rumourAppetite": ("int", True),
                    "phrasesWin": ("strs", True), "phrasesDraw": ("strs", True), "phrasesLoss": ("strs", True),
                    "phrasesNeedleWin": ("strs", True), "phrasesNeedleLoss": ("strs", True),
                    "founded": ("int", False), "closed": ("int", False), "country": ("ref:country", False),
                    "from": ("int", False), "until": ("int", False), "provinces": ("strs", False),
                    "confidence": ("enum:data_confidence", True), "sources": ("strs", True), "notes": ("str", False)},
    "agent": {"id": ("str", True), "name": ("str", True), "place": ("str", True), "region": ("ref:pool-region", True),
              "feePence": ("int", True), "names": ("int", True), "inflate": ("int", True),
              "from": ("int", False), "until": ("int", False), "clubCountries": ("refs:country", False),
              "confidence": ("enum:data_confidence", True), "sources": ("strs", True), "notes": ("str", False)},
    # G-09: a training session, an intensity, an era's default week, a special week away, a scalar rule
    "training_activity": {"id": ("str", True), "group": ("enum:training_group", True), "attributes": ("strs", True),
                          "condition": ("num", True), "injury": ("num", True),
                          "confidence": ("enum:data_confidence", True), "sources": ("strs", True),
                          "notes": ("str", False)},
    "training_intensity": {"id": ("str", True), "trainedShare": ("num", True), "up": ("num", True),
                           "down": ("num", True), "condition": ("num", True), "injury": ("num", True),
                           "drain": ("num", False),
                           "confidence": ("enum:data_confidence", True), "sources": ("strs", True),
                           "notes": ("str", False)},
    "training_plan": {"id": ("str", True), "from": ("int", True), "until": ("int", False),
                      "monday": ("ref:training-activity", True), "tuesday": ("ref:training-activity", True),
                      "wednesday": ("ref:training-activity", True), "thursday": ("ref:training-activity", True),
                      "friday": ("ref:training-activity", True), "saturday": ("ref:training-activity", True),
                      "intensity": ("ref:training-intensity", True),
                      "cupWeek": ("bool", True), "confidence": ("enum:data_confidence", True),
                      "sources": ("strs", True), "notes": ("str", False)},
    "training_week": {"id": ("str", True), "example": ("str", True), "days": ("int", True),
                      "activities": ("refs:training-activity", True), "intensity": ("ref:training-intensity", True),
                      "costPence": ("int", True), "condition": ("num", True), "injury": ("num", True),
                      "confidence": ("enum:data_confidence", True), "sources": ("strs", True),
                      "notes": ("str", False)},
    "training_template": {"id": ("str", True), "monday": ("ref:training-activity", True),
                          "tuesday": ("ref:training-activity", True), "wednesday": ("ref:training-activity", True),
                          "thursday": ("ref:training-activity", True), "friday": ("ref:training-activity", True),
                          "saturday": ("ref:training-activity", True), "intensity": ("ref:training-intensity", True),
                          "aiFromMonth": ("int", False), "aiUntilMonth": ("int", False),
                          "confidence": ("enum:data_confidence", True), "sources": ("strs", True),
                          "notes": ("str", False)},
    "committee_rule": {"id": ("str", True), "value": ("num", True), "confidence": ("enum:data_confidence", True),
                       "sources": ("strs", True), "notes": ("str", False)},
    "spirits_rule": {"id": ("str", True), "value": ("num", True), "confidence": ("enum:data_confidence", True),
                     "sources": ("strs", True), "notes": ("str", False)},
    "discipline_rule": {"id": ("str", True), "value": ("num", True), "confidence": ("enum:data_confidence", True),
                        "sources": ("strs", True), "notes": ("str", False)},
    # ARGD-11 (D87): a country's disciplinary body and its printed sanction formulae
    "discipline_body": {"id": ("str", True), "country": ("ref:country", True), "name": ("str", True),
                        "from": ("int", True), "until": ("int", True),
                        "confidence": ("enum:data_confidence", True), "sources": ("strs", True),
                        "formulae": ("list:discipline_formula", True), "notes": ("str", False)},
    "discipline_formula": {"kind": ("str", True), "text": ("str", True), "source": ("str", False)},
    # CAL-01e: club running-cost figures (ExpenseCalculator via FinanceRules)
    # ECO-08 (D73, ECONOMY_1965 §4.1): a money figure's year and money (absent = 1888 pounds); ratios carry neither
    "finance_rule": {"id": ("str", True), "value": ("num", True), "baseYear": ("int", False),
                     "currency": ("ref:currency", False), "confidence": ("enum:data_confidence", True),
                     "sources": ("strs", True), "notes": ("str", False)},
    # FIN-OD: Bank Rate in per cent from a day (the overdraft's interest is Bank Rate + a margin)
    # ECO-16 (D73): `country` names a country's own series (absent = the Bank of England's, used where a country has none)
    "bank_rate": {"id": ("str", True), "country": ("ref:country", False), "date": ("date", True), "rate": ("num", True),
                  "reason": ("str", False),
                  "confidence": ("enum:data_confidence", True), "sources": ("strs", True), "notes": ("str", False)},
    # ECO-13 (D73): a League's season-end share-out (pools money 1959-60 on, TV 1964-65 on), equal per member club
    "league_distribution": {"id": ("str", True), "body": ("str", True), "kind": ("str", True),
                            "season": ("int", True), "total": ("num", True), "members": ("int", False),
                            "competitions": ("strs", True), "confidence": ("enum:data_confidence", True),
                            "sources": ("strs", True), "notes": ("str", False)},
    # DC-06r (D80): a member-club country row (MemberClubs): from this day its clubs count socios
    "member_club": {"id": ("str", True), "country": ("ref:country", True), "from": ("date", True),
                    "baseSocios": ("int", True), "duesPence": ("int", True), "duesTop": ("int", False),
                    "confidence": ("enum:data_confidence", True), "sources": ("strs", True), "notes": ("str", False)},
    # MONEY-EVENTS (FUT-05 G6): a dated real club money event (MoneyEvents): signed amount in the club's book money
    "club_money_event": {"id": ("str", True), "club": ("ref:club", True), "date": ("date", True),
                          "amount": ("num", True), "kind": ("enum:money_event_kind", True),
                          "principal": ("num", False), "repaymentPerSeason": ("num", False),
                          "years": ("int", False), "reason": ("str", False),
                          "confidence": ("enum:data_confidence", True), "sources": ("strs", True),
                          "notes": ("str", False)},
    # ECO-12 (D73, ECONOMY_1965): a country's admission from a day in that day's money; `monthly` steps each month
    # toward the country's next record (AdmissionTables)
    "admission_price": {"id": ("str", True), "country": ("ref:country", True), "currency": ("ref:currency", True),
                        "date": ("date", True), "price": ("num", True), "monthly": ("bool", False),
                        "region": ("str", False), "clubs": ("refs?:club", False), "until": ("date", False),
                        "confidence": ("enum:data_confidence", True), "sources": ("strs", True),
                        "notes": ("str", False)},
    # ECO-12: a country's League gate rule from a day: the visitors' share (after the levy) and the league's levy
    "gate_share": {"id": ("str", True), "country": ("ref:country", True), "date": ("date", True),
                   "visitorsShare": ("num", True), "levy": ("num", True),
                   "cupVisitorsShare": ("num", False), "cupLevy": ("num", False),
                   "confidence": ("enum:data_confidence", True), "sources": ("strs", True), "notes": ("str", False)},
    # TRF-02 (D73, TRANSFERS_ABROAD 2.1): a country's transfer market from a day (TransferMarkets); the *Param fields
    # point at era parameters read for `eraCompetition`
    "transfer_market": {"id": ("str", True), "country": ("ref:country", True), "from": ("date", True),
                        "system": ("enum:transfer_system", True), "amateur": ("enum:amateur_status", False),
                        "eraCompetition": ("str", False), "retainParam": ("str", False),
                        "feeCapParam": ("str", False), "wageCapParam": ("str", False), "feeWeeks": ("num", True),
                        "feeSpan": ("num", True), "deadline": ("str", False),
                        "foreignImport": ("enum:foreign_import", True), "foreignYears": ("int", False),
                        "foreignQuota": ("int", False), "contractYears": ("int", False),
                        "foreignCounts": ("enums:foreign_count", False),
                        # TRF-08: the signing-on limit in pounds (absent = no such term, 0 = no limit) and the
                        # man's share of a transfer fee (0-1)
                        "signingOnMax": ("num", False), "playerShare": ("num", False),
                        # TRF-10: may a man of this body sign abroad (AGE with exitAge); a body outside FIFA
                        "exitAllowed": ("enum:exit_allowed", False), "exitAge": ("int", False),
                        "outsideFifa": ("bool", False),
                        # DC-03b: the one default market, read by a country without a row of its own
                        "default": ("bool", False),
                        # TRF-12: the most foreign players a club may field in one team sheet (absent = no limit)
                        "foreignOnField": ("int", False),
                        # TRF-13: how deep professionalism reaches while two bodies run the game (absent = 0, all)
                        "professionalLevels": ("int", False),
                        # TRF-15: months a man who leaves without his body's leave (a defector) may not play
                        "defectorBarMonths": ("int", False),
                        # ARGD-07: no signing while an edition of these competitions is in play; the libre day
                        # (MM-DD) and the compensation (x the offered annual pay); loan limits; who pays the share
                        "closedDuring": ("strs", False), "libreBy": ("str", False),
                        "libreCompensation": ("num", False), "loanMaxMonths": ("int", False),
                        "loansPerSeason": ("int", False), "playerSharePaidBy": ("str", False),
                        "confidence": ("enum:data_confidence", True), "sources": ("strs", True),
                        "notes": ("str", False)},
    # ECO-01 (D73, ECONOMY_1965 §2.2): a money, its minor units per main unit (240 pence to the £sd pound, 100
    # cents, 1 for whole lire) and display style; a redenomination converts `ratio` old units into one of `to` on its
    # day (`to` its own id with ratio 1 = a display switch only, Decimal Day 1971)
    "currency": {"id": ("str", True), "name": ("str", True), "symbol": ("str", True), "code": ("str", False),
                 "minorUnits": ("int", True), "display": ("enum:currency_display", True), "from": ("date", False),
                 "until": ("date", False), "redenominations": ("list:redenomination", False),
                 "confidence": ("enum:data_confidence", True), "sources": ("strs", True), "notes": ("str", False)},
    "redenomination": {"date": ("date", True), "to": ("ref:currency", True), "ratio": ("num", True),
                       "minorUnits": ("int", False), "display": ("enum:currency_display", False),
                       "confidence": ("enum:data_confidence", False), "sources": ("strs", False),
                       "notes": ("str", False)},
    # ECO-02 (D73, ECONOMY_1965 §2.3): a dated exchange rate, holding until the money's next record: `perPivot` units
    # of the money per pivot unit, or `inPivot` pivot units per unit of the money (exactly one)
    "exchange_rate": {"id": ("str", True), "currency": ("ref:currency", True), "date": ("date", True),
                      "pivot": ("enum:fx_pivot", True), "perPivot": ("num", False), "inPivot": ("num", False),
                      "regime": ("enum:fx_regime", True), "market": ("enum:fx_market", False),
                      "confidence": ("enum:data_confidence", True), "sources": ("strs", True), "notes": ("str", False)},
    # ECO-07 (D73, ECONOMY_1965 §4.3): a country's price level on a day, in the money of that day (PriceIndex
    # interpolates between records and rebases across redenominations with the Currencies ratio)
    # TRF-16 (D73): a dated real move made by an AI buyer in Historical (person and club ids are data ids, not refs)
    "transfer_anchor": {"id": ("str", True), "date": ("date", True), "dateCertainty": ("str", False),
                        "person": ("str", True), "from": ("str", True), "to": ("str", True), "fee": ("num", False),
                        "currency": ("ref:currency", False), "feeText": ("str", False),
                        "confidence": ("enum:data_confidence", True), "sources": ("strs", True),
                        "notes": ("str", False)},
    # GP-01a (FUT-05 Q-4): a market's asking-price model from a day (AskingPrice); placeholder numbers (D30)
    "transfer_fee_model": {"id": ("str", True), "country": ("ref:country", True), "from": ("date", True),
                           "basePounds": ("num", True), "ratingPower": ("num", True), "levelScale": ("nums", True),
                           "noLeagueScale": ("num", True), "yearLeftShare": ("num", True),
                           "confidence": ("enum:data_confidence", True), "sources": ("strs", True),
                           "notes": ("str", False)},
    # STAFF-ANCHOR: a dated real change in a club's staff post (club, outgoing, incoming are data ids; role a profession id)
    "staff_anchor": {"id": ("str", True), "date": ("date", True), "dateCertainty": ("str", False),
                     "club": ("str", True), "role": ("str", True), "outgoing": ("str", False),
                     "incoming": ("str", True), "incomingName": ("str", False),
                     "confidence": ("enum:data_confidence", True), "sources": ("strs", True),
                     "notes": ("str", False)},
    "price_index": {"id": ("str", True), "country": ("ref:country", True), "currency": ("ref:currency", True),
                    "date": ("date", True), "index": ("num", True), "confidence": ("enum:data_confidence", True),
                    "sources": ("strs", True), "notes": ("str", False)},
    "advice_rule": {"id": ("str", True), "value": ("num", True), "confidence": ("enum:data_confidence", True),
                    "sources": ("strs", True), "notes": ("str", False)},
    # FLU-01 (D-5): an influenza wave, its arrival day per pool region, the share of a squad laid low, days abed
    "influenza_wave": {"id": ("str", True), "name": ("str", True), "arrivals": ("list:influenza_arrival", True),
                       "weeks": ("int", True), "share": ("num", True), "minDays": ("int", True),
                       "maxDays": ("int", True), "confidence": ("enum:data_confidence", True),
                       "sources": ("strs", True), "notes": ("str", False)},
    "influenza_arrival": {"region": ("str", True), "date": ("date", True)},
    # FIX-TREAT65: a treatment option offered in a date range, with its words, numbers and injury filter
    "treatment_option": {"id": ("str", True), "option": ("str", True), "from": ("date", True), "to": ("date", False),
                         "nameKey": ("str", True), "whyKey": ("str", True), "doneKey": ("str", True),
                         "doneWrongKey": ("str", False), "whyRestKey": ("str", False), "daysShare": ("num", False),
                         "wrongChance": ("num", False), "wrongShare": ("num", False), "feeKnock": ("int", False),
                         "feePassenger": ("int", False), "feeCarriedOff": ("int", False), "riskKnock": ("num", False),
                         "riskPassenger": ("num", False), "riskCarriedOff": ("num", False), "kinds": ("strs", False),
                         "kneeOnly": ("bool", False), "minBaseDays": ("int", False),
                         # DC-05 (D80): the clubs' countries it is offered to (none = every country)
                         "countries": ("refs:country", False),
                         "confidence": ("enum:data_confidence", True), "sources": ("strs", True),
                         "notes": ("str", False)},
    # VH-2a (D30): one vice / illness / treatment tuning number for an era (season start years `from`..`to`)
    "vice_tuning": {"id": ("str", True), "group": ("str", True), "key": ("str", True), "value": ("num", True),
                    "from": ("int", True), "to": ("int", False), "confidence": ("enum:data_confidence", True),
                    "sources": ("strs", True), "notes": ("str", False)},
    # D60 P6: one club-stature number for an era (ceiling points, yearly step cap)
    "stature_tuning": {"id": ("str", True), "group": ("str", True), "key": ("str", True), "value": ("num", True),
                       "from": ("int", True), "to": ("int", False), "confidence": ("enum:data_confidence", True),
                       "sources": ("strs", True), "notes": ("str", False)},
    # DIFF-01: one difficulty modifier row (placeholder values for Easy / Normal / Hard)
    "difficulty_mod": {"id": ("str", True), "group": ("str", True), "name": ("str", True), "easy": ("num", True),
                       "normal": ("num", True), "hard": ("num", True), "policyEasy": ("num", False),
                       "policyNormal": ("num", False), "policyHard": ("num", False), "unit": ("str", True), "label": ("str", True),
                       "description": ("str", True), "confidence": ("enum:data_confidence", True),
                       "sources": ("strs", True), "notes": ("str", False)},
    # CAREER-11: one language-use number (placeholder, D30)
    # LD-01 (D73, LEAGUE_DETAIL 3.2): a league-detail preset (D72 tiers -> detail + playable; country rows win)
    "detail_preset": {"id": ("str", True), "textKey": ("str", True), "default": ("bool", False),
                      "rules": ("list:detail_rule", True), "countries": ("list:detail_country", False),
                      "confidence": ("enum:data_confidence", True), "sources": ("strs", True), "notes": ("str", False)},
    "detail_rule": {"scope": ("enum:detail_scope", True), "levels": ("enum:detail_levels", True),
                    "detail": ("enum:league_detail", True), "playable": ("bool", True), "notes": ("str", False)},
    "detail_country": {"country": ("ref:country", True), "level": ("int", False), "detail": ("enum:league_detail", True),
                       "playable": ("bool", True), "notes": ("str", False)},
    # SUCC-01 (D83): one succession / family rule number by country and from-year (placeholder, D30)
    "succession_rule": {"id": ("str", True), "group": ("str", True), "key": ("str", True), "value": ("num", True),
                        "country": ("ref:country", False), "from": ("int", True), "to": ("int", False),
                        "confidence": ("enum:data_confidence", True), "sources": ("strs", True), "notes": ("str", False)},
    # ENGREV-21b (D30): the board's aims (cup ties to win by standing) by country and from-year
    "aims_rule": {"id": ("str", True), "group": ("str", True), "key": ("str", True), "value": ("num", True),
                  "country": ("ref:country", False), "from": ("int", True), "to": ("int", False),
                  "confidence": ("enum:data_confidence", True), "sources": ("strs", True), "notes": ("str", False)},
    # ASM-03 (D89): a bloc rule (type bloc: criterion, op, value) or a non-voting stakeholder (type stakeholder: disposition)
    "bloc_rule": {"id": ("str", True), "type": ("str", True), "bloc": ("str", True), "criterion": ("str", False),
                  "op": ("str", False), "value": ("num", False), "disposition": ("num", False), "body": ("str", False),
                  "word": ("str", False),
                  "country": ("ref:country", False), "from": ("int", True), "to": ("int", False),
                  "confidence": ("enum:data_confidence", True), "sources": ("strs", True), "notes": ("str", False)},
    # ASM-15 (D89): the advisors' portfolios (yearly base wage), alignment cells (price factor), skill range and the yearly budget
    "advisor_rule": {"id": ("str", True), "type": ("str", True), "key": ("str", True), "law": ("str", False),
                     "ethic": ("str", False), "wage": ("num", False), "factor": ("num", False), "lo": ("int", False),
                     "hi": ("int", False), "from": ("int", True), "to": ("int", False),
                     "confidence": ("enum:data_confidence", True), "sources": ("strs", True), "notes": ("str", False)},
    # ASM-21 (D89): a temptation event kind; it never carries a person (no living person named or tied to corruption)
    "temptation": {"id": ("str", True), "kind": ("str", True), "channel": ("str", True), "gain": ("num", True),
                   "exposure": ("num", True), "delayYears": ("num", False), "country": ("ref:country", False),
                   "from": ("int", True), "to": ("int", False), "confidence": ("enum:data_confidence", True),
                   "sources": ("strs", True), "notes": ("str", False)},
    # ASM-23 (D89): a consequence of exposure; it never carries a person either
    "consequence": {"id": ("str", True), "kind": ("str", True), "channel": ("str", False), "landed": ("int", True),
                    "withinYears": ("num", True), "chance": ("num", True), "months": ("int", False),
                    "mandateLoss": ("int", False), "cooldownYears": ("num", False), "country": ("ref:country", False),
                    "from": ("int", True), "to": ("int", False), "confidence": ("enum:data_confidence", True),
                    "seizeShare": ("num", False), "creditEndsAtStep": ("int", False), "strikeCap": ("int", False),
                    "sources": ("strs", True), "notes": ("str", False)},
    # ASM-24 (D89): a clean tool of a president; no person either
    "clean_tool": {"id": ("str", True), "kind": ("str", True), "channel": ("str", True), "costMandate": ("int", True),
                   "exposureCut": ("num", False), "cover": ("num", True), "paybackMonths": ("int", True),
                   "paybackMandate": ("int", True), "paybackTrust": ("num", False), "costPence": ("int", False), "country": ("ref:country", False),
                   "from": ("int", True), "to": ("int", False), "confidence": ("enum:data_confidence", True),
                   "sources": ("strs", True), "notes": ("str", False)},
    "language_use": {"id": ("str", True), "name": ("str", True), "value": ("num", True), "unit": ("str", True),
                     "confidence": ("enum:data_confidence", True), "sources": ("strs", True), "notes": ("str", False)},
    # CAREER-07: a secretary's background (starting differences, placeholder values)
    "career_background": {"id": ("str", True), "name": ("str", True), "fame": ("int", True), "physical": ("int", True),
                          "technical": ("int", True), "mental": ("int", True), "keeper": ("int", True),
                          "committee": ("int", True), "press": ("int", True), "players": ("int", True),
                          "network": ("strs", True), "weight": ("int", True),
                          # REV65-05: era gate (rung secretary|manager, dated, optional country, default of its rung)
                          "rung": ("str", False), "from": ("date", False), "until": ("date", False),
                          "country": ("refs:country", False), "default": ("bool", False),
                          "confidence": ("enum:data_confidence", True), "sources": ("strs", True),
                          "notes": ("str", False)},
    # CHARITY-01: a local charity cup (its clubs, the month its rounds start) and one tuning number for the cups
    "charity_cup": {"id": ("str", True), "name": ("str", True), "region": ("str", True), "charity": ("str", True),
                    "founded": ("int", False), "clubs": ("refs:club", True), "startMonth": ("int", True),
                    "from": ("int", True), "to": ("int", False), "confidence": ("enum:data_confidence", True),
                    "sources": ("strs", True), "notes": ("str", False),
                    # FIX-SCO65-A: the authority id that ran the cup (its country and body on the Competitions screen)
                    "organiser": ("str", False)},
    "charity_tuning": {"id": ("str", True), "group": ("str", True), "key": ("str", True), "value": ("num", True),
                       "from": ("int", True), "to": ("int", False), "confidence": ("enum:data_confidence", True),
                       "sources": ("strs", True), "notes": ("str", False)},
    # TR-1 (D30): one training tuning number for an era; `text` carries a name (a district) where the value is not a number
    "training_tuning": {"id": ("str", True), "group": ("str", True), "key": ("str", True), "value": ("num", True),
                        "text": ("str", False), "from": ("int", True), "to": ("int", False),
                        "confidence": ("enum:data_confidence", True), "sources": ("strs", True),
                        "notes": ("str", False)},
    # TRAVEL-01 (D30): one match-travel tuning number for an era
    "travel_tuning": {"id": ("str", True), "group": ("str", True), "key": ("str", True), "value": ("num", True),
                      "from": ("int", True), "to": ("int", False), "confidence": ("enum:data_confidence", True),
                      "sources": ("strs", True), "notes": ("str", False)},
    # ORD-FOG (D30): one number of the orders to the captain (the murk order: the AI's choice, the forecast's stars)
    "orders_tuning": {"id": ("str", True), "group": ("str", True), "key": ("str", True), "value": ("num", True),
                      "from": ("int", True), "to": ("int", False), "confidence": ("enum:data_confidence", True),
                      "sources": ("strs", True), "notes": ("str", False)},
    # CALL-UP (D44): an international match day (who plays whom, where); a capped man is called away that day
    "international_match": {"id": ("str", True), "date": ("date", True), "home": ("ref:country", True),
                            "away": ("ref:country", True), "venue": ("str", True), "competition": ("str", True),
                            # NAT-01 (NATIONAL_SIDES 6): optional; a record without them is today's one-day call-up
                            "kickOff": ("str", False), "stage": ("str", False), "group": ("str", False),
                            "assemble": ("int", False), "release": ("int", False), "neutral": ("bool", False),
                            "score": ("str", False),
                            "confidence": ("enum:data_confidence", True), "sources": ("strs", True),
                            "notes": ("str", False)},
    # NAT-01 (NATIONAL_SIDES 6): the tournaments, who selects, and the sides; data only, nothing reads them yet
    "international_competition": {"id": ("str", True), "name": ("str", True), "kind": ("str", True),
                                  "from": ("int", True), "until": ("int", False), "sides": ("int", True),
                                  "groups": ("int", True), "pointsForWin": ("int", False),
                                  "tieBreaks": ("strs", False), "confidence": ("enum:data_confidence", True),
                                  # H-14d: period names by date; a tournament's call-up rules; the final replay
                                  "nameHistory": ("list:competition_name", False), "noticeDays": ("int", False),
                                  "squad": ("int", False), "players": ("int", False), "quota": ("nums", False),
                                  "gain": ("nums", False), "finalReplay": ("bool", False), "knockoutReplay": ("bool", False),
                                  # NAT-02 (NATIONAL_SIDES 2.1): the selecting/organising body (authorities.json id) and
                                  # the dated format and entry blocks (one record covers every edition)
                                  # NAT66C-01: a qualifying group's finals and the place its winner takes there
                                  "qualifiesFor": ("str", False), "qualifiesAs": ("ref:country", False),
                                  # NAT66C-01b: the deciding match of leaders level on points
                                  "playOffDate": ("date", False), "playOffVenue": ("str", False),
                                  "body": ("str", False), "format": ("list:tournament_format", False),
                                  "entry": ("list:tournament_entry", False),
                                  "sources": ("strs", True), "notes": ("str", False)},
    "tournament_format": {"from": ("date", True), "until": ("date", False), "sides": ("int", False),
                          "groups": ("int", False), "pointsForWin": ("int", False), "tieBreaks": ("strs", False),
                          "stages": ("strs", False), "finalReplay": ("bool", False), "sources": ("strs", True),
                          # NAT-11: generated editions (editionsFrom..editionsUntil every cycleYears; `open` and
                          # `qualifyingOpen` are MM-DD; the gaps are days between matchdays)
                          "editionsFrom": ("int", False), "editionsUntil": ("int", False),
                          "cycleYears": ("int", False), "open": ("str", False), "matchdayGapDays": ("int", False),
                          "qualifyingOpen": ("str", False), "qualifyingYearsBefore": ("int", False),
                          "qualifyingGroupSize": ("int", False), "qualifyingGapDays": ("int", False),
                          "drawDay": ("str", False),
                          # NAT-FMT (D88): a second group stage (`secondGroups`: the slots of each group, "1:2" =
                          # runner-up... of first-stage group 2), the best third-placed sides that go through
                          # (slots "T:1".."T:n") and the knock-out `bracket` rows (stage, key, home/away slots such as
                          # "1:A", "W:qf1", "L:sf1")
                          "secondGroups": ("list:tournament_second_group", False), "bestThirds": ("int", False),
                          "bracket": ("list:tournament_bracket", False),
                          # NAT-FMT-COPA (D88): the first-stage groups as the data draws them (`firstGroups`: each
                          # group's teams), home-and-away groups (`legs: 2`), and the days between a one-host
                          # tournament's matchdays (`groupGapDays`), stages (`stageGapDays`), a second group's
                          # matchdays (`group2GapDays`) and the legs of a tie (`legGapDays`)
                          "firstGroups": ("list:tournament_slot_group", False), "legs": ("int", False),
                          "groupGapDays": ("int", False), "stageGapDays": ("int", False),
                          "group2GapDays": ("int", False), "legGapDays": ("int", False),
                          # a two-leg tie's play-off is played `playoffGapDays` after the second leg; the edition
                          # closes on the final's play-off day when `closesOnPlayoff`
                          "playoffGapDays": ("int", False), "closesOnPlayoff": ("bool", False)},
    "tournament_second_group": {"slots": ("strs", True), "venue": ("str", False)},
    # NAT-FMT-COPA: a slot "B:<country>" byes into the stage (the holder); `legs: 2` plays the tie home and away,
    # `decide` = how a tie level after both legs is settled, in order (points, goal-difference, playoff, lots)
    "tournament_bracket": {"stage": ("str", True), "key": ("str", True), "home": ("str", True),
                           "away": ("str", True), "legs": ("int", False), "decide": ("strs", False),
                           "playoffVenue": ("str", False), "dayOffset": ("int", False), "venue": ("str", False)},
    "tournament_entry": {"from": ("date", True), "until": ("date", False), "slots": ("list:tournament_slot", False),
                         "hostQualifies": ("bool", False), "holderQualifies": ("bool", False),
                         "seeded": ("bool", False), "sources": ("strs", True)},
    # NAT-11c: `groups` = the qualifying groups as printed (a list of {teams}); count = places (winners only)
    "tournament_slot": {"body": ("str", True), "count": ("int", True), "teams": ("refs:country", False),
                        "groups": ("list:tournament_slot_group", False)},
    "tournament_slot_group": {"teams": ("refs:country", True)},
    # NAT-02 (NATIONAL_SIDES 2.2): one edition: a sourced draw, or slots + a seeded draw
    "tournament_edition": {"id": ("str", True), "tournament": ("str", True), "hosts": ("refs:country", True),
                           "opens": ("date", True), "closes": ("date", True),
                           "qualifying": ("list:tournament_slot", False), "finals": ("list:edition_group", False),
                           "seeded": ("bool", False), "seed": ("int", False),
                           "confidence": ("enum:data_confidence", True), "sources": ("strs", True),
                           "notes": ("str", False)},
    "edition_group": {"group": ("str", True), "teams": ("refs:country", True)},
    # NAT-02 (NATIONAL_SIDES 2.3): the dated slots in which a body may play friendlies or tour
    "national_window": {"id": ("str", True), "body": ("str", False),
                        # NAT-D-CONF (Q-NAT-9 A): a confederation's default window instead of a body's
                        "confederation": ("str", False), "from": ("date", True), "until": ("date", False),
                        "kind": ("enum:window_kind", True), "months": ("nums", False), "dates": ("strs", False),
                        "assembleDays": ("int", True), "releaseDays": ("int", True), "maxMatches": ("int", False),
                        # FIX-NATREV-B: travel rule days (0/absent = the placeholder default in AiWindows)
                        "gapNearDays": ("int", False), "gapFarDays": ("int", False), "freezeDays": ("int", False),
                        "confidence": ("enum:data_confidence", True), "sources": ("strs", True),
                        "notes": ("str", False)},
    # NAT-02 (NATIONAL_SIDES 2.5): the national job of a body from a day
    "confederation_membership": {"id": ("str", True), "from": ("date", False), "until": ("date", False),
                                 "confidence": ("enum:data_confidence", True), "sources": ("strs", True),
                                 "notes": ("str", False)},
    "national_posts": {"id": ("str", True), "body": ("str", True), "from": ("date", True), "until": ("date", False),
                       "posts": ("list:national_post", True), "budget": ("obj:national_budget", False),
                       "dualRole": ("enum:dual_role", True), "friendlyRule": ("enum:friendly_rule", True),
                       "conflicts": ("strs", False),
                       "confidence": ("enum:data_confidence", True), "sources": ("strs", True),
                       "notes": ("str", False)},
    "national_post": {"id": ("enum:national_post_role", True), "count": ("int", True),
                      "appointedBy": ("enum:post_appointer", True), "contractMonths": ("int", False)},
    "national_budget": {"currency": ("ref:currency", True), "perYear": ("num", True),
                        "covers": ("enums:national_post_role", False),
                        "travelNear": ("num", False), "travelFar": ("num", False)},
    "selection_squad": {"kind": ("enum:national_match_kind", True), "size": ("int", True)},
    "competition_name": {"from": ("date", True), "until": ("date", False), "name": ("str", True),
                         "sources": ("strs", True)},
    "national_selection": {"id": ("str", True), "country": ("ref:country", True), "from": ("date", True),
                           "until": ("date", False), "mode": ("str", True), "person": ("str", False),
                           "clubMustRelease": ("bool", True), "leagueStops": ("bool", True),
                           "picksAbroad": ("bool", True), "confidence": ("enum:data_confidence", True),
                           "sources": ("strs", True), "notes": ("str", False),
                           # NAT-02 (NATIONAL_SIDES 2.4): league stops by kind, per-club cap, squad by kind, quota by
                           # line (goal, back, half, forward), eligibility, may-refuse, match fee, amateurs only
                           "leagueStopKinds": ("enums:national_match_kind", False), "perClub": ("int", False),
                           "squads": ("list:selection_squad", False), "quota": ("nums", False),
                           "eligibility": ("enums:eligibility_rule", False), "playerMayRefuse": ("bool", False),
                           "matchFee": ("num", False), "matchFeeCurrency": ("ref:currency", False),
                           "amateurOnly": ("bool", False),
                           # NAT-03: gentleman amateur favour, SFA ban on men barred for going south
                           "amateurBonus": ("num", False), "sfaBan": ("bool", False)},
    # H-14a: a World Cup match (group: home/away; knockout: homeSlot/awaySlot)
    "tournament_fixture": {"id": ("str", True), "competition": ("str", True), "stage": ("str", True),
                           "group": ("str", False), "date": ("date", True), "home": ("ref:country", False),
                           "away": ("ref:country", False), "homeSlot": ("str", False), "awaySlot": ("str", False),
                           "venue": ("str", True), "confidence": ("enum:data_confidence", True),
                           "score": ("str", False),  # NAT66C-01: history only
                           "sources": ("strs", True), "notes": ("str", False)},
    "national_side": {"id": ("str", True), "country": ("ref:country", True), "from": ("date", False),
                      "confederations": ("list:confederation_membership", True),
                      "tier": ("int", True),
                      "strength": ("num", True), "colours": ("strs", False), "homeGrounds": ("strs", False),
                      "standingSquad": ("strs", False), "confidence": ("enum:data_confidence", True),
                      # NAT-D-ROI: the names the side bore by date (Irish Free State, Eire, Republic of Ireland)
                      "nameHistory": ("list:competition_name", False),
                      "sources": ("strs", True), "notes": ("str", False)},
    # NAT-ARG67 (D88): a man the sourced line-ups of a side printed; `link` is the club man's data id he was LINKED to by
    # a printed link (never by name), `person` his own record; in the pool from `from` to `until`
    "national_capped": {"id": ("str", True), "country": ("ref:country", True), "person": ("ref:person", True),
                        "link": ("str", False), "club": ("str", False), "from": ("date", True), "until": ("date", True),
                        "caps": ("int", True), "firstCap": ("date", True), "lastCap": ("date", True),
                        "confidence": ("enum:data_confidence", True), "sources": ("strs", True), "notes": ("str", False)},
    # NAT-ARG67: a printed line-up, history only (no result kept, D17); xi and subs are `national_capped` ids
    "national_lineup": {"id": ("str", True), "country": ("ref:country", True), "date": ("date", True),
                        "opponent": ("str", True), "competition": ("str", True), "venue": ("str", False),
                        "xi": ("strs", True), "subs": ("strs", False), "confidence": ("enum:data_confidence", True),
                        "sources": ("strs", True), "notes": ("str", False)},
    "training_rule": {"id": ("str", True), "value": ("num", True), "confidence": ("enum:data_confidence", True),
                      "sources": ("strs", True), "notes": ("str", False)},
    "upbringing": {"style": ("str", True), "tendencies": ("attrs", True), "chance": ("num", True),
                   "confidence": ("enum:data_confidence", True), "sources": ("strs", True), "notes": ("str", False)},
    "pool_person": {"person": ("ref:person", True), "from": ("int", True), "until": ("int", False),
                    "kind": ("enum:source_kind", True), "playsFor": ("str", True), "position": ("enum:position", False),
                    "confidence": ("enum:confidence", True), "sources": ("strs", True), "notes": ("str", False)},
    "pack": {"id": ("str", True), "name": ("str", True), "version": ("int", True), "dataVersion": ("int", True),
             "seasons": ("strs", True), "startSeasons": ("strs", False), "hiddenStart": ("bool", False), "files": ("strs", True),
             # ARG-PLAY-6: the pack level reached (D61 L1..L3), the pack's own sources and a one-line note
             "squadTarget": ("int", False), "level": ("str", False), "sources": ("strs", False), "notes": ("str", False)},
}
# pack-level file -> (record spec, id kind or None)
# C2-01 (D73, COMPETITIONS_V2 §2): pyramids, competition format blocks and the qualification graph. Same lists and
# specs as GameData.java; data only, the game reads none of it yet.
SEASON_KEY_RE = re.compile(r"^(\d{4})(-(\d{2}|\d{4}))?$")  # 1888-89, 1899-1900, 1891 (a calendar-year season)
PYRAMID_MOVES = {"auto", "testMatches", "playoff", "promocion", "round", "reElection", "election", "averages",
                 "assign", "closed", "expand", "reclassification"}
TIE_RULES = {"EXTRA_TIME", "AWAY_GOALS", "AGGREGATE", "REPLAY:SWAP", "REPLAY:SAME", "REPLAY:NEUTRAL", "REPLAY:SWAP*",
             "REPLAY:SAME*", "REPLAY:NEUTRAL*", "PLAYOFF_NEUTRAL", "COIN_TOSS", "LOTS", "PENALTIES", "UPPER_STAYS",
             "SHARED", "CORNERS"}
TABLE_ORDERS = {"POINTS", "GOAL_AVERAGE", "GOAL_DIFFERENCE", "GOALS_SCORED", "GOALS_CONCEDED", "HEAD_TO_HEAD",
                "HEAD_TO_HEAD_GOALS", "WINS", "LOTS"}
TABLE_TIES = {"ORDER", "PLAYOFF_NEUTRAL", "PLAYOFF_TWO_LEGS"}
STAGE_KINDS = {"knockout", "groups", "table", "bracket"}  # ARG67-28: bracket = a staged knockout with entry stages (RegionalBracket)
DRAW_KINDS = {"open", "seeded", "regional", "pots", "fixed", "level"}  # C2-12 level: sections by the clubs' level
VENUE_KINDS = {"home", "neutral", "data"}
PAIRINGS = {"cross", "data"}  # cross: n-k+1 v k (the FL test matches)
PLAYOFF_FORMATS = {"bracket", "mini-league"}
ASSIGN_BY = {"latitude", "area", "data"}
EXEMPT_WHO = {"holder", "level", "previous-run", "data"}
QUALIFICATION_SOURCES = {"LEAGUE_PLACE", "CUP_WINNER", "CUP_RUNNER_UP_IF_DOUBLE", "HOLDER", "INVITATION", "NOMINEE",
                         "PYRAMID", "STAGE",
                         # CONT-05 (CONTINENTAL_CUPS 3.1): the continental entry edges
                         "CHAMPION", "RUNNER_UP", "WINNER_OF", "WITHDRAWAL",
                         # CONT-06: the Mitropa Cup's national slots
                         "REGIONAL",
                         # ARG67-12: a fixed place and a deciding match
                         "FIXED", "PLAYOFF"}
QUALIFICATION_TIE_RULES = {"EXTRA_TIME", "REPLAY", "PENALTIES", "GOALS_FOR"}
QUALIFICATION_VENUES = {"home", "neutral"}
QUALIFICATION_CONSTRAINTS = {"oneClubPerCity", "notAlreadyIn"}
QUALIFICATION_FALLBACKS = {"NEXT_PLACE", "RUNNER_UP", "NONE"}
LEAGUE_DEPTHS = {"full", "quick", "digest"}  # C2-16 (LeagueDepth)
ROUND_TOKEN = r"(?:Q[1-9]\d*|[1-9]\d*|QF|SF|F|G)"  # C2-12: G = a groups stage
ROUNDS_RE = re.compile(rf"^{ROUND_TOKEN}(?:-{ROUND_TOKEN})?$")  # one round or a range: 1-SF, Q1-Q4, F
STAGE_RE = re.compile(r"^(?:L[1-9]\d*|QF|SF|F|PT|GW|G[A-Z]|K[1-9])$")  # C2-13: a STAGE edge: the last n clubs (L16), QF, SF, F, PT;
# ARG67-05a: GW = the group winners of a groups stage, G<letter> = the group an INVITATION edge's clubs enter
# ARG67-28: K<n> = the stage of a staged knockout (a `bracket` stages block) an INVITATION edge's clubs enter
ENUMS.update({"authority_kind": {"international", "national", "league", "county", "regional", "federation"},
              "qualification_season": {"current", "previous"}})
ENUMS.update({"pyramid_move": PYRAMID_MOVES, "tie_rule": TIE_RULES, "table_order": TABLE_ORDERS,
              "table_tie": TABLE_TIES, "stage_kind": STAGE_KINDS, "draw_kind": DRAW_KINDS, "venue_kind": VENUE_KINDS,
              "pairing": PAIRINGS, "playoff_format": PLAYOFF_FORMATS, "assign_by": ASSIGN_BY, "exempt_who": EXEMPT_WHO,
              "qualification_source": QUALIFICATION_SOURCES, "qualification_constraint": QUALIFICATION_CONSTRAINTS,
              "qualification_fallback": QUALIFICATION_FALLBACKS,
              "qualification_tie_rule": QUALIFICATION_TIE_RULES, "qualification_venue": QUALIFICATION_VENUES,
              "structure_who": {"holder"},
              "formed_by": {"data", "vote", "replaces"}, "league_depth": LEAGUE_DEPTHS})
_DATED = {"from": ("seasonkey", True), "until": ("seasonkey", False)}
_GRADE = {"sources": ("strs", False), "confidence": ("enum:data_confidence", False), "notes": ("str", False)}
SPECS.update({
    # §2.1: one pyramid per governing body (D73 Q1), the country a field
    "pyramid": {"id": ("str", True), "name": ("str", False), "body": ("str", True), "country": ("ref:country", True),
                "levels": ("list:pyramid_level", True), "links": ("list:pyramid_link", False),
                "feeders": ("strs", False), "lapses": ("list:division_lapse", False),
                "movesByTable": ("bool", False),  # ER66-06c (D80): auto links move clubs by the table, no votes
                # DC-06w2 (D80): the national cup its clubs play (the FA Cup for England's): the cup holder of a re-election
                "nationalCup": ("ref:competition", False),
                # ARG67-04b: a regional pyramid sits below this national level (default: its country's pyramid depth)
                "belowLevel": ("int", False),
                "sources": ("strs", True), "confidence": ("enum:data_confidence", True), "notes": ("str", False)},
    "pyramid_level": {**_DATED, "level": ("int", True), "divisions": ("refs:competition", True),
                      "formedBy": ("obj:division_formation", False), "notes": ("str", False)},
    # C2-09: how a division comes to be (`vote`: the body's election fills it, `minimumClubs` or it waits a year)
    "division_formation": {"kind": ("enum:formed_by", True), "minimumClubs": ("int", False),
                           "replaces": ("str", False), **_GRADE},
    # C2-09: a division or feeder that lapses with fewer than `minimumClubs` clubs left after the meetings
    "division_lapse": {"division": ("str", True), "minimumClubs": ("int", True), "from": ("seasonkey", False),
                       "until": ("seasonkey", False), **_GRADE},
    "pyramid_link": {**_DATED, "upper": ("int", False), "lower": ("int", True), "up": ("list:pyramid_move", False),
                     "down": ("list:pyramid_move", False), "exit": ("list:pyramid_move", False),
                     "eraKey": ("str", False), **_GRADE},
    "pyramid_move": {"kind": ("enum:pyramid_move", True), "count": ("int", False), "perGroup": ("int", False),
                     "places": ("nums", False), "pairs": ("int", False), "pairing": ("enum:pairing", False),
                     "legs": ("int", False), "venue": ("enum:venue_kind", False), "tie": ("enums:tie_rule", False),
                     "upperPlaces": ("nums", False), "lowerPlaces": ("nums", False),
                     "format": ("enum:playoff_format", False), "groupSize": ("int", False), "qualify": ("int", False),
                     "seasons": ("int", False), "minSeasons": ("int", False), "by": ("enum:assign_by", False),
                     "body": ("str", False), "chairs": ("int", False), "targetSize": ("int", False),
                     "fillFrom": ("enums:pyramid_move", False), "eraKey": ("str", False), "blocking": ("bool", False),
                     "held": ("bool", False), "competition": ("ref:competition", False), **_GRADE},
    # §2.2-2.4: dated blocks of a competition record (D73 Q2)
    "competition_format": {**_DATED, "entry": ("obj:competition_entry", False),
                           "qualificationDay": ("monthday", False), "venue": ("enum:venue_kind", False),
                           "finalGround": ("ref:ground", False), **_GRADE},
    "competition_entry": {"optIn": ("bool", False), "pyramid": ("ref:pyramid", False), "levels": ("nums", False),
                          "qualifyingRounds": ("int", False), "properClubs": ("int", False),
                          "exempt": ("list:entry_exempt", False), "notes": ("str", False)},
    "entry_exempt": {"who": ("enum:exempt_who", True), "round": ("str", True), "level": ("int", False),
                     "count": ("int", False), "notes": ("str", False)},
    "table_block": {**_DATED, "points": ("nums", True), "order": ("enums:table_order", True),
                    "tableTie": ("obj:table_tie_rules", False), "deductions": ("bool", False),
                    "eraKey": ("str", False), **_GRADE},
    "table_tie_rules": {"title": ("enum:table_tie", False), "promotion": ("enum:table_tie", False),
                        "relegation": ("enum:table_tie", False)},
    "stage_block": {**_DATED, "kind": ("enum:stage_kind", True), "rounds": ("str", False), "legs": ("int", False),
                    "draw": ("enum:draw_kind", False), "tie": ("enums:tie_rule", False),
                    "venue": ("enum:venue_kind", False), "groups": ("int", False), "groupSize": ("int", False),
                    "qualify": ("int", False), "order": ("enums:table_order", False), "points": ("nums", False),
                    "holders": ("bool", False),  # CONT-16a: the holders join at this stage (the Libertadores)
                    "opens": ("monthday", False), "closes": ("monthday", False),  # NAC67-20: a stage's sourced days
                    "draws": ("strs", False), "winners": ("strs", False),  # ARG67-28: a bracket's draw per stage, history's winners
                    **_GRADE},
    # C2-10/C2-11: a dated tie rule block of a cup (TieRules)
    # C2-16 (COMPETITIONS_V2 3): a league's simulation depth per season (LeagueDepth); also a foreign manifest key
    "depth_block": {**_DATED, "depth": ("enum:league_depth", True), **_GRADE},
    # ARG67-23: a league's mini-tournament block (MiniTournament): the league and round its entrants are read at (0: the
    # final table), how many, which champion waits for the final, the format, the final's legs, history's champion
    "mini_tournament": {**_DATED, "league": ("ref:competition", True), "afterRound": ("int", True),
                        "places": ("int", True), "champion": ("enum:mini_champion", True),
                        "format": ("enum:mini_format", True), "finalLegs": ("int", True), "finalReplays": ("int", False), "holder": ("ref:club", False),
                        **_GRADE},
    "tie_block": {**_DATED, "rounds": ("str", False), "legs": ("int", False), "tie": ("enums:tie_rule", True),
                  "awayGoalsFrom": ("seasonkey", False), **_GRADE},
    # C2-11: a dated cup structure block (CupStructure): the draw of each round range, who enters at which round,
    # whether a club may decline the cup
    "cup_structure": {**_DATED, "pyramid": ("ref:pyramid", False), "qualifyingRounds": ("int", False),
                      "stages": ("list:structure_stage", False), "exemptRound": ("list:structure_exempt", False),
                      "optIn": ("obj:structure_opt_in", False), **_GRADE},
    "structure_stage": {"rounds": ("str", True), "draw": ("enum:draw_kind", True), "notes": ("str", False),
                        # C2-12: a groups stage (sections as mini-leagues, `then` the knockout round they feed)
                        "kind": ("enum:stage_kind", False), "groupSize": ("int", False), "legs": ("int", False),
                        "maxMatches": ("int", False), "qualify": ("int", False), "points": ("nums", False),
                        "order": ("enums:table_order", False), "then": ("str", False)},
    "structure_exempt": {"round": ("str", True), "level": ("int", False), "league": ("ref:competition", False),
                         "who": ("enum:structure_who", False), "notes": ("str", False)},
    "structure_opt_in": {"levels": ("nums", False), "decline": ("int", False), "declined": ("strs", False),
                         "notes": ("str", False)},
    # §2.5: edges from finished editions to a target competition's entry (qualification.json, no id)
    "qualification": {"to": ("ref:competition", True), **_DATED, "qualificationDay": ("monthday", False),
                      "edges": ("list:qualification_edge", True),
                      "constraints": ("enums:qualification_constraint", False),
                      "excludeIfIn": ("refs:competition", False), "perAssociation": ("int", False),
                      "fallback": ("enum:qualification_fallback", False), "sources": ("strs", True),
                      "confidence": ("enum:data_confidence", True), "notes": ("str", False),
                      # C2-13 (Qualification): the most clubs the edges name; `closed`: only the named enter
                      "count": ("int", False), "closed": ("bool", False)},
    "qualification_edge": {"source": ("enum:qualification_source", True), "competition": ("ref:competition", False),
                           "pyramid": ("ref:pyramid", False), "level": ("int", False),
                           "topFlights": ("bool", False), "places": ("nums", False),
                           "perAssociation": ("int", False), "stage": ("str", False), "count": ("int", False),
                           "clubs": ("refs:club", False), "notes": ("str", False),
                           # C2-13: down the table to the cap, the round its clubs enter, its own fallback and day
                           "fill": ("bool", False), "round": ("str", False),
                           "fallback": ("enum:qualification_fallback", False),
                           "qualificationDay": ("monthday", False),
                           # CONT-05: the day a WITHDRAWAL row was announced (the news line)
                           "date": ("date", False),
                           # CONT-06: a REGIONAL edge's country; an INVITATION edge's city list (the Fairs Cup)
                           "country": ("ref:country", False), "cities": ("list:qualification_city", False),
                           "league": ("ref:competition", False),
                           # ARG67-01b: a LEAGUE_PLACE edge's places taken in each section (zone) of the table
                           "perSection": ("bool", False),
                           # ARG67-24: the language key of the edge's history line (a club's real route that year)
                           "story": ("str", False), "storyClubs": ("refs:club", False),
                           # ARG67-03: which season of the league feeds the entry (a Regional reads the one just played)
                           "season": ("enum:qualification_season", False),
                           # ARG67-12: a PLAYOFF edge's tie rule and venue rule
                           "tieRule": ("enum:qualification_tie_rule", False),
                           "venue": ("enum:qualification_venue", False)},
    "qualification_city": {"id": ("str", True), "name": ("str", False), "clubs": ("refs?:club", True),
                           "notes": ("str", False)},
})

# MGR-01 (D73, MANAGER_CAREER §2-§5): the role ladder (roles/ladder.json, no id table); same lists and checks in
# GameData (Ladder.check). Data only: nothing in the game reads it yet (MGR-02 does).
LADDER_RUNGS = ("secretary", "secretary-manager", "manager")          # in rank order
LADDER_POSTS = {"trainer", "coach", "assistant-manager", "physio", "scout", "chief-scout", "youth-coach"}
LADDER_POWERS = {"select", "tactics", "train", "sign", "fee", "staff", "retained-list", "ground", "appoint"}
POWER_HOLDERS = {"committee", "chairman", "top-post", "captain", "trainer", "coach"}
ENUMS.update({"ladder_rung": set(LADDER_RUNGS), "ladder_post": LADDER_POSTS, "ladder_power": LADDER_POWERS,
              "power_holder": POWER_HOLDERS})
# RG-1a: where a name pool's decade comes from (tools/data/build_name_pools.py)
ENUMS.update({"name_origin": {"packs", "staging", "packs+staging"}})
# RS-01: the champion of a division in sections: `play-off` = the section winners meet; `sections` = each its own
ENUMS.update({"section_champion": {"play-off", "sections"}})


def check_sections(ed: dict, where: str, rep) -> None:
    """RS-01: an edition's sections split its participants: every participant in exactly one section, at least two
    sections of two clubs or more, distinct section ids; a `sectionOutcome` needs sections."""
    secs = ed.get("sections")
    if secs is None:
        if ed.get("sectionOutcome") is not None:
            rep.error(f"{where}.sectionOutcome", "a section outcome without sections")
        return
    if not isinstance(secs, list) or len(secs) < 2:
        rep.error(f"{where}.sections", "a division in sections needs two sections or more")
        return
    parts = [p.lower() for p in ed.get("participants") or [] if isinstance(p, str)]
    seen, ids = [], set()
    for j, s in enumerate(secs):
        if not isinstance(s, dict):
            continue
        if s.get("id") in ids:
            rep.error(f"{where}.sections[{j}]", f"duplicate section id `{s.get('id')}`")
        ids.add(s.get("id"))
        clubs = [c.lower() for c in s.get("clubs") or [] if isinstance(c, str)]
        if len(clubs) < 2:
            rep.error(f"{where}.sections[{j}]", "a section needs two clubs or more")
        for c in clubs:
            if c in seen:
                rep.error(f"{where}.sections[{j}]", f"`{c}` is in two sections")
            elif c not in parts:
                rep.error(f"{where}.sections[{j}]", f"`{c}` is not a participant of the edition")
            seen.append(c)
    missing = [p for p in parts if p not in seen]
    if missing:
        rep.error(f"{where}.sections", f"participants in no section: {', '.join(missing)}")
LADDER_SPECS = {"role_ladder", "ladder_rung", "ladder_country"}
# MGR-04 (MANAGER_CAREER §2.2): the kinds of a club's governing body, dated per country in `bodies`
LADDER_BODIES = {"members-committee", "board", "comision-directiva"}
SPECS.update({
    "role_ladder": {"id": ("str", True), "rungs": ("list:ladder_rung", False), "posts": ("list:ladder_post", False),
                    "countries": ("list:ladder_country", False), "confidence": ("enum:data_confidence", True),
                    "sources": ("strs", True), "notes": ("str", False)},
    "ladder_rung": {"id": ("enum:ladder_rung", True), "rank": ("int", True), "name": ("str", True),
                    "powers": ("list:ladder_power", True), "notes": ("str", False)},
    "ladder_power": {"power": ("enum:ladder_power", True), "holder": ("enum:power_holder", True),
                     "or": ("enum:power_holder", False), "proposer": ("enum:power_holder", False),
                     "notes": ("str", False)},
    "ladder_post": {"id": ("enum:ladder_post", True), "name": ("str", True), "coveredBy": ("enum:ladder_post", False),
                    "notes": ("str", False)},
    "ladder_country": {"country": ("ref:country", True), "rungs": ("list:ladder_step", True),
                       "posts": ("list:ladder_step", False), "labels": ("list:ladder_label", True),
                       "clubs": ("list:ladder_club", False), "bodies": ("list:ladder_step", False),
                       "elections": ("list:ladder_election", False), "notes": ("str", False)},
    # MGR-12: when a country's club bodies hold their elections (from a date, every N years, on a day, a club spread)
    "ladder_election": {"from": ("date", True), "every": ("int", True), "month": ("int", True), "day": ("int", True),
                        "spread": ("int", False), "confidence": ("enum:data_confidence", True),
                        "sources": ("strs", True), "notes": ("str", False)},
    # MGR-02: a club's own sourced rung dates and, where sourced, who picks its side on the secretary-manager rung
    "ladder_club": {"club": ("ref:club", True), "rungs": ("list:ladder_step", True),
                    "select": ("enum:power_holder", False), "notes": ("str", False)},
    "ladder_step": {"of": ("str", True), "from": ("date", True), "confidence": ("enum:data_confidence", True),
                    "sources": ("strs", True), "notes": ("str", False)},
    "ladder_label": {"of": ("str", True), "label": ("str", True), "native": ("str", False), "from": ("date", False),
                     "notes": ("str", False)},
})


def check_role_ladder(rec: dict, spec_name: str, where: str, rep: Report):
    """MGR-01: what the field specs of the role ladder can't say (same checks in GameData, Ladder.check)."""
    def items(field):
        return [(i, x) for i, x in enumerate(rec.get(field) or []) if isinstance(x, dict)] \
            if isinstance(rec.get(field), list) else []

    if spec_name == "role_ladder":
        seen_rungs, seen_ranks, seen_posts, seen_countries = set(), set(), set(), set()
        for i, r in items("rungs"):
            if r.get("id") in seen_rungs:
                rep.error(f"{where}.rungs[{i}]", f"rung `{r.get('id')}` listed twice")
            if r.get("rank") in seen_ranks:
                rep.error(f"{where}.rungs[{i}]", f"rank {r.get('rank')} listed twice")
            seen_rungs.add(r.get("id"))
            seen_ranks.add(r.get("rank"))
        for i, p in items("posts"):
            if p.get("id") in seen_posts:
                rep.error(f"{where}.posts[{i}]", f"post `{p.get('id')}` listed twice")
            seen_posts.add(p.get("id"))
            if p.get("coveredBy") == p.get("id"):
                rep.error(f"{where}.posts[{i}]", f"post `{p.get('id')}` covers itself")
        for i, c in items("countries"):
            if c.get("country") in seen_countries:
                rep.error(f"{where}.countries[{i}]", f"country `{c.get('country')}` listed twice")
            seen_countries.add(c.get("country"))
        if isinstance(rec.get("sources"), list) and not rec["sources"] and rec.get("confidence") not in UNSOURCED_OK:
            rep.error(f"{where}.sources", "empty (only an `estimate` or `placeholder` may have no source)")
    elif spec_name == "ladder_rung":
        if is_int(rec.get("rank")) and rec["rank"] < 1:
            rep.error(f"{where}.rank", f"{rec['rank']} must be 1 or more")
        powers = [p.get("power") for _, p in items("powers")]
        for p in sorted(LADDER_POWERS):
            n = powers.count(p)
            if n == 0:
                rep.error(f"{where}.powers", f"rung `{rec.get('id')}` has no holder for power `{p}`")
            elif n > 1:
                rep.error(f"{where}.powers", f"power `{p}` listed {n} times")
    elif spec_name == "ladder_country":
        steps = {}
        for field, allowed in (("rungs", set(LADDER_RUNGS)), ("posts", LADDER_POSTS)):
            for i, s in items(field):
                w = f"{where}.{field}[{i}]"
                of = s.get("of")
                if of not in allowed:
                    rep.error(f"{w}.of", f"`{of}` is not one of {sorted(allowed)}")
                elif of in steps:
                    rep.error(f"{w}.of", f"`{of}` listed twice")
                else:
                    steps[of] = s.get("from")
                if isinstance(s.get("sources"), list) and not s["sources"] and s.get("confidence") not in UNSOURCED_OK:
                    rep.error(f"{w}.sources", "empty (only an `estimate` or `placeholder` may have no source)")
        bodies = set()
        for i, s in items("bodies"):
            w = f"{where}.bodies[{i}]"
            of = s.get("of")
            if of not in LADDER_BODIES:
                rep.error(f"{w}.of", f"`{of}` is not one of {sorted(LADDER_BODIES)}")
            elif of in bodies:
                rep.error(f"{w}.of", f"`{of}` listed twice")
            bodies.add(of)
            if isinstance(s.get("sources"), list) and not s["sources"] and s.get("confidence") not in UNSOURCED_OK:
                rep.error(f"{w}.sources", "empty (only an `estimate` or `placeholder` may have no source)")
        if "secretary" not in steps:
            rep.error(f"{where}.rungs", "needs the `secretary` rung (the base of the ladder)")
        held = [r for r in LADDER_RUNGS if r in steps]
        for lower, upper in zip(held, held[1:]):
            if date_key(steps[upper]) < date_key(steps[lower]):
                rep.error(f"{where}.rungs", f"`{upper}` ({steps[upper]}) comes before `{lower}` ({steps[lower]})")
        labelled = set()
        for i, lab in items("labels"):
            of = lab.get("of")
            if of not in set(LADDER_RUNGS) | LADDER_POSTS:
                rep.error(f"{where}.labels[{i}].of", f"`{of}` is not a rung or a post")
            key = (of, lab.get("from"))
            if key in labelled:
                rep.error(f"{where}.labels[{i}]", f"`{of}` labelled twice from the same date")
            labelled.add(key)
        for r in held:
            if not any(of == r and frm is None for of, frm in labelled):
                rep.error(f"{where}.labels", f"rung `{r}` has no undated label")
        seen_clubs = set()
        for i, c in items("clubs"):
            w = f"{where}.clubs[{i}]"
            if c.get("club") in seen_clubs:
                rep.error(w, f"club `{c.get('club')}` listed twice")
            seen_clubs.add(c.get("club"))
            if c.get("select") not in (None, "committee", "top-post"):
                rep.error(f"{w}.select", f"`{c.get('select')}` is not `committee` or `top-post`")
            mine = {}
            for j, s in ((j, s) for j, s in enumerate(c.get("rungs") or []) if isinstance(s, dict)):
                of = s.get("of")
                if of not in set(LADDER_RUNGS):
                    rep.error(f"{w}.rungs[{j}].of", f"`{of}` is not one of {list(LADDER_RUNGS)}")
                    continue
                if of in mine:
                    rep.error(f"{w}.rungs[{j}].of", f"`{of}` listed twice")
                    continue
                mine[of] = s.get("from")
                if of not in steps:
                    rep.error(f"{w}.rungs[{j}].of", f"the country has no `{of}` rung")
                elif date_key(s.get("from")) < date_key(steps[of]):
                    rep.error(f"{w}.rungs[{j}].from", f"{s.get('from')} is before the country's `{of}` ({steps[of]})")
                if isinstance(s.get("sources"), list) and not s["sources"] and s.get("confidence") not in UNSOURCED_OK:
                    rep.error(f"{w}.rungs[{j}].sources", "empty (only an `estimate` or `placeholder` may have no source)")
            own = [r for r in LADDER_RUNGS if r in mine]
            for lower, upper in zip(own, own[1:]):
                if date_key(mine[upper]) < date_key(mine[lower]):
                    rep.error(f"{w}.rungs", f"`{upper}` ({mine[upper]}) comes before `{lower}` ({mine[lower]})")
PACK_FILES = {
    "continents.json": ("continent", "continent"), "countries.json": ("country", "country"),
    "professions.json": ("profession", "profession"), "occupations.json": ("occupation", "occupation"),
    "names.json": ("names", None), "authorities.json": ("authority", None), "competitions.json": ("competition", "competition"),
    "clubs.json": ("club", "club"), "grounds.json": ("ground", "ground"), "people.json": ("person", "person"),
    "recruitment/rules.json": ("rule", "rule"), "recruitment/wages.json": ("wage", "wage"),
    "recruitment/origins.json": ("origin", "origin"), "recruitment/origin_clubs.json": ("origin_club", "origin-club"),
    "languages.json": ("language", "language"), "areas.json": ("area", "area"),
    "language_rates.json": ("language_rate", None),
    "injuries.json": ("injury", "injury"),
    "fans.json": ("fan_rule", "fan-rule"),
    "committee/rules.json": ("committee_rule", "committee-rule"),
    "morale/rules.json": ("spirits_rule", "spirits-rule"),
    "inbox/delegation.json": ("delegation_rule", None),
    "help/letter_help.json": ("letter_help", None),
    "discipline/rules.json": ("discipline_rule", "discipline-rule"),
    "discipline/bodies.json": ("discipline_body", "discipline-body"),
    "finances/rules.json": ("finance_rule", "finance-rule"),
    "finances/bank_rate.json": ("bank_rate", None),
    "finances/league_distributions.json": ("league_distribution", None),
    "finances/member_clubs.json": ("member_club", None),
    "economy/money_events.json": ("club_money_event", None),
    "finances/admission.json": ("admission_price", None),
    "finances/gate_shares.json": ("gate_share", None),
    "transfers/markets.json": ("transfer_market", None),
    "transfers/anchors.json": ("transfer_anchor", None),
    "transfers/fee_models.json": ("transfer_fee_model", None),
    "staff/anchors.json": ("staff_anchor", None),
    "currencies.json": ("currency", "currency"),
    "exchange_rates.json": ("exchange_rate", None),
    "price_index.json": ("price_index", None),
    "contracts/advice.json": ("advice_rule", "advice-rule"),
    "health/influenza.json": ("influenza_wave", None),
    "health/tuning.json": ("vice_tuning", None),
    "health/treatments.json": ("treatment_option", None),
    "career/difficulty.json": ("difficulty_mod", None),
    "career/backgrounds.json": ("career_background", None),
    "career/language_use.json": ("language_use", None),
    "career/succession.json": ("succession_rule", None),
    "committee/aims.json": ("aims_rule", None),
    "people/family.json": ("succession_rule", None),
    "politics/blocs.json": ("bloc_rule", None),
    "politics/advisors.json": ("advisor_rule", None),
    "politics/temptations.json": ("temptation", None),
    "politics/consequences.json": ("consequence", None),
    "politics/clean_tools.json": ("clean_tool", None),
    "club/stature.json": ("stature_tuning", None),
    "club/board_traits.json": ("stature_tuning", None),
    "detail/presets.json": ("detail_preset", None),
    "cups/charity_cups.json": ("charity_cup", None),
    "cups/charity_tuning.json": ("charity_tuning", None),
    "training/tuning.json": ("training_tuning", None),
    "travel/tuning.json": ("travel_tuning", None),
    "orders/tuning.json": ("orders_tuning", None),
    "internationals/home_championship.json": ("international_match", None),
    "internationals/competitions.json": ("international_competition", None),
    "internationals/selection.json": ("national_selection", None),
    "internationals/sides.json": ("national_side", None),
    "internationals/capped.json": ("national_capped", None),
    "internationals/lineups.json": ("national_lineup", None),
    "internationals/editions.json": ("tournament_edition", None),
    "internationals/windows.json": ("national_window", None),
    "internationals/posts.json": ("national_posts", None),
    "recruitment/pools.json": ("pool_region", "pool-region"),
    "recruitment/newspapers.json": ("newspaper", "newspaper"), "recruitment/agents.json": ("agent", "agent"),
    "press/papers.json": ("press_paper", "press-paper"),
    "training/activities.json": ("training_activity", "training-activity"),
    "training/intensities.json": ("training_intensity", "training-intensity"),
    "training/plans.json": ("training_plan", "training-plan"),
    "training/weeks.json": ("training_week", "training-week"),
    "training/rules.json": ("training_rule", "training-rule"),
    "training/templates.json": ("training_template", "training-template"),
    "institutions.json": ("institution", "institution"), "club_links.json": ("club_link", "club-link"),
    "places.json": ("place", "place"),
    "officials.json": ("match_official", "match-official"), "official_seasons.json": ("official_season", "official-season"),
    # C2-01 (D73): data only, nothing reads them yet
    "pyramids.json": ("pyramid", "pyramid"), "qualification.json": ("qualification", None),
    # MGR-01 (D73): data only, nothing reads it yet
    "roles/ladder.json": ("role_ladder", None),
}
# a pack file that is gone for good, and where its records went (same list in GameData)
RETIRED_FILES = {
    "finances/gold_premium.json": "ECO-03 moved its records to exchange_rates.json (market `gold-premium`)",
}
SEASON_FILES = {
    "squads.json": ("squad", None), "nationality_modifiers.json": ("nationality_modifier", None),
    "region_modifiers.json": ("region", "region"),
    "results.json": ("result", None),
    "history.json": ("season_history", None),
    "contracts.json": ("contract_band", None),
    "economy.json": ("economy", None),
    # WC66-AID: staging keeps a season's dated club money events here; the builder ships them as economy/money_events.json
    "money_events.json": ("club_money_event", None),
}


def is_int(n) -> bool:
    return isinstance(n, int) and not isinstance(n, bool)


class Report:
    def __init__(self):
        self.errors: list[str] = []
        self.warnings: list[str] = []

    def error(self, where: str, msg: str):
        self.errors.append(f"{where}: {msg}")

    def warn(self, where: str, msg: str):
        self.warnings.append(f"{where}: {msg}")


TEMPTATION_PERSON_FIELDS = {"person", "name", "holder", "official", "who", "people", "persons", "personid", "person_id"}


def check_record(rec, spec_name: str, where: str, rep: Report, refs: list):
    spec = SPECS[spec_name]
    if not isinstance(rec, dict):
        rep.error(where, f"expected an object, got {type(rec).__name__}")
        return
    if spec_name in ("temptation", "consequence", "clean_tool"):  # ASM-21/23: no person field, named in the message
        for k in rec:
            if k.lower() in TEMPTATION_PERSON_FIELDS:
                rep.error(where, f"a {spec_name} names no person (`{k}`)")
    for k in rec:
        if k not in spec:
            rep.error(where, f"unknown field `{k}` (allowed: {', '.join(spec)})")
    for k, (typ, required) in spec.items():
        if k not in rec or rec[k] is None:
            if required:
                rep.error(where, f"missing field `{k}`")
            continue
        check_value(rec[k], typ, f"{where}.{k}", rep, refs)
    id_re = LINK_ID_RE if spec_name in ("club_link", "official_season") else ID_RE
    if "id" in spec and isinstance(rec.get("id"), str) and not id_re.match(rec["id"]):
        rep.error(where, f"bad id `{rec['id']}` (lower-case slug like `preston-north-end`; mods: `author.slug`)")
    if spec_name in SOURCED:
        check_history_sourced(rec, spec_name, where, rep)
    check_rules(rec, spec_name, where, rep)


SOURCED = {"nickname", "club_name", "history_club", "history_person"}


def check_history_sourced(rec: dict, spec_name: str, where: str, rep: Report):
    """H-05: a history fact or text is only as good as its source: `sources` is a non-empty list of http(s) links;
    names and prose are not empty; a period runs forwards."""
    src = rec.get("sources")
    if isinstance(src, list):
        if not src:
            rep.error(f"{where}.sources", "empty (every history fact and text needs a source)")
        for i, u in enumerate(src):
            if isinstance(u, str) and not u.startswith(("http://", "https://")):
                rep.error(f"{where}.sources[{i}]", f"`{u[:40]}` is not a link")
    for field in ("name", "hook", "bio"):
        if isinstance(rec.get(field), str) and not rec[field].strip():
            rep.error(f"{where}.{field}", "empty")
    if spec_name == "history_club" and isinstance(rec.get("history"), list):
        if not rec["history"] or any(isinstance(x, str) and not x.strip() for x in rec["history"]):
            rep.error(f"{where}.history", "needs at least one non-empty paragraph")
    a, b = rec.get("from"), rec.get("to")
    if is_int(a) and is_int(b) and a > b:
        rep.error(where, f"`from` {a} is after `to` {b}")


def check_official_season(rec: dict, where: str, rep: Report):
    """REF-02: the season is `yyyy-yy`; each match date falls inside it (1 Jul to 30 Jun). The role follows the era
    event `ifab-1891-referee-linesmen` (read from era/events.json): `umpire` before its effective day, `linesman` from it;
    a row that breaks it is a warning (a printed role the source disagrees with keeps `printedRole`)."""
    season = rec.get("season")
    if not isinstance(season, str):
        return
    if not OFFICIAL_SEASON_RE.match(season) or int(season[5:]) != (int(season[:4]) + 1) % 100:
        rep.error(f"{where}.season", f"`{season}` is not a season like 1888-89")
        return
    start, role = int(season[:4]), rec.get("role")
    change = official_era_change()
    for i, m in enumerate(rec.get("matches") or []):
        d = m.get("date") if isinstance(m, dict) else None
        if not (isinstance(d, str) and LINK_DATE_RE.match(d) and len(d) == 10):
            continue
        if (int(d[:4]) if int(d[5:7]) >= 7 else int(d[:4]) - 1) != start:
            rep.error(f"{where}.matches[{i}].date", f"{d} is outside the season {season}")
        if change and ((role == "umpire" and d >= change) or (role == "linesman" and d < change))                 and not (isinstance(m, dict) and "era-role-mismatch" in (m.get("flags") or [])):
            rep.warn(f"{where}.matches[{i}]", f"role `{role}` on {d} against the era change {change}")


_OFFICIAL_ERA = []


def official_era_change() -> str | None:
    """The day referee and linesmen replaced referee and umpires (`ifab-1891-referee-linesmen`, era/events.json)."""
    if not _OFFICIAL_ERA:
        found = None
        try:
            for ev in json.loads((REPO_ROOT / "futtoboru-core/src/main/resources/gamedata/core/era/events.json")
                                 .read_text(encoding="utf-8")):
                if ev.get("id") == "ifab-1891-referee-linesmen":
                    found = str(ev.get("effective"))[:10]
        except (OSError, ValueError, AttributeError):
            pass
        _OFFICIAL_ERA.append(found)
    return _OFFICIAL_ERA[0]


def check_ai_club(rec, where: str, rep: Report):
    """W65-10: `stars` (the sourced men a generated squad is built around) only on an `aiOnly` club, each once."""
    if not isinstance(rec, dict) or not rec.get("stars"):
        return
    if rec.get("aiOnly") is not True:
        rep.error(f"{where}.stars", "only an `aiOnly` club lists `stars` (a played club has a squads.json squad)")
    stars = [x for x in rec["stars"] if isinstance(x, str)]
    if len(set(stars)) != len(stars):
        rep.error(f"{where}.stars", "a star is listed twice")


def check_club_link(rec: dict, where: str, rep: Report):
    """DATA-INST: a link names exactly one of `institution` | `person`; years/dates run forwards; strength 0..3; `sources` has a non-empty entry (D14)."""
    held = [k for k in ("institution", "person") if rec.get(k) is not None]
    if len(held) != 1:
        rep.error(where, "a club link needs exactly one of `institution` / `person`")
    for k in ("from", "until"):
        v = rec.get(k)
        if isinstance(v, str) and not LINK_DATE_RE.match(v):
            rep.error(f"{where}.{k}", f"`{v}` is not a year (1878) or a date (1878-05-01)")
    a, b = rec.get("from"), rec.get("until")
    if isinstance(a, str) and isinstance(b, str) and LINK_DATE_RE.match(a) and LINK_DATE_RE.match(b) and b[:4] < a[:4]:
        rep.error(where, f"`until` {b} is before `from` {a}")
    s = rec.get("strength")
    if is_int(s) and not 0 <= s <= 3:
        rep.error(f"{where}.strength", f"{s} is outside 0-3")
    check_link_sources(rec, where, rep)


def check_link_sources(rec: dict, where: str, rep: Report):
    """DATA-INST: no source, no record (D14), whatever the confidence."""
    src = rec.get("sources")
    if isinstance(src, list) and not any(isinstance(x, str) and x.strip() for x in src):
        rep.error(f"{where}.sources", "empty (every institution and link needs a source)")


GROUND_FACTS = {"ground_capacity": "capacity", "ground_work": "places", "ground_record": "attendance",
                "ground_closed": None, "ground_floodlights": None, "ground_tenure": None}


def check_ground_fact(rec: dict, spec_name: str, where: str, rep: Report):
    """GRD-01: a ground history fact has a source, or the `placeholder` confidence (D30); its figure is above 0."""
    src = rec.get("sources")
    if not (isinstance(src, list) and any(isinstance(x, str) and x.strip() for x in src)) \
            and rec.get("confidence") != "placeholder":
        rep.error(where, "needs a source, or confidence `placeholder` (D30)")
    key = GROUND_FACTS[spec_name]
    if key and is_int(rec.get(key)) and rec[key] <= 0:
        rep.error(f"{where}.{key}", "must be more than 0")


def has_source_or_placeholder(rec: dict) -> bool:
    src = rec.get("sources")
    return (isinstance(src, list) and any(isinstance(x, str) and x.strip() for x in src)) \
        or rec.get("confidence") == "placeholder"


def check_place(rec: dict, where: str, rep: Report):
    """PLACE-01: a place has a source or the `placeholder` confidence (D30), so has each population figure; the years
    run strictly forwards; a population is more than 0; lat/lon are inside the globe."""
    if not has_source_or_placeholder(rec):
        rep.error(where, "needs a source, or confidence `placeholder` (D30)")
    prev = None
    for i, e in enumerate(rec.get("population") or []):
        if not isinstance(e, dict):
            continue
        w = f"{where}.population[{i}]"
        if not has_source_or_placeholder(e):
            rep.error(w, "needs a source, or confidence `placeholder` (D30)")
        if is_int(e.get("population")) and e["population"] <= 0:
            rep.error(f"{w}.population", "must be more than 0")
        y = e.get("year")
        if is_int(y):
            if not 1000 <= y <= 2100:
                rep.error(f"{w}.year", f"{y} is outside 1000-2100")
            if prev is not None and y <= prev:
                rep.error(f"{w}.year", f"{y} is not after the entry before (years must be strictly rising)")
            prev = y
    for k, lim in (("lat", 90), ("lon", 180)):
        v = rec.get(k)
        if isinstance(v, (int, float)) and not isinstance(v, bool) and not -lim <= v <= lim:
            rep.error(f"{where}.{k}", f"{v} is outside -{lim}..{lim}")


def check_ground_history(rec: dict, where: str, rep: Report):
    """GRD-01: seasons and dates of one ground run forwards (works in order, nothing before it opened, closure after
    the works and the record gate); a successor is another ground (that it exists is the reference check)."""
    prev = None
    for i, c in enumerate(rec.get("capacityHistory") or []):
        f = c.get("from") if isinstance(c, dict) else None
        if is_int(f):
            if prev is not None and f <= prev:
                rep.error(f"{where}.capacityHistory[{i}].from", f"{f} is not after the entry before (seasons must be in order)")
            prev = f
    opened = rec.get("opened") if is_int(rec.get("opened")) else None

    def ok(d):
        return isinstance(d, str) and DATE_RE.match(d)

    last = None
    for i, w in enumerate(rec.get("works") or []):
        d = w.get("date") if isinstance(w, dict) else None
        if not ok(d):
            continue
        if last is not None and d < last:
            rep.error(f"{where}.works[{i}].date", f"`{d}` is before the work before it (`{last}`)")
        last = max(last, d) if last else d
        if opened is not None and int(d[:4]) < opened:
            rep.error(f"{where}.works[{i}].date", f"`{d}` is before the ground opened ({opened})")
    gate = rec.get("recordGate")
    gd = gate.get("date") if isinstance(gate, dict) else None
    if ok(gd):
        last = gd if last is None or gd > last else last
        if opened is not None and int(gd[:4]) < opened:
            rep.error(f"{where}.recordGate.date", f"`{gd}` is before the ground opened ({opened})")
    closed = rec.get("closed")
    cd = closed.get("date") if isinstance(closed, dict) else None
    if ok(cd):
        if last is not None and cd[:4] < last[:4]:
            rep.error(f"{where}.closed.date", f"`{cd}` is before the works or record gate (`{last}`)")
        if opened is not None and int(cd[:4]) < opened:
            rep.error(f"{where}.closed.date", f"`{cd}` is before the ground opened ({opened})")
        if isinstance(rec.get("id"), str) and rec["id"].lower() == str(closed.get("successor", "")).lower():
            rep.error(f"{where}.closed.successor", "a ground can't succeed itself")


def season_start(v) -> int | None:
    """C2-01: the start year of a season key (`1888-89`, `1899-1900`, `1891`), or None when it is not one."""
    m = SEASON_KEY_RE.match(v) if isinstance(v, str) else None
    if not m:
        return None
    start, end = int(m.group(1)), m.group(3)
    if end is not None and int(end) != ((start + 1) % 100 if len(end) == 2 else start + 1):
        return None
    return start


# move kind -> fields it needs (any one of each tuple)
MOVE_NEEDS = {"auto": [("count", "perGroup")], "testMatches": [("pairs",)], "playoff": [("places",)],
              "promocion": [("upperPlaces",), ("lowerPlaces",)], "round": [("groupSize",), ("count",)],
              "reElection": [("count",), ("body",)], "election": [("body",)], "averages": [("seasons",)],
              "assign": [("by",)], "closed": [], "expand": [("targetSize",)],
              # FIX-NAC67-E: a reclassification stage (the AFA's Reclasificatorio)
              "reclassification": [("competition",), ("count",), ("upperPlaces",), ("lowerPlaces",)]}
COMPETITIONS_V2_SPECS = {"pyramid", "pyramid_level", "pyramid_link", "pyramid_move", "competition_format",
                         "competition_entry", "table_block", "stage_block", "qualification", "qualification_edge",
                         "entry_exempt", "tie_block", "cup_structure", "structure_stage", "structure_exempt",
                         "structure_opt_in", "division_formation", "division_lapse", "depth_block"}
POSITIVE_FIELDS = ("count", "perGroup", "pairs", "groupSize", "qualify", "seasons", "minSeasons", "chairs",
                   "targetSize", "level", "lower", "upper", "groups", "perAssociation", "qualifyingRounds",
                   "properClubs", "minimumClubs")


def check_competitions_v2(rec: dict, spec_name: str, where: str, rep: Report):
    """C2-01 (COMPETITIONS_V2 §2): what the field specs of pyramids, format blocks and qualification edges can't say
    (same checks in GameData)."""
    a, b = season_start(rec.get("from")), season_start(rec.get("until"))
    if a is not None and b is not None and b < a:
        rep.error(f"{where}.until", f"`{rec['until']}` is before `{rec['from']}`")
    if spec_name in ("pyramid", "qualification"):
        if isinstance(rec.get("sources"), list) and not rec["sources"] and rec.get("confidence") not in UNSOURCED_OK:
            rep.error(f"{where}.sources", "empty (only an `estimate` or `placeholder` may have no source)")
    for k in POSITIVE_FIELDS:
        if is_int(rec.get(k)) and rec[k] < 1:
            rep.error(f"{where}.{k}", f"{rec[k]} must be 1 or more")
    if is_int(rec.get("legs")) and rec["legs"] not in (1, 2):
        rep.error(f"{where}.legs", f"{rec['legs']} is not 1 or 2")
    tie = rec.get("tie") if isinstance(rec.get("tie"), list) else []
    if "AGGREGATE" in tie and rec.get("legs") != 2:
        rep.error(f"{where}.tie", "`AGGREGATE` needs `legs: 2`")
    if spec_name == "pyramid":
        levels = {lv.get("level") for lv in rec.get("levels") or [] if isinstance(lv, dict)}
        for i, ln in enumerate(rec.get("links") or []):
            if not isinstance(ln, dict):
                continue
            for k in ("upper", "lower"):
                if is_int(ln.get(k)) and ln[k] not in levels:
                    rep.error(f"{where}.links[{i}].{k}", f"level {ln[k]} is not in `levels`")
    elif spec_name == "pyramid_link":
        if not any(rec.get(k) for k in ("up", "down", "exit")):
            rep.error(where, "a link needs at least one of `up` / `down` / `exit`")
        if (rec.get("up") or rec.get("down")) and not is_int(rec.get("upper")):
            rep.error(where, "`up` / `down` need the `upper` level")
        if is_int(rec.get("upper")) and is_int(rec.get("lower")) and rec["upper"] >= rec["lower"]:
            rep.error(where, f"`upper` {rec['upper']} must be above (smaller than) `lower` {rec['lower']}")
    elif spec_name == "pyramid_move":
        for need in MOVE_NEEDS.get(rec.get("kind"), []):
            if not any(rec.get(k) is not None for k in need):
                rep.error(where, f"a `{rec['kind']}` move needs `{'` or `'.join(need)}`")
    elif spec_name == "table_block":
        pts = rec.get("points")
        if isinstance(pts, list) and (len(pts) != 3 or not all(is_int(x) for x in pts)):
            rep.error(f"{where}.points", "expected three whole numbers: win, draw, loss")
        order = rec.get("order")
        if isinstance(order, list) and order and order[0] != "POINTS":
            rep.error(f"{where}.order", "the order starts with `POINTS`")
    elif spec_name == "stage_block":
        kind, rounds = rec.get("kind"), rec.get("rounds")
        if kind == "knockout" and rounds is None:
            rep.error(where, "a `knockout` stage needs `rounds`")
        if kind == "bracket" and not rec.get("draws"):  # ARG67-28
            rep.error(where, "a `bracket` stage needs `draws` (one per stage)")
        if isinstance(rounds, str) and not ROUNDS_RE.match(rounds):
            rep.error(f"{where}.rounds", f"`{rounds}` is not a round or range (Q1.., 1.., QF, SF, F; e.g. `1-SF`)")
        if kind == "groups":
            for k in ("groupSize", "qualify"):
                if rec.get(k) is None:
                    rep.error(where, f"a `groups` stage needs `{k}`")
    elif spec_name == "tie_block":  # C2-11
        rounds = rec.get("rounds")
        if isinstance(rounds, str) and not ROUNDS_RE.match(rounds):
            rep.error(f"{where}.rounds", f"`{rounds}` is not a round or range (Q1.., 1.., QF, SF, F; e.g. `1-SF`)")
        if rec.get("awayGoalsFrom") is not None and "AWAY_GOALS" not in tie:
            rep.error(f"{where}.awayGoalsFrom", "`awayGoalsFrom` without `AWAY_GOALS` in `tie`")
    elif spec_name in ("structure_stage", "structure_exempt"):  # C2-11
        key = "rounds" if spec_name == "structure_stage" else "round"
        r = rec.get(key)
        if isinstance(r, str) and not ROUNDS_RE.match(r):
            rep.error(f"{where}.{key}", f"`{r}` is not a round or range (Q1.., 1.., QF, SF, F)")
        if spec_name == "structure_stage" and rec.get("kind") == "groups":  # C2-12
            for k in ("groupSize", "qualify"):
                if rec.get(k) is None:
                    rep.error(where, f"a `groups` stage needs `{k}`")
            then = rec.get("then")
            if isinstance(then, str) and (not ROUNDS_RE.match(then) or then == "G"):
                rep.error(f"{where}.then", f"`{then}` is not a knockout round (1.., QF, SF, F)")
        elif spec_name == "structure_stage" and r == "G":
            rep.error(f"{where}.rounds", "round `G` is a `groups` stage's: give `kind: groups`")
        if spec_name == "structure_exempt":
            named = [k for k in ("level", "league", "who") if rec.get(k) is not None]
            if len(named) != 1:
                rep.error(where, "an `exemptRound` rule names exactly one of `level` / `league` / `who`")
    elif spec_name == "entry_exempt":
        r = rec.get("round")
        if isinstance(r, str) and not ROUNDS_RE.match(r):
            rep.error(f"{where}.round", f"`{r}` is not a round (Q1.., 1.., QF, SF, F)")
        if rec.get("who") == "level" and rec.get("level") is None:
            rep.error(where, "`who: level` needs `level`")
    elif spec_name == "qualification_edge":
        src = rec.get("source")
        scopes = [k for k in ("competition", "pyramid", "topFlights") if rec.get(k) not in (None, False)]
        if src == "LEAGUE_PLACE":
            if len(scopes) != 1:
                rep.error(where, "a `LEAGUE_PLACE` edge names exactly one of `competition` / `pyramid` / `topFlights`")
            if not rec.get("places"):
                rep.error(where, "a `LEAGUE_PLACE` edge needs `places`")
            if rec.get("pyramid") is not None and rec.get("level") is None:
                rep.error(where, "a `LEAGUE_PLACE` edge on a pyramid needs `level`")
        elif src in ("CUP_WINNER", "CUP_RUNNER_UP_IF_DOUBLE") and rec.get("competition") is None:
            rep.error(where, f"a `{src}` edge needs `competition`")
        elif src in ("CHAMPION", "RUNNER_UP"):  # CONT-05: a league's place 1 / 2
            if (rec.get("competition") is None) == (rec.get("pyramid") is None):
                rep.error(where, f"a `{src}` edge names exactly one of `competition` / `pyramid`")
            if rec.get("pyramid") is not None and rec.get("level") is None:
                rep.error(where, f"a `{src}` edge on a pyramid needs `level`")
        elif src == "WINNER_OF" and rec.get("competition") is None:
            rep.error(where, "a `WINNER_OF` edge needs `competition`")
        elif src == "WITHDRAWAL" and not rec.get("clubs") and rec.get("competition") is None:
            rep.error(where, "a `WITHDRAWAL` edge names `clubs` or a `competition`")
        elif src == "INVITATION":  # CONT-06: named clubs, or a city list read down one table
            if not rec.get("clubs") and not rec.get("cities"):
                rep.error(where, "an `INVITATION` edge names `clubs` or `cities`")
            if rec.get("cities") and (rec.get("competition") is None) == (rec.get("pyramid") is None):
                rep.error(where, "an `INVITATION` edge with `cities` names exactly one of `competition` / `pyramid`")
        elif src == "REGIONAL":  # CONT-06
            if rec.get("country") is None:
                rep.error(where, "a `REGIONAL` edge needs `country`")
            if rec.get("competition") is not None and rec.get("pyramid") is not None:
                rep.error(where, "a `REGIONAL` edge names at most one of `competition` / `pyramid`")
        elif src == "FIXED":  # ARG67-12: named clubs, or a league's clubs at its places
            if not rec.get("clubs") and not _table_entrants(rec):
                rep.error(where, "a `FIXED` edge names `clubs` or one table (`competition` / `pyramid` + `level`) with `places`")
        elif src == "PLAYOFF" and _mini_playoff(rec):  # ARG67-23: a mini-tournament's winner; its block decides
            pass
        elif src == "PLAYOFF":  # ARG67-12: two entrants and a rule for a level match
            if rec.get("tieRule") is None:
                rep.error(where, "a `PLAYOFF` edge needs `tieRule`")
            if len(rec.get("clubs") or []) < 2 and not (len(rec.get("clubs") or []) == 1 and isinstance(rec.get("count"), int) and rec["count"] >= 2) and not (_table_entrants(rec) and len(rec.get("places") or []) >= 2):
                rep.error(where, "a `PLAYOFF` edge names at least two `clubs`, or a table's at least two `places`")
        elif src == "PYRAMID" and rec.get("pyramid") is None:
            rep.error(where, "a `PYRAMID` edge needs `pyramid`")
        elif src == "STAGE" and rec.get("stage") is None:
            rep.error(where, "a `STAGE` edge needs `stage`")
        stage, rnd = rec.get("stage"), rec.get("round")  # C2-13
        if isinstance(stage, str) and not STAGE_RE.match(stage):
            rep.error(f"{where}.stage", f"`{stage}` is not a stage (L16 = the last sixteen, QF, SF, F, GW = group winners, GA.. = a group, K1.. = a bracket's entry stage)")
        if isinstance(rnd, str) and (not ROUNDS_RE.match(rnd) or "-" in rnd or rnd == "G"):
            rep.error(f"{where}.round", f"`{rnd}` is not a round (Q1.., 1.., QF, SF, F)")
        if rec.get("fill") and src != "LEAGUE_PLACE":
            rep.error(f"{where}.fill", "`fill` is a `LEAGUE_PLACE` edge's")
        if rec.get("perSection") and (src != "LEAGUE_PLACE" or rec.get("fill")):
            rep.error(f"{where}.perSection", "`perSection` is a `LEAGUE_PLACE` edge's, without `fill`")
        if rec.get("season") is not None and src != "LEAGUE_PLACE" and not (src == "PLAYOFF" and _mini_playoff(rec)):
            rep.error(f"{where}.season", "`season` is a `LEAGUE_PLACE` edge's (or a mini-tournament `PLAYOFF`'s)")
        if (rec.get("tieRule") is not None or rec.get("venue") is not None) and src != "PLAYOFF":
            rep.error(f"{where}.tieRule", "`tieRule` and `venue` are a `PLAYOFF` edge's")


def _mini_playoff(rec) -> bool:
    """ARG67-23: a `PLAYOFF` edge read from a league mini-tournament: a `competition`, no table places, no pyramid."""
    return rec.get("competition") is not None and not rec.get("places") and rec.get("pyramid") is None


def _table_entrants(rec) -> bool:
    """ARG67-12: an edge that reads one table at its places (a pyramid also names its level)."""
    if not rec.get("places") or (rec.get("competition") is None) == (rec.get("pyramid") is None):
        return False
    return rec.get("pyramid") is None or rec.get("level") is not None


def check_calendar_bodies(seasons: dict, authority_rows, rep: Report):
    """ARG67-04: a `countryCalendars` entry's `body` names a regional body (authorities.json, `kind: regional`) of
    the entry's country; its divisions play on that calendar (cross-file, so here and not in GameData)."""
    rows = {r["id"]: r for r in authority_rows if isinstance(r, dict) and isinstance(r.get("id"), str)}
    for sid, season in seasons.items():
        for i, cal in enumerate((season or {}).get("countryCalendars") or []):
            body = cal.get("body") if isinstance(cal, dict) else None
            if body is None:
                continue
            where = f"seasons/{sid}/season.json.countryCalendars[{i}].body"
            row = rows.get(body)
            if row is None or row.get("kind") != "regional":
                rep.error(where, f"`{body}` is not a regional body of authorities.json")
            elif cal.get("country") is not None and cal.get("country") != row.get("country"):
                rep.error(where, f"`{body}` is not a body of `{cal.get('country')}`")


def check_pyramid_bodies(pyramids, authority_ids: set, rep: Report, authority_rows=()):
    """C2-01: a pyramid's `body` (and a move's) is an authorities.json id (cross-file, so here and not in GameData).
    ARG67-03: one pyramid per body, the body's country, and a regional body's levels inside its life."""
    rows = {r["id"]: r for r in authority_rows if isinstance(r, dict) and isinstance(r.get("id"), str)}
    owner = {}
    for recs, where in pyramids:
        for i, p in enumerate(recs):
            body = p.get("body") if isinstance(p, dict) else None
            row = rows.get(body)
            if row is None:
                continue
            w = f"{where}[{i}]"
            if body in owner and owner[body] != p.get("id"):
                rep.error(f"{w}.body", f"`{body}` already has the pyramid `{owner[body]}` (one pyramid per body)")
            owner.setdefault(body, p.get("id"))
            if p.get("country") != row.get("country"):
                rep.error(f"{w}.country", f"`{p.get('country')}` is not the country of `{body}` ({row.get('country')})")
            if row.get("kind") == "regional":
                born, died = str(row.get("founded") or "")[:4], str(row.get("dissolved") or "")[:4]
                for j, lv in enumerate(p.get("levels") or []):
                    a, b = season_start(lv.get("from")), season_start(lv.get("until"))
                    if a is not None and born.isdigit() and a < int(born):
                        rep.error(f"{w}.levels[{j}].from", f"{lv['from']} is before `{body}` was founded ({born})")
                    if a is not None and died.isdigit() and a > int(died):
                        rep.error(f"{w}.levels[{j}].from", f"{lv['from']} is after `{body}` was dissolved ({died})")
                    if b is not None and died.isdigit() and b > int(died):
                        rep.error(f"{w}.levels[{j}].until", f"{lv['until']} is after `{body}` was dissolved ({died})")
    for recs, where in pyramids:
        for i, p in enumerate(recs):
            if not isinstance(p, dict):
                continue
            bodies = [(f"{where}[{i}].body", p.get("body"))]
            for j, ln in enumerate(p.get("links") or []):
                for side in ("up", "down", "exit"):
                    for k, m in enumerate((ln.get(side) or []) if isinstance(ln, dict) else []):
                        if isinstance(m, dict) and "body" in m:
                            bodies.append((f"{where}[{i}].links[{j}].{side}[{k}].body", m["body"]))
            for w, b in bodies:
                if isinstance(b, str) and b not in authority_ids:
                    rep.error(w, f"`{b}` is not in authorities.json")
def _dated(v) -> bool:
    return isinstance(v, str) and bool(DATE_RE.match(v))


def check_country_dates(rec: dict, where: str, rep: Report):
    """W65-01: a dated state runs forwards (`from` <= `until`), never succeeds itself, and its names by date are
    in order (each `from` after the one before, inside the state's own dates, `until` not before `from`).
    Partial dates compare as text: `1949` sorts before `1949-05-23`."""
    start, end = rec.get("from"), rec.get("until")
    if _dated(start) and _dated(end) and start > end:
        rep.error(where, f"`from` {start} is after `until` {end}")
    succ = rec.get("successors")
    if isinstance(succ, list) and isinstance(rec.get("id"), str):
        if rec["id"].lower() in [str(x).lower() for x in succ]:
            rep.error(f"{where}.successors", "a country can't succeed itself")
        dup = sorted({x for x in succ if succ.count(x) > 1})
        if dup:
            rep.error(f"{where}.successors", f"named twice: {', '.join(map(str, dup))}")
    last = None
    for i, n in enumerate(rec.get("nameHistory") or []):
        if not isinstance(n, dict):
            continue
        f, u, w = n.get("from"), n.get("until"), f"{where}.nameHistory[{i}]"
        if not _dated(f):
            continue
        if last is not None and f <= last:
            rep.error(f"{w}.from", f"{f} is not after the name before ({last}): names run oldest first")
        last = f
        if _dated(u) and f > u:
            rep.error(w, f"`from` {f} is after `until` {u}")
        if _dated(start) and f < start:
            rep.error(f"{w}.from", f"{f} is before the country's `from` {start}")
        if _dated(end) and f > end:
            rep.error(f"{w}.from", f"{f} is after the country's `until` {end}")
        if isinstance(n.get("name"), str) and not n["name"].strip():
            rep.error(f"{w}.name", "empty")
    check_country_memberships(rec, where, rep)


def check_authority_names(rec: dict, where: str, rep: Report):
    """ARG67-03: a body's `nameHistory` runs oldest first, `until` not before `from`, inside the body's life
    (`founded` .. `dissolved`; dates compare as text, a partial date against the same prefix). Same in Java GameData."""
    start = str(rec.get("founded") or "")[:10]
    end = str(rec.get("dissolved") or "")[:10]
    last = None
    for i, n in enumerate(rec.get("nameHistory") or []):
        if not isinstance(n, dict) or not _dated(n.get("from")):
            continue
        f, u, w = n["from"], n.get("until"), f"{where}.nameHistory[{i}]"
        if last is not None and f <= last:
            rep.error(f"{w}.from", f"{f} is not after the name before ({last}): names run oldest first")
        last = f
        if _dated(u) and f > u:
            rep.error(w, f"`from` {f} is after `until` {u}")
        if start and f < start[:len(f)]:
            rep.error(f"{w}.from", f"{f} is before the body was founded ({start})")
        if end and f > end[:len(f)]:
            rep.error(f"{w}.from", f"{f} is after the body was dissolved ({end})")
        if isinstance(n.get("name"), str) and not n["name"].strip():
            rep.error(f"{w}.name", "empty")


def check_club_states(rec: dict, where: str, rep: Report):
    """W65-15: a club's `stateHistory` spells run oldest first without overlap and each `until` is not before its
    `from` (dates compare as text; same as Java GameData.checkClubStates). That each spell's state stood for the
    club's country is checked across files (`check_club_state_countries`)."""
    last_until, is_open = None, False
    for i, s in enumerate(rec.get("stateHistory") or []):
        if not isinstance(s, dict):
            continue
        w = f"{where}.stateHistory[{i}]"
        f = s.get("from") if _dated(s.get("from")) else None
        u = s.get("until") if _dated(s.get("until")) else None
        if f and u and f > u:
            rep.error(w, f"`from` {f} is after `until` {u}")
        if i > 0 and (is_open or f is None or (last_until is not None and f <= last_until)):
            rep.error(f"{w}.from", "overlaps the spell before: spells run oldest first")
        is_open, last_until = u is None, u


def check_club_state_countries(clubs, countries, rep: Report):
    """W65-15: a `stateHistory` spell names the club's own country or a dated state that lists it among its
    `successors` (East Germany for a German club)."""
    succ = {}
    for recs, _ in countries:
        for c in recs:
            if isinstance(c, dict) and isinstance(c.get("id"), str):
                succ[c["id"]] = set(c.get("successors") or [])
    for club in clubs:
        own = club.get("country")
        for i, s in enumerate(club.get("stateHistory") or []):
            st = s.get("country") if isinstance(s, dict) else None
            if isinstance(st, str) and st != own and st in succ and own not in succ[st]:
                rep.error(f"club `{club.get('id')}`.stateHistory[{i}].country",
                          f"`{st}` does not list `{own}` among its successors")


def check_country_memberships(rec: dict, where: str, rep: Report):
    """W65-03: a country's spells in one body run oldest first and never overlap (a partial `until` covers its whole
    year or month), each `until` is not before its `from`, and every spell lies inside the state's own dates. That the
    body is an authorities.json id founded by then is checked across files (`check_membership_bodies`)."""
    start, end = rec.get("from"), rec.get("until")
    last: dict = {}  # body -> the previous spell's until ("" = still open)
    for i, m in enumerate(rec.get("memberships") or []):
        if not isinstance(m, dict) or not _dated(m.get("from")):
            continue
        b, f, u, w = m.get("body"), m["from"], m.get("until"), f"{where}.memberships[{i}]"
        if _dated(u) and f > u:
            rep.error(w, f"`from` {f} is after `until` {u}")
        if b in last:
            prev = last[b]
            if prev == "" or f <= prev or f.startswith(prev):
                rep.error(f"{w}.from", f"{f} overlaps the spell before in `{b}` (until {prev or 'open'}): "
                                       "spells run oldest first")
        last[b] = u if _dated(u) else ""
        if _dated(start) and f < start:
            rep.error(f"{w}.from", f"{f} is before the country's `from` {start}")
        if _dated(end) and (not _dated(u) or u > end):
            rep.error(f"{w}.until", f"runs past the country's `until` {end}")


def check_membership_bodies(countries, authorities, rep: Report):
    """W65-03: every membership `body` is an authorities.json id, and no spell starts before the body was founded."""
    founded = {a["id"]: str(a.get("founded", ""))[:10] for a in authorities
               if isinstance(a, dict) and isinstance(a.get("id"), str)}
    for recs, where in countries:
        for i, c in enumerate(recs):
            for j, m in enumerate((c.get("memberships") or []) if isinstance(c, dict) else []):
                if not isinstance(m, dict) or not isinstance(m.get("body"), str):
                    continue
                w = f"{where}[{i}].memberships[{j}]"
                if m["body"] not in founded:
                    rep.error(f"{w}.body", f"`{m['body']}` is not in authorities.json")
                elif _dated(m.get("from")) and _dated(founded[m["body"]]) \
                        and m["from"] < founded[m["body"]][:len(m["from"])]:
                    rep.error(f"{w}.from", f"{m['from']} is before `{m['body']}` was founded ({founded[m['body']]})")


def membership_on(rec: dict, body: str, day: str) -> bool:
    """W65-03: true when the country's association was in `body` on `day` (same rule as Java Bodies.memberOn)."""
    for m in rec.get("memberships") or []:
        f, u = m.get("from"), m.get("until")
        if m.get("body") == body and f <= day and (u is None or day <= u or day.startswith(u)):
            return True
    return False


def country_name_on(rec: dict, day: str) -> str:
    """W65-01: the name a country bore on `day` (yyyy, yyyy-mm or yyyy-mm-dd): the latest `nameHistory` entry whose
    `from` is on or before it and whose `until` (when given) is not before it; else the record's `name`.
    A partial `day` is compared as text, so `1949` is before an entry from `1949-05-23`."""
    best = None
    for n in rec.get("nameHistory") or []:
        f, u = n.get("from"), n.get("until")
        if isinstance(f, str) and f <= day and (not isinstance(u, str) or day <= u or day.startswith(u)):
            if best is None or f >= best["from"]:
                best = n
    return best["name"] if best else rec.get("name", "")


def check_rules(rec: dict, spec_name: str, where: str, rep: Report):
    """P2-14: what a field spec can't say about the calendar and neutral grounds (same checks in GameData)."""
    if spec_name in GROUND_FACTS:
        check_ground_fact(rec, spec_name, where, rep)
    elif spec_name == "ground":
        check_ground_history(rec, where, rep)
    elif spec_name == "day_rule":
        anchors = [k for k in ("onOrAfter", "onOrBefore") if rec.get(k) is not None]
        if len(anchors) != 1:
            rep.error(where, "a date rule needs exactly one of `onOrAfter` / `onOrBefore`")
    elif spec_name == "place":
        check_place(rec, where, rep)
    elif spec_name in ("currency", "redenomination", "country"):
        check_currency_rules(rec, spec_name, where, rep)
        if spec_name == "country":  # W65-01 dates and ECO-01 money both check a country row
            check_country_dates(rec, where, rep)
    elif spec_name == "club":
        check_club_states(rec, where, rep)
    elif spec_name == "authority":
        check_authority_names(rec, where, rep)
    elif spec_name in COMPETITIONS_V2_SPECS:
        check_competitions_v2(rec, spec_name, where, rep)
    elif spec_name in LADDER_SPECS:
        check_role_ladder(rec, spec_name, where, rep)
    elif spec_name in ("institution", "match_official"):
        check_link_sources(rec, where, rep)
    elif spec_name == "official_season":
        check_link_sources(rec, where, rep)
        check_official_season(rec, where, rep)
    elif spec_name == "club_link":
        check_club_link(rec, where, rep)
    elif spec_name == "calendar_cup":
        for k, low in (("daysBetweenRounds", 1), ("maxEarlyRounds", 0), ("drawDaysAfterRound", 0)):
            v = rec.get(k)
            if isinstance(v, int) and not isinstance(v, bool) and not low <= v <= 60:
                rep.error(f"{where}.{k}", f"{v} is outside {low}-60")
    elif spec_name == "cup_format":
        q, pc = rec.get("qualifyingRounds"), rec.get("properClubs")
        if is_int(q) and not 0 <= q <= 10:
            rep.error(f"{where}.qualifyingRounds", f"{q} is outside 0-10")
        if is_int(pc) and (pc < 2 or pc & (pc - 1)):
            rep.error(f"{where}.properClubs", f"{pc} is not a power of two (the first round proper is a knockout)")
        days = rec.get("qualifyingDays")
        if isinstance(days, list):
            if is_int(q) and len(days) != q:
                rep.error(f"{where}.qualifyingDays", f"{len(days)} days for {q} qualifying rounds")
            for d in days:
                if not (isinstance(d, str) and re.fullmatch(r"\d{4}-\d{2}-\d{2}", d)):
                    rep.error(f"{where}.qualifyingDays", f"`{d}` is not a date (YYYY-MM-DD)")
            if days != sorted(days):
                rep.error(f"{where}.qualifyingDays", "the days are not in order")
        for i, e in enumerate(rec.get("qualifyingEntry") or []):
            r = e.get("round") if isinstance(e, dict) else None
            if isinstance(r, str) and not re.fullmatch(r"[RQ][1-9]\d*", r):
                rep.error(f"{where}.qualifyingEntry[{i}].round", f"`{r}` is not a round (Q1.., R1..)")
    elif spec_name == "season_history":
        adj = rec.get("kind") == "adjustment"
        if adj:
            if not (isinstance(rec.get("clubs"), list) and len(rec["clubs"]) == 1):
                rep.error(f"{where}.clubs", "an `adjustment` names exactly one club")
            if not isinstance(rec.get("edition"), str):
                rep.error(f"{where}.edition", "an `adjustment` names its edition")
            if not is_int(rec.get("points")) or rec.get("points") == 0:
                rep.error(f"{where}.points", "an `adjustment` needs a non-zero whole `points` (signed)")
        elif "edition" in rec or "points" in rec:
            rep.error(where, "`edition`/`points` belong to kind `adjustment` only")
    elif spec_name == "cup_exempt":
        c = rec.get("count")
        if is_int(c) and c < 0:
            rep.error(f"{where}.count", "must be 0 or more")
        r = rec.get("round")
        if isinstance(r, str) and not re.fullmatch(r"[RQ][1-9]\d*|quarter-final|semi-final|final", r):
            rep.error(f"{where}.round", f"`{r}` is not a round (R1.., Q1.., quarter-final, semi-final, final)")
    elif spec_name == "calendar":
        cups = [c.get("competition") for c in rec.get("cups") or [] if isinstance(c, dict)]
        for c, n in Counter(cups).items():
            if n > 1:
                rep.error(f"{where}.cups", f"`{c}` has {n} calendars")
    elif spec_name == "neutral_venues":
        rounds = [r.get("round") for r in rec.get("rounds") or [] if isinstance(r, dict)]
        for r, n in Counter(rounds).items():
            if n > 1:
                rep.error(f"{where}.rounds", f"`{r}` listed {n} times")
        for i, r in enumerate(rec.get("rounds") or []):
            if isinstance(r, dict) and isinstance(r.get("grounds"), list) and not r["grounds"]:
                rep.error(f"{where}.rounds[{i}].grounds", "a neutral round needs at least one ground")


def check_value(v, typ: str, where: str, rep: Report, refs: list):
    def bad(expected):
        rep.error(where, f"expected {expected}, got {json.dumps(v, ensure_ascii=False)[:60]}")

    if typ == "str":
        isinstance(v, str) or bad("text")
    elif typ == "int":
        (isinstance(v, int) and not isinstance(v, bool)) or bad("a whole number")
    elif typ == "num":
        (isinstance(v, (int, float)) and not isinstance(v, bool)) or bad("a number")
    elif typ == "numornone":  # WAGE-NOCAP: a number, or the word "none" (no maximum at all)
        (v == "none" or isinstance(v, (int, float)) and not isinstance(v, bool)) or bad('a number or "none"')
    elif typ == "bool":
        isinstance(v, bool) or bad("true/false")
    elif typ == "date":
        (isinstance(v, str) and DATE_RE.match(v)) or bad("a date yyyy, yyyy-mm or yyyy-mm-dd")
    elif typ == "datetime":
        (isinstance(v, str) and DATETIME_RE.match(v)) or bad("a date-time yyyy-mm-ddThh:mm:ss")
    elif typ == "strs":
        (isinstance(v, list) and all(isinstance(x, str) for x in v)) or bad("a list of texts")
    elif typ == "nums":
        (isinstance(v, list) and all(is_num(x) for x in v)) or bad("a list of numbers")
    elif typ.startswith("enums:"):
        if not (isinstance(v, list) and all(isinstance(x, str) for x in v)):
            return bad("a list of texts")
        for x in v:
            if x not in ENUMS[typ[6:]]:
                rep.error(where, f"`{x}` is not one of {sorted(ENUMS[typ[6:]])}")
    elif typ.startswith("shares:"):
        if not isinstance(v, dict):
            return bad("an object of id -> share")
        for k, x in v.items():
            refs.append((typ[7:], k, f"{where}.{k}"))
            if not is_num(x) or not 0 <= x <= 1:
                rep.error(f"{where}.{k}", "expected a share between 0 and 1")
    elif typ == "monthday":
        is_monthday(v) or bad("a month-day MM-DD")
    elif typ == "seasonkey":
        season_start(v) is not None or bad("a season key like 1888-89, 1899-1900 or 1891")
    elif typ == "monthdays":
        (isinstance(v, list) and all(is_monthday(x) for x in v)) or bad("a list of month-days MM-DD")
    elif typ == "weights":
        # RG-1a: an object name -> whole-number weight >= 1
        if not isinstance(v, dict) or not v:
            return bad("a non-empty object of name -> weight")
        for k, x in v.items():
            if not k.strip():
                rep.error(where, "empty name")
            elif not isinstance(x, int) or isinstance(x, bool) or x < 1:
                rep.error(f"{where}.{k}", "expected a whole number >= 1")
    elif typ == "attrs":
        if not isinstance(v, dict):
            return bad("an object of attribute numbers")
        for k, x in v.items():
            if k not in ATTRS:
                rep.error(where, f"unknown attribute `{k}`")
            elif not isinstance(x, (int, float)) or isinstance(x, bool):
                rep.error(f"{where}.{k}", "expected a number")
    elif typ.startswith("enum:"):
        url_ok = typ[5:] in URL_ENUMS and isinstance(v, str) and re.match(r"https?://\S+$", v)
        url_ok or v in ENUMS[typ[5:]] or bad(f"one of {sorted(ENUMS[typ[5:]])}"
                                             + (" or an http(s) link" if typ[5:] in URL_ENUMS else ""))
    elif typ.startswith("ref:"):
        isinstance(v, str) and refs.append((typ[4:], v, where)) or (not isinstance(v, str) and bad("an id"))
    elif typ.startswith("refs:") or typ.startswith("refs?:"):
        if not (isinstance(v, list) and all(isinstance(x, str) for x in v)):
            return bad("a list of ids")
        kind = typ[5:] if typ.startswith("refs:") else typ[6:] + "?"  # FOUND-DIV3: "club?" = soft (a warning)
        for i, x in enumerate(v):
            refs.append((kind, x, f"{where}[{i}]"))
        for x, n in Counter(v).items():
            if n > 1:
                rep.error(where, f"`{x}` listed {n} times")
    elif typ == "any":
        pass
    elif typ.startswith("obj:"):
        check_record(v, typ[4:], where, rep, refs)
    elif typ.startswith("list:"):
        if not isinstance(v, list):
            return bad("a list")
        for i, x in enumerate(v):
            check_record(x, typ[5:], f"{where}[{i}]", rep, refs)
    elif typ.startswith("map:"):
        if not isinstance(v, dict):
            return bad("an object of id -> record")
        for k, x in v.items():
            check_record(x, typ[4:], f"{where}.{k}", rep, refs)
    elif typ.startswith("tiers:"):
        if not isinstance(v, dict):
            return bad("an object of id -> tier")
        for k, x in v.items():
            refs.append((typ[6:], k, f"{where}.{k}"))
            if not is_int(x) or not FAN_TIER_MIN <= x <= FAN_TIER_MAX:
                rep.error(f"{where}.{k}", f"tier must be a whole number {FAN_TIER_MIN}-{FAN_TIER_MAX}")
    elif typ == "countrytiers":
        if not isinstance(v, dict):
            return bad("an object of country id -> tier")
        for k, x in v.items():
            refs.append(("country", k, f"{where}.{k}"))
            if x not in ("T1", "T2", "T3", "T4"):
                rep.error(f"{where}.{k}", "tier must be T1, T2, T3 or T4")
    elif typ == "seasontexts":
        if not isinstance(v, dict):
            return bad("an object of season id -> text")
        for k, x in v.items():
            refs.append(("season", k, f"{where}.{k}"))
            if not isinstance(x, str) or not x.strip():
                rep.error(f"{where}.{k}", "expected a non-empty text")
    elif typ.startswith("obj:"):
        check_record(v, typ[4:], where, rep, refs)


def check_text_file(data, where: str, lang: str, name: str, s: "Scan", refs: list):
    """H-05: `text/<lang>/history.json` = {"club": {id: history_club}, "person": {id: history_person}}. Keys are
    data ids and must resolve (aliases followed); unknown fields are errors like in any record."""
    rep = s.rep
    if name != "history.json":
        rep.error(where, "unknown text file (only history.json)")
        return
    if not LANG_RE.match(lang):
        rep.error(where, f"`{lang}` is not a language code (like `en`, `es`, `pt-BR`)")
    if not isinstance(data, dict):
        rep.error(where, "expected an object of kinds (club, person)")
        return
    spec_of = {"club": "history_club", "person": "history_person"}
    keys = s.texts.setdefault(lang, {})
    for kind, table in data.items():
        if kind not in spec_of:
            rep.error(where, f"unknown kind `{kind}` (allowed: {', '.join(spec_of)})")
            continue
        if not isinstance(table, dict):
            rep.error(f"{where}.{kind}", "expected an object of data id -> entry")
            continue
        for rid, entry in table.items():
            refs.append((kind, rid, f"{where}.{kind}.{rid}"))
            keys.setdefault(kind, set()).add(rid.lower())
            check_record(entry, spec_of[kind], f"{where}.{kind}.{rid}", rep, refs)


def check_rivals(s: "Scan"):
    """H-05: rivals are other clubs, and symmetric by convention (a one-sided rivalry is a warning)."""
    table = {}
    for c in s.clubs:
        if isinstance(c.get("id"), str) and isinstance(c.get("rivals"), list):
            table[c["id"].lower()] = {resolve("club", r, s.aliases, s.ids) for r in c["rivals"] if isinstance(r, str)}
    for cid, rs in table.items():
        if cid in rs:
            s.rep.error(f"club `{cid}`.rivals", "a club is not its own rival")
        for r in sorted(x for x in rs if x):
            if cid not in table.get(r, set()):
                s.rep.warn(f"club `{cid}`.rivals", f"`{r}` does not list `{cid}` back (rivalries are symmetric)")


def check_translations(s: "Scan"):
    """H-05: `en` is the fallback for every language: another language may only translate keys that exist in `en`
    (an orphan is an error); an untranslated key is a warning."""
    base = s.texts.get("en", {})
    for lang, kinds in s.texts.items():
        if lang == "en":
            continue
        for kind, keys in kinds.items():
            for k in sorted(keys - base.get(kind, set())):
                s.rep.error(f"text/{lang}/history.json.{kind}", f"`{k}` has no entry in text/en (orphan translation)")
        for kind, keys in base.items():
            missing = keys - kinds.get(kind, set())
            if missing:
                s.rep.warn(f"text/{lang}/history.json.{kind}", f"{len(missing)} entries not translated (en is used)")


def is_monthday(v) -> bool:
    if not isinstance(v, str) or not MONTHDAY_RE.match(v):
        return False
    month, day = int(v[:2]), int(v[3:])
    return day <= DAYS_IN_MONTH[month - 1]


def check_squad_roles(sq, where: str, rep: Report):
    """E-01: `positions` / `dribbling` keys are players of this squad; dribbling is on the attribute scale and
    sourced. A player without a position is a warning (the game then has no position for him)."""
    if not isinstance(sq, dict):
        return
    players = sq.get("players") if isinstance(sq.get("players"), list) else []
    for field in ("positions", "dribbling", "fanTiers", "ratings", "footballIq"):
        table = sq.get(field)
        if not isinstance(table, dict):
            continue
        for pid, x in table.items():
            if pid not in players:
                rep.error(f"{where}.{field}", f"`{pid}` is not a player of this squad")
            if field == "ratings" and isinstance(x, dict):
                tier, src = x.get("tier"), x.get("source")
                if isinstance(tier, int) and not isinstance(tier, bool) and not RATING_TIER_MIN <= tier <= RATING_TIER_MAX:
                    rep.error(f"{where}.ratings.{pid}", f"tier {tier} is outside {RATING_TIER_MIN}-{RATING_TIER_MAX}")
                if isinstance(src, str) and not src.strip():
                    rep.error(f"{where}.ratings.{pid}", "empty source (a rating needs its source)")
                # RAT-E4 (D62): R and confidence on 0-1; an entry needs a tier or an R (a hand tier wins over R)
                for name in ("R", "confidence"):
                    v = x.get(name)
                    if isinstance(v, (int, float)) and not isinstance(v, bool) and not 0 <= v <= 1:
                        rep.error(f"{where}.ratings.{pid}", f"{name} {v} is outside 0-1")
                if tier is None and x.get("R") is None:
                    rep.error(f"{where}.ratings.{pid}", "a rating needs a tier or an R")
            if field in ("dribbling", "footballIq") and isinstance(x, dict):
                val, src = x.get("value"), x.get("source")
                if isinstance(val, int) and not isinstance(val, bool) and not ATTR_MIN <= val <= ATTR_MAX:
                    rep.error(f"{where}.{field}.{pid}", f"value {val} is outside {ATTR_MIN}-{ATTR_MAX}")
                if isinstance(src, str) and not src.strip():
                    rep.error(f"{where}.{field}.{pid}", "empty source (a sourced value needs its source)")
    positions = sq.get("positions") if isinstance(sq.get("positions"), dict) else {}
    for pid in players:
        if isinstance(pid, str) and pid not in positions:
            rep.warn(f"{where} `{pid}`", "no position")


def is_num(x) -> bool:
    return isinstance(x, (int, float)) and not isinstance(x, bool)


def date_key(d) -> tuple:
    """yyyy / yyyy-mm / yyyy-mm-dd -> a tuple that sorts by date (a missing month or day counts as 0)."""
    parts = [int(p) for p in d.split("-")] if isinstance(d, str) and DATE_RE.match(d) else [0]
    return tuple(parts + [0] * (3 - len(parts)))


def recs(data, where: str):
    """(record, where) of every object of a list file."""
    for i, r in enumerate(data if isinstance(data, list) else []):
        if isinstance(r, dict):
            yield r, f"{where}[{i}]" + (f" `{r['id']}`" if isinstance(r.get("id"), str) else "")


def check_sourced(r: dict, w: str, rep: Report):
    """A record needs a source unless it is an `estimate` or `placeholder` (then `sources` says why, or is empty)."""
    src = r.get("sources")
    if isinstance(src, list) and not [x for x in src if isinstance(x, str) and x.strip()] \
            and r.get("confidence") not in UNSOURCED_OK:
        rep.error(w, "no source (only an `estimate` or `placeholder` may have none)")


def check_span(r: dict, w: str, rep: Report):
    if isinstance(r.get("until"), str) and date_key(r["until"]) < date_key(r.get("from")):
        rep.error(w, f"`until` {r['until']} is before `from` {r.get('from')}")


def check_rule_records(data, where: str, rep: Report):
    """R-02 rules: a rule kind's value fields are present and positive; a dated span; a source."""
    for r, w in recs(data, where):
        check_sourced(r, w, rep)
        check_span(r, w, rep)
        for f in RULE_VALUES.get(r.get("rule"), ()):
            if r.get(f) is None:
                rep.error(w, f"a `{r.get('rule')}` rule needs `{f}`")
        for f in ("days", "miles", "years", "pence"):
            if is_num(r.get(f)) and r[f] <= 0:
                rep.error(f"{w}.{f}", "must be above 0")


def check_wages(data, where: str, rep: Report):
    """R-02 wages: an example has a weekly wage, a band a min <= max; amounts positive; a source or `estimate`."""
    for r, w in recs(data, where):
        check_sourced(r, w, rep)
        check_span(r, w, rep)
        if r.get("type") == "example" and r.get("weeklyPence") is None:
            rep.error(w, "an `example` needs `weeklyPence`")
        if r.get("type") == "cap" and any(r.get(f) is None for f in ("country", "currency", "maxMonthly")):
            rep.error(w, "a `cap` needs `country`, `currency` and `maxMonthly`")
        own_money = r.get("currency") not in (None, "gbp")
        if r.get("type") == "band" and own_money:
            lo, hi = r.get("minWeekly"), r.get("maxWeekly")
            if lo is None or hi is None:
                rep.error(w, "a `band` in another money needs `minWeekly` and `maxWeekly`")
            elif is_num(lo) and is_num(hi) and lo > hi:
                rep.error(w, f"minWeekly {lo} is above maxWeekly {hi}")
        elif r.get("type") == "band":
            lo, hi = r.get("minWeeklyPence"), r.get("maxWeeklyPence")
            if lo is None or hi is None:
                rep.error(w, "a `band` needs `minWeeklyPence` and `maxWeeklyPence`")
            elif is_num(lo) and is_num(hi) and lo > hi:
                rep.error(w, f"minWeeklyPence {lo} is above maxWeeklyPence {hi}")
        for f in ("weeklyPence", "summerWeeklyPence", "minWeeklyPence", "maxWeeklyPence", "minWeekly", "maxWeekly",
                  "maxMonthly"):
            if is_num(r.get(f)) and r[f] < 0:
                rep.error(f"{w}.{f}", "must not be negative")


def check_origins(data, where: str, rep: Report):
    """R-02 origins (D28 Q12): small whole-number nudges, literacy moved by one level at most."""
    for r, w in recs(data, where):
        check_sourced(r, w, rep)
        for k, x in (r.get("nudges") or {}).items() if isinstance(r.get("nudges"), dict) else ():
            if is_num(x) and (x != int(x) or abs(x) > NUDGE_MAX):
                rep.error(f"{w}.nudges.{k}", f"a nudge is a whole number from -{NUDGE_MAX} to {NUDGE_MAX}")
        ls = r.get("literacyShift")
        if is_num(ls) and abs(ls) > LITERACY_SHIFT_MAX:
            rep.error(f"{w}.literacyShift", f"from -{LITERACY_SHIFT_MAX} to {LITERACY_SHIFT_MAX}")


def check_sources_listed(data, where: str, rep: Report):
    for r, w in recs(data, where):
        if not [x for x in r.get("sources") or [] if isinstance(x, str) and x.strip()]:
            rep.error(w, "no source")


def check_areas(data, where: str, rep: Report):
    """R-11a areas: a weight in (0, 1]; the weights of one country add up to 1."""
    total: dict[str, float] = defaultdict(float)
    for r, w in recs(data, where):
        check_sourced(r, w, rep)
        x = r.get("weight")
        if is_num(x):
            if not 0 < x <= 1:
                rep.error(f"{w}.weight", "expected a share above 0 and at most 1")
            if isinstance(r.get("country"), str):
                total[r["country"]] += x
    for c, t in sorted(total.items()):
        if abs(t - 1) > 0.005:
            rep.error(where, f"the area weights of `{c}` add up to {t:.3f}, not 1")


def check_rates(data, where: str, rep: Report):
    """R-11a rate rows: a target (an area, countries, or none = the default), a birth-year band, at least one rate;
    `only` within `speaks`; English is the default language and never listed; readWriteIfSigns is 4 shares adding
    to 1. For one target and field the bands never overlap (an area row wins over a country row, which wins over
    the default, so a lookup is never ambiguous)."""
    spans: dict[tuple, list] = defaultdict(list)
    has_default = False
    for r, w in recs(data, where):
        check_sourced(r, w, rep)
        lo, hi = r.get("bornFrom"), r.get("bornUntil")
        if is_num(lo) and is_num(hi) and lo > hi:
            rep.error(w, f"bornFrom {lo} is after bornUntil {hi}")
        if r.get("area") is not None and r.get("countries") is not None:
            rep.error(w, "a row has an `area` or `countries`, not both")
        fields = [f for f in RATE_FIELDS if r.get(f) is not None]
        if not fields:
            rep.error(w, f"no rate (one of {', '.join(RATE_FIELDS)})")
        speaks = r.get("speaks") if isinstance(r.get("speaks"), dict) else {}
        only = r.get("only") if isinstance(r.get("only"), dict) else {}
        for table, name in ((speaks, "speaks"), (only, "only")):
            if "english" in table:
                rep.error(f"{w}.{name}", "English is the default language: list only the others")
        if sum(x for x in speaks.values() if is_num(x)) > 1 + 1e-9:
            rep.error(f"{w}.speaks", "the shares add up to more than 1 (one home language besides English)")
        for k, x in only.items():
            if k not in speaks:
                rep.error(f"{w}.only.{k}", "a language in `only` must be in `speaks`")
            elif is_num(x) and is_num(speaks[k]) and x > speaks[k]:
                rep.error(f"{w}.only.{k}", f"{x} speak only it but {speaks[k]} speak it")
        pb = r.get("parentsBorn") if isinstance(r.get("parentsBorn"), dict) else {}
        if sum(x for x in pb.values() if is_num(x)) > 1 + 1e-9:
            rep.error(f"{w}.parentsBorn", "the shares add up to more than 1")
        for f in ("signsMen", "signsWomen"):
            if is_num(r.get(f)) and not 0 <= r[f] <= 1:
                rep.error(f"{w}.{f}", "expected a share between 0 and 1")
        rw = r.get("readWriteIfSigns")
        if isinstance(rw, list) and all(is_num(x) for x in rw):
            if len(rw) != READ_WRITE_LEVELS or any(x < 0 for x in rw) or abs(sum(rw) - 1) > 0.001:
                rep.error(f"{w}.readWriteIfSigns", f"expected {READ_WRITE_LEVELS} shares (signs his name, reads "
                                                   "slowly, reads well, writes well) adding up to 1")
        if isinstance(r.get("area"), str):
            targets = [("area", r["area"])]
        elif isinstance(r.get("countries"), list):
            targets = [("country", c) for c in r["countries"] if isinstance(c, str)]
        else:
            targets = [("default",)]
            has_default = has_default or "signsMen" in fields
        if is_num(lo) and is_num(hi):
            for t in targets:
                for f in fields:
                    for (a, b, w2) in spans[(t, f)]:
                        if lo <= b and a <= hi:
                            rep.error(w, f"`{f}` for {' '.join(t)} overlaps {w2} (born {a}-{b})")
                    spans[(t, f)].append((lo, hi, w))
    if isinstance(data, list) and data and not has_default:
        rep.error(where, "no default row (no area, no countries) with `signsMen`: a man born abroad has no rate")


def check_influenza(data, where: str, rep: Report):
    """FLU-01: ids once; weeks >= 1; share in 0..1; 1 <= minDays <= maxDays; a region once per wave; a source or
    `placeholder`."""
    seen = set()
    for r, w in recs(data, where):
        check_sourced(r, w, rep)
        if r.get("id") in seen:
            rep.error(w, f"wave `{r.get('id')}` is listed twice")
        seen.add(r.get("id"))
        if is_num(r.get("weeks")) and r["weeks"] < 1:
            rep.error(f"{w}.weeks", "must be at least 1")
        if is_num(r.get("share")) and not 0 <= r["share"] <= 1:
            rep.error(f"{w}.share", "must be from 0 to 1")
        lo, hi = r.get("minDays"), r.get("maxDays")
        if is_num(lo) and lo < 1:
            rep.error(f"{w}.minDays", "must be at least 1")
        if is_num(lo) and is_num(hi) and lo > hi:
            rep.error(w, f"minDays {lo} is above maxDays {hi}")
        regions = set()
        for a in r.get("arrivals") or []:
            if isinstance(a, dict) and a.get("region") in regions:
                rep.error(f"{w}.arrivals", f"region `{a.get('region')}` arrives twice")
            if isinstance(a, dict):
                regions.add(a.get("region"))


TUNING_GROUPS = ("drink-habits", "drink-rumours", "influenza", "constitution", "temperament", "treatments", "vices-form",
                 "health-rumours")
TUNING_FIRST_SEASON, TUNING_LAST_SEASON = 1888, 1891  # the 1.0 seasons 1888-89 .. 1891-92 (season start years)


TRAVEL_TUNING_GROUPS = ("travel", "reserve-friendly")
ORDERS_TUNING_GROUPS = ("murk",)
TRAINING_TUNING_GROUPS = ("venues", "arrivals", "methods", "regime", "fatigue", "session-lead", "profiles", "grid", "individual")


STATURE_TUNING_GROUPS = ("ceiling", "mover")


def check_stature_tuning(data, where: str, rep: Report):
    """D60 P6: as check_vice_tuning, for the club-stature groups."""
    check_vice_tuning(data, where, rep, STATURE_TUNING_GROUPS)


BOARD_TRAIT_GROUPS = ("budget-leeway", "request-money-confidence", "request-ground-confidence", "request", "ai-offer-rate", "chairman-weight", "manager-weight", "transfer-share", "ask", "ask-confidence-yes",
                      "ask-confidence-plead", "ask-confidence-no")


def check_board_traits(data, where: str, rep: Report):
    """GP-09a: as check_vice_tuning, for the chairman / AI-manager trait groups."""
    check_vice_tuning(data, where, rep, BOARD_TRAIT_GROUPS)


CHARITY_TUNING_GROUPS = ("dates", "entry", "effects", "tickets")


def check_detail_presets(data, where: str, rep: Report):
    """LD-01: ids once, exactly one default; playable needs `quick` or `full`; every tier T1-T4 has a rule; a scope +
    levels pair and a country + level pair once each in a preset."""
    ids = Counter()
    defaults = 0
    for r, w in recs(data, where):
        check_sourced(r, w, rep)
        ids[r.get("id")] += 1
        defaults += r.get("default") is True
        seen, tiers = set(), set()
        for i, x in enumerate(r.get("rules") or []):
            if not isinstance(x, dict):
                continue
            xw = f"{w}.rules[{i}]"
            if x.get("playable") is True and x.get("detail") in DETAIL_WORDS and x["detail"] not in DETAIL_PLAYABLE:
                rep.error(xw, f"playable needs `quick` or `full`, not `{x['detail']}`")
            key = f"{x.get('scope')}/{x.get('levels')}"
            if key in seen:
                rep.error(xw, f"`{key}` is set twice")
            seen.add(key)
            tiers.add(x.get("scope"))
        missing = [t for t in ("T1", "T2", "T3", "T4") if t not in tiers]
        if missing:
            rep.error(f"{w}.rules", "no rule for " + ", ".join(missing))
        seen = set()
        for i, x in enumerate(r.get("countries") or []):
            if not isinstance(x, dict):
                continue
            xw = f"{w}.countries[{i}]"
            if x.get("playable") is True and x.get("detail") in DETAIL_WORDS and x["detail"] not in DETAIL_PLAYABLE:
                rep.error(xw, f"playable needs `quick` or `full`, not `{x['detail']}`")
            key = f"{x.get('country')}/{x.get('level', 'all')}"
            if key in seen:
                rep.error(xw, f"`{key}` is set twice")
            seen.add(key)
    for i, n in ids.items():
        if n > 1:
            rep.error(where, f"preset `{i}` is listed {n} times")
    if isinstance(data, list) and data and defaults != 1:
        rep.error(where, f"exactly one preset is the default, found {defaults}")


def check_charity_tuning(data, where: str, rep: Report):
    """CHARITY-01: as check_vice_tuning, for the charity cup and season-ticket groups."""
    check_vice_tuning(data, where, rep, CHARITY_TUNING_GROUPS)


def letter_kinds(root: Path) -> set[str]:
    """GP-16: every quoted UPPER_CASE literal in the main Java (a letter kind is a message-type constant there)."""
    java = root.parent.parent / "java"
    if not java.is_dir():
        return set()
    return set(_java_scan(java)[0])  # SPD-02: the main Java is read once per run


def java_text(root: Path) -> str:
    """The main Java sources joined (for the prefix-form checks of check_letter_help)."""
    java = root.parent.parent / "java"
    if not java.is_dir():
        return ""
    return _java_scan(java)[1]


_JAVA_CACHE: dict = {}


def _java_scan(java: Path) -> tuple[frozenset, str]:
    if java not in _JAVA_CACHE:
        texts = [f.read_text(encoding="utf-8", errors="replace") for f in java.rglob("*.java")]
        kinds = set()
        for t in texts:
            kinds.update(re.findall(r'"([A-Z][A-Z0-9_]+)"', t))
        _JAVA_CACHE[java] = (frozenset(kinds), "\n".join(texts))
    return _JAVA_CACHE[java]


def check_letter_prefix(rec: dict, w: str, rep: Report, text: str):
    """QOL-B3a: the prefix form of a letter-help row, for kinds built at runtime (PRESEASON_ + id, <seat>_INVITE).
    `kindPrefix` (ends in `_`) must be a literal of the main Java ("PRESEASON_"), or its lower-case stem ("council",
    a seat's bundle prefix that the engine upper-cases); `kindSuffix` (optional, starts with `_`) must be a literal too."""
    prefix = rec.get("kindPrefix")
    if not (isinstance(prefix, str) and re.fullmatch(r"[A-Z][A-Z0-9]*_", prefix)):
        rep.error(w, "`kindPrefix` must be UPPER_CASE ending in `_`")
        return
    if text:
        stem = prefix[:-1].lower()
        if f'"{prefix}"' not in text and f'"{stem}"' not in text:
            rep.error(w, f"`kindPrefix` `{prefix}` is not a prefix constant in the main Java")
    suffix = rec.get("kindSuffix")
    if suffix is not None:
        if not (isinstance(suffix, str) and re.fullmatch(r"_[A-Z][A-Z0-9_]*", suffix)):
            rep.error(w, "`kindSuffix` must be UPPER_CASE starting with `_`")
        elif text and f'"{suffix}"' not in text:
            rep.error(w, f"`kindSuffix` `{suffix}` is not a literal in the main Java")


def check_letter_help(data, where: str, rep: Report, root: Path | None):
    """GP-16: one help line per letter kind: unique id and kind, `letter` a message-type constant of the main Java,
    `text` a key present in the en_uk bundles (fragments included) whose line says what the game does if the letter
    is left alone ("If you do nothing:") and runs to two sentences at most."""
    if not isinstance(data, list):
        return
    bundles = read_bundle_values(root) if root is not None else None
    english = bundles.get("BaseBundle_en_uk") if bundles else None
    kinds = letter_kinds(root) if root is not None else set()
    jtext = java_text(root) if root is not None else ""
    seen_ids: set = set()
    seen_kinds: set = set()
    for i, rec in enumerate(data):
        if not isinstance(rec, dict):
            continue
        w = f"{where}[{i}]"
        if rec.get("id") in seen_ids:
            rep.error(w, f"duplicate id `{rec.get('id')}`")
        seen_ids.add(rec.get("id"))
        kind = rec.get("letter")
        if (kind is None) == (rec.get("kindPrefix") is None):
            rep.error(w, "exactly one of `letter` (a kind) and `kindPrefix` (a runtime-built family) is needed")
        elif kind is None:
            check_letter_prefix(rec, w, rep, jtext)
            kind = f"{rec.get('kindPrefix')}*{rec.get('kindSuffix') or ''}"
        if kind in seen_kinds:
            rep.error(w, f"letter kind `{kind}` has two help lines")
        seen_kinds.add(kind)
        if kinds and isinstance(rec.get("letter"), str) and kind not in kinds:
            rep.error(w, f"`letter` `{kind}` is not a message type in the main Java")
        key = rec.get("text")
        if english is not None and isinstance(key, str):
            line = english.get(key)
            if line is None:
                rep.error(w, f"`text` `{key}` is not in the language bundles")
            else:
                if "If you do nothing:" not in line:
                    rep.error(w, f"`{key}` must say what happens \"If you do nothing:\"")
                if len(re.findall(r"[.!?](?:\s|$)", line.strip())) > 2:
                    rep.error(w, f"`{key}` runs past two sentences")


def check_charity_cups(data, where: str, rep: Report):
    """CHARITY-01: ids once; at least two clubs, each once; a month from March to June; a source or `placeholder`."""
    seen = set()
    for r, w in recs(data, where):
        check_sourced(r, w, rep)
        if r.get("id") in seen:
            rep.error(w, f"cup `{r.get('id')}` is listed twice")
        seen.add(r.get("id"))
        clubs = r.get("clubs")
        if isinstance(clubs, list):
            if len(clubs) < 2:
                rep.error(f"{w}.clubs", "a cup needs at least two clubs")
            if len(set(clubs)) != len(clubs):
                rep.error(f"{w}.clubs", "a club is listed twice")
        if isinstance(r.get("startMonth"), int) and not 3 <= r["startMonth"] <= 6:
            rep.error(f"{w}.startMonth", "late in the season: a month from 3 to 6")
        if isinstance(r.get("from"), int) and isinstance(r.get("to"), int) and r["to"] < r["from"]:
            rep.error(w, f"`to` {r['to']} is before `from` {r['from']}")


def check_training_tuning(data, where: str, rep: Report):
    """TR-1: as check_vice_tuning, for the training groups."""
    check_vice_tuning(data, where, rep, TRAINING_TUNING_GROUPS)


def check_orders_tuning(data, where: str, rep: Report):
    """ORD-FOG: as check_vice_tuning, for the orders to the captain (the murk order)."""
    check_vice_tuning(data, where, rep, ORDERS_TUNING_GROUPS)


def check_travel_tuning(data, where: str, rep: Report):
    """TRAVEL-01: as check_vice_tuning, for the travel group."""
    check_vice_tuning(data, where, rep, TRAVEL_TUNING_GROUPS)


TREATMENT_OPTIONS = {"REST", "DOCTOR", "PLAY", "CORTISONE", "OPERATION"}


def check_treatment_options(data, where: str, rep: Report):
    """FIX-TREAT65: ids once; a known option; `to` not before `from`; kinds are injury kinds; fees and minBaseDays not
    negative; risks and the wrong chance from 0 to 1; a source or `placeholder`."""
    seen = set()
    for r, w in recs(data, where):
        check_sourced(r, w, rep)
        if r.get("id") in seen:
            rep.error(w, f"treatment `{r.get('id')}` is listed twice")
        seen.add(r.get("id"))
        if r.get("option") not in TREATMENT_OPTIONS:
            rep.error(f"{w}.option", f"must be one of {', '.join(sorted(TREATMENT_OPTIONS))}")
        if isinstance(r.get("to"), str) and date_key(r["to"]) < date_key(r.get("from")):
            rep.error(w, f"`to` {r['to']} is before `from` {r.get('from')}")
        for k in r.get("kinds") or []:
            if k not in INJURY_KINDS:
                rep.error(f"{w}.kinds", f"`{k}` is not an injury kind")
        for f in ("riskKnock", "riskPassenger", "riskCarriedOff", "wrongChance"):
            if is_num(r.get(f)) and not 0 <= r[f] <= 1:
                rep.error(f"{w}.{f}", "must be from 0 to 1")
        for f in ("feeKnock", "feePassenger", "feeCarriedOff", "minBaseDays"):
            if is_num(r.get(f)) and r[f] < 0:
                rep.error(f"{w}.{f}", "must not be negative")


def check_vice_tuning(data, where: str, rep: Report, groups=TUNING_GROUPS):
    """VH-2a: a known group; the id is `<group>-<key>-<from>` and stable; every number a `placeholder` (D30, gameplay
    tuning); from <= to; the eras of one group+key do not overlap and cover the 1.0 seasons without a gap."""
    seen = set()
    eras: dict[tuple, list] = {}
    for r, w in recs(data, where):
        check_sourced(r, w, rep)
        if r.get("group") not in groups:
            rep.error(f"{w}.group", f"must be one of {', '.join(groups)}")
        if r.get("confidence") != "placeholder":
            rep.error(f"{w}.confidence", "a tuning number is `placeholder` (D30) until a source is found")
        if r.get("id") in seen:
            rep.error(w, f"tuning `{r.get('id')}` is listed twice")
        seen.add(r.get("id"))
        frm, to = r.get("from"), r.get("to")
        if r.get("id") != f"{r.get('group')}-{r.get('key')}-{frm}":
            rep.error(f"{w}.id", f"must be `<group>-<key>-<from>` (`{r.get('group')}-{r.get('key')}-{frm}`)")
        if is_num(r.get("value")) and not -1e6 <= r["value"] <= 1e6:
            rep.error(f"{w}.value", "out of range")
        if isinstance(frm, int) and not 1800 <= frm <= 2100:
            rep.error(f"{w}.from", "a season start year from 1800 to 2100")
        if isinstance(frm, int) and isinstance(to, int) and to < frm:
            rep.error(w, f"`to` {to} is before `from` {frm}")
        if isinstance(frm, int) and (to is None or isinstance(to, int)):
            eras.setdefault((r.get("group"), r.get("key")), []).append((frm, to, w))
    for (group, key), spans in eras.items():
        spans.sort(key=lambda s: s[0])
        end = None  # last covered season; None = open
        for i, (frm, to, w) in enumerate(spans):
            if i > 0:
                if end is None or frm <= end:
                    rep.error(w, f"`{group}` `{key}`: from {frm} overlaps the era before")
                elif frm > end + 1:
                    rep.error(w, f"`{group}` `{key}`: no value for seasons {end + 1}-{frm - 1}")
            end = to  # None = open to the end: a later era then overlaps (reported above)
        if spans[0][0] > TUNING_FIRST_SEASON:
            rep.error(spans[0][2], f"`{group}` `{key}`: no value for the {TUNING_FIRST_SEASON} season")
        if end is not None and end < TUNING_LAST_SEASON:
            rep.error(spans[-1][2], f"`{group}` `{key}`: no value after season {end}")


def check_internationals(data, where: str, rep: Report):
    """CALL-UP: ids once; two different sides; a source or `placeholder`."""
    seen = set()
    for r, w in recs(data, where):
        check_sourced(r, w, rep)
        if r.get("id") in seen:
            rep.error(w, f"match `{r.get('id')}` is listed twice")
        seen.add(r.get("id"))
        if r.get("home") is not None and r.get("home") == r.get("away"):
            rep.error(w, f"`{r.get('home')}` cannot play itself")


SELECTION_MODES = ("committee", "committee-manager", "manager", "technical-commission")
COMPETITION_KINDS = ("round-robin", "tournament", "knockout")


def check_international_competitions(data, where: str, rep: Report):
    """NAT-01: ids once; a known kind; two or more sides, one or more groups; `until` not before `from`; sourced."""
    seen = set()
    for r, w in recs(data, where):
        check_sourced(r, w, rep)
        if r.get("id") in seen:
            rep.error(w, f"competition `{r.get('id')}` is listed twice")
        seen.add(r.get("id"))
        if r.get("kind") not in COMPETITION_KINDS:
            rep.error(f"{w}.kind", "must be one of " + ", ".join(COMPETITION_KINDS))
        if isinstance(r.get("sides"), int) and r["sides"] < 2:
            rep.error(f"{w}.sides", "a competition has two sides or more")
        if isinstance(r.get("groups"), int) and r["groups"] < 1:
            rep.error(f"{w}.groups", "a competition has one group or more")
        if isinstance(r.get("until"), int) and isinstance(r.get("from"), int) and r["until"] < r["from"]:
            rep.error(w, "`until` is before `from`")
        last = None
        for i, n in enumerate(r.get("nameHistory") or []):  # H-14d: names run oldest first, each from its own day
            if not isinstance(n, dict) or not _dated(n.get("from")):
                continue
            nw = f"{w}.nameHistory[{i}]"
            if last is not None and n["from"] <= last:
                rep.error(f"{nw}.from", f"{n['from']} is not after the name before ({last}): names run oldest first")
            last = n["from"]
            if _dated(n.get("until")) and n["from"] > n["until"]:
                rep.error(nw, f"`from` {n['from']} is after `until` {n['until']}")
        check_tournament_blocks(r, w, rep)
        if isinstance(r.get("quota"), list) and len(r["quota"]) != 4:
            rep.error(f"{w}.quota", "four numbers: goal, back, half, forward")
        if isinstance(r.get("gain"), list) and len(r["gain"]) != 5:
            rep.error(f"{w}.gain", "five numbers: winners, finalists, semi-finalists, quarter-finalists, others")


def check_national_selection(data, where: str, rep: Report):
    """NAT-01: ids once; a known mode; `until` after `from`; one country's rows never overlap; sourced."""
    seen, spans = set(), {}
    for r, w in recs(data, where):
        check_sourced(r, w, rep)
        if r.get("id") in seen:
            rep.error(w, f"selection `{r.get('id')}` is listed twice")
        seen.add(r.get("id"))
        if r.get("mode") not in SELECTION_MODES:
            rep.error(f"{w}.mode", "must be one of " + ", ".join(SELECTION_MODES))
        # NAT-02: the selection rule fields
        if isinstance(r.get("quota"), list) and len(r["quota"]) != 4:
            rep.error(f"{w}.quota", "four numbers: goal, back, half, forward")
        if isinstance(r.get("perClub"), int) and r["perClub"] < 1:
            rep.error(f"{w}.perClub", "one or more")
        kinds = [q.get("kind") for q in r.get("squads") or [] if isinstance(q, dict)]
        for x, n in Counter(kinds).items():
            if n > 1:
                rep.error(f"{w}.squads", f"`{x}` is listed {n} times")
        for q in r.get("squads") or []:
            if isinstance(q, dict) and isinstance(q.get("size"), int) and q["size"] < 11:
                rep.error(f"{w}.squads", "a squad has eleven men or more")
        if is_num(r.get("matchFee")) and r["matchFee"] < 0:
            rep.error(f"{w}.matchFee", "not negative")
        if "matchFee" in r and "matchFeeCurrency" not in r:
            rep.error(w, "`matchFee` needs `matchFeeCurrency`")
        if isinstance(r.get("until"), str) and date_key(r["until"]) <= date_key(r.get("from")):
            rep.error(w, f"`until` {r['until']} is not after `from` {r.get('from')}")
        spans.setdefault(r.get("country"), []).append((r, w))
    for rows in spans.values():
        rows.sort(key=lambda x: date_key(x[0].get("from")))
        for (a, _), (b, wb) in zip(rows, rows[1:]):
            if not isinstance(a.get("until"), str) or date_key(a["until"]) > date_key(b.get("from")):
                rep.error(wb, f"overlaps `{a.get('id')}` (give it an `until` on or before {b.get('from')})")


def _dated_blocks(rows, where: str, rep: Report, label: str):
    """NAT-02: dated blocks (`from`/`until`) run oldest first, never overlap, and `until` is after `from`."""
    last_until, last_from = None, None
    for i, b in enumerate(rows or []):
        if not isinstance(b, dict) or not _dated(b.get("from")):
            continue
        w = f"{where}.{label}[{i}]"
        if _dated(b.get("until")) and date_key(b["until"]) <= date_key(b["from"]):
            rep.error(w, f"`until` {b['until']} is not after `from` {b['from']}")
        if last_from is not None:
            if date_key(b["from"]) <= date_key(last_from):
                rep.error(f"{w}.from", f"{b['from']} is not after the block before ({last_from}): oldest first")
            elif last_until is None or date_key(last_until) > date_key(b["from"]):
                rep.error(w, f"overlaps the block before (give it an `until` on or before {b['from']})")
        last_from, last_until = b["from"], b.get("until") if _dated(b.get("until")) else None


def check_tournament_blocks(r: dict, w: str, rep: Report):
    """NAT-02: a tournament's dated `format` and `entry` blocks; slot counts above zero, a body named once."""
    _dated_blocks(r.get("format"), w, rep, "format")
    _dated_blocks(r.get("entry"), w, rep, "entry")
    for i, f in enumerate(r.get("format") or []):
        if isinstance(f, dict):
            for k in ("sides", "groups"):
                if isinstance(f.get(k), int) and f[k] < 1:
                    rep.error(f"{w}.format[{i}].{k}", "one or more")
    for i, e in enumerate(r.get("entry") or []):
        if isinstance(e, dict):
            check_slots(e.get("slots"), f"{w}.entry[{i}].slots", rep)


def check_slots(slots, w: str, rep: Report):
    seen = set()
    for j, sl in enumerate(slots or []):
        if not isinstance(sl, dict):
            continue
        if isinstance(sl.get("count"), int) and sl["count"] < 1:
            rep.error(f"{w}[{j}].count", "one or more")
        if sl.get("body") in seen:
            rep.error(f"{w}[{j}].body", f"`{sl.get('body')}` has two slot rows")
        seen.add(sl.get("body"))
        if isinstance(sl.get("teams"), list) and isinstance(sl.get("count"), int) and len(sl["teams"]) > sl["count"]:
            rep.error(f"{w}[{j}].teams", "more teams than slots")


def check_tournament_editions(data, where: str, rep: Report):
    """NAT-02: ids once; `closes` not before `opens`; a sourced draw (`finals` groups) or slots + a seeded draw;
    a side drawn once; the tournament id is checked across files (`check_national_refs`)."""
    seen = set()
    for r, w in recs(data, where):
        check_sourced(r, w, rep)
        if r.get("id") in seen:
            rep.error(w, f"edition `{r.get('id')}` is listed twice")
        seen.add(r.get("id"))
        if _dated(r.get("opens")) and _dated(r.get("closes")) and date_key(r["closes"]) < date_key(r["opens"]):
            rep.error(w, f"`closes` {r['closes']} is before `opens` {r['opens']}")
        check_slots(r.get("qualifying"), f"{w}.qualifying", rep)
        drawn = [t for g in r.get("finals") or [] if isinstance(g, dict) for t in (g.get("teams") or [])]
        if not drawn and not (r.get("qualifying") and r.get("seeded") is True):
            rep.error(w, "give the draw (`finals` groups) or `qualifying` slots with `seeded`: true")
        for t, n in Counter(drawn).items():
            if n > 1:
                rep.error(f"{w}.finals", f"`{t}` is drawn {n} times")
        if "seed" in r and r.get("seeded") is not True:
            rep.error(f"{w}.seed", "a seed needs `seeded`: true")


def _body_rows(data, where: str, rep: Report, key):
    """one body's rows (grouped by `key(row)`) never overlap and run forwards"""
    rows = {}
    for r, w in recs(data, where):
        if _dated(r.get("from")):
            rows.setdefault(key(r), []).append((r, w))
    for group in rows.values():
        group.sort(key=lambda x: date_key(x[0]["from"]))
        for (a, _), (b, wb) in zip(group, group[1:]):
            if not _dated(a.get("until")) or date_key(a["until"]) > date_key(b["from"]):
                rep.error(wb, f"overlaps `{a.get('id')}` (give it an `until` on or before {b['from']})")


def check_national_windows(data, where: str, rep: Report):
    """NAT-02: ids once; dates run forwards; `months` 1-12 or `dates`, one of them; days and matches not negative;
    a body's windows of one kind never overlap."""
    seen = set()
    for r, w in recs(data, where):
        check_sourced(r, w, rep)
        if r.get("id") in seen:
            rep.error(w, f"window `{r.get('id')}` is listed twice")
        seen.add(r.get("id"))
        if _dated(r.get("until")) and _dated(r.get("from")) and date_key(r["until"]) <= date_key(r["from"]):
            rep.error(w, f"`until` {r['until']} is not after `from` {r['from']}")
        if ("body" in r) == ("confederation" in r):
            rep.error(w, "give `body` or `confederation` (a default window), one of them")
        months, days = r.get("months"), r.get("dates")
        if bool(months) == bool(days):
            rep.error(w, "give `months` or `dates`, one of them")
        for m in months if isinstance(months, list) else []:
            if is_num(m) and not 1 <= m <= 12:
                rep.error(f"{w}.months", f"month {m} is not 1 to 12")
        for d in days if isinstance(days, list) else []:
            if not _dated(d):
                rep.error(f"{w}.dates", f"`{d}` is not a date yyyy, yyyy-mm or yyyy-mm-dd")
        for k in ("assembleDays", "releaseDays"):
            if isinstance(r.get(k), int) and r[k] < 0:
                rep.error(f"{w}.{k}", "not negative")
        if isinstance(r.get("maxMatches"), int) and r["maxMatches"] < 1:
            rep.error(f"{w}.maxMatches", "one or more")
    _body_rows(data, where, rep, lambda r: (r.get("body") or "confederation:" + str(r.get("confederation")), r.get("kind")))


def check_national_posts(data, where: str, rep: Report):
    """NAT-02: ids once; dates run forwards; a post once per row with a count of one or more; the budget is not
    negative and covers posts the row has; a body's rows never overlap."""
    seen = set()
    for r, w in recs(data, where):
        check_sourced(r, w, rep)
        if r.get("id") in seen:
            rep.error(w, f"posts row `{r.get('id')}` is listed twice")
        seen.add(r.get("id"))
        if _dated(r.get("until")) and _dated(r.get("from")) and date_key(r["until"]) <= date_key(r["from"]):
            rep.error(w, f"`until` {r['until']} is not after `from` {r['from']}")
        roles = [p.get("id") for p in r.get("posts") or [] if isinstance(p, dict)]
        for x, n in Counter(roles).items():
            if n > 1:
                rep.error(f"{w}.posts", f"`{x}` is listed {n} times")
        for i, p in enumerate(r.get("posts") or []):
            if isinstance(p, dict):
                if isinstance(p.get("count"), int) and p["count"] < 1:
                    rep.error(f"{w}.posts[{i}].count", "one or more")
                if isinstance(p.get("contractMonths"), int) and p["contractMonths"] < 1:
                    rep.error(f"{w}.posts[{i}].contractMonths", "one or more")
        for k in r.get("conflicts") or []:  # ASM-11: the office kinds that bar the post (AUTHORITY_POLITICS 2)
            if k not in ("president", "executive"):
                rep.error(f"{w}.conflicts", f"`{k}` is not an office kind (president, executive)")
        b = r.get("budget")
        if isinstance(b, dict):
            if is_num(b.get("perYear")) and b["perYear"] < 0:
                rep.error(f"{w}.budget.perYear", "not negative")
            for c in b.get("covers") or []:
                if c not in roles:
                    rep.error(f"{w}.budget.covers", f"`{c}` is not a post of this row")
    _body_rows(data, where, rep, lambda r: r.get("body"))


def check_national_refs(bodies, comps, editions, authority_ids: set, rep: Report):
    """NAT-02: a window's, post row's and tournament's `body` (and a slot's) is an authorities.json id; an edition's
    `tournament` is a competitions.json id (cross-file)."""
    comp_ids = {r.get("id") for rows, _ in comps for r in rows if isinstance(r, dict)}
    for rows, where in bodies:
        for i, r in enumerate(rows):
            if isinstance(r, dict) and isinstance(r.get("body"), str) and r["body"] not in authority_ids:
                rep.error(f"{where}[{i}].body", f"`{r['body']}` is not in authorities.json")
    for rows, where in comps:
        for i, r in enumerate(rows):
            if not isinstance(r, dict):
                continue
            for e in r.get("entry") or []:
                for sl in (e.get("slots") or []) if isinstance(e, dict) else []:
                    if isinstance(sl, dict) and isinstance(sl.get("body"), str) and sl["body"] not in authority_ids | {"world"}:
                        rep.error(f"{where}[{i}].entry", f"slot body `{sl['body']}` is not in authorities.json")
    for rows, where in editions:
        for i, r in enumerate(rows):
            if not isinstance(r, dict):
                continue
            if r.get("tournament") not in comp_ids:
                rep.error(f"{where}[{i}].tournament", f"`{r.get('tournament')}` is not in competitions.json")
            for sl in r.get("qualifying") or []:
                if isinstance(sl, dict) and isinstance(sl.get("body"), str) and sl["body"] not in authority_ids | {"world"}:
                    rep.error(f"{where}[{i}].qualifying", f"slot body `{sl['body']}` is not in authorities.json")


def check_national_sides(data, where: str, rep: Report):
    """NAT-01: ids once; one side per country; tier 1 to 4; strength 0 to 1; sourced."""
    seen, countries = set(), set()
    for r, w in recs(data, where):
        check_sourced(r, w, rep)
        if r.get("id") in seen:
            rep.error(w, f"side `{r.get('id')}` is listed twice")
        seen.add(r.get("id"))
        if r.get("country") in countries:
            rep.error(w, f"`{r.get('country')}` has two sides")
        countries.add(r.get("country"))
        spells = [m for m in r.get("confederations") or [] if isinstance(m, dict)]
        if not spells:
            rep.error(w, f"side `{r.get('id')}` has no `confederations` (its default friendly windows come from them)")
        dated = sorted(spells, key=lambda m: date_key(m["from"]) if _dated(m.get("from")) else ())
        for a, b in zip(dated, dated[1:]):
            if not _dated(a.get("until")) or not _dated(b.get("from")) or date_key(a["until"]) > date_key(b["from"]):
                rep.error(w, f"side `{r.get('id')}`: confederation spells `{a.get('id')}` and `{b.get('id')}` overlap")
        if isinstance(r.get("tier"), int) and not 1 <= r["tier"] <= 4:
            rep.error(f"{w}.tier", "must be 1 to 4")
        if is_num(r.get("strength")) and not 0 <= r["strength"] <= 1:
            rep.error(f"{w}.strength", "must be from 0 to 1")


def check_national_capped(data, where: str, rep: Report):
    """NAT-ARG67: ids once; the pool span holds the printed caps; caps at least one; sourced."""
    seen = set()
    for r, w in recs(data, where):
        check_sourced(r, w, rep)
        if r.get("id") in seen:
            rep.error(w, f"capped man `{r.get('id')}` is listed twice")
        seen.add(r.get("id"))
        if isinstance(r.get("caps"), int) and r["caps"] < 1:
            rep.error(f"{w}.caps", "must be at least 1")
        if all(isinstance(r.get(k), str) for k in ("from", "until", "firstCap", "lastCap")):
            if not (date_key(r["from"]) <= date_key(r["firstCap"]) <= date_key(r["lastCap"]) <= date_key(r["until"])):
                rep.error(w, "`from` <= `firstCap` <= `lastCap` <= `until` must hold")


def check_national_lineups(data, where: str, rep: Report):
    """NAT-ARG67: ids once; an XI of eleven; no score kept (history only, D17)."""
    seen = set()
    for r, w in recs(data, where):
        check_sourced(r, w, rep)
        if r.get("id") in seen:
            rep.error(w, f"line-up `{r.get('id')}` is listed twice")
        seen.add(r.get("id"))
        if isinstance(r.get("xi"), list) and len(r["xi"]) != 11:
            rep.error(f"{w}.xi", f"has {len(r['xi'])} men, not 11")


def check_bank_rate(data, where: str, rep: Report):
    """FIN-OD: ids once; each series' days in order, each once (ECO-16: one series per `country`, absent = the Bank of
    England's); a rate from 0 to 20 per cent; a source or `placeholder`."""
    seen, last = set(), {}
    for r, w in recs(data, where):
        check_sourced(r, w, rep)
        if r.get("id") in seen:
            rep.error(w, f"bank rate `{r.get('id')}` is listed twice")
        seen.add(r.get("id"))
        day, series = r.get("date"), r.get("country")
        if isinstance(day, str):
            before = last.get(series)
            if before is not None and day <= before:
                rep.error(f"{w}.date", f"{day} is not after the day before it ({before})")
            last[series] = day
        if is_num(r.get("rate")) and not 0 <= r["rate"] <= 20:
            rep.error(f"{w}.rate", "must be a rate from 0 to 20 per cent")


def check_transfer_anchors(data, where: str, rep: Report):
    """TRF-16: ids once; a source or `placeholder`; a man moves between two different clubs; a fee comes with its
    currency and the text as printed (and none without a fee); the same man is not moved twice on one day."""
    seen, days = set(), set()
    for r, w in recs(data, where):
        check_sourced(r, w, rep)
        if r.get("id") in seen:
            rep.error(w, f"anchor `{r.get('id')}` is listed twice")
        seen.add(r.get("id"))
        if r.get("from") is not None and r.get("from") == r.get("to"):
            rep.error(w, "a move is between two different clubs")
        if (r.get("fee") is not None) != (r.get("currency") is not None):
            rep.error(w, "`fee` and `currency` come together")
        if r.get("fee") is not None and not r.get("feeText"):
            rep.error(w, "a fee carries `feeText`, the figure as printed in the source")
        if is_num(r.get("fee")) and r["fee"] <= 0:
            rep.error(f"{w}.fee", "must be above 0")
        key = (r.get("person"), r.get("date"))
        if key in days:
            rep.error(w, f"{r.get('person')} moves twice on {r.get('date')}")
        days.add(key)


def check_staff_anchors(data, where: str, rep: Report):
    """STAFF-ANCHOR: ids once; a source or `placeholder`; the outgoing and incoming men differ; one change per club,
    role and day."""
    seen, days = set(), set()
    for r, w in recs(data, where):
        check_sourced(r, w, rep)
        if r.get("id") in seen:
            rep.error(w, f"staff anchor `{r.get('id')}` is listed twice")
        seen.add(r.get("id"))
        if r.get("outgoing") is not None and r.get("outgoing") == r.get("incoming"):
            rep.error(w, "the outgoing and the incoming man are different")
        key = (r.get("club"), r.get("role"), r.get("date"))
        if key in days:
            rep.error(w, f"{r.get('club')} changes its {r.get('role')} twice on {r.get('date')}")
        days.add(key)


def check_league_distributions(data, where: str, rep: Report):
    """ECO-13: ids once; kind `pools` (1959 on) or `tv` (1964 on); one record per body, kind and season; a total above
    zero; members above zero when given; a source or `placeholder`."""
    seen, keys = set(), set()
    first = {"pools": 1959, "tv": 1964}
    for r, w in recs(data, where):
        check_sourced(r, w, rep)
        if r.get("id") in seen:
            rep.error(w, f"league distribution `{r.get('id')}` is listed twice")
        seen.add(r.get("id"))
        kind = r.get("kind")
        if kind not in first:
            rep.error(f"{w}.kind", "must be `pools` or `tv`")
        elif isinstance(r.get("season"), int) and r["season"] < first[kind]:
            rep.error(f"{w}.season", f"no {kind} money before {first[kind]}")
        key = (r.get("body"), kind, r.get("season"))
        if key in keys:
            rep.error(w, f"{key[0]} {key[1]} {key[2]} is listed twice")
        keys.add(key)
        if is_num(r.get("total")) and r["total"] <= 0:
            rep.error(f"{w}.total", "must be above zero")
        if isinstance(r.get("members"), int) and r["members"] <= 0:
            rep.error(f"{w}.members", "must be above zero")
def _dated_by_country(r, w, rep, last, what):
    check_sourced(r, w, rep)
    day, key = r.get("date"), r.get("country")
    if isinstance(day, str):
        before = last.get(key)
        if before is not None and day <= before:
            rep.error(f"{w}.date", f"{day} is not after the day before it ({before})")
        last[key] = day


def check_admission(data, where: str, rep: Report):
    """ECO-12 (same checks in GameData): ids once; `price` above 0; each country's days in order, each once; a source
    or `placeholder`."""
    seen, last = set(), {}
    for r, w in recs(data, where):
        if r.get("id") in seen:
            rep.error(w, f"admission `{r.get('id')}` is listed twice")
        seen.add(r.get("id"))
        # ADM-REGION: a scoped row (region and/or club list) is its own series: days in order within one scope
        scoped = dict(r)
        scope = (r.get("region"), tuple(r.get("clubs") or ()))
        if scope != (None, ()):
            scoped["country"] = f"{r.get('country')}|{scope}"
        _dated_by_country(scoped, w, rep, last, "admission")
        if isinstance(r.get("clubs"), list) and not r["clubs"]:
            rep.error(f"{w}.clubs", "is empty: leave it out for a region or country row")
        if isinstance(r.get("until"), str) and isinstance(r.get("date"), str) and r["until"] < r["date"]:
            rep.error(f"{w}.until", f"{r['until']} is before the row's date {r['date']}")
        if is_num(r.get("price")) and r["price"] <= 0:
            rep.error(f"{w}.price", "must be above 0")


def check_gate_shares(data, where: str, rep: Report):
    """ECO-12 (same checks in GameData): ids once; `visitorsShare` and `levy` shares from 0 to 0.5; each country's
    days in order, each once; a source or `placeholder`."""
    seen, last = set(), {}
    for r, w in recs(data, where):
        if r.get("id") in seen:
            rep.error(w, f"gate share `{r.get('id')}` is listed twice")
        seen.add(r.get("id"))
        _dated_by_country(r, w, rep, last, "gate share")
        for k in ("visitorsShare", "levy", "cupVisitorsShare", "cupLevy"):
            if is_num(r.get(k)) and not 0 <= r[k] <= 0.5:
                rep.error(f"{w}.{k}", "must be a share from 0 to 0.5")


TRANSFER_POINTERS = ("retainParam", "feeCapParam", "wageCapParam")
DEADLINE_RE = re.compile(r"\d\d-\d\d")


def check_transfer_markets(data, where: str, rep: Report, era_baselines=None):
    """TRF-02: ids once; each country's rows in date order, each day once; `england` (the default market) present; a
    positive fee scale; years with RESIDENCY and a quota with QUOTA only; a strictly amateur body is FREE; a pointer
    needs `eraCompetition` and names a `league.*` parameter of era/baseline.json (retain a flag, caps numbers); a
    deadline MM-DD; a source or `placeholder` (same per-record checks in GameData)."""
    params = {}
    for base, _bw in era_baselines or []:
        for group, values in ((base or {}).get("parameters") or {}).items():
            if isinstance(values, dict):
                for name, v in values.items():
                    params[f"{group}.{name}"] = v
    seen, last, countries = set(), {}, set()
    for r, w in recs(data, where):
        check_sourced(r, w, rep)
        if r.get("id") in seen:
            rep.error(w, f"market `{r.get('id')}` is listed twice")
        seen.add(r.get("id"))
        country, day = r.get("country"), r.get("from")
        countries.add(country)
        if isinstance(day, str):
            before = last.get(country)
            if before is not None and day <= before:
                rep.error(f"{w}.from", f"{day} is not after the row before it ({before})")
            last[country] = day
        if is_num(r.get("feeWeeks")) and r["feeWeeks"] <= 0:
            rep.error(f"{w}.feeWeeks", "must be positive")
        if is_num(r.get("feeSpan")) and r["feeSpan"] < 0:
            rep.error(f"{w}.feeSpan", "must not be negative")
        imp = r.get("foreignImport")
        if (imp == "RESIDENCY") != ("foreignYears" in r):
            rep.error(f"{w}.foreignYears", "is given with RESIDENCY, and only then")
        if (imp == "QUOTA") != ("foreignQuota" in r):
            rep.error(f"{w}.foreignQuota", "is given with QUOTA, and only then")
        if r.get("amateur") == "STRICT" and r.get("system") != "FREE":
            rep.error(f"{w}.system", "a strictly amateur body holds no one: FREE")
        pointers = [f for f in TRANSFER_POINTERS if f in r]
        if pointers and "eraCompetition" not in r:
            rep.error(f"{w}.eraCompetition", "an era parameter pointer needs the competition it is read for")
        for f in pointers:
            name = r[f]
            if not isinstance(name, str) or not name.startswith("league."):
                rep.error(f"{w}.{f}", "must name a `league.*` era parameter")
            elif params and name not in params:
                rep.error(f"{w}.{f}", f"unknown era parameter `{name}` (not in era/baseline.json)")
            elif params:
                flag = isinstance(params[name], bool)
                if (f == "retainParam") != flag:
                    rep.error(f"{w}.{f}", f"`{name}` is a {'flag' if flag else 'number'}: wrong pointer for {f}")
        years = r.get("contractYears")  # TRF-04: the longest engagement a club may sign, in seasons
        if isinstance(years, int) and not 1 <= years <= 5:
            rep.error(f"{w}.contractYears", "must be from 1 to 5")
        if is_num(r.get("signingOnMax")) and r["signingOnMax"] < 0:  # TRF-08
            rep.error(f"{w}.signingOnMax", "must not be negative")
        if is_num(r.get("playerShare")) and not 0 <= r["playerShare"] <= 1:
            rep.error(f"{w}.playerShare", "must be from 0 to 1")
        if (r.get("exitAllowed") == "AGE") != ("exitAge" in r):  # TRF-10
            rep.error(f"{w}.exitAge", "is given with AGE, and only then")
        if isinstance(r.get("foreignOnField"), int) and r["foreignOnField"] < 0:  # TRF-12
            rep.error(f"{w}.foreignOnField", "must not be negative")
        levels = r.get("professionalLevels")  # TRF-13
        if isinstance(levels, int) and (levels < 0 or (levels > 0 and r.get("amateur", "NONE") != "NONE")):
            rep.error(f"{w}.professionalLevels", "must not be negative, and only with a professional body (NONE)")
        bar = r.get("defectorBarMonths")  # TRF-15
        if isinstance(bar, int) and (bar < 1 or r.get("exitAllowed", "OPEN") == "OPEN"):
            rep.error(f"{w}.defectorBarMonths", "must be at least 1, and only where exits are barred (NONE or AGE)")
        deadline = r.get("deadline")
        if isinstance(deadline, str) and not DEADLINE_RE.fullmatch(deadline):
            rep.error(f"{w}.deadline", "must be MM-DD")
        libre = r.get("libreBy")  # ARGD-07
        if isinstance(libre, str) and not DEADLINE_RE.fullmatch(libre):
            rep.error(f"{w}.libreBy", "must be MM-DD")
        if is_num(r.get("libreCompensation")) and r["libreCompensation"] < 0:
            rep.error(f"{w}.libreCompensation", "must not be negative")
        if isinstance(r.get("loanMaxMonths"), int) and r["loanMaxMonths"] < 1:
            rep.error(f"{w}.loanMaxMonths", "must be at least 1")
        if isinstance(r.get("loansPerSeason"), int) and r["loansPerSeason"] < 0:
            rep.error(f"{w}.loansPerSeason", "must not be negative")
        if r.get("playerSharePaidBy") not in (None, "BUYER", "SELLER"):
            rep.error(f"{w}.playerSharePaidBy", "must be BUYER or SELLER")
    defaults = [r for r, _w in recs(data, where) if r.get("default")]
    if data and len(defaults) != 1:  # DC-03b: the default market is data, not a country name in the code
        rep.error(where, f"exactly one row must carry `default: true` (the default market), found {len(defaults)}")


def check_currency_rules(rec: dict, spec_name: str, where: str, rep: Report):
    """ECO-01 (ECONOMY_1965 §2.2, same checks in GameData): minor units at least 1; a positive ratio; a redenomination
    to the money itself is a display switch (ratio 1, a new display or minor units); redenominations in date order and
    inside the money's life; a country's dated currencies in order without overlap."""
    if spec_name == "currency":
        check_sourced(rec, where, rep)
        check_span(rec, where, rep)
        if is_int(rec.get("minorUnits")) and rec["minorUnits"] < 1:
            rep.error(f"{where}.minorUnits", "must be at least 1")
        last = None
        for i, r in enumerate(rec.get("redenominations") or []):
            if not isinstance(r, dict) or not isinstance(r.get("date"), str):
                continue
            w = f"{where}.redenominations[{i}]"
            if last is not None and r["date"] <= last:
                rep.error(f"{w}.date", f"{r['date']} is not after the redenomination before it ({last})")
            last = r["date"]
            if isinstance(rec.get("from"), str) and r["date"] < rec["from"]:
                rep.error(f"{w}.date", f"{r['date']} is before the money's `from` {rec['from']}")
            if r.get("to") == rec.get("id"):
                if is_num(r.get("ratio")) and r["ratio"] != 1:
                    rep.error(f"{w}.ratio", "a redenomination to the same money is a display switch: ratio 1")
                if r.get("display") is None and r.get("minorUnits") is None:
                    rep.error(w, "a display switch changes `display` or `minorUnits`")
    elif spec_name == "redenomination":
        if is_num(rec.get("ratio")) and rec["ratio"] <= 0:
            rep.error(f"{where}.ratio", "must be above 0 (old units per new unit)")
        if is_int(rec.get("minorUnits")) and rec["minorUnits"] < 1:
            rep.error(f"{where}.minorUnits", "must be at least 1")
    elif spec_name == "country":
        periods = rec.get("currencies") if isinstance(rec.get("currencies"), list) else []
        last = None
        for i, c in enumerate(periods):
            if not isinstance(c, dict):
                continue
            w = f"{where}.currencies[{i}]"
            frm, until = c.get("from"), c.get("until")
            if isinstance(frm, str) and isinstance(until, str) and until < frm:
                rep.error(w, f"`until` {until} is before `from` {frm}")
            if i > 0 and not isinstance(frm, str):
                rep.error(f"{w}.from", "only the first currency of a country may have no `from`")
            if last is not None and isinstance(frm, str) and frm <= last:
                rep.error(f"{w}.from", f"{frm} overlaps the currency before it (until {last})")
            if i < len(periods) - 1 and not isinstance(until, str):
                rep.error(f"{w}.until", "only the last currency of a country may have no `until`")
            last = until if isinstance(until, str) else None


def check_currencies(data, where: str, rep: Report):
    """ECO-01: a redenomination's new money starts on its day (its `from`, when given) and the old one ends before
    it; a chain of redenominations never comes back to a money it left."""
    by_id = {r.get("id"): r for r, _ in recs(data, where) if isinstance(r.get("id"), str)}
    for r, w in recs(data, where):
        for i, d in enumerate(r.get("redenominations") or []):
            if not isinstance(d, dict) or d.get("to") == r.get("id"):
                continue
            target = by_id.get(d.get("to"))
            if target is not None and isinstance(target.get("from"), str) and target["from"] != d.get("date"):
                rep.error(f"{w}.redenominations[{i}].date",
                          f"{d.get('date')} is not the day `{d.get('to')}` starts ({target['from']})")
            if isinstance(r.get("until"), str) and isinstance(d.get("date"), str) and r["until"] >= d["date"]:
                rep.error(f"{w}.until", f"{r['until']} is not before the redenomination of {d['date']}")
    for start in by_id:
        seen, cur = {start}, start
        while True:
            nxt = [d.get("to") for d in (by_id.get(cur) or {}).get("redenominations") or []
                   if isinstance(d, dict) and d.get("to") != cur]
            if not nxt:
                break
            cur = nxt[-1]
            if cur in seen:
                rep.error(f"{where} `{start}`", f"redenominations come back to `{cur}`")
                break
            seen.add(cur)


def check_exchange_rates(data, where: str, rep: Report):
    """ECO-02 (same checks in GameData): ids once; exactly one positive `perPivot` / `inPivot`; a money is never its
    own pivot; each money's days in order per market, each once; a source or `placeholder`. ECO-03: a `gold-premium`
    record (and only one) is quoted against `gold-coin` with a `perPivot` from 1 to 10 paper units per gold unit."""
    seen, last = set(), {}
    for r, w in recs(data, where):
        check_sourced(r, w, rep)
        if r.get("id") in seen:
            rep.error(w, f"exchange rate `{r.get('id')}` is listed twice")
        seen.add(r.get("id"))
        given = [k for k in ("perPivot", "inPivot") if r.get(k) is not None]
        if len(given) != 1:
            rep.error(w, "give exactly one of `perPivot` / `inPivot`")
        for k in given:
            if is_num(r.get(k)) and r[k] <= 0:
                rep.error(f"{w}.{k}", "must be above 0")
        if r.get("pivot") is not None and r.get("pivot") == r.get("currency"):
            rep.error(f"{w}.pivot", "a money is not quoted against itself")
        day, key = r.get("date"), (r.get("currency"), r.get("market") or "official")
        if isinstance(day, str):
            before = last.get(key)
            if before is not None and day <= before:
                rep.error(f"{w}.date", f"{day} is not after the day before it ({before})")
            last[key] = day
        premium, coin = r.get("market") == "gold-premium", r.get("pivot") == "gold-coin"
        if premium != coin:
            rep.error(f"{w}.pivot", "a `gold-premium` record is quoted against `gold-coin`, and only it")
        if premium and r.get("perPivot") is None:
            rep.error(w, "a gold premium gives `perPivot` (paper units per gold unit)")
        if premium and is_num(r.get("perPivot")) and not 1 <= r["perPivot"] <= 10:
            rep.error(f"{w}.perPivot", "a gold premium is from 1 to 10 paper units per gold unit")


def check_price_index(data, where: str, rep: Report):
    """ECO-07 (same checks in GameData): ids once; `index` above 0; each country's days in order, each once; a source
    or `placeholder`."""
    seen, last = set(), {}
    for r, w in recs(data, where):
        check_sourced(r, w, rep)
        if r.get("id") in seen:
            rep.error(w, f"price index `{r.get('id')}` is listed twice")
        seen.add(r.get("id"))
        if is_num(r.get("index")) and r["index"] <= 0:
            rep.error(f"{w}.index", "must be above 0")
        day, key = r.get("date"), r.get("country")
        if isinstance(day, str):
            before = last.get(key)
            if before is not None and day <= before:
                rep.error(f"{w}.date", f"{day} is not after the day before it ({before})")
            last[key] = day


def check_injuries(data, where: str, rep: Report):
    """G-02: each kind once; 0 <= minDays <= maxDays; chances and strengthWhileHurt in 0..1; a source or `estimate`."""
    seen = {}
    for r, w in recs(data, where):
        check_sourced(r, w, rep)
        k = r.get("kind")
        if k in seen:
            rep.error(w, f"injury kind `{k}` is listed twice (also {seen[k]})")
        seen[k] = w
        lo, hi = r.get("minDays"), r.get("maxDays")
        if is_num(lo) and lo < 0:
            rep.error(f"{w}.minDays", "must not be negative")
        if is_num(lo) and is_num(hi) and lo > hi:
            rep.error(w, f"minDays {lo} is above maxDays {hi}")
        for f in ("chancePerMatch", "returnChance", "strengthWhileHurt"):
            if is_num(r.get(f)) and not 0 <= r[f] <= 1:
                rep.error(f"{w}.{f}", "must be from 0 to 1")


def check_fans(data, where: str, rep: Report):
    """G-10: each rule once; a positive band, hysteresis from 0 to below band / 2, legend-damping and jitter 0..1."""
    seen: dict = {}
    vals: dict = {}
    for i, r in enumerate(data if isinstance(data, list) else []):
        w = f"{where}[{i}]"
        if not isinstance(r, dict):
            continue
        check_sourced(r, w, rep)
        k = r.get("rule")
        if k in seen:
            rep.error(w, f"fan rule `{k}` is listed twice (also {seen[k]})")
        seen[k] = w
        if is_num(r.get("value")):
            vals[k] = r["value"]
            if k in ("legend-damping", "jitter") and not 0 <= r["value"] <= 1:
                rep.error(f"{w}.value", "must be from 0 to 1")
    band = vals.get("band")
    if band is not None and band <= 0:
        rep.error(where, "`band` must be positive")
    hyst = vals.get("hysteresis")
    if hyst is not None and (hyst < 0 or (band is not None and band > 0 and hyst >= band / 2)):
        rep.error(where, "`hysteresis` must be from 0 to below band / 2")


def check_pools(data, where: str, rep: Report):
    """R-03 pools: a size, foreign-born shares under 1, small whole tendencies with a chance 0-1, a club in one region,
    a real man listed once with `from` <= `until`; sources unless an estimate or placeholder."""
    clubs: dict[str, str] = {}
    people: dict[str, str] = {}
    for r, w in recs(data, where):
        check_sourced(r, w, rep)
        if is_int(r.get("size")) and r["size"] < 1:
            rep.error(f"{w}.size", "must be at least 1")
        if is_int(r.get("monthly")) and r["monthly"] < 0:
            rep.error(f"{w}.monthly", "must not be negative")
        fb = r.get("foreignBorn")
        if isinstance(fb, dict) and sum(x for x in fb.values() if is_num(x)) >= 1:
            rep.error(f"{w}.foreignBorn", "the shares must add up to less than 1")
        cm = r.get("communities")
        if isinstance(cm, dict) and sum(x for x in cm.values() if is_num(x)) >= 1:
            rep.error(f"{w}.communities", "the shares must add up to less than 1")
        if is_int(r.get("from")) and is_int(r.get("until")) and r["until"] < r["from"]:
            rep.error(w, f"`until` {r['until']} is before `from` {r['from']}")
        up = r.get("upbringing")
        if isinstance(up, dict):
            check_sourced(up, f"{w}.upbringing", rep)
            if is_num(up.get("chance")) and not 0 <= up["chance"] <= 1:
                rep.error(f"{w}.upbringing.chance", "must be from 0 to 1")
            t = up.get("tendencies")
            for k, x in (t.items() if isinstance(t, dict) else ()):
                if is_num(x) and (x != int(x) or abs(x) > NUDGE_MAX):
                    rep.error(f"{w}.upbringing.tendencies.{k}",
                              f"a tendency is a whole number from -{NUDGE_MAX} to {NUDGE_MAX}")
        for c in r.get("clubs") or []:
            if isinstance(c, str):
                if c in clubs:
                    rep.error(w, f"club `{c}` is already in pool region `{clubs[c]}`")
                clubs[c] = r.get("id")
        for i, p in enumerate(r.get("people") or []):
            if not isinstance(p, dict):
                continue
            pw = f"{w}.people[{i}]"
            check_sourced(p, pw, rep)
            if is_int(p.get("until")) and is_int(p.get("from")) and p["until"] < p["from"]:
                rep.error(pw, f"`until` {p['until']} is before `from` {p['from']}")
            pid = p.get("person")
            if isinstance(pid, str):
                if pid in people:
                    rep.error(pw, f"`{pid}` is already in pool region `{people[pid]}`")
                people[pid] = r.get("id")


def check_newspapers(data, where: str, rep: Report):
    """R-05 newspapers: a cost and replies above 0, 1 <= replyMinDays <= replyMaxDays; sourced unless a placeholder."""
    for r, w in recs(data, where):
        check_sourced(r, w, rep)
        if is_int(r.get("costPence")) and r["costPence"] < 1:
            rep.error(f"{w}.costPence", "must be at least 1")
        if is_num(r.get("replies")) and r["replies"] <= 0:
            rep.error(f"{w}.replies", "must be above 0")
        lo, hi = r.get("replyMinDays"), r.get("replyMaxDays")
        if is_int(lo) and lo < 1:
            rep.error(f"{w}.replyMinDays", "must be at least 1")
        if is_int(lo) and is_int(hi) and hi < lo:
            rep.error(w, f"`replyMaxDays` {hi} is before `replyMinDays` {lo}")


def check_press_papers(data, where: str, rep: Report):
    """NP-04 papers: one or two columns, gossip 0..3, one fallback paper with no region, a region in one paper only,
    every phrase set non-empty and every phrase a template of {0}..{3} only; sourced unless a placeholder.
    ARG-PLAY-5: a paper with a `country` belongs to that country's own press (The Standard for Argentina): each such
    country needs at least one paper with no `regions` (its first one is the paper its careers read)."""
    seen, fallbacks, own = {}, 0, {}
    for r, w in recs(data, where):
        check_sourced(r, w, rep)
        if is_int(r.get("columns")) and r["columns"] not in (1, 2):
            rep.error(f"{w}.columns", "must be 1 or 2")
        if is_int(r.get("rumourAppetite")) and not 0 <= r["rumourAppetite"] <= 3:
            rep.error(f"{w}.rumourAppetite", "must be 0..3")
        country = r.get("country")
        if isinstance(country, str) and country:
            own.setdefault(country, 0)
            if isinstance(r.get("regions"), list) and not r["regions"]:
                own[country] += 1
        elif isinstance(r.get("regions"), list):
            fallbacks += 0 if r["regions"] else 1
        if isinstance(r.get("regions"), list):
            for x in r["regions"]:
                if x in seen:
                    rep.error(f"{w}.regions", f"`{x}` is already covered by `{seen[x]}`")
                seen[x] = r.get("id")
        for k in ("phrasesWin", "phrasesDraw", "phrasesLoss", "phrasesNeedleWin", "phrasesNeedleLoss"):
            v = r.get(k)
            if isinstance(v, list):
                if not v:
                    rep.error(f"{w}.{k}", "needs at least one phrase")
                for p in v:
                    if isinstance(p, str) and re.search(r"\{(?![0-3]\})", p):
                        rep.error(f"{w}.{k}", f"`{p}`: only {{0}}..{{3}} may be used")
    # DC-03c: England's papers name their country; the default press is the first paper's country (own check below);
    # a season pack adds regional papers to the core fallback (ENG65-AGENTS)
    pack_extra = where.startswith("season-")  # its papers join a press whose own paper the core gives
    if isinstance(data, list) and data and fallbacks != 1 and not pack_extra             and not (isinstance(data[0], dict) and data[0].get("country")):
        rep.error(where, f"exactly one paper must have no `regions` (the fallback), found {fallbacks}")
    for country, n in own.items():
        if n < 1 and not pack_extra:
            rep.error(where, f"the press of `{country}` needs a paper with no `regions` (its own paper)")


def check_agents(data, where: str, rep: Report):
    """R-05 agents: a fee and men offered of at least 1, a small inflation 0..NUDGE_MAX."""
    for r, w in recs(data, where):
        check_sourced(r, w, rep)
        if is_int(r.get("feePence")) and r["feePence"] < 1:
            rep.error(f"{w}.feePence", "must be at least 1")
        if is_int(r.get("names")) and r["names"] < 1:
            rep.error(f"{w}.names", "must be at least 1")
        if is_int(r.get("inflate")) and not 0 <= r["inflate"] <= NUDGE_MAX:
            rep.error(f"{w}.inflate", f"must be from 0 to {NUDGE_MAX}")
        if is_int(r.get("from")) and is_int(r.get("until")) and r["until"] < r["from"]:
            rep.error(w, f"`until` {r['until']} is before `from` {r['from']}")


def check_training_activities(data, where: str, rep: Report):
    """G-09 sessions: trained attributes of the session's group (none for rest); condition >= 0; injury in 0..1."""
    for r, w in recs(data, where):
        check_sourced(r, w, rep)
        group, attrs = r.get("group"), r.get("attributes")
        if isinstance(attrs, list):
            if group == "rest" and attrs:
                rep.error(f"{w}.attributes", "a rest day trains nothing")
            if group in TRAINABLE and not attrs:
                rep.error(f"{w}.attributes", "a session trains at least one attribute")
            for a in attrs:
                if group in TRAINABLE and a not in TRAINABLE[group]:
                    rep.error(f"{w}.attributes", f"`{a}` is not a {group} attribute")
        if is_num(r.get("condition")) and r["condition"] < 0:
            rep.error(f"{w}.condition", "must not be negative")
        if is_num(r.get("injury")) and not 0 <= r["injury"] <= 1:
            rep.error(f"{w}.injury", "must be from 0 to 1")


def check_training_intensities(data, where: str, rep: Report):
    """G-09 intensities: trainedShare, up, down in 0..1 with up + down <= 1; multipliers above 0."""
    for r, w in recs(data, where):
        check_sourced(r, w, rep)
        for f in ("trainedShare", "up", "down"):
            if is_num(r.get(f)) and not 0 <= r[f] <= 1:
                rep.error(f"{w}.{f}", "must be from 0 to 1")
        if is_num(r.get("up")) and is_num(r.get("down")) and r["up"] + r["down"] > 1:
            rep.error(w, "up + down is above 1")
        for f in ("condition", "injury", "drain"):
            if is_num(r.get(f)) and r[f] <= 0:
                rep.error(f"{w}.{f}", "must be above 0")


def check_training_plans(data, where: str, rep: Report):
    """G-09 era plans (one activity a day Monday to Saturday, by the field spec): from <= until."""
    for r, w in recs(data, where):
        check_sourced(r, w, rep)
        if is_int(r.get("from")) and is_int(r.get("until")) and r["until"] < r["from"]:
            rep.error(w, f"`until` {r['until']} is before `from` {r['from']}")


def check_training_weeks(data, where: str, rep: Report):
    """G-09 special weeks: days 1..7, a cost and a boost above 0, injury in 0..1."""
    for r, w in recs(data, where):
        check_sourced(r, w, rep)
        if is_int(r.get("days")) and not 1 <= r["days"] <= 7:
            rep.error(f"{w}.days", "must be from 1 to 7")
        if is_int(r.get("costPence")) and r["costPence"] < 1:
            rep.error(f"{w}.costPence", "must be at least 1")
        if is_num(r.get("condition")) and r["condition"] <= 0:
            rep.error(f"{w}.condition", "must be above 0")
        if is_num(r.get("injury")) and not 0 <= r["injury"] <= 1:
            rep.error(f"{w}.injury", "must be from 0 to 1")


def check_training_templates(data, where: str, rep: Report):
    """TR-2t templates: the AI months (when given) are 1..12."""
    for r, w in recs(data, where):
        check_sourced(r, w, rep)
        for f in ("aiFromMonth", "aiUntilMonth"):
            if is_int(r.get(f)) and not 1 <= r[f] <= 12:
                rep.error(f"{w}.{f}", "must be from 1 to 12")


def check_training_rules(data, where: str, rep: Report):
    """G-09 rules: values not negative."""
    for r, w in recs(data, where):
        check_sourced(r, w, rep)
        if is_num(r.get("value")) and r["value"] < 0:
            rep.error(f"{w}.value", "must not be negative")


# pack file -> its extra checks (beyond the field spec)
FILE_CHECKS = {"recruitment/rules.json": check_rule_records, "recruitment/wages.json": check_wages,
               "recruitment/origins.json": check_origins, "recruitment/origin_clubs.json": check_sources_listed,
               "languages.json": check_sources_listed, "areas.json": check_areas, "language_rates.json": check_rates,
               "injuries.json": check_injuries, "fans.json": check_fans,
               "health/influenza.json": check_influenza, "health/tuning.json": check_vice_tuning, "health/treatments.json": check_treatment_options,
               "training/tuning.json": check_training_tuning,
               "club/stature.json": check_stature_tuning,
               "club/board_traits.json": check_board_traits,
               "detail/presets.json": check_detail_presets,
               "cups/charity_cups.json": check_charity_cups, "cups/charity_tuning.json": check_charity_tuning,
               "travel/tuning.json": check_travel_tuning,
               "orders/tuning.json": check_orders_tuning,
               "internationals/home_championship.json": check_internationals,
               "internationals/competitions.json": check_international_competitions,
               "internationals/selection.json": check_national_selection,
               "internationals/sides.json": check_national_sides,
               "internationals/capped.json": check_national_capped,
               "internationals/lineups.json": check_national_lineups,
               "internationals/editions.json": check_tournament_editions,
               "internationals/windows.json": check_national_windows,
               "internationals/posts.json": check_national_posts,
               "finances/bank_rate.json": check_bank_rate,
               "transfers/anchors.json": check_transfer_anchors,
               "staff/anchors.json": check_staff_anchors,
               "finances/league_distributions.json": check_league_distributions,
               "finances/admission.json": check_admission,
               "finances/gate_shares.json": check_gate_shares,
               "currencies.json": check_currencies,
               "exchange_rates.json": check_exchange_rates,
               "price_index.json": check_price_index,
               "recruitment/pools.json": check_pools,
               "recruitment/newspapers.json": check_newspapers, "recruitment/agents.json": check_agents,
               "press/papers.json": check_press_papers,
               "training/activities.json": check_training_activities,
               "training/intensities.json": check_training_intensities,
               "training/plans.json": check_training_plans, "training/weeks.json": check_training_weeks,
               "training/rules.json": check_training_rules,
               "training/templates.json": check_training_templates}


def check_results(data: list, where: str, sid: str, season: dict | None, rep: Report):
    """A result is either played (both goals, a date) or a walkover (`walkover` = one of the two clubs, no goals);
    its edition belongs to its own season. Checked here because the field spec can't say "one or the other"."""
    own = {e.get("id") for e in (season or {}).get("editions") or [] if isinstance(e, dict)}
    for i, r in enumerate(data):
        if not isinstance(r, dict):
            continue
        rw = f"{where}[{i}]"
        goals = [r.get("homeGoals"), r.get("awayGoals")]
        if r.get("walkover") is not None:
            if any(g is not None for g in goals):
                rep.error(rw, "a walkover has no goals")
            if r["walkover"] not in (r.get("home"), r.get("away")):
                rep.error(rw, f"walkover `{r['walkover']}` is neither the home nor the away club")
        elif any(g is None for g in goals) or r.get("date") is None:
            rep.error(rw, "a played match needs `date`, `homeGoals` and `awayGoals` (or `walkover`)")
        if r.get("home") is not None and r.get("home") == r.get("away"):
            rep.error(rw, "home and away are the same club")
        if isinstance(r.get("edition"), str) and r["edition"] not in own:
            rep.error(rw, f"edition `{r['edition']}` is not an edition of season {sid}")


def check_economies(data: list, where: str, rep: Report):
    """G-12a: money and admission are not negative, the crowd, overheads and friendly chance are shares 0-1, one
    record per standing."""
    seen = Counter()
    for i, e in enumerate(data):
        if not isinstance(e, dict):
            continue
        rw = f"{where}[{i}]"
        seen[(e.get("standing"), e.get("country"))] += 1
        for f in ("startingBalance", "leagueAdmissionPence", "cupAdmissionPence", "friendlyAdmissionPence",
                  "subscriptions", "friendlyCrowdMax", "friendlyGuarantee", "leagueCrowdScale", "leagueCrowdPull"):
            v = e.get(f)
            if isinstance(v, (int, float)) and not isinstance(v, bool) and v < 0:
                rep.error(rw, f"`{f}` {v} is negative")
        for f in ("friendlyCrowd", "overheads", "friendlyChance", "idleFriendlyChance", "friendlyGateShare", "domesticGuaranteeShare",
                  "wageShare"):
            v = e.get(f)
            if isinstance(v, (int, float)) and not isinstance(v, bool) and not 0 <= v <= 1:
                rep.error(rw, f"`{f}` {v} is outside 0-1")
        steps = e.get("admissionSteps")
        if isinstance(steps, list):
            for v in steps:
                if isinstance(v, (int, float)) and not isinstance(v, bool) and v <= 0:
                    rep.error(rw, f"`admissionSteps` has {v}, not above 0")
    for (standing, country), n in seen.items():
        if n > 1:
            rep.error(where, f"standing `{standing}`{' of ' + country if country else ''} has {n} economies")


def check_contract_bands(data: list, where: str, rep: Report):
    """G-04: shares are 0-1, money is not negative and min <= max, squads can field eleven, one band per standing;
    only the `amateur` band lists clubs."""
    seen = Counter()
    for i, b in enumerate(data):
        if not isinstance(b, dict):
            continue
        rw = f"{where}[{i}]"
        seen[(b.get("standing"), b.get("country"))] += 1
        for f in ("professionalShare", "summerPayShare"):
            v = b.get(f)
            if isinstance(v, (int, float)) and not isinstance(v, bool) and not 0 <= v <= 1:
                rep.error(rw, f"`{f}` {v} is outside 0-1")
        for f in ("seasonWageMin", "seasonWageMax", "summerWageMin", "summerWageMax", "amateurExpenses"):
            v = b.get(f)
            if isinstance(v, (int, float)) and not isinstance(v, bool) and v < 0:
                rep.error(rw, f"`{f}` {v} is negative")
        for lo, hi in (("seasonWageMin", "seasonWageMax"), ("summerWageMin", "summerWageMax")):
            a, z = b.get(lo), b.get(hi)
            if all(isinstance(x, (int, float)) and not isinstance(x, bool) for x in (a, z)) and a > z:
                rep.error(rw, f"`{lo}` {a} is above `{hi}` {z}")
        m, s = b.get("minimumSquad"), b.get("squadSize")
        if isinstance(m, int) and not isinstance(m, bool) and m < 11:
            rep.error(rw, f"`minimumSquad` {m} cannot field eleven")
        if all(isinstance(x, int) and not isinstance(x, bool) for x in (m, s)) and m > s:
            rep.error(rw, f"`minimumSquad` {m} is above `squadSize` {s}")
        if b.get("clubs") and b.get("standing") != "amateur":
            rep.error(rw, "only the `amateur` band lists clubs")
    for (standing, country), n in seen.items():
        if n > 1:
            rep.error(where, f"standing `{standing}`{' of ' + country if country else ''} has {n} bands")
def parse_date(v) -> date | None:
    """A whole calendar date yyyy-mm-dd, or None."""
    if not isinstance(v, str) or not re.fullmatch(r"\d{4}-\d{2}-\d{2}", v):
        return None
    try:
        return date.fromisoformat(v)
    except ValueError:
        return None


def is_number(v) -> bool:
    return isinstance(v, (int, float)) and not isinstance(v, bool)


def read_bundle_values(root: Path) -> dict[str, dict[str, str]] | None:
    """Bundle name -> key -> non-empty value (mods/language next to the gamedata folder, fragments included), or None."""
    folder = root.parent / "mods" / "language"
    if not folder.is_dir():
        return None
    # SPD-02: ~1900 small files, read five times per validate() before; one read per (file, mtime, size) now
    sig = _bundle_signature(folder)
    out = _BUNDLE_CACHE.get(sig)  # keyed by content stamp, not path: a copytree keeps mtime and size, so test copies hit
    if out is None:
        out = _BUNDLE_CACHE[sig] = _read_bundle_values(folder)
    return out


_BUNDLE_CACHE: dict = {}


def _bundle_signature(folder: Path) -> tuple:
    """(relative path, mtime_ns, size) of every .properties file under the language folder (scandir stats are cheap)."""
    sig = []
    stack = [str(folder)]
    while stack:
        with os.scandir(stack.pop()) as it:
            for e in it:
                if e.is_dir():
                    stack.append(e.path)
                elif e.name.endswith(".properties"):
                    st = e.stat()
                    sig.append((os.path.relpath(e.path, folder), st.st_mtime_ns, st.st_size))
    return tuple(sorted(sig))


def _read_bundle_values(folder: Path) -> dict[str, dict[str, str]]:
    def read(f: Path, values: dict[str, str]) -> None:
        for line in f.read_text(encoding="utf-8").splitlines():
            if "=" in line and not line.lstrip().startswith("#"):
                k, v = line.split("=", 1)
                if v.strip():
                    values.setdefault(k.strip(), v)

    def fragments(lang: str) -> dict[str, str]:
        # BUNDLE-FRAG: mods/language/fragments/<lang>/*.properties, in file-name order
        values: dict[str, str] = {}
        for f in sorted((folder / "fragments" / lang).glob("*.properties")):
            read(f, values)
        return values

    english = fragments("en_uk")
    by_lang = {"en_uk": english}
    out: dict[str, dict[str, str]] = {}
    for b in BUNDLES:
        values: dict[str, str] = {}
        f = folder / f"{b}.properties"
        if f.exists():
            read(f, values)
        lang = b[len("BaseBundle_"):]
        if lang not in by_lang:
            by_lang[lang] = fragments(lang)
        for k, v in {**english, **by_lang[lang]}.items():
            values.setdefault(k, v)  # a language's fragment first, then the en_uk fragment
        out[b] = values
    return out


def read_bundle_keys(root: Path) -> dict[str, set[str]] | None:
    """Bundle name -> keys with a non-empty value (mods/language next to the gamedata folder), or None."""
    values = read_bundle_values(root)
    return None if values is None else {b: set(v) for b, v in values.items()}


def atmo_bound(v, last: bool):
    """An atmosphere `from` / `to`: a year int, or yyyy / yyyy-mm / yyyy-mm-dd; `from` = first day, `to` = last day."""
    import calendar
    import datetime
    if isinstance(v, bool):
        return None
    if isinstance(v, int):
        v = str(v)
    if not isinstance(v, str) or not DATE_RE.match(v):
        return None
    p = [int(x) for x in v.split("-")]
    if len(p) == 1:
        return datetime.date(p[0], 12, 31) if last else datetime.date(p[0], 1, 1)
    if len(p) == 2:
        return datetime.date(p[0], p[1], calendar.monthrange(p[0], p[1])[1] if last else 1)
    return datetime.date(*p)


def check_street_lamps(files: list, rep: Report):
    """VIEW-LAMPS-ERA: era/street_lamps.json rows: a known lamp kind, an RRGGBB colour, a brightness in (0, 1], `from` /
    `to` as atmosphere bounds, `to` not before `from`, a source unless estimate/placeholder, and no two rows overlapping."""
    import re
    seen: dict[str, str] = {}
    spans: list[tuple] = []
    for data, where in files:
        rows = data.get("rows") if isinstance(data, dict) else None
        if not isinstance(rows, list):
            rep.error(where, "expected an object with a `rows` list")
            continue
        for i, row in enumerate(rows):
            w = f"{where}.rows[{i}]" + (f" `{row['id']}`" if isinstance(row, dict) and isinstance(row.get("id"), str) else "")
            check_record(row, "era_street_lamp", w, rep, [])
            if not isinstance(row, dict):
                continue
            rid = row.get("id")
            if isinstance(rid, str):
                if rid.lower() in seen:
                    rep.error(w, f"duplicate row id `{rid}` (also {seen[rid.lower()]})")
                seen[rid.lower()] = w
            if isinstance(row.get("kind"), str) and row["kind"] not in ERA_LAMP_KINDS:
                rep.error(f"{w}.kind", f"unknown lamp kind `{row['kind']}` (allowed: {sorted(ERA_LAMP_KINDS)})")
            if isinstance(row.get("rgb"), str) and not re.fullmatch(r"[0-9A-Fa-f]{6}", row["rgb"]):
                rep.error(f"{w}.rgb", "must be six hex digits RRGGBB")
            b = row.get("brightness")
            if is_num(b) and not 0 < b <= 1:
                rep.error(f"{w}.brightness", "must be above 0 and at most 1")
            frm = atmo_bound(row.get("from"), False)
            to = atmo_bound(row.get("to"), True) if row.get("to") is not None else None
            if "from" in row and frm is None:
                rep.error(f"{w}.from", "must be a year or a date yyyy / yyyy-mm / yyyy-mm-dd")
            if row.get("to") is not None and to is None:
                rep.error(f"{w}.to", "must be null, a year or a date yyyy / yyyy-mm / yyyy-mm-dd")
            if frm and to and to < frm:
                rep.error(w, f"`to` {row['to']} is before `from` {row['from']}")
            check_sourced(row, w, rep)
            if frm:
                spans.append((frm, to, w))
    for a in range(len(spans)):
        for b2 in range(a + 1, len(spans)):
            fa, ta, wa = spans[a]
            fb, tb, wb = spans[b2]
            if (ta is None or ta >= fb) and (tb is None or tb >= fa):
                rep.error(wa, f"street lamp rows overlap in time (also {wb})")


SCORING_KNOBS = {"goals": (0.1, 3.0), "homeAdvantage": (0.8, 1.6), "strengthExponent": (0.5, 5.0),
                 "drawPull": (-0.5, 0.5)}


def check_positions(files: list, countries: set, rep: Report):
    """POS-a: era/positions.json: sets of places (an id, a line goal/defence/midfield/attack, `from` stored position
    data ids, optional `skills` names and `side` right/left) and dated rows (`set` known, `from` yyyy-mm-dd, a known
    country or none, a source unless estimate/placeholder, no two rows of one country on one day). PositionEra.parse
    repeats these checks."""
    sets: set = set()
    rows = []
    for data, where in files:
        if not isinstance(data, dict) or not isinstance(data.get("sets"), list) or not isinstance(data.get("rows"), list):
            rep.error(where, "expected an object with `sets` and `rows` lists")
            continue
        for i, st in enumerate(data["sets"]):
            w = f"{where}.sets[{i}]"
            places = st.get("places") if isinstance(st, dict) else None
            if not isinstance(st, dict) or not isinstance(st.get("id"), str) or not isinstance(places, list) or not places:
                rep.error(w, "a set needs an `id` and a non-empty `places` list")
                continue
            sets.add(st["id"])
            for j, pl in enumerate(places):
                pw = f"{w}.places[{j}]"
                if not isinstance(pl, dict) or not isinstance(pl.get("id"), str):
                    rep.error(pw, "a place needs an `id`")
                    continue
                for k in pl:
                    if k not in ("id", "line", "from", "skills", "side"):
                        rep.error(pw, f"unknown field `{k}`")
                if pl.get("line") not in PLACE_LINES:
                    rep.error(f"{pw}.line", f"expected one of {sorted(PLACE_LINES)}")
                frm = pl.get("from")
                if not isinstance(frm, list) or not frm or any(x not in STORED_POSITIONS for x in frm):
                    rep.error(f"{pw}.from", f"a non-empty list of stored positions {sorted(STORED_POSITIONS)}")
                if "skills" in pl and not (isinstance(pl["skills"], list) and all(isinstance(x, str) for x in pl["skills"])):
                    rep.error(f"{pw}.skills", "a list of attribute names")
                if "side" in pl and pl["side"] not in ("right", "left"):
                    rep.error(f"{pw}.side", "right or left")
        for i, row in enumerate(data["rows"]):
            rows.append((row, f"{where}.rows[{i}]"))
    starts: dict = {}
    for row, w in rows:
        check_record(row, "era_position_row", w, rep, [])
        if not isinstance(row, dict):
            continue
        if isinstance(row.get("set"), str) and row["set"] not in sets:
            rep.error(f"{w}.set", f"unknown set `{row['set']}`")
        country = row.get("country")
        if isinstance(country, str) and country not in countries:
            rep.error(f"{w}.country", f"unknown country `{country}`")
        frm = row.get("from")
        if isinstance(frm, str):
            try:
                date.fromisoformat(frm)
            except ValueError:
                rep.error(f"{w}.from", "must be a date yyyy-mm-dd")
            key = (frm, country)
            if key in starts and starts[key] != row.get("id"):
                rep.error(w, f"two position rows start on {frm} for {country or 'the default'}")
            starts[key] = row.get("id")
        check_sourced(row, w, rep)


def check_scoring(files: list, countries: set, competitions: set, rep: Report):
    """CAL-DATA, CAL-65d/e: era/scoring.json rows (the engines' scoring level by date, country and competition): a
    `from` date yyyy-mm-dd, a known country and/or competition or none (the default), at least one knob (goals /
    homeAdvantage / strengthExponent / drawPull in range, or `ecs`, an object of dotted tuning paths to numbers), a
    source unless estimate/placeholder, and no two rows of one scope on one day. EraScoring.parse repeats these
    checks."""
    import re
    seen: dict[str, str] = {}
    starts: dict[tuple, str] = {}
    for data, where in files:
        rows = data.get("rows") if isinstance(data, dict) else None
        if not isinstance(rows, list):
            rep.error(where, "expected an object with a `rows` list")
            continue
        for i, row in enumerate(rows):
            w = f"{where}.rows[{i}]" + (f" `{row['id']}`" if isinstance(row, dict) and isinstance(row.get("id"), str) else "")
            check_record(row, "era_scoring", w, rep, [])
            if not isinstance(row, dict):
                continue
            rid = row.get("id")
            if isinstance(rid, str):
                if rid.lower() in seen:
                    rep.error(w, f"duplicate row id `{rid}` (also {seen[rid.lower()]})")
                seen[rid.lower()] = w
            frm = row.get("from")
            if isinstance(frm, str):
                try:
                    date.fromisoformat(frm)
                except ValueError:
                    rep.error(f"{w}.from", "must be a date yyyy-mm-dd")
                    frm = None
            country = row.get("country")
            if isinstance(country, str) and country not in countries:
                rep.error(f"{w}.country", f"unknown country `{country}`")
            competition = row.get("competition")
            if isinstance(competition, str) and competition not in competitions:
                rep.error(f"{w}.competition", f"unknown competition `{competition}`")
            for f, (lo, hi) in SCORING_KNOBS.items():
                if is_num(row.get(f)) and f != "drawPull" and not row[f] > 0:
                    rep.error(f"{w}.{f}", "must be above 0")
                elif is_num(row.get(f)) and not lo <= row[f] <= hi:
                    rep.error(f"{w}.{f}", f"must be a number {lo}..{hi}")
            ecs = row.get("ecs")
            if not any(f in row for f in SCORING_KNOBS) and not ecs:
                rep.error(w, f"sets no knob ({', '.join(sorted(SCORING_KNOBS))} or ecs)")
            if ecs is not None:
                if not isinstance(ecs, dict):
                    rep.error(f"{w}.ecs", "must be an object of tuning paths to numbers")
                else:
                    for k, v in ecs.items():
                        if not re.fullmatch(r"[a-z][A-Za-z]*[.][a-z][A-Za-z]*", k):
                            rep.error(f"{w}.ecs", f"`{k}` is not a tuning path (group.name)")
                        if not is_num(v):
                            rep.error(f"{w}.ecs.{k}", "must be a number")
            check_sourced(row, w, rep)
            if isinstance(frm, str):
                key = (frm, country, competition)
                if key in starts:
                    rep.error(w, f"two scoring rows start on {frm} for {country or 'the default'} (also {starts[key]})")
                starts[key] = w
ADVERT_STYLES = {"painted", "enamel"}
ADVERT_SITES = {"roof", "fascia", "hoarding"}
ADVERT_ENAMEL_FROM = 1925  # brighter enamel signs: 1930s on (placeholder, D30)
# real company and product names that must never appear (the repo is public, trademarks): a made-up brand never matches
ADVERT_REAL_NAMES = {
    "pears", "bovril", "cadbury", "cadburys", "fry", "frys", "rowntree", "rowntrees", "lipton", "horlicks", "oxo",
    "hovis", "bisto", "guinness", "bass", "whitbread", "watneys", "courage", "worthington", "gillette", "wilkinson",
    "castrol", "shell", "esso", "bp", "mobil", "texaco", "wills", "players", "woodbine", "woodbines", "capstan",
    "craven", "embassy", "benson", "hedges", "camel", "marlboro", "raleigh",
    "humber", "rudge", "sunlight", "lux", "persil", "lifebuoy", "wrights", "ovaltine", "typhoo", "lyons", "kelloggs",
    "coca", "cola", "pepsi", "tizer", "lucozade", "brylcreem", "bovril", "marmite", "bisto", "schweppes", "carling",
    "stella", "kestrel", "fosters", "tennents", "heineken", "carlsberg", "budweiser", "boddingtons", "newcastle",
    "dunhill", "ronson", "sturmey",
}


def check_adverts(data, where: str, atmo_files: list, rep: Report):
    """VIEW-ADVERTS: gfx/adverts.json: made-up brands only, every brand inside its era window (not before the `adverts`
    atmosphere row's first year, inside its product's window, enamel signs only from 1925), a style, sites, an RRGGBB
    colour set, slogans, no real company name, and every brand id unique."""
    if not isinstance(data, dict) or not isinstance(data.get("brands"), list) or not isinstance(data.get("products"), dict):
        rep.error(where, "expected an object with `products` and a `brands` list")
        return
    first = data.get("firstYear")
    if not is_int(first):
        rep.error(where, "`firstYear` must be a year")
        return
    for adata, awhere in atmo_files:
        for r in (adata.get("rows") if isinstance(adata, dict) else None) or []:
            if isinstance(r, dict) and r.get("effect") == "adverts":
                b = atmo_bound(r.get("from"), False)
                if b is not None and b.year != first:
                    rep.error(awhere, f"the `adverts` row starts in {b.year} but {where} firstYear is {first}")
            if isinstance(r, dict) and r.get("effect") == "adverts-boards":
                # VIEW-ADVERTS-2: pitch-side boards: not before the stand signs, placeholder, and a hoarding brand must
                # hang in the row's first year or the boards would be bare
                b = atmo_bound(r.get("from"), False)
                if b is None:
                    rep.error(awhere, "the `adverts-boards` row needs a `from` date")
                    continue
                if b.year < first:
                    rep.error(awhere, f"the `adverts-boards` row starts in {b.year}, before the first advert year {first}")
                if r.get("confidence") != "placeholder":
                    rep.error(awhere, "the `adverts-boards` row must be `placeholder` (D30)")
                if not any(isinstance(br, dict) and "hoarding" in (br.get("sites") or []) and is_int(br.get("from"))
                           and br["from"] <= b.year and (br.get("to") is None or br["to"] > b.year)
                           for br in data.get("brands", [])):
                    rep.error(awhere, f"no hoarding brand covers {b.year}, the first year of the `adverts-boards` row")
    products = data["products"]
    for name, p in products.items():
        if not isinstance(p, dict) or not is_int(p.get("from")) or (p.get("to") is not None and not is_int(p.get("to"))):
            rep.error(f"{where}.products.{name}", "expected {from: year, to: year or null}")
    seen: set = set()
    for i, b in enumerate(data["brands"]):
        w = f"{where}.brands[{i}]" + (f" `{b['id']}`" if isinstance(b, dict) and isinstance(b.get("id"), str) else "")
        if not isinstance(b, dict):
            rep.error(w, "expected an object")
            continue
        bid = b.get("id")
        if not isinstance(bid, str) or re.fullmatch(r"[a-z0-9-]+", bid) is None:
            rep.error(w, "`id` must be lower-case letters, digits and dashes")
        elif bid in seen:
            rep.error(w, f"duplicate brand id `{bid}`")
        else:
            seen.add(bid)
        if not isinstance(b.get("name"), str) or not b["name"].strip():
            rep.error(w, "`name` is missing")
        else:
            for word in re.findall(r"[a-z]+", b["name"].lower().replace("'s", "")):
                if word in ADVERT_REAL_NAMES:
                    rep.error(f"{w}.name", f"`{word}` is a real company or product name: made-up brands only")
        for k in ("bg", "fg", "trim"):
            if not isinstance(b.get(k), str) or not re.fullmatch(r"[0-9A-Fa-f]{6}", b[k]):
                rep.error(f"{w}.{k}", "must be six hex digits RRGGBB")
        if b.get("style") not in ADVERT_STYLES:
            rep.error(f"{w}.style", f"must be one of {sorted(ADVERT_STYLES)}")
        sites = b.get("sites")
        if not isinstance(sites, list) or not sites or any(s not in ADVERT_SITES for s in sites):
            rep.error(f"{w}.sites", f"a non-empty list from {sorted(ADVERT_SITES)}")
        sl = b.get("slogans")
        if not isinstance(sl, list) or not sl or any(not isinstance(s, str) or not s.strip() for s in sl):
            rep.error(f"{w}.slogans", "a non-empty list of strings")
        if b.get("status") != "placeholder":
            rep.error(f"{w}.status", "must be `placeholder` (D30)")
        frm, to = b.get("from"), b.get("to")
        if not is_int(frm) or (to is not None and not is_int(to)):
            rep.error(w, "`from` must be a year and `to` a year or null")
            continue
        if frm < first:
            rep.error(w, f"from {frm} is before the first advert year {first} (no adverts in 1888)")
        if to is not None and to < frm:
            rep.error(w, f"`to` {to} is before `from` {frm}")
        prod = products.get(b.get("product"))
        if not isinstance(prod, dict) or not is_int(prod.get("from")):
            rep.error(f"{w}.product", f"unknown product `{b.get('product')}`")
        else:
            if frm < prod["from"]:
                rep.error(w, f"{b.get('product')} signs start {frm}, before the product's window opens ({prod['from']})")
            if prod.get("to") is not None and (to is None or to > prod["to"]):
                rep.error(w, f"runs past the product's window (to {prod['to']})")
        if b.get("style") == "enamel" and frm < ADVERT_ENAMEL_FROM:
            rep.error(w, f"enamel signs start in {ADVERT_ENAMEL_FROM}, not {frm}")


def check_bodies(data, where: str, rep: Report):
    """W-05: era/bodies.json: unique body ids that are era authorities, a meeting day MM-DD, a `from` date, a majority
    in (0.5, 1], members (id + weight above 0) or memberClubs, seats at least 1, a confidence and a source."""
    if not isinstance(data, dict) or not isinstance(data.get("bodies"), list):
        rep.error(where, "expected an object with a `bodies` list")
        return
    seen: set = set()
    for i, b in enumerate(data["bodies"]):
        w = f"{where}.bodies[{i}]"
        if not isinstance(b, dict):
            rep.error(w, "expected an object")
            continue
        bid = b.get("id")
        if not isinstance(bid, str) or re.fullmatch(r"[a-z0-9-]+", bid) is None:
            rep.error(f"{w}.id", "expected a lower-case id")
        if bid in seen:
            rep.error(f"{w}.id", f"duplicate body `{bid}`")
        seen.add(bid)
        if not isinstance(b.get("name"), str) or not b["name"].strip():
            rep.error(f"{w}.name", "required")
        meets = b.get("meets")
        try:
            date(2001, int(str(meets)[0:2]), int(str(meets)[3:5]))
            ok = isinstance(meets, str) and re.fullmatch(r"\d\d-\d\d", meets) is not None
        except (ValueError, TypeError):
            ok = False
        # GBH-02: a body with no `meets` has no yearly meeting (it sits nowhere yet)
        if "meets" in b and not ok:
            rep.error(f"{w}.meets", "expected a month-day MM-DD")
        if "meets" not in b and bid in ERA_AUTHORITIES and bid != "unknown":
            rep.error(f"{w}.meets", f"`{bid}` owns V events and needs a meeting day MM-DD")
        try:
            date.fromisoformat(str(b.get("from")))
        except ValueError:
            rep.error(f"{w}.from", "expected a date yyyy-mm-dd")
        maj = b.get("majority")
        if isinstance(maj, dict):  # GBH-02: {"default": share, "<power>": share}
            if "default" not in maj:
                rep.error(f"{w}.majority", "an object needs `default`")
            for pk, pv in maj.items():
                if pk != "default" and pk not in BODY_POWERS:
                    rep.error(f"{w}.majority.{pk}", f"not a power ({sorted(BODY_POWERS)})")
                if not is_num(pv) or not 0.5 < pv <= 1:
                    rep.error(f"{w}.majority.{pk}", "expected a share above 0.5 and at most 1")
        elif not is_num(maj) or not 0.5 < maj <= 1:
            rep.error(f"{w}.majority", "expected a share above 0.5 and at most 1")
        members = b.get("members")
        if members is None and not isinstance(b.get("memberClubs"), str):
            rep.error(w, "needs `members` or `memberClubs`")
        if members is not None:
            if not isinstance(members, list) or not members:
                rep.error(f"{w}.members", "expected a non-empty list")
            else:
                for j, m in enumerate(members):
                    if not isinstance(m, dict) or not isinstance(m.get("id"), str) or not is_num(m.get("weight")) \
                            or m["weight"] <= 0:
                        rep.error(f"{w}.members[{j}]", "expected {id, weight above 0}")
                    else:
                        check_body_span(m, f"{w}.members[{j}]", rep)
        if "seats" in b and (not is_int(b["seats"]) or b["seats"] < 1):
            rep.error(f"{w}.seats", "expected an integer of at least 1")
        if b.get("confidence") not in ERA_CONFIDENCE:
            rep.error(f"{w}.confidence", f"expected one of {sorted(ERA_CONFIDENCE)}")
        if not isinstance(b.get("sources"), list) or not b["sources"]:
            rep.error(f"{w}.sources", "at least one source")
        for k in b:  # GBH-02: unknown fields are rejected
            if k not in BODY_FIELDS:
                rep.error(f"{w}.{k}", "unknown field")
        check_body_v2(b, w, rep)
        # PROMO-BODIES: the charter rows (R-734): seats, majority, meetings, quorum and powers, each with its own source
        for j, c in enumerate(b.get("charter", [])):
            cw = f"{w}.charter[{j}]"
            if not isinstance(c, dict) or not isinstance(c.get("field"), str) or not isinstance(c.get("text"), str):
                rep.error(cw, "expected {field, from, text, confidence, sources}")
                continue
            if c.get("confidence") not in ERA_CONFIDENCE:
                rep.error(f"{cw}.confidence", f"expected one of {sorted(ERA_CONFIDENCE)}")
            if not isinstance(c.get("sources"), list) or not c["sources"]:
                rep.error(f"{cw}.sources", "at least one source")


BODY_POWERS = {"laws", "eligibility", "wages-transfers", "competition", "internationals", "discipline", "grounds"}
BODY_FIELDS = {"id", "name", "from", "meets", "majority", "members", "memberClubs", "seats", "confidence", "sources",
               "notes", "charter", "kind", "country", "authority", "parents", "powers", "offices", "dissolved",
               "founding", "nameHistory"}
# W65-04 (D73, WORLD_1965 4.2): `world` (FIFA) and `confederation` (GOVERNING_BODIES 2.1)
BODY_KINDS = {"international", "national", "league", "county", "regional", "federation", "world", "confederation", "committee"}


def _body_date(v):
    try:
        return date.fromisoformat(str(v))
    except ValueError:
        return None


def check_body_span(r: dict, w: str, rep: Report):
    """A dated row (member, parent, power): optional `from` and `until` dates, `until` after `from`."""
    d = {}
    for k in ("from", "until"):
        if r.get(k) is not None:
            d[k] = _body_date(r[k])
            if d[k] is None:
                rep.error(f"{w}.{k}", "expected a date yyyy-mm-dd")
    if d.get("from") and d.get("until") and d["until"] <= d["from"]:
        rep.error(f"{w}.until", "not after `from`")


def check_body_v2(b: dict, w: str, rep: Report):
    """GBH-02 (GOVERNING_BODIES 5.1/5.2): the optional kind, country, authority, parents, powers, offices, dissolved,
    founding; every field is absent in a v1 body."""
    if "kind" in b and b["kind"] not in BODY_KINDS:
        rep.error(f"{w}.kind", f"expected one of {sorted(BODY_KINDS)}")
    for k in ("country", "authority"):
        if k in b and (not isinstance(b[k], str) or not b[k]):
            rep.error(f"{w}.{k}", "expected an id")
    start = _body_date(b.get("from"))
    if b.get("dissolved") is not None:
        d = _body_date(b["dissolved"])
        if d is None or (start and d <= start):
            rep.error(f"{w}.dissolved", "expected a date after `from`")
    for j, p in enumerate(b.get("parents", [])):
        pw = f"{w}.parents[{j}]"
        if not isinstance(p, dict) or not isinstance(p.get("id"), str):
            rep.error(pw, "expected {id, from, until}")
        else:
            check_body_span(p, pw, rep)
    for j, p in enumerate(b.get("powers", [])):
        pw = f"{w}.powers[{j}]"
        if not isinstance(p, dict) or p.get("power") not in BODY_POWERS:
            rep.error(pw, f"expected {{power, from, until}} with a power from {sorted(BODY_POWERS)}")
        else:
            check_body_span(p, pw, rep)
    for j, o in enumerate(b.get("offices", [])):
        if not isinstance(o, dict) or not isinstance(o.get("id"), str) or not is_int(o.get("seats")) or o["seats"] < 0:
            rep.error(f"{w}.offices[{j}]", "expected {id, seats 0 or more}")
        else:
            check_office_politics(o, f"{w}.offices[{j}]", {x.get("id") for x in b["offices"] if isinstance(x, dict)}, rep)
    check_body_names(b, w, rep)
    if "founding" in b:
        f = b["founding"]
        if not isinstance(f, dict) or _body_date(f.get("anchor")) is None:
            rep.error(f"{w}.founding", "expected {anchor yyyy-mm-dd, by, pressure}")
        elif start and abs((_body_date(f["anchor"]) - start).days) > 1:
            rep.error(f"{w}.founding.anchor", "differs from `from` by more than a day")


OFFICE_FIELDS = {"id", "seats", "electorate", "terms", "mayHoldWith", "generatedHolderFrom", "holders", "placeholder", "notes"}
VOTER_KINDS = {"club", "league", "region", "union", "delegate", "council", "bloc"}


def _office_spans(rows, w, rep):
    """Dated rows of one office run oldest first and never overlap (`until` null = still)."""
    last = None
    for i, r in enumerate(rows):
        f, u = _body_date(r.get("from")), _body_date(r.get("until"))
        if f is not None and last is not None and f < last:
            rep.error(f"{w}[{i}].from", "rows overlap or are not oldest first")
        last = u if u is not None else date(9999, 12, 31)


def check_office_politics(o: dict, w: str, siblings: set, rep: Report):
    """ASM-01 (AUTHORITY_POLITICS 3, D89): an office's optional `electorate` (dated rows of voters {kind, of, weight}),
    `terms` (dated {from, until, years}), `mayHoldWith` (office ids of the same body, or `body:office`; never a
    national-manager post, Q1) and `generatedHolderFrom` (a date, Q5). A `placeholder: true` row needs `notes` (D30)."""
    for k in o:
        if k not in OFFICE_FIELDS:
            rep.error(f"{w}.{k}", "unknown field")
    if "placeholder" in o and (not isinstance(o["placeholder"], bool) or not isinstance(o.get("notes"), str)
                               or not o["notes"].strip()):
        rep.error(f"{w}.placeholder", "expected true, with a `notes` text saying what is unsourced")
    if "electorate" in o:
        rows = o["electorate"]
        if not isinstance(rows, list) or not rows:
            rep.error(f"{w}.electorate", "expected a non-empty list of {from, until, voters, majority, quorum}")
            rows = []
        for i, r in enumerate(rows):
            rw = f"{w}.electorate[{i}]"
            if not isinstance(r, dict):
                rep.error(rw, "expected an object")
                continue
            for k in r:
                if k not in {"from", "until", "voters", "majority", "quorum"}:
                    rep.error(f"{rw}.{k}", "unknown field")
            if _body_date(r.get("from")) is None:
                rep.error(f"{rw}.from", "expected a date yyyy-mm-dd")
            check_body_span(r, rw, rep)
            if "majority" in r and (not is_num(r["majority"]) or not 0.5 < r["majority"] <= 1):
                rep.error(f"{rw}.majority", "expected a share above 0.5 and at most 1")
            if "quorum" in r and (not is_num(r["quorum"]) or not 0 < r["quorum"] <= 1):
                rep.error(f"{rw}.quorum", "expected a share above 0 and at most 1")
            voters = r.get("voters")
            if not isinstance(voters, list) or not voters:
                rep.error(f"{rw}.voters", "expected a non-empty list of {kind, of, weight}")
                continue
            for j, v in enumerate(voters):
                vw = f"{rw}.voters[{j}]"
                if not isinstance(v, dict) or v.get("kind") not in VOTER_KINDS:
                    rep.error(vw, f"expected {{kind, of, weight}} with a kind from {sorted(VOTER_KINDS)}")
                    continue
                if set(v) - {"kind", "of", "weight"}:
                    rep.error(vw, f"unknown field(s) {sorted(set(v) - {'kind', 'of', 'weight'})}")
                if "of" in v and (not isinstance(v["of"], str) or not v["of"]):
                    rep.error(f"{vw}.of", "expected an id")
                if not is_num(v.get("weight")) or v["weight"] <= 0:
                    rep.error(f"{vw}.weight", "expected a number above 0")
        _office_spans([r for r in rows if isinstance(r, dict)], f"{w}.electorate", rep)
    if "terms" in o:
        rows = o["terms"]
        if not isinstance(rows, list) or not rows:
            rep.error(f"{w}.terms", "expected a non-empty list of {from, until, years}")
            rows = []
        for i, r in enumerate(rows):
            tw = f"{w}.terms[{i}]"
            if not isinstance(r, dict) or not is_int(r.get("years")) or not 1 <= r["years"] <= 12:
                rep.error(tw, "expected {from, until, years 1 to 12}")
                continue
            if set(r) - {"from", "until", "years"}:
                rep.error(tw, f"unknown field(s) {sorted(set(r) - {'from', 'until', 'years'})}")
            check_body_span(r, tw, rep)
        _office_spans([r for r in rows if isinstance(r, dict)], f"{w}.terms", rep)
    if "mayHoldWith" in o:
        mh = o["mayHoldWith"]
        if not isinstance(mh, list) or any(not isinstance(x, str) or not x for x in mh) or len(set(mh)) != len(mh):
            rep.error(f"{w}.mayHoldWith", "expected a list of distinct office ids")
        else:
            for x in mh:
                if x == o.get("id"):
                    rep.error(f"{w}.mayHoldWith", "an office cannot list itself")
                elif x.split(":")[-1] == "national-manager":
                    rep.error(f"{w}.mayHoldWith", "a national-manager post is never held with an office of the body (Q1)")
                elif ":" not in x and x not in siblings:
                    rep.error(f"{w}.mayHoldWith", f"`{x}` is not an office of this body (use `body:office` for another)")
    if "generatedHolderFrom" in o and _body_date(o["generatedHolderFrom"]) is None:
        rep.error(f"{w}.generatedHolderFrom", "expected a date yyyy-mm-dd")
    if "holders" in o:  # ASM-02: sourced historical holders, older eras only, a name and a span, never past the generated date
        rows = o["holders"]
        if not isinstance(rows, list) or not rows:
            rep.error(f"{w}.holders", "expected a non-empty list of {name, from, until}")
            rows = []
        gen = _body_date(o.get("generatedHolderFrom")) if "generatedHolderFrom" in o else None
        for i, r in enumerate(rows):
            hw = f"{w}.holders[{i}]"
            if not isinstance(r, dict) or not isinstance(r.get("name"), str) or not r["name"].strip():
                rep.error(hw, "expected {name, from, until}")
                continue
            if set(r) - {"name", "from", "until", "person"}:
                rep.error(hw, f"unknown field(s) {sorted(set(r) - {'name', 'from', 'until', 'person'})}")
            check_body_span(r, hw, rep)
            if gen is not None and (_body_date(r.get("until")) is None or _body_date(r["until"]) > gen):
                rep.error(hw, "a sourced holder must end by the generatedHolderFrom date (Q5: modern holders are generated)")
        _office_spans([r for r in rows if isinstance(r, dict)], f"{w}.holders", rep)


def check_body_names(b: dict, w: str, rep: Report):
    """W65-04: optional `nameHistory` [{from, until?, name}] (yyyy[-mm[-dd]], compared as text like a country's):
    names run oldest first, none before the body's `from` or after its `dissolved`, no empty name."""
    names = b.get("nameHistory")
    if names is None:
        return
    if not isinstance(names, list) or not names:
        rep.error(f"{w}.nameHistory", "expected a non-empty list of {from, until, name}")
        return
    start, end, last = str(b.get("from", "")), b.get("dissolved"), None
    for i, n in enumerate(names):
        nw = f"{w}.nameHistory[{i}]"
        if not isinstance(n, dict) or not _dated(n.get("from")) or not isinstance(n.get("name"), str)                 or not n["name"].strip():
            rep.error(nw, "expected {from yyyy[-mm[-dd]], until, name}")
            continue
        f, u = n["from"], n.get("until")
        if set(n) - {"from", "until", "name"}:
            rep.error(nw, f"unknown field(s) {sorted(set(n) - {'from', 'until', 'name'})}")
        if u is not None and (not _dated(u) or u < f):
            rep.error(f"{nw}.until", "expected a date not before `from`")
        if last is not None and f <= last:
            rep.error(f"{nw}.from", f"{f} is not after the name before ({last}): names run oldest first")
        last = f
        if _dated(start) and f < start[:len(f)]:
            rep.error(f"{nw}.from", f"{f} is before the body's `from` {start}")
        if isinstance(end, str) and f > end:
            rep.error(f"{nw}.from", f"{f} is after the body was dissolved ({end})")


def body_name_on(b: dict, day: str) -> str:
    """W65-04: the name a body bore on `day` (same rule as country_name_on and Java LivingHistoryData.nameOn)."""
    return country_name_on(b, day)


def check_body_links(files, authority_ids: set, rep: Report):
    """GBH-02 (5.2): every `authority` link resolves; parents exist and are founded first (across the loaded files)."""
    founded = {}
    for data, _ in files:
        for b in data.get("bodies", []) if isinstance(data, dict) else []:
            if isinstance(b, dict) and isinstance(b.get("id"), str):
                founded[b["id"]] = _body_date(b.get("from"))
    for data, where in files:
        for i, b in enumerate(data.get("bodies", []) if isinstance(data, dict) else []):
            if not isinstance(b, dict):
                continue
            w = f"{where}.bodies[{i}]"
            if isinstance(b.get("authority"), str) and b["authority"] not in authority_ids:
                rep.error(f"{w}.authority", f"`{b['authority']}` is not in authorities.json")
            for j, p in enumerate(b.get("parents", []) if isinstance(b.get("parents"), list) else []):
                pid = p.get("id") if isinstance(p, dict) else None
                if pid not in founded:
                    rep.error(f"{w}.parents[{j}]", f"parent `{pid}` is not a body")
                else:
                    pf = _body_date(p.get("from"))
                    if founded[pid] and pf and pf < founded[pid]:
                        rep.error(f"{w}.parents[{j}].from", f"before `{pid}` was founded ({founded[pid]})")


# CONT-01 (CONTINENTAL_CUPS 2.1, D75): gamedata/<pack>/continental/<id>.json, one object per cross-border competition
CONTINENTAL_FIELDS = {"id", "name", "organiser", "scope", "kind", "from", "seasonKey", "editions", "confidence", "sources",
                      "notes", "calendar", "ties", "field", "rules", "gate", "stages", "names", "trophyPlayoffs", "stars"}
# ER66-04: a competition's dated name/organiser blocks (the Fairs Cup becomes the UEFA Cup) and its one-off trophy matches
CONTINENTAL_NAME_FIELDS = {"from", "name", "organiser", "confidence", "sources", "notes"}
CONTINENTAL_PLAYOFF_FIELDS = {"date", "home", "away", "score", "winner", "venue", "city", "confidence", "sources", "notes"}
# CONT-11: the placeholder field (one entrant per country slot) and an edition's staged entries
CONTINENTAL_FIELD_FIELDS = {"from", "confidence", "placeholderName", "rating", "slots", "notes", "sources"}
CONTINENTAL_ENTRY_FIELDS = {"club", "country", "rating"}
# CONT-12 (D76 Q5): a competition's own dated match rules; the era parameters a block may set and their values
CONTINENTAL_RULE_FIELDS = {"from", "set", "confidence", "sources", "notes"}
CONTINENTAL_RULE_PARAMS = {"rules.maxSubstitutes": "count", "rules.substitutesNamed": "count",
                           "rules.substituteReason": ("NONE", "GOALKEEPER_INJURY", "INJURY", "ANY")}
# CONT-14 (CONTINENTAL_CUPS 6.2): the gate rule, the organiser's levy (a fraction) and how a neutral gate is split
CONTINENTAL_GATE_FIELDS = {"levy", "neutral", "confidence", "notes", "sources"}
CONTINENTAL_GATE_NEUTRAL = {"shared", "organiser", "home"}
# CONT-08 (CONTINENTAL_CUPS 4): the round windows, `weeks` = one month-day per leg (or match day) of a round
CONTINENTAL_CALENDAR_FIELDS = {"weekday", "rounds", "confidence", "notes", "sources"}
# CONT-04 (CONTINENTAL_CUPS 3.2): how an edition is keyed: `split` (1965-66, UEFA) or `calendar` (1966, CONMEBOL)
CONTINENTAL_SEASON_KEYS = {"split", "calendar"}
CONTINENTAL_KINDS = {"playable", "ai", "news"}
CONTINENTAL_SCOPES = {"continents", "countries", "holdersOf"}
CONTINENTAL_EDITION_FIELDS = {"season", "start", "end", "entries", "final", "confidence", "sources", "notes"}
CONTINENTAL_FINAL_FIELDS = {"date", "winner", "runnerUp", "score", "extraTime", "venue", "city"}
# CONT-03: the body kinds that may organise one (GOVERNING_BODIES 2.1; the Fairs/Mitropa committees come later)
CONTINENTAL_ORGANISER_KINDS = {"confederation", "world", "national", "committee"}
SCORE_RE = re.compile(r"^\d{1,2}-\d{1,2}$")


def check_continental(data, where: str, name: str, rep: Report, refs: list) -> str | None:
    """CONT-01: one continental competition: id = file name, an organiser body id, one scope, a kind, a first season
    and its editions (season keys in the competition's own calendar, ascending, none before `from`; a history edition
    holds the final: a date inside the season, winner, runner-up and a winner-first score). Returns the id when the
    record is an object with an id."""
    if not isinstance(data, dict):
        rep.error(where, "expected an object (one competition per file)")
        return None
    for k in data:
        if k not in CONTINENTAL_FIELDS:
            rep.error(f"{where}.{k}", "unknown field")
    cid = data.get("id")
    if not isinstance(cid, str) or not ID_RE.match(cid):
        rep.error(f"{where}.id", "expected a lower-case id")
        cid = None
    elif cid != name:
        rep.error(f"{where}.id", f"`{cid}` differs from its file name `{name}`")
    if not isinstance(data.get("name"), str) or not data["name"].strip():
        rep.error(f"{where}.name", "required")
    if not isinstance(data.get("organiser"), str) or not data["organiser"]:
        rep.error(f"{where}.organiser", "required: a body id (era/bodies.json)")
    if data.get("kind") not in CONTINENTAL_KINDS:
        rep.error(f"{where}.kind", f"expected one of {sorted(CONTINENTAL_KINDS)}")
    if data.get("confidence") not in ERA_CONFIDENCE:
        rep.error(f"{where}.confidence", f"expected one of {sorted(ERA_CONFIDENCE)}")
    if not isinstance(data.get("sources"), list) or (not data["sources"] and data.get("confidence") != "placeholder"):
        rep.error(f"{where}.sources", "at least one source (or confidence placeholder)")
    scope = data.get("scope")
    if not isinstance(scope, dict) or len(scope) != 1 or next(iter(scope)) not in CONTINENTAL_SCOPES:
        rep.error(f"{where}.scope", f"expected exactly one of {sorted(CONTINENTAL_SCOPES)}")
    else:
        key, val = next(iter(scope.items()))
        if not isinstance(val, list) or not val or not all(isinstance(x, str) for x in val):
            rep.error(f"{where}.scope.{key}", "expected a non-empty list of ids")
        elif key != "holdersOf":
            kind = "continent" if key == "continents" else "country"
            for i, x in enumerate(val):
                refs.append((kind, x, f"{where}.scope.{key}[{i}]"))
    first = data.get("from")
    first_start = season_start(first)
    split = isinstance(first, str) and "-" in first
    if first_start is None:
        rep.error(f"{where}.from", "expected a season key (1955-56, or 1960 for a calendar-year competition)")
    sk = data.get("seasonKey")
    if sk not in CONTINENTAL_SEASON_KEYS:
        rep.error(f"{where}.seasonKey", f"expected one of {sorted(CONTINENTAL_SEASON_KEYS)}")
    elif first_start is not None and split != (sk == "split"):
        rep.error(f"{where}.seasonKey", f"`{sk}` does not match `from` `{first}`")
    if "calendar" in data:
        check_continental_calendar(data["calendar"], f"{where}.calendar", rep)
    if "ties" in data:  # CONT-09: dated tie blocks, the competitions.json `ties` shape (TieRules)
        check_value(data["ties"], "list:tie_block", f"{where}.ties", rep, refs)
    if "stages" in data:  # CONT-16a: a groups format, the competitions.json stage blocks (+ `holders`)
        check_value(data["stages"], "list:stage_block", f"{where}.stages", rep, refs)
    if "field" in data:
        check_continental_field(data["field"], f"{where}.field", rep, refs)
    if "rules" in data:  # CONT-12: the competition's own dated match rules
        check_continental_rules(data["rules"], first_start, f"{where}.rules", rep)
    if "gate" in data:
        check_continental_gate(data["gate"], f"{where}.gate", rep)
    if "names" in data:
        check_continental_names(data["names"], first_start, f"{where}.names", rep)
    if "trophyPlayoffs" in data:
        check_continental_playoffs(data["trophyPlayoffs"], f"{where}.trophyPlayoffs", rep)
    if "stars" in data:  # GP-12: the named men of a foreign entrant's squad
        check_continental_stars(data["stars"], f"{where}.stars", rep)
    eds = data.get("editions")
    if not isinstance(eds, list):
        rep.error(f"{where}.editions", "expected a list (empty until history lands)")
        return cid
    last = None
    for i, ed in enumerate(eds):
        w = f"{where}.editions[{i}]"
        if not isinstance(ed, dict):
            rep.error(w, "expected an object")
            continue
        for k in ed:
            if k not in CONTINENTAL_EDITION_FIELDS:
                rep.error(f"{w}.{k}", "unknown field")
        s = ed.get("season")
        start = season_start(s)
        if start is None:
            rep.error(f"{w}.season", "expected a season key")
            continue
        if first_start is not None and ("-" in s) != split:
            rep.error(f"{w}.season", f"`{s}` is not in the competition's calendar (`from` is `{first}`)")
        if first_start is not None and start < first_start:
            rep.error(f"{w}.season", f"`{s}` is before the first edition `{first}`")
        if last is not None and start <= last:
            rep.error(f"{w}.season", "editions must be in ascending season order, one per season")
        last = start
        if ed.get("confidence") not in ERA_CONFIDENCE:
            rep.error(f"{w}.confidence", f"expected one of {sorted(ERA_CONFIDENCE)}")
        if not isinstance(ed.get("sources"), list) or (not ed["sources"] and ed.get("confidence") != "placeholder"):
            rep.error(f"{w}.sources", "at least one source (or confidence placeholder)")
        if "entries" in ed:
            check_continental_entries(ed["entries"], f"{w}.entries", rep, refs)
        fin = ed.get("final")
        if fin is None:
            continue
        if not isinstance(fin, dict):
            rep.error(f"{w}.final", "expected an object")
            continue
        for k in fin:
            if k not in CONTINENTAL_FINAL_FIELDS:
                rep.error(f"{w}.final.{k}", "unknown field")
        for k in ("winner", "runnerUp"):
            if not isinstance(fin.get(k), str) or not fin[k].strip():
                rep.error(f"{w}.final.{k}", "required")
        if isinstance(fin.get("winner"), str) and fin.get("winner") == fin.get("runnerUp"):
            rep.error(f"{w}.final", "winner and runner-up are the same")
        if not isinstance(fin.get("score"), str) or not SCORE_RE.match(fin["score"]):
            rep.error(f"{w}.final.score", "expected the winner's goals first, `4-3`")
        else:
            a, b = (int(x) for x in fin["score"].split("-"))
            if a < b:
                rep.error(f"{w}.final.score", "the winner's goals come first")
        if "extraTime" in fin and not isinstance(fin["extraTime"], bool):
            rep.error(f"{w}.final.extraTime", "expected true or false")
        d = _body_date(fin.get("date"))
        if d is None:
            rep.error(f"{w}.final.date", "expected a date yyyy-mm-dd")
        elif not start <= d.year <= start + (1 if "-" in s else 0):
            rep.error(f"{w}.final.date", f"{d} is outside the season `{s}`")
    return cid


CONTINENTAL_STAR_POSITIONS = {"GOALKEEPER", "FULL_BACK", "HALF_BACK", "RIGHT_WING", "INSIDE_RIGHT", "CENTRE_FORWARD",
                              "INSIDE_LEFT", "LEFT_WING"}


def check_continental_stars(blocks, where: str, rep: Report):
    """GP-12: stars: blocks of {club (a slug), from (a season key), confidence, sources, players[]}; a player has a
    name, lastname, one of the eight places and a birth date (the rest of the squad is generated)."""
    if not isinstance(blocks, list) or not blocks:
        rep.error(where, "expected a non-empty list of star blocks")
        return
    for i, b in enumerate(blocks):
        w = f"{where}[{i}]"
        if not isinstance(b, dict):
            rep.error(w, "expected an object")
            continue
        for k in b:
            if k not in {"club", "from", "confidence", "sources", "notes", "players"}:
                rep.error(f"{w}.{k}", "unknown field")
        if not isinstance(b.get("club"), str) or not ID_RE.match(b["club"]):
            rep.error(f"{w}.club", "expected a lower-case club id (the data id, or the slug of its name)")
        if not isinstance(b.get("from"), str) or not re.match(r"^\d{4}(-\d{2})?$", b["from"]):
            rep.error(f"{w}.from", "expected a season key")
        if b.get("confidence") not in ERA_CONFIDENCE:
            rep.error(f"{w}.confidence", f"expected one of {sorted(ERA_CONFIDENCE)}")
        if not isinstance(b.get("sources"), list) or (not b["sources"] and b.get("confidence") != "placeholder"):
            rep.error(f"{w}.sources", "at least one source (or confidence placeholder)")
        players = b.get("players")
        if not isinstance(players, list) or not players:
            rep.error(f"{w}.players", "expected a non-empty list")
            continue
        for j, p in enumerate(players):
            pw = f"{w}.players[{j}]"
            if not isinstance(p, dict):
                rep.error(pw, "expected an object")
                continue
            for k in ("name", "lastname"):
                if not isinstance(p.get(k), str) or not p[k].strip():
                    rep.error(f"{pw}.{k}", "required")
            if p.get("position") not in CONTINENTAL_STAR_POSITIONS:
                rep.error(f"{pw}.position", f"expected one of {sorted(CONTINENTAL_STAR_POSITIONS)}")
            try:
                date.fromisoformat(p.get("born"))
            except (TypeError, ValueError):
                rep.error(f"{pw}.born", "expected a date YYYY-MM-DD")


def check_continental_field(blocks, where: str, rep: Report, refs: list):
    """CONT-11: the field blocks: each a first season, a confidence, a default rating and country slots (a country
    once per block, each with an optional rating)."""
    if not isinstance(blocks, list) or not blocks:
        rep.error(where, "expected a non-empty list of field blocks")
        return
    for i, b in enumerate(blocks):
        w = f"{where}[{i}]"
        if not isinstance(b, dict):
            rep.error(w, "expected an object")
            continue
        for k in b:
            if k not in CONTINENTAL_FIELD_FIELDS:
                rep.error(f"{w}.{k}", "unknown field")
        if season_start(b.get("from")) is None:
            rep.error(f"{w}.from", "expected a season key")
        if b.get("confidence") not in ERA_CONFIDENCE:
            rep.error(f"{w}.confidence", f"expected one of {sorted(ERA_CONFIDENCE)}")
        if "rating" in b and not isinstance(b["rating"], (int, float)):
            rep.error(f"{w}.rating", "expected a number")
        if "placeholderName" in b and (not isinstance(b["placeholderName"], str) or "{0}" not in b["placeholderName"]):
            rep.error(f"{w}.placeholderName", "expected a name holding {0} (the country)")
        slots = b.get("slots")
        if not isinstance(slots, list) or not slots:
            rep.error(f"{w}.slots", "expected a non-empty list")
            continue
        seen = set()
        for j, sl in enumerate(slots):
            sw = f"{w}.slots[{j}]"
            if not isinstance(sl, dict) or not isinstance(sl.get("country"), str):
                rep.error(sw, "expected {country, rating}")
                continue
            for k in sl:
                if k not in ("country", "rating"):
                    rep.error(f"{sw}.{k}", "unknown field")
            if sl["country"] in seen:
                rep.error(f"{sw}.country", f"`{sl['country']}` listed twice")
            seen.add(sl["country"])
            refs.append(("country", sl["country"], f"{sw}.country"))
            if "rating" in sl and not isinstance(sl["rating"], (int, float)):
                rep.error(f"{sw}.rating", "expected a number")


def check_continental_entries(entries, where: str, rep: Report, refs: list):
    """CONT-11: an edition's staged entrants: a club name, or {club, country, rating}."""
    if not isinstance(entries, list):
        rep.error(where, "expected a list")
        return
    for i, e in enumerate(entries):
        w = f"{where}[{i}]"
        if isinstance(e, str):
            if not e.strip():
                rep.error(w, "expected a club name")
            continue
        if not isinstance(e, dict) or not isinstance(e.get("club"), str) or not e["club"].strip():
            rep.error(w, "expected a club name or {club, country, rating}")
            continue
        for k in e:
            if k not in CONTINENTAL_ENTRY_FIELDS:
                rep.error(f"{w}.{k}", "unknown field")
        if "country" in e:
            refs.append(("country", e["country"], f"{w}.country"))
        if "rating" in e and not isinstance(e["rating"], (int, float)):
            rep.error(f"{w}.rating", "expected a number")


def check_continental_rules(blocks, first_start, where: str, rep: Report):
    """CONT-12: dated rule blocks: `from` a season key not before the competition's first and ascending, `set` a
    non-empty object of the allowed era parameters (counts >= 0, a substitute reason word), a confidence, and a
    source unless placeholder."""
    if not isinstance(blocks, list):
        rep.error(where, "expected a list of rule blocks")
        return
    last = None
    for i, b in enumerate(blocks):
        w = f"{where}[{i}]"
        if not isinstance(b, dict):
            rep.error(w, "expected an object")
            continue
        for k in b:
            if k not in CONTINENTAL_RULE_FIELDS:
                rep.error(f"{w}.{k}", "unknown field")
        start = season_start(b.get("from"))
        if start is None:
            rep.error(f"{w}.from", "expected a season key")
        else:
            if first_start is not None and start < first_start:
                rep.error(f"{w}.from", "before the competition's first season")
            if last is not None and start <= last:
                rep.error(f"{w}.from", "rule blocks must be in ascending season order")
            last = start
        st = b.get("set")
        if not isinstance(st, dict) or not st:
            rep.error(f"{w}.set", "expected a non-empty object of era parameters")
        else:
            for param, val in st.items():
                kind = CONTINENTAL_RULE_PARAMS.get(param)
                if kind is None:
                    rep.error(f"{w}.set.{param}", f"not a competition rule (one of {sorted(CONTINENTAL_RULE_PARAMS)})")
                elif kind == "count":
                    if not isinstance(val, int) or isinstance(val, bool) or val < 0:
                        rep.error(f"{w}.set.{param}", "expected a whole number >= 0")
                elif val not in kind:
                    rep.error(f"{w}.set.{param}", f"expected one of {list(kind)}")
        if b.get("confidence") not in ERA_CONFIDENCE:
            rep.error(f"{w}.confidence", f"expected one of {sorted(ERA_CONFIDENCE)}")
        if not isinstance(b.get("sources"), list) or (not b["sources"] and b.get("confidence") != "placeholder"):
            rep.error(f"{w}.sources", "at least one source (or confidence placeholder)")


def check_continental_gate(gate, where: str, rep: Report):
    """CONT-14: a continental competition's gate rule: a levy fraction in [0, 1), a neutral split, a confidence."""
    if not isinstance(gate, dict):
        rep.error(where, "expected an object")
        return
    for k in gate:
        if k not in CONTINENTAL_GATE_FIELDS:
            rep.error(f"{where}.{k}", "unknown field")
    levy = gate.get("levy", 0)
    if isinstance(levy, bool) or not isinstance(levy, (int, float)) or not 0 <= levy < 1:
        rep.error(f"{where}.levy", "expected a fraction of the gate, 0 to under 1")
    if "neutral" in gate and gate["neutral"] not in CONTINENTAL_GATE_NEUTRAL:
        rep.error(f"{where}.neutral", f"expected one of {sorted(CONTINENTAL_GATE_NEUTRAL)}")
    if gate.get("confidence") not in ERA_CONFIDENCE:
        rep.error(f"{where}.confidence", f"expected one of {sorted(ERA_CONFIDENCE)}")


def check_continental_calendar(cal, where: str, rep: Report):
    """CONT-08: a continental competition's round windows: a tie weekday, a confidence, and rounds each with a unique
    id and at least one `MM-DD` week anchor."""
    if not isinstance(cal, dict):
        rep.error(where, "expected an object")
        return
    for k in cal:
        if k not in CONTINENTAL_CALENDAR_FIELDS:
            rep.error(f"{where}.{k}", "unknown field")
    if cal.get("weekday") not in WEEKDAYS:
        rep.error(f"{where}.weekday", f"expected one of {sorted(WEEKDAYS)}")
    if cal.get("confidence") not in ERA_CONFIDENCE:
        rep.error(f"{where}.confidence", f"expected one of {sorted(ERA_CONFIDENCE)}")
    rounds = cal.get("rounds")
    if not isinstance(rounds, list) or not rounds:
        rep.error(f"{where}.rounds", "expected a non-empty list")
        return
    seen = set()
    for i, r in enumerate(rounds):
        w = f"{where}.rounds[{i}]"
        if not isinstance(r, dict):
            rep.error(w, "expected an object")
            continue
        for k in r:
            if k not in ("round", "weeks"):
                rep.error(f"{w}.{k}", "unknown field")
        rid = r.get("round")
        if not isinstance(rid, str) or not ID_RE.match(rid):
            rep.error(f"{w}.round", "expected a lower-case id")
        elif rid in seen:
            rep.error(f"{w}.round", f"`{rid}` listed twice")
        else:
            seen.add(rid)
        weeks = r.get("weeks")
        if not isinstance(weeks, list) or not weeks:
            rep.error(f"{w}.weeks", "expected a non-empty list of MM-DD")
            continue
        for j, x in enumerate(weeks):
            if not isinstance(x, str) or not ERA_MONTH_DAY_RE.fullmatch(x):
                rep.error(f"{w}.weeks[{j}]", "expected MM-DD")


def check_continental_names(blocks, first_start, where: str, rep: Report):
    """ER66-04: dated name blocks: `from` a season key after the competition's first and ascending, a `name`, an
    optional `organiser` body id (checked with the record's own organiser), a confidence and a source."""
    if not isinstance(blocks, list):
        rep.error(where, "expected a list of name blocks")
        return
    last = first_start
    for i, b in enumerate(blocks):
        w = f"{where}[{i}]"
        if not isinstance(b, dict):
            rep.error(w, "expected an object")
            continue
        for k in b:
            if k not in CONTINENTAL_NAME_FIELDS:
                rep.error(f"{w}.{k}", "unknown field")
        start = season_start(b.get("from"))
        if start is None:
            rep.error(f"{w}.from", "expected a season key")
        else:
            if last is not None and start <= last:
                rep.error(f"{w}.from", "name blocks must start after the first season and ascend")
            last = start
        if not isinstance(b.get("name"), str) or not b["name"].strip():
            rep.error(f"{w}.name", "required")
        if "organiser" in b and (not isinstance(b["organiser"], str) or not b["organiser"]):
            rep.error(f"{w}.organiser", "expected a body id")
        if b.get("confidence") not in ERA_CONFIDENCE:
            rep.error(f"{w}.confidence", f"expected one of {sorted(ERA_CONFIDENCE)}")
        if not isinstance(b.get("sources"), list) or (not b["sources"] and b.get("confidence") != "placeholder"):
            rep.error(f"{w}.sources", "at least one source (or confidence placeholder)")


def check_continental_playoffs(blocks, where: str, rep: Report):
    """ER66-04: one-off trophy matches outside any edition: a date, two sides, a winner-first score, a source."""
    if not isinstance(blocks, list):
        rep.error(where, "expected a list")
        return
    for i, b in enumerate(blocks):
        w = f"{where}[{i}]"
        if not isinstance(b, dict):
            rep.error(w, "expected an object")
            continue
        for k in b:
            if k not in CONTINENTAL_PLAYOFF_FIELDS:
                rep.error(f"{w}.{k}", "unknown field")
        try:
            date.fromisoformat(str(b.get("date")))
        except ValueError:
            rep.error(f"{w}.date", "expected an ISO date")
        for k in ("home", "away", "winner"):
            if not isinstance(b.get(k), str) or not b[k]:
                rep.error(f"{w}.{k}", "required")
        if b.get("winner") not in (b.get("home"), b.get("away")):
            rep.error(f"{w}.winner", "must be the home or the away side")
        if not isinstance(b.get("score"), str) or not re.fullmatch(r"\d+-\d+", b["score"]):
            rep.error(f"{w}.score", "expected a score such as 2-1")
        if b.get("confidence") not in ERA_CONFIDENCE:
            rep.error(f"{w}.confidence", f"expected one of {sorted(ERA_CONFIDENCE)}")
        if not isinstance(b.get("sources"), list) or (not b["sources"] and b.get("confidence") != "placeholder"):
            rep.error(f"{w}.sources", "at least one source (or confidence placeholder)")


def check_continental_organisers(files, era_bodies, rep: Report):
    """CONT-03: every organiser is an era body of an organising kind (a confederation, FIFA, or a national
    association for a two-country cup), founded by the first edition's start year."""
    bodies = {}
    for data, _ in era_bodies:
        for b in data.get("bodies", []) if isinstance(data, dict) else []:
            if isinstance(b, dict) and isinstance(b.get("id"), str):
                bodies[b["id"]] = b
    for data, where in files:
        for j, nb in enumerate(data.get("names", []) if isinstance(data.get("names"), list) else []):
            o = nb.get("organiser") if isinstance(nb, dict) else None  # ER66-04: a dated organiser is a body too
            ob = bodies.get(o) if isinstance(o, str) else None
            if isinstance(o, str) and (ob is None or ob.get("kind") not in CONTINENTAL_ORGANISER_KINDS):
                rep.error(f"{where}.names[{j}].organiser", f"`{o}` is not an organising body in era/bodies.json")
        org = data.get("organiser")
        if not isinstance(org, str) or not org:
            continue
        b = bodies.get(org)
        if b is None:
            rep.error(f"{where}.organiser", f"`{org}` is not a body in era/bodies.json")
            continue
        if b.get("kind") not in CONTINENTAL_ORGANISER_KINDS:
            rep.error(f"{where}.organiser", f"`{org}` is a `{b.get('kind')}` body, not one of "
                                            f"{sorted(CONTINENTAL_ORGANISER_KINDS)}")
        founded, first = _body_date(b.get("from")), season_start(data.get("from"))
        if founded and first is not None and founded.year > first:
            rep.error(f"{where}.organiser", f"`{org}` was founded {founded}, after the first edition `{data['from']}`")


LIVING_HISTORY_SHARES = ("formation", "urgent", "returnBonus", "voteBand", "ownState", "conservatism", "narrowly")
LIVING_HISTORY_INTS = ("streakMonths", "streakWindow", "streakWindowMonths", "boundSeasons", "lawsPerBodyYear")


def check_livinghistory(data, where: str, rep: Report):
    """W-05: era/livinghistory.json: the meeting constants (shares 0..1, positive integers, formation below urgent)."""
    if not isinstance(data, dict):
        rep.error(where, "expected an object")
        return
    for k in LIVING_HISTORY_SHARES:
        if not is_num(data.get(k)) or not 0 <= data[k] <= 1:
            rep.error(f"{where}.{k}", "expected a number 0..1")
    for k in LIVING_HISTORY_INTS:
        if not is_int(data.get(k)) or data[k] < 1:
            rep.error(f"{where}.{k}", "expected an integer of at least 1")
    if is_num(data.get("formation")) and is_num(data.get("urgent")) and data["formation"] > data["urgent"]:
        rep.error(where, "formation is above urgent")
    if is_int(data.get("streakWindowMonths")) and is_int(data.get("streakWindow")) \
            and data["streakWindowMonths"] > data["streakWindow"]:
        rep.error(f"{where}.streakWindowMonths", "more months than the window")
    # W-07: optional stance and adaptation numbers
    if "purchaseLagMonths" in data and (not is_int(data["purchaseLagMonths"]) or data["purchaseLagMonths"] < 0):
        rep.error(f"{where}.purchaseLagMonths", "expected an integer of at least 0")
    if "roughPlayEase" in data and (not is_num(data["roughPlayEase"]) or not 0 <= data["roughPlayEase"] <= 1):
        rep.error(f"{where}.roughPlayEase", "expected a number 0..1")
    outlook = data.get("outlook", {})
    if not isinstance(outlook, dict):
        rep.error(f"{where}.outlook", "expected an object of association -> word -> lean")
    else:
        for assoc, words in outlook.items():
            if not isinstance(words, dict) or any(not is_num(v) or not -0.5 <= v <= 0.5 for v in words.values()):
                rep.error(f"{where}.outlook.{assoc}", "expected word -> number in -0.5..0.5")
    # W-09: optional hazards: kind -> numbers (base chance 0..1, the pressure word it feeds)
    hazards = data.get("hazards", {})
    if not isinstance(hazards, dict):
        rep.error(f"{where}.hazards", "expected an object of kind -> numbers")
    else:
        for kind, h in hazards.items():
            if not isinstance(h, dict) or not is_num(h.get("base")) or not 0 <= h["base"] <= 1:
                rep.error(f"{where}.hazards.{kind}.base", "expected a number 0..1")
            elif not all(w.strip() in ERA_PRESSURES for w in str(h.get("pressure")).split(",")):  # W-10: a comma list
                rep.error(f"{where}.hazards.{kind}.pressure", f"expected one of {sorted(ERA_PRESSURES)}")
    if data.get("confidence") not in ERA_CONFIDENCE:
        rep.error(f"{where}.confidence", f"expected one of {sorted(ERA_CONFIDENCE)}")


def check_exhibitions(files: list, rep: Report, refs: list):
    """E-05: era/exhibitions.json: lamp kinds (unique ids, a year range, a lamp count above 0, chances 0..1, a hex
    colour, a source unless estimate/placeholder) and the rules (months 1..12, weekdays 1..7, a failure mix of
    FLICKER/PARTIAL/TOTAL that adds to 1, a minute range inside 1..90)."""
    seen: set = set()
    for data, where in files:
        if not isinstance(data, dict) or not isinstance(data.get("kinds"), list):
            rep.error(where, "expected an object with a `kinds` list")
            continue
        for i, k in enumerate(data["kinds"]):
            w = f"{where}.kinds[{i}]" + (f" `{k['id']}`" if isinstance(k, dict) and isinstance(k.get("id"), str) else "")
            check_record(k, "exhibition_kind", w, rep, refs)
            if not isinstance(k, dict):
                continue
            if isinstance(k.get("id"), str):
                if k["id"] in seen:
                    rep.error(w, f"duplicate kind id `{k['id']}`")
                seen.add(k["id"])
            frm, to = atmo_bound(k.get("from"), False), atmo_bound(k.get("to"), True)
            if frm is None or to is None:
                rep.error(w, "`from` and `to` must be years or dates")
            elif to < frm:
                rep.error(w, "`to` is before `from`")
            if is_int(k.get("lampCount")) and k["lampCount"] < 1:
                rep.error(f"{w}.lampCount", "must be at least 1")
            for f in ("failChance", "flicker"):
                if is_num(k.get(f)) and not 0 <= k[f] <= 1:
                    rep.error(f"{w}.{f}", "must be between 0 and 1")
            if isinstance(k.get("colourRgb"), str) and not re.fullmatch(r"[0-9A-Fa-f]{6}", k["colourRgb"]):
                rep.error(f"{w}.colourRgb", "expected six hex digits RRGGBB")
            check_sourced(k, w, rep)
        r = data.get("rules")
        rw = f"{where}.rules"
        check_record(r, "exhibition_rules", rw, rep, refs)
        if isinstance(r, dict):
            if not (isinstance(r.get("months"), list) and r["months"]
                    and all(is_int(m) and 1 <= m <= 12 for m in r["months"])):
                rep.error(f"{rw}.months", "expected a list of months 1..12")
            if not (isinstance(r.get("weekdays"), list) and r["weekdays"]
                    and all(is_int(d) and 1 <= d <= 7 for d in r["weekdays"])):
                rep.error(f"{rw}.weekdays", "expected a list of weekdays 1 (Monday) .. 7")
            mix = r.get("failureMix")
            if not (isinstance(mix, dict) and set(mix) == {"FLICKER", "PARTIAL", "TOTAL"}
                    and all(is_num(v) and v >= 0 for v in mix.values()) and abs(sum(mix.values()) - 1) < 1e-6):
                rep.error(f"{rw}.failureMix", "expected FLICKER, PARTIAL and TOTAL shares adding to 1")
            if is_int(r.get("failureMinuteMin")) and is_int(r.get("failureMinuteMax")) and not (
                    1 <= r["failureMinuteMin"] <= r["failureMinuteMax"] <= 90):
                rep.error(f"{rw}.failureMinuteMin", "the failure minutes must satisfy 1 <= min <= max <= 90")
            for f in ("aiAcceptBonus", "noveltyDecay", "depositShare", "aiChance"):
                if is_num(r.get(f)) and not 0 <= r[f] <= 1:
                    rep.error(f"{rw}.{f}", "must be between 0 and 1")
            check_sourced(r, rw, rep)


def check_occasions(files: list, rep: Report, refs: list):
    """GALA-01: era/occasions.json: gala kinds (unique ids, a year range, months 1..12, a cost of 0 or more, a gate
    bonus 0..2, a source unless estimate/placeholder) and the rules (weekdays 1..7, notice and caps of 0 or more, an AI
    chance 0..1)."""
    seen: set = set()
    for data, where in files:
        if not isinstance(data, dict) or not isinstance(data.get("kinds"), list):
            rep.error(where, "expected an object with a `kinds` list")
            continue
        for i, k in enumerate(data["kinds"]):
            w = f"{where}.kinds[{i}]" + (f" `{k['id']}`" if isinstance(k, dict) and isinstance(k.get("id"), str) else "")
            check_record(k, "occasion_kind", w, rep, refs)
            if not isinstance(k, dict):
                continue
            if isinstance(k.get("id"), str):
                if k["id"] in seen:
                    rep.error(w, f"duplicate kind id `{k['id']}`")
                seen.add(k["id"])
            frm, to = atmo_bound(k.get("from"), False), atmo_bound(k.get("to"), True)
            if frm is None or to is None:
                rep.error(w, "`from` and `to` must be years or dates")
            elif to < frm:
                rep.error(w, "`to` is before `from`")
            if not (isinstance(k.get("months"), list) and k["months"]
                    and all(is_int(m) and 1 <= m <= 12 for m in k["months"])):
                rep.error(f"{w}.months", "expected a list of months 1..12")
            if is_int(k.get("costShillings")) and k["costShillings"] < 0:
                rep.error(f"{w}.costShillings", "must be 0 or more")
            if is_num(k.get("gateBonus")) and not 0 <= k["gateBonus"] <= 2:
                rep.error(f"{w}.gateBonus", "must be between 0 and 2")
            check_sourced(k, w, rep)
        r = data.get("rules")
        rw = f"{where}.rules"
        check_record(r, "occasion_rules", rw, rep, refs)
        if isinstance(r, dict):
            if not (isinstance(r.get("weekdays"), list) and r["weekdays"]
                    and all(is_int(d) and 1 <= d <= 7 for d in r["weekdays"])):
                rep.error(f"{rw}.weekdays", "expected a list of weekdays 1 (Monday) .. 7")
            for f in ("noticeDays", "perClubPerSeason", "leagueWidePerSeason"):
                if is_int(r.get(f)) and r[f] < 0:
                    rep.error(f"{rw}.{f}", "must be 0 or more")
            if is_num(r.get("aiChance")) and not 0 <= r["aiChance"] <= 1:
                rep.error(f"{rw}.aiChance", "must be between 0 and 1")
            check_sourced(r, rw, rep)


def check_atmosphere(files: list, regions: set, rep: Report, refs: list):
    """E-02: era/atmosphere.json rows: a known effect and event kind, `to` not before `from`, resolvable regions, an
    ascending 0..1 `share` curve, a source unless estimate/placeholder, and no two active rows of one effect
    overlapping in the same region and event."""
    seen: dict[str, str] = {}
    active: list[tuple] = []   # (effect, region, event, from, to, where)
    for data, where in files:
        rows = data.get("rows") if isinstance(data, dict) else None
        if not isinstance(rows, list):
            rep.error(where, "expected an object with a `rows` list")
            continue
        for i, row in enumerate(rows):
            w = f"{where}.rows[{i}]" + (f" `{row['id']}`" if isinstance(row, dict) and isinstance(row.get("id"), str) else "")
            check_record(row, "era_atmo_row", w, rep, refs)
            if not isinstance(row, dict):
                continue
            rid = row.get("id")
            if isinstance(rid, str):
                if rid.lower() in seen:
                    rep.error(w, f"duplicate row id `{rid}` (also {seen[rid.lower()]})")
                seen[rid.lower()] = w
            if isinstance(row.get("effect"), str) and row["effect"] not in ERA_ATMO_EFFECTS:
                rep.error(f"{w}.effect", f"unknown effect `{row['effect']}` (the viewer must know it: catalogue 1.4)")
            if row.get("event") is not None and row.get("event") not in ERA_ATMO_EVENTS:
                rep.error(f"{w}.event", f"unknown event kind `{row.get('event')}` (allowed: {sorted(ERA_ATMO_EVENTS)})")
            frm = atmo_bound(row.get("from"), False)
            to = atmo_bound(row.get("to"), True) if row.get("to") is not None else None
            if "from" in row and frm is None:
                rep.error(f"{w}.from", "must be a year or a date yyyy / yyyy-mm / yyyy-mm-dd")
            if row.get("to") is not None and to is None:
                rep.error(f"{w}.to", "must be null, a year or a date yyyy / yyyy-mm / yyyy-mm-dd")
            if frm and to and to < frm:
                rep.error(w, f"`to` {row['to']} is before `from` {row['from']}")
            reg = row.get("region")
            if isinstance(reg, list):
                if not reg:
                    rep.error(f"{w}.region", "empty (use [\"*\"] for everywhere)")
                for x in reg:
                    if isinstance(x, str) and x != "*" and x.lower() not in regions:
                        rep.error(f"{w}.region", f"unknown country or area `{x}`")
            share = row.get("share")
            if share is not None:
                ok = isinstance(share, list) and share and all(
                    isinstance(p, list) and len(p) == 2 and is_int(p[0]) and is_num(p[1]) for p in share)
                if not ok:
                    rep.error(f"{w}.share", "expected [[year, share], ...]")
                else:
                    years = [p[0] for p in share]
                    if years != sorted(set(years)):
                        rep.error(f"{w}.share", "years must ascend and not repeat")
                    if any(not 0 <= p[1] <= 1 for p in share):
                        rep.error(f"{w}.share", "a share must be between 0 and 1")
            check_sourced(row, w, rep)
            if row.get("status") == "active" and frm and isinstance(reg, list):
                active.append((row.get("effect"), set(reg), row.get("event"), frm, to, w))
    for a in range(len(active)):
        for b in range(a + 1, len(active)):
            ea, ra, va, fa, ta, wa = active[a]
            eb, rb, vb, fb, tb, wb = active[b]
            if ea != eb or va != vb:
                continue
            if not ("*" in ra or "*" in rb or ra & rb):
                continue
            if (ta is None or ta >= fb) and (tb is None or tb >= fa):
                rep.error(wa, f"active rows of `{ea}` overlap in region and event (also {wb})")


def era_value_problem(param: str, value) -> str | None:
    """ER65-02: what is wrong with one value of a known era parameter (a baseline value or a `set` effect), or None:
    a word outside its list, a count that is not a whole number in range, a transfer deadline that is not empty or
    MM-DD. Other parameters are checked by type only."""
    if param in ERA_WORDS and isinstance(value, str) and value not in ERA_WORDS[param]:
        return f"`{param}` `{value}` is not one of {', '.join(ERA_WORDS[param])}"
    if param in ERA_COUNTS and is_number(value):
        lo, hi = ERA_COUNTS[param]
        if value != int(value) or not lo <= value <= hi:
            return f"`{param}` {value} must be a whole number from {lo} to {hi}"
    if param == "league.transferDeadline" and isinstance(value, str) and value \
            and not ERA_MONTH_DAY_RE.fullmatch(value):
        return f"`{param}` `{value}` must be empty (no deadline) or MM-DD"
    return None


def era_baseline_problems(params: dict) -> list:
    """ER65-02: the baseline's parameters taken together: no more substitutes than men named, an average only with
    AVERAGES relegation, a draw worth less than a win."""
    out = []
    subs, named = params.get("rules.maxSubstitutes"), params.get("rules.substitutesNamed")
    if is_number(subs) and is_number(named) and subs > named:
        out.append(f"`rules.maxSubstitutes` {subs} is more than `rules.substitutesNamed` {named}")
    rel, seasons = params.get("league.relegation"), params.get("league.averageSeasons")
    if isinstance(rel, str) and is_number(seasons) and (rel == "AVERAGES") != (seasons > 0):
        out.append("`league.averageSeasons` is more than 0 with `league.relegation` AVERAGES, and only then")
    win, draw = params.get("league.pointsWin"), params.get("league.pointsDraw")
    if is_number(win) and is_number(draw) and draw >= win:
        out.append(f"`league.pointsDraw` {draw} is not less than `league.pointsWin` {win}")
    # DATA-DARKPARAMS: the light must darken from the start elevation to the full one, the hazard and the cuts are
    # chances, the cuts rise, and the choices (earliest to latest) hold the usual hour
    start, full = params.get("rules.darkStartElevation"), params.get("rules.darkFullElevation")
    if is_number(start) and is_number(full) and not full < start:
        out.append(f"`rules.darkFullElevation` {full} is not below `rules.darkStartElevation` {start}")
    hazard = params.get("rules.darkMaxHazard")
    if is_number(hazard) and not 0 <= hazard <= 1:
        out.append(f"`rules.darkMaxHazard` {hazard} must be a chance from 0 to 1")
    cuts = [params.get(f"rules.kickOffCut{i}") for i in range(1, 5)]
    if all(is_number(c) for c in cuts) and not all(0 <= a < b <= 1 for a, b in zip(cuts, cuts[1:]))             or any(is_number(c) and not 0 <= c <= 1 for c in cuts):
        out.append(f"`rules.kickOffCut1..4` {cuts} must rise within 0 to 1")
    early, late = params.get("rules.kickOffEarliest"), params.get("rules.kickOffLatest")
    hour = params.get("rules.darkKickOffHour")
    if is_number(early) and is_number(late) and early > late:
        out.append(f"`rules.kickOffEarliest` {early} is after `rules.kickOffLatest` {late}")
    if is_number(early) and is_number(late) and is_number(hour) and not early <= hour * 60 <= late:
        out.append(f"`rules.darkKickOffHour` {hour} is outside the kick-off choices {early} to {late} minutes")
    # ENG-FOGSTOP: the chances are chances, the fog thickens by a positive amount, the visibility falls from the goal
    # distance to the full one
    for name in ("rules.fogThickenChance", "rules.fogMaxHazard"):
        v = params.get(name)
        if is_number(v) and not 0 <= v <= 1:
            out.append(f"`{name}` {v} must be a chance from 0 to 1")
    thicken = params.get("rules.fogThickenMax")
    if is_number(thicken) and thicken < 0:
        out.append(f"`rules.fogThickenMax` {thicken} must not be negative")
    goal, seen = params.get("rules.fogGoalDistanceM"), params.get("rules.fogFullVisibilityM")
    if is_number(goal) and is_number(seen) and not 0 < seen < goal:
        out.append(f"`rules.fogFullVisibilityM` {seen} must be above 0 and below `rules.fogGoalDistanceM` {goal}")
    return out


def check_era(root: Path, baselines: list, events: list, rep: Report, refs: list, mod_packs=frozenset()):
    """H-06: era/baseline.json (the 1888-89 value of every parameter) and era/events.json (dated changes).
    MOD-01b: a mod pack's event text may come from a language pack, so a key missing in the game's bundles is a
    warning there (the game shows the key), an error in core."""
    params: dict[str, object] = {}   # "rules.penaltyKick" -> baseline value
    base_date = None
    if len(baselines) > 1:
        rep.error("era/baseline.json", "more than one pack has a baseline (only core does)")
    for data, where in baselines:
        if not isinstance(data, dict):
            rep.error(where, "expected an object")
            continue
        for k in data:
            if k not in ("date", "description", "parameters"):
                rep.error(where, f"unknown field `{k}` (allowed: date, description, parameters)")
        base_date = parse_date(data.get("date"))
        if base_date is None:
            rep.error(where, "`date` must be a calendar date yyyy-mm-dd")
        if "description" in data and not isinstance(data["description"], str):
            rep.error(where, "`description` must be text")
        groups = data.get("parameters")
        if not isinstance(groups, dict):
            rep.error(where, "`parameters` must be an object of groups")
            continue
        for g, table in groups.items():
            if g not in ERA_GROUPS:
                rep.error(where, f"unknown parameter group `{g}` (allowed: {', '.join(ERA_GROUPS)})")
                continue
            if not isinstance(table, dict) or not table:
                rep.error(f"{where}.{g}", "expected a non-empty object of parameters")
                continue
            for name, val in table.items():
                if not re.fullmatch(r"[a-z][A-Za-z0-9]*", name):
                    rep.error(f"{where}.{g}.{name}", "bad parameter name (camelCase)")
                if not (isinstance(val, (bool, str)) or is_number(val)):
                    rep.error(f"{where}.{g}.{name}", "value must be a number, true/false or text")
                else:
                    params[f"{g}.{name}"] = val
                    problem = era_value_problem(f"{g}.{name}", val)
                    if problem:
                        rep.error(f"{where}.{g}.{name}", problem)
        for g in ERA_GROUPS:
            if g not in groups:
                rep.error(where, f"missing parameter group `{g}`")
        for problem in era_baseline_problems(params):
            rep.error(where, problem)

    bundles = read_bundle_values(root)
    seen: dict[str, str] = {}      # event id -> where
    eff_date: dict[str, date] = {}  # event id -> effective
    pending_requires: list[tuple[str, str, str]] = []
    for data, where in events:
        if not isinstance(data, list):
            rep.error(where, "expected a list of events")
            continue
        for i, ev in enumerate(data):
            ew = f"{where}[{i}]" + (f" `{ev.get('id')}`" if isinstance(ev, dict) and ev.get("id") else "")
            check_record(ev, "era_event", ew, rep, refs)
            if not isinstance(ev, dict):
                continue
            eid = ev.get("id")
            if isinstance(eid, str):
                if eid.lower() in seen:
                    rep.error(ew, f"duplicate event id `{eid}` (also {seen[eid.lower()]})")
                seen[eid.lower()] = ew
            ann, eff = parse_date(ev.get("announced")), parse_date(ev.get("effective"))
            for fld, d in (("announced", ann), ("effective", eff)):
                if fld in ev and d is None:
                    rep.error(f"{ew}.{fld}", "must be a calendar date yyyy-mm-dd")
            if ann and eff and eff < ann:
                rep.error(ew, f"effective {eff} is before announced {ann}")
            if isinstance(eid, str) and eff:
                eff_date[eid.lower()] = eff
            # sources: links
            for j, src in enumerate(ev.get("sources") or []):
                if isinstance(src, str) and not re.match(r"https?://\S+$", src):
                    rep.error(f"{ew}.sources[{j}]", "expected an http(s) link")
            if isinstance(ev.get("sources"), list) and not ev["sources"]:
                rep.error(ew, "needs at least one source")
            # W-02 activation fields
            act = ev.get("activation", "E")
            if "earliest" in ev and ev["earliest"] is not None and parse_date(ev["earliest"]) is None:
                rep.error(f"{ew}.earliest", "must be null or a calendar date yyyy-mm-dd")
            if "pressure" in ev and ev["pressure"] is not None and ev["pressure"] not in ERA_PRESSURES:
                rep.error(f"{ew}.pressure", f"unknown pressure word `{ev['pressure']}` (allowed: {', '.join(sorted(ERA_PRESSURES))})")
            if act == "T" and ev.get("earliest") is None:
                rep.error(ew, "a technology (T) event needs `earliest`")
            if act == "V" and ev.get("coded") is True and not ev.get("pressure"):
                rep.error(ew, "a coded votable (V) event needs a `pressure`")
            for r in ev.get("requires") or []:
                pending_requires.append((ew, eid, r))
            # ER66-08: club ops (club.dissolved): the rescue letter is a date before the event's effective day
            for j, co in enumerate(ev.get("clubOps") or []):
                r = co.get("rescue") if isinstance(co, dict) else None
                if isinstance(r, dict) and isinstance(ev.get("effective"), str):
                    ld, ed = parse_date(r.get("letter")), parse_date(ev["effective"])
                    if ld is None or ed is None or not ld < ed:
                        rep.error(f"{ew}.clubOps[{j}].rescue.letter", "must be a date before the event's effective day")
            # effects
            for j, ef in enumerate(ev.get("effects") or []):
                fw = f"{ew}.effects[{j}]"
                if not isinstance(ef, dict) or not isinstance(ef.get("param"), str):
                    continue
                p = ef["param"]
                if p not in params:
                    rep.error(fw, f"unknown parameter `{p}` (not in era/baseline.json)")
                    continue
                base, op, val = params[p], ef.get("op"), ef.get("value")
                if "value" not in ef:
                    continue
                if op == "set":
                    ok = (isinstance(base, bool) and isinstance(val, bool)) or \
                         (isinstance(base, str) and isinstance(val, str)) or \
                         (is_number(base) and is_number(val))
                    if not ok:
                        rep.error(fw, f"value {json.dumps(val)} does not match the type of `{p}` ({type(base).__name__})")
                    elif era_value_problem(p, val):
                        rep.error(fw, era_value_problem(p, val))
                elif op in ("scale", "add"):
                    if not (is_number(base) and is_number(val)):
                        rep.error(fw, f"`{op}` needs a numeric parameter and a number (`{p}`)")
                if "adoption" in ef:
                    if not is_number(base):
                        rep.error(fw, "`adoption` needs a numeric parameter")
                    ad = ef["adoption"]
                    if isinstance(ad, dict) and isinstance(ad.get("seasons"), int) and ad["seasons"] < 1:
                        rep.error(f"{fw}.adoption", "`seasons` must be at least 1")
            # messages
            msg = ev.get("message")
            if isinstance(msg, dict) and isinstance(msg.get("key"), str) and isinstance(eid, str):
                key = msg["key"]
                if key != f"era.{eid}":
                    rep.error(f"{ew}.message.key", f"must be `era.{eid}` (language keys `<key>.title` and `<key>.body`)")
                elif bundles is not None:
                    n_args = len(msg["args"]) if isinstance(msg.get("args"), list) else 0
                    for b, texts in bundles.items():
                        for suffix in ("title", "body"):
                            text = texts.get(f"{key}.{suffix}")
                            if text is None:
                                if where.split("/", 1)[0] in mod_packs:
                                    rep.warn(f"{ew}.message", f"`{key}.{suffix}` not in the game's {b}.properties "
                                             "(give it in a language pack, mods/language)")
                                else:
                                    rep.error(f"{ew}.message", f"`{key}.{suffix}` missing or empty in {b}.properties")
                                continue
                            # G-11: every {n} in the text needs an arg, or the inbox would show "{n}"
                            for n in sorted({int(x) for x in re.findall(r"\{(\d+)\}", text)}):
                                if n >= n_args:
                                    rep.error(f"{ew}.message", f"`{key}.{suffix}` in {b}.properties uses {{{n}}} "
                                              f"but the event gives {n_args} args")
                args = msg.get("args")
                if isinstance(args, list) and not args:
                    rep.error(f"{ew}.message.args", "empty list: leave it out")
    for ew, eid, r in pending_requires:
        if r.lower() not in eff_date:
            rep.error(ew, f"requires unknown event `{r}`")
        elif eid and eid.lower() in eff_date and eff_date[r.lower()] > eff_date[eid.lower()]:
            rep.error(ew, f"requires `{r}`, which takes effect later")
        elif r.lower() == (eid or "").lower():
            rep.error(ew, "requires itself")


TICK_USES = {"watched", "unwatched"}


def check_engine_ticks(data, where: str, rep: Report, refs: list):
    """E-19d: engine/ticks.json, the match engine's tick profiles: one `watched`, at most one default `unwatched` (no
    competition; ENG-30HZ: none means every match runs the watched clock), at most one `unwatched` per competition;
    whole positive rates; a confidence (placeholder ok)."""
    if not isinstance(data, list):
        rep.error(where, "expected a list of tick profiles")
        return
    seen = set()
    for i, r in enumerate(data):
        w = f"{where}[{i}]"
        if not isinstance(r, dict):
            rep.error(w, "expected an object")
            continue
        use = r.get("use")
        if use not in TICK_USES:
            rep.error(w, f"`use` must be one of {sorted(TICK_USES)}")
        comp = r.get("competition")
        if comp is not None:
            if use != "unwatched":
                rep.error(w, "only an `unwatched` profile may name a competition")
            if not isinstance(comp, str):
                rep.error(w, "`competition` must be a competition id")
            else:
                refs.append(("competition", comp, w))
        key = (use, comp)
        if key in seen:
            rep.error(w, f"a second `{use}` profile for {comp or 'the default'}")
        seen.add(key)
        for f, hi in (("tickHz", 240), ("ballSubsteps", 16), ("thinkEveryTicks", 30)):
            v = r.get(f)
            if not is_int(v) or v < 1 or v > hi:
                rep.error(w, f"`{f}` must be a whole number 1..{hi}")
        tuning = r.get("tuning", {})
        if not isinstance(tuning, dict) or not all(
                isinstance(k, str) and "." in k and is_num(v) for k, v in tuning.items()):
            rep.error(w, "`tuning` must map parameter paths (`ai.shotRangeM`) to numbers")
        bands = r.get("aiBands", [])
        if not isinstance(bands, list) or not all(isinstance(b, dict) for b in bands):
            rep.error(w, "`aiBands` must be a list of {withinM, every} (E-19e)")
        elif bands:
            last = 0
            for k, b in enumerate(bands):
                if set(b) - {"withinM", "every"}:
                    rep.error(w, f"aiBands[{k}]: unknown fields {sorted(set(b) - {'withinM', 'every'})}")
                every = b.get("every")
                if not isinstance(every, int) or isinstance(every, bool) or not 1 <= every <= 10:
                    rep.error(w, f"aiBands[{k}]: `every` must be an integer 1..10")
                within = b.get("withinM")
                if k < len(bands) - 1:
                    if not is_num(within) or within <= last:
                        rep.error(w, f"aiBands[{k}]: `withinM` must be ascending metres")
                    else:
                        last = within
                elif within is not None:
                    rep.error(w, "aiBands: the last band has no `withinM` (everyone beyond)")
        thinks = r.get("thinksPerCycle", 1)
        if not is_int(thinks) or thinks < 1 or (is_int(r.get("thinkEveryTicks")) and thinks > r["thinkEveryTicks"]):
            rep.error(w, "`thinksPerCycle` must be a whole number 1..thinkEveryTicks")
        if r.get("confidence") not in DATA_CONFIDENCE:
            rep.error(w, "`confidence` missing or unknown")
        check_sourced(r, w, rep)
        for k in r:
            if k not in ("use", "competition", "tickHz", "ballSubsteps", "thinkEveryTicks", "thinksPerCycle", "confidence",
                         "sources", "notes", "tuning", "aiBands"):
                rep.error(w, f"unknown field `{k}`")
    for need in (("watched", None),):
        if need not in seen:
            rep.error(where, f"no `{need[0]}` profile without a competition")


BRAIN_PHASES = ["BUILD_UP", "FINAL_THIRD", "LOST_BALL", "DEFEND_SHAPE", "PRESS", "SET_PIECE_FOR",
                "SET_PIECE_AGAINST", "DEAD_BALL"]
# knob -> (low, high); same ranges as BrainProfiles.java
BRAIN_KNOBS = {"shiftAttack": (0, 1.5), "shiftDefendBacks": (0, 1.5), "shiftDefendHalves": (0, 1.5),
               "shiftDefendForwards": (0, 1.5), "pushAttackM": (0, 30), "dropDefendM": (0, 30),
               "spreadCombination": (0, 1.5), "spreadDribbling": (0, 1.5), "spreadDefend": (0, 1.5),
               "lateralPull": (0, 1), "markWeight": (0, 1), "extraChasers": (-2, 3), "runStartChance": (0, 1)}
BRAIN_ROLES = {"ON_BALL", "SUPPORT", "RECEIVE", "FIRST_DEFENDER", "COVER", "MARK", "SHAPE", "RECOVER", "KEEPER"}
BRAIN_HYSTERESIS = {"onBallLeaveS", "firstLeaveS", "markLeaveM", "markSwitchM"}
BRAIN_UTILITY = {"pass", "dribble", "shot", "cross", "clear", "loft"}
BRAIN_PLANS = {"receive-turn-pass", "one-two", "channel-run-cross", "carry-cutback"}
BRAIN_LINES = ["GOAL", "BACK", "HALF", "FORWARD"]
BRAIN_STYLES = ["dribbling", "combination"]
BRAIN_POSITIONS = ["GOALKEEPER", "FULL_BACK", "HALF_BACK", "RIGHT_WING", "INSIDE_RIGHT", "CENTRE_FORWARD",
                   "INSIDE_LEFT", "LEFT_WING", "CENTRE_HALF", "SWEEPER", "WING_HALF", "STRIKER"]


TACTIC_POSITIONS = ("GOALKEEPER", "FULL_BACK", "HALF_BACK", "RIGHT_WING", "INSIDE_RIGHT", "CENTRE_FORWARD",
                    "INSIDE_LEFT", "LEFT_WING", "CENTRE_HALF", "SWEEPER", "WING_HALF", "STRIKER")
TACTIC_SHAPES = ("TWO_THREE_FIVE", "TWO_TWO_SIX", "ONE_TWO_SEVEN", "ONE_THREE_SIX", "W_M",
                 "FOUR_TWO_FOUR", "FOUR_THREE_THREE", "FOUR_FOUR_TWO", "CATENACCIO", "ONE_THREE_THREE_THREE")  # TAC65-03: Shapes v2; TAC66-22: libero line
TACTIC_INSTRUCTIONS = ("PRESS", "KEEP_TIGHT", "WINGS", "BACKS_UP", "STAY_HOME", "LONG_KICKS", "MAN_FOR_MAN")
TACTIC_CONDITIONS = ("mud", "frost", "wind", "secondHalf", "ahead")
TACTIC_ECS_PLANS = ("receive-turn-pass", "one-two", "channel-run-cross", "carry-cutback")
TACTIC_SOURCE_TAGS = ("H", "M", "L")


def check_tactics_identities(data, where: str, rep: Report, refs: list, options: dict | None):
    """TAC-11 (Tactics Core 5.6): tactics/identities.json, each club's starting way of playing. One entry per club
    (a club ref; TAC65-07: one per dated `from`); `basis` sourced (a shape, steps of the catalogue that exist, a source H/M/L + ref) or derived (no
    shape, steps or source: the game takes them from the club's eleven; an optional `note`). Same reading as
    ClubIdentities.java."""
    if not isinstance(data, dict):
        rep.error(where, "expected an object")
        return
    for k in data:
        if k not in ("version", "confidence", "notes", "clubs"):
            rep.error(where, f"unknown field `{k}`")
    if data.get("version") != 1:
        rep.error(where, "`version` must be 1")
    if data.get("confidence") not in DATA_CONFIDENCE:
        rep.error(where, f"`confidence` must be one of {sorted(DATA_CONFIDENCE)}")
    steps = {}
    for s in (options or {}).get("settings") or []:
        if isinstance(s, dict) and isinstance(s.get("id"), str):
            steps[s["id"]] = {p.get("id") for p in s.get("steps") or [] if isinstance(p, dict)}
    clubs = data.get("clubs")
    if not isinstance(clubs, list) or not clubs:
        rep.error(where, "`clubs` must be a non-empty list")
        return
    seen = set()
    for i, c in enumerate(clubs):
        w = f"{where}.clubs[{i}]"
        if not isinstance(c, dict) or not isinstance(c.get("club"), str):
            rep.error(w, "an entry needs a `club` id")
            continue
        w = f"{w} `{c['club']}`"
        # TAC65-07: a dated `from` (YYYY-MM-DD) lets a club have one entry per day it changes (none: from the start)
        frm = c.get("from")
        if frm is None:
            refs.append(("club", c["club"], w))
        # a dated entry names a club of a later season pack (1965 clubs are not in core): a soft ref, read only when
        # the club exists (ClubIdentities.of(club, day)); core-only and mod-only checks must not see it as unknown
        if frm is not None and (not isinstance(frm, str) or not re.fullmatch(r"\d{4}-\d{2}-\d{2}", frm)):
            rep.error(w, "`from` must be a day YYYY-MM-DD")
        if (c["club"], frm) in seen:
            rep.error(w, "club listed twice" + (f" from {frm}" if frm else ""))
        seen.add((c["club"], frm))
        for k in c:
            if k not in ("club", "from", "basis", "name", "shape", "settings", "source", "note"):
                rep.error(w, f"unknown field `{k}`")
        basis = c.get("basis")
        if basis == "derived":
            for k in ("shape", "settings", "source"):
                if k in c:
                    rep.error(w, f"a derived identity has no `{k}` (the eleven decide)")
            continue
        if basis != "sourced":
            rep.error(w, "`basis` must be sourced or derived")
            continue
        if c.get("shape") not in TACTIC_SHAPES:
            rep.error(w, f"`shape` must be one of {TACTIC_SHAPES}")
        src = c.get("source")
        if not isinstance(src, dict) or src.get("tag") not in TACTIC_SOURCE_TAGS \
                or not isinstance(src.get("ref"), str) or not src["ref"].strip():
            rep.error(w, "`source` must be {tag: H|M|L, ref: text}")
        if c.get("name") is not None and not isinstance(c.get("name"), str):
            rep.error(w, "`name` must be a text")
        settings = c.get("settings")
        if not isinstance(settings, dict) or not settings:
            rep.error(w, "`settings` must name at least one catalogue step")
            continue
        for sid, step in settings.items():
            if sid == "shape":
                rep.error(w, "the shape goes in `shape`, not in `settings`")
            elif options is not None and sid not in steps:
                rep.error(w, f"unknown setting `{sid}` (tactics/options.json)")
            elif options is not None and step not in steps[sid]:
                rep.error(w, f"`{sid}`: unknown step `{step}`")


def _tactic_step_ids(pdir: Path):
    """TAC66-16: setting id -> its step ids, from the pack's tactics/options.json (empty when not there)."""
    f = pdir / "tactics" / "options.json"
    steps = {}
    if f.exists():
        for s in json.loads(f.read_text(encoding="utf-8")).get("settings") or []:
            if isinstance(s, dict) and isinstance(s.get("id"), str):
                steps[s["id"]] = {p.get("id") for p in s.get("steps") or [] if isinstance(p, dict)}
    return steps


def check_tactics_leanings(data, where: str, rep: Report, pdir: Path):
    """TAC66-16 (D84 Q-6): tactics/leanings.json, an AI club's lean per manager trait, role skills and the marker margin.
    Same reading as engine/tactics/AiLeanings.java."""
    if not isinstance(data, dict):
        rep.error(where, "expected an object")
        return
    for k in data:
        if k not in ("version", "confidence", "notes", "book", "traits", "roles", "marker", "reshape"):
            rep.error(where, f"unknown field `{k}`")
    if data.get("version") != 1:
        rep.error(where, "`version` must be 1")
    if data.get("confidence") not in DATA_CONFIDENCE:
        rep.error(where, f"`confidence` must be one of {sorted(DATA_CONFIDENCE)}")
    steps = _tactic_step_ids(pdir)
    def check_book(book, bw):
        if not isinstance(book, dict):
            rep.error(bw, "`book` must be an object")
            return
        for side in ("chasing", "holding"):
            part = book.get(side)
            if part is None:
                continue
            if not isinstance(part, dict) or not isinstance(part.get("from"), int) or not 1 <= part["from"] <= 90:
                rep.error(f"{bw}.{side}", "needs an integer `from` minute 1-90")
                continue
            for i, st in enumerate(part.get("steps") or []):
                sid, step = (st or {}).get("setting"), (st or {}).get("step")
                if steps and (sid not in steps or step not in steps[sid]):
                    rep.error(f"{bw}.{side}.steps[{i}]", f"`{sid}:{step}` is not a step of tactics/options.json")
        part = book.get("shortHanded")  # TAC66AI-09: no minute (the MAN_HURT situation)
        if part is not None:
            if not isinstance(part, dict) or "from" in part:
                rep.error(f"{bw}.shortHanded", "must be an object of `steps` with no `from` minute")
            else:
                for i, st in enumerate(part.get("steps") or []):
                    sid, step = (st or {}).get("setting"), (st or {}).get("step")
                    if steps and (sid not in steps or step not in steps[sid]):
                        rep.error(f"{bw}.shortHanded.steps[{i}]", f"`{sid}:{step}` is not a step of tactics/options.json")
    if "book" in data:
        check_book(data["book"], f"{where}.book")
    traits = data.get("traits")
    if not isinstance(traits, dict) or not traits:
        rep.error(where, "`traits` must be a non-empty object (trait -> leans)")
        traits = {}
    for trait, t in traits.items():
        w = f"{where}.traits.{trait}"
        if not isinstance(t, dict):
            rep.error(w, "expected an object")
            continue
        md = t.get("markDanger", 0)
        if not isinstance(md, (int, float)) or not 0 <= md <= 1:
            rep.error(w, "`markDanger` must be a number 0-1")
        if "book" in t:
            check_book(t["book"], f"{w}.book")
        for i, lean in enumerate(t.get("settings") or []):
            lw = f"{w}.settings[{i}]"
            if not isinstance(lean, dict):
                rep.error(lw, "expected an object")
                continue
            sid, step = lean.get("setting"), lean.get("step")
            if steps and (sid not in steps or step not in steps[sid]):
                rep.error(lw, f"`{sid}:{step}` is not a step of tactics/options.json")
            wt = lean.get("weight")
            if not isinstance(wt, (int, float)) or not 0 <= wt <= 1:
                rep.error(lw, "`weight` must be a number 0-1")
    for i, r in enumerate(data.get("roles") or []):
        rw = f"{where}.roles[{i}]"
        if not isinstance(r, dict) or not isinstance(r.get("role"), str) or not r.get("skills")                 or not isinstance(r.get("min"), (int, float)):
            rep.error(rw, "a role rule needs `role`, `skills` and a number `min`")
            continue
        if "traits" in r and (not isinstance(r["traits"], list) or any(t not in traits for t in r["traits"])):
            rep.error(rw, "`traits` must list manager traits of `traits`")
        if "offTraitMin" in r and (not isinstance(r["offTraitMin"], (int, float)) or r["offTraitMin"] < r["min"]):
            rep.error(rw, "`offTraitMin` must be a number at least `min`")
    rs = data.get("reshape")  # TAC66AI-02
    if rs is not None:
        if not isinstance(rs, dict):
            rep.error(f"{where}.reshape", "expected an object")
        else:
            for k in ("strengthScale", "strength", "away", "form", "threshold", "span", "maxCost"):
                if not isinstance(rs.get(k), (int, float)):
                    rep.error(f"{where}.reshape", f"`{k}` must be a number")
            for k in ("strengthScale", "span"):
                if isinstance(rs.get(k), (int, float)) and rs[k] <= 0:
                    rep.error(f"{where}.reshape", f"`{k}` must be above 0")
            tb = rs.get("traitBias", {})
            if not isinstance(tb, dict) or any(t not in traits or not isinstance(v, (int, float)) for t, v in tb.items()):
                rep.error(f"{where}.reshape", "`traitBias` maps manager traits of `traits` to numbers")
    marker = data.get("marker")
    if not isinstance(marker, dict) or not isinstance(marker.get("clearMargin"), (int, float)):
        rep.error(where, "`marker.clearMargin` must be a number")


def _national_side_ids(pdir: Path):
    try:
        data = json.loads((pdir / "internationals" / "sides.json").read_text(encoding="utf-8"))
        return {x["id"] for x in data}
    except (OSError, ValueError, KeyError, TypeError):
        return None


def check_tactics_modern_identities(data, where: str, rep: Report, pdir: Path):
    """TAC66-16 (D84 Q-6): tactics/modern_identities.json, dated sourced identities of famous sides (engine.team.AiModern)."""
    if not isinstance(data, dict):
        rep.error(where, "expected an object")
        return
    for k in data:
        if k not in ("version", "confidence", "notes", "rows"):
            rep.error(where, f"unknown field `{k}`")
    if data.get("version") != 1:
        rep.error(where, "`version` must be 1")
    if data.get("confidence") not in DATA_CONFIDENCE:
        rep.error(where, f"`confidence` must be one of {sorted(DATA_CONFIDENCE)}")
    steps = _tactic_step_ids(pdir)
    known_roles = known_traits = None
    try:
        known_roles = {r["id"] for r in json.loads((pdir / "tactics" / "roles.json").read_text(encoding="utf-8"))["roles"]}
        known_traits = set(json.loads((pdir / "tactics" / "leanings.json").read_text(encoding="utf-8"))["traits"])
    except (OSError, ValueError, KeyError, TypeError):
        pass
    rows = data.get("rows")
    if not isinstance(rows, list) or not rows:
        rep.error(where, "`rows` must be a non-empty list")
        return
    for i, c in enumerate(rows):
        w = f"{where}.rows[{i}]"
        if not isinstance(c, dict) or (isinstance(c.get("club"), str) == isinstance(c.get("side"), str)):
            rep.error(w, "a row needs exactly one of a `club` id or a national `side` id (NAT-IDENT)")
            continue
        if isinstance(c.get("side"), str) and not c["side"].startswith("side-"):
            rep.error(w, "`side` must be a side id of internationals/sides.json (side-...)")
        side_ids = _national_side_ids(pdir)
        if isinstance(c.get("side"), str) and side_ids is not None and c["side"] not in side_ids:
            rep.error(w, f"`side` {c['side']} is not in internationals/sides.json")
        for k in c:
            if k not in ("club", "side", "from", "until", "shape", "settings", "markDanger", "source", "tags", "roles", "trait"):
                rep.error(w, f"unknown field `{k}`")
        # TAC66-21: style words, role ids and the manager trait of those years (all optional)
        for k in ("tags", "roles"):
            v = c.get(k, [])
            if not isinstance(v, list) or not all(isinstance(x, str) and x.strip() for x in v):
                rep.error(w, f"`{k}` must be a list of words")
        if known_roles is not None:
            for r in c.get("roles", []) if isinstance(c.get("roles", []), list) else []:
                if r not in known_roles:
                    rep.error(w, f"`roles` names `{r}`, not a role of tactics/roles.json")
        if "trait" in c and known_traits is not None and c["trait"] not in known_traits:
            rep.error(w, f"`trait` must be a manager trait of tactics/leanings.json: {sorted(known_traits)}")
        for k in ("from", "until"):
            if not isinstance(c.get(k), str) or not re.fullmatch(r"\d{4}-\d{2}-\d{2}", c[k]):
                rep.error(w, f"`{k}` must be a day YYYY-MM-DD")
        if isinstance(c.get("from"), str) and isinstance(c.get("until"), str) and c["until"] < c["from"]:
            rep.error(w, "`until` is before `from`")
        if "shape" in c and c["shape"] not in TACTIC_SHAPES:
            rep.error(w, f"`shape` must be one of {TACTIC_SHAPES}")
        src = c.get("source")
        if not isinstance(src, dict) or src.get("tag") not in TACTIC_SOURCE_TAGS                 or not isinstance(src.get("ref"), str) or not src["ref"].strip():
            rep.error(w, "`source` must be {tag: H|M|L, ref: text}: a row without a source is not kept")
        settings = c.get("settings")
        if not isinstance(settings, dict):
            rep.error(w, "`settings` must be an object (may be empty)")
            continue
        for sid, step in settings.items():
            if sid == "shape":
                rep.error(w, "the shape goes in `shape`, not in `settings`")
            elif steps and (sid not in steps or step not in steps[sid]):
                rep.error(w, f"`{sid}:{step}` is not a step of tactics/options.json")
        if not settings and "shape" not in c and not c.get("markDanger"):
            rep.error(w, "a row must set a shape, a step or markDanger")


def tactic_era_seasons(root: Path | None):
    """TAC-13: era event id -> the season start year its `effective` date falls in (July onwards: that year), read from
    the core pack's era/events.json; None when the file is not there."""
    f = root / "core" / "era" / "events.json" if root is not None else None
    if f is None or not f.is_file():
        return None
    try:
        events = json.loads(f.read_text(encoding="utf-8"))
    except ValueError:
        return None
    out = {}
    for e in events if isinstance(events, list) else []:
        m = re.fullmatch(r"(\d{4})-(\d{2})-\d{2}", str(e.get("effective", "")))
        if isinstance(e.get("id"), str) and m:
            year, month = int(m.group(1)), int(m.group(2))
            out[e["id"]] = year if month >= 7 else year - 1
    return out


def tactic_country_ids(root: Path | None):
    """TAC65-03: the country ids of the core pack's countries.json (for a shape step's `countryFrom`); None when the
    file is not there."""
    f = root / "core" / "countries.json" if root is not None else None
    if f is None or not f.is_file():
        return None
    try:
        countries = json.loads(f.read_text(encoding="utf-8"))
    except ValueError:
        return None
    return {c["id"] for c in countries if isinstance(c, dict) and isinstance(c.get("id"), str)} \
        if isinstance(countries, list) else None


def check_tactics_options(data, where: str, rep: Report, root: Path | None = None):
    """TAC-01 (Tactics Core): tactics/options.json, the one option catalogue every match engine compiles. Groups,
    settings of 2-4 steps with a listed default, and per step a label, a 'what it does' and a counter text key, a source
    (H/M/L + ref), an optional era gate, an `instant` block (attack / defence multipliers within the cap, a variance,
    conditional factors) and an `ecs` block (known knob deltas, known plans). A default step is neutral (today's
    behaviour: multipliers exactly 1, no knob); any other step changes something (or says in `note` where its effect
    lives). The seven in-match instructions each map to exactly one step. Counters name real steps and are not
    neutral; no counter fires between two default steps. Same rules as TacticCatalogue.java."""
    if not isinstance(data, dict):
        rep.error(where, "expected an object")
        return
    for k in data:
        if k not in ("version", "confidence", "sources", "notes", "instantCap", "knobs", "groups", "settings",
                     "placeNotes", "counters", "understanding"):
            rep.error(where, f"unknown field `{k}`")
    # TAC-08: the familiarity and cohesion effect numbers (TacticCatalogue.Understanding); C6: cap at most 0.06
    und = data.get("understanding")
    if und is not None:
        if not isinstance(und, dict):
            rep.error(where, "`understanding` must be an object")
        else:
            und_keys = ("neutralFamiliarity", "neutralCohesion", "lossFamiliarity", "lossCohesion", "liftFamiliarity",
                        "liftCohesion", "cap", "liftCap", "varianceLoss", "varianceLift", "combinationWeight",
                        "otherPassingWeight", "combinedWeight", "independentWeight", "reportBelow")
            for k, v in und.items():
                if k == "note":
                    continue
                if k not in und_keys:
                    rep.error(f"{where}.understanding", f"unknown field `{k}`")
                elif not is_num(v) or v < 0:
                    rep.error(f"{where}.understanding", f"`{k}` must be a number >= 0")
            for k in ("neutralFamiliarity", "neutralCohesion"):
                v = und.get(k)
                if not is_num(v) or not 0 < v < 1:
                    rep.error(f"{where}.understanding", f"`{k}` must be in (0, 1)")
            if not is_num(und.get("cap")) or und.get("cap") > 0.06:
                rep.error(f"{where}.understanding", "`cap` must be a number <= 0.06 (C6)")
            if not is_num(und.get("liftCap")) or not is_num(und.get("cap")) or und.get("liftCap") > und.get("cap"):
                rep.error(f"{where}.understanding", "`liftCap` must be a number <= `cap`")
    if data.get("version") != 1:
        rep.error(where, "`version` must be 1")
    if data.get("confidence") not in DATA_CONFIDENCE:
        rep.error(where, f"`confidence` must be one of {sorted(DATA_CONFIDENCE)}")
    cap = data.get("instantCap")
    if not is_num(cap) or not 0 < cap <= 0.2:
        rep.error(where, "`instantCap` must be a number in (0, 0.2]")
        cap = 0.2
    knobs = data.get("knobs")
    if not isinstance(knobs, list) or not all(isinstance(k, str) for k in knobs) or len(set(knobs)) != len(knobs):
        rep.error(where, "`knobs` must be a list of distinct names")
        knobs = []
    knobs = set(knobs)
    bundles = read_bundle_values(root) if root is not None else None
    english = bundles.get("BaseBundle_en_uk") if bundles else None
    era_seasons = tactic_era_seasons(root)  # TAC-13: era event id -> first season start year it is in force
    tactic_countries = tactic_country_ids(root)  # TAC65-03: countryFrom keys

    def text_key(v, w, field):
        if not isinstance(v, str) or not re.fullmatch(r"tac_[a-z0-9_]+", v):
            rep.error(w, f"`{field}` must be a text key `tac_...`")
        elif english is not None and v not in english:
            rep.error(w, f"`{field}` `{v}` is not in the language bundles")

    def source(v, w):
        if not isinstance(v, dict) or v.get("tag") not in TACTIC_SOURCE_TAGS \
                or not isinstance(v.get("ref"), str) or not v["ref"].strip():
            rep.error(w, "`source` must be {tag: H|M|L, ref: text}")

    def factors(v, w, extra=("variance", "conditions")):
        """attack/defence multipliers within the cap; True when both are exactly 1"""
        if not isinstance(v, dict):
            rep.error(w, "expected {attack, defence}")
            return True
        for k in v:
            if k not in ("attack", "defence") + tuple(extra):
                rep.error(w, f"unknown field `{k}`")
        neutral = True
        for k in ("attack", "defence"):
            x = v.get(k)
            if not is_num(x) or not 1 - cap <= x <= 1 + cap:
                rep.error(w, f"`{k}` must be a multiplier within 1 +- {cap}")
            elif x != 1:
                neutral = False
        return neutral

    groups = set()
    for i, g in enumerate(data.get("groups") or []):
        w = f"{where}.groups[{i}]"
        if not isinstance(g, dict) or not isinstance(g.get("id"), str):
            rep.error(w, "a group needs an `id`")
            continue
        if g["id"] in groups:
            rep.error(w, f"duplicate group `{g['id']}`")
        groups.add(g["id"])
        text_key(g.get("labelKey"), w, "labelKey")
    if not groups:
        rep.error(where, "`groups` must not be empty")

    steps = {}  # "setting:step" -> step record
    defaults = set()
    instructions = {}
    shapes = set()
    settings = set()
    for i, s in enumerate(data.get("settings") or []):
        w = f"{where}.settings[{i}]"
        if not isinstance(s, dict) or not isinstance(s.get("id"), str):
            rep.error(w, "a setting needs an `id`")
            continue
        sid = s["id"]
        w = f"{w} `{sid}`"
        for k in s:
            if k not in ("id", "group", "labelKey", "default", "steps", "fromSeason"):
                rep.error(w, f"unknown field `{k}`")
        # TAC65-11: a setting shown on the sheet only from a season on (the full-backs' overlap, 1958)
        if "fromSeason" in s and (not isinstance(s["fromSeason"], int) or isinstance(s["fromSeason"], bool)
                                  or not 1850 <= s["fromSeason"] <= 2100):
            rep.error(w, "`fromSeason` must be a season start year")
        if sid in settings:
            rep.error(w, "duplicate setting")
        settings.add(sid)
        if s.get("group") not in groups:
            rep.error(w, f"unknown group `{s.get('group')}`")
        text_key(s.get("labelKey"), w, "labelKey")
        st = s.get("steps")
        # TAC-03: the shapes are a list of formations (TAC66-22: ten); TAC66-27: the corner routines are a list too
        most = 10 if sid == "shape" else 5 if sid == "corners" else 4
        if not isinstance(st, list) or not 2 <= len(st) <= most:
            rep.error(w, f"`steps` must list 2 to {most} steps")
            st = st if isinstance(st, list) else []
        ids = [p.get("id") for p in st if isinstance(p, dict)]
        if s.get("default") in ids:
            defaults.add(f"{sid}:{s['default']}")
        else:
            rep.error(w, f"`default` `{s.get('default')}` is not one of its steps")
        for j, p in enumerate(st):
            pw = f"{w}.steps[{j}]"
            if not isinstance(p, dict) or not isinstance(p.get("id"), str):
                rep.error(pw, "a step needs an `id`")
                continue
            pid = p["id"]
            pw = f"{pw} `{pid}`"
            for k in p:
                if k not in ("id", "labelKey", "doesKey", "counterKey", "source", "fromSeason", "untilSeason",
                             "shape", "legacyStyle", "instruction", "note", "instant", "ecs", "eraFrom", "eraUntil",
                             "gateKey", "needsEngine", "countryFrom", "backFour"):
                    rep.error(pw, f"unknown field `{k}`")
            # TAC66-07: a step's second meaning for a flat back four, with its own dated gate, instant and ecs blocks
            bf = p.get("backFour")
            if bf is not None:
                bw = f"{pw}.backFour"
                if not isinstance(bf, dict):
                    rep.error(bw, "must be an object")
                    bf = {}
                for k in bf:
                    if k not in ("note", "source", "eraFrom", "fromSeason", "instant", "ecs"):
                        rep.error(bw, f"unknown field `{k}`")
                source(bf.get("source"), bw)
                bfr, bev = bf.get("fromSeason"), bf.get("eraFrom")
                if not is_int(bfr) or not 1888 <= bfr <= 2100:
                    rep.error(bw, "`fromSeason` must be a season start year within the data range (1888 on)")
                elif bev is not None and (era_seasons is None or bev not in era_seasons):
                    rep.error(bw, f"`eraFrom` `{bev}` is not an era event (core era/events.json)")
                elif bev is not None and bfr != era_seasons[bev]:
                    rep.error(bw, f"`fromSeason` {bfr} differs from era event `{bev}` (season {era_seasons[bev]})")
                bi = bf.get("instant")
                if not isinstance(bi, dict) or bi.get("conditions"):
                    rep.error(bw, "needs an `instant` block without conditions")
                else:
                    factors(bi, f"{bw}.instant")
                    bv = bi.get("variance", 0)
                    if not is_num(bv) or not -0.1 <= bv <= 0.15:
                        rep.error(f"{bw}.instant", "`variance` must be a number -0.1..0.15")
                be = bf.get("ecs")
                bk = be.get("knobs") if isinstance(be, dict) else None
                if not isinstance(bk, dict) or not bk or any(k != "knobs" for k in be):
                    rep.error(bw, "needs an `ecs` block with `knobs` only")
                else:
                    for k, v in bk.items():
                        if k not in knobs or not is_num(v) or v == 0:
                            rep.error(f"{bw}.ecs.knobs", f"`{k}`: a known knob with a non-zero delta")
                if pid == s.get("default"):
                    rep.error(bw, "a default step cannot have a back-four form (it must stay neutral)")
            ref = f"{sid}:{pid}"
            if ref in steps:
                rep.error(pw, "duplicate step")
            steps[ref] = p
            for k in ("labelKey", "doesKey", "counterKey"):
                text_key(p.get(k), pw, k)
            source(p.get("source"), pw)
            fr, un = p.get("fromSeason"), p.get("untilSeason")
            for k, v in (("fromSeason", fr), ("untilSeason", un)):
                if v is not None and (not is_int(v) or not 1888 <= v <= 2100):
                    rep.error(pw, f"`{k}` must be a season start year within the data range (1888 on)")
            if is_int(fr) and is_int(un) and fr > un:
                rep.error(pw, "`fromSeason` is after `untilSeason`")
            # TAC65-03: a country's own first season (country data id -> season start year) replaces fromSeason there
            cf = p.get("countryFrom")
            if cf is not None:
                if not isinstance(cf, dict) or not cf:
                    rep.error(pw, "`countryFrom` must be an object of country id -> season start year")
                    cf = {}
                for c, v in cf.items():
                    if not isinstance(c, str) or not re.fullmatch(r"[a-z][a-z0-9-]*", c) \
                            or (tactic_countries is not None and c not in tactic_countries):
                        rep.error(pw, f"`countryFrom` `{c}` is not a country id (core countries.json)")
                    if not is_int(v) or not 1888 <= v <= 2100:
                        rep.error(pw, f"`countryFrom.{c}` must be a season start year within the data range")
                    elif is_int(un) and v > un:
                        rep.error(pw, f"`countryFrom.{c}` is after `untilSeason`")
            is_default = pid == s.get("default")
            if is_default and (fr is not None or un is not None or cf is not None or p.get("needsEngine")):
                rep.error(pw, "a default step cannot be era-gated (it is the fallback)")
            # TAC-13: every gate has a reason key; a gate that names an era event matches the era timeline
            needs = p.get("needsEngine")
            if needs is not None and needs is not True:
                rep.error(pw, "`needsEngine` must be true when present")
            if fr is not None or un is not None or cf is not None or needs:
                text_key(p.get("gateKey"), pw, "gateKey")
            elif "gateKey" in p:
                rep.error(pw, "`gateKey` on a step with no gate")
            for field, bound, delta in (("eraFrom", fr, 0), ("eraUntil", un, -1)):
                ev = p.get(field)
                if ev is None:
                    continue
                if bound is None:
                    rep.error(pw, f"`{field}` needs {'fromSeason' if field == 'eraFrom' else 'untilSeason'}")
                elif era_seasons is None or ev not in era_seasons:
                    rep.error(pw, f"`{field}` `{ev}` is not an era event (core era/events.json)")
                elif bound != era_seasons[ev] + delta:
                    rep.error(pw, f"`{'fromSeason' if field == 'eraFrom' else 'untilSeason'}` {bound} differs from "
                                  f"era event `{ev}` (season {era_seasons[ev]}: expected {era_seasons[ev] + delta})")
            if sid == "shape":
                if p.get("shape") is None and needs:
                    pass  # a later-era placeholder with no TeamShape yet (it can never be chosen)
                elif p.get("shape") not in TACTIC_SHAPES:
                    rep.error(pw, f"`shape` must be one of {TACTIC_SHAPES}")
                elif p["shape"] in shapes:
                    rep.error(pw, f"shape `{p['shape']}` twice")
                shapes.add(p.get("shape"))
            elif "shape" in p:
                rep.error(pw, "`shape` belongs to the `shape` setting only")
            if sid == "passing":
                if p.get("legacyStyle") not in ("COMBINATION", "DRIBBLING"):
                    rep.error(pw, "a passing step needs `legacyStyle` COMBINATION or DRIBBLING")
            elif "legacyStyle" in p:
                rep.error(pw, "`legacyStyle` belongs to the `passing` setting only")
            ins = p.get("instruction")
            if ins is not None:
                if ins not in TACTIC_INSTRUCTIONS:
                    rep.error(pw, f"unknown instruction `{ins}`")
                elif ins in instructions:
                    rep.error(pw, f"instruction `{ins}` already maps to `{instructions[ins]}`")
                instructions[ins] = ref
                if is_default:
                    rep.error(pw, "an instruction cannot map to a default step (it would change nothing)")
            inst = p.get("instant")
            neutral = True
            if not isinstance(inst, dict):
                rep.error(pw, "needs an `instant` block")
            else:
                neutral = factors(inst, f"{pw}.instant")
                v = inst.get("variance")
                if not is_num(v) or not -0.1 <= v <= 0.15:
                    rep.error(f"{pw}.instant", "`variance` must be a number -0.1..0.15")
                elif v != 0:
                    neutral = False
                cond = inst.get("conditions", {})
                if not isinstance(cond, dict):
                    rep.error(f"{pw}.instant", "`conditions` must be an object")
                    cond = {}
                for c, f in cond.items():
                    if c not in TACTIC_CONDITIONS:
                        rep.error(f"{pw}.instant.conditions", f"unknown condition `{c}` {TACTIC_CONDITIONS}")
                    if not factors(f, f"{pw}.instant.conditions.{c}", ()):
                        neutral = False
            ecs = p.get("ecs")
            if not isinstance(ecs, dict):
                rep.error(pw, "needs an `ecs` block")
            else:
                for k in ecs:
                    if k not in ("knobs", "plans"):
                        rep.error(f"{pw}.ecs", f"unknown field `{k}`")
                kn = ecs.get("knobs")
                if not isinstance(kn, dict):
                    rep.error(f"{pw}.ecs", "`knobs` must be an object")
                    kn = {}
                for k, v in kn.items():
                    if k not in knobs:
                        rep.error(f"{pw}.ecs.knobs", f"unknown knob `{k}`")
                    if not is_num(v) or v == 0:
                        rep.error(f"{pw}.ecs.knobs", f"`{k}` must be a non-zero number (a delta)")
                    else:
                        neutral = False
                pl = ecs.get("plans")
                if pl is not None:
                    if not isinstance(pl, list) or any(x not in TACTIC_ECS_PLANS for x in pl):
                        rep.error(f"{pw}.ecs", f"`plans` must list known plans {TACTIC_ECS_PLANS}")
                    neutral = False
            if is_default and not neutral:
                rep.error(pw, "a default step must be neutral (today's behaviour: multipliers 1, variance 0, no knob)")
            if not is_default and neutral and "note" not in p:
                rep.error(pw, "a step that is not the default must change something (or say in `note` where its "
                              "effect lives)")
    for need in ("shape", "passing"):
        if need not in settings:
            rep.error(where, f"the `{need}` setting is required")
    for ins in TACTIC_INSTRUCTIONS:
        if ins not in instructions:
            rep.error(where, f"instruction `{ins}` maps to no step (saved orders could not replay)")

    seen = set()
    for i, n in enumerate(data.get("placeNotes") or []):
        w = f"{where}.placeNotes[{i}]"
        if not isinstance(n, dict) or not isinstance(n.get("id"), str):
            rep.error(w, "a place note needs an `id`")
            continue
        w = f"{w} `{n['id']}`"
        for k in n:
            if k not in ("id", "positions", "labelKey", "doesKey", "source", "ecs"):
                rep.error(w, f"unknown field `{k}`")
        if n["id"] in seen:
            rep.error(w, "duplicate place note")
        seen.add(n["id"])
        pos = n.get("positions")
        if not isinstance(pos, list) or not pos or any(x not in TACTIC_POSITIONS for x in pos):
            rep.error(w, f"`positions` must list positions of {TACTIC_POSITIONS}")
        text_key(n.get("labelKey"), w, "labelKey")
        text_key(n.get("doesKey"), w, "doesKey")
        source(n.get("source"), w)
        kn = n["ecs"].get("knobs") if isinstance(n.get("ecs"), dict) else None
        if not isinstance(kn, dict) or not kn:
            rep.error(w, "needs `ecs.knobs` with at least one knob")
        else:
            for k, v in kn.items():
                if k not in knobs or not is_num(v) or v == 0:
                    rep.error(f"{w}.ecs.knobs", f"`{k}`: a known knob with a non-zero delta")

    cids = set()
    for i, c in enumerate(data.get("counters") or []):
        w = f"{where}.counters[{i}]"
        if not isinstance(c, dict):
            rep.error(w, "expected an object")
            continue
        for k in c:
            if k not in ("id", "side", "opponent", "attack", "defence", "source"):
                rep.error(w, f"unknown field `{k}`")
        if not isinstance(c.get("id"), str) or c["id"] in cids:
            rep.error(w, "a counter needs a unique `id`")
        cids.add(c.get("id"))
        for k in ("side", "opponent"):
            if c.get(k) not in steps:
                rep.error(w, f"`{k}` `{c.get(k)}` is not a `setting:step` of the catalogue")
        if factors({k: c.get(k) for k in ("attack", "defence")}, w, ()):
            rep.error(w, "a counter must change attack or defence")
        source(c.get("source"), w)
        if c.get("side") in defaults and c.get("opponent") in defaults:
            rep.error(w, "a counter between two default steps would change today's game")


def check_youth_intake(data, where: str, rep: Report):
    """RG-15 (REGENS.md section 12): youth/intake.json. Each entry has a unique id, a region (a pool region id of
    recruitment/pools.json or `*`, once each), a start year `from`, a status `sourced` or `placeholder`, and a source
    text; `*` is present so every region has a date. Same rules as YouthIntake.java."""
    if not isinstance(data, dict):
        rep.error(where, "expected an object")
        return
    for k in data:
        if k not in ("version", "confidence", "notes", "entries"):
            rep.error(where, f"unknown field `{k}`")
    if data.get("version") != 1:
        rep.error(where, "`version` must be 1")
    if data.get("confidence") not in DATA_CONFIDENCE:
        rep.error(where, f"`confidence` must be one of {sorted(DATA_CONFIDENCE)}")
    entries = data.get("entries")
    if not isinstance(entries, list) or not entries:
        rep.error(where, "`entries` must be a non-empty list")
        return
    ids, regions = set(), set()
    for i, e in enumerate(entries):
        w = f"{where}.entries[{i}]"
        if not isinstance(e, dict):
            rep.error(w, "expected an object")
            continue
        for k in e:
            if k not in ("id", "region", "from", "status", "source"):
                rep.error(w, f"unknown field `{k}`")
        if not isinstance(e.get("id"), str) or not e.get("id"):
            rep.error(w, "`id` must be a non-empty string")
        elif e["id"] in ids:
            rep.error(w, f"id `{e['id']}` is listed twice")
        else:
            ids.add(e["id"])
        region = e.get("region")
        if not isinstance(region, str) or not region:
            rep.error(w, "`region` must be a pool region id or `*`")
        elif region in regions:
            rep.error(w, f"region `{region}` is listed twice")
        else:
            regions.add(region)
        if not is_int(e.get("from")) or not 1800 <= e["from"] <= 2100:
            rep.error(w, "`from` must be a year")
        if e.get("status") not in ("sourced", "placeholder"):
            rep.error(w, "`status` must be `sourced` or `placeholder`")
        if not isinstance(e.get("source"), str) or not e.get("source").strip():
            rep.error(w, "`source` must say where the date comes from")
    if "*" not in regions:
        rep.error(where, "needs an entry for region `*` (every other region)")


# TAC66-09: the names of match.ecs.body.Shape.Duty a role may play (a test keeps them equal)
ROLE_DUTIES = {"HOLD", "STAY", "PUSH", "OVERLAP", "LINK", "WIDE", "LEAD", "SWEEP", "MARK", "SCREEN"}


def check_tactics_roles(data, where: str, rep: Report, root: Path | None = None):
    """TAC66-09 (D84 Q-2): tactics/roles.json, the dated roles per place kind. Each role: a unique kebab-case `id`,
    non-empty `places` (place ids of era/positions.json), `labelKey`/`doesKey`/`whyKey` text keys `tac_...` in the
    language bundles, an optional `duty` (a Shape.Duty name; absent = the shape's own), optional numeric `knobs`, an optional `instant` {attack, defence} (TAC66-10), a
    source {tag H|M|L, ref}, and an optional era gate as the steps of options.json (`fromSeason`/`untilSeason`,
    `countryFrom`, `eraFrom`/`eraUntil` naming an era event whose season the bound must equal). Same reading as
    RoleCatalogue.java."""
    if not isinstance(data, dict):
        rep.error(where, "expected an object")
        return
    for k in data:
        if k not in ("version", "confidence", "notes", "roles", "discOffset", "namedMarker"):
            rep.error(where, f"unknown field `{k}`")
    if "namedMarker" in data:  # TAC66-29: the instant result's factors for a named man-marker (dated, placeholder)
        nm = data["namedMarker"]
        if not isinstance(nm, dict):
            rep.error(where, "`namedMarker` must be an object")
        else:
            for k in nm:
                if k not in ("fromSeason", "attack", "defence", "note"):
                    rep.error(where, f"`namedMarker` has unknown field `{k}`")
            for k in ("attack", "defence"):
                v = nm.get(k)
                if isinstance(v, bool) or not isinstance(v, (int, float)) or not 0.9 <= v <= 1.1:
                    rep.error(where, f"`namedMarker.{k}` must be a number in [0.9, 1.1]")
            fs = nm.get("fromSeason")
            if isinstance(fs, bool) or not isinstance(fs, int):
                rep.error(where, "`namedMarker.fromSeason` must be an integer season")
    if "discOffset" in data:  # REV65-11: the tactics board's disc offset bounds (shares of half length / half width)
        off = data["discOffset"]
        if not isinstance(off, dict):
            rep.error(where, "`discOffset` must be an object")
        else:
            for k in off:
                if k not in ("depth", "lateral", "notes"):
                    rep.error(where, f"`discOffset` has unknown field `{k}`")
            for k in ("depth", "lateral"):
                v = off.get(k)
                if isinstance(v, bool) or not isinstance(v, (int, float)) or not 0 < v <= 0.5:
                    rep.error(where, f"`discOffset.{k}` must be a number in (0, 0.5]")
    if data.get("version") != 1:
        rep.error(where, "`version` must be 1")
    if data.get("confidence") not in DATA_CONFIDENCE:
        rep.error(where, f"`confidence` must be one of {sorted(DATA_CONFIDENCE)}")
    roles = data.get("roles")
    if not isinstance(roles, list) or not roles:
        rep.error(where, "`roles` must be a non-empty list")
        return
    bundles = read_bundle_values(root) if root is not None else None
    english = bundles.get("BaseBundle_en_uk") if bundles else None
    era_seasons = tactic_era_seasons(root)
    countries = tactic_country_ids(root)
    place_ids = None
    pf = root / "core" / "era" / "positions.json" if root is not None else None
    if pf is not None and pf.is_file():
        try:
            place_ids = {p.get("id") for st in json.loads(pf.read_text(encoding="utf-8")).get("sets", [])
                         for p in st.get("places", [])}
        except (ValueError, AttributeError):
            place_ids = None
    seen = set()
    for i, r in enumerate(roles):
        w = f"{where}.roles[{i}]"
        if not isinstance(r, dict):
            rep.error(w, "a role must be an object")
            continue
        rid = r.get("id")
        if not isinstance(rid, str) or not re.fullmatch(r"[a-z][a-z0-9-]*", rid):
            rep.error(w, "`id` must be lower-case kebab text")
        elif rid in seen:
            rep.error(w, f"duplicate role `{rid}`")
        else:
            seen.add(rid)
            w = f"{w} `{rid}`"
        for k in r:
            if k not in ("id", "places", "labelKey", "doesKey", "whyKey", "duty", "knobs", "source", "fromSeason",
                         "untilSeason", "countryFrom", "eraFrom", "eraUntil", "note", "instant"):
                rep.error(w, f"unknown field `{k}`")
        ins = r.get("instant")
        if ins is not None:
            # TAC66-10: the instant result's multipliers for one man in the role, near 1 (within options' instantCap)
            if not isinstance(ins, dict) or any(k not in ("attack", "defence") for k in ins) \
                    or not all(is_num(v) and 0.9 <= v <= 1.1 for v in ins.values()):
                rep.error(w, "`instant` must be {attack, defence} numbers within 0.9..1.1")
        pl = r.get("places")
        if not isinstance(pl, list) or not pl or not all(isinstance(x, str) for x in pl):
            rep.error(w, "`places` must be a non-empty list of place ids")
        elif place_ids is not None:
            for x in pl:
                if x not in place_ids:
                    rep.error(w, f"`places` `{x}` is not a place of era/positions.json")
        for k in ("labelKey", "doesKey", "whyKey"):
            v = r.get(k)
            if not isinstance(v, str) or not re.fullmatch(r"tac_[a-z0-9_]+", v):
                rep.error(w, f"`{k}` must be a text key `tac_...`")
            elif english is not None and v not in english:
                rep.error(w, f"`{k}` `{v}` is not in the language bundles")
        if "duty" in r and r["duty"] not in ROLE_DUTIES:
            rep.error(w, f"`duty` must be one of {sorted(ROLE_DUTIES)}")
        kn = r.get("knobs", {})
        if not isinstance(kn, dict) or not all(isinstance(k, str) and is_num(v) for k, v in kn.items()):
            rep.error(w, "`knobs` must map names to numbers")
        s = r.get("source")
        if not isinstance(s, dict) or s.get("tag") not in TACTIC_SOURCE_TAGS \
                or not isinstance(s.get("ref"), str) or not s["ref"].strip():
            rep.error(w, "`source` must be {tag: H|M|L, ref: text}")
        fr, un = r.get("fromSeason"), r.get("untilSeason")
        for k, v in (("fromSeason", fr), ("untilSeason", un)):
            if v is not None and (not is_int(v) or not 1888 <= v <= 2100):
                rep.error(w, f"`{k}` must be a season start year within the data range (1888 on)")
        if is_int(fr) and is_int(un) and fr > un:
            rep.error(w, "`fromSeason` is after `untilSeason`")
        cf = r.get("countryFrom")
        if cf is not None:
            if not isinstance(cf, dict) or not cf:
                rep.error(w, "`countryFrom` must be an object of country id -> season start year")
                cf = {}
            for c, v in cf.items():
                if not isinstance(c, str) or (countries is not None and c not in countries):
                    rep.error(w, f"`countryFrom` `{c}` is not a country id (core countries.json)")
                if not is_int(v) or not 1888 <= v <= 2100:
                    rep.error(w, f"`countryFrom.{c}` must be a season start year within the data range")
        for field, bound, delta, name in (("eraFrom", fr, 0, "fromSeason"), ("eraUntil", un, -1, "untilSeason")):
            ev = r.get(field)
            if ev is None:
                continue
            if bound is None:
                rep.error(w, f"`{field}` needs {name}")
            elif era_seasons is None or ev not in era_seasons:
                rep.error(w, f"`{field}` `{ev}` is not an era event (core era/events.json)")
            elif bound != era_seasons[ev] + delta:
                rep.error(w, f"`{name}` {bound} differs from era event `{ev}` "
                             f"(season {era_seasons[ev]}: expected {era_seasons[ev] + delta})")


def check_board_skins(data, where: str, rep: Report):
    """TB-11 (D90): ui/board_skins.json, the looks of the tactics board. `skins`: unique kebab `id`, `nameKey`, `status`,
    `source` and `note` text, colours `ground`, `line`, `discRim`, `labelPlace`, `labelMan`, `labelRole` (#RRGGBB or
    token:<name>), numbers `groundScale` and `lineAlpha` (0..1), `lineWidth` (> 0), optional `discFill`,
    `discRounded`, `stripes` {count, color, alpha}, TB-R1 `runoff` colour, `netAlpha` 0..1, `chalk` and `frame` flags. `eras`: unique `id`, `from` date, `skin` an id above, a `source`.
    Same reading as TacticBoardSkins.java."""
    if not isinstance(data, dict):
        rep.error(where, "expected an object")
        return
    if data.get("version") != 1:
        rep.error(where, "`version` must be 1")
    if data.get("confidence") not in DATA_CONFIDENCE:
        rep.error(where, f"`confidence` must be one of {sorted(DATA_CONFIDENCE)}")
    colour = re.compile(r"#[0-9A-Fa-f]{6}|token:[a-z][a-z0-9.]*")
    ids = set()
    for i, r in enumerate(data.get("skins") or []):
        w = f"{where}.skins[{i}]"
        if not isinstance(r, dict):
            rep.error(w, "a skin must be an object")
            continue
        rid = r.get("id")
        if not isinstance(rid, str) or not re.fullmatch(r"[a-z][a-z0-9-]*", rid):
            rep.error(w, "`id` must be lower-case kebab text")
        elif rid in ids:
            rep.error(w, f"duplicate skin `{rid}`")
        else:
            ids.add(rid)
        for k in ("nameKey", "status", "source", "note"):
            if not isinstance(r.get(k), str) or not r[k].strip():
                rep.error(w, f"`{k}` must be text")
        for k in ("ground", "line", "discRim", "labelPlace", "labelMan", "labelRole", "discFill"):
            v = r.get(k)
            if v is None and k == "discFill":
                continue
            if not isinstance(v, str) or not colour.fullmatch(v):
                rep.error(w, f"`{k}` must be #RRGGBB or token:<name>")
        for k in ("groundScale", "lineAlpha"):
            v = r.get(k)
            if not isinstance(v, (int, float)) or isinstance(v, bool) or not 0 <= v <= 1:
                rep.error(w, f"`{k}` must be a number 0..1")
        lw = r.get("lineWidth")
        if not isinstance(lw, (int, float)) or isinstance(lw, bool) or lw <= 0:
            rep.error(w, "`lineWidth` must be a number above 0")
        ro = r.get("runoff")
        if ro is not None and not (isinstance(ro, str) and colour.fullmatch(ro)):
            rep.error(w, "`runoff` must be #RRGGBB or token:<name>")
        na = r.get("netAlpha")
        if na is not None and (not isinstance(na, (int, float)) or isinstance(na, bool) or not 0 <= na <= 1):
            rep.error(w, "`netAlpha` must be a number 0..1")
        for k in ("chalk", "frame", "glowAdditive"):
            if k in r and not isinstance(r[k], bool):
                rep.error(w, f"`{k}` must be true or false")
        for k in ("plate", "plateInk"):  # TB-R2: the name plate and its ink
            if k in r and not (isinstance(r[k], str) and colour.fullmatch(r[k])):
                rep.error(w, f"`{k}` must be #RRGGBB or token:<name>")
        sf = r.get("shirtFade")  # TB-R2: how far the club's shirt fades into the ground (chalk tokens)
        if sf is not None and (not isinstance(sf, (int, float)) or isinstance(sf, bool) or not 0 <= sf <= 1):
            rep.error(w, "`shirtFade` must be a number 0..1")
        st = r.get("stripes")
        if st is not None and not (isinstance(st, dict) and isinstance(st.get("count"), int) and st["count"] > 0
                                   and isinstance(st.get("color"), str) and colour.fullmatch(st["color"])
                                   and isinstance(st.get("alpha"), (int, float)) and 0 <= st["alpha"] <= 1):
            rep.error(w, "`stripes` needs count > 0, a colour and an alpha 0..1")
    if "pitch" not in ids:
        rep.error(where, "the `pitch` skin must exist (the fallback)")
    rows = data.get("eras")
    if not isinstance(rows, list) or not rows:
        rep.error(where, "`eras` must be a non-empty list")
        return
    seen = set()
    for i, r in enumerate(rows):
        w = f"{where}.eras[{i}]"
        if not isinstance(r, dict):
            rep.error(w, "a row must be an object")
            continue
        if r.get("id") in seen:
            rep.error(w, f"duplicate row `{r.get('id')}`")
        seen.add(r.get("id"))
        try:
            date.fromisoformat(str(r.get("from")))
        except ValueError:
            rep.error(w, "`from` must be a date YYYY-MM-DD")
        if r.get("skin") not in ids:
            rep.error(w, f"unknown skin `{r.get('skin')}`")
        if not isinstance(r.get("source"), str) or not r["source"].strip():
            rep.error(w, "`source` must be text")


def check_tactics_eras(data, where: str, rep: Report, root: Path | None = None):
    """TAC66-20 (D84/D86): tactics/eras.json, the shape-and-role timeline by country. Each row: a unique kebab `id`,
    `kind` shape|role, `ref` an existing step of the shape setting of options.json or a role id of roles.json
    (same pack), `country` a core country id, `fromSeason` a season start year, a `date` text, a `confidence`, a
    source {tag H|M|L, ref} and a `note`. A `placeholder` row is unsourced; a row of another confidence needs a real
    reference. One row per kind, ref and country. Same reading as TacticTimeline.java."""
    if not isinstance(data, dict):
        rep.error(where, "expected an object")
        return
    for k in data:
        if k not in ("version", "confidence", "notes", "rows"):
            rep.error(where, f"unknown field `{k}`")
    if data.get("version") != 1:
        rep.error(where, "`version` must be 1")
    if data.get("confidence") not in DATA_CONFIDENCE:
        rep.error(where, f"`confidence` must be one of {sorted(DATA_CONFIDENCE)}")
    rows = data.get("rows")
    if not isinstance(rows, list) or not rows:
        rep.error(where, "`rows` must be a non-empty list")
        return
    countries = tactic_country_ids(root)
    refs = {"shape": None, "role": None}
    if root is not None:
        try:
            of = root / "core" / "tactics" / "options.json"
            if of.is_file():
                for st in json.loads(of.read_text(encoding="utf-8")).get("settings", []):
                    if st.get("id") == "shape":
                        refs["shape"] = {x.get("id") for x in st.get("steps", [])}
            rf = root / "core" / "tactics" / "roles.json"
            if rf.is_file():
                refs["role"] = {x.get("id") for x in json.loads(rf.read_text(encoding="utf-8")).get("roles", [])}
        except (ValueError, AttributeError):
            pass
    seen, keys = set(), set()
    for i, r in enumerate(rows):
        w = f"{where}.rows[{i}]"
        if not isinstance(r, dict):
            rep.error(w, "a row must be an object")
            continue
        rid = r.get("id")
        if not isinstance(rid, str) or not re.fullmatch(r"[a-z][a-z0-9-]*", rid):
            rep.error(w, "`id` must be lower-case kebab text")
        elif rid in seen:
            rep.error(w, f"duplicate row `{rid}`")
        else:
            seen.add(rid)
            w = f"{w} `{rid}`"
        for k in r:
            if k not in ("id", "kind", "ref", "country", "fromSeason", "date", "confidence", "source", "note"):
                rep.error(w, f"unknown field `{k}`")
        kind, ref, country = r.get("kind"), r.get("ref"), r.get("country")
        if kind not in ("shape", "role"):
            rep.error(w, "`kind` must be shape or role")
        elif not isinstance(ref, str) or (refs[kind] is not None and ref not in refs[kind]):
            rep.error(w, f"`ref` `{ref}` is not a {kind} of the pack's tactics files")
        if not isinstance(country, str) or (countries is not None and country not in countries):
            rep.error(w, f"`country` `{country}` is not a country id (core countries.json)")
        if (kind, ref, country) in keys:
            rep.error(w, "a second row for the same kind, ref and country")
        keys.add((kind, ref, country))
        fs = r.get("fromSeason")
        if not is_int(fs) or not 1888 <= fs <= 2100:
            rep.error(w, "`fromSeason` must be a season start year within the data range (1888 on)")
        if not isinstance(r.get("date"), str) or not r["date"].strip():
            rep.error(w, "`date` must be text")
        if r.get("confidence") not in DATA_CONFIDENCE:
            rep.error(w, f"`confidence` must be one of {sorted(DATA_CONFIDENCE)}")
        if not isinstance(r.get("note"), str) or not r["note"].strip():
            rep.error(w, "`note` must be text")
        s = r.get("source")
        if not isinstance(s, dict) or s.get("tag") not in TACTIC_SOURCE_TAGS                 or not isinstance(s.get("ref"), str) or not s["ref"].strip():
            rep.error(w, "`source` must be {tag: H|M|L, ref: text}")
        elif r.get("confidence") != "placeholder" and "placeholder" in s["ref"]:
            rep.error(w, "a sourced row cannot cite a placeholder: set `confidence` placeholder")


def check_tactics_measured_why(data, where: str, rep: Report, root: Path | None = None):
    """TAC-WHY (FUT-07 card 27): tactics/measured_why.json, what the repo's measured paired comparisons say about a
    tactic step. Each row: a unique kebab `id`, `setting` + `step` an existing step of options.json (one row per step),
    optional `versus` (a step of the same setting), `engine` (ecs-x.y), `dump` (which dump), `figures` (the told
    figures), optional `gf`/`ga` (goals a match, both or neither), `stars` 1-5 (optional) with a `starsBasis` text,
    `confidence` (a measure is never `placeholder`; an unmeasured step has no row) and a source {tag H|M|L, ref}.
    With gf/ga the stars must follow net = gf - ga: inside +-0.10 3, up to 0.25 4/2, beyond 5/1."""
    if not isinstance(data, dict):
        rep.error(where, "expected an object")
        return
    for k in data:
        if k not in ("version", "confidence", "notes", "rows"):
            rep.error(where, f"unknown field `{k}`")
    if data.get("version") != 1:
        rep.error(where, "`version` must be 1")
    rows = data.get("rows")
    if not isinstance(rows, list) or not rows:
        rep.error(where, "`rows` must be a non-empty list")
        return
    steps = None
    if root is not None:
        of = root / "core" / "tactics" / "options.json"
        if of.is_file():
            try:
                steps = {(st["id"], x["id"]) for st in json.loads(of.read_text(encoding="utf-8")).get("settings", [])
                         for x in st.get("steps", [])}
            except (ValueError, KeyError, AttributeError):
                steps = None
    seen, keys = set(), set()
    for i, r in enumerate(rows):
        w = f"{where}.rows[{i}]"
        if not isinstance(r, dict):
            rep.error(w, "a row must be an object")
            continue
        rid = r.get("id")
        if not isinstance(rid, str) or not re.fullmatch(r"[a-z][a-z0-9-]*", rid):
            rep.error(w, "`id` must be lower-case kebab text")
        elif rid in seen:
            rep.error(w, f"duplicate row `{rid}`")
        else:
            seen.add(rid)
            w = f"{w} `{rid}`"
        for k in r:
            if k not in ("id", "setting", "step", "versus", "engine", "dump", "gf", "ga", "figures", "stars",
                         "starsBasis", "confidence", "source"):
                rep.error(w, f"unknown field `{k}`")
        st, step = r.get("setting"), r.get("step")
        if steps is not None and (st, step) not in steps:
            rep.error(w, f"`{st}` / `{step}` is not a step of options.json")
        if (st, step) in keys:
            rep.error(w, "a second row for the same step")
        keys.add((st, step))
        v = r.get("versus")
        if v is not None and steps is not None and (st, v) not in steps:
            rep.error(w, f"`versus` `{v}` is not a step of `{st}`")
        for k in ("engine", "dump", "figures", "starsBasis"):
            if not isinstance(r.get(k), str) or not r[k].strip():
                rep.error(w, f"`{k}` must be text")
        if isinstance(r.get("engine"), str) and not re.fullmatch(r"ecs-\d+\.\d+", r["engine"]):
            rep.error(w, "`engine` must look like ecs-0.83")
        gf, ga, stars = r.get("gf"), r.get("ga"), r.get("stars")
        if (gf is None) != (ga is None):
            rep.error(w, "`gf` and `ga` come together")
        elif gf is not None and not all(isinstance(x, (int, float)) and not isinstance(x, bool) for x in (gf, ga)):
            rep.error(w, "`gf`/`ga` must be numbers")
        if stars is not None and (not is_int(stars) or not 1 <= stars <= 5):
            rep.error(w, "`stars` must be 1 to 5")
        elif stars is not None and gf is not None and isinstance(gf, (int, float)) and isinstance(ga, (int, float)):
            net = round(gf - ga, 6)
            want = 3 if abs(net) < 0.10 else (4 if net > 0 else 2) if abs(net) < 0.25 else (5 if net > 0 else 1)
            if stars != want:
                rep.error(w, f"`stars` {stars} does not follow net {net:+.2f} (expected {want})")
        if r.get("confidence") not in DATA_CONFIDENCE or r.get("confidence") == "placeholder":
            rep.error(w, "a measured row needs a `confidence` other than placeholder (an unmeasured step has no row)")
        s = r.get("source")
        if not isinstance(s, dict) or s.get("tag") not in TACTIC_SOURCE_TAGS or not isinstance(s.get("ref"), str) \
                or not s["ref"].strip():
            rep.error(w, "`source` must be {tag: H|M|L, ref: text}")


def check_tactics_presets(data, where: str, rep: Report, options, root: Path | None = None):
    """TAC-09 (Tactics Core section 10): tactics/presets.json, the sourced period presets. Each preset has a unique id,
    a name and a description text key, a shape step of the catalogue's `shape` setting, steps naming real
    `setting: step` pairs of tactics/options.json of the same pack (not the shape), notes naming real place notes for
    a position they allow, and at least one source {tag: H|M|L, ref}. Same rules as TacticPresets.java/TacticFiles."""
    if not isinstance(data, dict):
        rep.error(where, "expected an object")
        return
    for k in data:
        if k not in ("version", "confidence", "notes", "presets"):
            rep.error(where, f"unknown field `{k}`")
    if data.get("version") != 1:
        rep.error(where, "`version` must be 1")
    if data.get("confidence") not in DATA_CONFIDENCE:
        rep.error(where, f"`confidence` must be one of {sorted(DATA_CONFIDENCE)}")
    if not isinstance(options, dict):
        rep.error(where, "needs tactics/options.json in the same pack")
        return
    settings = {s.get("id"): {p.get("id") for p in s.get("steps") or [] if isinstance(p, dict)}
                for s in options.get("settings") or [] if isinstance(s, dict)}
    notes = {n.get("id"): set(n.get("positions") or []) for n in options.get("placeNotes") or []
             if isinstance(n, dict)}
    bundles = read_bundle_values(root) if root is not None else None
    english = bundles.get("BaseBundle_en_uk") if bundles else None
    presets = data.get("presets")
    if not isinstance(presets, list) or not presets:
        rep.error(where, "`presets` must be a non-empty list")
        return
    seen = set()
    for i, p in enumerate(presets):
        w = f"{where}.presets[{i}]"
        if not isinstance(p, dict) or not isinstance(p.get("id"), str) or not ID_RE.match(p["id"]):
            rep.error(w, "a preset needs an `id` (lower-case slug)")
            continue
        w = f"{w} `{p['id']}`"
        for k in p:
            if k not in ("id", "nameKey", "descKey", "shape", "steps", "notes", "sources"):
                rep.error(w, f"unknown field `{k}`")
        if p["id"] in seen:
            rep.error(w, "duplicate preset")
        seen.add(p["id"])
        for k in ("nameKey", "descKey"):
            v = p.get(k)
            if not isinstance(v, str) or not re.fullmatch(r"tac_[a-z0-9_]+", v):
                rep.error(w, f"`{k}` must be a text key `tac_...`")
            elif english is not None and v not in english:
                rep.error(w, f"`{k}` `{v}` is not in the language bundles")
        if p.get("shape") not in settings.get("shape", set()):
            rep.error(w, f"`shape` `{p.get('shape')}` is not a step of the `shape` setting")
        steps = p.get("steps", {})
        if not isinstance(steps, dict):
            rep.error(w, "`steps` must be an object {setting: step}")
            steps = {}
        for sid, step in steps.items():
            if sid == "shape":
                rep.error(w, "the shape goes in `shape`, not in `steps`")
            elif sid not in settings:
                rep.error(w, f"unknown setting `{sid}`")
            elif step not in settings[sid]:
                rep.error(w, f"`{sid}`: unknown step `{step}`")
        pn = p.get("notes", {})
        if not isinstance(pn, dict):
            rep.error(w, "`notes` must be an object {POSITION: note}")
            pn = {}
        for pos, note in pn.items():
            if note not in notes:
                rep.error(w, f"unknown place note `{note}`")
            elif pos not in notes[note]:
                rep.error(w, f"place note `{note}` is not for `{pos}`")
        src = p.get("sources")
        if not isinstance(src, list) or not src:
            rep.error(w, "`sources` must list at least one {tag, ref}")
            src = []
        for j, x in enumerate(src):
            if not isinstance(x, dict) or x.get("tag") not in TACTIC_SOURCE_TAGS \
                    or not isinstance(x.get("ref"), str) or not x["ref"].strip():
                rep.error(f"{w}.sources[{j}]", "a source is {tag: H|M|L, ref: text}")


def check_engine_brains(data, where: str, rep: Report):
    """B-06H (docs/design/MATCH_AI_HYBRID.md 3.1, 4): engine/brains.json, the phase parameter sets and the brain
    profiles of the match AI: known phases, knobs, roles, plans and utility keys, numbers in range, and every slot line
    with exactly one profile for each club style. Same rules as BrainProfiles.java."""
    if not isinstance(data, dict):
        rep.error(where, "expected an object")
        return

    def num(v, lo, hi, w, what):
        if not is_num(v) or not lo <= v <= hi:
            rep.error(w, f"`{what}` must be a number {lo}..{hi}")

    if data.get("version") != 1:
        rep.error(where, "`version` must be 1")
    for k in data:
        if k not in ("version", "phases", "profiles", "marking", "markingThirdBack", "markingModern",
                     "markingSweeper", "overlap", "interchange", "confidence", "sources", "notes"):
            rep.error(where, f"unknown field `{k}`")
    # TAC66-25: the overlapping full back's pattern (dated strength rows plus metres and a pass gain)
    # TAC66-26: fluid interchange, same form (dated strength rows plus metres, seconds and costs)
    dated_blocks = {
        "overlap": {"aheadM": (0, 30), "outsideM": (0, 20), "wideM": (0, 30), "passGain": (0, 3),
                    "coverDropM": (-10, 20)},
        "interchange": {"leaveM": (0.1, 40), "zoneM": (0, 40), "returnM": (0.1, 40), "swapS": (0, 120),
                        "drainGain": (0, 1), "cohesionCost": (0, 3)},
    }
    for block, ov_knobs in dated_blocks.items():
        ov = data.get(block)
        if ov is None:
            continue
        w = f"{where} {block}"
        if not isinstance(ov, dict):
            rep.error(w, "expected an object")
        else:
            for k in ov:
                if k in ov_knobs:
                    num(ov[k], *ov_knobs[k], w, k)
                elif k == "rows":
                    rows = ov[k] if isinstance(ov[k], list) else []
                    if not isinstance(ov[k], list):
                        rep.error(w, "`rows` must be a list of {from, strength}")
                    last = None
                    for j, row in enumerate(rows):
                        if not isinstance(row, dict) or set(row) != {"from", "strength"}:
                            rep.error(f"{w}.rows[{j}]", "a row is {from: season year, strength}")
                            continue
                        if not isinstance(row["from"], int) or (last is not None and row["from"] <= last):
                            rep.error(f"{w}.rows[{j}]", "`from` must be a year, ascending")
                        else:
                            last = row["from"]
                        num(row["strength"], 0, 1, f"{w}.rows[{j}]", "strength")
                elif k not in ("confidence", "sources", "notes"):
                    rep.error(w, f"unknown field `{k}`")
    # ERA-25: markingThirdBack has the same form as marking (the duties of a side playing a third back)
    # TAC65-05: markingModern, same form; TAC65-06: markingSweeper, same form plus the libero/stopper knobs
    sweeper_knobs = {"sweeperBehindM": (0, 30), "sweeperBallPull": (0, 1), "sweeperGoalSideM": (0, 20),
                     "stopperRadiusGain": (0.5, 4), "stopperWeight": (0, 1), "blockDropM": (0, 20),
                     "stopperGoalSideM": (0, 10), "stopperLeadShare": (0, 2),
                     # TAC66-23: the libero's claim behind the line and his carry into midfield
                     "sweeperClaimS": (0, 2), "sweeperClaimLeadS": (0, 3), "sweeperCarryUtility": (0, 3),
                     "sweeperCarryToM": (-30, 40)}
    for block in ("marking", "markingThirdBack", "markingModern", "markingSweeper"):
        marking = data.get(block)
        if marking is not None:
            w = f"{where} {block}"
            if not isinstance(marking, dict):
                rep.error(w, "expected an object")
            else:
                extra = sweeper_knobs if block == "markingSweeper" else {}
                for k in marking:
                    if k in extra:
                        num(marking[k], *extra[k], w, k)
                    elif k == "manMarking" and block == "markingSweeper":
                        # TAC66-24: dated man-marking strength rows {from, strength}
                        rows = marking[k]
                        last = None
                        if not isinstance(rows, list):
                            rep.error(w, "`manMarking` must be a list of {from, strength}")
                            rows = []
                        for j, row in enumerate(rows):
                            if not isinstance(row, dict) or set(row) != {"from", "strength"}:
                                rep.error(f"{w}.manMarking[{j}]", "a row is {from: season year, strength}")
                                continue
                            if not isinstance(row["from"], int) or (last is not None and row["from"] <= last):
                                rep.error(f"{w}.manMarking[{j}]", "`from` must be a year, ascending")
                            else:
                                last = row["from"]
                            num(row["strength"], 0, 1, f"{w}.manMarking[{j}]", "strength")
                    elif k == "sweeperCarry" and block == "markingSweeper":
                        rows = marking[k]
                        last = None
                        if not isinstance(rows, list):
                            rep.error(w, "`sweeperCarry` must be a list of {from, freeM}")
                            rows = []
                        for j, row in enumerate(rows):
                            if not isinstance(row, dict) or set(row) != {"from", "freeM"}:
                                rep.error(f"{w}.sweeperCarry[{j}]", "a row is {from: season year, freeM}")
                                continue
                            if not isinstance(row["from"], int) or (last is not None and row["from"] <= last):
                                rep.error(f"{w}.sweeperCarry[{j}]", "`from` must be a year, ascending")
                            else:
                                last = row["from"]
                            num(row["freeM"], 0, 40, f"{w}.sweeperCarry[{j}]", "freeM")
                    elif k not in ("lateralShare", "duties", "confidence", "sources", "notes"):
                        rep.error(w, f"unknown field `{k}`")
                if "lateralShare" in marking:
                    num(marking["lateralShare"], 0.01, 2, w, "lateralShare")
                duties = marking.get("duties", {})
                if not isinstance(duties, dict):
                    rep.error(w, "`duties` must map positions to lists of opposing positions")
                else:
                    for pos, takes in duties.items():
                        if pos not in BRAIN_POSITIONS:
                            rep.error(w, f"unknown position `{pos}` (one of {BRAIN_POSITIONS})")
                        if not isinstance(takes, list) or not all(t in BRAIN_POSITIONS for t in takes):
                            rep.error(w, f"duties.{pos} must be a list of {BRAIN_POSITIONS}")
                if "confidence" in marking and marking["confidence"] not in DATA_CONFIDENCE:
                    rep.error(w, f"`confidence` must be one of {sorted(DATA_CONFIDENCE)}")
    phases = data.get("phases", {})
    if not isinstance(phases, dict):
        rep.error(where, "`phases` must map team phases to knob sets")
        phases = {}
    for ph, knobs in phases.items():
        w = f"{where} phases.{ph}"
        if ph not in BRAIN_PHASES:
            rep.error(w, f"unknown phase (one of {BRAIN_PHASES})")
        if not isinstance(knobs, dict):
            rep.error(w, "expected an object of knobs")
            continue
        for k, v in knobs.items():
            if k not in BRAIN_KNOBS:
                rep.error(w, f"unknown knob `{k}`")
            else:
                num(v, *BRAIN_KNOBS[k], w, k)
    profiles = data.get("profiles", {})
    if not isinstance(profiles, dict):
        rep.error(where, "`profiles` must map profile ids to profiles")
        return
    served = {}
    for pid, p in profiles.items():
        w = f"{where} profiles.{pid}"
        if not isinstance(p, dict):
            rep.error(w, "expected an object")
            continue
        for k in p:
            if k not in ("lines", "style", "hold", "hysteresis", "stick", "dribbleHoldS", "utility", "plans", "duty",
                         "confidence", "sources", "notes"):
                rep.error(w, f"unknown field `{k}`")
        lines = p.get("lines")
        if not isinstance(lines, list) or not lines or not all(x in BRAIN_LINES for x in lines):
            rep.error(w, f"`lines` must be a non-empty list of {BRAIN_LINES}")
            lines = []
        style = p.get("style", "any")
        # TAC-03: a profile may serve a passing game of tactics/options.json (a step id such as `longRushes`); a side
        # playing it falls back to its club style's profile on a line with none of its own
        if style != "any" and style not in BRAIN_STYLES and not (isinstance(style, str) and style.isalnum()):
            rep.error(w, f"`style` must be one of {BRAIN_STYLES}, `any` or a passing step id")
        for line in lines:
            for s in (BRAIN_STYLES if style == "any" else [style]):
                if (line, s) in served:
                    rep.error(w, f"a second profile for {line} {s} (also `{served[(line, s)]}`)")
                served[(line, s)] = pid
        for block, keys, lo, hi in (("hold", BRAIN_ROLES, 0, 10), ("hysteresis", BRAIN_HYSTERESIS, 0, 10),
                                    ("utility", BRAIN_UTILITY, 0, 3), ("duty", {"trackBack"}, 0, 1)):
            b = p.get(block, {})
            if not isinstance(b, dict):
                rep.error(w, f"`{block}` must be an object")
                continue
            for k, v in b.items():
                if k not in keys:
                    rep.error(w, f"{block}: unknown key `{k}`")
                else:
                    num(v, lo, hi, w, f"{block}.{k}")
        if "stick" in p:
            num(p["stick"], 0, 1, w, "stick")
        if "dribbleHoldS" in p:
            num(p["dribbleHoldS"], 0, 3, w, "dribbleHoldS")
        plans = p.get("plans", [])
        if not isinstance(plans, list):
            rep.error(w, "`plans` must be a list")
        else:
            for x in plans:
                if x not in BRAIN_PLANS:
                    rep.error(w, f"unknown plan `{x}`")
        if p.get("confidence") not in DATA_CONFIDENCE:
            rep.error(w, "`confidence` missing or unknown")
        check_sourced(p, w, rep)
    if profiles:
        for line in BRAIN_LINES:
            for s in BRAIN_STYLES:
                if (line, s) not in served:
                    rep.error(where, f"no profile for {line} {s}")


# B-06H stage 2 behaviour trees: same lists as BtLeaves.java / BtCompiler.java
TREE_CONDITIONS = {"restartReady": None, "rules.penalties": None, "rules.keeperHandsOwnHalf": None,
                   "rules.keeperChargeProtected": None, "rules.directFreeKick": None, "mateFree": "position",
                   "zone": ["near", "mid", "own"], "goalDirect": None, "isKeeper": None, "opponentClose": None,
                   "spaceAhead": None, "holdDue": None, "bouncesBelow": ["0", "1", "2", "3", "4"]}
TREE_ACTIONS = {"take": ["kickOff", "throwIn"], "goToBall": None,
                "kick": ["goalKick", "shot", "clear", "cross", "pass", "penalty"], "cornerTo": "position",
                "crossTo": "position", "holdPosition": None, "keeperStand": None, "penaltyStand": None,
                "release": None, "releaseNow": None, "bounce": None, "holdShape": None,
                "passTo": "position", "throwTo": "position",  # TAC66-12
                "attackRun": None, "markMan": None}  # TAC66-27
# TAC66-12: the set-piece routines a restart side's tree may play (`when.routine`; BtLeaves.java *_ROUTINES)
TREE_ROUTINES = {"CORNER_KICK": ["nearPost", "farPost", "short", "edge"], "FREE_KICK": ["shoot", "cross", "workIt"],
                 "THROW_IN": ["long"]}
# TAC66-27: the set-ups a defending side's tree may play (`when.routine` on `against`; BtLeaves.CORNER_DEFENCES)
TREE_DEFENCES = {"CORNER_KICK": ["zonal", "man"]}
TREE_RATINGS = {"kicking", "technique", "heading", "handling", "dribbling", "tackling", "concentration", "jumping",
                "courage", "determination", "leadership", "perception", "positioning", "teamwork", "longShots",
                "trickShots", "oneTwos", "freeKicks", "cornerKicks", "penaltyKicks", "throwIns", "marking",
                "areaControl", "punching", "rushingOut", "areaPositioning"}
TREE_RESTARTS = {"KICK_OFF", "THROW_IN", "GOAL_KICK", "CORNER_KICK", "FREE_KICK", "PENALTY_KICK"}


def check_engine_tree(data, where: str, rep: Report, file_id: str, slots: dict):
    """B-06H stage 2 (docs/design/MATCH_AI_HYBRID.md 5): one engine/trees/<id>.json behaviour tree: id = file name,
    `when` (a restart type and side, or the keeper holding), taker (rating, slot lines, radius), named positions and
    their `best:<rating>` assignment, and the node trees: known node kinds, leaves, arguments and positions,
    conditions vs actions, numbers in range. At most one tree per moment. Same rules as BtCompiler.java."""
    if not isinstance(data, dict):
        rep.error(where, "expected an object")
        return
    for k in data:
        if k not in ("id", "when", "taker", "positions", "assign", "runs", "taker_tree", "others_tree", "confidence",
                     "sources", "notes"):
            rep.error(where, f"unknown field `{k}`")
    if data.get("id") != file_id:
        rep.error(where, f"`id` must be the file name `{file_id}`")
    if data.get("confidence") not in DATA_CONFIDENCE:
        rep.error(where, "`confidence` missing or unknown")
    check_sourced(data, where, rep)
    when = data.get("when")
    keeper = False
    side = None
    if not isinstance(when, dict):
        rep.error(where, "`when` must be an object")
        when = {}
    if "keeper" in when:
        keeper = True
        if when.get("keeper") != "holding":
            rep.error(where, "`when.keeper` must be `holding`")
        moment = "keeper"
    else:
        if when.get("restart") not in TREE_RESTARTS:
            rep.error(where, f"`when.restart` must be one of {sorted(TREE_RESTARTS)}")
        side = when.get("side")
        if side not in ("for", "against"):
            rep.error(where, "`when.side` must be `for` or `against`")
        moment = (when.get("restart"), side)
        routine = when.get("routine")
        if routine is not None:
            allowed = (TREE_ROUTINES if side == "for" else TREE_DEFENCES).get(when.get("restart"), [])
            if routine not in allowed:
                rep.error(where, f"`when.routine` `{routine}` must be one of {allowed} on this side")
            moment = (when.get("restart"), side, routine)
    for k in when:
        if k not in ("keeper", "restart", "side", "routine"):
            rep.error(where, f"unknown field `when.{k}`")
    if moment in slots:
        rep.error(where, f"runs at the same moment as `{slots[moment]}`")
    slots[moment] = file_id

    def num(v, lo, hi, what):
        if not is_num(v) or not lo <= v <= hi:
            rep.error(where, f"`{what}` must be a number {lo}..{hi}")

    taker = data.get("taker")
    if taker is not None:
        if keeper or side != "for":
            rep.error(where, "only a restart side's tree names a taker")
        if not isinstance(taker, dict):
            rep.error(where, "`taker` must be an object")
        else:
            if taker.get("rating") not in TREE_RATINGS:
                rep.error(where, f"taker.rating: unknown rating `{taker.get('rating')}`")
            pool = taker.get("pool")
            if not isinstance(pool, list) or not pool or not all(x in BRAIN_LINES for x in pool):
                rep.error(where, f"`taker.pool` must list slot lines of {BRAIN_LINES}")
            num(taker.get("nearM"), 1, 200, "taker.nearM")
    positions = data.get("positions", {})
    if not isinstance(positions, dict):
        rep.error(where, "`positions` must map names to [out, across]")
        positions = {}
    for name, xy in positions.items():
        if not isinstance(xy, list) or len(xy) != 2:
            rep.error(where, f"position `{name}` must be [out, across]")
            continue
        num(xy[0], 0, 60, f"positions.{name}[0]")
        num(xy[1], -45, 45, f"positions.{name}[1]")
    assign = data.get("assign", {})
    if not isinstance(assign, dict):
        rep.error(where, "`assign` must be an object")
        assign = {}
    for name in positions:
        a = assign.get(name)
        if not isinstance(a, str) or not a.startswith("best:"):
            rep.error(where, f"position `{name}` needs `assign` \"best:<rating>\"")
        elif a[5:] not in TREE_RATINGS:
            rep.error(where, f"assign.{name}: unknown rating `{a[5:]}`")
    for name in assign:
        if name not in positions:
            rep.error(where, f"assign names unknown position `{name}`")
    runs = data.get("runs", {})  # TAC66-27: where a named position's planned run starts
    if not isinstance(runs, dict):
        rep.error(where, "`runs` must map position names to [out, across]")
        runs = {}
    for name, xy in runs.items():
        if name not in positions:
            rep.error(where, f"runs names unknown position `{name}`")
        if not isinstance(xy, list) or len(xy) != 2:
            rep.error(where, f"run `{name}` must be [out, across]")
            continue
        num(xy[0], 0, 60, f"runs.{name}[0]")
        num(xy[1], -45, 45, f"runs.{name}[1]")

    def leaf(text, cond: bool, w: str):
        if not isinstance(text, str):
            rep.error(w, "a leaf name is a string")
            return
        name, _, arg = text.partition(":")
        table = TREE_CONDITIONS if name in TREE_CONDITIONS else TREE_ACTIONS if name in TREE_ACTIONS else None
        if table is None:
            rep.error(w, f"unknown leaf `{name}`")
            return
        if (table is TREE_CONDITIONS) != cond:
            rep.error(w, f"`{text}` is {'an action' if cond else 'a condition'}, not "
                         f"{'a condition' if cond else 'an action'}")
        kind = table[name]
        if kind is None:
            if arg:
                rep.error(w, f"leaf `{name}` takes no argument")
        elif not arg:
            rep.error(w, f"leaf `{name}` needs an argument")
        elif kind == "position":
            if arg not in positions:
                rep.error(w, f"unknown position `{arg}` for `{name}`")
        elif arg not in kind:
            rep.error(w, f"unknown argument `{arg}` for `{name}`")

    def node(v, w: str):
        if not isinstance(v, dict) or len(v) != 1:
            rep.error(w, "a node is an object with one key (seq, sel, not, cond, act, wait, chance)")
            return
        (k, body), = v.items()
        if k in ("seq", "sel"):
            if not isinstance(body, list) or not body:
                rep.error(w, f"`{k}` needs a non-empty list")
                return
            for n, c in enumerate(body):
                node(c, f"{w}.{k}[{n}]")
        elif k == "not":
            node(body, f"{w}.not")
        elif k in ("cond", "act"):
            leaf(body, k == "cond", w)
        elif k == "wait":
            if not isinstance(body, dict):
                rep.error(w, "`wait` needs `s` or `until` + `maxS`")
            elif "s" in body:
                num(body["s"], 0, 60, "wait.s")
            elif "until" in body:
                leaf(body["until"], True, w)
                num(body.get("maxS"), 0, 60, "wait.maxS")
            else:
                rep.error(w, "`wait` needs `s` or `until` + `maxS`")
        elif k == "chance":
            num(body.get("p") if isinstance(body, dict) else None, 0, 1, "chance.p")
        else:
            rep.error(w, f"unknown node kind `{k}`")

    if "taker_tree" not in data and "others_tree" not in data:
        rep.error(where, "a tree needs `taker_tree` or `others_tree`")
    if keeper and "others_tree" in data:
        rep.error(where, "the keeper's tree has only `taker_tree` (the man holding the ball)")
    for root in ("taker_tree", "others_tree"):
        if root in data:
            node(data[root], f"{where} {root}")


def load_json(path: Path, rep: Report, where: str):
    try:
        return json.loads(path.read_text(encoding="utf-8"))
    except FileNotFoundError:
        rep.error(where, "file listed but missing")
    except (UnicodeDecodeError, json.JSONDecodeError) as e:
        rep.error(where, f"not valid UTF-8 JSON: {e}")
    return None


SAME_MAN_FILE = "people/same_man_links.json"


def check_same_man(files, ids, aliases, squads_by_season, rep) -> None:
    """SAME-MAN-B (D108), the rules GameData.applySameMan follows: a link is a printed tie or two reads of different
    sources (never inferred); a link with a dropped id loaded needs its kept id loaded, and no two of its ids may stand
    in one club's squad of one season (they would be two men). Links outside the loaded packs are ignored."""
    for data, where in files:
        links = data.get("links") if isinstance(data, dict) else None
        if not isinstance(links, list):
            rep.error(where, "expected an object with a `links` list")
            continue
        seen = set()
        for i, l in enumerate(links):
            w = f"{where}.links[{i}]"
            lid = l.get("id") if isinstance(l, dict) else None
            if not isinstance(lid, str) or lid in seen:
                rep.error(w, "a link needs an id" if not isinstance(lid, str) else f"duplicate link `{lid}`")
                continue
            seen.add(lid)
            people = l.get("people")
            if (not isinstance(people, list) or len(people) < 2 or not all(isinstance(p, str) for p in people)
                    or len({p.lower() for p in people}) != len(people)):
                rep.error(w, f"link `{lid}` needs two or more distinct person ids")
                continue
            ev = l.get("evidence")
            if (not isinstance(ev, list) or not ev
                    or any(not isinstance(e, dict) or not e.get("source") or not isinstance(e.get("printsTie"), bool)
                           for e in ev)):
                rep.error(w, f"link `{lid}`: each evidence read needs source and printsTie")
                continue
            basis = l.get("basis")
            ok = (any(e["printsTie"] for e in ev) if basis == "printed-tie"
                  else basis == "two-reads" and len({e["source"] for e in ev}) >= 2)
            if not ok:
                rep.error(w, f"link `{lid}`: needs a printed tie or two reads of different sources (never inferred)")
                continue
            kept = resolve("person", people[0], aliases, ids)
            dropped = {c for c in (resolve("person", p, aliases, ids) for p in people[1:]) if c and c != kept}
            if not dropped:
                continue
            if kept is None:
                rep.error(w, f"link `{lid}`: kept person `{people[0]}` is in no loaded pack")
                continue
            man = dropped | {kept}
            for sid, squads in squads_by_season.items():
                for sq in squads:
                    if not isinstance(sq, dict):
                        continue
                    here = {resolve("person", p, aliases, ids) for p in sq.get("players") or [] if isinstance(p, str)}
                    clash = here & man
                    if len(clash) > 1:
                        rep.error(w, f"link `{lid}`: two of its ids stand in one squad ({sq.get('club')} {sid}: "
                                     f"{sorted(clash)}), so they are two men")


class Scan:
    """Everything read from the packs: records with ids in load order, aliases, registries."""

    def __init__(self, root: Path):
        self.root = root
        self.rep = Report()
        self.ids: dict[str, dict[str, str]] = {k: {} for k in KINDS}   # kind -> lower id -> where
        self.aliases: dict[str, dict[str, str]] = {k: {} for k in KINDS}
        self.records: list[tuple[str, str, str, str]] = []  # (pack, kind, lower id, where) in load order
        self.registries: dict[str, tuple[dict, str]] = {}  # pack -> (ids.json content, where)
        self.packs: list[str] = []
        self.pack_dirs: dict[str, Path] = {}  # pack -> its folder (core: root / pack; MOD-01b: the mod folder)
        self.mod_packs: list[str] = []        # MOD-01b: the packs read from --mod folders, in load order
        self.squads_by_season: dict[str, list] = {}
        self.texts: dict[str, dict[str, set]] = {}   # language -> kind -> keys (text/<lang>/history.json)
        self.clubs: list[dict] = []


def mod_folders(paths) -> list[Path]:
    """MOD-01b: the mod pack folders of `paths`: a folder holding pack.json, else its sub-folders that hold one, in
    folder-name order (the game's load order)."""
    out: list[Path] = []
    for p in paths or ():
        p = Path(p)
        if (p / "pack.json").is_file():
            out.append(p)
        elif p.is_dir():
            out.extend(d for d in sorted(p.iterdir(), key=lambda d: d.name) if d.is_dir() and (d / "pack.json").is_file())
    return out


def scan(root: Path = DEFAULT_ROOT, mods=()) -> Scan:
    """Reads and checks every pack (records, references, aliases); the registry is checked by `validate`.
    `mods` (MOD-01b): mod pack folders read after the root's packs (see `mod_folders`)."""
    s = Scan(root)
    rep, ids, aliases = s.rep, s.ids, s.aliases
    refs: list[tuple[str, str, str]] = []
    seasons: dict[str, dict] = {}
    squads_by_season = s.squads_by_season
    results: list[tuple[list, str, str]] = []  # (records, where, season): checked once every season.json is read
    era_baselines: list[tuple[object, str]] = []
    tree_slots: dict = {}
    era_events: list[tuple[object, str]] = []
    era_bodies: list[tuple[object, str]] = []
    authority_ids: set = set()
    authority_rows: list = []
    nat_bodies: list = []  # NAT-02: windows and posts rows (a `body` each), competitions, editions
    nat_comps: list = []
    nat_editions: list = []
    country_files: list[tuple[list, str]] = []
    pyramid_files: list[tuple[list, str]] = []
    era_atmo: list[tuple[object, str]] = []
    era_lamps: list[tuple[object, str]] = []
    era_scoring: list[tuple[object, str]] = []
    era_positions: list[tuple[object, str]] = []
    same_man: list[tuple[object, str]] = []  # SAME-MAN-B (D108): people/same_man_links.json of every pack
    era_exh: list[tuple[object, str]] = []
    era_occ: list[tuple[object, str]] = []
    continental: list[tuple[dict, str]] = []  # CONT-01: (competition, where), checked against era bodies after

    index = root / "index.txt"
    if not index.exists():
        rep.error("index.txt", "missing (lists the packs to load)")
        return s
    packs = [l.strip() for l in index.read_text(encoding="utf-8").splitlines() if l.strip() and not l.startswith("#")]
    s.packs = packs
    on_disk = sorted(p.name for p in root.iterdir() if p.is_dir())
    for p in on_disk:
        if p not in packs:
            rep.error("index.txt", f"pack folder `{p}` is not listed")

    manifests: list[tuple[str, dict]] = []
    pack = None

    def register(kind, rec, where):
        rid = rec.get("id")
        if not isinstance(rid, str):
            return
        low = rid.lower()
        if low in ids[kind]:
            rep.error(where, f"duplicate {kind} id `{rid}` (also {ids[kind][low]})")
        else:
            ids[kind][low] = where
            s.records.append((pack, kind, low, where))

    # MOD-01b: the mod pack folders after the root's packs, in folder-name order (as GameData reads <game>/mods/data)
    to_read = [(p, root / p) for p in packs]
    for d in mod_folders(mods):
        name = d.name
        if not ID_RE.match(name):
            rep.error(f"{name}/pack.json", f"mod pack skipped: the folder name `{name}` is not a pack id "
                                           "(lower-case slug, `author.slug` for a mod)")
            continue
        if any(name.lower() == p.lower() for p, _d in to_read):
            rep.error(f"{name}/pack.json", f"mod pack skipped: a pack `{name}` is already loaded")
            continue
        to_read.append((name, d))
        s.mod_packs.append(name)
    s.packs = [p for p, _d in to_read]
    s.pack_dirs = dict(to_read)

    for pack, pdir in to_read:
        manifest = load_json(pdir / "pack.json", rep, f"{pack}/pack.json")
        if manifest is None:
            continue
        check_record(manifest, "pack", f"{pack}/pack.json", rep, refs)
        manifests.append((pack, manifest))
        if manifest.get("id") != pack:
            rep.error(f"{pack}/pack.json", f"id `{manifest.get('id')}` differs from its folder `{pack}`")
        listed = sorted(manifest.get("files", []))
        present = sorted(p.relative_to(pdir).as_posix() for p in pdir.rglob("*.json") if p.name != "pack.json")
        for f in sorted(set(present) - set(listed)):
            rep.error(f"{pack}/pack.json", f"`{f}` exists but is not listed in `files` (it would never load)")
        for f in sorted(set(listed) - set(present)):
            rep.error(f"{pack}/pack.json", f"`{f}` is listed but missing")

        for f in listed:
            where = f"{pack}/{f}"
            data = load_json(pdir / f, rep, where)
            if data is None:
                continue
            parts = f.split("/")
            if parts[0] == "era":
                if f == "era/baseline.json":
                    era_baselines.append((data, where))
                elif f == "era/events.json":
                    era_events.append((data, where))
                elif f == "era/atmosphere.json":
                    era_atmo.append((data, where))
                elif f == "era/street_lamps.json":
                    era_lamps.append((data, where))
                elif f == "era/scoring.json":
                    era_scoring.append((data, where))
                elif f == "era/positions.json":
                    era_positions.append((data, where))
                elif f == "era/exhibitions.json":
                    era_exh.append((data, where))
                elif f == "era/occasions.json":
                    era_occ.append((data, where))
                elif f == "era/bodies.json":
                    check_bodies(data, where, rep)
                    era_bodies.append((data, where))
                elif f == "era/livinghistory.json":
                    check_livinghistory(data, where, rep)
                else:
                    rep.error(where, "unknown era file (baseline.json, events.json, atmosphere.json, exhibitions.json, "
                                     "occasions.json, bodies.json, livinghistory.json, street_lamps.json, "
                                     "scoring.json, positions.json)")
                continue
            if f == "ids.json":
                s.registries[pack] = (data, where)
                continue
            if f == SAME_MAN_FILE:
                same_man.append((data, where))
                continue
            if parts[0] == "continental":
                if len(parts) != 2 or not f.endswith(".json"):
                    rep.error(where, "a continental file is continental/<id>.json")
                elif check_continental(data, where, parts[1][:-5], rep, refs) is not None:
                    continental.append((data, where))
                continue
            if parts[0] == "tactics":
                if f == "tactics/options.json":
                    check_tactics_options(data, where, rep, root)
                elif f == "tactics/roles.json":
                    check_tactics_roles(data, where, rep, root)
                elif f == "tactics/eras.json":
                    check_tactics_eras(data, where, rep, root)
                elif f == "tactics/measured_why.json":
                    check_tactics_measured_why(data, where, rep, root)
                elif f == "tactics/identities.json":
                    options = pdir / "tactics" / "options.json"
                    opts = json.loads(options.read_text(encoding="utf-8")) if options.exists() else None
                    check_tactics_identities(data, where, rep, refs, opts)
                elif f == "tactics/presets.json":
                    options_file = pdir / "tactics" / "options.json"
                    options = None
                    if options_file.exists():
                        try:
                            options = json.loads(options_file.read_text(encoding="utf-8"))
                        except json.JSONDecodeError:
                            options = None
                    check_tactics_presets(data, where, rep, options, root)
                elif f == "tactics/leanings.json":
                    check_tactics_leanings(data, where, rep, pdir)
                elif f == "tactics/modern_identities.json":
                    check_tactics_modern_identities(data, where, rep, pdir)
                else:
                    rep.error(where, "unknown tactics file (options.json, presets.json, identities.json, roles.json, "
                                     "leanings.json, modern_identities.json, eras.json, measured_why.json)")
                continue
            if parts[0] == "ui":
                if f == "ui/board_skins.json":
                    check_board_skins(data, where, rep)
                else:
                    rep.error(where, "unknown ui file (board_skins.json)")
                continue
            if parts[0] == "youth":
                if f == "youth/intake.json":
                    check_youth_intake(data, where, rep)
                else:
                    rep.error(where, "unknown youth file (intake.json)")
                continue
            if parts[0] == "engine":
                if f == "engine/ticks.json":
                    check_engine_ticks(data, where, rep, refs)
                elif f == "engine/brains.json":
                    check_engine_brains(data, where, rep)
                elif len(parts) == 3 and parts[1] == "trees" and parts[2].endswith(".json"):
                    check_engine_tree(data, where, rep, parts[2][:-5], tree_slots)
                else:
                    rep.error(where, "unknown engine file (ticks.json, brains.json, trees/<id>.json)")
                continue
            if f == "aliases.json":
                if not isinstance(data, dict):
                    rep.error(where, "expected an object of kinds")
                    continue
                for kind, table in data.items():
                    if kind not in aliases:
                        rep.error(where, f"unknown kind `{kind}`")
                        continue
                    for old, new in table.items():
                        aliases[kind][old.lower()] = new
                continue
            if len(parts) == 3 and parts[0] == "text":
                check_text_file(data, where, parts[1], parts[2], s, refs)
                continue
            if len(parts) == 3 and parts[0] == "seasons":
                sid, name = parts[1], parts[2]
                if name == "season.json":
                    check_record(data, "season", where, rep, refs)
                    register("season", data, where)
                    if data.get("id") != sid:
                        rep.error(where, f"season id `{data.get('id')}` differs from its folder `{sid}`")
                    for i, ed in enumerate(data.get("editions") or []):
                        if isinstance(ed, dict):
                            register("edition", ed, f"{where}.editions[{i}]")
                            check_sections(ed, f"{where}.editions[{i}]", rep)
                    seasons[sid] = data
                    continue
                spec = SEASON_FILES.get(name)
                if spec is None:
                    rep.error(where, "unknown season file")
                    continue
            else:
                spec = PACK_FILES.get(f)
                if spec is None and f.startswith("internationals/tournament_") and f.endswith(".json"):
                    spec = ("tournament_fixture", None)  # H-14d: a tournament is a data file
                if spec is None and len(parts) == 2 and parts[0] == "names" and parts[1].endswith(".json"):
                    spec = ("name_pool", None)  # RG-1a: one record, its country = the file name
                    if not (isinstance(data, list) and len(data) == 1 and isinstance(data[0], dict)
                            and data[0].get("country") == parts[1][:-5]):
                        rep.error(where, f"expected one record whose country is `{parts[1][:-5]}`")
                if spec is None and f in RETIRED_FILES:
                    rep.error(where, f"retired data file: {RETIRED_FILES[f]}")
                    continue
                if spec is None:
                    rep.error(where, "unknown data file")
                    continue
            spec_name, kind = spec
            if not isinstance(data, list):
                rep.error(where, "expected a list of records")
                continue
            for i, rec in enumerate(data):
                rw = f"{where}[{i}]" + (f" `{rec.get('id')}`" if isinstance(rec, dict) and rec.get("id") else "")
                check_record(rec, spec_name, rw, rep, refs)
                if kind:
                    register(kind, rec, rw)
            if spec_name == "club":
                s.clubs.extend(r for r in data if isinstance(r, dict))
                for i, rec in enumerate(data):
                    check_ai_club(rec, f"{where}[{i}]", rep)
            if spec_name == "squad":
                # MOD-01b: a mod may add squads to a season of another pack (its clubs in the start season)
                squads_by_season.setdefault(parts[1], []).extend(data)
                for i, rec in enumerate(data):
                    check_squad_roles(rec, f"{where}[{i}]", rep)
            if spec_name == "result":
                results.append((data, where, parts[1]))
            if spec_name == "pyramid":
                pyramid_files.append((data, where))
            if spec_name == "authority":
                authority_ids.update(r["id"] for r in data if isinstance(r, dict) and isinstance(r.get("id"), str))
                authority_rows.extend(data)
            if spec_name in ("national_window", "national_posts"):
                nat_bodies.append((data, where))
            if spec_name == "international_competition":
                nat_comps.append((data, where))
                nat_bodies.append(([r for r in data if isinstance(r, dict) and "body" in r], where))
            if spec_name == "tournament_edition":
                nat_editions.append((data, where))
            if spec_name == "country":  # W65-03: memberships name authorities (cross-file)
                country_files.append((data, where))
            if spec_name == "contract_band":
                check_contract_bands(data, where, rep)
            if spec_name == "economy":
                check_economies(data, where, rep)
            if spec_name == "transfer_market":
                check_transfer_markets(data, where, rep, era_baselines)
            if f in FILE_CHECKS:
                FILE_CHECKS[f](data, where, rep)
            if spec_name == "letter_help":
                check_letter_help(data, where, rep, root)
        for sid in manifest.get("seasons", []):
            if not (pdir / "seasons" / sid / "season.json").exists():
                rep.error(f"{pack}/pack.json", f"season `{sid}` has no seasons/{sid}/season.json")
        # LOAD-02 (SEASON_PACKS.md D-2): a start season (offered on New Game, its squads and editions are the start
        # state) must be one of the pack's seasons
        for sid in manifest.get("startSeasons", []) or []:
            if sid not in manifest.get("seasons", []):
                rep.error(f"{pack}/pack.json", f"start season `{sid}` is not in `seasons`")

    for data, where, sid in results:
        check_results(data, where, sid, seasons.get(sid), rep)
    check_era(root, era_baselines, era_events, rep, refs, set(s.mod_packs))
    check_body_links(era_bodies, authority_ids, rep)
    check_continental_organisers(continental, era_bodies, rep)
    check_pyramid_bodies(pyramid_files, authority_ids, rep, authority_rows)
    check_calendar_bodies(seasons, authority_rows, rep)
    check_national_refs(nat_bodies, nat_comps, nat_editions, authority_ids, rep)
    check_membership_bodies(country_files, authority_rows, rep)
    check_club_state_countries(s.clubs, country_files, rep)
    season_rules.check_season_packs(rep, seasons, manifests, squads_by_season, results, era_baselines, era_events,
                                     dual_clubs={c.get("id") for c in s.clubs if c.get("amateurDual")})
    check_atmosphere(era_atmo, set(ids["country"]) | set(ids["area"]), rep, refs)
    check_exhibitions(era_exh, rep, refs)
    check_street_lamps(era_lamps, rep)
    check_scoring(era_scoring, set(ids["country"]), set(ids["competition"]), rep)
    check_positions(era_positions, set(ids["country"]), rep)
    adverts_file = Path(root).resolve().parent / "gfx" / "adverts.json"
    if adverts_file.is_file() and era_atmo:  # VIEW-ADVERTS: the viewer data sits beside the gamedata folder
        check_adverts(json.loads(adverts_file.read_text(encoding="utf-8")), "gfx/adverts.json", era_atmo, rep)
    check_occasions(era_occ, rep, refs)

    check_same_man(same_man, ids, aliases, squads_by_season, rep)
    # aliases: an old id must be gone, its target must exist
    for kind, table in aliases.items():
        for old, new in table.items():
            if old in ids[kind]:
                rep.error("aliases.json", f"{kind} alias `{old}` is still a live id")
            if resolve(kind, new, aliases, ids) is None:
                rep.error("aliases.json", f"{kind} alias `{old}` -> `{new}`: target does not exist")
    # CONT-05: a qualification record's competition may be a continental one (continental/<id>.json)
    continental_ids = {d.get("id") for d, _ in continental}
    for kind, rid, where in refs:
        soft = kind.endswith("?")  # FOUND-DIV3: refs?: a founder only a later pack holds (core-only tree)
        kind = kind.rstrip("?")
        if kind == "competition" and rid in continental_ids:
            continue
        if resolve(kind, rid, aliases, ids) is None:
            (rep.warn if soft else rep.error)(where, f"unknown {kind} `{rid}`" + (" (in no loaded pack)" if soft else ""))
    check_rivals(s)
    check_translations(s)

    return s


def validate(root: Path = DEFAULT_ROOT, mods=()) -> Report:
    s = scan(root, mods)
    rep = s.rep
    if not s.packs:
        return rep
    check_registry(s)
    # MOD-01b: the game skips a mod pack without its own number range
    for pack in s.mod_packs:
        if pack not in s.registries:
            rep.error(f"{pack}/pack.json", "a mod pack needs its own ids.json (python tools/data/assign_ids.py --mod "
                                           f"{s.pack_dirs[pack]})")

    # warnings for the human review
    people = {}
    pfile = root / "core" / "people.json"
    if pfile.exists():
        try:
            people = {p["id"]: p for p in json.loads(pfile.read_text(encoding="utf-8")) if isinstance(p, dict)}
        except (json.JSONDecodeError, KeyError, TypeError):
            pass
    for pid, p in people.items():
        if p.get("firstName") == "":
            rep.warn(f"person `{pid}`", "no first name")
    for sid, squads in s.squads_by_season.items():
        year = int(sid[:4]) if sid[:4].isdigit() else None
        seen: dict[str, list[str]] = defaultdict(list)
        for sq in squads:
            if not isinstance(sq, dict):
                continue
            players = sq.get("players") or []
            if len(players) < 11:
                rep.warn(f"season {sid} `{sq.get('club')}`", f"only {len(players)} players (an XI needs 11)")
            for pid in players:
                seen[pid].append(sq.get("club"))
                born = people.get(pid, {}).get("born", "")
                if year and born[:4].isdigit() and not 15 <= year - int(born[:4]) <= 45:
                    rep.warn(f"season {sid} `{pid}`", f"age {year - int(born[:4])} at the season start")
        for pid, clubs in seen.items():
            if len(clubs) > 1:
                rep.warn(f"season {sid} `{pid}`", f"in {len(clubs)} squads: {', '.join(clubs)}")
        n_ph = sum(1 for p in people.values() if p.get("confidence") == "placeholder")
        if n_ph:
            rep.warn(f"season {sid}", f"{n_ph} people are placeholders")
    check_foreign_manifest(root.parent / "foreign" / "leagues.json", s, rep)
    return rep


FOREIGN_FIELDS = {"id", "country", "resource", "calendar", "firstYear", "detail", "textKey", "data", "notes", "depth", "pyramid", "split"}
DEPTH_FIELDS = {"from", "until", "depth", "sources", "confidence", "notes"}


SPLIT_STAGE_KINDS = {"zones", "semi-finals", "semi-final", "final", "round-robin", "mini-league", "playoff"}
SPLIT_STAGE_FIELDS = {"kind", "zones", "qualify", "clubs", "position", "legs", "members", "pairs", "tie", "venue", "days", "grounds"}
SPLIT_BLOCK_FIELDS = {"from", "until", "stages", "sources", "confidence", "notes"}


def check_split_stages(split, w: str, rep: Report):
    """ARG67-13: a split's tournaments carry dated `stages` blocks (year range + a list of stages, each of a known kind);
    ranges of one tournament never overlap; a zones stage names its zones, a playoff its position."""
    if not isinstance(split, dict):
        return
    for which in ("first", "second"):
        t = split.get(which)
        blocks = t.get("stages") if isinstance(t, dict) else None
        if blocks is None:
            continue
        if not isinstance(blocks, list):
            rep.error(f"{w}.split.{which}", "`stages` must be a list of dated blocks")
            continue
        seen = []
        for j, b in enumerate(blocks):
            bw = f"{w}.split.{which}.stages[{j}]"
            if not isinstance(b, dict) or not isinstance(b.get("stages"), list) or not b["stages"]:
                rep.error(bw, "needs `from`, `until` and a non-empty `stages` list")
                continue
            for k in sorted(set(b) - SPLIT_BLOCK_FIELDS):
                rep.error(bw, f"unknown field `{k}`")
            try:
                lo, hi = int(b["from"]), int(b.get("until", b["from"]))
            except (KeyError, TypeError, ValueError):
                rep.error(bw, "`from`/`until` must be whole years")
                continue
            if hi < lo or any(not (hi < a or lo > z) for a, z in seen):
                rep.error(bw, "year range is reversed or overlaps another block")
            seen.append((lo, hi))
            for st in b["stages"]:
                if not isinstance(st, dict) or st.get("kind") not in SPLIT_STAGE_KINDS:
                    rep.error(bw, f"a stage needs `kind` one of {sorted(SPLIT_STAGE_KINDS)}")
                    continue
                for k in sorted(set(st) - SPLIT_STAGE_FIELDS):
                    rep.error(bw, f"unknown stage field `{k}`")
                if st["kind"] == "zones" and not (is_int(st.get("zones")) and st["zones"] >= 1):
                    rep.error(bw, "a zones stage needs `zones` >= 1")
                if st.get("members") is not None:  # ARG67-15: the printed zones, one list of club ids each
                    m = st["members"]
                    if st["kind"] != "zones" or not isinstance(m, list) or len(m) != st.get("zones") or not all(
                            isinstance(z, list) and z and all(isinstance(c, str) for c in z) for z in m):
                        rep.error(bw, "`members` is one non-empty list of club ids per zone of a zones stage")
                if st.get("pairs") is not None and (st["kind"] not in ("semi-finals", "semi-final", "final") or not all(
                        isinstance(x, str) and re.fullmatch(r"([A-Z][1-9]\d*|SF[1-9])-([A-Z][1-9]\d*|SF[1-9])", x)
                        for x in st["pairs"])):
                    rep.error(bw, "`pairs` of a knock-out stage are like `A1-B2` or `SF1-SF2`")
                tie_words = str(st.get("tie") or "table").split("+")  # FIX-KO-TIES: extra-time+penalties
                if not all(w in ("table", "goals-for", "extra-time", "replay", "penalties") for w in tie_words):
                    rep.error(bw, "`tie` is `table`, `goals-for` or `extra-time`, `replay`, `penalties` joined by `+`")
                for fld, pat in (("days", r"(0[1-9]|1[0-2])-(0[1-9]|[12]\d|3[01])"), ("grounds", r"[a-z0-9-]*")):
                    if st.get(fld) is not None and (st["kind"] not in ("semi-finals", "semi-final", "final") or not all(
                            isinstance(x, str) and re.fullmatch(pat, x) for x in st[fld])):
                        rep.error(bw, f"`{fld}` of a knock-out stage: one {'MM-dd day' if fld == 'days' else 'club id or empty'} per tie")
                if st.get("venue") not in (None, "neutral"):
                    rep.error(bw, "`venue` is `neutral`")
                if st["kind"] == "playoff" and st.get("position") not in (1, 2, 3):
                    rep.error(bw, "a playoff stage needs `position` (the place it decides)")
                if st["kind"] in ("round-robin", "mini-league") and not (is_int(st.get("clubs")) and st["clubs"] >= 2):
                    rep.error(bw, f"a {st['kind']} stage needs `clubs` >= 2")
                if st["kind"] == "mini-league" and not (is_int(st.get("position")) and st["position"] >= 1
                                                         and is_int(st.get("qualify")) and st["qualify"] >= 1):
                    rep.error(bw, "a mini-league stage needs `position` (its first table place) and `qualify`")
                if st.get("legs") is not None and st["legs"] not in (1, 2):
                    rep.error(bw, "`legs` is 1 or 2")


def check_foreign_manifest(path: Path, s: "Scan", rep: Report):
    """W65-07: foreign/leagues.json (WORLD_1965 5.3): unique ids, a known country, a calendar code, a detail word,
    its CSV beside it whose first season is the entry's firstYear."""
    if not path.exists():
        return
    where = "foreign/leagues.json"
    try:
        entries = json.loads(path.read_text(encoding="utf-8"))
    except json.JSONDecodeError as e:
        rep.error(where, f"not JSON: {e}")
        return
    if not isinstance(entries, list):
        rep.error(where, "must be a list of leagues")
        return
    seen = set()
    for i, e in enumerate(entries):
        if not isinstance(e, dict):
            rep.error(f"{where}[{i}]", "a league must be an object")
            continue
        w = f"{where} `{e.get('id')}`"
        for k in sorted(set(e) - FOREIGN_FIELDS):
            rep.error(w, f"unknown field `{k}`")
        for k in ("id", "country", "resource"):
            if not isinstance(e.get(k), str) or not e.get(k):
                rep.error(w, f"`{k}` must be a non-empty string")
        if e.get("id") in seen:
            rep.error(w, "duplicate id")
        seen.add(e.get("id"))
        country = e.get("country")
        if isinstance(country, str) and s.ids.get("country") and country.lower() not in s.ids["country"]:
            rep.error(w, f"unknown country `{country}`")
        if e.get("calendar", "CY") not in COUNTRY_CALENDARS:
            rep.error(w, f"calendar must be one of {sorted(COUNTRY_CALENDARS)}")
        if "detail" in e and detail_word(e["detail"]) is None:
            rep.error(w, f"unknown detail `{e['detail']}`")
        if not is_int(e.get("firstYear")):
            rep.error(w, "`firstYear` must be a whole year")
        depth = e.get("depth")  # C2-16: dated depth blocks (LeagueDepth), as on a competition record
        if depth is not None and not isinstance(depth, list):
            rep.error(w, "`depth` must be a list of dated blocks")
        for j, b in enumerate(depth if isinstance(depth, list) else []):
            if not isinstance(b, dict) or not isinstance(b.get("from"), str) or b.get("depth") not in LEAGUE_DEPTHS:
                rep.error(f"{w}.depth[{j}]", f"needs `from` (a season key) and `depth` one of {sorted(LEAGUE_DEPTHS)}")
            elif set(b) - DEPTH_FIELDS:
                rep.error(f"{w}.depth[{j}]", f"unknown fields {sorted(set(b) - DEPTH_FIELDS)}")
        check_split_stages(e.get("split"), w, rep)
        data = e.get("data")
        if data is not None and (not isinstance(data, list) or not data or not all(isinstance(d, str) for d in data)):
            rep.error(w, "`data` must be a non-empty list of file names")
        res = e.get("resource")
        if isinstance(res, str) and res:
            csv_path = path.parent.parent / res
            if not csv_path.exists():
                rep.error(w, f"no resource {res} (python tools/data/build_foreign.py)")
            elif is_int(e.get("firstYear")):
                years = [int(l.split(",")[1]) for l in csv_path.read_text(encoding="utf-8").splitlines()
                         if l[:2] in ("m,", "p,", "t,")]
                if not years:
                    rep.error(w, f"{res} has no season")
                elif min(years) != e["firstYear"]:
                    rep.error(w, f"firstYear {e['firstYear']} but {res} starts in {min(years)}")


def resolve(kind: str, rid: str, aliases, ids, depth: int = 0):
    low = rid.lower()
    if low in ids[kind]:
        return low
    if low in aliases[kind] and depth < 16:
        return resolve(kind, aliases[kind][low], aliases, ids, depth + 1)
    return None


# ---------------------------------------------------------------------------------------------- ids.json registry
# Each pack has an append-only `ids.json`: kind -> data id -> runtime number. Numbers are unique across all kinds
# and packs, lie in the pack's `range`, stay below `next`, and are never reused or changed. A removed record keeps
# its entry (listed in `retired`); a renamed record (old id in aliases.json) keeps the old entry and its new id
# inherits that number, so runtime ids saved in games never shift. The game reads the same file (GameData).
REGISTRY_MAX = 899_999       # numbers 900 000+ are for objects the game derives at load; 1 000 000+ for play
REGISTRY_FIELDS = {"range", "next", "ids", "retired", "moved"}


def ranges_of(reg) -> list | None:
    """IDS-BLOCK2: a registry's number ranges as [(first, last), ...] in hand-out order. `range` is one [first, last]
    (the old form, a one-item list) or a list of such pairs; None when it is neither (check_registry reports it)."""
    rng = reg.get("range") if isinstance(reg, dict) else None
    if not isinstance(rng, list) or not rng:
        return None
    pairs = [rng] if all(is_int(x) for x in rng) else rng
    out = []
    for r in pairs:
        if not (isinstance(r, list) and len(r) == 2 and all(is_int(x) for x in r)):
            return None
        out.append((r[0], r[1]))
    return out


def in_ranges(n: int, ranges) -> bool:
    return any(a <= n <= b for a, b in ranges)


FULL_WARN = 0.9   # IDS-BLOCK2: a pack whose last range is this full gets a warning to add a block


def moved_entries(s: Scan) -> list:
    """PACK-89: (holder pack, kind, lower id, number, from pack, where) of every well-formed `moved` entry. A record moved
    from a season pack into core keeps the pack's number: the pack's `ids` entry stays (append-only) and core's `moved`
    names it as kind -> id -> {"number": n, "from": pack}, so a core-only load numbers it the same."""
    out = []
    for pack, (reg, where) in s.registries.items():
        moved = reg.get("moved") if isinstance(reg, dict) else None
        if not isinstance(moved, dict):
            continue
        for kind, table in moved.items():
            if kind not in KINDS or not isinstance(table, dict):
                continue
            for rid, e in table.items():
                if isinstance(e, dict) and is_int(e.get("number")) and isinstance(e.get("from"), str):
                    out.append((pack, kind, rid.lower(), e["number"], e["from"], f"{where}.moved.{kind}.{rid}"))
    return out

# ID-SPACE (5 Dec): the number bands (DATA_MODEL.md "Runtime numbers"). Every pack's range lies inside one band; no
# existing number ever moved: the English start packs kept their first number, their range was cut to 10 000.
CORE_BAND = (1, 89_999)          # `core` only
COUNTRY_BAND = (90_000, 99_999)  # season-1893 (PACK-AR93), one pack block
MOD_BAND = (100_000, 199_999)    # third-party mods: assign_ids --mod gives each the lowest free block of 10 000
PACK_BAND = (200_000, REGISTRY_MAX)  # season / start packs (shipped in the jar or as mod folders), blocks of 10 000
BANDS = {"core": CORE_BAND, "country": COUNTRY_BAND, "mod": MOD_BAND, "pack": PACK_BAND}
BLOCK = 10_000                   # a new pack's block of numbers (pack and mod bands)
# a block named for a pack before it exists: no other pack may take it (PACK-90 = the 1890-91 season pack)
RESERVED_BLOCKS = {"season-1890-91": (810_000, 819_999)}


def band_of(first: int, last: int) -> str | None:
    """The band holding all of [first, last], or None when the range crosses a band edge."""
    return next((name for name, (a, b) in BANDS.items() if a <= first and last <= b), None)


def pack_block_order():
    """The pack band's blocks in hand-out order: the highest slab of 100 000 first (800 000, 700 000, ... 200 000),
    the lowest block of 10 000 inside it first, so a slab's packs stay together (810 000 right after 800 000)."""
    for slab in range(PACK_BAND[1] + 1 - 100_000, PACK_BAND[0] - 1, -100_000):
        for first in range(slab, slab + 100_000, BLOCK):
            yield first


def free_block(taken: list, pack: str | None = None, mod: bool = False) -> tuple[int, int]:
    """(first, last) of a new pack's ids.json range, clear of every `taken` [a, b]: a reserved block when the pack
    has one, else the next block of the mod band (`mod`) or of the pack band in pack_block_order()."""
    def free(first, last):
        return not any(a <= last and first <= b for a, b in taken)
    if pack in RESERVED_BLOCKS:
        first, last = RESERVED_BLOCKS[pack]
        if not free(first, last):
            raise SystemExit(f"the block {first}-{last} reserved for `{pack}` is taken")
        return first, last
    reserved = [r for p, r in RESERVED_BLOCKS.items() if p != pack]
    order = range(MOD_BAND[0], MOD_BAND[1] + 1, BLOCK) if mod else pack_block_order()
    for first in order:
        last = first + BLOCK - 1
        if free(first, last) and not any(a <= last and first <= b for a, b in reserved):
            return first, last
    raise SystemExit("no free block of numbers left in the " + ("mod" if mod else "pack") + " band")


def registry_entries(s: Scan) -> dict:
    """(kind, lower id) -> (number, pack) for every well-formed entry of every registry (first one wins)."""
    out = {}
    for pack, (reg, _where) in s.registries.items():
        if not isinstance(reg, dict) or not isinstance(reg.get("ids"), dict):
            continue
        for kind, table in reg["ids"].items():
            if kind not in KINDS or not isinstance(table, dict):
                continue
            for rid, n in table.items():
                if is_int(n):
                    out.setdefault((kind, rid.lower()), (n, pack))
    for pack, kind, low, n, _src, _where in moved_entries(s):  # PACK-89: the pack's own entry, when loaded, is the same
        out.setdefault((kind, low), (n, pack))
    return out


def record_numbers(s: Scan, entries: dict | None = None) -> dict:
    """(kind, lower id) -> runtime number of every record: its own entry, else the lowest number of the old ids
    (aliases) that now resolve to it. Records without a number are left out."""
    entries = registry_entries(s) if entries is None else entries
    out = {}
    for _pack, kind, low, _where in s.records:
        if (kind, low) in entries:
            out[(kind, low)] = entries[(kind, low)][0]
    for (kind, rid), (n, _pack) in sorted(entries.items(), key=lambda e: e[1][0]):
        if rid in s.ids[kind]:
            continue
        target = resolve(kind, rid, s.aliases, s.ids)
        if target is not None and (kind, target) not in out:
            out[(kind, target)] = n
    return out


def retired_entries(s: Scan) -> set:
    out = set()
    for reg, _where in s.registries.values():
        if isinstance(reg, dict) and isinstance(reg.get("retired"), dict):
            for kind, lst in reg["retired"].items():
                if isinstance(lst, list):
                    out.update((kind, rid.lower()) for rid in lst if isinstance(rid, str))
    return out


def check_registry(s: Scan):
    rep = s.rep
    ranges = []
    seen_numbers: dict[int, str] = {}
    seen_keys: dict[tuple, str] = {}
    for pack, (reg, where) in s.registries.items():
        if not isinstance(reg, dict):
            rep.error(where, "expected an object with range, next, ids, retired")
            continue
        for k in reg:
            if k not in REGISTRY_FIELDS:
                rep.error(where, f"unknown field `{k}` (allowed: {', '.join(sorted(REGISTRY_FIELDS))})")
        rngs, nxt = ranges_of(reg), reg.get("next")
        if rngs is None or not all(1 <= a <= b <= REGISTRY_MAX for a, b in rngs):
            rep.error(where, f"`range` must be [first, last] (or a list of them) with 1 <= first <= last <= {REGISTRY_MAX}")
            rngs = None
        else:
            for k, (a, b) in enumerate(rngs):
                rng = [a, b]
                ranges.append((a, b, pack))
                if any(a <= b2 and a2 <= b for a2, b2 in rngs[:k]):
                    rep.error(where, f"`range` {rng} overlaps another range of the same pack")
                band = band_of(a, b)
                if band is None:
                    rep.error(where, f"`range` {rng} crosses a band edge (bands: " + ", ".join(
                        f"{n} {x}-{y}" for n, (x, y) in BANDS.items()) + ")")
                elif (band == "core") != (pack == "core"):
                    rep.error(where, f"`range` {rng}: the core band {CORE_BAND[0]}-{CORE_BAND[1]} is core's alone")
                elif band == "mod" and pack not in s.mod_packs:
                    rep.error(where, f"`range` {rng}: a shipped pack never takes the mod band "
                                     f"{MOD_BAND[0]}-{MOD_BAND[1]} (python tools/data/assign_ids.py gives a pack block)")
                for owner, (x, y) in RESERVED_BLOCKS.items():
                    if owner != pack and x <= b and a <= y:
                        rep.error(where, f"`range` {rng} overlaps the block {x}-{y} reserved for `{owner}`")
            last_a, last_b = rngs[-1]
            if is_int(nxt) and (nxt - last_a) >= FULL_WARN * (last_b - last_a + 1):
                rep.warn(where, f"the pack's last range [{last_a}, {last_b}] is {nxt - last_a} of {last_b - last_a + 1} "
                                f"used: add a block (RESERVED_BLOCKS / assign_ids.add_block)")
        if not is_int(nxt):
            rep.error(where, "`next` must be a whole number (the next free number, never lowered)")
            nxt = None
        if not isinstance(reg.get("ids"), dict):
            rep.error(where, "`ids` must be an object of kind -> {data id: number}")
            continue
        for kind, table in reg["ids"].items():
            if kind not in KINDS:
                rep.error(where, f"unknown kind `{kind}`")
                continue
            if not isinstance(table, dict):
                rep.error(f"{where}.ids.{kind}", "expected an object of data id -> number")
                continue
            for rid, n in table.items():
                label = f"{pack} {kind} `{rid}`"
                if (kind, rid.lower()) in seen_keys:
                    rep.error(where, f"{kind} `{rid}` has two entries ({seen_keys[(kind, rid.lower())]} and {label})")
                seen_keys.setdefault((kind, rid.lower()), label)
                if not is_int(n):
                    rep.error(f"{where}.ids.{kind}.{rid}", "expected a whole number")
                    continue
                if n in seen_numbers:
                    rep.error(where, f"number {n} is used twice ({seen_numbers[n]} and {label})")
                seen_numbers.setdefault(n, label)
                if rngs and not in_ranges(n, rngs):
                    rep.error(f"{where}.ids.{kind}.{rid}", f"number {n} is outside the pack's range {reg.get('range')}")
                elif nxt is not None and rngs and rngs[-1][0] <= n <= rngs[-1][1] and n >= nxt:
                    rep.error(f"{where}.ids.{kind}.{rid}", f"number {n} is not below `next` ({nxt})")
        retired = reg.get("retired", {})
        if not isinstance(retired, dict):
            rep.error(where, "`retired` must be an object of kind -> [data ids]")
            continue
        for kind, lst in retired.items():
            if kind not in KINDS or not isinstance(lst, list):
                rep.error(f"{where}.retired", f"unknown kind `{kind}` or not a list")
                continue
            for rid in lst:
                if not isinstance(rid, str) or rid not in (reg["ids"].get(kind) or {}):
                    rep.error(f"{where}.retired.{kind}", f"`{rid}` has no entry in `ids` (entries are never deleted)")
                elif rid.lower() in s.ids[kind]:
                    rep.error(f"{where}.retired.{kind}", f"`{rid}` is retired but still a live record")
    # PACK-89: `moved` (kind -> id -> {number, from}): a record moved into this pack keeps the number the `from` pack
    # registered. With that pack loaded its entry must be there with the same number (one registration, not two);
    # without it (a core-only load) the moved entry numbers the record. An id both in `ids` and `moved`, a number that
    # differs from the pack's, or a moved entry with no record here is an error.
    for pack, (reg, where) in s.registries.items():
        moved = reg.get("moved") if isinstance(reg, dict) else None
        if moved is None:
            continue
        if not isinstance(moved, dict):
            rep.error(where, "`moved` must be an object of kind -> {data id: {number, from}}")
            continue
        for kind, table in moved.items():
            if kind not in KINDS or not isinstance(table, dict):
                rep.error(f"{where}.moved", f"unknown kind `{kind}` or not an object")
                continue
            for rid, e in table.items():
                if not (isinstance(e, dict) and is_int(e.get("number")) and isinstance(e.get("from"), str)
                        and set(e) <= {"number", "from"}):
                    rep.error(f"{where}.moved.{kind}.{rid}", 'expected {"number": n, "from": pack}')
    own_ids = {(p, k, rid.lower()) for p, (reg, _w) in s.registries.items() if isinstance(reg, dict)
               and isinstance(reg.get("ids"), dict) for k, t in reg["ids"].items() if isinstance(t, dict) for rid in t}
    live = {(p, k, low) for p, k, low, _w in s.records}
    for pack, kind, low, n, src, where in moved_entries(s):
        if (pack, kind, low) in own_ids:
            rep.error(where, f"{kind} `{low}` is both in `ids` and in `moved` of {pack}/ids.json (one registration)")
        if (pack, kind, low) not in live:
            rep.error(where, f"{kind} `{low}` is moved into {pack} but {pack} has no such record")
        if src in s.registries:
            src_reg = s.registries[src][0]
            had = ((src_reg.get("ids") or {}).get(kind) or {}).get(low) if isinstance(src_reg, dict) else None
            if had != n:
                rep.error(where, f"{kind} `{low}` moved from {src} with number {n}, but {src}/ids.json has {had}")
        else:
            key = (kind, low)
            if key in seen_keys:
                rep.error(where, f"{kind} `{low}` has two entries ({seen_keys[key]} and {pack} moved)")
            if n in seen_numbers:
                rep.error(where, f"number {n} is used twice ({seen_numbers[n]} and {pack} moved {kind} `{low}`)")
            seen_numbers.setdefault(n, f"{pack} moved {kind} `{low}`")
    ranges.sort()
    for (_a1, b1, p1), (a2, _b2, p2) in zip(ranges, ranges[1:]):
        if a2 <= b1:
            rep.error("ids.json", f"the number ranges of packs `{p1}` and `{p2}` overlap")

    # every record has a number; every entry has a record, is retired or is an old (aliased) id
    entries = registry_entries(s)
    numbers = record_numbers(s, entries)
    for pack, kind, low, where in s.records:
        if (kind, low) not in numbers:
            rep.error(where, f"{kind} `{low}` has no number in {pack}/ids.json (run python tools/data/assign_ids.py)")
    retired = retired_entries(s)
    for (kind, rid), (n, pack) in entries.items():
        if rid in s.ids[kind] or (kind, rid) in retired:
            continue
        if resolve(kind, rid, s.aliases, s.ids) is None:
            rep.error(f"{pack}/ids.json", f"{kind} `{rid}` ({n}) has no record: list it in `retired` or alias it")


REGISTER_KINDS = ("placeholder", "estimate", "low")
REPO_ROOT = Path(__file__).resolve().parents[2]
REGISTER_FILE = REPO_ROOT / "docs" / "data" / "PLACEHOLDERS.md"
JAVA_SCAN_DIRS = ("futtoboru-core/src/main/java", "futtoboru-core/src/test/java")
JAVA_MARKER = re.compile(r"placeholder", re.IGNORECASE)
JAVA_SKIP = re.compile(r"setPlaceholder|setMessageText|DateOfBirthSelectBox|Placeholder\(")


def is_labelled_generated(node: dict) -> bool:
    """D65 label (tools/data/gen_fill.py): `generated: true`, or notes / source starting `generated`."""
    return (node.get("generated") is True or str(node.get("notes", "")).lower().startswith("generated")
            or str(node.get("source", "")).lower().startswith("generated"))


def _count_confidence(node, counts: Counter):
    if isinstance(node, dict):
        c = node.get("confidence")
        if c in REGISTER_KINDS:
            counts["generated" if is_labelled_generated(node) else c] += 1
        for v in node.values():
            _count_confidence(v, counts)
    elif isinstance(node, list):
        for v in node:
            _count_confidence(v, counts)


def register_data(root: Path) -> dict[str, Counter]:
    """Per gamedata file (relative, sorted): count of records per unsourced kind."""
    out: dict[str, Counter] = {}
    for f in sorted(root.rglob("*.json")):
        try:
            data = json.loads(f.read_text(encoding="utf-8"))
        except (UnicodeDecodeError, json.JSONDecodeError):
            continue
        c: Counter = Counter()
        _count_confidence(data, c)
        if c:
            out[f.relative_to(root).as_posix()] = c
    return out


def register_java(repo: Path) -> dict[str, list[int]]:
    """Java files with `placeholder` comments (tuning constants not yet in gamedata): file -> line numbers."""
    out: dict[str, list[int]] = {}
    for d in JAVA_SCAN_DIRS:
        for f in sorted((repo / d).rglob("*.java")):
            lines = [i for i, line in enumerate(f.read_text(encoding="utf-8", errors="replace").splitlines(), 1)
                     if JAVA_MARKER.search(line) and not JAVA_SKIP.search(line)]
            if lines:
                out[f.relative_to(repo).as_posix()] = lines
    return out


def register_total(root: Path = DEFAULT_ROOT) -> int:
    return sum(sum(c[k] for k in REGISTER_KINDS) for c in register_data(root).values())


def render_register(root: Path = DEFAULT_ROOT, repo: Path = REPO_ROOT) -> str:
    data = register_data(root)
    java = register_java(repo)
    kinds = {k: sum(c[k] for c in data.values()) for k in REGISTER_KINDS}
    total = sum(kinds.values())
    generated = sum(c["generated"] for c in data.values())
    L = ["# Placeholder register (PH-01)", "",
         "Generated by `python tools/data/validate.py`; never edit by hand (`python -m pytest tools/data` fails when the data section is stale; the Java section is informational and refreshed on each run).", "",
         f"**Unsourced data numbers: {total}** (" + ", ".join(f"{k} {n}" for k, n in kinds.items()) + ")", "",
         f"Labelled generated by rule (D65, not counted above): {generated}.", "",
         # FILLER-MARK (D57 Q-H3): the three kinds in the words the game shows the player
         f"In the game's words: a guess {kinds['placeholder']} (`placeholder`, no source yet), an estimate "
         f"{kinds['estimate']} (`estimate`, reasoned from sources), sourced but pending {kinds['low']} "
         "(`low`, a source that needs a better one).", "",
         "## Data records by file", "", "| File | guess (placeholder) | estimate | sourced, pending (low) | Total |",
         "|---|---:|---:|---:|---:|"]
    for f, c in data.items():
        if sum(c[k] for k in REGISTER_KINDS):
            L.append(f"| `{f}` | {c['placeholder']} | {c['estimate']} | {c['low']} | {sum(c[k] for k in REGISTER_KINDS)} |")
    L.append(f"| **All** | {kinds['placeholder']} | {kinds['estimate']} | {kinds['low']} | {total} |")
    L += ["", "## Tuning constants still in Java", "",
          "Source scan for the word `placeholder` in comments (not counted in the total above). Each is a constant to move into "
          "`gamedata/core/<area>/` with a confidence, one area per lane.", "",
          f"{sum(len(v) for v in java.values())} marked lines in {len(java)} files.", "",
          "| File | Lines |", "|---|---|"]
    for f, ls in java.items():
        L.append(f"| `{f}` | {', '.join(map(str, ls))} |")
    return "\n".join(L) + "\n"


def write_register(root: Path = DEFAULT_ROOT) -> int:
    REGISTER_FILE.parent.mkdir(parents=True, exist_ok=True)
    with open(REGISTER_FILE, "w", encoding="utf-8", newline="\n") as fh:
        fh.write(render_register(root))
    return register_total(root)


def main() -> int:
    ap = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    ap.add_argument("--root", type=Path, default=DEFAULT_ROOT)
    ap.add_argument("--quiet", action="store_true", help="print only errors and the summary")
    ap.add_argument("--mod", type=Path, action="append", default=[],
                    help="MOD-01b: a mod data pack folder (or a folder of them) to check after the root's packs")
    args = ap.parse_args()
    rep = validate(args.root, args.mod)
    for e in rep.errors:
        print(f"ERROR   {e}")
    if not args.quiet:
        for w in rep.warnings:
            print(f"warning {w}")
    print(f"{len(rep.errors)} errors, {len(rep.warnings)} warnings")
    if args.root == DEFAULT_ROOT and not args.mod:
        print(f"placeholder register: {write_register(args.root)} unsourced data numbers (docs/data/PLACEHOLDERS.md)")
    return 1 if rep.errors else 0


if __name__ == "__main__":
    sys.exit(main())
