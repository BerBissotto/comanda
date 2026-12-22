package com.github.berbissotto.comanda.service;

import com.github.berbissotto.comanda.dto.ComandaRequest;
import com.github.berbissotto.comanda.model.Comanda;
import com.github.berbissotto.comanda.model.ItemComanda;
import com.github.berbissotto.comanda.model.Produto;
import com.github.berbissotto.comanda.repository.ClienteRepository;
import com.github.berbissotto.comanda.repository.ComandaRepository;
import com.github.berbissotto.comanda.repository.ProdutoRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ComandaServiceEstoqueTest {

    @Mock
    private ComandaRepository comandaRepository;
    @Mock
    private ClienteRepository clienteRepository;
    @Mock
    private ProdutoRepository produtoRepository;
    @InjectMocks
    private ComandaService service;

    private Produto produto(long id, int quantidade, boolean controla) {
        Produto produto = new Produto();
        produto.setId(id);
        produto.setNome("Produto " + id);
        produto.setPreco(10.0);
        produto.setQuantidade(quantidade);
        produto.setControlaEstoque(controla);
        lenient().when(produtoRepository.findByIdForUpdate(id)).thenReturn(Optional.of(produto));
        return produto;
    }

    private ComandaRequest pedido(long produtoId, int quantidade) {
        return new ComandaRequest(null, "Maria", "(54) 99999-0000", "Rua A, 1", null,
                List.of(new ComandaRequest.Item(produtoId, quantidade)));
    }

    private void salvarDevolvendoOArgumento() {
        lenient().when(clienteRepository.save(any())).thenAnswer(i -> i.getArgument(0));
        lenient().when(comandaRepository.save(any())).thenAnswer(i -> i.getArgument(0));
    }

    @Test
    void descontaDoEstoqueQuandoOProdutoControla() {
        Produto produto = produto(1, 5, true);
        salvarDevolvendoOArgumento();

        service.finalizar(pedido(1, 3));

        assertEquals(2, produto.getQuantidade());
    }

    @Test
    void recusaAVendaQuandoFaltaEstoque() {
        Produto produto = produto(1, 2, true);
        salvarDevolvendoOArgumento();

        assertThrows(IllegalArgumentException.class, () -> service.finalizar(pedido(1, 3)));
        assertEquals(2, produto.getQuantidade());
    }

    @Test
    void produtoSemControleVendeSemLimiteENaoMudaOSaldo() {
        Produto produto = produto(1, 0, false);
        salvarDevolvendoOArgumento();

        service.finalizar(pedido(1, 7));

        assertEquals(0, produto.getQuantidade());
    }

    @Test
    void cancelarDevolveSoOQueFoiBaixado() {
        Produto controlado = produto(1, 2, true);
        Produto livre = produto(2, 0, false);

        Comanda comanda = new Comanda();
        comanda.setAnoMes("2026-12");
        comanda.adicionarItem(item(controlado, 3, true));
        comanda.adicionarItem(item(livre, 4, false));
        when(comandaRepository.findByIdForUpdate(9L)).thenReturn(Optional.of(comanda));

        service.cancelar(9L);

        assertTrue(comanda.isCancelada());
        assertEquals(5, controlado.getQuantidade());
        assertEquals(0, livre.getQuantidade());
    }

    @Test
    void cancelarDuasVezesEhRecusado() {
        Comanda comanda = new Comanda();
        comanda.setCancelada(true);
        when(comandaRepository.findByIdForUpdate(9L)).thenReturn(Optional.of(comanda));

        assertThrows(IllegalArgumentException.class, () -> service.cancelar(9L));
        assertFalse(comanda.getItens().iterator().hasNext());
    }

    private ItemComanda item(Produto produto, int quantidade, boolean baixou) {
        ItemComanda item = new ItemComanda();
        item.setProduto(produto);
        item.setNomeProduto(produto.getNome());
        item.setPrecoUnitario(BigDecimal.TEN);
        item.setQuantidade(quantidade);
        item.setBaixouEstoque(baixou);
        return item;
    }
}
