package com.proxymed.service.model;

import com.proxymed.enums.RoleMedecin;
import lombok.Builder;

/**
 * Couche interne neutre : ni le contrat API (MedecinRequest/Response), ni l'entite JPA.
 * structureRattachementLibelle n'est renseigne que sur le chemin de lecture (Entity -> Model) ;
 * a la creation, seul structureRattachementId est utilise pour rattacher la structure.
 * telephone est en lecture seule (Entity -> Model) : il sert a la fiche de visite de suivi et
 * n'est ni ecrit par la creation ou la modification d'un medecin, ni expose dans MedecinResponse.
 */
@Builder(toBuilder = true)
public record MedecinModel(
        Long id,
        String nom,
        String prenom,
        String numeroOrdre,
        RoleMedecin role,
        Long structureRattachementId,
        String structureRattachementLibelle,
        String telephone
) {
}
