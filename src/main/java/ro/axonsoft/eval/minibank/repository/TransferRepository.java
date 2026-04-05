package ro.axonsoft.eval.minibank.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ro.axonsoft.eval.minibank.model.Transfer;

public interface TransferRepository extends JpaRepository<Transfer, Long>, JpaSpecificationExecutor<Transfer> {

    Optional<Transfer> findByIdempotencyKey(String idempotencyKey);

    @Query("SELECT t FROM Transfer t WHERE t.sourceIban = :iban AND t.createdAt >= :dayStart AND t.createdAt < :dayEnd")
    List<Transfer> findOutgoingTransfersByIbanAndDay(
            @Param("iban") String iban,
            @Param("dayStart") Instant dayStart,
            @Param("dayEnd") Instant dayEnd);
}
