package com.tacautac.seance.service;

import com.tacautac.seance.entity.Enregistrement;
import com.tacautac.seance.entity.FormatAudio;
import com.tacautac.seance.entity.SeanceEntrainement;
import com.tacautac.seance.entity.StatutAnalyse;
import com.tacautac.seance.entity.StatutSeance;
import com.tacautac.seance.repository.EnregistrementRepository;
import com.tacautac.seance.repository.SeanceRepository;
import com.tacautac.seance.securite.Acces;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import com.tacautac.seance.dto.AudioDto;
import com.tacautac.seance.dto.AudioRecuEvent;
import org.springframework.context.ApplicationEventPublisher;
import com.tacautac.seance.dto.AnalyseTermineeEvent;
import com.tacautac.seance.dto.AnalyseEchoueeEvent;
import com.tacautac.seance.dto.EnregistrementSupprimeEvent;

@Service
public class EnregistrementService {

    private final SeanceRepository seances;
    private final EnregistrementRepository enregistrements;
    private final ApplicationEventPublisher evenements;
    private final Acces acces;
    private final Path dossierAudio;
    private final int dureeMaxSec;

    public EnregistrementService(SeanceRepository seances, EnregistrementRepository enregistrements,
                                 ApplicationEventPublisher evenements, Acces acces,
                                 @Value("${tacautac.stockage.dossier-audio:./uploads/audio}") String dossierAudio,
                                 @Value("${tacautac.stockage.duree-max-sec:60}") int dureeMaxSec)
    {
        this.seances = seances;
        this.enregistrements = enregistrements;
        this.evenements = evenements;
        this.acces = acces;
        this.dossierAudio = Path.of(dossierAudio);
        this.dureeMaxSec = dureeMaxSec;
    }

    @Transactional
    public Enregistrement deposer(Long seanceId, MultipartFile fichier, int dureeSec) {
        //la seance existe + pas terminee
        SeanceEntrainement seance = seances.findById(seanceId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Séance introuvable : " + seanceId));
        acces.verifierProprietaire(seance.getApprenantId());
        if (seance.getStatut() == StatutSeance.TERMINEE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La séance est terminée");
        }

        //audio correct
        if (fichier.isEmpty() || dureeSec < 1 || dureeSec > dureeMaxSec) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "L'audio doit durer entre 1 et " + dureeMaxSec + " secondes");
        }
        FormatAudio format = trouverFormat(fichier.getContentType());

        // ranger le fichier sur le disque
        String chemin = seanceId + "/" + UUID.randomUUID() + "." + format.name().toLowerCase();
        ranger(fichier, chemin);

        // noter l'enregistrement en base, la seance attend maintenant l'analyse
        seance.changerStatut(StatutSeance.EN_ANALYSE);
        Enregistrement enregistrement = enregistrements.save(new Enregistrement(seance, chemin, format, dureeSec,
                fichier.getSize(), LocalDateTime.now(), StatutAnalyse.EN_ATTENTE, null, null));

        // prevenir MS-IA
        evenements.publishEvent(new AudioRecuEvent(enregistrement.getId(), seanceId, seance.getApprenantId(),
                seance.getLangue(), seance.getNiveau(), seance.getSujetId(), seance.getContexte(),
                seance.getExamenId(), enregistrement.getDateDepot().toString()));
        return enregistrement;
    }
    @Transactional
    public void noterAnalyse(AnalyseTermineeEvent evenement) {
        // retrouver l'enregistrement if found
        Enregistrement enregistrement = enregistrements.findById(evenement.enregistrementId()).orElse(null);
        if (enregistrement == null || enregistrement.getAnalyseId() != null) {
            System.out.println("Message ignoré : enregistrement supprimé ou déjà noté");
            return;
        }

        // rangernote
        enregistrement.noter(evenement.analyseId(), evenement.scoreGlobal());
        enregistrements.save(enregistrement);
        mettreAJourSeance(enregistrement.getSeanceId());

    }
    @Transactional
    public void corrigerNote(AnalyseTermineeEvent evenement) {
        enregistrements.findById(evenement.enregistrementId())
                .ifPresent(e -> e.noter(evenement.analyseId(), evenement.scoreGlobal()));
    }
    @Transactional
    public void noterEchec(AnalyseEchoueeEvent evenement) {
        Enregistrement enregistrement = enregistrements.findById(evenement.enregistrementId()).orElse(null);
        if (enregistrement == null || enregistrement.getStatutAnalyse() != StatutAnalyse.EN_ATTENTE) {
            System.out.println("Message ignoré : enregistrement supprimé ou déjà traité");
            return;
        }
        enregistrement.echouer();
        enregistrements.save(enregistrement);
        mettreAJourSeance(enregistrement.getSeanceId());
    }
    @Transactional
    public void supprimer(Long id) {
        Enregistrement enregistrement = trouver(id);
        SeanceEntrainement seance = seances.findById(enregistrement.getSeanceId()).orElseThrow();
        acces.verifierProprietaire(seance.getApprenantId());

        // effacer la ligne en base + disk
        enregistrements.delete(enregistrement);
        effacer(enregistrement.getCheminFichier());

        // update seance (si pas terminee)
        if (seance.getStatut() != StatutSeance.TERMINEE) {
            if (enregistrements.existsBySeance_Id(seance.getId())) {
                mettreAJourSeance(seance.getId());
            } else {
                seance.changerStatut(StatutSeance.EN_COURS);
            }
        }

        // prevenir les autres services
        evenements.publishEvent(new EnregistrementSupprimeEvent(id, enregistrement.getAnalyseId(),
                seance.getApprenantId()));
    }

    @Transactional(readOnly = true)
    public List<Enregistrement> lister(Long seanceId) {
        SeanceEntrainement seance = seances.findById(seanceId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Séance introuvable : " + seanceId));
        acces.verifierLecture(seance.getApprenantId());
        return enregistrements.findBySeance_IdOrderByDateDepotAsc(seanceId);
    }

    @Transactional(readOnly = true)
    public Enregistrement consulter(Long id) {
        Enregistrement enregistrement = trouver(id);
        acces.verifierLecture(enregistrement.getSeance().getApprenantId());
        return enregistrement;
    }

    /** Le fichier audio, pour l'apprenant, son formateur, ou MS-IA (role SERVICE) qui doit l'analyser. */
    @Transactional(readOnly = true)
    public AudioDto audio(Long id) {
        Enregistrement enregistrement = trouver(id);
        if (!acces.aRole("SERVICE")) {
            acces.verifierLecture(enregistrement.getSeance().getApprenantId());
        }
        Resource fichier = new FileSystemResource(dossierAudio.resolve(enregistrement.getCheminFichier()));
        if (!fichier.exists()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Fichier audio introuvable : " + id);
        }
        return new AudioDto(fichier, enregistrement.getFormat().typeMime());
    }

    private Enregistrement trouver(Long id) {
        return enregistrements.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Enregistrement introuvable : " + id));
    }

    private void effacer(String chemin) {
        try {
            Files.deleteIfExists(dossierAudio.resolve(chemin));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private void mettreAJourSeance(Long seanceId) {
        // un audio attend encore : la seance reste EN_ANALYSE
        if (enregistrements.existsBySeance_IdAndStatutAnalyse(seanceId, StatutAnalyse.EN_ATTENTE)) {
            return;
        }
        boolean echec = enregistrements.existsBySeance_IdAndStatutAnalyse(seanceId, StatutAnalyse.ECHEC);
        StatutSeance statut = echec ? StatutSeance.ECHEC_ANALYSE : StatutSeance.ANALYSEE;
        seances.findById(seanceId).ifPresent(seance -> seance.changerStatut(statut));
    }

    private FormatAudio trouverFormat(String type) {
        // "audio/webm;codecs=opus" devient "audio/webm"
        return switch (String.valueOf(type).split(";")[0]) {
            case "audio/webm" -> FormatAudio.WEBM;
            case "audio/ogg" -> FormatAudio.OGG;
            case "audio/wav", "audio/x-wav" -> FormatAudio.WAV;
            case "audio/mpeg" -> FormatAudio.MP3;
            default -> throw new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                    "Formats acceptés : webm, ogg, wav, mp3");
        };
    }

    private void ranger(MultipartFile fichier, String chemin) {
        Path cible = dossierAudio.resolve(chemin);
        try (InputStream contenu = fichier.getInputStream()) {
            Files.createDirectories(cible.getParent());
            Files.copy(contenu, cible);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}