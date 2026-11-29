package br.com.graocafe.gateway;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Sessão simples (identificação do atendente) via cookie HttpOnly. */
@RestController
@RequestMapping("/api/sessao")
public class SessaoController {

  static final String COOKIE = "graocafe_session";

  // shortcut: sessões em memória, somem ao reiniciar o gateway; usar Redis/Spring Session se virar auth real.
  private final Map<String, String> sessoes = new ConcurrentHashMap<>();

  record NovaSessao(String nome) {}

  @PostMapping
  ResponseEntity<?> iniciar(@RequestBody NovaSessao corpo, HttpServletRequest req) {
    String nome = corpo == null || corpo.nome() == null ? "" : corpo.nome().trim();
    if (nome.isEmpty() || nome.length() > 60) {
      return ResponseEntity.badRequest().body(Map.of("erro", "Informe um nome de 1 a 60 caracteres."));
    }
    String token = UUID.randomUUID().toString();
    sessoes.put(token, nome);
    return ResponseEntity.status(HttpStatus.CREATED)
        .header(HttpHeaders.SET_COOKIE, cookie(token, Duration.ofHours(8), req).toString())
        .body(Map.of("nome", nome));
  }

  @GetMapping
  ResponseEntity<?> atual(HttpServletRequest req) {
    String token = token(req);
    String nome = token == null ? null : sessoes.get(token);
    if (nome == null) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("erro", "Sem sessão ativa."));
    }
    return ResponseEntity.ok(Map.of("nome", nome));
  }

  @DeleteMapping
  ResponseEntity<Void> encerrar(HttpServletRequest req) {
    String token = token(req);
    if (token != null) {
      sessoes.remove(token);
    }
    return ResponseEntity.noContent()
        .header(HttpHeaders.SET_COOKIE, cookie("", Duration.ZERO, req).toString())
        .build();
  }

  private static String token(HttpServletRequest req) {
    if (req.getCookies() != null) {
      for (Cookie c : req.getCookies()) {
        if (COOKIE.equals(c.getName())) {
          return c.getValue();
        }
      }
    }
    return null;
  }

  /** HTTPS (direto ou via proxy do Render) -> SameSite=None; Secure. HTTP local -> Lax. */
  private static ResponseCookie cookie(String valor, Duration idade, HttpServletRequest req) {
    boolean https = req.isSecure();
    return ResponseCookie.from(COOKIE, valor)
        .httpOnly(true)
        .path("/")
        .maxAge(idade)
        .secure(https)
        .sameSite(https ? "None" : "Lax")
        .build();
  }
}
