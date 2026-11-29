package br.edu.unifor.missaomarte.gdx;

import br.edu.unifor.missaomarte.application.servidor.ArmazenamentoDeTexto;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;

/**
 * Adaptador (Port and Adapter) do {@link ArmazenamentoDeTexto} com as Preferences do libGDX: um arquivo
 * pequeno no desktop e o SharedPreferences privado do aplicativo no Android. Só pode ser criado depois de
 * {@code create()}; por isso o lançador entrega {@code PreferencesArmazenamento::new} como fornecedor e a
 * aplicação só o chama no primeiro uso.
 */
public final class PreferencesArmazenamento implements ArmazenamentoDeTexto {
    private static final String NOME = "missaomarte-grupo07";

    private final Preferences preferencias = Gdx.app.getPreferences(NOME);

    @Override
    public String ler(String chave) {
        return preferencias.contains(chave) ? preferencias.getString(chave) : null;
    }

    @Override
    public void gravar(String chave, String valor) {
        preferencias.putString(chave, valor);
        preferencias.flush();
    }

    @Override
    public void remover(String chave) {
        preferencias.remove(chave);
        preferencias.flush();
    }
}
