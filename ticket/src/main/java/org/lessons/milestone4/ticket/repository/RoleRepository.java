package org.lessons.milestone4.ticket.repository;

import java.util.Optional;

import org.lessons.milestone4.ticket.model.Role;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RoleRepository extends JpaRepository<Role, Integer> {

    Optional<Role> findByNome(String nome);
}
