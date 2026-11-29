package br.edu.unifor.missaomarte.gdx;

import br.edu.unifor.missaomarte.gdx.recursos.Som;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.InputProcessor;
import com.badlogic.gdx.utils.Align;

/**
 * Configuração do servidor: endereço, porta e HTTPS, com validação, "Testar conexão" (GET /api/saude no
 * endereço digitado, sem salvar), "Salvar" e "Restaurar padrão". As regras de digitação e de validação são do
 * {@link FormularioDoServidor}; esta tela só desenha e encaminha. Trocar de servidor encerra a sessão.
 * Toque num campo abre a caixa de texto nativa; a letra M é texto aqui, então o atalho de som fica desligado.
 */
final class ConfigServidorScreen extends TelaBase {
    private final FormularioDoServidor formulario;
    private boolean testando;
    private String status = "";

    ConfigServidorScreen(MissaoMarteGame jogo) {
        super(jogo);
        formulario = new FormularioDoServidor(jogo.endereco().atual());
        botoes.add(new Botao("F3  Testar conexão", 190, 262, 200, 44, this::testar));
        botoes.add(new Botao("Enter  Salvar", 410, 262, 200, 44, this::salvar));
        botoes.add(new Botao("F4  Restaurar padrão", 190, 208, 200, 44, this::restaurar));
        botoes.add(new Botao("Esc  Voltar", 410, 208, 200, 44, this::aoVoltar));
        areas.add(new Botao("", 190, 422, 420, 30, () -> tocarNoCampo(FormularioDoServidor.Campo.ENDERECO)));
        areas.add(new Botao("", 190, 377, 420, 30, () -> tocarNoCampo(FormularioDoServidor.Campo.PORTA)));
        areas.add(new Botao("", 190, 332, 420, 30, this::alternarHttps));
    }

    @Override
    protected boolean aceitaAtalhoDeSom() {
        return false;
    }

    @Override
    protected void aoVoltar() {
        jogo.abrirMenu();
    }

    private void alternarHttps() {
        formulario.alternarHttps();
        status = "";
        jogo.audio().tocar(Som.SELECIONAR);
    }

    /** Com toque, abre a caixa nativa; com o mouse, só escolhe o campo para digitar pelo teclado. */
    private void tocarNoCampo(FormularioDoServidor.Campo campo) {
        formulario.selecionarCampo(campo);
        if (!jogo.toque()) {
            return;
        }
        boolean ehPorta = campo == FormularioDoServidor.Campo.PORTA;
        Input.TextInputListener ouvinte = new Input.TextInputListener() {
            @Override
            public void input(String texto) {
                Gdx.app.postRunnable(() -> {
                    if (jogo.getScreen() == ConfigServidorScreen.this) {
                        formulario.selecionarCampo(campo);
                        formulario.definirTexto(texto);
                        status = "";
                    }
                });
            }

            @Override
            public void canceled() {
                // o campo continua como estava
            }
        };
        Gdx.input.getTextInput(ouvinte, ehPorta ? "Porta" : "Endereço do servidor",
                ehPorta ? formulario.porta() : formulario.endereco(),
                ehPorta ? "1 a 65535" : "ex.: 192.168.0.10 ou jogo.exemplo.com",
                ehPorta ? Input.OnscreenKeyboardType.NumberPad : Input.OnscreenKeyboardType.URI);
    }

    /** Pergunta /api/saude ao endereço digitado (ainda não salvo). A tela continua respondendo enquanto espera. */
    private void testar() {
        if (testando) {
            return;
        }
        FormularioDoServidor.Resultado resultado = formulario.montar();
        if (!resultado.valido()) {
            status = resultado.erro();
            return;
        }
        testando = true;
        status = "Testando conexão...";
        jogo.servidor().verificarSaude(resultado.configuracao(), resposta -> {
            if (jogo.getScreen() != this) {
                return; // o jogador já saiu desta tela
            }
            testando = false;
            status = resposta.sucesso() ? "Servidor respondeu: tudo certo." : resposta.erro();
        });
    }

    private void salvar() {
        FormularioDoServidor.Resultado resultado = formulario.montar();
        if (!resultado.valido()) {
            status = resultado.erro();
            return;
        }
        jogo.audio().tocar(Som.SELECIONAR);
        boolean encerrou = jogo.aplicarServidor(resultado.configuracao());
        // O aviso do menu só vale para quem sai da tela; aqui o jogador já lê o status.
        jogo.consumirAviso();
        status = encerrou ? "Servidor salvo. Sessão encerrada: entre de novo." : "Servidor salvo.";
    }

    private void restaurar() {
        jogo.audio().tocar(Som.SELECIONAR);
        boolean encerrou = jogo.restaurarServidor();
        jogo.consumirAviso();
        formulario.carregar(jogo.endereco().atual());
        status = encerrou ? "Padrão restaurado. Sessão encerrada: entre de novo." : "Padrão restaurado.";
    }

    @Override
    protected InputProcessor criarEntrada() {
        return new InputAdapter() {
            @Override
            public boolean keyDown(int keycode) {
                switch (keycode) {
                    case Input.Keys.TAB, Input.Keys.UP, Input.Keys.DOWN -> formulario.alternarCampo();
                    case Input.Keys.F2 -> alternarHttps();
                    case Input.Keys.F3 -> testar();
                    case Input.Keys.F4 -> restaurar();
                    case Input.Keys.BACKSPACE -> {
                        formulario.apagar();
                        status = "";
                    }
                    case Input.Keys.ENTER -> salvar();
                    case Input.Keys.ESCAPE -> aoVoltar();
                    default -> {
                        return false;
                    }
                }
                return true;
            }

            @Override
            public boolean keyTyped(char caractere) {
                if (tempo == 0) {
                    return true; // caractere da tecla que abriu esta tela chega depois da troca
                }
                if (caractere >= ' ' && formulario.digitar(caractere)) {
                    status = "";
                }
                return true;
            }
        };
    }

    @Override
    public void render(float delta) {
        iniciarDesenho(delta);
        painel(150, 90, 500, 440);
        boolean piscar = ((int) (tempo * 2)) % 2 == 0;
        jogo.batch().begin();
        texto("SERVIDOR", 372, 505, Paleta.DESTAQUE);
        campo("Endereço", formulario.endereco(), FormularioDoServidor.Campo.ENDERECO, 445, piscar);
        campo("Porta", formulario.porta(), FormularioDoServidor.Campo.PORTA, 400, piscar);
        texto((formulario.https() ? "[x]" : "[ ]") + " HTTPS  (F2 ou toque)", 190, 355, Paleta.TEXTO);
        texto("Tab ou setas trocam de campo", 190, 330, Paleta.TEXTO);

        jogo.fonte().setColor(Paleta.DESTAQUE);
        jogo.fonte().draw(jogo.batch(), status, 190, 182, 420, Align.left, true);
        String aviso = formulario.aviso();
        if (aviso != null) {
            jogo.fonte().setColor(Paleta.FLASH);
            jogo.fonte().draw(jogo.batch(), aviso, 190, 132, 420, Align.left, true);
        }
        jogo.batch().end();
        desenharBotoes();
    }

    private void campo(String rotulo, String valor, FormularioDoServidor.Campo campo, float y, boolean piscar) {
        boolean ativo = formulario.campo() == campo;
        texto((ativo ? "> " : "  ") + rotulo + ":", 190, y, ativo ? Paleta.DESTAQUE : Paleta.TEXTO);
        texto(valor + (ativo && piscar ? "_" : ""), 290, y, Paleta.TEXTO);
    }
}
