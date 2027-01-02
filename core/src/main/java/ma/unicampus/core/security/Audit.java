package ma.unicampus.core.security;

import jakarta.ejb.EJB;
import jakarta.inject.Inject;
import jakarta.interceptor.AroundInvoke;
import jakarta.interceptor.InvocationContext;
import ma.unicampus.core.api.dto.CatalogueDtos;
import ma.unicampus.core.api.dto.ExamenDtos.ExamenRequest;
import ma.unicampus.core.api.dto.ExamenDtos.NoteRequest;
import ma.unicampus.core.api.dto.InscriptionDtos.InscriptionRequest;
import ma.unicampus.core.service.*;
import java.util.Arrays;
import java.util.stream.Collectors;

/** RM-08. Ne jamais écrire la note, le fichier, le DTO ou le jeton dans le journal. */
public class Audit {
    @EJB Journal journal;
    @jakarta.persistence.PersistenceContext(unitName = "corePU") jakarta.persistence.EntityManager em;
    @Inject Acces acces;
    @Inject Identite utilisateur;

    @AroundInvoke
    public Object tracer(InvocationContext appel) throws Exception {
        var methode = appel.getMethod();
        var classe = methode.getDeclaringClass();
        String action = classe.getSimpleName() + "." + methode.getName();
        Object[] args = appel.getParameters();
        String cible = cible(args);
        String resultat = "ERREUR";
        try {
            if (classe == InscriptionService.class) {
                verifierInscription(methode.getName(), args);
            } else if (args.length > 0 && args[0] instanceof CatalogueDtos.SemestreRequest r) {
                acces.filiere(r.filiereId());
            } else if (args.length > 0 && args[0] instanceof CatalogueDtos.GroupeRequest r) {
                acces.semestre(r.semestreId());
            } else if (args.length > 0 && args[0] instanceof CatalogueDtos.ModuleRequest r) {
                acces.semestre(r.semestreId());
            } else if (args.length > 0 && args[0] instanceof CatalogueDtos.SeanceRequest r) {
                acces.moduleDeFiliere(r.moduleId());
                if (utilisateur.est("RESPONSABLE_FILIERE")) {
                    var groupe = em.find(ma.unicampus.core.domain.Groupe.class, r.groupeId());
                    Refus.exiger(groupe != null);
                    acces.filiere(groupe.getSemestre().getFiliere().getId());
                }
            } else if (args.length > 0 && args[0] instanceof ExamenRequest r) {
                acces.moduleDeFiliere(r.moduleId());
            } else if (args.length > 0 && args[0] instanceof NoteRequest note) {
                acces.saisie(note.etudiantId(), note.moduleId());
                Refus.exiger(note.enseignantId() == null || note.enseignantId().equals(utilisateur.enseignant()));
                args[0] = new NoteRequest(note.etudiantId(), note.moduleId(), note.session(), note.valeur(),
                        utilisateur.enseignant());
                appel.setParameters(args);
            } else if (args.length > 0 && args[0] instanceof Long id && classe != Administration.class) {
                acces.etudiant(id);
                if (classe == DeliberationService.class || classe == NoteService.class) {
                    acces.semestre((Long) args[1]);
                }
            }
            Object reponse = appel.proceed();
            resultat = "OK";
            return reponse;
        } catch (Refus e) {
            resultat = "REFUS";
            throw e;
        } finally {
            journal.ajouter(action, cible, resultat);
        }
    }

    private void verifierInscription(String action, Object[] args) {
        if (args[0] instanceof InscriptionRequest r) {
            acces.etudiant(r.etudiantId());
            Refus.exiger(!r.forceeParResponsable() || utilisateur.est("RESPONSABLE_FILIERE"));
            if (utilisateur.est("RESPONSABLE_FILIERE")) Refus.exiger(acces.module(r.moduleId()));
        } else if (action.equals("validerInscription")) {
            var i = em.find(ma.unicampus.core.domain.InscriptionPedagogique.class, args[0]);
            Refus.exiger(i != null);
            acces.etudiant(i.getEtudiant().getId());
            acces.moduleDeFiliere(i.getModule().getId());
        } else if (action.equals("accepterProposition")) {
            var e = em.find(ma.unicampus.core.domain.EntreeListeAttente.class, args[0]);
            Refus.exiger(e != null);
            acces.etudiant(e.getEtudiant().getId());
            acces.moduleDeFiliere(e.getModule().getId());
        } else {
            acces.etudiant((Long) args[0]);
            if (action.equals("ajouterListeAttente")) acces.moduleDeFiliere((Long) args[1]);
        }
    }

    static String cible(Object[] args) {
        if (args.length > 0 && args[0] instanceof NoteRequest n)
            return "etudiant=" + n.etudiantId() + ",module=" + n.moduleId() + ",session=" + n.session();
        if (args.length > 0 && args[0] instanceof InscriptionRequest i)
            return "etudiant=" + i.etudiantId() + ",module=" + i.moduleId();
        if (args.length > 0 && args[0] instanceof Administration.Delegation d)
            return "module=" + d.moduleId() + ",delegue=" + d.delegueId() + ",debut=" + d.debut() + ",jours=" + d.jours();
        return Arrays.stream(args).filter(Long.class::isInstance).map(Object::toString)
                .collect(Collectors.joining(",", "ids=", ""));
    }
}
