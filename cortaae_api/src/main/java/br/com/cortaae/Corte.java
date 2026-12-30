package br.com.cortaae;

import java.time.Instant;
import java.util.ArrayList;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.util.List;

@Entity 
public class Corte {

    public enum Status { PENDENTE, INFORMADA, CONFIRMADA, REJEITADA }
    
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    public String id;
    public String evento;
    public String nome;
    public String telefone;
    public String recado;
    public BigDecimal valor;
    @ElementCollection(fetch = FetchType.EAGER)
    public List<Integer> numeros = new ArrayList<>();
    public Boolean cotasEsgotadas;
    @Enumerated(EnumType.STRING)
    public Status status = Status.PENDENTE;
    public Instant criadaEm = Instant.now();
}
