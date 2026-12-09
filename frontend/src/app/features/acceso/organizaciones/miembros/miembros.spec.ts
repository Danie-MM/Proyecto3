import { TestBed } from '@angular/core/testing';
import { ActivatedRoute } from '@angular/router';
import { of } from 'rxjs';
import { Miembros } from './miembros';
import { OrganizacionService } from '../services/organizacion.service';
import { OrganizacionMiembro } from '../models/organizacion';

/**
 * @author Daniela Morales
 * @version 1.0
 * @description Pruebas de revocación de permisos administrativos.
 */

describe('Miembros', () => {
  let componente: Miembros;
  let servicio: jasmine.SpyObj<OrganizacionService>;

  const miembro: OrganizacionMiembro = {
    usuarioId: '11111111-1111-4111-8111-111111111111',
    nombreCompleto: 'Usuario de prueba',
    puedeAdministrar: true,
    activo: true
  };

  beforeEach(() => {
    servicio = jasmine.createSpyObj('OrganizacionService', ['agregarMiembro', 'cambiarPermiso', 'quitarMiembro', 'listarMiembros', 'buscarUsuarios']);
    servicio.agregarMiembro.and.returnValue(of(undefined));
    servicio.cambiarPermiso.and.returnValue(of(undefined));
    servicio.quitarMiembro.and.returnValue(of(undefined));
    servicio.listarMiembros.and.returnValue(of([miembro]));

    TestBed.configureTestingModule({
      providers: [
        { provide: OrganizacionService, useValue: servicio },
        { provide: ActivatedRoute, useValue: {} }
      ]
    });

    componente = TestBed.runInInjectionContext(() => new Miembros());
    componente.id = 'organizacion-prueba';
    componente.puedeAdministrar.set(true);
    componente.miembros.set([miembro]);
  });

  it('debe rechazar una revocación sin motivo', () => {
    componente.cambiarPermiso(miembro);
    expect(servicio.cambiarPermiso).not.toHaveBeenCalled();
    expect(componente.error()).toContain('motivo');
  });

  it('debe rechazar un motivo inválido', () => {
    componente.motivo = 'Motivo no autorizado';
    componente.cambiarPermiso(miembro);
    expect(servicio.cambiarPermiso).not.toHaveBeenCalled();
  });

  it('debe revocar un permiso con un motivo válido', () => {
    componente.motivo = 'Cambio de responsabilidades';
    componente.cambiarPermiso(miembro);
    expect(servicio.cambiarPermiso).toHaveBeenCalledWith(componente.id, miembro.usuarioId, {
      administrador: false,
      motivo: 'Cambio de responsabilidades'
    });
    expect(componente.motivo).toBe('');
  });

  it('debe otorgar permisos sin solicitar motivo', () => {
    componente.cambiarPermiso({ ...miembro, puedeAdministrar: false });
    expect(servicio.cambiarPermiso).toHaveBeenCalledWith(componente.id, miembro.usuarioId, {
      administrador: true,
      motivo: undefined
    });
  });

  it('debe rechazar la eliminación de un administrador sin motivo', () => {
    componente.quitarMiembro(miembro);
    expect(servicio.quitarMiembro).not.toHaveBeenCalled();
    expect(componente.error()).toContain('motivo');
  });

  it('debe eliminar un administrador con motivo válido', () => {
    spyOn(window, 'confirm').and.returnValue(true);
    componente.motivo = 'Fin de colaboración';
    componente.quitarMiembro(miembro);
    expect(servicio.quitarMiembro).toHaveBeenCalledWith(componente.id, miembro.usuarioId, 'Fin de colaboración');
    expect(componente.motivo).toBe('');
  });

  it('debe eliminar un miembro normal sin motivo', () => {
    spyOn(window, 'confirm').and.returnValue(true);
    componente.quitarMiembro({ ...miembro, puedeAdministrar: false });
    expect(servicio.quitarMiembro).toHaveBeenCalledWith(componente.id, miembro.usuarioId, undefined);
  });

  it('debe rechazar una revocación desde agregar miembro sin motivo', () => {
    componente.usuarioId = miembro.usuarioId;
    componente.administrador = false;
    componente.agregarMiembro();
    expect(servicio.agregarMiembro).not.toHaveBeenCalled();
    expect(componente.error()).toContain('motivo');
  });

  it('debe revocar desde agregar miembro con motivo válido', () => {
    componente.usuarioId = miembro.usuarioId;
    componente.administrador = false;
    componente.motivo = 'Reorganización administrativa';
    componente.agregarMiembro();
    expect(servicio.agregarMiembro).toHaveBeenCalledWith(componente.id, {
      usuarioId: miembro.usuarioId,
      administrador: false,
      motivo: 'Reorganización administrativa'
    });
    expect(componente.motivo).toBe('');
  });


  it('debe buscar usuarios por nombre', () => {
    servicio.buscarUsuarios.and.returnValue(of([miembro]));
    componente.nombreBusqueda = 'Usuario';
    componente.buscarUsuarios();

    expect(servicio.buscarUsuarios).toHaveBeenCalledWith(componente.id, 'Usuario');
    expect(componente.usuariosEncontrados()).toEqual([miembro]);
    expect(componente.buscando()).toBeFalse();
  });

  it('no debe buscar con menos de tres caracteres', () => {
    componente.nombreBusqueda = 'AB';
    componente.buscarUsuarios();

    expect(servicio.buscarUsuarios).not.toHaveBeenCalled();
    expect(componente.error()).not.toBe('');
  });

  it('debe limpiar la seleccion anterior', () => {
    componente.usuarioId = miembro.usuarioId;
    componente.usuariosEncontrados.set([miembro]);
    componente.busquedaRealizada.set(true);
    componente.limpiarBusqueda();

    expect(componente.usuarioId).toBe('');
    expect(componente.usuariosEncontrados()).toEqual([]);
    expect(componente.busquedaRealizada()).toBeFalse();
  });
});
