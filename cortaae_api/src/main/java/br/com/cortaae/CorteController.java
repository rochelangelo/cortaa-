package br.com.cortaae;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

@RestController 
@RequestMapping("/api")
public class CorteController {
    record Novo(@NotBlank @Size (max=60) String nome, @NotBlank @Pattern(regexp = "\\d{10,11}") String telefone, @Size(max = 200) String recado, @NotNull @DecimalMin("1.00") @DecimalMax("100000.00") BigDecimal valor) {}
    record Criada(String id, String pix) {}
    record Situacao (Corte.Status status, List<Integer> numeros) {}

    private final Cortes repo;
    private final Eventos eventos;
    private final Cotas cotas;

    CorteController(Cortes repo, Eventos eventos, Cotas cotas) {
        this.repo = repo;
        this.eventos = eventos;
        this.cotas = cotas;
    }

    @PostMapping("/eventos/{slug}/cortes")
    Criada criar(@PathVariable String slug, @Valid @RequestBody Novo novo) {
        var evento = eventos.findById(slug).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));

        var corte = new Corte();
        corte.evento = slug;
        corte.nome = novo.nome().trim();
        corte.telefone = novo.telefone();
        corte.recado = novo.recado();
        corte.valor = novo.valor();
        repo.save(corte);

        return new Criada(corte.id, PIx.copiaECola(evento.chavePix, evento.recebedor, evento.cidade, corte.valor));
    }

    @PostMapping("/cortes/{id}/paguei")
    @org.springframework.transaction.annotation.Transactional
    void paguei(@PathVariable String id) {
        var corte = repo.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));

        if (corte.status == Corte.Status.PENDENTE) return;

        eventos.travar(corte.evento);
        corte.status = Corte.Status.INFORMADA;
        cotas.ajustar(corte);
    }

    @GetMapping("/cortes/{id}")
    public Situacao situacao(@PathVariable String id) {
        var corte = repo.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        return new Situacao(corte.status, corte.numeros);
    }
    
}
