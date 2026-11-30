package Rota_Gas.Dto;

import Rota_Gas.Entities.StatusEntrega;

import java.time.LocalDateTime;

public class EntregaDTO {
    private Long id;
    private Long pedidoId;
    private Long entregadorId;
    private String entregadorNome;
    private String logradouro;
    private String bairro;
    private String cep;
    private String numero;
    private String complemento;
    private LocalDateTime saidaParaEntrega;
    private LocalDateTime dataEntrega;
    private StatusEntrega status;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getPedidoId() { return pedidoId; }
    public void setPedidoId(Long pedidoId) { this.pedidoId = pedidoId; }
    public Long getEntregadorId() { return entregadorId; }
    public void setEntregadorId(Long entregadorId) { this.entregadorId = entregadorId; }
    public String getEntregadorNome() { return entregadorNome; }
    public void setEntregadorNome(String entregadorNome) { this.entregadorNome = entregadorNome; }
    public String getLogradouro() { return logradouro; }
    public void setLogradouro(String logradouro) { this.logradouro = logradouro; }
    public String getBairro() { return bairro; }
    public void setBairro(String bairro) { this.bairro = bairro; }
    public String getCep() { return cep; }
    public void setCep(String cep) { this.cep = cep; }
    public String getNumero() { return numero; }
    public void setNumero(String numero) { this.numero = numero; }
    public String getComplemento() { return complemento; }
    public void setComplemento(String complemento) { this.complemento = complemento; }
    public LocalDateTime getSaidaParaEntrega() { return saidaParaEntrega; }
    public void setSaidaParaEntrega(LocalDateTime saidaParaEntrega) { this.saidaParaEntrega = saidaParaEntrega; }
    public LocalDateTime getDataEntrega() { return dataEntrega; }
    public void setDataEntrega(LocalDateTime dataEntrega) { this.dataEntrega = dataEntrega; }
    public StatusEntrega getStatus() { return status; }
    public void setStatus(StatusEntrega status) { this.status = status; }
}
