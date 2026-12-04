package com.proxymed.suivi.mappers;

import com.proxymed.suivi.service.model.FicheSigneeSuiviModel;
import com.proxymed.suivi.service.model.FicheSigneeSuiviResponse;
import org.springframework.stereotype.Component;

/**
 * Mapper API : convertit uniquement FicheSigneeSuiviModel -> FicheSigneeSuiviResponse (metadonnees,
 * jamais le contenu). Ne doit jamais connaitre l'entite JPA.
 */
@Component("apiFicheSigneeSuiviMapper")
public class FicheSigneeSuiviMapper {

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
