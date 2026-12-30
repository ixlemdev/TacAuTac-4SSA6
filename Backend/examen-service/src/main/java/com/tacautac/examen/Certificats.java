package com.tacautac.examen;

import com.tacautac.examen.entity.Attestation;
import com.tacautac.examen.enums.*;
import static com.tacautac.examen.Examens.*;
import static org.springframework.http.HttpStatus.*;
import org.springframework.http.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.net.URI;
import java.time.LocalDateTime;
import java.util.UUID;

@RestController
@RequestMapping("/api")
@Transactional
class Certificats {
    private final Sessions sessions;
    private final Attestations attestations;
    private final String gateway;

    Certificats(Sessions sessions, Attestations attestations, @Value("${examen.gateway}") String gateway) {
        this.sessions=sessions;
        this.attestations=attestations;
        this.gateway=gateway;
    }

    record Verification(NiveauCecrl niveau, LocalDateTime dateEmission, StatutAttestation statut, String mention) {}
    record Emission(Long id, String codeVerification, String verification) {}
    record Revocation(StatutAttestation statut) {}

    private String url(Attestation a) {
        return gateway+"/api/attestations/verifications/"+a.getCodeVerification();
    }

    private Verification vue(Attestation a) {
        return new Verification(a.getNiveauAtteint(),a.getDateEmission(),a.getStatut(),a.getMentionIndicative());
    }

    @PostMapping("/examens/{id}/attestation")
    ResponseEntity<Emission> emettre(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        verifier(role(jwt,"ADMIN"),FORBIDDEN,"Administrateur requis");
        var e = sessions.findLockedById(id).orElseThrow(() -> new ResponseStatusException(NOT_FOUND));
        verifier(e.getStatut()==StatutExamen.TERMINE && e.getNoteEstimee()>=12.5
            && attestations.findBySessionExamenId(id).isEmpty(),CONFLICT,"Niveau non atteint ou attestation existante");
        var a = new Attestation();
        a.setCodeVerification(UUID.randomUUID().toString());
        a.setSessionExamen(e);
        a.setDateEmission(LocalDateTime.now());
        a.setNiveauAtteint(e.getNiveauAtteint());
        a.setMentionIndicative("Attestation interne et indicative, non officielle.");
        attestations.save(a);
        return ResponseEntity.created(URI.create("/api/attestations/"+a.getId()+"/pdf"))
            .body(new Emission(a.getId(),a.getCodeVerification(),url(a)));
    }

    @GetMapping("/attestations/verifications/{code}")
    @io.swagger.v3.oas.annotations.security.SecurityRequirements
    Verification verification(@PathVariable String code) {
        return vue(attestations.findByCodeVerification(code).orElseThrow(() -> new ResponseStatusException(NOT_FOUND)));
    }

    @PatchMapping("/attestations/{id}/statut")
    Verification revoquer(@PathVariable Long id, @RequestBody Revocation demande, @AuthenticationPrincipal Jwt jwt) {
        verifier(role(jwt,"ADMIN"),FORBIDDEN,"Administrateur requis");
        verifier(demande.statut()==StatutAttestation.REVOQUEE,BAD_REQUEST,"Seule la révocation est autorisée");
        var a = attestations.findById(id).orElseThrow(() -> new ResponseStatusException(NOT_FOUND));
        a.setStatut(StatutAttestation.REVOQUEE);
        return vue(a);
    }

    @GetMapping(value="/attestations/{id}/pdf", produces="application/pdf")
    ResponseEntity<byte[]> pdf(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) throws Exception {
        var a = attestations.findById(id).orElseThrow(() -> new ResponseStatusException(NOT_FOUND));
        verifier(role(jwt,"ADMIN") || a.getSessionExamen().getApprenantId().equals(jwt.getSubject()),
            FORBIDDEN,"Accès refusé");
        verifier(a.getStatut()==StatutAttestation.VALIDE,CONFLICT,"Attestation révoquée");
        return ResponseEntity.ok().header("Content-Disposition","attachment; filename=attestation-"+id+".pdf")
            .cacheControl(CacheControl.noStore()).body(DocumentPdf.generer(a,url(a)));
    }
}
