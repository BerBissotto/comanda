package com.github.berbissotto.comanda.repository;

import com.github.berbissotto.comanda.model.ItemComanda;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ItemComandaRepository extends JpaRepository<ItemComanda, Long> {

    // Ao excluir um produto, as vendas antigas ficam com nome e preço da época, sem o vínculo
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("UPDATE ItemComanda i SET i.produto = null WHERE i.produto.id = :produtoId")
    int desvincularProduto(@Param("produtoId") long produtoId);
}
