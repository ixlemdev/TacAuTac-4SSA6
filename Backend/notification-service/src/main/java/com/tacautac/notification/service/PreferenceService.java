package com.tacautac.notification.service;

import com.tacautac.notification.dto.PreferenceDto;
import com.tacautac.notification.entity.PreferenceNotification;
import com.tacautac.notification.repository.PreferenceRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PreferenceService {

    private final PreferenceRepository preferences;

    public PreferenceService(PreferenceRepository preferences) {
        this.preferences = preferences;
    }

    /** Préférences de l'utilisateur, ou les valeurs par défaut s'il n'a rien réglé. */
    @Transactional(readOnly = true)
    public PreferenceNotification trouver(String utilisateurId) {
        return preferences.findByUtilisateurId(utilisateurId)
                .orElseGet(() -> new PreferenceNotification(utilisateurId));
    }

    @Transactional
    public PreferenceDto modifier(String utilisateurId, PreferenceDto demande) {
        PreferenceNotification preference = trouver(utilisateurId);
        preference.modifier(demande.emailActif(), demande.tempsReelActif(), demande.typesDesactives());
        return PreferenceDto.depuis(preferences.save(preference));
    }
}
