package ma.unicampus.core.web.filter;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.concurrent.atomic.LongAdder;

@WebServlet("/interne/metrics")
public class Metriques extends HttpServlet {
    private static final LongAdder requetes = new LongAdder();
    private static final LongAdder erreurs = new LongAdder();
    private static final LongAdder duree = new LongAdder();

    static void compter(int statut, long ms) {
        requetes.increment();
        if (statut >= 500) erreurs.increment();
        duree.add(ms);
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws IOException {
        res.setContentType("text/plain; version=0.0.4");
        var out = res.getWriter();
        out.println("campus_http_requests_total " + requetes.sum());
        out.println("campus_http_errors_total " + erreurs.sum());
        out.println("campus_http_seconds_sum " + duree.sum() / 1000.0);
    }
}
