package dev.carlosramosm.mybank.authorization.dm.repository;

import dev.carlosramosm.mybank.authorization.dm.model.CredentialEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface CredentialRepository extends JpaRepository<CredentialEntity, Long> {

    Optional<CredentialEntity> findByUsername(String username);
}
