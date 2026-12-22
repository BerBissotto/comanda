package com.github.berbissotto.comanda.controller;

import com.github.berbissotto.comanda.dto.ProdutoForm;
import com.github.berbissotto.comanda.dto.ProdutoResponse;
import com.github.berbissotto.comanda.model.Produto;
import com.github.berbissotto.comanda.service.ProdutoService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import com.github.berbissotto.comanda.service.ImagemUpload;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

@Controller
@RequestMapping("/produtos")
public class ProdutoController {

    private static final int TAMANHO_PAGINA = 10;

    @Autowired
    private ProdutoService produtoService;

    @GetMapping("/form")
    public String novoProduto(Model model) {
        return formulario(model, new ProdutoForm(), false);
    }

    @GetMapping("/{id}/editar")
    public String editarProduto(@PathVariable Long id, Model model) {
        Produto produto = produtoService.buscarPorId(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        return formulario(model, ProdutoForm.from(produto), true);
    }

    @GetMapping
    public String listaProdutos(@RequestParam(name = "pagina", defaultValue = "0") int pagina,
                                @RequestParam(name = "q", defaultValue = "") String q,
                                @RequestParam(name = "categoria", defaultValue = "") String categoria,
                                Model model) {
        String busca = q.trim();
        String filtroCategoria = categoria.trim();
        Page<Produto> produtos = produtoService.buscar(busca, filtroCategoria,
                PageRequest.of(Math.max(pagina, 0), TAMANHO_PAGINA, Sort.by("nome").ascending()));

        // Pediu uma página além da última (ex.: após excluir produtos): volta para a última
        if (produtos.getTotalPages() > 0 && pagina >= produtos.getTotalPages()) {
            return "redirect:" + UriComponentsBuilder.fromPath("/produtos")
                    .queryParam("pagina", produtos.getTotalPages() - 1)
                    .queryParam("q", busca)
                    .queryParam("categoria", filtroCategoria)
                    .build().encode().toUriString();
        }

        model.addAttribute("produtos", produtos);
        model.addAttribute("paginas", janelaDePaginas(produtos.getNumber(), produtos.getTotalPages()));
        model.addAttribute("q", busca);
        model.addAttribute("categoria", filtroCategoria);
        model.addAttribute("categorias", produtoService.listarCategorias());
        model.addAttribute("filtrando", !busca.isEmpty() || !filtroCategoria.isEmpty());
        return "produto/lista";
    }

    // Números de página a exibir; -1 vira reticências ("1 … 4 5 6 … 12")
    private List<Integer> janelaDePaginas(int atual, int total) {
        List<Integer> paginas = new ArrayList<>();
        int ultimo = total - 1;
        for (int i = 0; i <= ultimo; i++) {
            boolean perto = Math.abs(i - atual) <= 1;
            if (i == 0 || i == ultimo || perto) {
                paginas.add(i);
            } else if (paginas.isEmpty() || paginas.get(paginas.size() - 1) != -1) {
                paginas.add(-1);
            }
        }
        return paginas;
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProdutoResponse> buscaPorId(@PathVariable Long id) {
        return produtoService.buscarPorId(id)
                .map(ProdutoResponse::from)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // Devolve a foto do produto (usada em <img th:src="@{/produtos/{id}/foto(id=${p.id})}">).
    // Só serve tipos da lista permitida (fotos antigas em SVG etc. deixam de ser servidas) e
    // com CSP "sandbox" para que nada seja executado mesmo se aberta direto no navegador.
    @GetMapping("/{id}/foto")
    @ResponseBody
    public ResponseEntity<byte[]> foto(@PathVariable Long id) {
        return produtoService.buscarPorId(id)
                .filter(produto -> produto.getFoto() != null
                        && ImagemUpload.TIPOS_PERMITIDOS.contains(produto.getFotoTipo()))
                .map(produto -> ResponseEntity.ok()
                        .contentType(MediaType.parseMediaType(produto.getFotoTipo()))
                        .header("Content-Security-Policy", "default-src 'none'; sandbox")
                        .header("X-Content-Type-Options", "nosniff")
                        .body(produto.getFoto()))
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/salvar")
    public String salvarProduto(@Valid @ModelAttribute("produto") ProdutoForm form,
                                BindingResult result,
                                @RequestParam(value = "foto", required = false) MultipartFile arquivo,
                                @RequestParam(value = "removerFoto", defaultValue = "false") boolean removerFoto,
                                Model model,
                                RedirectAttributes redirect) {
        boolean edicao = form.getId() != null;
        if (result.hasErrors()) {
            String mensagem = result.getAllErrors().stream()
                    .map(erro -> erro.getDefaultMessage())
                    .findFirst().orElse("Dados inválidos");
            // erro de conversão (ex.: texto no campo de preço) vem com mensagem técnica
            return formularioComErro(model, edicao, result.hasFieldErrors("preco") || result.hasFieldErrors("quantidade")
                    ? "Confira o preço e a quantidade informados" : mensagem);
        }

        Produto produto = edicao
                ? produtoService.buscarPorId(form.getId())
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND))
                : new Produto();

        try {
            produto.setNome(form.getNome());
            produto.setQuantidade(form.getQuantidade());
            produto.setDescricao(form.getDescricao());
            produto.setCategoria(form.getCategoria());
            produto.setPreco(form.getPreco());
            produto.setControlaEstoque(form.isControlaEstoque());

            if (arquivo != null && !arquivo.isEmpty()) {
                byte[] bytes = arquivo.getBytes();
                // O tipo vem do CONTEÚDO do arquivo, não do cabeçalho enviado pelo navegador
                String tipo = ImagemUpload.detectarTipo(bytes)
                        .orElseThrow(() -> new IllegalArgumentException(
                                "A imagem precisa ser PNG, JPEG, WebP ou GIF"));
                produto.setFoto(bytes);
                produto.setFotoTipo(tipo);
            } else if (edicao && removerFoto) {
                produto.setFoto(null);
                produto.setFotoTipo(null);
            }
            // edição sem arquivo novo mantém a foto atual

            produtoService.salvar(produto);
        } catch (IOException | IllegalArgumentException exception) {
            return formularioComErro(model, edicao, exception.getMessage());
        }

        redirect.addFlashAttribute("sucesso", edicao ? "Alterações salvas." : "Produto cadastrado.");
        return "redirect:/produtos";
    }

    @PostMapping("/{id}/excluir")
    public String excluirProduto(@PathVariable Long id, RedirectAttributes redirect) {
        try {
            produtoService.excluir(id);
            redirect.addFlashAttribute("sucesso", "Produto excluído. As comandas antigas continuam intactas.");
        } catch (IllegalArgumentException exception) {
            redirect.addFlashAttribute("erro", exception.getMessage());
        }
        return "redirect:/produtos";
    }

    private String formulario(Model model, ProdutoForm form, boolean edicao) {
        model.addAttribute("produto", form);
        return paginaDoFormulario(model, edicao);
    }

    private String formularioComErro(Model model, boolean edicao, String mensagem) {
        model.addAttribute("erro", mensagem);
        return paginaDoFormulario(model, edicao);
    }

    private String paginaDoFormulario(Model model, boolean edicao) {
        model.addAttribute("edicao", edicao);
        model.addAttribute("titulo", edicao ? "Editar produto" : "Novo produto");
        return "produto/form";
    }
}
