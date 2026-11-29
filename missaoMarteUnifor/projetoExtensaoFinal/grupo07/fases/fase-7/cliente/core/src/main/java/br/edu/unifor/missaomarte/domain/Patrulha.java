package br.edu.unifor.missaomarte.domain;

import java.util.Random;
import java.util.function.Predicate;

/**
 * Comportamento da Sentinela (S): anda uma célula por turno em linha reta (horizontal ou vertical) e INVERTE
 * o sentido ao encontrar a borda do mapa ou uma célula proibida (com passageiro). Se não puder andar nem para
 * trás, fica parada. Não sorteia nada: o caminho é previsível, o que permite ao jogador calcular a hora certa
 * de passar, e não consome o {@code Random} da partida (os inimigos clássicos sorteiam como antes).
 *
 * <p>Guarda o sentido atual, então cada Sentinela precisa da sua própria instância.
 */
public final class Patrulha implements ComportamentoDoInimigo {
    private int dx;
    private int dy;

    /** Começa andando no sentido positivo do eixo escolhido (direita ou para baixo). */
    public Patrulha(boolean horizontal) {
        this.dx = horizontal ? 1 : 0;
        this.dy = horizontal ? 0 : 1;
    }

    @Override
    public Posicao proxima(Posicao atual, Random random, int limite, Predicate<Posicao> permitida) {
        Posicao frente = atual.deslocar(dx, dy);
        if (livre(frente, limite, permitida)) {
            return frente;
        }
        dx = -dx;
        dy = -dy;
        Posicao atras = atual.deslocar(dx, dy);
        return livre(atras, limite, permitida) ? atras : atual;
    }

    private static boolean livre(Posicao posicao, int limite, Predicate<Posicao> permitida) {
        return Math.abs(posicao.x()) <= limite && Math.abs(posicao.y()) <= limite && permitida.test(posicao);
    }

    public int dx() {
        return dx;
    }

    public int dy() {
        return dy;
    }

    @Override
    public char simbolo() {
        return 'S';
    }
}
