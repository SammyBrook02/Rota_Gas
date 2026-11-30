package Rota_Gas;

import Rota_Gas.Dto.EntregaDTO;
import Rota_Gas.Dto.PedidoDTO;
import Rota_Gas.Entities.*;
import Rota_Gas.Repository.ClienteRepository;
import Rota_Gas.Repository.EntregaRepository;
import Rota_Gas.Repository.EntregadoresRepository;
import Rota_Gas.Repository.PedidoRepository;
import Rota_Gas.Repository.ProdutoRepository;
import Rota_Gas.Service.EntregaService;
import Rota_Gas.Service.PedidoService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class PedidoEntregaIntegrationTests {
    @Autowired private MockMvc mockMvc;
    @Autowired private PedidoService pedidoService;
    @Autowired private EntregaService entregaService;
    @Autowired private ClienteRepository clienteRepository;
    @Autowired private ProdutoRepository produtoRepository;
    @Autowired private PedidoRepository pedidoRepository;
    @Autowired private EntregaRepository entregaRepository;
    @Autowired private EntregadoresRepository entregadoresRepository;

    private Cliente cliente;
    private Produto produto;

    @BeforeEach
    void prepararDados() {
        cliente = new Cliente();
        cliente.setNome("Cliente Teste");
        cliente = clienteRepository.save(cliente);

        produto = new Produto();
        produto.setNome("Botijão");
        produto.setPreco(new BigDecimal("25.50"));
        produto.setEstoque(5);
        produto.setAtivo(true);
        produto = produtoRepository.save(produto);
    }

    @Test
    void criaPedidoCalculaTotalEDescontaEstoque() {
        PedidoDTO pedido = pedidoService.criarPedido(novoPedido(2));

        assertThat(pedido.getId()).isNotNull();
        assertThat(pedido.getStatus()).isEqualTo(StatusPedido.PENDENTE);
        assertThat(pedido.getValorTotal()).isEqualByComparingTo("51.00");
        assertThat(pedido.getItens()).hasSize(1);
        assertThat(produtoRepository.findById(produto.getId()).orElseThrow().getEstoque()).isEqualTo(3);
    }

    @Test
    void endpointsDePedidoCriamRespostaEPermitemCancelamento() throws Exception {
        String conteudo = """
                {
                  "clienteId": %d,
                  "formaPagamento": "PIX",
                  "itens": [{"produtoId": %d, "quantidade": 2}]
                }
                """.formatted(cliente.getId(), produto.getId());

        String resposta = mockMvc.perform(post("/pedidos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(conteudo))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDENTE"))
                .andExpect(jsonPath("$.valorTotal").value(51.0))
                .andExpect(jsonPath("$.itens[0].produtoNome").value("Botijão"))
                .andReturn().getResponse().getContentAsString();
        Matcher idMatcher = Pattern.compile("\"id\"\\s*:\\s*(\\d+)").matcher(resposta);
        assertThat(idMatcher.find()).isTrue();

        mockMvc.perform(patch("/pedidos/{id}/cancelar", Long.parseLong(idMatcher.group(1))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELADO"));
        assertThat(produtoRepository.findById(produto.getId()).orElseThrow().getEstoque()).isEqualTo(5);
    }

    @Test
    void rejeitaFaltaDeEstoqueEAgregaItensRepetidosDoMesmoProduto() {
        assertThatThrownBy(() -> pedidoService.criarPedido(novoPedido(6)))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("Estoque insuficiente");
        assertThat(produtoRepository.findById(produto.getId()).orElseThrow().getEstoque()).isEqualTo(5);

        PedidoDTO pedido = novoPedido(2);
        PedidoDTO.ItemDTO itemAdicional = new PedidoDTO.ItemDTO();
        itemAdicional.setProdutoId(produto.getId());
        itemAdicional.setQuantidade(1);
        pedido.setItens(new ArrayList<>(pedido.getItens()));
        pedido.getItens().add(itemAdicional);

        PedidoDTO criado = pedidoService.criarPedido(pedido);
        assertThat(criado.getItens()).hasSize(1);
        assertThat(criado.getItens().getFirst().getQuantidade()).isEqualTo(3);
        assertThat(produtoRepository.findById(produto.getId()).orElseThrow().getEstoque()).isEqualTo(2);
    }

    @Test
    void cancelarPedidoDevolveEstoqueEAEntregaNaoPodeSerDuplicada() {
        PedidoDTO pedido = pedidoService.criarPedido(novoPedido(2));
        pedidoService.confirmarPedido(pedido.getId());
        EntregaDTO dadosEntrega = novaEntrega(pedido.getId());
        EntregaDTO entrega = entregaService.criarEntrega(dadosEntrega);

        assertThat(entregaRepository.findById(entrega.getId())).isPresent();
        assertThatThrownBy(() -> entregaService.criarEntrega(dadosEntrega))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("Já existe uma entrega");

        pedidoService.cancelarPedido(pedido.getId());
        assertThat(produtoRepository.findById(produto.getId()).orElseThrow().getEstoque()).isEqualTo(5);
        assertThat(entregaRepository.findById(entrega.getId()).orElseThrow().getStatus())
                .isEqualTo(StatusEntrega.CANCELADA);
        assertThatThrownBy(() -> entregaService.criarEntrega(dadosEntrega))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("pedido cancelado");
    }

    @Test
    void concluirEntregaAtualizaPedidoEDeixaEntregadorDisponivel() {
        PedidoDTO pedido = pedidoService.criarPedido(novoPedido(1));
        pedidoService.confirmarPedido(pedido.getId());
        EntregaDTO entrega = entregaService.criarEntrega(novaEntrega(pedido.getId()));

        Entregadores entregador = new Entregadores();
        entregador.setNome("Entregador Teste");
        entregador.setAtivo(true);
        entregador.setDisponiblidade(true);
        entregador = entregadoresRepository.save(entregador);

        entregaService.iniciarEntrega(entrega.getId(), entregador.getId());
        assertThat(entregadoresRepository.findById(entregador.getId()).orElseThrow()
                .getDisponiblidade()).isFalse();
        EntregaDTO concluida = entregaService.concluirEntrega(entrega.getId());

        assertThat(concluida.getStatus()).isEqualTo(StatusEntrega.ENTREGUE);
        assertThat(concluida.getDataEntrega()).isNotNull();
        assertThat(pedidoRepository.findById(pedido.getId()).orElseThrow().getStatus())
                .isEqualTo(StatusPedido.ENTREGUE);
        assertThat(entregadoresRepository.findById(entregador.getId()).orElseThrow()
                .getDisponiblidade()).isTrue();
    }

    private PedidoDTO novoPedido(int quantidade) {
        PedidoDTO pedido = new PedidoDTO();
        pedido.setClienteId(cliente.getId());
        pedido.setFormaPagamento(FormaPagamento.PIX);
        PedidoDTO.ItemDTO item = new PedidoDTO.ItemDTO();
        item.setProdutoId(produto.getId());
        item.setQuantidade(quantidade);
        item.setPrecoUnitario(BigDecimal.ONE);
        pedido.setItens(List.of(item));
        return pedido;
    }

    private EntregaDTO novaEntrega(Long pedidoId) {
        EntregaDTO entrega = new EntregaDTO();
        entrega.setPedidoId(pedidoId);
        entrega.setLogradouro("Rua de Teste");
        entrega.setBairro("Centro");
        entrega.setCep("00000-000");
        entrega.setNumero("10");
        return entrega;
    }
}
