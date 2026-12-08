package com.proxymed.service;

import com.proxymed.service.model.PatientModel;

import java.util.List;
import java.util.UUID;

public interface PatientService {

    List<PatientModel> findAll();

    PatientModel findById(UUID id);

    PatientModel create(PatientModel model);

    PatientModel update(UUID id, PatientModel model);

    /**
     * Patients portant ces numeros de dossier PROXYMED, dans l'ordre de la liste (impression en lot
     * des fiches de suivi vierges). Tout ou rien : si un seul numero est inconnu, aucune donnee
     * n'est renvoyee.
     *
     * @throws com.proxymed.exception.ResourceNotFoundException avec, en details, chaque numero introuvable
     */
    List<PatientModel> findByNumerosDossierProxymed(List<String> numerosDossierProxymed);

    /**
     * Renseigne l'age (derive de dateNaissance) sur un PatientModel produit hors de ce service,
     * par exemple imbrique dans une consultation. Point unique de calcul de l'age.
     */
    PatientModel completerAge(PatientModel model);
}
