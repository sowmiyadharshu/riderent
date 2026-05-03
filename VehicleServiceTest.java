package com.riderent.service;

import com.riderent.model.Vehicle;
import com.riderent.repository.VehicleRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VehicleServiceTest {

    @Mock
    private VehicleRepository vehicleRepository;

    @InjectMocks
    private VehicleService vehicleService;

    @Test
    void createVehicleDefaultsStatusToAvailable() {
        Vehicle vehicle = vehicle("ABC123");
        vehicle.setStatus(null);

        when(vehicleRepository.findByLicensePlate("ABC123")).thenReturn(Optional.empty());
        when(vehicleRepository.save(any(Vehicle.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Vehicle savedVehicle = vehicleService.createVehicle(vehicle);

        assertEquals(Vehicle.VehicleStatus.AVAILABLE, savedVehicle.getStatus());
    }

    @Test
    void updateVehicleRejectsDuplicateLicensePlate() {
        Vehicle currentVehicle = vehicle("ABC123");
        currentVehicle.setId(1L);
        Vehicle otherVehicle = vehicle("XYZ789");
        otherVehicle.setId(2L);
        Vehicle update = vehicle("XYZ789");

        when(vehicleRepository.findById(1L)).thenReturn(Optional.of(currentVehicle));
        when(vehicleRepository.findByLicensePlate("XYZ789")).thenReturn(Optional.of(otherVehicle));

        RuntimeException exception = assertThrows(RuntimeException.class,
                () -> vehicleService.updateVehicle(1L, update));

        assertEquals("Vehicle with license plate XYZ789 already exists", exception.getMessage());
        verify(vehicleRepository, never()).save(any());
    }

    private static Vehicle vehicle(String licensePlate) {
        return new Vehicle("Toyota", "Camry", 2024, licensePlate,
                Vehicle.VehicleType.SEDAN, BigDecimal.valueOf(75), 5);
    }
}
