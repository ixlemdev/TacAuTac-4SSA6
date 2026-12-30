package com.tacautac.examen;

import com.fasterxml.jackson.databind.*;
import com.tacautac.examen.entity.*;
import com.tacautac.examen.enums.*;
import static com.tacautac.examen.enums.StatutExamen.*;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.*;

@Service
class Resultats {
    static final String FIN = "examen.termine";
    private final Sessions sessions;
    private final Parties parties;
    private final Messages messages;
    private final ObjectMapper mapper;
    private final Attestations attestations;

    Resultats(Sessions sessions, Parties parties, Messages messages, ObjectMapper mapper, Attestations attestations) {
        this.sessions=sessions;
        this.parties=parties;
        this.messages=messages;
        this.mapper=mapper;
        this.attestations=attestations;
    }

    @Transactional
    public SessionExamen creer(String apprenant, NiveauCecrl niveau, Sujets.Tirage tirage) {
        var e = new SessionExamen();
        e.setApprenantId(apprenant);
        e.setCertification(tirage.certification());
        e.setLangue(tirage.langue());
        e.setNiveauVise(niveau);
        e.setSujetId(tirage.id());
        e.setDebutPreparation(LocalDateTime.now());
        sessions.save(e);
        for (var type : TypePartie.values()) {
            var p = new PartieEpreuve();
            p.setSessionExamen(e);
            p.setOrdre(type.ordinal()+1);
            p.setType(type);
            parties.save(p);
        }
        return e;
    }

    @Transactional
    @KafkaListener(topics={"analyse.terminee","analyse.echouee","analyse.validee"})
    public void recevoir(String contenu, @Header(KafkaHeaders.RECEIVED_TOPIC) String topic) {
        JsonNode n = json(contenu);
        if (n==null || (topic.equals("analyse.terminee") && !n.has("contexte")) || !n.path("examenId").canConvertToLong()
            || !"EXAMEN".equals(n.path("contexte").asText("EXAMEN"))) return;
        var e = sessions.findLockedById(n.get("examenId").asLong()).orElse(null);
        if (e==null || (n.has("apprenantId") && !e.getApprenantId().equals(n.get("apprenantId").asText()))) return;
        if (e.getStatut()==PASSAGE) {
            messages.save(new MessageExamen(e.getId(),topic,contenu));
        } else appliquer(e,topic,n);
    }

    private JsonNode json(String contenu) {
        try { return mapper.readTree(contenu); }
        catch (com.fasterxml.jackson.core.JsonProcessingException ex) { return null; }
    }

    void nettoyer(SessionExamen e) {
        messages.deleteAll(messages.findByExamenIdAndTopicNotOrderById(e.getId(),FIN));
    }

    void rejouer(SessionExamen e) {
        for (var m : messages.findByExamenIdAndTopicNotOrderById(e.getId(),FIN)) {
            appliquer(e,m.topic,json(m.contenu));
            messages.delete(m);
        }
    }

    private void appliquer(SessionExamen e, String topic, JsonNode n) {
        boolean correction = topic.equals("analyse.validee");
        if (e.getStatut()!=EN_ANALYSE && !(correction && e.getStatut()==TERMINE)) return;
        String analyse = n.path("analyseId").asText("");
        long audio = n.path("enregistrementId").asLong(-1);
        var liste = parties.findBySessionExamenIdOrderByOrdre(e.getId());
        var p = liste.stream().filter(x -> correction ? analyse.equals(x.getAnalyseId())
            : Objects.equals(audio,x.getEnregistrementId())).findFirst().orElse(null);
        if (p==null) return;
        if (topic.equals("analyse.echouee")) {
            if (p.getScore()==null) {
                e.setStatut(ECHEC_ANALYSE);
                e.setDateFin(LocalDateTime.now());
            }
            return;
        }
        var valeur = n.has("scoreGlobal") ? n.get("scoreGlobal") : n.path("scores").path("scoreGlobal");
        if (analyse.isBlank() || analyse.length()>100 || !valeur.isNumber()
            || !Double.isFinite(valeur.asDouble()) || valeur.asDouble()<0 || valeur.asDouble()>100) return;
        if (!correction && (p.getAnalyseId()!=null || parties.existsByAnalyseId(analyse))) return;
        if (correction && Boolean.TRUE.equals(p.getScoreValide()) && p.getScore().equals(valeur.asDouble())) return;
        p.setAnalyseId(analyse);
        p.setScore(valeur.asDouble());
        p.setScoreValide(correction);
        if (liste.size()!=2 || liste.stream().anyMatch(x -> x.getScore()==null)) return;
        double note = Math.round(liste.stream().mapToDouble(PartieEpreuve::getScore).sum()*100/8)/100.0;
        e.setNoteEstimee(note);
        // Épreuve calibrée sur le niveau visé. Une réussite ne certifie pas un niveau supérieur.
        int rang = e.getNiveauVise().ordinal();
        e.setNiveauAtteint(NiveauCecrl.values()[note>=12.5 ? rang : Math.max(0,rang-1)]);
        e.setStatut(TERMINE);
        if (e.getDateFin()==null) e.setDateFin(LocalDateTime.now());
        if (note<12.5) attestations.findBySessionExamenId(e.getId())
            .ifPresent(a -> a.setStatut(StatutAttestation.REVOQUEE));
        var payload = mapper.valueToTree(Map.of("examenId",e.getId(),"apprenantId",e.getApprenantId(),
            "langue",e.getLangue(),"certification",e.getCertification(),"noteEstimee",note,
            "niveauAtteint",e.getNiveauAtteint(),"correction",correction));
        messages.save(new MessageExamen(e.getId(),FIN,payload.toString()));
    }
}
