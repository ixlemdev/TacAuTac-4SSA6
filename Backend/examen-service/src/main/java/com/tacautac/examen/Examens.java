package com.tacautac.examen;

import com.tacautac.examen.entity.*;
import com.tacautac.examen.enums.*;
import static com.tacautac.examen.enums.StatutExamen.*;
import org.springframework.http.*;
import static org.springframework.http.HttpStatus.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.cloud.client.circuitbreaker.CircuitBreakerFactory;
import org.springframework.data.domain.PageRequest;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.net.URI;
import java.time.LocalDateTime;
import java.util.*;

@RestController
@RequestMapping("/api/examens")
class Examens {
    private final Sessions sessions;
    private final Parties parties;
    private final Sujets sujets;
    private final Resultats resultats;
    private final Attestations attestations;
    private final Profils profils;
    private final CircuitBreakerFactory<?,?> circuits;

    Examens(Sessions sessions, Parties parties, Sujets sujets, Resultats resultats, Attestations attestations,
            Profils profils, CircuitBreakerFactory<?,?> circuits) {
        this.sessions = sessions;
        this.parties = parties;
        this.sujets = sujets;
        this.resultats = resultats;
        this.attestations = attestations;
        this.profils = profils;
        this.circuits = circuits;
    }

    record Demande(@Size(max=80) String certification, Langue langue, @NotNull NiveauCecrl niveauVise) {}
    record Transition(@NotNull StatutExamen statut, @Positive Long monologueId, @Positive Long interactionId) {}
    record Partie(TypePartie type, Integer ordre, Long enregistrementId, Double score, Boolean valide) {}
    record Certificat(Long id, String codeVerification, StatutAttestation statut) {}
    record Detail(SessionExamen examen, List<Partie> parties, Certificat attestation) {}
    record Creation(SessionExamen examen, Map<String,Object> sujet) {}
    record Liste(List<SessionExamen> examens, long total, int page) {}
    record Bilan(String statut, Double noteSur25, NiveauCecrl niveauAtteint, List<Partie> parties,
                 List<String> conseils) {}

    static void verifier(boolean ok, HttpStatus code, String message) {
        if (!ok) throw new ResponseStatusException(code, message);
    }

    static boolean role(Jwt jwt, String role) {
        return jwt.getClaim("realm_access") instanceof Map<?,?> realm
            && realm.get("roles") instanceof List<?> roles && roles.contains(role);
    }

    /** L'apprenant lui-même, un ADMIN, ou un FORMATEUR qui a cet apprenant dans un de ses groupes (demandé à MS1). */
    private void lecture(Jwt jwt, String id) {
        if (id.equals(jwt.getSubject()) || role(jwt,"ADMIN")) return;
        verifier(role(jwt,"FORMATEUR"), FORBIDDEN, "Accès refusé");
        String bearer = "Bearer "+jwt.getTokenValue();
        var communs = circuits.create("profil").run(() -> profils.groupes(jwt.getSubject(),id,bearer),
            ex -> { throw new ResponseStatusException(SERVICE_UNAVAILABLE,"Profil indisponible : groupe non vérifié"); });
        verifier(!communs.isEmpty(), FORBIDDEN, "Cet apprenant n'est dans aucun de vos groupes");
    }

    @PostMapping
    @Operation(summary="Tirer un sujet et démarrer la préparation")
    ResponseEntity<Creation> creer(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody Demande demande) {
        verifier(role(jwt,"APPRENANT") && jwt.getSubject()!=null, FORBIDDEN, "Apprenant requis");
        var tirage = sujets.tirer(jwt, demande);
        var examen = resultats.creer(jwt.getSubject(), demande.niveauVise(), tirage);
        return ResponseEntity.created(URI.create("/api/examens/"+examen.getId()))
            .body(new Creation(examen,tirage.sujet()));
    }

    private SessionExamen lire(Long id, Jwt jwt) {
        var e = sessions.findById(id).orElseThrow(() -> new ResponseStatusException(NOT_FOUND));
        lecture(jwt,e.getApprenantId());
        return e;
    }

    private Detail detail(SessionExamen e) {
        return new Detail(e, parties.findBySessionExamenIdOrderByOrdre(e.getId()).stream()
            .map(p -> new Partie(p.getType(),p.getOrdre(),p.getEnregistrementId(),p.getScore(),p.getScoreValide())).toList(),
            attestations.findBySessionExamenId(e.getId())
                .map(a -> new Certificat(a.getId(),a.getCodeVerification(),a.getStatut())).orElse(null));
    }

    @GetMapping("/{id}")
    Detail obtenir(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return detail(lire(id,jwt));
    }

    @GetMapping
    @Operation(summary="Mes épreuves ; celles d'un apprenant (FORMATEUR) ; toutes (ADMIN sans apprenantId)")
    Liste liste(@AuthenticationPrincipal Jwt jwt, @RequestParam(required=false) String apprenantId,
                @RequestParam(required=false) StatutExamen statut, @RequestParam(defaultValue="0") int page,
                @RequestParam(defaultValue="10") int size) {
        String id = apprenantId == null ? jwt.getSubject() : apprenantId;
        verifier(id != null && page>=0 && size>0 && size<=100, BAD_REQUEST, "Pagination ou apprenant invalide");
        var req = PageRequest.of(page,size);
        if (apprenantId==null && role(jwt,"ADMIN")) {
            var toutes = statut==null ? sessions.findAllByOrderByIdDesc(req) : sessions.findByStatutOrderByIdDesc(statut,req);
            return new Liste(toutes.getContent(),toutes.getTotalElements(),page);
        }
        lecture(jwt,id);
        var liste = statut == null ? sessions.findByApprenantIdOrderByIdDesc(id,req)
            : sessions.findByApprenantIdAndStatutOrderByIdDesc(id,statut,req);
        return new Liste(liste.getContent(),liste.getTotalElements(),page);
    }

    @Transactional
    @PatchMapping("/{id}/statut")
    @Operation(summary="Passer à PASSAGE, associer les deux enregistrements pour EN_ANALYSE ou annuler")
    Detail transition(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody Transition t) {
        var e = sessions.findLockedById(id).orElseThrow(() -> new ResponseStatusException(NOT_FOUND));
        verifier(e.getApprenantId().equals(jwt.getSubject()),FORBIDDEN,"Propriétaire requis");
        var avant = e.getStatut();
        if (avant==PREPARATION && t.statut()==PASSAGE) {
            e.setDebutPassage(LocalDateTime.now());
        } else if (avant==PASSAGE && t.statut()==EN_ANALYSE) {
            verifier(t.monologueId()!=null && t.interactionId()!=null && !t.monologueId().equals(t.interactionId()),
                BAD_REQUEST, "Deux identifiants d'enregistrement distincts sont requis");
            for (var p : parties.findBySessionExamenIdOrderByOrdre(id)) {
                p.setEnregistrementId(p.getType()==TypePartie.MONOLOGUE ? t.monologueId() : t.interactionId());
            }
            parties.flush();
        } else if ((avant==PREPARATION || avant==PASSAGE) && t.statut()==ANNULE) {
            e.setDateFin(LocalDateTime.now());
            resultats.nettoyer(e);
        } else throw new ResponseStatusException(CONFLICT,"Transition interdite");
        e.setStatut(t.statut());
        if (t.statut()==EN_ANALYSE) resultats.rejouer(e);
        return detail(e);
    }

    @GetMapping("/{id}/bilan")
    Bilan bilan(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        var e = lire(id,jwt);
        String statut = switch (e.getStatut()) {
            case PREPARATION, PASSAGE, EN_ANALYSE -> "EN_COURS";
            default -> e.getStatut().name();
        };
        var notes = detail(e).parties();
        var conseils = notes.stream().filter(p -> p.score()!=null && p.score()<70)
            .map(p -> p.type()==TypePartie.MONOLOGUE ? "Structurer le monologue en trois idées."
                : "Reformuler la question avant de répondre.").toList();
        return new Bilan(statut,e.getNoteEstimee(),e.getNiveauAtteint(),notes,conseils);
    }
}

@RestControllerAdvice
class Conflits {
    @ExceptionHandler(org.springframework.dao.DataIntegrityViolationException.class)
    ProblemDetail conflit() {
        return ProblemDetail.forStatusAndDetail(CONFLICT,"Enregistrement ou attestation déjà associé");
    }
}
