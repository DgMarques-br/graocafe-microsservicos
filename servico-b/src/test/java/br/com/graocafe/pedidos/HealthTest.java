package br.com.graocafe.pedidos;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import br.com.graocafe.pedidos.infrastructure.persistence.PedidoMongoRepository;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

// Sem Mongo: autoconfiguração desligada e repositório mockado, então não exige MONGODB_URI.
@SpringBootTest(properties = "spring.autoconfigure.exclude="
    + "org.springframework.boot.autoconfigure.mongo.MongoAutoConfiguration,"
    + "org.springframework.boot.autoconfigure.data.mongo.MongoDataAutoConfiguration,"
    + "org.springframework.boot.autoconfigure.data.mongo.MongoRepositoriesAutoConfiguration")
@AutoConfigureMockMvc
class HealthTest {

  @Autowired
  MockMvc mvc;

  @MockitoBean
  PedidoMongoRepository repositorio;

  @Test
  void healthUp() throws Exception {
    mvc.perform(get("/actuator/health"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("UP"));
  }
}
