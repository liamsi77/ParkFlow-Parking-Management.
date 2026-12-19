package ma.parking.filter;

import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import ma.parking.exception.AppException;
import ma.parking.exception.BusinessException;
import ma.parking.exception.NotFoundException;
import ma.parking.exception.ValidationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;

/**
 * Gestion globale des exceptions : toute exception qui traverse les servlets
 * est traduite en réponse appropriée (404 / 400 / 500) avec une page stylée,
 * sans jamais exposer de détail technique à l'utilisateur.
 */
public class ExceptionFilter implements Filter {

    private static final Logger LOG = LoggerFactory.getLogger(ExceptionFilter.class);

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        try {
            chain.doFilter(request, response);
        } catch (AppException e) {
            handle(e, request, response);
        } catch (ServletException e) {
            Throwable cause = e.getCause() != null ? e.getCause() : e;
            if (cause instanceof AppException app) {
                handle(app, request, response);
            } else if (cause instanceof RuntimeException re) {
                handle(re, request, response);
            } else {
                handle(cause, request, response);
            }
        } catch (RuntimeException e) {
            handle(e, request, response);
        }
    }

    private void handle(Throwable t, ServletRequest request, ServletResponse response)
            throws IOException, ServletException {

        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;

        int status;
        String message;
        if (t instanceof NotFoundException) {
            status = 404;
            message = t.getMessage();
        } else if (t instanceof ValidationException || t instanceof BusinessException) {
            status = 400;
            message = t.getMessage();
        } else if (t instanceof AppException) {
            status = 500;
            message = t.getMessage();
        } else {
            status = 500;
            message = "Une erreur interne est survenue. L'incident a été journalisé.";
            LOG.error("Erreur non gérée sur {} {}", req.getMethod(), req.getRequestURI(), t);
        }

        if (resp.isCommitted()) {
            LOG.error("Réponse déjà engagée ({} {})", req.getMethod(), req.getRequestURI(), t);
            return;
        }

        // Erreurs JSON pour l'API
        if (req.getRequestURI().contains("/api/")) {
            resp.setStatus(status);
            resp.setContentType("application/json;charset=UTF-8");
            String safe = message == null ? "Erreur" : message.replace("\"", "'");
            resp.getWriter().write("{\"error\":\"" + safe + "\",\"status\":" + status + "}");
            return;
        }

        resp.setStatus(status);
        req.setAttribute("errorStatus", status);
        req.setAttribute("errorMessage", message);
        req.setAttribute("errorCause", t.getClass().getSimpleName());
        req.getRequestDispatcher("/views/error.jsp").forward(req, resp);
    }
}
