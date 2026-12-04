package com.proxymed.suivi.controller;

import com.proxymed.suivi.mappers.FicheSigneeSuiviMapper;
import com.proxymed.suivi.service.FicheSigneeSuiviService;
import com.proxymed.suivi.service.model.FicheSigneeSuiviModel;
import com.proxymed.suivi.service.model.FicheSigneeSuiviResponse;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

/**
 * Fiches de visite de suivi signees, consultees par le medecin senior. La liste du dossier patient
 * a un chemin propre (fiches-signees-suivi) : GET /api/patients/{id}/fiches-signees est celui des
 * fiches de la Fiche 1. L'import des fiches scannees arrive avec la tranche des fiches signees.
 */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class FicheSigneeSuiviController {

    private final FicheSigneeSuiviService ficheSigneeSuiviService;
    private final FicheSigneeSuiviMapper ficheSigneeSuiviMapper;

    /**
     * Fiches signees des visites de suivi du patient, de la visite la plus recente a la plus ancienne.
     */
    @PreAuthorize("hasRole('MEDECIN_SENIOR')")
    @GetMapping("/patients/{patientId}/fiches-signees-suivi")
    public List<FicheSigneeSuiviResponse> findByPatient(@PathVariable UUID patientId) {
        return ficheSigneeSuiviService.findByPatient(patientId).stream()
                .map(ficheSigneeSuiviMapper::toResponse).toList();
    }

    @ApiResponse(responseCode = "200", description = "Fiche signee de la visite de suivi, au format PDF",
            content = @Content(mediaType = MediaType.APPLICATION_PDF_VALUE,
                    schema = @Schema(type = "string", format = "binary")))
    @PreAuthorize("hasRole('MEDECIN_SENIOR')")
    @GetMapping(value = "/visites/{visiteId}/fiche-signee", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<Resource> telecharger(@PathVariable UUID visiteId) {
        FicheSigneeSuiviModel fiche = ficheSigneeSuiviService.telecharger(visiteId);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(fiche.nomFichier(), StandardCharsets.UTF_8).build().toString())
                .body(new ByteArrayResource(fiche.contenu()));
    }
}
