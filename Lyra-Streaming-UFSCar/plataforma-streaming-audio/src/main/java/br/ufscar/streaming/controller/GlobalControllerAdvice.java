package br.ufscar.streaming.controller;

import br.ufscar.streaming.domain.User;
import br.ufscar.streaming.exception.BusinessException;
import br.ufscar.streaming.security.UserDetailsImpl;
import br.ufscar.streaming.service.spec.IUserService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.support.RequestContextUtils;

import java.net.URI;

/**
 * Comportamento comum a todos os controladores:
 * expõe o usuário logado (dados atualizados do banco) às views e converte
 * {@link BusinessException} em redirecionamento com mensagem (flash) para a página de origem.
 */
@ControllerAdvice
public class GlobalControllerAdvice {

    @Autowired
    private IUserService userService;

    @ModelAttribute("currentUser")
    public User currentUser(@AuthenticationPrincipal UserDetailsImpl principal) {
        if (principal == null) {
            return null;
        }
        return userService.buscarPorEmail(principal.getUsername()).orElse(null);
    }

    /** Caminho da requisição atual (usado pelo menu para destacar a página ativa). */
    @ModelAttribute("currentPath")
    public String currentPath(HttpServletRequest request) {
        return request.getRequestURI();
    }

    @ExceptionHandler(BusinessException.class)
    public String handleBusiness(BusinessException e, HttpServletRequest request) {
        RequestContextUtils.getOutputFlashMap(request).put("fail", e.getMessage());
        return "redirect:" + originPath(request);
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public String handleUploadTooLarge(HttpServletRequest request) {
        RequestContextUtils.getOutputFlashMap(request).put("fail", "erro.audio.limite");
        return "redirect:" + originPath(request);
    }

    /** Caminho (somente path+query, nunca outro host) da página que originou a requisição. */
    static String originPath(HttpServletRequest request) {
        String referer = request.getHeader("Referer");
        if (referer != null) {
            try {
                URI uri = URI.create(referer);
                String path = uri.getRawPath();
                if (path != null && path.startsWith("/") && !path.startsWith("//")) {
                    return uri.getRawQuery() == null ? path : path + "?" + uri.getRawQuery();
                }
            } catch (IllegalArgumentException ignored) {
                // Referer malformado: usa o destino padrão
            }
        }
        return "/explorar";
    }
}
