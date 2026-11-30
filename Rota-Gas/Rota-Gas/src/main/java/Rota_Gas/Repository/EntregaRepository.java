package Rota_Gas.Repository;

import Rota_Gas.Entities.Entrega;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface EntregaRepository extends JpaRepository<Entrega, Long> {
    boolean existsByPedidoId(Long pedidoId);
}
