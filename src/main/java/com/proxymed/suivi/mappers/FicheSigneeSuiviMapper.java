package com.proxymed.suivi.mappers;

import com.proxymed.suivi.service.model.FicheSigneeSuiviModel;
import com.proxymed.suivi.service.model.FicheSigneeSuiviResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.UncheckedIOException;

/**
 * Mapper API : fichier importe -> FicheSigneeSuiviModel, et FicheSigneeSuiviModel ->
 * FicheSigneeSuiviResponse (metadonnees, jamais le contenu). Ne doit jamais connaitre l'entite JPA.
 */
@Component("apiFicheSigneeSuiviMapper")
public class FicheSigneeSuiviMapper {

    public FicheSigneeSuiviModel toModel(MultipartFile fichier) {
        try {
            return FicheSigneeSuiviModel.builder()
                    .nomFichier(fichier.getOriginalFilename())
                    .typeContenu(fichier.getContentType())
                    .tailleOctets(fichier.getSize())
                    .contenu(fichier.getBytes())
                    .build();
        } catch (IOException e) {
            throw new UncheckedIOException("Lecture du fichier importe impossible", e);
        }
    }

    public FicheSigneeSuiviResponse toResponse(FicheSigneeSuiviModel model) {
        return FicheSigneeSuiviResponse.builder()
                .id(model.id())
                .patientId(model.patientId())
                .visiteId(model.visiteId())
                .numeroVisite(model.numeroVisite())
                .nomFichier(model.nomFichier())
                .tailleOctets(model.tailleOctets())
                .dateImport(model.dateImport())
                .build();
    }
}
