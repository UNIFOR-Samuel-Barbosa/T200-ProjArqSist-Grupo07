package br.edu.unifor.missaomarte.domain;

import org.junit.jupiter.api.Test;

import java.util.Random;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PatrulhaTest {
    private static final Predicate<Posicao> LIVRE = p -> true;

    /** Random que falha se alguém sortear: prova que a patrulha é determinística e não consome sorteios. */
    private static final class ProibidoSortear extends Random {
        @Override
        public int nextInt(int limite) {
            throw new AssertionError("a Sentinela não pode sortear");
        }

        @Override
        public int nextInt() {
            throw new AssertionError("a Sentinela não pode sortear");
        }
    }

    private static Posicao passo(Inimigo inimigo, int limite, Predicate<Posicao> permitida) {
        inimigo.mover(new ProibidoSortear(), limite, permitida);
        return inimigo.posicao();
    }

    @Test
    void horizontalAndaParaADireitaUmaCelulaPorTurno() {
        Inimigo s = new Inimigo(new Posicao(-2, 1), new Patrulha(true));

        assertEquals(new Posicao(-1, 1), passo(s, 5, LIVRE));
        assertEquals(new Posicao(0, 1), passo(s, 5, LIVRE));
        assertEquals(new Posicao(1, 1), passo(s, 5, LIVRE));
    }

    @Test
    void verticalAndaParaBaixo() {
        Inimigo s = new Inimigo(new Posicao(2, -1), new Patrulha(false));

        assertEquals(new Posicao(2, 0), passo(s, 5, LIVRE));
        assertEquals(new Posicao(2, 1), passo(s, 5, LIVRE));
    }

    @Test
    void invertePeloBordaEVoltaSemFicarParada() {
        Inimigo s = new Inimigo(new Posicao(4, 0), new Patrulha(true));

        assertEquals(new Posicao(5, 0), passo(s, 5, LIVRE));
        assertEquals(new Posicao(4, 0), passo(s, 5, LIVRE), "na borda vira e já anda no turno");
        assertEquals(new Posicao(3, 0), passo(s, 5, LIVRE));
    }

    @Test
    void ciclaEntreAsDuasBordasSemSairDoMapa() {
        Inimigo s = new Inimigo(new Posicao(0, 3), new Patrulha(true));

        int minimo = 0;
        int maximo = 0;
        for (int turno = 0; turno < 200; turno++) {
            Posicao p = passo(s, 5, LIVRE);
            assertEquals(3, p.y(), "continua na mesma linha");
            minimo = Math.min(minimo, p.x());
            maximo = Math.max(maximo, p.x());
        }
        assertEquals(-5, minimo);
        assertEquals(5, maximo);
    }

    @Test
    void periodoDoCicloEOvezesAExtensaoDoMapa() {
        Inimigo s = new Inimigo(new Posicao(-5, 2), new Patrulha(true));
        // de -5 a 5 e volta: vai 10 passos, vira e volta 10 passos = 20 turnos para repetir a posição
        passo(s, 5, LIVRE);
        Posicao inicioDoCiclo = new Posicao(-4, 2);
        assertEquals(inicioDoCiclo, s.posicao());
        for (int i = 0; i < 20; i++) {
            passo(s, 5, LIVRE);
        }
        assertEquals(inicioDoCiclo, s.posicao());
    }

    @Test
    void celulaProibidaFazAPatrulhaInverter() {
        Posicao passageiro = new Posicao(1, 0);
        Predicate<Posicao> semPassageiro = p -> !p.equals(passageiro);
        Inimigo s = new Inimigo(new Posicao(0, 0), new Patrulha(true));

        assertEquals(new Posicao(-1, 0), passo(s, 5, semPassageiro), "bloqueada à frente: inverte e anda para trás");
        assertEquals(new Posicao(-2, 0), passo(s, 5, semPassageiro));
    }

    @Test
    void cercadaDosDoisLadosFicaParada() {
        Predicate<Posicao> soAAtual = p -> p.equals(new Posicao(0, 0));
        Inimigo s = new Inimigo(new Posicao(0, 0), new Patrulha(true));

        assertEquals(new Posicao(0, 0), passo(s, 5, soAAtual));
        assertEquals(new Posicao(0, 0), passo(s, 5, soAAtual));
    }

    @Test
    void desbloquearRetomaOMovimento() {
        Posicao[] bloqueada = {new Posicao(1, 0)};
        Predicate<Posicao> regra = p -> !p.equals(bloqueada[0]);
        Inimigo s = new Inimigo(new Posicao(0, 0), new Patrulha(true));
        passo(s, 5, regra); // inverte para a esquerda: (-1,0)

        bloqueada[0] = null;
        // sentido agora é negativo e continua a andar até a borda esquerda
        assertEquals(new Posicao(-2, 0), passo(s, 5, regra));
    }

    @Test
    void cadaSentinelaTemOSeuProprioSentido() {
        Inimigo a = new Inimigo(new Posicao(4, 0), new Patrulha(true));
        Inimigo b = new Inimigo(new Posicao(-4, 1), new Patrulha(true));

        passo(a, 5, LIVRE);
        passo(a, 5, LIVRE); // a inverte
        assertEquals(new Posicao(-3, 1), passo(b, 5, LIVRE), "b não foi afetada pela inversão de a");
    }

    @Test
    void expoSentidoESimbolo() {
        Patrulha h = new Patrulha(true);
        Patrulha v = new Patrulha(false);

        assertEquals(1, h.dx());
        assertEquals(0, h.dy());
        assertEquals(0, v.dx());
        assertEquals(1, v.dy());
        assertEquals('S', h.simbolo());
        assertTrue(new Inimigo(new Posicao(0, 0), h).simbolo() == 'S');
    }
}
