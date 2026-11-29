package br.edu.unifor.missaomarte.gdx;

import br.edu.unifor.missaomarte.application.servidor.ConfiguracaoDoServidor;

/**
 * Estado do formulário de configuração do servidor, sem libGDX: dois campos de texto (endereço e porta),
 * a opção HTTPS, as regras de digitação e a montagem validada da {@link ConfiguracaoDoServidor}.
 * Caracteres inválidos e excesso são descartados na digitação; a validação final continua sendo do valor.
 */
final class FormularioDoServidor {
    static final int PORTA_DIGITOS = 5;

    enum Campo { ENDERECO, PORTA }

    /** Resultado de {@link #montar()}: ou a configuração ou a mensagem para o jogador. */
    record Resultado(ConfiguracaoDoServidor configuracao, String erro) {
        boolean valido() {
            return erro == null;
        }
    }

    private final StringBuilder endereco = new StringBuilder();
    private final StringBuilder porta = new StringBuilder();
    private Campo campo = Campo.ENDERECO;
    private boolean https;

    FormularioDoServidor(ConfiguracaoDoServidor inicial) {
        carregar(inicial);
    }

    void carregar(ConfiguracaoDoServidor configuracao) {
        endereco.setLength(0);
        endereco.append(configuracao.endereco());
        porta.setLength(0);
        porta.append(configuracao.porta());
        https = configuracao.https();
    }

    /** Digita no campo ativo; devolve se o caractere foi aceito. */
    boolean digitar(char c) {
        if (campo == Campo.PORTA) {
            if (c >= '0' && c <= '9' && porta.length() < PORTA_DIGITOS) {
                porta.append(c);
                return true;
            }
            return false;
        }
        boolean permitido = c < 128 && Character.isLetterOrDigit(c) || c == '.' || c == '-';
        if (permitido && endereco.length() < ConfiguracaoDoServidor.ENDERECO_MAXIMO) {
            endereco.append(c);
            return true;
        }
        return false;
    }

    /** Substitui o campo ativo pelo texto, aplicando as mesmas regras de digitação a cada caractere. */
    void definirTexto(String texto) {
        StringBuilder alvo = campo == Campo.ENDERECO ? endereco : porta;
        alvo.setLength(0);
        if (texto == null) {
            return;
        }
        for (int i = 0; i < texto.length(); i++) {
            digitar(texto.charAt(i));
        }
    }

    void apagar() {
        StringBuilder alvo = campo == Campo.ENDERECO ? endereco : porta;
        if (alvo.length() > 0) {
            alvo.deleteCharAt(alvo.length() - 1);
        }
    }

    void alternarCampo() {
        campo = campo == Campo.ENDERECO ? Campo.PORTA : Campo.ENDERECO;
    }

    void selecionarCampo(Campo escolhido) {
        campo = escolhido;
    }

    void alternarHttps() {
        https = !https;
    }

    /** Valida os campos e monta a configuração; nada é gravado aqui. */
    Resultado montar() {
        if (porta.length() == 0) {
            return new Resultado(null, "Informe a porta.");
        }
        int numero = Integer.parseInt(porta.toString());
        String problema = ConfiguracaoDoServidor.validar(endereco.toString(), numero);
        if (problema != null) {
            return new Resultado(null, problema);
        }
        return new Resultado(new ConfiguracaoDoServidor(endereco.toString(), numero, https), null);
    }

    /** Aviso de HTTP fora da rede local para os valores atuais, ou {@code null}. */
    String aviso() {
        Resultado resultado = montar();
        return resultado.valido() ? resultado.configuracao().avisoDeHttp() : null;
    }

    Campo campo() {
        return campo;
    }

    boolean https() {
        return https;
    }

    String endereco() {
        return endereco.toString();
    }

    String porta() {
        return porta.toString();
    }
}
