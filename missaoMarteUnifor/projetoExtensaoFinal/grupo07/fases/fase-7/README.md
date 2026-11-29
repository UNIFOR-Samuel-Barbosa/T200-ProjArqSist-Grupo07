# Fase 7 — Evolução livre: o Fantasma teleportador

Melhoria escolhida: **um novo inimigo com comportamento próprio**, o **Fantasma** (`F`). Ele fica parado por **2 a 4 turnos** e então **some e reaparece de surpresa em um dos quatro cantos do mapa**, sorteado. Nunca reaparece onde já está nem em célula com passageiro. O inimigo clássico (`X`) continua andando ao acaso, como antes.

- Na tela **Nova missão**, a opção **Fantasmas teleportadores** (tecla `F4`, ou toque/clique na linha) liga o modo. Desligada por padrão: sem ela, a partida é igual à da Fase 6, com os mesmos sorteios.
- Com a opção: 1 Fantasma em Fácil e Médio, 2 em Difícil, **somados** aos inimigos clássicos.
- Colidir com um Fantasma (inclusive ele reaparecer na sua célula) tem o custo de qualquer colisão: −1 vida, −5 pontos. O ranking e o servidor não mudaram: não sabem do modo.
- O sprite do Fantasma tem 2 quadros (opaco e "piscando"), então ele pisca enquanto espera.

## O que mudou em relação à Fase 6

```text
domain/   ComportamentoDoInimigo (interface, padrão Strategy)  ← novo
          MovimentoAleatorio  (o andar do inimigo X, extraído sem mudar nada)  ← novo
          Teleporte           (o comportamento do Fantasma)  ← novo, usado pelo modo
          Patrulha            (patrulha em linha reta; continua disponível e testada, mas o modo não a usa)  ← novo
          Inimigo             agora delega o movimento e o símbolo ao comportamento
application/MissaoFactory     criar(dificuldade, random, limite, comFantasmas)
gdx/      Imagem.FANTASMA, SimboloParaImagem 'F', NovaPartidaScreen (opção), PartidaScreen (parâmetro)
assets/   imagens/fantasma.png (2 quadros), gerado por tools/GeradorDoFantasma.java
servidor/ sem alterações
```

`GameSession`, `Missao`, `EventoTurno` e o servidor não mudaram: um inimigo novo coube inteiro em uma implementação da interface.

> `Patrulha`, `sentinela.png` e o símbolo `S` ficaram de uma versão anterior desta fase. Não são usados pelo jogo, mas estão testados. Se preferir remover, apague `Patrulha.java`, `PatrulhaTest`, `GameSessionSentinelaTest`, `Imagem.SENTINELA`, o `case 'S'` e `tools/GeradorDaSentinela.java`.

## Como executar

```powershell
cd fase-7\cliente
.\gradlew.bat test
.\gradlew.bat :lwjgl3:run
# Menu → Jogar → F4 (Fantasmas) → Enter
.\gradlew.bat :lwjgl3:run "-Dmissaomarte.semente=7"          # mesmo cenário em toda execução
.\gradlew.bat :lwjgl3:run "-Dmissaomarte.toque=true"         # no modo toque a linha da opção também aceita toque
```

Servidor e APK: igual à Fase 6 (`servidor/DEPLOY.md`, `:android:assembleDebug`).

Para regenerar a imagem: `java tools/GeradorDoFantasma.java` (na raiz do cliente).

## Testes

- `TeleporteTest`: só reaparece em cantos, espera de 2 a 4 turnos entre teleportes, nunca para onde já está nem para célula proibida, visita os 4 cantos com o tempo, mesma semente repete o caminho, funciona em outros tamanhos de mapa e cada Fantasma tem a sua contagem.
- `GameSessionFantasmaTest`: numa partida de verdade o Fantasma reaparece no canto da nave e causa colisão; nunca pisa em passageiro nem sai do mapa.
- `MissaoFactoryFantasmasTest`: sem a opção nada muda; com ela, quantidades por dificuldade, células únicas e dentro do mapa, e **passageiros, asteroides e inimigos clássicos ficam nas mesmas células** para a mesma semente.
- `InimigoTest`: o inimigo clássico segue **exatamente** o caminho da Fase 5 (25 sementes × 300 turnos).
- `PatrulhaTest`, `GameSessionSentinelaTest`: o comportamento de patrulha, que continua válido.
- `RecursosCatalogoTest`: confere o tamanho de `fantasma.png` e o símbolo `F`.

Veja o [tutorial](docs/tutorial.md) para o que foi executado aqui e o que precisa ser conferido no seu computador.
