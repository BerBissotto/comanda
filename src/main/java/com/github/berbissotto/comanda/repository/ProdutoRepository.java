package com.github.berbissotto.comanda.repository;

import com.github.berbissotto.comanda.model.Produto;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ProdutoRepository extends JpaRepository<Produto, Long> {

    // Trava a linha até o fim da transação: duas vendas ao mesmo tempo não baixam o mesmo saldo
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Produto p WHERE p.id = :id")
    Optional<Produto> findByIdForUpdate(@Param("id") long id);

    // nome e categoria chegam sempre preenchidos: "" significa "sem filtro"
    // (parâmetro nulo em LOWER/CONCAT dá erro no PostgreSQL)
    @Query("SELECT p FROM Produto p WHERE " +
            "LOWER(p.nome) LIKE LOWER(CONCAT('%', :nome, '%')) AND " +
            "(:categoria = '' OR LOWER(p.categoria) = LOWER(:categoria))")
    Page<Produto> buscar(@Param("nome") String nome, @Param("categoria") String categoria, Pageable pageable);

    @Query("SELECT DISTINCT p.categoria FROM Produto p " +
            "WHERE p.categoria IS NOT NULL AND p.categoria <> '' ORDER BY p.categoria")
    List<String> categorias();
}
