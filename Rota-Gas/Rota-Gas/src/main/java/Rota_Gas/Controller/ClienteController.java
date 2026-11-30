package Rota_Gas.Controller;

import Rota_Gas.Dto.ClienteDTO;
import Rota_Gas.Service.ClienteService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/clientes")
public class ClienteController {

    private final ClienteService clienteService;

    public ClienteController(ClienteService clienteService) {
        this.clienteService = clienteService;
    }

    @GetMapping
    public List<ClienteDTO> listar() {
        return clienteService.listarClientes();
    }

   @GetMapping("/{id}")
    public ResponseEntity<ClienteDTO> buscar(@PathVariable Long id) {
        return ResponseEntity.ok(clienteService.buscarClientePorId(id));
   }

   @PostMapping
    public ResponseEntity<ClienteDTO> criar(@RequestBody ClienteDTO dados) {
        return ResponseEntity.status(HttpStatus.CREATED).body(clienteService.salvarClientes(dados));
   }

    @PutMapping("/{id}")
    public ResponseEntity<ClienteDTO> atualizar(@PathVariable Long id, @RequestBody ClienteDTO dados) {
        return ResponseEntity.ok(clienteService.atualizarCliente( id, dados));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deletar(@PathVariable Long id) {
        if (!clienteService.deletarCliente(id)) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.noContent().build();
    }

    }









