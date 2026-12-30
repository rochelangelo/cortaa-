package br.com.cortaae;

import java.util.*;
import java.math.BigDecimal;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import jakarta.validation.constraints.Positive;

@RestController
@RequestMapping("/api/eventos/{slug}")
public class RankingController {
    
    record Posicao(int posicao, String nome) {}
    record Pessoa(String nome, String telefone, List<Integer> numeros) {}

    private final Cortes repo;
    private final Eventos eventos;
    private final BCryptPasswordEncoder hash = new BCryptPasswordEncoder();

    RankingController(Cortes repo, Eventos eventos) {
        this.repo = repo;
        this.eventos = eventos;
    }

    @GetMapping("/ranking")
    List<Posicao> ranking (@PathVariable String slug) {
        Map<String, BigDecimal> totais = new HashMap<>();
        Map<String, String> nomes = new HashMap<>();
        for (var corte : repo.findAll()){
            if (!corte.evento.equals(slug) || corte.status != Corte.Status.CONFIRMADA) continue;
            var chave = corte.telefone == null || corte.telefone.isBlank() ? corte.id : corte.telefone;
            totais.merge(chave, corte.valor, BigDecimal::add);
            nomes.put(chave, corte.nome);
        }
        var ordem = totais.entrySet().stream().sorted(Map.Entry.<String, BigDecimal>comparingByValue().reversed()).toList();

        List<Posicao> result = new ArrayList<>();
        for (var temp : ordem) result.add(new Posicao(result.size() + 1, nomes.get(temp.getKey())));
        return result;

    }

    @GetMapping("/admin/cortes")
    List<Corte> listar(@PathVariable String slug, @RequestHeader("X-Senha") String senha) {
        exigir(slug, senha);
        return repo.findAll().stream().filter(corte -> corte.evento.equals(slug)).toList();
    }

    @PostMapping("/admin/cortes/{id}/confirmar")
    @org.springframework.transaction.annotation.Transactional
    public List<Integer> confirmar(@PathVariable String slug, @PathVariable String id,
                                @RequestHeader("X-Senha") String senha) {
        exigir(slug, senha);
        eventos.travar(slug);
        var corte = repo.findById(id).filter(x -> x.evento.equals(slug))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (corte.status == Corte.Status.CONFIRMADA) return corte.numeros;

        var e = eventos.findById(slug).orElseThrow();
        int total = e.quantidadeCotas == null ? 1000 : e.quantidadeCotas;

        var usados = new HashSet<Integer>();
        var pago = corte.valor;
        int jaTem = 0;
        for (var x : repo.findAll()) {
            if (!x.evento.equals(slug) || x.status != Corte.Status.CONFIRMADA) continue;
            usados.addAll(x.numeros);
            if (Objects.equals(x.telefone, corte.telefone)) {
                pago = pago.add(x.valor);
                jaTem += x.numeros.size();
            }
        }
        var livres = new ArrayList<Integer>();
        for (int i = 1; i <= total; i++) if (!usados.contains(i)) livres.add(i);
        Collections.shuffle(livres, new java.security.SecureRandom());

        int novas = pago.divideToIntegralValue(e.valorCota).intValue() - jaTem;
        corte.numeros = new ArrayList<>(livres.subList(0, Math.max(0, Math.min(novas, livres.size()))));
        corte.cotasEsgotadas = corte.numeros.size() < novas;
        corte.status = Corte.Status.CONFIRMADA;
        repo.save(corte);
        return corte.numeros;
    }

    @GetMapping("/admin/cotas")
    public List<Pessoa> cotas(@PathVariable String slug, @RequestHeader("X-Senha") String senha) {
        exigir(slug, senha);
        Map<String, Pessoa> pessoas = new LinkedHashMap<>();
        for (var corte : repo.findAll()) {
            if (!corte.evento.equals(slug) || corte.status != Corte.Status.CONFIRMADA) continue;
            var chave = corte.telefone == null || corte.telefone.isBlank() ? corte.id : corte.telefone;
            pessoas.computeIfAbsent(chave, k -> new Pessoa(corte.nome, corte.telefone, new ArrayList<>()))
                    .numeros.addAll(corte.numeros);
        }

        pessoas.values().forEach(p -> Collections.sort(p.numeros()));
        return List.copyOf(pessoas.values());
    }

    @PostMapping("/admin/cortes/{id}/rejeitar")
    public void rejeitar(@PathVariable String slug, @PathVariable String id,
                        @RequestHeader("X-Senha") String senha) {
        exigir(slug, senha);
        var c = repo.findById(id).filter(x -> x.evento.equals(slug))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (c.status == Corte.Status.CONFIRMADA)
            throw new ResponseStatusException(HttpStatus.CONFLICT);
        c.status = Corte.Status.REJEITADA;
        repo.save(c);
    }

    @GetMapping("/cotas-restantes")
    public int restantes(@PathVariable String slug) {
        var evento = eventos.findById(slug)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        int total = evento.quantidadeCotas == null ? 1000 : evento.quantidadeCotas;
        int usadas = repo.findAll().stream()
                .filter(c -> c.evento.equals(slug))
                .mapToInt(c -> c.numeros.size()).sum();
        return Math.max(0, total - usadas);
    }


    private void exigir(String slug, String senha) {
        var evento = eventos.findById(slug).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));

        if (!hash.matches(senha, evento.senhaHash))
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
    }
}
