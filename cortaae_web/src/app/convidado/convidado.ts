import { CurrencyPipe } from '@angular/common';
import { Component, computed, input, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Presente, Evento, urlEvento } from '../evento';
import { httpResource } from '@angular/common/http';

@Component({
  selector: 'app-convidado',
  imports: [RouterLink, CurrencyPipe],
  templateUrl: './convidado.html',
  styleUrl: './convidado.scss',
})
export class Convidado {
  readonly slug = input.required<string>();

  readonly evento = httpResource<Evento>(() => `/api/eventos/${this.slug()}`);

  readonly tela = input<string>();
  readonly valor = input<string>();


  readonly presentes = computed(() =>
    this.evento.hasValue() ? this.evento.value().presentes : []
  );

  readonly outroValor = signal(50);
  readonly nome = signal('');
  readonly celular = signal('');
  readonly copiado = signal(false);
  readonly minhas = signal(0);

  readonly valorEscolhido = computed(() => Number(this.valor() ?? 10));
  cotas(valor: number) {
    const valorCota = this.evento.hasValue() ? this.evento.value().valorCota : 0;
    return valorCota > 0 ? Math.floor(valor / valorCota) : 0;
  }
  readonly valorValido = computed(() => this.outroValor() >= 1 && this.outroValor() <= 10000);
  readonly dadosValidos = computed(() =>
    this.nome().trim() !== '' && /^\d{10,11}$/.test(this.celular()));

  // readonly cotasDe = cotasDe;
  readonly naoDigito = /\D/g;

  async copiar() {
    await navigator.clipboard?.writeText('CODIGO-PIX-DE-EXEMPLO');
    this.copiado.set(true);
  }

  paguei() {
    // this.minhas.update(total => total + this.cotas());
  }
}
