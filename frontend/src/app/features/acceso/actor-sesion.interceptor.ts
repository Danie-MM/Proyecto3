import { HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { SesionLocalService } from './sesion-local.service';

export const actorSesionInterceptor: HttpInterceptorFn = (req, next) => {
    if (!req.url.startsWith('/api')) {
        return next(req);
    }

    const actorId = inject(SesionLocalService).actorHeader().trim();
    if (!actorId) {
        return next(req);
    }

    const peticionConActor = req.clone({
        setHeaders: {
            'X-Actor-Id': actorId
        }
    });

    return next(peticionConActor);
};