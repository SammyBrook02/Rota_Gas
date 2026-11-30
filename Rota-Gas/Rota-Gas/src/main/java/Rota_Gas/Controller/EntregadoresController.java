package Rota_Gas.Controller;

import Rota_Gas.Dto.EntregadoresDTO;
import Rota_Gas.Service.EntregadoresService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/entregadores")
public class EntregadoresController {
    private final EntregadoresService entregadoresService;

    public EntregadoresController(EntregadoresService entregadoresService) {
        this.entregadoresService = entregadoresService;
    }

    @GetMapping
    public List<EntregadoresDTO> listar() {
        return entregadoresService.listarEntregadores();
    }

    @GetMapping("/{id}")
    public ResponseEntity<EntregadoresDTO> buscar(@PathVariable Long id) {
        return ResponseEntity.ok(entregadoresService.buscarEntregadorPorId(id));
    }

    @PostMapping
    public ResponseEntity<EntregadoresDTO> criar(@RequestBody EntregadoresDTO dados) {
        return ResponseEntity.status(HttpStatus.CREATED).body(entregadoresService.criarEntregador(dados));
    }

    @PutMapping("/{id}")
    public ResponseEntity<EntregadoresDTO> atualizar(@PathVariable Long id, @RequestBody EntregadoresDTO dados) {
        return ResponseEntity.ok(entregadoresService.atualizarEntregador(id, dados));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deletar(@PathVariable Long id) {
        if (!entregadoresService.deletarEntregador(id)) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.noContent().build();
    }
}
