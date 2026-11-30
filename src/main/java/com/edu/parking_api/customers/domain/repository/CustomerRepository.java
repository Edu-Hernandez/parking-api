package com.edu.parking_api.customers.domain.repository;

import com.edu.parking_api.common.PageResult;
import com.edu.parking_api.customers.domain.model.Customer;
import com.edu.parking_api.customers.domain.model.DocumentType;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CustomerRepository {

    Customer save(Customer customer);

    // Un cliente de otra empresa no se encuentra: la empresa es parte de la búsqueda.
    Optional<Customer> findByIdAndCompanyId(UUID id, UUID companyId);

    // Lectura en lote: solo devuelve los clientes que pertenecen a la empresa.
    List<Customer> findAllByIdAndCompanyId(Collection<UUID> ids, UUID companyId);

    // El número llega ya normalizado.
    Optional<Customer> findByCompanyIdAndDocument(UUID companyId, DocumentType documentType, String documentNumber);

    // Orden: apellido y nombre.
    PageResult<Customer> findByCompanyId(UUID companyId, int page, int size);
}
