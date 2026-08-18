package com.backend.securitytemplateresolver.security.repository;

import com.backend.securitytemplateresolver.security.entity.Cliente;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClienteRepository extends JpaRepository<Cliente, Long> {
}
