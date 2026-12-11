package com.mpazneb.usuarios.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.mpazneb.usuarios.dto.MensajeResponse;
import com.mpazneb.usuarios.dto.RecuperacionResponse;
import com.mpazneb.usuarios.dto.UsuarioResponse;
import com.mpazneb.usuarios.exception.ReglaNegocioException;
import com.mpazneb.usuarios.model.PerfilUsuario;
import com.mpazneb.usuarios.service.UsuarioService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** Prueba los endpoints de registro, recuperación de contraseña y "Mi perfil". */
@WebMvcTest({AuthController.class, UsuarioController.class})
class CuentaPropiaControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UsuarioService service;

    @Test
    void registroValidoResponde201ConLaCuentaPendiente() throws Exception {
        when(service.registrar(any())).thenReturn(
                new UsuarioResponse(7L, "Ana", "ana@mpaz.cl", PerfilUsuario.ASISTENTE, false, null));

        mockMvc.perform(post("/api/auth/registro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"alias\":\"Ana\",\"correo\":\"ana@mpaz.cl\",\"clave\":\"Clave123\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/usuarios/7"))
                .andExpect(jsonPath("$.activa").value(false))
                .andExpect(jsonPath("$.claveHash").doesNotExist());
    }

    @Test
    void registroConClaveCortaResponde400ConElErrorDelCampo() throws Exception {
        mockMvc.perform(post("/api/auth/registro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"alias\":\"Ana\",\"correo\":\"ana@mpaz.cl\",\"clave\":\"123\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.clave").value("La contraseña debe tener entre 6 y 60 caracteres."));
        verify(service, never()).registrar(any());
    }

    @Test
    void registroConCorreoRepetidoResponde409() throws Exception {
        when(service.registrar(any())).thenThrow(new ReglaNegocioException("Ya existe una cuenta con ese correo."));

        mockMvc.perform(post("/api/auth/registro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"alias\":\"Ana\",\"correo\":\"asistente@mpaz.cl\",\"clave\":\"Clave123\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("Ya existe una cuenta con ese correo."));
    }

    @Test
    void recuperarResponde200ConElCodigoDeLaDemostracion() throws Exception {
        when(service.solicitarRecuperacion(any())).thenReturn(new RecuperacionResponse("Listo", "123456"));

        mockMvc.perform(post("/api/auth/recuperar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"asistente@mpaz.cl\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.codigoDemo").value("123456"));
    }

    @Test
    void restablecerConUnCodigoMalEscritoResponde400() throws Exception {
        mockMvc.perform(post("/api/auth/restablecer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"asistente@mpaz.cl\",\"codigo\":\"12ab\",\"claveNueva\":\"Nueva123\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.codigo").value("El código tiene 6 dígitos."));
        verify(service, never()).restablecerClave(any());
    }

    @Test
    void restablecerCorrectoResponde200ConMensaje() throws Exception {
        when(service.restablecerClave(any())).thenReturn(new MensajeResponse("Tu contraseña se cambió."));

        mockMvc.perform(post("/api/auth/restablecer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"asistente@mpaz.cl\",\"codigo\":\"123456\",\"claveNueva\":\"Nueva123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mensaje").value("Tu contraseña se cambió."));
    }

    @Test
    void actualizarPerfilResponde200ConElNombreNuevo() throws Exception {
        when(service.actualizarPerfil(eq(1L), any())).thenReturn(
                new UsuarioResponse(1L, "Asistente Z", "asistente@mpaz.cl", PerfilUsuario.ASISTENTE, true, null));

        mockMvc.perform(put("/api/usuarios/1/perfil")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"alias\":\"Asistente Z\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.alias").value("Asistente Z"));
    }

    @Test
    void actualizarPerfilConClaveActualIncorrectaResponde409() throws Exception {
        when(service.actualizarPerfil(eq(1L), any()))
                .thenThrow(new ReglaNegocioException("La contraseña actual no es correcta."));

        mockMvc.perform(put("/api/usuarios/1/perfil")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"alias\":\"Asistente\",\"claveActual\":\"mala123\",\"claveNueva\":\"Nueva123\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("La contraseña actual no es correcta."));
    }
}
