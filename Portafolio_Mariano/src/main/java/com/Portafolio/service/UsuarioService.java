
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

    public UsuarioService(UsuarioRepository usuarioRepository,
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
        return usuarioRepository.findByUsernameAndPassword(username, password);
    }

    @Transactional(readOnly = true)
    public Optional<Usuario> getUsuarioPorUsernameOCorreo(
            String username, String correo) {
        return usuarioRepository.findByUsernameOrCorreo(username, correo);
    }

    @Transactional(readOnly = true)
    public boolean existeUsuarioPorUsernameOCorreo(
            String username, String correo) {
        return usuarioRepository.existsByUsernameOrCorreo(username, correo);
    }

    // Se utiliza en UsuarioController para cargar los roles disponibles.
    @Transactional(readOnly = true)
    public List<Rol> getRoles() {
        return rolRepository.findAll();
    }

    @Transactional
    public void save(Usuario usuario, MultipartFile imagenFile,
            boolean encriptaClave) {

        final Integer idUser = usuario.getIdUsuario();

        Optional<Usuario> usuarioDuplicado =
                usuarioRepository.findByUsernameOrCorreo(
                        null, usuario.getCorreo());

        if (usuarioDuplicado.isPresent()) {
            Usuario encontrado = usuarioDuplicado.get();

            if (idUser == null
                    || !encontrado.getIdUsuario().equals(idUser)) {
                throw new DataIntegrityViolationException(
                        "El correo ya está en uso por otro usuario.");
            }
        }

        var asignarRol = false;

        if (usuario.getIdUsuario() == null) {
            if (usuario.getPassword() == null
                    || usuario.getPassword().isBlank()) {
                throw new IllegalArgumentException(
                        "La contraseña es obligatoria para nuevos usuarios.");
            }

            usuario.setPassword(encriptaClave
                    ? passwordEncoder.encode(usuario.getPassword())
                    : usuario.getPassword());

            asignarRol = true;

        } else {
            if (usuario.getPassword() == null
                    || usuario.getPassword().isBlank()) {

                Usuario usuarioExistente =
                        usuarioRepository.findById(usuario.getIdUsuario())
                                .orElseThrow(() ->
                                        new IllegalArgumentException(
                                                "Usuario a modificar no encontrado."));

                usuario.setPassword(encriptaClave
                        ? passwordEncoder.encode(
                                usuarioExistente.getPassword())
                        : usuarioExistente.getPassword());

            } else {
                usuario.setPassword(encriptaClave
                        ? passwordEncoder.encode(usuario.getPassword())
                        : usuario.getPassword());
            }
        }

        usuario = usuarioRepository.save(usuario);

        if (imagenFile != null && !imagenFile.isEmpty()) {
            try {
                String rutaImagen =
                        localStorageService.guardarImagen(imagenFile);

                usuario.setRutaImagen(rutaImagen);
                usuarioRepository.save(usuario);

            } catch (IOException e) {
                throw new IllegalStateException(
                        "No se pudo guardar la imagen del usuario.", e);
            }
        }

        if (asignarRol) {
            // Al crear un usuario se asigna el rol por defecto USER.
            asignarRolPorUsername(usuario.getUsername(), "USER");
        }
    }

    @Transactional
    public void delete(Integer idUsuario) {
        if (!usuarioRepository.existsById(idUsuario)) {
            throw new IllegalArgumentException(
                    "El usuario con ID " + idUsuario + " no existe.");
        }

        try {
            usuarioRepository.deleteById(idUsuario);
        } catch (DataIntegrityViolationException e) {
            throw new IllegalStateException(
                    "No se puede eliminar el usuario. Tiene datos asociados.", e);
        }
    }

    @Transactional
    public Usuario asignarRolPorUsername(String username, String rolStr) {
        Optional<Usuario> usuarioOpt =
                usuarioRepository.findByUsername(username);

        if (usuarioOpt.isEmpty()) {
            throw new RuntimeException(
                    "Usuario no encontrado: " + username);
        }

        Usuario usuario = usuarioOpt.get();

        Optional<Rol> rolOpt = rolRepository.findByRol(rolStr);

        if (rolOpt.isEmpty()) {
            throw new RuntimeException("Rol no encontrado.");
        }

        Rol rol = rolOpt.get();
        usuario.getRoles().add(rol);

        return usuarioRepository.save(usuario);
    }

    // Sección para gestionar roles a usuarios.

    @Transactional(readOnly = true)
    public List<String> getRolesNombres() {
        return rolRepository.findAll().stream()
                .map(Rol::getRol)
                .toList();
    }

    @Transactional
    public Usuario eliminarRol(String username, Integer idRol) {
        Optional<Usuario> usuarioOpt =
                usuarioRepository.findByUsername(username);

        if (usuarioOpt.isEmpty()) {
            throw new RuntimeException(
                    "Usuario no encontrado: " + username);
        }

        Usuario usuario = usuarioOpt.get();

        usuario.getRoles().removeIf(
                rol -> rol.getIdRol().equals(idRol));

        return usuarioRepository.save(usuario);
    }
}
    