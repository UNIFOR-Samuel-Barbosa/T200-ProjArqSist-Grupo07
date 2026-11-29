package br.edu.unifor.missaomarte.servidor;

import org.junit.jupiter.api.Test;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class SaudeApiTest extends ApiTeste {
    @Test
    void saudeEPublicaERespondeOk() throws Exception {
        mvc.perform(get("/api/saude"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ok"));
    }

    @Test
    void saudeNaoRevelaNadaAlemDeOk() throws Exception {
        mvc.perform(get("/api/saude"))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(content().string("{\"status\":\"ok\"}"));
    }

    @Test
    void saudeAceitaSoGet() throws Exception {
        mvc.perform(post("/api/saude")).andExpect(status().is4xxClientError());
    }

    @Test
    void liberarASaudeNaoAbriuMaisNenhumaRota() throws Exception {
        mvc.perform(get("/api/ranking")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/saude/outra")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/saudee")).andExpect(status().isUnauthorized());
    }
}
