import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { bootstrapApplication } from '@angular/platform-browser';
import { provideRouter } from '@angular/router';
import { AppComponent } from './app/app.component';
import { routes } from './app/app.routes';
import { actorSesionInterceptor } from './app/features/acceso/actor-sesion.interceptor';

bootstrapApplication(AppComponent, {
    providers: [
        provideHttpClient(withInterceptors([actorSesionInterceptor])),
        provideRouter(routes)
    ]
}).catch((error: unknown) => console.error(error));
