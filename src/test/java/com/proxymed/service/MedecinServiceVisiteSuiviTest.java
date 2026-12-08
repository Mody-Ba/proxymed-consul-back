package com.proxymed.service;

import com.proxymed.entity.Medecin;
import com.proxymed.enums.RoleMedecin;
import com.proxymed.exception.MedecinRattacheException;
import com.proxymed.exception.RegleGestionException;
import com.proxymed.repository.ConsultationRepository;
import com.proxymed.repository.MedecinRepository;
import com.proxymed.repository.StructureRepository;
import com.proxymed.service.mappers.MedecinMapper;
import com.proxymed.suivi.repository.VisiteSuiviRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Fusion de la Fiche 2 : un medecin rattache a une visite de suivi ne peut pas etre supprime
 * (MedecinRattacheException, 409), et son telephone est lu dans le modele.
 */
@ExtendWith(MockitoExtension.class)
class MedecinServiceVisiteSuiviTest {

    @Mock
    private MedecinRepository medecinRepository;
    @Mock
    private ConsultationRepository consultationRepository;
    @Mock
    private VisiteSuiviRepository visiteSuiviRepository;
    @Mock
    private StructureRepository structureRepository;
    @Mock
    private StructureService structureService;

    private MedecinService medecinService;
    private Medecin medecin;

    @BeforeEach
    void setUp() {
        medecinService = new MedecinServiceImpl(medecinRepository, consultationRepository, visiteSuiviRepository,
                structureService, new MedecinMapper(structureRepository));
        medecin = Medecin.builder().id(7L).nom("Diop").prenom("Aminata").numeroOrdre("ONMS-7")
                .role(RoleMedecin.SENIOR).telephone("+221 77 640 12 30").build();
        when(medecinRepository.findById(7L)).thenReturn(Optional.of(medecin));
    }

    @Test
    void delete_rejette_siMedecinRattacheAUneVisiteDeSuivi() {
        when(visiteSuiviRepository.existsByMedecinJuniorIdOrMedecinSeniorId(7L, 7L)).thenReturn(true);

        assertThatThrownBy(() -> medecinService.delete(7L))
                .isInstanceOf(MedecinRattacheException.class)
                .hasMessageContaining("visite de suivi");
        verify(medecinRepository, never()).delete(any());
    }

    @Test
    void delete_regleDeLaFiche1Inchangee_consultationVerifieeAvantLesVisitesDeSuivi() {
        when(consultationRepository.existsByMedecinSeniorIdOrMedecinJuniorAffecteId(7L, 7L)).thenReturn(true);

        assertThatThrownBy(() -> medecinService.delete(7L)).isInstanceOf(RegleGestionException.class);
        verify(medecinRepository, never()).delete(any());
    }

    @Test
    void delete_supprime_siNiConsultationNiVisiteDeSuivi() {
        medecinService.delete(7L);

        verify(medecinRepository).delete(medecin);
    }

    @Test
    void findById_litLeTelephone() {
        assertThat(medecinService.findById(7L).telephone()).isEqualTo("+221 77 640 12 30");
    }
}
