import { Pipe, PipeTransform } from '@angular/core';

@Pipe({
    name: 'reemplazarTamano',
    standalone: true
})
export class ReemplazarTamanoPipe implements PipeTransform {
    private readonly etiquetas: Record<string, string> = {
        PEQUENO: 'Pequeño',
        MEDIANO: 'Mediano',
        GRANDE: 'Grande'
    };

    transform(valor: string | null | undefined): string {
        if (!valor) return 'Sin tamaño definido';
        return this.etiquetas[valor] || valor;
    }
}