package Rota_Gas.Repository;

import Rota_Gas.Entities.Entregadores;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface EntregadoresRepository extends JpaRepository<Entregadores, Long> {
}
