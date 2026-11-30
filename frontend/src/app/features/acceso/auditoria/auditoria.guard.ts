import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from '../auth/services/auth.service';

/**
 * @author Daniela Morales
 * @version 1.0
 * @description Controla el acceso al módulo de auditoría.
 */
export const auditoriaGuard: CanActivateFn = () => {
  const authService = inject(AuthService);
  const router = inject(Router);

  if (!authService.obtenerToken()) {
    return router.createUrlTree(['/login']);
  }

  if (!authService.hasRole('ADMINISTRADOR')) {
    return router.createUrlTree(['/comprobar-entorno']);
  }

  return true;
};