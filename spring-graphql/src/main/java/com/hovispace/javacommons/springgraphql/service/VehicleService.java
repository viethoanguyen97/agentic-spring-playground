package com.hovispace.javacommons.springgraphql.service;

import com.hovispace.javacommons.springgraphql.dao.VehicleRepository;
import com.hovispace.javacommons.springgraphql.entity.Vehicle;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Optional;

public class VehicleService {

    private final VehicleRepository _vehicleRepository;

    @Autowired
    public VehicleService(VehicleRepository vehicleRepository) {
        _vehicleRepository = vehicleRepository;
    }

    @Transactional
    public Vehicle createVehicle(String type, String modelCode, String brandName, String launchDate) {
        Vehicle vehicle = new Vehicle();
        vehicle.setType(type);
        vehicle.setModelCode(modelCode);
        vehicle.setBrandName(brandName);
        if (launchDate != null) {
            try {
                vehicle.setLaunchDate(LocalDate.parse(launchDate));
            } catch (DateTimeParseException e) {
                throw new InvalidArgumentException("launchDate", "must be an ISO-8601 date (yyyy-MM-dd)", e);
            }
        }

        return _vehicleRepository.save(vehicle);
    }

    @Transactional(readOnly = true)
    public List<Vehicle> getAllVehicles(int count) {
        if (count == 0) {
            return List.of();
        }
        return _vehicleRepository
                .findAll(PageRequest.of(0, count, Sort.by("id")))
                .getContent();
    }

    @Transactional(readOnly = true)
    public Optional<Vehicle> getVehicle(int id) {
        return _vehicleRepository.findById(id);
    }
}
