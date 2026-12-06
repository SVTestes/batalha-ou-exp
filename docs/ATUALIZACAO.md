# Atualização mensal dos dados

Faça este processo uma vez por mês e, fora disso, quando sair um Pokémon novo ou um balanceamento de golpes.

## Jeito rápido: pedir ao Claude Code

Abra uma sessão do Claude Code neste repositório e cole esta mensagem:

> Faça a checagem mensal seguindo o docs/ATUALIZACAO.md. Me mostre o que mudou antes de gravar.

O Claude faz os passos abaixo, mostra uma página com o que mudou e só grava depois que você aprovar. Depois do push, o app recebe os dados novos na próxima abertura (no máximo 1 hora), sem reinstalar.

## Fontes

| Para quê | Fonte | Como usar |
|---|---|---|
| Grande, Ultra e Mestra (PvP) | **PvPoke**: [pvpoke.com](https://pvpoke.com) e dados em [github.com/pvpoke/pvpoke](https://github.com/pvpoke/pvpoke) | Automático. O script baixa o ranking geral de cada liga. É a fonte principal, atualizada a cada mudança de golpes. |
| Quais Pokémon já saíram no jogo | **PvPoke** (campo `released` do gamemaster) e a [lista de disponibilidade do Bulbapedia](https://bulbapedia.bulbagarden.net/wiki/List_of_Pok%C3%A9mon_by_availability_in_Pok%C3%A9mon_GO) | O script lista os que faltam na nossa tabela. O Bulbapedia serve para confirmar. |
| Reides (e Rocket/ginásios) | **[Pokebattler](https://www.pokebattler.com/raids/attackers/rankings)**, **[DittoBase](https://www.dittobase.com/pokemon-go/best-attackers)** e **[GO Hub](https://db.pokemongohub.net/best/raid-attackers)** | Manual. Conferir os atacantes novos e as Megas novas. |
| Batalhas Max | **[DittoBase – tanques](https://www.dittobase.com/pokemon-go/best-max-battle-tanks/overall)** e **[DittoBase – atacantes](https://www.dittobase.com/pokemon-go/best-attackers/max-battles/overall)** | Manual. Conferir Dinamax e Gigantamax novos. |
| Novidades do mês | **[Pokémon GO Hub](https://pokemongohub.net)** (posts "This Week in Pokémon GO" e "eventos do mês") e **[Leek Duck](https://leekduck.com)** | Para saber o que estreou: Pokémon, Megas, Gigantamax e mudanças de golpes. |

Os sites de reide e Max não abrem direto a partir do Claude Code na nuvem (a rede bloqueia). Ele consegue pesquisar, mas pode ser mais preciso você olhar o ranking e dizer "o X ficou bom em reides".

## Passo a passo técnico (o que o Claude faz)

1. **Baixar os dados do PvPoke:**
   ```
   python3 ferramentas/pvpoke.py baixar /tmp/pvp
   ```
2. **Ver quem falta na tabela:**
   ```
   python3 ferramentas/pvpoke.py faltando /tmp/pvp
   ```
   Para cada um que falta, adicionar uma linha em `data/pokemon.json` (no lugar certo pela ordem do `dex`, Megas com `.1`, `.2`…). Se o nome no PvPoke for diferente do nosso, incluir no dicionário `NOME` de `ferramentas/pvpoke.py`. Ficam de fora os Pokémon com fantasia (Pikachu com chapéu) e as formas Sombrosas.
3. **Reides e Max:** com as fontes da tabela, atualizar o dicionário `RX` de `ferramentas/analise_usos.py`: `"R"` = reides, `"X"` = Max, `""` = nenhum, `"?"` = ainda sem dados. Megas novas entram aqui.
4. **Gerar a proposta** e mostrar ao Samuel só o que mudou (página de revisão):
   ```
   python3 ferramentas/analise_usos.py proposta data/pokemon.json /tmp/pvp /tmp/proposta.json
   ```
5. **Depois da aprovação, gravar.** Isso atualiza `usos`, `nota` e `status` e incrementa `versao` sozinho:
   ```
   python3 ferramentas/analise_usos.py aplicar data/pokemon.json /tmp/pvp
   ```
6. Commit, push e PR. Os testes do GitHub Actions conferem o JSON (todos com `usos` e `nota`, sem nome repetido).

## Regras

- **Útil em liga** = estar entre os 100 primeiros da Grande ou da Ultra, ou entre os 50 primeiros da Mestra, no ranking geral do PvPoke (vale a versão normal ou a Sombrosa). Para mudar o corte, altere `LIMITE` em `ferramentas/pvpoke.py`.
- Pré-evoluções herdam os usos das evoluções (ex.: Rookidee recebe os do Corviknight). Quando a forma do meio é a boa (ex.: Vigoroth), a nota avisa "use sem evoluir".
- Não editar `usos` à mão no JSON: a próxima rodada apaga. Mude o script.
- Alterações feitas no app ("Editar", "Minhas alterações → Exportar") são do aparelho. Para torná-las permanentes, cole o JSON exportado no Claude Code e peça para aplicar. Se for questão de meta (o Pokémon ficou bom), o lugar certo é o `RX` do script.
