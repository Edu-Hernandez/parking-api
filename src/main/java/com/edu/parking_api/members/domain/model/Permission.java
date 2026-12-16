package com.edu.parking_api.members.domain.model;

import java.util.UUID;

/**
 * Permiso del catálogo (tabla permissions). El catálogo lo definen las migraciones porque cada
 * código lo comprueba el código de la API; lo que se administra en datos es qué rol tiene cuáles.
 */
public record Permission(
        UUID id,
        String code,
        String description
) {}
