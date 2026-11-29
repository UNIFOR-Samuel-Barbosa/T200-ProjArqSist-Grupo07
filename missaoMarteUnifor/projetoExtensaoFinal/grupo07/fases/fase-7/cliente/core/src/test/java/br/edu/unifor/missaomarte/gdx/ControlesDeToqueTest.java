package br.edu.unifor.missaomarte.gdx;

import br.edu.unifor.missaomarte.application.Acao;
import br.edu.unifor.missaomarte.gdx.ControlesDeToque.Controle;
import br.edu.unifor.missaomarte.gdx.ControlesDeToque.Tecla;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ControlesDeToqueTest {
    /** 4:3, 16:10, 16:9, 18:9 e 21:9 em mundo de altura 600. */
    private static final float[] LARGURAS = {800, 960, 1067, 1200, 1400, 1600, 2400};

    private static Tecla tecla(List<Tecla> teclas, Controle controle) {
        return teclas.stream().filter(t -> t.controle() == controle).findFirst().orElseThrow(AssertionError::new);
    }

    @Test
    void temUmBotaoParaCadaControle() {
        List<Tecla> teclas = ControlesDeToque.montar(1200);

        assertEquals(7, teclas.size());
        Set<Controle> presentes = EnumSet.noneOf(Controle.class);
        teclas.forEach(t -> presentes.add(t.controle()));
        assertEquals(EnumSet.allOf(Controle.class), presentes);
    }

    @Test
    void botaoContemOPontoInclusiveNasBordas() {
        Tecla t = new Tecla(Controle.CIMA, "^", 100, 200, 50, 40);

        assertTrue(t.contem(100, 200));
        assertTrue(t.contem(150, 240));
        assertTrue(t.contem(125, 220));
        assertFalse(t.contem(99.9f, 220));
        assertFalse(t.contem(150.1f, 220));
        assertFalse(t.contem(125, 199.9f));
        assertFalse(t.contem(125, 240.1f));
    }

    @Test
    void botoesFicamDentroDoMundoESemSobreposicaoEmVariasLarguras() {
        for (float largura : LARGURAS) {
            List<Tecla> teclas = ControlesDeToque.montar(largura);
            for (Tecla t : teclas) {
                assertTrue(t.x() >= 0 && t.x() + t.largura() <= largura, t.controle() + " fora da largura " + largura);
                assertTrue(t.y() >= 0 && t.y() + t.altura() <= ControlesDeToque.ALTURA, t.controle() + " fora da altura");
            }
            for (int i = 0; i < teclas.size(); i++) {
                for (int j = i + 1; j < teclas.size(); j++) {
                    assertFalse(teclas.get(i).sobrepoe(teclas.get(j)),
                            teclas.get(i).controle() + " sobrepõe " + teclas.get(j).controle() + " em " + largura);
                }
            }
        }
    }

    @Test
    void comAreaExtraOsBotoesFicamNaAreaExtraADireita() {
        for (float largura : new float[] {1067, 1200, 1600, 2400}) {
            for (Tecla t : ControlesDeToque.montar(largura)) {
                assertTrue(t.x() >= ControlesDeToque.LARGURA_BASE, t.controle() + " invade o jogo em " + largura);
            }
        }
    }

    @Test
    void semAreaExtraEm4por3OsBotoesCabemNaZonaMinimaSobreOPainelLateral() {
        List<Tecla> teclas = ControlesDeToque.montar(800);

        for (Tecla t : teclas) {
            assertTrue(t.x() >= 800 - ControlesDeToque.ZONA_MINIMA, t.controle() + " passa da zona mínima");
        }
    }

    @Test
    void botoesAcompanhamALarguraDaTela() {
        float xEstreito = tecla(ControlesDeToque.montar(1067), Controle.DIREITA).x();
        float xLargo = tecla(ControlesDeToque.montar(1600), Controle.DIREITA).x();

        assertTrue(xLargo > xEstreito, "em tela mais larga os botões acompanham a borda direita");
    }

    @Test
    void alvosTemTamanhoMinimoParaODedo() {
        for (float largura : LARGURAS) {
            for (Tecla t : ControlesDeToque.montar(largura)) {
                assertTrue(t.largura() >= 48 && t.altura() >= 48,
                        t.controle() + " pequeno demais em " + largura + ": " + t.largura() + "x" + t.altura());
            }
        }
    }

    @Test
    void cadaBotaoViraAMesmaAcaoDaTecla() {
        List<Tecla> teclas = ControlesDeToque.montar(1200);

        assertEquals(Acao.CIMA, tecla(teclas, Controle.CIMA).acao());
        assertEquals(Acao.BAIXO, tecla(teclas, Controle.BAIXO).acao());
        assertEquals(Acao.ESQUERDA, tecla(teclas, Controle.ESQUERDA).acao());
        assertEquals(Acao.DIREITA, tecla(teclas, Controle.DIREITA).acao());
        assertEquals(Acao.EMBARCAR, tecla(teclas, Controle.EMBARCAR).acao());
        assertEquals(Acao.ABORTAR, tecla(teclas, Controle.ABORTAR).acao());
        assertNull(tecla(teclas, Controle.SOM).acao(), "o som não é uma ação de turno");
    }

    @Test
    void soAsSetasRepetem() {
        for (Tecla t : ControlesDeToque.montar(1200)) {
            boolean seta = t.controle() == Controle.CIMA || t.controle() == Controle.BAIXO
                    || t.controle() == Controle.ESQUERDA || t.controle() == Controle.DIREITA;
            assertEquals(seta, t.repete(), t.controle().toString());
        }
    }

    @Test
    void procuraOBotaoSobOPontoEDevolveNuloForaDeles() {
        List<Tecla> teclas = ControlesDeToque.montar(1200);
        Tecla cima = tecla(teclas, Controle.CIMA);

        assertEquals(cima, ControlesDeToque.em(teclas, cima.x() + cima.largura() / 2, cima.y() + cima.altura() / 2));
        assertNull(ControlesDeToque.em(teclas, 10, 10));
    }

    @Test
    void listaDeBotoesNaoPodeSerAlterada() {
        List<Tecla> teclas = ControlesDeToque.montar(1200);

        org.junit.jupiter.api.Assertions.assertThrows(UnsupportedOperationException.class, () -> teclas.remove(0));
    }
}
