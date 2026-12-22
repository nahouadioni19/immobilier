package com.app.repositories.administration;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.app.entities.administration.Menu;

public interface MenuRepository extends JpaRepository<Menu, Integer> {

    List<Menu> findByActifTrueOrderByOrdreAsc();
    
    @Query("""
            select m from Menu m
              left join fetch m.parent
            where m.actif = true
            order by m.ordre
            """)
        List<Menu> findByActifTrueOrderByOrdre();
}


/*package com.app.repositories.administration;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.app.entities.administration.Menu;

public interface MenuRepository extends JpaRepository<Menu, Integer> {
    List<Menu> findByActifTrueOrderByOrdreAsc();
}*/

