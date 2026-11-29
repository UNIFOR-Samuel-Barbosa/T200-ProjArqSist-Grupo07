package br.edu.unifor.missaomarte.application;

import br.edu.unifor.missaomarte.domain.Dificuldade;
import br.edu.unifor.missaomarte.domain.Missao;
import br.edu.unifor.missaomarte.domain.ObjetoRenderizavel;
import br.edu.unifor.missaomarte.domain.Posicao;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MissaoFactoryFantasmasTest {
    private final MissaoFactory fabrica = new MissaoFactory();

    private static List<Posicao> posicoesComSimbolo(Missao missao, char simbolo) {
        List<Posicao> posicoes = new ArrayList<>();
        for (ObjetoRenderizavel objeto : missao.objetosRenderizaveis()) {
            if (objeto.simbolo() == simbolo) {
                posicoes.add(objeto.posicao());
            }
        }
        return posicoes;
    }

    @Test
    void semFantasmasNaoHaSimboloF() {
        for (Dificuldade d : Dificuldade.values()) {
            assertEquals(0, posicoesComSimbolo(fabrica.criar(d, new Random(3), 5), 'F').size());
            assertEquals(0, posicoesComSimbolo(fabrica.criar(d, new Random(3), 5, false), 'F').size());
        }
    }

    @Test
    void criarSemOQuartoArgumentoEIgualACriarComFalso() {
        for (Dificuldade d : Dificuldade.values()) {
            for (long semente = 0; semente < 20; semente++) {
                Missao tres = fabrica.criar(d, new Random(semente), 5);
                Missao quatro = fabrica.criar(d, new Random(semente), 5, false);
                assertEquals(simbolosEPosicoes(tres), simbolosEPosicoes(quatro));
            }
        }
    }

    private static List<String> simbolosEPosicoes(Missao missao) {
        List<String> itens = new ArrayList<>();
        for (ObjetoRenderizavel objeto : missao.objetosRenderizaveis()) {
            itens.add(objeto.simbolo() + "@" + objeto.posicao());
        }
        return itens;
    }

    @Test
    void quantidadeDeFantasmasPorDificuldade() {
        assertEquals(1, posicoesComSimbolo(fabrica.criar(Dificuldade.FACIL, new Random(1), 5, true), 'F').size());
        assertEquals(1, posicoesComSimbolo(fabrica.criar(Dificuldade.MEDIO, new Random(1), 5, true), 'F').size());
        assertEquals(2, posicoesComSimbolo(fabrica.criar(Dificuldade.DIFICIL, new Random(1), 5, true), 'F').size());
    }

    @Test
    void fantasmasSomamAosInimigosClassicosEHaMaisInimigosNaMissao() {
        for (Dificuldade d : Dificuldade.values()) {
            Missao sem = fabrica.criar(d, new Random(5), 5, false);
            Missao com = fabrica.criar(d, new Random(5), 5, true);

            assertEquals(sem.inimigos().size() + MissaoFactory.quantidadeDeFantasmas(d), com.inimigos().size());
            assertEquals(d.quantidadeInimigos(), posicoesComSimbolo(com, 'X').size(), "os clássicos continuam os mesmos");
        }
    }

    @Test
    void fantasmasSaoPostosDepoisEDeixamTodoOResto_NasMesmasCelulasDaMesmaSemente() {
        for (Dificuldade d : Dificuldade.values()) {
            for (long semente = 0; semente < 30; semente++) {
                Missao sem = fabrica.criar(d, new Random(semente), 5, false);
                Missao com = fabrica.criar(d, new Random(semente), 5, true);

                for (char simbolo : new char[] {'P', 'E', 'T', '#', 'X', 'L', '@', 'S'}) {
                    assertEquals(posicoesComSimbolo(sem, simbolo), posicoesComSimbolo(com, simbolo),
                            d + " semente " + semente + " símbolo " + simbolo);
                }
            }
        }
    }

    @Test
    void nenhumaCelulaEOcupadaPorDoisObjetosEOMapaTemOLimiteRespeitado() {
        for (Dificuldade d : Dificuldade.values()) {
            for (long semente = 0; semente < 50; semente++) {
                Missao missao = fabrica.criar(d, new Random(semente), 5, true);
                Set<Posicao> vistas = new HashSet<>();
                for (ObjetoRenderizavel objeto : missao.objetosRenderizaveis()) {
                    Posicao p = objeto.posicao();
                    assertTrue(Math.abs(p.x()) <= 5 && Math.abs(p.y()) <= 5, "fora do mapa: " + p);
                    assertTrue(vistas.add(p), "dois objetos em " + p + " (semente " + semente + ")");
                }
            }
        }
    }

    @Test
    void mesmaSementeGeraAMesmaMissaoComFantasmas() {
        for (Dificuldade d : Dificuldade.values()) {
            assertEquals(simbolosEPosicoes(fabrica.criar(d, new Random(42), 5, true)),
                    simbolosEPosicoes(fabrica.criar(d, new Random(42), 5, true)));
        }
    }
}
