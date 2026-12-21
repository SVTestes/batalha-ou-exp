# Batalha ou Exp — app Android flutuante para Pokémon GO

Projeto pessoal do Samuel. Fale sempre em português com ele. Ele não é desenvolvedor Android: quando precisar que ele faça algo (instalar, autorizar, clicar no GitHub), dê o passo a passo nível iniciante, um passo por vez, dizendo onde clicar e o que deve aparecer na tela.

## O que o app faz

Uma bolinha flutuante fica por cima do Pokémon GO. Tocando nela abre um painel pequeno com um campo de busca: digitando parte do nome de um Pokémon, o app mostra na hora se ele deve ser evoluído **pra batalha** (verde) ou **só pra exp** (âmbar), ou se não tem marcação (cinza).

A referência visual e de comportamento é `referencia/prototipo-web.html` (abre no navegador). O app deve se comportar igual: busca tolerante a erro de digitação, resultado grande no topo, lista de outros resultados abaixo, tipos traduzidos para português.

## Dados

- Fonte: `data/pokemon.json` (1234 entradas; começou da planilha "Pokédex Completa" do Samuel, revisado em dez/2026 por modalidade).
- Campos: `dex`, `nome`, `status` (`Batalha` | `Exp`), `usos` (modalidades em que é útil: `grande`, `ultra`, `mestra`, `reides`, `max`), `usos_sombroso` (o mesmo para a versão Sombrosa), `nota` (explicação curta: posição no ranking, para quem evoluir), `tipo1`, `tipo2`, `total_base`, `evolucao`. `familia_de` ficou sempre null (só existe para versões antigas do app).
- **Uso por liga:** o usuário escolhe no app quais batalhas interessam (padrão: todas). Veredito = BATALHA se `usos` tiver pelo menos uma das escolhidas, senão EXP mostrando "útil em: …". `status` = Batalha se `usos` não for vazio (usado por apps antigos). Alteração local do usuário tem prioridade.
- `usos` é gerado por `ferramentas/analise_usos.py`: Grande/Ultra/Mestra pelo ranking do PvPoke (top 100 / 100 / 50, normal ou Sombroso), Reides/Max pela lista revisada à mão no script. Pré-evoluções recebem os usos das evoluções. Nunca editar `usos` à mão no JSON: mudar o script e rodar `aplicar`.
- Processo mensal de atualização e fontes: `docs/ATUALIZACAO.md`.
- Nomes em inglês (como no Pokémon GO). Busca ignora acentos, maiúsculas, espaços e pontuação.

## Atualização automática dos DADOS (sem reinstalar)

- O JSON vai embutido no APK como fallback.
- Ao abrir o app/painel (no máximo 1 vez por hora), baixa `data/pokemon.json` do branch `main` via URL raw do GitHub, compara `versao` e guarda em cache local. Sem internet: usa o cache ou o embutido.
- Ao mudar dados no repositório, incrementar `versao` no JSON.

## Edição de dados

Dois caminhos, ambos obrigatórios:
1. **No próprio app (rápido):** no cartão do resultado, botão "Editar" para trocar o status (Batalha / Exp / Sem marcação) e botão "Adicionar Pokémon" (nome, dex, tipos, status, de qual Pokémon evolui). Fica salvo no aparelho como alteração local, que tem prioridade sobre o JSON baixado. Mostrar um selo discreto "alterado por você" e opção "desfazer". Tela "Minhas alterações" lista tudo e tem "Exportar" (copiar JSON para colar no Claude Code e tornar permanente no repositório).
2. **Pelo Claude Code:** editar `data/pokemon.json`, incrementar `versao`, commit e push. O app pega na próxima abertura.

## Atualização automática do APP

- GitHub Actions (`.github/workflows/release.yml`): a cada push na `main` que mude código, compila o APK release assinado, usa `versionCode = github.run_number`, `versionName = 1.0.<run_number>`, e publica uma Release com o APK (`batalha-ou-exp.apk`) e um `version.json` (`versionCode`, `versionName`, `apkUrl`, `notas`).
- O app, ao abrir, consulta a última Release. Se houver versão maior, mostra "Nova versão disponível — Atualizar". Ao tocar, baixa o APK e abre o instalador do Android. O Android exige que o usuário toque em "Atualizar" no instalador (fora da Play Store não existe instalação 100% silenciosa); o resto é automático.
- Assinatura: gerar UM keystore uma única vez, guardar em secrets do repositório (`ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD`) e nunca trocar. Se a assinatura mudar, a atualização falha e é preciso desinstalar. Não commitar o keystore. Guardar um backup do keystore e senhas e avisar o Samuel onde ficou.
- Exige repositório **público** para o app baixar Release e JSON sem token. Não colocar nenhum segredo no código.

## Técnico

- Kotlin, Jetpack Compose, minSdk 26, targetSdk atual. Sem bibliotecas pagas, sem servidor próprio, custo zero.
- Sobreposição: foreground service com janela `TYPE_APPLICATION_OVERLAY`. Bolinha arrastável que gruda na borda mais próxima; toque abre/fecha o painel; arrastar a bolinha até um "X" na parte de baixo fecha o serviço. Quando o painel abre, a janela precisa receber foco para o teclado aparecer (tirar `FLAG_NOT_FOCUSABLE`); ao fechar, devolver a flag para não bloquear toques no jogo. Painel compacto (~60% da altura), fecha com voltar ou tocando fora. Botão "Compacto" no painel: vira só a barra de busca no topo com o veredito pequeno (BATALHA/EXP + nome) e outras opções em chips; não escurece nem bloqueia o jogo (toque fora fecha). O modo escolhido fica salvo como padrão; ícone ⤢ volta ao painel completo.
- Primeira abertura: tela simples explicando e pedindo as permissões "Sobrepor a outros apps", notificações (serviço em primeiro plano) e "Instalar apps desconhecidos" (para as atualizações).
- Nome do app: "Batalha ou Exp". Ícone: Pokébola estilizada própria (não usar arte oficial).
- O ambiente do Claude Code pode não ter Android SDK: quem compila é o GitHub Actions. Depois de cada push, acompanhar o workflow (`gh run watch`) e corrigir até ficar verde.

## Fase 2: ler a tela (implementada)

Botão na bolinha "ler tela": captura um quadro com MediaProjection (o Android pede consentimento a cada sessão), roda OCR no aparelho com ML Kit Text Recognition (versão empacotada, gratuita e offline), procura nomes de Pokémon no texto e abre o resultado. Limitação: Pokémon com apelido mostram o apelido, não a espécie; nesse caso cair na busca manual. Implementado: botão 📷 no painel (normal e compacto) e segurar a bolinha. A permissão de captura vale enquanto a bolinha estiver ligada (serviço com tipo `specialUse|mediaProjection`). Ordem de busca do nome (`ocr/LeitorDeTela.kt`): linha de letra maior que é exatamente um nome → linha do doce ("GASTLY CANDY", "Doce de Gastly") quando há apelido → 1 letra de diferença nas linhas grandes. Não achou: abre a busca manual com aviso.
- Tocar na bolinha abre a busca **vazia** (não reabre o último nome).
- Botão 📷 é um **modo** (liga/desliga, fica amarelo e a bolinha ganha um selo azul): ligado, tocar na bolinha já lê a tela. Salvo como padrão. Se a pessoa negar a permissão de captura, o modo desliga.
- **Bolsa (vários Pokémon na tela):** se a leitura achar 3+ nomes (`LocalizadorDeNomes.encontrarTodos`), não abre o painel: desenha uma etiqueta BATALHA/EXP acima de cada nome numa janela que não recebe toques (alpha 0,8 para o toque passar no Android 12+). Uma janela de 1 px com `FLAG_WATCH_OUTSIDE_TOUCH` apaga as etiquetas no próximo toque (ou após 60 s). Números no nome (IV e equipe, ex. "1Kyogre84") são ignorados (`LocalizadorDeNomes.chaves`; Porygon2 tentado antes). Outros apelidos não são reconhecidos.
- **Sombroso:** dados têm `usos_sombroso` (PvP pelo ranking Sombroso do PvPoke; reides iguais; sem Max, pois Sombroso não faz Dinamax). A leitura detecta Sombroso pela cor (`ocr/DetectorSombroso.kt`, calibrado com prints): na bolsa, o ícone de chama lilás acima/à esquerda do nome; na tela de um Pokémon, as chamas roxas do fundo. Etiqueta ganha 🔥. No painel, chip "🔥 Sombroso" troca o veredito (também ligado sozinho quando a leitura detecta).
