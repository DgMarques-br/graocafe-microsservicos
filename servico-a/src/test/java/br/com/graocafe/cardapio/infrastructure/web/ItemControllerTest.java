package br.com.graocafe.cardapio.infrastructure.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.graocafe.cardapio.application.ItemService;
import br.com.graocafe.cardapio.domain.Item;
import br.com.graocafe.cardapio.domain.ItemRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(ItemController.class)
@Import(ItemService.class)
class ItemControllerTest {

  private static final String ESPRESSO = """
      {"nome":"Espresso","categoria":"BEBIDA","preco":7.50,"disponivel":true}""";

  @Autowired
  MockMvc mvc;

  @MockitoBean
  ItemRepository repositorio;

  @Test
  void criaItemValido() throws Exception {
    when(repositorio.save(any())).thenAnswer(inv -> ((Item) inv.getArgument(0)).withId("1"));

    mvc.perform(post("/itens").contentType(MediaType.APPLICATION_JSON).content(ESPRESSO))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.id").value("1"))
        .andExpect(jsonPath("$.nome").value("Espresso"));
  }

  @Test
  void rejeitaItemInvalido() throws Exception {
    mvc.perform(post("/itens").contentType(MediaType.APPLICATION_JSON).content("""
            {"nome":"","categoria":"BEBIDA","preco":0,"disponivel":true}"""))
        .andExpect(status().isBadRequest());

    verify(repositorio, never()).save(any());
  }

  @Test
  void itemInexistenteRetorna404() throws Exception {
    when(repositorio.findById("x")).thenReturn(Optional.empty());

    mvc.perform(get("/itens/x")).andExpect(status().isNotFound());
  }

  @Test
  void mongoForaRetorna503SemConfirmarEscrita() throws Exception {
    when(repositorio.save(any())).thenThrow(new DataAccessResourceFailureException("Timed out"));

    mvc.perform(post("/itens").contentType(MediaType.APPLICATION_JSON).content(ESPRESSO))
        .andExpect(status().isServiceUnavailable())
        .andExpect(jsonPath("$.title").value("Banco de dados indisponível"));
  }

  @Test
  void removeItem() throws Exception {
    when(repositorio.existsById("1")).thenReturn(true);

    mvc.perform(delete("/itens/1")).andExpect(status().isNoContent());

    verify(repositorio).deleteById("1");
  }

  @Test
  void removerItemInexistenteRetorna404() throws Exception {
    when(repositorio.existsById("x")).thenReturn(false);

    mvc.perform(delete("/itens/x")).andExpect(status().isNotFound());

    verify(repositorio, never()).deleteById(any());
  }
}
