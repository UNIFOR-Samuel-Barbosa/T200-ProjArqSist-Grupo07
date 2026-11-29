package br.edu.unifor.missaomarte.gdx;

import br.edu.unifor.missaomarte.domain.Dificuldade;
import br.edu.unifor.missaomarte.gdx.recursos.Som;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.InputProcessor;

final class NovaPartidaScreen extends TelaBase {
    private final StringBuilder nome = new StringBuilder();
    private Dificuldade dificuldade = Dificuldade.MEDIO;
    private boolean fantasmas;
    private boolean tecladoNomeAberto;

    NovaPartidaScreen(MissaoMarteGame jogo) {
        super(jogo);
        botoes.add(new Botao("F1  Fácil", 196, 300, 132, 46, () -> escolher(Dificuldade.FACIL)));
        botoes.add(new Botao("F2  Médio", 334, 300, 132, 46, () -> escolher(Dificuldade.MEDIO)));
        botoes.add(new Botao("F3  Difícil", 472, 300, 132, 46, () -> escolher(Dificuldade.DIFICIL)));
        // Linha de opção (não é botão desenhado): toque ou clique nela também alterna.
        areas.add(new Botao("", 210, 264, 380, 30, this::alternarFantasmas));
        botoes.add(new Botao("Enter  Decolar!", 300, 214, 200, 46, this::decolar));
        botoes.add(new Botao("Esc  Voltar", 330, 154, 140, 42, jogo::abrirMenu));
        if (!jogo.logado()) {
            areas.add(new Botao("", 320, 402, 300, 36, this::abrirTecladoNome));
        }
    }

    /** Convidado digita o nome (a letra M faz parte dele); logado usa o nome da conta e pode usar M. */
    @Override
    protected boolean aceitaAtalhoDeSom() {
        return jogo.logado();
    }

    private String piloto() {
        if (jogo.logado()) {
            return jogo.sessao().nome();
        }
        return nome.length() == 0 ? "Piloto" : nome.toString();
    }

    private void abrirTecladoNome() {
        if (!jogo.toque() || jogo.logado() || tecladoNomeAberto) {
            return;
        }
        tecladoNomeAberto = true;
        Gdx.input.getTextInput(new Input.TextInputListener() {
            @Override
            public void input(String texto) {
                Gdx.app.postRunnable(() -> {
                    tecladoNomeAberto = false;
                    if (jogo.getScreen() == NovaPartidaScreen.this) {
                        nome.setLength(0);
                        for (int indice = 0; indice < texto.length() && nome.length() < 24; indice++) {
                            char caractere = texto.charAt(indice);
                            if (!Character.isISOControl(caractere)) {
                                nome.append(caractere);
                            }
                        }
                    }
                });
            }

            @Override
            public void canceled() {
                Gdx.app.postRunnable(() -> tecladoNomeAberto = false);
            }
        }, "Nome do piloto", nome.toString(), "Até 24 caracteres", Input.OnscreenKeyboardType.Default);
    }

    /** A dificuldade escolhida fica em menta, como uma opção marcada. */
    @Override
    protected boolean destacado(Botao botao) {
        return super.destacado(botao) || botao.rotulo().endsWith(dificuldade.toString());
    }

    @Override
    protected InputProcessor criarEntrada() {
        return new InputAdapter() {
            @Override
            public boolean keyDown(int keycode) {
                switch (keycode) {
                    case Input.Keys.F1 -> escolher(Dificuldade.FACIL);
                    case Input.Keys.F2 -> escolher(Dificuldade.MEDIO);
                    case Input.Keys.F3 -> escolher(Dificuldade.DIFICIL);
                    case Input.Keys.F4 -> alternarFantasmas();
                    case Input.Keys.BACKSPACE -> {
                        if (nome.length() > 0) {
                            nome.deleteCharAt(nome.length() - 1);
                        }
                    }
                    case Input.Keys.ENTER -> decolar();
                    case Input.Keys.ESCAPE -> jogo.abrirMenu();
                    default -> {
                        return false;
                    }
                }
                return true;
            }

            @Override
            public boolean keyTyped(char character) {
                if (tempo == 0) {
                    return true; // caractere da tecla que abriu esta tela (ex.: "1" do menu) chega depois da troca
                }
                if (!jogo.logado() && !Character.isISOControl(character) && nome.length() < 24) {
                    nome.append(character);
                }
                return true;
            }
        };
    }

    private void escolher(Dificuldade escolhida) {
        dificuldade = escolhida;
        jogo.audio().tocar(Som.SELECIONAR);
    }

    private void alternarFantasmas() {
        fantasmas = !fantasmas;
        jogo.audio().tocar(Som.SELECIONAR);
    }

    private void decolar() {
        jogo.audio().tocar(Som.SELECIONAR);
        jogo.setScreen(new PartidaScreen(jogo, piloto(), dificuldade, fantasmas));
    }

    @Override
    public void render(float delta) {
        iniciarDesenho(delta);
        painel(170, 120, 460, 380);
        if (!jogo.logado()) {
            painel(320, 402, 300, 36);
        }
        jogo.batch().begin();
        texto("NOVA MISSÃO", 350, 470, Paleta.DESTAQUE);
        texto("Nome do piloto:", 210, 425, Paleta.TEXTO);
        if (jogo.logado()) {
            texto(jogo.sessao().nome() + "  (sua conta)", 330, 425, Paleta.DESTAQUE);
        } else {
            texto(nome + (((int) (tempo * 2)) % 2 == 0 ? "_" : ""), 330, 425, Paleta.DESTAQUE);
            if (jogo.toque()) {
                texto("Toque no campo para digitar", 330, 395, Paleta.TEXTO);
            }
        }
        texto("Dificuldade:", 210, 370, Paleta.TEXTO);
        texto((fantasmas ? "[x]" : "[ ]") + " Fantasmas teleportadores (F4 ou toque)", 210, 285,
                fantasmas ? Paleta.DESTAQUE : Paleta.TEXTO);
        jogo.batch().end();
        desenharBotoes();
    }
}
