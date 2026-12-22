package com.app.entities.administration;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import jakarta.persistence.UniqueConstraint;

import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.envers.Audited;

import com.app.entities.BaseEntity;
import com.app.enums.ActionMenu;
import com.fasterxml.jackson.annotation.JsonIgnore;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Audited
@Entity
@Table(name = "t_droit_acces",
    uniqueConstraints = @UniqueConstraint(name = "uk_droit", columnNames = {"type_role_id", "menu_id", "action"}),
    indexes = {
        @Index(name = "idx_type_role", columnList = "type_role_id"),
        @Index(name = "idx_menu", columnList = "menu_id") })

@Getter 
@Setter 
@NoArgsConstructor 
@AllArgsConstructor 
@DynamicUpdate
public class DroitAcces extends BaseEntity {
    private static final long serialVersionUID = 1L;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JsonIgnore
    @JoinColumn(name = "type_role_id", nullable = false, referencedColumnName = "idt")
    private Typerole typeRole;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "menu_id", nullable = false, referencedColumnName = "idt")
    private Menu menu;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ActionMenu action;   // VOIR, CREER, MODIFIER, SUPPRIMER, EXPORTER, VALIDER...

    @Transient
    private String statut;
}