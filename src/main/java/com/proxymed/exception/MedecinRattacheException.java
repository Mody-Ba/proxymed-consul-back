package com.proxymed.exception;

/**
 * Suppression d'un medecin encore rattache a des visites de suivi (Fiche 2) : refusee en 409,
 * au lieu de laisser la cle etrangere de visite_suivi echouer en erreur interne.
 */
public class MedecinRattacheException extends RuntimeException {

    public MedecinRattacheException(String message) {
        super(message);
    }
}
