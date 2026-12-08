package com.proxymed.suivi.service.model;

import lombok.Builder;

import java.util.UUID;

/**
 * Texte du QR code d'une fiche de visite de suivi : type de fiche (FICHE_2_SUIVI), patient et visite.
 * Distinct du ContenuQrModel de la Fiche 1, qui designe une consultation.
 */
@Builder(toBuilder = true)
public record ContenuQrSuiviModel(
        String type,
        UUID patientId,
        UUID visiteId
) {
}
