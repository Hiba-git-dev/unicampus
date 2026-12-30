package ma.unicampus.core.api;

import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriBuilder;
import jakarta.ws.rs.core.UriInfo;
import ma.unicampus.core.api.dto.EtudiantRequest;
import ma.unicampus.core.api.dto.EtudiantResponse;
import ma.unicampus.core.api.dto.EtudiantSearchCriteria;
import ma.unicampus.core.api.dto.PageResponse;
import ma.unicampus.core.service.EtudiantService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockMakers;
import org.mockito.junit.jupiter.MockitoExtension;

import java.net.URI;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EtudiantResourceTest {

    @Mock(mockMaker = MockMakers.SUBCLASS)
    private EtudiantService etudiantService;

    @Mock(mockMaker = MockMakers.SUBCLASS)
    private UriInfo uriInfo;

    @InjectMocks
    private EtudiantResource resource;

    @Test
    void rechercherDelegueAvecCriteres() {
        PageResponse<EtudiantResponse> expected = new PageResponse<>(List.of(), 1, 10, 0L);
        when(etudiantService.rechercher(any(EtudiantSearchCriteria.class))).thenReturn(expected);

        PageResponse<EtudiantResponse> actual = resource.rechercher(
                "Ali", "CNE1", 2L, "2026", EtudiantSearchCriteria.StatutEtudiant.ACTIF, 1, 10);

        assertSame(expected, actual);
        ArgumentCaptor<EtudiantSearchCriteria> captor = ArgumentCaptor.forClass(EtudiantSearchCriteria.class);
        verify(etudiantService).rechercher(captor.capture());
        assertEquals("Ali", captor.getValue().getNom());
        assertEquals("CNE1", captor.getValue().getCne());
        assertEquals(2L, captor.getValue().getFiliereId());
        assertEquals("2026", captor.getValue().getPromotion());
        assertEquals(EtudiantSearchCriteria.StatutEtudiant.ACTIF, captor.getValue().getStatut());
        assertEquals(1, captor.getValue().getPage());
        assertEquals(10, captor.getValue().getSize());
    }

    @Test
    void trouverParIdDelegueAuService() {
        EtudiantResponse expected = new EtudiantResponse();
        expected.setId(7L);
        when(etudiantService.trouverParId(7L)).thenReturn(expected);

        EtudiantResponse actual = resource.trouverParId(7L);

        assertSame(expected, actual);
    }

    @Test
    void creerRetourne201AvecLocation() {
        EtudiantRequest request = new EtudiantRequest();
        EtudiantResponse created = new EtudiantResponse();
        created.setId(42L);
        when(etudiantService.creer(request)).thenReturn(created);
        when(uriInfo.getAbsolutePathBuilder())
                .thenReturn(UriBuilder.fromUri("http://localhost:8080/api/v1/etudiants"));

        Response response = resource.creer(request);

        assertEquals(201, response.getStatus());
        assertEquals(URI.create("http://localhost:8080/api/v1/etudiants/42"), response.getLocation());
        assertSame(created, response.getEntity());
    }

    @Test
    void modifierDelegueAuService() {
        EtudiantRequest request = new EtudiantRequest();
        EtudiantResponse updated = new EtudiantResponse();
        when(etudiantService.modifier(5L, request)).thenReturn(updated);

        assertSame(updated, resource.modifier(5L, request));
    }

    @Test
    void archiverDelegueAuService() {
        EtudiantResponse archived = new EtudiantResponse();
        archived.setArchive(true);
        when(etudiantService.archiver(5L)).thenReturn(archived);

        assertSame(archived, resource.archiver(5L));
    }
}
