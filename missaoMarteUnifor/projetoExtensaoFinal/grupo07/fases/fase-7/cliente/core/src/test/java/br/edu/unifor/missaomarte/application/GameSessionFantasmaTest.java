package br.edu.unifor.missaomarte.application;

import br.edu.unifor.missaomarte.domain.Asteroide;
import br.edu.unifor.missaomarte.domain.Base;
import br.edu.unifor.missaomarte.domain.Inimigo;
import br.edu.unifor.missaomarte.domain.Missao;
import br.edu.unifor.missaomarte.domain.Nave;
import br.edu.unifor.missaomarte.domain.Passageiro;
import br.edu.unifor.missaomarte.domain.Posicao;
import br.edu.unifor.missaomarte.domain.Professor;
import br.edu.unifor.missaomarte.domain.Teleporte;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** O Fantasma dentro de uma partida de verdade: aparece de surpresa e a colisão segue as regras de sempre. */
class GameSessionFantasmaTest {
    private static List<Passageiro> distante() {
        return List.of(new Professor("Ravi", new Posicao(-4, 4)));
    }

    private static Missao missao(Posicao nave, Inimigo fantasma) {
        return new Missao(new Nave(nave, 3), new Base(new Posicao(0, 0)), 5, distante(),
                Collections.<Asteroide>emptyList(), List.of(fantasma));
    }

    @Test
    void fantasmaApareceNumCantoEColideComANaveQueEstaLa() {
        Inimigo fantasma = new Inimigo(new Posicao(0, 3), new Teleporte());
        Missao missao = missao(new Posicao(5, 5), fantasma);
        GameSession sessao = new GameSession(missao, new Random(8), "Lia", "Fácil", 30);

        boolean colidiu = false;
        for (int turno = 0; turno < 300 && sessao.estado() == EstadoPartida.EM_ANDAMENTO && !colidiu; turno++) {
            ResultadoTurno r = sessao.processar(Acao.EMBARCAR);
            colidiu = r.teve(EventoTurno.COLISAO);
            if (colidiu) {
                assertEquals(new Posicao(5, 5), fantasma.posicao(), "a surpresa foi no canto onde a nave estava");
            }
        }

        assertTrue(colidiu, "em 300 turnos o fantasma deveria ter aparecido no canto da nave");
        assertTrue(missao.nave().vidas() < 3);
    }

    @Test
    void fantasmaNuncaPisaEmPassageiroENuncaSaiDoMapa() {
        Posicao passageiro = new Posicao(-4, 4);
        Inimigo fantasma = new Inimigo(new Posicao(0, 3), new Teleporte());
        Missao missao = new Missao(new Nave(new Posicao(0, 1), 3), new Base(new Posicao(0, 0)), 5,
                List.of(new Professor("Ravi", passageiro), new Professor("Lia", new Posicao(5, 5))),
                Collections.<Asteroide>emptyList(), List.of(fantasma));
        GameSession sessao = new GameSession(missao, new Random(5), "Lia", "Fácil", 30);

        for (int turno = 0; turno < 200 && sessao.estado() == EstadoPartida.EM_ANDAMENTO; turno++) {
            sessao.processar(Acao.EMBARCAR);
            Posicao p = fantasma.posicao();
            assertTrue(Math.abs(p.x()) <= 5 && Math.abs(p.y()) <= 5);
            assertTrue(!p.equals(passageiro) && !p.equals(new Posicao(5, 5)), "pisou em passageiro em " + p);
        }
    }
}
