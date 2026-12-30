package br.com.cortaae;

import java.math.BigDecimal;
import jakarta.persistence.*;
import java.util.List;

@Entity 
public class Evento {
    @Id public String slug;
    public String casal;
    public String chavePix;
    public String recebedor;
    public String cidade;
    public String senhaHash;
    public BigDecimal valorCota;
    public Integer quantidadeCotas;

    @ElementCollection(fetch = FetchType.EAGER)
    @OrderColumn 
    public List<Presente> presentes;
    
    @Embeddable
    public record Presente(String titulo, BigDecimal valor) {} 
}
