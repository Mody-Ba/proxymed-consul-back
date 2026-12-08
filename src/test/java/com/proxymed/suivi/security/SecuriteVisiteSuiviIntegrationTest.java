package com.proxymed.suivi.security;

import com.proxymed.support.FabriqueBadge;
import com.proxymed.support.PdfDeTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

/**
 * Endpoints de la Fiche 2 (visites de suivi, constantes, traitements, fiches signees) : reserves au
 * medecin senior. ADMIN, MEDECIN_JUNIOR et UTILISATEUR recoivent 403, un appel sans badge 401.
 * Exceptions : l'impression en lot et l'import des fiches signees scannees, reserves a l'admin.
 * Pour le senior, seul compte ici que l'acces soit accorde (ni 401 ni 403) : les ids sont
 * aleatoires, le code metier (404...) est verifie par les tests d'integration de chaque endpoint.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(FabriqueBadge.class)
@Transactional
class SecuriteVisiteSuiviIntegrationTest {

    private static final UUID PATIENT = UUID.randomUUID();
    private static final UUID VISITE = UUID.randomUUID();
    private static final List<String> ROLES_REFUSES = List.of("ADMIN", "MEDECIN_JUNIOR", "UTILISATEUR");

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private FabriqueBadge fabriqueBadge;

    static Stream<Arguments> endpoints() {
        return Stream.of(
                Arguments.of(HttpMethod.POST, "/api/patients/" + PATIENT + "/visites",
                        "{\"medecinJuniorId\":1,\"medecinSeniorId\":2}"),
                Arguments.of(HttpMethod.GET, "/api/patients/" + PATIENT + "/visites", null),
                Arguments.of(HttpMethod.GET, "/api/visites/" + VISITE, null),
                Arguments.of(HttpMethod.GET, "/api/visites/en-attente-visa", null),
                Arguments.of(HttpMethod.PUT, "/api/visites/" + VISITE, "{}"),
                Arguments.of(HttpMethod.POST, "/api/visites/" + VISITE + "/terminer", null),
                Arguments.of(HttpMethod.POST, "/api/visites/" + VISITE + "/viser", null),
                Arguments.of(HttpMethod.POST, "/api/visites/" + VISITE + "/signature-patient", "{\"signataire\":\"PATIENT\"}"),
                Arguments.of(HttpMethod.POST, "/api/visites/" + VISITE + "/constantes",
                        "{\"type\":\"FC\",\"creneau\":\"H0\",\"valeur\":70}"),
                Arguments.of(HttpMethod.GET, "/api/visites/" + VISITE + "/constantes", null),
                Arguments.of(HttpMethod.DELETE, "/api/visites/" + VISITE + "/constantes/1", null),
                Arguments.of(HttpMethod.GET, "/api/visites/" + VISITE + "/traitements", null),
                Arguments.of(HttpMethod.POST, "/api/visites/" + VISITE + "/traitements", "{\"medicament\":\"Amlodipine\"}"),
                Arguments.of(HttpMethod.PUT, "/api/visites/" + VISITE + "/traitements/1", "{}"),
                Arguments.of(HttpMethod.DELETE, "/api/visites/" + VISITE + "/traitements/1", null),
                Arguments.of(HttpMethod.GET, "/api/patients/" + PATIENT + "/fiches-signees-suivi", null),
                Arguments.of(HttpMethod.GET, "/api/visites/" + VISITE + "/fiche-signee", null),
                Arguments.of(HttpMethod.GET, "/api/visites/" + VISITE + "/pdf", null));
    }

    /**
     * Ouvert a l'admin seul (comme l'import des fiches signees du suivi) : le senior lui-meme recoit 403
     * (l'impression en lot ne porte que l'identite du patient, c'est une tache administrative).
     */
    @Test
    void impressionLot_reserveeALAdmin() throws Exception {
        String url = "/api/visites/impression-lot";
        String corps = "{\"numerosDossierProxymed\":[\"PXM-INCONNU\"]}";
        for (String role : List.of("MEDECIN_SENIOR", "MEDECIN_JUNIOR", "UTILISATEUR")) {
            assertThat(statut(HttpMethod.POST, url, corps, fabriqueBadge.bearer(role)))
                    .as("POST %s avec le role %s", url, role).isEqualTo(403);
        }
        assertThat(statut(HttpMethod.POST, url, corps, null)).as("POST %s sans badge", url).isEqualTo(401);
        assertThat(statut(HttpMethod.POST, url, corps, fabriqueBadge.bearer("ADMIN")))
                .as("POST %s avec le role ADMIN (numero inconnu)", url).isEqualTo(404);
    }

    @ParameterizedTest(name = "{0} {1}")
    @MethodSource("endpoints")
    void reserveAuMedecinSenior(HttpMethod methode, String url, String corps) throws Exception {
        for (String role : ROLES_REFUSES) {
            assertThat(statut(methode, url, corps, fabriqueBadge.bearer(role)))
                    .as("%s %s avec le role %s", methode, url, role).isEqualTo(403);
        }
        assertThat(statut(methode, url, corps, null)).as("%s %s sans badge", methode, url).isEqualTo(401);
        assertThat(statut(methode, url, corps, fabriqueBadge.bearer("MEDECIN_SENIOR")))
                .as("%s %s avec le role MEDECIN_SENIOR", methode, url).isNotIn(401, 403);
    }

    /**
     * Import des fiches scannees de la Fiche 2 : admin seulement, comme l'import de la Fiche 1.
     * Pour l'admin, seul compte que l'acces soit accorde (ici 422 : PDF sans QR code).
     */
    @Test
    void importFichesSigneesSuivi_reserveALAdmin() throws Exception {
        String url = "/api/visites-suivi/fiches-signees/import";
        MockMultipartFile fichier = new MockMultipartFile("fichier", "fiche.pdf", MediaType.APPLICATION_PDF_VALUE,
                PdfDeTest.pdfAvecQr((String) null));
        for (String role : List.of("MEDECIN_SENIOR", "MEDECIN_JUNIOR", "UTILISATEUR")) {
            assertThat(mockMvc.perform(multipart(url).file(fichier)
                            .header(HttpHeaders.AUTHORIZATION, fabriqueBadge.bearer(role)))
                    .andReturn().getResponse().getStatus()).as("POST %s avec le role %s", url, role).isEqualTo(403);
        }
        assertThat(mockMvc.perform(multipart(url).file(fichier)).andReturn().getResponse().getStatus())
                .as("POST %s sans badge", url).isEqualTo(401);
        assertThat(mockMvc.perform(multipart(url).file(fichier)
                        .header(HttpHeaders.AUTHORIZATION, fabriqueBadge.bearer("ADMIN")))
                .andReturn().getResponse().getStatus()).as("POST %s avec le role ADMIN", url).isNotIn(401, 403);
    }

    private int statut(HttpMethod methode, String url, String corps, String badge) throws Exception {
        MockHttpServletRequestBuilder requete = request(methode, url);
        if (corps != null) {
            requete.contentType(MediaType.APPLICATION_JSON).content(corps);
        }
        if (badge != null) {
            requete.header(HttpHeaders.AUTHORIZATION, badge);
        }
        return mockMvc.perform(requete).andReturn().getResponse().getStatus();
    }
}
