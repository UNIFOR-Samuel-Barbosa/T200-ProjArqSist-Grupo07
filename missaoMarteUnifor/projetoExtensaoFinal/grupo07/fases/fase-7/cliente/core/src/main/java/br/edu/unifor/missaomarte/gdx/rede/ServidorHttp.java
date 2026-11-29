package br.edu.unifor.missaomarte.gdx.rede;

import br.edu.unifor.missaomarte.application.servidor.ConfiguracaoDoServidor;
import br.edu.unifor.missaomarte.application.servidor.LinhaDoRanking;
import br.edu.unifor.missaomarte.application.servidor.PartidaConcluida;
import br.edu.unifor.missaomarte.application.servidor.PartidaRegistrada;
import br.edu.unifor.missaomarte.application.servidor.Resposta;
import br.edu.unifor.missaomarte.application.servidor.ServidorDoJogo;
import br.edu.unifor.missaomarte.application.servidor.Sessao;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Net;
import com.badlogic.gdx.net.HttpRequestBuilder;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Adaptador HTTP da porta {@link ServidorDoJogo} com {@code Gdx.net}. {@code sendHttpRequest} não bloqueia:
 * a resposta chega em outra thread, e todo resultado volta à thread de desenho por {@code postRunnable},
 * onde as telas podem mexer no próprio estado com segurança. Nada aqui registra senha ou token em log.
 *
 * <p>O endereço base vem de um {@link Supplier} consultado a cada chamada: quando o jogador troca de servidor
 * na tela de configuração, a próxima requisição já vai ao endereço novo, sem recriar este adaptador.
 */
public final class ServidorHttp implements ServidorDoJogo {
    private static final int TEMPO_LIMITE_MS = 5000;

    private final Supplier<String> endereco;

    /** Endereço que pode mudar durante a execução (por exemplo, {@code EnderecoDoServidor::urlBase}). */
    public ServidorHttp(Supplier<String> endereco) {
        this.endereco = endereco;
    }

    /** Endereço fixo. */
    public ServidorHttp(String endereco) {
        this(() -> endereco);
    }

    @Override
    public void cadastrar(String nome, String senha, Consumer<Resposta<String>> aoTerminar) {
        chamar(Net.HttpMethods.POST, "/api/usuarios", JsonDoServidor.credenciais(nome, senha), null,
                JsonDoServidor::nomeCadastrado, aoTerminar);
    }

    @Override
    public void entrar(String nome, String senha, Consumer<Resposta<Sessao>> aoTerminar) {
        chamar(Net.HttpMethods.POST, "/api/auth/login", JsonDoServidor.credenciais(nome, senha), null,
                corpo -> new Sessao(nome, JsonDoServidor.token(corpo)), aoTerminar);
    }

    @Override
    public void enviarPartida(Sessao sessao, PartidaConcluida partida, Consumer<Resposta<PartidaRegistrada>> aoTerminar) {
        chamar(Net.HttpMethods.POST, "/api/partidas", JsonDoServidor.partida(partida), sessao,
                JsonDoServidor::partidaRegistrada, aoTerminar);
    }

    @Override
    public void carregarRanking(Sessao sessao, Consumer<Resposta<List<LinhaDoRanking>>> aoTerminar) {
        chamar(Net.HttpMethods.GET, "/api/ranking", null, sessao, JsonDoServidor::ranking, aoTerminar);
    }

    @Override
    public void carregarHistorico(Sessao sessao, Consumer<Resposta<List<PartidaRegistrada>>> aoTerminar) {
        chamar(Net.HttpMethods.GET, "/api/partidas/minhas?pagina=0&tamanho=10", null, sessao,
                JsonDoServidor::historico, aoTerminar);
    }

    @Override
    public void verificarSaude(ConfiguracaoDoServidor configuracao, Consumer<Resposta<String>> aoTerminar) {
        chamarEm(configuracao.urlBase(), Net.HttpMethods.GET, "/api/saude", null, null, JsonDoServidor::saude, aoTerminar);
    }

    private <T> void chamar(String metodo, String rota, String corpo, Sessao sessao, Function<String, T> conversor,
                            Consumer<Resposta<T>> aoTerminar) {
        chamarEm(semBarraFinal(endereco.get()), metodo, rota, corpo, sessao, conversor, aoTerminar);
    }

    private static String semBarraFinal(String url) {
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }

    private <T> void chamarEm(String base, String metodo, String rota, String corpo, Sessao sessao,
                              Function<String, T> conversor, Consumer<Resposta<T>> aoTerminar) {
        HttpRequestBuilder construtor = new HttpRequestBuilder().newRequest()
                .method(metodo)
                .url(base + rota)
                .timeout(TEMPO_LIMITE_MS)
                .header("Accept", "application/json");
        if (corpo != null) {
            construtor.header("Content-Type", "application/json").content(corpo);
        }
        if (sessao != null) {
            construtor.header("Authorization", "Bearer " + sessao.token());
        }
        Gdx.net.sendHttpRequest(construtor.build(), new Net.HttpResponseListener() {
            @Override
            public void handleHttpResponse(Net.HttpResponse resposta) {
                int status = resposta.getStatus().getStatusCode();
                String texto = resposta.getResultAsString();
                entregar(aoTerminar, JsonDoServidor.interpretar(status, texto, sessao != null, conversor));
            }

            @Override
            public void failed(Throwable motivo) {
                entregar(aoTerminar, Resposta.falha(JsonDoServidor.SEM_CONEXAO));
            }

            @Override
            public void cancelled() {
                entregar(aoTerminar, Resposta.falha(JsonDoServidor.SEM_CONEXAO));
            }
        });
    }

    private static <T> void entregar(Consumer<Resposta<T>> aoTerminar, Resposta<T> resposta) {
        Gdx.app.postRunnable(() -> aoTerminar.accept(resposta));
    }
}
