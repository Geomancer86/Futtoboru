"""FIX-ASMR-03 (D89): give every Argentine club its province, derived from the staged club notes (the town the research
printed, the regional league, the printed province). Writes `province` (a slug of mods/states/argentina.txt) into
docs/data/staging/clubs.json; the pack builders carry it into the packs. A club whose notes name no derivable place stays
blank (listed by --list). A hand entry (OVERRIDE) names the note it rests on. Run: python tools/data/derive_arg_provinces.py [--list]"""
import json
import re
import sys
import unicodedata
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
CLUBS = ROOT / "docs" / "data" / "staging" / "clubs.json"
STATES = ROOT / "futtoboru-core" / "src" / "main" / "resources" / "mods" / "states" / "argentina.txt"


def fold(s):
    return "".join(c for c in unicodedata.normalize("NFD", s) if unicodedata.category(c) != "Mn").lower()


def slug(s):
    return re.sub(r"[^a-z]+", "-", fold(s)).strip("-")


PROVINCES = {slug(l.split(",")[1]): l.split(",")[1].strip() for l in STATES.read_text(encoding="utf-8").splitlines()
             if l.strip() and not l.startswith("#")}
CABA, BA = "ciudad-de-buenos-aires", "buenos-aires"

# towns the notes print (folded) -> province slug. Greater Buenos Aires towns are partidos of the province.
PLACES = {
    "buenos aires province": BA, "provincia de buenos aires": BA, "greater buenos aires": BA,
    "avellaneda": BA, "lanus": BA, "quilmes": BA, "banfield": BA, "lomas de zamora": BA, "temperley": BA,
    "remedios de escalada": BA, "tigre": BA, "san isidro": BA, "vicente lopez": BA, "moron": BA, "zarate": BA,
    "junin": BA, "bahia blanca": BA, "ingeniero white": BA, "mar del plata": BA, "la plata": BA, "san justo": BA,
    "tristan suarez": BA, "campana": BA, "pilar": BA, "lujan": BA, "adrogue": BA, "llavallol": BA, "bernal": BA,
    "ensenada": BA, "sarandi": BA, "jauregui": BA, "caseros": BA, "ciudadela": BA, "ituzaingo": BA,
    "villa lynch": BA, "villa udaondo": BA, "villa sarmiento": BA, "general rodriguez": BA, "valentin alsina": BA,
    "san miguel": BA, "san martin": BA, "merlo": BA, "mercedes": BA, "lincoln": BA, "santa rosa": "la-pampa",
    "dock sud": BA, "gerli": BA, "villa acassuso": BA, "florida": BA, "tres de febrero": BA, "ezeiza": BA,
    "puerto belgrano": BA, "olavarria": BA, "tandil": BA, "azul": BA, "pergamino": BA, "chivilcoy": BA,
    "rosario": "santa-fe", "santa fe": "santa-fe", "rafaela": "santa-fe", "venado tuerto": "santa-fe",
    "cordoba": "cordoba", "rio cuarto": "cordoba", "san francisco": "cordoba", "villa maria": "cordoba",
    "jorge w. ross": "cordoba",
    "tucuman": "tucuman", "famailla": "tucuman", "mendoza": "mendoza", "godoy cruz": "mendoza",
    "maipu": "mendoza", "san rafael": "mendoza", "salta": "salta", "jujuy": "jujuy", "chaco": "chaco",
    "resistencia": "chaco", "barranqueras": "chaco", "charata": "chaco", "corrientes": "corrientes",
    "posadas": "misiones", "parana": "entre-rios", "entre rios": "entre-rios", "concordia": "entre-rios",
    "santo tome": "corrientes", "santiago del estero": "santiago-del-estero", "catamarca": "catamarca",
    "la rioja": "la-rioja", "san juan": "san-juan", "san luis": "san-luis", "neuquen": "neuquen",
    "trelew": "chubut", "comodoro rivadavia": "chubut", "esquel": "chubut", "chubut": "chubut",
    "rio negro": "rio-negro", "formosa": "formosa", "la pampa": "la-pampa", "santa cruz": "santa-cruz",
    "tierra del fuego": "tierra-del-fuego", "misiones": "misiones", "estacion america": "chaco",
}
# a hand entry: club id -> (province slug, the note it rests on)
OVERRIDE = {
    "9-de-julio-merlo-1965": (BA, "city Merlo"), "americo-tesorieri-la-rioja": ("la-rioja", "the La Rioja club"),
    "argentino-de-quilmes": (BA, "reaction to Quilmes Athletic"), "arsenal-de-sarandi": (BA, "Sarandi, Avellaneda"),
    "banfield-athletic-club": (BA, "Banfield station"), "belgrano-football-club": (CABA, "Prado General Belgrano"),
    "boca-juniors": (CABA, "La Boca"), "boca-juniors-mendoza": ("mendoza", "Liga Mendocina 1967"),
    "buenos-aires-and-rosario-railway": (CABA, "Buenos Aires company, 1891 league"),
    "buenos-aires-english-high-school": (CABA, "Montes de Oca, Barracas"),
    "buenos-aires-football-club": (CABA, "Flores Old Ground"), "central-cordoba-rosario": ("santa-fe", "founded in Rosario"),
    "club-atletico-belgrano": ("cordoba", "es Wikipedia (Cordoba)"),
    "club-atletico-patronato": ("entre-rios", "Patronato de la Juventud Catolica, Parana (Liga Paranaense)"),
    "club-almagro": (BA, "Jose Ingenieros, Tres de Febrero (Almagro, Buenos Aires club)"),
    "club-atletico-atlanta": (CABA, "Villa Crespo, Buenos Aires"), "club-atletico-colegiales-argentina": (CABA, "Buenos Aires; Colegiales"),
    "club-atletico-defensores-de-belgrano": (CABA, "Nunez, Buenos Aires"), "club-atletico-ferrocarril-midland": (BA, "Midland railway, Carlos Spegazzini"),
    "club-atletico-huracan": (CABA, "Pompeya"), "club-atletico-independiente": (BA, "Avellaneda"),
    "club-atletico-olimpo": (BA, "Bahia Blanca"), "club-atletico-san-telmo": (CABA, "city of Buenos Aires"),
    "club-atletico-union-santa-fe": ("santa-fe", "Santa Fe Foot-ball Club; regional Santa Fe titles"),
    "club-el-porvenir": (BA, "Gerli, Lanus Partido"), "club-huracan-ingeniero-white": (BA, "Ingeniero White"),
    "colon-santa-fe": ("santa-fe", "founded in Santa Fe"), "conferpet-chubut": ("chubut", "Town: Chubut"),
    "coronel-aguirre-rosario": ("santa-fe", "Town: Rosario"), "del-progreso-mercedes": (BA, "Town: Mercedes (Liga Mercedina)"),
    "deportivo-mandiyu": ("corrientes", "Corrientes"), "deportivo-riestra": (CABA, "Nueva Pompeya, Buenos Aires"),
    "estudiantes-buenos-aires": (BA, "Caseros, Tres de Febrero"), "excursionistas-buenos-aires": (CABA, "Buenos Aires club"),
    "ferro-carril-oeste": (CABA, "Caballito, Buenos Aires"), "flores-athletic": (CABA, "Flores, Buenos Aires"),
    "gimnasia-y-esgrima-de-jujuy": ("jujuy", "San Salvador de Jujuy"), "gimnasia-y-esgrima-de-mendoza": ("mendoza", "city of Mendoza"),
    "gimnasia-y-esgrima-la-plata": (BA, "La Plata"), "godoy-cruz-antonio-tomba": ("mendoza", "Godoy Cruz, Mendoza"),
    "instituto-atletico-central-cordoba": ("cordoba", "club of Cordoba"), "lomas-athletic": (BA, "Lomas de Zamora"),
    "newells-old-boys": ("santa-fe", "Rosario (Santa Fe)"), "nueva-chicago": (CABA, "Mataderos, Buenos Aires"),
    "old-caledonians": (CABA, "Batman, Parsons & Bateman (Buenos Aires Scots)"),
    "platense": (BA, "Vicente Lopez / Florida"), "quilmes-club": (BA, "Quilmes Athletic merger"),
    "quilmes-cricket-club": (BA, "Quilmes"), "racing-club-avellaneda": (BA, "Avellaneda"),
    "rivadavia-estacion-america": (BA, "Liga de Futbol del Oeste (Buenos Aires)"),
    "river-plate-buenos-aires": (CABA, "La Boca, Buenos Aires"), "rosario-central": ("santa-fe", "Rosario"),
    "san-lorenzo-de-almagro": (CABA, "Almagro, Buenos Aires"), "sportivo-barracas": (CABA, "Barracas, Buenos Aires"),
    "sportivo-dock-sud": (BA, "Dock Sud, Avellaneda Partido"), "st-andrews-athletic-ar": (CABA, "St Andrew's Scots School, Buenos Aires"),
    "talleres-cordoba": ("cordoba", "Cordoba"), "talleres-remedios-de-escalada": (BA, "Remedios de Escalada"),
    "velez-sarsfield": (CABA, "Floresta, western Buenos Aires"), "villa-dalmine": (BA, "Campana"),
    "chacarita-juniors": (CABA, "founded 1906 in Chacarita, Buenos Aires"),
    "club-atletico-san-martin-mendoza": ("mendoza", "page links San Martin (Mendoza)"),
    "club-atletico-san-martin-tucuman": ("tucuman", "San Miguel de Tucuman"),
    "club-atletico-tucuman": ("tucuman", "San Miguel de Tucuman"), "sportivo-guzman-1965": ("tucuman", "Federacion Tucumana"),
    "club-atletico-liberal-argentino": (CABA, "Villa Crespo, Buenos Aires"),
    "sociedad-sportiva-argentina": (CABA, "Buenos Aires; Sociedad Hipica Argentina"),
    "la-florida-tucuman": ("tucuman", "La Florida, Tucuman (Liga Tucumana)"), "lujan-de-cuyo": ("mendoza", "Lujan de Cuyo, Mendoza"),
    "san-martin-el-banado": ("catamarca", "El Banado, Valle Viejo, Catamarca"),
    "san-martin-monte-coman": ("mendoza", "Monte Comán, Mendoza"),
    "belgrano-athletic-club": (CABA, "Belgrano (Buenos Aires); Rosario is the opponent of the 1900 Tie Cup match"),
    "belgrano-athletic-club-b": (CABA, "second team of Belgrano Athletic"),
    "lobos-athletic-club": (BA, "ground more than 30 km from the capital"),
    "lomas-academy": (BA, "associated side of Lomas Athletic"),
    "retiro-athletic-club": (CABA, "Retiro (port works)"), "palermo-athletic-club": (CABA, "Buenos Aires club"),
    "port-works-athletic-club": (CABA, "Buenos Aires port works, Retiro"), "madero-rangers": (CABA, "Dock 3, Puerto Madero"),
    "central-athletic-club-ar": (CABA, "Docks 2 and 3"), "hispano-argentino": (CABA, "club of the Buenos Aires"),
    "kimberley-athletic-club": (CABA, "near where the Monumental stands"),
    "club-agropecuario-argentino": (BA, "Carlos Casares (Liga Casarense)"),
    "club-atletico-alvear": (CABA, "Villa Crespo, Saavedra, Buenos Aires"), "club-atletico-del-plata": (CABA, "Buenos Aires"),
    "boca-alumni": (CABA, "La Boca, Buenos Aires"), "sportivo-villa-urquiza": (CABA, "Villa Urquiza, Buenos Aires"),
    "atlanta-argentinos-juniors": (CABA, "Atlanta and Argentinos Juniors, Buenos Aires"),
    "yupanqui": (CABA, "Villa Lugano, Ciudad Autonoma de Buenos Aires"),
    "general-belgrano-tapiales": (BA, "Tapiales"), "13-de-junio-pirane": ("formosa", "Pirane"),
    "almirante-brown-arrecifes": (BA, "Arrecifes"), "belgrano-san-nicolas": (BA, "San Nicolas de los Arroyos"),
    "candelaria-misiones": ("misiones", "Candelaria, Misiones"),
    "cultural-argentino-general-pico": ("la-pampa", "General Pico"),
    "deportivo-patagones-carmen-de-patagones": (BA, "Carmen de Patagones"), "nunorco-monteros": ("tucuman", "Monteros"),
    "real-arroyo-seco": ("santa-fe", "Arroyo Seco"),
    "tiro-y-gimnasia-centenario": ("neuquen", "Liga de Futbol del Neuquen"),
    "argentinos-juniors": (CABA, "La Paternal, Buenos Aires"), "all-boys": (CABA, "Floresta (Buenos Aires)"),
    "barracas-central": (CABA, "Barracas, Buenos Aires"), "club-atletico-lanus": (BA, "Lanus, Buenos Aires province"),
    "club-atletico-los-andes": (BA, "Lomas de Zamora, Buenos Aires province"),
}


# the notes name only an unidentified club or an ambiguous place: stays blank
BLANK = {"ferrocarril-ar-sin-identificar", "general-san-martin-ar-sin-identificar", "talleres-ssj-sin-identificar"}


def explicit_province(notes):
    n = fold(notes)
    for pat in (r"town: [^.]*?, ([a-z ]+?)[.;(]", r"province:? ([a-z ]+?)[.;,)]", r"city [a-z ]+, province ([a-z ]+?)[.;,)]"):
        for m in re.finditer(pat, n):
            s = slug(m.group(1))
            if s in PROVINCES:
                return s, "printed province"
    return None, ""


def derive(club):
    if club["id"] in BLANK:
        return None, ""
    if club["id"] in OVERRIDE:
        return OVERRIDE[club["id"]]
    if club["id"].endswith("-buenos-aires"):
        return CABA, "the id names Buenos Aires (the city)"
    p, why = explicit_province(club["notes"])
    if p:
        return p, why
    n = fold(club["notes"])
    # the town the research printed ("city X (as printed", "Town: X", "club of X", "founded ... in X")
    m = re.search(r"city ([a-z .]+?)(?: \(| as printed|[.,;])", n) or re.search(r"town:? ([a-z .]+?)[.,;]", n) \
        or re.search(r"club of ([a-z ]+?)[.,;]", n)
    cands = [m.group(1).strip()] if m else []
    if re.search(r"liga ([a-z]+)", n):
        pass
    for name in cands:
        if name == "buenos aires":
            return CABA, "city Buenos Aires"
        if name in PLACES:
            return PLACES[name], "town " + name
    for key in sorted(PLACES, key=len, reverse=True):
        if re.search(r"\b" + re.escape(key) + r"\b", n[:260]):
            return PLACES[key], "place " + key
    return None, ""


def main(argv):
    clubs = json.loads(CLUBS.read_text(encoding="utf-8"))
    blank, n = [], 0
    for c in clubs:
        if c.get("country") != "argentina":
            continue
        p, why = derive(c)
        if p:
            assert p in PROVINCES, (c["id"], p)
            if c.get("province") != p:
                c["province"] = p
                n += 1
        else:
            blank.append(c["id"])
    if "--list" in argv:
        print("\n".join(blank))
        return
    CLUBS.write_text(json.dumps(clubs, indent=2, ensure_ascii=False) + "\n", encoding="utf-8", newline="\n")
    print(f"province set on {n} clubs; blank: {len(blank)}")


if __name__ == "__main__":
    main(sys.argv[1:])
