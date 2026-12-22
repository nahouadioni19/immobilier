package com.app.repositories.administration;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.app.entities.administration.DroitAcces;
import com.app.entities.administration.Typerole;

public interface DroitAccesRepository extends JpaRepository<DroitAcces, Integer> {

    @Query("select d from DroitAcces d join fetch d.menu where d.typeRole.id in :roleIds")
    List<DroitAcces> findByRoles(@Param("roleIds") Collection<Integer> roleIds);
    
    public List<DroitAcces> findByTypeRole(Typerole typeRole);
    
    @Query("""
            select d from DroitAcces d
              join fetch d.menu m
            where d.typeRole.id in :typeRoleIds and m.actif = true
            """)
        List<DroitAcces> findByTypeRoles(@Param("typeRoleIds") Collection<Integer> typeRoleIds);
    
 // DroitAccesRepository : ajouter (conservez findByTypeRole(Typerole) existant)
    @Query("select d from DroitAcces d join fetch d.menu where d.typeRole.id = :id")
    List<DroitAcces> findAvecMenuByTypeRoleId(@Param("id") Integer typeRoleId);
    
 // DroitAccesRepository : ajouter
    @Query("select d from DroitAcces d join fetch d.menu where d.typeRole.id = :id")
    List<DroitAcces> findByTypeRole(@Param("id") Integer typeRoleId);

    @Modifying
    @Query("delete from DroitAcces d where d.typeRole.id = :id")
    void deleteByTypeRole(@Param("id") Integer typeRoleId);
    
    
}



/*package com.app.repositories.administration;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.app.entities.administration.DroitAcces;

public interface DroitAccesRepository extends JpaRepository<DroitAcces, Integer> {

    @Query("select d from DroitAcces d join fetch d.menu where d.typeRole.idt = :roleId")
    List<DroitAcces> findByRole(@Param("roleId") Integer roleId);

    void deleteByTypeRoleIdt(Integer roleId);
}*/

/*

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.app.entities.administration.DroitAcces;
import com.app.entities.administration.Typerole;


public interface DroitAccesRepository extends JpaRepository<DroitAcces, Integer> {

    public List<DroitAcces> findByTypeRole(Typerole typeRole);
}*/