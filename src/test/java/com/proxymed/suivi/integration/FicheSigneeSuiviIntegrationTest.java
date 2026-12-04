package com.proxymed.suivi.integration;

import com.proxymed.entity.Patient;
import com.proxymed.enums.Sexe;
import com.proxymed.repository.PatientRepository;
import com.proxymed.suivi.entity.FicheSigneeSuivi;
import com.proxymed.suivi.entity.VisiteSuivi;
import com.proxymed.suivi.repository.FicheSigneeSuiviRepository;
import com.proxymed.suivi.repository.VisiteSuiviRepository;
import com.proxymed.support.BadgeMedecinParDefaut;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Consultation des fiches signees de la Fiche 2 par le medecin senior : liste du dossier patient
 * (nouveau chemin fiches-signees-suivi, distinct de celui de la Fiche 1) et telechargement.
 * Les fiches sont posees directement en base : l'import par QR code arrive dans une tranche suivante.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(BadgeMedecinParDefaut.class)
@Transactional
class FicheSigneeSuiviIntegrationTest {

    private static final byte[] PDF = "%PDF-1.4 fiche de suivi".getBytes(StandardCharsets.US_ASCII);

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private PatientRepository patientRepository;
    @Autowired
    private VisiteSuiviRepository visiteSuiviRepository;
    @Autowired
    private FicheSigneeSuiviRepository ficheSigneeSuiviRepository;

    private Patient patient;
    private VisiteSuivi visite;
    private FicheSigneeSuivi fiche;

    @BeforeEach
    void setUp() {
        patient = patientRepository.save(Patient.builder()
                .numeroDossierProxymed("PXM-SUIVI-" + System.nanoTime())
                .nomComplet("Fatou Sow")
                .dateNaissance(LocalDate.of(1954, 3, 12))
                .sexe(Sexe.F)
                .build());
        visite = visiteSuiviRepository.save(VisiteSuivi.builder()
                .patient(patient)
                .numeroVisite(1)
                .dateCreation(Instant.now())
                .dateMiseAJour(Instant.now())
                .build());
        fiche = ficheSigneeSuiviRepository.save(FicheSigneeSuivi.builder()
                .visite(visite)
                .nomFichier("fiche-visite-été.pdf")
                .typeContenu("application/pdf")
                .tailleOctets(PDF.length)
                .dateImport(Instant.now())
                .contenu(PDF)
                .build());
    }

    @Test
    void liste_duDossierPatient_metadonneesSansContenu() throws Exception {
        mockMvc.perform(get("/api/patients/{id}/fiches-signees-suivi", patient.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id", is(fiche.getId().toString())))
                .andExpect(jsonPath("$[0].patientId", is(patient.getId().toString())))
                .andExpect(jsonPath("$[0].visiteId", is(visite.getId().toString())))
                .andExpect(jsonPath("$[0].numeroVisite", is(1)))
                .andExpect(jsonPath("$[0].nomFichier", is("fiche-visite-été.pdf")))
                .andExpect(jsonPath("$[0].tailleOctets", is(PDF.length)))
                .andExpect(jsonPath("$[0].contenu").doesNotExist());
    }

    @Test
    void ancienChemin_resteCeluiDesFichesDeLaFiche1() throws Exception {
        mockMvc.perform(get("/api/patients/{id}/fiches-signees", patient.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void liste_404_siPatientIntrouvable() throws Exception {
        mockMvc.perform(get("/api/patients/{id}/fiches-signees-suivi", UUID.randomUUID()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message", containsString("Patient introuvable")));
    }

    @Test
    void telechargement_renvoieLePdfAvecSonNom() throws Exception {
        mockMvc.perform(get("/api/visites/{id}/fiche-signee", visite.getId()).accept(MediaType.APPLICATION_PDF))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(content().bytes(PDF))
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION,
                        containsString("filename*=UTF-8''fiche-visite-%C3%A9t%C3%A9.pdf")));
    }

    @Test
    void telechargement_404EnJson_memeSiLeClientDemandeUnPdf() throws Exception {
        mockMvc.perform(get("/api/visites/{id}/fiche-signee", UUID.randomUUID()).accept(MediaType.APPLICATION_PDF))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.message", containsString("Visite introuvable")));

        ficheSigneeSuiviRepository.delete(fiche);
        mockMvc.perform(get("/api/visites/{id}/fiche-signee", visite.getId()).accept(MediaType.APPLICATION_PDF))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message", containsString("Aucune fiche signee")))
                .andExpect(jsonPath("$.details", hasSize(0)));
    }
}
