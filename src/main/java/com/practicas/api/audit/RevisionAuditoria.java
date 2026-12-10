package com.practicas.api.audit;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.envers.RevisionEntity;
import org.hibernate.envers.RevisionMapping;

@Entity
@Table(name = "revinfo")
@RevisionEntity(AuditorRevisionListener.class)
@Getter
@Setter
public class RevisionAuditoria extends RevisionMapping {

    @Column(name = "usuario", nullable = false, length = 120)
    private String usuario;
}
