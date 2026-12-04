package com.proxymed.integration;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Changelogs 014 a 016 (fusion de la Fiche 2) : les tables de la visite de suivi existent, pointent
 * vers les patients et les medecins de la Fiche 1, et les contraintes de la Fiche 2 sont tenues
 * par la base (numero de visite unique par patient, une mesure par type et creneau, une seule
 * fiche signee par visite).
 */
@SpringBootTest
@Transactional
class MigrationFusionFiche2IntegrationTest {

    private static final String INSERT_VISITE = "INSERT INTO visite_suivi (id, patient_id, numero_visite, "
            + "medecin_junior_id, medecin_senior_id, date_creation, date_mise_a_jour) "
            + "VALUES (?, ?, ?, ?, ?, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)";

    @Autowired
    private JdbcTemplate jdbc;

    private UUID patientId;
    private UUID visiteId;

    @BeforeEach
    void setUp() {
        patientId = UUID.randomUUID();
        jdbc.update("INSERT INTO patient (id, numero_dossier_proxymed, nom_complet, date_naissance, sexe) "
                + "VALUES (?, ?, 'Patient Suivi', DATE '1950-01-01', 'F')", patientId, "DOS-" + System.nanoTime());
        // Visite vierge, comme a l'impression : ni junior ni senior.
        visiteId = UUID.randomUUID();
        jdbc.update(INSERT_VISITE, visiteId, patientId, 1, null, null);
    }

    @Test
    void medecin_telephoneFacultatifEtEnregistre() {
        Long sansTelephone = insererMedecin("JUNIOR", null);
        Long avecTelephone = insererMedecin("SENIOR", "+221 77 640 12 30");

        assertThat(jdbc.queryForObject("SELECT telephone FROM medecin WHERE id = ?", String.class, sansTelephone)).isNull();
        assertThat(jdbc.queryForObject("SELECT telephone FROM medecin WHERE id = ?", String.class, avecTelephone))
                .isEqualTo("+221 77 640 12 30");
    }

    @Test
    void visiteVierge_sansMedecins_statutBrouillonParDefaut() {
        assertThat(jdbc.queryForObject("SELECT statut FROM visite_suivi WHERE id = ?", String.class, visiteId))
                .isEqualTo("BROUILLON");
        assertThat(jdbc.queryForObject("SELECT medecin_junior_id FROM visite_suivi WHERE id = ?", Long.class, visiteId)).isNull();
        assertThat(jdbc.queryForObject("SELECT medecin_senior_id FROM visite_suivi WHERE id = ?", Long.class, visiteId)).isNull();
    }

    @Test
    void visite_pointeVersLesMedecinsDeLaFiche1() {
        Long junior = insererMedecin("JUNIOR", null);
        Long senior = insererMedecin("SENIOR", null);
        UUID visiteAttribuee = UUID.randomUUID();

        jdbc.update(INSERT_VISITE, visiteAttribuee, patientId, 2, junior, senior);

        assertThat(jdbc.queryForObject("SELECT medecin_senior_id FROM visite_suivi WHERE id = ?", Long.class, visiteAttribuee))
                .isEqualTo(senior);
    }

    @Test
    void visite_patientOuMedecinInconnu_refuse() {
        assertThatThrownBy(() -> jdbc.update(INSERT_VISITE, UUID.randomUUID(), UUID.randomUUID(), 1, null, null))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbc.update(INSERT_VISITE, UUID.randomUUID(), patientId, 2, null, -1L))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void numeroDeVisite_uniqueParPatient() {
        assertThatThrownBy(() -> jdbc.update(INSERT_VISITE, UUID.randomUUID(), patientId, 1, null, null))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void sectionsAChoixMultiples_rattacheesALaVisite() {
        jdbc.update("INSERT INTO visite_signe_alerte_clinique (visite_id, signe) VALUES (?, 'DOULEUR_THORACIQUE')", visiteId);
        jdbc.update("INSERT INTO visite_evenement_intercurrent (visite_id, evenement) VALUES (?, 'CHUTE')", visiteId);
        jdbc.update("INSERT INTO visite_theme_aborde (visite_id, theme) VALUES (?, 'ALIMENTATION')", visiteId);

        assertThatThrownBy(() -> jdbc.update(
                "INSERT INTO visite_signe_alerte_clinique (visite_id, signe) VALUES (?, 'DOULEUR_THORACIQUE')", visiteId))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbc.update(
                "INSERT INTO visite_theme_aborde (visite_id, theme) VALUES (?, 'ALIMENTATION')", UUID.randomUUID()))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void constante_uneSeuleMesureParTypeEtCreneau() {
        String insert = "INSERT INTO constante_visite (visite_id, type, creneau, valeur, valeur_diastolique) VALUES (?, ?, ?, ?, ?)";
        jdbc.update(insert, visiteId, "TENSION", "MATIN", 135, 85);
        jdbc.update(insert, visiteId, "TENSION", "SOIR", 128, 80);

        assertThatThrownBy(() -> jdbc.update(insert, visiteId, "TENSION", "MATIN", 140, 90))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM constante_visite WHERE visite_id = ?", Integer.class, visiteId))
                .isEqualTo(2);
    }

    @Test
    void traitement_rattacheAUneVisiteExistante() {
        jdbc.update("INSERT INTO traitement_visite (visite_id, medicament, posologie) VALUES (?, 'Amlodipine', '5 mg/j')", visiteId);

        assertThat(jdbc.queryForObject("SELECT medicament FROM traitement_visite WHERE visite_id = ?", String.class, visiteId))
                .isEqualTo("Amlodipine");
        assertThatThrownBy(() -> jdbc.update(
                "INSERT INTO traitement_visite (visite_id, medicament) VALUES (?, 'Metformine')", UUID.randomUUID()))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void ficheSigneeSuivi_uneSeuleParVisite_distincteDeLaFicheSigneeFiche1() {
        insererFicheSigneeSuivi(visiteId);

        assertThatThrownBy(() -> insererFicheSigneeSuivi(visiteId))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> insererFicheSigneeSuivi(UUID.randomUUID()))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM fiche_signee", Integer.class)).isZero();
    }

    private Long insererMedecin(String role, String telephone) {
        String numeroOrdre = "ONMS-" + System.nanoTime();
        jdbc.update("INSERT INTO medecin (nom, prenom, numero_ordre, role, telephone) VALUES ('Diop', 'Aminata', ?, ?, ?)",
                numeroOrdre, role, telephone);
        return jdbc.queryForObject("SELECT id FROM medecin WHERE numero_ordre = ?", Long.class, numeroOrdre);
    }

    private void insererFicheSigneeSuivi(UUID visite) {
        jdbc.update("INSERT INTO fiche_signee_suivi (id, visite_id, nom_fichier, type_contenu, taille_octets, date_import, contenu) "
                + "VALUES (?, ?, 'scan.pdf', 'application/pdf', 1, CURRENT_TIMESTAMP, X'25')", UUID.randomUUID(), visite);
    }
}
