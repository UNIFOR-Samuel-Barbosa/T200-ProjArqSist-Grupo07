package br.edu.unifor.missaomarte.application.servidor;

import java.util.Optional;
import java.util.function.Supplier;

/**
 * Qual servidor o jogo usa agora. Precedência: valor salvo > padrão do lançador
 * ({@code -Dmissaomarte.servidor} no desktop, {@code -PservidorPadrao} no Android) > {@code http://localhost:8080}.
 *
 * <p>O armazenamento é pedido por um {@link Supplier} e só é consultado no primeiro uso: as Preferences do
 * libGDX não existem antes de {@code create()}, e o lançador monta este objeto antes disso.
 * Só grava endereço, porta e HTTPS; um valor salvo inválido é ignorado.
 */
public final class EnderecoDoServidor {
    static final String CHAVE_ENDERECO = "servidor.endereco";
    static final String CHAVE_PORTA = "servidor.porta";
    static final String CHAVE_HTTPS = "servidor.https";

    private final Supplier<ArmazenamentoDeTexto> origemDoArmazenamento;
    private final ConfiguracaoDoServidor padrao;
    private ArmazenamentoDeTexto armazenamento;
    private ConfiguracaoDoServidor atual;

    public EnderecoDoServidor(Supplier<ArmazenamentoDeTexto> origemDoArmazenamento, ConfiguracaoDoServidor padraoDoLancador) {
        this.origemDoArmazenamento = origemDoArmazenamento;
        this.padrao = padraoDoLancador == null ? ConfiguracaoDoServidor.LOCAL : padraoDoLancador;
    }

    /** Padrão sem nada salvo: o do lançador ou, se ele não informou, o servidor local. */
    public ConfiguracaoDoServidor padrao() {
        return padrao;
    }

    /** Configuração em uso (lê o armazenamento na primeira chamada). */
    public ConfiguracaoDoServidor atual() {
        if (atual == null) {
            atual = salvo().orElse(padrao);
        }
        return atual;
    }

    /** Endereço base para montar as chamadas; consultado a cada requisição, então a troca vale na hora. */
    public String urlBase() {
        return atual().urlBase();
    }

    public void salvar(ConfiguracaoDoServidor configuracao) {
        ArmazenamentoDeTexto destino = armazenamento();
        destino.gravar(CHAVE_ENDERECO, configuracao.endereco());
        destino.gravar(CHAVE_PORTA, Integer.toString(configuracao.porta()));
        destino.gravar(CHAVE_HTTPS, Boolean.toString(configuracao.https()));
        atual = configuracao;
    }

    /** Apaga o que foi salvo e volta ao padrão. */
    public void restaurarPadrao() {
        ArmazenamentoDeTexto destino = armazenamento();
        destino.remover(CHAVE_ENDERECO);
        destino.remover(CHAVE_PORTA);
        destino.remover(CHAVE_HTTPS);
        atual = padrao;
    }

    /** Valor salvo e válido; texto estragado ou incompleto vira "nada salvo". */
    private Optional<ConfiguracaoDoServidor> salvo() {
        ArmazenamentoDeTexto origem = armazenamento();
        String endereco = origem.ler(CHAVE_ENDERECO);
        String porta = origem.ler(CHAVE_PORTA);
        if (endereco == null || porta == null) {
            return Optional.empty();
        }
        try {
            return ConfiguracaoDoServidor.tentar(endereco, Integer.parseInt(porta.trim()),
                    Boolean.parseBoolean(origem.ler(CHAVE_HTTPS)));
        } catch (NumberFormatException invalida) {
            return Optional.empty();
        }
    }

    private ArmazenamentoDeTexto armazenamento() {
        if (armazenamento == null) {
            armazenamento = origemDoArmazenamento.get();
        }
        return armazenamento;
    }
}
