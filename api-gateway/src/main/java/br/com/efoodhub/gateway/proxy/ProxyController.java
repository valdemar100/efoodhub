package br.com.efoodhub.gateway.proxy;

import br.com.efoodhub.gateway.auth.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestTemplate;

@RestController
public class ProxyController {
  private final RestTemplate restTemplate;
  private final ServiceRouter serviceRouter;
  private final AuthService authService;

  public ProxyController(RestTemplate restTemplate, ServiceRouter serviceRouter, AuthService authService) {
    this.restTemplate = restTemplate;
    this.serviceRouter = serviceRouter;
    this.authService = authService;
  }

  @RequestMapping("/api/**")
  public ResponseEntity<byte[]> proxy(
      HttpServletRequest request,
      @RequestBody(required = false) byte[] body,
      @RequestHeader HttpHeaders requestHeaders
  ) {
    if (authService.authenticate(request.getHeader(HttpHeaders.AUTHORIZATION)).isEmpty()) {
      return json(HttpStatus.UNAUTHORIZED, "Faca login para acessar esta interface.");
    }

    String apiPath = request.getRequestURI();
    String target = serviceRouter.target(apiPath);

    if (target == null) {
      return json(HttpStatus.NOT_FOUND, "Rota da API nao encontrada.");
    }

    String query = request.getQueryString() == null ? "" : "?" + request.getQueryString();
    URI uri = URI.create(target + apiPath.substring("/api".length()) + query);
    HttpHeaders upstreamHeaders = new HttpHeaders();
    upstreamHeaders.setAccept(requestHeaders.getAccept().isEmpty()
        ? java.util.List.of(MediaType.APPLICATION_JSON)
        : requestHeaders.getAccept());

    if (requestHeaders.getContentType() != null) {
      upstreamHeaders.setContentType(requestHeaders.getContentType());
    }

    try {
      ResponseEntity<byte[]> upstream = restTemplate.exchange(
          uri,
          HttpMethod.valueOf(request.getMethod()),
          new HttpEntity<>(body, upstreamHeaders),
          byte[].class
      );

      return ResponseEntity.status(upstream.getStatusCode())
          .contentType(upstream.getHeaders().getContentType() == null
              ? MediaType.APPLICATION_JSON
              : upstream.getHeaders().getContentType())
          .body(upstream.getBody());
    } catch (HttpStatusCodeException error) {
      return ResponseEntity.status(error.getStatusCode())
          .contentType(error.getResponseHeaders() != null && error.getResponseHeaders().getContentType() != null
              ? error.getResponseHeaders().getContentType()
              : MediaType.APPLICATION_JSON)
          .body(error.getResponseBodyAsByteArray());
    }
  }

  private ResponseEntity<byte[]> json(HttpStatus status, String message) {
    String payload = "{\"erro\":\"" + message + "\"}";
    return ResponseEntity.status(status)
        .contentType(MediaType.APPLICATION_JSON)
        .body(payload.getBytes(StandardCharsets.UTF_8));
  }
}
