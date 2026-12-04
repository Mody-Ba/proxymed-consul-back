package com.proxymed.suivi.service;

import com.proxymed.suivi.service.model.FicheSigneeSuiviModel;

import java.util.List;
import java.util.UUID;

/**
 * Fiches de visite de suivi signees (PDF scannes) : import par l'admin (rangement par QR code),
 * consultation par le medecin senior.
 */
public interface FicheSigneeSuiviService {

    /**
     * Importe une fiche signee scannee (PDF, un seul fichier) sans id : la visite et le patient sont
     * deduits du QR code imprime sur la fiche, cherche sur toutes les pages. Une visite n'a qu'une
     * seule fiche signee : un second import (meme fichier ou non) est refuse.
     *
     * @throws com.proxymed.exception.RegleGestionException si le fichier n'est pas un PDF,
     *         depasse 10 Mo ou est illisible, si le QR n'est pas un QR PROXYMED ou pas une
     *         FICHE_2_SUIVI, ou si le patient du QR n'est pas celui de la visite
     * @throws com.proxymed.exception.QrCodeIntrouvableException si aucun QR code n'est trouve
     * @throws com.proxymed.exception.ResourceNotFoundException si le patient ou la visite du QR
     *         n'existe pas
     * @throws com.proxymed.exception.FicheSigneeExistanteException si la visite a deja une fiche signee
     */
    FicheSigneeSuiviModel importer(FicheSigneeSuiviModel model);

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
