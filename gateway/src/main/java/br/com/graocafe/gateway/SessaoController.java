package br.com.graocafe.gateway;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Sessão do balcão via cookie HttpOnly. O SessaoFilter garante uma sessão (visitante) em toda
 * requisição; login e logout descartam o token atual e emitem outro (rotação).
 */
@RestController
@RequestMapping("/api/sessao")
public class SessaoController {

  private final SessaoStore store;
  private final SessaoProperties props;
  private final Clock relogio;

  public SessaoController(SessaoStore store, SessaoProperties props, Clock relogio) {
    this.store = store;
    this.props = props;
    this.relogio = relogio;
  }

  record Login(String nome, String pin) {
  }

  record SessaoResposta(Sessao.Tipo tipo, boolean autenticado, String nome, Instant expiraEm) {
    static SessaoResposta de(Sessao s) {
      return new SessaoResposta(s.tipo(), s.autenticada(), s.nome(), s.expiraEm());
    }
  }

  @GetMapping
  SessaoResposta atual(@RequestAttribute(SessaoCookie.ATRIBUTO) Sessao sessao) {
    return SessaoResposta.de(sessao);
  }

  @PostMapping("/login")
  ResponseEntity<?> login(@RequestBody(required = false) Login corpo,
      @RequestAttribute(SessaoCookie.ATRIBUTO) Sessao atual, HttpServletRequest req, HttpServletResponse res) {
    String nome = corpo == null || corpo.nome() == null ? "" : corpo.nome().trim();
    if (nome.isEmpty() || nome.length() > 60) {
      return ResponseEntity.badRequest().body(Map.of("erro", "Informe um nome de 1 a 60 caracteres."));
    }
    if (corpo.pin() == null || !pinConfere(corpo.pin())) {
      // A sessão de visitante continua a mesma: nada é rotacionado em tentativa falha.
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("erro", "PIN do balcão inválido."));
    }
    store.remover(atual.token());
    Sessao nova = store.criarAtendente(nome);
    SessaoCookie.emitir(nova, relogio, req, res);
    return ResponseEntity.ok(SessaoResposta.de(nova));
  }

  @PostMapping("/logout")
  SessaoResposta logout(@RequestAttribute(SessaoCookie.ATRIBUTO) Sessao atual,
      HttpServletRequest req, HttpServletResponse res) {
    store.remover(atual.token());
    Sessao visitante = store.criarVisitante();
    SessaoCookie.emitir(visitante, relogio, req, res);
    return SessaoResposta.de(visitante);
  }

  /** Comparação em tempo constante, para o tempo de resposta não revelar o PIN. */
  private boolean pinConfere(String pin) {
    return MessageDigest.isEqual(pin.getBytes(StandardCharsets.UTF_8),
        props.senha().getBytes(StandardCharsets.UTF_8));
  }
}
