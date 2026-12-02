package br.com.graocafe.gateway;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.time.Clock;
import java.time.Duration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;

/** Leitura e emissão do cookie graocafe_session. */
final class SessaoCookie {

  static final String NOME = "graocafe_session";
  /** Atributo da requisição com a Sessao resolvida pelo SessaoFilter. */
  static final String ATRIBUTO = "graocafe.sessao";

  private SessaoCookie() {
  }

  static String token(HttpServletRequest req) {
    if (req.getCookies() != null) {
      for (Cookie c : req.getCookies()) {
        if (NOME.equals(c.getName())) {
          return c.getValue();
        }
      }
    }
    return null;
  }

  /** Grava o cookie da sessão, substituindo um Set-Cookie emitido antes na mesma resposta. */
  static void emitir(Sessao sessao, Clock relogio, HttpServletRequest req, HttpServletResponse res) {
    Duration idade = Duration.between(relogio.instant(), sessao.expiraEm());
    res.setHeader(HttpHeaders.SET_COOKIE, montar(sessao.token(), idade.isNegative() ? Duration.ZERO : idade, req));
  }

  /** HTTPS (direto ou via proxy do Render) -> SameSite=None; Secure. HTTP local -> Lax. */
  static String montar(String valor, Duration idade, HttpServletRequest req) {
    boolean https = req.isSecure();
    return ResponseCookie.from(NOME, valor)
        .httpOnly(true)
        .path("/")
        .maxAge(idade)
        .secure(https)
        .sameSite(https ? "None" : "Lax")
        .build()
        .toString();
  }
}
