package com.proxymed.suivi.service;

import com.proxymed.service.model.PatientModel;
import com.proxymed.suivi.service.model.VisiteSuiviModel;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Texte du QR code de la Fiche 2 (type FICHE_2_SUIVI ; format fige pour les fiches deja imprimees).
 * La lecture de ce texte (import des fiches scannees) est testee avec son lecteur.
 */
class GenerateurContenuQrSuiviTest {

    private static final String PATIENT = "6f1c2a3b-4d5e-4f60-8a71-92b3c4d5e6f7";
    private static final String VISITE = "0a1b2c3d-4e5f-4a6b-9c7d-8e9f0a1b2c3d";

    private final GenerateurContenuQrSuivi generateur = new GenerateurContenuQrSuivi();

    @Test
    void construire_produitLeJsonAttendu() {
        VisiteSuiviModel visite = VisiteSuiviModel.builder()
                .id(UUID.fromString(VISITE))
                .patient(PatientModel.builder().id(UUID.fromString(PATIENT)).build())
                .build();

        assertThat(generateur.construire(visite)).isEqualTo(
                "{\"type\":\"FICHE_2_SUIVI\",\"patientId\":\"" + PATIENT + "\",\"visiteId\":\"" + VISITE + "\"}");
    }

    @Test
    void construire_exigeLIdDuPatientEtDeLaVisite() {
        assertThatThrownBy(() -> generateur.construire(VisiteSuiviModel.builder()
                .id(UUID.randomUUID()).patient(PatientModel.builder().build()).build()))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> generateur.construire(VisiteSuiviModel.builder()
                .patient(PatientModel.builder().id(UUID.randomUUID()).build()).build()))
                .isInstanceOf(NullPointerException.class);
    }
}
