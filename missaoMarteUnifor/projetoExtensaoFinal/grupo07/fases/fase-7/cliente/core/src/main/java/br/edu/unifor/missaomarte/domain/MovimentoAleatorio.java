package br.edu.unifor.missaomarte.domain;

import java.util.Random;
import java.util.function.Predicate;

/** Comportamento do inimigo clássico (X): um passo em direção sorteada; fica parado se o passo for inválido. */
public final class MovimentoAleatorio implements ComportamentoDoInimigo {
    @Override
    public Posicao proxima(Posicao atual, Random random, int limite, Predicate<Posicao> permitida) {
        int direcao = random.nextInt(4);
        int dx = direcao == 0 ? 1 : direcao == 1 ? -1 : 0;
        int dy = direcao == 2 ? 1 : direcao == 3 ? -1 : 0;
        Posicao proxima = atual.deslocar(dx, dy);
        if (Math.abs(proxima.x()) <= limite && Math.abs(proxima.y()) <= limite && permitida.test(proxima)) {
            return proxima;
        }
        return atual;
    }

    @Override
    public char simbolo() {
        return 'X';
    }
}
