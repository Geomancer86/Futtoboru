"""GROUNDS-ARG-DATA1: the Argentine ground facts of RES-ARG-GROUNDS-A (AFA clubs) and -B (interior clubs) on the 1965 grounds.

    python tools/data/fill_arg_grounds1.py [--dry-run]     (also run by fill_arg65_people.py)
    python tools/data/fill_arg_grounds2.py                 (always after it: it sets fields this one restores)
    then rebuild season-1965 with build_start_pack.py (test_built_files_match_builder.py)

Staging only. For a ground of a club the 1965 pack already holds (no club is created): the period name where a page prints
one, nickname and barrio (`description`), the opening year, a sourced floodlight date (replacing only a placeholder one),
works as history steps (renamings and stands, dated), capacity anchors as `capacityHistory`, the D67 crowd floor, and notes
for what stays unused (undated capacities, conflicts, shared and moved grounds). Unsourced fields keep their generated
label (D30). A ground the build generates (the interior clubs) gets a staged record without a capacity: the build keeps
its placeholder. Grounds of clubs not in the pack stay in the staged research files for the lanes that add the clubs.
Re-applied on every run, the spec being the single source of truth: the fields a spec sets are restored to the value the
record held before this module (kept in `proposed/ground_originals_<TAG>.json`) and set again, so a changed or dropped spec
value propagates (a dropped name returns to the generated one); a second run changes nothing. Sources are the research
rows' own links."""
from __future__ import annotations

import argparse
import copy
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import fill_arg65_people as fap  # noqa: E402
import gen_fill  # noqa: E402
import staging as st  # noqa: E402

TAG = "GROUNDS-ARG-DATA1:"
GROUNDS_A = "grounds_arg_afa_1965_72_RES-ARG-GROUNDS-A.json"
GROUNDS_B = "grounds_arg_interior_1965_72_RES-ARG-GROUNDS-B.json"
HISTORY = "ground_history_GROUNDS-ARG-DATA1.json"
ORIGINALS = "ground_originals_GROUNDS-ARG-DATA1.json"
FLOOR_END = 1972  # the pack's Nacional years: a crowd dated up to here floors the generated capacity

# gid -> spec. key: the research row (A: its `ground` id; B: the start of its `club`). Fields (all optional):
# name, opened (year), desc, lights (date, confidence, why), works [(date, kind, name, places, confidence)],
# caps [(from, capacity, confidence, why)], note.
M, L = "medium", "low"
SPECS = {
    # ---- RES-ARG-GROUNDS-A ----
    "boca-juniors-ground": dict(key="boca-juniors-ground", desc="La Bombonera.",
        lights=("1953", M, "lighting completed with the third tier in 1953 (en La Bombonera, read twice; the club decided it in 1949, es: third tier begun 1951)"),
        note="Boca played at the Ferro Carril Oeste ground during the building, 1938-40 (en, two reads). The 49,000 total (37,538 seats, 2,780 boxes, 8,682 standing) and the 57,395 record are undated: unused; the capacity is 60,000 (RB3-CAP65, fill_arg_grounds2)."),
    "river-plate-buenos-aires-ground": dict(key="river-plate-buenos-aires-ground", desc="El Monumental, Núñez.",
        note="Capacity 90,000 after the 1958 works (en) against 30,000 (es), neither dated to 1965-72: unused. Record 100,000 on 17 Aug 1975 is after the pack. No floodlight date printed."),
    "racing-club-avellaneda-ground": dict(key="racing-club-avellaneda-ground", desc="El Cilindro, Avellaneda.",
        works=[("1966-12-19", "lights", "new light towers (friendly v Bayern Munich 3-2)", None, M)], floor=("1967-08-15", 99148),
        note="Presidente Perón (en, one read): no 1965 name is printed, the generated name stays. About 120,000 v Celtic on 1 Nov 1967 is an estimate: unused."),
    "club-atletico-independiente-ground": dict(key="club-atletico-independiente-ground", desc="La Doble Visera, Avellaneda.",
        note="Closed 2006 (en) or 2009 (es): both kept, no closure record."),
    "san-lorenzo-de-almagro-ground": dict(key="san-lorenzo-de-almagro-ground", desc="El Gasómetro, Boedo.",
        works=[("1928-06-06", "enlargement", "enlargement (es infobox)", None, M)],
        note="75,000 (es) is undated: unused. Closed 2 Dec 1979 and demolished in 1981 (after the pack). Floodlights: only an undated photograph."),
    "velez-sarsfield-ground": dict(key="velez-sarsfield-ground", name="Estadio de Vélez Sarsfield", desc="Liniers.",
        lights=("1969", M, "Siemens system inaugurated in a match v Santos FC (en Amalfitani, read twice)"),
        works=[("1968-12-07", "rename", "renamed Estadio José Amalfitani", None, M), ("1969", "stand", "first upper-stand section", None, M)],
        note="Opened 11 Apr 1943 (en; es printed 22 Apr earlier). Undated 49,540 unused."),
    "club-atletico-huracan-ground": dict(key="club-atletico-huracan-ground", desc="Palacio Ducó, Parque Patricios.",
        works=[("1967-09-23", "rename", "renamed Estadio Tomás Adolfo Ducó", None, M)],
        note="Named Jorge Newbery until 23 Sep 1967 (es, one read); first match 7 Sep 1947, official inauguration 11 Nov 1949. 'Nominal 80,000' undated: unused."),
    "estudiantes-la-plata-ground": dict(key="estudiantes-la-plata-ground", desc="Estadio de 1 y 57, La Plata.",
        lights=("1937", M, "a new lighting system made it the first major ground in Argentina for night games (en Hirschi, read twice)"),
        note="The official stand burnt in 1960. Capacity: en 'up to 28,000, mostly standing' (1907-2005) against 55,000 at the 21 May 1969 Libertadores final (es): the conflict is kept as a crowd row and nothing floors; the 1965 capacity is the low 28,000 (RB3-CAP65, fill_arg_grounds2)."),
    "gimnasia-y-esgrima-la-plata-ground": dict(key="gimnasia-y-esgrima-la-plata-ground", desc="El Bosque, La Plata.",
        note="Wooden stand collapsed in a derby in 1959; seats on the midfield stand from the late 1940s (en, one read). No capacity for the 1960s."),
    "newells-old-boys-ground": dict(key="newells-old-boys-ground", desc="El Coloso del Parque, Parque Independencia, Rosario.",
        works=[("1971", "stand", "cement stands completed (works 1971-1973)", None, M)]),
    "rosario-central-ground": dict(key="rosario-central-ground", name="Estadio del C.A. Rosario Central", desc="El Gigante de Arroyito, Arroyito (Rosario).",
        works=[("1968", "renovation", "renovation (infobox, no detail printed)", None, L)],
        note="Lights 'dated 1978' (en) is a renewed system: no earlier date printed, the floodlight date stays the placeholder. 36,000 in 1927 is outside the window."),
    "argentinos-juniors-ground": dict(key="argentinos-juniors-ground", desc="La Paternal.", note="Not searched in RES-ARG-GROUNDS-A: nothing new."),
    "club-atletico-atlanta-ground": dict(key="club-atletico-atlanta-ground", desc="El Gran Leon, Villa Crespo.",
        works=[("1967", "lights", "mercury lighting upgraded with quartz lamps", None, M)]),
    "banfield-athletic-club-ground": dict(key="banfield-athletic-club-ground", desc="El Lencho, Banfield.", note="Opened 6 Oct 1940; nothing printed for the 1960s."),
    "chacarita-juniors-ground": dict(key="chacarita-juniors-ground", desc="El Templo, Villa Maipú (San Martín).",
        note="18,000 before the 2005 reform is undated: unused."),
    "ferro-carril-oeste-ground": dict(key="ferro-carril-oeste-ground", desc="Caballito (unofficially 'El Templo de Madera').",
        works=[("1971", "stand", "new concrete main platea (project ordered 1967)", None, M)],
        note="Shared grounds: Boca 1938-40; Vélez 1977; Platense, River, San Lorenzo, Argentinos, Almagro, Nueva Chicago, Atlanta, All Boys, Chacarita and Huracan are listed undated (es)."),
    "club-atletico-lanus-ground": dict(key="club-atletico-lanus-ground", desc="La Fortaleza, Lanús Este.", note="Wooden stadium until the 1990 remodel; nothing for the 1960s."),
    "platense-ground": dict(key="platense-ground", desc="Rented street ground (Manuela Pedraza y Crámer) in Saavedra, 1917-1971.",
        note="Platense left the rented ground in 1971; where it played 1971-79 is not printed. No formal name or opening date."),
    "colon-santa-fe-ground": dict(key="colon-santa-fe-ground", name="Estadio Brigadier General Estanislao López", opened=1946,
        desc="El Cementerio de los Elefantes, Barrio Centenario, Santa Fe.",
        lights=("1949-04-02", M, "lights first used on 2 Apr 1949, Colon 5-1 Huracan (es, read twice)"),
        works=[("1966", "cabins", "first broadcast cabins", None, M), ("1975", "stand", "cement stand, north sector", None, M)],
        note="Named Eva Perón 1952-55 and Centenario 1955-58 (es). 20,000 after the first cement tier (1952) is outside the window: unused."),
    "club-atletico-union-santa-fe-ground": dict(key="union-santa-fe-ground", name="Estadio Club Atlético Unión", opened=1929,
        desc="Estadio de la Avenida, Barranquitas, Santa Fe.",
        works=[("1943", "stand", "north wooden stand replaced in cement", None, M), ("1975", "enlargement", "remodelling and enlargement", None, M),
               ("1977", "enlargement", "enlargement", None, M)],
        note="The club decided its first lighting towers on 3 Nov 1931 and a first night match followed on 12 Dec 1931 (es, read twice); the text does not say it was at this ground, so the floodlight date is not set. Seats installed in the 1960s-70s cut the capacity; 30,000 is undated: unused."),
    "nueva-chicago-ground": dict(key="nueva-chicago-ground", desc="Mataderos.",
        lights=("1956-12", M, "first night match in Dec 1956 v San Lorenzo, four iron towers and 60 lamps (es, one read)"),
        works=[("1958", "stand", "Chicago 2000 stand and cement plateas", None, M), ("1961", "stand", "services and tunnel", None, M)],
        note="Opening date conflicts on the page (27 Oct 1940 infobox, 14 Jun 1969 text): no opened year set. 15,000 in 1942 is outside the window."),
    "club-almagro-ground": dict(key="almagro-ground", name="Estadio Tres de Febrero", opened=1956, desc="Villa Raffo, Tres de Febrero.",
        works=[("1983", "stand", "600 cement plateas and press cabins", None, M)],
        note="Opened 7 Apr 1956 v Dock Sud. 19,000 (14,000 home + 5,000 visitors) is undated: unused."),
    "club-atletico-tigre-ground": dict(key="tigre-ground", name="Estadio del Club Atlético Tigre", opened=1936, desc="Coliseo de Victoria, Victoria (Tigre).",
        works=[("1940", "stand", "two stand sections", None, M), ("1942", "stand", "side wooden stand", None, M), ("1947", "stand", "visitors stand", None, M),
               ("1956-04-15", "stand", "concrete head stand and covered platea", None, M)],
        note="Opened 20 Sep 1936 v Boca. Present towers date from 1983, replacing earlier ones (no earlier date printed)."),
    # ---- RES-ARG-GROUNDS-B (interior clubs: the build generates these grounds) ----
    "club-atletico-belgrano-ground": dict(key="Belgrano", name="Estadio Club Atlético Belgrano", opened=1929, desc="El Gigante de Alberdi, Alberdi (Córdoba).",
        lights=("1945-12-05", M, "first lit match, friendly v Newell's (es Villagra, one read)"),
        caps=[(1929, 10000, L, "10,000 at the opening (es, one read); no later figure before 1965 is printed, so it holds (NAC67-34)")],
        note="Opened 17 Mar 1929 (10,000 at the opening). Named Julio César Villagra later."),
    "talleres-cordoba-ground": dict(key="Talleres", name="Estadio Francisco Cabasés", opened=1931, desc="Jardín Espinosa (Córdoba).",
        lights=("1961", M, "inauguration of the lighting system (month not printed)"),
        works=[("1944", "stand", "popular stands enlarged", None, M), ("1951", "stand", "platea installed in the official sector", None, M)],
        caps=[(1952, 13000, L, "13,000 after the 1951 platea (es, one read; the year is not printed, 1952 is the first it can be) (NAC67-34)")],
        note="Capacity 13,000 'after 1951' (exact year not printed). 'La Boutique' dates from the 1975 refurbishment."),
    "instituto-atletico-central-cordoba-ground": dict(key="Instituto", name="Estadio Juan Domingo Perón", opened=1951, desc="Alta Córdoba (Jujuy 2700, Córdoba).",
        lights=("1957-12-27", M, "lighting inaugurated in a friendly v Vélez Sarsfield (es, one read)"),
        works=[("1973", "stand", "south popular stand (after the 1972 window)", None, M), ("1978", "stand", "north upper stand (after the window)", None, M)],
        note="Estadio Juan Domingo Perón (1951-2024, es infobox span covers 1965); opened 15 Aug 1951. Undated 26,000: unused (no capacity printed for 1965-72)."),
    "club-atletico-tucuman-ground": dict(key="Atlético Tucum", name="Estadio Monumental José Fierro", opened=1922, desc="Villa 9 de Julio (San Miguel de Tucumán).",
        caps=[(1922, 5000, L, "5,000 at the opening (es and en agree); the only dated figure before 1965: a low bound (NAC67-34)")],
        note="'Grand Stadium' originally; named Monumental José Fierro since 1938; opened 21 May 1922 with 5,000. The page's 20,000 (lead) and 35,000 (infobox) differ and are undated: unused."),
    "godoy-cruz-antonio-tomba-ground": dict(key="Godoy Cruz", name="Estadio Nuevo", opened=1959, desc="La Bodega, Godoy Cruz (Mendoza).",
        lights=("1969-02-07", M, "first stage inaugurated, first night match v Chacarita (Copa Argentina); es and en agree"),
        works=[("1965", "stand", "north-west corner inaugurated", None, M), ("1967", "stand", "Popular Este completed", None, M)],
        note="Called Estadio Nuevo until 3 Oct 1986, then Feliciano Gambarte; opened 3 Oct 1959. No capacity printed for 1960-72 (1953 project 15,000 was a plan): unused."),
    "club-atletico-san-martin-tucuman-ground": dict(key="San Mart", name="Estadio La Ciudadela", opened=1932, desc="La Ciudadela, Ciudadela (San Miguel de Tucumán).",
        lights=("1968", L, "inaugurated in a 1968 Torneo Nacional match v San Lorenzo (en wp only; es wp does not mention lighting)"),
        works=[("1956-10-14", "stand", "new stands, capacity 12,000 (La Gaceta)", 12000, M),
               ("1968", "enlargement", "capacity raised from 12,000 to 20,000 by the end of 1968", 20000, L)],
        caps=[(1956, 12000, M, "12,000 with the new stands (La Gaceta 1054511) and 'before the 1968 works' (es wp): two sources"),
              (1969, 20000, L, "20,000 at the end of 1968 (es wp) against 22,000 (soydelsantotucumano): the lower figure, conflict kept")],
        note="Tickets sold 10,497 on 8 Sep 1968 v Vélez (a lower bound) is staged as a match attendance and floors nothing (below 12,000)."),
    "club-sportivo-independiente-rivadavia-ground": dict(key="Independiente Rivadavia", opened=1925, desc="La Catedral, Parque General San Martín (Mendoza).",
        works=[("1965", "stand", "Tribuna Salvador Iúdica, the biggest stand in Mendoza", None, M)],
        note="Estadio Bautista Gargantini. Capacity en 16,000 against 24,000, both undated: unused."),
    "gimnasia-y-esgrima-de-mendoza-ground": dict(key="Gimnasia y Esgrima (Mendoza)", opened=1934, desc="Parque General San Martín (Mendoza).",
        lights=("1943-02-13", M, "first night match v Lanús (es and en agree)"),
        works=[("1962", "stand", "Tribuna Este built under president Pablo Antonicelli (from 1962)", None, M)],
        caps=[(1934, 11000, L, "11,000 undated (en) against 21,000 in 1934 (es; 20,000 saw the opening): the lower figure, conflict kept (NAC67-34)")],
        note="No official name until 1975 (named Víctor Legrotaglie in 1975; es infobox 'Sin nombre oficial (1934-1975)', en wp agrees; https://es.wikipedia.org/wiki/Estadio_V%C3%ADctor_Antonio_Legrotaglie, https://en.wikipedia.org/wiki/Estadio_V%C3%ADctor_Legrotaglie); the generated descriptive name stays. 21,000 in 1934 (es) and 11,000 undated (en): the lower figure is used, conflict kept."),
    "chaco-for-ever-ground": dict(key="Chaco For Ever", opened=1960, desc="El Gigante de la Avenida (Resistencia).",
        note="Estadio Juan Alberto García; first match 25 May 1960 v Cerro Porteño; wall built Dec 1956-Apr 1957. Old wooden stadium 'casi 15,000' is undated: unused."),
    "san-lorenzo-mar-del-plata-1965-ground": dict(key="San Lorenzo (Mar", name="Estadio General San Martín (Mar del Plata)", opened=1952,
        caps=[(1952, 22000, L, "undated, the only figure printed for a ground that stood 1952-1996 with no recorded extension (NAC67-34)")],
        note="Shared in 1967-72 with Kimberley, Aldosivi and Alvarado (Liga Marplatense); closed Jan 1996. 22,000 (infobox) is undated: used (low), no extension is recorded. The club's own Juan Montoya ground has no opening year printed. The pack keeps one ground per club, so the shared ground is a record on each."),
    "kimberley-mar-del-plata-ground": dict(key="Kimberley", name="Estadio General San Martín (Mar del Plata)", opened=1952,
        caps=[(1952, 22000, L, "undated, the only figure printed for a ground that stood 1952-1996 with no recorded extension (NAC67-34)")],
        note="Shared with San Lorenzo, Aldosivi and Alvarado; Kimberley 8-3 Talleres (C) was played there in 1970. 22,000 (infobox) is undated: used (low), no extension is recorded. Its own José Alberto Valle ground (2,000) has no opening year."),
    "club-huracan-ingeniero-white-ground": dict(key="Huracán (Ingeniero White)", desc="Corbeta Uruguay y Daniel de Solier, Ingeniero White (Bahía Blanca).",
        note="Estadio Bruno Lentini: 4,200 undated, unused. About 11,000 at Huracan 1-0 Estudiantes (LP), 15 Sep 1968, the first Nacional home match, does not name the ground (one page, two extractions): note only, no floor."),
    "club-sportivo-desamparados-ground": dict(key="Sportivo Desamparados", name="Estadio Sportivo Desamparados", opened=1968,
        desc="El Serpentario, Patricias Sanjuaninas (San Juan).",
        note="Opened 1968 on land ceded in 1960; renamed José Eduardo Nehin later. 13,000 is printed in the present tense: not a 1968 figure, unused. No artificial lighting until 2007."),
    "club-atletico-san-martin-san-juan-ground": dict(key="San Martín (San Juan)", opened=1951,
        note="Estadio Ingeniero Hilario Sánchez: name given at opening (9 Sep 1951); no dated span printed, so not a name (https://es.wikipedia.org/wiki/Club_Atl%C3%A9tico_San_Mart%C3%ADn_(San_Juan)). Opened 9 Sep 1951. 13,000 'before the 2007 remodel' is undated: unused."),
    "gimnasia-y-esgrima-de-jujuy-ground": dict(key="Gimnasia y Esgrima (Jujuy)", name="La Tablada",
        note="Home ground in 1970 (es club page); no opening year, capacity or lights printed. Estadio 23 de Agosto opened 18 Mar 1973 (after the pack)."),
    "guarani-antonio-franco-posadas-ground": dict(key="Guaran", opened=1963, desc="Villa Sarita (Posadas).",
        note="Estadio Clemente Argentino Fernández de Oliveira: name given at opening; no dated span printed, so not a name (https://es.wikipedia.org/wiki/Club_Atl%C3%A9tico_Guaran%C3%AD_Antonio_Franco). Opened 15 Aug 1963 (infobox, and 'officially 1963') against 1961 in the Estadio section. 12,000 undated: unused."),
    "don-orione-barranqueras-ground": dict(key="Don Orione", opened=1950, desc="Villa Forestación ('Cementerio de los elefantes'), Barranqueras.",
        note="The first official ground, in Villa Forestación (built 1950), until 1984 (the Pedro Biolchi ground). The 1971 Nacional home venue is not named."),
    "juventud-antoniana-salta-ground": dict(key="Juventud Antoniana", name="Basílica Mayor", opened=1931,
        note="Basílica Mayor from the opening on 24 May 1931 until the renaming after Fray Honorato Pistoia's death in Nov 1987 (two reads; https://es.wikipedia.org/wiki/Estadio_Fray_Honorato_Pistoia). Part of the platea and the dressing rooms built in the 1970s."),
    "huracan-comodoro-rivadavia-ground": dict(key="Huracán (Comodoro", opened=1930, desc="Barrio Pietrobelli (Comodoro Rivadavia).",
        note="First ground, dismantled in Nov 1980. In 1971 the Nacional home matches were played on the YPF pitch and at the Estadio Municipal (shared, no dates)."),
    "bartolome-mitre-posadas-ground": dict(key="Bartolom", opened=1968, desc="Gigante de Rocamora, Rocamora (Posadas).",
        note="Estadio Ernesto 'Tito' Cucchiaroni, opened 9 Jul 1968."),
    "independiente-trelew-ground": dict(key="Independiente (Trelew)", opened=1954, desc="Earth pitch with two small wooden stands (Trelew).",
        note="Opened 26 Nov 1954 as the Estadio Nacional '72 (Soberanía Nacional 250); the pitch is wholly earth (es). Seven Nacional 1972 First Division matches were played there."),
    "club-atletico-san-martin-mendoza-ground": dict(key="San Martín (Mendoza)", opened=1956,
        note="Estadio Libertador General San Martín, opened 1 Apr 1956 (the page's two names differ). The printed 11,000 includes the concrete stands of 1993 and 1998: unused (NAC67-34)."),
    "altos-hornos-zapla-ground": dict(key="Altos Hornos Zapla", opened=1958, desc="Palpalá (Jujuy).",
        works=[("1974", "stand", "three more stands (after the 1972 window)", None, L)],
        caps=[(1958, 1700, L, "seated, at the opening; standing room is not printed (NAC67-34)"),
              (1974, 15000, L, "after the three stands of 1974 (NAC67-34)")],
        note="Estadio Emilio Fabbrizzi (the year of the name is not printed, so the generated name stays); one page, which asks for more references."),
    "club-atletico-patronato-ground": dict(key="Patronato", opened=1956, desc="Villa Sarmiento (Paraná).",
        works=[("1968", "stand", "concrete stand on Calle San Nicolás, opened v Boca Juniors", 2500, M)],
        note="Opened 30 May 1956 v Colón; named after Father Grella, year not printed. No capacity is printed before 1968 and the modern 22,000 comes from the 1978 and 1999 stands: unused."),
    "club-atletico-central-cordoba-santiago-del-estero-ground": dict(key="Central Córdoba (Santiago", opened=1946, desc="El Oeste (Santiago del Estero).",
        lights=("1967-12", M, "first used 6 Dec 1967 (stadium section, 0-0 v Racing, Nacional md 7) vs 5 Dec 1967 (history section): day conflict kept (https://es.wikipedia.org/wiki/Club_Atl%C3%A9tico_Central_C%C3%B3rdoba_(Santiago_del_Estero))"),
        note="Estadio Alfredo Terrera, opened 21 Oct 1946; modified when the club went up to the first division (year not printed)."),
}


# ---- the originals ledger (shared with fill_arg_grounds2): what a record held before the module set a field ----
CLOSE = "(RES-ARG-GROUNDS)."


class Originals:
    """`proposed/<file>`: {gid: {field: value before the module, None = the record had no such field; setupCapacity}}.
    A field enters the ledger the first time a spec sets it; `restore` puts every ledgered field back before the spec is
    applied again, so the record always equals spec-applied-to-original (re-running changes nothing)."""

    def __init__(self, path: Path):
        self.path = path
        self.used: dict = {}
        self.data = (fap._read(path) or {}).get("grounds", {}) if path.exists() else {}

    def snap(self, gid: str) -> dict:
        return self.data.setdefault(gid, {})

    def restore(self, gid: str, g: dict, setup: list) -> dict:
        sn = self.snap(gid)
        for f, v in sn.items():
            if f == "setupCapacity":
                for s in setup:
                    if s.get("ground") == gid and v is not None:
                        s["capacity"] = v
            elif v is None:
                g.pop(f, None)
            else:
                g[f] = copy.deepcopy(v)
        return sn

    def drop_orphans(self, live: set, by_id: dict, setup: list, tag: str, close: str):
        """A ground the module no longer has any spec for: restored, its note segment removed, its ledger entry dropped."""
        for gid in [k for k in self.data if k not in live]:
            g = by_id.get(gid)
            if g is not None:
                self.restore(gid, g, setup)
                g["notes"] = put_note(g.get("notes", ""), tag, close, "")
            del self.data[gid]

    def touch(self, gid: str, g: dict, field: str):
        sn = self.snap(gid)
        self.used.setdefault(gid, set()).add(field)
        if field not in sn:
            sn[field] = copy.deepcopy(g.get(field))

    def touch_setup(self, gid: str, setup: list):
        sn = self.snap(gid)
        self.used.setdefault(gid, set()).add("setupCapacity")
        if "setupCapacity" not in sn:
            sn["setupCapacity"] = next((s.get("capacity") for s in setup if s.get("ground") == gid), None)

    def write(self, comment: str):
        for gid in list(self.data):  # a field the spec no longer sets was restored above: it leaves the ledger
            self.data[gid] = {f: v for f, v in self.data[gid].items() if f in self.used.get(gid, ())}
        st.write(self.path, {"_comment": comment, "grounds": {k: self.data[k] for k in sorted(self.data) if self.data[k]}})


def put_note(notes: str, tag: str, close: str, segment: str) -> str:
    """`notes` with this module's segment (from ` tag` to its closing marker) replaced by `segment`, in place; appended when absent."""
    i = notes.find(f" {tag}")
    if i < 0:
        return (notes + segment).strip()
    j = notes.find(close, i)
    j = len(notes) if j < 0 else j + len(close)
    return (notes[:i] + segment + notes[j:]).strip()


def _norm(s: str) -> str:
    import unicodedata
    return unicodedata.normalize("NFKD", s).encode("ascii", "ignore").decode().lower()


def _row(spec: dict, rows_a: dict, rows_b: list):
    key = spec["key"]
    if key in rows_a:
        return rows_a[key]
    k = _norm(key)
    for r in rows_b:
        if _norm(r["club"]).startswith(k):
            return r
    raise KeyError(key)


def apply(staging: Path = fap.STAGING, write: bool = True, pack_grounds: dict | None = None) -> dict:
    """Returns {done: [gid], new: [gid] (staged records made for generated grounds), floors: [(gid, old, new)]}."""
    proposed = staging / "proposed"
    rows_a = {r["ground"]: r for r in fap._read(proposed / GROUNDS_A)["rows"]}
    rows_b = fap._read(proposed / GROUNDS_B)["rows"]
    hist = fap._read(proposed / HISTORY)["rows"]
    grounds = fap._read(staging / "grounds.json")
    by_id = {g["id"]: g for g in grounds}
    setup_path = proposed / fap.SETUP
    setup = fap._read(setup_path)
    # the pack's own ground records (the generated interior grounds): the capacity and name they already carry
    if pack_grounds is None:
        pack_grounds = {r["id"]: r for r in fap._read(fap.GAME_DATA / "season-1965" / "grounds.json") or []}
    led = Originals(proposed / ORIGINALS)
    res = {"done": [], "new": [], "floors": [], "skipped": []}
    led.drop_orphans(set(SPECS), by_id, setup, TAG, CLOSE)
    for gid, spec in SPECS.items():
        g = by_id.get(gid)
        if g is None:
            if gid not in pack_grounds:
                res["skipped"].append(gid)  # no club in the pack: its facts stay in the research file
                continue
            p = pack_grounds[gid]
            g = {"id": gid, "name": p["name"], "sources": list(p.get("sources") or []), "notes": p.get("notes", "")}
            grounds.append(g)
            by_id[gid] = g
            res["new"].append(gid)
        led.restore(gid, g, setup)
        row = _row(spec, rows_a, rows_b)
        srcs = list(row.get("sources") or [])
        led.touch(gid, g, "sources")
        for s in srcs:
            if s not in g["sources"]:
                g["sources"].append(s)
        if spec.get("name"):
            led.touch(gid, g, "name")
            g["name"] = spec["name"]
        if spec.get("opened") and g.get("opened") != spec["opened"]:
            led.touch(gid, g, "opened")
            g["opened"] = spec["opened"]
        if spec.get("desc") and not g.get("description"):
            led.touch(gid, g, "description")
            g["description"] = spec["desc"]
        if spec.get("lights") and (g.get("floodlights") or {}).get("confidence") in (None, "placeholder"):
            d, conf, why = spec["lights"]
            led.touch(gid, g, "floodlights")
            g["floodlights"] = {"date": d, "confidence": conf, "sources": srcs, "notes": why}
        if spec.get("works"):
            led.touch(gid, g, "works")
            have = {(w["date"], w.get("name")) for w in g.get("works", [])}
            works = list(g.get("works", []))
            for d, kind, name, places, conf in spec["works"]:
                if (d, name) not in have:
                    works.append({"date": d, "kind": kind, "name": name, **({"places": places} if places else {}),
                                  "confidence": conf, "sources": srcs})
            g["works"] = sorted(works, key=lambda w: w["date"])
        if spec.get("caps"):
            for f in ("capacityHistory", "capacity"):
                led.touch(gid, g, f)
            g["capacityHistory"] = [{"from": f, "capacity": c, "confidence": conf, "sources": srcs, "notes": why}
                                    for f, c, conf, why in spec["caps"]]
            g["capacity"] = g["capacityHistory"][0]["capacity"]
        note = f" {TAG} {spec.get('note', '').strip()}".rstrip()
        if spec.get("floor"):
            day, rec = spec["floor"]
            if isinstance(g.get("capacity"), int) and g["capacity"] < rec:
                cap, _basis = gen_fill.capacity_for(gid, fap.SEASON, rec)
                old = g["capacity"]
                led.touch(gid, g, "capacity")
                led.touch_setup(gid, setup)
                g["capacity"] = cap
                for s in setup:
                    if s.get("ground") == gid:
                        s["capacity"] = cap
                note += (f" D67 floor: capacity floored from {old} to {cap} (staged match attendance {rec} on {day}, not a stated record; "
                         f"the capacity is otherwise still the band placeholder).")
                res["floors"].append((gid, old, cap))
        g["notes"] = put_note(g.get("notes", ""), TAG, CLOSE, note + f" Source: {row_file(spec, rows_a)} {CLOSE}")
        res["done"].append(gid)
    if write:
        st.write(staging / "grounds.json", grounds)
        st.write(setup_path, setup)
        led.write("GROUNDS-ARG-DATA1: the value each ground held before fill_arg_grounds1 set a field (None = no such field); "
                  "the module restores these and re-applies its spec on every run, so a spec change or removal propagates.")
    return res


def row_file(spec: dict, rows_a: dict) -> str:
    return GROUNDS_A if spec["key"] in rows_a else GROUNDS_B


def main(argv=None) -> int:
    ap = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    ap.add_argument("--dry-run", action="store_true")
    a = ap.parse_args(argv)
    r = apply(write=not a.dry_run)
    print(f"GROUNDS-ARG-DATA1: {len(r['done'])} grounds, {len(r['new'])} staged for generated grounds, floors {r['floors']}, "
          f"not in the pack: {r['skipped']}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
