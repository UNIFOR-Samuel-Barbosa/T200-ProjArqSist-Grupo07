package br.edu.unifor.missaomarte.android;

import android.os.Bundle;

import br.edu.unifor.missaomarte.application.MissaoFactory;
import br.edu.unifor.missaomarte.application.ranking.RankingService;
import br.edu.unifor.missaomarte.application.servidor.ConfiguracaoDoServidor;
import br.edu.unifor.missaomarte.application.servidor.EnderecoDoServidor;
import br.edu.unifor.missaomarte.gdx.MissaoMarteGame;
import br.edu.unifor.missaomarte.gdx.PreferencesArmazenamento;
import br.edu.unifor.missaomarte.gdx.rede.ServidorHttp;
import br.edu.unifor.missaomarte.infrastructure.ranking.FileRankingRepository;
import com.badlogic.gdx.backends.android.AndroidApplication;
import com.badlogic.gdx.backends.android.AndroidApplicationConfiguration;

import java.util.Random;

/**
 * Ponto de entrada do Android: monta o mesmo {@link MissaoMarteGame} do desktop, em modo toque. O que muda
 * em relação ao desktop está só aqui: onde fica o ranking local (pasta privada do aplicativo) e o servidor
 * padrão ({@code -PservidorPadrao} na compilação; o que o jogador salvar na tela Servidor vence).
 * Nada de segredo no APK.
 */
public final class AndroidLauncher extends AndroidApplication {
    @Override
    protected void onCreate(Bundle estadoSalvo) {
        super.onCreate(estadoSalvo);

        AndroidApplicationConfiguration configuracao = new AndroidApplicationConfiguration();
        configuracao.useImmersiveMode = true;
        configuracao.useAccelerometer = false;
        configuracao.useCompass = false;

        // Sem -PservidorPadrao o texto é vazio e o padrão cai em http://localhost:8080.
        ConfiguracaoDoServidor padrao = ConfiguracaoDoServidor.deUrl(BuildConfig.SERVIDOR_PADRAO)
                .orElse(ConfiguracaoDoServidor.LOCAL);
        EnderecoDoServidor endereco = new EnderecoDoServidor(PreferencesArmazenamento::new, padrao);

        RankingService ranking = new RankingService(
                new FileRankingRepository(getFilesDir().toPath().resolve("ranking.json")));

        MissaoMarteGame jogo = new MissaoMarteGame(new MissaoFactory(), ranking, new Random(), true,
                new ServidorHttp(endereco::urlBase), endereco, true);
        initialize(jogo, configuracao);
    }
}
