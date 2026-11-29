package br.edu.unifor.missaomarte.gdx;

import br.edu.unifor.missaomarte.application.Acao;
import com.badlogic.gdx.Input;

/**
 * Tradução de teclas em ações. O Android entrega os botões do controle (Bluetooth) como teclas: o direcional
 * tem o mesmo código das setas ({@code DPAD_UP == UP}), então não precisa de {@code case} próprio; o botão A
 * embarca, o B aborta, e a tecla Voltar do Android também aborta a partida.
 */
public final class TecladoParaAcao {
    private TecladoParaAcao() {
    }

    public static Acao converter(int tecla) {
        return switch (tecla) {
            case Input.Keys.W, Input.Keys.UP -> Acao.CIMA;
            case Input.Keys.S, Input.Keys.DOWN -> Acao.BAIXO;
            case Input.Keys.A, Input.Keys.LEFT -> Acao.ESQUERDA;
            case Input.Keys.D, Input.Keys.RIGHT -> Acao.DIREITA;
            case Input.Keys.E, Input.Keys.BUTTON_A -> Acao.EMBARCAR;
            case Input.Keys.Q, Input.Keys.ESCAPE, Input.Keys.BACK, Input.Keys.BUTTON_B -> Acao.ABORTAR;
            default -> Acao.INVALIDA;
        };
    }
}
