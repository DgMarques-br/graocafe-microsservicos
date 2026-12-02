package br.com.graocafe.gateway;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Set;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * /api/itens/** -> servico-a /itens/**; /api/pedidos/** -> servico-b /pedidos/**.
 * Leitura é livre; escrita (POST/PUT/DELETE) exige sessão de atendente.
 */
@RestController
public class ProxyController {

  private static final Set<HttpMethod> ESCRITA =
      Set.of(HttpMethod.POST, HttpMethod.PUT, HttpMethod.PATCH, HttpMethod.DELETE);

  private final GatewayProxy proxy;

  public ProxyController(GatewayProxy proxy) {
    this.proxy = proxy;
  }

  @RequestMapping("/api/{recurso}/**")
  public ResponseEntity<?> encaminhar(@PathVariable String recurso, HttpServletRequest requisicao,
      @RequestAttribute(SessaoCookie.ATRIBUTO) Sessao sessao,
      @RequestBody(required = false) byte[] corpo) {
    HttpMethod metodo = HttpMethod.valueOf(requisicao.getMethod());
    if (ESCRITA.contains(metodo) && !sessao.autenticada()) {
      ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED,
          "Faça login como atendente para alterar cardápio ou pedidos.");
      problema.setTitle("Login necessário");
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(problema);
    }
    String caminho = requisicao.getRequestURI().substring("/api".length());
    return proxy.encaminhar(recurso, metodo, caminho,
        requisicao.getQueryString(), requisicao.getContentType(), corpo);
  }
}
