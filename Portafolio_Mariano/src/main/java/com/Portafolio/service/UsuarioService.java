
package com.Portafolio.service;

import com.Portafolio.domain.Rol;
import com.Portafolio.domain.Usuario;
import com.Portafolio.repository.RolRepository;
import com.Portafolio.repository.UsuarioRepository;
import java.io.IOException;
import java.util.List;
import java.util.Optional;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final RolRepository rolRepository;
    private final LocalStorageService localStorageService;
    private final PasswordEncoder passwordEncoder;

    public UsuarioService(
            UsuarioRepository usuarioRepository,
            RolRepository rolRepository,
            LocalStorageService localStorageService,
            PasswordEncoder passwordEncoder) {

        this.usuarioRepository = usuarioRepository;
        this.rolRepository = rolRepository;
        this.localStorageService = localStorageService;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public List<Usuario> getUsuarios(boolean activo) {
        if (activo) {
            return usuarioRepository.findByActivoTrue();
        }

        return usuarioRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Optional<Usuario> getUsuario(Integer idUsuario) {
        return usuarioRepository.findById(idUsuario);
    }

    @Transactional(readOnly = true)
    public Optional<Usuario> getUsuarioPorUsername(String username) {
        return usuarioRepository.findByUsername(username);
    }

    @Transactional(readOnly = true)
    public Optional<Usuario> getUsuarioPorUsernameYPassword(
            String username, String password) {

        return usuarioRepository.findByUsernameAndPassword(
                username, password);
    }

    @Transactional(readOnly = true)
    public Optional<Usuario> getUsuarioPorUsernameOCorreo(
            String username, String correo) {

        return usuarioRepository.findByUsernameOrCorreo(
                username, correo);
    }

    @Transactional(readOnly = true)
    public boolean existeUsuarioPorUsernameOCorreo(
            String username, String correo) {

        return usuarioRepository.existsByUsernameOrCorreo(
                username, correo);
    }

    @Transactional(readOnly = true)
    public List<Rol> getRoles() {
        return rolRepository.findAll();
    }

    @Transactional
    public void save(
            Usuario usuario,
            MultipartFile imagenFile,
            boolean encriptaClave) {

        Integer idUsuario = usuario.getIdUsuario();

        // Comprobar que el username no esté duplicado.
        Optional<Usuario> usuarioConUsername =
                usuarioRepository.findByUsername(usuario.getUsername());

        if (usuarioConUsername.isPresent()
                && (idUsuario == null
                || !usuarioConUsername.get().getIdUsuario().equals(idUsuario))) {

            throw new DataIntegrityViolationException(
                    "El nombre de usuario ya está en uso.");
        }

        // Comprobar que el correo no esté duplicado.
        if (usuario.getCorreo() != null
                && !usuario.getCorreo().isBlank()) {

            Optional<Usuario> usuarioConCorreo =
                    usuarioRepository.findByUsernameOrCorreo(
                            null, usuario.getCorreo());

            if (usuarioConCorreo.isPresent()
                    && (idUsuario == null
                    || !usuarioConCorreo.get().getIdUsuario().equals(idUsuario))) {

                throw new DataIntegrityViolationException(
                        "El correo ya está en uso.");
            }
        }

        boolean asignarRol = false;

        if (idUsuario == null) {

            if (usuario.getPassword() == null
                    || usuario.getPassword().isBlank()) {

                throw new IllegalArgumentException(
                        "La contraseña es obligatoria para nuevos usuarios.");
            }

            if (encriptaClave) {
                usuario.setPassword(
                        passwordEncoder.encode(usuario.getPassword()));
            }

            asignarRol = true;

        } else {

            Usuario usuarioExistente =
                    usuarioRepository.findById(idUsuario)
                            .orElseThrow(() ->
                                    new IllegalArgumentException(
                                            "Usuario no encontrado."));

            // Si no se escribe una contraseña nueva,
            // conservar la contraseña cifrada existente.
            if (usuario.getPassword() == null
                    || usuario.getPassword().isBlank()) {

                usuario.setPassword(usuarioExistente.getPassword());

            } else if (encriptaClave) {

                usuario.setPassword(
                        passwordEncoder.encode(usuario.getPassword()));
            }
        }

        // Conservar la imagen anterior si no se carga otra.
        if (idUsuario != null) {
            Usuario usuarioExistente =
                    usuarioRepository.findById(idUsuario)
                            .orElseThrow(() ->
                                    new IllegalArgumentException(
                                            "Usuario no encontrado."));

            if (imagenFile == null || imagenFile.isEmpty()) {
                usuario.setRutaImagen(usuarioExistente.getRutaImagen());
            }
        }

        Usuario usuarioGuardado = usuarioRepository.save(usuario);

        // Guardar imagen nueva si se proporcionó.
        if (imagenFile != null && !imagenFile.isEmpty()) {
            try {
                String rutaImagen =
                        localStorageService.guardarImagen(imagenFile);

                usuarioGuardado.setRutaImagen(rutaImagen);
                usuarioRepository.save(usuarioGuardado);

            } catch (IOException e) {
                throw new IllegalStateException(
                        "No se pudo guardar la imagen del usuario.", e);
            }
        }

        // Asignar USER automáticamente a los usuarios nuevos.
        if (asignarRol) {
            asignarRolPorUsername(
                    usuarioGuardado.getUsername(), "USER");
        }
    }

    @Transactional
    public void delete(Integer idUsuario) {

        Usuario usuario = usuarioRepository.findById(idUsuario)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "El usuario no existe."));

        // Eliminación lógica para conservar facturas e historial.
        usuario.setActivo(false);

        usuarioRepository.save(usuario);
    }

    @Transactional
    public Usuario asignarRolPorUsername(
            String username, String rolStr) {

        Usuario usuario = usuarioRepository.findByUsername(username)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Usuario no encontrado: " + username));

        Rol rol = rolRepository.findByRol(rolStr)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Rol no encontrado: " + rolStr));

        usuario.getRoles().add(rol);

        return usuarioRepository.save(usuario);
    }

    @Transactional(readOnly = true)
    public List<String> getRolesNombres() {

        return rolRepository.findAll().stream()
                .map(Rol::getRol)
                .toList();
    }

    @Transactional
    public Usuario eliminarRol(String username, Integer idRol) {

        Usuario usuario = usuarioRepository.findByUsername(username)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Usuario no encontrado: " + username));

        usuario.getRoles().removeIf(
                rol -> rol.getIdRol().equals(idRol));

        return usuarioRepository.save(usuario);
    }
}
