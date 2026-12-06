"""
Dados do PvPoke (https://github.com/pvpoke/pvpoke), lidos direto do GitHub.

- gamemaster.json: todos os Pokémon do Pokémon GO, com "released" (já lançado no jogo)
  e "family" (de quem evolui / para quem evolui).
- rankings-1500/2500/10000.json: ranking geral da Grande, Ultra e Mestra.

Uso:
  python3 ferramentas/pvpoke.py baixar <pasta>        # baixa os 4 arquivos
  python3 ferramentas/pvpoke.py faltando <pasta>      # lançados no jogo que não estão no pokemon.json
"""
import json, os, sys, urllib.request

BASE = "https://raw.githubusercontent.com/pvpoke/pvpoke/master/src/data"
ARQUIVOS = {
    "gm.json": f"{BASE}/gamemaster.json",
    "r1500.json": f"{BASE}/rankings/all/overall/rankings-1500.json",
    "r2500.json": f"{BASE}/rankings/all/overall/rankings-2500.json",
    "r10000.json": f"{BASE}/rankings/all/overall/rankings-10000.json",
}
LIGAS = [("r1500.json", "G"), ("r2500.json", "U"), ("r10000.json", "M")]
# Posição máxima no ranking para contar como "útil" em cada liga.
LIMITE = {"G": 100, "U": 100, "M": 50}

# Nome no nosso pokemon.json -> nome no PvPoke (quando diferem).
NOME = {
    "Nidoran (Female)": "Nidoran Female", "Nidoran (Male)": "Nidoran Male",
    "Tauros (Paldean, Combat)": "Tauros (Combat)", "Tauros (Paldean, Blaze)": "Tauros (Blaze)",
    "Tauros (Paldean, Aqua)": "Tauros (Aqua)", "Ho-oh": "Ho-Oh", "Manetric (Mega)": "Manectric (Mega)",
    "Castform (Normal)": "Castform", "Deoxys (Normal)": "Deoxys",
    "Shellos (East)": "Shellos", "Shellos (West)": "Shellos",
    "Gastrodon (East)": "Gastrodon", "Gastrodon (West)": "Gastrodon", "Mime Jr.": "Mime (Jr)",
    "Dialga (Altered)": "Dialga", "Palkia (Altered)": "Palkia",
    "Basculin (Red-Striped)": "Basculin", "Basculin (Blue-STriped)": "Basculin",
    "Darmanitan": "Darmanitan (Standard)", "Keldeo": "Keldeo (Ordinary)", "Flabébé": "Flabebe",
    "Pumpkaboo (Super Size)": "Pumpkaboo (Super)", "Gourgeist (Super Size)": "Gourgeist (Super)",
    "Zygarde (10%)": "Zygarde (10% Forme)", "Zygarde (50%)": "Zygarde (50% Forme)",
    "Zygarde (Complete)": "Zygarde (Complete Forme)", "Rockruff (Own Tempo)": "Rockruff",
    "Zacian (Crowned)": "Zacian (Crowned Sword)", "Zamazenta (Crowned)": "Zamazenta (Crowned Shield)",
    "Oinkologne (Male)": "Oinkologne", "Toxtricity (Amped)": "Toxtricity",
    "Toxtricity (Low Key)": "Toxtricity", "Hoopa (Confined)": "Hoopa",
}
for _p in ("Vivillon", "Deerling", "Squawkabilly", "Maushold", "Dudunsparce", "Gimmighoul"):
    NOME[_p] = _p
for _c in ("Red", "Orange", "Yellow", "Green", "Blue", "Indigo", "Violet"):
    NOME[f"Minior ({_c} Core)"] = "Minior (Core)"


def nome_pvpoke(nome):
    if nome in NOME:
        return NOME[nome]
    base = nome.split(" (")[0]
    if base in ("Vivillon", "Deerling", "Squawkabilly", "Maushold", "Dudunsparce", "Gimmighoul"):
        return base
    return nome


def baixar(pasta):
    os.makedirs(pasta, exist_ok=True)
    for arq, url in ARQUIVOS.items():
        urllib.request.urlretrieve(url, os.path.join(pasta, arq))


def carregar(pasta):
    """Devolve (gm_por_id, gm_por_nome, ranks) — ranks[nome_pvpoke][liga] = posição (1 = melhor)."""
    gm = json.load(open(os.path.join(pasta, "gm.json")))
    por_id = {p["speciesId"]: p for p in gm["pokemon"]}
    por_nome = {}
    for p in gm["pokemon"]:
        por_nome.setdefault(p["speciesName"], p)
    ranks = {}
    for arq, liga in LIGAS:
        for i, x in enumerate(json.load(open(os.path.join(pasta, arq)))):
            ranks.setdefault(x["speciesName"], {})[liga] = i + 1
    return por_id, por_nome, ranks, gm.get("timestamp")


def uso_pvp(nome, ranks):
    """Ligas em que o Pokémon (normal ou Sombroso) fica dentro do LIMITE. -> {liga: (pos, sombroso)}"""
    n = nome_pvpoke(nome)
    out = {}
    for liga, lim in LIMITE.items():
        normal = ranks.get(n, {}).get(liga)
        somb = ranks.get(n + " (Shadow)", {}).get(liga)
        if normal and normal <= lim:
            out[liga] = (normal, False)
        elif somb and somb <= lim:
            out[liga] = (somb, True)
    return out


def faltando(pasta, caminho_json="data/pokemon.json"):
    """Pokémon lançados no jogo (segundo o PvPoke) que não estão no nosso JSON."""
    por_id, _, _, ts = carregar(pasta)
    nossos = {nome_pvpoke(p["nome"]) for p in json.load(open(caminho_json))["pokemon"]}
    nossos |= {p["nome"] for p in json.load(open(caminho_json))["pokemon"]}
    ignora = ("Shadow", "Pikachu (", "Genesect (")  # Sombrosos e fantasias não entram na tabela
    res = []
    for p in por_id.values():
        n = p["speciesName"]
        if not p.get("released") or any(i in n for i in ignora) or "_xs" in p["speciesId"]:
            continue
        if n not in nossos:
            res.append(p)
    return res, ts


if __name__ == "__main__":
    cmd, pasta = sys.argv[1], sys.argv[2]
    if cmd == "baixar":
        baixar(pasta)
    elif cmd == "faltando":
        res, ts = faltando(pasta)
        print(f"PvPoke atualizado em {ts}. Faltando no pokemon.json: {len(res)}")
        for p in sorted(res, key=lambda p: p["dex"]):
            print(f'  #{p["dex"]} {p["speciesName"]} ({"/".join(p["types"])})')
