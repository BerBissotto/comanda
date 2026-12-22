package com.github.berbissotto.comanda.service;

import com.github.berbissotto.comanda.model.Produto;
import com.github.berbissotto.comanda.repository.ItemComandaRepository;
import com.github.berbissotto.comanda.repository.ProdutoRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class ProdutoService {

    @Autowired
    private ProdutoRepository produtoRepository;

    @Autowired
    private ItemComandaRepository itemComandaRepository;

    public Optional<Produto> buscarPorId(Long id) {
        return produtoRepository.findById(id);
    }

    public Produto salvar(Produto produto) {
        return produtoRepository.save(produto);
    }

    /** Lista paginada; nome e categoria vazios significam "sem filtro". */
    public Page<Produto> buscar(String nome, String categoria, Pageable pageable) {
        return produtoRepository.buscar(nome == null ? "" : nome.trim(),
                categoria == null ? "" : categoria.trim(), pageable);
    }

    public List<String> listarCategorias() {
        return produtoRepository.categorias();
    }

    /** Remove o produto; as comandas antigas continuam com o nome e o preço da época. */
    @Transactional
    public void excluir(Long id) {
        Produto produto = produtoRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Produto não encontrado"));
        itemComandaRepository.desvincularProduto(id);
        produtoRepository.delete(produto);
    }
}
