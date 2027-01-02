import { CurrencyPipe } from '@angular/common';
import { Presente, Evento, urlEvento } from '../evento';
import { HttpClient, httpResource } from '@angular/common/http';
import { Component, computed, effect, inject, input, linkedSignal, resource, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { toDataURL } from 'qrcode';

@Component({
  selector: 'app-convidado',
  imports: [RouterLink],
  templateUrl: './convidado.html',
  styleUrl: './convidado.scss',
})
export class Convidado {

  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);

  readonly slug = input.required<string>();

  readonly evento = httpResource<Evento>(() => `/api/eventos/${this.slug()}`);

  readonly tela = input<string>();
  readonly valor = input<string>();

  readonly corte = signal<{ id: number; pix: string; qr: string; valor: number } | null>(null);
  readonly enviando = signal(false);
  readonly erro = signal('');
  private readonly chave = computed(() => `cortes-${this.slug()}`);

  readonly meus = linkedSignal<{ id: number; valor: number; pago: boolean }[]>(
    () => JSON.parse(localStorage.getItem(this.chave()) ?? '[]'));

  readonly minhasCotas = resource({
    params: () => this.tela() === 'cotas' ? this.meus() : undefined,
    loader: ({ params }) => Promise.all(params.map(async m => {
      const res = await fetch(`/api/cortes/${m.id}`);
      const api: { status: string; numeros: number[] } | null =
        res.ok ? await res.json() : null;
      return { ...m, api };
    })),
  });

  readonly ranking = httpResource<{ posicao: number; nome: string }[]>(() =>
    this.tela() === 'ranking' ? `/api/eventos/${this.slug()}/ranking` : undefined);

  private salvar(lista: { id: number; valor: number; pago: boolean }[]) {
    this.meus.set(lista);
    localStorage.setItem(this.chave(), JSON.stringify(lista));
  }

  readonly presentes = computed(() =>
    this.evento.hasValue() ? this.evento.value().presentes : []
  );

  readonly outroValor = signal(50);
  readonly nome = signal('');
  readonly celular = signal('');
  readonly copiado = signal(false);
  readonly recado = signal('');

  readonly ano = new Date().getFullYear();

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

  formatar(v: number): string {
    return v.toLocaleString('pt-BR', {
      minimumFractionDigits: 2,
      maximumFractionDigits: 2,
    });
  }

  digitar(campo: HTMLInputElement) {
    const centavos = Number(campo.value.replace(/\D/g, ''));
    const valor = Math.min(centavos / 100, 10000);
    this.outroValor.set(valor);
    campo.value = this.formatar(valor);
  }

  formatarCelular(d: string) {
    if (d.length > 7) return `(${d.slice(0, 2)}) ${d.slice(2, 7)}-${d.slice(7)}`;
    if (d.length > 2) return `(${d.slice(0, 2)}) ${d.slice(2)}`;
    return d ? `(${d}` : '';
  }

  digitarCelular(campo: HTMLInputElement) {
    const digitos = campo.value.replace(/\D/g, '').slice(0, 11);
    this.celular.set(digitos);                      // a API recebe só números
    campo.value = this.formatarCelular(digitos);    // a tela mostra formatado
  }

  gerarPix() {
    const valor = this.valorEscolhido();
    this.enviando.set(true);
    this.erro.set('');

    this.http.post<{ id: number; pix: string }>(`/api/eventos/${this.slug()}/cortes`, {
      nome: this.nome().trim(), telefone: this.celular(), recado: this.recado(), valor,
    }).subscribe({
      next: async ({ id, pix }) => {
        this.salvar([...this.meus(), { id, valor, pago: false }]);
        this.corte.set({ id, pix, valor, qr: await toDataURL(pix, { width: 220 }) });
        this.enviando.set(false);
      },
      error: () => {
        this.erro.set('Não foi possível gerar o Pix. Tente de novo.');
        this.enviando.set(false);
      },
    });
  }

  async copiar(pix: string) {
    await navigator.clipboard?.writeText(pix);
    this.copiado.set(true);
  }

  limpar() {
    this.corte.set(null);
    this.copiado.set(false);
  }

  paguei(id: number) {
    this.http.post(`/api/cortes/${id}/paguei`, {}).subscribe({
      next: () => {
        this.salvar(this.meus().map(m => m.id === id ? { ...m, pago: true } : m));
        const valor = this.valorEscolhido();
        this.limpar();
        this.router.navigate([], { queryParams: { tela: 'obrigado', valor } });
      },
      error: () => this.erro.set('Não foi possível avisar. Tente de novo.'),
    });
  }
}
