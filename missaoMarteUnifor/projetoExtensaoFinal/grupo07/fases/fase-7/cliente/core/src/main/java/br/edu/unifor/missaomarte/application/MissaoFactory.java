package br.edu.unifor.missaomarte.application;

import br.edu.unifor.missaomarte.domain.Asteroide;
import br.edu.unifor.missaomarte.domain.Astronauta;
import br.edu.unifor.missaomarte.domain.Base;
import br.edu.unifor.missaomarte.domain.Dificuldade;
import br.edu.unifor.missaomarte.domain.Engenheiro;
import br.edu.unifor.missaomarte.domain.Inimigo;
import br.edu.unifor.missaomarte.domain.Missao;
import br.edu.unifor.missaomarte.domain.Teleporte;
import br.edu.unifor.missaomarte.domain.Nave;
import br.edu.unifor.missaomarte.domain.Passageiro;
import br.edu.unifor.missaomarte.domain.Posicao;
import br.edu.unifor.missaomarte.domain.Professor;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.Arrays;

public final class MissaoFactory {
    private static final String[] NOMES = {"Lia", "Caio", "Ravi", "Nina", "Bento"};

    /** Missão clássica, sem Fantasmas (igual às fases anteriores, com os mesmos sorteios). */
    public Missao criar(Dificuldade dificuldade, Random random, int limite) {
        return criar(dificuldade, random, limite, false);
    }

    /**
     * Com {@code comFantasmas}, soma Fantasmas (que se teleportam) aos inimigos clássicos: 1 em Fácil e Médio,
     * 2 em Difícil. Eles são posicionados DEPOIS de tudo o mais: passageiros, asteroides e inimigos clássicos
     * saem nas mesmas células que sairiam sem eles, para a mesma semente.
     */
    public Missao criar(Dificuldade dificuldade, Random random, int limite, boolean comFantasmas) {
        if (limite < 2) {
            throw new IllegalArgumentException("O mapa precisa ter raio de pelo menos 2.");
        }

        Posicao base = new Posicao(0, 0);
        Posicao inicio = new Posicao(0, 1);
        Set<Posicao> ocupadas = new HashSet<>(Arrays.asList(base, inicio));
        List<Passageiro> passageiros = new ArrayList<>();
        List<Asteroide> asteroides = new ArrayList<>();
        List<Inimigo> inimigos = new ArrayList<>();

        for (int i = 0; i < dificuldade.quantidadePassageiros(); i++) {
            Posicao posicao = posicaoLivre(random, limite, ocupadas);
            Passageiro passageiro = switch (i % 3) {
                case 0 -> new Professor(NOMES[i % NOMES.length], posicao);
                case 1 -> new Engenheiro(NOMES[i % NOMES.length], posicao);
                default -> new Astronauta(NOMES[i % NOMES.length], posicao);
            };
            passageiros.add(passageiro);
        }
        for (int i = 0; i < dificuldade.quantidadeAsteroides(); i++) {
            asteroides.add(new Asteroide(posicaoLivre(random, limite, ocupadas)));
        }
        for (int i = 0; i < dificuldade.quantidadeInimigos(); i++) {
            inimigos.add(new Inimigo(posicaoLivre(random, limite, ocupadas)));
        }

        if (comFantasmas) {
            for (int i = 0; i < quantidadeDeFantasmas(dificuldade); i++) {
                // Uma instância de Teleporte por Fantasma: cada um tem a sua própria contagem de espera.
                inimigos.add(new Inimigo(posicaoLivre(random, limite, ocupadas), new Teleporte()));
            }
        }

        return new Missao(new Nave(inicio, dificuldade.quantidadePassageiros()),
                new Base(base), limite, passageiros, asteroides, inimigos);
    }

    static int quantidadeDeFantasmas(Dificuldade dificuldade) {
        return dificuldade == Dificuldade.DIFICIL ? 2 : 1;
    }

    private Posicao posicaoLivre(Random random, int limite, Set<Posicao> ocupadas) {
        while (true) {
            Posicao candidata = new Posicao(random.nextInt(limite * 2 + 1) - limite,
                    random.nextInt(limite * 2 + 1) - limite);
            if (ocupadas.add(candidata)) {
                return candidata;
            }
        }
    }
}
