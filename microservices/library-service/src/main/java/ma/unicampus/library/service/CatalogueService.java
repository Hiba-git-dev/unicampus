package ma.unicampus.library.service;

import ma.unicampus.library.api.dto.ExemplaireRequest;
import ma.unicampus.library.api.dto.ExemplaireResponse;
import ma.unicampus.library.api.dto.LocalisationRequest;
import ma.unicampus.library.api.dto.OuvrageRequest;
import ma.unicampus.library.api.dto.OuvrageResponse;
import ma.unicampus.commun.PageResponse;
import ma.unicampus.library.domain.Exemplaire;
import ma.unicampus.library.domain.Ouvrage;
import ma.unicampus.library.repository.ExemplaireRepository;
import ma.unicampus.library.repository.OuvrageRepository;
import ma.unicampus.commun.erreurs.ConflitException;
import ma.unicampus.commun.erreurs.IntrouvableException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Catalogue des ouvrages, exemplaires et localisation (F-15). */
@Service
@Transactional(readOnly = true)
public class CatalogueService {

    private final OuvrageRepository ouvrages;
    private final ExemplaireRepository exemplaires;
    private final ReservationService reservations;

    public CatalogueService(OuvrageRepository ouvrages, ExemplaireRepository exemplaires,
                            ReservationService reservations) {
        this.ouvrages = ouvrages;
        this.exemplaires = exemplaires;
        this.reservations = reservations;
    }

    public PageResponse<OuvrageResponse> rechercher(String titre, String auteur, String etablissement,
                                                    int page, int size) {
        PageRequest pagination = PageRequest.of(page, size, Sort.by("titre", "id"));
        return PageResponse.de(ouvrages
                .rechercher(titre.trim(), auteur.trim(), etablissement.trim(), pagination)
                .map(OuvrageResponse::de));
    }

    public OuvrageResponse trouver(Long id) {
        return OuvrageResponse.de(ouvrage(id));
    }

    @Transactional
    public OuvrageResponse creer(OuvrageRequest r) {
        if (ouvrages.existsByIsbn(r.isbn())) {
            throw new ConflitException("Un ouvrage possède déjà cet ISBN.");
        }
        return OuvrageResponse.de(ouvrages.save(
                new Ouvrage(r.isbn(), r.titre(), r.auteur(), r.categorie(), r.anneePublication())));
    }

    @Transactional
    public OuvrageResponse modifier(Long id, OuvrageRequest r) {
        Ouvrage ouvrage = ouvrage(id);
        if (ouvrages.existsByIsbnAndIdNot(r.isbn(), id)) {
            throw new ConflitException("Un autre ouvrage possède déjà cet ISBN.");
        }
        ouvrage.modifier(r.isbn(), r.titre(), r.auteur(), r.categorie(), r.anneePublication());
        return OuvrageResponse.de(ouvrage);
    }

    public List<ExemplaireResponse> listerExemplaires(Long ouvrageId) {
        ouvrage(ouvrageId);
        return exemplaires.findByOuvrageIdOrderByEtablissementCodeAscRayonAsc(ouvrageId).stream()
                .map(ExemplaireResponse::de)
                .toList();
    }

    @Transactional
    public ExemplaireResponse ajouterExemplaire(Long ouvrageId, ExemplaireRequest r) {
        Ouvrage ouvrage = ouvrages.verrouiller(ouvrageId).orElseThrow(CatalogueService::ouvrageInconnu);
        if (exemplaires.existsByCodeBarres(r.codeBarres())) {
            throw new ConflitException("Un exemplaire possède déjà ce code-barres.");
        }
        Exemplaire exemplaire = exemplaires.save(
                new Exemplaire(ouvrage, r.codeBarres(), r.etablissementCode(), r.rayon()));
        // Un nouvel exemplaire sert d'abord les étudiants déjà en attente.
        reservations.attribuer(exemplaire);
        return ExemplaireResponse.de(exemplaire);
    }

    @Transactional
    public ExemplaireResponse deplacerExemplaire(Long exemplaireId, LocalisationRequest r) {
        Exemplaire exemplaire = exemplaires.findById(exemplaireId)
                .orElseThrow(() -> new IntrouvableException("L'exemplaire demandé n'existe pas."));
        exemplaire.deplacer(r.etablissementCode(), r.rayon());
        return ExemplaireResponse.de(exemplaire);
    }

    private Ouvrage ouvrage(Long id) {
        return ouvrages.findById(id).orElseThrow(CatalogueService::ouvrageInconnu);
    }

    private static IntrouvableException ouvrageInconnu() {
        return new IntrouvableException("L'ouvrage demandé n'existe pas.");
    }
}
