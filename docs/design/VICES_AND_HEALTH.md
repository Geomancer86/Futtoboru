# Vices, health and illness: design for later (BOOK3PRO, 2026-11-28)

Design only, nothing built yet. Producer: historical truth over licensing comfort; vices and illnesses of every era are
part of the game, a share of players suffers them, and the club can respond (pledge, rest, treatment, "rehab" in the
forms each era had). Every fact below needs a sourced record before it ships (R-10 policy: Wikidata/Wikipedia facts,
period press; a source per record); items marked **(src)** are well known but still need the citation, **(gap)** need
research. Values are data in `gamedata/core/health/`, with `from`/`until` dates, never hard-coded.

## 1. Principles
1. **Truthful, not glorifying:** vices and illness are part of the period's football (pubs as club headquarters,
   publicans as players and owners, drink as wages' rival, disease before antibiotics); shown plainly, in period
   language, with consequences.
2. **Per person, seeded:** a hidden **constitution** and **temperament** per man; risks come from age, job, wages,
   town, club culture, events (a cup win, a release, an injury), never from nationality or origin stereotypes (D28 Q14).
3. **Choices with trade-offs:** club rules, fines, the pledge, rest, doctors, treatment and stays cost money, morale,
   availability or the man's goodwill; doing nothing has costs too.
4. **Hidden but discoverable:** the club learns through observers (R-04): the trainer, captain, committee, landlords,
   the press; rumours can be wrong.
5. **Content setting:** a menu option to soften or switch off this layer (default on, D-content); the simulation stays
   consistent either way (off = effects absorbed into generic "form" and "illness").

## 2. Vices (by era, data-driven)
| Vice | Era notes | Effects | Club responses |
|---|---|---|---|
| **Drink** | beer central to working life; clubs met in pubs; publicans played and owned (src); temperance movement strong (src) | condition, discipline, lateness, fights, form swings; long term: liver, fitness ceiling, career length | training rules (G-09/TR: "bed by 10"), fines, the **pledge** (temperance societies, src), club "dry" policy, job found away from pubs |
| **Alcoholism** (habitual drunkenness) | Habitual Drunkards Act 1879 and Inebriates Act 1898 allowed retreats/reformatories (src) | absence, collapse in form, sacking, early death risk | warnings, the pledge, a retreat stay (cost, weeks out, success chance), release |
| **Tobacco** | pipes and cigarettes widespread; cigarette cards from the 1890s (src) | small stamina/condition cost over years; later lung illness | none needed early; later "no smoking in training" rules |
| **Gambling and betting** | betting on matches, fixed-match scandals in later decades (gap for 1888-1900) | debts, bribery offers, match-fixing risk, bans | rules, warnings, FA inquiries (later eras) |
| **Stimulants ("pick-me-ups")** | cocaine legal in tonics (Vin Mariani, src); strychnine and other stimulants used in sport (src for athletics; football gap) | short boost, crash, heart risk; later doping rules and bans | trainer's "tonic" option (trade-off), later bans by era |
| **Opiates and patent medicines** | laudanum and patent medicines common (src) | pain relief for injuries with dependency risk | doctor vs. patent remedy choice |
| **Later eras** | amphetamines, recreational drugs, modern doping (each era its own data) | per era | per era: tests, bans, clinics, counselling |

## 3. Illness and health (by era)
- **Infectious disease:** tuberculosis (the period's great killer, src), typhoid, scarlet fever, smallpox; the
  **1889-90 "Russian flu" pandemic** reached Britain in the 1889-90 season (src): a seasonal event in the data that
  sweeps squads.
- **Industrial and working life:** colliers', mill and foundry hazards (jobs from R-02/R-09 professions), lead,
  dust; chronic chest complaints.
- **Injury complications before antibiotics:** wound infection, blood poisoning, a knock that ends a career (G-02
  extension: a complication roll on serious injuries, era-dependent).
- **Mental health:** nervous breakdown, melancholia in period terms; asylum care in the era (src), treated with
  respect and as illness, not a joke.
- **Later eras:** each decade's illnesses and medicine (antibiotics from the 1940s etc.) change risks and recovery.

## 4. Treatment and "rehab" by era
- **1880s-1900s:** rest, the club doctor (fee), hospital, a stay at the seaside or a spa for convalescence, the pledge,
  inebriate retreats (Acts 1879/1898, src), patent medicines (risk). Costs from data; committee vote above a band (G-05).
- **Later:** sanatoria for TB (src), clinics, counselling, modern rehab programmes, each with its own date range.
- **Outcomes:** success chance from the man's temperament, support (club, family), treatment quality, time; relapse
  chance afterwards; he may refuse.

## 5. Model (hidden per person, seeded)
`constitution` (illness resistance, recovery), `temperament` (impulse, discipline), `habits` (per vice: none / social /
heavy / dependent, with a trend), `health` conditions list (condition, since, severity, treatment). Daily/weekly
checks via `RandomSource.fork("health:<person>:<date>")`; event triggers raise or lower risks. Effects plug into
condition (G-09), availability (G-02 `Availability` reasons: ill, drunk, absent, in treatment), form (instant result),
discipline (fines, committee G-05), contracts (G-04 release clauses for misconduct), finances (doctor, treatment),
press and fans (G-10 fan tiers).

## 6. UI
Player detail: a "Health and conduct" section in period words, filled only by what observers know. Inbox: reports
("Smith was the worse for drink at training", "influenza has laid up three of the side"). A Club rules screen (drink,
curfew, fines). A treatment dialog (options, cost, weeks, committee vote).

## 7. Slices (later, one at a time)
| Slice | Content |
|---|---|
| VH-1 | Research pass: sourced rates and facts per era (drink, temperance, Acts 1879/1898, TB, Russian flu 1889-90, patent medicines, stimulants in sport, gambling scandals); review list |
| VH-2 | Data model + validator: vices, illnesses, treatments, era ranges, content setting |
| VH-3 | Per-person hidden constitution/temperament/habits/health; generation and drift |
| VH-4 | Effects wiring: availability, condition, form, discipline, finances; seasonal epidemics |
| VH-5 | Club rules, fines, pledge, treatment and stays; committee votes; outcomes and relapse |
| VH-6 | Observers and rumours (R-04), inbox, press and fan reactions |
| VH-7 | AI clubs' policies; bot invariants (no runaway epidemics, bounded career-ending events) |
| VH-8 | Later eras' data (each decade as its own pack) |

## 8. Open questions (as pick-lists when VH-1 starts)
1. Content setting default: on, softened, or off? 2. Can illness kill players (historically yes) or only end careers?
3. Should match-fixing exist in early eras where unsourced? 4. How visible are vices without a good observer?
