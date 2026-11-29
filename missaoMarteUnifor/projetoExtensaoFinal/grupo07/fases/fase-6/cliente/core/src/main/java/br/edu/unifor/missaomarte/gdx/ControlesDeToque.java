package br.edu.unifor.missaomarte.gdx;

import br.edu.unifor.missaomarte.application.Acao;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Botões virtuais da partida: só geometria e tradução em {@link Acao}, sem libGDX, para os testes não
 * precisarem de janela. O mundo tem 800x600 de conteúdo fixo mais uma área extra à direita (viewport que
 * estende o mundo); os botões ocupam a área extra e acompanham a largura. Sem área extra (tela 4:3) a zona
 * mínima de {@link #ZONA_MINIMA} fica sobre o painel lateral. A sessão do jogo nunca sabe de onde a ação veio.
 */
public final class ControlesDeToque {
    public static final float LARGURA_BASE = 800;
    public static final float ALTURA = 600;
    static final float ZONA_MINIMA = 216;
    static final float FOLGA = 8;
    static final float LADO_MAXIMO = 84;

    public enum Controle { CIMA, BAIXO, ESQUERDA, DIREITA, EMBARCAR, SOM, ABORTAR }

    /** Um botão: retângulo em coordenadas do mundo (y para cima) e o controle que ele representa. */
    public record Tecla(Controle controle, String rotulo, float x, float y, float largura, float altura) {
        /** Inclui as bordas. */
        public boolean contem(float px, float py) {
            return px >= x && px <= x + largura && py >= y && py <= y + altura;
        }

        /** Ação do jogo; {@code null} para o botão de som, que não é uma ação de turno. */
        public Acao acao() {
            return switch (controle) {
                case CIMA -> Acao.CIMA;
                case BAIXO -> Acao.BAIXO;
                case ESQUERDA -> Acao.ESQUERDA;
                case DIREITA -> Acao.DIREITA;
                case EMBARCAR -> Acao.EMBARCAR;
                case ABORTAR -> Acao.ABORTAR;
                case SOM -> null;
            };
        }

        /** Só as setas repetem enquanto o dedo está apoiado. */
        public boolean repete() {
            Acao acao = acao();
            return acao != null && acao.movimento();
        }

        boolean sobrepoe(Tecla outra) {
            return x < outra.x + outra.largura && outra.x < x + largura
                    && y < outra.y + outra.altura && outra.y < y + altura;
        }
    }

    private ControlesDeToque() {
    }

    /** Monta os sete botões para um mundo com a largura informada (800 ou mais). */
    public static List<Tecla> montar(float larguraMundo) {
        float zonaLargura = Math.max(larguraMundo - LARGURA_BASE, ZONA_MINIMA);
        float zonaX = larguraMundo - zonaLargura;
        float lado = Math.min(LADO_MAXIMO, (zonaLargura - 4 * FOLGA) / 3);
        float grade = 3 * lado + 2 * FOLGA;
        float x0 = zonaX + (zonaLargura - grade) / 2;

        float yRodape = 40;
        float alturaRodape = 56;
        float yEmbarcar = yRodape + alturaRodape + FOLGA;
        float alturaEmbarcar = 64;
        float yLinhaInferior = yEmbarcar + alturaEmbarcar + 2 * FOLGA;
        float yCima = yLinhaInferior + lado + FOLGA;
        float metade = (grade - FOLGA) / 2;

        List<Tecla> teclas = new ArrayList<>();
        teclas.add(new Tecla(Controle.CIMA, "^", x0 + lado + FOLGA, yCima, lado, lado));
        teclas.add(new Tecla(Controle.ESQUERDA, "<", x0, yLinhaInferior, lado, lado));
        teclas.add(new Tecla(Controle.BAIXO, "v", x0 + lado + FOLGA, yLinhaInferior, lado, lado));
        teclas.add(new Tecla(Controle.DIREITA, ">", x0 + 2 * (lado + FOLGA), yLinhaInferior, lado, lado));
        teclas.add(new Tecla(Controle.EMBARCAR, "Embarcar", x0, yEmbarcar, grade, alturaEmbarcar));
        teclas.add(new Tecla(Controle.SOM, "Som", x0, yRodape, metade, alturaRodape));
        teclas.add(new Tecla(Controle.ABORTAR, "Abortar", x0 + metade + FOLGA, yRodape, metade, alturaRodape));
        return Collections.unmodifiableList(teclas);
    }

    /** Primeiro botão que contém o ponto, ou {@code null}. */
    public static Tecla em(List<Tecla> teclas, float px, float py) {
        for (Tecla tecla : teclas) {
            if (tecla.contem(px, py)) {
                return tecla;
            }
        }
        return null;
    }
}
