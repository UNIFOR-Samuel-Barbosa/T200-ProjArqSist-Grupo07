# Relatório Técnico — Evolução do Missão Marte Unifor
**Disciplina:** Arquitetura de Sistemas | **Curso:** Ciência da Computação — UNIFOR  
**Professor:** Marcelo Bezerra | **Grupo 07** | **Data:** Novembro/Dezembro de 2026  

---

## 1. Participação dos Integrantes

A equipe utilizou metodologia Scrum com 5 sprints no GitHub Projects, associando issues a cada etapa. A divisão técnica oficial do Grupo 07 foi:

| Integrante | Fases Atribuídas | Responsabilidades e Contribuições Técnicas |
| :--- | :--- | :--- |
| **Samuel Miguel Barbosa** | Fases 1, 2 e 3 | Refatoração arquitetural inicial do monolito; separação das camadas `domain`, `application`, `console` e `infrastructure`; configuração do build Gradle (Wrapper 8.7, Java 17) e migração para o framework gráfico libGDX (arquitetura modular `core` e `lwjgl3`, ciclo de vida de `Screen` e adaptação de entrada). |
| **João Gabriel Rinaldi** | Fases 4 e 5 | Implementação da interface gráfica completa (pipeline de sprites kawaii no Gemini, animações, HUD, sintetizador de áudio procedural e `PosicoesVisuais`); criação do servidor Spring Boot 4 independente (API REST, autenticação JWT, hash BCrypt, persistência JPA/H2, tratamento de erros RFC 9457 e integração HTTP assíncrona no libGDX). |
| **Rafael** | Fases 6 e 7 | Desenvolvimento do módulo móvel Android (APK com `ExtendViewport`, controles virtuais multitoque e caixa de digitação nativa); tela de configuração in-game do servidor; conteinerização Docker e endpoint `/api/saude`; implementação da evolução livre na Fase 7 (padrão Strategy com o novo inimigo Fantasma teleportador e testes determinísticos). |

---

## 2. Arquitetura e Principais Decisões Técnicas

O projeto foi transformado incrementalmente de um código monolítico procedural executado exclusivamente via terminal (`fase-0/Main.java`) em um ecossistema multiplataforma (Desktop e Android) integrado a um servidor web independente.

```
cliente/ (libGDX Multi-módulo: lwjgl3 / android)
    │
    ├── gdx/ (Apresentação: Screens, HudRenderer, MundoRenderer, ControlesDeToque)
    │     ├── rede/ (Adaptador HTTP assíncrono via Gdx.net.sendHttpRequest)
    │     └── recursos/ (AssetManager centralizado: texturas, sons, fontes)
    │
    ├── application/ (Casos de Uso: GameSession, MissaoFactory, EventoTurno)
    │     ├── ranking/ (RankingService e porta RankingRepository)
    │     └── servidor/ (Porta ServidorDoJogo, Sessao, DTOs de comunicação)
    │
    └── domain/ (Regras Puras: Missao, Nave, Inimigo, Passageiro, Posicao)
          └── ComportamentoDoInimigo (Strategy: MovimentoAleatorio, Teleporte, Patrulha)

servidor/ (Spring Boot 4 — Aplicação Isolada)
    ├── api/ (Controllers REST, DTOs Records, ProblemDetail RFC 9457)
    ├── servico/ (Regras de negócio: ContaService, PartidaService, RankingService)
    ├── persistencia/ (Entidades JPA Usuario e Partida, H2 Database)
    └── seguranca/ (Filtro JWT Stateless Bearer, BCrypt com Salt e Custo 10)
```

### 2.1 Decisões Técnicas Estruturantes

1. **Isolamento Absoluto do Domínio:** As classes de `domain` e `application` não possuem qualquer importação de `com.badlogic.*` ou bibliotecas gráficas. O modelo é 100% testável em modo headless (sem janelas ou contexto OpenGL).
2. **Separação entre Posição Lógica e Posição Visual:** O jogo opera por turnos discretos no domínio (células inteiras `Posicao[x, y]`). Na Fase 4, a classe `PosicoesVisuais` gerencia coordenadas em ponto flutuante que interpolam suavemente a 12 células/s em direção à posição lógica. A lógica nunca trava esperando a animação terminar.
3. **Comunicação Cliente-Servidor Assíncrona e Desacoplada (Port & Adapter):** A camada de aplicação define a interface `ServidorDoJogo` (Porta). A camada `gdx.rede` implementa o adaptador HTTP usando `Gdx.net`. As chamadas não bloqueiam a thread de renderização: as respostas são despachadas de volta para o ciclo principal via `Gdx.app.postRunnable`.

```java
// Porta Hexagonal (application/servidor/ServidorDoJogo.java)
public interface ServidorDoJogo {
    void cadastrar(String nome, String senha, Consumer<Resposta<String>> aoTerminar);
    void entrar(String nome, String senha, Consumer<Resposta<Sessao>> aoTerminar);
    void enviarPartida(Sessao sessao, PartidaConcluida partida, Consumer<Resposta<PartidaRegistrada>> aoTerminar);
    void carregarRanking(Sessao sessao, Consumer<Resposta<List<LinhaDoRanking>>> aoTerminar);
}
```

4. **Extensibilidade por Composição no Inimigo (Fase 7):** Em vez de criar subclasses rígidas de `Inimigo`, o movimento foi delegado à interface `ComportamentoDoInimigo`. A entidade `Inimigo` permanece imutável e delega o cálculo da próxima coordenada.

```java
// Padrão Strategy para Comportamento de Inimigos (domain/ComportamentoDoInimigo.java)
public interface ComportamentoDoInimigo {
    Posicao proxima(Posicao atual, Random random, int limite, Predicate<Posicao> permitida);
    char simbolo();
}

// Inimigo final delegando a movimentação (domain/Inimigo.java)
public class Inimigo implements ObjetoRenderizavel {
    private Posicao posicao;
    private final ComportamentoDoInimigo comportamento;
    
    public void mover(Random random, int limite, Predicate<Posicao> permitida) {
        this.posicao = comportamento.proxima(this.posicao, random, limite, permitida);
    }
    @Override public char simbolo() { return comportamento.simbolo(); }
}
```

5. **Segurança no Servidor:** Senhas nunca são persistidas em texto claro. Utilizou-se BCrypt com sal aleatório e custo 10. A autenticação utiliza tokens JWT (HS256) assinados digitalmente e sem estado de sessão. Os DTOs são modelados com `record`, e a validação é duplicada no servidor via Bean Validation com respostas de erro padronizadas em `ProblemDetail` (RFC 9457).

---

## 3. Comparativo com a Versão de Referência do Professor

Em vez de copiar os fontes fornecidos na pasta `exercicio10/fases`, o Grupo 07 construiu uma evolução autônoma guiada pelos requisitos arquiteturais. As principais diferenças e escolhas de projeto entre as duas versões são resumidas a seguir:

| Fase | Versão de Referência (Professor) | Versão Implementada (Grupo 07) | Motivação da Escolha da Equipe |
| :--- | :--- | :--- | :--- |
| **Fase 1 (Console)** | 26 classes. Decomposição granular com classes extras de regras de dificuldade (`ConfiguracaoDificuldade`, `RegrasDificuldade`). Abstração `Perigo`. Remove perigos da célula após colisão. Nave e base nascem sobrepostas em `(0,0)`. | 24 classes. Parâmetros mantidos no enum `Dificuldade`. `Asteroide` e `Inimigo` implementam `ObjetoRenderizavel`. Perigos permanecem após dano (-1 vida, -5 pts). Nave nasce em `(0,1)` adjacente à base. | Simplificação do modelo sem classes redundantes. Correção da sobreposição inicial entre nave e base. Antecipação da porta `RankingRepository` na camada de aplicação. |
| **Fase 2 (Gradle)** | 26 classes de produção migradas. 28 casos de teste. Repositório de ranking em `infrastructure`, mas o cálculo do Top 10 permanece acoplado à apresentação do console. | 24 classes próprias (preservadas por hash da Fase 1). 15 testes automatizados focados nas regras de domínio e isolamento de disco com `@TempDir`. | Continuidade dos contratos independentes do grupo. A regra de negócio de ranking em `RankingService` já fica livre para reutilização na futura interface gráfica. |
| **Fase 3 (libGDX)** | 33 classes. `GameScreen` recebe uma `GameSession` pronta. Grade de 48px desenhada por camadas (fundo, entidades, nave). Seleção de dificuldade por setas. 39 testes. | 30 classes. `PartidaScreen` instancia a sessão via fábrica. Grade 11×11 desenhando diretamente a lista de `ObjetoRenderizavel`. Seleção rápida de dificuldade por teclas de função (`F1/F2/F3`). 17 testes headless. | Menor acoplamento entre telas no fluxo de navegação e menor sobrecarga gráfica no primeiro protótipo visual, mantendo a testabilidade sem dependência de OpenGL. |
| **Fase 4 (Gráficos)** | Assets procedurais gerados puramente por código Java2D (`GeradorDeAssets`). Animações quadro a quadro codificadas manualmente. Menus textuais. 66 testes. | Identidade visual estilo *kawaii* gerada no Google Gemini e processada por `MontadorDeAssets`. Animações derivadas por transformações matemáticas. Botões temáticos com suporte a clique e molduras em *NinePatch*. Áudio sintetizado procedural. 43 testes. | Proporcionar estética moderna e autêntica de jogo comercial, separando o tempo de renderização contínua das regras discretas de turnos através de `PosicoesVisuais`. |
| **Fase 5 (Servidor)** | Organização por recurso/funcionalidade (`usuario/`, `auth/`, etc.). Consulta JPQL com subquery complexa para melhor pontuação. Swagger UI. 34 testes servidor / 97 cliente. | Organização estrita por camadas (`api/`, `servico/`, `persistencia/`, `seguranca/`). Consulta JPQL ordenada com filtragem da melhor vitória no serviço. Validação `@AteBytes(72)` para BCrypt e respostas `ProblemDetail` em todos os erros (inclusive 401). 21 testes servidor / 67 cliente. | Camadas bem demarcadas facilitam a auditoria de responsabilidades. Padronização robusta de mensagens de erro consumíveis pelo cliente sem expor stack traces. |
| **Fase 6 (Android)** | Módulo Android convencional, controles por toque padrão e compilação unificada. | Uso de `ExtendViewport` (reserva área lateral exclusiva para botões virtuais sem cobrir o campo de jogo 800×600), multitoque com repetição, caixa nativa de digitação (`getTextInput`), tela in-game `ConfigServidorScreen` (com teste e persistência de IP), `/api/saude` e `Dockerfile` multi-stage. | Experiência de uso móvel ergonômica (HUD e visão desobstruídos) e flexibilidade para apontar a conexão do celular a qualquer máquina servidora da rede local sem recompilar o APK. |
| **Fase 7 (Livre)** | Enunciado aberto a critério de cada equipe. | Padrão *Strategy* com o novo inimigo **Fantasma teleportador** (`F`). O Fantasma permanece estático por 2–4 turnos e teleporta-se subitamente para um dos 4 cantos do mapa. Modo alternável via `F4` ou toque em Nova Missão. | Extensibilidade elegante sem acoplamento. Verificação estrita de não regressão do inimigo clássico através de teste determinístico comparando 25 sementes $\times$ 300 turnos. |

---

## 4. Padrões e Princípios Aplicados

A evolução do Missão Marte serviu como laboratório prático para princípios de engenharia e padrões de projeto:

| Princípio / Padrão | Onde Aparece no Código | Justificativa e Utilidade Arquitetural |
| :--- | :--- | :--- |
| **SRP (Single Responsibility)** | `GameSession`, `ConsoleRenderer`, `MundoRenderer`, `FileRankingRepository` | Separou o processamento do turno da apresentação na tela e da persistência de dados. Evitou o código monolítico inicial onde a classe `Main` fazia tudo. |
| **OCP (Open/Closed)** | `ComportamentoDoInimigo` (`MovimentoAleatorio`, `Teleporte`, `Patrulha`) | Permitiu adicionar o Fantasma teleportador na Fase 7 sem alterar uma única linha de `GameSession`, `Missao` ou `Inimigo`. |
| **LSP (Liskov Substitution)** | `Passageiro` e subtipos `Professor`, `Engenheiro`, `Astronauta` | Todas as subclasses honram os contratos de pontuação (`valorResgate`) e renderização, podendo ser manipuladas polimorficamente por `Missao` e `Nave`. |
| **ISP (Interface Segregation)** | `ObjetoRenderizavel`, `ServidorDoJogo` | `ObjetoRenderizavel` expõe exclusivamente `posicao()` e `simbolo()`, exigindo do renderizador apenas o necessário sem vazar regras de combate ou inventário. |
| **DIP (Dependency Inversion)** | `RankingService` → `RankingRepository`; `MissaoMarteGame` → `ServidorDoJogo` | Módulos de alto nível (regras de jogo) dependem de abstrações (interfaces/portas). As implementações de arquivo (`FileRankingRepository`) e rede (`ServidorHttp`) são injetadas externamente. |
| **Controller (GRASP)** | `GameSession.processar(Acao)` | Ponto único de entrada para coordenar as operações de um turno (movimentação, detecção de colisão, embarque e cálculo de pontos). |
| **Information Expert (GRASP)** | `Nave.embarcar()`, `Missao.entregarNaBase()` | O método `embarcar` reside na `Nave` por ela ser a detentora da informação de capacidade máxima e lista de passageiros a bordo. |
| **Pure Fabrication (GRASP)** | `MapaGeometria`, `RankingService` | Classes criadas deliberadamente para isolar cálculos matemáticos de conversão de coordenadas (inversão do eixo Y) e ordenação de pontuações, mantendo alta coesão. |
| **Strategy (GoF)** | `ComportamentoDoInimigo` | Encapsula algoritmos intercambiáveis de movimentação de perigos. O Fantasma teleporta-se entre cantos a cada 2–4 turnos, enquanto o inimigo comum vaga aleatoriamente. |
| **Adapter (GoF)** | `TecladoParaAcao`, `ServidorHttp` | `TecladoParaAcao` traduz eventos de teclado (`Input.Keys`) em intenções do domínio (`enum Acao`). `ServidorHttp` adapta requisições REST da web para a porta da aplicação. |
| **Factory Method (GoF)** | `MissaoFactory.criar()` | Centraliza a geração estocástica do tabuleiro, assegurando posições iniciais não sobrepostas e regras de densidade por dificuldade sem espalhar `new` pelo sistema. |
| **Template Method (GoF)** | `TelaBase.show()` | Estabelece o fluxo padronizado de exibição de telas (criação de viewport, multiplexador de entrada e callbacks de renderização), deixando as variações para as subclasses. |

---

## 5. Testes Realizados e Resultados

A suíte de testes automatizados expandiu de forma contínua com JUnit 5 e MockMvc, garantindo a preservação estrita do comportamento regressivo:

| Fase | Qtd. Testes | Status | Principais Focos de Teste |
| :---: | :---: | :---: | :--- |
| **Fase 1** | 0 | — | Validação manual guiada com script (`build.ps1`). |
| **Fase 2** | 15 | Aprovados | Imutabilidade de `Posicao`, capacidade da `Nave`, limites do mapa em `GameSession` e persistência isolada com `@TempDir`. |
| **Fase 3** | 17 | Aprovados | Adicionados `MapaGeometriaTest` (inversão do eixo Y) e `TecladoParaAcaoTest` (mapeamento de teclas). |
| **Fase 4** | 43 | Aprovados | Adicionados `GameSessionEventosTest`, `RecursosCatalogoTest` (validação de resolução de sprites/sons), `VisualTest` e `RepetidorDeTeclaTest`. |
| **Fase 5** | 88 (21 srv + 67 cli) | Aprovados | **Servidor:** BCrypt, expiração de JWT, idempotência e ordenação do ranking.<br>**Cliente:** serialização JSON de caracteres especiais, formulários e tratamento de erros. |
| **Fase 6** | 96 (núcleo) | Aprovados* | `ConfiguracaoDoServidorTest` (regex e validação de portas), `ControlesDeToqueTest` e compatibilidade com Android API 26. |
| **Fase 7** | 135 (núcleo) | Aprovados* | `TeleporteTest`, `GameSessionFantasmaTest` e `InimigoTest` (verificação determinística de 25 sementes × 300 turnos comprovando paridade total com o inimigo clássico). |

*\* Nota de Ambiente:* Os testes das Fases 6 e 7 cobrindo o núcleo de regras (`domain`, `application` e utilitários de apresentação sem acoplamento gráfico) foram executados com sucesso total. Conforme documentado no tutorial da equipe, a compilação final do APK e os testes de integração visual completa dependem de ambiente com Android SDK e acelerador gráfico OpenGL.

---

## 6. Dificuldades, Limitações e Melhorias Futuras

### 6.1 Dificuldades Encontradas e Soluções Aplicadas
- **Vazamento de Teclas entre Telas:** Ao pressionar `1` no menu principal, o evento de caractere era processado pela tela seguinte (`NovaPartidaScreen`), preenchendo o nome do piloto com o dígito. *Solução:* Foi adicionada uma trava que ignora entradas de texto até a renderização do primeiro quadro na nova tela.
- **Diferenças de Plataforma no Android (API 26):** Diversos métodos modernos do Java 9+ (`List.of`, `Stream.toList`, `String.isBlank`) causavam incompatibilidade no compilador Android. *Solução:* Substituição segura por classes equivalentes (`Collections.unmodifiableList`, `collect(Collectors.toList())`, `trim().isEmpty()`) sem quebrar contratos.
- **Tratamento de Queda de Rede no Desktop:** Conexões recusadas retornavam código de status `-1` no libGDX em vez de disparar `failed`. *Solução:* A camada de deserialização (`JsonDoServidor`) foi adaptada para capturar status $\le 0$ e exibir "Não foi possível conectar ao servidor".

### 6.2 Limitações Conhecidas
- **Validação de Score no Servidor:** O servidor confia na pontuação submetida pelo cliente autenticado (apenas validando intervalos aceitáveis). Não há simulação autoritativa das jogadas no backend para impedir envio adulterado via HTTP client.
- **Tráfego HTTP em Desenvolvimento:** O servidor local não possui terminação TLS configurada por padrão, sendo adequado apenas para testes em redes privadas/locais.
- **Ranking Global Unificado:** Pontuações obtidas nas dificuldades Fácil, Médio e Difícil compartilham a mesma tabela de líderes.

### 6.3 Propostas de Melhorias Futuras
1. **Servidor Autoritativo com Replay:** Enviar a semente aleatória e a lista sequencial de ações do jogador para que o servidor reexecute a partida internamente antes de persistir o resultado.
2. **Fila Local de Sincronização Offline:** Armazenar partidas concluídas em banco local (SQLite/Preferences) quando não houver conexão e sincronizá-las automaticamente assim que a rede for restabelecida.
3. **Filtro de Ranking por Categoria:** Adicionar paginação e filtro por dificuldade (`?dificuldade=DIFICIL`) na API REST e na interface gráfica.
4. **Fonte Vetorial com `gdx-freetype`:** Substituir a fonte bitmap padrão por tipografia TTF com contorno, melhorando a nitidez especialmente em telas móveis de alta densidade de pixels.
