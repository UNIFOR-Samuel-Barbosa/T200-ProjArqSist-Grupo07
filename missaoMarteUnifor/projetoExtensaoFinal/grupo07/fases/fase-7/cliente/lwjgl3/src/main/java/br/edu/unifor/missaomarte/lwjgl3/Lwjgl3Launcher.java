package br.edu.unifor.missaomarte.lwjgl3;

import br.edu.unifor.missaomarte.application.MissaoFactory;
import br.edu.unifor.missaomarte.application.ranking.RankingService;
import br.edu.unifor.missaomarte.application.servidor.ConfiguracaoDoServidor;
import br.edu.unifor.missaomarte.application.servidor.EnderecoDoServidor;
import br.edu.unifor.missaomarte.gdx.MissaoMarteGame;
import br.edu.unifor.missaomarte.gdx.PreferencesArmazenamento;
import br.edu.unifor.missaomarte.gdx.rede.ServidorHttp;
import br.edu.unifor.missaomarte.infrastructure.ranking.FileRankingRepository;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;

import java.nio.file.Path;
import java.util.Random;

public final class Lwjgl3Launcher {
    private Lwjgl3Launcher() {
    }

    public static void main(String[] args) {
        RankingService ranking = new RankingService(
                new FileRankingRepository(Path.of("ranking.json")));
        // -Dmissaomarte.semente=N repete o cenário e os movimentos dos inimigos (validação de efeitos).
        String semente = System.getProperty("missaomarte.semente", "").trim();
        Random random = semente.isEmpty() ? new Random() : new Random(Long.parseLong(semente));
        // -Dmissaomarte.semaudio=true para máquinas sem dispositivo de som.
        boolean audioAtivo = !Boolean.getBoolean("missaomarte.semaudio");
        // -Dmissaomarte.toque=true simula o celular no desktop: mundo estendido e botões virtuais na partida.
        boolean toque = Boolean.getBoolean("missaomarte.toque");
        // -Dmissaomarte.servidor=http://host:porta é só o PADRÃO; o que o jogador salvar na tela Servidor vence.
        // Nenhum segredo fica no cliente.
        ConfiguracaoDoServidor padrao = padraoDoServidor(System.getProperty("missaomarte.servidor", "http://localhost:8080"));
        EnderecoDoServidor endereco = new EnderecoDoServidor(PreferencesArmazenamento::new, padrao);

        MissaoMarteGame jogo = new MissaoMarteGame(new MissaoFactory(), ranking, random, audioAtivo,
                new ServidorHttp(endereco::urlBase), endereco, toque);
        Lwjgl3ApplicationConfiguration configuracao = new Lwjgl3ApplicationConfiguration();
        configuracao.setTitle("Missão Marte — Grupo 07");
        // -Dmissaomarte.janela=LARGURAxALTURA (por exemplo 1067x600 ou 600x900) para testar proporções do celular.
        int[] janela = tamanhoDaJanela(System.getProperty("missaomarte.janela", ""), toque);
        configuracao.setWindowedMode(janela[0], janela[1]);
        configuracao.useVsync(true);
        configuracao.setForegroundFPS(60);
        configuracao.disableAudio(!audioAtivo);
        new Lwjgl3Application(jogo, configuracao);
    }

    private static ConfiguracaoDoServidor padraoDoServidor(String url) {
        return ConfiguracaoDoServidor.deUrl(url).orElseGet(() -> {
            System.err.println("missaomarte.servidor inválido (\"" + url + "\"); usando http://localhost:8080");
            return ConfiguracaoDoServidor.LOCAL;
        });
    }

    /** Lê "LxA" (320 a 4096 em cada lado); qualquer outra coisa cai no padrão (800x600, ou 1067x600 no modo toque). */
    static int[] tamanhoDaJanela(String texto, boolean toque) {
        int[] padrao = toque ? new int[] {1067, 600} : new int[] {800, 600};
        String[] partes = texto.trim().toLowerCase().split("x");
        if (partes.length != 2) {
            return padrao;
        }
        try {
            int largura = Integer.parseInt(partes[0].trim());
            int altura = Integer.parseInt(partes[1].trim());
            boolean valido = largura >= 320 && largura <= 4096 && altura >= 320 && altura <= 4096;
            return valido ? new int[] {largura, altura} : padrao;
        } catch (NumberFormatException invalido) {
            return padrao;
        }
    }
}
