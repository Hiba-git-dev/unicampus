package ma.unicampus.core.service;

import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import ma.unicampus.core.api.dto.EtudiantResponse;
import ma.unicampus.core.api.dto.EtudiantSearchCriteria;
import ma.unicampus.core.api.dto.PageResponse;
import ma.unicampus.core.domain.DossierAcademique;
import ma.unicampus.core.domain.Etudiant;
import ma.unicampus.core.domain.Filiere;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockMakers;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EtudiantSearchTest {

    @Mock(mockMaker = MockMakers.SUBCLASS)
    private EntityManager entityManager;

    @Mock(mockMaker = MockMakers.SUBCLASS)
    private CriteriaBuilder cb;

    @Mock(mockMaker = MockMakers.SUBCLASS)
    private CriteriaQuery<Etudiant> dataQuery;

    @Mock(mockMaker = MockMakers.SUBCLASS)
    private CriteriaQuery<Long> countQuery;

    @Mock(mockMaker = MockMakers.SUBCLASS)
    private Root<Etudiant> root;

    @Mock(mockMaker = MockMakers.SUBCLASS)
    private Root<Etudiant> countRoot;

    @Mock(mockMaker = MockMakers.SUBCLASS)
    private Subquery<Long> subquery;

    @Mock(mockMaker = MockMakers.SUBCLASS)
    private Root<DossierAcademique> dossierRoot;

    @Mock(mockMaker = MockMakers.SUBCLASS)
    private Path<Object> path;

    @Mock(mockMaker = MockMakers.SUBCLASS)
    private Expression<String> stringExpr;

    @Mock(mockMaker = MockMakers.SUBCLASS)
    private Predicate predicate;

    @Mock(mockMaker = MockMakers.SUBCLASS)
    private TypedQuery<Etudiant> typedDataQuery;

    @Mock(mockMaker = MockMakers.SUBCLASS)
    private TypedQuery<Long> typedCountQuery;

    @InjectMocks
    private EtudiantService service;

    private Etudiant etudiant;

    @BeforeEach
    void setup() {
        Filiere filiere = new Filiere("INFO", "Informatique");
        etudiant = new Etudiant("Ali", "Sara", LocalDate.of(2002, 5, 10),
                "AB123", "sara@example.com", "0600000000", "CNE123", filiere, true);
    }

    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void rechercherAppliqueTousLesCriteresEtLaPagination() {
        when(entityManager.getCriteriaBuilder()).thenReturn(cb);
        when(cb.createQuery(Etudiant.class)).thenReturn(dataQuery);
        when(cb.createQuery(Long.class)).thenReturn(countQuery);
        when(dataQuery.from(Etudiant.class)).thenReturn(root);
        when(countQuery.from(Etudiant.class)).thenReturn(countRoot);

        when(root.get(anyString())).thenReturn(path);
        when(countRoot.get(anyString())).thenReturn(path);
        when(path.get(anyString())).thenReturn(path);
        when(cb.lower(any())).thenReturn(stringExpr);
        when(cb.like(any(), anyString())).thenReturn(predicate);
        when(cb.or(any(Predicate.class), any(Predicate.class))).thenReturn(predicate);
        when(cb.equal(any(Expression.class), any(Object.class))).thenReturn(predicate);
        when(cb.equal(any(Expression.class), any(Expression.class))).thenReturn(predicate);
        when(cb.isFalse(any())).thenReturn(predicate);
        when(cb.exists(any())).thenReturn(predicate);
        when(cb.count(countRoot)).thenReturn((Expression) path);

        when(dataQuery.subquery(Long.class)).thenReturn(subquery);
        when(countQuery.subquery(Long.class)).thenReturn(subquery);
        when(subquery.from(DossierAcademique.class)).thenReturn(dossierRoot);
        when(dossierRoot.get(anyString())).thenReturn(path);
        when(subquery.select(any())).thenReturn(subquery);
        when(subquery.where(any(Predicate[].class))).thenReturn(subquery);

        when(entityManager.createQuery(dataQuery)).thenReturn(typedDataQuery);
        when(typedDataQuery.getResultList()).thenReturn(List.of(etudiant));
        when(entityManager.createQuery(countQuery)).thenReturn(typedCountQuery);
        when(typedCountQuery.getSingleResult()).thenReturn(21L);

        EtudiantSearchCriteria criteria = new EtudiantSearchCriteria();
        criteria.setNom("Ali");
        criteria.setCne("CNE");
        criteria.setFiliereId(10L);
        criteria.setPromotion("2026");
        criteria.setStatut(EtudiantSearchCriteria.StatutEtudiant.ACTIF);
        criteria.setPage(1);
        criteria.setSize(10);

        PageResponse<EtudiantResponse> page = service.rechercher(criteria);

        assertEquals(1, page.getItems().size());
        assertEquals("CNE123", page.getItems().get(0).getCne());
        assertEquals(1, page.getPage());
        assertEquals(10, page.getSize());
        assertEquals(21L, page.getTotalElements());
        assertEquals(3, page.getTotalPages());
        verify(typedDataQuery).setFirstResult(10);
        verify(typedDataQuery).setMaxResults(10);
    }

    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void rechercherBorneLaPaginationEtGereCriteriaNull() {
        when(entityManager.getCriteriaBuilder()).thenReturn(cb);
        when(cb.createQuery(Etudiant.class)).thenReturn(dataQuery);
        when(cb.createQuery(Long.class)).thenReturn(countQuery);
        when(dataQuery.from(Etudiant.class)).thenReturn(root);
        when(countQuery.from(Etudiant.class)).thenReturn(countRoot);
        when(cb.count(countRoot)).thenReturn((Expression) path);
        when(root.get(anyString())).thenReturn(path);
        when(entityManager.createQuery(dataQuery)).thenReturn(typedDataQuery);
        when(typedDataQuery.getResultList()).thenReturn(List.of());
        when(entityManager.createQuery(countQuery)).thenReturn(typedCountQuery);
        when(typedCountQuery.getSingleResult()).thenReturn(0L);

        PageResponse<EtudiantResponse> page = service.rechercher(null);
        assertEquals(0, page.getPage());
        assertEquals(20, page.getSize());
        assertEquals(0, page.getTotalPages());
        verify(typedDataQuery).setFirstResult(0);
        verify(typedDataQuery).setMaxResults(20);
    }

    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void rechercherPlafonneLaTailleAMaxSizeEtCouvreStatuts() {
        when(entityManager.getCriteriaBuilder()).thenReturn(cb);
        when(cb.createQuery(Etudiant.class)).thenReturn(dataQuery);
        when(cb.createQuery(Long.class)).thenReturn(countQuery);
        when(dataQuery.from(Etudiant.class)).thenReturn(root);
        when(countQuery.from(Etudiant.class)).thenReturn(countRoot);
        when(cb.count(countRoot)).thenReturn((Expression) path);
        when(root.get(anyString())).thenReturn(path);
        when(countRoot.get(anyString())).thenReturn(path);
        when(cb.isTrue(any())).thenReturn(predicate);
        when(cb.isFalse(any())).thenReturn(predicate);
        when(entityManager.createQuery(dataQuery)).thenReturn(typedDataQuery);
        when(typedDataQuery.getResultList()).thenReturn(List.of());
        when(entityManager.createQuery(countQuery)).thenReturn(typedCountQuery);
        when(typedCountQuery.getSingleResult()).thenReturn(0L);

        for (EtudiantSearchCriteria.StatutEtudiant statut : List.of(
                EtudiantSearchCriteria.StatutEtudiant.ARCHIVE,
                EtudiantSearchCriteria.StatutEtudiant.BOURSIER,
                EtudiantSearchCriteria.StatutEtudiant.NON_BOURSIER)) {
            EtudiantSearchCriteria criteria = new EtudiantSearchCriteria();
            criteria.setStatut(statut);
            criteria.setPage(-5);
            criteria.setSize(500);
            PageResponse<EtudiantResponse> page = service.rechercher(criteria);
            assertEquals(0, page.getPage());
            assertEquals(EtudiantSearchCriteria.MAX_SIZE, page.getSize());
        }
    }
}
