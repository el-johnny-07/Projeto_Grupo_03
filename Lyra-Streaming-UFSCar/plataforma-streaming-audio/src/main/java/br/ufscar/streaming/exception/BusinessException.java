package br.ufscar.streaming.exception;

/**
 * Violação de regra de negócio. A mensagem é uma <b>chave de internacionalização</b>
 * (ex.: {@code erro.email.duplicado}) resolvida pela view via {@code #{...}}.
 */
public class BusinessException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public BusinessException(String messageKey) {
        super(messageKey);
    }

    public BusinessException(String messageKey, Throwable cause) {
        super(messageKey, cause);
    }
}
