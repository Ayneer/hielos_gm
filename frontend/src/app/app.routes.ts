import { Routes } from '@angular/router';
import { MainLayout } from './layouts/main.layout';

// Every screen opens inside the main layout (NFR-UX-003). Each module adds its lazy routes as
// children of the layout.
export const routes: Routes = [
  { path: '', component: MainLayout, children: [] },
  { path: '**', redirectTo: '' },
];
