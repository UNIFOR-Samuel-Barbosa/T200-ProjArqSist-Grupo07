package br.edu.unifor.missaomarte.application.servidor;

/**
 * Porta (Port and Adapter) para guardar pequenos textos no aparelho. No jogo, o adaptador usa as
 * Preferences do libGDX; nos testes, um mapa em memória. Nunca guarde senha nem token por aqui.
 */
public interface ArmazenamentoDeTexto {
    /** Valor guardado ou {@code null} se a chave não existe. */
    String ler(String chave);

    void gravar(String chave, String valor);

    void remover(String chave);
}
