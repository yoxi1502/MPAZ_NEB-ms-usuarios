package com.mpazneb.usuarios;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Flujo real con H2 en memoria y BCrypt: registro pendiente → el administrador activa
 * la cuenta → login → olvida la clave → la restablece con el código → login con la nueva.
 */
@SpringBootTest
@AutoConfigureMockMvc
class CuentaPropiaIntegracionTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void registroActivacionYRecuperacionDeClave() throws Exception {
        String creada = mockMvc.perform(post("/api/auth/registro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"alias\":\"Asistente Nueva\",\"correo\":\"nueva@mpaz.cl\",\"clave\":\"Nueva123\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.activa").value(false))
                .andReturn().getResponse().getContentAsString();
        Integer id = JsonPath.read(creada, "$.id");

        // Pendiente: aún no puede entrar
        login("nueva@mpaz.cl", "Nueva123").andExpect(status().isForbidden());

        // El administrador la activa
        mockMvc.perform(put("/api/usuarios/" + id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"alias\":\"Asistente Nueva\",\"perfil\":\"ASISTENTE\",\"activa\":true}"))
                .andExpect(status().isOk());
        login("nueva@mpaz.cl", "Nueva123").andExpect(status().isOk());

        // Recuperación de contraseña
        String recuperacion = mockMvc.perform(post("/api/auth/recuperar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"nueva@mpaz.cl\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String codigo = JsonPath.read(recuperacion, "$.codigoDemo");

        mockMvc.perform(post("/api/auth/restablecer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"nueva@mpaz.cl\",\"codigo\":\"" + codigo + "\",\"claveNueva\":\"Cambiada9\"}"))
                .andExpect(status().isOk());

        login("nueva@mpaz.cl", "Nueva123").andExpect(status().isUnauthorized());
        login("nueva@mpaz.cl", "Cambiada9").andExpect(status().isOk());

        // El código ya se usó: no sirve una segunda vez
        mockMvc.perform(post("/api/auth/restablecer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"nueva@mpaz.cl\",\"codigo\":\"" + codigo + "\",\"claveNueva\":\"Otra12345\"}"))
                .andExpect(status().isConflict());
    }

    private org.springframework.test.web.servlet.ResultActions login(String correo, String clave) throws Exception {
        return mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"correo\":\"" + correo + "\",\"clave\":\"" + clave + "\"}"));
    }
}
