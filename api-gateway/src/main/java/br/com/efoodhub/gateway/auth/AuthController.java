package br.com.efoodhub.gateway.auth;

import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AuthController {
  private final AuthService authService;

  public AuthController(AuthService authService) {
    this.authService = authService;
  }

  @PostMapping("/auth/login")
  public ResponseEntity<?> login(@RequestBody(required = false) LoginRequest request) {
    LoginRequest credentials = request == null ? new LoginRequest("", "") : request;

    return authService.login(credentials.usuario(), credentials.senha())
        .<ResponseEntity<?>>map(ResponseEntity::ok)
        .orElseGet(() -> ResponseEntity.status(HttpStatus.UNAUTHORIZED)
            .body(Map.of("erro", "Usuario ou senha incorretos.")));
  }

  public record LoginRequest(String usuario, String senha) {
  }
}
