package ma.parking.controller;

import com.google.zxing.WriterException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import ma.parking.dto.UserSession;
import ma.parking.model.Reservation;
import ma.parking.repository.ReservationRepository;
import ma.parking.service.QrCodeService;
import ma.parking.util.WebUtil;

import java.io.IOException;
import java.util.Optional;

/** Rendu d'une image QR Code (réservation). */
@WebServlet(name = "QrCodeServlet", urlPatterns = {"/qr"})
public class QrCodeServlet extends HttpServlet {

    private final ReservationRepository repo = new ReservationRepository();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String code = req.getParameter("code");
        if (code == null || code.isBlank()) {
            resp.sendError(404, "Code QR manquant");
            return;
        }
        Optional<Reservation> opt = repo.findByCodeQr(code.trim());
        if (opt.isEmpty()) {
            resp.sendError(404, "Réservation introuvable");
            return;
        }
        // Un client ne lit que le QR de ses propres réservations. Le même
        // code 404 que pour un code inconnu n'épuise pas la présence d'une
        // ressource appartenant à quelqu'un d'autre.
        UserSession user = WebUtil.user(req);
        if (user != null && user.isClient()
                && !opt.get().getClient().getId().equals(user.getId())) {
            resp.sendError(404, "Réservation introuvable");
            return;
        }
        try {
            byte[] png = QrCodeService.png(QrCodeService.contenuReservation(opt.get().getCodeQr()));
            resp.setContentType("image/png");
            resp.setContentLength(png.length);
            resp.setHeader("Cache-Control", "private, max-age=3600");
            resp.getOutputStream().write(png);
        } catch (WriterException e) {
            throw new ServletException("Impossible de générer le QR code.", e);
        }
    }
}
