package com.proxymed.exception;

import lombok.Getter;

import java.util.List;

/**
 * Violation d'une regle de gestion du cahier des charges (section 5.1) :
 * champ conditionnellement obligatoire manquant, incoherence de decision, etc.
 * details liste, le cas echeant, chaque manquement (ex. champs requis pour terminer une visite
 * de suivi) ; vide sinon.
 */
@Getter
public class RegleGestionException extends RuntimeException {

    private final List<String> details;

    public RegleGestionException(String message) {
        this(message, List.of());
    }

    public RegleGestionException(String message, List<String> details) {
        super(message);
        this.details = List.copyOf(details);
    }
}
