package br.com.efoodhub.estoque.support;

import org.springframework.http.HttpStatus;

public class ApiException extends RuntimeException {
  private final HttpStatus status;
  private final Object detalhes;

  public ApiException(HttpStatus status, String message) {
    this(status, message, null);
  }

  public ApiException(HttpStatus status, String message, Object detalhes) {
    super(message);
    this.status = status;
    this.detalhes = detalhes;
  }

  public HttpStatus status() {
    return status;
  }

  public Object detalhes() {
    return detalhes;
  }
}
