package br.edu.unifor.missaomarte.domain;

import org.junit.jupiter.api.Test;

import java.util.Random;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertEquals;

class InimigoTest {
    /** Cópia fiel do algoritmo do inimigo da Fase 5, para provar que a refatoração não mudou o comportamento. */
    private static Posicao movimentoDaFase5(Posicao posicao, Random random, int limite, Predicate<Posicao> permitida) {
        int direcao = random.nextInt(4);
        int dx = direcao == 0 ? 1 : direcao == 1 ? -1 : 0;
        int dy = direcao == 2 ? 1 : direcao == 3 ? -1 : 0;
        Posicao proxima = posicao.deslocar(dx, dy);
        if (Math.abs(proxima.x()) <= limite && Math.abs(proxima.y()) <= limite && permitida.test(proxima)) {
            return proxima;
        }
        return posicao;
    }

    @Test
    void inimigoClassicoSegueExatamenteOCaminhoDaFase5ParaVariasSementes() {
        Predicate<Posicao> semCentro = p -> !p.equals(new Posicao(0, 0));
        for (long semente = 0; semente < 25; semente++) {
            Inimigo inimigo = new Inimigo(new Posicao(2, -2));
            Posicao esperada = new Posicao(2, -2);
            Random novo = new Random(semente);
            Random antigo = new Random(semente);
            for (int turno = 0; turno < 300; turno++) {
                inimigo.mover(novo, 3, semCentro);
                esperada = movimentoDaFase5(esperada, antigo, 3, semCentro);
                assertEquals(esperada, inimigo.posicao(), "semente " + semente + " turno " + turno);
            }
            assertEquals(antigo.nextInt(), novo.nextInt(), "consumiu o mesmo número de sorteios");
        }
    }

    @Test
    void inimigoClassicoTemSimboloXEnaoSaiDoMapa() {
        Inimigo inimigo = new Inimigo(new Posicao(0, 0));
        Random random = new Random(7);

        assertEquals('X', inimigo.simbolo());
        for (int i = 0; i < 500; i++) {
            inimigo.mover(random, 2, p -> true);
            assertEquals(true, Math.abs(inimigo.posicao().x()) <= 2 && Math.abs(inimigo.posicao().y()) <= 2);
        }
    }

    @Test
    void simboloVemDoComportamento() {
        ComportamentoDoInimigo parado = new ComportamentoDoInimigo() {
            @Override
            public Posicao proxima(Posicao atual, Random random, int limite, Predicate<Posicao> permitida) {
                return atual;
            }

            @Override
            public char simbolo() {
                return 'Z';
            }
        };
        Inimigo inimigo = new Inimigo(new Posicao(1, 1), parado);

        inimigo.mover(new Random(1), 5, p -> true);

        assertEquals('Z', inimigo.simbolo());
        assertEquals(new Posicao(1, 1), inimigo.posicao());
    }

    @Test
    void sentinelaTemSimboloS() {
        assertEquals('S', new Inimigo(new Posicao(0, 0), new Patrulha(true)).simbolo());
    }
}
