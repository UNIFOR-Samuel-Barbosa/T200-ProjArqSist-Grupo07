# Fase 6 — Android e servidor publicável

## 1. Estado de origem e destino

Na Fase 5 o jogo rodava só no desktop e o servidor só na própria máquina, com o endereço fixado por `-Dmissaomarte.servidor`. Na Fase 6 o mesmo `core` roda no Android e o jogador escolhe o servidor dentro do jogo.

| Fase 5 | Fase 6 |
|---|---|
| Só desktop (lwjgl3) | + módulo `android` (APK), condicional ao SDK |
| Teclado e mouse | + botões virtuais com multitoque, caixa de texto nativa, tecla Voltar, controle |
| Endereço do servidor por propriedade da JVM | Tela **Servidor**; valor salvo vence o padrão do lançador |
| Servidor só local | `/api/saude`, `PORT`, encerramento gracioso, `Dockerfile`, `DEPLOY.md` |
| `FitViewport` | `ExtendViewport` no modo toque (área extra para os botões) |
| Gradle 9.7.1 no cliente | Gradle 8.7 no cliente (exigência do plugin do Android) |

```mermaid
flowchart LR
  subgraph cliente
    l["lwjgl3"] --> g
    an["android: AndroidLauncher"] --> g["core/gdx: telas, ConfigServidorScreen, ControlesDeToque"]
    g --> a["application: ConfiguracaoDoServidor, EnderecoDoServidor"]
    a --> d["domain (regras iguais)"]
    g --> r["gdx.rede: ServidorHttp (Supplier da URL)"]
    r -. implementa .-> p["porta ServidorDoJogo (+ verificarSaude)"]
    a -. usa .-> arm["porta ArmazenamentoDeTexto"]
    pref["gdx.PreferencesArmazenamento"] -. implementa .-> arm
  end
  r -- "HTTP/HTTPS" --> srv["servidor: /api/saude + API"]
```

## 2. Conceitos aplicados

**Um core, vários lançadores.** `core` não sabe se roda em janela ou no celular. Cada lançador (`Lwjgl3Launcher`, `AndroidLauncher`) só monta as peças específicas: onde fica o ranking local, qual o servidor padrão e se o modo é toque. Por isso a tela de configuração, o toque e a regra do jogo são escritos uma vez.

**Modo toque no desktop.** `-Dmissaomarte.toque=true` liga o mesmo código do celular (viewport estendido, botões, caixa nativa) numa janela, para testar sem aparelho. O desktop comum continua igual à Fase 5.

**Viewport que estende o mundo.** O conteúdo do jogo é 800x600. Com `ExtendViewport`, a dimensão que sobra vira área extra do mundo. A partida deixa o conteúdo à esquerda e coloca os botões na área extra à direita (`ControlesDeToque.montar(largura)`); os menus centralizam o conteúdo (`centralizarConteudo()`). O fundo é desenhado cobrindo todo o mundo visível.

**Controles de toque sem libGDX.** `ControlesDeToque` só calcula retângulos e traduz botão em `Acao`; por isso é testado sem janela. Cada dedo é um *ponteiro*: a seta guarda o ponteiro que a pressionou, então dá para segurar uma seta e tocar em Embarcar com outro dedo. Um botão virtual chama o mesmo `jogar(Acao)` da tecla: a sessão nunca sabe de onde a ação veio.

**Precedência do servidor.** `EnderecoDoServidor`: valor salvo > padrão do lançador (`-Dmissaomarte.servidor` no desktop, `-PservidorPadrao` no APK) > `http://localhost:8080`. O armazenamento é pedido por `Supplier` e só lido no primeiro uso, porque as `Preferences` do libGDX não existem antes de `create()`. Valor salvo estragado ou incompleto é ignorado. Só endereço, porta e HTTPS são gravados: **nunca senha nem token** (há teste que confere as chaves gravadas).

**Valor imutável que valida.** `ConfiguracaoDoServidor` é um `record` que recusa o que não é IPv4 válido ou nome de máquina, porta fora de 1 a 65535 e qualquer texto com espaço, barra, arroba ou dois-pontos. Assim `http://x/a@b` nunca é "interpretado" como outro destino. O primeiro bug desta fase foi achado por teste aqui: `LOCAL` era inicializado antes dos `Pattern` estáticos (campos estáticos são inicializados na ordem do texto) e dava `NullPointerException`.

**Testar conexão antes de salvar.** `verificarSaude(config)` consulta `GET /api/saude` no endereço **digitado**, sem usar token e sem gravar nada. A porta `ServidorDoJogo` ganhou o método; `ServidorHttp` recebe um `Supplier<String>` com a URL e o consulta a cada requisição, então salvar um endereço novo vale na próxima chamada, sem recriar o adaptador.

**Digitação nativa.** No celular não há teclado físico. Tocar num campo chama `Gdx.input.getTextInput(...)`; o texto volta por callback (talvez em outra thread) e vai para `Gdx.app.postRunnable`, onde passa pelas **mesmas regras** de digitação (`definirTexto` aplica `digitar` a cada caractere). A senha usa o tipo de teclado `Password` e nunca é preenchida de volta.

**Troca de servidor encerra a sessão.** O token só vale no servidor que o emitiu; manter a sessão ao trocar mostraria "sessão expirada" sem motivo. `MissaoMarteGame.aplicarServidor` descarta a sessão e avisa.

**Compatibilidade com a API 26 do Android.** O compilador do Android converte a *linguagem* (records, `switch` com seta, `var`) mas não cria *métodos* que o sistema não tem. Substituímos no código compartilhado:

| Java 9+ | Troca |
|---|---|
| `List.of(...)`, `List.copyOf(...)` | `Arrays.asList`, `Collections.emptyList`, `Collections.unmodifiableList(new ArrayList<>(x))` |
| `Stream.toList()` | `collect(Collectors.toList())` |
| `String.isBlank()` | `trim().isEmpty()` |
| `String.repeat(n)` | `"...".substring(0, n)` / laço |
| `Files.readString/writeString` | `Files.readAllBytes` + `new String(..., UTF_8)` / `Files.write(..., getBytes(UTF_8))` |
| `StringBuilder.isEmpty()` (Java 15) | `length() == 0` |

**Desvio assumido do enunciado:** `domain` deveria ficar idêntico à Fase 5, mas `Missao` e `Nave` usavam `List.copyOf`. Mudamos **só essas linhas** (devolvem uma lista imutável com o mesmo conteúdo; `UnsupportedOperationException` ao alterar, igual). Nenhuma regra mudou. O diff é pequeno e conferível: `diff -r fase-5/cliente/core/src/main/java/.../domain fase-6/cliente/core/src/main/java/.../domain`.

**Android: build condicional.** `settings.gradle` só inclui o módulo `android` se houver SDK; o `plugin java` é aplicado em todos os módulos *exceto* o `android` (os dois plugins não convivem); o plugin do Android é declarado no próprio `android/build.gradle` para só ser baixado quando necessário. As bibliotecas nativas do libGDX (`.so` por ABI) são extraídas por `copyAndroidNatives`.

**Tráfego em texto puro.** `usesCleartextTraffic` vem de um *manifest placeholder*: `true` no debug (servidor na rede local), `false` no release. A tela Servidor avisa quando o endereço é público e usa HTTP (`avisoDeHttp`). Rede privada = localhost, 10/8, 172.16/12, 192.168/16, 127/8, 169.254/16, nomes sem ponto e `.local`.

**Servidor pronto para publicar.** `/api/saude` é a única rota GET pública e responde só `{"status":"ok"}`. `server.port=${SERVIDOR_PORTA:${PORT:8080}}`; `server.shutdown=graceful` (20 s); jar com nome fixo; `Dockerfile` em duas etapas com usuário sem privilégios, segredo **fora** da imagem e volume em `/dados`.

## 3. Decisões e limitações de segurança

- **Nenhum segredo no cliente nem no APK.** O segredo do token só existe como variável de ambiente do servidor.
- **`-PservidorPadrao` é validado** no Gradle (`https?://host[:porta]`), porque entra no código via `BuildConfig`.
- **`allowBackup=false`**: o backup do Android não copia as preferências.
- **HTTP só no debug.** O release bloqueia tráfego sem criptografia; na internet use HTTPS (as hospedagens terminam o TLS).
- **Sem fixação de certificado** (*certificate pinning*) e sem tela de login biométrico: fora do escopo.
- O ranking local do Android fica na pasta privada do aplicativo (`getFilesDir()`).

## 4. Decisões de projeto

- **`verificarSaude` na porta `ServidorDoJogo`** (e não uma classe à parte): é a mesma fronteira com o servidor e já tem o adaptador e o tratamento de erros.
- **Toque desenhado com `Imagem.BOTAO`** em vez de arte nova: reaproveita o visual dos menus.
- **Botões do fim da partida** ("Continuar", "Reenviar") só existem no modo toque; no teclado seguem Enter e R.
- **Menu com 6 opções** (Servidor é a 6ª, Sair continua 5ª) para não mudar os atalhos antigos.
- **Janela de teste** configurável (`-Dmissaomarte.janela`) para provar 4:3, 16:9 e retrato sem aparelho.

## 5. O que foi e o que não foi verificado

Este trabalho foi escrito num ambiente **sem internet, sem Android SDK e sem OpenGL**; por isso:

**Verificado (executado):**
- Compilação com `javac` (JDK 21 em modo `-source 17`) de `domain`, `application`, `infrastructure` e das classes de `gdx` sem libGDX.
- **96 testes** (46 da Fase 5 que não dependem de libGDX, incluindo o catálogo de recursos, + 50 novos) executados com um *shim* mínimo de JUnit 5: todos passaram. Entre eles, os testes antigos de domínio/aplicação/ranking contra o código já adaptado à API 26.
- Gerador de ícone executado; ícone conferido visualmente.

**Escrito, mas NÃO compilado nem executado (confira no seu computador):**
- Todo código que usa libGDX (`gdx/*Screen`, `PreferencesArmazenamento`, `ServidorHttp`, `Lwjgl3Launcher`, `AndroidLauncher`) e os testes que dependem dele (`TecladoParaAcaoTest`, `JsonDoServidorTest`).
- O módulo Android inteiro (Gradle, manifesto, natives), o `Dockerfile` e o servidor (`SaudeController`, `SaudeApiTest` e os demais testes Spring).
- Não há capturas de tela desta fase.

**Roteiro de validação (execute nesta ordem):**

1. `cd servidor && .\gradlew.bat test` → esperado 25 testes verdes.
2. `cd cliente && .\gradlew.bat test` → esperado 122 testes verdes. Se algo não compilar, o erro mais provável é de assinatura de API do libGDX nas telas novas.
3. `.\gradlew.bat :lwjgl3:run` e conferir que o desktop comum se comporta como na Fase 5 (menu agora com a opção 6).
4. `.\gradlew.bat :lwjgl3:run "-Dmissaomarte.toque=true"` em 1067x600, 800x600 e 600x900: botões visíveis, sem sobreposição, seta repete ao segurar, Embarcar com outro dedo/clique.
5. Tela Servidor: endereço inválido recusado; **Testar conexão** com o servidor ligado ("tudo certo") e desligado (mensagem de erro, jogo não trava); **Salvar**, fechar e abrir: valor mantido; **Restaurar padrão**.
6. Logado, salvar outro servidor: sessão encerrada.
7. Com Android SDK: `.\gradlew.bat :android:assembleDebug` e instalar no aparelho/emulador (`10.0.2.2`). Conferir teclado nativo nos campos, tecla Voltar e a partida completa por toque.
8. Sem SDK: `.\gradlew.bat build` no cliente deve funcionar e imprimir "Android SDK não encontrado".
9. `docker build` e `docker run` conforme `servidor/DEPLOY.md`.

## 6. Limitações e próximos passos

- Em tela **4:3** não há área extra: os botões ficam sobre o painel lateral e podem cobrir o texto "Último turno".
- Deslizar o dedo de uma seta para outra não troca a direção (cada seta precisa ser tocada).
- Só orientação paisagem (`sensorLandscape`); o retrato não foi projetado.
- O HUD ainda cita W/A/S/D no rodapé, que não faz sentido no celular.
- Banco H2 em arquivo: em hospedagem com disco efêmero o ranking some ao reiniciar (veja `DEPLOY.md`).
- APK release sem assinatura configurada.
