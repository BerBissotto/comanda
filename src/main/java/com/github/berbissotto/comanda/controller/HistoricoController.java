package com.github.berbissotto.comanda.controller;

import com.github.berbissotto.comanda.model.Comanda;
import com.github.berbissotto.comanda.service.ComandaService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.ArrayList;
import java.util.List;

/** Histórico de comandas: consulta, reimpressão e cancelamento. */
@Controller
@RequestMapping("/comandas")
public class HistoricoController {

    private static final int TAMANHO_PAGINA = 10;

    @Autowired
    private ComandaService comandaService;

    @GetMapping
    public String lista(@RequestParam(name = "pagina", defaultValue = "0") int pagina,
                        @RequestParam(name = "q", defaultValue = "") String q,
                        Model model) {
        String busca = q.trim();
        Page<Comanda> comandas = comandaService.historico(busca, PageRequest.of(Math.max(pagina, 0),
                TAMANHO_PAGINA, Sort.by(Sort.Order.desc("dataHora"), Sort.Order.desc("id"))));

        if (comandas.getTotalPages() > 0 && pagina >= comandas.getTotalPages()) {
            return "redirect:" + UriComponentsBuilder.fromPath("/comandas")
                    .queryParam("pagina", comandas.getTotalPages() - 1)
                    .queryParam("q", busca)
                    .build().encode().toUriString();
        }

        model.addAttribute("comandas", comandas);
        model.addAttribute("paginas", janelaDePaginas(comandas.getNumber(), comandas.getTotalPages()));
        model.addAttribute("q", busca);
        return "comanda/historico";
    }

    @GetMapping("/{id}")
    public String detalhe(@PathVariable Long id, Model model) {
        Comanda comanda = comandaService.buscarComItens(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        model.addAttribute("comanda", comanda);
        return "comanda/detalhe";
    }

    @PostMapping("/{id}/cancelar")
    public String cancelar(@PathVariable Long id, RedirectAttributes redirect) {
        try {
            comandaService.cancelar(id);
            redirect.addFlashAttribute("sucesso", "Comanda cancelada. O estoque dos produtos controlados foi devolvido.");
        } catch (IllegalArgumentException exception) {
            redirect.addFlashAttribute("erro", exception.getMessage());
        }
        return "redirect:/comandas/" + id;
    }

    // Números de página a exibir; -1 vira reticências ("1 … 4 5 6 … 12")
    private List<Integer> janelaDePaginas(int atual, int total) {
        List<Integer> paginas = new ArrayList<>();
        int ultimo = total - 1;
        for (int i = 0; i <= ultimo; i++) {
            if (i == 0 || i == ultimo || Math.abs(i - atual) <= 1) {
                paginas.add(i);
            } else if (paginas.get(paginas.size() - 1) != -1) {
                paginas.add(-1);
            }
        }
        return paginas;
    }
}
