package ma.unicampus.library.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import ma.unicampus.library.api.dto.ExemplaireRequest;
import ma.unicampus.library.api.dto.ExemplaireResponse;
import ma.unicampus.library.api.dto.LocalisationRequest;
import ma.unicampus.library.api.dto.OuvrageRequest;
import ma.unicampus.library.api.dto.OuvrageResponse;
import ma.unicampus.library.api.dto.PageResponse;
import ma.unicampus.library.service.CatalogueService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Catalogue", description = "Ouvrages, exemplaires et localisation par établissement (F-15)")
public class CatalogueController {

    private final CatalogueService catalogue;

    public CatalogueController(CatalogueService catalogue) {
        this.catalogue = catalogue;
    }

    @GetMapping("/ouvrages")
    @Operation(summary = "Rechercher des ouvrages (paginé)")
    public PageResponse<OuvrageResponse> rechercher(
            @RequestParam(defaultValue = "") String titre,
            @RequestParam(defaultValue = "") String auteur,
            @RequestParam(defaultValue = "") String etablissement,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return catalogue.rechercher(titre, auteur, etablissement, page, size);
    }

    @GetMapping("/ouvrages/{id}")
    @Operation(summary = "Consulter un ouvrage")
    public OuvrageResponse trouver(@PathVariable Long id) {
        return catalogue.trouver(id);
    }

    @PostMapping("/ouvrages")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Ajouter un ouvrage (BIBLIOTHECAIRE)")
    public OuvrageResponse creer(@Valid @RequestBody OuvrageRequest requete) {
        return catalogue.creer(requete);
    }

    @PutMapping("/ouvrages/{id}")
    @Operation(summary = "Modifier un ouvrage (BIBLIOTHECAIRE)")
    public OuvrageResponse modifier(@PathVariable Long id, @Valid @RequestBody OuvrageRequest requete) {
        return catalogue.modifier(id, requete);
    }

    @GetMapping("/ouvrages/{id}/exemplaires")
    @Operation(summary = "Lister les exemplaires d'un ouvrage et leur localisation")
    public List<ExemplaireResponse> listerExemplaires(@PathVariable Long id) {
        return catalogue.listerExemplaires(id);
    }

    @PostMapping("/ouvrages/{id}/exemplaires")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Ajouter un exemplaire (BIBLIOTHECAIRE)")
    public ExemplaireResponse ajouterExemplaire(@PathVariable Long id,
                                                @Valid @RequestBody ExemplaireRequest requete) {
        return catalogue.ajouterExemplaire(id, requete);
    }

    @PutMapping("/exemplaires/{id}/localisation")
    @Operation(summary = "Déplacer un exemplaire (BIBLIOTHECAIRE)")
    public ExemplaireResponse deplacer(@PathVariable Long id, @Valid @RequestBody LocalisationRequest requete) {
        return catalogue.deplacerExemplaire(id, requete);
    }
}
