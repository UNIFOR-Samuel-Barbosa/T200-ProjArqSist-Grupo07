# Fase 7 — Evolução livre: o Fantasma teleportador

Melhoria escolhida: **um novo inimigo com comportamento próprio**, o **Fantasma** (`F`). Ele fica parado por **2 a 4 turnos** e então **some e reaparece de surpresa em um dos quatro cantos do mapa**, sorteado. Nunca reaparece onde já está nem em célula com passageiro. O inimigo clássico (`X`) continua andando ao acaso, como antes.

- Na tela **Nova missão**, a opção **Fantasmas teleportadores** (tecla `F4`, ou toque/clique na linha) liga o modo. Desligada por padrão: sem ela, a partida é igual à da Fase 6, com os mesmos sorteios.
- Com a opção: 1 Fantasma em Fácil e Médio, 2 em Difícil, **somados** aos inimigos clássicos.
- Colidir com um Fantasma (inclusive ele reaparecer na sua célula) tem o custo de qualquer colisão: −1 vida, −5 pontos. O ranking e o servidor não mudaram: não sabem do modo.
- O sprite do Fantasma tem 2 quadros (opaco e "piscando"), então ele pisca enquanto espera.
- Ao terminar a missão, **Voltar ao menu** fica disponível em desktop e toque; na vitória também há **Abrir ranking**. Se o envio ao servidor falhar, pode-se tentar novamente.
- No modo convidado, tocar no campo de nome em Nova missão abre o teclado nativo do celular; no desktop, o nome é digitado pelo teclado físico.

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

**Servidor**

```powershell
cd fase-7\servidor
.\gradlew.bat test
$env:SERVIDOR_ENDERECO = "0.0.0.0"
.\gradlew.bat bootRun --console=plain
# conferir: curl http://localhost:8080/api/saude -> {"status":"ok"}
```

Por padrão, o servidor escuta apenas em `127.0.0.1`. Para acessá-lo de um celular na rede local, defina `SERVIDOR_ENDERECO=0.0.0.0` antes de iniciar. Use somente uma rede confiável e permita a porta 8080 apenas no perfil privado do firewall; não exponha este servidor de desenvolvimento diretamente à internet. No celular, use o IPv4 atual do PC (consulte `ipconfig`) e teste `http://<IP-ATUAL-DO-PC>:8080/api/saude`.

**APK debug** (requer Android SDK, plataforma 35 e build-tools 34; o módulo só entra no build com o SDK configurado):

```powershell
cd fase-7\cliente
.\gradlew.bat :android:assembleDebug
adb install -r android\build\outputs\apk\debug\android-debug.apk
```

No celular físico, configure o IPv4 atual do PC e a porta 8080 na Tela Servidor; `localhost` apontaria para o próprio telefone. No emulador, o servidor da máquina anfitriã é `http://10.0.2.2:8080`. O APK debug aceita HTTP; release exige HTTPS. `-PservidorPadrao` é opcional; não fixe no README o IP variável de uma máquina. Para publicação, veja `servidor/DEPLOY.md`.

Para regenerar a imagem: `java tools/GeradorDoFantasma.java` (na raiz do cliente).

## Testes

- `TeleporteTest`: só reaparece em cantos, espera de 2 a 4 turnos entre teleportes, nunca para onde já está nem para célula proibida, visita os 4 cantos com o tempo, mesma semente repete o caminho, funciona em outros tamanhos de mapa e cada Fantasma tem a sua contagem.
- `GameSessionFantasmaTest`: numa partida de verdade o Fantasma reaparece no canto da nave e causa colisão; nunca pisa em passageiro nem sai do mapa.
- `MissaoFactoryFantasmasTest`: sem a opção nada muda; com ela, quantidades por dificuldade, células únicas e dentro do mapa, e **passageiros, asteroides e inimigos clássicos ficam nas mesmas células** para a mesma semente.
- `InimigoTest`: o inimigo clássico segue **exatamente** o caminho da Fase 5 (25 sementes × 300 turnos).
- `PatrulhaTest`, `GameSessionSentinelaTest`: o comportamento de patrulha, que continua válido.
- `RecursosCatalogoTest`: confere o tamanho de `fantasma.png` e o símbolo `F`.

Veja o [tutorial](docs/tutorial.md) para o que foi executado aqui e o que precisa ser conferido no seu computador.
