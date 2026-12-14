package cl.duoc.mpazpro.backend;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Pruebas del microservicio de usuarios: cada excepción específica debe dar su código HTTP. */
@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_EACH_TEST_METHOD)
class UserApiTests {

    @Autowired
    private MockMvc mockMvc;

    private ResultActions post(String url, String json) throws Exception {
        return mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post(url)
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    @Test
    void loginCorrectoDevuelveUsuarioSinHash() throws Exception {
        post("/api/auth/login", "{\"email\":\"UTP@explorapaz.cl\",\"password\":\"Utp2026x\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rol").value("UTP"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void loginIncorrectoDa401() throws Exception {
        post("/api/auth/login", "{\"email\":\"utp@explorapaz.cl\",\"password\":\"mala1234\"}")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("Correo o contraseña incorrectos"));
        post("/api/auth/login", "{\"email\":\"\",\"password\":\"\"}").andExpect(status().isBadRequest());
    }

    @Test
    void registroCreaCuentaYRechazaDuplicadosYAdministrador() throws Exception {
        String nuevo = "{\"nombre\":\"Sofi\",\"email\":\"sofi@colegio.cl\",\"password\":\"clave1234\",\"rol\":\"ESTUDIANTE\",\"respuestaSeguridad\":\"toby\"}";
        post("/api/auth/register", nuevo).andExpect(status().isOk()).andExpect(jsonPath("$.id").value(5));
        post("/api/auth/register", nuevo).andExpect(status().isConflict());
        post("/api/auth/register", nuevo.replace("ESTUDIANTE", "ADMINISTRADOR").replace("sofi@", "otra@"))
                .andExpect(status().isBadRequest());
        post("/api/auth/register", nuevo.replace("ESTUDIANTE", "PIRATA").replace("sofi@", "otra@"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void recuperarCambiaLaContrasena() throws Exception {
        post("/api/auth/recover", "{\"email\":\"nadie@x.cl\",\"respuestaSeguridad\":\"toby\",\"nuevaPassword\":\"nueva1234\"}")
                .andExpect(status().isNotFound());
        post("/api/auth/recover", "{\"email\":\"doc001@explorapaz.cl\",\"respuestaSeguridad\":\"otra\",\"nuevaPassword\":\"nueva1234\"}")
                .andExpect(status().isUnauthorized());
        post("/api/auth/recover", "{\"email\":\"doc001@explorapaz.cl\",\"respuestaSeguridad\":\" TOBY \",\"nuevaPassword\":\"nueva1234\"}")
                .andExpect(status().isOk());
        post("/api/auth/login", "{\"email\":\"doc001@explorapaz.cl\",\"password\":\"nueva1234\"}").andExpect(status().isOk());
    }

    @Test
    void crudDelAdministrador() throws Exception {
        mockMvc.perform(get("/api/users")).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(4));
        post("/api/users", "{\"nombre\":\"Otro Admin\",\"email\":\"admin2@x.cl\",\"password\":\"clave1234\",\"rol\":\"ADMINISTRADOR\",\"respuestaSeguridad\":\"toby\"}")
                .andExpect(status().isOk());
        mockMvc.perform(put("/api/users/4").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Estudiante Pro\",\"email\":\"est001@explorapaz.cl\",\"password\":\"\",\"rol\":\"DOCENTE\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rol").value("DOCENTE"))
                .andExpect(jsonPath("$.nombre").value("Estudiante Pro"));
        mockMvc.perform(put("/api/users/4").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"X\",\"email\":\"utp@explorapaz.cl\",\"password\":\"\"}"))
                .andExpect(status().isConflict());
        mockMvc.perform(delete("/api/users/4")).andExpect(status().isNoContent());
        mockMvc.perform(delete("/api/users/4")).andExpect(status().isNotFound());
    }
}
