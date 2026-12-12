import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import {
    ORGANIZACIONES_LOCALES,
    ORG_ACTIVA_ID
} from '../acceso/sesion-local.service';
import {
    CampaniaPublicaRespuesta,
    CampaniasApiService
} from '../campanias/campanias-api.service';
import {
    AporteCreadoRespuesta,
    AportesApiService
} from './aportes-api.service';

const PATRON_MONTO_TEXTUAL = /^(0|[1-9]\d*)(\.\d{1,2})?$/;
const PATRON_MONTO_CERO = /^0+(\.0+)?$/;

@Component({
    selector: 'app-registrar-aporte',
    standalone: true,
    imports: [FormsModule, RouterLink],
    templateUrl: './registrar-aporte.component.html',
    styleUrl: './registrar-aporte.component.css'
})
export class RegistrarAporteComponent implements OnInit {

    private readonly aportesApi = inject(AportesApiService);
    private readonly campaniasApi = inject(CampaniasApiService);
    private readonly route = inject(ActivatedRoute);

    readonly organizaciones = ORGANIZACIONES_LOCALES;
    readonly moneda = 'CRC' as const;

    organizacionId = ORG_ACTIVA_ID;
    campaniaId = '';
    monto = '';
    mensaje = '';
    idempotencyKey = '';

    // Datos asociados a la clave de idempotencia actual.
    private payloadConClave: string | null = null;

    campaniasOrganizacion: CampaniaPublicaRespuesta[] = [];
    cargandoCampanias = false;
    errorCargaCampanias = '';

    enConfirmacion = false;

    registrando = false;
    errorValidacion = '';
    errorServidor = '';
    aporteCreado: AporteCreadoRespuesta | null = null;

    ngOnInit(): void {
        this.regenerarClave();

        this.route.queryParamMap.subscribe((params) => {
            const orgParam = params.get('organizacionId');
            const campaniaParam = params.get('campaniaId');

            if (orgParam && orgParam.trim()) {
                this.organizacionId = orgParam.trim();
            }

            this.cargarCampaniasDeOrganizacion(
                campaniaParam ? campaniaParam.trim() : ''
            );
        });
    }

    regenerarClave(): void {
        this.idempotencyKey =
            this.aportesApi.generarClaveIdempotencia();

        this.payloadConClave = null;
    }

    alCambiarOrganizacion(): void {
        this.enConfirmacion = false;
        this.errorValidacion = '';
        this.errorServidor = '';
        this.aporteCreado = null;

        this.regenerarClave();
        this.cargarCampaniasDeOrganizacion('');
    }

    cargarCampaniasDeOrganizacion(
        campaniaPreseleccionada: string
    ): void {
        this.cargandoCampanias = true;
        this.errorCargaCampanias = '';
        this.campaniasOrganizacion = [];
        this.campaniaId = '';

        this.campaniasApi
            .listar({
                organizacionId: this.organizacionId,
                limite: 100
            })
            .subscribe({
                next: (res) => {
                    this.cargandoCampanias = false;

                    this.campaniasOrganizacion =
                        (res.elementos ?? []).filter(
                            (campania) => campania.disponibleParaAporte
                        );

                    if (campaniaPreseleccionada) {
                        const encontrada =
                            this.campaniasOrganizacion.find(
                                (campania) =>
                                    campania.id === campaniaPreseleccionada
                            );

                        if (encontrada) {
                            this.campaniaId = encontrada.id;
                        } else {
                            this.errorCargaCampanias =
                                'La campaña seleccionada no existe o no está disponible para recibir aportes. Podés elegir otra campaña o realizar un aporte directo.';
                        }
                    }
                },

                error: (err: unknown) => {
                    this.cargandoCampanias = false;
                    this.campaniasOrganizacion = [];
                    this.campaniaId = '';

                    this.errorCargaCampanias =
                        this.extraerMensajeError(
                            err,
                            'No se pudieron cargar las campañas de esta organización.'
                        );
                }
            });
    }

    prepararConfirmacion(): void {
        this.errorValidacion = '';
        this.errorServidor = '';
        this.aporteCreado = null;

        if (!this.organizacionId) {
            this.errorValidacion =
                'Debes seleccionar una organización destino.';
            return;
        }

        if (
            this.campaniaId.trim() &&
            !this.campaniasOrganizacion.some(
                (campania) =>
                    campania.id === this.campaniaId.trim() &&
                    campania.disponibleParaAporte
            )
        ) {
            this.errorValidacion =
                'La campaña seleccionada no está disponible para recibir aportes.';
            return;
        }

        const errorMonto = this.validarMontoTextual(this.monto);

        if (errorMonto) {
            this.errorValidacion = errorMonto;
            return;
        }

        if (this.mensaje.trim().length > 500) {
            this.errorValidacion =
                'El mensaje opcional no puede superar los 500 caracteres.';
            return;
        }

        if (
            !this.idempotencyKey.trim() ||
            this.idempotencyKey.trim().length > 128
        ) {
            this.regenerarClave();

            this.errorValidacion =
                'Se generó una nueva clave de seguridad. Revisá los datos y volvé a confirmar.';

            return;
        }

        const payloadActual = JSON.stringify({
            organizacionId: this.organizacionId,
            campaniaId: this.campaniaId.trim() || null,
            monto: this.monto.trim(),
            moneda: this.moneda,
            mensaje: this.mensaje.trim() || null
        });

        // Si cambian los datos, se genera una clave nueva.
        // Si son iguales, se conserva para un reintento seguro.
        if (
            this.payloadConClave !== null &&
            this.payloadConClave !== payloadActual
        ) {
            this.regenerarClave();
        }

        this.payloadConClave = payloadActual;
        this.enConfirmacion = true;
    }

    volverAEditar(): void {
        this.enConfirmacion = false;
        this.errorServidor = '';

        // Se conserva la clave para reintentar la misma solicitud.
        // Si cambian los datos, prepararConfirmacion genera otra.
    }

    confirmarYRegistrar(): void {
        if (this.registrando) {
            return;
        }

        if (
            !this.idempotencyKey.trim() ||
            this.idempotencyKey.trim().length > 128
        ) {
            this.regenerarClave();

            this.errorServidor =
                'Se generó una nueva clave de idempotencia. Volvé a confirmar el registro.';

            return;
        }

        this.errorServidor = '';
        this.registrando = true;

        const montoLimpio = this.monto.trim();
        const mensajeLimpio = this.mensaje.trim();
        const campaniaLimpia = this.campaniaId.trim();

        this.aportesApi
            .registrar(
                {
                    organizacionId: this.organizacionId,
                    campaniaId:
                        campaniaLimpia.length > 0
                            ? campaniaLimpia
                            : null,
                    monto: montoLimpio,
                    moneda: this.moneda,
                    mensaje:
                        mensajeLimpio.length > 0
                            ? mensajeLimpio
                            : null
                },
                this.idempotencyKey.trim()
            )
            .subscribe({
                next: (respuesta) => {
                    this.registrando = false;
                    this.enConfirmacion = false;
                    this.aporteCreado = respuesta;
                },

                error: (err: unknown) => {
                    this.registrando = false;

                    this.errorServidor =
                        this.extraerMensajeError(
                            err,
                            'No se pudo registrar el aporte.'
                        );
                }
            });
    }

    nuevoAporte(): void {
        this.aporteCreado = null;
        this.enConfirmacion = false;
        this.errorValidacion = '';
        this.errorServidor = '';
        this.monto = '';
        this.mensaje = '';

        this.regenerarClave();
    }

    get nombreOrganizacionSeleccionada(): string {
        const org = this.organizaciones.find(
            (o) => o.id === this.organizacionId
        );

        return org ? org.nombre : this.organizacionId;
    }

    get descripcionCampaniaSeleccionada(): string {
        if (!this.campaniaId.trim()) {
            return 'Sin campaña (aporte directo a la organización)';
        }

        const encontrada = this.campaniasOrganizacion.find(
            (c) => c.id === this.campaniaId.trim()
        );

        return encontrada
            ? `${encontrada.nombre} (${encontrada.estado})`
            : this.campaniaId.trim();
    }

    get montoFormateadoVistaPrevia(): string {
        const limpio = this.monto.trim();

        if (!limpio.includes('.')) {
            return `${limpio}.00`;
        }

        const [entero, decimales] = limpio.split('.');

        return `${entero}.${decimales.padEnd(2, '0')}`;
    }

    private validarMontoTextual(
        valorCrudo: string
    ): string | null {
        const texto = valorCrudo.trim();

        if (!texto) {
            return 'Debes ingresar un monto en colones (CRC).';
        }

        if (!PATRON_MONTO_TEXTUAL.test(texto)) {
            return 'Formato inválido: usá un número positivo con hasta 2 decimales (ej. 25, 25.5 o 2500.00), sin signos ni exponentes.';
        }

        if (PATRON_MONTO_CERO.test(texto)) {
            return 'El monto debe ser mayor a 0.00 CRC.';
        }

        const [parteEntera] = texto.split('.');

        if (parteEntera.length > 12) {
            return 'El monto no puede superar 999999999999.99 CRC.';
        }

        return null;
    }

    private extraerMensajeError(
        err: unknown,
        respaldo: string
    ): string {
        if (err instanceof HttpErrorResponse) {
            const cuerpo = err.error;

            if (
                typeof cuerpo === 'string' &&
                cuerpo.trim()
            ) {
                return `Error ${err.status}: ${cuerpo}`;
            }

            if (cuerpo && typeof cuerpo === 'object') {
                const msg =
                    cuerpo.message ||
                    cuerpo.detail ||
                    cuerpo.error;

                if (
                    typeof msg === 'string' &&
                    msg.trim()
                ) {
                    return `Error ${err.status}: ${msg}`;
                }
            }

            return `Error HTTP ${err.status || 0}: ${err.statusText || respaldo}`;
        }

        return respaldo;
    }
}