# Fase 7 — Evolução livre: o Fantasma teleportador

## 1. Estado de origem e destino

Na Fase 6 todos os inimigos andavam ao acaso e o comportamento estava escrito dentro de `Inimigo.mover`. Para ter um segundo tipo de inimigo sem espalhar `if` pelo código, extraímos o comportamento para uma interface e criamos o Fantasma, que se teleporta.

| Fase 6 | Fase 7 |
|---|---|
| Um só tipo de inimigo (`X`), movimento aleatório dentro de `Inimigo` | `Inimigo` + `ComportamentoDoInimigo`: `MovimentoAleatorio` (`X`) e `Teleporte` (`F`); `Patrulha` (`S`) também existe, mas não é usada pelo modo |
| `MissaoFactory.criar(dif, random, limite)` | + `criar(dif, random, limite, comFantasmas)`; a versão antiga delega com `false` |
| Imagem do inimigo por símbolo `X` | + símbolo `F` → `Imagem.FANTASMA` (e `S` → `SENTINELA`, sem uso no jogo) |
| Nova missão: nome e dificuldade | + opção "Fantasmas teleportadores" (`F4`/toque) |

```mermaid
classDiagram
  class Inimigo {
    -Posicao posicao
    -ComportamentoDoInimigo comportamento
    +mover(Random, int, Predicate) void
    +simbolo() char
  }
  class ComportamentoDoInimigo {
    <<interface>>
    +proxima(Posicao, Random, int, Predicate) Posicao
    +simbolo() char
  }
  class MovimentoAleatorio
  class Teleporte {
    -int restante
  }
  class Patrulha {
    -int dx
    -int dy
  }
  Inimigo --> ComportamentoDoInimigo
  ComportamentoDoInimigo <|.. MovimentoAleatorio
  ComportamentoDoInimigo <|.. Teleporte
  ComportamentoDoInimigo <|.. Patrulha
```

## 2. Conceitos aplicados

**Strategy.** O que varia (como escolher a próxima célula) fica atrás de uma interface; o que não varia (posição, colisão, pontos) continua em `Inimigo`, `Missao` e `GameSession`. Um terceiro tipo de inimigo seria só mais uma implementação de `ComportamentoDoInimigo`. O comportamento também devolve o `simbolo()`, e a interface escolhe a imagem por ele, sem `instanceof` (o mesmo mecanismo que já escolhia a imagem de passageiros e asteroides).

**Refatorar sem mudar o comportamento.** Extrair `MovimentoAleatorio` não podia alterar o jogo: ele usa o mesmo `random.nextInt(4)` e as mesmas regras. Em vez de confiar na leitura do código, `InimigoTest` guarda uma cópia do algoritmo da Fase 5 e compara posição a posição, 300 turnos, em 25 sementes, e confere que ambos consumiram o mesmo número de sorteios.

**Sorteios e reprodução por semente.** O jogo usa um único `Random` por partida, e a semente (`-Dmissaomarte.semente`) reproduz o cenário. O Fantasma **usa** esse `Random` (para a espera e para o canto), então a mesma semente repete o mesmo caminho. Para não mudar o jogo padrão, a fábrica coloca os Fantasmas **depois** de tudo: com a mesma semente, passageiros, asteroides e inimigos clássicos saem nas mesmas células com ou sem o modo (há teste para 3 dificuldades × 30 sementes). Com o modo ligado, os sorteios dos Fantasmas se misturam aos dos clássicos durante a partida; isso é esperado e continua reproduzível pela semente.

**Regra do Teleporte.** Na primeira jogada sorteia uma espera de 2 a 4 turnos. Enquanto a espera não acaba, fica parado. Quando acaba, escolhe ao acaso entre os cantos do mapa que **não** são a posição atual e **não** são proibidos (com passageiro), e sorteia a próxima espera. Se nenhum canto servir, continua parado e tenta no ciclo seguinte. A ordem fixa dos cantos (`cantosDoMapa`) importa: sem ela, a mesma semente poderia escolher outro canto.

**A surpresa e a justiça.** O Fantasma não conhece a posição da nave (a interface só recebe a regra de células proibidas), então ele não "caça" o jogador: se reaparecer na célula da nave, é coincidência (só acontece se a nave estiver num canto) e conta como colisão comum. O que o jogador aprende é a **cadência**: 2 a 4 turnos de calma, depois um canto novo. O sprite pisca (quadro 2 meio transparente) para sugerir o teleporte.

**Estado dentro do comportamento.** `Teleporte` guarda quantos turnos de espera faltam, então cada Fantasma tem a sua instância (a fábrica cria um `new Teleporte()` por inimigo). `MovimentoAleatorio` não tem estado.

**Imagem por código.** `tools/GeradorDoFantasma.java` desenha `fantasma.png` (fantasma lilás com faíscas, 2 quadros) com Java2D, sem arquivos de terceiros. O catálogo `Imagem.FANTASMA` declara 64x64 com 2 quadros; `RecursosCatalogoTest` confere que o arquivo bate com isso.

## 3. Decisões e limitações de segurança

- Nenhuma mudança de rede, de servidor ou de armazenamento: o modo não é enviado, então não há entrada nova para validar.
- O modo é uma escolha local do jogador. Como o servidor só guarda dificuldade, resultado, pontos, tempo e movimentos, **partidas com e sem Fantasmas entram no mesmo ranking**. Isso não impede trapaça (o servidor já confiava no cliente na Fase 5), mas aqui a diferença é de dificuldade, não de pontuação indevida.

## 4. Decisões de projeto

- **Opção desligada por padrão.** O jogo padrão fica idêntico ao da Fase 6 (mesma semente, mesmo cenário). Quem quer o desafio extra liga com `F4`.
- **Strategy em vez de subclasses de `Inimigo`.** `Inimigo` é `final`; compor um comportamento evita herança e mantém `Missao` falando só com `Inimigo`.
- **Cantos em vez de qualquer célula.** Reaparecer só nos 4 cantos mantém a surpresa de *quando* e *onde* (4 opções) sem teleportar sobre a nave no meio do mapa a todo instante, o que seria injusto.
- **Quantidade por dificuldade na fábrica** (1, 1, 2), sem mexer no enum `Dificuldade` do domínio.
- **`Patrulha` mantida.** Era o comportamento da primeira versão desta fase; continua implementando a interface e testada, e mostra que trocar o comportamento do modo é mudar uma linha da fábrica.
- **Tunelamento aceito.** A colisão é por igualdade de célula depois que todos se movem. É a mesma regra dos inimigos clássicos; mudá-la alteraria o jogo inteiro.

## 5. O que foi e o que não foi verificado

**Verificado (executado):**
- `javac` (JDK 21, `-source 17`) compilou `domain`, `application` e `infrastructure`.
- **135 testes** sem libGDX executados com um *shim* mínimo de JUnit 5, todos passando: os 96 da Fase 6 + 39 novos (`TeleporteTest`, `GameSessionFantasmaTest`, `MissaoFactoryFantasmasTest`, `InimigoTest`, `PatrulhaTest`, `GameSessionSentinelaTest` e os símbolos `S` e `F` no catálogo). `RecursosCatalogoTest` confirmou que `fantasma.png` tem 128x64 (2 quadros de 64x64).
- As imagens foram geradas e conferidas visualmente.

**Escrito, mas NÃO compilado nem executado:** as mudanças em `NovaPartidaScreen`, `PartidaScreen` (usam libGDX) e tudo o que a Fase 6 já listava como não verificado (Android, Docker, servidor Spring). Não há capturas de tela.

**Roteiro de validação:**
1. `cd cliente && .\gradlew.bat test` deve passar.
2. `.\gradlew.bat :lwjgl3:run`, Jogar, `F4` ligando os Fantasmas: a linha mostra `[x]`; o mapa tem `F` além dos `X`.
3. Observar um Fantasma por ~20 turnos: pisca parado e some, reaparecendo num dos 4 cantos a cada 2 a 4 turnos.
4. Sem `F4`: o mapa é o mesmo da Fase 6 para a mesma `-Dmissaomarte.semente`.
5. Ficar num canto até o Fantasma reaparecer em cima: perde vida e 5 pontos, como nos demais inimigos.
6. Conferir que a linha "Fantasmas teleportadores" não encosta no botão "Enter Decolar!" (posição escolhida só por cálculo).

## 6. Limitações e próximos passos

- O Fantasma não aparece na legenda do jogo; só a mensagem inicial o menciona.
- Não há aviso visual de que o teleporte está perto (um efeito de brilho no canto de destino ajudaria).
- Possíveis extensões pela mesma interface: um perseguidor, ou combinar teleporte e patrulha.
- O modo não aparece no histórico nem no ranking global.
