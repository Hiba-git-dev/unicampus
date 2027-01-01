package ma.unicampus.core.web.controller;

import jakarta.ejb.EJB;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import ma.unicampus.core.web.dashboard.DashboardExport;
import ma.unicampus.core.web.dashboard.DashboardService;
import ma.unicampus.core.web.support.CurrentUser;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

/** Dashboard F-30 à F-32 : indicateurs, filtres, export CSV/PDF. */
@WebServlet(urlPatterns = {"/dashboard", "/dashboard/export"})
public class DashboardServlet extends HttpServlet {

    @EJB
    private DashboardService dashboardService;

    public DashboardServlet() {
    }

    DashboardServlet(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (!CurrentUser.hasAnyRole(request, "ADMIN", "RESPONSABLE_FILIERE", "SCOLARITE",
                "COMPTABLE", "BIBLIOTHECAIRE")) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        DashboardService.Filtres filtres = filtres(request);
        DashboardService.Indicateurs indicateurs = dashboardService.indicateurs(filtres);
        if (request.getServletPath().endsWith("/export")) {
            exporter(request, response, indicateurs);
            return;
        }
        request.setAttribute("indicateurs", indicateurs);
        request.setAttribute("filtres", filtres);
        request.setAttribute("voirNotes", CurrentUser.hasAnyRole(request,
                "ADMIN", "RESPONSABLE_FILIERE", "SCOLARITE"));
        request.getRequestDispatcher("/WEB-INF/views/dashboard/dashboard.jsp")
                .forward(request, response);
    }

    private void exporter(HttpServletRequest request, HttpServletResponse response,
                          DashboardService.Indicateurs indicateurs) throws IOException {
        boolean pdf = "pdf".equals(request.getParameter("format"));
        byte[] contenu = pdf ? DashboardExport.pdf(indicateurs) : DashboardExport.csv(indicateurs);
        response.setContentType(pdf ? "application/pdf" : "text/csv;charset=UTF-8");
        response.setHeader("Content-Disposition",
                "attachment; filename=\"dashboard." + (pdf ? "pdf" : "csv") + "\"");
        response.setContentLength(contenu.length);
        response.getOutputStream().write(contenu);
    }

    static DashboardService.Filtres filtres(HttpServletRequest request) {
        return new DashboardService.Filtres(
                nombre(request.getParameter("etablissementId")),
                nombre(request.getParameter("filiereId")),
                nombre(request.getParameter("semestreId")),
                date(request.getParameter("debut")),
                date(request.getParameter("fin")));
    }

    private static Long nombre(String valeur) {
        try {
            return valeur == null || valeur.isBlank() ? null : Long.parseLong(valeur.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static LocalDate date(String valeur) {
        try {
            return valeur == null || valeur.isBlank() ? null : LocalDate.parse(valeur.trim());
        } catch (DateTimeParseException e) {
            return null;
        }
    }
}
