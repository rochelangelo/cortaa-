import { environment } from '../environments/environment';

export interface Presente { titulo: string; valor: number; }

export interface Evento {
    casal: string;
    recebedor: string;
    valorCota: number;
    presentes: Presente[];
}

export const urlEvento = (slug: string) => `${environment.apiUrl}/eventos/${slug}`;