import { MATERIAL_ANIMATIONS } from '@angular/material/core';

// Providers added to every TestBed: disable Material animations so dialogs/menus open synchronously.
export default [{ provide: MATERIAL_ANIMATIONS, useValue: { animationsDisabled: true } }];
