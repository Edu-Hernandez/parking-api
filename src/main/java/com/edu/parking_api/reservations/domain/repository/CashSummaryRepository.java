package com.edu.parking_api.reservations.domain.repository;

import com.edu.parking_api.reservations.domain.model.CashSummary;

import java.time.Instant;
import java.util.UUID;

public interface CashSummaryRepository {

    CashSummary summarize(UUID companyId, UUID parkingId, Instant from, Instant to);
}
