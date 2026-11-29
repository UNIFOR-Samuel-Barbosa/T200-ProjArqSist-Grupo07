package br.edu.unifor.missaomarte.gdx;

import br.edu.unifor.missaomarte.application.servidor.ConfiguracaoDoServidor;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FormularioDoServidorTest {
    private static FormularioDoServidor novo() {
        return new FormularioDoServidor(ConfiguracaoDoServidor.LOCAL);
    }

    private static void digitar(FormularioDoServidor f, String texto) {
        for (char c : texto.toCharArray()) {
            f.digitar(c);
        }
    }

    @Test
    void comecaComOsValoresDaConfiguracaoInformada() {
        FormularioDoServidor f = new FormularioDoServidor(new ConfiguracaoDoServidor("10.0.2.2", 9000, true));

        assertEquals("10.0.2.2", f.endereco());
        assertEquals("9000", f.porta());
        assertTrue(f.https());
        assertEquals(FormularioDoServidor.Campo.ENDERECO, f.campo());
    }

    @Test
    void enderecoAceitaLetrasNumerosPontoEHifenERejeitaOResto() {
        FormularioDoServidor f = novo();
        f.definirTexto("");

        assertTrue(f.digitar('a'));
        assertTrue(f.digitar('Z'));
        assertTrue(f.digitar('7'));
        assertTrue(f.digitar('.'));
        assertTrue(f.digitar('-'));
        for (char ruim : new char[] {' ', '/', '@', ':', '_', 'é', '"', '\\', '?', '#'}) {
            assertFalse(f.digitar(ruim), "aceitou " + ruim);
        }
        assertEquals("aZ7.-", f.endereco());
    }

    @Test
    void enderecoParaNoLimiteDe253Caracteres() {
        FormularioDoServidor f = novo();
        f.definirTexto("a".repeat(300));

        assertEquals(253, f.endereco().length());
    }

    @Test
    void portaAceitaSoDigitosEAteCinco() {
        FormularioDoServidor f = novo();
        f.selecionarCampo(FormularioDoServidor.Campo.PORTA);
        f.definirTexto("");

        assertFalse(f.digitar('a'));
        assertFalse(f.digitar('-'));
        digitar(f, "123456789");

        assertEquals("12345", f.porta());
    }

    @Test
    void definirTextoAplicaAsRegrasACadaCaractereESubstituiOCampoAtivo() {
        FormularioDoServidor f = novo();

        f.definirTexto("http://meu.pc/a@b");
        assertEquals("httpmeu.pca" + "b", f.endereco(), ":, / e @ são descartados");

        f.selecionarCampo(FormularioDoServidor.Campo.PORTA);
        f.definirTexto("80a80");
        assertEquals("8080", f.porta());
        assertEquals("httpmeu.pcab", f.endereco(), "o outro campo não muda");
        f.definirTexto(null);
        assertEquals("", f.porta());
    }

    @Test
    void apagarERemoveSoDoCampoAtivo() {
        FormularioDoServidor f = novo();

        f.apagar();
        assertEquals("localhos", f.endereco());
        f.selecionarCampo(FormularioDoServidor.Campo.PORTA);
        f.apagar();
        assertEquals("808", f.porta());
        f.definirTexto("");
        f.apagar();
        assertEquals("", f.porta(), "apagar em campo vazio não falha");
    }

    @Test
    void alternarCampoEHttps() {
        FormularioDoServidor f = novo();

        f.alternarCampo();
        assertEquals(FormularioDoServidor.Campo.PORTA, f.campo());
        f.alternarCampo();
        assertEquals(FormularioDoServidor.Campo.ENDERECO, f.campo());
        assertFalse(f.https());
        f.alternarHttps();
        assertTrue(f.https());
    }

    @Test
    void montaAConfiguracaoValida() {
        FormularioDoServidor f = novo();
        f.definirTexto("Jogo.Exemplo.com");
        f.selecionarCampo(FormularioDoServidor.Campo.PORTA);
        f.definirTexto("443");
        f.alternarHttps();

        FormularioDoServidor.Resultado r = f.montar();

        assertTrue(r.valido());
        assertEquals(new ConfiguracaoDoServidor("jogo.exemplo.com", 443, true), r.configuracao());
    }

    @Test
    void montarRecusaEnderecoVazioIpInvalidoEPortaForaDaFaixa() {
        FormularioDoServidor f = novo();

        f.definirTexto("");
        assertNotNull(f.montar().erro());
        assertNull(f.montar().configuracao());

        f.definirTexto("300.1.1.1");
        assertNotNull(f.montar().erro());

        f.definirTexto("localhost");
        f.selecionarCampo(FormularioDoServidor.Campo.PORTA);
        f.definirTexto("");
        assertEquals("Informe a porta.", f.montar().erro());
        f.definirTexto("0");
        assertNotNull(f.montar().erro());
        f.definirTexto("65536");
        assertNotNull(f.montar().erro());
        f.definirTexto("65535");
        assertTrue(f.montar().valido());
    }

    @Test
    void avisaDeHttpForaDaRedeLocalSoQuandoOFormularioEValido() {
        FormularioDoServidor f = novo();
        assertNull(f.aviso(), "localhost não gera aviso");

        f.definirTexto("jogo.exemplo.com");
        assertNotNull(f.aviso());
        f.alternarHttps();
        assertNull(f.aviso(), "com HTTPS não há aviso");
        f.alternarHttps();
        f.definirTexto("");
        assertNull(f.aviso(), "formulário inválido não gera aviso");
    }

    @Test
    void carregarSubstituiTodosOsCampos() {
        FormularioDoServidor f = novo();

        f.carregar(new ConfiguracaoDoServidor("192.168.0.2", 9090, true));

        assertEquals("192.168.0.2", f.endereco());
        assertEquals("9090", f.porta());
        assertTrue(f.https());
    }
}
