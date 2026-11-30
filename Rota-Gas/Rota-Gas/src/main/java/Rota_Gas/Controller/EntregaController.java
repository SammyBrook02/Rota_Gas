package Rota_Gas.Controller;

import Rota_Gas.Dto.EntregaDTO;
import Rota_Gas.Service.EntregaService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/entregas")
public class EntregaController {
    private final EntregaService entregaService;

    public EntregaController(EntregaService entregaService) {
        this.entregaService = entregaService;
    }

    @GetMapping
    public List<EntregaDTO> listar() {
        return entregaService.listarEntregas();
    }

    @GetMapping("/{id}")
    public ResponseEntity<EntregaDTO> buscar(@PathVariable Long id) {
        return ResponseEntity.ok(entregaService.buscarEntregaPorId(id));
    }

    @PostMapping
    public ResponseEntity<EntregaDTO> criar(@RequestBody EntregaDTO dados) {
        return ResponseEntity.status(HttpStatus.CREATED).body(entregaService.criarEntrega(dados));
    }

    @PatchMapping("/{id}/iniciar")
    public ResponseEntity<EntregaDTO> iniciar(@PathVariable Long id, @RequestBody EntregaDTO dados) {
        return ResponseEntity.ok(entregaService.iniciarEntrega(id,
                dados == null ? null : dados.getEntregadorId()));
    }

    @PatchMapping("/{id}/concluir")
    public ResponseEntity<EntregaDTO> concluir(@PathVariable Long id) {
        return ResponseEntity.ok(entregaService.concluirEntrega(id));
    }

    @PatchMapping("/{id}/cancelar")
    public ResponseEntity<EntregaDTO> cancelar(@PathVariable Long id) {
        return ResponseEntity.ok(entregaService.cancelarEntrega(id));
    }
}
