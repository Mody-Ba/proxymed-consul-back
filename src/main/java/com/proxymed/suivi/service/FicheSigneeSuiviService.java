package com.proxymed.suivi.service;

import com.proxymed.suivi.service.model.FicheSigneeSuiviModel;

import java.util.List;
import java.util.UUID;

/**
 * Fiches de visite de suivi signees (PDF scannes). L'import par QR code arrive avec la tranche
 * des fiches signees ; ici, seulement la consultation par le medecin senior.
 */
public interface FicheSigneeSuiviService {

    /**
     * Renvoie la fiche signee de la visite.
     *
     * @throws com.proxymed.exception.ResourceNotFoundException si la visite n'existe pas ou n'a
     *                                                          aucune fiche importee
     */
    FicheSigneeSuiviModel telecharger(UUID visiteId);

    /**
     * Fiches signees du dossier du patient (metadonnees, sans contenu), de la visite la plus
     * recente a la plus ancienne.
     *
     * @throws com.proxymed.exception.ResourceNotFoundException si le patient n'existe pas
     */
    List<FicheSigneeSuiviModel> findByPatient(UUID patientId);
}
