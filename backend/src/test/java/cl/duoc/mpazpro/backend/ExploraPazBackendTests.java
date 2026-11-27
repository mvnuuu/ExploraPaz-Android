package cl.duoc.mpazpro.backend;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Pruebas de endpoints con MockMvc sobre H2 en memoria (src/test/resources/application.properties).
 * DirtiesContext reinicia la base antes de cada prueba para que no dependan entre sí.
 */
@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_EACH_TEST_METHOD)
class ExploraPazBackendTests {

    @Autowired
    private MockMvc mockMvc;

    private static final String NEW_UNIT = """
            {"id":0,"subject":"MATEMATICA","title":"Restamos hasta 10","objectiveCode":"DEMO-MAT-02",
             "objective":"Restar números hasta 10","explanation":"Quitar es restar","example":"5 - 2 = 3",
             "question":"¿Cuánto es 7 - 3?","choices":["2","3","4","5"],"correctChoice":2,"status":"BORRADOR"}
            """;

    @Test
    void shouldReturnSeededUnits() throws Exception {
        mockMvc.perform(get("/api/units"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(4));
    }

    @Test
    void shouldCreateUpdatePatchAndDeleteUnit() throws Exception {
        // POST: el servidor asigna el siguiente id (5)
        mockMvc.perform(post("/api/units").contentType(MediaType.APPLICATION_JSON).content(NEW_UNIT))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(5));
        // PUT: editar título
        mockMvc.perform(put("/api/units/5").contentType(MediaType.APPLICATION_JSON)
                        .content(NEW_UNIT.replace("Restamos hasta 10", "Restamos con dibujos")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Restamos con dibujos"));
        // PATCH: cambiar estado
        mockMvc.perform(patch("/api/units/5/status").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"AUTORIZADO\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("AUTORIZADO"));
        // DELETE y comprobación con GET
        mockMvc.perform(delete("/api/units/5")).andExpect(status().isNoContent());
        mockMvc.perform(get("/api/units/5")).andExpect(status().isNotFound());
    }

    @Test
    void shouldRejectInvalidUnit() throws Exception {
        mockMvc.perform(post("/api/units").contentType(MediaType.APPLICATION_JSON)
                        .content(NEW_UNIT.replace("Restamos hasta 10", "")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldValidateAttemptsOnServer() throws Exception {
        // Unidad 2 (8 + 6): la alternativa correcta es la 2 ("14"). Se asigna con 1 intento.
        mockMvc.perform(put("/api/assignments/2").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"maxAttempts\":1,\"assigned\":true,\"startDate\":\"\",\"endDate\":\"\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/progress/2/read")).andExpect(status().isOk());
        // Aunque el cliente diga correct=false, el servidor calcula que la alternativa 2 es correcta.
        mockMvc.perform(post("/api/progress/2/attempt").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"choice\":2,\"correct\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.attempts").value(1))
                .andExpect(jsonPath("$.correctCount").value(1));
        // Segundo intento: supera el máximo asignado -> 409
        mockMvc.perform(post("/api/progress/2/attempt").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"choice\":0,\"correct\":true}"))
                .andExpect(status().isConflict());
    }

    @Test
    void shouldRejectAttemptWithoutAssignmentOrInvalidChoice() throws Exception {
        mockMvc.perform(post("/api/progress/3/attempt").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"choice\":1}"))
                .andExpect(status().isNotFound());
        mockMvc.perform(post("/api/progress/3/attempt").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"choice\":7}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldSaveAndListTeacherNotes() throws Exception {
        mockMvc.perform(put("/api/notes/1").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"note\":\"Lee con fluidez, reforzar comprensión\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/notes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].note").value("Lee con fluidez, reforzar comprensión"));
    }
}
