package br.edu.unifor.missaomarte.gdx;

import br.edu.unifor.missaomarte.application.MissaoFactory;
import br.edu.unifor.missaomarte.application.ranking.RankingService;
import br.edu.unifor.missaomarte.application.servidor.ConfiguracaoDoServidor;
import br.edu.unifor.missaomarte.application.servidor.EnderecoDoServidor;
import br.edu.unifor.missaomarte.application.servidor.ServidorDoJogo;
import br.edu.unifor.missaomarte.application.servidor.Sessao;
import br.edu.unifor.missaomarte.gdx.audio.Audio;
import br.edu.unifor.missaomarte.gdx.recursos.Recursos;
import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.utils.viewport.ExtendViewport;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.badlogic.gdx.utils.viewport.Viewport;

import java.util.Random;

public final class MissaoMarteGame extends Game {
    static final float LARGURA = 800;
    static final float ALTURA = 600;

    private final MissaoFactory fabrica;
    private final RankingService ranking;
    private final Random random;
    private final boolean audioAtivo;
    private final ServidorDoJogo servidor;
    private final EnderecoDoServidor endereco;
    /** Modo toque: viewport que estende o mundo e botões virtuais na partida (Android ou {@code -Dmissaomarte.toque=true}). */
    private final boolean toque;
    /** Jogador logado (só em memória); {@code null} = modo convidado, com o ranking local da Fase 4. */
    private Sessao sessao;
    /** Aviso para o menu mostrar uma vez (por exemplo, sessão expirada). */
    private String aviso = "";
    private OrthographicCamera camera;
    private Viewport viewport;
    private SpriteBatch batch;
    private ShapeRenderer formas;
    private BitmapFont fonte;
    private Recursos recursos;
    private Audio audio;

    public MissaoMarteGame(MissaoFactory fabrica, RankingService ranking, Random random, boolean audioAtivo,
                           ServidorDoJogo servidor, EnderecoDoServidor endereco, boolean toque) {
        this.servidor = servidor;
        this.endereco = endereco;
        this.toque = toque;
        this.fabrica = fabrica;
        this.ranking = ranking;
        this.random = random;
        this.audioAtivo = audioAtivo;
    }

    @Override
    public void create() {
        camera = new OrthographicCamera();
        // Desktop comum: o mundo 800x600 é ajustado à janela (faixas nas sobras). Modo toque: o mundo é ESTENDIDO
        // na dimensão que sobra e os botões virtuais ocupam a área extra à direita.
        viewport = toque ? new ExtendViewport(LARGURA, ALTURA, camera) : new FitViewport(LARGURA, ALTURA, camera);
        viewport.apply(true);
        // A tecla Voltar do Android só chega ao jogo se for capturada; senão o sistema fecha o aplicativo.
        Gdx.input.setCatchKey(Input.Keys.BACK, true);
        batch = new SpriteBatch();
        formas = new ShapeRenderer();
        fonte = new BitmapFont();
        fonte.getData().markupEnabled = false;
        recursos = new Recursos(audioAtivo);
        audio = new Audio(recursos);
        audio.iniciarMusica();
        setScreen(new MenuScreen(this));
    }

    /** O {@code Game} só chama {@code hide()} na tela antiga; aqui ela também é descartada. */
    @Override
    public void setScreen(com.badlogic.gdx.Screen nova) {
        com.badlogic.gdx.Screen antiga = getScreen();
        super.setScreen(nova);
        if (antiga != null) {
            antiga.dispose();
        }
    }

    public void abrirNovaPartida() {
        setScreen(new NovaPartidaScreen(this));
    }

    public void abrirMenu() {
        setScreen(new MenuScreen(this));
    }

    /** Ranking local (convidado) ou global (logado). */
    public void abrirRanking(String resumo) {
        setScreen(new RankingScreen(this, resumo));
    }

    void abrirLogin() {
        setScreen(new LoginScreen(this));
    }

    void abrirHistorico() {
        setScreen(new HistoricoScreen(this));
    }

    void abrirConfigServidor() {
        setScreen(new ConfigServidorScreen(this));
    }

    /**
     * Grava o servidor novo; vale na próxima requisição. O token só vale para o servidor que o emitiu,
     * então trocar de servidor encerra a sessão. Devolve se uma sessão foi encerrada.
     */
    boolean aplicarServidor(ConfiguracaoDoServidor nova) {
        boolean mudou = !nova.equals(endereco.atual());
        endereco.salvar(nova);
        return encerrarSessaoSe(mudou);
    }

    /** Apaga o valor salvo e volta ao padrão; encerra a sessão se o servidor mudou. */
    boolean restaurarServidor() {
        boolean mudou = !endereco.padrao().equals(endereco.atual());
        endereco.restaurarPadrao();
        return encerrarSessaoSe(mudou);
    }

    private boolean encerrarSessaoSe(boolean mudou) {
        if (mudou && sessao != null) {
            sessao = null;
            aviso = "Servidor trocado: sessão encerrada. Entre de novo.";
            return true;
        }
        return false;
    }

    EnderecoDoServidor endereco() {
        return endereco;
    }

    boolean toque() {
        return toque;
    }

    /**
     * Atualiza o viewport e posiciona a câmera. Telas de menu centralizam o conteúdo 800x600 no mundo estendido;
     * a partida o mantém à esquerda para sobrar a área extra à direita (botões virtuais).
     */
    void atualizarViewport(int largura, int altura, boolean centralizarConteudo) {
        viewport.update(largura, altura, true);
        if (centralizarConteudo) {
            camera.position.set(LARGURA / 2, ALTURA / 2, 0);
            camera.update();
        }
    }

    float larguraDoMundo() {
        return viewport.getWorldWidth();
    }

    float alturaDoMundo() {
        return viewport.getWorldHeight();
    }

    ServidorDoJogo servidor() {
        return servidor;
    }

    Sessao sessao() {
        return sessao;
    }

    boolean logado() {
        return sessao != null;
    }

    void entrou(Sessao novaSessao) {
        sessao = novaSessao;
        abrirMenu();
    }

    void sairDaConta() {
        sessao = null;
        aviso = "Você saiu da conta. Modo convidado.";
        abrirMenu();
    }

    /** 401 em rota protegida: descarta a sessão, avisa e volta ao modo convidado. */
    void sessaoExpirada(String mensagem) {
        sessao = null;
        aviso = mensagem;
        abrirMenu();
    }

    String consumirAviso() {
        String atual = aviso;
        aviso = "";
        return atual;
    }

    MissaoFactory fabrica() {
        return fabrica;
    }

    RankingService ranking() {
        return ranking;
    }

    Random random() {
        return random;
    }

    Viewport viewport() {
        return viewport;
    }

    OrthographicCamera camera() {
        return camera;
    }

    SpriteBatch batch() {
        return batch;
    }

    ShapeRenderer formas() {
        return formas;
    }

    BitmapFont fonte() {
        return fonte;
    }

    Recursos recursos() {
        return recursos;
    }

    Audio audio() {
        return audio;
    }

    @Override
    public void dispose() {
        super.dispose();
        if (getScreen() != null) {
            getScreen().dispose();
        }
        batch.dispose();
        formas.dispose();
        fonte.dispose();
        recursos.dispose();
    }
}
