package com.proxymed.suivi.integration;

import com.proxymed.entity.Medecin;
import com.proxymed.entity.Patient;
import com.proxymed.enums.RoleMedecin;
import com.proxymed.enums.Sexe;
import com.proxymed.exception.RegleGestionException;
import com.proxymed.repository.MedecinRepository;
import com.proxymed.repository.PatientRepository;
import com.proxymed.service.model.MedecinModel;
import com.proxymed.service.model.PatientModel;
import com.proxymed.suivi.enums.CreneauMesure;
import com.proxymed.suivi.enums.DecisionVisite;
import com.proxymed.suivi.enums.EtatGeneral;
import com.proxymed.suivi.enums.ObservanceTraitement;
import com.proxymed.suivi.enums.SituationSocialeSuivi;
import com.proxymed.suivi.enums.StatutVisite;
import com.proxymed.suivi.enums.TypeConstante;
import com.proxymed.suivi.enums.TypeVisiteSuivi;
import com.proxymed.suivi.service.ConstanteVisiteService;
import com.proxymed.suivi.service.TraitementVisiteService;
import com.proxymed.suivi.service.VisiteSuiviService;
import com.proxymed.suivi.service.model.ConstanteVisiteModel;
import com.proxymed.suivi.service.model.TraitementVisiteModel;
import com.proxymed.suivi.service.model.VisiteSuiviModel;
import com.proxymed.support.FabriqueBadge;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Services de la Fiche 2 dans le service fusionne, sur la base de test : ils travaillent sur les
 * patients et les medecins de la Fiche 1, et la suppression d'un medecin rattache a une visite de
 * suivi est refusee en 409 (et non en erreur interne).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(FabriqueBadge.class)
@Transactional
class ServicesVisiteSuiviIntegrationTest {

    /** Valeurs normales (aucune alerte) des 8 constantes du creneau H0, exigees pour terminer. */
    private static final Map<TypeConstante, String> CONSTANTES_NORMALES = Map.of(
            TypeConstante.TA, "130", TypeConstante.FC, "75", TypeConstante.FR, "16", TypeConstante.SPO2, "97",
            TypeConstante.TEMPERATURE, "37", TypeConstante.GLYCEMIE, "1.0", TypeConstante.EVA, "2",
            TypeConstante.GLASGOW, "15");

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private FabriqueBadge fabriqueBadge;
    @Autowired
    private PatientRepository patientRepository;
    @Autowired
    private MedecinRepository medecinRepository;
    @Autowired
    private VisiteSuiviService visiteSuiviService;
    @Autowired
    private ConstanteVisiteService constanteVisiteService;
    @Autowired
    private TraitementVisiteService traitementVisiteService;

    private Patient patient;
    private Medecin junior;
    private Medecin senior;

    @BeforeEach
    void setUp() {
        patient = patientRepository.save(Patient.builder()
                .numeroDossierProxymed("PXM-SUIVI-" + System.nanoTime())
                .nomComplet("Fatou Sow")
                .dateNaissance(LocalDate.now().minusYears(72))
                .sexe(Sexe.F)
                .build());
        junior = medecinRepository.save(medecin(RoleMedecin.JUNIOR, null));
        senior = medecinRepository.save(medecin(RoleMedecin.SENIOR, "+221 77 640 12 30"));
    }

    @Test
    void cycleDeVie_brouillon_constantes_traitement_terminer_viser() {
        VisiteSuiviModel brouillon = visiteSuiviService.creerBrouillon(VisiteSuiviModel.builder()
                .patient(PatientModel.builder().id(patient.getId()).build())
                .medecinJunior(MedecinModel.builder().id(junior.getId()).build())
                .medecinSenior(MedecinModel.builder().id(senior.getId()).build())
                .build());
        assertThat(brouillon.numeroVisite()).isEqualTo(1);
        assertThat(brouillon.statut()).isEqualTo(StatutVisite.BROUILLON);
        assertThat(brouillon.patient().numeroDossierProxymed()).isEqualTo(patient.getNumeroDossierProxymed());
        assertThat(brouillon.patient().age()).isEqualTo(72);
        assertThat(brouillon.medecinSenior().telephone()).isEqualTo("+221 77 640 12 30");

        UUID visiteId = brouillon.id();
        CONSTANTES_NORMALES.forEach((type, valeur) -> constanteVisiteService.enregistrer(visiteId, ConstanteVisiteModel.builder()
                .type(type)
                .creneau(CreneauMesure.H0)
                .valeur(new BigDecimal(valeur))
                .valeurDiastolique(type == TypeConstante.TA ? new BigDecimal("80") : null)
                .build()));
        traitementVisiteService.ajouter(visiteId, TraitementVisiteModel.builder().medicament("Amlodipine").build());
        visiteSuiviService.mettreAJour(visiteId, VisiteSuiviModel.builder()
                .typeVisite(TypeVisiteSuivi.PROGRAMMEE)
                .contactSenior("Dr Diop")
                .heureDepart(LocalTime.of(23, 59))
                .etatGeneral(EtatGeneral.BON)
                .observanceTraitement(ObservanceTraitement.BONNE)
                .situationSociale(SituationSocialeSuivi.STABLE)
                .decision(DecisionVisite.PATIENT_STABLE_SUIVI_PROGRAMME)
                .resumeClinique("Patient stable")
                .build());

        VisiteSuiviModel terminee = visiteSuiviService.terminer(visiteId);
        assertThat(terminee.statut()).isEqualTo(StatutVisite.TERMINEE);
        assertThat(terminee.alerteDeclenchee()).isFalse();
        assertThat(terminee.traitements()).singleElement()
                .satisfies(traitement -> assertThat(traitement.medicament()).isEqualTo("Amlodipine"));
        assertThat(visiteSuiviService.findEnAttenteVisa()).extracting(VisiteSuiviModel::id).contains(visiteId);

        VisiteSuiviModel visee = visiteSuiviService.viser(visiteId);
        assertThat(visee.statut()).isEqualTo(StatutVisite.VISEE);
        assertThat(visee.dateVisaSenior()).isNotNull();
    }

    @Test
    void terminer_ficheIncomplete_chaqueManquementListeEnDetails() {
        UUID visiteId = visiteSuiviService.creerVisiteVierge(patient.getId()).id();

        assertThatThrownBy(() -> visiteSuiviService.terminer(visiteId))
                .isInstanceOf(RegleGestionException.class)
                .satisfies(ex -> assertThat(((RegleGestionException) ex).getDetails())
                        .anyMatch(detail -> detail.startsWith("medecinSenior"))
                        .anyMatch(detail -> detail.startsWith("constantes")));
    }

    @Test
    void suppressionDUnMedecinRattacheAUneVisiteDeSuivi_refuseeEn409() throws Exception {
        visiteSuiviService.creerBrouillon(VisiteSuiviModel.builder()
                .patient(PatientModel.builder().id(patient.getId()).build())
                .medecinJunior(MedecinModel.builder().id(junior.getId()).build())
                .medecinSenior(MedecinModel.builder().id(senior.getId()).build())
                .build());

        mockMvc.perform(delete("/api/medecins/{id}", senior.getId())
                        .header(HttpHeaders.AUTHORIZATION, fabriqueBadge.bearer("ADMIN")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.erreur").value("Medecin rattache"))
                .andExpect(jsonPath("$.message").value(
                        "Impossible de supprimer ce medecin : il est rattache a au moins une visite de suivi"));
        assertThat(medecinRepository.existsById(senior.getId())).isTrue();
    }

    private static Medecin medecin(RoleMedecin role, String telephone) {
        return Medecin.builder()
                .nom("Diop")
                .prenom("Aminata")
                .numeroOrdre("ONMS-" + System.nanoTime())
                .role(role)
                .telephone(telephone)
                .build();
    }
}
