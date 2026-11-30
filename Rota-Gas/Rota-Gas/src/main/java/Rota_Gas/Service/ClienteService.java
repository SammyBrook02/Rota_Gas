package Rota_Gas.Service;

import Rota_Gas.Dto.ClienteDTO;
import Rota_Gas.Entities.Cliente;
import Rota_Gas.Repository.ClienteRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class ClienteService {
    private final ClienteRepository clienteRepository;

    public ClienteService(ClienteRepository clienteRepository) {
        this.clienteRepository = clienteRepository;
    }

    @Transactional(readOnly = true)
    public List<ClienteDTO> listarClientes() {
        return clienteRepository.findAll().stream().map(this::paraDTO).toList();
    }

    @Transactional(readOnly = true)
    public ClienteDTO buscarClientePorId(Long id){
        return paraDTO(encontrarCliente(id));
    }

    @Transactional
    public ClienteDTO salvarClientes(ClienteDTO dados){
        validarCliente(dados);
        Cliente cliente = new Cliente();
        atualizarDados(cliente, dados);
        return paraDTO(clienteRepository.save(cliente));
    }

    @Transactional
    public ClienteDTO atualizarCliente(Long id, ClienteDTO dados){
        validarCliente(dados);
        Cliente cliente = encontrarCliente(id);
        atualizarDados(cliente, dados);
        return paraDTO(clienteRepository.save(cliente));
    }

    @Transactional
    public boolean deletarCliente (Long id){
        if (!clienteRepository.existsById(id)) {
            return false;
        }
        clienteRepository.deleteById(id);
        return true;
    }

    private void validarCliente(ClienteDTO dados) {
        if (dados == null || vazio(dados.getNome()) || vazio(dados.getEndereco())
                || vazio(dados.getCep()) || vazio(dados.getTelefone())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Informe nome, endereco, cep e telefone.");
        }
    }

    private boolean vazio(String valor) {
        return valor == null || valor.isBlank();
    }

    private Cliente encontrarCliente(Long id) {
        return clienteRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Cliente nao encontrado."));
    }

    private void atualizarDados(Cliente cliente, ClienteDTO dados) {
        cliente.setNome(dados.getNome());
        cliente.setEndereco(dados.getEndereco());
        cliente.setComplemento(dados.getComplemento());
        cliente.setCep(dados.getCep());
        cliente.setTelefone(dados.getTelefone());
    }

    private ClienteDTO paraDTO(Cliente cliente) {
        ClienteDTO dto = new ClienteDTO();
        dto.setId(cliente.getId());
        dto.setNome(cliente.getNome());
        dto.setEndereco(cliente.getEndereco());
        dto.setComplemento(cliente.getComplemento());
        dto.setCep(cliente.getCep());
        dto.setTelefone(cliente.getTelefone());
        return dto;
    }
}
