package br.com.cortaae;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@RestController 
@RequestMapping("api/eventos")
public class EventoController {
    record NovoEvento(@NotBlank @Pattern(regexp = "[a-z0-9-]{3,40}") String slug,
                    @NotBlank String casal, @NotBlank String chavePix,
                    @NotBlank String recebedor, @NotBlank String cidade,
                    @NotBlank @Size (min = 8, max= 60) String senha,
                    @NotBlank @Size (min = 1, max= 3) Integer quantidadeCotas, @NotNull @DecimalMin("1.00") @DecimalMax("100000.00") BigDecimal valorCota,
                    @NotEmpty List<Evento.Presente> presentes){}

    record Publico(String casal, String recebedor, BigDecimal valorCota, List<Evento.Presente> presentes) {}

    private final Eventos eventos;
    private final String senhaApp;
    private final BCryptPasswordEncoder hash = new BCryptPasswordEncoder();

    EventoController(Eventos eventos, @Value("${app.plataforma.senha}") String senha){
        this.eventos = eventos;
        this.senhaApp = senha;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    void criar(@RequestHeader("X-Senha") String senha, @Valid @RequestBody NovoEvento novoEvento) {
        if (!senhaApp.equals(senha)){
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        if (eventos.existsById(novoEvento.slug)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT);
        }

        var evento = new Evento();
        evento.slug = novoEvento.slug();
        evento.casal = novoEvento.casal();
        evento.chavePix = novoEvento.chavePix();
        evento.recebedor = novoEvento.recebedor();
        evento.cidade = novoEvento.cidade();
        evento.senhaHash = hash.encode(novoEvento.senha());
        evento.valorCota = novoEvento.valorCota();
        evento.quantidadeCotas = novoEvento.quantidadeCotas();
        evento.presentes = novoEvento.presentes();
        
        eventos.save(evento);
    }

    @GetMapping("/{slug}")
    Publico buscar(@PathVariable String slug) {
        var evento = eventos.findById(slug).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));

        return new Publico(evento.casal, evento.recebedor, evento.valorCota, evento.presentes);
    }
}
