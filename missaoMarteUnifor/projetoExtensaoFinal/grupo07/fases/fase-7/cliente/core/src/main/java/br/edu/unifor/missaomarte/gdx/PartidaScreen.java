package br.edu.unifor.missaomarte.gdx;

import br.edu.unifor.missaomarte.application.Acao;
import br.edu.unifor.missaomarte.application.EstadoPartida;
import br.edu.unifor.missaomarte.application.EventoTurno;
import br.edu.unifor.missaomarte.application.GameSession;
import br.edu.unifor.missaomarte.application.ResultadoTurno;
import br.edu.unifor.missaomarte.application.servidor.PartidaConcluida;
import br.edu.unifor.missaomarte.domain.Dificuldade;
import br.edu.unifor.missaomarte.domain.Missao;
import br.edu.unifor.missaomarte.domain.Posicao;
import br.edu.unifor.missaomarte.gdx.hud.HudRenderer;
import br.edu.unifor.missaomarte.gdx.recursos.Imagem;
import br.edu.unifor.missaomarte.gdx.recursos.Som;
import br.edu.unifor.missaomarte.gdx.visual.EfeitoUnico;
import br.edu.unifor.missaomarte.gdx.visual.MundoRenderer;
import br.edu.unifor.missaomarte.gdx.visual.PosicoesVisuais;
import br.edu.unifor.missaomarte.gdx.visual.TextoFlutuante;
import br.edu.unifor.missaomarte.gdx.visual.Tremor;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.InputProcessor;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.math.Vector2;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Tela da partida: encaminha cada ação à {@link GameSession} e reage aos eventos do turno com sons e
 * efeitos. Não decide regra nenhuma (colisão, pontos, vitória vêm da sessão); só apresenta.
 */
final class PartidaScreen extends TelaBase {
    private static final float DURACAO_EXPLOSAO = 0.6f;
    private static final float DURACAO_BRILHO = 0.5f;
    private static final float DURACAO_FLASH = 0.35f;
    private static final float DURACAO_PISCAR = 1.0f;

    private final GameSession sessao;
    private final Missao missao;
    private final int vidasIniciais;
    private final MapaGeometria geometria = new MapaGeometria(272, 296, 44, 5);
    private final PosicoesVisuais posicoes = new PosicoesVisuais();
    private final RepetidorDeTecla repetidor = new RepetidorDeTecla();
    private final List<EfeitoUnico> efeitos = new ArrayList<>();
    private final List<TextoFlutuante> textos = new ArrayList<>();
    private final Tremor tremor = new Tremor(9f, 0.45f);
    private final MundoRenderer mundo;
    private final HudRenderer hud;
    private String mensagem = "Resgate os passageiros e volte à base.";
    private float rotacaoNave;
    private float flash;
    private float piscar;
    private final Dificuldade dificuldade;
    private boolean resultadoTratado;

    // --- modo toque: botões virtuais; cada ponteiro (dedo) é tratado à parte, então dá para mover e embarcar juntos.
    private List<ControlesDeToque.Tecla> controles = Collections.emptyList();
    private final GlyphLayout layout = new GlyphLayout();
    private final Vector2 ponto = new Vector2();
    private Acao setaPressionada;
    private int ponteiroDaSeta = -1;

    /** Envio do resultado ao servidor (só no modo logado). */
    private enum Envio { NENHUM, ENVIANDO, ENVIADO, FALHOU }

    private Envio envio = Envio.NENHUM;
    private String avisoDoEnvio;

    PartidaScreen(MissaoMarteGame jogo, String piloto, Dificuldade dificuldade, boolean fantasmas) {
        super(jogo);
        this.dificuldade = dificuldade;
        missao = jogo.fabrica().criar(dificuldade, jogo.random(), 5, fantasmas);
        if (fantasmas) {
            mensagem = "Cuidado: fantasmas (F) surgem de surpresa nos cantos.";
        }
        sessao = new GameSession(missao, jogo.random(), piloto, dificuldade.toString(),
                dificuldade.pontuacaoInicial());
        vidasIniciais = missao.nave().vidas();
        mundo = new MundoRenderer(jogo.batch(), jogo.formas(), jogo.recursos(), geometria);
        hud = new HudRenderer(jogo.batch(), jogo.formas(), jogo.fonte(), jogo.recursos());
        montarControles();
    }

    private void montarControles() {
        controles = jogo.toque() ? ControlesDeToque.montar(jogo.larguraDoMundo()) : Collections.emptyList();
    }

    /** A largura do mundo muda ao girar o aparelho ou redimensionar a janela: os botões acompanham. */
    @Override
    public void resize(int width, int height) {
        super.resize(width, height);
        montarControles();
    }

    /** O conteúdo fica à esquerda; a área extra do mundo estendido, à direita, é dos botões virtuais. */
    @Override
    protected boolean centralizarConteudo() {
        return false;
    }

    private boolean terminou() {
        return sessao.estado() == EstadoPartida.VITORIA || sessao.estado() == EstadoPartida.DERROTA;
    }

    /** Voltar do Android: durante a partida aborta; no fim da partida age como Enter (respeita o envio). */
    @Override
    protected void aoVoltar() {
        if (terminou()) {
            teclaNoFim(Input.Keys.ENTER);
        } else {
            jogo.abrirMenu();
        }
    }

    @Override
    protected InputProcessor criarEntrada() {
        return new InputAdapter() {
            @Override
            public boolean keyDown(int keycode) {
                if (sessao.estado() == EstadoPartida.VITORIA || sessao.estado() == EstadoPartida.DERROTA) {
                    teclaNoFim(keycode);
                    return true;
                }
                Acao acao = TecladoParaAcao.converter(keycode);
                if (acao == Acao.ABORTAR) {
                    jogo.abrirMenu();
                    return true;
                }
                if (acao == Acao.INVALIDA) {
                    return false;
                }
                jogar(acao);
                repetidor.pressionar(acao);
                return true;
            }

            @Override
            public boolean keyUp(int keycode) {
                repetidor.soltar(TecladoParaAcao.converter(keycode));
                return true;
            }

            @Override
            public boolean touchDown(int telaX, int telaY, int ponteiro, int botao) {
                if (!jogo.toque() || terminou()) {
                    return false;
                }
                jogo.viewport().unproject(ponto.set(telaX, telaY));
                ControlesDeToque.Tecla tecla = ControlesDeToque.em(controles, ponto.x, ponto.y);
                if (tecla == null) {
                    return false;
                }
                tocar(tecla, ponteiro);
                return true;
            }

            @Override
            public boolean touchUp(int telaX, int telaY, int ponteiro, int botao) {
                if (ponteiro == ponteiroDaSeta) {
                    soltarSeta();
                    return true;
                }
                return false;
            }
        };
    }

    /** Um botão virtual faz exatamente o que a tecla equivalente faz: tudo passa por {@link #jogar(Acao)}. */
    private void tocar(ControlesDeToque.Tecla tecla, int ponteiro) {
        if (tecla.controle() == ControlesDeToque.Controle.SOM) {
            jogo.audio().alternarMudo();
            return;
        }
        Acao acao = tecla.acao();
        if (acao == Acao.ABORTAR) {
            jogo.abrirMenu();
            return;
        }
        jogar(acao);
        if (tecla.repete() && sessao.estado() == EstadoPartida.EM_ANDAMENTO) {
            repetidor.pressionar(acao);
            setaPressionada = acao;
            ponteiroDaSeta = ponteiro;
        }
    }

    private void soltarSeta() {
        repetidor.parar();
        setaPressionada = null;
        ponteiroDaSeta = -1;
    }

    private void jogar(Acao acao) {
        if (sessao.estado() != EstadoPartida.EM_ANDAMENTO) {
            return;
        }
        if (acao.movimento()) {
            rotacaoNave = switch (acao) {
                case DIREITA -> -90;
                case BAIXO -> 180;
                case ESQUERDA -> 90;
                default -> 0;
            };
        }
        int pontosAntes = sessao.pontuacao();
        ResultadoTurno resultado = sessao.processar(acao);
        mensagem = resultado.mensagem();
        reagir(resultado, sessao.pontuacao() - pontosAntes);
        if (sessao.estado() != EstadoPartida.EM_ANDAMENTO) {
            soltarSeta();
        }
        boolean terminou = terminou();
        if (terminou && !resultadoTratado) {
            resultadoTratado = true;
            montarBotoesDoFim();
            if (jogo.logado()) {
                enviarResultado();
            } else if (sessao.estado() == EstadoPartida.VITORIA) {
                jogo.ranking().registrar(sessao.piloto(), sessao.pontuacao(), sessao.dificuldade());
            }
        }
    }

    /** Logado: vitória e derrota vão ao servidor. A tela continua respondendo enquanto espera. */
    private void enviarResultado() {
        envio = Envio.ENVIANDO;
        avisoDoEnvio = "Enviando resultado ao servidor...";
        montarBotoesDoFim();
        jogo.servidor().enviarPartida(jogo.sessao(), PartidaConcluida.de(sessao, dificuldade), resposta -> {
            if (jogo.getScreen() != this) {
                return; // o jogador já saiu desta tela
            }
            if (resposta.sucesso()) {
                envio = Envio.ENVIADO;
                avisoDoEnvio = "Resultado enviado!";
            } else if (resposta.naoAutorizado()) {
                jogo.sessaoExpirada(resposta.erro());
            } else {
                envio = Envio.FALHOU;
                avisoDoEnvio = resposta.erro() + (jogo.toque() ? " Toque em Reenviar." : " R tenta de novo.");
            }
            montarBotoesDoFim();
        });
    }

    /** Ações clicáveis no fim da partida, tanto no desktop quanto no modo toque. */
    private void montarBotoesDoFim() {
        botoes.clear();
        if (!terminou()) {
            return;
        }
        boolean mostrarRanking = sessao.estado() == EstadoPartida.VITORIA && envio != Envio.ENVIANDO;
        boolean mostrarReenvio = envio == Envio.FALHOU;
        int quantidade = 1 + (mostrarRanking ? 1 : 0) + (mostrarReenvio ? 1 : 0);
        float largura = quantidade == 3 ? 124 : quantidade == 2 ? 155 : 170;
        float intervalo = 8;
        float x = 272 - (quantidade * largura + (quantidade - 1) * intervalo) / 2;
        float y = 136;

        botoes.add(new Botao("Voltar ao menu", x, y, largura, 42, jogo::abrirMenu));
        x += largura + intervalo;
        if (mostrarRanking) {
            botoes.add(new Botao("Abrir ranking", x, y, largura, 42, () -> teclaNoFim(Input.Keys.ENTER)));
            x += largura + intervalo;
        }
        if (mostrarReenvio) {
            botoes.add(new Botao("Reenviar", x, y, largura, 42, () -> teclaNoFim(Input.Keys.R)));
        }
    }

    private void teclaNoFim(int keycode) {
        if (envio == Envio.ENVIANDO) {
            return; // Enter fica bloqueado até o servidor responder
        }
        if (keycode == Input.Keys.R && envio == Envio.FALHOU) {
            enviarResultado();
        } else if (keycode == Input.Keys.ENTER) {
            if (sessao.estado() == EstadoPartida.VITORIA) {
                jogo.abrirRanking("Missão concluída por " + sessao.piloto() + " com " + sessao.pontuacao()
                        + " pontos em " + HudRenderer.formatarTempo(sessao.duracaoSegundos()) + ".");
            } else {
                jogo.abrirMenu();
            }
        }
    }

    private String instrucaoDoFim() {
        if (envio == Envio.ENVIANDO) {
            return "Resultado em envio; você pode voltar ao menu.";
        }
        if (envio == Envio.FALHOU) {
            return "Resultado não enviado. Tente novamente ou volte ao menu.";
        }
        return sessao.estado() == EstadoPartida.VITORIA
                ? "Escolha Abrir ranking ou Voltar ao menu."
                : "Volte ao menu para iniciar outra missão.";
    }

    /** Traduz eventos em sons e efeitos. A decisão de que algo aconteceu já veio da sessão. */
    private void reagir(ResultadoTurno resultado, int variacaoDePontos) {
        Posicao nave = missao.nave().posicao();
        Posicao base = missao.base().posicao();
        if (resultado.teve(EventoTurno.MOVIMENTO)) {
            jogo.audio().tocar(Som.MOVER);
        }
        if (resultado.teve(EventoTurno.EMBARQUE)) {
            efeitos.add(new EfeitoUnico(Imagem.BRILHO, nave.x(), nave.y(), DURACAO_BRILHO));
            jogo.audio().tocar(Som.EMBARCAR);
        }
        if (resultado.teve(EventoTurno.ENTREGA)) {
            efeitos.add(new EfeitoUnico(Imagem.BRILHO, base.x(), base.y(), DURACAO_BRILHO));
            textos.add(new TextoFlutuante("Entregue!", base.x(), base.y() - 0.4f));
            jogo.audio().tocar(Som.ENTREGAR);
        }
        if (resultado.teve(EventoTurno.COLISAO)) {
            efeitos.add(new EfeitoUnico(Imagem.EXPLOSAO, nave.x(), nave.y(), DURACAO_EXPLOSAO));
            tremor.disparar();
            flash = DURACAO_FLASH;
            piscar = DURACAO_PISCAR;
            jogo.audio().tocar(Som.COLISAO);
        }
        TextoFlutuante pontos = TextoFlutuante.variacaoDePontos(variacaoDePontos, nave.x(), nave.y());
        if (pontos != null) {
            textos.add(pontos);
        }
        if (resultado.teve(EventoTurno.VITORIA) || resultado.teve(EventoTurno.DERROTA)) {
            jogo.audio().pausarMusica();
            jogo.audio().tocar(resultado.teve(EventoTurno.VITORIA) ? Som.VITORIA : Som.DERROTA);
        }
    }

    @Override
    public void render(float delta) {
        Acao repetida = repetidor.avancar(delta);
        if (repetida != null) {
            jogar(repetida);
        }
        posicoes.atualizar(missao.objetosRenderizaveis(), delta);
        efeitos.removeIf(efeito -> !efeito.avancar(delta));
        textos.removeIf(texto -> !texto.avancar(delta));
        tremor.avancar(delta);
        flash = Math.max(0, flash - delta);
        piscar = Math.max(0, piscar - delta);

        iniciarDesenho(delta);
        // O tremor desloca só a câmera do mundo; o HUD é desenhado com a câmera parada.
        jogo.camera().translate(tremor.deslocamentoX(), tremor.deslocamentoY());
        jogo.camera().update();
        aplicarProjecao();
        boolean naveVisivel = piscar <= 0 || ((int) (piscar * 12)) % 2 == 0;
        mundo.desenhar(missao, posicoes, new MundoRenderer.EstadoDaNave(rotacaoNave, naveVisivel), tempo,
                efeitos, flash / DURACAO_FLASH * 0.45f);
        desenharTextosFlutuantes();
        jogo.camera().translate(-tremor.deslocamentoX(), -tremor.deslocamentoY());
        jogo.camera().update();
        aplicarProjecao();

        hud.desenhar(sessao, vidasIniciais, mensagem, jogo.audio().mudo(), avisoDoEnvio, instrucaoDoFim());
        if (terminou()) {
            desenharBotoes();
        } else if (jogo.toque()) {
            desenharControles();
        }
    }

    private void desenharControles() {
        jogo.batch().begin();
        jogo.batch().setColor(1, 1, 1, 1);
        for (ControlesDeToque.Tecla tecla : controles) {
            boolean pressionada = tecla.repete() && tecla.acao() == setaPressionada;
            Imagem imagem = pressionada ? Imagem.BOTAO_DESTAQUE : Imagem.BOTAO;
            jogo.batch().draw(jogo.recursos().regiao(imagem), tecla.x(), tecla.y(), tecla.largura(), tecla.altura());
            String rotulo = tecla.controle() == ControlesDeToque.Controle.SOM
                    ? (jogo.audio().mudo() ? "Mudo" : "Som") : tecla.rotulo();
            jogo.fonte().setColor(Paleta.TEXTO);
            layout.setText(jogo.fonte(), rotulo);
            jogo.fonte().draw(jogo.batch(), layout, tecla.x() + (tecla.largura() - layout.width) / 2,
                    tecla.y() + (tecla.altura() + layout.height) / 2 + 1);
        }
        jogo.batch().end();
    }

    private void aplicarProjecao() {
        jogo.batch().setProjectionMatrix(jogo.camera().combined);
        jogo.formas().setProjectionMatrix(jogo.camera().combined);
    }

    private void desenharTextosFlutuantes() {
        jogo.batch().begin();
        for (TextoFlutuante texto : textos) {
            Color cor = texto.texto().startsWith("-") ? Paleta.FLASH : Paleta.DESTAQUE;
            jogo.fonte().setColor(cor.r, cor.g, cor.b, texto.alfa());
            jogo.fonte().draw(jogo.batch(), texto.texto(),
                    geometria.centroCelulaX(texto.x()) - 14, geometria.centroCelulaY(texto.y()) + 30);
        }
        jogo.batch().end();
    }

    @Override
    public void hide() {
        soltarSeta();
        super.hide();
    }
}
