package br.com.efoodhub.pedidos.support;

import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ApiErrorHandler {
  @ExceptionHandler(ApiException.class)
  ResponseEntity<Map<String, Object>> apiError(ApiException error) {
    Map<String, Object> body = new LinkedHashMap<>();
    body.put("erro", error.getMessage());

    if (error.detalhes() != null) {
      body.put("detalhes", error.detalhes());
    }

    return ResponseEntity.status(error.status()).body(body);
  }

  @ExceptionHandler(Exception.class)
  ResponseEntity<Map<String, Object>> unexpectedError(Exception error) {
    error.printStackTrace();
    return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
        .body(Map.of("erro", "Erro interno no servico de pedidos."));
  }
}
