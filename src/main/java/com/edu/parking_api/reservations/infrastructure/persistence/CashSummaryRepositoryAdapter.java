package com.edu.parking_api.reservations.infrastructure.persistence;

import com.edu.parking_api.reservations.domain.model.CashSummary;
import com.edu.parking_api.reservations.domain.model.CashSummary.FrequentCustomerSummary;
import com.edu.parking_api.reservations.domain.model.CashSummary.ParkingCashSummary;
import com.edu.parking_api.reservations.domain.model.CashSummary.PaymentMethodSummary;
import com.edu.parking_api.reservations.domain.model.PaymentMethod;
import com.edu.parking_api.reservations.domain.repository.CashSummaryRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Repository
public class CashSummaryRepositoryAdapter implements CashSummaryRepository {

    private static final String DEFAULT_CURRENCY = "PEN";
    private static final int TOP_CUSTOMERS_LIMIT = 10;

    private final EntityManager entityManager;

    public CashSummaryRepositoryAdapter(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    public CashSummary summarize(UUID companyId, UUID parkingId, Instant from, Instant to) {
        TotalsRow totals = queryTotals(companyId, parkingId, from, to);
        List<PaymentMethodSummary> byMethod = queryByPaymentMethod(companyId, parkingId, from, to);
        List<ParkingCashSummary> byParking = queryByParking(companyId, parkingId, from, to);
        List<FrequentCustomerSummary> frequentCustomers = queryFrequentCustomers(companyId, parkingId, from, to);

        return new CashSummary(
                from,
                to,
                totals.currency(),
                totals.totalCollected(),
                totals.pendingBalance(),
                totals.totalBilled(),
                totals.reservationsCount(),
                totals.completedCount(),
                totals.inProgressCount(),
                totals.confirmedCount(),
                totals.cancelledCount(),
                totals.noShowCount(),
                byMethod,
                byParking,
                frequentCustomers
        );
    }

    private TotalsRow queryTotals(UUID companyId, UUID parkingId, Instant from, Instant to) {
        String sql = """
                SELECT
                    COALESCE(MAX(r.currency), :defaultCurrency) AS currency,
                    COALESCE(SUM(CASE WHEN r.paid_at >= :from AND r.paid_at < :to THEN r.paid_amount ELSE 0 END), 0) AS total_collected,
                    COALESCE(SUM(CASE
                        WHEN r.start_at >= :from AND r.start_at < :to
                             AND r.status NOT IN ('CANCELLED', 'NO_SHOW')
                        THEN GREATEST(r.total_amount - r.paid_amount, 0)
                        ELSE 0 END), 0) AS pending_balance,
                    COALESCE(SUM(CASE
                        WHEN r.start_at >= :from AND r.start_at < :to
                             AND r.status NOT IN ('CANCELLED', 'NO_SHOW')
                        THEN r.total_amount
                        ELSE 0 END), 0) AS total_billed,
                    COUNT(*) FILTER (WHERE r.start_at >= :from AND r.start_at < :to) AS reservations_count,
                    COUNT(*) FILTER (WHERE r.start_at >= :from AND r.start_at < :to AND r.status = 'COMPLETED') AS completed_count,
                    COUNT(*) FILTER (WHERE r.start_at >= :from AND r.start_at < :to AND r.status = 'IN_PROGRESS') AS in_progress_count,
                    COUNT(*) FILTER (WHERE r.start_at >= :from AND r.start_at < :to AND r.status = 'CONFIRMED') AS confirmed_count,
                    COUNT(*) FILTER (WHERE r.start_at >= :from AND r.start_at < :to AND r.status = 'CANCELLED') AS cancelled_count,
                    COUNT(*) FILTER (WHERE r.start_at >= :from AND r.start_at < :to AND r.status = 'NO_SHOW') AS no_show_count
                FROM reservations r
                JOIN parking_spaces ps ON ps.id = r.parking_space_id
                JOIN parkings p ON p.id = ps.parking_id
                WHERE p.company_id = :companyId
                  AND (CAST(:parkingId AS uuid) IS NULL OR p.id = CAST(:parkingId AS uuid))
                  AND (
                      (r.start_at >= :from AND r.start_at < :to)
                      OR (r.paid_at >= :from AND r.paid_at < :to)
                  )
                """;

        Query query = entityManager.createNativeQuery(sql)
                .setParameter("defaultCurrency", DEFAULT_CURRENCY)
                .setParameter("companyId", companyId)
                .setParameter("parkingId", parkingId)
                .setParameter("from", from)
                .setParameter("to", to);

        Object[] row = (Object[]) query.getSingleResult();
        return new TotalsRow(
                (String) row[0],
                toBigDecimal(row[1]),
                toBigDecimal(row[2]),
                toBigDecimal(row[3]),
                toLong(row[4]),
                toLong(row[5]),
                toLong(row[6]),
                toLong(row[7]),
                toLong(row[8]),
                toLong(row[9])
        );
    }

    @SuppressWarnings("unchecked")
    private List<PaymentMethodSummary> queryByPaymentMethod(UUID companyId, UUID parkingId, Instant from, Instant to) {
        String sql = """
                SELECT
                    r.payment_method,
                    COALESCE(SUM(r.paid_amount), 0) AS amount,
                    COUNT(*) AS cnt
                FROM reservations r
                JOIN parking_spaces ps ON ps.id = r.parking_space_id
                JOIN parkings p ON p.id = ps.parking_id
                WHERE p.company_id = :companyId
                  AND (CAST(:parkingId AS uuid) IS NULL OR p.id = CAST(:parkingId AS uuid))
                  AND r.paid_at >= :from AND r.paid_at < :to
                  AND r.paid_amount > 0
                  AND r.payment_method IS NOT NULL
                GROUP BY r.payment_method
                ORDER BY amount DESC
                """;

        List<Object[]> rows = entityManager.createNativeQuery(sql)
                .setParameter("companyId", companyId)
                .setParameter("parkingId", parkingId)
                .setParameter("from", from)
                .setParameter("to", to)
                .getResultList();

        return rows.stream()
                .map(row -> new PaymentMethodSummary(
                        PaymentMethod.valueOf((String) row[0]),
                        toBigDecimal(row[1]),
                        toLong(row[2])
                ))
                .toList();
    }

    @SuppressWarnings("unchecked")
    private List<ParkingCashSummary> queryByParking(UUID companyId, UUID parkingId, Instant from, Instant to) {
        String sql = """
                SELECT
                    p.id,
                    p.name,
                    COALESCE(SUM(CASE WHEN r.paid_at >= :from AND r.paid_at < :to THEN r.paid_amount ELSE 0 END), 0) AS collected_amount,
                    COALESCE(SUM(CASE
                        WHEN r.start_at >= :from AND r.start_at < :to
                             AND r.status NOT IN ('CANCELLED', 'NO_SHOW')
                        THEN GREATEST(r.total_amount - r.paid_amount, 0)
                        ELSE 0 END), 0) AS pending_balance,
                    COUNT(*) FILTER (WHERE r.start_at >= :from AND r.start_at < :to) AS reservations_count
                FROM parkings p
                LEFT JOIN parking_spaces ps ON ps.parking_id = p.id
                LEFT JOIN reservations r ON r.parking_space_id = ps.id
                  AND (
                      (r.start_at >= :from AND r.start_at < :to)
                      OR (r.paid_at >= :from AND r.paid_at < :to)
                  )
                WHERE p.company_id = :companyId
                  AND (CAST(:parkingId AS uuid) IS NULL OR p.id = CAST(:parkingId AS uuid))
                GROUP BY p.id, p.name
                ORDER BY collected_amount DESC, p.name ASC
                """;

        List<Object[]> rows = entityManager.createNativeQuery(sql)
                .setParameter("companyId", companyId)
                .setParameter("parkingId", parkingId)
                .setParameter("from", from)
                .setParameter("to", to)
                .getResultList();

        return rows.stream()
                .map(row -> new ParkingCashSummary(
                        toUuid(row[0]),
                        (String) row[1],
                        toBigDecimal(row[2]),
                        toBigDecimal(row[3]),
                        toLong(row[4])
                ))
                .toList();
    }

    @SuppressWarnings("unchecked")
    private List<FrequentCustomerSummary> queryFrequentCustomers(
            UUID companyId, UUID parkingId, Instant from, Instant to) {
        String sql = """
                SELECT
                    CASE WHEN r.customer_id IS NOT NULL THEN 'CUSTOMER' ELSE 'USER' END AS client_type,
                    COALESCE(r.customer_id, r.user_id) AS client_id,
                    COALESCE(
                        NULLIF(TRIM(CONCAT(c.first_name, ' ', c.last_name)), ''),
                        NULLIF(TRIM(CONCAT(u.first_name, ' ', u.last_name)), ''),
                        'Cliente'
                    ) AS full_name,
                    COALESCE(c.document_number, u.document_number) AS document_number,
                    COUNT(*) AS visits_count,
                    COALESCE(SUM(r.paid_amount), 0) AS total_paid,
                    MAX(r.start_at) AS last_visit_at
                FROM reservations r
                JOIN parking_spaces ps ON ps.id = r.parking_space_id
                JOIN parkings p ON p.id = ps.parking_id
                LEFT JOIN customers c ON c.id = r.customer_id
                LEFT JOIN users u ON u.id = r.user_id
                WHERE p.company_id = :companyId
                  AND (CAST(:parkingId AS uuid) IS NULL OR p.id = CAST(:parkingId AS uuid))
                  AND r.start_at >= :from AND r.start_at < :to
                  AND r.status NOT IN ('CANCELLED', 'NO_SHOW')
                GROUP BY
                    client_type,
                    client_id,
                    c.first_name, c.last_name, c.document_number,
                    u.first_name, u.last_name, u.document_number
                ORDER BY visits_count DESC, total_paid DESC
                LIMIT :limit
                """;

        List<Object[]> rows = entityManager.createNativeQuery(sql)
                .setParameter("companyId", companyId)
                .setParameter("parkingId", parkingId)
                .setParameter("from", from)
                .setParameter("to", to)
                .setParameter("limit", TOP_CUSTOMERS_LIMIT)
                .getResultList();

        return rows.stream()
                .map(row -> new FrequentCustomerSummary(
                        (String) row[0],
                        toUuid(row[1]),
                        (String) row[2],
                        (String) row[3],
                        toLong(row[4]),
                        toBigDecimal(row[5]),
                        toInstant(row[6])
                ))
                .toList();
    }

    private static BigDecimal toBigDecimal(Object value) {
        if (value == null) return BigDecimal.ZERO;
        if (value instanceof BigDecimal bd) return bd;
        return new BigDecimal(value.toString());
    }

    private static long toLong(Object value) {
        if (value == null) return 0L;
        return ((Number) value).longValue();
    }

    private static UUID toUuid(Object value) {
        if (value instanceof UUID uuid) return uuid;
        return UUID.fromString(value.toString());
    }

    private static Instant toInstant(Object value) {
        if (value == null) return null;
        if (value instanceof Instant instant) return instant;
        if (value instanceof OffsetDateTime odt) return odt.toInstant();
        if (value instanceof Timestamp ts) return ts.toInstant();
        return Instant.parse(value.toString());
    }

    private record TotalsRow(
            String currency,
            BigDecimal totalCollected,
            BigDecimal pendingBalance,
            BigDecimal totalBilled,
            long reservationsCount,
            long completedCount,
            long inProgressCount,
            long confirmedCount,
            long cancelledCount,
            long noShowCount
    ) {}
}
