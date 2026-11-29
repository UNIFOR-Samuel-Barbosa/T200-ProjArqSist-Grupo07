package br.edu.unifor.missaomarte.application.servidor;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EnderecoDoServidorTest {
    /** Armazenamento em memória; registra as chaves gravadas para provar o que nunca vai ao aparelho. */
    private static final class Memoria implements ArmazenamentoDeTexto {
        final Map<String, String> dados = new HashMap<>();
        final java.util.Set<String> chavesGravadas = new java.util.TreeSet<>();

        @Override
        public String ler(String chave) {
            return dados.get(chave);
        }

        @Override
        public void gravar(String chave, String valor) {
            dados.put(chave, valor);
            chavesGravadas.add(chave);
        }

        @Override
        public void remover(String chave) {
            dados.remove(chave);
        }
    }

    private static final ConfiguracaoDoServidor DO_LANCADOR = new ConfiguracaoDoServidor("10.0.2.2", 8080, false);
    private static final ConfiguracaoDoServidor SALVA = new ConfiguracaoDoServidor("jogo.exemplo.com", 443, true);

    @Test
    void semNadaSalvoESemPadraoDoLancadorUsaLocalhost8080() {
        EnderecoDoServidor endereco = new EnderecoDoServidor(Memoria::new, null);

        assertEquals("http://localhost:8080", endereco.urlBase());
        assertEquals(ConfiguracaoDoServidor.LOCAL, endereco.padrao());
    }

    @Test
    void padraoDoLancadorVenceOLocalhost() {
        EnderecoDoServidor endereco = new EnderecoDoServidor(Memoria::new, DO_LANCADOR);

        assertEquals("http://10.0.2.2:8080", endereco.urlBase());
    }

    @Test
    void valorSalvoVenceOPadraoDoLancador() {
        Memoria memoria = new Memoria();
        new EnderecoDoServidor(() -> memoria, DO_LANCADOR).salvar(SALVA);

        EnderecoDoServidor outraExecucao = new EnderecoDoServidor(() -> memoria, DO_LANCADOR);

        assertEquals(SALVA, outraExecucao.atual());
        assertEquals("https://jogo.exemplo.com:443", outraExecucao.urlBase());
    }

    @Test
    void naoLeOArmazenamentoNaCriacaoSoNoPrimeiroUso() {
        AtomicInteger pedidos = new AtomicInteger();
        EnderecoDoServidor endereco = new EnderecoDoServidor(() -> {
            pedidos.incrementAndGet();
            return new Memoria();
        }, DO_LANCADOR);

        assertEquals(0, pedidos.get(), "as Preferences do libGDX ainda não existem no construtor do lançador");
        endereco.urlBase();
        endereco.urlBase();
        endereco.atual();
        assertEquals(1, pedidos.get());
    }

    @Test
    void salvarValeNaHoraSemRecriarNada() {
        EnderecoDoServidor endereco = new EnderecoDoServidor(Memoria::new, DO_LANCADOR);
        assertEquals("http://10.0.2.2:8080", endereco.urlBase());

        endereco.salvar(SALVA);

        assertEquals("https://jogo.exemplo.com:443", endereco.urlBase());
    }

    @Test
    void restaurarPadraoApagaOSalvoEVoltaAoPadraoDoLancador() {
        Memoria memoria = new Memoria();
        EnderecoDoServidor endereco = new EnderecoDoServidor(() -> memoria, DO_LANCADOR);
        endereco.salvar(SALVA);

        endereco.restaurarPadrao();

        assertEquals(DO_LANCADOR, endereco.atual());
        assertTrue(memoria.dados.isEmpty(), "nada deve sobrar salvo");
        assertEquals(DO_LANCADOR, new EnderecoDoServidor(() -> memoria, DO_LANCADOR).atual());
    }

    @Test
    void valorSalvoInvalidoEIgnorado() {
        for (String[] ruim : new String[][] {
                {"x/a@b", "8080"}, {"localhost", "0"}, {"localhost", "99999"}, {"localhost", "abc"},
                {"", "8080"}, {"999.1.1.1", "80"}}) {
            Memoria memoria = new Memoria();
            memoria.dados.put(EnderecoDoServidor.CHAVE_ENDERECO, ruim[0]);
            memoria.dados.put(EnderecoDoServidor.CHAVE_PORTA, ruim[1]);

            EnderecoDoServidor endereco = new EnderecoDoServidor(() -> memoria, DO_LANCADOR);

            assertEquals(DO_LANCADOR, endereco.atual(), ruim[0] + ":" + ruim[1]);
        }
    }

    @Test
    void valorSalvoIncompletoEIgnorado() {
        Memoria memoria = new Memoria();
        memoria.dados.put(EnderecoDoServidor.CHAVE_ENDERECO, "jogo.exemplo.com");

        assertEquals(DO_LANCADOR, new EnderecoDoServidor(() -> memoria, DO_LANCADOR).atual());
    }

    @Test
    void gravaSoEnderecoPortaEHttpsENuncaSenhaOuToken() {
        Memoria memoria = new Memoria();
        EnderecoDoServidor endereco = new EnderecoDoServidor(() -> memoria, DO_LANCADOR);

        endereco.salvar(SALVA);
        endereco.restaurarPadrao();
        endereco.salvar(SALVA);

        assertEquals(java.util.Set.of("servidor.endereco", "servidor.https", "servidor.porta"), memoria.chavesGravadas);
        for (String chave : memoria.chavesGravadas) {
            String minuscula = chave.toLowerCase();
            assertFalse(minuscula.contains("senha") || minuscula.contains("token") || minuscula.contains("password"), chave);
        }
        for (String valor : memoria.dados.values()) {
            assertFalse(valor.toLowerCase().contains("bearer"));
        }
    }

    @Test
    void httpsSalvoComoFalsoVoltaComoHttp() {
        Memoria memoria = new Memoria();
        new EnderecoDoServidor(() -> memoria, null).salvar(new ConfiguracaoDoServidor("192.168.0.9", 9000, false));

        ConfiguracaoDoServidor lida = new EnderecoDoServidor(() -> memoria, null).atual();

        assertFalse(lida.https());
        assertEquals("http://192.168.0.9:9000", lida.urlBase());
    }
}
