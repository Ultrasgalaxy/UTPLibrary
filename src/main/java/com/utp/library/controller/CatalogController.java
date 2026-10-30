package com.utp.library.controller;

import com.utp.library.service.CatalogService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class CatalogController {

    private final CatalogService catalogService;

    public CatalogController(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @GetMapping("/catalog")
    public String catalog(Model model) {
        model.addAttribute("books", catalogService.getBooks());
        model.addAttribute("categories", catalogService.getCategories());
        model.addAttribute("activePage", "catalog");
        return "catalog";
    }
}