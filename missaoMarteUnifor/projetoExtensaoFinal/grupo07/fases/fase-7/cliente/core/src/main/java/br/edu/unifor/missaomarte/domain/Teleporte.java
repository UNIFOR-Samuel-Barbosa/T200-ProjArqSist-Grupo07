package br.edu.unifor.missaomarte.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.Predicate;

/**
 * Comportamento do Fantasma (F): fica parado por alguns turnos (de {@value #ESPERA_MINIMA} a
 * {@value #ESPERA_MAXIMA}, sorteados a cada vez) e então DESAPARECE e REAPARECE de surpresa em um dos quatro
 * cantos do mapa, escolhido ao acaso. Nunca reaparece onde já está nem em célula proibida (com passageiro);
 * se nenhum canto servir, continua parado e tenta de novo no próximo ciclo.
 *
 * <p>Usa o {@code Random} da partida, então a mesma semente repete o mesmo caminho. Guarda a contagem de
 * espera, por isso cada Fantasma precisa da sua própria instância.
 */
public final class Teleporte implements ComportamentoDoInimigo {
    public static final int ESPERA_MINIMA = 2;
    public static final int ESPERA_MAXIMA = 4;

    /** Turnos parados que ainda faltam; -1 antes do primeiro turno (o sorteio acontece lá). */
    private int restante = -1;

    @Override
    public Posicao proxima(Posicao atual, Random random, int limite, Predicate<Posicao> permitida) {
        if (restante < 0) {
            restante = sortearEspera(random);
        }
        if (restante > 0) {
            restante--;
            return atual;
        }
        restante = sortearEspera(random);

        List<Posicao> cantos = new ArrayList<>();
        for (Posicao canto : cantosDoMapa(limite)) {
            if (!canto.equals(atual) && permitida.test(canto)) {
                cantos.add(canto);
            }
        }
        if (cantos.isEmpty()) {
            return atual;
        }
        return cantos.get(random.nextInt(cantos.size()));
    }

    /** Os quatro cantos, sempre na mesma ordem (a ordem importa para a reprodução por semente). */
    static List<Posicao> cantosDoMapa(int limite) {
        List<Posicao> cantos = new ArrayList<>();
        cantos.add(new Posicao(-limite, -limite));
        cantos.add(new Posicao(limite, -limite));
        cantos.add(new Posicao(-limite, limite));
        cantos.add(new Posicao(limite, limite));
        return cantos;
    }

    private static int sortearEspera(Random random) {
        return ESPERA_MINIMA + random.nextInt(ESPERA_MAXIMA - ESPERA_MINIMA + 1);
    }

    /** Turnos parados que faltam até o próximo teleporte; -1 se ainda não houve nenhum turno. */
    public int turnosRestantes() {
        return restante;
    }

    @Override
    public char simbolo() {
        return 'F';
    }
}
