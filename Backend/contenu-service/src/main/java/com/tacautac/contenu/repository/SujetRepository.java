package com.tacautac.contenu.repository;

import com.tacautac.contenu.entity.Langue;
import com.tacautac.contenu.entity.NiveauCecrl;
import com.tacautac.contenu.entity.Sujet;
import com.tacautac.contenu.entity.TypeTache;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface SujetRepository extends JpaRepository<Sujet, Long> {

    /** Sujets actifs. Les quatre filtres sont facultatifs : un filtre null est ignoré. */
    @Query("""
            select s from Sujet s
            where s.actif = true
              and (:langue is null or s.langue = :langue)
              and (:niveau is null or s.niveau = :niveau)
              and (:type is null or s.typeTache = :type)
              and (:certification is null or s.certification = :certification)
            order by s.id""")
    Page<Sujet> rechercher(Langue langue, NiveauCecrl niveau, TypeTache type, String certification, Pageable page);

    /** Identifiants des sujets actifs parmi lesquels tirer au sort. */
    @Query("""
            select s.id from Sujet s
            where s.actif = true and s.langue = :langue and s.niveau = :niveau
              and (:certification is null or s.certification = :certification)""")
    List<Long> idsPourTirage(Langue langue, NiveauCecrl niveau, String certification);
}
