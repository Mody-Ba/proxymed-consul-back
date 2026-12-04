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
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

/**
 * Fiches de visite de suivi signees, consultees par le medecin senior. La liste du dossier patient
 * a un chemin propre (fiches-signees-suivi) : GET /api/patients/{id}/fiches-signees est celui des
 * fiches de la Fiche 1. L'import des fiches scannees, par l'admin comme celui de la Fiche 1, a lui
 * aussi un chemin propre (visites-suivi/fiches-signees/import) ; il reste unitaire (un fichier par
 * appel, partie "fichier"), comme dans l'ancien service de la Fiche 2.
 */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class FicheSigneeSuiviController {

    private final FicheSigneeSuiviService ficheSigneeSuiviService;
    private final FicheSigneeSuiviMapper ficheSigneeSuiviMapper;

    /**
     * Importe la fiche remplie, signee et scannee (PDF, 10 Mo au maximum), sans aucun id : le
     * patient et la visite sont lus dans le QR code de la fiche. La reponse indique ou elle a ete
     * rangee (metadonnees seulement, jamais le contenu).
     */
    @ApiResponse(responseCode = "201", description = "Fiche rangee dans le dossier du patient")
    @ApiResponse(responseCode = "400", description = "Fichier absent, non PDF, trop volumineux ou illisible ; "
            + "QR non PROXYMED ou d'un autre type de fiche ; patient du QR different de celui de la visite")
    @ApiResponse(responseCode = "403", description = "Reserve a l'admin")
    @ApiResponse(responseCode = "404", description = "Patient ou visite du QR code introuvable")
    @ApiResponse(responseCode = "409", description = "La visite a deja une fiche signee")
    @ApiResponse(responseCode = "422", description = "Aucun code QR trouve dans le PDF")
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping(value = "/visites-suivi/fiches-signees/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public FicheSigneeSuiviResponse importer(@RequestPart("fichier") MultipartFile fichier) {
        return ficheSigneeSuiviMapper.toResponse(ficheSigneeSuiviService.importer(ficheSigneeSuiviMapper.toModel(fichier)));
    }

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
