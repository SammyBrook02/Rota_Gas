package Rota_Gas.Service;

import Rota_Gas.Dto.PedidoDTO;
import Rota_Gas.Entities.*;
import Rota_Gas.Repository.ClienteRepository;
import Rota_Gas.Repository.PedidoRepository;
import Rota_Gas.Repository.ProdutoRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

@Service
public class PedidoService {
    private final PedidoRepository pedidoRepository;
    private final ClienteRepository clienteRepository;
    private final ProdutoRepository produtoRepository;

    public PedidoService(PedidoRepository pedidoRepository, ClienteRepository clienteRepository,
                         ProdutoRepository produtoRepository) {
        this.pedidoRepository = pedidoRepository;
        this.clienteRepository = clienteRepository;
        this.produtoRepository = produtoRepository;
    }

    @Transactional(readOnly = true)
    public List<PedidoDTO> listarPedidos() {
        return pedidoRepository.findAll().stream().map(this::paraDTO).toList();
    }

    @Transactional(readOnly = true)
    public PedidoDTO buscarPedidoPorId(Long id) {
        return paraDTO(encontrarPedido(id));
    }

    @Transactional
    public PedidoDTO criarPedido(PedidoDTO dados) {
        validarPedido(dados);
        Cliente cliente = clienteRepository.findById(dados.getClienteId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Cliente não encontrado."));
        Map<Long, Integer> quantidades = agruparItens(dados.getItens());
        Map<Long, Produto> produtos = bloquearProdutos(quantidades);
        validarEstoque(produtos, quantidades);

        Pedido pedido = new Pedido();
        pedido.setCliente(cliente);
        pedido.setFormaPagamento(dados.getFormaPagamento());
        pedido.setObservacao(dados.getObservacao());
        adicionarItens(pedido, produtos, quantidades);
        return paraDTO(pedidoRepository.save(pedido));
    }

    @Transactional
    public PedidoDTO atualizarPedido(Long id, PedidoDTO dados) {
        validarPedido(dados);
        Pedido pedido = encontrarPedido(id);
        if (pedido.getStatus() != StatusPedido.PENDENTE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Somente pedidos pendentes podem ser alterados.");
        }

        Cliente cliente = clienteRepository.findById(dados.getClienteId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Cliente não encontrado."));
        Map<Long, Integer> novasQuantidades = agruparItens(dados.getItens());
        Map<Long, Integer> quantidadesAnteriores = new TreeMap<>();
        for (ItemPedido item : pedido.getItens()) {
            quantidadesAnteriores.merge(item.getProduto().getId(), item.getQuantidade(), Integer::sum);
        }

        Map<Long, Integer> idsBloqueados = new TreeMap<>(quantidadesAnteriores);
        novasQuantidades.forEach((produtoId, quantidade) -> idsBloqueados.putIfAbsent(produtoId, quantidade));
        Map<Long, Produto> produtos = bloquearProdutos(idsBloqueados);

        quantidadesAnteriores.forEach((produtoId, quantidade) -> {
            Produto produto = produtos.get(produtoId);
            produto.setEstoque(produto.getEstoque() + quantidade);
        });
        validarEstoque(produtos, novasQuantidades);

        pedido.getItens().clear();
        pedido.setCliente(cliente);
        pedido.setFormaPagamento(dados.getFormaPagamento());
        pedido.setObservacao(dados.getObservacao());
        adicionarItens(pedido, produtos, novasQuantidades);
        return paraDTO(pedidoRepository.save(pedido));
    }

    @Transactional
    public PedidoDTO confirmarPedido(Long id) {
        Pedido pedido = encontrarPedido(id);
        if (pedido.getStatus() != StatusPedido.PENDENTE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Somente pedidos pendentes podem ser confirmados.");
        }
        pedido.setStatus(StatusPedido.CONFIRMADO);
        return paraDTO(pedidoRepository.save(pedido));
    }

    @Transactional
    public PedidoDTO cancelarPedido(Long id) {
        Pedido pedido = encontrarPedido(id);
        if (pedido.getStatus() != StatusPedido.PENDENTE
                && pedido.getStatus() != StatusPedido.CONFIRMADO) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "O pedido não pode ser cancelado no status atual.");
        }
        Entrega entrega = pedido.getEntrega();
        if (entrega != null && entrega.getStatus() != StatusEntrega.AGUARDANDO) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Não é possível cancelar pedido cuja entrega já foi iniciada.");
        }

        Map<Long, Integer> quantidades = new TreeMap<>();
        for (ItemPedido item : pedido.getItens()) {
            quantidades.merge(item.getProduto().getId(), item.getQuantidade(), Integer::sum);
        }
        Map<Long, Produto> produtos = bloquearProdutos(quantidades);
        quantidades.forEach((produtoId, quantidade) -> {
            Produto produto = produtos.get(produtoId);
            produto.setEstoque(produto.getEstoque() + quantidade);
        });

        if (entrega != null) {
            entrega.setStatus(StatusEntrega.CANCELADA);
        }
        pedido.setStatus(StatusPedido.CANCELADO);
        return paraDTO(pedidoRepository.save(pedido));
    }

    private void validarPedido(PedidoDTO dados) {
        if (dados == null || dados.getClienteId() == null || dados.getFormaPagamento() == null
                || dados.getItens() == null || dados.getItens().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Informe clienteId, formaPagamento e ao menos um item.");
        }
    }

    private Map<Long, Integer> agruparItens(List<PedidoDTO.ItemDTO> itens) {
        Map<Long, Integer> quantidades = new TreeMap<>();
        for (PedidoDTO.ItemDTO item : itens) {
            if (item == null || item.getProdutoId() == null
                    || item.getQuantidade() == null || item.getQuantidade() <= 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Cada item deve informar produtoId e quantidade maior que zero.");
            }
            try {
                quantidades.merge(item.getProdutoId(), item.getQuantidade(), Math::addExact);
            } catch (ArithmeticException exception) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "A quantidade informada excede o limite permitido.", exception);
            }
        }
        return quantidades;
    }

    private Map<Long, Produto> bloquearProdutos(Map<Long, Integer> quantidades) {
        Map<Long, Produto> produtos = new TreeMap<>();
        for (Long produtoId : quantidades.keySet()) {
            Produto produto = produtoRepository.findByIdForUpdate(produtoId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                            "Produto " + produtoId + " não encontrado."));
            produtos.put(produtoId, produto);
        }
        return produtos;
    }

    private void validarEstoque(Map<Long, Produto> produtos, Map<Long, Integer> quantidades) {
        quantidades.forEach((produtoId, quantidade) -> {
            Produto produto = produtos.get(produtoId);
            if (!Boolean.TRUE.equals(produto.getAtivo())
                    || produto.getPreco() == null
                    || produto.getPreco().compareTo(BigDecimal.ZERO) < 0) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Produto " + produtoId + " não está disponível para venda.");
            }
            if (produto.getEstoque() == null || produto.getEstoque() < quantidade) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Estoque insuficiente para o produto " + produto.getNome() + ".");
            }
        });
    }

    private void adicionarItens(Pedido pedido, Map<Long, Produto> produtos, Map<Long, Integer> quantidades) {
        quantidades.forEach((produtoId, quantidade) -> {
            Produto produto = produtos.get(produtoId);
            produto.setEstoque(produto.getEstoque() - quantidade);
            ItemPedido item = new ItemPedido();
            item.setProduto(produto);
            item.setQuantidade(quantidade);
            item.setPrecoUnitario(produto.getPreco());
            pedido.adicionarItem(item);
        });
        pedido.calcularTotal();
    }

    private Pedido encontrarPedido(Long id) {
        return pedidoRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pedido não encontrado."));
    }

    private PedidoDTO paraDTO(Pedido pedido) {
        PedidoDTO dto = new PedidoDTO();
        dto.setId(pedido.getId());
        dto.setClienteId(pedido.getCliente().getId());
        dto.setFormaPagamento(pedido.getFormaPagamento());
        dto.setObservacao(pedido.getObservacao());
        dto.setStatus(pedido.getStatus());
        dto.setDataPedido(pedido.getDataPedido());
        dto.setValorTotal(pedido.getValorTotal());
        List<PedidoDTO.ItemDTO> itens = new ArrayList<>();
        for (ItemPedido item : pedido.getItens()) {
            PedidoDTO.ItemDTO itemDTO = new PedidoDTO.ItemDTO();
            itemDTO.setProdutoId(item.getProduto().getId());
            itemDTO.setProdutoNome(item.getProduto().getNome());
            itemDTO.setQuantidade(item.getQuantidade());
            itemDTO.setPrecoUnitario(item.getPrecoUnitario());
            itemDTO.setSubtotal(item.getSubtotal());
            itens.add(itemDTO);
        }
        dto.setItens(itens);
        return dto;
    }
}
