
package com.Portafolio.controller;

import com.Portafolio.domain.Usuario;
import com.Portafolio.service.UsuarioService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;

@Controller
@RequestMapping("/usuario")
public class UsuarioController {

    private final UsuarioService usuarioService;

    public UsuarioController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @GetMapping("/listado")
    public String listado(Model model) {
        var usuarios = usuarioService.getUsuarios(false);

        model.addAttribute("usuarios", usuarios);
        model.addAttribute("totalUsuarios", usuarios.size());
        model.addAttribute("roles", usuarioService.getRoles());

        return "/usuario/listado";
    }

    @GetMapping("/modificar")
    public String nuevo(Model model) {
        model.addAttribute("usuario", new Usuario());
        model.addAttribute("roles", usuarioService.getRoles());

        return "/usuario/modifica";
    }

    @GetMapping("/modificar/{idUsuario}")
    public String modificar(
            @PathVariable Integer idUsuario,
            Model model) {

        Usuario usuario = usuarioService
                .getUsuario(idUsuario)
                .orElse(null);

        if (usuario == null) {
            return "redirect:/usuario/listado";
        }

        model.addAttribute("usuario", usuario);
        model.addAttribute("roles", usuarioService.getRoles());

        return "/usuario/modifica";
    }

    @PostMapping("/guardar")
    public String guardar(
            @ModelAttribute Usuario usuario,
            @RequestParam(value = "imagenFile", required = false)
            MultipartFile imagenFile) {

        usuarioService.save(usuario, imagenFile, true);

        return "redirect:/usuario/listado";
    }

    @PostMapping("/eliminar/{idUsuario}")
    public String eliminar(@PathVariable Integer idUsuario) {

        usuarioService.delete(idUsuario);

        return "redirect:/usuario/listado";
    }
}
