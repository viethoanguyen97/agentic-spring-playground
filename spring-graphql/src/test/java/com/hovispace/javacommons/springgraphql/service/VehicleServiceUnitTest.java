package com.hovispace.javacommons.springgraphql.service;

import static java.util.Arrays.asList;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

import com.hovispace.javacommons.springgraphql.dao.VehicleRepository;
import com.hovispace.javacommons.springgraphql.entity.Vehicle;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

@ExtendWith(MockitoExtension.class)
public class VehicleServiceUnitTest {

    @Mock
    private VehicleRepository _vehicleRepository;

    @Test
    public void test_that_getAllVehicles_returns_expected_data() throws Exception {
        VehicleService vehicleService = new VehicleService(_vehicleRepository);
        Vehicle vehicle1 = new Vehicle();
        Vehicle vehicle2 = new Vehicle();

        when(_vehicleRepository.findAll(PageRequest.of(0, 1, Sort.by("id"))))
                .thenReturn(new PageImpl<>(asList(vehicle1)));
        when(_vehicleRepository.findAll(PageRequest.of(0, 2, Sort.by("id"))))
                .thenReturn(new PageImpl<>(asList(vehicle1, vehicle2)));

        assertThat(vehicleService.getAllVehicles(1)).containsExactly(vehicle1);
        assertThat(vehicleService.getAllVehicles(2)).containsExactly(vehicle1, vehicle2);
    }

    @Test
    public void getAllVehicles_requestsPageSortedById() {
        VehicleService vehicleService = new VehicleService(_vehicleRepository);
        when(_vehicleRepository.findAll(PageRequest.of(0, 2, Sort.by("id")))).thenReturn(new PageImpl<>(asList()));

        vehicleService.getAllVehicles(2);

        verify(_vehicleRepository).findAll(PageRequest.of(0, 2, Sort.by("id")));
        verify(_vehicleRepository, never()).findAll();
    }

    @Test
    public void getAllVehicles_withZeroCount_returnsEmptyWithoutQuery() {
        VehicleService vehicleService = new VehicleService(_vehicleRepository);

        assertThat(vehicleService.getAllVehicles(0)).isEmpty();

        verifyNoInteractions(_vehicleRepository);
    }

    @Test
    public void createVehicle_withInvalidDate_throwsInvalidArgumentException() {
        VehicleService vehicleService = new VehicleService(_vehicleRepository);

        assertThatThrownBy(() -> vehicleService.createVehicle("type", "model", "brand", "nope"))
                .isInstanceOfSatisfying(
                        InvalidArgumentException.class,
                        e -> assertThat(e.getArgumentName()).isEqualTo("launchDate"));

        verify(_vehicleRepository, never()).save(any());
    }

    @Test
    public void createVehicle_withoutLaunchDate_savesVehicleWithNullDate() {
        VehicleService vehicleService = new VehicleService(_vehicleRepository);

        vehicleService.createVehicle("type", "model", "brand", null);

        ArgumentCaptor<Vehicle> captor = ArgumentCaptor.forClass(Vehicle.class);
        verify(_vehicleRepository).save(captor.capture());
        assertThat(captor.getValue().getLaunchDate()).isNull();
    }

    @Test
    public void test_that_getVehicle_returns_vehicle_with_exact_id() throws Exception {
        VehicleService vehicleService = new VehicleService(_vehicleRepository);
        Vehicle vehicle = new Vehicle();

        when(_vehicleRepository.findById(eq(1))).thenReturn(Optional.of(vehicle));

        assertThat(vehicleService.getVehicle(1)).isPresent();
        assertThat(vehicleService.getVehicle(1).get()).isEqualTo(vehicle);
    }

    @Test
    public void test_that_createVehicle_save_vehicle_with_exact_properties() throws Exception {
        VehicleService vehicleService = new VehicleService(_vehicleRepository);

        vehicleService.createVehicle("type", "modelCode", "brandName", "2020-06-27");

        ArgumentCaptor<Vehicle> vehicleArgumentCaptor = ArgumentCaptor.forClass(Vehicle.class);
        verify(_vehicleRepository).save(vehicleArgumentCaptor.capture());
        Vehicle vehicle = vehicleArgumentCaptor.getValue();

        assertThat(vehicle.getType()).isEqualTo("type");
        assertThat(vehicle.getModelCode()).isEqualTo("modelCode");
        assertThat(vehicle.getBrandName()).isEqualTo("brandName");
        assertThat(vehicle.getLaunchDate()).isEqualTo(LocalDate.parse("2020-06-27"));
    }
}
