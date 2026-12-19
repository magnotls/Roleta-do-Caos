# Roleta do Caos

Mod de Minecraft Java de desafios sorteados em uma roleta. **Perdeu, morreu.**

## Instalar

1. Instale o [Fabric Loader](https://fabricmc.net/use/installer/) para o Minecraft **26.3**.
2. Coloque na pasta `mods`: a **Fabric API** para 26.3 e o `roleta-do-caos-0.1.0.jar`.
3. Abra o jogo pelo perfil do Fabric.

O `.jar` do último teste fica na ramificação [`resultados`](../../tree/resultados).
Em servidor, o mod precisa estar no servidor e em cada jogador.

## Jogar

| O quê | Como |
|---|---|
| Abrir o menu | tecla **R** (dá para trocar nos Controles) |
| Ligar a Roleta das Cores | menu ou `/roleta cores` |
| Parar tudo | menu ou `/roleta stop` |

O dono do mundo pode usar os comandos mesmo sem cheats. Em servidores, só operadores.

**Roleta das Cores:** sorteia uma entre 12 cores, todas com a mesma chance. Você tem 30 segundos para pisar em um
bloco dessa cor. Se não conseguir, cai um raio e você morre. Depois a roleta gira de novo sozinha.

- Todos os jogadores do servidor participam do mesmo sorteio. Espectadores ficam de fora; o modo criativo também morre.
- A cor é a que o bloco aparenta, não a do nome: terracota ciano, por exemplo, conta como cinza.
- Vidro comum não tem cor. Estar na água conta como azul, e na lava, como laranja.
- Morrer de outra coisa durante a rodada também é derrota.
- O raio é só efeito: não queima nem quebra nada. O mod não altera blocos do mundo.

## Configurar

`config/roletadocaos.json` (reinicie o jogo depois de mudar):

| Campo | Padrão | O que faz |
|---|---|---|
| `giro_segundos` | 6 | duração do giro |
| `revelacao_segundos` | 2 | tempo mostrando a cor antes de valer |
| `cores_desafio_segundos` | 30 | tempo para achar a cor |
| `resultado_segundos` | 4 | pausa depois do resultado |
| `intervalo_segundos` | 5 | pausa antes do próximo giro |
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
