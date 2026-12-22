package com.github.berbissotto.comanda.repository;

import com.github.berbissotto.comanda.model.Comanda;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ComandaRepository extends JpaRepository<Comanda, Long> {

    @Query("SELECT COALESCE(MAX(c.numeroMes), 0) FROM Comanda c WHERE c.anoMes = :anoMes")
    int maiorNumeroDoMes(@Param("anoMes") String anoMes);

    // q chega sempre preenchido: "" lista tudo
    @Query("SELECT c FROM Comanda c WHERE " +
            "LOWER(c.clienteNome) LIKE LOWER(CONCAT('%', :q, '%')) OR " +
            "COALESCE(c.telefone, '') LIKE CONCAT('%', :q, '%')")
    Page<Comanda> buscar(@Param("q") String q, Pageable pageable);

    @Query("SELECT c FROM Comanda c LEFT JOIN FETCH c.itens WHERE c.id = :id")
    Optional<Comanda> buscarComItens(@Param("id") Long id);

    // Sem join: o PostgreSQL não aceita FOR UPDATE sobre join externo
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM Comanda c WHERE c.id = :id")
    Optional<Comanda> findByIdForUpdate(@Param("id") Long id);
}
