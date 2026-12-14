package ar.edu.austral.grupo10.permission.user;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(UserController.class)
class UserControllerTest {

    @Autowired private MockMvc mvc;
    @MockitoBean private Auth0UserClient users;
    @MockitoBean private UserDirectory directory;

    @Test
    void devuelveLosUsuariosEncontrados() throws Exception {
        when(users.search("rol"))
                .thenReturn(List.of(new UserResponse("auth0|1", "Rol", "con-rol@snippet.test")));

        mvc.perform(get("/users").param("search", "rol"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("auth0|1"))
                .andExpect(jsonPath("$[0].email").value("con-rol@snippet.test"));
    }

    @Test
    void devuelveLosUsuariosPorId() throws Exception {
        when(directory.find(List.of("auth0|1", "auth0|2")))
                .thenReturn(List.of(new UserResponse("auth0|1", "Rol", "con-rol@snippet.test")));

        mvc.perform(get("/users").param("ids", "auth0|1,auth0|2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name").value("Rol"));
    }

    @Test
    void siAuth0NoEstaDisponibleResponde503() throws Exception {
        when(users.search("rol"))
                .thenThrow(
                        new ServiceUnavailableException(
                                "La búsqueda de usuarios no está disponible",
                                new IllegalStateException()));

        mvc.perform(get("/users").param("search", "rol"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(
                        jsonPath("$.message").value("La búsqueda de usuarios no está disponible"));
    }

    @Test
    void unErrorNuestroNoMuestraDetalles() throws Exception {
        when(users.search("rol")).thenThrow(new IllegalArgumentException("detalle interno"));

        mvc.perform(get("/users").param("search", "rol"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message").value("Error interno"));
    }
}
