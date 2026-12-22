package com.app.entities.administration;

import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.envers.Audited;

import com.app.entities.BaseEntityWithCodeLibelle;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Audited
@Entity
@Table(name = "t_menu", indexes = @Index(name = "idx_menu_parent", columnList = "parent_id"))
@Getter 
@Setter 
@NoArgsConstructor
@DynamicUpdate
public class Menu extends BaseEntityWithCodeLibelle {
    private static final long serialVersionUID = 1L;

    private String icone;          // ex: "fa-gauge"
    private String url;            // null pour un groupe
    private int ordre;

    @Column(nullable = false)
    private boolean actif = true;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_id", referencedColumnName = "idt")
    private Menu parent;
}