package com.proxymed.suivi.service;

import com.proxymed.exception.ResourceNotFoundException;
import com.proxymed.service.PatientService;
import com.proxymed.suivi.repository.FicheSigneeSuiviRepository;
import com.proxymed.suivi.service.mappers.FicheSigneeSuiviMapper;
import com.proxymed.suivi.service.model.FicheSigneeSuiviModel;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * La seule entite JPA visible dans cette classe est FicheSigneeSuivi (l'aggregat propre a ce
 * service). La visite et le patient ne sont jamais manipules ici : leur existence est verifiee
 * via VisiteSuiviService et PatientService (Fiche 1).
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class FicheSigneeSuiviServiceImpl implements FicheSigneeSuiviService {

    private final FicheSigneeSuiviRepository ficheSigneeSuiviRepository;
    private final VisiteSuiviService visiteSuiviService;
    private final PatientService patientService;
    private final FicheSigneeSuiviMapper ficheSigneeSuiviMapper;

    @Override
    public FicheSigneeSuiviModel telecharger(UUID visiteId) {
        visiteSuiviService.findById(visiteId);
        return ficheSigneeSuiviRepository.findByVisite_Id(visiteId)
                .map(ficheSigneeSuiviMapper::toModel)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Aucune fiche signee importee pour la visite : " + visiteId));
    }

    @Override
    public List<FicheSigneeSuiviModel> findByPatient(UUID patientId) {
        patientService.findById(patientId);
        return ficheSigneeSuiviRepository.findResumesByPatientId(patientId)
                .stream().map(ficheSigneeSuiviMapper::toModel).toList();
    }
}
