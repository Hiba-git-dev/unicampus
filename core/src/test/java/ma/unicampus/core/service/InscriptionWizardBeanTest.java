package ma.unicampus.core.service;

import ma.unicampus.core.api.dto.InscriptionDtos.InscriptionRequest;
import ma.unicampus.core.api.dto.InscriptionDtos.InscriptionResponse;
import ma.unicampus.core.domain.StatutInscription;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockMakers;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InscriptionWizardBeanTest {

    @Mock(mockMaker = MockMakers.SUBCLASS)
    private InscriptionService inscriptionService;

    @InjectMocks
    private InscriptionWizardBean wizard;

    @Test
    void enchaineLesEtapesEtValideInscription() {
        assertEquals("CHOIX_FILIERE", wizard.demarrer(5L).etape());
        assertEquals("CHOIX_SEMESTRE", wizard.choisirFiliere(1L).etape());
        assertEquals("CHOIX_MODULES", wizard.choisirSemestre(2L).etape());
        assertEquals(1, wizard.ajouterModuleOptionnel(10L).modulesSelectionnes().size());
        assertEquals(1, wizard.ajouterModuleOptionnel(10L).modulesSelectionnes().size());
        wizard.ajouterModuleOptionnel(11L);
        assertEquals(1, wizard.retirerModuleOptionnel(11L).modulesSelectionnes().size());

        InscriptionResponse mockResp = new InscriptionResponse(
                100L, 5L, 10L, "OPT-1", StatutInscription.RESERVEE,
                Instant.now(), null, false, null, 0L);
        when(inscriptionService.inscrire(new InscriptionRequest(5L, 10L, false, null)))
                .thenReturn(mockResp);

        List<InscriptionResponse> res = wizard.valider();
        assertEquals(1, res.size());
        assertEquals("VALIDEE", wizard.etat().etape());
    }

    @Test
    void refuseValidationSansEtapePrealable() {
        assertThrows(MetierException.class, () -> wizard.choisirFiliere(1L));
        wizard.demarrer(5L);
        assertThrows(MetierException.class, () -> wizard.choisirSemestre(2L));
        assertThrows(MetierException.class, () -> wizard.ajouterModuleOptionnel(10L));
        assertThrows(MetierException.class, () -> wizard.valider());
    }
}
