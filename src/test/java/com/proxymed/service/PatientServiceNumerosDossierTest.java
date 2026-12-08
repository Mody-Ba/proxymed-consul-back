package com.proxymed.service;

import com.proxymed.entity.Patient;
import com.proxymed.enums.Sexe;
import com.proxymed.exception.ResourceNotFoundException;
import com.proxymed.repository.PatientRepository;
import com.proxymed.service.mappers.PatientMapper;
import com.proxymed.service.model.PatientModel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

/**
 * Recherche en lot par numeros de dossier PROXYMED (impression des fiches de suivi vierges) :
 * ordre de la demande, age calcule, tout ou rien.
 */
@ExtendWith(MockitoExtension.class)
class PatientServiceNumerosDossierTest {

    @Mock
    private PatientRepository patientRepository;

    private PatientService patientService;

    @BeforeEach
    void setUp() {
        patientService = new PatientServiceImpl(patientRepository, new PatientMapper());
    }

    @Test
    void renvoieLesPatientsDansLOrdreDeLaDemande_avecLeurAge() {
        List<String> numeros = List.of("PXM-2", "PXM-1");
        when(patientRepository.findByNumeroDossierProxymedIn(numeros))
                .thenReturn(List.of(patient("PXM-1", 70), patient("PXM-2", 55)));

        List<PatientModel> resultat = patientService.findByNumerosDossierProxymed(numeros);

        assertThat(resultat).extracting(PatientModel::numeroDossierProxymed).containsExactly("PXM-2", "PXM-1");
        assertThat(resultat).extracting(PatientModel::age).containsExactly(55, 70);
    }

    @Test
    void toutOuRien_chaqueNumeroIntrouvableListeEnDetails() {
        List<String> numeros = List.of("PXM-1", "INCONNU-1", "INCONNU-2");
        when(patientRepository.findByNumeroDossierProxymedIn(numeros)).thenReturn(List.of(patient("PXM-1", 70)));

        assertThatThrownBy(() -> patientService.findByNumerosDossierProxymed(numeros))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("2 numero(s) de dossier PROXYMED introuvable(s)")
                .satisfies(ex -> assertThat(((ResourceNotFoundException) ex).getDetails())
                        .containsExactly("INCONNU-1", "INCONNU-2"));
    }

    private static Patient patient(String numero, int age) {
        return Patient.builder().id(UUID.randomUUID()).numeroDossierProxymed(numero).nomComplet("Patient " + numero)
                .dateNaissance(LocalDate.now().minusYears(age)).sexe(Sexe.F).build();
    }
}
