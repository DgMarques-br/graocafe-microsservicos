package br.com.graocafe.gateway;

import org.springframework.http.ResponseEntity;

/** Resposta 502/503/504 do microsserviço: falha passageira, elegível para retry. Guarda a resposta para repassá-la. */
public class FalhaTransitoriaException extends RuntimeException {

  private final transient ResponseEntity<byte[]> resposta;

  public FalhaTransitoriaException(ResponseEntity<byte[]> resposta) {
    super("HTTP " + resposta.getStatusCode().value());
    this.resposta = resposta;
  }

  public ResponseEntity<byte[]> resposta() {
    return resposta;
  }
}
