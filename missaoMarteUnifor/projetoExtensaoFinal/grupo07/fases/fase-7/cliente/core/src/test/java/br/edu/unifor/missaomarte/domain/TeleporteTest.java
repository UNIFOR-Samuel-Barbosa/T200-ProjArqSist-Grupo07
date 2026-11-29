package br.edu.unifor.missaomarte.domain;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TeleporteTest {
    private static final int LIMITE = 5;
    private static final Predicate<Posicao> LIVRE = p -> true;
    private static final Set<Posicao> CANTOS = new HashSet<>(Teleporte.cantosDoMapa(LIMITE));

    private static void passo(Inimigo fantasma, Random random, Predicate<Posicao> permitida) {
        fantasma.mover(random, LIMITE, permitida);
    }

    /** Anda N turnos e devolve a posição após cada um. */
    private static List<Posicao> trilha(Inimigo fantasma, Random random, int turnos, Predicate<Posicao> permitida) {
        List<Posicao> posicoes = new ArrayList<>();
        for (int i = 0; i < turnos; i++) {
            passo(fantasma, random, permitida);
            posicoes.add(fantasma.posicao());
        }
        return posicoes;
    }

    @Test
    void osQuatroCantosSaoOsExtremosDoMapa() {
        assertEquals(Set.of(new Posicao(-5, -5), new Posicao(5, -5), new Posicao(-5, 5), new Posicao(5, 5)), CANTOS);
        assertEquals(4, Teleporte.cantosDoMapa(LIMITE).size());
    }

    @Test
    void fantasmaTemSimboloF() {
        assertEquals('F', new Teleporte().simbolo());
        assertEquals('F', new Inimigo(new Posicao(0, 0), new Teleporte()).simbolo());
    }

    @Test
    void ficaParadoEntreOsTeleportesESoReapareceEmCantos() {
        for (long semente = 0; semente < 30; semente++) {
            Inimigo f = new Inimigo(new Posicao(1, 2), new Teleporte());
            Posicao anterior = f.posicao();
            for (Posicao p : trilha(f, new Random(semente), 200, LIVRE)) {
                if (!p.equals(anterior)) {
                    assertTrue(CANTOS.contains(p), "teleportou para fora de um canto: " + p + " (semente " + semente + ")");
                }
                anterior = p;
            }
        }
    }

    @Test
    void esperaDeDoisAQuatroTurnosParadoAntesDeCadaTeleporte() {
        for (long semente = 0; semente < 30; semente++) {
            Inimigo f = new Inimigo(new Posicao(1, 2), new Teleporte());
            Random random = new Random(semente);
            int parados = 0;
            Posicao anterior = f.posicao();
            for (int turno = 0; turno < 300; turno++) {
                passo(f, random, LIVRE);
                if (f.posicao().equals(anterior)) {
                    parados++;
                } else {
                    assertTrue(parados >= Teleporte.ESPERA_MINIMA && parados <= Teleporte.ESPERA_MAXIMA,
                            "ficou " + parados + " turnos parado (semente " + semente + ")");
                    parados = 0;
                }
                anterior = f.posicao();
            }
        }
    }

    @Test
    void naoReapareceOndeJaEstaNemSeTeleportaParaOMesmoLugar() {
        Inimigo f = new Inimigo(new Posicao(5, 5), new Teleporte());
        Posicao anterior = f.posicao();
        int teleportes = 0;
        for (Posicao p : trilha(f, new Random(3), 400, LIVRE)) {
            if (!p.equals(anterior)) {
                teleportes++;
            }
            anterior = p;
        }
        assertTrue(teleportes > 10, "deveria ter se teleportado várias vezes, foram " + teleportes);
    }

    @Test
    void visitaOsQuatroCantosComOTempo() {
        Inimigo f = new Inimigo(new Posicao(0, 3), new Teleporte());
        Set<Posicao> visitados = new HashSet<>(trilha(f, new Random(9), 2000, LIVRE));

        assertTrue(visitados.containsAll(CANTOS), "visitou só " + visitados);
    }

    @Test
    void celulaProibidaNuncaEEscolhida() {
        Posicao proibida = new Posicao(5, 5);
        Predicate<Posicao> regra = p -> !p.equals(proibida);
        for (long semente = 0; semente < 20; semente++) {
            Inimigo f = new Inimigo(new Posicao(0, 0), new Teleporte());
            for (Posicao p : trilha(f, new Random(semente), 300, regra)) {
                assertFalse(p.equals(proibida), "reapareceu no canto proibido (semente " + semente + ")");
            }
        }
    }

    @Test
    void semNenhumCantoValidoFicaParadoEContinuaTentando() {
        Predicate<Posicao> nenhum = p -> false;
        Inimigo f = new Inimigo(new Posicao(1, 1), new Teleporte());

        for (Posicao p : trilha(f, new Random(1), 50, nenhum)) {
            assertEquals(new Posicao(1, 1), p);
        }
        Teleporte t = (Teleporte) comportamentoDe(new Teleporte());
        assertEquals(-1, t.turnosRestantes(), "antes do primeiro turno nada foi sorteado");
    }

    private static ComportamentoDoInimigo comportamentoDe(ComportamentoDoInimigo c) {
        return c;
    }

    @Test
    void mesmaSementeRepeteOMesmoCaminhoEOutraSementeMuda() {
        List<Posicao> a = trilha(new Inimigo(new Posicao(0, 3), new Teleporte()), new Random(21), 120, LIVRE);
        List<Posicao> b = trilha(new Inimigo(new Posicao(0, 3), new Teleporte()), new Random(21), 120, LIVRE);
        List<Posicao> c = trilha(new Inimigo(new Posicao(0, 3), new Teleporte()), new Random(22), 120, LIVRE);

        assertEquals(a, b);
        assertTrue(!a.equals(c), "sementes diferentes deveriam gerar caminhos diferentes");
    }

    @Test
    void cadaFantasmaTemASuaPropriaContagem() {
        Teleporte um = new Teleporte();
        Teleporte outro = new Teleporte();
        Random random = new Random(4);

        um.proxima(new Posicao(0, 0), random, LIMITE, LIVRE);

        assertTrue(um.turnosRestantes() >= 0);
        assertEquals(-1, outro.turnosRestantes(), "o outro fantasma ainda não jogou");
    }

    @Test
    void funcionaEmMapasDeOutroTamanho() {
        Inimigo f = new Inimigo(new Posicao(0, 0), new Teleporte());
        Random random = new Random(2);
        Set<Posicao> cantos = new HashSet<>(Teleporte.cantosDoMapa(2));

        for (int i = 0; i < 200; i++) {
            f.mover(random, 2, LIVRE);
            Posicao p = f.posicao();
            assertTrue(p.equals(new Posicao(0, 0)) || cantos.contains(p), "fora dos cantos do mapa 2: " + p);
        }
    }
}
