# Mods One Mapas — Java e Bedrock

Sete mods de raças (6 raças + o Deus, só para operadores) com transformação para Minecraft **Java** (servidor Paper **1.21 até 26.3**) e **Bedrock** (Add-ons 1.26.30+),
todos interligados pelo mod-núcleo **One Mapas Official Mods Container**.

| Mod | Transformação | Forma normal | Forma transformada | Fraqueza / Inimigo |
|---|---|---|---|---|
| 🐺 **Lobisomem** | Forma de Lobo | visão noturna à noite | maior (1.3×), força, velocidade, salto, regeneração, mordida que sangra, fome acelerada. **Só à noite; lua cheia força a transformação; volta ao amanhecer** | armas de **ouro** ("prata") dão dano 2× · inimigo: Vampiro |
| 🦇 **Vampiro** | Forma de Morcego | rouba vida ao atacar, forte à noite, queima ao sol sem capacete | minúsculo (0.35×), **voa**, mais rápido, roubo de vida 50% | sol, armas de **madeira** (estaca) dão dano 2× · inimigo: Lobisomem |
| ⛏️ **Anão** | Fúria da Montanha | baixinho (0.72×), mais vida, minera rápido, vê no subterrâneo, 25% de minério em dobro | pele de pedra (armadura/resistência), força, pressa III, 50% de minério em dobro | inimigo: Orc |
| ✨ **Fada** | Forma Alada | minúscula (0.5×), veloz, sem dano de queda | 0.3×, **voa**, pó de fada que cura jogadores perto | ferro frio (Java) · inimigo: Orc |
| 🏹 **Elfo** | Graça Élfica | alto, ágil, flechas mais fortes | invisível, muito rápido, salto alto, flechas com dano dobrado | inimigo: Orc |
| 🪓 **Orc** | Fúria Orc | grande (1.15×), mais vida e dano, machados +20% | gigante (1.45×), **rugido** que fere e empurra todos em volta, força enorme | inimigos: Elfo e Anão |
| 👑 **Deus** *(somente operadores)* | Forma Divina | **todos os poderes das raças**: sempre voa, regenera, força, velocidade, pressa, roubo de vida, mordida, flechas fortes, minério em dobro, +10 corações | gigante (1.6×), rugido com raios, aura que cura aliados, +20 corações | **sem fraquezas** (imune a queda, fogo, sol, prata, estaca) · inimigo de todas as raças |

**Rivalidades (interligação):** atacar uma raça inimiga causa **+25% de dano**.

## Versão
Versão atual: **1.2.0** (arquivo [`VERSAO`](VERSAO)). **A cada nova versão, todos os pacotes sobem de versão juntos**:
os jars, o `plugin.yml`, os `manifest.json` do Bedrock e as dependências entre os packs.
Sempre atualize **o Container e as raças juntos**, na mesma versão.

| Versão | Mudanças |
|---|---|
| 1.4.0 | Terror: **o Vulto agora é ativo** — persegue, ataca e mexe no mundo (com limites) |
| 1.3.0 | Novo mod **Terror** (Java e Bedrock) |
| 1.2.1 | **Correção:** plugins agora carregam em servidores **Paper 1.21 a 26.3** (antes só 26.3); atributos e sons pelo nome |
| 1.2.0 | Java: **Grimório das Raças** e **Amuleto de Transformação** (funcionam no celular/Bedrock); Agachar + F sem raça abre o menu; `/raca itens` |
| 1.1.0 | Raça **Deus** (só operadores); o Container passa a aceitar raças restritas; Bedrock usa `@minecraft/server` 2.1.0 |
| 1.0.0 | Container + Lobisomem, Vampiro, Anão, Fada, Elfo e Orc |

Para lançar uma nova versão: `python3 versao.py patch|minor|major` (ou `python3 versao.py 1.4.2`).
Esse comando sobe a versão em tudo, compila e atualiza a pasta `downloads/`.

## 👁️ Mod de Terror (One Mapas - Terror)
Um mod de **medo**: quanto mais escuro, mais fundo na caverna, mais tarde da noite e mais sozinho você estiver, mais o **Medo** sobe.
Aparece uma barra de Medo (no topo no Java, na barra de ações no Bedrock). Luz, companhia e dormir acalmam.

| Medo | O que pode acontecer |
|---|---|
| 25%+ | sons atrás de você (porta, baú, caverna, passos se aproximando) |
| 40%+ | sussurros no chat |
| 50%+ | a tela escurece por alguns segundos |
| 60%+ | **o Vulto** chega (veja abaixo) |
| 75%+ | batida de coração |

**O Vulto** (desde a 1.4.0) é uma criatura alta e escura que **pode fazer de tudo no mundo**:
- persegue e **ataca** você, abre e quebra portas pelo caminho, e aparece **colado atrás de você**;
- **apaga** tochas, lanternas, velas e fogueiras, **abre e fecha** portas, alçapões e portões, e mexe nos **baús**;
- **quebra blocos** (vidros primeiro), deixa **placas** com mensagens ("ESTOU AQUI", "OLHE PARA TRÁS"…) e põe **teias** nos seus pés;
- **atira flechas**, joga **cegueira ou lentidão**, **arranca o item da sua mão** (ele cai no chão) e **embaralha sua hotbar**;
- fica até 90 s, ou até o medo baixar. Ele pode ser morto (60 de vida), e matar o Vulto zera o medo.

**Feito para não travar nem fechar o jogo:**
- **Nenhum item some:** o que ele quebra ou arranca cai no chão. Ele nunca mexe em blocos com inventário (baús, fornalhas…) nem em blocos inquebráveis (bedrock, portais, obsidiana…).
- **Sem fogo e sem explosão.** Os raios são só som e visual.
- **Ações limitadas:** uma a cada 2–5 s, e no máximo **25 mudanças no mundo por aparição**, sempre perto do jogador (raio de 8) e só em chunks carregados.
- **Um Vulto por jogador.** No Bedrock ele ainda tem um timer próprio de 120 s, que o apaga mesmo se o script parar.
- Os erros são ignorados com segurança (só aparecem no log), e Vultos que sobrarem são apagados ao abrir o mundo ou reiniciar o servidor.
- Modo criativo e espectador nunca sentem medo.
- **Só a parte que mexe no mundo** pode ser desligada: `vulto-mexe-no-mundo: false` no `config.yml` (Java) ou `/scriptevent omomc:vulto_mundo off` (Bedrock).

**Raças (interligação com o Container):** Deus não sente medo; Vampiro e Lobisomem sentem metade; Orc 70%; Anão 80%; Fada 120%.

**Comandos:**
- Java: `/terror off` / `/terror on` / `/terror` (status). Admin: `/terror intensidade 0-3` (0 desliga). Mais opções no `config.yml`.
- Bedrock (com cheats): `/scriptevent omomc:terror off|on|status` e `/scriptevent omomc:terror_intensidade 0-3`.

Arquivos: `OneMapas-Terror-<versão>.jar` (Java) e `OneMapas-Terror-<versão>.mcaddon` (Bedrock). Ambos precisam do Container.

## ⚠️ Obrigatório: One Mapas Official Mods Container
Nenhum mod de raça funciona sozinho. O Container é quem:
- guarda a raça de cada jogador e abre o **menu de escolha**;
- faz a **transformação** (tempo de espera, título na tela, partículas);
- muda o **tamanho** do jogador, libera o **voo** e aplica as **rivalidades**;
- oferece a API que os 6 mods usam para conversar entre si.

---

## Java (Paper 1.21 até 26.3)
Arquivos na pasta [`downloads/`](downloads): `OneMapasOfficialModsContainer-<versão>.jar` + os mods que quiser (`OneMapas-Lobisomem-<versão>.jar`, …).

1. Servidor **Paper** (ou Purpur/Folia baseado em Paper) de **1.21 até 26.3**, com **Java 21** ou mais novo. Não funciona em Spigot/CraftBukkit puro.
2. Coloque o Container e os mods de raça na pasta `plugins/` e reinicie.
3. Funciona com o cliente Java normal (sem instalar nada no PC dos jogadores).

**Como jogar**
- Ao entrar pela primeira vez você recebe o **Grimório das Raças** (usar = escolher raça) e o **Amuleto de Transformação** (usar = transformar / voltar). Perdeu? `/raca itens`.
- **Agachar + F** (trocar de mão): sem raça abre o menu de escolha; com raça transforma / volta ao normal.
- `/raca` abre o menu; `/raca transformar` transforma.
- Dar o Grimório por comando (1.21 até 1.21.4):
  `minecraft:give @s minecraft:book[minecraft:custom_name='{"text":"Grimorio das Racas","color":"light_purple","italic":false}',minecraft:enchantment_glint_override=true,minecraft:custom_data={PublicBukkitValues:{"onemapascontainer:item":"grimorio"}}]`
- Dar o Grimório por comando (1.21.5 até 26.x):
  `minecraft:give @s minecraft:book[minecraft:custom_name={text:"Grimorio das Racas",color:"light_purple",italic:false},minecraft:enchantment_glint_override=true,minecraft:custom_data={PublicBukkitValues:{"onemapascontainer:item":"grimorio"}}]`
- Para o Amuleto, troque `book` por `amethyst_shard`, o nome por `Amuleto de Transformacao` e `"grimorio"` por `"amuleto"`.
- Jogadores do **Bedrock/celular** que entram no servidor Java: usem o Grimório e o Amuleto (não precisa de tecla F).
- `/raca info`, `/raca lista`, `/raca remover`.
- Admin: `/raca definir <jogador> <raça|nenhuma>` (permissão `onemapas.admin`).
- **Deus:** só quem é operador (`/op`) ou tem a permissão `onemapas.raca.deus` consegue pegar. Quem perde o op perde a raça.
- `plugins/OneMapasContainer/config.yml`: trocar de raça permitido, tempo de espera, multiplicador de rivalidade.

**Compilar:** `cd java && mvn package` (Java 21) → jars em `java/dist/`.

## Bedrock (Add-ons, 1.26.30+)
Arquivos na pasta [`downloads/`](downloads):
- `OneMapas-TODOS-<versão>.mcaddon` — tudo de uma vez (mais fácil), **ou**
- `OneMapasOfficialModsContainer-<versão>.mcaddon` + os `.mcpack` das raças que quiser.

1. Abra o arquivo no celular/PC → o Minecraft importa sozinho.
2. Nas configurações do mundo, ative em **Pacotes de comportamento** o Container **e** os mods de raça (o pacote de recursos do Container entra junto).
3. O Container sobrescreve o `player.json` (para mudar o tamanho). Não use junto com outro add-on que também altere o jogador.

**Como jogar**
- Ao entrar você recebe o **Grimório das Raças** (escolher raça) e o **Amuleto de Transformação** (usar = transformar/voltar).
- **Deus:** só aparece liberado para operadores do mundo; quem perde o cargo de operador perde a raça.
- Voo (Fada, Vampiro-morcego e Deus): **segure pular** para subir, **agache** para descer, solte para planar.
- Comandos (com cheats): `/scriptevent omomc:menu`, `/scriptevent omomc:transformar`, `/scriptevent omomc:lista`, `/scriptevent omomc:permanente true|false`.

**Gerar os arquivos:** `./bedrock/build.sh` → `dist/bedrock/`.

---

## Para criar um novo mod de raça
**Java:** dependa do Container (`depend: [OneMapasContainer]`), estenda `br.onemapas.container.api.Raca` (sobrescreva `permissao()` para restringir a raça) e chame
`OneMapasContainer.api().registrar(this, new MinhaRaca())`. Eventos: `RacaDefinidaEvent`, `TransformacaoEvent`.

**Bedrock:** declare o Container como dependência no `manifest.json`, copie `bedrock/tools/omomc.js` e chame
`registrar({id, nome, cor, transformacao, descricao, escala:[normal,transf], voa:[normal,transf], inimigos, soNoite, permissao:"op"}, {tick, aoTransformar, aoDestransformar})`.

## Fontes consultadas
- PaperMC — API oficial `io.papermc.paper:paper-api` 26.3 (repo.papermc.io); o código Java foi compilado contra ela
- Mojang — `bedrock-samples` (player.json, IDs de partículas e sons oficiais) em github.com/Mojang/bedrock-samples
- npm — tipos oficiais `@minecraft/server` 2.1.0 e `@minecraft/server-ui` 2.0.0 (os scripts foram verificados com TypeScript contra eles)

> Ainda não testado dentro do jogo (servidor Paper e Bedrock não puderam ser baixados neste ambiente). Relate bugs nas Issues.
