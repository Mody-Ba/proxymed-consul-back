package com.proxymed.suivi.service.mappers;

import com.proxymed.suivi.entity.FicheSigneeSuivi;
import com.proxymed.suivi.entity.VisiteSuivi;
import com.proxymed.suivi.repository.FicheSigneeSuiviResume;
import com.proxymed.suivi.repository.VisiteSuiviRepository;
import com.proxymed.suivi.service.model.FicheSigneeSuiviModel;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Mapper DB : convertit uniquement l'entite JPA FicheSigneeSuivi (ou sa projection sans contenu)
 * et FicheSigneeSuiviModel. Ne doit jamais connaitre FicheSigneeSuiviResponse.
 */
@Component("dbFicheSigneeSuiviMapper")
@RequiredArgsConstructor
public class FicheSigneeSuiviMapper {

    private final VisiteSuiviRepository visiteSuiviRepository;

    /**
     * Rattache la fiche a la visite par reference (sans la charger) : son existence a deja ete
     * verifiee par le service.
     */
    public FicheSigneeSuivi toEntity(FicheSigneeSuiviModel model, UUID visiteId) {
        return FicheSigneeSuivi.builder()
                .visite(visiteSuiviRepository.getReferenceById(visiteId))
                .nomFichier(model.nomFichier())
                .typeContenu(model.typeContenu())
                .tailleOctets(model.tailleOctets())
                .dateImport(model.dateImport())
                .contenu(model.contenu())
                .build();
    }

    public FicheSigneeSuiviModel toModel(FicheSigneeSuivi entity) {
        VisiteSuivi visite = entity.getVisite();
        return FicheSigneeSuiviModel.builder()
                .id(entity.getId())
                .visiteId(visite.getId())
                .patientId(visite.getPatient().getId())
                .numeroVisite(visite.getNumeroVisite())
                .nomFichier(entity.getNomFichier())
                .typeContenu(entity.getTypeContenu())
                .tailleOctets(entity.getTailleOctets())
                .dateImport(entity.getDateImport())
                .contenu(entity.getContenu())
                .build();
    }

    public FicheSigneeSuiviModel toModel(FicheSigneeSuiviResume resume) {
        return FicheSigneeSuiviModel.builder()
                .id(resume.getId())
                .visiteId(resume.getVisiteId())
                .patientId(resume.getPatientId())
                .numeroVisite(resume.getNumeroVisite())
                .nomFichier(resume.getNomFichier())
                .typeContenu(resume.getTypeContenu())
                .tailleOctets(resume.getTailleOctets())
                .dateImport(resume.getDateImport())
                .build();
    }
}
