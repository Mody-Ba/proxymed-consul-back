package com.proxymed.suivi.repository;

import com.proxymed.suivi.entity.VisiteSuivi;
import com.proxymed.suivi.enums.StatutVisite;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface VisiteSuiviRepository extends JpaRepository<VisiteSuivi, UUID> {

    long countByPatientId(UUID patientId);

    List<VisiteSuivi> findByPatientIdOrderByNumeroVisiteDesc(UUID patientId);

    List<VisiteSuivi> findByStatutOrderByDateSignatureJuniorAsc(StatutVisite statut);

    /** Le medecin est-il junior ou senior d'au moins une visite (refus de sa suppression) ? */
    boolean existsByMedecinJuniorIdOrMedecinSeniorId(Long medecinJuniorId, Long medecinSeniorId);
}
