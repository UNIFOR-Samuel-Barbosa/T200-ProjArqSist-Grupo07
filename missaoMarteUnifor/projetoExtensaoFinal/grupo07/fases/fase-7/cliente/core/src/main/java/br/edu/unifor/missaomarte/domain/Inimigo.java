package br.edu.unifor.missaomarte.domain;

import java.util.Random;
import java.util.function.Predicate;

/**
 * Inimigo da missão. A forma de andar vem de um {@link ComportamentoDoInimigo}: o inimigo clássico (X) usa
 * {@link MovimentoAleatorio}; a Sentinela (S), {@link Patrulha}. Colisão e pontos continuam sendo regra da
 * missão e da sessão, iguais para todos os inimigos.
 */
public final class Inimigo implements ObjetoRenderizavel {
    private Posicao posicao;
    private final ComportamentoDoInimigo comportamento;

    /** Inimigo clássico: anda ao acaso, como nas fases anteriores. */
    public Inimigo(Posicao posicao) {
        this(posicao, new MovimentoAleatorio());
    }

    public Inimigo(Posicao posicao, ComportamentoDoInimigo comportamento) {
        this.posicao = posicao;
        this.comportamento = comportamento;
    }

    @Override
    public Posicao posicao() {
        return posicao;
    }

    @Override
    public char simbolo() {
        return comportamento.simbolo();
    }

    public void mover(Random random, int limite, Predicate<Posicao> posicaoPermitida) {
        posicao = comportamento.proxima(posicao, random, limite, posicaoPermitida);
    }
}
