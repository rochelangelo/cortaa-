package br.com.cortaae;

import java.security.SecureRandom;
import java.util.*;
import java.math.BigDecimal;
import org.springframework.stereotype.Component;

@Component
class Cotas {
    private final Cortes repo;
    private final Eventos eventos;

    Cotas(Cortes repo, Eventos eventos) {
        this.repo = repo;
        this.eventos = eventos;
    }

    // chamar dentro de uma transação, com o evento travado
    void ajustar(Corte alvo) {
        var e = eventos.findById(alvo.evento).orElseThrow();
        int total = e.quantidadeCotas == null ? 1000 : e.quantidadeCotas;

        var usados = new HashSet<Integer>();
        var ativos = new ArrayList<Corte>();
        var pago = BigDecimal.ZERO;
        int tem = 0;
        for (var x : repo.findAll()) {
            if (!x.evento.equals(alvo.evento)) continue;
            usados.addAll(x.numeros);
            boolean mesmaPessoa = x.id.equals(alvo.id)
                    || (alvo.telefone != null && alvo.telefone.equals(x.telefone));
            boolean ativo = x.status == Corte.Status.INFORMADA
                    || x.status == Corte.Status.CONFIRMADA;
            if (mesmaPessoa && ativo) {
                ativos.add(x);
                pago = pago.add(x.valor);
                tem += x.numeros.size();
            }
        }
        if (ativos.isEmpty()) return;

        int pode = pago.divideToIntegralValue(e.valorCota).intValue();

        // sobrando: devolve números
        for (var x : ativos)
            while (tem > pode && !x.numeros.isEmpty()) {
                x.numeros.remove(x.numeros.size() - 1);
                tem--;
            }

        // faltando: sorteia entre os livres
        if (tem < pode) {
            var destino = ativos.contains(alvo) ? alvo : ativos.get(0);
            var livres = new ArrayList<Integer>();
            for (int i = 1; i <= total; i++) if (!usados.contains(i)) livres.add(i);
            Collections.shuffle(livres, new SecureRandom());
            int qtd = Math.min(pode - tem, livres.size());
            destino.numeros.addAll(livres.subList(0, qtd));
            destino.cotasEsgotadas = qtd < pode - tem;
        }
    }
}