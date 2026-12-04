package com.proxymed.suivi.service.model;

import com.proxymed.enums.Sexe;
import lombok.Builder;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Patient (table de la Fiche 1) tel qu'imbrique dans une visite de suivi. Forme JSON propre aux
 * ecrans de la Fiche 2, distincte du PatientResponse de la Fiche 1 : ne pas l'aligner sans adapter le front.
 */
@Builder(toBuilder = true)
public record PatientSuiviResponse(
        UUID id,
        String numeroDossierProxymed,
        String numeroDmi,
        String nomComplet,
        LocalDate dateNaissance,
        Integer age,
        Sexe sexe,
        String telephone,
        String adresseDomicile,
        String commune,
        String quartier
) {
}
