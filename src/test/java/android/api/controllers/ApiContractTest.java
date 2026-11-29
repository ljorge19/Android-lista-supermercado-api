package android.api.controllers;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Optional;

import android.api.config.WebConfig;
import android.api.model.Lista;
import android.api.model.Produto;
import android.api.model.User;
import android.api.persistence.ListaRepository;
import android.api.persistence.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest({HealthController.class, ListaController.class, UserController.class})
@Import(WebConfig.class)
class ApiContractTest {
    @Autowired MockMvc mvc;
    @MockitoBean ListaRepository listas;
    @MockitoBean UserRepository users;

    @Test
    void healthWithAndWithoutTrailingSlash() throws Exception {
        for (String path : List.of("/health", "/health/")) {
            mvc.perform(get(path)).andExpect(status().isOk())
                    .andExpect(content().json("{\"status\":\"Ok\"}"));
        }
    }

    @Test
    void listaJsonAndIdRouteRemainCompatible() throws Exception {
        Lista item = new Lista("abc", "compras", List.of(new Produto("arroz", "2")), "nota");
        when(listas.findAll()).thenReturn(List.of(item));
        when(listas.findById("abc")).thenReturn(Optional.of(item));
        for (String path : List.of("/lista", "/lista/")) {
            mvc.perform(get(path)).andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].id").value("abc"))
                    .andExpect(jsonPath("$[0].nome").value("compras"))
                    .andExpect(jsonPath("$[0].produtos[0].nome").value("arroz"))
                    .andExpect(jsonPath("$[0].produtos[0].qtde").value("2"))
                    .andExpect(jsonPath("$[0].comentario").value("nota"));
        }
        mvc.perform(get("/lista/abc/")).andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("abc"));
    }

    @Test
    void listaPostPutAndDeleteContracts() throws Exception {
        String json = "{\"id\":\"abc\",\"nome\":\"compras\",\"produtos\":[],\"comentario\":\"nota\"}";
        for (String path : List.of("/lista", "/lista/")) {
            mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(json))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.nome").value("compras"));
        }
        mvc.perform(put("/lista").contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value("abc"));
        mvc.perform(delete("/lista").contentType(MediaType.APPLICATION_JSON).content("{\"nome\":\"sem id\"}"))
                .andExpect(status().isNotFound());
        mvc.perform(delete("/lista").contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value("abc"));
        verify(listas).delete(any(Lista.class));
    }

    @Test
    void userQueriesAndDuplicateResponseRemainCompatible() throws Exception {
        User user = new User("login", "Nome", "fake-test-value");
        user.setId("user-id");
        when(users.findAll()).thenReturn(List.of(user));
        when(users.findByLogin("login")).thenReturn(user);
        mvc.perform(get("/user/")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("user-id"))
                .andExpect(jsonPath("$[0].login").value("login"))
                .andExpect(jsonPath("$[0].name").value("Nome"))
                .andExpect(jsonPath("$[0].password").value("fake-test-value"));
        mvc.perform(get("/user/login/")).andExpect(status().isOk())
                .andExpect(jsonPath("$.login").value("login"));
        mvc.perform(post("/user").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"login\":\"login\",\"name\":\"Nome\"}"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.password").value("******"));
    }

    @Test
    void userCreateUpdateAndDelete() throws Exception {
        String json = "{\"id\":\"id1\",\"login\":\"novo\",\"name\":\"Nome\",\"password\":\"fake-test-value\"}";
        mvc.perform(post("/user").contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isOk()).andExpect(jsonPath("$.login").value("novo"));
        mvc.perform(put("/user/").contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value("id1"));
        mvc.perform(delete("/user").contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value("id1"));
    }
}
