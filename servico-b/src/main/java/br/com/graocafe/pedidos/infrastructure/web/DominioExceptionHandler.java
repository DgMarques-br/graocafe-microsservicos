package br.com.graocafe.pedidos.infrastructure.web;

import br.com.graocafe.pedidos.domain.CardapioIndisponivelException;
import br.com.graocafe.pedidos.domain.ItemIndisponivelException;
import br.com.graocafe.pedidos.domain.ItemInexistenteException;
import br.com.graocafe.pedidos.domain.PedidoNaoEncontradoException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class DominioExceptionHandler {

  @ExceptionHandler(PedidoNaoEncontradoException.class)
  public ProblemDetail naoEncontrado(PedidoNaoEncontradoException e) {
    return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
  }

  @ExceptionHandler({ItemInexistenteException.class, ItemIndisponivelException.class})
  public ProblemDetail itemInvalido(RuntimeException e) {
    return ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_ENTITY, e.getMessage());
  }

  /** Fallback seguro: 503 controlado, nunca dados inventados. */
  @ExceptionHandler(CardapioIndisponivelException.class)
  public ProblemDetail cardapioIndisponivel(CardapioIndisponivelException e) {
    return ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE, e.getMessage());
  }
}
