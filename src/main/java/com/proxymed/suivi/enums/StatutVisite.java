package com.proxymed.suivi.enums;

/**
 * Cycle de vie de la Fiche 2 : BROUILLON -> TERMINEE (le medecin senior termine la fiche)
 * -> VISEE (visa du senior). Depuis la fusion avec la Fiche 1, le junior n'a aucun acces a la
 * Fiche 2 : c'est le senior qui fait tout (terminer, viser). La colonne date_signature_junior
 * garde son nom mais porte la date a laquelle la fiche a ete terminee.
 */
public enum StatutVisite {
    BROUILLON,
    TERMINEE,
    VISEE
}
