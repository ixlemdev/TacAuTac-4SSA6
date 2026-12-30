package com.tacautac.contenu.repository;

import com.tacautac.contenu.entity.Langue;
import com.tacautac.contenu.entity.NiveauCecrl;
import com.tacautac.contenu.entity.Parcours;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ParcoursRepository extends JpaRepository<Parcours, Long> {

    /** Les deux filtres sont facultatifs : un filtre null est ignoré. */
    @Query("""
            select p from Parcours p
            where (:langue is null or p.langue = :langue)
              and (:niveauCible is null or p.niveauCible = :niveauCible)
            order by p.id""")
    List<Parcours> rechercher(Langue langue, NiveauCecrl niveauCible);
}
