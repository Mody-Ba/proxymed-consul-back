package com.proxymed.exception;

import jakarta.validation.ConstraintViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.exc.InvalidFormatException;
import tools.jackson.databind.exc.UnrecognizedPropertyException;

import java.util.List;

@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * Le type JSON est force : sans cela, un 404 sur un endpoint PDF appele avec
     * "Accept: application/pdf" (cas de Swagger et du telechargement d'une fiche signee de suivi)
     * ne pourrait pas renvoyer ce message.
     */
    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleNotFound(ResourceNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).contentType(MediaType.APPLICATION_JSON)
                .body(new ErrorResponse(HttpStatus.NOT_FOUND.value(), "Ressource introuvable", ex.getMessage(),
                        ex.getDetails()));
    }

    /**
     * Refus d'un @PreAuthorize : l'exception est levee dans le controller, donc elle peut arriver
     * ici avant AccesRefuseHandler. Meme reponse que AccesRefuseHandler. Le type JSON est force :
     * sans cela, un refus sur un endpoint PDF (produces = application/pdf) ne pourrait pas
     * renvoyer ce message.
     */
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> handleAccesRefuse(AccessDeniedException ex) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).contentType(MediaType.APPLICATION_JSON)
                .body(new ErrorResponse(HttpStatus.FORBIDDEN.value(), "Acces refuse",
                        "Votre role ne permet pas d'acceder a cette ressource"));
    }

    @ExceptionHandler(RegleGestionException.class)
    public ResponseEntity<ErrorResponse> handleRegleGestion(RegleGestionException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ErrorResponse(HttpStatus.BAD_REQUEST.value(), "Regle de gestion non respectee", ex.getMessage(),
                        ex.getDetails()));
    }

    @ExceptionHandler(ConflitEtatException.class)
    public ResponseEntity<ErrorResponse> handleConflitEtat(ConflitEtatException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new ErrorResponse(HttpStatus.CONFLICT.value(), "Action incompatible avec le statut de la fiche", ex.getMessage()));
    }

    @ExceptionHandler(FicheSigneeExistanteException.class)
    public ResponseEntity<ErrorResponse> handleFicheSigneeExistante(FicheSigneeExistanteException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new ErrorResponse(HttpStatus.CONFLICT.value(), "Fiche signee deja importee", ex.getMessage()));
    }

    @ExceptionHandler(DemandeDejaTraiteeException.class)
    public ResponseEntity<ErrorResponse> handleDemandeDejaTraitee(DemandeDejaTraiteeException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new ErrorResponse(HttpStatus.CONFLICT.value(), "Demande deja traitee", ex.getMessage()));
    }

    @ExceptionHandler(MedecinRattacheException.class)
    public ResponseEntity<ErrorResponse> handleMedecinRattache(MedecinRattacheException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new ErrorResponse(HttpStatus.CONFLICT.value(), "Medecin rattache", ex.getMessage()));
    }

    @ExceptionHandler(PatientExistantException.class)
    public ResponseEntity<ErrorResponse> handlePatientExistant(PatientExistantException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new ErrorResponse(HttpStatus.CONFLICT.value(), "Patient existant", ex.getMessage()));
    }

    @ExceptionHandler(QrCodeIntrouvableException.class)
    public ResponseEntity<ErrorResponse> handleQrCodeIntrouvable(QrCodeIntrouvableException ex) {
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_CONTENT)
                .body(new ErrorResponse(HttpStatus.UNPROCESSABLE_CONTENT.value(), "Code QR introuvable", ex.getMessage()));
    }

    @ExceptionHandler(FichierTropVolumineuxException.class)
    public ResponseEntity<ErrorResponse> handleFichierTropVolumineux(FichierTropVolumineuxException ex) {
        return ResponseEntity.status(HttpStatus.CONTENT_TOO_LARGE).contentType(MediaType.APPLICATION_JSON)
                .body(new ErrorResponse(HttpStatus.CONTENT_TOO_LARGE.value(), "Fichier trop volumineux", ex.getMessage()));
    }

    /**
     * Requete refusee par le serveur avant le controller (limites spring.servlet.multipart.*) :
     * meme reponse que le depassement detecte par le service. Le type JSON est force, aucun
     * controller n'ayant encore ete choisi pour negocier le format.
     */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ErrorResponse> handleMaxUploadSize(MaxUploadSizeExceededException ex) {
        return ResponseEntity.status(HttpStatus.CONTENT_TOO_LARGE).contentType(MediaType.APPLICATION_JSON)
                .body(new ErrorResponse(HttpStatus.CONTENT_TOO_LARGE.value(), "Fichier trop volumineux", MESSAGE_ENVOI_TROP_VOLUMINEUX));
    }

    /**
     * Seule limite du serveur pour l'import en lot (max-request-size) : la limite de 10 Mo par
     * fichier est verifiee fichier par fichier par le service, qui renvoie un 413 pour ce fichier seul.
     */
    static final String MESSAGE_ENVOI_TROP_VOLUMINEUX =
            "L'envoi depasse la taille totale maximale de 100 Mo : importez les fichiers en plusieurs fois";

    /**
     * Traduction d'une erreur survenue sur UN fichier d'un import en lot : memes code, erreur et
     * message que si ce fichier avait ete importe seul. Erreur imprevue : 500, sans son message.
     */
    public ErrorResponse erreurDeFichier(RuntimeException ex) {
        ResponseEntity<ErrorResponse> reponse;
        if (ex instanceof FichierTropVolumineuxException e) {
            reponse = handleFichierTropVolumineux(e);
        } else if (ex instanceof FichierNonPdfException e) {
            reponse = handleFichierNonPdf(e);
        } else if (ex instanceof QrCodeIntrouvableException e) {
            reponse = handleQrCodeIntrouvable(e);
        } else if (ex instanceof ResourceNotFoundException e) {
            reponse = handleNotFound(e);
        } else if (ex instanceof FicheSigneeExistanteException e) {
            reponse = handleFicheSigneeExistante(e);
        } else if (ex instanceof RegleGestionException e) {
            reponse = handleRegleGestion(e);
        } else {
            return new ErrorResponse(HttpStatus.INTERNAL_SERVER_ERROR.value(), "Erreur interne",
                    "L'import de ce fichier a echoue pour une raison imprevue : reessayez plus tard");
        }
        return reponse.getBody();
    }

    /**
     * Traduction d'une erreur survenue sur UNE fiche d'un visa ou d'un renvoi en lot : memes code,
     * erreur et message qu'une requete sur cette seule fiche. Erreur imprevue : 500, sans son message.
     */
    public ErrorResponse erreurDeDecision(RuntimeException ex) {
        ResponseEntity<ErrorResponse> reponse;
        if (ex instanceof ResourceNotFoundException e) {
            reponse = handleNotFound(e);
        } else if (ex instanceof ConflitEtatException e) {
            reponse = handleConflitEtat(e);
        } else if (ex instanceof RegleGestionException e) {
            reponse = handleRegleGestion(e);
        } else {
            return new ErrorResponse(HttpStatus.INTERNAL_SERVER_ERROR.value(), "Erreur interne",
                    "Le traitement de cette fiche a echoue pour une raison imprevue : reessayez plus tard");
        }
        return reponse.getBody();
    }

    @ExceptionHandler(FichierNonPdfException.class)
    public ResponseEntity<ErrorResponse> handleFichierNonPdf(FichierNonPdfException ex) {
        return ResponseEntity.status(HttpStatus.UNSUPPORTED_MEDIA_TYPE)
                .body(new ErrorResponse(HttpStatus.UNSUPPORTED_MEDIA_TYPE.value(), "Format de fichier non supporte", ex.getMessage()));
    }

    @ExceptionHandler(MissingServletRequestPartException.class)
    public ResponseEntity<ErrorResponse> handleMissingPart(MissingServletRequestPartException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ErrorResponse(HttpStatus.BAD_REQUEST.value(), "Requete invalide",
                        "La partie \"" + ex.getRequestPartName() + "\" (fichier PDF) est obligatoire"));
    }

    /**
     * Parametre d'adresse ou de requete au mauvais format : id qui n'est pas un UUID, statut
     * inconnu, numero de page non numerique...
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ErrorResponse(HttpStatus.BAD_REQUEST.value(), "Requete invalide",
                        "Valeur invalide pour le parametre \"" + ex.getName() + "\""));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(MethodArgumentNotValidException ex) {
        List<String> details = ex.getBindingResult().getFieldErrors().stream()
                .map(fe -> fe.getField() + " : " + fe.getDefaultMessage())
                .toList();
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ErrorResponse(HttpStatus.BAD_REQUEST.value(), "Validation echouee", "Un ou plusieurs champs sont invalides", details));
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ErrorResponse> handleConstraintViolation(ConstraintViolationException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ErrorResponse(HttpStatus.BAD_REQUEST.value(), "Validation echouee", ex.getMessage()));
    }

    /**
     * Corps JSON illisible. Cas le plus courant : un champ inconnu du DTO (rejete grace a
     * spring.jackson.deserialization.fail-on-unknown-properties=true), par exemple un
     * "examenParAppareil" imbrique envoye a PUT /api/consultations/{id} au lieu de son
     * endpoint dedie. On nomme le champ fautif pour que le client sache quoi corriger.
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleNotReadable(HttpMessageNotReadableException ex) {
        Throwable cause = ex.getMostSpecificCause();
        String message;
        if (cause instanceof UnrecognizedPropertyException upe) {
            message = "Champ inconnu dans la requete : " + upe.getPropertyName();
        } else if (cause instanceof InvalidFormatException ife && ife.getTargetType() != null
                && ife.getTargetType().isEnum() && nomDuChamp(ife) != null) {
            // Valeur d'enum inconnue (ex. "typeVisite": "AUTRE") : on nomme le champ, sans recopier la
            // valeur recue. Les autres formats invalides (booleen, UUID...) gardent le message generique.
            message = "Valeur invalide pour le champ \"" + nomDuChamp(ife) + "\"";
        } else {
            message = "Le corps de la requete est illisible ou mal forme";
        }
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ErrorResponse(HttpStatus.BAD_REQUEST.value(), "Requete invalide", message));
    }

    private static String nomDuChamp(JacksonException ex) {
        return ex.getPath().isEmpty() ? null : ex.getPath().get(ex.getPath().size() - 1).getPropertyName();
    }
}
