package ma.unicampus.library;

import ma.unicampus.commun.erreurs.ConflitException;
import ma.unicampus.commun.erreurs.IntrouvableException;
import ma.unicampus.library.api.dto.ExemplaireRequest;
import ma.unicampus.library.api.dto.OuvrageRequest;
import ma.unicampus.library.domain.Ouvrage;
import ma.unicampus.library.repository.ExemplaireRepository;
import ma.unicampus.library.repository.OuvrageRepository;
import ma.unicampus.library.service.CatalogueService;
import ma.unicampus.library.service.ReservationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CatalogueServiceTest {

    private static final OuvrageRequest REQUETE =
            new OuvrageRequest("9780134685991", "Effective Java", "Joshua Bloch", "Informatique", 2018);

    @Mock
    private OuvrageRepository ouvrages;
    @Mock
    private ExemplaireRepository exemplaires;
    @Mock
    private ReservationService reservations;
    @InjectMocks
    private CatalogueService service;

    @Test
    void refuseUnIsbnEnDouble() {
        when(ouvrages.existsByIsbn(REQUETE.isbn())).thenReturn(true);

        assertThatThrownBy(() -> service.creer(REQUETE)).isInstanceOf(ConflitException.class);
        verify(ouvrages, never()).save(any());
    }

    @Test
    void refuseUnExemplairePourUnOuvrageInconnu() {
        when(ouvrages.verrouiller(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.ajouterExemplaire(99L, new ExemplaireRequest("CB-1", "ENSAM", "A1")))
                .isInstanceOf(IntrouvableException.class);
        verify(exemplaires, never()).save(any());
    }

    @Test
    void modifieUnOuvrage() {
        Ouvrage ouvrage = new Ouvrage("9780134685991", "Ancien titre", "Auteur", null, null);
        when(ouvrages.findById(1L)).thenReturn(Optional.of(ouvrage));

        assertThat(service.modifier(1L, REQUETE).titre()).isEqualTo("Effective Java");
    }
}
