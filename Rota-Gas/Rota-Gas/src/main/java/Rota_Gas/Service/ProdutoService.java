package Rota_Gas.Service;

import Rota_Gas.Dto.ProdutoDTO;
import Rota_Gas.Entities.Produto;
import Rota_Gas.Repository.ProdutoRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class ProdutoService {
    private final ProdutoRepository produtoRepository;

    public ProdutoService(ProdutoRepository produtoRepository) {
        this.produtoRepository = produtoRepository;
    }

    @Transactional(readOnly = true)
    public List<ProdutoDTO> listarProdutos() {
        return produtoRepository.findAll().stream().map(this::paraDTO).toList();
    }

    @Transactional(readOnly = true)
    public ProdutoDTO buscarProdutoPorId(Long id) {
        return paraDTO(encontrarProduto(id));
    }

    @Transactional
    public ProdutoDTO criarProduto(ProdutoDTO dados) {
        validarProduto(dados);
        Produto produto = new Produto();
        atualizarDados(produto, dados);
        return paraDTO(produtoRepository.save(produto));
    }

    @Transactional
    public ProdutoDTO atualizarProduto(Long id, ProdutoDTO dados) {
        validarProduto(dados);
        Produto produto = encontrarProduto(id);
        atualizarDados(produto, dados);
        return paraDTO(produtoRepository.save(produto));
    }

    @Transactional
    public boolean deletarProduto(Long id) {
        if (!produtoRepository.existsById(id)) {
            return false;
        }
        produtoRepository.deleteById(id);
        return true;
    }

    private void validarProduto(ProdutoDTO dados) {
        if (dados == null || vazio(dados.getNome()) || dados.getPreco() == null
                || dados.getPreco().signum() < 0
                || dados.getEstoque() == null || dados.getEstoque() < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Informe nome, preco maior ou igual a zero e estoque maior ou igual a zero.");
        }
    }

    private boolean vazio(String valor) {
        return valor == null || valor.isBlank();
    }

    private Produto encontrarProduto(Long id) {
        return produtoRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Produto nao encontrado."));
    }

    private void atualizarDados(Produto produto, ProdutoDTO dados) {
        produto.setNome(dados.getNome());
        produto.setDescricao(dados.getDescricao());
        produto.setPreco(dados.getPreco());
        produto.setEstoque(dados.getEstoque());
        produto.setAtivo(dados.getAtivo() == null ? true : dados.getAtivo());
    }

    private ProdutoDTO paraDTO(Produto produto) {
        ProdutoDTO dto = new ProdutoDTO();
        dto.setId(produto.getId());
        dto.setNome(produto.getNome());
        dto.setDescricao(produto.getDescricao());
        dto.setPreco(produto.getPreco());
        dto.setEstoque(produto.getEstoque());
        dto.setAtivo(produto.getAtivo());
        return dto;
    }
}
