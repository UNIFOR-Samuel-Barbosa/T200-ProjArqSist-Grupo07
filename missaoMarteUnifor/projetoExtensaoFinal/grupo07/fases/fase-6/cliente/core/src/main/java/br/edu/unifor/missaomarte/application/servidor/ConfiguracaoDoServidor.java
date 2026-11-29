package br.edu.unifor.missaomarte.application.servidor;

import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Endereço do servidor de ranking: objeto de valor imutável que valida na criação.
 * Aceita um IPv4 (octetos de 0 a 255) ou um nome de máquina e uma porta de 1 a 65535.
 * Texto com espaço, barra, arroba ou dois-pontos é recusado, nunca "interpretado":
 * assim {@code http://x/a@b} jamais vira um destino diferente do que o jogador digitou.
 */
public record ConfiguracaoDoServidor(String endereco, int porta, boolean https) {
    public static final int PORTA_MINIMA = 1;
    public static final int PORTA_MAXIMA = 65535;
    public static final int ENDERECO_MAXIMO = 253;

    private static final Pattern IPV4 = Pattern.compile("\\d{1,3}(\\.\\d{1,3}){3}");
    private static final Pattern ROTULO = Pattern.compile("[a-z0-9]([a-z0-9-]{0,61}[a-z0-9])?");
    private static final Pattern URL = Pattern.compile("(?i)(https?)://([^/:@\\s?#]+)(?::(\\d{1,5}))?/?");

    /**
     * Padrão final da precedência: o servidor da própria máquina. Declarado DEPOIS dos padrões: o construtor
     * os usa, e os campos estáticos são inicializados na ordem do texto.
     */
    public static final ConfiguracaoDoServidor LOCAL = new ConfiguracaoDoServidor("localhost", 8080, false);

    public ConfiguracaoDoServidor {
        if (endereco == null) {
            throw new IllegalArgumentException("Informe o endereço do servidor.");
        }
        endereco = endereco.trim().toLowerCase(Locale.ROOT);
        String problema = problemaDoEndereco(endereco);
        if (problema != null) {
            throw new IllegalArgumentException(problema);
        }
        if (porta < PORTA_MINIMA || porta > PORTA_MAXIMA) {
            throw new IllegalArgumentException("A porta precisa estar entre 1 e 65535.");
        }
    }

    /** Como o construtor, mas devolve a mensagem de erro em vez de lançar exceção. */
    public static Optional<ConfiguracaoDoServidor> tentar(String endereco, int porta, boolean https) {
        try {
            return Optional.of(new ConfiguracaoDoServidor(endereco, porta, https));
        } catch (IllegalArgumentException invalida) {
            return Optional.empty();
        }
    }

    /** Mensagem do primeiro problema ou {@code null} se os três valores formam uma configuração válida. */
    public static String validar(String endereco, int porta) {
        String texto = endereco == null ? "" : endereco.trim().toLowerCase(Locale.ROOT);
        String problema = problemaDoEndereco(texto);
        if (problema != null) {
            return problema;
        }
        if (porta < PORTA_MINIMA || porta > PORTA_MAXIMA) {
            return "A porta precisa estar entre 1 e 65535.";
        }
        return null;
    }

    /**
     * Lê {@code http://host[:porta]} ou {@code https://host[:porta]}. Qualquer outra forma (caminho, consulta,
     * usuário@, espaços) é recusada. Sem porta, vale a do esquema (80 ou 443).
     */
    public static Optional<ConfiguracaoDoServidor> deUrl(String url) {
        if (url == null) {
            return Optional.empty();
        }
        java.util.regex.Matcher m = URL.matcher(url.trim());
        if (!m.matches()) {
            return Optional.empty();
        }
        boolean https = m.group(1).equalsIgnoreCase("https");
        int porta = https ? 443 : 80;
        if (m.group(3) != null) {
            porta = Integer.parseInt(m.group(3));
        }
        return tentar(m.group(2), porta, https);
    }

    /** Endereço base sem barra final, pronto para receber uma rota: {@code http://localhost:8080}. */
    public String urlBase() {
        return (https ? "https://" : "http://") + endereco + ":" + porta;
    }

    /** Localhost, redes privadas (10/8, 172.16/12, 192.168/16, 127/8, 169.254/16) e nomes sem ponto ou {@code .local}. */
    public boolean emRedePrivada() {
        if (IPV4.matcher(endereco).matches()) {
            String[] o = endereco.split("\\.");
            int a = Integer.parseInt(o[0]);
            int b = Integer.parseInt(o[1]);
            return a == 10 || a == 127 || (a == 172 && b >= 16 && b <= 31)
                    || (a == 192 && b == 168) || (a == 169 && b == 254);
        }
        return endereco.equals("localhost") || endereco.indexOf('.') < 0 || endereco.endsWith(".local");
    }

    /** Aviso para HTTP em endereço público (senha e token iriam sem criptografia); {@code null} quando não há. */
    public String avisoDeHttp() {
        if (https || emRedePrivada()) {
            return null;
        }
        return "Atenção: HTTP fora da rede local envia senha e token sem criptografia.";
    }

    private static String problemaDoEndereco(String endereco) {
        if (endereco.isEmpty()) {
            return "Informe o endereço do servidor.";
        }
        if (endereco.length() > ENDERECO_MAXIMO) {
            return "Endereço longo demais.";
        }
        if (IPV4.matcher(endereco).matches()) {
            for (String octeto : endereco.split("\\.")) {
                if (Integer.parseInt(octeto) > 255) {
                    return "IP inválido: cada número vai de 0 a 255.";
                }
            }
            return null;
        }
        String[] rotulos = endereco.split("\\.", -1);
        for (String rotulo : rotulos) {
            if (!ROTULO.matcher(rotulo).matches()) {
                return "Endereço inválido: use letras, números, ponto e hífen.";
            }
        }
        if (rotulos[rotulos.length - 1].matches("\\d+")) {
            return "Endereço inválido: o último trecho não pode ser só números.";
        }
        return null;
    }
}
