package ma.parking.filter;

import jakarta.servlet.*;
import java.io.IOException;

/** Encodage UTF-8 pour toutes les requêtes/réponses. (déclaré dans web.xml pour l'ordre) */
public class EncodingFilter implements Filter {

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        request.setCharacterEncoding("UTF-8");
        response.setCharacterEncoding("UTF-8");
        chain.doFilter(request, response);
    }
}
