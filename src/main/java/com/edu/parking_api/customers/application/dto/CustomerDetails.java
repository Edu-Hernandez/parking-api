package com.edu.parking_api.customers.application.dto;

import com.edu.parking_api.customers.domain.model.Customer;
import com.edu.parking_api.vehicles.domain.model.Vehicle;

import java.util.List;

/** Un cliente junto con sus vehículos. */
public record CustomerDetails(Customer customer, List<Vehicle> vehicles) {}
