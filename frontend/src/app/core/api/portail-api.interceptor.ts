import { HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { AppConfigService } from '@core/config/app-config.service';

/**
 * Un écran écrit `/api/v1/subjects` ; l'adresse du back-end du Portail, lue dans config.json, est ajoutée ici.
 * Les adresses complètes (bsf-auth) ne sont pas touchées.
 */
export const portailApiInterceptor: HttpInterceptorFn = (request, next) =>
  next(
    request.url.startsWith('/api/')
      ? request.clone({ url: inject(AppConfigService).portailUrl(request.url) })
      : request,
  );
