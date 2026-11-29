package br.edu.unifor.missaomarte.servidor.api;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Rota pública de saúde: responde {@code {"status":"ok"}} se o servidor está de pé. É o que o botão
 * "Testar conexão" do jogo e o health check da hospedagem consultam. Não toca o banco, não exige token e
 * não revela nada além de "ok" (nem versão, nem endereço, nem dados de usuário).
 */
@RestController
public class SaudeController {
    public record Saude(String status) {
    }

    @GetMapping("/api/saude")
    public Saude saude() {
        return new Saude("ok");
    }
}
