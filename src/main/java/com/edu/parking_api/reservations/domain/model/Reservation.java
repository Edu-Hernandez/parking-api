package com.edu.parking_api.reservations.domain.model;

import com.edu.parking_api.exception.InvalidInputException;
import com.edu.parking_api.parkings.domain.model.NightPackage;
import com.edu.parking_api.reservations.domain.exception.InvalidReservationStateException;
import com.edu.parking_api.reservations.domain.exception.PaymentExceedsBalanceException;
import com.edu.parking_api.reservations.domain.pricing.PricingPolicy;
import com.edu.parking_api.reservations.domain.pricing.PricingTerms;
import com.edu.parking_api.reservations.domain.pricing.ReservationQuote;
import com.edu.parking_api.vehicles.domain.model.Vehicle;
import com.edu.parking_api.vehicles.domain.model.VehicleType;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Objects;
import java.util.UUID;

/**
 * Reserva de una plaza para un vehículo. Su cliente es exactamente uno de dos: un usuario de la plataforma
 * (autoservicio) o un cliente de mostrador de una empresa.
 *
 * <p>Estados:
 * <pre>
 * PENDING     -> CONFIRMED | CANCELLED
 * CONFIRMED   -> IN_PROGRESS (ingreso) | CANCELLED | NO_SHOW (después del inicio)
 * IN_PROGRESS -> COMPLETED (salida)
 * </pre>
 * COMPLETED, CANCELLED y NO_SHOW son terminales.
 *
 * <p>El pago es independiente del estado: se acumula en {@code paidAmount} y el estado de pago se calcula
 * contra el total. El total se fija al reservar con las tarifas de ese momento; solo puede subir, al salir,
 * si el vehículo se queda más allá del fin reservado.
 */
public class Reservation {

    private static final int AMOUNT_SCALE = 2;

    private UUID id;
    private UUID parkingSpaceId;
    private UUID userId;
    private UUID customerId;
    private UUID vehicleId;
    private String licensePlate;
    private VehicleType vehicleType;
    private ReservationType type;
    private Instant startAt;
    private Instant endAt;
    private BigDecimal hourlyRateSnapshot;
    private BigDecimal dailyRateSnapshot;
    private NightPackage nightPackageSnapshot;
    private String currency;
    private String timezoneSnapshot;
    private BigDecimal totalAmount;
    private ReservationStatus status;
    private Instant checkedInAt;
    private Instant checkedOutAt;
    private BigDecimal paidAmount;
    private PaymentMethod paymentMethod;
    private Instant paidAt;
    private Instant createdAt;
    private Instant updatedAt;
    private Long version;

    private Reservation() {}

    /** Reserva de autoservicio: la hace un usuario para uno de sus vehículos y nace confirmada. */
    public static Reservation bookForUser(UUID userId, UUID parkingSpaceId, Vehicle vehicle, ReservationQuote quote) {
        Objects.requireNonNull(userId, "userId es obligatorio");
        Reservation reservation = base(parkingSpaceId, vehicle, quote);
        reservation.userId = userId;
        reservation.status = ReservationStatus.CONFIRMED;
        return reservation;
    }

    /**
     * Reserva registrada en el mostrador para un cliente. Nace confirmada, o en curso si el vehículo ingresa
     * en ese momento ({@code now} queda como hora de ingreso).
     */
    public static Reservation bookAtCounter(
            UUID customerId, UUID parkingSpaceId, Vehicle vehicle, ReservationQuote quote, boolean checkInNow, Instant now) {
        Objects.requireNonNull(customerId, "customerId es obligatorio");
        Reservation reservation = base(parkingSpaceId, vehicle, quote);
        reservation.customerId = customerId;
        if (checkInNow) {
            reservation.status = ReservationStatus.IN_PROGRESS;
            reservation.checkedInAt = now;
        } else {
            reservation.status = ReservationStatus.CONFIRMED;
        }
        return reservation;
    }

    private static Reservation base(UUID parkingSpaceId, Vehicle vehicle, ReservationQuote quote) {
        Objects.requireNonNull(parkingSpaceId, "parkingSpaceId es obligatorio");
        Objects.requireNonNull(vehicle, "vehicle es obligatorio");
        Objects.requireNonNull(quote, "quote es obligatorio");

        PricingTerms terms = quote.terms();
        Reservation reservation = new Reservation();
        reservation.parkingSpaceId = parkingSpaceId;
        reservation.vehicleId = vehicle.getId();
        reservation.licensePlate = vehicle.getLicensePlate();
        reservation.vehicleType = vehicle.getVehicleType();
        reservation.type = quote.type();
        reservation.startAt = quote.startAt();
        reservation.endAt = quote.endAt();
        reservation.hourlyRateSnapshot = terms.hourlyRate();
        reservation.dailyRateSnapshot = terms.dailyRate();
        reservation.nightPackageSnapshot = terms.nightPackage();
        reservation.currency = quote.currency();
        reservation.timezoneSnapshot = terms.zone().getId();
        reservation.totalAmount = quote.total();
        reservation.paidAmount = BigDecimal.ZERO.setScale(AMOUNT_SCALE, RoundingMode.UNNECESSARY);
        return reservation;
    }

    /** Todos los datos persistidos de una reserva. */
    public record State(
            UUID id,
            UUID parkingSpaceId,
            UUID userId,
            UUID customerId,
            UUID vehicleId,
            String licensePlate,
            VehicleType vehicleType,
            ReservationType type,
            Instant startAt,
            Instant endAt,
            BigDecimal hourlyRateSnapshot,
            BigDecimal dailyRateSnapshot,
            NightPackage nightPackageSnapshot,
            String currency,
            String timezoneSnapshot,
            BigDecimal totalAmount,
            ReservationStatus status,
            Instant checkedInAt,
            Instant checkedOutAt,
            BigDecimal paidAmount,
            PaymentMethod paymentMethod,
            Instant paidAt,
            Instant createdAt,
            Instant updatedAt,
            Long version
    ) {}

    public static Reservation reconstitute(State state) {
        Reservation reservation = new Reservation();
        reservation.id = state.id();
        reservation.parkingSpaceId = state.parkingSpaceId();
        reservation.userId = state.userId();
        reservation.customerId = state.customerId();
        reservation.vehicleId = state.vehicleId();
        reservation.licensePlate = state.licensePlate();
        reservation.vehicleType = state.vehicleType();
        reservation.type = state.type();
        reservation.startAt = state.startAt();
        reservation.endAt = state.endAt();
        reservation.hourlyRateSnapshot = state.hourlyRateSnapshot();
        reservation.dailyRateSnapshot = state.dailyRateSnapshot();
        reservation.nightPackageSnapshot = state.nightPackageSnapshot();
        reservation.currency = state.currency();
        reservation.timezoneSnapshot = state.timezoneSnapshot();
        reservation.totalAmount = state.totalAmount();
        reservation.status = state.status();
        reservation.checkedInAt = state.checkedInAt();
        reservation.checkedOutAt = state.checkedOutAt();
        reservation.paidAmount = state.paidAmount();
        reservation.paymentMethod = state.paymentMethod();
        reservation.paidAt = state.paidAt();
        reservation.createdAt = state.createdAt();
        reservation.updatedAt = state.updatedAt();
        reservation.version = state.version();
        return reservation;
    }

    // ---- Transiciones ----

    /** PENDING pasa a CONFIRMED. */
    public void confirm() {
        requireStatus(ReservationStatus.PENDING, "Solo se puede confirmar una reserva pendiente");
        status = ReservationStatus.CONFIRMED;
    }

    /** El dueño cancela antes de que empiece la reserva. */
    public void cancelByOwner(Instant now) {
        requireCancellable();
        if (!now.isBefore(startAt)) {
            throw new InvalidReservationStateException("La reserva ya comenzó y no se puede cancelar");
        }
        status = ReservationStatus.CANCELLED;
    }

    /** Un operador con permiso cancela mientras la reserva no haya ingresado, incluso pasado su inicio. */
    public void cancelByOperator() {
        requireCancellable();
        status = ReservationStatus.CANCELLED;
    }

    /** El cliente no se presentó: solo después del inicio de la reserva. */
    public void markNoShow(Instant now) {
        requireStatus(ReservationStatus.CONFIRMED, "Solo una reserva confirmada puede marcarse como no presentada");
        if (now.isBefore(startAt)) {
            throw new InvalidReservationStateException("La reserva aún no comenzó");
        }
        status = ReservationStatus.NO_SHOW;
    }

    /** El vehículo ingresa: desde el inicio de la reserva y antes de que termine. */
    public void checkIn(Instant now) {
        requireStatus(ReservationStatus.CONFIRMED, "Solo una reserva confirmada admite el ingreso");
        if (now.isBefore(startAt)) {
            throw new InvalidReservationStateException("La reserva aún no comenzó");
        }
        if (!now.isBefore(endAt)) {
            throw new InvalidReservationStateException("La reserva ya terminó");
        }
        status = ReservationStatus.IN_PROGRESS;
        checkedInAt = now;
    }

    /**
     * El vehículo sale. Si lo hace después del fin reservado, el total se recalcula hasta la hora real de
     * salida con las tarifas de la reserva; si sale antes, el total no baja.
     */
    public void checkOut(Instant now) {
        requireStatus(ReservationStatus.IN_PROGRESS, "Solo una reserva en curso admite la salida");
        if (now.isBefore(checkedInAt)) {
            throw new InvalidReservationStateException("La salida no puede ser anterior al ingreso");
        }
        if (now.isAfter(endAt)) {
            BigDecimal overstayTotal = PricingPolicy.total(pricingTerms(), startAt, now);
            if (overstayTotal.compareTo(totalAmount) > 0) {
                totalAmount = overstayTotal;
            }
        }
        status = ReservationStatus.COMPLETED;
        checkedOutAt = now;
    }

    // ---- Pago ----

    /**
     * Registra un cobro. Se acumula en lo pagado, no puede superar el saldo pendiente y no se admite en
     * reservas canceladas o no presentadas.
     */
    public void registerPayment(BigDecimal amount, PaymentMethod method, Instant now) {
        if (status == ReservationStatus.CANCELLED || status == ReservationStatus.NO_SHOW) {
            throw new InvalidReservationStateException("No se registran pagos en una reserva cancelada o no presentada");
        }
        if (method == null) {
            throw new InvalidInputException("El medio de pago es obligatorio");
        }
        if (amount == null || amount.signum() <= 0) {
            throw new InvalidInputException("El monto del pago debe ser mayor que cero");
        }
        if (amount.stripTrailingZeros().scale() > AMOUNT_SCALE) {
            throw new InvalidInputException("El monto del pago admite hasta 2 decimales");
        }
        BigDecimal normalized = amount.setScale(AMOUNT_SCALE, RoundingMode.UNNECESSARY);
        if (normalized.compareTo(balanceDue()) > 0) {
            throw new PaymentExceedsBalanceException(balanceDue());
        }
        paidAmount = paidAmount.add(normalized);
        paymentMethod = method;
        paidAt = now;
    }

    public BigDecimal balanceDue() {
        return totalAmount.subtract(paidAmount).max(BigDecimal.ZERO);
    }

    public PaymentStatus paymentStatus() {
        if (paidAmount.compareTo(totalAmount) >= 0) {
            return PaymentStatus.PAID;
        }
        return paidAmount.signum() > 0 ? PaymentStatus.PARTIAL : PaymentStatus.UNPAID;
    }

    // ---- Consultas ----

    public boolean isOwnedBy(UUID candidateUserId) {
        return userId != null && userId.equals(candidateUserId);
    }

    /** Las condiciones con las que se calculó el importe, reconstruidas de la instantánea. */
    public PricingTerms pricingTerms() {
        return new PricingTerms(type, hourlyRateSnapshot, dailyRateSnapshot, nightPackageSnapshot, ZoneId.of(timezoneSnapshot));
    }

    private void requireCancellable() {
        if (status != ReservationStatus.PENDING && status != ReservationStatus.CONFIRMED) {
            throw new InvalidReservationStateException(
                    "Solo se puede cancelar una reserva pendiente o confirmada que no haya ingresado");
        }
    }

    private void requireStatus(ReservationStatus expected, String message) {
        if (status != expected) {
            throw new InvalidReservationStateException(message);
        }
    }

    public UUID getId() {
        return id;
    }

    public UUID getParkingSpaceId() {
        return parkingSpaceId;
    }

    public UUID getUserId() {
        return userId;
    }

    public UUID getCustomerId() {
        return customerId;
    }

    public UUID getVehicleId() {
        return vehicleId;
    }

    public String getLicensePlate() {
        return licensePlate;
    }

    public VehicleType getVehicleType() {
        return vehicleType;
    }

    public ReservationType getType() {
        return type;
    }

    public Instant getStartAt() {
        return startAt;
    }

    public Instant getEndAt() {
        return endAt;
    }

    public BigDecimal getHourlyRateSnapshot() {
        return hourlyRateSnapshot;
    }

    public BigDecimal getDailyRateSnapshot() {
        return dailyRateSnapshot;
    }

    public NightPackage getNightPackageSnapshot() {
        return nightPackageSnapshot;
    }

    public String getCurrency() {
        return currency;
    }

    public String getTimezoneSnapshot() {
        return timezoneSnapshot;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public ReservationStatus getStatus() {
        return status;
    }

    public Instant getCheckedInAt() {
        return checkedInAt;
    }

    public Instant getCheckedOutAt() {
        return checkedOutAt;
    }

    public BigDecimal getPaidAmount() {
        return paidAmount;
    }

    public PaymentMethod getPaymentMethod() {
        return paymentMethod;
    }

    public Instant getPaidAt() {
        return paidAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public Long getVersion() {
        return version;
    }
}
