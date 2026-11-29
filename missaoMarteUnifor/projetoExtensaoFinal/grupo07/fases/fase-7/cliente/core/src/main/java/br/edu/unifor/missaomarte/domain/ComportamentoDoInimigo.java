package br.edu.unifor.missaomarte.domain;

import java.util.Random;
import java.util.function.Predicate;

/**
 * Como um inimigo escolhe a próxima célula (padrão Strategy). Um inimigo novo é uma implementação nova desta
 * interface, sem alterar {@link Inimigo}, {@link Missao} nem a sessão. O comportamento também informa o
 * símbolo, que é como a interface escolhe a imagem sem {@code instanceof}.
 */
public interface ComportamentoDoInimigo {
    /**
     * Próxima posição a partir de {@code atual}; devolver {@code atual} significa ficar parado.
     *
     * @param random   fonte de sorteio da partida; comportamentos determinísticos não devem consumi-la,
     *                 para não alterar os sorteios (e a reprodução por semente) dos outros inimigos
     * @param limite   raio do mapa: as coordenadas vão de {@code -limite} a {@code limite}
     * @param permitida regra da missão para células que o inimigo não pode ocupar (por exemplo, com passageiro)
     */
    Posicao proxima(Posicao atual, Random random, int limite, Predicate<Posicao> permitida);

    char simbolo();
}
