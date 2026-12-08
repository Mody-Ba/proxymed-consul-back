package com.proxymed.suivi.repository;

import java.time.Instant;
import java.util.UUID;

/**
 * Projection d'une fiche signee de visite de suivi, sans son contenu (liste du dossier patient).
 */
public interface FicheSigneeSuiviResume {

    UUID getId();

    UUID getVisiteId();

    UUID getPatientId();

    Integer getNumeroVisite();

    String getNomFichier();

    String getTypeContenu();

    long getTailleOctets();

    Instant getDateImport();
}
