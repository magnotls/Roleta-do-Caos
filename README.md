# Roleta do Caos

Mod de Minecraft Java de desafios sorteados em uma roleta. **Perdeu, morreu.**

## Instalar

1. Instale o [Fabric Loader](https://fabricmc.net/use/installer/) para o Minecraft **26.3**.
2. Coloque na pasta `mods`: a **Fabric API** para 26.3 e o `roleta-do-caos-0.8.0.jar`.
3. Abra o jogo pelo perfil do Fabric.

O `.jar` do último teste fica na ramificação [`resultados`](../../tree/resultados).
Em servidor, o mod precisa estar no servidor e em cada jogador.

## Jogar

| O quê | Como |
|---|---|
| Abrir o menu | tecla **R** (dá para trocar nos Controles) |
| Ligar a Roleta das Cores | menu ou `/roleta cores` |
| Ligar a Roleta da Morte | menu ou `/roleta morte` |
| Ligar a Roleta dos Blocos | menu ou `/roleta blocos` |
| Ligar a Roleta de Crafting | menu ou `/roleta crafting` |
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
- Ninguém perde itens nem experiência ao morrer, nem pela roleta nem por outra causa.
- A cor vem da textura do bloco, e um bloco pode ter duas: minério de redstone é cinza e vermelho. A lista completa
  está em `src/main/resources/roletadocaos/cores_dos_blocos.json`.
- Vidro comum não tem cor. Estar na água conta como azul, e na lava, como laranja.
- Pular na hora do zero vale pelo último bloco pisado, até meio segundo antes.
- Blocos e baús voltam iguais, inclusive se você usar `/roleta stop` ou fechar o mundo no meio.
- Não voltam: animais que caírem, quadros e molduras soltos. Se o jogo travar ou for encerrado à força com o buraco
  aberto, ele pode ficar no mundo. Use um mundo de teste ou uma cópia.

**Roleta da Morte:** sorteia uma das cores visíveis em volta de você. A mais comum tem 55% de chance, e cada fatia tem
o tamanho da chance dela. Você tem 5 segundos para sair de cima, e então a cor fica proibida por 1 minuto: encostou,
morreu. Sobreviveu? Descansa 10 segundos e a roleta gira de novo, sem repetir cor.

- Encostar é pisar, tocar com o corpo em paredes e tetos ou passar por dentro de plantas. Quebrar e segurar pode.
- A pontinha do pé no bloco vizinho não mata: vale o bloco que está te segurando.
- Quando todas as cores do lugar já saíram, a lista recomeça, mas nunca com a mesma cor duas vezes seguidas.

**Roleta dos Blocos:** sorteia um entre 10 blocos: 5 fáceis, 3 médios e 2 difíceis. O tempo depende da dificuldade
(30 segundos, 2 minutos ou 5 minutos). No zero, tudo em volta some, menos o bloco sorteado. Vale achar no mundo,
fabricar ou tirar da mochila e colocar no chão. Em 70% dos giros, a roleta deixa de fora o que você já tem.

- "Tronco", "folhas", "tábuas" e "lã" aceitam qualquer tipo. Os minérios aceitam a versão de ardósia.
- A lista fica em `jogo/BlocoSorteavel.java`, uma linha por bloco.

**Roleta de Crafting:** sorteia um entre 10 itens para fabricar, em 1, 4 ou 10 minutos conforme a dificuldade. Ganha na
hora em que fabrica. Já ter o item não vale: precisa fabricar outro. No zero, para quem não conseguiu, some tudo.

- A lista fica em `jogo/ItemSorteavel.java`, uma linha por item.

**Sempre ligado, com ou sem roleta:** é meio-dia, não chove, todos enxergam no escuro (sem partículas nem ícone na tela)
e ninguém perde os itens ao morrer. Entre um giro e outro há 10 segundos de espera, sem nada na tela.

## Configurar

`config/roletadocaos.json` (reinicie o jogo depois de mudar):

| Campo | Padrão | O que faz |
|---|---|---|
| `giro_segundos` | 6 | duração do giro |
| `revelacao_segundos` | 2 | tempo mostrando a cor antes de valer |
| `cores_desafio_segundos` | 15 | tempo para achar a cor |
| `morte_preparo_segundos` | 5 | Roleta da Morte: tempo para sair de cima da cor |
| `morte_segundos` | 60 | Roleta da Morte: quanto tempo a cor fica proibida |
| `morte_intervalo_segundos` | 10 | Roleta da Morte: descanso entre uma cor e outra |
| `morte_mostrar_aviso` | false | Roleta da Morte: mostra a cor e o cronômetro durante a proibição |
| `blocos_facil_segundos`, `blocos_medio_segundos`, `blocos_dificil_segundos` | 30, 120, 300 | Roleta dos Blocos: tempo de cada dificuldade |
| `blocos_evitar_mochila` | 0.7 | Blocos e Crafting: chance de deixar de fora o que você já tem |
| `crafting_facil_segundos`, `crafting_medio_segundos`, `crafting_dificil_segundos` | 60, 240, 600 | Roleta de Crafting: tempo de cada dificuldade |
| `sempre_dia` | true | sempre meio-dia e sem chuva |
| `visao_noturna` | true | todos enxergam no escuro |
| `buraco_segundos` | 10 | quanto tempo o buraco fica aberto |
| `intervalo_segundos` | 10 | pausa antes do próximo giro |
| `buraco_tamanho` | 25 | lado da área que some, em blocos (4 a 48) |
| `manter_inventario` | true | liga sozinho o `keep_inventory` do jogo ao abrir o mundo |
| `liquidos_contam` | true | água = azul, lava = laranja |
| `volume_interface` | 0.7 | cliques e tique da roleta (0 a 1) |
| `volume_efeitos` | 0.9 | revelação, vitória, derrota (0 a 1) |
| `tamanho_roleta` | 1 | tamanho da roleta na tela (0.4 a 1.3) |

## Desenvolver

- `jogo/Modalidade` são as regras de uma roleta; `jogo/Gerenciador` é o ciclo, igual para todas.
- O servidor sorteia e o cliente só anima, então todos veem o mesmo resultado.
- `ferramentas/` recria as texturas e os sons, todos originais.
- Cada envio ao GitHub compila, testa as regras e joga uma partida automática com prints.
