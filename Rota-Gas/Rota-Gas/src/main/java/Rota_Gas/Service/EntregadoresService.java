package Rota_Gas.Service;

import Rota_Gas.Dto.EntregadoresDTO;
import Rota_Gas.Entities.Entregadores;
import Rota_Gas.Repository.EntregadoresRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class EntregadoresService {
    private final EntregadoresRepository entregadoresRepository;

    public EntregadoresService(EntregadoresRepository entregadoresRepository) {
        this.entregadoresRepository = entregadoresRepository;
    }

    @Transactional(readOnly = true)
    public List<EntregadoresDTO> listarEntregadores() {
        return entregadoresRepository.findAll().stream().map(this::paraDTO).toList();
    }

    @Transactional(readOnly = true)
    public EntregadoresDTO buscarEntregadorPorId(Long id) {
        return paraDTO(encontrarEntregador(id));
    }

    @Transactional
    public EntregadoresDTO criarEntregador(EntregadoresDTO dados) {
        validarEntregador(dados);
        Entregadores entregador = new Entregadores();
        atualizarDados(entregador, dados);
        return paraDTO(entregadoresRepository.save(entregador));
    }

    @Transactional
    public EntregadoresDTO atualizarEntregador(Long id, EntregadoresDTO dados) {
        validarEntregador(dados);
        Entregadores entregador = encontrarEntregador(id);
        atualizarDados(entregador, dados);
        return paraDTO(entregadoresRepository.save(entregador));
    }

    @Transactional
    public boolean deletarEntregador(Long id) {
        if (!entregadoresRepository.existsById(id)) {
            return false;
        }
        entregadoresRepository.deleteById(id);
        return true;
    }

    private void validarEntregador(EntregadoresDTO dados) {
        if (dados == null || vazio(dados.getNome()) || vazio(dados.getCpf())
                || vazio(dados.getPlacaVeiculo())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Informe nome, cpf e placaVeiculo.");
        }
    }

    private boolean vazio(String valor) {
        return valor == null || valor.isBlank();
    }

    private Entregadores encontrarEntregador(Long id) {
        return entregadoresRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Entregador nao encontrado."));
    }

    private void atualizarDados(Entregadores entregador, EntregadoresDTO dados) {
        entregador.setNome(dados.getNome());
        entregador.setCpf(dados.getCpf());
        entregador.setPlacaVeiculo(dados.getPlacaVeiculo());
        entregador.setAtivo(dados.getAtivo() == null ? true : dados.getAtivo());
        entregador.setDisponiblidade(
                dados.getDisponibilidade() == null ? true : dados.getDisponibilidade());
        if (dados.getData() != null) {
            entregador.setData(dados.getData());
        }
    }

    private EntregadoresDTO paraDTO(Entregadores entregador) {
        EntregadoresDTO dto = new EntregadoresDTO();
        dto.setId(entregador.getId());
        dto.setNome(entregador.getNome());
        dto.setCpf(entregador.getCpf());
        dto.setPlacaVeiculo(entregador.getPlacaVeiculo());
        dto.setAtivo(entregador.getAtivo());
        dto.setDisponibilidade(entregador.getDisponiblidade());
        dto.setData(entregador.getData());
        return dto;
    }
}
