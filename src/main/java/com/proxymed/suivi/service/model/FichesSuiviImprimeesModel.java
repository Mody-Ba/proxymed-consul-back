package com.proxymed.suivi.service.model;

import lombok.Builder;
import org.springframework.core.io.Resource;

import java.util.List;
import java.util.UUID;

/**
 * Resultat d'une impression : les visites creees, dans l'ordre des numeros de dossier (et donc
 * des fiches du PDF), et le PDF combine (Resource a usage unique, supprimee apres lecture).
 */
@Builder(toBuilder = true)
public record FichesSuiviImprimeesModel(
        List<UUID> visiteIds,
        Resource pdf
) {
}
