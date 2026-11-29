package br.com.graocafe.gateway;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** /api/itens/** -> servico-a /itens/**; /api/pedidos/** -> servico-b /pedidos/**. */
@RestController
public class ProxyController {

  private final GatewayProxy proxy;

  public ProxyController(GatewayProxy proxy) {
    this.proxy = proxy;
  }

  @RequestMapping("/api/{recurso}/**")
  public ResponseEntity<?> encaminhar(@PathVariable String recurso, HttpServletRequest requisicao,
      @RequestBody(required = false) byte[] corpo) {
    String caminho = requisicao.getRequestURI().substring("/api".length());
    return proxy.encaminhar(recurso, HttpMethod.valueOf(requisicao.getMethod()), caminho,
        requisicao.getQueryString(), requisicao.getContentType(), corpo);
  }
}
