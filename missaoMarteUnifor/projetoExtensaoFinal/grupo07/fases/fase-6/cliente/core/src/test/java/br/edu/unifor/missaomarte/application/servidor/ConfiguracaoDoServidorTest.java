package br.edu.unifor.missaomarte.application.servidor;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConfiguracaoDoServidorTest {
    @Test
    void montaAUrlBaseComEsquemaEnderecoEPorta() {
        assertEquals("http://localhost:8080", ConfiguracaoDoServidor.LOCAL.urlBase());
        assertEquals("https://jogo.exemplo.com:443", new ConfiguracaoDoServidor("jogo.exemplo.com", 443, true).urlBase());
        assertEquals("http://192.168.0.10:9090", new ConfiguracaoDoServidor("192.168.0.10", 9090, false).urlBase());
    }

    @Test
    void normalizaEspacosECaixaDoEndereco() {
        ConfiguracaoDoServidor c = new ConfiguracaoDoServidor("  MeuPC.Local  ", 8080, false);

        assertEquals("meupc.local", c.endereco());
        assertEquals(new ConfiguracaoDoServidor("meupc.local", 8080, false), c);
    }

    @Test
    void recusaEnderecoVazioOuNulo() {
        assertThrows(IllegalArgumentException.class, () -> new ConfiguracaoDoServidor("", 8080, false));
        assertThrows(IllegalArgumentException.class, () -> new ConfiguracaoDoServidor("   ", 8080, false));
        assertThrows(IllegalArgumentException.class, () -> new ConfiguracaoDoServidor(null, 8080, false));
    }

    @Test
    void recusaIpv4ComOctetoAcimaDe255() {
        assertThrows(IllegalArgumentException.class, () -> new ConfiguracaoDoServidor("256.1.1.1", 80, false));
        assertThrows(IllegalArgumentException.class, () -> new ConfiguracaoDoServidor("10.0.0.999", 80, false));
        assertEquals("255.255.255.255", new ConfiguracaoDoServidor("255.255.255.255", 80, false).endereco());
        assertEquals("0.0.0.0", new ConfiguracaoDoServidor("0.0.0.0", 80, false).endereco());
    }

    @Test
    void recusaIpIncompletoEHostComSoNumeros() {
        assertThrows(IllegalArgumentException.class, () -> new ConfiguracaoDoServidor("1.2.3", 80, false));
        assertThrows(IllegalArgumentException.class, () -> new ConfiguracaoDoServidor("1.2.3.4.5", 80, false));
        assertThrows(IllegalArgumentException.class, () -> new ConfiguracaoDoServidor("12345", 80, false));
    }

    @Test
    void recusaCaracteresQueMudariamODestino() {
        for (String ruim : new String[] {"http://x/a@b", "x/a", "a@b", "x y", "x:80", "x_y", "-x", "x-", "a..b", ".x",
                "x.", "x?y", "x#y", "x\\y", "x\ty", "é.com"}) {
            assertThrows(IllegalArgumentException.class, () -> new ConfiguracaoDoServidor(ruim, 8080, false), ruim);
        }
    }

    @Test
    void portaPrecisaEstarEntre1E65535() {
        assertThrows(IllegalArgumentException.class, () -> new ConfiguracaoDoServidor("localhost", 0, false));
        assertThrows(IllegalArgumentException.class, () -> new ConfiguracaoDoServidor("localhost", -1, false));
        assertThrows(IllegalArgumentException.class, () -> new ConfiguracaoDoServidor("localhost", 65536, false));
        assertEquals(1, new ConfiguracaoDoServidor("localhost", 1, false).porta());
        assertEquals(65535, new ConfiguracaoDoServidor("localhost", 65535, false).porta());
    }

    @Test
    void tentarEValidarNaoLancamExcecao() {
        assertTrue(ConfiguracaoDoServidor.tentar("localhost", 8080, false).isPresent());
        assertFalse(ConfiguracaoDoServidor.tentar("x/a@b", 8080, false).isPresent());
        assertFalse(ConfiguracaoDoServidor.tentar("localhost", 0, false).isPresent());
        assertNull(ConfiguracaoDoServidor.validar("localhost", 8080));
        assertNotNull(ConfiguracaoDoServidor.validar("", 8080));
        assertNotNull(ConfiguracaoDoServidor.validar("localhost", 70000));
        assertNotNull(ConfiguracaoDoServidor.validar(null, 8080));
    }

    @Test
    void deUrlLeSoEsquemaHostEPortaOpcional() {
        assertEquals(new ConfiguracaoDoServidor("localhost", 8080, false),
                ConfiguracaoDoServidor.deUrl("http://localhost:8080").orElseThrow(AssertionError::new));
        assertEquals(new ConfiguracaoDoServidor("meu.servidor.com", 443, true),
                ConfiguracaoDoServidor.deUrl("https://meu.servidor.com").orElseThrow(AssertionError::new));
        assertEquals(new ConfiguracaoDoServidor("10.0.2.2", 8080, false),
                ConfiguracaoDoServidor.deUrl("  HTTP://10.0.2.2:8080/ ").orElseThrow(AssertionError::new));
        assertEquals(80, ConfiguracaoDoServidor.deUrl("http://exemplo.com").orElseThrow(AssertionError::new).porta());
    }

    @Test
    void deUrlRecusaTudoQueNaoSejaOFormatoSimples() {
        for (String ruim : new String[] {null, "", "localhost:8080", "ftp://x:80", "http://", "http://x/a@b",
                "http://user@x:80", "http://x/caminho", "http://x:80/a", "http://x?y=1", "http://x y",
                "http://x:99999", "http://x:0", "http://999.1.1.1:80", "http://x:abc"}) {
            assertFalse(ConfiguracaoDoServidor.deUrl(ruim).isPresent(), String.valueOf(ruim));
        }
    }

    @Test
    void reconheceRedesPrivadasELocais() {
        for (String privado : new String[] {"localhost", "127.0.0.1", "10.0.2.2", "10.255.0.1", "172.16.0.1",
                "172.31.255.255", "192.168.1.20", "169.254.1.1", "meupc", "impressora.local"}) {
            assertTrue(new ConfiguracaoDoServidor(privado, 8080, false).emRedePrivada(), privado);
        }
    }

    @Test
    void naoTrataEnderecosPublicosComoRedePrivada() {
        for (String publico : new String[] {"8.8.8.8", "172.15.0.1", "172.32.0.1", "192.169.0.1", "11.0.0.1",
                "jogo.exemplo.com", "servidor.onrender.com"}) {
            assertFalse(new ConfiguracaoDoServidor(publico, 8080, false).emRedePrivada(), publico);
        }
    }

    @Test
    void avisaDeHttpSoForaDaRedeLocalEQuandoNaoHaHttps() {
        assertNull(new ConfiguracaoDoServidor("localhost", 8080, false).avisoDeHttp());
        assertNull(new ConfiguracaoDoServidor("192.168.0.5", 8080, false).avisoDeHttp());
        assertNull(new ConfiguracaoDoServidor("jogo.exemplo.com", 443, true).avisoDeHttp());
        assertNotNull(new ConfiguracaoDoServidor("jogo.exemplo.com", 80, false).avisoDeHttp());
        assertNotNull(new ConfiguracaoDoServidor("8.8.8.8", 8080, false).avisoDeHttp());
    }

    @Test
    void igualdadeConsideraEnderecoPortaEHttps() {
        ConfiguracaoDoServidor base = new ConfiguracaoDoServidor("a.com", 80, false);

        assertEquals(base, new ConfiguracaoDoServidor("A.com", 80, false));
        assertEquals(base.hashCode(), new ConfiguracaoDoServidor("a.com", 80, false).hashCode());
        assertNotEquals(base, new ConfiguracaoDoServidor("b.com", 80, false));
        assertNotEquals(base, new ConfiguracaoDoServidor("a.com", 81, false));
        assertNotEquals(base, new ConfiguracaoDoServidor("a.com", 80, true));
    }
}
