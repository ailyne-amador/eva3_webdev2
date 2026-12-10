package com.practicas.api.audit;

import org.hibernate.envers.RevisionListener;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

public class AuditorRevisionListener implements RevisionListener {

    @Override
    public void newRevision(Object revisionEntity) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        // Envers usa system como actor cuando la revisión no tiene JWT.
        String usuario = authentication instanceof JwtAuthenticationToken jwt && authentication.isAuthenticated()
                ? jwt.getToken().getSubject()
                : "system";
        ((RevisionAuditoria) revisionEntity).setUsuario(usuario);
    }
}
