package ro.axonsoft.eval.minibank.repository;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;
import ro.axonsoft.eval.minibank.model.Transfer;

public class TransferSpecification {

    public static Specification<Transfer> withFilters(String iban, Instant fromDate, Instant toDate) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (iban != null && !iban.isBlank()) {
                predicates.add(cb.or(
                        cb.equal(root.get("sourceIban"), iban),
                        cb.equal(root.get("targetIban"), iban)));
            }
            if (fromDate != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), fromDate));
            }
            if (toDate != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("createdAt"), toDate));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
