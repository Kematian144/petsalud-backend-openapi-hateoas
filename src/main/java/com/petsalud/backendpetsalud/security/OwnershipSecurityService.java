package com.petsalud.backendpetsalud.security;

import com.petsalud.backendpetsalud.entity.*;
import com.petsalud.backendpetsalud.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component("ownershipSecurity")
public class OwnershipSecurityService {

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private MascotaRepository mascotaRepository;

    @Autowired
    private CitaRepository citaRepository;

    @Autowired
    private ExpedienteMedicoRepository expedienteMedicoRepository;

    @Autowired
    private VentaRepository ventaRepository;

    @Autowired
    private NotificacionRepository notificacionRepository;

    @Autowired
    private RecompensaRepository recompensaRepository;

    private boolean hasAuthority(Authentication authentication, String authority) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return false;
        }
        return authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals(authority));
    }

    private Optional<Usuario> getUsuarioAutenticado(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return Optional.empty();
        }
        return usuarioRepository.findByEmail(authentication.getName());
    }

    public boolean esPropioUsuario(Long usuarioId, Authentication authentication) {
        if (hasAuthority(authentication, "ADMIN")) {
            return true;
        }
        return getUsuarioAutenticado(authentication)
                .map(u -> u.getId().equals(usuarioId))
                .orElse(false);
    }

    public boolean puedeConsultarUsuario(Long usuarioId, Authentication authentication) {
        if (hasAuthority(authentication, "ADMIN") || hasAuthority(authentication, "VETERINARIO")) {
            return true;
        }
        return esPropioUsuario(usuarioId, authentication);
    }

    public boolean esPropietarioMascota(Long mascotaId, Authentication authentication) {
        if (hasAuthority(authentication, "ADMIN")) {
            return true;
        }
        Optional<Usuario> usuario = getUsuarioAutenticado(authentication);
        if (usuario.isEmpty()) {
            return false;
        }
        return mascotaRepository.findById(mascotaId)
                .map(m -> m.getPropietario() != null && m.getPropietario().getId().equals(usuario.get().getId()))
                .orElse(false);
    }

    public boolean puedeConsultarMascota(Long mascotaId, Authentication authentication) {
        if (hasAuthority(authentication, "ADMIN") || hasAuthority(authentication, "VETERINARIO")) {
            return true;
        }
        return esPropietarioMascota(mascotaId, authentication);
    }

    public boolean puedeConsultarPorPropietario(Long propietarioId, Authentication authentication) {
        if (hasAuthority(authentication, "ADMIN") || hasAuthority(authentication, "VETERINARIO")) {
            return true;
        }
        return esPropioUsuario(propietarioId, authentication);
    }

    public boolean puedeAccederCita(Long citaId, Authentication authentication) {
        if (hasAuthority(authentication, "ADMIN") || hasAuthority(authentication, "VETERINARIO")) {
            return true;
        }
        Optional<Usuario> usuario = getUsuarioAutenticado(authentication);
        if (usuario.isEmpty()) {
            return false;
        }
        return citaRepository.findById(citaId)
                .map(c -> c.getMascota() != null
                        && c.getMascota().getPropietario() != null
                        && c.getMascota().getPropietario().getId().equals(usuario.get().getId()))
                .orElse(false);
    }

    public boolean puedeAgendarCita(Long mascotaId, Authentication authentication) {
        if (hasAuthority(authentication, "ADMIN") || hasAuthority(authentication, "VETERINARIO")) {
            return true;
        }
        return esPropietarioMascota(mascotaId, authentication);
    }

    public boolean puedeAccederExpediente(Long expedienteId, Authentication authentication) {
        if (hasAuthority(authentication, "ADMIN") || hasAuthority(authentication, "VETERINARIO")) {
            return true;
        }
        Optional<Usuario> usuario = getUsuarioAutenticado(authentication);
        if (usuario.isEmpty()) {
            return false;
        }
        return expedienteMedicoRepository.findById(expedienteId)
                .map(e -> e.getMascota() != null
                        && e.getMascota().getPropietario() != null
                        && e.getMascota().getPropietario().getId().equals(usuario.get().getId()))
                .orElse(false);
    }

    public boolean esPropietarioVenta(Long ventaId, Authentication authentication) {
        if (hasAuthority(authentication, "ADMIN")) {
            return true;
        }
        Optional<Usuario> usuario = getUsuarioAutenticado(authentication);
        if (usuario.isEmpty()) {
            return false;
        }
        return ventaRepository.findById(ventaId)
                .map(v -> v.getUsuario() != null && v.getUsuario().getId().equals(usuario.get().getId()))
                .orElse(false);
    }

    public boolean esPropietarioNotificacion(Long notificacionId, Authentication authentication) {
        if (hasAuthority(authentication, "ADMIN")) {
            return true;
        }
        Optional<Usuario> usuario = getUsuarioAutenticado(authentication);
        if (usuario.isEmpty()) {
            return false;
        }
        return notificacionRepository.findById(notificacionId)
                .map(n -> n.getUsuario() != null && n.getUsuario().getId().equals(usuario.get().getId()))
                .orElse(false);
    }

    public boolean esPropietarioRecompensa(Long recompensaId, Authentication authentication) {
        if (hasAuthority(authentication, "ADMIN")) {
            return true;
        }
        Optional<Usuario> usuario = getUsuarioAutenticado(authentication);
        if (usuario.isEmpty()) {
            return false;
        }
        return recompensaRepository.findById(recompensaId)
                .map(r -> r.getUsuario() != null && r.getUsuario().getId().equals(usuario.get().getId()))
                .orElse(false);
    }
}
