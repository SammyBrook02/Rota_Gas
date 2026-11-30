package Rota_Gas.Service;

import Rota_Gas.Dto.EntregaDTO;
import Rota_Gas.Entities.*;
import Rota_Gas.Repository.EntregaRepository;
import Rota_Gas.Repository.EntregadoresRepository;
import Rota_Gas.Repository.PedidoRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class EntregaService {
    private final EntregaRepository entregaRepository;
    private final PedidoRepository pedidoRepository;
    private final EntregadoresRepository entregadoresRepository;
    private final PedidoService pedidoService;

    public EntregaService(EntregaRepository entregaRepository, PedidoRepository pedidoRepository,
                          EntregadoresRepository entregadoresRepository, PedidoService pedidoService) {
        this.entregaRepository = entregaRepository;
        this.pedidoRepository = pedidoRepository;
        this.entregadoresRepository = entregadoresRepository;
        this.pedidoService = pedidoService;
    }

    @Transactional(readOnly = true)
    public List<EntregaDTO> listarEntregas() {
        return entregaRepository.findAll().stream().map(this::paraDTO).toList();
    }

    @Transactional(readOnly = true)
    public EntregaDTO buscarEntregaPorId(Long id) {
        return paraDTO(encontrarEntrega(id));
    }

    @Transactional
    public EntregaDTO criarEntrega(EntregaDTO dados) {
        validarEndereco(dados);
        Pedido pedido = pedidoRepository.findById(dados.getPedidoId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pedido não encontrado."));
        if (pedido.getStatus() == StatusPedido.CANCELADO) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Não é permitido criar entrega para pedido cancelado.");
        }
        if (pedido.getStatus() != StatusPedido.CONFIRMADO) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "O pedido precisa estar confirmado para gerar uma entrega.");
        }
        if (entregaRepository.existsByPedidoId(pedido.getId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Já existe uma entrega para este pedido.");
        }

        Entrega entrega = new Entrega();
        entrega.setPedido(pedido);
        entrega.setLogradouro(dados.getLogradouro());
        entrega.setBairro(dados.getBairro());
        entrega.setCep(dados.getCep());
        entrega.setNumero(dados.getNumero());
        entrega.setComplemento(dados.getComplemento());
        pedido.setEntrega(entrega);
        try {
            return paraDTO(entregaRepository.saveAndFlush(entrega));
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Já existe uma entrega para este pedido.", exception);
        }
    }

    @Transactional
    public EntregaDTO iniciarEntrega(Long id, Long entregadorId) {
        if (entregadorId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Informe entregadorId.");
        }
        Entrega entrega = encontrarEntrega(id);
        if (entrega.getStatus() != StatusEntrega.AGUARDANDO
                || entrega.getPedido().getStatus() != StatusPedido.CONFIRMADO) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Somente entrega aguardando de pedido confirmado pode ser iniciada.");
        }
        Entregadores entregador = entregadoresRepository.findById(entregadorId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Entregador não encontrado."));
        if (!Boolean.TRUE.equals(entregador.getAtivo())
                || !Boolean.TRUE.equals(entregador.getDisponiblidade())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "O entregador não está ativo ou disponível.");
        }

        entrega.setEntregador(entregador);
        entrega.setStatus(StatusEntrega.EM_ROTA);
        entrega.setSaidaParaEntrega(LocalDateTime.now());
        entrega.getPedido().setStatus(StatusPedido.EM_ROTA);
        entregador.setDisponiblidade(false);
        return paraDTO(entregaRepository.save(entrega));
    }

    @Transactional
    public EntregaDTO concluirEntrega(Long id) {
        Entrega entrega = encontrarEntrega(id);
        if (entrega.getStatus() != StatusEntrega.EM_ROTA) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Somente entregas em rota podem ser concluídas.");
        }
        entrega.setStatus(StatusEntrega.ENTREGUE);
        entrega.setDataEntrega(LocalDateTime.now());
        entrega.getPedido().setStatus(StatusPedido.ENTREGUE);
        entrega.getEntregador().setDisponiblidade(true);
        return paraDTO(entregaRepository.save(entrega));
    }

    @Transactional
    public EntregaDTO cancelarEntrega(Long id) {
        Entrega entrega = encontrarEntrega(id);
        if (entrega.getStatus() != StatusEntrega.AGUARDANDO) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Somente entregas ainda não iniciadas podem ser canceladas.");
        }
        pedidoService.cancelarPedido(entrega.getPedido().getId());
        return paraDTO(entregaRepository.save(entrega));
    }

    private void validarEndereco(EntregaDTO dados) {
        if (dados == null || dados.getPedidoId() == null
                || vazio(dados.getLogradouro()) || vazio(dados.getBairro())
                || vazio(dados.getCep()) || vazio(dados.getNumero())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Informe pedidoId, logradouro, bairro, cep e número.");
        }
    }

    private boolean vazio(String valor) {
        return valor == null || valor.isBlank();
    }

    private Entrega encontrarEntrega(Long id) {
        return entregaRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Entrega não encontrada."));
    }

    private EntregaDTO paraDTO(Entrega entrega) {
        EntregaDTO dto = new EntregaDTO();
        dto.setId(entrega.getId());
        dto.setPedidoId(entrega.getPedido().getId());
        dto.setLogradouro(entrega.getLogradouro());
        dto.setBairro(entrega.getBairro());
        dto.setCep(entrega.getCep());
        dto.setNumero(entrega.getNumero());
        dto.setComplemento(entrega.getComplemento());
        dto.setStatus(entrega.getStatus());
        dto.setSaidaParaEntrega(entrega.getSaidaParaEntrega());
        dto.setDataEntrega(entrega.getDataEntrega());
        if (entrega.getEntregador() != null) {
            dto.setEntregadorId(entrega.getEntregador().getId());
            dto.setEntregadorNome(entrega.getEntregador().getNome());
        }
        return dto;
    }
}
