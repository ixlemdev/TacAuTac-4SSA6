package com.tacautac.contenu.repository;

import com.tacautac.contenu.entity.Critere;
import com.tacautac.contenu.entity.Exercice;
import com.tacautac.contenu.entity.NiveauCecrl;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ExerciceRepository extends JpaRepository<Exercice, Long> {

    /** Le niveau est celui du sujet. Un sujet archivé n'est plus proposé. */
    @Query("""
            select e from Exercice e join fetch e.sujet s
            where e.critereCible = :critere and s.niveau = :niveau and s.actif = true
            order by e.id""")
    List<Exercice> recommandes(Critere critere, NiveauCecrl niveau);
}
