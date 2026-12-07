
package com.Portafolio.controller;

import com.Portafolio.domain.Categoria;
import com.Portafolio.service.CategoriaService;
import java.io.IOException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;

@Controller
@RequestMapping("/categoria")
public class CategoriaController {

    private final CategoriaService categoriaService;

    public CategoriaController(CategoriaService categoriaService) {
        this.categoriaService = categoriaService;
    }

    @GetMapping("/listado")
    public String listado(Model model) {

        var categorias = categoriaService.getCategorias(false);

        model.addAttribute("categorias", categorias);
        model.addAttribute("totalCategorias", categorias.size());
        model.addAttribute("categoria", new Categoria());

        return "/categoria/listado";
    }

    @PostMapping("/guardar")
    public String guardar(
            @ModelAttribute("categoria") Categoria categoria,
            @RequestParam("imagenFile") MultipartFile imagenFile)
            throws IOException {

        if (categoria.getActivo() == null) {
            categoria.setActivo(false);
        }

        categoriaService.save(categoria, imagenFile);

        return "redirect:/categoria/listado";
    }

    @GetMapping("/modificar/{id}")
    public String modificar(
            @PathVariable("id") Integer id,
            Model model) {

        Categoria categoria = new Categoria();
        categoria.setIdCategoria(id);

        categoria = categoriaService.getCategoria(categoria);

        if (categoria == null) {
            return "redirect:/categoria/listado";
        }

        model.addAttribute("categoria", categoria);

        return "/categoria/modifica";
    }
}
