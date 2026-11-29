# Fase 6 — Android e servidor publicável

O Missão Marte agora tem um **módulo Android** (APK) e um **servidor pronto para ser publicado** (Docker, `/api/saude`, variáveis de ambiente). As regras do jogo não mudaram: o mesmo `core` roda no desktop e no celular.

- **Toque**: botões virtuais (setas, Embarcar, Som, Abortar) com multitoque e repetição ao segurar; no desktop, `-Dmissaomarte.toque=true` simula o celular.
- **Digitação nativa**: tocar nos campos de login abre o teclado do aparelho (senha com teclado de senha).
- **Tela Servidor** (menu, opção 6): endereço, porta e HTTPS, com validação, **Testar conexão**, **Salvar** e **Restaurar padrão**. Trocar de servidor encerra a sessão.
- **Voltar do Android** e botões de controle (A embarca, B aborta).

## Estrutura

```text
fase-6/
  cliente/
    core/        lógica + libGDX (compartilhado)   .../application/servidor/ConfiguracaoDoServidor, EnderecoDoServidor
                                                    .../gdx/ ControlesDeToque, FormularioDoServidor, ConfigServidorScreen
    lwjgl3/      desktop
    android/     APK (só entra no build se houver Android SDK)
    tools/       GeradorDeIcone.java (ícone do APK) e MontadorDeAssets.java
  servidor/      + /api/saude, Dockerfile, DEPLOY.md, encerramento gracioso
  docs/tutorial.md
```

## Requisitos

- **JDK 17**.
- Internet na primeira execução (wrapper, libGDX, Spring; AGP e libs do Android se for gerar o APK).
- Para o APK: **Android SDK** (plataforma 35 e build-tools 34), via `local.properties` (`sdk.dir=...`) ou `ANDROID_HOME`. Sem SDK o módulo `android` simplesmente não entra no build.

## Como executar

**Servidor**

```powershell
cd fase-6\servidor
.\gradlew.bat test
.\gradlew.bat bootRun --console=plain
# conferir:  curl http://localhost:8080/api/saude   ->   {"status":"ok"}
```

**Cliente no desktop**

```powershell
cd fase-6\cliente
.\gradlew.bat test
.\gradlew.bat :lwjgl3:run                                   # como na Fase 5
.\gradlew.bat :lwjgl3:run "-Dmissaomarte.toque=true"        # simula o celular (janela 1067x600)
.\gradlew.bat :lwjgl3:run "-Dmissaomarte.toque=true" "-Dmissaomarte.janela=800x600"   # 4:3, sem área extra
```

Propriedades do desktop: `missaomarte.servidor` (servidor **padrão**; o salvo na tela Servidor vence), `missaomarte.toque`, `missaomarte.janela` (`LARGURAxALTURA`), `missaomarte.semente`, `missaomarte.semaudio`.

**APK**

```powershell
cd fase-6\cliente
.\gradlew.bat :android:assembleDebug "-PservidorPadrao=http://192.168.0.10:8080"
# saída: android\build\outputs\apk\debug\android-debug.apk
adb install -r android\build\outputs\apk\debug\android-debug.apk
```

Emulador: o servidor da máquina anfitriã é `http://10.0.2.2:8080`. O APK **debug** aceita HTTP (rede local); o **release** só aceita HTTPS.

## Controles

| | Teclado | Toque / controle |
|---|---|---|
| Mover | W A S D / setas (segurar repete) | setas virtuais (segurar repete); direcional do controle |
| Embarcar | E | botão **Embarcar**; botão A do controle |
| Abortar | Q / Esc | botão **Abortar**; botão B; tecla Voltar do Android |
| Som | M | botão **Som** |
| Menu | 1 a 6 | toque nos botões |

Tela Servidor: `Tab`/setas trocam de campo, `F2` HTTPS, `F3` testar, `F4` restaurar padrão, `Enter` salva, `Esc` volta.

## Testes

Novos nesta fase: `ConfiguracaoDoServidorTest`, `EnderecoDoServidorTest`, `ControlesDeToqueTest`, `FormularioDoServidorTest`, ampliações em `FormularioDeLoginTest`, `TecladoParaAcaoTest`, `JsonDoServidorTest`, e `SaudeApiTest` no servidor.

Veja no [tutorial](docs/tutorial.md) o que foi executado de fato e o que ainda precisa ser conferido no seu computador e no celular.
