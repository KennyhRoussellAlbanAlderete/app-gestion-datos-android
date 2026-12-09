package pe.kennyh.registro;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class SyncIntegrationTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    ObjectMapper mapper;

    private String token(String usuario) throws Exception {
        String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + usuario + "\",\"password\":\"Promotor123!\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return "Bearer " + mapper.readTree(body).get("token").asText();
    }

    private static String registro(String id, String dni, long actualizadoEn) {
        return """
                {"id":"%s","nombres":"María","apellidos":"Torres Vega","documento":"%s","telefono":"987654321",
                 "email":"maria@example.com","distrito":"Ventanilla","observaciones":"Interesada en POS",
                 "creadoEn":1765300000000,"actualizadoEn":%d}""".formatted(id, dni, actualizadoEn);
    }

    private ResultActions sync(String token, String... registros) throws Exception {
        return mvc.perform(post("/api/registros/sync").header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"registros\":[" + String.join(",", registros) + "]}"));
    }

    @Test
    void loginInvalido() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"promotor1\",\"password\":\"x\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensaje").value("Usuario o contraseña incorrectos"));
    }

    @Test
    void sinTokenNoHayAcceso() throws Exception {
        mvc.perform(get("/api/registros/cambios")).andExpect(status().isUnauthorized());
    }

    @Test
    void subidaIdempotenteYResolucionDeConflictos() throws Exception {
        String t = token("promotor1");
        String id = UUID.randomUUID().toString();

        sync(t, registro(id, "45678912", 2000)).andExpect(status().isOk())
                .andExpect(jsonPath("$.resultados[0].resultado").value("ACEPTADO"));

        // Reintento del mismo lote (p. ej. se cortó la red antes de recibir la respuesta).
        sync(t, registro(id, "45678912", 2000))
                .andExpect(jsonPath("$.resultados[0].resultado").value("ACEPTADO"));

        // Una edición más antigua no pisa la del servidor: se devuelve la versión vigente.
        sync(t, registro(id, "11111111", 1000))
                .andExpect(jsonPath("$.resultados[0].resultado").value("CONFLICTO"))
                .andExpect(jsonPath("$.resultados[0].versionServidor.documento").value("45678912"));

        // Una edición más reciente sí se acepta.
        sync(t, registro(id, "22222222", 3000))
                .andExpect(jsonPath("$.resultados[0].resultado").value("ACEPTADO"));
    }

    @Test
    void unUsuarioNoPuedeModificarRegistrosDeOtro() throws Exception {
        String id = UUID.randomUUID().toString();
        sync(token("promotor1"), registro(id, "45678912", 2000));

        sync(token("promotor2"), registro(id, "99999999", 9000))
                .andExpect(jsonPath("$.resultados[0].resultado").value("RECHAZADO"))
                .andExpect(jsonPath("$.resultados[0].versionServidor").doesNotExist());

        mvc.perform(get("/api/registros/cambios").param("desde", "0").header("Authorization", token("promotor2")))
                .andExpect(jsonPath("$.registros[*].id", not(hasItem(id))));
    }

    @Test
    void descargaIncremental() throws Exception {
        String t = token("promotor1");
        String id = UUID.randomUUID().toString();
        sync(t, registro(id, "45678912", 2000));

        String body = mvc.perform(get("/api/registros/cambios").param("desde", "0").header("Authorization", t))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.registros[*].id", hasItem(id)))
                .andExpect(jsonPath("$.hayMas").value(false))
                .andReturn().getResponse().getContentAsString();
        long marca = mapper.readTree(body).get("servidorEn").asLong();

        mvc.perform(get("/api/registros/cambios").param("desde", String.valueOf(marca)).header("Authorization", t))
                .andExpect(jsonPath("$.registros", hasSize(0)));
    }

    @Test
    void validaLosDatos() throws Exception {
        sync(token("promotor1"), registro("no-es-uuid", "123", 2000))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detalles", hasSize(2)));
    }
}
