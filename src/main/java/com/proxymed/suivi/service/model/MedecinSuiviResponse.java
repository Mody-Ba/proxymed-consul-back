package com.proxymed.suivi.service.model;

import com.proxymed.enums.RoleMedecin;
import lombok.Builder;

/**
 * Medecin (table de la Fiche 1) tel qu'imbrique dans une visite de suivi, avec la forme JSON
 * attendue par les ecrans de la Fiche 2. Le telephone (imprime sur la fiche de visite) n'est expose
 * qu'ici, jamais dans le MedecinResponse de l'annuaire des medecins.
 */
@Builder(toBuilder = true)
public record MedecinSuiviResponse(
        Long id,
        String nom,
        String prenom,
        String numeroOrdre,
        RoleMedecin role,
        String telephone
) {
}
