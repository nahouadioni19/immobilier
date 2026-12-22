package com.app.entities.administration;

import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.envers.Audited;

import com.app.entities.BaseEntityWithCodeLibelle;
import com.fasterxml.jackson.annotation.JsonIgnore;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;


@Audited
@Entity
@Table(name = "t_type_role")
@DynamicUpdate
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor

public class Typerole extends BaseEntityWithCodeLibelle {

    private static final long serialVersionUID = 1L;
    
	@OneToMany(mappedBy = "typeRole", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonIgnore
    private List<DroitAcces> droits = new ArrayList<>();

    public void addDroit(DroitAcces d) {
        d.setTypeRole(this);
        d.setModifiePar(getModifiePar());
        droits.add(d);
    }
	
    /*@OneToMany(mappedBy = "typeRole", fetch = FetchType.EAGER, cascade = CascadeType.ALL, orphanRemoval = true)
    private List<DroitAcces> droits;

    @PrePersist
    @PreUpdate
    public void prePersist() {
        if (droits != null)
            droits.stream().parallel().forEach(droit -> {
                droit.setTypeRole(this);
                droit.setModifiePar(getModifiePar());
            });
    }*/
}

