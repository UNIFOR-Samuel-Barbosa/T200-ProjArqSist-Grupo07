package br.edu.unifor.missaomarte.application;

import br.edu.unifor.missaomarte.domain.Asteroide;
import br.edu.unifor.missaomarte.domain.Base;
import br.edu.unifor.missaomarte.domain.Inimigo;
import br.edu.unifor.missaomarte.domain.Missao;
import br.edu.unifor.missaomarte.domain.Nave;
import br.edu.unifor.missaomarte.domain.Passageiro;
import br.edu.unifor.missaomarte.domain.Patrulha;
import br.edu.unifor.missaomarte.domain.Posicao;
import br.edu.unifor.missaomarte.domain.Professor;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A Sentinela dentro de uma partida de verdade: movimento previsível, colisão e passageiros no caminho. */
class GameSessionSentinelaTest {
    private static final class ProibidoSortear extends Random {
        @Override
        public int nextInt(int limite) {
            throw new AssertionError("com só Sentinelas ninguém pode sortear");
        }
    }

    /** Sem nenhum passageiro a missão já nasce cumprida (vitória no 1º turno); este fica longe de tudo. */
    private static List<Passageiro> distante() {
        return List.of(new Professor("Ravi", new Posicao(-5, 5)));
    }

    private static Missao missao(Posicao nave, List<Passageiro> passageiros, Inimigo... inimigos) {
        return new Missao(new Nave(nave, 3), new Base(new Posicao(0, 0)), 5, passageiros,
                Collections.<Asteroide>emptyList(), List.of(inimigos));
    }

    @Test
    void sentinelaAndaUmaCelulaPorTurnoEmQualquerAcaoSemSortear() {
        Inimigo sentinela = new Inimigo(new Posicao(-3, -3), new Patrulha(true));
        GameSession sessao = new GameSession(missao(new Posicao(0, 1), distante(), sentinela),
                new ProibidoSortear(), "Lia", "Fácil", 30);

        sessao.processar(Acao.EMBARCAR); // ação que não move a nave também é um turno
        assertEquals(new Posicao(-2, -3), sentinela.posicao());
        sessao.processar(Acao.CIMA);
        assertEquals(new Posicao(-1, -3), sentinela.posicao());
    }

    @Test
    void naveQueEntraNaCelulaDaSentinelaPerdeVidaEPontos() {
        Inimigo sentinela = new Inimigo(new Posicao(2, 1), new Patrulha(true)); // vai para (3,1)
        Missao missao = missao(new Posicao(0, 1), distante(), sentinela);
        GameSession sessao = new GameSession(missao, new ProibidoSortear(), "Lia", "Fácil", 30);

        ResultadoTurno r1 = sessao.processar(Acao.DIREITA); // nave (1,1), sentinela (3,1)
        assertFalse(r1.teve(EventoTurno.COLISAO));
        sessao.processar(Acao.DIREITA); // nave (2,1), sentinela (4,1)
        ResultadoTurno r3 = sessao.processar(Acao.DIREITA); // nave (3,1), sentinela (5,1)
        assertFalse(r3.teve(EventoTurno.COLISAO), "a sentinela fugiu para a frente");

        int vidas = missao.nave().vidas();
        sessao.processar(Acao.DIREITA); // nave (4,1); sentinela chegou à borda e voltou para (4,1): colisão
        assertEquals(new Posicao(4, 1), sentinela.posicao());
        assertEquals(vidas - 1, missao.nave().vidas());
    }

    @Test
    void sentinelaPoeNaCelulaDaNaveECausaColisaoMesmoComANaveParada() {
        Inimigo sentinela = new Inimigo(new Posicao(-1, 1), new Patrulha(true)); // vai para (0,1), onde está a nave
        Missao missao = missao(new Posicao(0, 1), distante(), sentinela);
        GameSession sessao = new GameSession(missao, new ProibidoSortear(), "Lia", "Fácil", 30);

        ResultadoTurno r = sessao.processar(Acao.EMBARCAR);

        assertTrue(r.teve(EventoTurno.COLISAO));
        assertEquals(2, missao.nave().vidas());
        assertEquals(25, sessao.pontuacao());
    }

    @Test
    void passageiroNoCaminhoFazASentinelaVoltarEElaNuncaPisaNele() {
        Passageiro passageiro = new Professor("Lia", new Posicao(1, -3));
        Inimigo sentinela = new Inimigo(new Posicao(0, -3), new Patrulha(true)); // frente: (1,-3) tem passageiro
        GameSession sessao = new GameSession(missao(new Posicao(0, 1), List.of(passageiro), sentinela),
                new ProibidoSortear(), "Lia", "Fácil", 30);

        for (int turno = 0; turno < 30; turno++) {
            sessao.processar(Acao.EMBARCAR);
            assertFalse(sentinela.posicao().equals(passageiro.posicao()), "pisou no passageiro no turno " + turno);
        }
        assertTrue(sentinela.posicao().x() <= 0, "ficou do lado esquerdo do passageiro");
    }

    @Test
    void sentinelaEInimigoClassicoConvivemEOClassicoContinuaSorteando() {
        Inimigo classico = new Inimigo(new Posicao(3, 3));
        Inimigo sentinela = new Inimigo(new Posicao(-3, -3), new Patrulha(true));
        Random semente = new Random(11);
        Random copia = new Random(11);
        GameSession sessao = new GameSession(missao(new Posicao(0, 1), distante(), classico, sentinela),
                semente, "Lia", "Fácil", 30);
        Inimigo classicoSozinho = new Inimigo(new Posicao(3, 3));

        for (int turno = 0; turno < 40; turno++) {
            sessao.processar(Acao.EMBARCAR);
            classicoSozinho.mover(copia, 5, p -> true);
            if (sessao.estado() != EstadoPartida.EM_ANDAMENTO) {
                break;
            }
            assertEquals(classicoSozinho.posicao(), classico.posicao(),
                    "a Sentinela não pode mudar a sequência de sorteios do clássico (turno " + turno + ")");
        }
    }
}
