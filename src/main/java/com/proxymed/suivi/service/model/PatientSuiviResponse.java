package com.proxymed.suivi.service.model;

import com.proxymed.enums.Sexe;
import lombok.Builder;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Patient (table de la Fiche 1) tel qu'imbrique dans une visite de suivi : meme forme JSON que
 * dans l'ancien service de la Fiche 2, pour que le front n'ait rien a changer.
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
