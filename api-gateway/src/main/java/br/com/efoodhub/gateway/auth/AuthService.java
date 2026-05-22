package br.com.efoodhub.gateway.auth;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;

@Service
public class AuthService {
  private static final long SESSION_DURATION_SECONDS = 8 * 60 * 60;

  private final Map<String, Credential> credentials = Map.of(
      "cliente", new Credential("cliente", "cliente123", new AuthUser("cliente", "Cliente", "cliente")),
      "atendente", new Credential("atendente", "atendente123", new AuthUser("atendente", "Atendente", "atendente")),
      "produtor", new Credential("produtor", "produtor123", new AuthUser("produtor", "Produtor", "produtor")),
      "gerente", new Credential("gerente", "gerente123", new AuthUser("gerente", "Gerente", "gerente")),
      "entregador", new Credential("entregador", "entregador123", new AuthUser("entregador", "Entregador", "entregador"))
  );
  private final Map<String, Session> sessions = new ConcurrentHashMap<>();

  public Optional<LoginResult> login(String usuario, String senha) {
    Credential credential = credentials.get(normalize(usuario));

    if (credential == null || !credential.senha().equals(senha)) {
      return Optional.empty();
    }

    String token = UUID.randomUUID().toString();
    sessions.put(token, new Session(credential.user(), Instant.now().plusSeconds(SESSION_DURATION_SECONDS)));
    return Optional.of(new LoginResult(token, credential.user()));
  }

  public Optional<AuthUser> authenticate(String authorization) {
    if (authorization == null || !authorization.startsWith("Bearer ")) {
      return Optional.empty();
    }

    String token = authorization.substring("Bearer ".length()).trim();
    Session session = sessions.get(token);

    if (session == null || session.expiresAt().isBefore(Instant.now())) {
      sessions.remove(token);
      return Optional.empty();
    }

    return Optional.of(session.user());
  }

  private String normalize(String usuario) {
    return usuario == null ? "" : usuario.trim().toLowerCase();
  }

  private record Credential(String usuario, String senha, AuthUser user) {
  }

  private record Session(AuthUser user, Instant expiresAt) {
  }

  public record LoginResult(String sessao, AuthUser usuario) {
  }
}
