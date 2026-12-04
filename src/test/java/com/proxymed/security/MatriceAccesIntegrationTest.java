package com.proxymed.security;

import com.proxymed.entity.ConsultationInitiale;
import com.proxymed.entity.DemandeConsultation;
import com.proxymed.entity.FicheSignee;
import com.proxymed.entity.Medecin;
import com.proxymed.entity.Patient;
import com.proxymed.enums.CouvertureSociale;
import com.proxymed.enums.RoleMedecin;
import com.proxymed.enums.Sexe;
import com.proxymed.enums.StatutConsultation;
import com.proxymed.enums.StatutDemandeConsultation;
import com.proxymed.enums.StatutFicheSignee;
import com.proxymed.enums.TypeVisite;
import com.proxymed.repository.ConsultationRepository;
import com.proxymed.repository.DemandeConsultationRepository;
import com.proxymed.repository.FicheSigneeRepository;
import com.proxymed.repository.MedecinRepository;
import com.proxymed.repository.PatientRepository;
import com.proxymed.support.FabriqueBadge;
import com.proxymed.suivi.entity.ConstanteVisite;
import com.proxymed.suivi.entity.FicheSigneeSuivi;
import com.proxymed.suivi.entity.TraitementVisite;
import com.proxymed.suivi.entity.VisiteSuivi;
import com.proxymed.suivi.enums.CreneauMesure;
import com.proxymed.suivi.enums.StatutVisite;
import com.proxymed.suivi.enums.TypeConstante;
import com.proxymed.suivi.repository.ConstanteVisiteRepository;
import com.proxymed.suivi.repository.FicheSigneeSuiviRepository;
import com.proxymed.suivi.repository.TraitementVisiteRepository;
import com.proxymed.suivi.repository.VisiteSuiviRepository;
import com.proxymed.support.PdfDeTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.AbstractMockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

/**
 * Matrice role x endpoint : pour chaque endpoint et chaque appelant (ADMIN, MEDECIN_JUNIOR,
 * MEDECIN_SENIOR, UTILISATEUR, sans badge), le statut attendu. Un role autorise obtient un 2xx (ou
 * le code metier indique), un role non autorise 403, un appel sans badge 401. Le junior n'est
 * autorise nulle part. Chaque cas tourne dans sa propre transaction, annulee a la fin.
 * Fiche 2 fusionnee (visites de suivi) : SENIOR seul pour les donnees medicales, ADMIN seul pour
 * l'impression en lot et l'import des fiches signees du suivi.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(FabriqueBadge.class)
@Transactional
class MatriceAccesIntegrationTest {

    private static final String ADMIN = "ADMIN";
    private static final String JUNIOR = "MEDECIN_JUNIOR";
    private static final String SENIOR = "MEDECIN_SENIOR";
    private static final String UTILISATEUR = "UTILISATEUR";
    private static final String SANS_BADGE = "SANS_BADGE";
    private static final List<String> APPELANTS = List.of(ADMIN, JUNIOR, SENIOR, UTILISATEUR, SANS_BADGE);

    /** Statut attendu pour un role autorise : n'importe quel 2xx. */
    private static final int SUCCES = 0;

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private FabriqueBadge fabriqueBadge;
    @Autowired
    private PatientRepository patientRepository;
    @Autowired
    private MedecinRepository medecinRepository;
    @Autowired
    private ConsultationRepository consultationRepository;
    @Autowired
    private FicheSigneeRepository ficheSigneeRepository;
    @Autowired
    private DemandeConsultationRepository demandeConsultationRepository;
    @Autowired
    private VisiteSuiviRepository visiteSuiviRepository;
    @Autowired
    private ConstanteVisiteRepository constanteVisiteRepository;
    @Autowired
    private TraitementVisiteRepository traitementVisiteRepository;
    @Autowired
    private FicheSigneeSuiviRepository ficheSigneeSuiviRepository;

    private UUID patientId;
    private UUID visiteBrouillon;
    private UUID visiteVisee;
    private UUID visiteEnAttente;
    private UUID visiteARenvoyer;
    private Long medecinId;
    private UUID demandeId;
    private String numeroDossier;
    private Long seniorId;
    private Long juniorId;
    private UUID suiviBrouillon;
    private UUID suiviTerminee;
    private Long constanteId;
    private Long traitementId;

    /**
     * Une ligne de la matrice : la requete (construite sur les donnees du test), les roles autorises
     * et le statut qu'ils obtiennent.
     */
    private record Ligne(String nom, Function<MatriceAccesIntegrationTest, AbstractMockHttpServletRequestBuilder<?>> requete,
                         Set<String> autorises, int statutAutorise) {
        @Override
        public String toString() {
            return nom;
        }
    }

    private static Stream<Ligne> lignes() {
        return Stream.of(
                // --- Donnees medicales : SENIOR seul ---
                new Ligne("GET /api/consultations", t -> get("/api/consultations"), Set.of(SENIOR), SUCCES),
                new Ligne("GET /api/consultations/en-attente-dass", t -> get("/api/consultations/en-attente-dass"),
                        Set.of(SENIOR), SUCCES),
                new Ligne("GET /api/consultations/{id}", t -> get("/api/consultations/" + t.visiteBrouillon),
                        Set.of(SENIOR), SUCCES),
                new Ligne("GET /api/consultations/{id}/pdf", t -> get("/api/consultations/" + t.visiteBrouillon + "/pdf"),
                        Set.of(SENIOR), SUCCES),
                new Ligne("POST /api/consultations (fermee, 409)", t -> json(post("/api/consultations"), "{}"),
                        Set.of(SENIOR), 409),
                new Ligne("PUT /api/consultations/{id}", t -> json(put("/api/consultations/" + t.visiteBrouillon),
                        "{\"motifPrincipalConsultation\":\"Chute\"}"), Set.of(SENIOR), SUCCES),
                new Ligne("POST /api/consultations/{id}/signer (fiche incomplete, 409)",
                        t -> post("/api/consultations/" + t.visiteBrouillon + "/signer"), Set.of(SENIOR), 409),
                new Ligne("GET /api/consultations/{id}/antecedents-maladies",
                        t -> get("/api/consultations/" + t.visiteBrouillon + "/antecedents-maladies"), Set.of(SENIOR), SUCCES),
                new Ligne("GET /api/consultations/{id}/fiche-signee (scan)",
                        t -> get("/api/consultations/" + t.visiteVisee + "/fiche-signee"), Set.of(SENIOR), SUCCES),
                new Ligne("GET /api/patients/{id}/fiches-signees",
                        t -> get("/api/patients/" + t.patientId + "/fiches-signees"), Set.of(SENIOR), SUCCES),
                new Ligne("GET /api/fiches-signees (a viser)", t -> get("/api/fiches-signees"), Set.of(SENIOR), SUCCES),
                new Ligne("POST /api/fiches-signees/visa", t -> json(post("/api/fiches-signees/visa"),
                        "{\"fiches\":[{\"visiteId\":\"" + t.visiteEnAttente + "\",\"frequenceVisites\":\"MENSUELLE\"}]}"),
                        Set.of(SENIOR), SUCCES),
                new Ligne("POST /api/fiches-signees/renvoi", t -> json(post("/api/fiches-signees/renvoi"),
                        "{\"visiteIds\":[\"" + t.visiteARenvoyer + "\"],\"motif\":\"Scan illisible\"}"), Set.of(SENIOR), SUCCES),
                new Ligne("GET /api/fiches-signees/{id}/rapport",
                        t -> get("/api/fiches-signees/" + t.visiteVisee + "/rapport"), Set.of(SENIOR), SUCCES),
                new Ligne("GET /api/referentiels/structures", t -> get("/api/referentiels/structures"), Set.of(SENIOR), SUCCES),

                // --- Administratif : ADMIN seul ---
                new Ligne("POST /api/fiches-signees/import", t -> multipart("/api/fiches-signees/import")
                        .file(new MockMultipartFile("fichiers", "scan.pdf", "application/pdf", PdfDeTest.pdfAvecQr((String) null))),
                        Set.of(ADMIN), SUCCES),
                new Ligne("POST /api/visites", t -> json(post("/api/visites"),
                        "{\"patientId\":\"" + t.patientId + "\",\"typeVisite\":\"ROUTINE\"}"), Set.of(ADMIN), SUCCES),
                new Ligne("POST /api/visites/impression", t -> json(post("/api/visites/impression"),
                        "{\"fiches\":[{\"patientId\":\"" + t.patientId + "\",\"typeVisite\":\"INITIALE\"}]}"), Set.of(ADMIN), SUCCES),
                new Ligne("POST /api/medecins", t -> json(post("/api/medecins"),
                        "{\"nom\":\"Ndiaye\",\"prenom\":\"Ibou\",\"numeroOrdre\":\"MAT-" + UUID.randomUUID() + "\",\"role\":\"SENIOR\"}"),
                        Set.of(ADMIN), SUCCES),
                new Ligne("PUT /api/medecins/{id}", t -> json(put("/api/medecins/" + t.medecinId),
                        "{\"nom\":\"Ndiaye\",\"prenom\":\"Ibou\",\"numeroOrdre\":\"MAT-" + UUID.randomUUID() + "\",\"role\":\"SENIOR\"}"),
                        Set.of(ADMIN), SUCCES),
                new Ligne("DELETE /api/medecins/{id}", t -> delete("/api/medecins/" + t.medecinId), Set.of(ADMIN), SUCCES),

                // --- Identite et annuaire : SENIOR et ADMIN ---
                new Ligne("GET /api/patients", t -> get("/api/patients"), Set.of(SENIOR, ADMIN), SUCCES),
                new Ligne("GET /api/patients/{id}", t -> get("/api/patients/" + t.patientId), Set.of(SENIOR, ADMIN), SUCCES),
                new Ligne("POST /api/patients", t -> json(post("/api/patients"),
                        "{\"numeroDossierProxymed\":\"DOS-MAT-" + UUID.randomUUID() + "\",\"nomComplet\":\"Coumba Ka\","
                                + "\"dateNaissance\":\"1950-01-01\",\"sexe\":\"F\"}"), Set.of(SENIOR, ADMIN), SUCCES),
                new Ligne("PUT /api/patients/{id}", t -> json(put("/api/patients/" + t.patientId),
                        "{\"numeroDossierProxymed\":\"DOS-MAT-" + UUID.randomUUID() + "\",\"nomComplet\":\"Coumba Ka\","
                                + "\"dateNaissance\":\"1950-01-01\",\"sexe\":\"F\"}"), Set.of(SENIOR, ADMIN), SUCCES),
                new Ligne("GET /api/medecins", t -> get("/api/medecins"), Set.of(SENIOR, ADMIN), SUCCES),

                // --- Demandes de consultation ---
                new Ligne("POST /api/demandes-consultation", t -> json(post("/api/demandes-consultation"),
                        "{\"nomPatient\":\"Awa\",\"pourProche\":false,\"motif\":\"Fievre\"}"), Set.of(UTILISATEUR), SUCCES),
                new Ligne("GET /api/demandes-consultation/mes-demandes", t -> get("/api/demandes-consultation/mes-demandes"),
                        Set.of(UTILISATEUR), SUCCES),
                new Ligne("GET /api/demandes-consultation", t -> get("/api/demandes-consultation"), Set.of(SENIOR), SUCCES),
                new Ligne("PATCH /api/demandes-consultation/{id}/accepter",
                        t -> patch("/api/demandes-consultation/" + t.demandeId + "/accepter"), Set.of(SENIOR), SUCCES),
                new Ligne("PATCH /api/demandes-consultation/{id}/refuser",
                        t -> json(patch("/api/demandes-consultation/" + t.demandeId + "/refuser"), "{\"motifRefus\":\"Hors zone\"}"),
                        Set.of(SENIOR), SUCCES),

                // --- Fiche 2 (visites de suivi), donnees medicales : SENIOR seul ---
                new Ligne("POST /api/patients/{id}/visites (suivi)", t -> json(post("/api/patients/" + t.patientId + "/visites"),
                        "{\"medecinJuniorId\":" + t.juniorId + ",\"medecinSeniorId\":" + t.seniorId + "}"), Set.of(SENIOR), SUCCES),
                new Ligne("GET /api/patients/{id}/visites (suivi)", t -> get("/api/patients/" + t.patientId + "/visites"),
                        Set.of(SENIOR), SUCCES),
                new Ligne("GET /api/visites/{id} (suivi)", t -> get("/api/visites/" + t.suiviBrouillon), Set.of(SENIOR), SUCCES),
                new Ligne("GET /api/visites/en-attente-visa (suivi)", t -> get("/api/visites/en-attente-visa"),
                        Set.of(SENIOR), SUCCES),
                new Ligne("PUT /api/visites/{id} (suivi)", t -> json(put("/api/visites/" + t.suiviBrouillon),
                        "{\"adresseVisite\":\"Medina\"}"), Set.of(SENIOR), SUCCES),
                new Ligne("POST /api/visites/{id}/terminer (suivi, fiche incomplete, 400)",
                        t -> post("/api/visites/" + t.suiviBrouillon + "/terminer"), Set.of(SENIOR), 400),
                new Ligne("POST /api/visites/{id}/viser (suivi)", t -> post("/api/visites/" + t.suiviTerminee + "/viser"),
                        Set.of(SENIOR), SUCCES),
                new Ligne("POST /api/visites/{id}/signature-patient (suivi)",
                        t -> json(post("/api/visites/" + t.suiviTerminee + "/signature-patient"), "{\"signataire\":\"PATIENT\"}"),
                        Set.of(SENIOR), SUCCES),
                new Ligne("GET /api/visites/{id}/pdf (suivi)", t -> get("/api/visites/" + t.suiviBrouillon + "/pdf"),
                        Set.of(SENIOR), SUCCES),
                new Ligne("POST /api/visites/{id}/constantes (suivi)", t -> json(post("/api/visites/" + t.suiviBrouillon + "/constantes"),
                        "{\"type\":\"FC\",\"creneau\":\"H_PLUS_1\",\"valeur\":80}"), Set.of(SENIOR), SUCCES),
                new Ligne("GET /api/visites/{id}/constantes (suivi)", t -> get("/api/visites/" + t.suiviBrouillon + "/constantes"),
                        Set.of(SENIOR), SUCCES),
                new Ligne("DELETE /api/visites/{id}/constantes/{id} (suivi)",
                        t -> delete("/api/visites/" + t.suiviBrouillon + "/constantes/" + t.constanteId), Set.of(SENIOR), SUCCES),
                new Ligne("GET /api/visites/{id}/traitements (suivi)", t -> get("/api/visites/" + t.suiviBrouillon + "/traitements"),
                        Set.of(SENIOR), SUCCES),
                new Ligne("POST /api/visites/{id}/traitements (suivi)", t -> json(post("/api/visites/" + t.suiviBrouillon + "/traitements"),
                        "{\"medicament\":\"Amlodipine\"}"), Set.of(SENIOR), SUCCES),
                new Ligne("PUT /api/visites/{id}/traitements/{id} (suivi)",
                        t -> json(put("/api/visites/" + t.suiviBrouillon + "/traitements/" + t.traitementId), "{\"posologie\":\"5 mg\"}"),
                        Set.of(SENIOR), SUCCES),
                new Ligne("DELETE /api/visites/{id}/traitements/{id} (suivi)",
                        t -> delete("/api/visites/" + t.suiviBrouillon + "/traitements/" + t.traitementId), Set.of(SENIOR), SUCCES),
                new Ligne("GET /api/patients/{id}/fiches-signees-suivi", t -> get("/api/patients/" + t.patientId + "/fiches-signees-suivi"),
                        Set.of(SENIOR), SUCCES),
                new Ligne("GET /api/visites/{id}/fiche-signee (suivi, scan)", t -> get("/api/visites/" + t.suiviTerminee + "/fiche-signee"),
                        Set.of(SENIOR), SUCCES),

                // --- Fiche 2, administratif (identite seulement) : ADMIN seul ---
                new Ligne("POST /api/visites/impression-lot (suivi)", t -> json(post("/api/visites/impression-lot"),
                        "{\"numerosDossierProxymed\":[\"" + t.numeroDossier + "\"]}"), Set.of(ADMIN), SUCCES),
                new Ligne("POST /api/visites-suivi/fiches-signees/import", t -> multipart("/api/visites-suivi/fiches-signees/import")
                        .file(new MockMultipartFile("fichier", "scan-suivi.pdf", "application/pdf", PdfDeTest.pdfAvecQr(
                                "{\"type\":\"FICHE_2_SUIVI\",\"patientId\":\"" + t.patientId + "\",\"visiteId\":\"" + t.suiviBrouillon + "\"}"))),
                        Set.of(ADMIN), SUCCES));
    }

    static Stream<Arguments> matrice() {
        return lignes().flatMap(ligne -> APPELANTS.stream().map(appelant -> Arguments.of(ligne, appelant)));
    }

    @BeforeEach
    void setUp() {
        numeroDossier = "DOS-MAT-" + System.nanoTime();
        patientId = patientRepository.save(Patient.builder()
                .numeroDossierProxymed(numeroDossier).nomComplet("Patient Matrice")
                .dateNaissance(LocalDate.of(1951, 2, 3)).sexe(Sexe.M).couvertureSociale(CouvertureSociale.CMU)
                .build()).getId();
        Medecin senior = medecinRepository.save(Medecin.builder().nom("Diop").prenom("Awa")
                .numeroOrdre("SEN-MAT-" + System.nanoTime()).role(RoleMedecin.SENIOR).build());
        medecinId = medecinRepository.save(Medecin.builder().nom("Sow").prenom("Ali")
                .numeroOrdre("MED-MAT-" + System.nanoTime()).role(RoleMedecin.SENIOR).build()).getId();
        visiteBrouillon = visite(senior);
        visiteVisee = visite(senior);
        visiteEnAttente = visite(senior);
        visiteARenvoyer = visite(senior);
        fiche(visiteVisee, StatutFicheSignee.VISEE);
        fiche(visiteEnAttente, StatutFicheSignee.EN_ATTENTE);
        fiche(visiteARenvoyer, StatutFicheSignee.EN_ATTENTE);
        demandeId = demandeConsultationRepository.save(DemandeConsultation.builder()
                .demandeurId(UUID.randomUUID()).nomPatient("Awa").pourProche(false).motif("Fievre")
                .statut(StatutDemandeConsultation.EN_ATTENTE).dateCreation(Instant.now()).build()).getId();
        donneesFiche2(senior);
    }

    /**
     * Fiche 2 : une visite en brouillon (avec une constante et un traitement) et une visite
     * terminee portant sa fiche signee scannee.
     */
    private void donneesFiche2(Medecin senior) {
        seniorId = senior.getId();
        Medecin junior = medecinRepository.save(Medecin.builder().nom("Fall").prenom("Modou")
                .numeroOrdre("JUN-MAT-" + System.nanoTime()).role(RoleMedecin.JUNIOR).build());
        juniorId = junior.getId();
        VisiteSuivi brouillon = visiteSuivi(senior, junior, 1, StatutVisite.BROUILLON);
        suiviBrouillon = brouillon.getId();
        VisiteSuivi terminee = visiteSuivi(senior, junior, 2, StatutVisite.TERMINEE);
        suiviTerminee = terminee.getId();
        constanteId = constanteVisiteRepository.save(ConstanteVisite.builder().visite(brouillon)
                .type(TypeConstante.FC).creneau(CreneauMesure.H0).valeur(new BigDecimal("72")).build()).getId();
        traitementId = traitementVisiteRepository.save(TraitementVisite.builder().visite(brouillon)
                .medicament("Metformine").build()).getId();
        byte[] scan = PdfDeTest.pdfAvecQr((String) null);
        ficheSigneeSuiviRepository.save(FicheSigneeSuivi.builder().visite(terminee)
                .nomFichier("scan-suivi.pdf").typeContenu("application/pdf").tailleOctets(scan.length)
                .dateImport(Instant.now()).contenu(scan).build());
    }

    private VisiteSuivi visiteSuivi(Medecin senior, Medecin junior, int numero, StatutVisite statut) {
        return visiteSuiviRepository.save(VisiteSuivi.builder()
                .patient(patientRepository.getReferenceById(patientId))
                .medecinSenior(senior).medecinJunior(junior)
                .numeroVisite(numero).statut(statut)
                .dateSignatureJunior(statut == StatutVisite.BROUILLON ? null : Instant.now())
                .dateCreation(Instant.now()).dateMiseAJour(Instant.now())
                .build());
    }

    @ParameterizedTest(name = "{0} / {1}")
    @MethodSource("matrice")
    void statutSelonLeRole(Ligne ligne, String appelant) throws Exception {
        AbstractMockHttpServletRequestBuilder<?> requete = ligne.requete().apply(this);
        if (!SANS_BADGE.equals(appelant)) {
            requete.header(HttpHeaders.AUTHORIZATION, fabriqueBadge.bearer(appelant));
        }

        int statut = mockMvc.perform(requete).andReturn().getResponse().getStatus();

        if (SANS_BADGE.equals(appelant)) {
            assertThat(statut).as("sans badge").isEqualTo(401);
        } else if (!ligne.autorises().contains(appelant)) {
            assertThat(statut).as(appelant + " non autorise").isEqualTo(403);
        } else if (ligne.statutAutorise() == SUCCES) {
            assertThat(statut).as(appelant + " autorise").isBetween(200, 299);
        } else {
            assertThat(statut).as(appelant + " autorise").isEqualTo(ligne.statutAutorise());
        }
    }

    /** Endpoints supprimes : plus aucun 2xx, meme pour un role qui y avait acces. */
    @ParameterizedTest(name = "{0} {1}")
    @MethodSource("endpointsSupprimes")
    void endpointsSupprimes_nexistentPlus(String methode, String adresse, String role) throws Exception {
        MockHttpServletRequestBuilder requete = "POST".equals(methode) ? json(post(adresse), "{}") : get(adresse);
        int statut = mockMvc.perform(requete.header(HttpHeaders.AUTHORIZATION, fabriqueBadge.bearer(role)))
                .andReturn().getResponse().getStatus();
        assertThat(statut).isBetween(400, 499).isNotIn(401);
    }

    static Stream<Arguments> endpointsSupprimes() {
        return Stream.of(
                Arguments.of("GET", "/api/consultations/download-pdf", SENIOR),
                Arguments.of("GET", "/api/demandes-consultation/assignees-a-moi", JUNIOR),
                Arguments.of("POST", "/api/demandes-consultation/" + UUID.randomUUID() + "/commencer", JUNIOR));
    }

    private UUID visite(Medecin senior) {
        return consultationRepository.save(ConsultationInitiale.builder()
                .patient(patientRepository.getReferenceById(patientId))
                .medecinSenior(senior)
                .statut(StatutConsultation.BROUILLON)
                .typeVisite(TypeVisite.INITIALE)
                .dateConsultation(LocalDate.now())
                .build()).getId();
    }

    private void fiche(UUID visiteId, StatutFicheSignee statut) {
        byte[] scan = PdfDeTest.pdfAvecQr((String) null);
        FicheSignee.FicheSigneeBuilder fiche = FicheSignee.builder()
                .consultation(consultationRepository.getReferenceById(visiteId))
                .nomFichier("scan.pdf").typeContenu("application/pdf").tailleOctets(scan.length)
                .dateImport(Instant.now()).contenu(scan).statut(statut);
        if (statut == StatutFicheSignee.VISEE) {
            fiche.seniorVisaId(UUID.randomUUID()).nomSeniorVisa("senior@proxymed.test").dateVisa(Instant.now());
        }
        ficheSigneeRepository.save(fiche.build());
    }

    private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder requete, String corps) {
        return requete.contentType(MediaType.APPLICATION_JSON).content(corps);
    }
}
