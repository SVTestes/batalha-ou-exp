"""
Análise de uso em batalha de cada Pokémon (proposta para revisão).

Letras: G = Grande Liga, U = Ultra Liga, M = Liga Mestra, R = Reides (e Rocket/ginásios),
X = Batalhas Max (Dinamax/Gigantamax). "?" no fim = conferir (meta incerto).
Formato: "Nome": ("letras", "pré-evoluções separadas por ;", "nota")
Quem não está aqui (nem é pré-evolução de alguém daqui) = só exp.
Base: meta conhecido até meados de 2026 (antes/logo após a revisão do PvP de junho de 2026).
"""
import json, sys

U = {
 # Geração 1
 "Venusaur": ("GX", "Bulbasaur;Ivysaur", "Grande Liga (Planta Frenética); Gigantamax em Batalhas Max"),
 "Venusaur (Mega)": ("R", "", "Mega para reides de Planta"),
 "Charizard": ("GX", "Charmander;Charmeleon", "Grande Liga (Sombroso); Gigantamax em Batalhas Max"),
 "Charizard (Mega X)": ("R", "", "Mega Dragão/Fogo para reides"),
 "Charizard (Mega Y)": ("R", "", "Uma das melhores Megas de Fogo para reides"),
 "Blastoise": ("GX?", "Squirtle;Wartortle", "Hidrocanhão na Grande Liga; Gigantamax em Batalhas Max"),
 "Blastoise (Mega)": ("R", "", "Mega de Água para reides"),
 "Pidgeot (Mega)": ("R?", "", "Mega Voador razoável para reides"),
 "Sandslash (Alolan)": ("G?", "Sandshrew (Alolan)", "Nicho na Grande Liga"),
 "Nidoqueen": ("GU", "Nidoran (Female);Nidorina", "Forte na Grande e Ultra Liga"),
 "Clefable": ("G", "Clefairy;Cleffa", "Grande Liga"),
 "Ninetales (Alolan)": ("G", "Vulpix (Alolan)", "Grande Liga"),
 "Wigglytuff": ("G", "Jigglypuff;Igglybuff", "Grande Liga"),
 "Annihilape": ("GU", "Mankey;Primeape", "Grande e Ultra Liga"),
 "Poliwrath": ("G", "Poliwag;Poliwhirl", "Grande Liga"),
 "Alakazam (Mega)": ("R?", "", "Mega Psíquico para reides"),
 "Machamp": ("GURX", "Machop;Machoke", "Lutador top em reides (Sombroso), PvP e Gigantamax"),
 "Victreebel": ("G", "Bellsprout;Weepinbell", "Grande Liga (Sombroso)"),
 "Golem": ("R?", "Geodude;Graveler", "Atacante de Pedra/Terra razoável (Sombroso)"),
 "Magnezone": ("R", "Magnemite;Magneton", "Atacante Elétrico de reide (Sombroso)"),
 "Dewgong": ("G", "Seel", "Grande Liga"),
 "Muk (Alolan)": ("G?", "Grimer (Alolan)", "Nicho na Grande Liga"),
 "Gengar": ("RX", "Gastly;Haunter", "Atacante Fantasma de reide; Gigantamax top em Batalhas Max"),
 "Gengar (Mega)": ("R", "", "Melhor Mega Fantasma para reides"),
 "Kingler": ("X", "Krabby", "Gigantamax: um dos melhores de Água em Batalhas Max"),
 "Marowak (Alolan)": ("G?", "Cubone", "Nicho na Grande Liga"),
 "Lickitung": ("G", "", "Grande Liga"),
 "Lickilicky": ("GU", "Lickitung", "Grande e Ultra Liga"),
 "Weezing (Galarian)": ("GU", "Koffing", "Grande e Ultra Liga"),
 "Rhyperior": ("R", "Rhyhorn;Rhydon", "Um dos melhores de Pedra/Terra em reides"),
 "Blissey": ("RX?", "Happiny;Chansey", "Defensor de ginásio top; tanque em Batalhas Max"),
 "Electivire": ("R", "Elekid;Electabuzz", "Atacante Elétrico (Sombroso)"),
 "Magmortar": ("R", "Magby;Magmar", "Atacante de Fogo (Sombroso)"),
 "Gyarados": ("U", "Magikarp", "Ultra Liga"),
 "Gyarados (Mega)": ("R", "", "Mega Água/Sombrio para reides"),
 "Lapras": ("GUX", "", "Grande/Ultra Liga; Gigantamax em Batalhas Max"),
 "Umbreon": ("GU", "Eevee", "Grande e Ultra Liga"),
 "Sylveon": ("G", "Eevee", "Grande Liga"),
 "Snorlax": ("UMX", "Munchlax", "Ultra/Mestra; Gigantamax tanque em Batalhas Max"),
 "Zapdos": ("UMR?", "", "Ultra/Mestra; Elétrico de reide razoável"),
 "Zapdos (Galarian)": ("U", "", "Ultra Liga"),
 "Moltres": ("R?", "", "Fogo de reide razoável"),
 "Dragonite": ("MR", "Dratini;Dragonair", "Liga Mestra e Dragão de reide"),
 "Mewtwo": ("MR", "", "Psíquico top de reide; Liga Mestra"),
 "Mewtwo (Mega X)": ("R", "", "Mega para reides"),
 "Mewtwo (Mega Y)": ("R", "", "Mega para reides"),
 # Geração 2
 "Meganium": ("G", "Chikorita;Bayleef", "Grande Liga (Planta Frenética)"),
 "Feraligatr": ("GU", "Totodile;Croconaw", "Grande e Ultra Liga (Sombroso)"),
 "Noctowl": ("G", "Hoothoot", "Grande Liga"),
 "Lanturn": ("G", "Chinchou", "Grande Liga"),
 "Ampharos (Mega)": ("R", "", "Mega Dragão/Elétrico para reides"),
 "Azumarill": ("GU", "Marill;Azurill", "Grande e Ultra Liga"),
 "Jumpluff": ("G?", "Hoppip;Skiploom", "Nicho na Grande Liga"),
 "Quagsire": ("G", "Wooper", "Grande Liga"),
 "Clodsire": ("G", "Wooper (Paldean)", "Grande Liga"),
 "Gligar": ("G", "", "Grande Liga"),
 "Gliscor": ("GU", "Gligar", "Grande e Ultra Liga"),
 "Mamoswine": ("GUR", "Swinub;Piloswine", "PvP e Gelo/Terra de reide"),
 "Mantine": ("G", "Mantyke", "Grande Liga"),
 "Skarmory": ("G", "", "Grande Liga"),
 "Raikou": ("R", "", "Elétrico de reide (Sombroso)"),
 "Entei": ("R", "", "Fogo de reide (Sombroso)"),
 "Tyranitar": ("R", "Larvitar;Pupitar", "Pedra/Sombrio de reide"),
 "Tyranitar (Mega)": ("R", "", "Mega para reides"),
 "Lugia": ("M", "", "Liga Mestra"),
 "Ho-oh": ("M?", "", "Liga Mestra"),
 # Geração 3
 "Swampert": ("GU", "Mudkip;Marshtomp", "Grande e Ultra Liga"),
 "Swampert (Mega)": ("R", "", "Mega Água/Terra para reides"),
 "Blaziken (Mega)": ("R", "", "Mega Fogo/Lutador para reides"),
 "Shiftry": ("G", "Seedot;Nuzleaf", "Grande Liga (Sombroso)"),
 "Pelipper": ("G", "Wingull", "Grande Liga"),
 "Gardevoir": ("R", "Ralts;Kirlia", "Fada de reide"),
 "Gardevoir (Mega)": ("R", "", "Mega Fada para reides"),
 "Sableye": ("G", "", "Grande Liga"),
 "Medicham": ("G", "Meditite", "Grande Liga"),
 "Altaria": ("G", "Swablu", "Grande Liga"),
 "Whiscash": ("G", "Barboach", "Grande Liga"),
 "Cradily": ("GU", "Lileep", "Grande e Ultra Liga"),
 "Walrein": ("GU", "Spheal;Sealeo", "Grande e Ultra Liga"),
 "Salamence": ("R", "Bagon;Shelgon", "Dragão de reide"),
 "Salamence (Mega)": ("R", "", "Mega Dragão para reides"),
 "Metagross": ("MRX", "Beldum;Metang", "Aço de reide, Liga Mestra e Dinamax"),
 "Metagross (Mega)": ("R", "", "Mega Aço para reides"),
 "Registeel": ("GU", "", "Grande e Ultra Liga"),
 "Kyogre": ("MR", "", "Liga Mestra e Água de reide"),
 "Kyogre (Primal)": ("R", "", "Primal para reides"),
 "Groudon": ("MR", "", "Liga Mestra e Terra de reide"),
 "Groudon (Primal)": ("R", "", "Primal para reides"),
 "Rayquaza": ("R", "", "Dragão/Voador de reide (Mega Rayquaza é o melhor)"),
 # Geração 4
 "Empoleon": ("GU", "Piplup;Prinplup", "Grande e Ultra Liga"),
 "Bibarel": ("G", "Bidoof", "Grande Liga"),
 "Rampardos": ("R?", "Cranidos", "Pedra de reide (Sombroso)"),
 "Bastiodon": ("G", "Shieldon", "Grande Liga"),
 "Gastrodon (East)": ("GU", "Shellos (East)", "Grande e Ultra Liga"),
 "Gastrodon (West)": ("GU", "Shellos (West)", "Grande e Ultra Liga"),
 "Bronzong": ("GU", "Bronzor", "Grande e Ultra Liga"),
 "Garchomp": ("MR", "Gible;Gabite", "Liga Mestra e Terra/Dragão de reide"),
 "Garchomp (Mega)": ("R", "", "Mega para reides"),
 "Lucario": ("R", "Riolu", "Lutador de reide"),
 "Lucario (Mega)": ("R", "", "Mega Lutador para reides"),
 "Abomasnow": ("G", "Snover", "Grande Liga"),
 "Dialga (Altered)": ("MR", "", "Liga Mestra e Aço/Dragão de reide"),
 "Dialga (Origin)": ("MR", "", "Liga Mestra e reides"),
 "Palkia (Altered)": ("MR", "", "Liga Mestra e Água/Dragão de reide"),
 "Palkia (Origin)": ("MR", "", "Liga Mestra e reides"),
 "Giratina (Altered)": ("UM", "", "Ultra e Mestra"),
 "Giratina (Origin)": ("M?", "", "Liga Mestra"),
 "Cresselia": ("GU", "", "Grande e Ultra Liga"),
 "Darkrai": ("R", "", "Sombrio de reide"),
 # Geração 5
 "Excadrill": ("RX", "Drilbur", "Terra de reide e Dinamax"),
 "Conkeldurr": ("R", "Timburr;Gurdurr", "Lutador de reide"),
 "Scrafty": ("G", "Scraggy", "Grande Liga"),
 "Ferrothorn": ("G", "Ferroseed", "Grande Liga"),
 "Mandibuzz": ("G", "Vullaby", "Grande Liga"),
 "Hydreigon": ("R", "Deino;Zweilous", "Sombrio/Dragão de reide"),
 "Stunfisk (Galarian)": ("G", "", "Grande Liga"),
 "Stunfisk": ("G?", "", "Nicho na Grande Liga"),
 "Terrakion": ("R", "", "Pedra/Lutador de reide"),
 "Landorus (Therian)": ("UMR", "", "Ultra/Mestra e Terra de reide"),
 "Reshiram": ("MR", "", "Liga Mestra e Fogo/Dragão de reide"),
 "Zekrom": ("MR", "", "Liga Mestra e Elétrico/Dragão de reide"),
 "Kyurem (Black)": ("R", "", "Dragão/Gelo de reide"),
 "Kyurem (White)": ("R", "", "Dragão/Gelo de reide"),
 # Geração 6
 "Diggersby": ("G", "Bunnelby", "Grande Liga"),
 "Talonflame": ("G", "Fletchling;Fletchinder", "Grande Liga"),
 "Malamar": ("G", "Inkay", "Grande Liga"),
 "Carbink": ("G", "", "Grande Liga"),
 "Trevenant": ("GU", "Phantump", "Grande e Ultra Liga"),
 "Xerneas": ("M", "", "Liga Mestra"),
 "Yveltal": ("M?", "", "Liga Mestra"),
 "Zygarde (Complete)": ("M", "Zygarde (10%);Zygarde (50%)", "Liga Mestra"),
 # Geração 7
 "Toxapex": ("G", "Mareanie", "Grande Liga"),
 "Solgaleo": ("M", "Cosmog;Cosmoem", "Liga Mestra"),
 "Lunala": ("M?", "Cosmog;Cosmoem", "Liga Mestra"),
 "Xurkitree": ("R", "", "Elétrico de reide"),
 "Kartana": ("R", "", "Planta de reide"),
 "Necrozma (Dusk Mane)": ("MR", "", "Liga Mestra e reides"),
 "Necrozma (Dawn Wings)": ("MR", "", "Liga Mestra e reides"),
 "Melmetal": ("M", "Meltan", "Liga Mestra"),
 # Geração 8
 "Rillaboom": ("X", "Grookey;Thwackey", "Gigantamax: Planta top em Batalhas Max"),
 "Cinderace": ("X", "Scorbunny;Raboot", "Gigantamax: Fogo top em Batalhas Max"),
 "Inteleon": ("X", "Sobble;Drizzile", "Gigantamax: Água em Batalhas Max"),
 "Corviknight": ("X?", "Rookidee;Corvisquire", "Tanque em Batalhas Max"),
 "Zacian (Crowned)": ("MR", "", "Liga Mestra e Fada/Aço de reide"),
 "Zacian (Hero)": ("M", "", "Liga Mestra"),
 "Zamazenta (Crowned)": ("M", "", "Liga Mestra"),
 "Zamazenta (Hero)": ("MX?", "", "Liga Mestra; tanque em Batalhas Max"),
 # Revisão: úteis que tinham ficado de fora
 "Vigoroth": ("G", "Slakoth", "Grande Liga — use o Vigoroth, NÃO evolua para Slaking"),
 "Charjabug": ("G", "Grubbin", "Grande Liga — use o Charjabug, não precisa evoluir para Vikavolt"),
 "Seismitoad": ("G?", "Tympole;Palpitoad", "Grande Liga"),
 "Hariyama": ("G?", "Makuhita", "Grande Liga"),
 "Chesnaught": ("GU?", "Chespin;Quilladin", "Grande e Ultra Liga (Planta Frenética)"),
 "Ampharos": ("G?", "Mareep;Flaaffy", "Grande Liga (Pulso do Dragão)"),
 "Chandelure": ("R?", "Litwick;Lampent", "Fogo/Fantasma de reide"),
 "Darmanitan (Galarian)": ("R?", "Darumaka (Galarian)", "Gelo de reide"),
 "Houndoom (Mega)": ("R?", "", "Mega Sombrio/Fogo para reides"),
 "Abomasnow (Mega)": ("R?", "", "Mega Gelo para reides"),
}

# Revisão de dezembro/2026 (pesquisa individual dos incertos). Só vale para R (reides) e X (Max):
# G/U/M agora vêm do ranking do PvPoke (ver ferramentas/pvpoke.py).
RX = {
    "Blastoise": "", "Pidgeot (Mega)": "", "Alakazam (Mega)": "R", "Golem": "", "Rampardos": "",
    "Blissey": "RX", "Zapdos": "R", "Moltres": "R", "Houndoom (Mega)": "R", "Abomasnow (Mega)": "R",
    "Darmanitan (Galarian)": "R", "Chandelure": "R", "Corviknight": "X", "Zamazenta (Hero)": "",
    "Zamazenta (Crowned)": "X", "Zacian (Crowned)": "RX",
    # Revisão de 07/12/2026: atacantes de Batalhas Max que tinham ficado de fora
    "Eternatus": "X", "Toxtricity (Amped)": "X", "Toxtricity (Low Key)": "X", "Gigalith": "X",
    # Megas novas (lançadas em 2026)
    "Raichu (Mega X)": "R", "Raichu (Mega Y)": "R", "Dragonite (Mega)": "R", "Starmie (Mega)": "R",
    "Skarmory (Mega)": "R", "Latios (Mega)": "R", "Rayquaza (Mega)": "R", "Delphox (Mega)": "R",
    "Greninja (Mega)": "R", "Chesnaught (Mega)": "R", "Chandelure (Mega)": "R",
    "Latias (Mega)": "", "Malamar (Mega)": "", "Falinks (Mega)": "",
    "Clefable (Mega)": "?", "Victreebel (Mega)": "?", "Staraptor (Mega)": "?",
}
# Formas que só servem para virar outra (pré-evolução fora do PvPoke).
PRE_EXTRA = {"Zacian (Crowned)": ["Zacian (Hero)"], "Zamazenta (Crowned)": ["Zamazenta (Hero)"],
             "Keldeo (Resolute)": ["Keldeo"],
             # Fusões: a forma base é necessária para fundir
             "Kyurem (Black)": ["Kyurem"], "Kyurem (White)": ["Kyurem"],
             "Necrozma (Dusk Mane)": ["Necrozma"], "Necrozma (Dawn Wings)": ["Necrozma"]}
# Notas escritas à mão (somadas às automáticas).
NOTA_EXTRA = {
    "Zacian (Hero)": "Precisa dele para virar Zacian (Crowned)",
    "Zamazenta (Hero)": "Precisa dele para virar Zamazenta (Crowned)",
    "Kyurem": "Precisa dele para fundir com Reshiram/Zekrom",
    "Necrozma": "Precisa dele para fundir com Solgaleo/Lunala",
    "Clefable (Mega)": "Mega nova: ainda sem dados confiáveis de reide",
    "Victreebel (Mega)": "Mega nova: ainda sem dados confiáveis de reide",
    "Staraptor (Mega)": "Mega nova: ainda sem dados confiáveis de reide",
}

ROTULO = {"G": "Grande Liga", "U": "Ultra Liga", "M": "Liga Mestra", "R": "Reides", "X": "Batalhas Max"}
CHAVE = {"G": "grande", "U": "ultra", "M": "mestra", "R": "reides", "X": "max"}


def rx_de(nome):
    if nome in RX:
        return RX[nome]
    if nome in U:
        return "".join(c for c in U[nome][0] if c in "RX")
    return ""


def gerar(caminho_json, pasta_pvpoke):
    import pvpoke
    d = json.load(open(caminho_json))["pokemon"]
    nomes = {p["nome"] for p in d}
    erros = [n for n in list(U) + list(RX) if n not in nomes]
    for n, (_, pre, _) in U.items():
        erros += [p for p in pre.split(";") if p and p not in nomes]
    if erros:
        sys.exit("Nomes não encontrados: " + ", ".join(sorted(set(erros))))
    por_id, por_nome, ranks, ts = pvpoke.carregar(pasta_pvpoke)
    # nome PvPoke -> nossos nomes
    nosso = {}
    for p in d:
        nosso.setdefault(pvpoke.nome_pvpoke(p["nome"]), []).append(p["nome"])

    # Uso próprio de cada Pokémon
    proprio = {}
    for p in d:
        n = p["nome"]
        rx = rx_de(n)
        # (PvP normal, PvP Sombroso, reides/max, conferir)
        proprio[n] = (pvpoke.uso_pvp(n, ranks), pvpoke.uso_pvp(n, ranks, True), rx.replace("?", ""), "?" in rx)

    # Evoluções: de quem cada um vem (lista do script + família do PvPoke)
    vem_de = {}
    for n, (_, pre, _) in U.items():
        for p in filter(None, pre.split(";")):
            vem_de.setdefault(p, set()).add(n)
    for n, pres in PRE_EXTRA.items():
        for p in pres:
            vem_de.setdefault(p, set()).add(n)
    for p in d:
        g = por_nome.get(pvpoke.nome_pvpoke(p["nome"]))
        fam = (g or {}).get("family") or {}
        if "Mega" in p["nome"] or "Primal" in p["nome"]:
            continue
        # sobe a cadeia de pais
        atual, vistos = fam.get("parent"), set()
        while atual and atual in por_id and atual not in vistos:
            vistos.add(atual)
            pai = por_id[atual]
            for nome_pai in nosso.get(pai["speciesName"], []):
                if nome_pai != p["nome"]:
                    vem_de.setdefault(nome_pai, set()).add(p["nome"])
            atual = (pai.get("family") or {}).get("parent")
    # Correção: no PvPoke a família do Sinistcha está invertida.
    vem_de.pop("Sinistcha", None)
    vem_de.setdefault("Poltchageist", set()).add("Sinistcha")

    def letras(n, sombroso=False):
        """Sombrosos não fazem Dinamax/Megaevolução: Max só conta para a versão normal."""
        normal, somb, rx, _ = proprio[n]
        if sombroso and ("Mega" in n or "Primal" in n):
            return letras(n)
        return set(somb if sombroso else normal) | (set(rx) - ({"X"} if sombroso else set()))

    def lista(ls):
        return ", ".join(ROTULO[c] for c in "GUMRX" if c in ls)

    def texto_proprio(n):
        normal, somb, rx, _ = proprio[n]
        partes = [f"{ROTULO[c]} #{normal[c]}" for c in "GUM" if c in normal]
        partes += [ROTULO[c] for c in "RX" if c in rx]
        t = ", ".join(partes)
        extras = [f"{ROTULO[c]} #{somb[c]}" for c in "GUM" if c in somb and c not in normal]
        if extras:
            t = (t + " · " if t else "") + "Sombroso: " + ", ".join(extras)
        return t

    saida = []
    for p in d:
        n = p["nome"]
        usos, usos_s, notas = set(letras(n)), set(letras(n, True)), []
        conferir = proprio[n][3]
        if usos or usos_s:
            t = texto_proprio(n)
            evos = vem_de.get(n, set())
            pvp_proprio = set(proprio[n][0]) | set(proprio[n][1])
            if pvp_proprio and evos and all(not (pvp_proprio & (letras(e) | letras(e, True))) for e in evos):
                t += " — use sem evoluir"
            notas.append(t)
        for evo in sorted(vem_de.get(n, set())):
            l, ls = letras(evo), letras(evo, True)
            usos |= l
            usos_s |= ls
            if l or ls:
                if l:
                    t = f"Evoluir para {evo}: {lista(l)}"
                    if ls - l:
                        t += f" (Sombroso: {lista(ls - l)})"
                else:
                    t = f"Evoluir para {evo} (só Sombroso): {lista(ls)}"
                notas.append(t)
        if n in NOTA_EXTRA:
            notas.append(NOTA_EXTRA[n])
        novo = "Batalha" if usos or usos_s else "Exp"
        saida.append({
            "dex": p["dex"], "nome": n, "antes": p["status"], "depois": novo,
            "usos": [CHAVE[c] for c in "GUMRX" if c in usos],
            "usos_sombroso": [CHAVE[c] for c in "GUMRX" if c in usos_s],
            "nota": " · ".join(notas) if notas else "Sem uso relevante em batalha: só exp",
            "conferir": conferir, "novo": p.get("_novo", False),
        })
    return saida, ts


def aplicar(caminho_json, pasta_pvpoke):
    """Grava usos/nota/status no pokemon.json e incrementa a versao."""
    import datetime
    s, ts = gerar(caminho_json, pasta_pvpoke)
    dados = json.load(open(caminho_json))
    por_nome = {x["nome"]: x for x in s}
    mudou = 0
    for p in dados["pokemon"]:
        x = por_nome[p["nome"]]
        antes = (p.get("status"), p.get("usos"), p.get("usos_sombroso"), p.get("nota"))
        p["status"] = x["depois"]
        p["usos"] = x["usos"]
        p["usos_sombroso"] = x["usos_sombroso"]
        p["nota"] = x["nota"]
        p["familia_de"] = None
        p.pop("_novo", None)
        mudou += antes != (p["status"], p["usos"], p["usos_sombroso"], p["nota"])
    if mudou:
        dados["versao"] = int(dados.get("versao", 0)) + 1
        dados["atualizado_em"] = datetime.date.today().isoformat()
    with open(caminho_json, "w") as f:
        f.write('{"versao":%d,"atualizado_em":"%s","fonte_pvpoke":"%s","pokemon":[\n' % (
            dados["versao"], dados["atualizado_em"], ts))
        f.write(",\n".join(json.dumps(p, ensure_ascii=False, separators=(",", ":")) for p in dados["pokemon"]))
        f.write("\n]}\n")
    return mudou, dados["versao"]


if __name__ == "__main__":
    # proposta <pokemon.json> <pasta_pvpoke> <saida.json>  -> só gera a proposta para revisão
    # aplicar  <pokemon.json> <pasta_pvpoke>               -> grava no pokemon.json
    sys.path.insert(0, __import__("os").path.dirname(__file__))
    cmd = sys.argv[1]
    if cmd == "aplicar":
        mudou, versao = aplicar(sys.argv[2], sys.argv[3])
        print(f"{mudou} Pokémon mudaram; versao agora = {versao}")
        sys.exit(0)
    s, ts = gerar(sys.argv[2], sys.argv[3])
    json.dump(s, open(sys.argv[4], "w"), ensure_ascii=False)
    from collections import Counter
    print("PvPoke:", ts)
    print(Counter((x["antes"], x["depois"]) for x in s))
    print("conferir:", sum(x["conferir"] for x in s))
