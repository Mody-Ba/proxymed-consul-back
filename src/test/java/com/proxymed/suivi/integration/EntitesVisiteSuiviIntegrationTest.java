package com.proxymed.suivi.integration;

import com.proxymed.entity.Medecin;
import com.proxymed.entity.Patient;
import com.proxymed.enums.RoleMedecin;
import com.proxymed.enums.Sexe;
import com.proxymed.repository.MedecinRepository;
import com.proxymed.repository.PatientRepository;
import com.proxymed.service.MedecinService;
import com.proxymed.service.model.MedecinModel;
import com.proxymed.service.model.MedecinResponse;
import com.proxymed.suivi.entity.ConstanteVisite;
import com.proxymed.suivi.entity.FicheSigneeSuivi;
import com.proxymed.suivi.entity.TraitementVisite;
import com.proxymed.suivi.entity.VisiteSuivi;
import com.proxymed.suivi.enums.ComprehensionPatient;
import com.proxymed.suivi.enums.CreneauMesure;
import com.proxymed.suivi.enums.DecisionVisite;
import com.proxymed.suivi.enums.EtatGeneral;
import com.proxymed.suivi.enums.EvenementIntercurrent;
import com.proxymed.suivi.enums.MoyenTransmission;
import com.proxymed.suivi.enums.ObservanceTraitement;
import com.proxymed.suivi.enums.SignatairePatient;
import com.proxymed.suivi.enums.SigneAlerteClinique;
import com.proxymed.suivi.enums.SituationSocialeSuivi;
import com.proxymed.suivi.enums.StatutPlanPrevention;
import com.proxymed.suivi.enums.StatutVisite;
import com.proxymed.suivi.enums.ThemeEducation;
import com.proxymed.suivi.enums.TypeConstante;
import com.proxymed.suivi.enums.TypeVisiteSuivi;
import com.proxymed.suivi.repository.ConstanteVisiteRepository;
import com.proxymed.suivi.repository.FicheSigneeSuiviRepository;
import com.proxymed.suivi.repository.FicheSigneeSuiviResume;
import com.proxymed.suivi.repository.TraitementVisiteRepository;
import com.proxymed.suivi.repository.VisiteSuiviRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.lang.reflect.RecordComponent;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Fusion de la Fiche 2 : les entites de la visite de suivi correspondent au schema des changelogs
 * 014 a 016 (chaque champ est ecrit puis relu depuis la base, apres flush et vidage du contexte),
 * pointent vers le patient et les medecins de la Fiche 1, et les requetes des depots fonctionnent.
 */
@SpringBootTest
@Transactional
class EntitesVisiteSuiviIntegrationTest {

    private static final Instant MAINTENANT = Instant.now().truncatedTo(ChronoUnit.SECONDS);

    @Autowired
    private EntityManager entityManager;
    @Autowired
    private PatientRepository patientRepository;
    @Autowired
    private MedecinRepository medecinRepository;
    @Autowired
    private MedecinService medecinService;
    @Autowired
    private VisiteSuiviRepository visiteSuiviRepository;
    @Autowired
    private ConstanteVisiteRepository constanteVisiteRepository;
    @Autowired
    private TraitementVisiteRepository traitementVisiteRepository;
    @Autowired
    private FicheSigneeSuiviRepository ficheSigneeSuiviRepository;

    private Patient patient;
    private Medecin junior;
    private Medecin senior;

    @BeforeEach
    void setUp() {
        patient = patientRepository.save(Patient.builder()
                .numeroDossierProxymed("PXM-SUIVI-" + System.nanoTime())
                .nomComplet("Fatou Sow")
                .dateNaissance(LocalDate.of(1954, 3, 12))
                .sexe(Sexe.F)
                .build());
        junior = medecinRepository.save(medecin(RoleMedecin.JUNIOR, null));
        senior = medecinRepository.save(medecin(RoleMedecin.SENIOR, "+221 77 640 12 30"));
    }

    @Test
    void visiteComplete_tousLesChampsRelusDepuisLaBase() {
        VisiteSuivi visite = visiteSuiviRepository.save(visiteComplete(1));
        viderContexte();

        VisiteSuivi relue = visiteSuiviRepository.findById(visite.getId()).orElseThrow();
        assertThat(relue.getPatient().getId()).isEqualTo(patient.getId());
        assertThat(relue.getPatient().getNumeroDossierProxymed()).isEqualTo(patient.getNumeroDossierProxymed());
        assertThat(relue.getMedecinJunior().getId()).isEqualTo(junior.getId());
        assertThat(relue.getMedecinSenior().getTelephone()).isEqualTo("+221 77 640 12 30");
        assertThat(relue)
                .usingRecursiveComparison()
                .ignoringFields("patient", "medecinJunior", "medecinSenior", "constantes", "traitements")
                .ignoringCollectionOrder()
                .isEqualTo(visite);
    }

    @Test
    void visiteVierge_sansMedecins_brouillonParDefaut() {
        VisiteSuivi visite = visiteSuiviRepository.save(VisiteSuivi.builder()
                .patient(patient)
                .numeroVisite(1)
                .dateCreation(MAINTENANT)
                .dateMiseAJour(MAINTENANT)
                .build());
        viderContexte();

        VisiteSuivi relue = visiteSuiviRepository.findById(visite.getId()).orElseThrow();
        assertThat(relue.getStatut()).isEqualTo(StatutVisite.BROUILLON);
        assertThat(relue.getMedecinJunior()).isNull();
        assertThat(relue.getMedecinSenior()).isNull();
        assertThat(relue.getSignesAlerteCliniques()).isEmpty();
    }

    @Test
    void requetesDuDepotDesVisites() {
        VisiteSuivi premiere = visiteComplete(1);
        premiere.setStatut(StatutVisite.TERMINEE);
        premiere.setDateSignatureJunior(MAINTENANT.minusSeconds(60));
        VisiteSuivi deuxieme = visiteComplete(2);
        deuxieme.setStatut(StatutVisite.TERMINEE);
        deuxieme.setDateSignatureJunior(MAINTENANT.minusSeconds(3600));
        visiteSuiviRepository.saveAll(List.of(premiere, deuxieme));
        viderContexte();

        assertThat(visiteSuiviRepository.countByPatientId(patient.getId())).isEqualTo(2);
        assertThat(visiteSuiviRepository.findByPatientIdOrderByNumeroVisiteDesc(patient.getId()))
                .extracting(VisiteSuivi::getNumeroVisite).containsExactly(2, 1);
        assertThat(visiteSuiviRepository.findByStatutOrderByDateSignatureJuniorAsc(StatutVisite.TERMINEE))
                .extracting(VisiteSuivi::getNumeroVisite).containsExactly(2, 1);
        assertThat(visiteSuiviRepository.findByStatutOrderByDateSignatureJuniorAsc(StatutVisite.VISEE)).isEmpty();
    }

    @Test
    void constantesEtTraitements_rattachesALaVisite() {
        VisiteSuivi visite = visiteSuiviRepository.save(visiteComplete(1));
        constanteVisiteRepository.save(ConstanteVisite.builder()
                .visite(visite)
                .type(TypeConstante.TA)
                .creneau(CreneauMesure.H0)
                .valeur(new BigDecimal("150.00"))
                .valeurDiastolique(new BigDecimal("95.00"))
                .heureMesure(LocalTime.of(9, 5))
                .build());
        traitementVisiteRepository.save(TraitementVisite.builder()
                .visite(visite)
                .medicament("Amlodipine")
                .posologie("5 mg/j")
                .voie("Orale")
                .observant(false)
                .probleme(true)
                .problemePrecision("Oublis frequents")
                .build());
        viderContexte();

        ConstanteVisite constante = constanteVisiteRepository
                .findByVisiteIdAndTypeAndCreneau(visite.getId(), TypeConstante.TA, CreneauMesure.H0).orElseThrow();
        assertThat(constante.getValeur()).isEqualByComparingTo("150");
        assertThat(constante.getValeurDiastolique()).isEqualByComparingTo("95");
        assertThat(constante.getHeureMesure()).isEqualTo(LocalTime.of(9, 5));
        assertThat(constanteVisiteRepository
                .findByVisiteIdAndTypeAndCreneau(visite.getId(), TypeConstante.TA, CreneauMesure.H_PLUS_1)).isEmpty();

        VisiteSuivi relue = visiteSuiviRepository.findById(visite.getId()).orElseThrow();
        assertThat(relue.getConstantes()).hasSize(1);
        assertThat(relue.getTraitements()).singleElement().satisfies(traitement -> {
            assertThat(traitement.getMedicament()).isEqualTo("Amlodipine");
            assertThat(traitement.getObservant()).isFalse();
            assertThat(traitement.getProblemePrecision()).isEqualTo("Oublis frequents");
        });
    }

    @Test
    void ficheSigneeSuivi_enregistreeEtResumeeSansContenu() {
        VisiteSuivi visite = visiteSuiviRepository.save(visiteComplete(1));
        FicheSigneeSuivi fiche = ficheSigneeSuiviRepository.save(FicheSigneeSuivi.builder()
                .visite(visite)
                .nomFichier("visite-1.pdf")
                .typeContenu("application/pdf")
                .tailleOctets(3)
                .dateImport(MAINTENANT)
                .contenu(new byte[]{0x25, 0x50, 0x44})
                .build());
        viderContexte();

        assertThat(ficheSigneeSuiviRepository.existsByVisite_Id(visite.getId())).isTrue();
        assertThat(ficheSigneeSuiviRepository.existsByVisite_Id(UUID.randomUUID())).isFalse();
        assertThat(ficheSigneeSuiviRepository.findByVisite_Id(visite.getId()).orElseThrow().getContenu())
                .containsExactly(0x25, 0x50, 0x44);

        List<FicheSigneeSuiviResume> resumes = ficheSigneeSuiviRepository.findResumesByPatientId(patient.getId());
        assertThat(resumes).singleElement().satisfies(resume -> {
            assertThat(resume.getId()).isEqualTo(fiche.getId());
            assertThat(resume.getVisiteId()).isEqualTo(visite.getId());
            assertThat(resume.getPatientId()).isEqualTo(patient.getId());
            assertThat(resume.getNumeroVisite()).isEqualTo(1);
            assertThat(resume.getNomFichier()).isEqualTo("visite-1.pdf");
            assertThat(resume.getTailleOctets()).isEqualTo(3);
            assertThat(resume.getDateImport()).isEqualTo(MAINTENANT);
        });
    }

    @Test
    void telephoneDuMedecin_conserveParLaMiseAJourDeLaFiche1_etNonExpose() {
        medecinService.update(senior.getId(), MedecinModel.builder()
                .nom("Diop")
                .prenom("Aminata")
                .numeroOrdre(senior.getNumeroOrdre())
                .role(RoleMedecin.SENIOR)
                .build());
        viderContexte();

        assertThat(medecinRepository.findById(senior.getId()).orElseThrow().getTelephone())
                .isEqualTo("+221 77 640 12 30");
        assertThat(Arrays.stream(MedecinResponse.class.getRecordComponents()).map(RecordComponent::getName))
                .doesNotContain("telephone");
    }

    private VisiteSuivi visiteComplete(int numero) {
        return VisiteSuivi.builder()
                .patient(patient)
                .numeroVisite(numero)
                .dateVisite(LocalDate.of(2026, 11, 20))
                .heureArrivee(LocalTime.of(9, 0))
                .heureDepart(LocalTime.of(10, 15))
                .adresseVisite("Villa 124, Cite Soprim")
                .medecinJunior(junior)
                .medecinSenior(senior)
                .contactSenior("Dr Diop")
                .contactSeniorJoignable(true)
                .typeVisite(TypeVisiteSuivi.CONTROLE_POST_ALERTE)
                .statut(StatutVisite.BROUILLON)
                .signesAlerteCliniques(Set.of(SigneAlerteClinique.DOULEUR_THORACIQUE, SigneAlerteClinique.DETRESSE_RESPIRATOIRE))
                .heureAppelSenior(LocalTime.of(9, 20))
                .heureReponseSenior(LocalTime.of(9, 25))
                .decisionAppelSenior("Surveillance rapprochee")
                .etatGeneral(EtatGeneral.ALTERE)
                .etatGeneralPrecision("Asthenie")
                .plaintePrincipale("Cephalees")
                .evenementsIntercurrents(Set.of(EvenementIntercurrent.CHUTE_ACCIDENT))
                .evenementsPrecision("Chute sans gravite")
                .examenCardiovasculaire("RAS")
                .examenRespiratoire("RAS")
                .examenNeurologique("RAS")
                .examenDigestifAutre("RAS")
                .examenCutane("RAS")
                .observanceTraitement(ObservanceTraitement.PARTIELLE)
                .raisonsNonObservance("Oublis")
                .themesAbordes(Set.of(ThemeEducation.GESTION_MEDICAMENTS, ThemeEducation.AUTRES))
                .themesAutresPrecision("Sommeil")
                .comprehensionPatient(ComprehensionPatient.PARTIELLE)
                .statutPlanPrevention(StatutPlanPrevention.A_REVISER_PAR_SENIOR)
                .situationSociale(SituationSocialeSuivi.DETERIOREE)
                .problemesSociaux("Isolement")
                .signalementDass(true)
                .heureContactDass(LocalTime.of(11, 0))
                .decision(DecisionVisite.SUIVI_RENFORCE)
                .resumeClinique("Patient a revoir sous 15 jours")
                .dateEnvoiCompteRendu(LocalDateTime.of(2026, 11, 20, 12, 0))
                .moyenTransmission(MoyenTransmission.DMI)
                .prochaineVisiteDate(LocalDate.of(2026, 12, 5))
                .dateSignatureJunior(MAINTENANT)
                .dateVisaSenior(MAINTENANT)
                .dateSignaturePatient(MAINTENANT)
                .signatairePatient(SignatairePatient.AIDANT)
                .dateSaisieDmi(LocalDate.of(2026, 11, 21))
                .saisieDmiPar("Secretariat")
                .dateCreation(MAINTENANT)
                .dateMiseAJour(MAINTENANT)
                .build();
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

    private void viderContexte() {
        entityManager.flush();
        entityManager.clear();
    }
}
