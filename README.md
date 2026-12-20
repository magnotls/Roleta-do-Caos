# Roleta do Caos

Mod de Minecraft Java de desafios sorteados em uma roleta. **Perdeu, morreu.**

## Instalar

1. Instale o [Fabric Loader](https://fabricmc.net/use/installer/) para o Minecraft **26.3**.
2. Coloque na pasta `mods`: a **Fabric API** para 26.3 e o `roleta-do-caos-0.4.0.jar`.
3. Abra o jogo pelo perfil do Fabric.

O `.jar` do último teste fica na ramificação [`resultados`](../../tree/resultados).
Em servidor, o mod precisa estar no servidor e em cada jogador.

## Jogar

| O quê | Como |
|---|---|
| Abrir o menu | tecla **R** (dá para trocar nos Controles) |
| Ligar a Roleta das Cores | menu ou `/roleta cores` |
| Parar tudo | menu ou `/roleta stop` |
| Mudar o tamanho do buraco | `/roleta tamanho 25` (de 4 a 48 blocos) |

O dono do mundo pode usar os comandos mesmo sem cheats. Em servidores, só operadores.

**Roleta das Cores:** sorteia uma entre 12 cores, todas com a mesma chance. Você tem 15 segundos, e o que vale é
**onde você está quando chega a zero**. Aí o mundo em volta some, camada por camada, até a bedrock, e só ficam os
blocos da cor sorteada. Acertou? Você sobra em uma ilha. Errou? Você cai. Se aterrissar vivo em um bloco da cor, foi
**quase**: você tem até o mundo voltar para sair do buraco, ou morre esmagado. Se não, o void faz o resto. Depois de
10 segundos tudo volta como era, e a roleta gira de novo.

- A cor sorteada nunca quebra, para ninguém. O dano de queda é o normal do jogo.
- Todos os jogadores participam do mesmo sorteio, cada um com o seu buraco. Espectadores ficam de fora.
- Quem morre no buraco não perde itens nem experiência.
- A cor vem da textura do bloco, e um bloco pode ter duas: minério de redstone é cinza e vermelho. A lista completa
  está em `src/main/resources/roletadocaos/cores_dos_blocos.json`.
- Vidro comum não tem cor. Estar na água conta como azul, e na lava, como laranja.
- Pular na hora do zero vale pelo último bloco pisado, até meio segundo antes.
- Blocos e baús voltam iguais, inclusive se você usar `/roleta stop` ou fechar o mundo no meio.
- Não voltam: animais que caírem, quadros e molduras soltos. Se o jogo travar ou for encerrado à força com o buraco
  aberto, ele pode ficar no mundo. Use um mundo de teste ou uma cópia.

## Configurar

`config/roletadocaos.json` (reinicie o jogo depois de mudar):

| Campo | Padrão | O que faz |
|---|---|---|
| `giro_segundos` | 6 | duração do giro |
| `revelacao_segundos` | 2 | tempo mostrando a cor antes de valer |
| `cores_desafio_segundos` | 15 | tempo para achar a cor |
| `buraco_segundos` | 10 | quanto tempo o buraco fica aberto |
| `intervalo_segundos` | 3 | pausa antes do próximo giro |
| `buraco_tamanho` | 25 | lado da área que some, em blocos (4 a 48) |
| `manter_inventario` | true | quem cai no buraco fica com os itens |
| `liquidos_contam` | true | água = azul, lava = laranja |
| `volume_interface` | 0.7 | cliques e tique da roleta (0 a 1) |
| `volume_efeitos` | 0.9 | revelação, vitória, derrota (0 a 1) |
| `tamanho_roleta` | 1 | tamanho da roleta na tela (0.4 a 1.3) |

## Desenvolver

- `jogo/Modalidade` são as regras de uma roleta; `jogo/Gerenciador` é o ciclo, igual para todas.
- O servidor sorteia e o cliente só anima, então todos veem o mesmo resultado.
- `ferramentas/` recria as texturas e os sons, todos originais.
- Cada envio ao GitHub compila, testa as regras e joga uma partida automática com prints.

## Falta fazer

Roleta da Morte, Roleta dos Blocos e Roleta de Crafting.
