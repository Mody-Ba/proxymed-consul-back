package com.proxymed.suivi.service;

import com.proxymed.suivi.service.model.ContenuQrSuiviModel;
import com.proxymed.suivi.service.model.VisiteSuiviModel;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Construit le texte encode dans le QR code de la Fiche 2 : {"type":"FICHE_2_SUIVI","patientId":...,
 * "visiteId":...}. Le type distingue cette fiche de celle de la Fiche 1 (FICHE_1_CONSULTATION_INITIALE),
 * que l'import de la Fiche 1 est seul a accepter. Format inchange depuis l'ancien service de la Fiche 2 :
 * les fiches deja imprimees restent lisibles.
 */
@Component
public class GenerateurContenuQrSuivi {

    public static final String TYPE_FICHE_2_SUIVI = "FICHE_2_SUIVI";

    static final String CHAMP_TYPE = "type";
    static final String CHAMP_PATIENT = "patientId";
    static final String CHAMP_VISITE = "visiteId";

    private static final JsonMapper JSON = JsonMapper.builder().build();

    public String construire(VisiteSuiviModel visite) {
        Objects.requireNonNull(visite.patient(), "La visite doit porter son patient");
        return construire(ContenuQrSuiviModel.builder()
                .type(TYPE_FICHE_2_SUIVI)
                .patientId(visite.patient().id())
                .visiteId(visite.id())
                .build());
    }

    String construire(ContenuQrSuiviModel contenu) {
        Map<String, String> champs = new LinkedHashMap<>();
        champs.put(CHAMP_TYPE, Objects.requireNonNull(contenu.type(), "type"));
        champs.put(CHAMP_PATIENT, Objects.requireNonNull(contenu.patientId(), "patientId").toString());
        champs.put(CHAMP_VISITE, Objects.requireNonNull(contenu.visiteId(), "visiteId").toString());
        return JSON.writeValueAsString(champs);
    }
}
