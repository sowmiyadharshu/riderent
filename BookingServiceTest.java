package com.riderent.service;

import com.riderent.model.Booking;
import com.riderent.model.Customer;
import com.riderent.model.Vehicle;
import com.riderent.repository.BookingRepository;
import com.riderent.repository.CustomerRepository;
import com.riderent.repository.VehicleRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BookingServiceTest {

    @Mock
    private BookingRepository bookingRepository;

    @Mock
    private CustomerRepository customerRepository;

    @Mock
    private VehicleRepository vehicleRepository;

    @InjectMocks
    private BookingService bookingService;

    @Test
    void createBookingRejectsEqualStartAndEndDates() {
        LocalDateTime startDate = LocalDateTime.now().plusDays(1);

        RuntimeException exception = assertThrows(RuntimeException.class,
                () -> bookingService.createBooking(1L, 1L, startDate, startDate));

        assertEquals("End date must be after start date", exception.getMessage());
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void createBookingRejectsPendingConflicts() {
        Customer customer = new Customer("Jane", "Doe", "jane@example.com", "555-0101", "DL100");
        customer.setId(1L);
        Vehicle vehicle = vehicle("ABC123", BigDecimal.valueOf(90));
        Booking pendingBooking = new Booking(customer, vehicle,
                LocalDateTime.now().plusDays(2),
                LocalDateTime.now().plusDays(4));

        LocalDateTime startDate = LocalDateTime.now().plusDays(3);
        LocalDateTime endDate = LocalDateTime.now().plusDays(5);

        when(customerRepository.findById(1L)).thenReturn(Optional.of(customer));
        when(vehicleRepository.findById(1L)).thenReturn(Optional.of(vehicle));
        when(bookingRepository.findConflictingBookings(eq(1L), eq(startDate), eq(endDate)))
                .thenReturn(List.of(pendingBooking));

        RuntimeException exception = assertThrows(RuntimeException.class,
                () -> bookingService.createBooking(1L, 1L, startDate, endDate));

        assertEquals("Vehicle is already booked for the selected dates", exception.getMessage());
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void createBookingRoundsPartialRentalDaysUp() {
        Customer customer = new Customer("John", "Doe", "john@example.com", "555-0102", "DL101");
        customer.setId(1L);
        Vehicle vehicle = vehicle("XYZ789", BigDecimal.valueOf(100));
        LocalDateTime startDate = LocalDateTime.now().plusDays(1);
        LocalDateTime endDate = startDate.plusHours(25);

        when(customerRepository.findById(1L)).thenReturn(Optional.of(customer));
        when(vehicleRepository.findById(1L)).thenReturn(Optional.of(vehicle));
        when(bookingRepository.findConflictingBookings(eq(1L), eq(startDate), eq(endDate)))
                .thenReturn(List.of());
        when(bookingRepository.save(any(Booking.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Booking booking = bookingService.createBooking(1L, 1L, startDate, endDate);

        assertEquals(0, BigDecimal.valueOf(200).compareTo(booking.getTotalAmount()));
        assertEquals(2, booking.getRentalDays());
    }

    private static Vehicle vehicle(String licensePlate, BigDecimal dailyRate) {
        Vehicle vehicle = new Vehicle("Toyota", "Camry", 2024, licensePlate,
                Vehicle.VehicleType.SEDAN, dailyRate, 5);
        vehicle.setId(1L);
        vehicle.setStatus(Vehicle.VehicleStatus.AVAILABLE);
        return vehicle;
    }
}
